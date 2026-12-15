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

/** The three parts of the Plan tab. */
enum class PlanSection(val label: Int) {
    BUDGET(R.string.plan_budget), BILLS(R.string.plan_bills), GOALS(R.string.plan_goals)
}

/** Everything the Plan tab can ask the app to do. Grouped so the screen's signature stays readable. */
class PlanActions(
    val savePlan: ((UserSettings) -> UserSettings) -> Unit,
    val setLimit: (ExpenseCategory, Double?) -> Unit,
    val addBill: (name: String, amount: Double, day: Int, category: ExpenseCategory?) -> Unit,
    val updateBill: (Bill) -> Unit,
    val removeBill: (Bill) -> Unit,
    val payBill: (Bill) -> Unit,
    val unpayBill: (Bill) -> Unit,
    val saveGoal: (goal: Goal?, name: String, target: Double, deadline: Long?, monthlyAuto: Double) -> Unit,
    val removeGoal: (Goal) -> Unit,
    val moveMoney: (goal: Goal, amount: Double, withdraw: Boolean) -> Unit,
    val openSettings: () -> Unit,
)

/**
 * PLAN: where the month is decided. Budget (how much I can spend), Bills (what must be paid),
 * Goals (what I'm saving for). All three feed the same "left to spend" number on Home.
 */
@Composable
fun PlanScreen(
    settings: UserSettings,
    summary: MonthSummary,
    goals: List<GoalProgress>,
    section: PlanSection,
    onSectionChange: (PlanSection) -> Unit,
    actions: PlanActions,
) {
    // Which dialog is open. Kept here (not in each section) so the header's "+" can open them too.
    var editingBudget by rememberSaveable { mutableStateOf(false) }
    var billDialog by remember { mutableStateOf<BillDialogState?>(null) }
    var goalDialog by remember { mutableStateOf<GoalDialogState?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(
            kicker = remember { Txt.Date(System.currentTimeMillis(), "MMMMy") }.text(),
            title = stringResource(R.string.tab_plan),
            action = {
                when (section) {
                    PlanSection.BUDGET -> GlassIconButton(Lucide.Pencil, stringResource(R.string.edit_budget), { editingBudget = true }, tint = AppTheme.colors.lavender)
                    PlanSection.BILLS -> GlassIconButton(Lucide.Plus, stringResource(R.string.add_bill), { billDialog = BillDialogState(null) }, tint = AppTheme.colors.lavender)
                    PlanSection.GOALS -> GlassIconButton(Lucide.Plus, stringResource(R.string.new_goal), { goalDialog = GoalDialogState(null) }, tint = AppTheme.colors.lavender)
                }
            }
        )
        SegmentedSelector(
            options = PlanSection.entries.toList(),
            selected = section,
            label = { stringResource(it.label) },
            onSelect = onSectionChange,
            height = 46.dp,
        )
        AnimatedContent(
            targetState = section,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "planSection"
        ) { shown ->
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (shown) {
                    PlanSection.BUDGET -> BudgetSection(settings, summary, onEditBudget = { editingBudget = true }, onSetLimit = actions.setLimit)
                    PlanSection.BILLS -> BillsSection(
                        settings = settings,
                        summary = summary,
                        onAdd = { billDialog = BillDialogState(null) },
                        onOpen = { billDialog = BillDialogState(it) },
                        onPay = actions.payBill,
                        onUnpay = actions.unpayBill,
                        onOpenSettings = actions.openSettings,
                    )
                    PlanSection.GOALS -> GoalsSection(
                        goals = goals,
                        onAdd = { goalDialog = GoalDialogState(null) },
                        onOpen = { goalDialog = GoalDialogState(it) },
                        onMove = actions.moveMoney,
                    )
                }
            }
        }
    }

    if (editingBudget) {
        BudgetDialog(
            settings = settings,
            onDismiss = { editingBudget = false },
            onSave = { budget, payday, expected ->
                actions.savePlan { it.copy(monthlyBudget = budget, payday = payday, expectedIncome = expected) }
                editingBudget = false
            }
        )
    }
    billDialog?.let { state ->
        BillDialog(
            bill = state.bill,
            suggested = settings.categories,
            onDismiss = { billDialog = null },
            onSave = { name, amount, day, category ->
                if (state.bill == null) actions.addBill(name, amount, day, category)
                else actions.updateBill(state.bill.copy(name = name, amount = amount, dueDay = day, category = category))
                billDialog = null
            },
            onDelete = state.bill?.let { bill -> { actions.removeBill(bill); billDialog = null } }
        )
    }
    goalDialog?.let { state ->
        GoalDialog(
            goal = state.goal,
            onDismiss = { goalDialog = null },
            onSave = { name, target, deadline, auto ->
                actions.saveGoal(state.goal, name, target, deadline, auto)
                goalDialog = null
            },
            onDelete = state.goal?.let { goal -> { actions.removeGoal(goal); goalDialog = null } }
        )
    }
}

