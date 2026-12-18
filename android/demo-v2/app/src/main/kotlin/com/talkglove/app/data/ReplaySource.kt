package com.talkglove.app.data

import android.os.SystemClock
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1Protocol
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive

/**
 * Plays back a recorded CSV (the Calibrate export or tools/collect.py) as if the glove were live, at
 * 20 Hz, looping. Sequence numbers and uptime are renumbered so the gaps between recorded reps do not
 * show up as lost frames.
 */
class ReplaySource(
    private val frames: List<Tg1Frame>,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
) : GloveSource {
    override val kind = SourceKind.REPLAY

    init {
        require(frames.isNotEmpty()) { "the recording has no frames" }
    }

    override fun lines(): Flow<String> = flow {
        var seq = 0L
        var nextTick = clock()
        while (currentCoroutineContext().isActive) {
            for (f in frames) {
                emit(f.copy(sequence = seq, uptimeMs = seq * Tg1Protocol.PERIOD_MS).toLine())
                seq++
                nextTick += Tg1Protocol.PERIOD_MS
                delay((nextTick - clock()).coerceAtLeast(0))
            }
        }
    }
}
