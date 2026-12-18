package com.talkglove.classifier

import java.util.Locale
import kotlin.math.abs

/** One finger as the best shape wants it versus how it reads now. */
data class FingerCheck(
    /** 0 = thumb .. 4 = little. */
    val finger: Int,
    /** S, H or B from the shape's code. */
    val wanted: Char,
    val bend: Double,
) {
    /** How far this finger is from the shape's level (0 = exact, 1 = opposite). */
    val off: Double get() = abs(bend - levelOf(wanted))
    /** More than a quarter of the way off: the finger to look at. */
    val isOff: Boolean get() = off > OFF_LIMIT

    companion object {
        const val OFF_LIMIT = 0.25
        fun levelOf(c: Char) = when (c) { 'S' -> 0.0; 'H' -> 0.5; else -> 1.0 }
    }
}

/**
 * A plain-language reason for what the recognizer did on one frame, for the "why" view. It only reads
 * a [Recognition]; it changes nothing about recognition.
 */
data class Explanation(
    val headline: String,
    val details: List<String>,
    /** The best shape's fingers, thumb..little. */
    val fingers: List<FingerCheck>,
) {
    companion object {
        private val FINGERS = listOf("thumb", "index", "middle", "ring", "little")
        private fun levelWord(c: Char) = when (c) { 'S' -> "straight"; 'H' -> "half bent"; else -> "bent" }
        private fun shapeName(s: Shape) = when (s) {
            Shape.I_LOVE_YOU -> "I LOVE YOU"; Shape.FIVE -> "5"; Shape.FIST -> "fist"; else -> s.name
        }

        fun of(r: Recognition, cfg: MotionConfig = MotionConfig()): Explanation {
            val m = r.shape
            val fingers = (0 until 5).map { FingerCheck(it, m.best.code[it], r.bend[it]) }
            val details = mutableListOf<String>()
            details += String.format(
                Locale.US, "Closest %s (distance %.2f), then %s (%.2f). Margin %.2f.",
                shapeName(m.best), m.distance, shapeName(m.runnerUp), m.distance + m.margin, m.margin,
            )
            fingers.filter { it.isOff }.forEach {
                details += "${FINGERS[it.finger].replaceFirstChar(Char::uppercase)} should be ${levelWord(it.wanted)} for ${shapeName(m.best)}."
            }
            r.features?.let { f ->
                details += String.format(
                    Locale.US, "Gyro spread x %.0f, y %.0f, z %.0f dps. Nod needs %.0f on %s, wave %.0f on %s.",
                    f.gyroRms[0] / 1000, f.gyroRms[1] / 1000, f.gyroRms[2] / 1000,
                    cfg.nodGyroRmsMdps / 1000, cfg.nodAxis.name.lowercase(Locale.US),
                    cfg.waveGyroRmsMdps / 1000, cfg.waveAxis.name.lowercase(Locale.US),
                )
            }

            val headline = when {
                r.raw != null && r.stable == r.raw -> "${r.raw.label}: held long enough, accepted."
                r.raw != null -> String.format(Locale.US, "%s: holding, %.0f%% of the hold time.", r.raw.label, r.holdProgress * 100)
                m.isFist && (r.motion == Motion.WAVE || r.motion == Motion.MOVING) ->
                    "Fist is moving, but not a nod: neither A nor YES."
                !m.accepted && m.distance > ShapeMatcher.REJECT_DIST ->
                    String.format(Locale.US, "No sign: too far from every shape (%.2f, limit %.1f).", m.distance, ShapeMatcher.REJECT_DIST)
                !m.accepted ->
                    String.format(
                        Locale.US, "No sign: between %s and %s (margin %.2f, needs %.1f).",
                        shapeName(m.best), shapeName(m.runnerUp), m.margin, ShapeMatcher.REJECT_MARGIN,
                    )
                r.motion == Motion.NOD || r.motion == Motion.WAVE ->
                    "No sign: ${shapeName(m.best)} is a still letter, and the hand is ${if (r.motion == Motion.NOD) "nodding" else "waving"}."
                else -> "No sign."
            }
            return Explanation(headline, details, fingers)
        }
    }
}
