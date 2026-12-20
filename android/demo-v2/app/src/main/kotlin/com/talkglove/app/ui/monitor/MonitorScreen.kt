package com.talkglove.app.ui.monitor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.ui.unit.sp
import com.talkglove.app.ui.common.SectionLabel
import com.talkglove.app.ui.common.StatChip
import com.talkglove.app.ui.common.TgCard
import com.talkglove.app.ui.theme.MonoStyle
import com.talkglove.app.ui.theme.Tg
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.talkglove.app.data.ConnectionState
import com.talkglove.app.data.GloveState
import com.talkglove.tg1.DropTest
import com.talkglove.tg1.Finger
import com.talkglove.tg1.FlexEnvelope
import com.talkglove.tg1.LinkCounters
import com.talkglove.tg1.Tg1Frame
import com.talkglove.tg1.Tg1Protocol
import java.util.Locale

/** Raw Sensor Monitor: live counts, IMU, link quality and the 10-minute drop test. */
@Composable
fun MonitorScreen(state: GloveState, actions: MonitorViewModel, onConnectGlove: () -> Unit) {
    LazyColumn(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        if (state.connection == ConnectionState.Disconnected) {
            item {
                Section("Not connected") {
                    Text("Connect the glove over HC-05, or start the built-in simulator to see live TG1 frames.")
                    state.lastError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onConnectGlove) { Text("Connect glove") }
                        OutlinedButton(onClick = actions::connectSimulator) { Text("Start simulator") }
                    }
                }
            }
        }
        item { LinkHero(state) }
        item { FlexSection(state.latest) }
        item { ImuSection(state.latest) }
        item { LinkSection(state) }
        item { DropTestSection(state.diagnostics.test, actions) }
        if (state.simulatorPose != null) {
            item { SimulatorSection(state, actions) }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip("${Tg1Protocol.RATE_HZ} Hz · ${Tg1Protocol.PERIOD_MS} ms")
                StatChip("38,400 baud")
                StatChip("14 fields · TG1")
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    TgCard {
        SectionLabel(title)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

/** The link at a glance: frame rate as the hero figure, with the counts that matter under it. */
@Composable
private fun LinkHero(state: GloveState) {
    val d = state.diagnostics
    val c = d.session
    com.talkglove.app.ui.common.Section {
        com.talkglove.app.ui.common.SectionHeader("Link")
        com.talkglove.app.ui.common.HeroFigure(fmt("%.1f", d.rateHz), "frames/s")
        com.talkglove.app.ui.common.StatLine(c.good.toString(), "frames received")
        com.talkglove.app.ui.common.StatLine(c.lost.toString(), "lost (${fmt("%.2f", c.lossPercent)}%)")
        com.talkglove.app.ui.common.StatLine(c.bad.toString(), "broken lines")
    }
}

// ---- Flex ----------------------------------------------------------------------------------------

/** Bars run 0..450 counts so the 72-384 envelope and the 293 flat line are both visible. */
private const val BAR_MAX_COUNTS = 450f

@Composable
private fun FlexSection(frame: Tg1Frame?) {
    Section("Flex · raw ADC counts") {
        Finger.entries.forEachIndexed { i, finger ->
            val counts = frame?.flex(finger)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(finger.label, Modifier.width(56.dp), style = MaterialTheme.typography.bodyMedium, color = Tg.Fingers[i])
                FlexBar(counts, Tg.Fingers[i], Modifier.weight(1f).height(18.dp))
                Text(
                    counts?.toString() ?: "-",
                    Modifier.width(44.dp),
                    style = MonoStyle.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = if (counts != null && !FlexEnvelope.contains(counts)) MaterialTheme.colorScheme.error
                    else Tg.Text,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
                Text(
                    counts?.let { fmt("%.2f V", FlexEnvelope.toVolts(it)) } ?: "",
                    Modifier.width(60.dp),
                    style = MonoStyle.copy(fontSize = 12.sp),
                    color = Tg.Muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Bending lowers the count. Shaded band: valid ${FlexEnvelope.MIN_COUNTS}-${FlexEnvelope.MAX_COUNTS}. " +
                "Line: nominal flat ${FlexEnvelope.FLAT_NOMINAL_COUNTS}. Volts assume a 5.00 V rail.",
            style = MaterialTheme.typography.bodySmall,
            color = Tg.Muted,
        )
    }
}

@Composable
private fun FlexBar(counts: Int?, fill: Color, modifier: Modifier) {
    val track = Tg.Elevated
    val band = Tg.Accent.copy(alpha = 0.10f)
    val bad = Tg.Error
    val flatLine = Tg.Muted
    Canvas(modifier.padding(horizontal = 8.dp)) {
        fun x(c: Int) = size.width * (c / BAR_MAX_COUNTS).coerceIn(0f, 1f)
        drawRect(track)
        drawRect(band, Offset(x(FlexEnvelope.MIN_COUNTS), 0f), Size(x(FlexEnvelope.MAX_COUNTS) - x(FlexEnvelope.MIN_COUNTS), size.height))
        if (counts != null) {
            val h = size.height * 0.5f
            drawRect(
                if (FlexEnvelope.contains(counts)) fill else bad,
                Offset(0f, (size.height - h) / 2),
                Size(x(counts), h),
            )
        }
        val fx = x(FlexEnvelope.FLAT_NOMINAL_COUNTS)
        drawLine(flatLine, Offset(fx, 0f), Offset(fx, size.height), strokeWidth = 2f)
    }
}

// ---- IMU -----------------------------------------------------------------------------------------

@Composable
private fun ImuSection(frame: Tg1Frame?) {
    Section("IMU · MPU6050") {
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("Accel (g)", style = MaterialTheme.typography.labelLarge, color = Tg.Muted)
                AxisValue("x", frame?.axMg, 1000.0, "%+.3f")
                AxisValue("y", frame?.ayMg, 1000.0, "%+.3f")
                AxisValue("z", frame?.azMg, 1000.0, "%+.3f")
            }
            Column(Modifier.weight(1f)) {
                Text("Gyro (°/s)", style = MaterialTheme.typography.labelLarge, color = Tg.Muted)
                AxisValue("x", frame?.gxMdps, 1000.0, "%+.1f", Tg.Warning)
                AxisValue("y", frame?.gyMdps, 1000.0, "%+.1f", Tg.Warning)
                AxisValue("z", frame?.gzMdps, 1000.0, "%+.1f", Tg.Warning)
            }
        }
    }
}

@Composable
private fun AxisValue(axis: String, raw: Int?, divisor: Double, pattern: String, color: Color = Tg.Text) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp, top = 2.dp)) {
        Text(axis, Modifier.weight(1f), style = MonoStyle, color = Tg.Muted)
        Text(raw?.let { fmt(pattern, it / divisor) } ?: "-", style = MonoStyle.copy(fontSize = 14.sp), color = color)
    }
}

