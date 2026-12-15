package com.example.gestionbudget.ui.ratio

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.ui.text
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.example.gestionbudget.R
import com.example.gestionbudget.data.AntRatio
import com.example.gestionbudget.data.AntState
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.PrimaryButton
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.formatMoney
import com.example.gestionbudget.ui.theme.AppTheme
import com.example.gestionbudget.ui.theme.Clay
import com.example.gestionbudget.ui.theme.Lavender
import com.example.gestionbudget.ui.theme.Matcha
import com.example.gestionbudget.ui.theme.Rose
import com.example.gestionbudget.ui.theme.Seafoam
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Which sticker goes with which state. The images live in res/drawable-nodpi:
 * "nodpi" means Android uses the same file on every screen density instead of rescaling it.
 */
@DrawableRes
fun AntState.sticker(): Int = when (this) {
    AntState.BALLER -> R.drawable.ant_baller
    AntState.CHILL -> R.drawable.ant_chill
    AntState.BOUGIE -> R.drawable.ant_bougie
    AntState.BINDLE -> R.drawable.ant_bindle
    AntState.BAG -> R.drawable.ant_bag
}

/** The glow color behind each ant. Only used for light effects, never for text. */
fun AntState.glow(): Color = when (this) {
    AntState.BALLER -> Seafoam
    AntState.CHILL -> Lavender
    AntState.BOUGIE -> Matcha
    AntState.BINDLE -> Clay
    AntState.BAG -> Rose
}

/** Black-and-white version of an image: a color matrix with saturation 0. */
private val Grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
fun AntRatioScreen(ratio: AntRatio?, onBack: () -> Unit, onLoadDemo: (() -> Unit)?) {
    val colors = AppTheme.colors
    // rememberSaveable survives rotation, so turning the phone doesn't hide the ant again.
    var revealed by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(kicker = stringResource(R.string.this_week), title = stringResource(R.string.ant_ratio), onBack = onBack)

        if (ratio == null) {
            Text(
                stringResource(R.string.ant_not_enough),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textMuted
            )
            // Demo data is a developer tool: only offered when developer mode is on.
            if (onLoadDemo != null) {
                PrimaryButton(stringResource(R.string.try_with_demo), onClick = onLoadDemo, trailingIcon = Lucide.Sparkles, modifier = Modifier.fillMaxWidth())
            }
            return@Column
        }

        StickerStage(state = ratio.state, revealed = revealed, onReveal = { revealed = true })

        AnimatedVisibility(
            visible = revealed,
            enter = fadeIn(tween(500, delayMillis = 450)) + slideInVertically(tween(500, delayMillis = 450)) { it / 3 }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(ratio.state.title), style = MaterialTheme.typography.headlineMedium, color = colors.text, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(ratio.headline.text(), style = MaterialTheme.typography.bodyLarge, color = colors.textMuted, textAlign = TextAlign.Center)
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(modifier = Modifier.weight(1f)) {
                            SectionLabel(stringResource(R.string.burn_ratio))
                            Text(String.format(java.util.Locale.US, "%.2fx", ratio.ratio), style = MaterialTheme.typography.headlineMedium, color = colors.text)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            SectionLabel(stringResource(R.string.spent_week_budget))
                            Text(
                                "${formatMoney(ratio.spent)} / ${formatMoney(ratio.allowance)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.text
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    RatioMeter(ratio.ratio.toFloat())
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.ant_budget_based, ratio.basedOn.text()),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Lucide.Flame, contentDescription = null, tint = colors.rose, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(ratio.roast.text(), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                    }
                }

                SectionLabel(stringResource(R.string.ant_ladder))
                AntLadder(current = ratio.state)

                Text(
                    stringResource(R.string.ant_credits),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * The stage: a sealed, face-down card. Nothing about the ant shows through.
 * "Check state" flips the card in 3D; halfway through the flip the front side takes over,
 * and the ant rises into place out of a soft glow.
 */
@Composable
private fun StickerStage(state: AntState, revealed: Boolean, onReveal: () -> Unit) {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // flip: 0 = face down, 1 = face up. antIn: the ant's own entrance, started mid-flip.
    val flip = remember { Animatable(if (revealed) 1f else 0f) }
    val antIn = remember { Animatable(if (revealed) 1f else 0f) }

    fun reveal() {
        if (flip.value > 0f) return
        scope.launch {
            launch {
                delay(330) // the moment the card is edge-on and the front becomes visible
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                antIn.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            }
            flip.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
            onReveal()
        }
    }

    // A slow, endless drift once revealed, so the ant feels alive without bouncing around.
    val idle = rememberInfiniteTransition(label = "idle")
    val float by idle.animateFloat(
        -1f, 1f,
        infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )
    val sheen by idle.animateFloat(-0.6f, 1.6f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "sheen")

    Column(modifier = Modifier.fillMaxWidth()) {
        val angle = flip.value * 180f
        val showFront = angle > 90f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .graphicsLayer {
                    rotationY = angle
                    // Without this the 3D flip looks stretched; a bigger distance = flatter perspective.
                    cameraDistance = 14f * density
                }
                .clip(RoundedCornerShape(32.dp))
                .clickable(
                    enabled = !showFront,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { reveal() },
            contentAlignment = Alignment.Center
        ) {
            if (!showFront) {
                CardBack(sheen = sheen)
            } else {
                // The front is drawn mirrored by the flip, so we flip it once more to read correctly.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f },
                    contentAlignment = Alignment.Center
                ) {
                    CardFront(state = state, antIn = antIn.value, float = float)
                }
            }
        }

        if (!revealed) {
            Spacer(Modifier.height(16.dp))
            PrimaryButton(
                text = stringResource(R.string.check_state),
                trailingIcon = Lucide.Sparkles,
                modifier = Modifier.fillMaxWidth(),
                onClick = { reveal() }
            )
        }
    }
}

/** Face-down side: deep gradient, a thin frame, and a light sheen sweeping across. No hints. */
@Composable
private fun CardBack(sheen: Float) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF34203A), Color(0xFF1A1418), Color(0xFF2A2A16))))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(32.dp)),
        contentAlignment = Alignment.Center
    ) {
        // Fine diagonal lines, like the security print on a card.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 14.dp.toPx()
            var x = -size.height
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.035f), Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = 1.dp.toPx())
                x += step
            }
            // The moving sheen: a soft bright band that slides from left to right.
            val cx = size.width * sheen
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.07f), Color.Transparent),
                    start = Offset(cx - size.width * 0.35f, 0f),
                    end = Offset(cx + size.width * 0.35f, size.height)
                )
            )
        }
        // Inner frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.sealed), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.45f))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.ant_of_week), style = MaterialTheme.typography.headlineMedium, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.tap_to_reveal), style = MaterialTheme.typography.bodySmall, color = colors.lavender)
        }
    }
}

