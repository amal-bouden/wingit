package com.example.gestionbudget.ui.add

import androidx.compose.ui.res.stringResource
import com.example.gestionbudget.R
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Delete
import com.composables.icons.lucide.Lucide
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.IncomeSource
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.ui.text
import com.example.gestionbudget.ui.components.GlassIconButton
import com.example.gestionbudget.ui.components.currencyLabel
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Trash2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.graphics.vector.ImageVector
import java.util.Calendar
import java.util.TimeZone
import com.example.gestionbudget.ui.components.PrimaryButton
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.SegmentedSelector
import com.example.gestionbudget.ui.components.SelectChip
import com.example.gestionbudget.ui.components.icon
import com.example.gestionbudget.ui.theme.AppTheme

/**
 * Add an expense or an income, or edit one ([initial] not null).
 * Instead of the phone keyboard we draw our own keypad: it's faster for numbers and lets us
 * animate every key press.
 *
 * Savings transfers (money put into a goal) can be edited too, but they stay transfers:
 * the Expense/Income switch and the categories are hidden for them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    userCategories: Set<ExpenseCategory>,
    onSave: (amount: Double, isIncome: Boolean, category: ExpenseCategory?, note: String, timestamp: Long, source: IncomeSource?) -> Unit,
    onBack: () -> Unit,
    initial: Transaction? = null,
    goalName: String? = null,
    onDelete: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    // An initial entry with an empty id is a template (e.g. "payday": income + salary), not a saved entry.
    val editing = initial != null && initial.id.isNotEmpty()
    val isTransfer = initial?.isTransfer == true
    var isIncome by rememberSaveable { mutableStateOf(initial?.isIncome ?: false) }
    var amountText by rememberSaveable { mutableStateOf(initial?.amount?.takeIf { it > 0 }?.let { plainAmount(it) } ?: "") }
    var category by rememberSaveable { mutableStateOf(initial?.category) }
    var source by rememberSaveable { mutableStateOf(initial?.source) }
    var note by rememberSaveable { mutableStateOf(initial?.note ?: "") }
    // null = "now": a new entry gets the time you press Save, not the time you opened the screen.
    var timestamp by rememberSaveable { mutableStateOf(initial?.timestamp?.takeIf { it > 0 }) }
    var picking by rememberSaveable { mutableStateOf(Picking.NONE) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val canSave = amount > 0 && (isIncome || isTransfer || category != null)
    // The user's own categories first, then everything else, so the usual ones are one tap away.
    val categories = remember(userCategories) {
        userCategories.sortedBy { it.ordinal } + ExpenseCategory.entries.filterNot { it in userCategories }
    }

    fun press(key: String) {
        amountText = when {
            key == "⌫" -> amountText.dropLast(1)
            key == "." && ("." in amountText) -> amountText            // only one decimal point
            key == "." && amountText.isEmpty() -> "0."
            "." in amountText && amountText.substringAfter(".").length >= 2 -> amountText // max 2 decimals
            amountText.replace(".", "").length >= 7 -> amountText      // max 9,999,999
            amountText == "0" && key != "." -> key
            else -> amountText + key
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        ScreenHeader(
            kicker = stringResource(if (editing) R.string.edit_entry else R.string.new_entry),
            title = when {
                isTransfer -> goalName ?: stringResource(R.string.savings)
                isIncome -> stringResource(R.string.money_in)
                else -> stringResource(R.string.money_out)
            },
            onBack = onBack,
            action = onDelete?.let {
                { GlassIconButton(Lucide.Trash2, stringResource(R.string.delete), { confirmDelete = true }, tint = colors.rose) }
            }
        )
        Spacer(Modifier.height(16.dp))
        if (!isTransfer) {
            SegmentedSelector(
                options = listOf(false, true),
                selected = isIncome,
                label = { stringResource(if (it) R.string.income else R.string.expense) },
                onSelect = { isIncome = it },
                height = 46.dp
            )
        }

        // ---- Amount: each new digit slides up into place ----
        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (isIncome) "+" else "−",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (isTransfer) colors.lavender else if (isIncome) colors.sage else colors.rose,
                    modifier = Modifier.alignByBaseline()
                )
                AnimatedContent(
                    targetState = amountText.ifEmpty { "0" },
                    transitionSpec = {
                        (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(180)))
                            .togetherWith(slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(120)))
                    },
                    modifier = Modifier.alignByBaseline(),
                    label = "amount"
                ) { text ->
                    Text(
                        text,
                        style = MaterialTheme.typography.displayLarge,
                        color = if (amountText.isEmpty()) colors.textMuted else colors.text
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(currencyLabel(), style = MaterialTheme.typography.titleMedium, color = colors.lavender, modifier = Modifier.alignByBaseline())
            }
        }

        // ---- Category (only for expenses) ----
        AnimatedVisibility(visible = !isIncome && !isTransfer) {
            Column {
                SectionLabel(stringResource(R.string.category))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { c ->
                        SelectChip(label = stringResource(c.label), selected = c == category, onClick = { category = c }, icon = c.icon)
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        // ---- Income source (only for income): helps you see where your money comes from ----
        AnimatedVisibility(visible = isIncome && !isTransfer) {
            Column {
                SectionLabel(stringResource(R.string.income_source))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IncomeSource.entries.forEach { s ->
                        SelectChip(label = stringResource(s.label), selected = s == source, onClick = { source = if (source == s) null else s })
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        // ---- When: today by default; tap to pick another day or time ----
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shown = timestamp ?: System.currentTimeMillis()
            WhenChip(
                icon = Lucide.Calendar,
                text = if (timestamp == null || isToday(shown)) stringResource(R.string.today) else Txt.Date(shown, "EEEMMMd").text(),
                onClick = { picking = Picking.DATE },
            )
            WhenChip(
                icon = Lucide.Clock,
                text = if (timestamp == null) stringResource(R.string.now) else Txt.Date(shown, "Hm").text(),
                onClick = { picking = Picking.TIME },
            )
        }
        Spacer(Modifier.height(12.dp))

        // ---- Note: BasicTextField = a text field with no built-in decoration, so we style it ourselves ----
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.glassFillTop)
                .border(1.dp, colors.glassStrokeBottom.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (note.isEmpty()) {
                Text(stringResource(R.string.add_note), style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
            }
            BasicTextField(
                value = note,
                onValueChange = { if (it.length <= 60) note = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                cursorBrush = SolidColor(colors.lavender),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(14.dp))
        Keypad(onKey = { press(it) })
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            text = stringResource(
                when {
                    editing -> R.string.save_changes
                    isIncome -> R.string.add_income
                    else -> R.string.add_expense
                }
            ),
            onClick = {
                onSave(
                    amount, isIncome, if (isIncome) null else category, note,
                    timestamp ?: System.currentTimeMillis(), if (isIncome) source else null,
                )
            },
            enabled = canSave,
            trailingIcon = Lucide.Check,
            modifier = Modifier.fillMaxWidth()
        )
    }

    // ---- Date picker (Material 3). It speaks in UTC midnights, so we convert to the local day. ----
    if (picking == Picking.DATE) {
        val current = timestamp ?: System.currentTimeMillis()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = localDayAsUtc(current),
            selectableDates = object : SelectableDates {
                // No entries in the future: you can't have spent money tomorrow yet.
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= localDayAsUtc(System.currentTimeMillis())
            }
        )
        DatePickerDialog(
            onDismissRequest = { picking = Picking.NONE },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { timestamp = withDay(current, it) }
                    picking = Picking.NONE
                }) { Text(stringResource(R.string.ok), color = colors.lavender) }
            },
            dismissButton = {
                TextButton(onClick = { picking = Picking.NONE }) { Text(stringResource(R.string.cancel), color = colors.textMuted) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (picking == Picking.TIME) {
        val current = Calendar.getInstance().apply { timeInMillis = timestamp ?: System.currentTimeMillis() }
        val state = rememberTimePickerState(
            initialHour = current.get(Calendar.HOUR_OF_DAY),
            initialMinute = current.get(Calendar.MINUTE),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { picking = Picking.NONE },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.pick_time)) },
            text = {
                // The clock face keeps its numbers in place in every language.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { TimePicker(state = state) }
            },
            confirmButton = {
                TextButton(onClick = {
                    current.set(Calendar.HOUR_OF_DAY, state.hour)
                    current.set(Calendar.MINUTE, state.minute)
                    // Picking a later time today would put the entry in the future: keep it at now.
                    timestamp = current.timeInMillis.coerceAtMost(System.currentTimeMillis())
                    picking = Picking.NONE
                }) { Text(stringResource(R.string.ok), color = colors.lavender) }
            },
            dismissButton = {
                TextButton(onClick = { picking = Picking.NONE }) { Text(stringResource(R.string.cancel), color = colors.textMuted) }
            }
        )
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.delete_entry_title)) },
            text = { Text(stringResource(R.string.delete_entry_text)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.delete), color = colors.rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel), color = colors.textMuted) }
            }
        )
    }
}

private enum class Picking { NONE, DATE, TIME }

/** 45.0 -> "45", 45.5 -> "45.5", 45.25 -> "45.25": what you'd have typed on the keypad. */
private fun plainAmount(value: Double): String =
    java.math.BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private fun isToday(time: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = time }
    val b = Calendar.getInstance()
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

