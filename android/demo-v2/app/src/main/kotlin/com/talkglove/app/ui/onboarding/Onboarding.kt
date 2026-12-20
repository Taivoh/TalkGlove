package com.talkglove.app.ui.onboarding

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkglove.app.data.CalibrationStore
import com.talkglove.app.data.ConnectionState
import com.talkglove.app.data.GloveState
import com.talkglove.app.ui.calibrate.CalibrateUiState
import com.talkglove.app.ui.calibrate.CalibrateViewModel
import com.talkglove.app.ui.calibrate.Phase
import com.talkglove.app.ui.common.GhostButton
import com.talkglove.app.ui.common.Hand3D
import com.talkglove.app.ui.common.HandColors
import com.talkglove.app.ui.common.PrimaryButton
import com.talkglove.app.ui.common.SectionLabel
import com.talkglove.app.ui.common.StatusDot
import com.talkglove.app.ui.common.TgCard
import com.talkglove.app.ui.common.TgIcon
import com.talkglove.app.ui.common.TgIcons
import com.talkglove.app.ui.common.ThinBar
import com.talkglove.app.ui.common.pressable
import com.talkglove.app.ui.common.tealGlow
import com.talkglove.app.ui.monitor.MonitorViewModel
import com.talkglove.app.ui.theme.MonoStyle
import com.talkglove.app.ui.theme.Tg
import com.talkglove.app.ui.translate.TranslateUiState
import com.talkglove.classifier.Sign

/** The steps a new person goes through, in order. LOGIN is the side path for someone already set up. */
enum class Step { WELCOME, LOGIN, NAME, CONNECT, CALIBRATE, TRY, DONE }

/** The four numbered steps shown in the progress bar. */
private val NUMBERED = listOf(Step.NAME, Step.CONNECT, Step.CALIBRATE, Step.TRY)

