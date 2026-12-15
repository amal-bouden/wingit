package com.example.gestionbudget.ui.home

import com.example.gestionbudget.ui.components.autoMirror
import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.ui.res.pluralStringResource
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.ui.text
import com.example.gestionbudget.ui.findActivity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.Wallet
import com.composables.icons.lucide.WandSparkles
import com.example.gestionbudget.data.Bill
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.Period
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.UserSettings
import com.example.gestionbudget.data.AntState
import com.example.gestionbudget.ui.components.Avatar
import com.example.gestionbudget.ui.ratio.AntTeaserCard
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.IconTile
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.formatMoney
import com.example.gestionbudget.ui.components.StaggeredItem
import com.example.gestionbudget.ui.components.TransactionRow
import com.example.gestionbudget.ui.components.currencyLabel
import com.example.gestionbudget.ui.components.money
import com.example.gestionbudget.ui.components.reduceMotion
import com.example.gestionbudget.ui.components.ProgressLine
import com.example.gestionbudget.ui.components.SmallNote
import com.example.gestionbudget.ui.plan.PlanSection
import com.example.gestionbudget.data.MonthSummary
import com.example.gestionbudget.data.GoalProgress
import com.example.gestionbudget.data.BillStatus
import com.example.gestionbudget.data.IncomeSource
import com.composables.icons.lucide.PiggyBank
import com.composables.icons.lucide.Banknote
import com.example.gestionbudget.ui.components.icon
import com.example.gestionbudget.ui.theme.AppTheme
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    settings: UserSettings,
    transactions: List<Transaction>,
    summary: MonthSummary,
    goals: List<GoalProgress>,
    paydayDue: Boolean,
    vibeIsNew: Boolean,
    antState: AntState?,
    onOpenAntRatio: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlan: (PlanSection) -> Unit,
    onOpenVibeCheck: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenEntry: (Transaction) -> Unit,
    onLogPayday: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    // Becomes true right after the screen first appears; that switch triggers the entrance animations.
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val goalNames = remember(goals) { goals.associate { it.goal.id to it.goal.name } }

    // Classic Android pattern: pressing back on the home screen shows a TOAST first,
    // and only a second press within 2 seconds closes the app.
    // Toast = a small system bubble, outside the app's design, no buttons. Good for tiny hints.
    // Snackbar = inside our UI, styled, can have an action like "Undo". Used everywhere else.
    val context = LocalContext.current
    var lastBackPress by remember { mutableLongStateOf(0L) }
    BackHandler {
        val now = System.currentTimeMillis()
        if (now - lastBackPress < 2000) {
            context.findActivity()?.finish() // the context may be wrapped (language), so we look for the Activity behind it
        } else {
            lastBackPress = now
            Toast.makeText(context, context.getString(R.string.press_back_again), Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp), // room for the bottom bar
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Header(name = settings.name, photoVersion = settings.photoVersion, onAvatarClick = onOpenSettings)
        if (paydayDue && settings.expectedIncome != null) {
            PaydayCard(amount = settings.expectedIncome, onLog = { onLogPayday(settings.expectedIncome) }, onOther = { onOpenEntry(PAYDAY_TEMPLATE) })
        }
        LeftToSpendHero(summary = summary, appeared = appeared, onClick = { onOpenPlan(PlanSection.BUDGET) })
        if (vibeIsNew) VibeReadyCard(onClick = onOpenVibeCheck)
        NextBillCard(bills = summary.bills, onClick = { onOpenPlan(PlanSection.BILLS) })
        GoalsTeaser(goals = goals, onClick = { onOpenPlan(PlanSection.GOALS) })
        AntTeaserCard(onClick = onOpenAntRatio)

        if (settings.categories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionLabel(stringResource(R.string.you_track))
                TrackedCategories(settings.categories)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(stringResource(R.string.recent_activity), modifier = Modifier.weight(1f))
                // A real button now: 48dp tall touch area, and it opens the full history.
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenHistory)
                        .padding(horizontal = 10.dp, vertical = 14.dp)
                ) {
                    SectionLabel(stringResource(R.string.see_all), color = AppTheme.colors.lavender)
                }
            }
            if (transactions.isEmpty()) {
                Text(
                    stringResource(R.string.home_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted
                )
            }
            transactions.take(6).forEachIndexed { index, tx ->
                key(tx.id) {
                    StaggeredItem(index = index) { TransactionRow(tx, goalName = tx.goalId?.let { goalNames[it] }, onClick = { onOpenEntry(tx) }) }
                }
            }
        }
    }
}

