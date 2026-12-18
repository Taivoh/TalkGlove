package com.talkglove.app.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.talkglove.tg1.Finger

/** Five vertical bars, 0 = straight (empty) to 1 = bent (full), after calibration. */
@Composable
fun BendBars(bend: DoubleArray?, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val fill = MaterialTheme.colorScheme.primary
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Finger.entries.forEachIndexed { i, finger ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.width(28.dp).height(64.dp)) {
                    drawRect(track)
                    val v = (bend?.getOrNull(i) ?: 0.0).toFloat().coerceIn(0f, 1f)
                    drawRect(fill, Offset(0f, size.height * (1 - v)), Size(size.width, size.height * v))
                }
                Text(finger.label.take(1), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
