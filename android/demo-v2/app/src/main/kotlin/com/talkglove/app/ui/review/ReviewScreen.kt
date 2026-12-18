package com.talkglove.app.ui.review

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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

private val FINGER_COLORS = listOf(Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA))

@Composable
fun ReviewScreen(ui: ReviewUiState, actions: ReviewViewModel, onOpenCsv: () -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = actions::loadSession, enabled = !ui.loading) { Text("Last 10 min") }
            OutlinedButton(onClick = onOpenCsv, enabled = !ui.loading) { Text("Open CSV…") }
        }
        ui.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (ui.loading) Text("Running the recognizer over the recording…")
        val t = ui.timeline
        if (t == null) {
            Text(
                "Review goes back over the last 10 minutes of whatever was streaming, or a labelled CSV from Calibrate " +
                    "or tools/collect.py. With a labelled CSV, takes the recognizer got wrong are marked and you can jump between them.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        TimelineView(ui, t, actions)
    }
}

@Composable
private fun TimelineView(ui: ReviewUiState, t: Timeline, actions: ReviewViewModel) {
    val i = ui.cursor
    val r = t.recognitions[i]
    val label = t.labels[i]
    val seconds = i * Tg1Protocol.PERIOD_MS / 1000.0
    val labelled = t.spans.isNotEmpty()

    Text(
        if (labelled) "${ui.title}: ${t.spans.size} takes, ${t.mistakes.size} missed" else "${ui.title}: ${t.commits.size} signs",
        style = MaterialTheme.typography.titleMedium,
    )

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Flex (bend, after calibration)", style = MaterialTheme.typography.labelMedium)
            Graph(t, i, height = 120) { idx -> t.recognitions[idx].bend.toList() }
            Text("Gyro x / y / z", style = MaterialTheme.typography.labelMedium)
            Graph(t, i, height = 80, colors = listOf(Color(0xFFE53935), Color(0xFF43A047), Color(0xFF1E88E5))) { idx ->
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
                Button(onClick = actions::togglePlay) { Text(if (ui.playing) "⏸" else "▶") }
                if (labelled) OutlinedButton(onClick = actions::nextMistake, enabled = t.nextMistake(i) != null) { Text("Miss ▶") }
            }
            Text(String.format(Locale.US, "%.2f s · frame %d of %d", seconds, i + 1, t.size), fontFamily = FontFamily.Monospace)
        }
    }

    val span = t.spans.firstOrNull { i in it.first..it.last }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (span != null && !span.correct) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (label != null) {
                val got = span?.committed?.joinToString { it.label }?.ifEmpty { "nothing" } ?: "-"
                Text("Recorded as $label · recognized $got", fontWeight = FontWeight.SemiBold)
            }
            Text("Reading ${r.raw?.label ?: "no sign"} · holding ${r.stable?.label ?: "-"}")
            Text(Explanation.of(r).headline, style = MaterialTheme.typography.bodySmall)
            BendBars(r.bend)
        }
    }
}

/** Lines for the frames around [cursor], each series 0..1, with the cursor in the middle. */
@Composable
private fun Graph(t: Timeline, cursor: Int, height: Int, colors: List<Color> = FINGER_COLORS, values: (Int) -> List<Double>) {
    val from = (cursor - HALF_WINDOW).coerceAtLeast(0)
    val to = (cursor + HALF_WINDOW).coerceAtMost(t.size - 1)
    val mark = MaterialTheme.colorScheme.onSurface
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
    val ok = Color(0xFF43A047)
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
    )
}

