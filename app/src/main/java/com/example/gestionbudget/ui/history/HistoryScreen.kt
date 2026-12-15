package com.example.gestionbudget.ui.history

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.example.gestionbudget.R
import com.example.gestionbudget.data.Bill
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.Goal
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.Txt
import com.example.gestionbudget.data.formatAmount
import com.example.gestionbudget.ui.components.GlassIconButton
import com.example.gestionbudget.ui.components.ScreenHeader
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.SegmentedSelector
import com.example.gestionbudget.ui.components.SelectChip
import com.example.gestionbudget.ui.components.SwipeToDelete
import com.example.gestionbudget.ui.components.TransactionRow
import com.example.gestionbudget.ui.components.icon
import com.example.gestionbudget.ui.components.signedAmount
import com.example.gestionbudget.ui.text
import com.example.gestionbudget.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Which entries to show. */
enum class HistoryFilter(val label: Int) {
    ALL(R.string.filter_all), EXPENSES(R.string.filter_expenses), INCOME(R.string.filter_income), SAVINGS(R.string.filter_savings)
}

/**
 * Every entry, searchable. Tap one to edit it, swipe it away to delete it (with Undo),
 * and export what you see as a spreadsheet file.
 *
 * LazyColumn only builds the rows that are on screen, so a history of 5,000 entries scrolls as
 * smoothly as one of 10. (A Column with verticalScroll would build all 5,000 at once.)
 */
@Composable
fun HistoryScreen(
    transactions: List<Transaction>,
    goals: List<Goal>,
    bills: List<Bill>,
    onOpen: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit,
    onExport: (Uri, List<Transaction>) -> Unit,
    onBack: () -> Unit,
    initialFilter: HistoryFilter = HistoryFilter.ALL,
) {
    val colors = AppTheme.colors
    val resources = LocalResources.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(initialFilter) }
    var category by rememberSaveable { mutableStateOf<ExpenseCategory?>(null) }

    val goalNames = remember(goals) { goals.associate { it.id to it.name } }
    val billNames = remember(bills) { bills.associate { it.id to it.name } }

    // Search looks at what you see on the row: note, category, source, goal or bill name, and the amount.
    val shown = remember(transactions, query, filter, category, goalNames, billNames, resources) {
        val q = query.trim().lowercase()
        transactions.filter { tx ->
            val typeOk = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.EXPENSES -> tx.isExpense
                HistoryFilter.INCOME -> tx.isRealIncome
                HistoryFilter.SAVINGS -> tx.isTransfer
            }
            val categoryOk = category == null || tx.category == category
            val textOk = q.isEmpty() || listOfNotNull(
                tx.note,
                tx.category?.let { resources.getString(it.label) },
                tx.source?.let { resources.getString(it.label) },
                tx.goalId?.let { goalNames[it] },
                tx.billId?.let { billNames[it] },
                formatAmount(tx.amount), formatAmount(tx.amount).replace(",", ""),
            ).any { it.lowercase().contains(q) }
            typeOk && categoryOk && textOk
        }
    }
    // Categories that actually appear in the history, most used first.
    val usedCategories = remember(transactions) {
        transactions.filter { it.isExpense && it.category != null }.groupingBy { it.category!! }.eachCount()
            .entries.sortedByDescending { it.value }.map { it.key }
    }
    // Group by calendar day: "yyyyMMdd" is a key that sorts correctly.
    val days = remember(shown) {
        val key = SimpleDateFormat("yyyyMMdd", Locale.US)
        shown.sortedByDescending { it.timestamp }.groupBy { key.format(Date(it.timestamp)) }.toList()
    }

    // The system "Save as" screen: the user picks where the file goes (Downloads, Drive...).
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExport(uri, shown)
    }
    val fileName = remember { "wingit-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".csv" }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                kicker = pluralStringResource(R.plurals.n_entries, transactions.size, transactions.size),
                title = stringResource(R.string.history),
                onBack = onBack,
                action = {
                    if (shown.isNotEmpty()) {
                        GlassIconButton(Lucide.Download, stringResource(R.string.export_csv), { exportLauncher.launch(fileName) })
                    }
                }
            )
        }
        item { SearchField(query, onChange = { query = it }) }
        item {
            SegmentedSelector(
                options = HistoryFilter.entries.toList(),
                selected = filter,
                label = { stringResource(it.label) },
                onSelect = { filter = it; if (it == HistoryFilter.INCOME || it == HistoryFilter.SAVINGS) category = null },
                height = 44.dp,
            )
        }
        if (usedCategories.isNotEmpty() && (filter == HistoryFilter.ALL || filter == HistoryFilter.EXPENSES)) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { SelectChip(stringResource(R.string.any_category), selected = category == null, onClick = { category = null }) }
                    items(usedCategories) { c ->
                        SelectChip(stringResource(c.label), selected = c == category, onClick = { category = if (category == c) null else c }, icon = c.icon)
                    }
                }
            }
        }
        if (shown.isNotEmpty()) {
            item { Totals(shown) }
        }

        if (shown.isEmpty()) {
            item {
                Text(
                    stringResource(if (transactions.isEmpty()) R.string.history_empty else R.string.history_no_match),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                    modifier = Modifier.padding(top = 24.dp)
                )
            }
        }

        days.forEach { (dayKey, entries) ->
            item(key = "day-$dayKey") { DayHeader(entries.first().timestamp, entries) }
            items(entries, key = { it.id }) { tx ->
                SwipeToDelete(onDelete = { onDelete(tx) }, modifier = Modifier.animateItem()) {
                    TransactionRow(tx, goalName = tx.goalId?.let { goalNames[it] }, onClick = { onOpen(tx) }, showTime = true)
                }
            }
        }
        if (shown.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.swipe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.glassFillTop)
            .border(1.dp, colors.glassStrokeBottom.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Lucide.Search, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge, color = colors.textMuted)
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                cursorBrush = SolidColor(colors.lavender),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )
        }
        AnimatedVisibility(visible = query.isNotEmpty()) {
            Icon(
                Lucide.X,
                contentDescription = stringResource(R.string.clear_search),
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp).clip(RoundedCornerShape(9.dp)).clickable { onChange("") }
            )
        }
    }
}

