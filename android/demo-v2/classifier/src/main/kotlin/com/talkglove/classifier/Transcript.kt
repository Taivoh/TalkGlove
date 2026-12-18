package com.talkglove.classifier

/**
 * Turns committed signs into text. Fingerspelled letters run together into one word on screen
 * ("L", "V" -> "LV") and are spelled out letter by letter when spoken; whole-word signs stand alone.
 */
object Transcript {
    @JvmName("displaySigns")
    fun display(signs: List<Sign>): String = display(signs.filter { it != Sign.CLEAR }.map { it.token })

    @JvmName("spokenSigns")
    fun spoken(signs: List<Sign>): String = spoken(signs.map { it.token })

    fun display(tokens: List<Token>): String = buildString {
        var prevLetter = false
        for (t in tokens) {
            if (isNotEmpty() && !(t.letter && prevLetter)) append(' ')
            append(t.label)
            prevLetter = t.letter
        }
    }

    fun spoken(tokens: List<Token>): String = tokens.mapNotNull { it.spoken }.joinToString(" ")
}

/** One word of a sentence: a built-in sign or a recorded custom sign. */
data class Token(val label: String, val spoken: String?, val letter: Boolean)

val Sign.token: Token get() = Token(label, spoken, letter = label.length == 1 && label[0].isLetter())

/** Finished sentences, newest first, capped at [limit]. */
class SentenceHistory<T>(private val limit: Int = 20) {
    private val items = ArrayDeque<List<T>>()
    val sentences: List<List<T>> get() = items.toList()

    /** Stores a finished sentence; empty sentences are ignored. */
    fun add(signs: List<T>) {
        if (signs.isEmpty()) return
        items.addFirst(signs)
        while (items.size > limit) items.removeLast()
    }

    fun clear() = items.clear()
}
