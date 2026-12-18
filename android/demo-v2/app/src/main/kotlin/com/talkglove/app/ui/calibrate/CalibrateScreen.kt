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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.talkglove.app.data.GloveState
import com.talkglove.app.ui.common.SimulatorPosePicker
import com.talkglove.app.ui.monitor.MonitorViewModel
import com.talkglove.classifier.FlexCalibration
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
            Text(ui.phase.prompt, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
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
