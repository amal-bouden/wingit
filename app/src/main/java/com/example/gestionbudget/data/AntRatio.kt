package com.example.gestionbudget.data

import com.example.gestionbudget.R
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The weekly mascot. Five ants, from rich to broke, and the one you get depends on your
 * "burn ratio": how fast you are spending this week compared to what you can afford.
 *
 *   ratio 0.5 = you spent half of what you could have by now  -> great
 *   ratio 1.0 = exactly on budget
 *   ratio 1.5 = spending 50% faster than you can afford        -> trouble
 *
 * Like Stats.kt and VibeCheck.kt this file is pure Kotlin (no Android, no UI), so it is easy to test.
 */
enum class AntState(val title: Int, val range: Int) {
    BALLER(R.string.ant_baller, R.string.ant_baller_range),
    CHILL(R.string.ant_chill, R.string.ant_chill_range),
    BOUGIE(R.string.ant_bougie, R.string.ant_bougie_range),
    BINDLE(R.string.ant_bindle, R.string.ant_bindle_range),
    BAG(R.string.ant_bag, R.string.ant_bag_range),
}

data class AntRatio(
    val state: AntState,
    val ratio: Double,          // burn ratio, see above
    val spent: Double,          // spent this week so far
    val allowance: Double,      // what you can afford for the whole week
    val treatShare: Float,      // share of this week's spending that went to "fun" categories
    val basedOn: Txt,           // where the allowance came from, shown to the user
    val headline: Txt,          // Txt = translated by the screen (see Txt.kt)
    val roast: Txt,
)

/** Categories that are wants, not needs. Used to spot the "bougie" ant. */
val TREAT_CATEGORIES = setOf(
    ExpenseCategory.DINING, ExpenseCategory.COFFEE, ExpenseCategory.SHOPPING, ExpenseCategory.BEAUTY,
    ExpenseCategory.ENTERTAINMENT, ExpenseCategory.TRAVEL, ExpenseCategory.TECH, ExpenseCategory.GIFTS,
    ExpenseCategory.HOBBIES,
)

private const val DAY_MS = 24L * 60 * 60 * 1000
private const val DAYS_PER_MONTH = 30.4

/**
 * Returns null when there's nothing to compare against yet (no income, no history).
 */
fun computeAntRatio(
    all: List<Transaction>,
    settings: UserSettings,
    goals: List<Goal> = emptyList(),
    now: Long = System.currentTimeMillis(),
): AntRatio? {
    val currency = settings.currency
    // "This week" = the last 7 days (a rolling window), so Monday morning isn't judged on one coffee.
    val weekStart = now - 7 * DAY_MS
    val expenses = all.filter { it.isExpense } // savings transfers are not spending
    // Bills are already taken out of the allowance below, so their payments don't count twice.
    // (Paid bills carry billId; older entries are recognized by their name.)
    val billNames = settings.bills.map { it.name.trim().lowercase() }.toSet()
    val thisWeek = expenses.filter { it.timestamp in weekStart..now && it.billId == null && it.note.trim().lowercase() !in billNames }
    val spent = thisWeek.sumOf { it.amount }

    // 1. How much can you spend per week? Best source first.
    // Same order as the Plan tab: your budget, then your income, then your profile.
    val income30 = all.filter { it.isRealIncome && it.timestamp in (now - 30 * DAY_MS)..now }.sumOf { it.amount }
    val (monthlyMoney, basedOn) = when {
        (settings.monthlyBudget ?: 0.0) > 0 -> settings.monthlyBudget!! to txt(R.string.ant_based_budget)
        income30 > 0 -> income30 to txt(R.string.ant_based_income)
        settings.income.midpoint() != null -> currency.fromTnd(settings.income.midpoint()!!) to txt(R.string.ant_based_profile)
        else -> {
            // No income info at all: compare you to your own usual weeks instead.
            val usualWeek = expenses.filter { it.timestamp in (weekStart - 28 * DAY_MS) until weekStart }.sumOf { it.amount } / 4
            if (usualWeek <= 0) return null
            usualWeek * DAYS_PER_MONTH / 7 to txt(R.string.ant_based_usual)
        }
    }

    // Bills are money that's already gone, so they come out of the allowance first.
    // Automatic savings too: that money is promised to your goals.
    val weeklyBills = (settings.bills.sumOf { it.amount } + goals.sumOf { it.monthlyAuto }) * 7 / DAYS_PER_MONTH
    val weekly = monthlyMoney * 7 / DAYS_PER_MONTH
    val allowance = max(weekly - weeklyBills, weekly * 0.1)

    // 2. The burn ratio: last 7 days of spending vs one week of allowance.
    val ratio = spent / allowance

    val treats = thisWeek.filter { it.category in TREAT_CATEGORIES }.sumOf { it.amount }
    val treatShare = if (spent > 0) (treats / spent).toFloat() else 0f

    // 3. Pick the ant. Bougie wins over the "tight" ants when treats are the reason.
    val state = when {
        ratio < 0.5 -> AntState.BALLER
        ratio < 0.85 -> AntState.CHILL
        treatShare >= 0.45f && ratio < 2.0 -> AntState.BOUGIE
        ratio < 1.2 -> AntState.BINDLE
        else -> AntState.BAG
    }

    val pct = (ratio * 100).roundToInt()
    val topTreat = thisWeek.filter { it.category in TREAT_CATEGORIES }
        .groupBy { it.category!! }.maxByOrNull { (_, txs) -> txs.sumOf { it.amount } }?.key
    val leftover = allowance - spent
    val pace = txt(R.string.ant_head_pace, pct)

    val (headline, roast) = when (state) {
        AntState.BALLER -> (if (spent == 0.0) txt(R.string.ant_head_nothing) else pace) to
            txt(R.string.ant_roast_baller)
        AntState.CHILL -> pace to txt(R.string.ant_roast_chill, currency.moneyRound(leftover))
        AntState.BOUGIE -> txt(R.string.ant_head_treats, (treatShare * 100).roundToInt()) to
            txt(R.string.ant_roast_bougie, txt(topTreat?.label ?: R.string.ant_treats))
        AntState.BINDLE -> pace to
            if (leftover > 0) txt(R.string.ant_roast_bindle_left, currency.moneyRound(leftover))
            else txt(R.string.ant_roast_bindle_over, currency.moneyRound(-leftover))
        AntState.BAG -> pace to
            if (leftover < 0) txt(R.string.ant_roast_bag_over, currency.moneyRound(-leftover))
            else txt(R.string.ant_roast_bag_left, currency.moneyRound(leftover))
    }

    return AntRatio(state, ratio, spent, allowance, treatShare, basedOn, headline, roast)
}

/** Rough monthly amount for each income range (TND). */
fun IncomeRange?.midpoint(): Double? = when (this) {
    IncomeRange.UNDER_500 -> 350.0
    IncomeRange.FROM_500_TO_1500 -> 1000.0
    IncomeRange.FROM_1500_TO_3000 -> 2200.0
    IncomeRange.OVER_3000 -> 4000.0
    IncomeRange.NONE, null -> null
}

