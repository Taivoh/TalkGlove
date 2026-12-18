package com.talkglove.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.talkglove.app.data.ConnectionState
import com.talkglove.app.data.SourceKind
import com.talkglove.app.ui.monitor.MonitorScreen
import com.talkglove.app.ui.monitor.MonitorViewModel

/** The three demo screens, in bottom-bar order. */
enum class Tab(val label: String, val glyph: String) {
    TRANSLATE("Translate", "🤟"),
    MONITOR("Monitor", "📈"),
    CALIBRATE("Calibrate", "🎚"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalkGloveApp() {
    // Milestone 1: the Monitor is the only working screen, so the app opens on it.
    var tab by rememberSaveable { mutableStateOf(Tab.MONITOR) }
    val monitor: MonitorViewModel = viewModel(factory = MonitorViewModel.Factory)
    val state by monitor.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TalkGlove") },
                actions = {
                    SourceChip(
                        connection = state.connection,
                        onConnect = monitor::connect,
                        onDisconnect = monitor::disconnect,
                    )
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Text(t.glyph, fontSize = 20.sp) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                Tab.TRANSLATE -> ComingSoon("Live Translate and speech", "Milestone 2")
                Tab.MONITOR -> MonitorScreen(state, monitor)
                Tab.CALIBRATE -> ComingSoon("Per-finger calibration and CSV export", "Milestone 2")
            }
        }
    }
}

/** Shows the active source and switches between Simulator and HC-05. Always visible during the demo. */
@Composable
private fun SourceChip(
    connection: ConnectionState,
    onConnect: (SourceKind) -> Unit,
    onDisconnect: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = when (connection) {
        ConnectionState.Disconnected -> "○ Not connected"
        is ConnectionState.Streaming -> "● ${connection.source.label}"
    }
    Box(Modifier.padding(end = 8.dp)) {
        AssistChip(onClick = { open = true }, label = { Text(label) })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Simulator") },
                onClick = { open = false; onConnect(SourceKind.SIMULATOR) },
            )
            DropdownMenuItem(
                text = { Text("HC-05 glove (Milestone 3)") },
                enabled = false,
                onClick = {},
            )
            if (connection is ConnectionState.Streaming) {
                DropdownMenuItem(
                    text = { Text("Disconnect") },
                    onClick = { open = false; onDisconnect() },
                )
            }
        }
    }
}

@Composable
private fun ComingSoon(title: String, milestone: String) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            "Arrives in $milestone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