/** The local calendar day of [time], as the UTC midnight the date picker expects. */
private fun localDayAsUtc(time: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = time }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/** Keeps the hour and minute of [time] but moves it to the day picked ([utcDay]). */
private fun withDay(time: Long, utcDay: Long): Long {
    val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcDay }
    return Calendar.getInstance().apply {
        timeInMillis = time
        set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis.coerceAtMost(System.currentTimeMillis())
}

/** A small pill showing the date or the time, with an icon. */
@Composable
private fun WhenChip(icon: ImageVector, text: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassFillBottom)
            .border(1.dp, colors.glassStrokeBottom.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.lavender, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.text)
    }
}


@Composable
private fun Keypad(onKey: (String) -> Unit) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "⌫"),
    )
    // A keypad keeps 1-2-3 from left to right in every language (phones do the same in Arabic),
    // so we force left-to-right here even when the rest of the screen is right-to-left.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key -> Key(key, onClick = { onKey(key) }, modifier = Modifier.weight(1f)) }
            }
        }
    }
    }
}

@Composable
private fun Key(key: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.88f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "keyScale"
    )
    Box(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) colors.lavender.copy(alpha = 0.25f) else colors.glassFillBottom)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (key == "⌫") {
            Icon(Lucide.Delete, contentDescription = stringResource(R.string.delete), tint = colors.text, modifier = Modifier.size(22.dp))
        } else {
            Text(key, style = MaterialTheme.typography.headlineMedium, color = colors.text)
        }
    }
}
