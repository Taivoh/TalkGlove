package com.talkglove.classifier.eval

import com.talkglove.classifier.FlexCalibration
import com.talkglove.classifier.Motion
import com.talkglove.classifier.MotionConfig
import com.talkglove.classifier.MotionFeatures
import com.talkglove.classifier.Recognizer
import com.talkglove.classifier.RecognizerParams
import com.talkglove.classifier.Shape
import com.talkglove.classifier.Sign
import com.talkglove.classifier.StableSignFilter
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1Protocol
import java.util.Locale

/**
 * The Rev 2.4 design-document recognizer, for comparison only (the app does not use it).
 *
 * Each finger's calibrated bend n is put in a state with dead zones that keep the previous state:
 * S n <= 0.25, H 0.35..0.65, B n >= 0.75. A still sign matches when all five states equal its code; no
 * state yet means no match. Motion signs use the same shape gates as the document (YES: all five B;
 * HELLO: index..little S; CLEAR: all five S) and the app's own IMU motion rules, so both methods are
 * compared on hand shape only.
 */
class DeadZoneRecognizer(
    private val calibration: FlexCalibration,
    private val smoothFrames: Int = 3,
    params: RecognizerParams = RecognizerParams(stableFrames = 8, stillOpenOrFistFrames = 8),
    private val motionConfig: MotionConfig = MotionConfig(),
) {
    private val history = ArrayDeque<Tg1Frame>()
    private val filter = StableSignFilter(params)
    private val state = arrayOfNulls<Char>(5)

    fun onFrame(frame: Tg1Frame): Sign? {
        history.addLast(frame)
        while (history.size > motionConfig.windowFrames) history.removeFirst()
        val recent = history.takeLast(smoothFrames)
        val n = DoubleArray(5)
        for (f in recent) calibration.normalize(f).forEachIndexed { i, v -> n[i] += v / recent.size }
        for (i in 0 until 5) {
            state[i] = when {
                n[i] <= 0.25 -> 'S'
                n[i] < 0.35 -> state[i]
                n[i] <= 0.65 -> 'H'
                n[i] < 0.75 -> state[i]
                else -> 'B'
            }
        }
        val code = if (state.any { it == null }) null else state.joinToString("")
        val motion = if (history.size >= motionConfig.minFrames) MotionFeatures.of(history).classify(motionConfig) else Motion.STILL
        val raw = decide(code, motion)
        return filter.onRaw(raw).second
    }

    private fun decide(code: String?, motion: Motion): Sign? {
        if (code == null) return null
        return when (motion) {
            Motion.WAVE -> if (code == "SSSSS") Sign.CLEAR else null
            Motion.NOD -> when {
                code == "BBBBB" -> Sign.YES
                code.substring(1) == "SSSS" -> Sign.HELLO
                else -> null
            }
            Motion.MOVING -> if (code.substring(1) == "SSSS") Sign.HELLO else null
            Motion.STILL -> STILL_SIGNS[code]
        }
    }

    private companion object {
        /** Exact codes of the still signs. A plain fist (BBBBB) is not a still sign in Rev 2.4. */
        val STILL_SIGNS: Map<String, Sign> =
            Shape.entries.filter { it != Shape.FIST }.associate { it.code to Sign.forStillShape(it) }
    }
}

/** Runs the same trials through several recognizers and prints the Rev 2.4 requirement metrics. */
object MethodComparison {
    data class Method(val name: String, val newCommitter: (FlexCalibration) -> (Tg1Frame) -> Sign?)

    val METHODS = listOf(
        Method("App: closest shape") { c -> val r = Recognizer(c); { f -> r.onFrame(f).committed } },
        Method("Rev 2.4 as written") { c -> val r = DeadZoneRecognizer(c); { f -> r.onFrame(f) } },
        Method("Rev 2.4 shapes, app timing") { c ->
            val r = DeadZoneRecognizer(c, smoothFrames = 5, params = RecognizerParams()); { f -> r.onFrame(f) }
        },
    )

