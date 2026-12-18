package com.talkglove.app.ui.translate

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talkglove.app.TalkGloveApplication
import com.talkglove.app.data.CalibrationStore
import com.talkglove.app.data.GloveRepository
import com.talkglove.app.tts.Speaker
import com.talkglove.classifier.Recognition
import com.talkglove.classifier.Recognizer
import com.talkglove.classifier.Sign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TranslateUiState(
    val recognition: Recognition? = null,
    /** Committed signs since the last CLEAR. */
    val transcript: List<Sign> = emptyList(),
    val autoSpeak: Boolean = true,
    val ttsReady: Boolean = false,
    val calibrated: Boolean = false,
)

class TranslateViewModel(
    private val repository: GloveRepository,
    private val calibrationStore: CalibrationStore,
    private val speaker: Speaker,
) : ViewModel() {

    private val recognizer = Recognizer(calibrationStore.effective)
    private val _state = MutableStateFlow(TranslateUiState(calibrated = calibrationStore.calibration.value != null))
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
            launch { speaker.ready.collect { r -> _state.update { it.copy(ttsReady = r) } } }
            repository.frames.collect { frame -> onRecognition(recognizer.onFrame(frame)) }
        }
    }

    private fun onRecognition(r: Recognition) {
        val sign = r.committed
        _state.update { s ->
            when {
                sign == null -> s.copy(recognition = r)
                sign == Sign.CLEAR -> s.copy(recognition = r, transcript = emptyList())
                else -> s.copy(recognition = r, transcript = s.transcript + sign)
            }
        }
        if (sign == Sign.CLEAR) speaker.stop()
        if (sign != null && _state.value.autoSpeak) sign.spoken?.let(speaker::speak)
    }

    fun setAutoSpeak(on: Boolean) = _state.update { it.copy(autoSpeak = on) }

    fun speakTranscript() = speaker.speak(transcriptText(_state.value.transcript, spoken = true))

    fun clearTranscript() {
        speaker.stop()
        _state.update { it.copy(transcript = emptyList()) }
    }

    fun backspace() = _state.update { it.copy(transcript = it.transcript.dropLast(1)) }

    override fun onCleared() {
        speaker.shutdown()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as TalkGloveApplication
                TranslateViewModel(app.repository, app.calibrationStore, Speaker(app as Application))
            }
        }

        /** Letters run together into a word; whole-word signs stand on their own. */
        fun transcriptText(signs: List<Sign>, spoken: Boolean = false): String = buildString {
            var prevLetter = false
            for (s in signs) {
                val word = if (spoken) s.spoken ?: continue else s.label
                val letter = s.label.length == 1
                if (isNotEmpty() && (spoken || !(letter && prevLetter))) append(' ')
                append(word)
                prevLetter = letter
            }
        }
    }
}
