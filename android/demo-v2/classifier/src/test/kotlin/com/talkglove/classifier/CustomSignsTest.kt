package com.talkglove.classifier

import com.talkglove.tg1.Tg1Frame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CustomSignsTest {
    private val cal = FlexCalibration(List(5) { 300 }, List(5) { 100 }, BendScale.COUNTS)
    private fun still(vararg flex: Int) = Tg1Frame(0, 0, flex[0], flex[1], flex[2], flex[3], flex[4], 0, -1000, 0, 0, 0, 0)
    // Index and little straight, the rest bent: not one of the built-in shapes.
    private val horns = CustomSign("rock", listOf(1.0, 0.0, 1.0, 1.0, 0.0))

    private fun run(frame: Tg1Frame, n: Int, layer: CustomSignLayer): List<Pair<Recognition, CustomReading>> {
        val rec = Recognizer(cal)
        return List(n) { rec.onFrame(frame).let { it to layer.onRecognition(it) } }
    }

    @Test
    fun `a recorded shape is read and committed once`() {
        val out = run(still(100, 300, 100, 100, 300), 20, CustomSignLayer(listOf(horns)))
        assertEquals(listOf(horns), out.mapNotNull { it.second.committed })
    }

    @Test
    fun `built-in signs are left alone when they match better`() {
        val out = run(still(300, 300, 100, 100, 100), 20, CustomSignLayer(listOf(horns))) // L
        assertTrue(out.all { it.second.raw == null })
        assertEquals(listOf(Sign.L), out.mapNotNull { it.first.committed })
    }

    @Test
    fun `a moving hand never reads as a custom sign`() {
        val layer = CustomSignLayer(listOf(horns))
        val rec = Recognizer(cal)
        val out = List(30) { i ->
            val gx = (120_000 * kotlin.math.sin(2 * Math.PI * i / 20)).toInt()
            layer.onRecognition(rec.onFrame(Tg1Frame(i.toLong(), i * 50L, 100, 300, 100, 100, 300, 0, -1000, 0, gx, 0, 0)))
        }
        assertNull(out.mapNotNull { it.committed }.firstOrNull())
    }

    @Test
    fun `clashes name the built-in shapes a recording is close to`() {
        assertEquals(Shape.L, CustomSignLayer.clashes(listOf(0.0, 0.0, 1.0, 1.0, 0.8)).first().first)
        assertTrue(CustomSignLayer.clashes(horns.levels).none { it.second < 0.5 })
    }

    @Test
    fun `record on the simulator then read it back`() {
        val sim = com.talkglove.tg1.Tg1Simulator(seed = 5)
        val hand = com.talkglove.tg1.SimHand.NOMINAL
        val calibration = FlexCalibration(hand.flat, hand.fist)
        sim.fixedPose = com.talkglove.tg1.Tg1Simulator.EXTRA_POSES.first { it.id == "ROCK" }
        fun frames(n: Int) = List(n) { generateSequence { sim.nextLine() }.first().let { com.talkglove.tg1.Tg1Parser.parse(it) as com.talkglove.tg1.Tg1ParseResult.Ok }.frame }
        val recorded = frames(40)
        val levels = (0 until 5).map { f -> recorded.map { calibration.normalize(it)[f] }.average() }
        assertTrue(CustomSignLayer.clashes(levels).none { it.second < 0.6 }, CustomSignLayer.clashes(levels).toString())
        val layer = CustomSignLayer(listOf(CustomSign("rock", levels)))
        val rec = Recognizer(calibration)
        val committed = frames(40).mapNotNull { layer.onRecognition(rec.onFrame(it)).committed?.word }
        assertEquals(listOf("rock"), committed)
    }
}
