package com.example.gestionbudget.data

import com.example.gestionbudget.R
import java.util.Calendar

/*
 * ONE place that answers "how am I doing this month?".
 * Home, the Plan tab and the ant all read from here, so they can never disagree.
 *
 *   left to spend = budget - spent - bills still to pay - money moved to savings
 */

/** Start (inclusive) and end (exclusive) of the calendar month that contains [now]. */
fun monthRange(now: Long): Pair<Long, Long> = periodRange(Period.MONTH, 0, now)

/** "202612": a short, sortable name for a month. */
fun monthKey(now: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    return "%04d%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

/** Where the budget number comes from, shown to the user so the math is never a mystery. */
enum class BudgetSource(val label: Int) {
    SET(R.string.budget_source_set),          // you typed it
    INCOME(R.string.budget_source_income),    // this month's income
    PROFILE(R.string.budget_source_profile),  // the income range from your profile
    NONE(R.string.budget_source_none),
}

data class CategoryUse(val category: ExpenseCategory, val spent: Double, val limit: Double?) {
    val fraction: Float get() = if (limit != null && limit > 0) (spent / limit).toFloat() else 0f
    val over: Boolean get() = limit != null && spent > limit
}

data class BillStatus(val bill: Bill, val paid: Boolean, val paidAmount: Double, val daysUntilDue: Int)

data class MonthSummary(
    val budget: Double?,
    val source: BudgetSource,
    val income: Double,
    val spent: Double,
    val saved: Double,             // net money moved into goals this month
    val unpaidBills: Double,       // still to pay this month
    val left: Double?,             // null when there's no budget at all
    val perDay: Double?,           // left / days remaining (today included)
    val daysLeft: Int,
    val usedFraction: Float,       // (spent + saved + unpaid bills) / budget
    val timeFraction: Float,       // how far into the month we are, to compare with usedFraction
    val categories: List<CategoryUse>,
    val bills: List<BillStatus>,
)

fun billStatuses(bills: List<Bill>, all: List<Transaction>, now: Long = System.currentTimeMillis()): List<BillStatus> {
    val (start, end) = monthRange(now)
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val nextMonthDays = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.MONTH, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
    return bills.map { bill ->
        val payments = all.filter { it.billId == bill.id && it.timestamp in start until end }
        val paid = payments.isNotEmpty()
        // A bill due on the 31st is due on the last day in shorter months.
        val dueThisMonth = bill.dueDay.coerceAtMost(daysInMonth)
        val days = if (!paid || dueThisMonth >= today) dueThisMonth - today
        else daysInMonth - today + bill.dueDay.coerceAtMost(nextMonthDays) // paid: next one is next month
        BillStatus(bill, paid, payments.sumOf { it.amount }, days)
    }.sortedWith(compareBy({ it.paid }, { it.daysUntilDue }))
}

fun monthSummary(all: List<Transaction>, settings: UserSettings, now: Long = System.currentTimeMillis()): MonthSummary {
    val (start, end) = monthRange(now)
    val inMonth = all.filter { it.timestamp in start until end }
    val income = inMonth.filter { it.isRealIncome }.sumOf { it.amount }
    val expenses = inMonth.filter { it.isExpense }
    val spent = expenses.sumOf { it.amount }
    val saved = inMonth.filter { it.isTransfer }.sumOf { if (it.isIncome) -it.amount else it.amount }
    val bills = billStatuses(settings.bills, all, now)
    val unpaid = bills.filter { !it.paid }.sumOf { it.bill.amount }

    val midpoint = settings.income.midpoint()?.let { settings.currency.fromTnd(it) }
    val (budget, source) = when {
        settings.monthlyBudget != null && settings.monthlyBudget > 0 -> settings.monthlyBudget to BudgetSource.SET
        income > 0 -> income to BudgetSource.INCOME
        midpoint != null -> midpoint to BudgetSource.PROFILE
        else -> null to BudgetSource.NONE
    }

    val cal = Calendar.getInstance().apply { timeInMillis = now }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val daysLeft = daysInMonth - cal.get(Calendar.DAY_OF_MONTH) + 1
    val left = budget?.let { it - spent - unpaid - saved }

    val byCategory = expenses.filter { it.category != null }.groupBy { it.category!! }.mapValues { (_, t) -> t.sumOf { it.amount } }
    val categories = (byCategory.keys + settings.categoryLimits.keys).distinct()
        .map { CategoryUse(it, byCategory[it] ?: 0.0, settings.categoryLimits[it]) }
        .sortedWith(compareByDescending<CategoryUse> { it.limit != null }.thenByDescending { it.fraction }.thenByDescending { it.spent })

    return MonthSummary(
        budget = budget,
        source = source,
        income = income,
        spent = spent,
        saved = saved,
        unpaidBills = unpaid,
        left = left,
        perDay = left?.let { it / daysLeft },
        daysLeft = daysLeft,
        usedFraction = if (budget != null && budget > 0) ((spent + saved + unpaid) / budget).toFloat() else 0f,
        timeFraction = (daysInMonth - daysLeft + 1).toFloat() / daysInMonth,
        categories = categories,
        bills = bills,
    )
}

/** Payday prompt: it's payday (or later), you expect money, and no salary was logged this month yet. */
fun paydayDue(all: List<Transaction>, settings: UserSettings, now: Long = System.currentTimeMillis()): Boolean {
    val payday = settings.payday ?: return false
    if ((settings.expectedIncome ?: 0.0) <= 0) return false
    val cal = Calendar.getInstance().apply { timeInMillis = now }
    if (cal.get(Calendar.DAY_OF_MONTH) < payday.coerceAtMost(cal.getActualMaximum(Calendar.DAY_OF_MONTH))) return false
    val (start, end) = monthRange(now)
    return all.none { it.isRealIncome && it.timestamp in start until end && (it.source == IncomeSource.SALARY || it.source == null && it.amount >= settings.expectedIncome!! * 0.8) }
}

/** An amount with its currency, as translatable text ("45.00 TND", "45.00 د.ت"). */
fun Currency.money(amount: Double): Txt = txt(R.string.money_fmt, formatAmount(amount), label())

/** Same, rounded to a whole number ("57 TND"), for sentences. */
fun Currency.moneyRound(amount: Double): Txt =
    txt(R.string.money_fmt, String.format(java.util.Locale.US, "%,.0f", amount), label())

/** The currency name to show: Arabic speakers see "د.ت" for dinars, everyone else the code. */
fun Currency.label(): Txt = if (this == Currency.TND) txt(R.string.currency) else Txt.Plain(code)

/** 1250.0 -> "1,250.00". Always Western digits and a dot, like on receipts and bank apps here. */
fun formatAmount(value: Double): String = String.format(java.util.Locale.US, "%,.2f", value)
