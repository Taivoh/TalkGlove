package com.talkglove.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.talkglove.app.ui.TalkGloveApp
import com.talkglove.app.ui.theme.TalkGloveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TalkGloveTheme {
                TalkGloveApp()
            }
        }
    }
}
