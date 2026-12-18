package com.talkglove.classifier

import com.talkglove.classifier.eval.Evaluation
import com.talkglove.classifier.eval.FirmwareLog
import com.talkglove.classifier.eval.Report
import com.talkglove.classifier.eval.Trial
import java.io.File
import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The real firmware (firmware/talkglove_telemetry.ino, built for the virtual Nano in simulation/host)
 * against the app's parser and recognizer. Regenerate the samples with `make samples` there after a
 * firmware change: if field order, units or line endings drift, these tests fail.
 */
class FirmwareSamplesTest {
    private val dir = File(System.getProperty("talkglove.firmwareSamples") ?: "../../../simulation/host/samples")

    private fun logs(): List<FirmwareLog> {
        val files = dir.listFiles { f -> f.name.endsWith(".tg1") }?.sorted().orEmpty()
        assumeTrue("no firmware samples in $dir", files.isNotEmpty())
        return files.map { tg1 ->
            FirmwareLog.parse(tg1.readText(), File(dir, tg1.name.removeSuffix(".tg1") + ".labels.csv").readText(), tg1.name)
        }
    }

    @Test
    fun `every firmware line parses with no gaps`() {
        for (log in logs()) {
            val c = log.diagnostics.session
            assertTrue(log.lines > 1000, "only ${log.lines} lines")
            assertEquals(0L, c.bad, "bad lines: $c")
            assertEquals(0L, c.lost, "lost frames: $c")
            assertEquals(0L, c.outOfOrder + c.seqGlitches + c.resets, "$c")
            assertEquals(log.lines.toLong(), c.good, "$c")
        }
    }

    @Test
    fun `signs from the firmware stream are recognized`() {
        for (log in logs()) {
            val report = Report(Evaluation.run(log.trials()))
            assertTrue(report.accuracy >= 0.90, "accuracy ${report.accuracy}\n${report.render()}")
        }
    }

    @Test
    fun `resistance scale beats raw counts on the real divider`() {
        for (log in logs()) {
            val trials = log.trials()
            val ohms = Report(Evaluation.run(trials)).accuracy
            val counts = Report(Evaluation.run(trials.map { Trial(it.user, it.label, it.frames, it.calibration.copy(scale = BendScale.COUNTS)) })).accuracy
            assertTrue(ohms > counts, "resistance $ohms vs counts $counts")
        }
    }
}
