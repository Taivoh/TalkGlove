package com.talkglove.classifier

import kotlin.math.abs

data class ShapeMatch(
    val best: Shape,
    /** L1 distance from the normalized hand to [best]'s code (0 = perfect, 5 = opposite). */
    val distance: Double,
    val runnerUp: Shape,
    /** runner-up distance minus best distance. */
    val margin: Double,
    /** False when the reject path applies (too far from any shape, or too close between two). */
    val accepted: Boolean,
    /** Index to little are straight, whatever the thumb does (B, 5, HELLO, CLEAR). */
    val isOpenHand: Boolean,
    /** Index to little are bent, whatever the thumb does (A, plain fist, YES). */
    val isFist: Boolean,
) {
    /** 1 at a perfect match, falling to 0 at the reject distance. */
    val confidence: Double get() = (1.0 - distance / ShapeMatcher.REJECT_DIST).coerceIn(0.0, 1.0)
}

/** Nearest-template matcher, the same rule as tools/recognize.py, with a plain fist added as a shape. */
object ShapeMatcher {
    /** Same thresholds as tools/recognize.py and SIGN_VOCABULARY.md. */
    const val REJECT_DIST = 1.0
    const val REJECT_MARGIN = 0.3

    /**
     * How far the four fingers (thumb excluded) may be from all-straight or all-bent to count as an open
     * hand or a fist. Below 0.5 so that F (index half bent) is not an open hand.
     */
    const val FAMILY_DIST = 0.4

    fun match(normalized: DoubleArray): ShapeMatch {
        require(normalized.size == 5)
        val ranked = Shape.entries
            .map { shape -> shape to (0 until 5).sumOf { abs(normalized[it] - shape.levels[it]) } }
            .sortedBy { it.second }
        val (best, d1) = ranked[0]
        val (second, d2) = ranked[1]
        val margin = d2 - d1
        val fingers = (1 until 5)
        return ShapeMatch(
            best, d1, second, margin,
            accepted = d1 <= REJECT_DIST && margin >= REJECT_MARGIN,
            isOpenHand = fingers.sumOf { normalized[it] } <= FAMILY_DIST,
            isFist = fingers.sumOf { 1.0 - normalized[it] } <= FAMILY_DIST,
        )
    }
}
