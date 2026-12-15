package com.example.gestionbudget.ui.stats

import com.example.gestionbudget.ui.components.currencyLabel
import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import com.example.gestionbudget.ui.text
import com.example.gestionbudget.ui.components.autoMirror
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Gauge
import com.composables.icons.lucide.Hash
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TrendingDown
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.WandSparkles
import com.example.gestionbudget.data.Period
import com.example.gestionbudget.data.PeriodStats
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.computeStats
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.GlassIconButton
import com.example.gestionbudget.ui.components.IconTile
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.SegmentedSelector
import com.example.gestionbudget.ui.components.formatMoney
import com.example.gestionbudget.ui.components.icon
import com.example.gestionbudget.ui.theme.AppTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    transactions: List<Transaction>,
    vibeIsNew: Boolean,
    onOpenVibeCheck: () -> Unit,
) {
    val colors = AppTheme.colors
    var period by rememberSaveable { mutableStateOf(Period.WEEK) }
    var offset by rememberSaveable { mutableIntStateOf(0) } // 0 = now, -1 = previous...
    // remember(keys) recomputes only when one of the keys changes, not on every redraw.
    val stats = remember(transactions, period, offset) { computeStats(transactions, period, offset) }
    val animationKey = "$period$offset"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(kicker = stringResource(R.string.insights), title = stringResource(R.string.tab_stats))

        SegmentedSelector(
            options = Period.entries,
            selected = period,
            label = { stringResource(it.label) },
            onSelect = { period = it; offset = 0 },
            height = 46.dp
        )

        // ---- Period navigation: ‹ This week › ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(Lucide.ChevronLeft, stringResource(R.string.previous), onClick = { offset-- })
            AnimatedContent(
                targetState = stats.title.text(), // compare the words, not the recipe
                transitionSpec = {
                    (slideInHorizontally(tween(250)) { it / 3 } + fadeIn(tween(250)))
                        .togetherWith(slideOutHorizontally(tween(250)) { -it / 3 } + fadeOut(tween(150)))
                },
                modifier = Modifier.weight(1f),
                label = "periodTitle"
            ) { title ->
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            GlassIconButton(
                Lucide.ChevronRight, stringResource(R.string.next),
                onClick = { if (offset < 0) offset++ },
                tint = if (offset < 0) colors.text else colors.textMuted.copy(alpha = 0.3f)
            )
        }

        SpentHero(stats, period)

        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            SectionLabel(stringResource(R.string.spending_over_time))
            Spacer(Modifier.height(6.dp))
            BarChart(stats.buckets, animationKey = animationKey)
        }

        if (stats.categories.isNotEmpty()) {
            CategoryBreakdown(stats, animationKey)
        }

        QuickFacts(stats, period)

        VibeTeaser(isNew = vibeIsNew, onClick = onOpenVibeCheck)
    }
}

@Composable
private fun SpentHero(stats: PeriodStats, period: Period) {
    val colors = AppTheme.colors
    val shown by animateFloatAsState(stats.spent.toFloat(), tween(800, easing = FastOutSlowInEasing), label = "spent")
    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        SectionLabel(stringResource(R.string.spent))
        Spacer(Modifier.height(8.dp))
        Row {
            Text(formatMoney(shown.toDouble()), style = MaterialTheme.typography.displayLarge, color = colors.text, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(8.dp))
            Text(currencyLabel(), style = MaterialTheme.typography.titleMedium, color = colors.lavender, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.height(12.dp))
        val change = stats.change
        if (change == null) {
            Text(stringResource(R.string.nothing_to_compare), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        } else {
            // Spending MORE is bad (rose), spending LESS is good (sage).
            val up = change > 0
            val tint = if (up) colors.rose else colors.sage
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (up) Lucide.TrendingUp else Lucide.TrendingDown, null, tint = tint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                // One full sentence per case: word order differs between languages, so we never glue pieces.
                val sentence = when (period) {
                    Period.DAY -> if (up) R.string.more_than_day else R.string.less_than_day
                    Period.WEEK -> if (up) R.string.more_than_week else R.string.less_than_week
                    Period.MONTH -> if (up) R.string.more_than_month else R.string.less_than_month
                }
                Text(
                    stringResource(sentence, (abs(change) * 100).roundToInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = tint
                )
            }
        }
    }
}

@Composable
private fun CategoryBreakdown(stats: PeriodStats, animationKey: Any) {
    val colors = AppTheme.colors
    val palette = chartPalette()
    // Top 5 categories, everything else grouped as "Other".
    val top = stats.categories.take(5)
    val otherShare = stats.categories.drop(5).sumOf { it.share.toDouble() }.toFloat()
    val shares = top.map { it.share } + if (otherShare > 0f) listOf(otherShare) else emptyList()

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        SectionLabel(stringResource(R.string.where_it_went))
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                DonutChart(shares = shares, colors = palette, animationKey = animationKey)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(top.first().share * 100).roundToInt()}%", style = MaterialTheme.typography.headlineMedium, color = colors.text)
                    Text(stringResource(top.first().category.label), style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                top.forEachIndexed { i, item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(palette[i % palette.size]))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(item.category.label), style = MaterialTheme.typography.bodySmall, color = colors.text, maxLines = 1, modifier = Modifier.weight(1f))
                        Text("${(item.share * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
                if (otherShare > 0f) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(palette[top.size % palette.size]))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.other), style = MaterialTheme.typography.bodySmall, color = colors.text, modifier = Modifier.weight(1f))
                        Text("${(otherShare * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        // Detailed rows with animated share bars.
        top.forEachIndexed { i, item ->
            val fill by animateFloatAsState(item.share, tween(900, delayMillis = 100 * i, easing = FastOutSlowInEasing), label = "share")
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                IconTile(item.category.icon, palette[i % palette.size], size = 36.dp, iconSize = 16.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row {
                        Text(stringResource(item.category.label), style = MaterialTheme.typography.bodyLarge, color = colors.text, modifier = Modifier.weight(1f))
                        Text(formatMoney(item.amount), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(colors.track)) {
                        Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape).background(palette[i % palette.size]))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickFacts(stats: PeriodStats, period: Period) {
    val days = when (period) { Period.DAY -> 1; Period.WEEK -> 7; Period.MONTH -> stats.buckets.size }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FactTile(Lucide.Gauge, stringResource(R.string.per_day), formatMoney(stats.spent / days), Modifier.weight(1f))
        FactTile(Lucide.Hash, stringResource(R.string.entries), stats.transactionCount.toString(), Modifier.weight(1f))
        FactTile(Lucide.Flame, stringResource(R.string.biggest), stats.biggest?.let { formatMoney(it.amount) } ?: "–", Modifier.weight(1f))
    }
}

@Composable
private fun FactTile(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    GlassCard(modifier = modifier, cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
        Icon(icon, contentDescription = null, tint = colors.lavender, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(10.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = colors.text, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
    }
}

@Composable
private fun VibeTeaser(isNew: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(colors.lavender, colors.rose))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Lucide.WandSparkles, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.vibe_check), style = MaterialTheme.typography.titleMedium, color = colors.text)
                    if (isNew) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.badge_new),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.rose)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(stringResource(R.string.vibe_card_sub), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
            Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp).autoMirror(Lucide.ChevronRight))
        }
    }
}
