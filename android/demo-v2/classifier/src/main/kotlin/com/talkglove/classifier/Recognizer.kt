package com.talkglove.classifier

import com.talkglove.tg1.Tg1Frame

data class RecognizerParams(
    /** Frames averaged for the hand shape (5 = 250 ms), to smooth sensor noise. */
    val shapeAverageFrames: Int = 5,
    /** Frames a sign must hold before it counts (6 = 300 ms). */
    val stableFrames: Int = 6,
    /**
     * Longer hold for still B, 5 and A (14 = 700 ms). These are the same shapes that HELLO, CLEAR and YES
     * start from, so the recognizer waits for the motion to show before naming the still sign.
     */
    val stillOpenOrFistFrames: Int = 14,
)

data class Recognition(
    /** This frame's reading, or null for UNKNOWN. */
    val raw: Sign?,
    /** The sign held long enough to count, or null. */
    val stable: Sign?,
    /** Set on the one frame where a new sign is accepted; use it for the transcript and speech. */
    val committed: Sign?,
    val shape: ShapeMatch,
    val motion: Motion,
    /** Averaged bend per finger, 0 = flat, 1 = bent. */
    val bend: DoubleArray,
    /** The IMU numbers behind [motion], or null until the window has enough frames. */
    val features: MotionFeatures? = null,
    /** How far [raw] is through its hold time, 0..1 (1 once it is [stable]). */
    val holdProgress: Double = 0.0,
)

/**
 * Turns TG1 frames into signs: calibrated bend -> nearest shape with a reject path -> IMU motion rules
 * for YES, HELLO and CLEAR -> a stability filter, so each sign is committed once.
 *
 * Pure Kotlin. Not thread-safe; feed it from one coroutine.
 */
class Recognizer(
    var calibration: FlexCalibration = FlexCalibration.DEFAULT,
    private val motionConfig: MotionConfig = MotionConfig(),
    private val params: RecognizerParams = RecognizerParams(),
) {
    private val history = ArrayDeque<Tg1Frame>()
    private val filter = StableSignFilter(params)

    fun reset() {
        history.clear()
        filter.reset()
    }

    fun onFrame(frame: Tg1Frame): Recognition {
        history.addLast(frame)
        while (history.size > motionConfig.windowFrames) history.removeFirst()

        val recent = history.takeLast(params.shapeAverageFrames)
        val bend = DoubleArray(5)
        for (f in recent) calibration.normalize(f).forEachIndexed { i, v -> bend[i] += v / recent.size }

        val shape = ShapeMatcher.match(bend)
        val features = if (history.size >= motionConfig.minFrames) MotionFeatures.of(history) else null
        val motion = features?.classify(motionConfig) ?: Motion.STILL
        val raw = decide(shape, motion)
        val (stable, committed) = filter.onRaw(raw)
        return Recognition(raw, stable, committed, shape, motion, bend, features, filter.progress)
    }

    private fun decide(shape: ShapeMatch, motion: Motion): Sign? = when {
        // B vs 5 vs HELLO vs CLEAR: open hand, told apart by motion, then by thumb when still.
        shape.isOpenHand -> when (motion) {
            Motion.WAVE -> Sign.CLEAR
            Motion.NOD, Motion.MOVING -> Sign.HELLO
            Motion.STILL -> if (shape.accepted) Sign.forStillShape(shape.best) else null
        }
        // A vs YES: fist, told apart by a nod.
        shape.isFist -> when (motion) {
            Motion.NOD -> Sign.YES
            Motion.STILL -> if (shape.accepted) Sign.forStillShape(shape.best) else null
            Motion.WAVE, Motion.MOVING -> null
        }
        !shape.accepted -> null
        // Other letters are static: a strong nod or wave means the hand is not holding a sign.
        motion == Motion.NOD || motion == Motion.WAVE -> null
        else -> Sign.forStillShape(shape.best)
    }
}

/** Commits a sign once after it has been held long enough; the same sign again needs a break in between. */
internal class StableSignFilter(private val params: RecognizerParams) {
    private var candidate: Sign? = null
    private var count = 0
    private var stable: Sign? = null
    private var lastCommitted: Sign? = null
    private var needed = params.stableFrames

    /** How far the current candidate is through its hold time, 0..1. */
    val progress: Double get() = if (candidate == null) 0.0 else (count.toDouble() / needed).coerceAtMost(1.0)

    fun reset() {
        candidate = null; count = 0; stable = null; lastCommitted = null
    }

    fun onRaw(raw: Sign?): Pair<Sign?, Sign?> {
        if (raw == candidate) count++ else { candidate = raw; count = 1 }
        needed = if (raw in SLOW) params.stillOpenOrFistFrames else params.stableFrames
        var committed: Sign? = null
        if (count >= needed && stable != candidate) {
            stable = candidate
            if (stable == null) {
                lastCommitted = null
            } else if (stable != lastCommitted) {
                committed = stable
                lastCommitted = stable
            }
        }
        return stable to committed
    }

    private companion object {
        /**
         * B, 5 and A wait for motion to show. HELLO waits too: a wave that starts slowly first looks like
         * general movement, and CLEAR only wins once the wave axis dominates.
         */
        val SLOW = setOf(Sign.B, Sign.FIVE, Sign.A, Sign.HELLO)
    }
}
