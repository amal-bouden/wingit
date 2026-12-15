package com.example.gestionbudget.data

import com.example.gestionbudget.data.local.TransactionDao
import com.example.gestionbudget.data.local.toEntity
import com.example.gestionbudget.data.local.toModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.Calendar
import java.util.UUID
import kotlin.random.Random

/**
 * The REPOSITORY is the single door to transaction data. Screens and ViewModels only talk to it,
 * never to the database or the server directly. That's why we could swap the JSON file for
 * a Room database without touching a single screen.
 *
 * Offline-first: every change is written to the local database first (instant, works without
 * internet), marked "dirty", and then [onChanged] asks the sync to upload it when it can.
 */
class TransactionRepository(
    private val dao: TransactionDao,
    private val onChanged: () -> Unit,
) {

    /** Live list, newest first. Room re-emits it every time the table changes. */
    val transactions: Flow<List<Transaction>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }

    suspend fun add(
        amount: Double,
        isIncome: Boolean,
        category: ExpenseCategory?,
        note: String,
        timestamp: Long,
        source: IncomeSource? = null,
    ) {
        val tx = Transaction(
            UUID.randomUUID().toString(), amount, isIncome,
            if (isIncome) null else category, note.trim(), timestamp,
            source = if (isIncome) source else null,
        )
        save(listOf(tx))
    }

    /** Saves a changed entry (same id, so it replaces the old version everywhere, cloud included). */
    suspend fun update(tx: Transaction) = save(listOf(tx.copy(note = tx.note.trim())))

    /**
     * Pays a bill: an expense linked to the bill. Its id is built from the bill and the month,
     * so paying twice (or on two phones) can never create two payments for the same month.
     */
    suspend fun payBill(bill: Bill, amount: Double = bill.amount, now: Long = System.currentTimeMillis()) {
        save(listOf(Transaction(billPaymentId(bill.id, now), amount, false, bill.category, bill.name, now, billId = bill.id)))
    }

    suspend fun unpayBill(billId: String, now: Long = System.currentTimeMillis()) = remove(billPaymentId(billId, now))

    /** Moves money into a goal (or back out of it when [withdraw] is true). */
    suspend fun transfer(goal: Goal, amount: Double, withdraw: Boolean, now: Long = System.currentTimeMillis()) {
        save(listOf(Transaction(UUID.randomUUID().toString(), amount, withdraw, null, goal.name, now, goalId = goal.id)))
    }

    /**
     * Automatic monthly savings. Safe to call often: the id makes it happen once per goal per month.
     * getById also sees DELETED rows, so if you remove this month's automatic deposit, it stays removed.
     */
    suspend fun runAutoSavings(goals: List<Goal>, current: List<Transaction>, now: Long = System.currentTimeMillis()) {
        val monthStart = monthRange(now).first
        // A goal created mid-month starts saving on the 1st of the NEXT month (no surprise transfer today).
        val due = goals.filter { it.monthlyAuto > 0 && it.createdAt < monthStart && dao.getById(autoDepositId(it.id, now)) == null }
            .filter { goalProgress(it, current, now).remaining > 0 }
            .map { Transaction(autoDepositId(it.id, now), minOf(it.monthlyAuto, goalProgress(it, current, now).remaining), false, null, it.name, now, goalId = it.id) }
        if (due.isNotEmpty()) save(due)
    }

    /** Puts back transactions that were deleted (used by "Undo"). */
    suspend fun restore(items: List<Transaction>) = save(items)

    suspend fun remove(id: String) {
        dao.markDeleted(listOf(id), System.currentTimeMillis())
        onChanged()
    }

    /** Deletes a goal's transfers (when the goal itself is deleted). */
    suspend fun removeGoalTransfers(goalId: String) {
        dao.markGoalTransfersDeleted(goalId, System.currentTimeMillis())
        onChanged()
    }

    suspend fun clear() {
        dao.markAllDeleted(System.currentTimeMillis())
        onChanged()
    }

    private suspend fun save(items: List<Transaction>) {
        val now = System.currentTimeMillis()
        dao.upsert(items.map { it.toEntity(updatedAt = now) })
        onChanged()
    }

    /**
     * One-time move from the old transactions.json file into the database.
     * Runs at startup; does nothing once the file is gone.
     */
    suspend fun importLegacyFile(file: File) = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext
        val array = runCatching { JSONArray(file.readText()) }.getOrNull()
        val items = if (array == null) emptyList() else (0 until array.length()).mapNotNull { i ->
            val o = array.getJSONObject(i)
            runCatching {
                Transaction(
                    id = o.getString("id"),
                    amount = o.getDouble("amount"),
                    isIncome = o.getBoolean("income"),
                    category = ExpenseCategory.entries.firstOrNull { it.name == o.optString("category") },
                    note = o.optString("note"),
                    timestamp = o.getLong("time"),
                )
            }.getOrNull()
        }
        if (items.isNotEmpty()) save(items)
        file.delete()
    }

    /**
     * Fills ~70 days of realistic fake activity based on the user's own categories,
     * so the stats and the vibe check have something to show while you develop.
     */
    suspend fun seedDemo(categories: Set<ExpenseCategory>) {
        val cats = categories.ifEmpty { setOf(ExpenseCategory.GROCERIES, ExpenseCategory.COFFEE, ExpenseCategory.DINING) }.toList()
        val random = Random(42)
        val result = mutableListOf<Transaction>()
        val cal = Calendar.getInstance()
        repeat(70) { daysAgo ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            if (cal.get(Calendar.DAY_OF_MONTH) == 1) {
                result += demo(2000.0, true, null, "", cal, 9, random) // blank note: the screen shows "Income" in the current language
            }
            // Weekends get a few more purchases, like real life.
            val weekend = cal.get(Calendar.DAY_OF_WEEK) in listOf(Calendar.SATURDAY, Calendar.SUNDAY)
            repeat(random.nextInt(if (weekend) 2 else 1, if (weekend) 6 else 4)) {
                val category = cats[random.nextInt(cats.size)]
                val (min, max) = typicalPrice(category)
                val amount = (min + random.nextDouble() * (max - min)).let { Math.round(it * 2) / 2.0 }
                result += demo(amount, false, category, "", cal, random.nextInt(8, 23), random)
            }
        }
        save(result)
    }

    private fun demo(amount: Double, income: Boolean, category: ExpenseCategory?, note: String, day: Calendar, hour: Int, random: Random): Transaction {
        val c = day.clone() as Calendar
        c.set(Calendar.HOUR_OF_DAY, hour)
        c.set(Calendar.MINUTE, random.nextInt(60))
        return Transaction(UUID.randomUUID().toString(), amount, income, category, note, c.timeInMillis)
    }

    private fun typicalPrice(category: ExpenseCategory): Pair<Double, Double> = when (category) {
        ExpenseCategory.COFFEE -> 2.0 to 7.0
        ExpenseCategory.GROCERIES -> 15.0 to 80.0
        ExpenseCategory.DINING -> 12.0 to 45.0
        ExpenseCategory.HOUSING -> 40.0 to 120.0
        ExpenseCategory.TRAVEL -> 50.0 to 200.0
        ExpenseCategory.TECH -> 30.0 to 150.0
        ExpenseCategory.TRANSPORT -> 1.0 to 12.0
        ExpenseCategory.FUEL -> 30.0 to 70.0
        else -> 8.0 to 60.0
    }

}

/** "bill-<id>-202612": one payment per bill per month. */
fun billPaymentId(billId: String, now: Long) = "bill-$billId-${monthKey(now)}"
