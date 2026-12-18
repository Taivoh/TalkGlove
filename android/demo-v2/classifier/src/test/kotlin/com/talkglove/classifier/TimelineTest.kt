package com.talkglove.classifier

import com.talkglove.classifier.eval.Timeline
import com.talkglove.tg1.LabeledFrame
import com.talkglove.tg1.Tg1Frame
import kotlin.test.Test
import kotlin.test.assertEquals

class TimelineTest {
    private val cal = FlexCalibration(List(5) { 300 }, List(5) { 100 }, BendScale.COUNTS)
    private fun still(vararg flex: Int) = Tg1Frame(0, 0, flex[0], flex[1], flex[2], flex[3], flex[4], 0, -1000, 0, 0, 0, 0)

    @Test
    fun `a mislabelled take shows up as a mistake at its start`() {
        val l = List(20) { still(300, 300, 100, 100, 100) } // L
        val v = List(20) { still(100, 300, 300, 100, 100) } // V
        val rows = l.map { LabeledFrame("u", "L", 1, it) } + v.map { LabeledFrame("u", "W", 1, it) } // V labelled W
        val t = Timeline.ofRecording(rows, cal)
        assertEquals(listOf(true, false), t.spans.map { it.correct })
        assertEquals(listOf(20), t.mistakes)
        assertEquals(20, t.nextMistake(0))
        assertEquals(null, t.nextMistake(20))
        assertEquals(listOf(Sign.L, Sign.V), t.commits.map { it.second })
    }

    @Test
    fun `firmware streams replay with few mistakes`() {
        val dir = java.io.File(System.getProperty("talkglove.firmwareSamples") ?: return)
        val tg1 = java.io.File(dir, "wearer1.tg1").takeIf { it.exists() } ?: return
        val log = com.talkglove.classifier.eval.FirmwareLog.parse(tg1.readText(), java.io.File(dir, "wearer1.labels.csv").readText())
        val rows = log.frames.filter { it.sign != "BOOT" }
        val t = Timeline.ofRecording(rows, FlexCalibration.DEFAULT)
        val signSpans = t.spans.size
        assertEquals(45, signSpans)
        assert(t.mistakes.size <= 4) { "${t.mistakes.size} mistakes" }
    }
}
