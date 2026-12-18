package com.talkglove.app.ui.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talkglove.app.TalkGloveApplication
import com.talkglove.app.data.ConversationLog
import com.talkglove.app.data.Utterance
import com.talkglove.app.speech.ListenState
import com.talkglove.app.speech.Listener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Two-way conversation: signed sentences (finished on Translate) and the hearing person's speech,
 * turned into text with Android speech recognition, in one thread.
 */
class ConversationViewModel(app: TalkGloveApplication) : ViewModel() {
    private val log: ConversationLog = app.conversation
    private val listener = Listener(app) { text -> log.add(Utterance(fromGlove = false, text = text)) }

    val lines: StateFlow<List<Utterance>> = log.lines
    val listen: StateFlow<ListenState> = listener.state
    val available: Boolean get() = listener.available

    private val _autoListen = MutableStateFlow(false)
    /** Start listening as soon as the signer finishes a sentence, so the reply is caught hands-free. */
    val autoListen: StateFlow<Boolean> = _autoListen.asStateFlow()

    /** Set once the microphone permission is granted; auto-listen never asks for it by itself. */
    var micGranted = false

    init {
        viewModelScope.launch {
            log.lines.drop(1).collect { lines ->
                val last = lines.lastOrNull() ?: return@collect
                if (last.fromGlove && _autoListen.value && micGranted && listen.value !is ListenState.Listening) listener.start()
            }
        }
    }

    fun startListening() = listener.start()
    fun stopListening() = listener.stop()
    fun setAutoListen(on: Boolean) { _autoListen.value = on }
    fun clear() {
        listener.cancel()
        log.clear()
    }

    override fun onCleared() = listener.destroy()

    companion object {
        val Factory = viewModelFactory {
            initializer { ConversationViewModel(this[APPLICATION_KEY] as TalkGloveApplication) }
        }
    }
}
