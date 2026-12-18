package com.talkglove.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import com.talkglove.app.ui.theme.Tg
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.TopAppBarDefaults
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
import com.talkglove.app.ui.connect.ConnectGloveDialog
import com.talkglove.app.ui.calibrate.CalibrateScreen
import com.talkglove.app.ui.calibrate.CalibrateViewModel
import com.talkglove.app.ui.monitor.MonitorScreen
import com.talkglove.app.ui.monitor.MonitorViewModel
import com.talkglove.app.ui.translate.TranslateScreen
import com.talkglove.app.ui.common.ProfileChip
import com.talkglove.app.ui.onboarding.Onboarding
import com.talkglove.app.ui.onboarding.OnboardingFlow
import com.talkglove.app.ui.onboarding.Step
import com.talkglove.app.ui.review.ReviewScreen
import com.talkglove.app.ui.review.ReviewViewModel
import com.talkglove.app.ui.conversation.ConversationScreen
import com.talkglove.app.ui.conversation.ConversationViewModel
import com.talkglove.classifier.Transcript
import com.talkglove.app.ui.translate.TranslateViewModel

/** The demo screens, in bottom-bar order. */
enum class Tab(val label: String, val glyph: String) {
    TRANSLATE("Translate", "🤟"),
    CONVERSATION("Talk", "💬"),
    MONITOR("Monitor", "📈"),
    REVIEW("Review", "⏪"),
    CALIBRATE("Calibrate", "🎚"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalkGloveApp() {
    // The demo starts on Live Translate.
    var tab by rememberSaveable { mutableStateOf(Tab.TRANSLATE) }
    val monitor: MonitorViewModel = viewModel(factory = MonitorViewModel.Factory)
    val translate: TranslateViewModel = viewModel(factory = TranslateViewModel.Factory)
    val calibrate: CalibrateViewModel = viewModel(factory = CalibrateViewModel.Factory)
    val conversation: ConversationViewModel = viewModel(factory = ConversationViewModel.Factory)
    val review: ReviewViewModel = viewModel(factory = ReviewViewModel.Factory)
    val reviewState by review.state.collectAsStateWithLifecycle()
    val state by monitor.state.collectAsStateWithLifecycle()
    val translateState by translate.state.collectAsStateWithLifecycle()
    val calibrateState by calibrate.state.collectAsStateWithLifecycle()
    val profiles by calibrate.profiles.collectAsStateWithLifecycle()
    val activeProfile by calibrate.activeProfile.collectAsStateWithLifecycle()
    var showConnect by rememberSaveable { mutableStateOf(false) }
    // First launch, or "New person…": the sign-up and guided calibration flow takes the whole screen.
    val connectGlove = { showConnect = true }
    val context = LocalContext.current
    var onboarding by rememberSaveable { mutableStateOf(if (Onboarding.isDone(context)) null else Step.WELCOME) }
    val replayLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) monitor.connectReplay(uri, displayName(context, uri))
    }
    val reviewLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) review.loadCsv(uri, displayName(context, uri))
    }
    val replayError by monitor.replayError.collectAsStateWithLifecycle()

    // Keep the screen on while a glove, simulator or recording is streaming, so the demo never dims.
    val view = LocalView.current
    val streaming = state.connection != ConnectionState.Disconnected
    DisposableEffect(streaming) {
        view.keepScreenOn = streaming
        onDispose { view.keepScreenOn = false }
    }

    onboarding?.let { start ->
        Scaffold { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                OnboardingFlow(
                    start, state, calibrateState, calibrate, profiles, translateState, monitor,
                    onConnectGlove = connectGlove,
                    onFinish = { Onboarding.markDone(context); onboarding = null; tab = Tab.TRANSLATE },
                )
            }
        }
        if (showConnect) ConnectGloveDialog(monitor, onDismiss = { showConnect = false })
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TalkGlove", style = MaterialTheme.typography.headlineLarge) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Tg.Background, scrolledContainerColor = Tg.Background),
                actions = {
                    ProfileChip(calibrate, profiles, activeProfile, onNewPerson = { onboarding = Step.NAME })
                    SourceChip(
                        connection = state.connection,
                        onSimulator = monitor::connectSimulator,
                        onGlove = connectGlove,
                        onReplay = { replayLauncher.launch(arrayOf("text/*", "application/octet-stream")) },
                        onDisconnect = monitor::disconnect,
                    )
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Tg.Background, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Text(t.glyph, fontSize = 20.sp) },
                        label = { Text(t.label, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Tg.Text, selectedTextColor = Tg.Text,
                            unselectedIconColor = Tg.TextFaint, unselectedTextColor = Tg.TextFaint,
                            indicatorColor = Tg.Raised,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                Tab.TRANSLATE -> TranslateScreen(state, translateState, translate, monitor, monitor.simulatorPoses, connectGlove)
                Tab.CONVERSATION -> ConversationScreen(conversation, Transcript.display(translateState.transcript))
                Tab.MONITOR -> MonitorScreen(state, monitor, connectGlove)
                Tab.REVIEW -> ReviewScreen(reviewState, review) { reviewLauncher.launch(arrayOf("text/*", "application/octet-stream")) }
                Tab.CALIBRATE -> CalibrateScreen(state, calibrateState, calibrate, monitor, monitor.simulatorPoses)
            }
        }
    }

    if (showConnect) ConnectGloveDialog(monitor, onDismiss = { showConnect = false })
    replayError?.let { msg ->
        AlertDialog(
            onDismissRequest = monitor::clearReplayError,
            title = { Text("Can't replay that file") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = monitor::clearReplayError) { Text("OK") } },
        )
    }
}

/** Shows the active source and switches between Simulator and HC-05. Always visible during the demo. */
@Composable
private fun SourceChip(
    connection: ConnectionState,
    onSimulator: () -> Unit,
    onGlove: () -> Unit,
    onReplay: () -> Unit,
    onDisconnect: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = when (connection) {
        ConnectionState.Disconnected -> "○ Not connected"
        is ConnectionState.Connecting -> "◌ Connecting to ${connection.name}"
        is ConnectionState.Streaming -> "● ${connection.name}"
        is ConnectionState.Reconnecting -> "↻ Reconnecting (${connection.attempt})"
    }
    Box(Modifier.padding(end = 8.dp)) {
        AssistChip(onClick = { open = true }, label = { Text(label) })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Simulator") }, onClick = { open = false; onSimulator() })
            DropdownMenuItem(text = { Text("HC-05 glove…") }, onClick = { open = false; onGlove() })
            DropdownMenuItem(text = { Text("Replay a recording (CSV)…") }, onClick = { open = false; onReplay() })
            if (connection != ConnectionState.Disconnected) {
                DropdownMenuItem(text = { Text("Disconnect") }, onClick = { open = false; onDisconnect() })
            }
        }
    }
}

/** The file's display name, for the source chip. */
private fun displayName(context: Context, uri: Uri): String =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: "Recording"
