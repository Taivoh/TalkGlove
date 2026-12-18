package com.talkglove.tg1

import com.talkglove.tg1.Tg1ParseResult.Reason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class Tg1ParserTest {

    private val valid = "TG1,42,123456,293,280,301,275,290,-12,-980,120,350,-410,1200"

    private fun reasonOf(line: String): Reason = assertIs<Tg1ParseResult.Error>(Tg1Parser.parse(line)).reason

    @Test
    fun `field order matches the project contract`() {
        assertEquals(
            "TG1,sequence,uptime_ms,thumb_adc,index_adc,middle_adc,ring_adc,little_adc," +
                "ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps",
            Tg1Protocol.FIELD_NAMES.joinToString(","),
        )
        assertEquals(14, Tg1Protocol.FIELD_COUNT)
        assertEquals(38_400, Tg1Protocol.BAUD)
        assertEquals(50L, Tg1Protocol.PERIOD_MS)
        assertEquals(192, Tg1Protocol.FRAME_BUDGET_BYTES)
    }

    @Test
    fun `parses a firmware line with CR+LF into the right fields`() {
        val frame = assertIs<Tg1ParseResult.Ok>(Tg1Parser.parse("$valid\r\n")).frame
        assertEquals(
            Tg1Frame(42, 123456, 293, 280, 301, 275, 290, -12, -980, 120, 350, -410, 1200),
            frame,
        )
        assertEquals(listOf(293, 280, 301, 275, 290), frame.flexCounts)
        assertEquals(301, frame.flex(Finger.MIDDLE))
    }

    @Test
    fun `encoding round-trips`() {
        val frame = assertIs<Tg1ParseResult.Ok>(Tg1Parser.parse(valid)).frame
        assertEquals(valid, frame.toLine())
    }

    @Test
    fun `worst-case line fits well inside the 192-byte budget`() {
        val worst = Tg1Frame(
            Tg1Protocol.UINT32_MAX, Tg1Protocol.UINT32_MAX, 1023, 1023, 1023, 1023, 1023,
            -4000, -4000, -4000, -500_274, -500_274, -500_274,
        )
        val bytes = worst.toLine().length + 2 // CR+LF
        assertTrue(bytes <= 100, "worst case is $bytes bytes")
        assertIs<Tg1ParseResult.Ok>(Tg1Parser.parse(worst.toLine()))
    }

    @Test
    fun `accepts uint32 extremes for sequence and uptime`() {
        assertIs<Tg1ParseResult.Ok>(Tg1Parser.parse("TG1,4294967295,4294967295,0,0,0,0,0,0,0,0,0,0,0"))
        assertEquals(Reason.OUT_OF_RANGE, reasonOf("TG1,4294967296,0,0,0,0,0,0,0,0,0,0,0,0"))
        assertEquals(Reason.OUT_OF_RANGE, reasonOf("TG1,-1,0,0,0,0,0,0,0,0,0,0,0,0"))
    }

    @Test
    fun `rejects structural errors with a reason`() {
        assertEquals(Reason.EMPTY, reasonOf("\r\n"))
        assertEquals(Reason.BAD_HEADER, reasonOf(valid.replaceFirst("TG1", "TG2")))
        assertEquals(Reason.BAD_HEADER, reasonOf("G1,42"))
        assertEquals(Reason.WRONG_FIELD_COUNT, reasonOf(valid.substringBeforeLast(',')))
        assertEquals(Reason.WRONG_FIELD_COUNT, reasonOf("$valid,7"))
        assertEquals(Reason.NOT_A_NUMBER, reasonOf(valid.replace(",293,", ",29x,")))
        assertEquals(Reason.NOT_A_NUMBER, reasonOf(valid.replace(",293,", ", 293,")))
        assertEquals(Reason.NOT_A_NUMBER, reasonOf(valid.replace(",293,", ",+293,")))
        assertEquals(Reason.NOT_A_NUMBER, reasonOf(valid.replace(",293,", ",,")))
        assertEquals(Reason.NOT_A_NUMBER, reasonOf(valid.replace(",293,", ",-,")))
        assertEquals(Reason.TOO_LONG, reasonOf("TG1," + "1".repeat(200)))
    }

    @Test
    fun `rejects values the hardware cannot produce`() {
        assertEquals(Reason.OUT_OF_RANGE, reasonOf(valid.replace(",293,", ",1024,")))
        assertEquals(Reason.OUT_OF_RANGE, reasonOf(valid.replace(",293,", ",-1,")))
        assertEquals(Reason.OUT_OF_RANGE, reasonOf(valid.replace(",-980,", ",-4001,")))
        assertEquals(Reason.OUT_OF_RANGE, reasonOf(valid.replace(",1200", ",500275")))
    }

    @Test
    fun `out-of-envelope flex counts still parse but are flagged`() {
        val frame = assertIs<Tg1ParseResult.Ok>(
            Tg1Parser.parse(valid.replace(",293,", ",71,").replace(",290,", ",385,"))
        ).frame
        assertEquals(listOf(Finger.THUMB, Finger.LITTLE), frame.fingersOutOfEnvelope)
    }

    @Test
    fun `flex envelope matches the 5 V divider design`() {
        assertEquals(293, FlexEnvelope.FLAT_NOMINAL_COUNTS)
        assertTrue(FlexEnvelope.contains(72) && FlexEnvelope.contains(384))
        assertTrue(!FlexEnvelope.contains(71) && !FlexEnvelope.contains(385))
        // counts = V / 5 x 1023; one count is about 4.9 mV, so allow one count of rounding
        assertEquals(1.429, FlexEnvelope.toVolts(293), 0.005)
        assertEquals(0.353, FlexEnvelope.toVolts(72), 0.005)
        assertEquals(1.875, FlexEnvelope.toVolts(384), 0.005)
    }
}