/** Face-up side: the state's color as a soft light, and the ant rising into it. */
@Composable
private fun CardFront(state: AntState, antIn: Float, float: Float) {
    val glow = state.glow()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF261C24), Color(0xFF1A1418))))
            .border(1.dp, glow.copy(alpha = 0.35f), RoundedCornerShape(32.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                Brush.radialGradient(
                    listOf(glow.copy(alpha = 0.42f * antIn), Color.Transparent),
                    center = Offset(center.x, center.y + size.height * 0.08f),
                    radius = size.minDimension * 0.6f
                ),
                radius = size.minDimension * 0.6f,
                center = Offset(center.x, center.y + size.height * 0.08f)
            )
        }
        Image(
            painter = painterResource(state.sticker()),
            contentDescription = stringResource(state.title),
            modifier = Modifier
                .padding(28.dp)
                .fillMaxSize()
                .graphicsLayer {
                    alpha = antIn
                    val s = 0.88f + 0.12f * antIn
                    scaleX = s
                    scaleY = s
                    translationY = (1f - antIn) * 40.dp.toPx() + float * 4.dp.toPx()
                }
        )
        Text(
            stringResource(state.title).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = glow,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 22.dp)
                .graphicsLayer { alpha = antIn }
        )
    }
}

/**
 * Horizontal meter from 0x to 2x+. Colored zones, and a marker that springs to your ratio.
 */
@Composable
private fun RatioMeter(ratio: Float) {
    val colors = AppTheme.colors
    val target = (ratio / 2f).coerceIn(0f, 1f)
    val marker = remember { Animatable(0f) }
    LaunchedEffect(target) {
        delay(600)
        marker.animateTo(target, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
    }
    // Mirrored in Arabic so "0x" (labels below, which flip) stays at the calm end of the bar.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f)
        ) {
            val y = size.height / 2
            val stroke = 8.dp.toPx()
            drawLine(
                Brush.horizontalGradient(
                    0f to AntState.BALLER.glow(),
                    0.3f to AntState.CHILL.glow(),
                    0.55f to AntState.BINDLE.glow(),
                    1f to AntState.BAG.glow()
                ),
                start = Offset(stroke / 2, y),
                end = Offset(size.width - stroke / 2, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            // Zone limits: 0.5x, 0.85x, 1.2x (divided by 2 because the meter goes to 2x).
            listOf(0.25f, 0.425f, 0.6f).forEach { f ->
                drawCircle(colors.background.copy(alpha = 0.8f), radius = 2.dp.toPx(), center = Offset(size.width * f, y))
            }
            val x = stroke / 2 + (size.width - stroke) * marker.value
            drawCircle(Color.White, radius = 11.dp.toPx(), center = Offset(x, y))
            drawCircle(colors.background, radius = 6.dp.toPx(), center = Offset(x, y))
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("0x", style = MaterialTheme.typography.bodySmall, color = colors.textMuted, modifier = Modifier.weight(1f))
            Text("1x", style = MaterialTheme.typography.bodySmall, color = colors.textMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Text("2x+", style = MaterialTheme.typography.bodySmall, color = colors.textMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
    }
}

/** All five ants in a row: yours in full color, the others greyed out. */
@Composable
private fun AntLadder(current: AntState) {
    val colors = AppTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        AntState.entries.forEach { state ->
            val active = state == current
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .scale(if (active) 1.1f else 1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (active) state.glow().copy(alpha = 0.18f) else colors.track)
                        .then(if (active) Modifier.border(1.5.dp, state.glow(), RoundedCornerShape(18.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(state.sticker()),
                        contentDescription = stringResource(state.title),
                        colorFilter = if (active) null else Grayscale,
                        alpha = if (active) 1f else 0.45f,
                        modifier = Modifier.size(46.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(state.range),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (active) colors.text else colors.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}

/** Small card for Home. Deliberately shows nothing about which ant you got. */
@Composable
fun AntTeaserCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    GlassCard(modifier = modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF34203A), Color(0xFF2A2A16))))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("?", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.mascot_of_week), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                Text(stringResource(R.string.mascot_sub), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
            Text(stringResource(R.string.check), style = MaterialTheme.typography.titleMedium, color = colors.lavender)
        }
    }
}
