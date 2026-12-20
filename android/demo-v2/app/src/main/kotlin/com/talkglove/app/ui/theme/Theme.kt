package com.talkglove.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.talkglove.app.R

/**
 * Dark Slate + Signal Teal: a deep slate ground, tonal surfaces instead of borders, one teal accent,
 * amber for warnings, Plus Jakarta Sans for text and JetBrains Mono for live numbers.
 */
object Tg {
    val Background = Color(0xFF0B0F14)
    val Card = Color(0xFF141B23)
    val Elevated = Color(0xFF1C2632)
    val Border = Color(0xFF263240)
    val Text = Color(0xFFF1F5F9)
    val Muted = Color(0xFF9BA8B7)
    val Faint = Color(0xFF5B6878)
    val Accent = Color(0xFF2DD4BF)
    val OnAccent = Color(0xFF06231F)
    val Warning = Color(0xFFF59E0B)
    val Error = Color(0xFFF87171)
    /** Teal-tinted surface: your own messages, completed steps. */
    val Tint = Color(0xFF132B28)
    /** Behind the selected tab icon and selected chips. */
    val Pill = Color(0xFF163330)
    val Live = Color(0xFF34D399)

    /** Thumb to little finger on graphs: teal, sky and slate, so amber stays free for the gyro and warnings. */
    val Fingers = listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8), Color(0xFFCBD5E1), Color(0xFF0EA5A4), Color(0xFF7C93AD))
    /** Gyro x, y, z. */
    val Gyro = listOf(Color(0xFFF59E0B), Color(0xFFFCD34D), Color(0xFFB45309))
}

private val colors = darkColorScheme(
    primary = Tg.Accent,
    onPrimary = Tg.OnAccent,
    primaryContainer = Tg.Tint,
    onPrimaryContainer = Tg.Text,
    secondary = Tg.Accent,
    onSecondary = Tg.OnAccent,
    secondaryContainer = Tg.Elevated,
    onSecondaryContainer = Tg.Text,
    tertiary = Tg.Warning,
    onTertiary = Tg.Background,
    tertiaryContainer = Color(0xFF2A2110),
    onTertiaryContainer = Tg.Text,
    error = Tg.Error,
    onError = Tg.Background,
    errorContainer = Color(0xFF3A1A1C),
    onErrorContainer = Tg.Text,
    background = Tg.Background,
    onBackground = Tg.Text,
    surface = Tg.Background,
    onSurface = Tg.Text,
    surfaceVariant = Tg.Elevated,
    onSurfaceVariant = Tg.Muted,
    surfaceTint = Color.Transparent,
    outline = Tg.Border,
    outlineVariant = Tg.Border,
    surfaceContainerLowest = Tg.Background,
    surfaceContainerLow = Tg.Card,
    surfaceContainer = Tg.Card,
    surfaceContainerHigh = Tg.Card,
    surfaceContainerHighest = Tg.Card,
    inverseSurface = Tg.Text,
    inverseOnSurface = Tg.Background,
)

private fun jakarta(weight: Int) = Font(
    R.font.plus_jakarta_sans,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

private fun mono(weight: Int) = Font(
    R.font.jetbrains_mono,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Jakarta = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))

/** Tabular figures for live telemetry: 20 Hz, counts, g, deg/s. */
val Mono = FontFamily(mono(400), mono(500), mono(600))

private fun style(size: Int, weight: Int, line: Int, tracking: Double = 0.0) =
    TextStyle(fontFamily = Jakarta, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp)

private val type = Typography(
    displayLarge = style(72, 800, 76, -2.5),
    displayMedium = style(40, 800, 44, -1.4),
    displaySmall = style(36, 800, 40, -1.0),
    headlineLarge = style(30, 800, 34, -0.8),
    headlineMedium = style(28, 800, 32, -0.7),
    headlineSmall = style(24, 700, 30, -0.3),
    titleLarge = style(20, 700, 26, -0.2),
    titleMedium = style(17, 700, 22),
    titleSmall = style(15, 700, 20),
    bodyLarge = style(17, 400, 25),
    bodyMedium = style(15, 400, 22),
    bodySmall = style(13, 400, 18),
    labelLarge = style(14, 700, 18),
    labelMedium = style(13, 600, 16),
    labelSmall = style(11, 700, 14, 0.8),
)

/** Monospace companion to the body styles, for numbers that update live. */
val MonoStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalkGloveTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, shapes = shapes) {
        // No ink ripples; pressed states come from the components themselves.
        CompositionLocalProvider(LocalRippleConfiguration provides null, content = content)
    }
}
