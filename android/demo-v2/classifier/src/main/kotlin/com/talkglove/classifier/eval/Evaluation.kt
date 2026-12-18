package com.talkglove.classifier.eval

import com.talkglove.classifier.FlexCalibration
import com.talkglove.classifier.Recognizer
import com.talkglove.classifier.Sign
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1Protocol
import java.util.Locale

/** One recorded or simulated attempt at a sign. [label] uses CSV spelling (see [Sign.csvLabel]). */
class Trial(val user: String, val label: String, val frames: List<Tg1Frame>, val calibration: FlexCalibration)

/** What the recognizer said for one trial, and how long after the trial started. */
data class TrialResult(val user: String, val label: String, val predicted: String, val latencyMs: Long?) {
    val correct: Boolean get() = label == predicted
}

object Evaluation {
    /**
     * Runs each trial through a fresh [Recognizer] and takes the FIRST sign it commits, because that is
     * what the listener hears. A trial with no committed sign is UNKNOWN.
     */
    fun run(trials: List<Trial>, newRecognizer: (FlexCalibration) -> Recognizer = { Recognizer(it) }): List<TrialResult> =
        trials.map { t ->
            val r = newRecognizer(t.calibration)
            var predicted: Sign? = null
            var latency: Long? = null
            for ((i, f) in t.frames.withIndex()) {
                val c = r.onFrame(f).committed ?: continue
                predicted = c
                latency = i * Tg1Protocol.PERIOD_MS
                break
            }
            TrialResult(t.user, t.label, predicted?.csvLabel ?: Sign.UNKNOWN_LABEL, latency)
        }
}

/** Confusion matrix and per-sign accuracy, printed in the same spirit as tools/recognize.py. */
class Report(val results: List<TrialResult>) {
    val accuracy: Double get() = if (results.isEmpty()) 0.0 else results.count { it.correct }.toDouble() / results.size

    fun accuracyOf(label: String): Double {
        val r = results.filter { it.label == label }
        return if (r.isEmpty()) Double.NaN else r.count { it.correct }.toDouble() / r.size
    }

    /** How often [label] trials came out as [predicted]. */
    fun rate(label: String, predicted: String): Double {
        val r = results.filter { it.label == label }
        return if (r.isEmpty()) 0.0 else r.count { it.predicted == predicted }.toDouble() / r.size
    }

    /** Median latency (ms) from trial start to the correct sign being committed. */
    fun medianLatencyMs(label: String): Long? =
        results.filter { it.label == label && it.correct }.mapNotNull { it.latencyMs }.sorted().let { if (it.isEmpty()) null else it[it.size / 2] }

    fun render(): String = buildString {
        val labels = results.map { it.label }.distinct().sortedBy(::order)
        val predicted = (labels + results.map { it.predicted }).distinct().sortedBy(::order)
        val w = maxOf(8, (labels + predicted).maxOf { it.length } + 1)
        append("true \\\\ predicted".padEnd(w))
        predicted.forEach { append(it.padStart(w)) }
        append('\n')
        for (l in labels) {
            append(l.padEnd(w))
            for (p in predicted) {
                val n = results.count { it.label == l && it.predicted == p }
                append((if (n == 0) "." else n.toString()).padStart(w))
            }
            append('\n')
        }
        append('\n')
        for (l in labels) {
            val n = results.count { it.label == l }
            val lat = medianLatencyMs(l)?.let { "  median ${it} ms to commit" } ?: ""
            append(String.format(Locale.US, "%-10s %5.1f %% correct  (%d trials)%s%n", l, accuracyOf(l) * 100, n, lat))
        }
        append(String.format(Locale.US, "%nOverall    %5.1f %% correct  (%d trials)%n", accuracy * 100, results.size))
        append("\nAt-risk pairs:\n")
        for ((a, b) in AT_RISK) {
            if (results.none { it.label == a || it.label == b }) continue
            append(String.format(Locale.US, "  %-6s read as %-6s %5.1f %%   %-6s read as %-6s %5.1f %%%n", a, b, rate(a, b) * 100, b, a, rate(b, a) * 100))
        }
    }

    private fun order(label: String): Int = Sign.fromCsvLabel(label)?.ordinal ?: if (label == Sign.UNKNOWN_LABEL) 100 else 50

    companion object {
        /** Confusions the project expects to be hardest (thumb position and IMU motion). */
        val AT_RISK = listOf(
            "B" to "5", "B" to "HELLO", "5" to "HELLO", "5" to "CLEAR", "HELLO" to "CLEAR", "A" to "YES",
            // L (SSBBB) and D (HSBBB) differ only by a half-bent thumb.
            "L" to "D",
        )
    }
}
