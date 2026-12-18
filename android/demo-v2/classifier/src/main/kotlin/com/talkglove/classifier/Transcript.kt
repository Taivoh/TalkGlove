package com.talkglove.classifier

/**
 * Turns committed signs into text. Fingerspelled letters run together into one word on screen
 * ("L", "V" -> "LV") and are spelled out letter by letter when spoken; whole-word signs stand alone.
 */
object Transcript {
    fun display(signs: List<Sign>): String = buildString {
        var prevLetter = false
        for (s in signs) {
            if (s == Sign.CLEAR) continue
            val letter = s.isLetter
            if (isNotEmpty() && !(letter && prevLetter)) append(' ')
            append(s.label)
            prevLetter = letter
        }
    }

    fun spoken(signs: List<Sign>): String = signs.mapNotNull { it.spoken }.joinToString(" ")

    private val Sign.isLetter: Boolean get() = label.length == 1 && label[0].isLetter()
}

/** Finished sentences, newest first, capped at [limit]. */
class SentenceHistory(private val limit: Int = 20) {
    private val items = ArrayDeque<List<Sign>>()
    val sentences: List<List<Sign>> get() = items.toList()

    /** Stores a finished sentence; empty sentences are ignored. */
    fun add(signs: List<Sign>) {
        if (signs.isEmpty()) return
        items.addFirst(signs)
        while (items.size > limit) items.removeLast()
    }

    fun clear() = items.clear()
}
