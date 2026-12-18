package com.talkglove.tg1

/** Link-quality counters for one span of time (the whole session, or one 10-minute test). */
data class LinkCounters(
    /** Lines that parsed as valid TG1 frames. */
    val good: Long = 0,
    /** Lines that did not parse (any [Tg1ParseResult.Reason]). */
    val bad: Long = 0,
    /** Sequence numbers skipped between consecutive good frames. */
    val lost: Long = 0,
    /** Good frames whose sequence did not advance, without the glove having rebooted. */
    val outOfOrder: Long = 0,
    /** Times the glove restarted (sequence and uptime both went backwards). */
    val resets: Long = 0,
    /** Good frames with at least one flex channel outside 72-384 counts. */
    val outOfEnvelope: Long = 0,
    /** Longest time between two good frames, as received by the phone. */
    val maxGapMs: Long = 0,
    /**
     * Sequence jumps that the glove's uptime does not back up (e.g. one corrupted digit). These are
     * not counted as lost, so a single bad number cannot inflate the drop count.
     */
    val seqGlitches: Long = 0,
    val badByReason: Map<Tg1ParseResult.Reason, Long> = emptyMap(),
) {
    /** Frames the glove sent while we were listening: received + lost. */
    val sent: Long get() = good + lost

    /** Lost sequence numbers as a percentage of frames sent. */
    val lossPercent: Double get() = if (sent == 0L) 0.0 else lost * 100.0 / sent
}

sealed interface DropTest {
    data object Idle : DropTest
    data class Running(val elapsedMs: Long, val durationMs: Long, val counters: LinkCounters) : DropTest
    data class Finished(val durationMs: Long, val counters: LinkCounters) : DropTest
}

data class DiagnosticsSnapshot(
    val session: LinkCounters,
    val test: DropTest,
    /** Good frames per second, averaged over the rate window. Target: 20 Hz. */
    val rateHz: Double,
    /** Time since the last good frame, or null before the first one. */
    val msSinceLastFrame: Long?,
    val lastError: Tg1ParseResult.Error?,
)

/**
 * Tracks frame rate, parse errors and sequence drops for the Raw Sensor Monitor, plus a fixed-length
 * drop test (10 minutes by default, the length of the phone-link test in the design doc).
 *
 * Pure Kotlin and clock-free: every call passes the receive time in ms, so tests can drive it with
 * synthetic time. Not thread-safe; call it from one thread or coroutine.
 */
