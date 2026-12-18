package com.talkglove.app.ui.translate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.talkglove.classifier.Command
import com.talkglove.classifier.Explanation
import com.talkglove.classifier.Sign
import com.talkglove.classifier.FingerCheck
import com.talkglove.classifier.Recognition
import com.talkglove.classifier.Transcript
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
import com.talkglove.app.ui.common.Hand3D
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
                    "Not calibrated for this person yet. Calibrate (flat hand, then fist) for reliable signs.",
                    Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        CurrentSign(ui)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show why", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(checked = ui.showWhy, onCheckedChange = actions::setShowWhy)
        }

        SentenceCard(ui, actions)
        ShortcutsCard(ui, actions)
        if (ui.showWhy) ui.recognition?.let { WhyCard(it) }
        if (ui.history.isNotEmpty()) HistoryCard(ui, actions)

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
            val customWord = ui.custom?.raw?.word
            Text(
                customWord ?: r?.stable?.label ?: "—",
                fontSize = if ((customWord?.length ?: 0) > 8) 44.sp else 64.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = if (customWord != null || r?.stable != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (customWord != null) "Your sign \"$customWord\"" else when (val raw = r?.raw) {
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
            ui.shortcutProgress?.let { (command, p) ->
                Spacer(Modifier.height(8.dp))
                Text("Keep holding: ${command.label.lowercase()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                LinearProgressIndicator(progress = { p.toFloat() }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.tertiary)
            }
            ui.shortcutNote?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary) }
            Spacer(Modifier.height(8.dp))
            Hand3D(r?.bend, ui.frame)
        }
    }
}

private fun motionText(m: Motion?): String = when (m) {
    Motion.NOD -> " · nodding"
    Motion.WAVE -> " · waving"
    Motion.MOVING -> " · moving"
    Motion.STILL, null -> ""
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SentenceCard(ui: TranslateUiState, actions: TranslateViewModel) {
    var showToListener by remember { mutableStateOf(false) }
    val text = Transcript.display(ui.transcript)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Sentence", style = MaterialTheme.typography.labelLarge)
            Text(
                text.ifEmpty { "…" },
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = actions::finishSentence, enabled = ui.transcript.isNotEmpty()) { Text("Done") }
                OutlinedButton(onClick = actions::speakTranscript, enabled = ui.ttsReady && ui.transcript.isNotEmpty()) { Text("Speak") }
                OutlinedButton(onClick = actions::backspace, enabled = ui.transcript.isNotEmpty()) { Text("Undo") }
                OutlinedButton(onClick = { showToListener = true }, enabled = ui.transcript.isNotEmpty() || ui.history.isNotEmpty()) { Text("Show") }
                TextButton(onClick = actions::clearTranscript, enabled = ui.transcript.isNotEmpty()) { Text("Clear") }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (ui.ttsReady) "Speak" else "Speak (text-to-speech is not available)",
                style = MaterialTheme.typography.labelMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeakMode.entries.forEach { mode ->
                    FilterChip(
                        selected = ui.speakMode == mode,
                        onClick = { actions.setSpeakMode(mode) },
                        label = { Text(mode.label) },
                        enabled = ui.ttsReady || mode == SpeakMode.OFF,
                    )
                }
            }
            Text("Finish the sentence after a pause of", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 2, 3, 5).forEach { s ->
                    FilterChip(
                        selected = ui.autoFinishSeconds == s,
                        onClick = { actions.setAutoFinishSeconds(s) },
                        label = { Text(if (s == 0) "Never" else "$s s") },
                    )
                }
            }
            Text(
                "The CLEAR gesture (open hand, side-to-side wave) throws the sentence away. Letters run together into one word.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (showToListener) {
        ShowToListener(text.ifEmpty { ui.history.firstOrNull()?.let(Transcript::display).orEmpty() }) { showToListener = false }
    }
}

/** Full-screen sentence in large type, to turn the phone toward the person being spoken to. */
@Composable
private fun ShowToListener(text: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().clickable(onClick = onDismiss), color = MaterialTheme.colorScheme.primaryContainer) {
            Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text,
                    fontSize = if (text.length < 20) 64.sp else 44.sp,
                    lineHeight = if (text.length < 20) 72.sp else 52.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(ui: TranslateUiState, actions: TranslateViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Earlier", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = actions::clearHistory) { Text("Clear") }
            }
            ui.history.forEach { signs ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Transcript.display(signs), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { actions.speak(signs) }, enabled = ui.ttsReady) { Text("Speak") }
                }
            }
        }
    }
}

/** Why the recognizer said what it said: the reason, each finger against the closest shape, the IMU. */
@Composable
private fun WhyCard(r: Recognition) {
    val e = Explanation.of(r)
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Why", style = MaterialTheme.typography.labelLarge)
            Text(e.headline, style = MaterialTheme.typography.titleSmall)
            if (r.raw != null && r.stable != r.raw) {
                LinearProgressIndicator(progress = { r.holdProgress.toFloat() }, modifier = Modifier.fillMaxWidth())
            }
            e.fingers.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(FINGER_NAMES[f.finger], Modifier.width(56.dp), style = MaterialTheme.typography.bodySmall)
                    BoxWithConstraints(Modifier.weight(1f).height(14.dp)) {
                        LinearProgressIndicator(
                            progress = { f.bend.toFloat() },
                            modifier = Modifier.fillMaxSize(),
                            color = if (f.isOff) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        )
                        // Where the closest shape wants this finger.
                        Box(
                            Modifier.fillMaxHeight().width(3.dp)
                                .offset(x = (maxWidth - 3.dp) * FingerCheck.levelOf(f.wanted).toFloat())
                                .background(MaterialTheme.colorScheme.onSecondaryContainer),
                        )
                    }
                    Text(" ${f.wanted}", Modifier.width(20.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            e.details.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private val FINGER_NAMES = listOf("Thumb", "Index", "Middle", "Ring", "Little")

/** Gesture shortcuts: which sign, held for 2 s, runs which command. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortcutsCard(ui: TranslateUiState, actions: TranslateViewModel) {
    var open by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Gesture shortcuts", style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (!ui.shortcutsOn) "Off" else ui.shortcuts.entries.joinToString(" · ") { "hold ${it.value.label}: ${it.key.label.lowercase()}" }.ifEmpty { "None set" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = ui.shortcutsOn, onCheckedChange = actions::setShortcutsOn)
            }
            TextButton(onClick = { open = !open }) { Text(if (open) "Done editing" else "Edit shortcuts") }
            if (open) {
                Text(
                    "Hold the sign steady for 2 s. It types itself first, then the shortcut takes it back and runs. The CLEAR wave always clears.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Command.entries.forEach { c ->
                    Text(c.label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = ui.shortcuts[c] == null, onClick = { actions.bindShortcut(c, null) }, label = { Text("Off") })
                        SHORTCUT_SIGNS.forEach { sign ->
                            FilterChip(selected = ui.shortcuts[c] == sign, onClick = { actions.bindShortcut(c, sign) }, label = { Text(sign.label) })
                        }
                    }
                }
            }
        }
    }
}

/** Still signs that make good shortcuts. Motion signs are left out: they are words people sign often. */
private val SHORTCUT_SIGNS = listOf(Sign.A, Sign.B, Sign.FIVE, Sign.C, Sign.I, Sign.Y, Sign.W, Sign.V)
