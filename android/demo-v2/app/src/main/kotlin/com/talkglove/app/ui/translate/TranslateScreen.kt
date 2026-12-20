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
import androidx.compose.material3.MaterialTheme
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
import com.talkglove.app.ui.common.SectionLabel
import com.talkglove.app.ui.common.SegmentedPills
import com.talkglove.app.ui.theme.Tg
import com.talkglove.app.ui.common.SimulatorPosePicker
import com.talkglove.app.ui.monitor.MonitorViewModel
import com.talkglove.classifier.Motion
import com.talkglove.classifier.ShapeMatcher
import com.talkglove.tg1.SimPose
import java.util.Locale
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import com.talkglove.app.ui.common.TgCard
import com.talkglove.app.ui.common.TgIcon
import com.talkglove.app.ui.common.TgIcons
import com.talkglove.app.ui.common.ThinBar
import com.talkglove.app.ui.common.TonalButton
import com.talkglove.app.ui.common.pressable
import com.talkglove.app.ui.common.tealGlow
import com.talkglove.app.ui.theme.MonoStyle

/** Live Translate: the current sign on a lit 3D hand, the sentence so far, and speech. Settings live in a sheet. */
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
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (glove.connection == ConnectionState.Disconnected) {
            TgCard {
                Text("Not connected", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onConnectGlove, shape = RoundedCornerShape(16.dp)) { Text("Connect glove") }
                    TonalButton("Start simulator", monitor::connectSimulator)
                }
            }
        }
        if (!ui.calibrated) {
            TgCard(color = Tg.Warning.copy(alpha = 0.12f), padding = 12.dp) {
                Text(
                    "Not calibrated for this person yet. Calibrate (flat hand, then fist) for reliable signs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Tg.Text,
                )
            }
        }

        CurrentSign(ui, actions)
        SentenceCard(ui, actions)
        if (ui.history.isNotEmpty()) HistoryCard(ui, actions)

        if (glove.isSimulator) {
            SimulatorPosePicker(simulatorPoses, glove.simulatorFixedPoseId, glove.simulatorPose, monitor::setSimulatorPose)
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** The hero: the accepted sign, a thin hold bar filling under it, the live hand and a "Show why" drawer. */
@Composable
private fun CurrentSign(ui: TranslateUiState, actions: TranslateViewModel) {
    val r = ui.recognition
    val customWord = ui.custom?.raw?.word
    val word = customWord ?: r?.stable?.label ?: "—"
    TgCard(padding = 18.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                word,
                style = if (word.length > 8) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayLarge,
                color = if (customWord != null || r?.stable != null) Tg.Text else Color(0xFF3A4757),
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Spacer(Modifier.height(12.dp))
            // Fills while a sign is held, so the 300-700 ms hold is visible.
            ThinBar(if (r?.raw != null) r.holdProgress.toFloat() else 0f, Modifier.fillMaxWidth(0.6f))
            Spacer(Modifier.height(8.dp))
            Text(
                readingText(r, customWord),
                style = MaterialTheme.typography.bodyMedium,
                color = Tg.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.heightIn(min = 22.dp),
            )
            ui.shortcutProgress?.let { (command, p) ->
                Spacer(Modifier.height(6.dp))
                Text("Keep holding: ${command.label.lowercase()}", style = MaterialTheme.typography.labelMedium, color = Tg.Warning)
                ThinBar(p.toFloat(), Modifier.fillMaxWidth(0.6f).padding(top = 4.dp), color = Tg.Warning)
            }
            ui.shortcutNote?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = Tg.Accent, modifier = Modifier.padding(top = 6.dp)) }
            Hand3D(r?.bend, ui.frame, Modifier.padding(top = 4.dp).tealGlow(), height = 210.dp)
            Row(
                Modifier.clip(RoundedCornerShape(50)).pressable { actions.setShowWhy(!ui.showWhy) }.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (ui.showWhy) "Hide why" else "Show why", style = MaterialTheme.typography.labelMedium, color = Tg.Muted)
                TgIcon(TgIcons.ChevronDown, Modifier.padding(start = 4.dp).rotate(if (ui.showWhy) 180f else 0f), size = 16.dp, tint = Tg.Muted)
            }
        }
        if (ui.showWhy) r?.let { WhyPanel(it) }
    }
}

