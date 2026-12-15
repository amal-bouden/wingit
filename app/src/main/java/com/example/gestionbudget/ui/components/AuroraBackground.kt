package com.example.gestionbudget.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.gestionbudget.ui.theme.AppTheme

/**
 * Background with three soft glowing "orbs" that slowly drift forever.
 * The glass cards are see-through, so these glows shine through them.
 * When the theme changes, colors cross-fade instead of jumping.
 */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, still: Boolean = false) {
    val colors = AppTheme.colors
    val background by animateColorAsState(colors.background, tween(600), label = "bg")
    val violet by animateColorAsState(colors.lavender, tween(600), label = "violet")
    val mint by animateColorAsState(colors.sage, tween(600), label = "mint")
    val coral by animateColorAsState(colors.rose, tween(600), label = "coral")
    val strength by animateFloatAsState(colors.orbAlpha, tween(600), label = "strength")

    val transition = rememberInfiniteTransition(label = "aurora")
    // drift goes 0 -> 1 -> 0 -> 1 ... over 9 seconds, forever.
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        // Reduce motion: the glows stay put (reading `drift` only when moving also stops the redraws).
        val d = if (still) 0.5f else drift
        drawRect(background)
        val w = size.width
        val h = size.height
        drawOrb(violet, Offset(w * (0.10f + 0.30f * d), h * 0.10f), w * 0.80f, 0.45f * strength)
        drawOrb(mint, Offset(w * (0.95f - 0.25f * d), h * (0.42f + 0.08f * d)), w * 0.60f, 0.30f * strength)
        drawOrb(coral, Offset(w * 0.05f, h * (0.95f - 0.10f * d)), w * 0.55f, 0.22f * strength)
    }
}

// A circle filled with a radial gradient: colored in the middle, transparent at the edge = a glow.
private fun DrawScope.drawOrb(color: Color, center: Offset, radius: Float, alpha: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
