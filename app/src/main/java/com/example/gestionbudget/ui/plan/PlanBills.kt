package com.example.gestionbudget.ui.plan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.Repeat
import com.composables.icons.lucide.Target
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.Trophy
import com.example.gestionbudget.R
import com.example.gestionbudget.data.Bill
import com.example.gestionbudget.data.BillStatus
import com.example.gestionbudget.data.BudgetSource
import com.example.gestionbudget.data.CategoryUse
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.Goal
import com.example.gestionbudget.data.GoalProgress
import com.example.gestionbudget.data.MonthSummary
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.data.UserSettings
import com.example.gestionbudget.data.formatAmount
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.GlassIconButton
import com.example.gestionbudget.ui.components.IconTile
import com.example.gestionbudget.ui.components.MoneyField
import com.example.gestionbudget.ui.components.PrimaryButton
import com.example.gestionbudget.ui.components.ProgressLine
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.SegmentedSelector
import com.example.gestionbudget.ui.components.SelectChip
import com.example.gestionbudget.ui.components.SmallNote
import com.example.gestionbudget.ui.components.appFieldColors
import com.example.gestionbudget.ui.components.currencyLabel
import com.example.gestionbudget.ui.components.icon
import com.example.gestionbudget.ui.components.money
import com.example.gestionbudget.ui.components.reduceMotion
import com.example.gestionbudget.ui.components.toAmountOrNull
import com.example.gestionbudget.ui.text
import com.example.gestionbudget.ui.theme.AppTheme

// ---------------------------------------------------------------------------------------------
// BILLS: what must be paid this month, and what already is.
// ---------------------------------------------------------------------------------------------

@Composable
internal fun BillsSection(
    settings: UserSettings,
    summary: MonthSummary,
    onAdd: () -> Unit,
    onOpen: (Bill) -> Unit,
    onPay: (Bill) -> Unit,
    onUnpay: (Bill) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = AppTheme.colors
    val statuses = summary.bills
    val paidCount = statuses.count { it.paid }

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        SectionLabel(stringResource(R.string.still_to_pay))
        Spacer(Modifier.height(8.dp))
        Row {
            Text(formatAmount(summary.unpaidBills), style = MaterialTheme.typography.displayLarge, color = colors.text, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(8.dp))
            Text(currencyLabel(), style = MaterialTheme.typography.titleMedium, color = colors.lavender, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.height(6.dp))
        SmallNote(stringResource(R.string.bills_paid_of, paidCount, statuses.size, money(statuses.sumOf { it.bill.amount })))
        if (statuses.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            ProgressLine(fraction = paidCount.toFloat() / statuses.size, color = colors.sage)
        }
    }

    // Reminders: say how they're set, and where to change it.
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpenSettings).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmallNote(
            if (settings.notifications) pluralStringResource(R.plurals.reminders_on_days, settings.reminderDays, settings.reminderDays)
            else stringResource(R.string.reminders_off_hint),
            color = if (settings.notifications) colors.textMuted else colors.lavender
        )
    }

    if (statuses.isEmpty()) {
        SmallNote(stringResource(R.string.no_bills))
        PrimaryButton(stringResource(R.string.add_a_bill), onClick = onAdd, trailingIcon = Lucide.Plus, modifier = Modifier.fillMaxWidth())
    }
    statuses.forEach { status ->
        key(status.bill.id) {
            BillRow(status, onClick = { onOpen(status.bill) }, onToggle = { if (status.paid) onUnpay(status.bill) else onPay(status.bill) })
        }
    }
}