/** One short line under the word: only what the word itself doesn't already say. */
private fun readingText(r: Recognition?, customWord: String?): String = when {
    customWord != null -> "Your sign \"$customWord\""
    r == null -> "Waiting for the glove"
    r.raw == null -> "Not a sign · closest ${r.shape.best.name.lowercase(Locale.US)}" + motionText(r.motion)
    r.raw != r.stable -> "Keep holding…"
    else -> motionText(r.motion).removePrefix(" · ").replaceFirstChar { it.titlecase(Locale.US) }
}

private fun motionText(m: Motion?): String = when (m) {
    Motion.NOD -> " · nodding"
    Motion.WAVE -> " · waving"
    Motion.MOVING -> " · moving"
    Motion.STILL, null -> ""
}

@Composable
private fun SentenceCard(ui: TranslateUiState, actions: TranslateViewModel) {
    var showToListener by remember { mutableStateOf(false) }
    val text = Transcript.display(ui.transcript)
    val has = ui.transcript.isNotEmpty()
    TgCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Sentence", Modifier.weight(1f))
            // Clear is small and tucked away, so it isn't hit by mistake.
            IconButton(onClick = actions::clearTranscript, enabled = has, modifier = Modifier.size(32.dp)) {
                TgIcon(TgIcons.Close, size = 18.dp, tint = if (has) Tg.Muted else Tg.Faint, contentDescription = "Clear sentence")
            }
        }
        Text(
            text.ifEmpty { "Start signing…" },
            Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(top = 2.dp, bottom = 12.dp),
            style = MaterialTheme.typography.headlineSmall,
            color = if (has) Tg.Text else Color(0xFF3A4757),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = actions::speakTranscript,
                enabled = ui.ttsReady && has,
                modifier = Modifier.weight(1.3f).height(48.dp),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
            ) { TgIcon(TgIcons.Speaker, size = 18.dp); Spacer(Modifier.width(6.dp)); Text("Speak", style = MaterialTheme.typography.labelLarge) }
            TonalButton("Done", actions::finishSentence, Modifier.weight(1f), enabled = has, icon = TgIcons.Check)
            TonalButton("Undo", actions::backspace, Modifier.weight(1f), enabled = has, icon = TgIcons.Undo)
            FilledTonalIconButton(
                onClick = { showToListener = true },
                enabled = has || ui.history.isNotEmpty(),
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
            ) { TgIcon(TgIcons.Expand, size = 18.dp, contentDescription = "Show in large text") }
        }
        if (!ui.ttsReady) Text("No text-to-speech on this phone", style = MaterialTheme.typography.bodySmall, color = Tg.Faint, modifier = Modifier.padding(top = 8.dp))
    }
    if (showToListener) {
        ShowToListener(text.ifEmpty { ui.history.firstOrNull()?.let(Transcript::display).orEmpty() }) { showToListener = false }
    }
}

/**
 * Speak mode, auto-finish pause and gesture shortcuts, moved off the live screen into a sheet opened
 * from the gear in the top bar.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TranslateSettingsSheet(ui: TranslateUiState, actions: TranslateViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Tg.Card, scrimColor = Color.Black.copy(alpha = 0.55f)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Translate settings", style = MaterialTheme.typography.titleLarge)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(if (ui.ttsReady) "Speak" else "Speak (no text-to-speech)")
                SegmentedPills(SpeakMode.entries, ui.speakMode, { it.label }, actions::setSpeakMode)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Finish the sentence after a pause of")
                SegmentedPills(listOf(0, 2, 3, 5), ui.autoFinishSeconds, { if (it == 0) "Never" else "$it s" }, actions::setAutoFinishSeconds)
            }
            ShortcutsBlock(ui, actions)
            Text(
                "The CLEAR gesture (open hand, side-to-side wave) throws the sentence away. Letters run together into one word.",
                style = MaterialTheme.typography.bodySmall,
                color = Tg.Muted,
            )
        }
    }
}

/** Full-screen sentence in large type, to turn the phone toward the person being spoken to. */
@Composable
private fun ShowToListener(text: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().clickable(onClick = onDismiss), color = Tg.Background) {
            Box(Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text,
                    fontSize = if (text.length < 20) 64.sp else 44.sp,
                    lineHeight = if (text.length < 20) 72.sp else 52.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = Tg.Text,
                )
            }
        }
    }
}