/** "In +2,600.00 · Out −1,240.50" for what's on screen. */
@Composable
private fun Totals(shown: List<Transaction>) {
    val colors = AppTheme.colors
    val moneyIn = shown.filter { it.isRealIncome }.sumOf { it.amount }
    val moneyOut = shown.filter { it.isExpense }.sumOf { it.amount }
    val saved = shown.filter { it.isTransfer }.sumOf { if (it.isIncome) -it.amount else it.amount }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        if (moneyIn > 0) SectionLabel(stringResource(R.string.total_in, signedAmount(moneyIn, true)), color = colors.sage)
        if (moneyOut > 0) SectionLabel(stringResource(R.string.total_out, signedAmount(moneyOut, false)), color = colors.rose)
        if (saved != 0.0) SectionLabel(stringResource(R.string.total_saved, formatAmount(saved)), color = colors.lavender)
    }
}

/** "TODAY", "YESTERDAY" or "MONDAY, DECEMBER 14", with that day's net amount. */
@Composable
private fun DayHeader(time: Long, entries: List<Transaction>) {
    val colors = AppTheme.colors
    val label = when (daysAgo(time)) {
        0 -> stringResource(R.string.today)
        1 -> stringResource(R.string.yesterday)
        else -> Txt.Date(time, "EEEEMMMMd").text()
    }
    val net = entries.filterNot { it.isTransfer }.sumOf { if (it.isIncome) it.amount else -it.amount }
    Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionLabel(label, modifier = Modifier.weight(1f))
        if (net != 0.0) SectionLabel(signedAmount(kotlin.math.abs(net), net > 0), color = if (net > 0) colors.sage else colors.textMuted)
    }
    Spacer(Modifier.height(2.dp))
}

private fun daysAgo(time: Long): Int {
    fun dayStart(t: Long) = Calendar.getInstance().apply {
        timeInMillis = t; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return Math.round((dayStart(System.currentTimeMillis()) - dayStart(time)) / 86_400_000.0).toInt()
}