/** Whether the welcome flow has been finished once on this phone. */
object Onboarding {
    private const val PREFS = "app"
    private const val KEY_DONE = "onboarding_done"
    fun isDone(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)
    fun markDone(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply()
}

/** Three easy, clearly different signs to try right after calibrating. */
private val TRY_SIGNS = listOf(Sign.FIVE, Sign.A, Sign.L)
private val TRY_HINTS = mapOf(
    Sign.FIVE to "Open hand, fingers and thumb straight",
    Sign.A to "Fist, thumb resting at the side",
    Sign.L to "Thumb and index out in an L, the rest folded",
)

/**
 * Sign-up (or log in) and guided calibration: welcome, name, connect, calibrate, try three signs.
 * Shown on first launch, and from "New person…" (starting at the name step). Profiles stay on this
 * phone; there is no account or password. The main action sits in the bottom thumb zone on every step.
 */
@Composable
fun OnboardingFlow(
    start: Step,
    glove: GloveState,
    calibrateState: CalibrateUiState,
    calibrate: CalibrateViewModel,
    profiles: List<String>,
    translateState: TranslateUiState,
    monitor: MonitorViewModel,
    onConnectGlove: () -> Unit,
    onFinish: () -> Unit,
    onCancel: () -> Unit = {},
) {
    var step by rememberSaveable { mutableStateOf(start) }
    var name by rememberSaveable { mutableStateOf("") }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var tried by rememberSaveable { mutableStateOf(listOf<String>()) }
    val streaming = glove.connection != ConnectionState.Disconnected
    val r = translateState.recognition
    val existing = profiles.filter { it != CalibrationStore.DEFAULT_PROFILE || calibrate.isCalibrated(it) }

    LaunchedEffect(r?.stable, step) {
        val s = r?.stable
        if (step == Step.TRY && s != null && s in TRY_SIGNS && s.name !in tried) tried = tried + s.name
    }

    fun back() {
        step = when (step) {
            Step.LOGIN -> Step.WELCOME
            Step.NAME -> if (start == Step.NAME) { onCancel(); Step.NAME } else Step.WELCOME
            Step.CONNECT -> Step.NAME
            Step.CALIBRATE -> { calibrate.discardCandidate(); Step.CONNECT }
            Step.TRY -> Step.CALIBRATE
            else -> step
        }
    }
    val pickProfile = { p: String ->
        calibrate.selectProfile(p)
        if (calibrate.isCalibrated(p)) onFinish() else step = if (streaming) Step.CALIBRATE else Step.CONNECT
    }
    val submitName = {
        val clean = CalibrationStore.cleanName(name)
        val fresh = profiles == listOf(CalibrationStore.DEFAULT_PROFILE) && !calibrate.isCalibrated(CalibrationStore.DEFAULT_PROFILE)
        val ok = when {
            clean.isEmpty() -> false
            fresh -> calibrate.renameProfile(CalibrationStore.DEFAULT_PROFILE, clean)
            else -> calibrate.addProfile(clean)
        }
        if (ok) step = if (streaming) Step.CALIBRATE else Step.CONNECT
        else nameError = if (clean.isEmpty()) "Type a name" else "That name is taken. Log in instead, or use another."
    }

    Column(Modifier.fillMaxSize()) {
        if (step in NUMBERED || step == Step.LOGIN) StepHeader(step, backEnabled = !calibrateState.busy, onBack = ::back)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (step) {
                Step.WELCOME -> {
                    Text("Turn hand signs into speech.", style = MaterialTheme.typography.displayMedium, modifier = Modifier.padding(top = 8.dp))
                    Text("Sign with the glove, and the phone turns it into text and speech.", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp), color = Tg.Text)
                    Hand3D(DoubleArray(5) { if (it == 2 || it == 3) 1.0 else 0.0 }, null, Modifier.tealGlow(), height = 300.dp)
                    Text(
                        "Setup takes about a minute: your name, the glove, two 2-second poses so the app learns your hand, then three practice signs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Tg.Muted,
                    )
                }

                Step.LOGIN -> {
                    Title("Welcome back", "Pick your profile. Your calibration is saved on this phone, so you can start signing right away.")
                    if (existing.isEmpty()) Text("No profiles on this phone yet.", color = Tg.Muted)
                    existing.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Tg.Card).pressable { pickProfile(p) }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(Tg.Pill), contentAlignment = Alignment.Center) {
                                Text(p.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = Tg.Accent)
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(p, style = MaterialTheme.typography.titleSmall)
                                Text(if (calibrate.isCalibrated(p)) "Calibrated" else "Not calibrated yet", style = MaterialTheme.typography.bodySmall, color = Tg.Muted)
                            }
                            TgIcon(TgIcons.Forward, size = 18.dp, tint = Tg.Muted)
                        }
                    }
                }

                Step.NAME -> {
                    Title("Who's signing?", "Each person keeps their own calibration on this phone. No account or password.")
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; nameError = null },
                        placeholder = { Text("Your name") },
                        singleLine = true,
                        isError = nameError != null,
                        supportingText = nameError?.let { { Text(it) } },
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) submitName() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PrimaryButton("Continue", { submitName() }, enabled = name.isNotBlank())
                }

                Step.CONNECT -> {
                    Title("Connect the glove", "Turn the glove on, then pick it from the paired devices. No glove yet? The simulator stands in for it.")
                    if (streaming) {
                        TgCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Tg.Pill), contentAlignment = Alignment.Center) {
                                    TgIcon(TgIcons.Bluetooth, tint = Tg.Accent)
                                }
                                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                    Text("Connected: ${connectionName(glove.connection)}", style = MaterialTheme.typography.titleSmall)
                                    Text("TG1 · 20 Hz · 38,400 baud", style = MonoStyle.copy(fontSize = 12.sp), color = Tg.Muted)
                                }
                                StatusDot(if (glove.isSimulator) Tg.Warning else Tg.Live)
                            }
                        }
                    }
                }

                Step.CALIBRATE -> CalibrateContent(calibrateState, translateState)

                Step.TRY -> {
                    Title("Try three signs", "Hold each one still for a moment. A tick means the app read it.")
                    Hand3D(r?.bend, translateState.frame, Modifier.tealGlow(), height = 170.dp)
                    Text(
                        r?.stable?.label?.let { "Reading $it" } ?: "Make a sign",
                        Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    TRY_SIGNS.forEach { s ->
                        val done = s.name in tried
                        TgCard(color = if (done) Tg.Tint else Tg.Card) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(32.dp).clip(CircleShape).background(if (done) Tg.Accent else Tg.Elevated),
                                    contentAlignment = Alignment.Center,
                                ) { if (done) TgIcon(TgIcons.Check, size = 18.dp, tint = Tg.OnAccent) }
                                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                    Text(s.label, style = MaterialTheme.typography.titleLarge)
                                    Text(TRY_HINTS[s].orEmpty(), style = MaterialTheme.typography.bodySmall, color = Tg.Muted)
                                }
                                if (glove.isSimulator) TextButton(onClick = { monitor.setSimulatorPose(s.name) }) { Text("Make it") }
                            }
                        }
                    }
                }

                Step.DONE -> {
                    Box(Modifier.padding(top = 24.dp).size(72.dp).clip(CircleShape).background(Tg.Pill), contentAlignment = Alignment.Center) {
                        TgIcon(TgIcons.Check, size = 38.dp, tint = Tg.Accent)
                    }
                    Text("You're all set", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Signs you make build a sentence on Translate. Hold A (a fist) for 2 s to finish it, or wave an open hand side to side to clear it.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text("Others can set up their own hand from the person button at the top.", style = MaterialTheme.typography.bodyMedium, color = Tg.Muted)
                }
            }
        }

        // Bottom thumb zone: the step's main action, with a quieter second choice under it.
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Tg.Background, Tg.Background)))
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (step) {
                Step.WELCOME -> {
                    PrimaryButton("Get started", { step = Step.NAME })
                    GhostButton("I already have a profile · Log in", { step = Step.LOGIN })
                }
                Step.LOGIN -> TextButton(onClick = { step = Step.NAME }) { Text("New here? Create a profile", color = Tg.Muted) }
                Step.NAME -> if (existing.isNotEmpty()) TextButton(onClick = { step = Step.LOGIN }) { Text("Already have a profile? Log in", color = Tg.Muted) }
                Step.CONNECT -> if (streaming) {
                    PrimaryButton("Continue", { step = Step.CALIBRATE })
                } else {
                    PrimaryButton("Connect glove", onConnectGlove, icon = TgIcons.Bluetooth)
                    GhostButton("Use the simulator", monitor::connectSimulator)
                }
                Step.CALIBRATE -> {
                    val c = calibrateState.candidate
                    when {
                        calibrateState.busy -> TextButton(onClick = calibrate::cancel) { Text("Cancel", color = Tg.Muted) }
                        c != null -> {
                            PrimaryButton("Save and continue", { calibrate.saveCandidate(); step = Step.TRY }, enabled = c.isUsable)
                            GhostButton("Redo", calibrate::startCalibration)
                        }
                        else -> {
                            PrimaryButton("Start calibration", calibrate::startCalibration, enabled = streaming)
                            if (!streaming) TextButton(onClick = { step = Step.CONNECT }) { Text("Connect the glove first", color = Tg.Muted) }
                        }
                    }
                }
                Step.TRY -> {
                    if (tried.size == TRY_SIGNS.size) PrimaryButton("Continue", { step = Step.DONE })
                    else TextButton(onClick = { step = Step.DONE }) { Text("Skip for now", color = Tg.Muted) }
                    if (tried.isEmpty() && r != null && r.stable == null) {
                        TextButton(onClick = { step = Step.CALIBRATE }) { Text("Nothing is being read? Calibrate again", color = Tg.Muted) }
                    }
                }
                Step.DONE -> PrimaryButton("Start translating", { if (glove.isSimulator) monitor.setSimulatorPose(null); onFinish() })
            }
        }
    }
}

