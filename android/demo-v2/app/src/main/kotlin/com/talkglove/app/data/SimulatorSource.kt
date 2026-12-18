package com.talkglove.app.data

import android.os.SystemClock
import com.talkglove.tg1.Tg1Protocol
import com.talkglove.tg1.Tg1Simulator
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive

/** Built-in TG1 simulator, paced in real time at one line per 50 ms (20 Hz). */
class SimulatorSource(
    private val simulator: Tg1Simulator,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
) : GloveSource {
    override val kind = SourceKind.SIMULATOR

    override fun lines(): Flow<String> = flow {
        var nextTick = clock()
        while (currentCoroutineContext().isActive) {
            simulator.nextLine()?.let { emit(it) }
            // Fixed schedule, so the average rate stays at 20 Hz even if one tick runs late.
            nextTick += Tg1Protocol.PERIOD_MS
            delay((nextTick - clock()).coerceAtLeast(0))
        }
    }
}
