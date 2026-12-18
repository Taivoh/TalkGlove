package com.talkglove.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Teal = Color(0xFF00696B)
private val TealLight = Color(0xFF4CDADC)

@Composable
fun TalkGloveTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(primary = TealLight, secondary = Color(0xFFB0CCCC))
    } else {
        lightColorScheme(primary = Teal, secondary = Color(0xFF4A6363))
    }
    MaterialTheme(colorScheme = colors, content = content)
}
