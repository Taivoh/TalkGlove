package com.talkglove.app.ui.calibrate

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.talkglove.app.ui.common.TgCard
import com.talkglove.app.ui.common.TgIcon
import com.talkglove.app.ui.common.TgIcons
import com.talkglove.app.ui.common.ThinBar
import com.talkglove.app.ui.common.TonalButton
import com.talkglove.app.ui.theme.MonoStyle
import com.talkglove.app.ui.theme.Tg
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.talkglove.app.data.GloveState
import com.talkglove.app.ui.common.SimulatorPosePicker
import com.talkglove.app.ui.monitor.MonitorViewModel
import com.talkglove.classifier.FlexCalibration
import com.talkglove.classifier.Sign
import com.talkglove.tg1.Finger
import com.talkglove.tg1.SimPose

/** Per-finger calibration (flat, then fist) and labelled recordings exported as CSV. */
@Composable
fun CalibrateScreen(
    glove: GloveState,
    ui: CalibrateUiState,
    actions: CalibrateViewModel,
    monitor: MonitorViewModel,
    simulatorPoses: List<SimPose>,
) {
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) actions.exportTo(uri)
    }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ui.busy) PromptCard(ui, actions::cancel)
        ui.message?.let { Text(it, color = Tg.Accent, style = MaterialTheme.typography.labelLarge) }

        Section("Calibration", trailing = { SavedPill(ui.saved != null) }) {
            Text(
                "Records 2 s of a flat hand, then 2 s of a fist, and stores each finger's counts. " +
                    "Bending lowers the count, so flat is the high end." + if (ui.saved == null) " Until then, nominal values are used." else "",
                style = MaterialTheme.typography.bodyMedium,
                color = Tg.Muted,
            )
            Spacer(Modifier.height(8.dp))
            CalibrationTable(cal = ui.saved ?: FlexCalibration.DEFAULT)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = actions::startCalibration, enabled = !ui.busy, shape = RoundedCornerShape(16.dp)) { Text("Calibrate") }
                if (ui.saved != null) TextButton(onClick = actions::resetToDefault, enabled = !ui.busy) { Text("Reset", color = Tg.Muted) }
            }
        }

        ui.candidate?.let { cal ->
            Section("New calibration") {
                CalibrationTable(cal)
                ui.issues.forEach {
                    Text(
                        "${it.finger.label}: ${it.message}",
                        color = if (it.fatal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = actions::saveCandidate, enabled = cal.isUsable, shape = RoundedCornerShape(16.dp)) { Text("Save") }
                    TextButton(onClick = actions::discardCandidate) { Text("Discard", color = Tg.Muted) }
                }
            }
        }

        Section("Guided session") {
            Text(
                "Asks for every sign twice in a random order (get ready 2 s, hold 2 s, about 2 minutes), records it, " +
                    "then shows how well the recognizer did for ${ui.user.replace('_', ' ')}. The recordings join the CSV below.",
                style = MaterialTheme.typography.bodyMedium,
                color = Tg.Muted,
            )
            Spacer(Modifier.height(12.dp))
            TonalButton("Start guided session", { actions.startGuidedSession() }, Modifier.fillMaxWidth(), enabled = !ui.busy)
            ui.guidedReport?.let { GuidedReportView(it) }
        }

        CustomSignsSection(ui, actions)

        Section("Record labelled samples") {
            Text(
                "Each recording is 2 s of one sign, saved with the same columns as tools/collect.py, " +
                    "so the CSV works with analyze.py and recognize.py. Calibration runs are included as CAL_FLAT and CAL_FIST.",
                style = MaterialTheme.typography.bodyMedium,
                color = Tg.Muted,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ui.user,
                    onValueChange = actions::setUser,
                    label = { Text("User") },
                    singleLine = true,
                    modifier = Modifier.width(120.dp),
                )
                LabelPicker(ui.label, actions::setLabel)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = actions::recordSample, enabled = !ui.busy, shape = RoundedCornerShape(16.dp)) { Text("Record ${ui.label}") }
                OutlinedButton(
                    shape = RoundedCornerShape(16.dp),
                    onClick = { exportLauncher.launch(actions.suggestedFileName()) },
                    enabled = ui.recordedFrames > 0 && !ui.busy,
                ) { Text("Export CSV") }
            }
            Spacer(Modifier.height(8.dp))
            Text("${ui.recordedFrames} frames recorded", style = MonoStyle, color = Tg.Muted)
            if (ui.reps.isNotEmpty()) {
                Text(
                    ui.reps.entries.joinToString("  ") { "${it.key}×${it.value}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = actions::clearRecordings, enabled = !ui.busy) { Text("Clear recordings") }
            }
        }

        if (glove.isSimulator) {
            SimulatorPosePicker(simulatorPoses, glove.simulatorFixedPoseId, glove.simulatorPose, monitor::setSimulatorPose)
        }
    }
}