@Composable
private fun BillRow(status: BillStatus, onClick: () -> Unit, onToggle: () -> Unit) {
    val colors = AppTheme.colors
    val bill = status.bill
    val days = status.daysUntilDue
    val (line, lineColor) = when {
        status.paid -> stringResource(R.string.bill_paid_amount, money(status.paidAmount)) to colors.sage
        days < 0 -> pluralStringResource(R.plurals.overdue_days, -days, -days) to colors.rose
        days == 0 -> stringResource(R.string.due_today) to colors.rose
        days == 1 -> stringResource(R.string.due_tomorrow) to colors.rose
        else -> pluralStringResource(R.plurals.due_in_days, days, days) to colors.textMuted
    }
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(bill.category?.icon ?: Lucide.Receipt, if (status.paid) colors.sage else colors.lavender)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(bill.name, style = MaterialTheme.typography.bodyLarge, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                SmallNote(line, color = lineColor)
            }
            Text(formatAmount(bill.amount), style = MaterialTheme.typography.titleMedium, color = if (status.paid) colors.textMuted else colors.text)
            Spacer(Modifier.width(10.dp))
            PaidToggle(paid = status.paid, name = bill.name, onClick = onToggle)
        }
    }
}

/** A round check: empty = not paid yet, filled sage = paid. Big enough to hit with a thumb (44dp). */
@Composable
private fun PaidToggle(paid: Boolean, name: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val label = stringResource(if (paid) R.string.mark_unpaid_x else R.string.mark_paid_x, name)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (paid) colors.sage else Color.Transparent)
            .border(1.5.dp, if (paid) colors.sage else colors.textMuted.copy(alpha = 0.5f), CircleShape)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(Lucide.Check, contentDescription = label, tint = if (paid) colors.onAccent else colors.textMuted.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun BillDialog(
    bill: Bill?,
    suggested: Set<ExpenseCategory>,
    onDismiss: () -> Unit,
    onSave: (name: String, amount: Double, day: Int, category: ExpenseCategory?) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = AppTheme.colors
    var name by rememberSaveable { mutableStateOf(bill?.name ?: "") }
    var amountText by rememberSaveable { mutableStateOf(bill?.amount?.let { plain(it) } ?: "") }
    var dayText by rememberSaveable { mutableStateOf(bill?.dueDay?.toString() ?: "") }
    var category by rememberSaveable { mutableStateOf(bill?.category) }
    var confirmDelete by remember { mutableStateOf(false) }

    val amount = amountText.toAmountOrNull()
    val day = dayText.toIntOrNull()
    val dayOk = dayText.isEmpty() || (day != null && day in 1..31)
    val isValid = name.isNotBlank() && amount != null && day != null && day in 1..31
    // Categories you track first: rent is Housing, Netflix is Subscriptions...
    val categories = remember(suggested) { suggested.sortedBy { it.ordinal } + ExpenseCategory.entries.filterNot { it in suggested } }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(if (bill == null) R.string.new_bill else R.string.edit_bill), style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name, onValueChange = { if (it.length <= 40) name = it },
                    label = { Text(stringResource(R.string.bill_name_hint)) }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), colors = appFieldColors(), modifier = Modifier.fillMaxWidth()
                )
                MoneyField(amountText, { amountText = it }, stringResource(R.string.amount))
                OutlinedTextField(
                    value = dayText, onValueChange = { if (it.length <= 2) dayText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.day_of_month)) }, singleLine = true,
                    isError = !dayOk,
                    supportingText = { Text(stringResource(if (dayOk) R.string.day_31_help else R.string.day_range_error)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp), colors = appFieldColors(), modifier = Modifier.fillMaxWidth()
                )
                SectionLabel(stringResource(R.string.counts_as))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { c ->
                        SelectChip(stringResource(c.label), selected = c == category, onClick = { category = if (category == c) null else c }, icon = c.icon)
                    }
                }
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.delete_bill), color = colors.rose) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), amount!!, day!!, category) }, enabled = isValid) {
                Text(stringResource(if (bill == null) R.string.add else R.string.save), color = if (isValid) colors.lavender else colors.textMuted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
    )

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.delete_bill_title, name)) },
            text = { Text(stringResource(R.string.delete_bill_text)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.delete), color = colors.rose) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
        )
    }
}
