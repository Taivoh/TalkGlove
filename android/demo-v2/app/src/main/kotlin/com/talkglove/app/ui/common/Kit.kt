package com.talkglove.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.talkglove.app.ui.theme.Tg
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.talkglove.app.ui.theme.MonoStyle

/** Shrinks a little while pressed, like iOS buttons, instead of a ripple. */
@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return this.scale(s).clickable(source, indication = null, enabled = enabled, onClick = onClick)
}

/** A row of choices: the selected one is a soft teal pill, the rest are tonal pills with muted text. */
@Composable
fun <T> SegmentedPills(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        options.forEach { o ->
            val on = o == selected
            val bg by animateColorAsState(if (on) Tg.Pill else Tg.Elevated, label = "seg")
            Box(
                Modifier.clip(CircleShape).background(bg)
                    .then(if (on) Modifier.border(1.dp, Tg.Accent.copy(alpha = 0.45f), CircleShape) else Modifier)
                    .pressable { onSelect(o) }.padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(label(o), style = MaterialTheme.typography.labelMedium, color = if (on) Tg.Accent else Tg.Muted)
            }
        }
    }
}

/** Small uppercase muted label above a group, like "SENTENCE". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier, style = MaterialTheme.typography.labelSmall, color = Tg.Muted)
}

/** A bold white number with grey words after it: "83 domestic". */
@Composable
fun StatLine(number: String, words: String, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Tg.Text)) { append(number) }
            withStyle(SpanStyle(color = Tg.Muted)) { append(" "); append(words) }
        },
        modifier,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** Hero figure with a lighter unit: "454 flights". */
@Composable
fun HeroFigure(value: String, unit: String = "", modifier: Modifier = Modifier, big: Boolean = true) {
    Text(
        buildAnnotatedString {
            append(value)
            if (unit.isNotEmpty()) withStyle(SpanStyle(color = Tg.Muted, fontWeight = FontWeight.Normal)) { append(" "); append(unit) }
        },
        modifier,
        style = if (big) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge,
        color = Tg.Text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Outlined compact action, like the screenshot's "Share" button. */
@Composable
fun OutlineAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, Tg.Border, RoundedCornerShape(10.dp))
            .pressable(enabled, onClick).padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) Tg.Text else Tg.Faint)
    }
}

/** Title on the left, an optional action on the right. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = Tg.Text)
        action?.invoke()
    }
}

/**
 * A pill track with a teal fill (amber when [warn]), an optional round badge on the left and the value
 * in white (label in grey) on the right.
 */
@Composable
fun PillBar(
    fraction: Float,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    height: Dp = 40.dp,
    warn: Boolean = false,
) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), spring(stiffness = Spring.StiffnessMediumLow), label = "bar")
    val fill = if (warn) Brush.horizontalGradient(listOf(Tg.Warning.copy(alpha = 0.7f), Tg.Warning)) else Brush.horizontalGradient(listOf(Tg.Accent.copy(alpha = 0.55f), Tg.Accent))
    BoxWithConstraints(modifier.fillMaxWidth().height(height).clip(CircleShape).background(Tg.Elevated)) {
        val w = maxWidth
        if (f > 0.001f) Box(Modifier.width(maxOf(height, w * f)).fillMaxHeight().clip(CircleShape).background(fill))
        Row(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (badge != null) {
                Box(Modifier.width(height - 8.dp).height(height - 8.dp).clip(CircleShape).background(Tg.Card), contentAlignment = Alignment.Center) {
                    Text(badge, style = MaterialTheme.typography.labelLarge, color = Tg.Text)
                }
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = if (f > 0.75f) Tg.OnAccent else Tg.Text)) { append(value) }
                    withStyle(SpanStyle(color = if (f > 0.75f) Tg.OnAccent else Tg.Muted)) { append(" "); append(label) }
                },
                Modifier.weight(1f).padding(end = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

/** A flat section on the screen ground: no card fill, just spacing. */
@Composable
fun Section(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}

/** A tonal card: no border, 20 dp corners, 16 dp padding. */
@Composable
fun TgCard(modifier: Modifier = Modifier, color: Color = Tg.Card, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(color).padding(padding), content = content)
}

/** Live/simulated status: green when a real glove streams, amber for the simulator or a replay, grey when off. */
@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(14.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
    }
}

/** Soft filled pill for the top bar: the person, the glove source. */
@Composable
fun TonalPill(onClick: () -> Unit, modifier: Modifier = Modifier, leading: (@Composable () -> Unit)? = null, text: String) {
    Row(
        modifier.clip(CircleShape).background(Tg.Elevated).pressable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        leading?.invoke()
        Text(text, style = MaterialTheme.typography.labelMedium, color = Tg.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A small fact chip in mono figures: "20 Hz · 50 ms". */
@Composable
fun StatChip(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.clip(CircleShape).background(Tg.Elevated).padding(horizontal = 12.dp, vertical = 6.dp),
        style = MonoStyle.copy(fontSize = 12.sp),
        color = Tg.Text,
    )
}

/** A slim teal progress line, for hold time and recording progress. */
@Composable
fun ThinBar(fraction: Float, modifier: Modifier = Modifier, color: Color = Tg.Accent, height: Dp = 4.dp) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), spring(stiffness = Spring.StiffnessMedium), label = "thin")
    BoxWithConstraints(modifier.fillMaxWidth().height(height).clip(CircleShape).background(Tg.Elevated)) {
        Box(Modifier.width(maxWidth * f).fillMaxHeight().clip(CircleShape).background(color))
    }
}

/** A soft teal radial glow, drawn behind the 3D hand. */
fun Modifier.tealGlow(): Modifier = this.background(
    Brush.radialGradient(listOf(Tg.Accent.copy(alpha = 0.20f), Tg.Accent.copy(alpha = 0.06f), Color.Transparent)),
)

/** Centered empty state: an icon tile, a title, a line of help and optional actions. */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier, actions: @Composable ColumnScope.() -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Tg.Card), contentAlignment = Alignment.Center) {
            TgIcon(icon, tint = Tg.Accent, size = 28.dp)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = Tg.Text, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodySmall, color = Tg.Muted, textAlign = TextAlign.Center)
        actions()
    }
}

/** Primary action: full-width teal button, 54 dp tall. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    Button(onClick, modifier.fillMaxWidth().height(54.dp), enabled = enabled, shape = RoundedCornerShape(16.dp)) {
        icon?.let { TgIcon(it, size = 18.dp); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/** Quiet secondary action: full-width outlined, no fill. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Tg.Text) {
    OutlinedButton(
        onClick, modifier.fillMaxWidth().height(54.dp), enabled = enabled, shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (color == Tg.Text) Tg.Border else color.copy(alpha = 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) { Text(text, style = MaterialTheme.typography.titleSmall) }
}

/** Tonal action: slate fill, white text. */
@Composable
fun TonalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    FilledTonalButton(onClick, modifier.height(48.dp), enabled = enabled, shape = RoundedCornerShape(16.dp), contentPadding = PaddingValues(horizontal = 14.dp)) {
        icon?.let { TgIcon(it, size = 18.dp); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