/** Shown on Home when a fresh weekly verdict is waiting, like a notification inside the app. */
@Composable
private fun VibeReadyCard(onClick: () -> Unit) {
    val colors = AppTheme.colors
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(colors.lavender, colors.rose))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Lucide.WandSparkles, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.vibe_teaser_title), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                Text(stringResource(R.string.vibe_teaser_sub), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
            Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp).autoMirror(Lucide.ChevronRight))
        }
    }
}

@Composable
private fun Header(name: String, photoVersion: Long, onAvatarClick: () -> Unit) {
    val colors = AppTheme.colors
    // "Monday, December 14" / "lundi 14 décembre" / "الاثنين 14 ديسمبر": the language decides the order.
    val today = remember { Txt.Date(System.currentTimeMillis(), "EEEEMMMMd") }.text()
    val greeting = stringResource(
        when (remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }) {
            in 5..11 -> R.string.good_morning
            in 12..17 -> R.string.good_afternoon
            else -> R.string.good_evening
        }
    )
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            SectionLabel(today)
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (name.isBlank()) greeting else stringResource(R.string.greeting_name, greeting, name),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.text
            )
        }
        Avatar(
            name = name,
            photoVersion = photoVersion,
            size = 48.dp,
            modifier = Modifier.clip(CircleShape).clickable(onClick = onAvatarClick)
        )
    }
}

/**
 * The number that matters: how much you can still spend this month, after bills and savings.
 * Tap it to open the budget and see the math line by line.
 */
@Composable
private fun LeftToSpendHero(summary: MonthSummary, appeared: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val calm = reduceMotion
    val left = summary.left
    // Counts up from 0 to the real amount (or jumps straight there in reduce motion).
    val shown by animateFloatAsState(
        targetValue = if (appeared || calm) (left ?: (summary.income - summary.spent)).toFloat() else 0f,
        animationSpec = tween(durationMillis = if (calm) 0 else 1400, easing = FastOutSlowInEasing),
        label = "left"
    )
    val negative = shown < 0

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp), onClick = onClick) {
        SectionLabel(
            stringResource(
                when {
                    left == null -> R.string.balance_this_month
                    left < 0 -> R.string.over_budget
                    else -> R.string.left_to_spend
                }
            )
        )
        Spacer(Modifier.height(8.dp))
        Row {
            Text(
                text = (if (negative && left == null) "−" else "") + formatMoney(kotlin.math.abs(shown.toDouble())),
                style = MaterialTheme.typography.displayLarge,
                color = if (negative) colors.rose else colors.text,
                modifier = Modifier.alignByBaseline()
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = currencyLabel(),
                style = MaterialTheme.typography.titleMedium,
                color = colors.lavender,
                modifier = Modifier.alignByBaseline()
            )
        }
        Spacer(Modifier.height(4.dp))
        when {
            left == null -> SmallNote(stringResource(R.string.hero_no_budget), color = colors.lavender)
            left > 0 && summary.perDay != null ->
                SmallNote(pluralStringResource(R.plurals.per_day_for, summary.daysLeft, money(summary.perDay), summary.daysLeft))
            left <= 0 -> SmallNote(stringResource(R.string.pace_over), color = colors.rose)
        }

        Spacer(Modifier.height(20.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatPill(stringResource(R.string.income), summary.income, colors.sage, Lucide.ArrowDownLeft, Modifier.weight(1f))
            StatPill(stringResource(R.string.spent), summary.spent, colors.rose, Lucide.ArrowUpRight, Modifier.weight(1f))
            StatPill(stringResource(R.string.saved), summary.saved.coerceAtLeast(0.0), colors.lavender, Lucide.PiggyBank, Modifier.weight(1f))
        }

        if (summary.budget != null) {
            Spacer(Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SectionLabel(stringResource(R.string.budget_used))
                SectionLabel("${(summary.usedFraction * 100).roundToInt()}%", color = colors.text)
            }
            Spacer(Modifier.height(6.dp))
            // The small tick shows how far into the month we are: being left of it = fine.
            ProgressLine(
                fraction = if (appeared || calm) summary.usedFraction else 0f,
                brush = Brush.horizontalGradient(listOf(colors.sage, colors.lavender)),
                marker = summary.timeFraction,
            )
        }
    }
}


