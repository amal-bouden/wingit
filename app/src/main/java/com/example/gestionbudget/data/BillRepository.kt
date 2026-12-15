package com.example.gestionbudget.data

import com.example.gestionbudget.data.local.BillDao
import com.example.gestionbudget.data.local.toEntity
import com.example.gestionbudget.data.local.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Same pattern as [TransactionRepository], for monthly bills. */
class BillRepository(
    private val dao: BillDao,
    private val onChanged: () -> Unit,
) {
    val bills: Flow<List<Bill>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }

    suspend fun add(name: String, amount: Double, dueDay: Int, category: ExpenseCategory?) =
        save(Bill(UUID.randomUUID().toString(), name.trim(), amount, dueDay.coerceIn(1, 31), category))

    suspend fun save(bill: Bill) {
        dao.upsert(listOf(bill.toEntity(updatedAt = System.currentTimeMillis())))
        onChanged()
    }

    suspend fun remove(id: String) {
        dao.markDeleted(id, System.currentTimeMillis())
        onChanged()
    }

    /** Moves bills that older versions kept in DataStore into the database. */
    suspend fun importLegacy(bills: List<Bill>) {
        if (bills.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.upsert(bills.map { it.toEntity(updatedAt = now) })
        onChanged()
    }
}
