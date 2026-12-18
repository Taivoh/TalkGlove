package com.talkglove.app.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.talkglove.tg1.SimPose

/** Lets the presenter hold the simulator on one sign, or let it cycle through all of them. */
@Composable
fun SimulatorPosePicker(
    poses: List<SimPose>,
    fixedPoseId: String?,
    currentPoseName: String?,
    onPick: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Simulator: ${currentPoseName ?: "-"}",
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            OutlinedButton(onClick = { open = true }) {
                Text(if (fixedPoseId == null) "Auto cycle" else "Hold pose")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(text = { Text("Auto cycle through all") }, onClick = { open = false; onPick(null) })
                poses.forEach { pose ->
                    DropdownMenuItem(text = { Text(pose.name) }, onClick = { open = false; onPick(pose.id) })
                }
            }
        }
    }
}
