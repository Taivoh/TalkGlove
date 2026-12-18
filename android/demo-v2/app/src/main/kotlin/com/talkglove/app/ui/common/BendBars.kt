package com.talkglove.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.talkglove.tg1.Finger
import kotlin.math.roundToInt

/** One pill bar per finger, 0 = straight (empty) to 1 = bent (full), after calibration. */
@Composable
fun BendBars(bend: DoubleArray?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Finger.entries.forEachIndexed { i, finger ->
            val v = (bend?.getOrNull(i) ?: 0.0).coerceIn(0.0, 1.0)
            PillBar(v.toFloat(), "${(v * 100).roundToInt()}%", finger.label.lowercase(), badge = finger.label.take(1), height = 32.dp)
        }
    }
}
