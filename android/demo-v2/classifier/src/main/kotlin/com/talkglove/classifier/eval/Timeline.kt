package com.talkglove.classifier.eval

import com.talkglove.classifier.FlexCalibration
import com.talkglove.classifier.Recognition
import com.talkglove.classifier.Recognizer
import com.talkglove.classifier.Sign
import com.talkglove.tg1.LabeledFrame
import com.talkglove.tg1.Tg1Csv
import com.talkglove.tg1.Tg1Frame

/** A stretch of frames that a recording labelled as one sign, and what the recognizer made of it. */
data class LabelledSpan(
    val label: String,
    val first: Int,
    val last: Int,
    /** Signs committed inside the span (plus a short grace after it), in order. */
    val committed: List<Sign>,
) {
    /** UNKNOWN spans are right when nothing is committed; sign spans when their sign is. */
    val correct: Boolean
        get() = if (label == Sign.UNKNOWN_LABEL) committed.isEmpty() else committed.any { it.csvLabel == label }
}

/**
 * One recognizer run over a whole recording, frame by frame, for the replay timeline: what was read,
 * held and committed at each moment, and where labelled signs were missed.
 */
class Timeline(
    val frames: List<Tg1Frame>,
    /** Per frame: the recording's label, or null for unlabelled (live) sessions. */
    val labels: List<String?>,
    val recognitions: List<Recognition>,
    val spans: List<LabelledSpan>,
) {
    val size: Int get() = frames.size

    /** Frame indices where a sign was committed, with the sign. */
    val commits: List<Pair<Int, Sign>> = recognitions.mapIndexedNotNull { i, r -> r.committed?.let { i to it } }

    /** Start frames of spans the recognizer got wrong, in order. */
    val mistakes: List<Int> = spans.filterNot { it.correct }.map { it.first }

    fun nextMistake(after: Int): Int? = mistakes.firstOrNull { it > after }
    fun previousMistake(before: Int): Int? = mistakes.lastOrNull { it < before }

    companion object {
        /** Frames allowed after a span for a slow sign to commit (the 1.4 s motion budget is inside the hold). */
        const val GRACE_FRAMES = 4

        /** An unlabelled session, such as the last minutes of a live glove. */
        fun of(frames: List<Tg1Frame>, calibration: FlexCalibration): Timeline = build(frames, List(frames.size) { null }, calibration)

        /**
         * A labelled recording (collect.py or the app's export). Calibration rows are dropped from the
         * timeline; if they exist, the recording's own calibration is used, as in the accuracy report.
         */
        fun ofRecording(rows: List<LabeledFrame>, fallback: FlexCalibration): Timeline {
            val flat = rows.filter { it.sign == Tg1Csv.CAL_FLAT }.map { it.frame }
            val fist = rows.filter { it.sign == Tg1Csv.CAL_FIST }.map { it.frame }
            val cal = if (flat.isNotEmpty() && fist.isNotEmpty()) FlexCalibration.fromCaptures(flat, fist) else fallback
            val kept = rows.filterNot { it.sign.startsWith("CAL_") }
            return build(kept.map { it.frame }, kept.map { it.sign }, cal)
        }

        private fun build(frames: List<Tg1Frame>, labels: List<String?>, cal: FlexCalibration): Timeline {
            val recognizer = Recognizer(cal)
            var prevLabel: String? = null
            val recognitions = frames.mapIndexed { i, f ->
                // Each labelled take starts fresh, as the accuracy report runs each trial on its own.
                if (labels[i] != null && labels[i] != prevLabel) recognizer.reset()
                prevLabel = labels[i]
                recognizer.onFrame(f)
            }
            val spans = mutableListOf<LabelledSpan>()
            var start = 0
            for (i in 1..frames.size) {
                if (i == frames.size || labels[i] != labels[start]) {
                    labels[start]?.takeIf { it != "REST" && it != "BOOT" }?.let { label ->
                        val end = minOf(frames.size - 1, i - 1 + GRACE_FRAMES)
                        val committed = (start..end).mapNotNull { recognitions[it].committed }
                        spans += LabelledSpan(label, start, i - 1, committed)
                    }
                    start = i
                }
            }
            return Timeline(frames, labels, recognitions, spans)
        }
    }
}
