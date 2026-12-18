package com.talkglove.app.ui.onboarding

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkglove.app.data.CalibrationStore
import com.talkglove.app.data.ConnectionState
import com.talkglove.app.data.GloveState
import com.talkglove.app.ui.calibrate.CalibrateUiState
import com.talkglove.app.ui.calibrate.CalibrateViewModel
import com.talkglove.app.ui.calibrate.Phase
import com.talkglove.app.ui.common.Hand3D
import com.talkglove.app.ui.monitor.MonitorViewModel
import com.talkglove.app.ui.translate.TranslateUiState
import com.talkglove.classifier.Sign

/** The steps a new person goes through, in order. */
enum class Step { WELCOME, NAME, CONNECT, CALIBRATE, TRY, DONE }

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
 * Sign-up and guided calibration: welcome, name, connect, calibrate, try three signs. Shown on first
 * launch, and from "New person…" (starting at the name step). Profiles stay on this phone; there is
 * no account or password.
 */
@OptIn(ExperimentalLayoutApi::class)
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
) {
    var step by rememberSaveable { mutableStateOf(start) }
    var name by rememberSaveable { mutableStateOf("") }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var tried by rememberSaveable { mutableStateOf(listOf<String>()) }
    val streaming = glove.connection != ConnectionState.Disconnected
    val r = translateState.recognition

    LaunchedEffect(r?.stable, step) {
        val s = r?.stable
        if (step == Step.TRY && s != null && s in TRY_SIGNS && s.name !in tried) tried = tried + s.name
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (step != Step.WELCOME) StepDots(step)
        when (step) {
            Step.WELCOME -> {
                Spacer(Modifier.height(24.dp))
                Text("TalkGlove", style = MaterialTheme.typography.displayMedium)
                Text("Sign with the glove, and the phone turns it into text and speech.", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Hand3D(DoubleArray(5) { if (it == 2 || it == 3) 1.0 else 0.0 }, null, height = 220.dp)
                Text(
                    "Setup takes about a minute: your name, the glove, a 10-second calibration so the app learns your hand, then three practice signs.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Button(onClick = { step = Step.NAME }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Get started", style = MaterialTheme.typography.titleMedium) }
            }

            Step.NAME -> {
                Title("Who's signing?", "Each person keeps their own calibration on this phone. No account or password.")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = null },
                    label = { Text("Your name") },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val clean = CalibrationStore.cleanName(name)
                        val fresh = profiles == listOf(CalibrationStore.DEFAULT_PROFILE) && !calibrate.isCalibrated(CalibrationStore.DEFAULT_PROFILE)
                        val ok = when {
                            clean.isEmpty() -> false
                            fresh -> calibrate.renameProfile(CalibrationStore.DEFAULT_PROFILE, clean)
                            else -> calibrate.addProfile(clean)
                        }
                        if (ok) step = if (streaming) Step.CALIBRATE else Step.CONNECT
                        else nameError = if (clean.isEmpty()) "Type a name" else "That name is taken. Pick it below, or use another."
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Continue") }
                val existing = profiles.filter { it != CalibrationStore.DEFAULT_PROFILE || calibrate.isCalibrated(it) }
                if (existing.isNotEmpty()) {
                    Text("Used it before? Continue as", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        existing.forEach { p ->
                            AssistChip(onClick = {
                                calibrate.selectProfile(p)
                                if (calibrate.isCalibrated(p)) onFinish() else step = if (streaming) Step.CALIBRATE else Step.CONNECT
                            }, label = { Text(p) })
                        }
                    }
                }
            }

            Step.CONNECT -> {
                Title("Connect the glove", "Turn the glove on, then pick it from the paired devices. No glove yet? The simulator stands in for it.")
                if (streaming) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Text("Connected: ${connectionName(glove.connection)}", Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                    }
                    Button(onClick = { step = Step.CALIBRATE }, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
                } else {
                    Button(onClick = onConnectGlove, modifier = Modifier.fillMaxWidth()) { Text("Connect glove") }
                    OutlinedButton(onClick = monitor::connectSimulator, modifier = Modifier.fillMaxWidth()) { Text("Use the simulator") }
                }
            }

            Step.CALIBRATE -> CalibrateStep(calibrateState, calibrate, translateState, streaming, onBack = { step = Step.CONNECT }) { step = Step.TRY }

            Step.TRY -> {
                Title("Try three signs", "Hold each one still for a moment. A tick means the app read it.")
                Hand3D(r?.bend, translateState.frame, height = 200.dp)
                Text(r?.stable?.label?.let { "Reading $it" } ?: "Make a sign", style = MaterialTheme.typography.titleMedium)
                TRY_SIGNS.forEach { s ->
                    val done = s.name in tried
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (done) "✓" else "○", fontSize = 24.sp, modifier = Modifier.padding(end = 16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(TRY_HINTS[s].orEmpty(), style = MaterialTheme.typography.bodyMedium)
                            }
                            if (glove.isSimulator) TextButton(onClick = { monitor.setSimulatorPose(s.name) }) { Text("Make it") }
                        }
                    }
                }
                Button(onClick = { step = Step.DONE }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (tried.size == TRY_SIGNS.size) "Continue" else "Skip")
                }
                if (tried.isEmpty() && r != null && r.stable == null) {
                    TextButton(onClick = { step = Step.CALIBRATE }) { Text("Nothing is being read? Calibrate again") }
                }
            }

            Step.DONE -> {
                Spacer(Modifier.height(24.dp))
                Text("You're all set", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(
                    "Signs you make build a sentence on Translate. Hold A (a fist) for 2 s to finish it, or wave an open hand side to side to clear it. " +
                        "Others can set up their own hand from the person button at the top.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Button(onClick = { if (glove.isSimulator) monitor.setSimulatorPose(null); onFinish() }, modifier = Modifier.fillMaxWidth()) { Text("Start translating") }
            }
        }
    }
}

