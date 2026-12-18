package com.talkglove.classifier

import kotlin.test.Test
import kotlin.test.assertEquals

class TranscriptTest {
    @Test
    fun `letters join into a word on screen and are spelled when spoken`() {
        val signs = listOf(Sign.HELLO, Sign.L, Sign.V, Sign.I_LOVE_YOU, Sign.FIVE)
        assertEquals("HELLO LV I LOVE YOU 5", Transcript.display(signs))
        assertEquals("hello L V I love you five", Transcript.spoken(signs))
    }

    @Test
    fun `history keeps the newest sentences first and drops empty ones`() {
        val h = SentenceHistory<Sign>(limit = 2)
        h.add(listOf(Sign.A)); h.add(emptyList()); h.add(listOf(Sign.B)); h.add(listOf(Sign.C))
        assertEquals(listOf(listOf(Sign.C), listOf(Sign.B)), h.sentences)
    }
}