/** The calibration step's body: prompt with a live fill bar, guide hand vs your hand, then the result. */
@Composable
private fun CalibrateContent(ui: CalibrateUiState, translateState: TranslateUiState) {
    Title("Teach it your hand", "Two poses, 2 seconds each: a flat hand, then a fist. The app learns where each of your fingers is straight and fully bent.")
    val pose = when (ui.phase) {
        Phase.READY_FIST, Phase.CAPTURE_FIST -> DoubleArray(5) { 1.0 }
        else -> DoubleArray(5)
    }
    val recording = ui.phase == Phase.CAPTURE_FLAT || ui.phase == Phase.CAPTURE_FIST
    val candidate = ui.candidate
    when {
        ui.busy -> {
            TgCard(color = if (recording) Tg.Tint else Tg.Card) {
                Text(ui.phase.prompt, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                ThinBar(ui.progress, height = 6.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TgCard(Modifier.weight(1f), padding = 10.dp) {
                    SectionLabel("Do this", Modifier.align(Alignment.CenterHorizontally))
                    Hand3D(pose, null, height = 150.dp, colors = HandColors.Ghost)
                }
                TgCard(
                    Modifier.weight(1f).then(if (recording) Modifier.border(1.5.dp, Tg.Accent, RoundedCornerShape(20.dp)) else Modifier),
                    padding = 10.dp,
                ) {
                    Text(
                        "YOUR HAND",
                        Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (recording) Tg.Accent else Tg.Muted,
                    )
                    Hand3D(
                        translateState.recognition?.bend, translateState.frame,
                        if (recording) Modifier.tealGlow() else Modifier,
                        height = 150.dp,
                        colors = if (recording) HandColors.Lit else HandColors.Dim,
                    )
                }
            }
        }
        candidate != null -> {
            val ok = candidate.isUsable
            TgCard(color = if (ok) Tg.Tint else MaterialTheme.colorScheme.errorContainer) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (ok) "Every finger moved well" else "Some fingers barely moved", style = MaterialTheme.typography.titleMedium)
                        ui.issues.forEach { Text("${it.finger.label}: ${it.message}", style = MaterialTheme.typography.bodySmall) }
                        if (!ok) Text("Check that sensor sits snugly over the knuckle, then try again.", style = MaterialTheme.typography.bodySmall)
                    }
                    // One mini bar per finger: how far each moved from flat to fist.
                    Row(Modifier.height(24.dp).padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                        candidate.flat.indices.forEach { i ->
                            val span = candidate.flat[i] - candidate.fist[i]
                            Box(
                                Modifier.width(6.dp).fillMaxHeight((span / 200f).coerceIn(0.15f, 1f))
                                    .clip(RoundedCornerShape(2.dp)).background(if (span >= 40) Tg.Accent else Tg.Warning),
                            )
                        }
                    }
                }
            }
            Hand3D(DoubleArray(5), null, Modifier.tealGlow(), height = 170.dp)
        }
        else -> {
            Hand3D(pose, null, Modifier.tealGlow(), height = 220.dp)
            ui.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun Title(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Text(body, style = MaterialTheme.typography.bodyMedium, color = Tg.Muted)
}

/** Back, a slim 4-segment teal progress bar and "n/4". */
@Composable
private fun StepHeader(step: Step, backEnabled: Boolean, onBack: () -> Unit) {
    val at = NUMBERED.indexOf(step)
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, enabled = backEnabled) { TgIcon(TgIcons.Back, tint = if (backEnabled) Tg.Text else Tg.Faint, contentDescription = "Back") }
        if (at >= 0) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NUMBERED.forEachIndexed { i, _ -> ThinBar(if (i <= at) 1f else 0f, Modifier.weight(1f)) }
            }
            Text("${at + 1}/4", Modifier.padding(start = 10.dp), style = MonoStyle.copy(fontSize = 12.sp), color = Tg.Muted)
        }
    }
}

private fun connectionName(c: ConnectionState): String = when (c) {
    is ConnectionState.Streaming -> c.name
    is ConnectionState.Connecting -> c.name
    is ConnectionState.Reconnecting -> "reconnecting"
    ConnectionState.Disconnected -> "nothing"
}
