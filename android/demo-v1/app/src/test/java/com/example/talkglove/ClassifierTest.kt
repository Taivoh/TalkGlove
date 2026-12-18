package com.example.talkglove

import org.junit.Assert.assertEquals
import org.junit.Test

class ClassifierTest {
    private val S = FlexEnvelope.FLAT_COUNTS                              // 293
    private val B = FlexEnvelope.MIN_COUNTS                               // 72
    private val H = (FlexEnvelope.FLAT_COUNTS + FlexEnvelope.MIN_COUNTS) / 2

    private fun pkt(f: List<Int>, ax: Int = 0, gy: Int = 0, gz: Int = 0) =
        Tg1Packet(0, 0, f[0], f[1], f[2], f[3], f[4], ax, 0, 1000, 0, gy, gz)

    private fun level(c: Char) = when (c) { 'S' -> S; 'H' -> H; else -> B }
    private fun shape(code: String) = code.map(::level)

    @Test fun everyStaticSignInsideEnvelope() {
        val expected = mapOf(
            "BBBBS" to "I", "SSBBB" to "L", "BSSSB" to "W", "SBBBS" to "Y", "SSBBS" to "I LOVE YOU",
            "BSSBB" to "V", "SBBBB" to "A", "HHHHH" to "C", "HSBBB" to "D", "HHSSS" to "F",
            "BSSSS" to "B", "SSSSS" to "5 (OPEN HAND)",
        )
        expected.forEach { (code, sign) -> assertEquals(code, sign, classify(pkt(shape(code)))) }
    }

    @Test fun nominalFlatHandIsFive() {
        // With the old 440/660 cutoffs every real reading looked "straight"; the shape must now matter.
        assertEquals("5 (OPEN HAND)", classify(pkt(List(5) { 293 })))
        assertEquals("B", classify(pkt(listOf(80, 290, 295, 288, 300))))
    }

    @Test fun motionGestures() {
        assertEquals("YES", classify(pkt(List(5) { B }, gy = 85_000)))
        assertEquals("HELLO", classify(pkt(List(5) { S }, ax = 650, gz = 45_000)))
        assertEquals("CLEAR TEXT", classify(pkt(List(5) { S }, gz = 95_000)))
        // A nod with an open hand is not YES.
        assertEquals("5 (OPEN HAND)", classify(pkt(List(5) { S }, gy = 85_000)))
    }

    @Test fun ambiguousShapeIsRejected() {
        // Fist with thumb also bent sits exactly between A (SBBBB) and I (BBBBS).
        assertEquals("UNKNOWN", classify(pkt(List(5) { B })))
    }

    @Test fun perFingerCalibrationIsUsed() {
        // A user whose sensors read flat ~350 and fist ~150.
        val cal = FlexCalibration(flat = List(5) { 350 }, bent = List(5) { 150 })
        assertEquals("L", classify(pkt(listOf(350, 348, 152, 150, 155)), cal))
        // The same readings are not straight/bent for the default calibration.
        assertEquals("UNKNOWN", classify(pkt(listOf(350, 348, 152, 150, 155))))
    }
}
