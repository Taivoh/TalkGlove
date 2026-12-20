package com.talkglove.app.ui.conversation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import com.talkglove.app.ui.common.EmptyState
import com.talkglove.app.ui.common.ThinBar
import com.talkglove.app.ui.common.TgIcon
import com.talkglove.app.ui.common.TgIcons
import com.talkglove.app.ui.common.pressable
import com.talkglove.app.ui.theme.Tg
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.talkglove.app.speech.ListenState

/**
 * Both sides of a conversation. The signer's finished sentences (from Translate) sit on the right;
 * what the hearing person says is turned into large text on the left, for the signer to read.
 */
@Composable
fun ConversationScreen(vm: ConversationViewModel, signingNow: String) {
    val lines by vm.lines.collectAsStateWithLifecycle()
    val listen by vm.listen.collectAsStateWithLifecycle()
    val autoListen by vm.autoListen.collectAsStateWithLifecycle()
    val context = LocalContext.current
    vm.micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.micGranted = granted
        if (granted) vm.startListening()
    }
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) { if (lines.isNotEmpty()) listState.animateScrollToItem(lines.size - 1) }

    Column(Modifier.fillMaxSize()) {
        if (lines.isEmpty() && signingNow.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    TgIcons.Mic,
                    "Start a conversation",
                    "Finish a signed sentence on Translate and it shows up here on the right. " +
                        "Tap the mic and the other person's reply appears as large text on the left.",
                )
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(lines) { Bubble(it.text, it.fromGlove) }
                if (signingNow.isNotEmpty()) item { Bubble(signingNow, fromGlove = true, pending = true) }
            }
        }

        // Reply area pinned to the bottom thumb zone.
        Column(
            Modifier.fillMaxWidth().background(Tg.Background).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (val l = listen) {
                is ListenState.Listening -> {
                    Text(l.partial.ifEmpty { "Listening…" }, style = MaterialTheme.typography.headlineSmall)
                    ThinBar(l.level)
                }
                is ListenState.Failed -> Text(l.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                ListenState.Idle -> {}
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (vm.available) "Listen after each sentence" else "No speech recognition on this phone",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (lines.isNotEmpty()) {
                        Text(
                            "Clear conversation",
                            Modifier.padding(top = 4.dp).pressable(onClick = vm::clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = Tg.Muted,
                        )
                    }
                }
                Switch(
                    checked = autoListen,
                    onCheckedChange = { on ->
                        vm.setAutoListen(on)
                        if (on && !vm.micGranted) askMic.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    enabled = vm.available,
                )
                Spacer(Modifier.width(14.dp))
                val listening = listen is ListenState.Listening
                FilledIconButton(
                    onClick = {
                        if (listening) vm.stopListening()
                        else if (vm.micGranted) vm.startListening() else askMic.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    enabled = vm.available,
                    modifier = Modifier.size(60.dp),
                    shape = CircleShape,
                ) { TgIcon(if (listening) TgIcons.Stop else TgIcons.Mic, size = 26.dp, contentDescription = if (listening) "Stop" else "Listen") }
            }
        }
    }
}

/** Their speech on the left in slate, your signed sentences on the right in teal tint, in large type. */
@Composable
private fun Bubble(text: String, fromGlove: Boolean, pending: Boolean = false) {
    val shape = if (fromGlove) RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (fromGlove) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.widthIn(max = 300.dp).clip(shape).background(if (fromGlove) Tg.Tint else Tg.Elevated)
                .alpha(if (pending) 0.6f else 1f).padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                (if (pending) "Signing…" else if (fromGlove) "You signed" else "They said").uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (fromGlove) Tg.Accent else Tg.Muted,
            )
            Text(text, style = MaterialTheme.typography.headlineSmall, color = Tg.Text)
        }
    }
}
