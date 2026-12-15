package com.example.gestionbudget.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Text field colors in our palette (Material's defaults would be purple-ish and off-brand). */
@Composable
fun appFieldColors(): TextFieldColors {
    val colors = com.example.gestionbudget.ui.theme.AppTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.lavender,
        unfocusedBorderColor = colors.glassStrokeBottom.copy(alpha = 0.4f),
        cursorColor = colors.lavender,
        focusedTextColor = colors.text,
        unfocusedTextColor = colors.text,
        focusedLabelColor = colors.lavender,
        unfocusedLabelColor = colors.textMuted,
        focusedSuffixColor = colors.lavender,
        unfocusedSuffixColor = colors.textMuted,
        errorBorderColor = colors.rose,
        errorLabelColor = colors.rose,
        errorSupportingTextColor = colors.rose,
    )
}

/**
 * A field for an amount of money, with the currency written at the end.
 * Accepts "12,5" as well as "12.5": half the world types a comma for decimals.
 */
@Composable
fun MoneyField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, supporting: String? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val clean = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
            // One decimal point at most, two decimals at most, 9 digits before the point.
            val ok = clean.count { it == '.' } <= 1 && clean.substringAfter('.', "").length <= 2 && clean.substringBefore('.').length <= 9
            if (ok) onChange(clean)
        },
        label = { Text(label) },
        suffix = { Text(currencyLabel()) },
        supportingText = supporting?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(16.dp),
        colors = appFieldColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

/** "12.5" -> 12.5; empty or "." -> null. */
fun String.toAmountOrNull(): Double? = replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }

/**
 * A thin progress bar. [fraction] can go past 1 (over budget): the bar is then full and turns [overColor].
 * [marker] (0..1) draws a small tick, e.g. "how far into the month we are", to compare against.
 */
@Composable
fun ProgressLine(
    fraction: Float,
    modifier: Modifier = Modifier,
    brush: Brush? = null,
    color: Color = com.example.gestionbudget.ui.theme.AppTheme.colors.lavender,
    overColor: Color = com.example.gestionbudget.ui.theme.AppTheme.colors.rose,
    marker: Float? = null,
    height: Dp = 6.dp,
) {
    val colors = com.example.gestionbudget.ui.theme.AppTheme.colors
    val shown by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(if (reduceMotion) 0 else 900, easing = FastOutSlowInEasing),
        label = "progress"
    )
    val over = fraction > 1f
    BoxWithConstraints(modifier = modifier.fillMaxWidth().height(height + 6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = 3.dp)
                .clip(CircleShape)
                .background(colors.track)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(shown)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .then(
                        if (over) Modifier.background(overColor)
                        else if (brush != null) Modifier.background(brush) else Modifier.background(color)
                    )
            )
        }
        if (marker != null) {
            Box(
                modifier = Modifier
                    .offset(x = maxWidth * marker.coerceIn(0f, 1f) - 1.dp)
                    .width(2.dp)
                    .height(height + 6.dp)
                    .clip(CircleShape)
                    .background(colors.text.copy(alpha = 0.55f))
            )
        }
    }
}

/** The small "label: value" line used in summaries. */
@Composable
fun SmallNote(text: String, color: Color = com.example.gestionbudget.ui.theme.AppTheme.colors.textMuted, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, modifier = modifier)
}
