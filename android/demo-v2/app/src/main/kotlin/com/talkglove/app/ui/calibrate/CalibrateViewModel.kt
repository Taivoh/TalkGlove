package com.talkglove.app.ui.calibrate

import android.app.Application
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.talkglove.app.TalkGloveApplication
import com.talkglove.app.data.CalibrationStore
import com.talkglove.app.data.CustomSignStore
import com.talkglove.app.data.GloveRepository
import com.talkglove.classifier.CalibrationIssue
import com.talkglove.classifier.FlexCalibration
import com.talkglove.classifier.CustomSign
import com.talkglove.classifier.CustomSignLayer
import com.talkglove.classifier.Motion
import com.talkglove.classifier.MotionConfig
import com.talkglove.classifier.MotionFeatures
import com.talkglove.classifier.Sign
import com.talkglove.classifier.eval.Evaluation
import com.talkglove.classifier.eval.Trial
import com.talkglove.tg1.LabeledFrame
import com.talkglove.tg1.Tg1Csv
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1Protocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** What the user is asked to do right now. */
enum class Phase(val prompt: String) {
    IDLE(""),
    READY_FLAT("Get ready: hold your hand flat, fingers straight"),
    CAPTURE_FLAT("Hold still: recording flat hand"),
    READY_FIST("Get ready: make a fist"),
    CAPTURE_FIST("Hold still: recording fist"),
    READY_SIGN("Get ready to sign"),
    CAPTURE_SIGN("Hold the sign: recording"),
}

data class CalibrateUiState(
    val phase: Phase = Phase.IDLE,
    /** 0..1 through the current countdown or capture. */
    val progress: Float = 0f,
    val saved: FlexCalibration? = null,
    /** A fresh flat + fist capture that has not been saved yet. */
    val candidate: FlexCalibration? = null,
    val issues: List<CalibrationIssue> = emptyList(),
    val user: String = "u1",
    val label: String = LABELS.first(),
    val recordedFrames: Int = 0,
    val reps: Map<String, Int> = emptyMap(),
    val message: String? = null,
    /** During a guided session: the sign being asked for, and the step out of the total. */
    val promptSign: Sign? = null,
    val guidedStep: Int = 0,
    val guidedTotal: Int = 0,
    /** Result of the last guided session, on this phone, with this person's calibration. */
    val guidedReport: GuidedReport? = null,
) {
    val busy: Boolean get() = phase != Phase.IDLE
}

/** How the recognizer did on a guided session. */
data class GuidedReport(
    val person: String,
    val trials: Int,
    val accuracy: Double,
    /** Per sign: correct out of asked, in sign order. */
    val perSign: List<Triple<Sign, Int, Int>>,
    /** What each miss was read as ("UNKNOWN" for no sign), most common first. */
    val misses: List<Pair<String, Int>>,
    val calibrated: Boolean,
)

/** Labels in the spelling tools/recognize.py uses, plus the motion signs and a reject class. */
val LABELS: List<String> = Sign.entries.map { it.csvLabel } + Sign.UNKNOWN_LABEL

