package com.talkglove.classifier

import com.talkglove.classifier.eval.Evaluation
import com.talkglove.classifier.eval.RecordedTrials
import com.talkglove.classifier.eval.Report
import com.talkglove.classifier.eval.SimulatedTrials
import com.talkglove.tg1.LabeledFrame
import com.talkglove.tg1.Tg1Csv
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Regression guard on simulated wearers (random sensor spread, sloppy fingers, gyro offsets, gentle
 * or crosstalky motions). Run ./gradlew :classifier:evaluate for the full table.
 */
class EvaluationTest {
    private val report = Report(Evaluation.run(SimulatedTrials.generate(users = 12, repsPerSign = 3, seed = 7)))

    @Test
    fun `overall accuracy on simulated wearers`() {
        assertTrue(report.accuracy >= 0.90, "overall ${report.accuracy}\n${report.render()}")
    }

    @Test
    fun `motion signs and their still look-alikes stay apart`() {
        for (s in listOf("B", "5", "A", "YES", "HELLO", "CLEAR")) {
            assertTrue(report.accuracyOf(s) >= 0.90, "$s ${report.accuracyOf(s)}\n${report.render()}")
        }
        assertTrue(report.rate("YES", "A") <= 0.03 && report.rate("A", "YES") <= 0.03)
        assertTrue(report.rate("HELLO", "B") <= 0.08 && report.rate("B", "HELLO") <= 0.03)
        assertTrue(report.rate("CLEAR", "HELLO") <= 0.05)
    }

    @Test
    fun `motion signs commit within the 1_4 s latency budget`() {
        for (s in listOf("YES", "HELLO", "CLEAR")) {
            val ms = report.medianLatencyMs(s)!!
            assertTrue(ms <= 1_400, "$s median latency $ms ms")
        }
    }

    @Test
    fun `recorded CSV trials calibrate per user`() {
        // Round-trip simulated trials through the CSV format, as a real recording would arrive.
        val sim = SimulatedTrials.generate(users = 1, repsPerSign = 1, seed = 3)
        val cal = sim.first().calibration
        val rows = buildList {
            add(LabeledFrame("u", Tg1Csv.CAL_FLAT, 1, frameAt(cal.flat)))
            add(LabeledFrame("u", Tg1Csv.CAL_FIST, 1, frameAt(cal.fist)))
            sim.forEachIndexed { i, t -> t.frames.forEach { add(LabeledFrame("u", t.label, i, it)) } }
        }
        val trials = RecordedTrials.fromRows(Tg1Csv.read(Tg1Csv.toCsv(rows)))
        assertEquals(sim.size, trials.size)
        assertEquals(cal, trials.first().calibration)
        assertTrue(Report(Evaluation.run(trials)).accuracy >= 0.8)
    }

    private fun frameAt(flex: List<Int>) =
        com.talkglove.tg1.Tg1Frame(0, 0, flex[0], flex[1], flex[2], flex[3], flex[4], 0, -1000, 0, 0, 0, 0)
}
