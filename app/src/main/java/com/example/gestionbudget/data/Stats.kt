package com.example.gestionbudget.data

import com.example.gestionbudget.R
import java.util.Calendar

enum class Period(val label: Int) { DAY(R.string.period_day), WEEK(R.string.period_week), MONTH(R.string.period_month) }

/** One bar of the chart. Labels are Txt so the screen can write them in the current language. */
data class Bucket(val label: Txt, val fullLabel: Txt, val spent: Double)

data class CategoryShare(val category: ExpenseCategory, val amount: Double, val share: Float)

/** Everything the Stats screen needs, computed in one go. */
data class PeriodStats(
    val title: Txt,                 // "This week", "Mon, Dec 14"...
    val spent: Double,
    val income: Double,
    val previousSpent: Double,      // same-length period just before, for comparison
    val buckets: List<Bucket>,
    val categories: List<CategoryShare>,
    val biggest: Transaction?,
    val transactionCount: Int,
) {
    /** +0.25 = spent 25% more than the previous period. null when there's nothing to compare. */
    val change: Double? get() = if (previousSpent > 0) (spent - previousSpent) / previousSpent else null
}

/**
 * Pure logic, no UI: given all transactions, a period type and an offset
 * (0 = current, -1 = previous, ...), compute the stats.
 * Keeping this separate from the screen makes it easy to test and to reuse.
 */
fun computeStats(all: List<Transaction>, period: Period, offset: Int, now: Long = System.currentTimeMillis()): PeriodStats {
    val (start, end) = periodRange(period, offset, now)
    val (prevStart, prevEnd) = periodRange(period, offset - 1, now)

    // Savings transfers are not spending or income: they move your own money around.
    val real = all.filterNot { it.isTransfer }
    val inRange = real.filter { it.timestamp in start until end }
    val expenses = inRange.filter { !it.isIncome }
    val spent = expenses.sumOf { it.amount }

    val byCategory = expenses
        .filter { it.category != null }
        .groupBy { it.category!! }
        .map { (category, txs) -> category to txs.sumOf { it.amount } }
        .sortedByDescending { it.second }
        .map { (category, amount) -> CategoryShare(category, amount, if (spent > 0) (amount / spent).toFloat() else 0f) }

    return PeriodStats(
        title = periodTitle(period, offset, start),
        spent = spent,
        income = inRange.filter { it.isIncome }.sumOf { it.amount },
        previousSpent = real.filter { !it.isIncome && it.timestamp in prevStart until prevEnd }.sumOf { it.amount },
        buckets = buckets(expenses, period, start),
        categories = byCategory,
        biggest = expenses.maxByOrNull { it.amount },
        transactionCount = inRange.size,
    )
}

/** Start (inclusive) and end (exclusive) of a period, in milliseconds. */
fun periodRange(period: Period, offset: Int, now: Long): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
        timeInMillis = now
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    when (period) {
        Period.DAY -> cal.add(Calendar.DAY_OF_YEAR, offset)
        Period.WEEK -> {
            // Go back to Monday of this week.
            val daysFromMonday = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
            cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)
            cal.add(Calendar.WEEK_OF_YEAR, offset)
        }
        Period.MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, offset)
        }
    }
    val start = cal.timeInMillis
    when (period) {
        Period.DAY -> cal.add(Calendar.DAY_OF_YEAR, 1)
        Period.WEEK -> cal.add(Calendar.DAY_OF_YEAR, 7)
        Period.MONTH -> cal.add(Calendar.MONTH, 1)
    }
    return start to cal.timeInMillis
}

private fun periodTitle(period: Period, offset: Int, start: Long): Txt = when (period) {
    Period.DAY -> when (offset) {
        0 -> txt(R.string.today); -1 -> txt(R.string.yesterday)
        else -> Txt.Date(start, "EEEMMMd")
    }
    Period.WEEK -> when (offset) {
        0 -> txt(R.string.this_week); -1 -> txt(R.string.last_week)
        else -> txt(R.string.week_of, Txt.Date(start, "MMMd"))
    }
    Period.MONTH -> if (offset == 0) txt(R.string.this_month) else Txt.Date(start, "MMMMyyyy")
}

/**
 * Splits the period into chart bars:
 * Day = 8 blocks of 3 hours, Week = 7 days, Month = one bar per day.
 */
private fun buckets(expenses: List<Transaction>, period: Period, start: Long): List<Bucket> {
    val cal = Calendar.getInstance()
    return when (period) {
        Period.DAY -> {
            val sums = DoubleArray(8)
            expenses.forEach { cal.timeInMillis = it.timestamp; sums[cal.get(Calendar.HOUR_OF_DAY) / 3] += it.amount }
            sums.mapIndexed { i, v ->
                Bucket(Txt.Plain(if (i % 2 == 0) "${i * 3}h" else ""), Txt.Plain("${i * 3}:00 – ${i * 3 + 3}:00"), v)
            }
        }
        Period.WEEK -> {
            val sums = DoubleArray(7)
            expenses.forEach { cal.timeInMillis = it.timestamp; sums[(cal.get(Calendar.DAY_OF_WEEK) + 5) % 7] += it.amount }
            // Day names come from the language itself: "EEEEE" = one letter (M, L, ن), "EEEE" = full name.
            sums.mapIndexed { i, v ->
                val day = start + i * 24L * 60 * 60 * 1000 + 12L * 60 * 60 * 1000 // noon, safe from clock changes
                Bucket(Txt.Date(day, "EEEEE"), Txt.Date(day, "EEEE"), v)
            }
        }
        Period.MONTH -> {
            cal.timeInMillis = start
            val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val sums = DoubleArray(days)
            expenses.forEach { cal.timeInMillis = it.timestamp; sums[cal.get(Calendar.DAY_OF_MONTH) - 1] += it.amount }
            sums.mapIndexed { i, v -> Bucket(Txt.Plain(if (i == 0 || (i + 1) % 5 == 0) "${i + 1}" else ""), txt(R.string.day_n, i + 1), v) }
        }
    }
}
