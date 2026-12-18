package com.talkglove.tg1

import com.talkglove.tg1.Tg1ParseResult.Reason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class LinkDiagnosticsTest {

    private fun frame(seq: Long, uptime: Long = seq * 50, thumb: Int = 293) =
        Tg1ParseResult.Ok(Tg1Frame(seq, uptime, thumb, 290, 290, 290, 290, 0, -1000, 0, 0, 0, 0))

    @Test
    fun `counts lost sequence numbers from gaps`() {
        val d = LinkDiagnostics()
        listOf(0L, 1, 2, 5, 6, 10).forEachIndexed { i, s -> d.onLine(frame(s), i * 50L) }
        val c = d.snapshot(300).session
        assertEquals(6, c.good)
        assertEquals(2 + 3, c.lost)
        assertEquals(11, c.sent)
        assertEquals(5 * 100.0 / 11, c.lossPercent, 1e-9)
    }

    @Test
    fun `a corrupted sequence number does not count as lost frames`() {
        val d = LinkDiagnostics()
        d.onLine(frame(10), 0)
        d.onLine(frame(11), 50)
        d.onLine(frame(91_000, uptime = 12 * 50), 100) // one bad digit; uptime says one frame passed
        d.onLine(frame(13), 150)
        d.onLine(frame(14), 200)
        val c = d.snapshot(250).session
        assertEquals(0, c.lost)
        assertEquals(1, c.seqGlitches)
        assertEquals(0, c.outOfOrder)
        assertEquals(5, c.good)
    }

    @Test
    fun `a real outage backed by uptime still counts as lost`() {
        val d = LinkDiagnostics()
        d.onLine(frame(10), 0)
        d.onLine(frame(110), 5_000) // 100 frames later, uptime advanced 5 s
        val c = d.snapshot(5_000).session
        assertEquals(99, c.lost)
        assertEquals(0, c.seqGlitches)
    }

    @Test
    fun `separates reboots from out-of-order frames`() {
        val d = LinkDiagnostics()
        d.onLine(frame(100, uptime = 5_000), 0)
        d.onLine(frame(100, uptime = 5_000), 50) // duplicate
        d.onLine(frame(0, uptime = 0), 100)      // glove rebooted
        d.onLine(frame(1, uptime = 50), 150)
        val c = d.snapshot(200).session
        assertEquals(1, c.outOfOrder)
        assertEquals(1, c.resets)
        assertEquals(0, c.lost)
    }

    @Test
    fun `counts bad lines by reason and keeps the last error`() {
        val d = LinkDiagnostics()
        d.onLine(Tg1Parser.parse("TG1,1,2"), 0)
        d.onLine(Tg1Parser.parse("garbage"), 10)
        d.onLine(Tg1Parser.parse("TG1,1,2,3"), 20)
        val s = d.snapshot(30)
        assertEquals(3, s.session.bad)
        assertEquals(mapOf(Reason.WRONG_FIELD_COUNT to 2L, Reason.BAD_HEADER to 1L), s.session.badByReason)
        assertEquals(Reason.WRONG_FIELD_COUNT, s.lastError?.reason)
    }

    @Test
    fun `measures rate, gaps and out-of-envelope frames`() {
        val d = LinkDiagnostics(rateWindowMs = 1_000)
        assertNull(d.snapshot(0).msSinceLastFrame)
        for (i in 0 until 20) d.onLine(frame(i.toLong(), thumb = if (i == 3) 50 else 293), i * 50L)
        d.onLine(frame(20), 1_200) // a 250 ms stall
        val s = d.snapshot(1_250)
        assertEquals(1, s.session.outOfEnvelope)
        assertEquals(250, s.session.maxGapMs)
        assertEquals(50, s.msSinceLastFrame)
        // frames received in (250, 1250]: i = 6..19 at 300..950 ms, plus the one at 1200 -> 15
        assertEquals(15.0, s.rateHz, 1e-9)
    }

    @Test
    fun `ten-minute test runs, then freezes its counters`() {
        val d = LinkDiagnostics()
        assertEquals(DropTest.Idle, d.snapshot(0).test)

        // A few frames before the test do not count towards it.
        for (s in 0L until 10) d.onLine(frame(s), s * 50)
        d.startTest(500)

        var seq = 10L
        var t = 500L
        val end = 500 + LinkDiagnostics.DEFAULT_TEST_DURATION_MS
        while (t < end) {
            if (seq % 100 != 50L) d.onLine(frame(seq), t) // drop 1 in 100
            seq++
            t += 50
        }
        val running = d.snapshot(end - 1)
        assertIs<DropTest.Running>(running.test)

        // Frames after the end are ignored by the test but still counted by the session.
        d.onLine(frame(seq), end + 10)
        val done = assertIs<DropTest.Finished>(d.snapshot(end + 20).test)
        assertEquals(LinkDiagnostics.DEFAULT_TEST_DURATION_MS, done.durationMs)
        assertEquals(12_000, done.counters.sent)
        assertEquals(120, done.counters.lost)
        assertEquals(1.0, done.counters.lossPercent, 1e-9)
        assertEquals(10 + 11_880 + 1L, d.snapshot(end + 20).session.good)
    }

    @Test
    fun `stopping a test early keeps the partial result`() {
        val d = LinkDiagnostics()
        d.startTest(0)
        for (s in 0L until 40) d.onLine(frame(s), s * 50)
        d.stopTest(2_000)
        val done = assertIs<DropTest.Finished>(d.snapshot(5_000).test)
        assertEquals(2_000, done.durationMs)
        assertEquals(40, done.counters.good)
        d.clearTest()
        assertEquals(DropTest.Idle, d.snapshot(5_000).test)
    }

    @Test
    fun `reset clears everything`() {
        val d = LinkDiagnostics()
        d.onLine(frame(0), 0)
        d.onLine(frame(5), 50)
        d.reset()
        d.onLine(frame(100), 100) // no gap counted against the previous source
        val s = d.snapshot(100)
        assertEquals(1, s.session.good)
        assertEquals(0, s.session.lost)
    }
}
