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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import java.util.Calendar
import java.util.TimeZone

// ---------------------------------------------------------------------------------------------
// GOALS: money put aside for something. Moving money into a goal is not spending: it leaves
// "left to spend" (so you don't spend it by accident) but stays out of your stats and the ant.
// ---------------------------------------------------------------------------------------------

@Composable
internal fun GoalsSection(
    goals: List<GoalProgress>,
    onAdd: () -> Unit,
    onOpen: (Goal) -> Unit,
    onMove: (Goal, Double, Boolean) -> Unit,
) {
    val colors = AppTheme.colors
    var moving by remember { mutableStateOf<Pair<GoalProgress, Boolean>?>(null) } // goal + withdraw?

    if (goals.isEmpty()) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
            IconTile(Lucide.PiggyBank, colors.lavender)
            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.no_goals_title), style = MaterialTheme.typography.titleMedium, color = colors.text)
            Spacer(Modifier.height(6.dp))
            SmallNote(stringResource(R.string.no_goals_text))
            Spacer(Modifier.height(16.dp))
            PrimaryButton(stringResource(R.string.new_goal), onClick = onAdd, trailingIcon = Lucide.Plus, modifier = Modifier.fillMaxWidth())
        }
        return
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
        SectionLabel(stringResource(R.string.total_saved_label))
        Spacer(Modifier.height(8.dp))
        Row {
            Text(formatAmount(goals.sumOf { it.saved }), style = MaterialTheme.typography.displayLarge, color = colors.text, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(8.dp))
            Text(currencyLabel(), style = MaterialTheme.typography.titleMedium, color = colors.lavender, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.height(6.dp))
        val thisMonth = goals.sumOf { it.savedThisMonth }
        SmallNote(
            if (thisMonth > 0) stringResource(R.string.saved_this_month, money(thisMonth)) else stringResource(R.string.nothing_saved_this_month),
            color = if (thisMonth > 0) colors.sage else colors.textMuted
        )
    }

    goals.forEach { progress ->
        key(progress.goal.id) {
            GoalCard(
                progress = progress,
                onClick = { onOpen(progress.goal) },
                onAdd = { moving = progress to false },
                onTakeOut = { moving = progress to true },
            )
        }
    }

    moving?.let { (progress, withdraw) ->
        MoveMoneyDialog(
            progress = progress,
            withdraw = withdraw,
            onDismiss = { moving = null },
            onConfirm = { amount -> onMove(progress.goal, amount, withdraw); moving = null },
        )
    }
}

@Composable
private fun GoalCard(progress: GoalProgress, onClick: () -> Unit, onAdd: () -> Unit, onTakeOut: () -> Unit) {
    val colors = AppTheme.colors
    val goal = progress.goal
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, contentPadding = PaddingValues(18.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalRing(progress.fraction, reached = progress.reached)
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.titleMedium, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                SmallNote(stringResource(R.string.x_of_y, formatAmount(progress.saved), money(goal.target)), color = colors.text)
                Spacer(Modifier.height(2.dp))
                val (line, lineColor) = when {
                    progress.reached -> stringResource(R.string.goal_reached_line) to colors.sage
                    progress.late -> stringResource(R.string.goal_late, money(progress.remaining)) to colors.rose
                    progress.perWeekNeeded != null && goal.deadline != null ->
                        stringResource(R.string.goal_pace, money(progress.perWeekNeeded), Txt.Date(goal.deadline, "MMMd").text()) to colors.textMuted
                    else -> stringResource(R.string.goal_left, money(progress.remaining)) to colors.textMuted
                }
                SmallNote(line, color = lineColor)
                if (goal.monthlyAuto > 0 && !progress.reached) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.Repeat, contentDescription = null, tint = colors.lavender, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        SmallNote(stringResource(R.string.goal_auto, money(goal.monthlyAuto)), color = colors.lavender)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!progress.reached) {
                SmallAction(stringResource(R.string.add_money), Lucide.Plus, colors.lavender, onAdd, Modifier.weight(1f))
            }
            if (progress.saved > 0) {
                SmallAction(stringResource(if (progress.reached) R.string.use_money else R.string.take_out), Lucide.Minus, colors.textMuted, onTakeOut, Modifier.weight(1f))
            }
        }
    }
}

/** A ring that fills as you save. Reached = full sage ring with a trophy. */
@Composable
private fun GoalRing(fraction: Float, reached: Boolean) {
    val colors = AppTheme.colors
    val shown by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(if (reduceMotion) 0 else 1100, easing = FastOutSlowInEasing),
        label = "ring"
    )
    val track = colors.track
    val fill = if (reached) Brush.sweepGradient(listOf(colors.sage, colors.sage)) else Brush.sweepGradient(listOf(colors.sage, colors.lavender, colors.sage))
    Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 7.dp.toPx()
            drawArc(track, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = Stroke(stroke))
            drawArc(fill, startAngle = -90f, sweepAngle = 360f * shown, useCenter = false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        if (reached) Icon(Lucide.Trophy, contentDescription = null, tint = colors.sage, modifier = Modifier.size(22.dp))
        else Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.text)
    }
}