class LinkDiagnostics(
    val testDurationMs: Long = DEFAULT_TEST_DURATION_MS,
    private val rateWindowMs: Long = DEFAULT_RATE_WINDOW_MS,
) {
    private val session = Accumulator()
    private var test: Accumulator? = null
    private var testStartMs = 0L
    private var testEndMs: Long? = null

    private var prevSeq: Long? = null
    private var prevUptime = 0L
    private var lastGoodAtMs: Long? = null
    private var lastError: Tg1ParseResult.Error? = null
    private val recentGood = ArrayDeque<Long>()

    fun onLine(result: Tg1ParseResult, nowMs: Long) {
        finishTestIfDue(nowMs)
        val activeTest = test.takeIf { testEndMs == null }
        when (result) {
            is Tg1ParseResult.Error -> {
                lastError = result
                session.addBad(result.reason)
                activeTest?.addBad(result.reason)
            }
            is Tg1ParseResult.Ok -> onFrame(result.frame, nowMs, activeTest)
        }
    }

    private fun onFrame(frame: Tg1Frame, nowMs: Long, activeTest: Accumulator?) {
        var lost = 0L
        var outOfOrder = false
        var reset = false
        var glitch = false
        var nextSeq = frame.sequence
        val prev = prevSeq
        if (prev != null) {
            when {
                frame.sequence > prev -> {
                    val jump = frame.sequence - prev
                    // The glove's own clock says how many 50 ms frames really passed.
                    val byUptime = (frame.uptimeMs - prevUptime).toDouble() / Tg1Protocol.PERIOD_MS
                    if (jump > 1 && !(byUptime >= jump * 0.5 && byUptime <= jump * 1.5 + 2)) {
                        glitch = true
                        nextSeq = prev + maxOf(1L, kotlin.math.round(byUptime).toLong())
                    } else {
                        lost = jump - 1
                    }
                }
                frame.uptimeMs < prevUptime -> reset = true
                else -> outOfOrder = true
            }
        }
        prevSeq = nextSeq
        prevUptime = frame.uptimeMs

        val gap = lastGoodAtMs?.let { nowMs - it } ?: 0L
        lastGoodAtMs = nowMs
        val outOfEnvelope = frame.fingersOutOfEnvelope.isNotEmpty()

        session.addGood(lost, outOfOrder, reset, outOfEnvelope, gap, glitch)
        // The first frame of a test has no in-test predecessor, so its gap and loss belong to the session only.
        activeTest?.let {
            if (it.good == 0L) it.addGood(0, false, false, outOfEnvelope, 0, false)
            else it.addGood(lost, outOfOrder, reset, outOfEnvelope, gap, glitch)
        }

        recentGood.addLast(nowMs)
        trimRate(nowMs)
    }

    fun startTest(nowMs: Long) {
        test = Accumulator()
        testStartMs = nowMs
        testEndMs = null
    }

    /** Stops a running test early and keeps what it measured. */
    fun stopTest(nowMs: Long) {
        if (test != null && testEndMs == null) testEndMs = nowMs
    }

    fun clearTest() {
        test = null
        testEndMs = null
    }

    /** Clears all counters, e.g. when switching data source. */
    fun reset() {
        session.clear()
        clearTest()
        prevSeq = null
        prevUptime = 0
        lastGoodAtMs = null
        lastError = null
        recentGood.clear()
    }

    fun snapshot(nowMs: Long): DiagnosticsSnapshot {
        finishTestIfDue(nowMs)
        trimRate(nowMs)
        val t = test
        val end = testEndMs
        val testState = when {
            t == null -> DropTest.Idle
            end != null -> DropTest.Finished(end - testStartMs, t.toCounters())
            else -> DropTest.Running(nowMs - testStartMs, testDurationMs, t.toCounters())
        }
        return DiagnosticsSnapshot(
            session = session.toCounters(),
            test = testState,
            rateHz = recentGood.size * 1000.0 / rateWindowMs,
            msSinceLastFrame = lastGoodAtMs?.let { nowMs - it },
            lastError = lastError,
        )
    }

    private fun finishTestIfDue(nowMs: Long) {
        if (test != null && testEndMs == null && nowMs - testStartMs >= testDurationMs) {
            testEndMs = testStartMs + testDurationMs
        }
    }

    private fun trimRate(nowMs: Long) {
        while (recentGood.isNotEmpty() && nowMs - recentGood.first() >= rateWindowMs) recentGood.removeFirst()
    }

    private class Accumulator {
        var good = 0L
        var bad = 0L
        var lost = 0L
        var outOfOrder = 0L
        var resets = 0L
        var outOfEnvelope = 0L
        var maxGapMs = 0L
        var seqGlitches = 0L
        val badByReason = mutableMapOf<Tg1ParseResult.Reason, Long>()

        fun addBad(reason: Tg1ParseResult.Reason) {
            bad++
            badByReason[reason] = (badByReason[reason] ?: 0L) + 1
        }

        fun addGood(lost: Long, outOfOrder: Boolean, reset: Boolean, outOfEnvelope: Boolean, gapMs: Long, glitch: Boolean) {
            good++
            if (glitch) seqGlitches++
            this.lost += lost
            if (outOfOrder) this.outOfOrder++
            if (reset) resets++
            if (outOfEnvelope) this.outOfEnvelope++
            if (gapMs > maxGapMs) maxGapMs = gapMs
        }

        fun clear() {
            good = 0; bad = 0; lost = 0; outOfOrder = 0; resets = 0; outOfEnvelope = 0; maxGapMs = 0; seqGlitches = 0
            badByReason.clear()
        }

        fun toCounters() = LinkCounters(good, bad, lost, outOfOrder, resets, outOfEnvelope, maxGapMs, seqGlitches, badByReason.toMap())
    }

    companion object {
        const val DEFAULT_TEST_DURATION_MS = 10 * 60 * 1000L
        const val DEFAULT_RATE_WINDOW_MS = 5_000L
    }
}