// ---- Link ----------------------------------------------------------------------------------------

@Composable
private fun LinkSection(state: GloveState) {
    val d = state.diagnostics
    val c = d.session
    Section("Link") {
        StatRow(
            "Status",
            when (val c = state.connection) {
                ConnectionState.Disconnected -> "Not connected"
                is ConnectionState.Connecting -> "Connecting to ${c.name}"
                is ConnectionState.Streaming -> "Streaming from ${c.name}"
                is ConnectionState.Reconnecting -> "Reconnecting, attempt ${c.attempt}"
            },
            warn = state.connection is ConnectionState.Reconnecting,
        )
        if (state.connection is ConnectionState.Reconnecting) state.lastError?.let { StatRow("Last error", it, warn = true) }
        StatRow("Sequence", state.latest?.sequence?.toString() ?: "-")
        StatRow("Glove uptime", state.latest?.let { clock(it.uptimeMs) } ?: "-")
        StatRow(
            "Frame rate",
            fmt("%.1f Hz", d.rateHz) + " (target ${Tg1Protocol.RATE_HZ})",
            warn = state.connection != ConnectionState.Disconnected && d.rateHz < Tg1Protocol.RATE_HZ * 0.9,
        )
        StatRow("Since last frame", d.msSinceLastFrame?.let { "$it ms" } ?: "-", warn = (d.msSinceLastFrame ?: 0) > 500)
        CountersBlock(c)
        d.lastError?.let { StatRow("Last bad line", "${it.reason} ${it.detail}".trim(), warn = true) }
    }
}

