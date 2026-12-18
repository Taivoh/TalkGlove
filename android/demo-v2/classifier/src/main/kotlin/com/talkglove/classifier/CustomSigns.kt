package com.talkglove.classifier

import kotlin.math.abs

/** A hand shape someone recorded and named. [levels] is the bend per finger, thumb..little, 0..1. */
data class CustomSign(val word: String, val levels: List<Double>) {
    init { require(levels.size == 5) }

    fun distance(bend: DoubleArray): Double = (0 until 5).sumOf { abs(bend[it] - levels[it]) }

    val token: Token get() = Token(word, word, letter = false)
}

/** What [CustomSignLayer] made of one frame. */
data class CustomReading(
    /** The custom sign this frame reads as, or null. */
    val raw: CustomSign?,
    /** Set on the one frame where it is accepted. */
    val committed: CustomSign?,
)

/**
 * Recorded custom signs on top of the built-in recognizer, without changing it: a still hand that is
 * clearly nearer a recorded shape than any built-in shape reads as that custom sign, held 300 ms to
 * count, once until the hand changes. The app drops built-in commits while a custom sign is read.
 */
class CustomSignLayer(var signs: List<CustomSign> = emptyList()) {
    private var candidate: CustomSign? = null
    private var count = 0
    private var last: CustomSign? = null

    fun reset() { candidate = null; count = 0; last = null }

    fun onRecognition(r: Recognition): CustomReading {
        val best = signs.minByOrNull { it.distance(r.bend) }
        val d = best?.distance(r.bend) ?: Double.MAX_VALUE
        val raw = best?.takeIf {
            r.features != null && r.motion == Motion.STILL && d <= ACCEPT_DIST && d + CLEARANCE <= r.shape.distance && nearestOtherCustom(it, r.bend) - d >= ShapeMatcher.REJECT_MARGIN
        }
        if (raw == candidate) count++ else { candidate = raw; count = 1 }
        var committed: CustomSign? = null
        if (raw == null && count >= HOLD_FRAMES) last = null
        if (raw != null && count >= HOLD_FRAMES && raw != last) { committed = raw; last = raw }
        return CustomReading(raw, committed)
    }

    private fun nearestOtherCustom(sign: CustomSign, bend: DoubleArray): Double =
        signs.filter { it !== sign }.minOfOrNull { it.distance(bend) } ?: Double.MAX_VALUE

    companion object {
        /** A custom sign must be this close (L1 over 5 fingers) to be read. */
        const val ACCEPT_DIST = 0.6
        /** ...and this much closer than the nearest built-in shape. */
        const val CLEARANCE = 0.2
        const val HOLD_FRAMES = 6

        /** Built-in shapes a new recording would be confused with, nearest first (L1 under 1.0). */
        fun clashes(levels: List<Double>): List<Pair<Shape, Double>> =
            Shape.entries.map { s -> s to (0 until 5).sumOf { abs(levels[it] - s.levels[it]) } }
                .filter { it.second < 1.0 }.sortedBy { it.second }
    }
}
