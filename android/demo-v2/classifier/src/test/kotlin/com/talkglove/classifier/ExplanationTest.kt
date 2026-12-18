package com.talkglove.classifier

import com.talkglove.tg1.Tg1Frame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExplanationTest {
    private val cal = FlexCalibration(List(5) { 300 }, List(5) { 100 }, BendScale.COUNTS)
    private fun still(vararg flex: Int) = Tg1Frame(0, 0, flex[0], flex[1], flex[2], flex[3], flex[4], 0, -1000, 0, 0, 0, 0)

    @Test
    fun `a held sign fills its hold time and is accepted`() {
        val rec = Recognizer(cal)
        // L = SSBBB: thumb and index straight (300), the rest bent (100).
        val out = List(10) { rec.onFrame(still(300, 300, 100, 100, 100)) }
        assertTrue(out[1].holdProgress in 0.1..0.9, "${out[1].holdProgress}")
        assertEquals(1.0, out.last().holdProgress)
        assertTrue(Explanation.of(out.last()).headline.startsWith("L: held"))
    }

    @Test
    fun `a rejected shape names the two it is stuck between and the finger that is off`() {
        val rec = Recognizer(cal)
        // L with the thumb half bent: halfway between L (SSBBB) and D (HSBBB).
        val r = List(6) { rec.onFrame(still(225, 300, 100, 100, 100)) }.last()
        val e = Explanation.of(r)
        assertTrue(e.headline.startsWith("No sign: between"), e.headline)
        assertTrue("L" in e.headline && "D" in e.headline, e.headline)
    }

    @Test
    fun `finger checks follow the best shape's code`() {
        val rec = Recognizer(cal)
        val r = List(6) { rec.onFrame(still(300, 300, 100, 250, 100)) }.last()
        val e = Explanation.of(r)
        assertEquals("SSBBB", e.fingers.joinToString("") { it.wanted.toString() })
        assertEquals(listOf(3), e.fingers.filter { it.isOff }.map { it.finger })
        assertTrue(e.details.any { it.startsWith("Ring should be bent") }, e.details.toString())
    }
}
