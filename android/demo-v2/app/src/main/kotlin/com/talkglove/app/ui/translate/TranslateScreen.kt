package com.talkglove.app.ui.translate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkglove.app.data.ConnectionState
import com.talkglove.app.data.GloveState
import com.talkglove.app.ui.common.BendBars
import com.talkglove.app.ui.common.SimulatorPosePicker
import com.talkglove.app.ui.monitor.MonitorViewModel
import com.talkglove.classifier.Motion
import com.talkglove.classifier.ShapeMatcher
import com.talkglove.tg1.SimPose
import java.util.Locale

/** Live Translate: the current sign, the sentence so far, and speech. */
@Composable
fun TranslateScreen(
    glove: GloveState,
    ui: TranslateUiState,
    actions: TranslateViewModel,
    monitor: MonitorViewModel,
    simulatorPoses: List<SimPose>,
    onConnectGlove: () -> Unit,
) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (glove.connection == ConnectionState.Disconnected) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Not connected", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onConnectGlove) { Text("Connect glove") }
                        OutlinedButton(onClick = monitor::connectSimulator) { Text("Start simulator") }
                    }
                }
            }
        }
        if (!ui.calibrated) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Text(
                    "Using the nominal calibration. Calibrate (flat hand, then fist) for reliable signs.",
                    Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        CurrentSign(ui)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Sentence", style = MaterialTheme.typography.labelLarge)
                Text(
                    TranslateViewModel.transcriptText(ui.transcript).ifEmpty { "…" },
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = actions::speakTranscript, enabled = ui.ttsReady && ui.transcript.isNotEmpty()) { Text("Speak") }
                    OutlinedButton(onClick = actions::backspace, enabled = ui.transcript.isNotEmpty()) { Text("⌫") }
                    TextButton(onClick = actions::clearTranscript, enabled = ui.transcript.isNotEmpty()) { Text("Clear") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (ui.ttsReady) "Speak each sign as it is recognised" else "Text-to-speech is not available",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(checked = ui.autoSpeak, onCheckedChange = actions::setAutoSpeak, enabled = ui.ttsReady)
                }
                Text(
                    "The CLEAR gesture (open hand, side-to-side wave) empties the sentence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (glove.isSimulator) {
            SimulatorPosePicker(simulatorPoses, glove.simulatorFixedPoseId, glove.simulatorPose, monitor::setSimulatorPose)
        }
    }
}

@Composable
private fun CurrentSign(ui: TranslateUiState) {
    val r = ui.recognition
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                r?.stable?.label ?: "—",
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = if (r?.stable != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                when (val raw = r?.raw) {
                    null -> if (r == null) "Waiting for frames" else "Not a sign (closest shape ${r.shape.best.name.lowercase(Locale.US)})"
                    else -> "Reading ${raw.label}"
                } + motionText(r?.motion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { (r?.shape?.confidence ?: 0.0).toFloat() }, modifier = Modifier.fillMaxWidth())
            Text(
                r?.let {
                    String.format(
                        Locale.US, "match distance %.2f (reject above %.1f) · margin %.2f (reject below %.1f)",
                        it.shape.distance, ShapeMatcher.REJECT_DIST, it.shape.margin, ShapeMatcher.REJECT_MARGIN,
                    )
                } ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            BendBars(r?.bend)
        }
    }
}

private fun motionText(m: Motion?): String = when (m) {
    Motion.NOD -> " · nodding"
    Motion.WAVE -> " · waving"
    Motion.MOVING -> " · moving"
    Motion.STILL, null -> ""
}
