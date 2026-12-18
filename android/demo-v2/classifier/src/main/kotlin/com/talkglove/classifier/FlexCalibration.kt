package com.talkglove.classifier

import com.talkglove.tg1.Finger
import com.talkglove.tg1.FlexEnvelope
import com.talkglove.tg1.Tg1Frame
import kotlin.math.roundToInt

/**
 * Per-finger calibration in raw ADC counts (thumb..little). On the 5 V divider, [flat] is the HIGH end
 * and [fist] the LOW end. Counts are ratiometric to AVCC, so they are stored as counts, not volts.
 */
data class FlexCalibration(val flat: List<Int>, val fist: List<Int>) {
    init {
        require(flat.size == 5 && fist.size == 5) { "need 5 flat and 5 fist values" }
    }

    /** 0 = flat, 1 = fully bent, per finger, clamped. Bending lowers the count. */
    fun normalize(frame: Tg1Frame): DoubleArray = DoubleArray(5) { f ->
        val span = (flat[f] - fist[f]).toDouble()
        if (span <= 0.0) 0.0 else ((flat[f] - frame.flex(Finger.entries[f])) / span).coerceIn(0.0, 1.0)
    }

    /** Problems that make this calibration unusable or suspicious, per finger. Empty means fine. */
    fun issues(): List<CalibrationIssue> = Finger.entries.flatMap { finger ->
        val f = finger.ordinal
        buildList {
            val span = flat[f] - fist[f]
            if (span < MIN_SPAN_COUNTS) add(CalibrationIssue(finger, "flat to fist is only $span counts (need $MIN_SPAN_COUNTS)", fatal = true))
            if (!FlexEnvelope.contains(flat[f])) add(CalibrationIssue(finger, "flat ${flat[f]} is outside ${FlexEnvelope.MIN_COUNTS}-${FlexEnvelope.MAX_COUNTS}", fatal = false))
            if (!FlexEnvelope.contains(fist[f])) add(CalibrationIssue(finger, "fist ${fist[f]} is outside ${FlexEnvelope.MIN_COUNTS}-${FlexEnvelope.MAX_COUNTS}", fatal = false))
        }
    }

    val isUsable: Boolean get() = issues().none { it.fatal }

    companion object {
        /** A finger must drop at least this many counts from flat to fist to be usable. */
        const val MIN_SPAN_COUNTS = 40

        /** Used until someone records Flat and Fist: the nominal 293 flat and the 72-count bent end. */
        val DEFAULT = FlexCalibration(
            flat = List(5) { FlexEnvelope.FLAT_NOMINAL_COUNTS },
            fist = List(5) { FlexEnvelope.MIN_COUNTS },
        )

        /** Mean counts per finger over the captured frames. */
        fun meanCounts(frames: List<Tg1Frame>): List<Int> {
            require(frames.isNotEmpty()) { "no frames captured" }
            return Finger.entries.map { finger -> frames.map { it.flex(finger) }.average().roundToInt() }
        }

        fun fromCaptures(flatFrames: List<Tg1Frame>, fistFrames: List<Tg1Frame>) =
            FlexCalibration(meanCounts(flatFrames), meanCounts(fistFrames))
    }
}

data class CalibrationIssue(val finger: Finger, val message: String, val fatal: Boolean)
