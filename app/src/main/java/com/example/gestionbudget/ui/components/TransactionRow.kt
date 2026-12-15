package com.example.gestionbudget.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.Wallet
import com.example.gestionbudget.R
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.data.formatAmount
import com.example.gestionbudget.ui.text
import com.example.gestionbudget.ui.theme.AppTheme
import kotlinx.coroutines.delay

/** What an entry is called when it has no note: its category, its income source, or its goal. */
@Composable
fun Transaction.title(goalName: String?): String = note.ifBlank {
    when {
        goalId != null -> goalName ?: stringResource(R.string.savings)
        isIncome -> stringResource(source?.label ?: R.string.income)
        else -> stringResource(category?.label ?: R.string.expense)
    }
}

/** The small grey line under the title: "Dining", "Salary", "Saved", "Bill"... */
@Composable
fun Transaction.kind(): String = when {
    goalId != null && isIncome -> stringResource(R.string.kind_withdrawal)
    goalId != null -> stringResource(R.string.kind_saved)
    isIncome -> stringResource(source?.label ?: R.string.income)
    billId != null -> stringResource(R.string.kind_bill, stringResource(category?.label ?: R.string.expense))
    else -> stringResource(category?.label ?: R.string.expense)
}

/**
 * One entry of the history. Shared by Home and the History screen so they always look the same.
 * [showTime]: History groups entries by day, so it only needs the time; Home shows date + time.
 */
@Composable
fun TransactionRow(
    tx: Transaction,
    goalName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showTime: Boolean = false,
) {
    val colors = AppTheme.colors
    val accent = when {
        tx.isTransfer -> colors.lavender
        tx.isIncome -> colors.sage
        else -> colors.rose
    }
    val icon = when {
        tx.isTransfer -> Lucide.PiggyBank
        tx.isIncome -> Lucide.Wallet
        tx.billId != null && tx.category == null -> Lucide.Receipt
        else -> tx.category?.icon ?: Lucide.Receipt
    }
    val time = Txt.Date(tx.timestamp, "Hm").text()
    val date = if (showTime) time else Txt.Date(tx.timestamp, "MMMd").text() + " · " + time
    val title = tx.title(goalName)
    val kind = tx.kind()
    // Money coming back to you (income, or taken out of savings) is "+".
    val amount = (if (tx.isIncome) "+" else "−") + formatAmount(tx.amount)
    val spoken = "$title, $kind, ${money(tx.amount)}, $date"

    GlassCard(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = spoken },
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = icon, tint = accent)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("$kind · $date", style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Text(text = amount, style = MaterialTheme.typography.titleMedium, color = accent)
        }
    }
}

/** Fades and slides its content up, each item a bit later than the previous one. Skipped in reduce motion. */
@Composable
fun StaggeredItem(index: Int, content: @Composable () -> Unit) {
    val calm = reduceMotion
    var visible by remember { mutableStateOf(calm) }
    LaunchedEffect(Unit) {
        if (!calm) delay(350L + index.coerceAtMost(8) * 90L)
        visible = true
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (calm) 0 else 550, easing = FastOutSlowInEasing),
        label = "stagger"
    )
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 40.dp.toPx()
        }
    ) {
        content()
    }
}