@Composable
private fun CountersBlock(c: LinkCounters) {
    StatRow("Good frames", c.good.toString())
    StatRow("Lost (sequence gaps)", "${c.lost}  (${fmt("%.2f", c.lossPercent)} %)", warn = c.lost > 0)
    StatRow("Bad lines", c.bad.toString(), warn = c.bad > 0)
    StatRow("Out of order", c.outOfOrder.toString(), warn = c.outOfOrder > 0)
    StatRow("Sequence glitches (not counted lost)", c.seqGlitches.toString(), warn = c.seqGlitches > 0)
    StatRow("Glove resets", c.resets.toString(), warn = c.resets > 0)
    StatRow("Frames outside 72-384", c.outOfEnvelope.toString(), warn = c.outOfEnvelope > 0)
    StatRow("Longest gap", "${c.maxGapMs} ms", warn = c.maxGapMs > 200)
}

@Composable
private fun StatRow(label: String, value: String, warn: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Tg.Muted)
        Text(
            value,
            style = MonoStyle.copy(fontSize = 14.sp),
            color = if (warn) Tg.Warning else Tg.Text,
        )
    }
}

// ---- 10-minute drop test -------------------------------------------------------------------------

@Composable
private fun DropTestSection(test: DropTest, actions: MonitorViewModel) {
    Section("10-minute drop test") {
        when (test) {
            DropTest.Idle -> {
                Text(
                    "Streams for 10 minutes and counts lost sequence numbers. At 20 Hz that is 12,000 frames. " +
                        "This is the phone-link test from the design doc.",
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = actions::startDropTest) { Text("Start test") }
            }
            is DropTest.Running -> {
                LinearProgressIndicator(
                    progress = { (test.elapsedMs.toFloat() / test.durationMs).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                StatRow("Elapsed", "${clock(test.elapsedMs)} / ${clock(test.durationMs)}")
                StatRow("Expected so far", (test.elapsedMs / Tg1Protocol.PERIOD_MS).toString())
                CountersBlock(test.counters)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = actions::stopDropTest) { Text("Stop early") }
            }
            is DropTest.Finished -> {
                val c = test.counters
                val pass = c.lost == 0L && c.bad == 0L && c.good > 0
                Text(
                    if (pass) "PASS: no lost or bad frames" else "${c.lost} lost, ${c.bad} bad",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (pass) Tg.Accent else Tg.Error,
                )
                StatRow("Duration", clock(test.durationMs))
                StatRow("Expected frames", (test.durationMs / Tg1Protocol.PERIOD_MS).toString())
                CountersBlock(c)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = actions::startDropTest) { Text("Run again") }
                    OutlinedButton(onClick = actions::clearDropTest) { Text("Clear") }
                }
            }
        }
    }
}

// ---- Simulator -----------------------------------------------------------------------------------

@Composable
private fun SimulatorSection(state: GloveState, actions: MonitorViewModel) {
    Section("Simulation only") {
        Text("These only affect the simulated glove, never a real one.", style = MaterialTheme.typography.bodySmall, color = Tg.Muted)
        StatRow("Pose", state.simulatorPose ?: "-")
        ToggleRow(
            "Drop 2 % of frames (lossy link)",
            state.simulatorConfig.dropRate > 0,
            actions::setInjectDrops,
        )
        ToggleRow(
            "Corrupt 1 % of lines (noisy link)",
            state.simulatorConfig.badLineRate > 0,
            actions::setInjectBadLines,
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---- Formatting ----------------------------------------------------------------------------------

private fun fmt(pattern: String, vararg args: Any): String = String.format(Locale.US, pattern, *args)

private fun clock(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) fmt("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) else fmt("%d:%02d", s / 60, s % 60)
}