/** One of the three small numbers under the hero. Stacked (label over amount) so three fit side by side. */
@Composable
private fun StatPill(label: String, amount: Double, accent: Color, icon: ImageVector, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(20.dp).clip(CircleShape).background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = colors.background, modifier = Modifier.size(12.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        // Big amounts get a smaller font so "12,450.00" still fits on one line.
        val text = formatMoney(amount)
        Text(
            text,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = if (text.length > 8) 13.sp else 16.sp),
            color = colors.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Shows the next unpaid bill, a calm "all paid" when everything is done, or an invitation to add bills. */
@Composable
private fun NextBillCard(bills: List<BillStatus>, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val next = bills.filter { !it.paid }.minByOrNull { it.daysUntilDue }
    val allPaid = bills.isNotEmpty() && next == null

    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                when { bills.isEmpty() -> Lucide.Plus; else -> Lucide.Receipt },
                if (allPaid) colors.sage else colors.lavender
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                when {
                    bills.isEmpty() -> {
                        Text(stringResource(R.string.add_your_bills), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                        Text(stringResource(R.string.add_your_bills_sub), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                    next == null -> {
                        Text(stringResource(R.string.all_bills_paid), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                        Text(stringResource(R.string.all_bills_paid_sub), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                    }
                    else -> {
                        val days = next.daysUntilDue
                        Text(stringResource(R.string.next_bill, next.bill.name), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                        Text(
                            when {
                                days < 0 -> pluralStringResource(R.plurals.overdue_days, -days, -days)
                                days == 0 -> stringResource(R.string.due_today)
                                days == 1 -> stringResource(R.string.due_tomorrow)
                                else -> pluralStringResource(R.plurals.due_in_days, days, days)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (days <= 2) colors.rose else colors.textMuted
                        )
                    }
                }
            }
            if (next != null) {
                Text(formatMoney(next.bill.amount), style = MaterialTheme.typography.titleMedium, color = colors.text)
                Spacer(Modifier.width(8.dp))
            }
            Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp).autoMirror(Lucide.ChevronRight))
        }
    }
}

/** The goal closest to the finish line, as a slim progress card. Or an invitation to start saving. */
@Composable
private fun GoalsTeaser(goals: List<GoalProgress>, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val focus = goals.filter { !it.reached }.maxByOrNull { it.fraction } ?: goals.firstOrNull()
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Lucide.PiggyBank, colors.lavender)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (focus == null) {
                    Text(stringResource(R.string.start_saving), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                    Text(stringResource(R.string.start_saving_sub), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                } else {
                    Text(focus.goal.name, style = MaterialTheme.typography.bodyLarge, color = colors.text, maxLines = 1)
                    Text(
                        if (focus.reached) stringResource(R.string.goal_reached_line)
                        else stringResource(R.string.x_of_y, formatMoney(focus.saved), money(focus.goal.target)),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (focus.reached) colors.sage else colors.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    ProgressLine(fraction = focus.fraction, color = colors.sage, height = 5.dp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(Lucide.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp).autoMirror(Lucide.ChevronRight))
        }
    }
}

/**
 * Payday! Shown from your payday until a salary is logged this month.
 * One tap logs the usual amount; "Different amount" opens the editor with Income + Salary preselected.
 */
@Composable
private fun PaydayCard(amount: Double, onLog: () -> Unit, onOther: () -> Unit) {
    val colors = AppTheme.colors
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Lucide.Banknote, colors.sage)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.payday_title), style = MaterialTheme.typography.bodyLarge, color = colors.text)
                Text(stringResource(R.string.payday_sub, money(amount)), style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.sage)
                    .clickable(onClick = onLog),
                contentAlignment = Alignment.Center
            ) { Text(stringResource(R.string.payday_log, formatMoney(amount)), style = MaterialTheme.typography.bodyLarge, color = colors.onAccent) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.track)
                    .clickable(onClick = onOther),
                contentAlignment = Alignment.Center
            ) { Text(stringResource(R.string.payday_other), style = MaterialTheme.typography.bodyLarge, color = colors.text) }
        }
    }
}

/** Opening the editor with this "entry" means: new income, source Salary. The id "" marks it as not saved yet. */
val PAYDAY_TEMPLATE = Transaction(id = "", amount = 0.0, isIncome = true, category = null, note = "", timestamp = 0L, source = IncomeSource.SALARY)


/** A sideways-scrolling row of the categories the user chose. */
@Composable
private fun TrackedCategories(categories: Set<ExpenseCategory>) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        categories.sortedBy { it.ordinal }.forEach { category ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.glassFillTop)
                    .border(1.dp, colors.glassStrokeBottom.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(category.icon, contentDescription = null, tint = colors.lavender, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(category.label), style = MaterialTheme.typography.bodySmall, color = colors.text)
            }
        }
    }
}
