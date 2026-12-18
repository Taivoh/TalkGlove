package com.talkglove.app.data

import android.os.SystemClock
import com.talkglove.tg1.DiagnosticsSnapshot
import com.talkglove.tg1.LinkDiagnostics
import com.talkglove.tg1.SimPose
import com.talkglove.tg1.SimulatorConfig
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1ParseResult
import com.talkglove.tg1.Tg1Parser
import com.talkglove.tg1.Tg1Simulator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ConnectionState {
    data object Disconnected : ConnectionState

    /** Opening the link; no frames yet. */
    data class Connecting(val source: SourceKind, val name: String) : ConnectionState

    /** Lines are arriving. */
    data class Streaming(val source: SourceKind, val name: String) : ConnectionState

    /** The link dropped or would not open; retrying with backoff until [GloveRepository.disconnect]. */
    data class Reconnecting(val source: SourceKind, val name: String, val attempt: Int, val reason: String) : ConnectionState

    val sourceOrNull: SourceKind?
        get() = when (this) {
            Disconnected -> null
            is Connecting -> source
            is Streaming -> source
            is Reconnecting -> source
        }
}

data class GloveState(
    val connection: ConnectionState = ConnectionState.Disconnected,
    val latest: Tg1Frame? = null,
    val diagnostics: DiagnosticsSnapshot,
    val simulatorConfig: SimulatorConfig = SimulatorConfig(),
    /** Pose the simulator is showing, or null when the simulator is not the source. */
    val simulatorPose: String? = null,
    /** The pose the simulator is held on, or null when it cycles through all of them. */
    val simulatorFixedPoseId: String? = null,
    /** Why the last connection attempt failed, if it did. */
    val lastError: String? = null,
) {
    val isSimulator: Boolean get() = simulatorPose != null
}

/**
 * Owns the active [GloveSource], parses every line and keeps [LinkDiagnostics] up to date.
 *
 * All parsing, diagnostics and simulator state live on one single-threaded dispatcher, so none of it
 * needs locks. Screens read [state].
 */
class GloveRepository(
    private val scope: CoroutineScope,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
) {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val worker = Dispatchers.Default.limitedParallelism(1)

    private val diagnostics = LinkDiagnostics()
    private val simulator = Tg1Simulator(seed = System.currentTimeMillis())
    private var latest: Tg1Frame? = null
    private var connection: ConnectionState = ConnectionState.Disconnected
    private var streamJob: Job? = null
    private var lastError: String? = null

    private val _frames = MutableSharedFlow<Tg1Frame>(extraBufferCapacity = 64)

    /** Every good frame, as it arrives. Used by recognition and calibration capture. */
    val frames: SharedFlow<Tg1Frame> = _frames.asSharedFlow()

    /** Poses the simulator can hold, for the pose pickers. */
    val simulatorPoses: List<SimPose> = simulator.availablePoses + Tg1Simulator.EXTRA_POSES

    private val _state = MutableStateFlow(GloveState(diagnostics = diagnostics.snapshot(clock())))
    val state: StateFlow<GloveState> = _state.asStateFlow()

    init {
        // Refresh a few times a second even when no frames arrive, so the rate drops to 0 and test timers move.
        scope.launch(worker) {
            while (true) {
                delay(REFRESH_MS)
                publish()
            }
        }
    }

    fun connectSimulator() = connect(SimulatorSource(simulator, clock), SourceKind.SIMULATOR.label)

    /**
     * Starts streaming from [source], replacing any current source. A source that fails or ends (for example
     * the HC-05 going out of range) is retried with backoff until [disconnect] is called.
     */
    fun connect(source: GloveSource, name: String) {
        scope.launch(worker) {
            streamJob?.cancel()
            diagnostics.reset()
            latest = null
            lastError = null
            streamJob = scope.launch(worker) { runWithReconnect(source, name) }
        }
    }

    private suspend fun runWithReconnect(source: GloveSource, name: String) {
        var attempt = 0
        while (true) {
            connection = if (attempt == 0) ConnectionState.Connecting(source.kind, name)
            else ConnectionState.Reconnecting(source.kind, name, attempt, lastError ?: "")
            publish()
            try {
                source.lines().collect { line ->
                    if (connection !is ConnectionState.Streaming) {
                        connection = ConnectionState.Streaming(source.kind, name)
                        attempt = 0
                        lastError = null
                    }
                    onLine(line)
                }
                lastError = "Link closed"
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: SecurityException) {
                // Permission was revoked: retrying cannot help.
                lastError = "Bluetooth permission missing"
                connection = ConnectionState.Disconnected
                publish()
                return
            } catch (e: Exception) {
                lastError = e.message ?: e::class.java.simpleName
            }
            attempt++
            delay(minOf(RECONNECT_MAX_MS, RECONNECT_BASE_MS shl minOf(attempt - 1, 4)))
        }
    }

    fun disconnect() {
        scope.launch(worker) {
            streamJob?.cancel()
            streamJob = null
            connection = ConnectionState.Disconnected
            lastError = null
            publish()
        }
    }

    fun setSimulatorConfig(config: SimulatorConfig) = onWorker { simulator.config = config }

    /** Holds the simulator on one pose, or pass null to cycle through all of them. */
    fun setSimulatorPose(id: String?) = onWorker { simulator.fixedPose = simulatorPoses.firstOrNull { it.id == id } }

    fun startDropTest() = onWorker { diagnostics.startTest(clock()) }

    fun stopDropTest() = onWorker { diagnostics.stopTest(clock()) }

    fun clearDropTest() = onWorker { diagnostics.clearTest() }

    private fun onLine(line: String) {
        val result = Tg1Parser.parse(line)
        diagnostics.onLine(result, clock())
        if (result is Tg1ParseResult.Ok) {
            latest = result.frame
            _frames.tryEmit(result.frame)
        }
        publish()
    }

    private fun onWorker(block: () -> Unit) {
        scope.launch(worker) {
            block()
            publish()
        }
    }

    private fun publish() {
        val streamingSim = connection.sourceOrNull == SourceKind.SIMULATOR
        _state.value = GloveState(
            connection = connection,
            latest = latest,
            diagnostics = diagnostics.snapshot(clock()),
            simulatorConfig = simulator.config,
            simulatorPose = if (streamingSim) simulator.currentPose.name else null,
            simulatorFixedPoseId = simulator.fixedPose?.id,
            lastError = lastError,
        )
    }

    private companion object {
        const val REFRESH_MS = 250L
        const val RECONNECT_BASE_MS = 1_000L
        const val RECONNECT_MAX_MS = 8_000L
    }
}
