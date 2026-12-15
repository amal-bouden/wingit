package com.example.gestionbudget.ui.stats

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import com.example.gestionbudget.ui.text
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.scale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Crown
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.example.gestionbudget.data.Trait
import com.example.gestionbudget.data.VibeCheck
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.IconTile
import com.example.gestionbudget.ui.components.PrimaryButton
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.icon
import com.example.gestionbudget.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The "judgment" screen. It places your money habits on a RESPONSIBLE <-> IMPULSIVE gauge,
 * tells you what kind of spender you are (nerdy, foodie, glow-up...) and roasts you a little.
 * The reveal is choreographed: gauge first, then the verdict, then the details.
 */
@Composable
fun VibeCheckScreen(vibe: VibeCheck?, onBack: () -> Unit, onLoadDemo: (() -> Unit)?) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(kicker = stringResource(R.string.last_30_days), title = stringResource(R.string.vibe_check), onBack = onBack)

        if (vibe == null) {
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.vibe_not_enough),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textMuted
            )
            // Demo data is a developer tool: only offered when developer mode is on.
            if (onLoadDemo != null) {
                PrimaryButton(stringResource(R.string.try_with_demo), onClick = onLoadDemo, trailingIcon = Lucide.Sparkles, modifier = Modifier.fillMaxWidth())
            }
            return@Column
        }

        // Reveal steps: 0 = gauge only, 1 = + verdict, 2 = + everything else.
        var stage by remember { mutableStateOf(0) }
        LaunchedEffect(Unit) {
            delay(1300); stage = 1
            delay(500); stage = 2
        }

        val impulse = vibe.impulseScore
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
            ImpulseGauge(impulse)
            Spacer(Modifier.height(4.dp))
            AnimatedVisibility(visible = stage >= 1, enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        vibe.verdict.text(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.text,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        vibe.verdictLine.text(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        AnimatedVisibility(visible = stage >= 2, enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 4 }) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // ---- Persona ----
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Lucide.Crown, colors.lavender)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            SectionLabel(stringResource(R.string.your_persona))
                            Text(vibe.persona.text(), style = MaterialTheme.typography.titleMedium, color = colors.text)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(vibe.personaLine.text(), style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
                }

                // ---- What moved the needle: each habit as a bar ----
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                    SectionLabel(stringResource(R.string.what_moved_needle))
                    Spacer(Modifier.height(14.dp))
                    vibe.traits.forEachIndexed { i, trait ->
                        if (i > 0) Spacer(Modifier.height(16.dp))
                        TraitBar(trait)
                    }
                }

                // ---- Signature move: you vs people like you ----
                vibe.signature?.let { sig ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(sig.category.icon, colors.sage)
                            Spacer(Modifier.width(14.dp))
                            Column {
                                SectionLabel(stringResource(R.string.signature_move))
                                Text(stringResource(sig.category.label), style = MaterialTheme.typography.titleMedium, color = colors.text)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        val locale = LocalConfiguration.current.locales[0] // "3.2" in English, "3,2" in French
                        val sentence = if (sig.typicalShare <= 0.015f) {
                            stringResource(R.string.signature_rare, vibe.comparedTo.text(), (sig.yourShare * 100).roundToInt())
                        } else {
                            stringResource(
                                R.string.signature_more,
                                String.format(locale, "%.1f", sig.ratio),
                                stringResource(sig.category.label).lowercase(locale),
                                vibe.comparedTo.text(),
                            )
                        }
                        Text(sentence, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
                        Spacer(Modifier.height(16.dp))
                        val maxShare = maxOf(sig.yourShare, sig.typicalShare, 0.01f)
                        ComparisonBar(stringResource(R.string.you), sig.yourShare, maxShare, Brush.horizontalGradient(listOf(colors.sage, colors.lavender)))
                        Spacer(Modifier.height(10.dp))
                        ComparisonBar(stringResource(R.string.others), sig.typicalShare, maxShare, Brush.horizontalGradient(listOf(colors.textMuted, colors.textMuted)))
                    }
                }

                // ---- Roasts ----
                vibe.extraRoasts.forEach { roast ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Lucide.Flame, contentDescription = null, tint = colors.rose, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(roast.text(), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                        }
                    }
                }

                Text(
                    stringResource(R.string.vibe_footer, vibe.transactionCount, vibe.comparedTo.text()),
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
 * Half-circle gauge from RESPONSIBLE (left) to IMPULSIVE (right). The needle swings into place
 * with a bouncy spring, like a real dial settling.
 */
@Composable
private fun ImpulseGauge(impulse: Float) {
    val colors = AppTheme.colors
    val needle = remember { Animatable(0f) }
    LaunchedEffect(impulse) {
        delay(300)
        needle.animateTo(impulse, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessVeryLow))
    }
    val percent by animateFloatAsState(impulse * 100, tween(1200, delayMillis = 300, easing = FastOutSlowInEasing), label = "percent")

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        // In Arabic the labels below swap sides (right-to-left), so the dial is mirrored to match.
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Canvas(modifier = Modifier.fillMaxWidth().aspectRatio(2f).scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f)) {
            val stroke = 16.dp.toPx()
            val radius = size.width / 2 - stroke
            val center = Offset(size.width / 2, size.height - 4.dp.toPx())
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2, radius * 2)
            // Background arc with the full gradient: sage (responsible) -> lavender -> rose (impulsive).
            drawArc(
                brush = Brush.horizontalGradient(listOf(colors.sage, colors.lavender, colors.rose)),
                startAngle = 180f, sweepAngle = 180f, useCenter = false,
                topLeft = arcTopLeft, size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
                alpha = 0.9f
            )
            // Needle: angle goes from 180° (left) to 360° (right).
            val angle = Math.toRadians((180.0 + 180.0 * needle.value.coerceIn(0f, 1f)))
            val tip = Offset(
                center.x + (radius - stroke * 1.2f) * cos(angle).toFloat(),
                center.y + (radius - stroke * 1.2f) * sin(angle).toFloat()
            )
            drawLine(colors.text, center, tip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(colors.text, radius = 9.dp.toPx(), center = center)
            drawCircle(colors.background, radius = 4.dp.toPx(), center = center)
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            SectionLabel(stringResource(R.string.responsible), modifier = Modifier.weight(1f))
            SectionLabel(stringResource(R.string.impulsive))
        }
        Text("${percent.roundToInt()}%", style = MaterialTheme.typography.displayLarge, color = colors.text)
        SectionLabel(stringResource(R.string.impulsive_unit))
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ComparisonBar(label: String, share: Float, maxShare: Float, brush: Brush) {
    val colors = AppTheme.colors
    val fill by animateFloatAsState(share / maxShare, tween(1000, easing = FastOutSlowInEasing), label = "compare")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, modifier = Modifier.width(56.dp))
        Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(colors.track)) {
            Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape).background(brush))
        }
        Spacer(Modifier.width(10.dp))
        Text("${(share * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.text, modifier = Modifier.width(40.dp))
    }
}

/** One habit: name, a 0..1 bar (mint = calm, coral = impulsive) and the sentence behind it. */
@Composable
private fun TraitBar(trait: Trait) {
    val colors = AppTheme.colors
    val fill by animateFloatAsState(trait.value.coerceAtLeast(0.03f), tween(900, easing = FastOutSlowInEasing), label = "trait")
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(trait.label.text(), style = MaterialTheme.typography.bodyLarge, color = colors.text, modifier = Modifier.weight(1f))
            Text(
                when {
                    trait.value < 0.34f -> stringResource(R.string.trait_calm)
                    trait.value < 0.67f -> stringResource(R.string.trait_hmm)
                    else -> stringResource(R.string.trait_yikes)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (trait.value < 0.67f) colors.textMuted else colors.rose
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(colors.track)) {
            Box(
                Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(colors.sage, if (trait.value > 0.5f) colors.rose else colors.lavender)))
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(trait.detail.text(), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}
