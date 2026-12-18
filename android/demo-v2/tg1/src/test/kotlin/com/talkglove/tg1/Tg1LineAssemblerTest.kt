package com.talkglove.tg1

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class Tg1LineAssemblerTest {
    private fun collect(chunks: List<String>, max: Int = 256): List<String> {
        val a = Tg1LineAssembler(max)
        val out = mutableListOf<String>()
        for (c in chunks) {
            val b = c.toByteArray(Charsets.ISO_8859_1)
            a.feed(b, b.size) { out += it }
        }
        return out
    }

    @Test
    fun `lines split across and within reads`() {
        val l1 = "TG1,1,50,293,280,301,275,290,-12,-980,120,350,-410,1200"
        val l2 = "TG1,2,100,293,280,301,275,290,-12,-980,120,350,-410,1200"
        val stream = "$l1\r\n$l2\r\n"
        // Every possible split point gives the same two lines.
        for (cut in 0..stream.length) {
            assertEquals(listOf(l1, l2), collect(listOf(stream.substring(0, cut), stream.substring(cut))), "cut $cut")
        }
        assertEquals(listOf(l1, l2), collect(stream.map { it.toString() }))
    }

    @Test
    fun `bare LF works and partial lines wait`() {
        assertEquals(listOf("a", "b"), collect(listOf("a\nb\nc")))
    }

    @Test
    fun `runaway lines are capped and then rejected by the parser`() {
        val out = collect(listOf("TG1," + "9".repeat(1000) + "\r\nTG1,ok\r\n"), max = 256)
        assertEquals(256, out[0].length)
        assertEquals(Tg1ParseResult.Reason.TOO_LONG, assertIs<Tg1ParseResult.Error>(Tg1Parser.parse(out[0])).reason)
        assertEquals("TG1,ok", out[1])
    }
}
