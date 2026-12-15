package com.example.gestionbudget.ui.stats

import com.example.gestionbudget.ui.components.money
import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.gestionbudget.ui.text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gestionbudget.data.Bucket
import com.example.gestionbudget.ui.components.formatMoney
import com.example.gestionbudget.ui.theme.AppTheme
import com.example.gestionbudget.ui.theme.Clay
import com.example.gestionbudget.ui.theme.Matcha
import com.example.gestionbudget.ui.theme.Blush

/** Colors used for categories in charts, in order. */
@Composable
fun chartPalette(): List<Color> {
    val c = AppTheme.colors
    return listOf(c.lavender, c.sage, c.rose, Matcha, Blush, Clay, c.textMuted)
}

/**
 * Bar chart drawn by hand on a Canvas. Bars grow one after another (a "stagger"),
 * and you can tap a bar to see its exact amount.
 * animationKey: when it changes (new period), the bars animate again from zero.
 */
@Composable
fun BarChart(buckets: List<Bucket>, animationKey: Any, modifier: Modifier = Modifier, chartHeight: Dp = 160.dp) {
    val colors = AppTheme.colors
    val progress = remember(animationKey) { Animatable(0f) }
    LaunchedEffect(animationKey) {
        progress.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }
    var selected by remember(animationKey) { mutableStateOf<Int?>(null) }
    val max = (buckets.maxOfOrNull { it.spent } ?: 0.0).coerceAtLeast(1.0)
    val peakIndex = buckets.indices.maxByOrNull { buckets[it].spent }

    Column(modifier = modifier) {
        // The line above the chart explains what you're looking at.
        val focus = selected ?: peakIndex
        val caption = when {
            focus == null || buckets[focus].spent == 0.0 -> stringResource(R.string.no_spending_period)
            selected == null -> stringResource(R.string.chart_peak, buckets[focus].fullLabel.text(), money(buckets[focus].spent))
            else -> stringResource(R.string.chart_bar, buckets[focus].fullLabel.text(), money(buckets[focus].spent))
        }
        Text(caption, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        Spacer(Modifier.height(14.dp))

        // Time runs left to right on the chart in every language, so the bars and their labels
        // are kept left-to-right even in Arabic (otherwise the labels would flip but not the bars).
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight)
                // pointerInput listens to raw touches; we turn the tap position into a bar index.
                .pointerInput(buckets) {
                    detectTapGestures { offset ->
                        val index = (offset.x / (size.width.toFloat() / buckets.size)).toInt().coerceIn(0, buckets.size - 1)
                        selected = if (selected == index) null else index
                    }
                }
        ) {
            val slot = size.width / buckets.size
            val barWidth = (slot * 0.62f).coerceAtMost(28.dp.toPx())
            val radius = CornerRadius(barWidth / 2, barWidth / 2)
            buckets.forEachIndexed { i, bucket ->
                // Each bar starts a little later than the previous one.
                val delay = i.toFloat() / buckets.size * 0.4f
                val p = ((progress.value - delay) / 0.6f).coerceIn(0f, 1f)
                val x = slot * i + (slot - barWidth) / 2
                // Faint full-height track behind each bar.
                drawRoundRect(colors.track, Offset(x, 0f), Size(barWidth, size.height), radius)
                val h = (bucket.spent / max).toFloat() * size.height * p
                if (h > 0f) {
                    val highlighted = i == (selected ?: peakIndex)
                    val brush = if (highlighted) {
                        Brush.verticalGradient(listOf(colors.sage, colors.lavender), startY = size.height - h, endY = size.height)
                    } else {
                        Brush.verticalGradient(listOf(colors.lavender.copy(alpha = 0.55f), colors.lavender.copy(alpha = 0.25f)))
                    }
                    drawRoundRect(brush, Offset(x, size.height - h), Size(barWidth, h), radius)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            buckets.forEach { bucket ->
                Text(
                    bucket.label.text(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        }
        }
    }
}

/** A ring split into colored arcs, drawn clockwise from the top, sweeping in. */
@Composable
fun DonutChart(shares: List<Float>, colors: List<Color>, animationKey: Any, size: Dp = 132.dp) {
    val track = AppTheme.colors.track
    val sweep = remember(animationKey) { Animatable(0f) }
    LaunchedEffect(animationKey) {
        sweep.animateTo(1f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
    }
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 18.dp.toPx()
        val inset = stroke / 2
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
        var start = -90f
        val gap = if (shares.size > 1) 3f else 0f
        shares.forEachIndexed { i, share ->
            val angle = 360f * share * sweep.value
            if (angle > gap) {
                drawArc(
                    color = colors[i % colors.size],
                    startAngle = start + gap / 2,
                    sweepAngle = angle - gap,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            start += angle
        }
    }
}
