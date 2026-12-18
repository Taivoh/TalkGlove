package com.talkglove.app.ui.translate

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talkglove.app.TalkGloveApplication
import com.talkglove.app.data.CalibrationStore
import com.talkglove.app.data.ConversationLog
import com.talkglove.app.data.CustomSignStore
import com.talkglove.app.data.Utterance
import com.talkglove.app.data.GloveRepository
import com.talkglove.app.tts.Speaker
import com.talkglove.classifier.Recognition
import com.talkglove.classifier.Recognizer
import com.talkglove.classifier.SentenceHistory
import com.talkglove.classifier.CustomReading
import com.talkglove.classifier.CustomSignLayer
import com.talkglove.classifier.Sign
import com.talkglove.classifier.Token
import com.talkglove.classifier.token
import com.talkglove.classifier.Transcript
import com.talkglove.tg1.Tg1Frame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** When the app speaks. */
enum class SpeakMode(val label: String) {
    EACH_SIGN("Each sign"),
    SENTENCE("Whole sentence"),
    OFF("Off"),
}

data class TranslateUiState(
    val recognition: Recognition? = null,
    /** The latest frame, for the 3D hand's tilt. */
    val frame: Tg1Frame? = null,
    /** Custom-sign reading for the same frame. */
    val custom: CustomReading? = null,
    /** Words in the sentence being built: built-in and custom signs. */
    val transcript: List<Token> = emptyList(),
    /** Finished sentences, newest first. */
    val history: List<List<Token>> = emptyList(),
    val speakMode: SpeakMode = SpeakMode.EACH_SIGN,
    /** A pause this long after the last sign finishes the sentence; 0 = only by hand. */
    val autoFinishSeconds: Int = 3,
    val showWhy: Boolean = false,
    val ttsReady: Boolean = false,
    val calibrated: Boolean = false,
)

class TranslateViewModel(
    private val repository: GloveRepository,
    private val calibrationStore: CalibrationStore,
    private val speaker: Speaker,
    private val prefs: SharedPreferences,
    private val conversation: ConversationLog,
    customSigns: CustomSignStore,
) : ViewModel() {

    private val recognizer = Recognizer(calibrationStore.effective)
    private val history = SentenceHistory<Token>()
    private val customLayer = CustomSignLayer()
    private var autoFinishJob: Job? = null
    private val _state = MutableStateFlow(
        TranslateUiState(
            calibrated = calibrationStore.calibration.value != null,
            speakMode = runCatching { SpeakMode.valueOf(prefs.getString(KEY_SPEAK, null)!!) }.getOrDefault(SpeakMode.EACH_SIGN),
            autoFinishSeconds = prefs.getInt(KEY_AUTO_FINISH, 3),
            showWhy = prefs.getBoolean(KEY_WHY, false),
        ),
    )
    val state: StateFlow<TranslateUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.Default.limitedParallelism(1)) {
            launch {
                calibrationStore.calibration.collect { saved ->
                    recognizer.calibration = saved ?: calibrationStore.effective
                    recognizer.reset()
                    _state.update { it.copy(calibrated = saved != null) }
                }
            }
            launch { customSigns.signs.collect { customLayer.signs = it; customLayer.reset() } }
            launch { speaker.ready.collect { r -> _state.update { it.copy(ttsReady = r) } } }
            repository.frames.collect { frame -> onRecognition(recognizer.onFrame(frame), frame) }
        }
    }

    private fun onRecognition(r: Recognition, frame: Tg1Frame) {
        val custom = customLayer.onRecognition(r)
        _state.update { it.copy(recognition = r, frame = frame, custom = custom) }
        custom.committed?.let { addToken(it.token); return }
        // While a custom sign is being read, built-in commits of the same hand are ignored.
        if (custom.raw != null) return
        when (val sign = r.committed) {
            null -> return
            // The CLEAR gesture throws the sentence away; it is not kept in the history.
            Sign.CLEAR -> clearTranscript()
            else -> addToken(sign.token)
        }
    }

    private fun addToken(t: Token) {
        _state.update { it.copy(transcript = it.transcript + t) }
        if (_state.value.speakMode == SpeakMode.EACH_SIGN) t.spoken?.let(speaker::speak)
        scheduleAutoFinish()
    }

    private fun scheduleAutoFinish() {
        autoFinishJob?.cancel()
        val seconds = _state.value.autoFinishSeconds
        if (seconds <= 0) return
        autoFinishJob = viewModelScope.launch {
            delay(seconds * 1000L)
            finishSentence()
        }
    }

    /** Ends the sentence: speaks it in [SpeakMode.SENTENCE] and moves it to the history. */
    fun finishSentence() {
        autoFinishJob?.cancel()
        val signs = _state.value.transcript
        if (signs.isEmpty()) return
        if (_state.value.speakMode == SpeakMode.SENTENCE) speaker.speak(Transcript.spoken(signs))
        history.add(signs)
        conversation.add(Utterance(fromGlove = true, text = Transcript.display(signs)))
        _state.update { it.copy(transcript = emptyList(), history = history.sentences) }
    }

    fun setSpeakMode(mode: SpeakMode) {
        prefs.edit().putString(KEY_SPEAK, mode.name).apply()
        _state.update { it.copy(speakMode = mode) }
    }

    fun setAutoFinishSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_AUTO_FINISH, seconds).apply()
        _state.update { it.copy(autoFinishSeconds = seconds) }
        if (seconds <= 0) autoFinishJob?.cancel()
    }

    fun setShowWhy(on: Boolean) {
        prefs.edit().putBoolean(KEY_WHY, on).apply()
        _state.update { it.copy(showWhy = on) }
    }

    fun speakTranscript() = speaker.speak(Transcript.spoken(_state.value.transcript))

    fun speak(tokens: List<Token>) = speaker.speak(Transcript.spoken(tokens))

    fun clearTranscript() {
        autoFinishJob?.cancel()
        speaker.stop()
        _state.update { it.copy(transcript = emptyList()) }
    }

    fun backspace() = _state.update { it.copy(transcript = it.transcript.dropLast(1)) }

    fun clearHistory() {
        history.clear()
        _state.update { it.copy(history = emptyList()) }
    }

    override fun onCleared() {
        speaker.shutdown()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as TalkGloveApplication
                TranslateViewModel(
                    app.repository, app.calibrationStore, Speaker(app as Application),
                    app.getSharedPreferences("translate", Context.MODE_PRIVATE), app.conversation, app.customSigns,
                )
            }
        }

        private const val KEY_SPEAK = "speak_mode"
        private const val KEY_AUTO_FINISH = "auto_finish_s"
        private const val KEY_WHY = "show_why"
    }
}