@Composable
private fun SmallAction(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (tint == colors.textMuted) colors.text else tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.text)
    }
}

@Composable
private fun MoveMoneyDialog(progress: GoalProgress, withdraw: Boolean, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    val colors = AppTheme.colors
    var text by rememberSaveable { mutableStateOf("") }
    val amount = text.toAmountOrNull()
    val tooMuch = withdraw && amount != null && amount > progress.saved + 0.001
    val ok = amount != null && !tooMuch
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(if (withdraw) R.string.take_out_of else R.string.add_to, progress.goal.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallNote(
                    if (withdraw) stringResource(R.string.take_out_help, money(progress.saved))
                    else stringResource(R.string.add_to_help)
                )
                MoneyField(text, { text = it }, stringResource(R.string.amount), supporting = if (tooMuch) stringResource(R.string.msg_goal_not_enough, money(progress.saved)) else null)
                // Shortcuts: one tap fills the field.
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (withdraw) {
                        SelectChip(stringResource(R.string.all_x, formatAmount(progress.saved)), selected = false, onClick = { text = plain(progress.saved) })
                    } else {
                        progress.perWeekNeeded?.let { w -> SelectChip(stringResource(R.string.this_weeks_share, formatAmount(w)), selected = false, onClick = { text = plain(Math.ceil(w)) }) }
                        if (progress.remaining > 0) SelectChip(stringResource(R.string.all_remaining, formatAmount(progress.remaining)), selected = false, onClick = { text = plain(progress.remaining) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(amount!!) }, enabled = ok) {
                Text(stringResource(if (withdraw) R.string.take_out else R.string.add_money), color = if (ok) colors.lavender else colors.textMuted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoalDialog(
    goal: Goal?,
    onDismiss: () -> Unit,
    onSave: (name: String, target: Double, deadline: Long?, monthlyAuto: Double) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = AppTheme.colors
    var name by rememberSaveable { mutableStateOf(goal?.name ?: "") }
    var target by rememberSaveable { mutableStateOf(goal?.target?.let { plain(it) } ?: "") }
    var deadline by rememberSaveable { mutableStateOf(goal?.deadline) }
    var auto by rememberSaveable { mutableStateOf(goal?.monthlyAuto?.takeIf { it > 0 }?.let { plain(it) } ?: "") }
    var pickingDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val targetValue = target.toAmountOrNull()
    val valid = name.isNotBlank() && targetValue != null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(if (goal == null) R.string.new_goal else R.string.edit_goal), style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name, onValueChange = { if (it.length <= 40) name = it },
                    label = { Text(stringResource(R.string.goal_name_hint)) }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), colors = appFieldColors(), modifier = Modifier.fillMaxWidth()
                )
                MoneyField(target, { target = it }, stringResource(R.string.goal_target))
                SectionLabel(stringResource(R.string.goal_by))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SelectChip(
                        label = deadline?.let { Txt.Date(it, "yMMMd").text() } ?: stringResource(R.string.pick_date),
                        selected = deadline != null,
                        onClick = { pickingDate = true },
                        icon = Lucide.Calendar,
                    )
                    if (deadline != null) TextButton(onClick = { deadline = null }) { Text(stringResource(R.string.no_deadline), color = colors.textMuted) }
                }
                MoneyField(auto, { auto = it }, stringResource(R.string.goal_auto_field), supporting = stringResource(R.string.goal_auto_help))
                if (onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.delete_goal), color = colors.rose) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), targetValue!!, deadline, auto.toAmountOrNull() ?: 0.0) }, enabled = valid) {
                Text(stringResource(if (goal == null) R.string.create else R.string.save), color = if (valid) colors.lavender else colors.textMuted)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
    )

    if (pickingDate) {
        val today = utcToday()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = deadline?.let { localDayAsUtc(it) },
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis > today // a goal's date is in the future
            }
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { deadline = utcDayToLocalEvening(it) }
                    pickingDate = false
                }) { Text(stringResource(R.string.ok), color = colors.lavender) }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
        ) { DatePicker(state = state) }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.delete_goal_title, name)) },
            text = { Text(stringResource(R.string.delete_goal_text)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.delete), color = colors.rose) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel), color = colors.textMuted) } }
        )
    }
}

private fun utcToday(): Long = localDayAsUtc(System.currentTimeMillis())

private fun localDayAsUtc(time: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = time }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/** The picked day, at 23:59 local time: "by March 3" means you still have all of March 3. */
private fun utcDayToLocalEvening(utcDay: Long): Long {
    val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcDay }
    return Calendar.getInstance().apply {
        clear()
        set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH), 23, 59)
    }.timeInMillis
}
