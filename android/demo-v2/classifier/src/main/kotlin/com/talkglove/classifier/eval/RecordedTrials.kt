package com.talkglove.classifier.eval

import com.talkglove.classifier.FlexCalibration
import com.talkglove.tg1.LabeledFrame
import com.talkglove.tg1.Tg1Csv

/**
 * Turns CSV recordings (tools/collect.py or the app's Calibrate export) into trials: each user is
 * calibrated from their own CAL_FLAT and CAL_FIST rows, as tools/recognize.py does, and every
 * (user, sign, rep) becomes one trial.
 */
object RecordedTrials {
    fun fromRows(rows: List<LabeledFrame>): List<Trial> {
        val byUser = rows.groupBy { it.user }
        return byUser.flatMap { (user, userRows) ->
            val flat = userRows.filter { it.sign == Tg1Csv.CAL_FLAT }.map { it.frame }
            val fist = userRows.filter { it.sign == Tg1Csv.CAL_FIST }.map { it.frame }
            require(flat.isNotEmpty() && fist.isNotEmpty()) { "user $user: record CAL_FLAT and CAL_FIST first" }
            val cal = FlexCalibration.fromCaptures(flat, fist)
            userRows.filter { !it.sign.startsWith("CAL_") }
                .groupBy { it.sign to it.rep }
                .map { (key, r) -> Trial(user, key.first, r.map { it.frame }, cal) }
        }
    }
}
