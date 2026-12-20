package com.talkglove.app.ui.review

import com.talkglove.app.ui.theme.Tg
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.sp
import com.talkglove.app.ui.common.EmptyState
import com.talkglove.app.ui.common.SectionLabel
import com.talkglove.app.ui.common.TgCard
import com.talkglove.app.ui.common.TgIcon
import com.talkglove.app.ui.common.TgIcons
import com.talkglove.app.ui.theme.MonoStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.talkglove.app.ui.common.BendBars
import com.talkglove.classifier.Explanation
import com.talkglove.classifier.eval.Timeline
import com.talkglove.tg1.Tg1Protocol
import java.util.Locale
import kotlin.math.abs

/** Frames either side of the cursor drawn on the graphs: 5 s each way. */
private const val HALF_WINDOW = 100

private val FINGER_COLORS = Tg.Fingers

@Composable
fun ReviewScreen(ui: ReviewUiState, actions: ReviewViewModel, onOpenCsv: () -> Unit) {
    val t = ui.timeline
    if (t == null) {
        // Nothing loaded: a centered empty state with the two ways in.
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
            EmptyState(
                TgIcons.History,
                if (ui.loading) "Running the recognizer…" else "No session loaded yet",
                "Replay the last 10 minutes of whatever was streaming, or a labelled CSV from Calibrate or tools/collect.py: " +
                    "sensor graphs, what was read and every sign accepted. With labels, misses are marked.",
            ) {
                ui.message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Button(onClick = actions::loadSession, enabled = !ui.loading, shape = RoundedCornerShape(16.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Text("Load last 10 min")
                }
                TextButton(onClick = onOpenCsv, enabled = !ui.loading) {
                    TgIcon(TgIcons.File, size = 16.dp, tint = Tg.Muted)
                    Spacer(Modifier.width(6.dp))
                    Text("Open CSV", color = Tg.Muted)
                }
            }
        }
        return
    }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ui.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (ui.loading) Text("Running the recognizer over the recording…", color = Tg.Muted)
        TimelineView(ui, t, actions)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = actions::loadSession, enabled = !ui.loading) { Text("Reload last 10 min", color = Tg.Muted) }
            TextButton(onClick = onOpenCsv, enabled = !ui.loading) { Text("Open CSV", color = Tg.Muted) }
        }
    }
}

@Composable
private fun TimelineView(ui: ReviewUiState, t: Timeline, actions: ReviewViewModel) {
    val i = ui.cursor
    val r = t.recognitions[i]
    val label = t.labels[i]
    val seconds = i * Tg1Protocol.PERIOD_MS / 1000.0
    val labelled = t.spans.isNotEmpty()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(ui.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(
            if (labelled) "${t.spans.size} takes · ${t.mistakes.size} missed" else "${t.size} frames · ${t.commits.size} signs",
            style = MonoStyle.copy(fontSize = 12.sp),
            color = Tg.Muted,
        )
    }

    TgCard {
        Column {
            SectionLabel("Flex bend")
            Graph(t, i, height = 120) { idx -> t.recognitions[idx].bend.toList() }
            SectionLabel("Gyro x / y / z")
            Graph(t, i, height = 80, colors = Tg.Gyro) { idx ->
                val f = t.frames[idx]
                listOf(f.gxMdps, f.gyMdps, f.gzMdps).map { 0.5 + it / 500_000.0 }
            }
            SignTrack(t, i)
            Slider(
                value = i.toFloat(),
                onValueChange = { actions.seek(it.toInt()) },
                valueRange = 0f..(t.size - 1).coerceAtLeast(1).toFloat(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (labelled) OutlinedButton(onClick = actions::previousMistake, enabled = t.previousMistake(i) != null) { Text("◀ Miss") }
                Button(onClick = actions::togglePlay, shape = RoundedCornerShape(16.dp)) { Text(if (ui.playing) "Pause" else "Play") }
                if (labelled) OutlinedButton(onClick = actions::nextMistake, enabled = t.nextMistake(i) != null) { Text("Miss ▶") }
            }
            Text(String.format(Locale.US, "%.2f s · frame %d of %d", seconds, i + 1, t.size), style = MonoStyle, color = Tg.Muted)
        }
    }

    val span = t.spans.firstOrNull { i in it.first..it.last }
    TgCard(color = if (span != null && !span.correct) MaterialTheme.colorScheme.errorContainer else Tg.Card) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (label != null) {
                val got = span?.committed?.joinToString { it.label }?.ifEmpty { "nothing" } ?: "-"
                Text("Recorded as $label · recognized $got", fontWeight = FontWeight.SemiBold)
            }
            Text("Reading ${r.raw?.label ?: "no sign"} · holding ${r.stable?.label ?: "-"}")
            Text(Explanation.of(r).headline, style = MaterialTheme.typography.bodySmall, color = Tg.Muted)
            BendBars(r.bend)
        }
    }
}

/** Lines for the frames around [cursor], each series 0..1, with the cursor in the middle. */
@Composable
private fun Graph(t: Timeline, cursor: Int, height: Int, colors: List<Color> = FINGER_COLORS, values: (Int) -> List<Double>) {
    val from = (cursor - HALF_WINDOW).coerceAtLeast(0)
    val to = (cursor + HALF_WINDOW).coerceAtMost(t.size - 1)
    val mark = Tg.Muted
    val series = (from..to).map(values)
    Canvas(Modifier.fillMaxWidth().height(height.dp)) {
        val dx = size.width / (2 * HALF_WINDOW)
        fun x(idx: Int) = (idx - cursor + HALF_WINDOW) * dx
        for (s in colors.indices) {
            val path = Path()
            series.forEachIndexed { k, v ->
                val y = size.height * (1f - v[s].toFloat().coerceIn(0f, 1f))
                if (k == 0) path.moveTo(x(from + k), y) else path.lineTo(x(from + k), y)
            }
            drawPath(path, colors[s], style = Stroke(width = 2.dp.toPx()))
        }
        drawLine(mark, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth = 1.dp.toPx())
    }
}

/** Labelled takes (green right, red missed) and committed signs around the cursor. */
@Composable
private fun SignTrack(t: Timeline, cursor: Int) {
    val near = t.commits.filter { abs(it.first - cursor) <= HALF_WINDOW }
    val ok = Tg.Accent
    val bad = MaterialTheme.colorScheme.error
    Canvas(Modifier.fillMaxWidth().height(10.dp)) {
        val dx = size.width / (2 * HALF_WINDOW)
        for (s in t.spans) {
            if (s.last < cursor - HALF_WINDOW || s.first > cursor + HALF_WINDOW) continue
            val x0 = ((s.first - cursor + HALF_WINDOW) * dx).coerceAtLeast(0f)
            val x1 = ((s.last - cursor + HALF_WINDOW + 1) * dx).coerceAtMost(size.width)
            drawRect(if (s.correct) ok else bad, Offset(x0, 0f), androidx.compose.ui.geometry.Size(x1 - x0, size.height))
        }
    }
    Text(
        if (near.isEmpty()) "No signs committed here" else "Committed: " + near.joinToString("  ") { (idx, s) ->
            String.format(Locale.US, "%s @%.1fs", s.label, idx * Tg1Protocol.PERIOD_MS / 1000.0)
        },
        style = MaterialTheme.typography.bodySmall,
        color = Tg.Muted,
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

