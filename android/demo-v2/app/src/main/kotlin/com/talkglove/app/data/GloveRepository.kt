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
    data class Streaming(val source: SourceKind) : ConnectionState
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

    private val _frames = MutableSharedFlow<Tg1Frame>(extraBufferCapacity = 64)

    /** Every good frame, as it arrives. Used by recognition and calibration capture. */
    val frames: SharedFlow<Tg1Frame> = _frames.asSharedFlow()

    /** Poses the simulator can hold, for the pose pickers. */
    val simulatorPoses: List<SimPose> = simulator.availablePoses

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

    fun connect(kind: SourceKind) {
        val source = when (kind) {
            SourceKind.SIMULATOR -> SimulatorSource(simulator, clock)
            SourceKind.HC05 -> return // Milestone 3
        }
        scope.launch(worker) {
            streamJob?.cancel()
            diagnostics.reset()
            latest = null
            connection = ConnectionState.Streaming(kind)
            publish()
            streamJob = scope.launch(worker) {
                source.lines().collect { line -> onLine(line) }
            }
        }
    }

    fun disconnect() {
        scope.launch(worker) {
            streamJob?.cancel()
            streamJob = null
            connection = ConnectionState.Disconnected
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
        val streamingSim = (connection as? ConnectionState.Streaming)?.source == SourceKind.SIMULATOR
        _state.value = GloveState(
            connection = connection,
            latest = latest,
            diagnostics = diagnostics.snapshot(clock()),
            simulatorConfig = simulator.config,
            simulatorPose = if (streamingSim) simulator.currentPose.name else null,
            simulatorFixedPoseId = simulator.fixedPose?.id,
        )
    }

    private companion object {
        const val REFRESH_MS = 250L
    }
}
