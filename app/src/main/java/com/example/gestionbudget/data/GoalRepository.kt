package com.example.gestionbudget.data

import com.example.gestionbudget.data.local.GoalDao
import com.example.gestionbudget.data.local.toEntity
import com.example.gestionbudget.data.local.toModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Same pattern as the other repositories, for savings goals. */
class GoalRepository(
    private val dao: GoalDao,
    private val onChanged: () -> Unit,
) {
    val goals: Flow<List<Goal>> = dao.observeAll().map { rows -> rows.map { it.toModel() } }

    suspend fun add(name: String, target: Double, deadline: Long?, monthlyAuto: Double): Goal {
        val goal = Goal(UUID.randomUUID().toString(), name.trim(), target, deadline, monthlyAuto, System.currentTimeMillis())
        save(goal)
        return goal
    }

    suspend fun save(goal: Goal) {
        dao.upsert(listOf(goal.copy(name = goal.name.trim()).toEntity(updatedAt = System.currentTimeMillis())))
        onChanged()
    }

    suspend fun remove(id: String) {
        dao.markDeleted(id, System.currentTimeMillis())
        onChanged()
    }
}