@Composable
private fun HistoryCard(ui: TranslateUiState, actions: TranslateViewModel) {
    TgCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Earlier", Modifier.weight(1f))
            TextButton(onClick = actions::clearHistory) { Text("Clear", color = Tg.Muted) }
        }
        ui.history.forEach { signs ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Transcript.display(signs), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                IconButton(onClick = { actions.speak(signs) }, enabled = ui.ttsReady) { TgIcon(TgIcons.Speaker, size = 18.dp, tint = Tg.Muted, contentDescription = "Speak") }
            }
        }
    }
}

/** Why the recognizer said what it said: the reason, the raw distance and margin, each finger against the closest shape. */
@Composable
private fun WhyPanel(r: Recognition) {
    val e = Explanation.of(r)
    Column(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(Tg.Elevated).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(e.headline, style = MaterialTheme.typography.titleSmall)
        Text(
            String.format(Locale.US, "distance %.2f / limit %.1f · margin %.2f / needs %.1f", r.shape.distance, ShapeMatcher.REJECT_DIST, r.shape.margin, ShapeMatcher.REJECT_MARGIN),
            style = MonoStyle.copy(fontSize = 12.sp),
            color = Tg.Muted,
        )
        e.fingers.forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(FINGER_NAMES[f.finger], Modifier.width(56.dp), style = MaterialTheme.typography.bodySmall, color = Tg.Muted)
                BoxWithConstraints(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(Tg.Card)) {
                    Box(Modifier.fillMaxHeight().width(maxWidth * f.bend.toFloat().coerceIn(0f, 1f)).clip(RoundedCornerShape(5.dp)).background(if (f.isOff) Tg.Warning else Tg.Accent))
                    // Where the closest shape wants this finger.
                    Box(
                        Modifier.fillMaxHeight().width(3.dp)
                            .offset(x = (maxWidth - 3.dp) * FingerCheck.levelOf(f.wanted).toFloat())
                            .background(Tg.Text),
                    )
                }
                Text(" ${f.wanted}", Modifier.width(20.dp), style = MonoStyle.copy(fontSize = 12.sp))
            }
        }
        e.details.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = Tg.Muted) }
    }
}

private val FINGER_NAMES = listOf("Thumb", "Index", "Middle", "Ring", "Little")

/** Gesture shortcuts: which sign, held for 2 s, runs which command. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShortcutsBlock(ui: TranslateUiState, actions: TranslateViewModel) {
    var open by remember { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Gesture shortcuts", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (!ui.shortcutsOn) "Off" else ui.shortcuts.entries.joinToString(" · ") { "hold ${it.value.label}: ${it.key.label.lowercase()}" }.ifEmpty { "None set" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Tg.Muted,
                )
            }
            Switch(checked = ui.shortcutsOn, onCheckedChange = actions::setShortcutsOn)
        }
        TextButton(onClick = { open = !open }, contentPadding = PaddingValues(0.dp)) { Text(if (open) "Done editing" else "Edit shortcuts") }
        if (open) {
            Text(
                "Hold the sign steady for 2 s. It types itself first, then the shortcut takes it back and runs. The CLEAR wave always clears.",
                style = MaterialTheme.typography.bodySmall,
                color = Tg.Muted,
            )
            Command.entries.forEach { c ->
                SectionLabel(c.label, Modifier.padding(top = 10.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SegmentChip("Off", ui.shortcuts[c] == null) { actions.bindShortcut(c, null) }
                    SHORTCUT_SIGNS.forEach { sign -> SegmentChip(sign.label, ui.shortcuts[c] == sign) { actions.bindShortcut(c, sign) } }
                }
            }
        }
    }
}

@Composable
private fun SegmentChip(text: String, on: Boolean, onClick: () -> Unit) {
    SegmentedPills(listOf(text), if (on) text else "", { it }, { onClick() })
}

/** Still signs that make good shortcuts. Motion signs are left out: they are words people sign often. */
private val SHORTCUT_SIGNS = listOf(Sign.A, Sign.B, Sign.FIVE, Sign.C, Sign.I, Sign.Y, Sign.W, Sign.V)