// Small wrappers so "dialog closed" (null) and "dialog open for a NEW item" (bill = null) are different.
private class BillDialogState(val bill: Bill?)
private class GoalDialogState(val goal: Goal?)

// ---------------------------------------------------------------------------------------------
// BUDGET
// ---------------------------------------------------------------------------------------------

@Composable
private fun BudgetSection(
    settings: UserSettings,
    summary: MonthSummary,
    onEditBudget: () -> Unit,
    onSetLimit: (ExpenseCategory, Double?) -> Unit,
) {
    val colors = AppTheme.colors
    var limitFor by remember { mutableStateOf<ExpenseCategory?>(null) }

    if (summary.budget == null) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
            IconTile(Lucide.Target, colors.lavender)
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.no_budget_title), style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(6.dp))
            SmallNote(stringResource(R.string.no_budget_text))
            Spacer(Modifier.height(16.dp))
            PrimaryButton(stringResource(R.string.set_budget), onClick = onEditBudget, modifier = Modifier.fillMaxWidth())
        }
    } else {
        val left = summary.left ?: 0.0
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp), onClick = onEditBudget) {
            SectionLabel(stringResource(if (left >= 0) R.string.left_to_spend else R.string.over_budget))
            Spacer(Modifier.height(8.dp))
            Row {
                Text(
                    formatAmount(kotlin.math.abs(left)),
                    style = MaterialTheme.typography.displayLarge,
                    color = if (left >= 0) colors.text else colors.rose,
                    modifier = Modifier.alignByBaseline()
                )
                Spacer(Modifier.width(8.dp))
                Text(currencyLabel(), style = MaterialTheme.typography.titleMedium, color = colors.lavender, modifier = Modifier.alignByBaseline())
            }
            Spacer(Modifier.height(4.dp))
            SmallNote(stringResource(R.string.budget_of, money(summary.budget), stringResource(summary.source.label)))
            Spacer(Modifier.height(18.dp))
            ProgressLine(
                fraction = summary.usedFraction,
                brush = Brush.horizontalGradient(listOf(colors.sage, colors.lavender)),
                marker = summary.timeFraction,
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                SmallNote(stringResource(R.string.pct_used, (summary.usedFraction * 100).toInt()), modifier = Modifier.weight(1f))
                SmallNote(stringResource(R.string.pct_month, (summary.timeFraction * 100).toInt()))
            }
            Spacer(Modifier.height(12.dp))
            val (paceText, paceColor) = pace(summary)
            Text(paceText, style = MaterialTheme.typography.bodyLarge, color = paceColor)
            if (left > 0 && summary.perDay != null) {
                SmallNote(pluralStringResource(R.plurals.per_day_for, summary.daysLeft, money(summary.perDay), summary.daysLeft))
            }
        }

        // Where the budget went, line by line: the math is never a mystery.
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
            MathLine(stringResource(R.string.math_budget), summary.budget, colors.text, sign = "")
            MathLine(stringResource(R.string.math_spent), summary.spent, colors.rose, sign = "−")
            MathLine(stringResource(R.string.math_bills), summary.unpaidBills, colors.rose, sign = "−")
            MathLine(stringResource(R.string.math_saved), summary.saved, colors.lavender, sign = "−")
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.track))
            Spacer(Modifier.height(6.dp))
            MathLine(stringResource(R.string.math_left), left, if (left >= 0) colors.sage else colors.rose, sign = if (left < 0) "−" else "", bold = true)
            if (summary.source != BudgetSource.INCOME && summary.income > 0) {
                Spacer(Modifier.height(8.dp))
                SmallNote(stringResource(R.string.income_this_month, money(summary.income)))
            }
        }
    }

    // ---- Category limits ----
    SectionLabel(stringResource(R.string.category_limits))
    val limited = summary.categories.filter { it.limit != null }
    if (limited.isEmpty()) SmallNote(stringResource(R.string.limits_intro))
    limited.forEach { use -> key(use.category) { LimitRow(use, onClick = { limitFor = use.category }) } }

    // Offer the categories you track (or spend on) that don't have a limit yet.
    val candidates = remember(settings.categories, summary.categories) {
        (summary.categories.filter { it.limit == null && it.spent > 0 }.map { it.category } +
            settings.categories.sortedBy { it.ordinal }).distinct().filter { it !in settings.categoryLimits }
    }
    if (candidates.isNotEmpty()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            candidates.forEach { c -> SelectChip(stringResource(c.label), selected = false, onClick = { limitFor = c }, icon = c.icon) }
        }
    }

    limitFor?.let { category ->
        LimitDialog(
            category = category,
            current = settings.categoryLimits[category],
            spent = summary.categories.firstOrNull { it.category == category }?.spent ?: 0.0,
            onDismiss = { limitFor = null },
            onSave = { onSetLimit(category, it); limitFor = null },
        )
    }
}

