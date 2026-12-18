package com.talkglove.app.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the listener is doing. [partial] is the live text while the person is still speaking. */
sealed interface ListenState {
    data object Idle : ListenState
    data class Listening(val partial: String = "", val level: Float = 0f) : ListenState
    data class Failed(val message: String) : ListenState
}

/**
 * Speech-to-text for the hearing person, through Android's [SpeechRecognizer]. One utterance per
 * [start]; the final text goes to [onText]. Must be created and used on the main thread.
 */
class Listener(context: Context, private val onText: (String) -> Unit) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow<ListenState>(ListenState.Idle)
    val state: StateFlow<ListenState> = _state.asStateFlow()

    val available: Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)
    private var recognizer: SpeechRecognizer? = null

    fun start() {
        if (!available) {
            _state.value = ListenState.Failed("Speech recognition is not available on this phone")
            return
        }
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(appContext).also {
            it.setRecognitionListener(callbacks)
            recognizer = it
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        _state.value = ListenState.Listening()
        r.startListening(intent)
    }

    /** Stops listening; whatever was heard so far still arrives as the final text. */
    fun stop() = recognizer?.stopListening()

    fun cancel() {
        recognizer?.cancel()
        _state.value = ListenState.Idle
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
    }

    private val callbacks = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            (_state.value as? ListenState.Listening)?.let { _state.value = it.copy(level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)) }
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            val text = partialResults.firstResult() ?: return
            (_state.value as? ListenState.Listening)?.let { _state.value = it.copy(partial = text) }
        }

        override fun onResults(results: Bundle?) {
            _state.value = ListenState.Idle
            results.firstResult()?.takeIf { it.isNotBlank() }?.let(onText)
        }

        override fun onError(error: Int) {
            _state.value = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ListenState.Failed("Didn't catch that. Tap Listen and try again.")
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> ListenState.Failed("Microphone permission is needed")
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> ListenState.Failed("Speech recognition needs a network connection on this phone")
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> ListenState.Failed("The speech recognizer is busy. Try again.")
                else -> ListenState.Failed("Speech recognition failed (error $error)")
            }
        }
    }

    private fun Bundle?.firstResult(): String? = this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
}
