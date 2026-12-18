package com.talkglove.app.ui.review

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talkglove.app.TalkGloveApplication
import com.talkglove.classifier.eval.Timeline
import com.talkglove.tg1.Tg1Csv
import com.talkglove.tg1.Tg1Protocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReviewUiState(
    val timeline: Timeline? = null,
    val title: String = "",
    val cursor: Int = 0,
    val playing: Boolean = false,
    val loading: Boolean = false,
    val message: String? = null,
)

/** Scrub back through a recording or the live session: sensors, readings, commits, and misses. */
class ReviewViewModel(private val app: TalkGloveApplication) : ViewModel() {
    private val _state = MutableStateFlow(ReviewUiState())
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()
    private var playJob: Job? = null

    /** The last 10 minutes from whatever was streaming (glove, simulator or replay). */
    fun loadSession() = load("This session") {
        val frames = app.sessionRecorder.snapshot()
        require(frames.isNotEmpty()) { "Nothing recorded yet. Connect the glove or start the simulator first." }
        Timeline.of(frames, app.calibrationStore.effective)
    }

    /** A labelled CSV (tools/collect.py or the app's export): mistakes are marked. */
    fun loadCsv(uri: Uri, name: String) = load(name) {
        val text = app.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
        val rows = Tg1Csv.read(text)
        require(rows.isNotEmpty()) { "No TG1 rows in $name" }
        Timeline.ofRecording(rows, app.calibrationStore.effective)
    }

    private fun load(title: String, block: () -> Timeline) {
        pause()
        _state.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { runCatching(block) }
            _state.update { s ->
                result.fold(
                    { t -> s.copy(timeline = t, title = title, cursor = 0, loading = false) },
                    { e -> s.copy(loading = false, message = e.message ?: "Couldn't open that recording") },
                )
            }
        }
    }

    fun seek(index: Int) {
        val n = _state.value.timeline?.size ?: return
        _state.update { it.copy(cursor = index.coerceIn(0, n - 1)) }
    }

    fun nextMistake() = _state.value.let { s -> s.timeline?.nextMistake(s.cursor)?.let(::seek) }
    fun previousMistake() = _state.value.let { s -> s.timeline?.previousMistake(s.cursor)?.let(::seek) }

    fun togglePlay() = if (_state.value.playing) pause() else play()

    private fun play() {
        val t = _state.value.timeline ?: return
        if (_state.value.cursor >= t.size - 1) seek(0)
        _state.update { it.copy(playing = true) }
        playJob = viewModelScope.launch {
            while (isActive && _state.value.cursor < t.size - 1) {
                delay(Tg1Protocol.PERIOD_MS)
                _state.update { it.copy(cursor = it.cursor + 1) }
            }
            _state.update { it.copy(playing = false) }
        }
    }

    fun pause() {
        playJob?.cancel()
        _state.update { it.copy(playing = false) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { ReviewViewModel(this[APPLICATION_KEY] as TalkGloveApplication) }
        }
    }
}
