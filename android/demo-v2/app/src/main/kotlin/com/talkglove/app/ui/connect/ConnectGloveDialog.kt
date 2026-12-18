package com.talkglove.app.ui.connect

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.talkglove.app.ui.monitor.MonitorViewModel

/**
 * Walks through what the HC-05 link needs, one step at a time: Bluetooth hardware, the Android 12+
 * BLUETOOTH_CONNECT permission, Bluetooth switched on, then a paired device. Pairing itself happens in
 * Android Settings, as the design doc specifies.
 */
@Composable
fun ConnectGloveDialog(monitor: MonitorViewModel, onDismiss: () -> Unit) {
    val bt = monitor.bluetooth
    val context = LocalContext.current
    // Bumped whenever something outside the app may have changed (permission, Bluetooth on, new pairing).
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val enableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }
    val openSettings = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }

    // Read on every recomposition that follows a refresh.
    @Suppress("UNUSED_EXPRESSION") refresh
    val hasPermission = bt.hasConnectPermission()
    val enabled = bt.isEnabled()
    val devices = if (hasPermission && enabled) bt.pairedDevices() else emptyList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect TalkGlove") },
        text = {
            Column {
                when {
                    !bt.isSupported -> Text("This device has no Bluetooth. Use the simulator instead.")
                    !hasPermission -> {
                        Text("TalkGlove needs the Nearby devices permission to talk to the paired HC-05. It does not scan or use location.")
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { bt.connectPermission?.let(permissionLauncher::launch) }) { Text("Allow") }
                    }
                    !enabled -> {
                        Text("Bluetooth is off.")
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }) { Text("Turn on Bluetooth") }
                    }
                    devices.isEmpty() -> {
                        Text("No paired devices. Pair the HC-05 in Bluetooth settings first (its PIN is usually 1234), then come back.")
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = openSettings) { Text("Open Bluetooth settings") }
                    }
                    else -> {
                        Text("Paired devices", style = MaterialTheme.typography.labelLarge)
                        devices.forEach { d ->
                            HorizontalDivider()
                            Column(
                                Modifier.fillMaxWidth()
                                    .clickable { monitor.connectGlove(d); onDismiss() }
                                    .padding(vertical = 10.dp),
                            ) {
                                Text(
                                    d.name + if (d.address == bt.lastDeviceAddress) "  (last used)" else "",
                                    fontWeight = if (d.looksLikeGlove) FontWeight.SemiBold else FontWeight.Normal,
                                )
                                Text(d.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                        TextButton(onClick = openSettings) { Text("Pair another device") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
