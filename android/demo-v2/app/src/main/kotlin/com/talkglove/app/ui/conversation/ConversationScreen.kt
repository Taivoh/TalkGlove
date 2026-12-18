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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.talkglove.app.data.Utterance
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

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (lines.isEmpty()) {
            Text(
                "Finish a signed sentence on Translate (tap Done, or pause) and it appears here. " +
                    "Tap Listen and the other person's reply shows up as text.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(lines) { Bubble(it) }
        }
        if (signingNow.isNotEmpty()) {
            Text("Signing: $signingNow", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        when (val l = listen) {
            is ListenState.Listening -> {
                Text(l.partial.ifEmpty { "Listening…" }, fontSize = 24.sp)
                LinearProgressIndicator(progress = { l.level }, modifier = Modifier.fillMaxWidth())
            }
            is ListenState.Failed -> Text(l.message, color = MaterialTheme.colorScheme.error)
            ListenState.Idle -> {}
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (listen is ListenState.Listening) {
                Button(onClick = vm::stopListening) { Text("Stop") }
            } else {
                Button(
                    onClick = { if (vm.micGranted) vm.startListening() else askMic.launch(Manifest.permission.RECORD_AUDIO) },
                    enabled = vm.available,
                ) { Text("🎤 Listen") }
            }
            TextButton(onClick = vm::clear, enabled = lines.isNotEmpty()) { Text("Clear") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (vm.available) "Listen after each signed sentence" else "Speech recognition is not available on this phone",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            Switch(
                checked = autoListen,
                onCheckedChange = { on ->
                    vm.setAutoListen(on)
                    if (on && !vm.micGranted) askMic.launch(Manifest.permission.RECORD_AUDIO)
                },
                enabled = vm.available,
            )
        }
    }
}

@Composable
private fun Bubble(u: Utterance) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (u.fromGlove) Arrangement.End else Arrangement.Start) {
        Card(
            Modifier.widthIn(max = 320.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (u.fromGlove) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            ),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(if (u.fromGlove) "🤟 Signed" else "🗣 Heard", style = MaterialTheme.typography.labelSmall)
                Text(u.text, fontSize = if (u.fromGlove) 20.sp else 26.sp)
            }
        }
    }
}
