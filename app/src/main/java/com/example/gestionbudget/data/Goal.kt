package com.example.gestionbudget.data

import kotlin.math.ceil
import kotlin.math.max

/**
 * A savings goal: "New headset, 450 by March".
 * The money in it is not stored on the goal itself: it's the sum of the transfers that point to it
 * (Transaction.goalId). One source of truth, and the history of deposits comes for free.
 */
data class Goal(
    val id: String,
    val name: String,
    val target: Double,
    val deadline: Long?,       // optional "by" date
    val monthlyAuto: Double,   // 0 = off. Otherwise set aside automatically on the 1st of each month
    val createdAt: Long,
)

data class GoalProgress(
    val goal: Goal,
    val saved: Double,
    val savedThisMonth: Double,
    val remaining: Double,
    val fraction: Float,          // 0..1 for the ring
    val reached: Boolean,
    val daysLeft: Int?,           // null when there's no deadline
    val perWeekNeeded: Double?,   // how much to put aside each week to make it in time
    val late: Boolean,            // deadline passed and not reached
)

private const val DAY = 24L * 60 * 60 * 1000

/** Deposits count up, withdrawals ("take money back") count down. */
fun savedIn(goalId: String, all: List<Transaction>, from: Long = Long.MIN_VALUE, to: Long = Long.MAX_VALUE): Double =
    all.filter { it.goalId == goalId && it.timestamp in from..to }.sumOf { if (it.isIncome) -it.amount else it.amount }

fun goalProgress(goal: Goal, all: List<Transaction>, now: Long = System.currentTimeMillis()): GoalProgress {
    val saved = savedIn(goal.id, all).coerceAtLeast(0.0)
    val remaining = (goal.target - saved).coerceAtLeast(0.0)
    val reached = remaining <= 0.0
    val daysLeft = goal.deadline?.let { ceil((it - now).toDouble() / DAY).toInt() }
    val perWeek = if (daysLeft != null && !reached && daysLeft > 0) remaining / max(1.0, daysLeft / 7.0) else null
    return GoalProgress(
        goal = goal,
        saved = saved,
        savedThisMonth = savedIn(goal.id, all, from = monthRange(now).first, to = now),
        remaining = remaining,
        fraction = if (goal.target > 0) (saved / goal.target).toFloat().coerceIn(0f, 1f) else 0f,
        reached = reached,
        daysLeft = daysLeft,
        perWeekNeeded = perWeek,
        late = daysLeft != null && daysLeft <= 0 && !reached,
    )
}

/** The id of the automatic deposit for a goal in a given month. The same id on every phone,
 *  so two devices can't both create it: the second one just overwrites the same row. */
fun autoDepositId(goalId: String, now: Long) = "auto-$goalId-${monthKey(now)}"
