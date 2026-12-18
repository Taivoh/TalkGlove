package com.talkglove.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One line of a conversation: the signer's finished sentence, or what the hearing person said. */
data class Utterance(val fromGlove: Boolean, val text: String, val atMs: Long = System.currentTimeMillis())

/** Both sides of the conversation, oldest first, shared by Translate and Conversation. */
class ConversationLog(private val limit: Int = 100) {
    private val _lines = MutableStateFlow<List<Utterance>>(emptyList())
    val lines: StateFlow<List<Utterance>> = _lines.asStateFlow()

    fun add(u: Utterance) {
        if (u.text.isBlank()) return
        _lines.update { (it + u).takeLast(limit) }
    }

    fun clear() {
        _lines.value = emptyList()
    }
}