@Composable
private fun PromptCard(ui: CalibrateUiState, onCancel: () -> Unit) {
    TgCard(color = Tg.Tint) {
        Column {
            val sign = ui.promptSign
            if (sign != null) {
                Text("Sign ${ui.guidedStep} of ${ui.guidedTotal}", style = MaterialTheme.typography.labelLarge)
                Text(
                    if (ui.phase == Phase.READY_SIGN) "Get ready: ${sign.label}" else "Hold ${sign.label}",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(SIGN_HINTS[sign].orEmpty(), style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(ui.phase.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            ThinBar(ui.progress, height = 6.dp)
            TextButton(onClick = onCancel) { Text("Cancel", color = Tg.Muted) }
        }
    }
}

/** Flat, fist and span per finger, with a slim bar beside each span: teal when wide, amber when too narrow. */
@Composable
private fun CalibrationTable(cal: FlexCalibration) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("", Modifier.width(64.dp))
        listOf("Flat", "Fist", "Span").forEach {
            Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Tg.Muted, textAlign = TextAlign.End)
        }
        Spacer(Modifier.width(66.dp))
    }
    Finger.entries.forEachIndexed { i, finger ->
        val span = cal.flat[i] - cal.fist[i]
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(finger.label, Modifier.width(64.dp), style = MaterialTheme.typography.bodyMedium, color = Tg.Muted)
            listOf(cal.flat[i], cal.fist[i], span).forEach {
                Text(it.toString(), Modifier.weight(1f), style = MonoStyle.copy(fontSize = 14.sp), textAlign = TextAlign.End)
            }
            Spacer(Modifier.width(10.dp))
            ThinBar(span / 250f, Modifier.width(56.dp), color = if (span >= MIN_SPAN) Tg.Accent else Tg.Warning, height = 6.dp)
        }
    }
}

/** Below this many counts between flat and fist, a finger is flagged (same rule as onboarding's check). */
private const val MIN_SPAN = 40

@Composable
private fun SavedPill(saved: Boolean) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (saved) Tg.Pill else Tg.Warning.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (saved) TgIcon(TgIcons.Check, size = 14.dp, tint = Tg.Accent)
        Text(if (saved) " Saved" else "Not saved", style = MaterialTheme.typography.labelMedium, color = if (saved) Tg.Accent else Tg.Warning)
    }
}

@Composable
private fun LabelPicker(label: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text("Sign: $label") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            LABELS.forEach { l -> DropdownMenuItem(text = { Text(l) }, onClick = { open = false; onPick(l) }) }
        }
    }
}

@Composable
private fun Section(title: String, trailing: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    TgCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            trailing?.invoke()
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun GuidedReportView(r: GuidedReport) {
    Spacer(Modifier.height(12.dp))
    Text(
        String.format(java.util.Locale.US, "%s: %.0f%% correct (%d signs)", r.person, r.accuracy * 100, r.trials),
        style = MaterialTheme.typography.titleMedium,
    )
    if (!r.calibrated) {
        Text("Not calibrated: calibrate first for a fair result.", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(4.dp))
    r.perSign.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { (sign, ok, n) ->
                Text(
                    "${sign.label} $ok/$n",
                    Modifier.weight(1f),
                    style = MonoStyle,
                    color = if (ok < n) Tg.Error else Tg.Text,
                )
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (r.misses.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text(
            "Misses were read as: " + r.misses.joinToString(", ") { (p, n) -> (if (p == Sign.UNKNOWN_LABEL) "no sign" else p) + " ×$n" },
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** How to make each sign, shown during the guided session. */
private val SIGN_HINTS: Map<Sign, String> = mapOf(
    Sign.I to "Little finger up, the rest in a fist",
    Sign.L to "Thumb and index out in an L",
    Sign.W to "Index, middle and ring up, thumb holds the little finger",
    Sign.Y to "Thumb and little finger out",
    Sign.I_LOVE_YOU to "Thumb, index and little finger out",
    Sign.V to "Index and middle up in a V",
    Sign.A to "Fist, thumb at the side, keep still",
    Sign.C to "Curve every finger into a C",
    Sign.D to "Index up, thumb half bent toward the others",
    Sign.F to "Thumb and index half bent together, three fingers up",
    Sign.B to "Flat hand, thumb folded across the palm, keep still",
    Sign.FIVE to "Flat hand, thumb out, keep still",
    Sign.YES to "Fist, nod the wrist up and down",
    Sign.HELLO to "Open hand, move it out from the forehead",
    Sign.CLEAR to "Open hand, wave side to side",
)

@Composable
private fun CustomSignsSection(ui: CalibrateUiState, actions: CalibrateViewModel) {
    val signs by actions.customSigns.collectAsStateWithLifecycle()
    var word by remember { mutableStateOf("") }
    Section("Custom signs") {
        Text(
            "Make a still hand shape that isn't one of the 15 signs, give it a word, and record it for 2 s. " +
                "Translate then reads that shape as your word. Calibrate first, so the shape is stored as bend, not raw counts.",
            style = MaterialTheme.typography.bodyMedium,
            color = Tg.Muted,
        )
        Spacer(Modifier.height(12.dp))
        // Field and button stacked full width, so neither is cramped.
        OutlinedTextField(
            value = word,
            onValueChange = { word = it },
            label = { Text("Word") },
            placeholder = { Text("For example: Water") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        TonalButton("Record 2 s", { actions.recordCustomSign(word) }, Modifier.fillMaxWidth(), enabled = !ui.busy && word.isNotBlank())
        signs.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.word, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(
                    s.levels.joinToString(" ") { l -> if (l < 0.25) "S" else if (l < 0.75) "H" else "B" },
                    style = MonoStyle,
                    color = Tg.Muted,
                )
                TextButton(onClick = { actions.deleteCustomSign(s.word) }) { Text("Delete", color = Tg.Muted) }
            }
        }
        Text(
            "With the simulator, pick Horns or Three in the pose picker to try it.",
            style = MaterialTheme.typography.bodySmall,
            color = Tg.Faint,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
