package com.example.talkglove

import android.content.*
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

data class Tg1Packet(val sequence: Long, val uptimeMs: Long, val thumb: Int, val index: Int, val middle: Int, val ring: Int, val little: Int, val ax: Int, val ay: Int, val az: Int, val gx: Int, val gy: Int, val gz: Int) {
    fun toRawCsv() = "TG1,$sequence,$uptimeMs,$thumb,$index,$middle,$ring,$little,$ax,$ay,$az,$gx,$gy,$gz"
}

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null
    private var ready = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) { tts?.language = Locale.US; ready = true } }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                TalkGloveApp { if (ready && it != "UNKNOWN" && it != "CLEAR TEXT") tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "tg") }
            }
        }
    }
    override fun onDestroy() { tts?.stop(); tts?.shutdown(); super.onDestroy() }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalkGloveApp(onSpeak: (String) -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var t by remember { mutableFloatStateOf(320f) }; var i by remember { mutableFloatStateOf(320f) }
    var m by remember { mutableFloatStateOf(320f) }; var r by remember { mutableFloatStateOf(320f) }; var l by remember { mutableFloatStateOf(320f) }
    var pulse by remember { mutableStateOf("NONE") }; var ticks by remember { mutableIntStateOf(0) }
    var seq by remember { mutableLongStateOf(0L) }; val t0 = remember { System.currentTimeMillis() }
    var pkt by remember { mutableStateOf(Tg1Packet(0,0,320,320,320,320,320,0,0,1000,0,0,0)) }
    var sign by remember { mutableStateOf("5 (OPEN HAND)") }; var last by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }; var speak by remember { mutableStateOf(true) }
    var label by remember { mutableStateOf("I_LOVE_YOU") }; var rec by remember { mutableStateOf(false) }
    val rows = remember { mutableStateListOf<String>() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(50L)
            fun j(v: Float) = (v + Random.nextInt(-6, 7)).toInt().coerceIn(0, 1023)
            var ax = Random.nextInt(-25, 26); val ay = Random.nextInt(-25, 26); val az = 1000 + Random.nextInt(-20, 21)
            val gx = Random.nextInt(-150, 151); var gy = Random.nextInt(-150, 151); var gz = Random.nextInt(-150, 151)
            if (ticks > 0) {
                when (pulse) { "YES" -> gy = 85000; "HELLO" -> { ax = 650; gz = 45000 }; "CLEAR" -> gz = 95000 }
                if (--ticks == 0) pulse = "NONE"
            }
            val p = Tg1Packet(seq++, System.currentTimeMillis() - t0, j(t), j(i), j(m), j(r), j(l), ax, ay, az, gx, gy, gz)
            pkt = p
            if (rec) rows.add("${label.trim().ifEmpty { "UNLABELED" }},${p.toRawCsv()}")
            val c = classify(p); sign = c
            if (c != last && c != "UNKNOWN") {
                last = c
                if (c == "CLEAR TEXT") text = "" else { text = if (text.isEmpty()) c else "$text $c"; if (speak) onSpeak(c) }
            }
        }
    }
    Scaffold(
        topBar = { TopAppBar(title = { Text("TalkGlove v2.3 • Simulator", fontWeight = FontWeight.Bold) }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF141923))) },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF141923)) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Monitor") }, icon = { Text("📡") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Simulator") }, icon = { Text("🧤") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, label = { Text("CSV") }, icon = { Text("💾") })
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().background(Color(0xFF0B0E14)).padding(pad).padding(14.dp)) {
            when (tab) {
                0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = if (sign == "UNKNOWN") Color(0xFF2D1E1E) else Color(0xFF162B24)), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("DETECTED SIGN", color = Color(0xFF8FA3BF), fontSize = 12.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("TTS", color = Color.White, fontSize = 12.sp); Switch(checked = speak, onCheckedChange = { speak = it }) }
                                }
                                Text(sign, color = if (sign == "UNKNOWN") Color(0xFFFF7B7B) else Color(0xFF4ADE80), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Transcript: ${text.ifEmpty { "(waiting...)" }}", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { text = "" }) { Text("Clear") }
                                }
                            }
                        }
                    }
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161D29)), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("FLEX SENSORS (Seq #${pkt.sequence})", color = Color(0xFF60A5FA), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                listOf("Thumb A0" to pkt.thumb, "Index A1" to pkt.index, "Middle A2" to pkt.middle, "Ring A3" to pkt.ring, "Little A6" to pkt.little).forEach { (n, v) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(n, color = Color.White, fontSize = 12.sp); Text("$v", color = Color(0xFF93C5FD), fontSize = 12.sp) }
                                    LinearProgressIndicator(progress = { v / 1023f }, modifier = Modifier.fillMaxWidth().height(6.dp))
                                }
                                Text("IMU: ax=${pkt.ax} ay=${pkt.ay} az=${pkt.az} | gx=${pkt.gx} gy=${pkt.gy} gz=${pkt.gz}", color = Color(0xFF94A3B8), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
                1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        val S = 320f; val H = 550f; val B = 780f
                        val presets = listOf("I" to listOf(B,B,B,B,S), "L" to listOf(S,S,B,B,B), "W" to listOf(B,S,S,S,B), "Y" to listOf(S,B,B,B,S), "I LOVE YOU" to listOf(S,S,B,B,S), "V" to listOf(B,S,S,B,B), "A" to listOf(S,B,B,B,B), "C" to listOf(H,H,H,H,H), "D" to listOf(H,S,B,B,B), "F" to listOf(H,H,S,S,S), "B" to listOf(B,S,S,S,S), "5" to listOf(S,S,S,S,S))
                        presets.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { (name, v) ->
                                    Button(onClick = { t = v[0]; i = v[1]; m = v[2]; r = v[3]; l = v[4] }, modifier = Modifier.weight(1f)) { Text(name, fontSize = 11.sp) }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { t=780f;i=780f;m=780f;r=780f;l=780f; pulse="YES"; ticks=12 }, modifier = Modifier.weight(1f)) { Text("YES (Nod)", fontSize = 11.sp) }
                            OutlinedButton(onClick = { t=320f;i=320f;m=320f;r=320f;l=320f; pulse="HELLO"; ticks=12 }, modifier = Modifier.weight(1f)) { Text("HELLO", fontSize = 11.sp) }
                            OutlinedButton(onClick = { t=320f;i=320f;m=320f;r=320f;l=320f; pulse="CLEAR"; ticks=12 }, modifier = Modifier.weight(1f)) { Text("CLEAR", fontSize = 11.sp) }
                        }
                    }
                    item {
                        listOf("Thumb" to t, "Index" to i, "Middle" to m, "Ring" to r, "Little" to l).forEachIndexed { idx, (name, valF) ->
                            Text("$name: ${valF.toInt()}", color = Color.White, fontSize = 12.sp)
                            Slider(value = valF, onValueChange = { when(idx){0->t=it;1->i=it;2->m=it;3->r=it;4->l=it} }, valueRange = 200f..900f)
                        }
                    }
                }
                2 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Trial Label") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { rec = !rec }, modifier = Modifier.weight(1f)) { Text(if (rec) "Stop" else "Record") }
                        OutlinedButton(onClick = {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("CSV", "label,header,seq,ms,t,i,m,r,l,ax,ay,az,gx,gy,gz\n" + rows.joinToString("\n")))
                            Toast.makeText(ctx, "Copied ${rows.size} rows!", Toast.LENGTH_SHORT).show()
                        }, enabled = rows.isNotEmpty()) { Text("Copy CSV") }
                        TextButton(onClick = { rows.clear() }) { Text("Clear") }
                    }
                    Text("Rows: ${rows.size}", color = Color.White)
                    LazyColumn { items(rows.takeLast(25).size) { Text(rows.takeLast(25).reversed()[it], color = Color.Gray, fontSize = 10.sp, fontFamily = FontFamily.Monospace) } }
                }
            }
        }
    }
}

fun classify(p: Tg1Packet): String {
    fun s(a: Int) = if (a < 440) 'S' else if (a < 660) 'H' else 'B'
    val sh = "${s(p.thumb)}${s(p.index)}${s(p.middle)}${s(p.ring)}${s(p.little)}"
    if (sh == "BBBBB" && abs(p.gy) > 40000) return "YES"
    if (sh == "SSSSS" && abs(p.gz) > 60000) return "CLEAR TEXT"
    if (sh == "SSSSS" && abs(p.ax) > 400) return "HELLO"
    return when (sh) {
        "BBBBS"->"I"; "SSBBB"->"L"; "BSSSB"->"W"; "SBBBS"->"Y"; "SSBBS"->"I LOVE YOU"; "BSSBB"->"V"
        "SBBBB"->"A"; "HHHHH"->"C"; "HSBBB"->"D"; "HHSSS"->"F"; "BSSSS"->"B"; "SSSSS"->"5 (OPEN HAND)"
        else -> "UNKNOWN"
    }
}
