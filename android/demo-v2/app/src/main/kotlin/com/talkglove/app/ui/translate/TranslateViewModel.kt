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
import com.talkglove.classifier.Command
import com.talkglove.classifier.CustomReading
import com.talkglove.classifier.ShortcutDetector
import com.talkglove.classifier.ShortcutFired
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
    /** Gesture shortcuts: hold a sign 2 s to run a command. */
    val shortcutsOn: Boolean = true,
    val shortcuts: Map<Command, Sign> = ShortcutDetector.DEFAULTS,
    /** The shortcut being held toward, and how far, for the on-screen hint. */
    val shortcutProgress: Pair<Command, Double>? = null,
    /** Shown briefly after a shortcut fires. */
    val shortcutNote: String? = null,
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
    private val shortcutDetector = ShortcutDetector(loadShortcuts())
    private var noteJob: Job? = null
    private var autoFinishJob: Job? = null
    private val _state = MutableStateFlow(
        TranslateUiState(
            calibrated = calibrationStore.calibration.value != null,
            speakMode = runCatching { SpeakMode.valueOf(prefs.getString(KEY_SPEAK, null)!!) }.getOrDefault(SpeakMode.EACH_SIGN),
            autoFinishSeconds = prefs.getInt(KEY_AUTO_FINISH, 3),
            showWhy = prefs.getBoolean(KEY_WHY, false),
            shortcutsOn = prefs.getBoolean(KEY_SHORTCUTS_ON, true),
            shortcuts = loadShortcuts(),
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
        val fired = if (_state.value.shortcutsOn) shortcutDetector.onRecognition(r) else null
        _state.update { it.copy(recognition = r, frame = frame, custom = custom, shortcutProgress = shortcutDetector.progress.takeIf { _ -> it.shortcutsOn }) }
        if (fired != null) { runShortcut(fired); return }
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

    private fun runShortcut(f: ShortcutFired) {
        if (f.undoTrigger && _state.value.transcript.lastOrNull() == f.trigger.token) backspace()
        when (f.command) {
            Command.FINISH -> {
                // Finishing is the end of the sentence: speak it, whatever the speak setting, unless speech is off.
                val signs = _state.value.transcript
                if (_state.value.speakMode == SpeakMode.EACH_SIGN) speaker.speak(Transcript.spoken(signs))
                finishSentence()
            }
            Command.SPEAK -> speakTranscript()
            Command.UNDO -> backspace()
            Command.CLEAR -> clearTranscript()
        }
        noteJob?.cancel()
        _state.update { it.copy(shortcutNote = "${f.trigger.label} held: ${f.command.label.lowercase()}") }
        noteJob = viewModelScope.launch { delay(2_000); _state.update { it.copy(shortcutNote = null) } }
    }

    fun setShortcutsOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_SHORTCUTS_ON, on).apply()
        shortcutDetector.reset()
        _state.update { it.copy(shortcutsOn = on, shortcutProgress = null) }
    }

    /** Binds [command] to holding [sign], or unbinds it with null. A sign runs one command at most. */
    fun bindShortcut(command: Command, sign: Sign?) {
        val map = _state.value.shortcuts.filter { (c, s) -> c != command && s != sign }.toMutableMap()
        if (sign != null) map[command] = sign
        prefs.edit().putString(KEY_SHORTCUTS, map.entries.joinToString(",") { "${it.key.name}=${it.value.name}" }).apply()
        shortcutDetector.bindings = map
        shortcutDetector.reset()
        _state.update { it.copy(shortcuts = map) }
    }

    private fun loadShortcuts(): Map<Command, Sign> {
        val raw = prefs.getString(KEY_SHORTCUTS, null) ?: return ShortcutDetector.DEFAULTS
        return raw.split(',').mapNotNull { e ->
            val (c, s) = e.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
            runCatching { Command.valueOf(c) to Sign.valueOf(s) }.getOrNull()
        }.toMap()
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
        private const val KEY_SHORTCUTS_ON = "shortcuts_on"
        private const val KEY_SHORTCUTS = "shortcuts"
    }
}
