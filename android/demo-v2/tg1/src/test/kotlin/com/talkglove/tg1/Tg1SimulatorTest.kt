package com.talkglove.tg1

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class Tg1SimulatorTest {

    private fun run(sim: Tg1Simulator, ticks: Int): List<String?> = List(ticks) { sim.nextLine() }

    @Test
    fun `emits valid in-envelope TG1 frames at 50 ms steps`() {
        val lines = run(Tg1Simulator(seed = 7), 2_000)
        val frames = lines.map { assertIs<Tg1ParseResult.Ok>(Tg1Parser.parse(it!!)).frame }
        frames.forEachIndexed { i, f ->
            assertEquals(i.toLong(), f.sequence)
            assertEquals(i * 50L, f.uptimeMs)
            assertTrue(f.fingersOutOfEnvelope.isEmpty(), "frame $i: ${f.flexCounts}")
            assertTrue(lines[i]!!.length + 2 <= Tg1Protocol.FRAME_BUDGET_BYTES)
        }
    }

    @Test
    fun `bending lowers the counts`() {
        val sim = Tg1Simulator(seed = 3)
        val frames = run(sim, 2_000).map { (Tg1Parser.parse(it!!) as Tg1ParseResult.Ok).frame }
        // Pose 0 is the open hand (t = 0..2.5 s); pose 1 is the fist (t = 3..5.5 s).
        val flat = frames[20]
        val fist = frames[80]
        for (f in Finger.entries) assertTrue(fist.flex(f) < flat.flex(f) - 80, "$f: ${flat.flex(f)} -> ${fist.flex(f)}")
        assertTrue(Finger.entries.all { kotlin.math.abs(flat.flex(it) - FlexEnvelope.FLAT_NOMINAL_COUNTS) < 25 })
    }

    @Test
    fun `is deterministic for a seed`() {
        assertEquals(run(Tg1Simulator(seed = 11), 300), run(Tg1Simulator(seed = 11), 300))
    }

    @Test
    fun `injected drops and bad lines show up in diagnostics`() {
        val sim = Tg1Simulator(seed = 5, config = SimulatorConfig(dropRate = 0.02, badLineRate = 0.01))
        val d = LinkDiagnostics()
        var dropped = 0
        repeat(12_000) { i ->
            val line = sim.nextLine()
            if (line == null) dropped++ else d.onLine(Tg1Parser.parse(line), i * 50L)
        }
        // One clean frame at the end so trailing drops are visible as a sequence gap too.
        sim.config = SimulatorConfig()
        d.onLine(Tg1Parser.parse(sim.nextLine()!!), 600_000)
        val c = d.snapshot(600_050).session
        assertTrue(dropped in 150..330, "dropped=$dropped")
        assertTrue(c.bad in 60..180, "bad=${c.bad}")
        // Every missing sequence number is either a drop or a corrupted line.
        assertEquals(dropped + c.bad, c.lost)
        assertEquals(0, c.outOfOrder)
    }
}
