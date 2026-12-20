package com.talkglove.app.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.widthIn
import com.talkglove.app.ui.theme.Tg
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.talkglove.app.ui.calibrate.CalibrateViewModel

/** Who is wearing the glove. Each person keeps their own calibration. */
@Composable
fun ProfileChip(actions: CalibrateViewModel, profiles: List<String>, active: String, onNewPerson: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Edit?>(null) }
    Box(Modifier.padding(end = 4.dp)) {
        TonalPill(
            onClick = { open = true },
            modifier = Modifier.widthIn(max = 120.dp),
            leading = { TgIcon(TgIcons.User, size = 16.dp, tint = Tg.Muted) },
            text = active,
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            profiles.forEach { p ->
                DropdownMenuItem(
                    text = { Text((if (p == active) "✓ " else "    ") + p + if (actions.isCalibrated(p)) "" else " (not calibrated)") },
                    onClick = { open = false; actions.selectProfile(p) },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("New person…") }, onClick = { open = false; onNewPerson() })
            DropdownMenuItem(text = { Text("Rename $active…") }, onClick = { open = false; editing = Edit.Rename(active) })
            if (profiles.size > 1) {
                DropdownMenuItem(text = { Text("Remove $active") }, onClick = { open = false; editing = Edit.Delete(active) })
            }
        }
    }
    when (val e = editing) {
        null -> {}
        is Edit.Delete -> AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Remove ${e.name}?") },
            text = { Text("Their calibration is deleted too.") },
            confirmButton = { TextButton(onClick = { actions.deleteProfile(e.name); editing = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
        else -> NameDialog(
            title = if (e is Edit.Rename) "Rename ${e.name}" else "New person",
            initial = (e as? Edit.Rename)?.name.orEmpty(),
            onDismiss = { editing = null },
            onSave = { name ->
                val ok = if (e is Edit.Rename) actions.renameProfile(e.name, name) else actions.addProfile(name)
                if (ok) editing = null
                ok
            },
        )
    }
}

private sealed interface Edit {
    data object New : Edit
    data class Rename(val name: String) : Edit
    data class Delete(val name: String) : Edit
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Boolean) {
    var name by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it; error = false }, singleLine = true, label = { Text("Name") })
                if (error) Text("Pick a different name.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = { error = !onSave(name) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