    /** The first committed sign of each trial, like [Evaluation.run]. */
    fun run(trials: List<Trial>, method: Method): List<TrialResult> = trials.map { t ->
        val commit = method.newCommitter(t.calibration)
        var predicted: Sign? = null
        var latency: Long? = null
        for ((i, f) in t.frames.withIndex()) {
            val c = commit(f) ?: continue
            predicted = c; latency = i * Tg1Protocol.PERIOD_MS; break
        }
        TrialResult(t.user, t.label, predicted?.csvLabel ?: Sign.UNKNOWN_LABEL, latency)
    }

    private val MOTION = setOf(Sign.YES.csvLabel, Sign.HELLO.csvLabel, Sign.CLEAR.csvLabel)
    val PAIRS = listOf("L" to "D", "F" to "B", "F" to "5", "B" to "5")

    fun render(trials: List<Trial>): String = buildString {
        val users = trials.map { it.user }.distinct().size
        append("Same trials for every method: $users simulated wearers, ${trials.size} trials " +
            "(${trials.count { it.label == SimulatedTrials.NOT_A_SIGN }} of them hand shapes that are not signs).\n\n")
        for (m in METHODS) {
            val res = run(trials, m)
            val valid = res.filter { it.label != SimulatedTrials.NOT_A_SIGN }
            val still = valid.filter { it.label !in MOTION }
            val moving = valid.filter { it.label in MOTION }
            val none = res.filter { it.label == SimulatedTrials.NOT_A_SIGN }
            fun pct(n: Int, d: Int) = if (d == 0) "  -  " else String.format(Locale.US, "%5.1f %%", 100.0 * n / d)
            val wrong = valid.count { !it.correct && it.predicted != Sign.UNKNOWN_LABEL }
            val unknown = valid.count { it.predicted == Sign.UNKNOWN_LABEL }
            append("== ${m.name} ==\n")
            append("  R2 still-sign accuracy (>= 85 %):      ${pct(still.count { it.correct }, still.size)}\n")
            append("  R3 motion-sign accuracy:               ${pct(moving.count { it.correct }, moving.size)}\n")
            append("     all 15 signs:                       ${pct(valid.count { it.correct }, valid.size)}\n")
            append("  R4 wrong word shown (<= 5 %):          ${pct(wrong, valid.size)}\n")
            for ((a, b) in PAIRS) {
                val ab = valid.count { it.label == a && it.predicted == b }
                val ba = valid.count { it.label == b && it.predicted == a }
                append(String.format(Locale.US, "     %-2s read as %-2s %3d   %-2s read as %-2s %3d%n", a, b, ab, b, a, ba))
            }
            val wrongPairs = valid.filter { !it.correct && it.predicted != Sign.UNKNOWN_LABEL }.groupingBy { "${it.label}->${it.predicted}" }
                .eachCount().entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key} ${it.value}" }
            append("     all wrong words ($wrong of ${valid.size}): ${wrongPairs.ifEmpty { "none" }}\n")
            append("  R5 UNKNOWN on real signs (<= 15 %):    ${pct(unknown, valid.size)}\n")
            append("  R6 non-signs rejected (>= 80 %):       ${pct(none.count { it.predicted == Sign.UNKNOWN_LABEL }, none.size)}\n")
            val leaks = none.filter { it.predicted != Sign.UNKNOWN_LABEL }.groupingBy { it.predicted }.eachCount()
                .entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key} ${it.value}" }
            if (leaks.isNotEmpty()) append("     non-signs read as: $leaks\n")
            val worst = valid.map { it.label }.distinct().map { l ->
                val r = valid.filter { it.label == l }
                l to r.count { it.correct }.toDouble() / r.size
            }.sortedBy { it.second }.take(4).joinToString(", ") { String.format(Locale.US, "%s %.0f %%", it.first, it.second * 100) }
            append("     weakest signs: $worst\n\n")
        }
    }
}
