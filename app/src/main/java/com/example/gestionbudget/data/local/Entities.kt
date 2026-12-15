package com.example.gestionbudget.data.local

import com.example.gestionbudget.data.Goal
import com.example.gestionbudget.data.IncomeSource
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.example.gestionbudget.data.Bill
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.Transaction

/**
 * An ENTITY is a table in the database. Each property becomes a column,
 * each object becomes one row.
 *
 * Besides the real data, every row carries 3 "sync" columns:
 *  - updatedAt: when it last changed. When the phone and the server disagree, the newest wins.
 *  - deleted:   we never really delete a row right away. We mark it deleted ("soft delete"),
 *               so the server can learn about the deletion too.
 *  - dirty:     true = changed on this phone and not uploaded yet.
 */
@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val amount: Double,
    val isIncome: Boolean,
    val category: String?,   // enum name, e.g. "COFFEE". Stored as text so the table stays simple.
    val note: String,
    val timestamp: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
    // Added in database version 2 (see AppDatabase.MIGRATION_1_2). Nullable, so old rows simply have none.
    val billId: String? = null,
    val goalId: String? = null,
    val source: String? = null, // IncomeSource name, income only
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    val dueDay: Int,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
    val category: String? = null, // added in version 2
)

/** Savings goals (new table in version 2). */
@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val target: Double,
    val deadline: Long?,
    val monthlyAuto: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
)

// ---- Mappers: the database row <-> the model the screens use ----
// Screens never see entities. If the table changes, only these few lines change.

fun TransactionEntity.toModel() = Transaction(
    id = id,
    amount = amount,
    isIncome = isIncome,
    category = ExpenseCategory.entries.firstOrNull { it.name == category },
    note = note,
    timestamp = timestamp,
    billId = billId,
    goalId = goalId,
    source = IncomeSource.entries.firstOrNull { it.name == source },
)

fun Transaction.toEntity(updatedAt: Long, dirty: Boolean = true) = TransactionEntity(
    id = id,
    amount = amount,
    isIncome = isIncome,
    category = category?.name,
    note = note,
    timestamp = timestamp,
    updatedAt = updatedAt,
    dirty = dirty,
    billId = billId,
    goalId = goalId,
    source = source?.name,
)

fun BillEntity.toModel() = Bill(id, name, amount, dueDay, ExpenseCategory.entries.firstOrNull { it.name == category })

fun Bill.toEntity(updatedAt: Long, dirty: Boolean = true) =
    BillEntity(id, name, amount, dueDay, updatedAt, deleted = false, dirty = dirty, category = category?.name)

fun GoalEntity.toModel() = Goal(id, name, target, deadline, monthlyAuto, createdAt)

fun Goal.toEntity(updatedAt: Long, dirty: Boolean = true) =
    GoalEntity(id, name, target, deadline, monthlyAuto, createdAt, updatedAt, deleted = false, dirty = dirty)