class CalibrateViewModel(
    private val app: Application,
    private val repository: GloveRepository,
    private val store: CalibrationStore,
    private val customStore: CustomSignStore,
) : ViewModel() {

    private val _state = MutableStateFlow(CalibrateUiState(saved = store.calibration.value, user = csvUser(store.active.value)))
    val state: StateFlow<CalibrateUiState> = _state.asStateFlow()

    private val rows = mutableListOf<LabeledFrame>()
    private var job: Job? = null

    init {
        viewModelScope.launch { store.calibration.collect { cal -> _state.update { it.copy(saved = cal) } } }
        viewModelScope.launch { store.active.collect { p -> _state.update { it.copy(user = csvUser(p), candidate = null, issues = emptyList()) } } }
    }

    /** Flat for 2 s, then fist for 2 s, each after a 2 s countdown. With the simulator, it poses the hand itself. */
    fun startCalibration() = run {
        val glove = repository.state.value
        val previousPose = glove.simulatorFixedPoseId
        val sim = glove.isSimulator
        _state.update { it.copy(candidate = null, issues = emptyList(), message = null) }

        if (sim) repository.setSimulatorPose("FIVE")
        countdown(Phase.READY_FLAT)
        val flat = capture(Phase.CAPTURE_FLAT) ?: return@run fail()
        if (sim) repository.setSimulatorPose("FIST")
        countdown(Phase.READY_FIST)
        val fist = capture(Phase.CAPTURE_FIST) ?: return@run fail()
        if (sim) repository.setSimulatorPose(previousPose)

        val user = _state.value.user
        addRows(user, Tg1Csv.CAL_FLAT, flat)
        addRows(user, Tg1Csv.CAL_FIST, fist)
        val cal = FlexCalibration.fromCaptures(flat, fist)
        _state.update { it.copy(candidate = cal, issues = cal.issues()) }
    }

    fun saveCandidate() {
        val cal = _state.value.candidate ?: return
        if (!cal.isUsable) return
        store.save(cal)
        _state.update { it.copy(candidate = null, issues = emptyList(), message = "Calibration saved") }
    }

    fun discardCandidate() = _state.update { it.copy(candidate = null, issues = emptyList()) }

    fun resetToDefault() {
        store.clear()
        _state.update { it.copy(message = "Back to the nominal calibration") }
    }

    val profiles: StateFlow<List<String>> = store.profiles
    val activeProfile: StateFlow<String> = store.active

    fun isCalibrated(profile: String) = store.isCalibrated(profile)
    fun selectProfile(name: String) { if (!_state.value.busy) store.select(name) }
    fun addProfile(name: String): Boolean = !_state.value.busy && store.add(name)
    fun renameProfile(from: String, to: String): Boolean = store.rename(from, to)
    fun deleteProfile(name: String) { if (!_state.value.busy) store.delete(name) }

    fun setUser(user: String) = _state.update { it.copy(user = user.filter { c -> c.isLetterOrDigit() || c == '_' }.take(16)) }

    fun setLabel(label: String) = _state.update { it.copy(label = label) }

    /** One 2 s labelled recording, like one rep of tools/collect.py. */
    fun recordSample() = run {
        countdown(Phase.READY_SIGN)
        val frames = capture(Phase.CAPTURE_SIGN) ?: return@run fail()
        val s = _state.value
        val rep = (s.reps[s.label] ?: 0) + 1
        rows += frames.map { LabeledFrame(s.user, s.label, rep, it) }
        _state.update { it.copy(recordedFrames = rows.size, reps = it.reps + (s.label to rep), message = "Saved ${s.label} rep $rep (${frames.size} frames)") }
    }

    /**
     * Asks for every sign [reps] times in a shuffled order (get ready 2 s, hold 2 s), records it as
     * labelled CSV rows, then runs the accuracy report on the phone with this person's calibration.
     * With the simulator, it makes each sign itself.
     */
    fun startGuidedSession(reps: Int = 2) = run {
        val glove = repository.state.value
        val previousPose = glove.simulatorFixedPoseId
        val sim = glove.isSimulator
        val order = (1..reps).flatMap { Sign.entries.shuffled() }
        val person = _state.value.user
        val captured = mutableListOf<Pair<Sign, List<Tg1Frame>>>()
        _state.update { it.copy(guidedReport = null, message = null, guidedTotal = order.size) }
        try {
            for ((i, sign) in order.withIndex()) {
                _state.update { it.copy(promptSign = sign, guidedStep = i + 1) }
                // A neutral hand between signs, so each one starts fresh, as in a real session.
                if (sim) repository.setSimulatorPose(if (sign == Sign.C) "I" else "C")
                countdown(Phase.READY_SIGN)
                if (sim) repository.setSimulatorPose(sign.name)
                val frames = capture(Phase.CAPTURE_SIGN) ?: return@run fail()
                captured += sign to frames
                val rep = (_state.value.reps[sign.csvLabel] ?: 0) + 1
                rows += frames.map { LabeledFrame(person, sign.csvLabel, rep, it) }
                _state.update { it.copy(recordedFrames = rows.size, reps = it.reps + (sign.csvLabel to rep)) }
            }
        } finally {
            if (sim) repository.setSimulatorPose(previousPose)
            _state.update { it.copy(promptSign = null, guidedStep = 0, guidedTotal = 0) }
        }
        val cal = store.effective
        val results = withContext(Dispatchers.Default) {
            Evaluation.run(captured.map { (sign, frames) -> Trial(person, sign.csvLabel, frames, cal) })
        }
        val perSign = Sign.entries.map { s ->
            val mine = results.filter { it.label == s.csvLabel }
            Triple(s, mine.count { it.correct }, mine.size)
        }
        val misses = results.filterNot { it.correct }.groupingBy { it.predicted }.eachCount().toList().sortedByDescending { it.second }
        _state.update {
            it.copy(
                guidedReport = GuidedReport(
                    store.active.value, results.size, results.count { r -> r.correct }.toDouble() / results.size,
                    perSign, misses, store.calibration.value != null,
                ),
                message = "Guided session done: ${results.size} signs recorded. Export CSV to keep them.",
            )
        }
    }

    val customSigns: StateFlow<List<CustomSign>> = customStore.signs

    /**
     * Records 2 s of a still hand and saves its calibrated bend under [word]. Refused when the hand
     * moved, or when the shape is too close to a built-in sign to tell apart.
     */
    fun recordCustomSign(word: String) = run {
        val clean = CustomSignStore.cleanWord(word)
        if (clean.isEmpty()) {
            _state.update { it.copy(message = "Type the word first") }
            return@run
        }
        countdown(Phase.READY_SIGN)
        val frames = capture(Phase.CAPTURE_SIGN) ?: return@run fail()
        val cal = store.effective
        val levels = (0 until 5).map { f -> frames.map { cal.normalize(it)[f] }.average() }
        val motion = MotionFeatures.of(frames).classify(MotionConfig())
        val clash = CustomSignLayer.clashes(levels).firstOrNull()
        val msg = when {
            motion != Motion.STILL -> "The hand moved. Custom signs are still shapes: hold it steady and record again."
            clash != null && clash.second < CLASH_DIST ->
                "That looks like ${Sign.forStillShape(clash.first).label}, a built-in sign. Try a more different shape."
            else -> {
                customStore.save(CustomSign(clean, levels))
                "Saved \"$clean\". Make the shape on Translate to use it."
            }
        }
        _state.update { it.copy(message = msg) }
    }

    fun deleteCustomSign(word: String) = customStore.delete(word)

    fun clearRecordings() {
        rows.clear()
        _state.update { it.copy(recordedFrames = 0, reps = emptyMap(), message = "Recordings cleared") }
    }

    fun suggestedFileName(): String =
        "talkglove_${_state.value.user}_${java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.US).format(java.util.Date())}.csv"

    fun exportTo(uri: Uri) {
        val snapshot = rows.toList()
        viewModelScope.launch {
            val msg = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri)!!.bufferedWriter().use { Tg1Csv.write(snapshot, it) }
                    "Exported ${snapshot.size} frames"
                }.getOrElse { "Export failed: ${it.message}" }
            }
            _state.update { it.copy(message = msg) }
        }
    }

    fun cancel() {
        job?.cancel()
        _state.update { it.copy(phase = Phase.IDLE, progress = 0f) }
    }

    private fun run(block: suspend () -> Unit) {
        if (_state.value.busy) return
        job = viewModelScope.launch {
            try {
                block()
            } finally {
                _state.update { it.copy(phase = Phase.IDLE, progress = 0f) }
            }
        }
    }

    private fun fail() = _state.update { it.copy(message = "No frames from the glove. Start the simulator or connect first.") }

    private suspend fun countdown(phase: Phase) {
        val steps = 20
        for (i in 0 until steps) {
            _state.update { it.copy(phase = phase, progress = i / steps.toFloat()) }
            delay(COUNTDOWN_MS / steps)
        }
    }

    /** Collects [CAPTURE_FRAMES] good frames, or returns null if the stream stalls. */
    private suspend fun capture(phase: Phase): List<Tg1Frame>? {
        _state.update { it.copy(phase = phase, progress = 0f) }
        val got = mutableListOf<Tg1Frame>()
        withTimeoutOrNull(CAPTURE_FRAMES * Tg1Protocol.PERIOD_MS * 3) {
            repository.frames.take(CAPTURE_FRAMES).collect { f ->
                got += f
                _state.update { it.copy(progress = got.size / CAPTURE_FRAMES.toFloat()) }
            }
        }
        return got.takeIf { it.size >= CAPTURE_FRAMES / 2 }
    }

    private fun addRows(user: String, label: String, frames: List<Tg1Frame>) {
        val rep = (_state.value.reps[label] ?: 0) + 1
        rows += frames.map { LabeledFrame(user, label, rep, it) }
        _state.update { it.copy(recordedFrames = rows.size, reps = it.reps + (label to rep)) }
    }

    companion object {
        /** 2 s at 20 Hz, the same hold as tools/collect.py. */
        const val CAPTURE_FRAMES = 40
        const val COUNTDOWN_MS = 2_000L

        /** A custom shape nearer than this (L1) to a built-in shape is refused. */
        const val CLASH_DIST = 0.6

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as TalkGloveApplication
                CalibrateViewModel(app, app.repository, app.calibrationStore, app.customSigns)
            }
        }
    }
}

/** A person's name as a CSV user id: no spaces or commas. */
fun csvUser(profile: String): String = profile.replace(' ', '_').filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(16).ifEmpty { "u1" }
