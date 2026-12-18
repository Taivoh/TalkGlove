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

/** Shrinks a little while pressed, like iOS buttons, instead of a ripple. */
@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return this.scale(s).clickable(source, indication = null, enabled = enabled, onClick = onClick)
}

/** "Year | Month | Weekday": the selected option sits in a raised pill, the rest are grey text. */
@Composable
fun <T> SegmentedPills(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        options.forEach { o ->
            val on = o == selected
            val bg by animateColorAsState(if (on) Tg.Raised else Tg.Background, label = "seg")
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(bg).pressable { onSelect(o) }.padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(label(o), style = MaterialTheme.typography.labelLarge, color = if (on) Tg.Text else Tg.TextSecondary)
            }
        }
    }
}

/** Small uppercase label, like "FLIGHTS PER". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), modifier, style = MaterialTheme.typography.labelSmall, color = Tg.Text)
}

/** A bold white number with grey words after it: "83 domestic". */
@Composable
fun StatLine(number: String, words: String, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Tg.Text)) { append(number) }
            withStyle(SpanStyle(color = Tg.TextSecondary)) { append(" "); append(words) }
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
            if (unit.isNotEmpty()) withStyle(SpanStyle(color = Tg.TextSecondary, fontWeight = FontWeight.Normal)) { append(" "); append(unit) }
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
        modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, Tg.Outline, RoundedCornerShape(10.dp))
            .pressable(enabled, onClick).padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) Tg.Text else Tg.TextFaint)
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
 * The screenshot's "20.4x around Earth" bar: a 40 dp pill track with a purple fill, a round badge on
 * the left and the value in white (label in grey) on the right.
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
    val fill = if (warn) Brush.horizontalGradient(listOf(Tg.Coral.copy(alpha = 0.8f), Tg.Coral)) else Brush.horizontalGradient(listOf(Tg.PurpleDeep, Tg.Purple))
    BoxWithConstraints(modifier.fillMaxWidth().height(height).clip(CircleShape).background(Tg.Raised)) {
        val w = maxWidth
        if (f > 0.001f) Box(Modifier.width(maxOf(height, w * f)).fillMaxHeight().clip(CircleShape).background(fill))
        Row(Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (badge != null) {
                Box(Modifier.width(height - 8.dp).height(height - 8.dp).clip(CircleShape).background(Tg.Background), contentAlignment = Alignment.Center) {
                    Text(badge, style = MaterialTheme.typography.labelLarge, color = Tg.Text)
                }
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Tg.Text)) { append(value) }
                    withStyle(SpanStyle(color = if (f > 0.75f) Tg.Text.copy(alpha = 0.85f) else Tg.TextSecondary)) { append(" "); append(label) }
                },
                Modifier.weight(1f).padding(end = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

/** A flat section on the screen ground: no card fill, just spacing, like the reference. */
@Composable
fun Section(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
}
