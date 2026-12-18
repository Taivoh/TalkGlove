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
import androidx.compose.material3.Card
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
        Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (ui.busy) PromptCard(ui, actions::cancel)
        ui.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

        Section("Calibration") {
            Text(
                "Records 2 s of a flat hand, then 2 s of a fist, and stores each finger's counts. " +
                    "Bending lowers the count, so flat is the high end.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            CalibrationTable(
                title = if (ui.saved != null) "Saved" else "Not calibrated: using nominal values",
                cal = ui.saved ?: FlexCalibration.DEFAULT,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = actions::startCalibration, enabled = !ui.busy) { Text("Calibrate") }
                if (ui.saved != null) TextButton(onClick = actions::resetToDefault, enabled = !ui.busy) { Text("Reset") }
            }
        }

        ui.candidate?.let { cal ->
            Section("New calibration") {
                CalibrationTable("Captured", cal)
                ui.issues.forEach {
                    Text(
                        "${it.finger.label}: ${it.message}",
                        color = if (it.fatal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = actions::saveCandidate, enabled = cal.isUsable) { Text("Save") }
                    OutlinedButton(onClick = actions::discardCandidate) { Text("Discard") }
                }
            }
        }

        Section("Guided session") {
            Text(
                "Asks for every sign twice in a random order (get ready 2 s, hold 2 s, about 2 minutes), records it, " +
                    "then shows how well the recognizer did for ${ui.user.replace('_', ' ')}. The recordings join the CSV below.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { actions.startGuidedSession() }, enabled = !ui.busy) { Text("Start guided session") }
            ui.guidedReport?.let { GuidedReportView(it) }
        }

        CustomSignsSection(ui, actions)

        Section("Record labelled samples") {
            Text(
                "Each recording is 2 s of one sign, saved with the same columns as tools/collect.py, " +
                    "so the CSV works with analyze.py and recognize.py. Calibration runs are included as CAL_FLAT and CAL_FIST.",
                style = MaterialTheme.typography.bodyMedium,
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
                Button(onClick = actions::recordSample, enabled = !ui.busy) { Text("Record ${ui.label}") }
                OutlinedButton(
                    onClick = { exportLauncher.launch(actions.suggestedFileName()) },
                    enabled = ui.recordedFrames > 0 && !ui.busy,
                ) { Text("Export CSV") }
            }
            Spacer(Modifier.height(8.dp))
            Text("${ui.recordedFrames} frames recorded", fontFamily = FontFamily.Monospace)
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
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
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
            LinearProgressIndicator(progress = { ui.progress }, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    }
}

@Composable
private fun CalibrationTable(title: String, cal: FlexCalibration) {
    Text(title, style = MaterialTheme.typography.labelLarge)
    Row(Modifier.fillMaxWidth()) {
        Text("", Modifier.width(64.dp))
        listOf("Flat", "Fist", "Span").forEach {
            Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
        }
    }
    Finger.entries.forEachIndexed { i, finger ->
        Row(Modifier.fillMaxWidth()) {
            Text(finger.label, Modifier.width(64.dp))
            listOf(cal.flat[i], cal.fist[i], cal.flat[i] - cal.fist[i]).forEach {
                Text(it.toString(), Modifier.weight(1f), fontFamily = FontFamily.Monospace)
            }
        }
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
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            content()
        }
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
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ok < n) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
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
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = word,
                onValueChange = { word = it },
                label = { Text("Word") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = { actions.recordCustomSign(word) }, enabled = !ui.busy && word.isNotBlank()) { Text("Record") }
        }
        signs.forEach { s ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.word, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text(
                    s.levels.joinToString(" ") { l -> if (l < 0.25) "S" else if (l < 0.75) "H" else "B" },
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = { actions.deleteCustomSign(s.word) }) { Text("Delete") }
            }
        }
        Text(
            "With the simulator, pick Horns or Three in the pose picker to try it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
