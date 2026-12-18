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
 * Dark, iOS-style look taken from the reference screenshot: near-black grey ground, one purple
 * accent, flat raised surfaces instead of shadows, Inter (the closest match to SF Pro) and no ripples.
 */
object Tg {
    val Background = Color(0xFF18181B)
    val Raised = Color(0xFF25262A)
    val Card = Color(0xFF1F2023)
    val Divider = Color(0xFF343436)
    val Outline = Color(0xFF414143)
    val Purple = Color(0xFF875BF7)
    val PurpleDeep = Color(0xFF6F4ACC)
    val PurpleDark = Color(0xFF53339A)
    val Lilac = Color(0xFFBFBDF9)
    val Text = Color(0xFFFFFEFF)
    val TextSecondary = Color(0xFF97989C)
    val TextFaint = Color(0xFF6B6B6C)
    val Coral = Color(0xFFFD7347)
    val Green = Color(0xFF60A849)
    val Blue = Color(0xFF1868BD)
}

private val colors = darkColorScheme(
    primary = Tg.Purple,
    onPrimary = Tg.Text,
    primaryContainer = Color(0xFF2B2440),
    onPrimaryContainer = Tg.Text,
    secondary = Tg.Lilac,
    onSecondary = Tg.Background,
    secondaryContainer = Tg.Raised,
    onSecondaryContainer = Tg.Text,
    tertiary = Tg.Lilac,
    onTertiary = Tg.Background,
    tertiaryContainer = Color(0xFF2B2440),
    onTertiaryContainer = Tg.Text,
    error = Tg.Coral,
    onError = Tg.Background,
    errorContainer = Color(0xFF3A2019),
    onErrorContainer = Tg.Text,
    background = Tg.Background,
    onBackground = Tg.Text,
    surface = Tg.Background,
    onSurface = Tg.Text,
    surfaceVariant = Tg.Raised,
    onSurfaceVariant = Tg.TextSecondary,
    surfaceTint = Color.Transparent,
    outline = Tg.Outline,
    outlineVariant = Tg.Divider,
    surfaceContainerLowest = Color(0xFF131315),
    surfaceContainerLow = Tg.Card,
    surfaceContainer = Tg.Card,
    surfaceContainerHigh = Tg.Raised,
    surfaceContainerHighest = Tg.Card,
    inverseSurface = Tg.Text,
    inverseOnSurface = Tg.Background,
)

private fun inter(weight: Int) = Font(
    R.font.inter,
    FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700), inter(800))

private fun style(size: Int, weight: Int, line: Int, tracking: Double = 0.0) =
    TextStyle(fontFamily = Inter, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp)

private val type = Typography(
    displayLarge = style(56, 700, 60, -1.2),
    displayMedium = style(48, 700, 52, -1.0),
    displaySmall = style(36, 700, 40, -0.6),
    headlineLarge = style(32, 700, 36, -0.5),
    headlineMedium = style(28, 700, 32, -0.4),
    headlineSmall = style(24, 600, 30, -0.3),
    titleLarge = style(20, 600, 26, -0.2),
    titleMedium = style(17, 600, 22),
    titleSmall = style(15, 600, 20),
    bodyLarge = style(17, 400, 24),
    bodyMedium = style(15, 400, 21),
    bodySmall = style(13, 400, 18),
    labelLarge = style(14, 600, 18),
    labelMedium = style(13, 600, 16, 0.2),
    labelSmall = style(11, 700, 14, 0.6),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalkGloveTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, shapes = shapes) {
        // iOS-like: no ink ripples; pressed states come from the components themselves.
        CompositionLocalProvider(LocalRippleConfiguration provides null, content = content)
    }
}