@Composable
private fun CalibrateStep(
    ui: CalibrateUiState,
    calibrate: CalibrateViewModel,
    translateState: TranslateUiState,
    streaming: Boolean,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    Title("Teach it your hand", "Two poses, 2 seconds each: a flat hand, then a fist. The app learns where each of your fingers is straight and fully bent.")
    val pose = when (ui.phase) {
        Phase.READY_FIST, Phase.CAPTURE_FIST -> DoubleArray(5) { 1.0 }
        else -> DoubleArray(5)
    }
    val candidate = ui.candidate
    when {
        ui.busy -> {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(ui.phase.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { ui.progress }, modifier = Modifier.fillMaxWidth())
                }
            }
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Do this", style = MaterialTheme.typography.labelMedium)
                    Hand3D(pose, null, height = 160.dp)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your hand", style = MaterialTheme.typography.labelMedium)
                    Hand3D(translateState.recognition?.bend, translateState.frame, height = 160.dp)
                }
            }
            TextButton(onClick = calibrate::cancel) { Text("Cancel") }
        }
        candidate != null -> {
            val ok = candidate.isUsable
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (ok) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                ),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (ok) "Every finger moved well" else "Some fingers barely moved", style = MaterialTheme.typography.titleMedium)
                    ui.issues.forEach { Text("${it.finger.label}: ${it.message}", style = MaterialTheme.typography.bodySmall) }
                    if (!ok) Text("Check that sensor sits snugly over the knuckle, then try again.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { calibrate.saveCandidate(); onDone() }, enabled = ok, modifier = Modifier.fillMaxWidth()) { Text("Save and continue") }
            OutlinedButton(onClick = calibrate::startCalibration, modifier = Modifier.fillMaxWidth()) { Text("Redo") }
        }
        else -> {
            Hand3D(pose, null, height = 180.dp)
            ui.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = calibrate::startCalibration, enabled = streaming, modifier = Modifier.fillMaxWidth()) { Text("Start calibration") }
            if (!streaming) TextButton(onClick = onBack) { Text("Connect the glove first") }
        }
    }
}

@Composable
private fun Title(title: String, body: String) {
    Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun StepDots(step: Step) {
    val steps = listOf(Step.NAME, Step.CONNECT, Step.CALIBRATE, Step.TRY)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        steps.forEach { s ->
            LinearProgressIndicator(
                progress = { if (s.ordinal <= step.ordinal) 1f else 0f },
                modifier = Modifier.weight(1f).height(4.dp),
            )
        }
    }
}

private fun connectionName(c: ConnectionState): String = when (c) {
    is ConnectionState.Streaming -> c.name
    is ConnectionState.Connecting -> c.name
    is ConnectionState.Reconnecting -> "reconnecting"
    ConnectionState.Disconnected -> "nothing"
}
