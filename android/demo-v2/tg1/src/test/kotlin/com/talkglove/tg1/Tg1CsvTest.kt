package com.talkglove.tg1

import kotlin.test.Test
import kotlin.test.assertEquals

class Tg1CsvTest {
    @Test
    fun `matches the collect py layout`() {
        val f = Tg1Frame(7, 350, 293, 280, 301, 275, 290, -12, -980, 120, 350, -410, 1200)
        val csv = Tg1Csv.toCsv(listOf(LabeledFrame("u1", "CAL_FLAT", 1, f), LabeledFrame("a,b", "I love you", 2, f)))
        assertEquals(
            "user,sign,rep,seq,uptime_ms,thumb,index,middle,ring,little,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps\r\n" +
                "u1,CAL_FLAT,1,7,350,293,280,301,275,290,-12,-980,120,350,-410,1200\r\n" +
                "\"a,b\",I love you,2,7,350,293,280,301,275,290,-12,-980,120,350,-410,1200\r\n",
            csv,
        )
    }

    @Test
    fun `reads back what it writes, and collect py files`() {
        val f = Tg1Frame(7, 350, 293, 280, 301, 275, 290, -12, -980, 120, 350, -410, 1200)
        val rows = listOf(LabeledFrame("u1", "CAL_FLAT", 1, f), LabeledFrame("a,b", "ILOVEYOU", 2, f))
        assertEquals(rows, Tg1Csv.read(Tg1Csv.toCsv(rows)))
        // collect.py writes LF line endings on Linux and may carry a BOM from Excel.
        val py = "\uFEFFuser,sign,rep,seq,uptime_ms,thumb,index,middle,ring,little,ax_mg,ay_mg,az_mg,gx_mdps,gy_mdps,gz_mdps\n" +
            "u2,A,3,7,350,293,280,301,275,290,-12,-980,120,350,-410,1200\n" +
            "u2,A,3,broken\n"
        assertEquals(listOf(LabeledFrame("u2", "A", 3, f)), Tg1Csv.read(py))
    }
}
