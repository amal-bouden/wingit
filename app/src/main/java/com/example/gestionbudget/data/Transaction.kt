package com.example.gestionbudget.data

/**
 * One money movement. amount is always positive; isIncome tells the direction.
 * timestamp = milliseconds since 1 Jan 1970 (the standard way computers store a moment in time).
 *
 * Two special kinds of entries:
 *  - billId set: this expense is the payment of a bill (so the bill shows "Paid" this month).
 *  - goalId set: money moved INTO a savings goal (expense side) or taken back OUT of it (income side).
 *    These are transfers, not spending: they are left out of stats, the vibe check and the ant.
 */
data class Transaction(
    val id: String,
    val amount: Double,
    val isIncome: Boolean,
    val category: ExpenseCategory?, // expenses only
    val note: String,
    val timestamp: Long,
    val billId: String? = null,
    val goalId: String? = null,
    val source: IncomeSource? = null, // income only
) {
    val isTransfer: Boolean get() = goalId != null
    val isExpense: Boolean get() = !isIncome && goalId == null
    val isRealIncome: Boolean get() = isIncome && goalId == null
}