/** Compares how much of the budget is gone with how much of the month is gone. */
@Composable
private fun pace(summary: MonthSummary): Pair<String, Color> {
    val colors = AppTheme.colors
    val gap = summary.usedFraction - summary.timeFraction
    return when {
        (summary.left ?: 0.0) < 0 -> stringResource(R.string.pace_over) to colors.rose
        gap > 0.12f -> stringResource(R.string.pace_fast) to colors.rose
        gap < -0.12f -> stringResource(R.string.pace_ahead) to colors.sage
        else -> stringResource(R.string.pace_on_track) to colors.text
    }
}

@Composable
private fun MathLine(label: String, amount: Double, color: Color, sign: String, bold: Boolean = false) {
    val colors = AppTheme.colors
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge, color = if (bold) colors.text else colors.textMuted, modifier = Modifier.weight(1f))
        Text(sign + formatAmount(kotlin.math.abs(amount)), style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun LimitRow(use: CategoryUse, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val limit = use.limit ?: return
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(use.category.icon, if (use.over) colors.rose else colors.lavender, size = 38.dp, iconSize = 18.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(use.category.label), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                SmallNote(
                    if (use.over) stringResource(R.string.limit_over, money(use.spent - limit))
                    else stringResource(R.string.limit_left, money(limit - use.spent)),
                    color = if (use.over) colors.rose else colors.textMuted
                )
            }
            Text("${formatAmount(use.spent)} / ${formatAmount(limit)}", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
        }
        Spacer(Modifier.height(10.dp))
        ProgressLine(fraction = use.fraction, color = if (use.fraction >= 0.8f) colors.rose.copy(alpha = 0.8f) else colors.sage)
    }
}

@Composable
private fun BudgetDialog(settings: UserSettings, onDismiss: () -> Unit, onSave: (budget: Double?, payday: Int?, expected: Double?) -> Unit) {
    val colors = AppTheme.colors
    var budget by rememberSaveable { mutableStateOf(settings.monthlyBudget?.let { plain(it) } ?: "") }
    var payday by rememberSaveable { mutableStateOf(settings.payday?.toString() ?: "") }
    var expected by rememberSaveable { mutableStateOf(settings.expectedIncome?.let { plain(it) } ?: "") }
    val day = payday.toIntOrNull()
    val dayOk = payday.isEmpty() || (day != null && day in 1..31)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.your_month), style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                MoneyField(budget, { budget = it }, stringResource(R.string.monthly_budget), supporting = stringResource(R.string.monthly_budget_help))
                OutlinedTextField(
                    value = payday,
                    onValueChange = { if (it.length <= 2) payday = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.payday_field)) },
                    supportingText = { Text(stringResource(if (dayOk) R.string.payday_help else R.string.day_range_error)) },
                    isError = !dayOk,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = appFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                MoneyField(expected, { expected = it }, stringResource(R.string.expected_income), supporting = stringResource(R.string.expected_income_help))
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(budget.toAmountOrNull(), day, expected.toAmountOrNull()) }, enabled = dayOk) {
                Text(stringResource(R.string.save), color = if (dayOk) colors.lavender else colors.textMuted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
    )
}

@Composable
private fun LimitDialog(category: ExpenseCategory, current: Double?, spent: Double, onDismiss: () -> Unit, onSave: (Double?) -> Unit) {
    val colors = AppTheme.colors
    var text by rememberSaveable { mutableStateOf(current?.let { plain(it) } ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        icon = { Icon(category.icon, contentDescription = null, tint = colors.lavender) },
        title = { Text(stringResource(R.string.limit_for, stringResource(category.label))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallNote(stringResource(R.string.limit_help, money(spent)))
                MoneyField(text, { text = it }, stringResource(R.string.per_month))
                if (current != null) {
                    TextButton(onClick = { onSave(null) }) { Text(stringResource(R.string.remove_limit), color = colors.rose) }
                }
            }
        },
        confirmButton = {
            val value = text.toAmountOrNull()
            TextButton(onClick = { onSave(value) }, enabled = value != null) {
                Text(stringResource(R.string.save), color = if (value != null) colors.lavender else colors.textMuted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
    )
}

/** 800.0 -> "800", 12.5 -> "12.5": how a person would type it. */
internal fun plain(value: Double): String =
    java.math.BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
