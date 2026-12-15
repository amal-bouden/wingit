@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.example.gestionbudget.data.remote

import com.example.gestionbudget.data.local.GoalEntity
import com.example.gestionbudget.data.local.BillEntity
import com.example.gestionbudget.data.local.TransactionEntity
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * What a row looks like ON THE SERVER. These classes are turned into JSON and back
 * automatically thanks to @Serializable (the kotlinx.serialization plugin writes that code).
 *
 * @SerialName maps our Kotlin names (camelCase) to the Postgres column names (snake_case).
 * Times are stored as milliseconds (bigint) so phone and server use the exact same numbers.
 *
 * @EncodeDefault: by default, kotlinx.serialization SKIPS a field whose value equals its default
 * (note = "", deleted = false...). When many rows are uploaded at once, the server fills a skipped
 * field with NULL, which the NOT NULL columns refuse. So we force every field to be sent.
 */
@Serializable
data class RemoteTransaction(
    val id: String,
    @SerialName("user_id") val userId: String,
    val amount: Double,
    @SerialName("is_income") val isIncome: Boolean,
    @EncodeDefault val category: String? = null,
    @EncodeDefault val note: String = "",
    @SerialName("occurred_at") val occurredAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @EncodeDefault val deleted: Boolean = false,
    @EncodeDefault @SerialName("bill_id") val billId: String? = null,
    @EncodeDefault @SerialName("goal_id") val goalId: String? = null,
    @EncodeDefault val source: String? = null,
    // Set BY THE SERVER (a database trigger) every time the row is written. We download
    // "everything with synced_at newer than last time", which works even if phone clocks are wrong.
    @EncodeDefault @SerialName("synced_at") val syncedAt: Long? = null,
)

@Serializable
data class RemoteBill(
    val id: String,
    @SerialName("user_id") val userId: String,
    val name: String,
    val amount: Double,
    @SerialName("due_day") val dueDay: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @EncodeDefault val deleted: Boolean = false,
    @EncodeDefault val category: String? = null,
    @EncodeDefault @SerialName("synced_at") val syncedAt: Long? = null,
)

@Serializable
data class RemoteGoal(
    val id: String,
    @SerialName("user_id") val userId: String,
    val name: String,
    val target: Double,
    @EncodeDefault val deadline: Long? = null,
    @EncodeDefault @SerialName("monthly_auto") val monthlyAuto: Double = 0.0,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @EncodeDefault val deleted: Boolean = false,
    @EncodeDefault @SerialName("synced_at") val syncedAt: Long? = null,
)

fun TransactionEntity.toRemote(userId: String) =
    RemoteTransaction(id, userId, amount, isIncome, category, note, timestamp, updatedAt, deleted, billId, goalId, source)

fun RemoteTransaction.toEntity() =
    TransactionEntity(id, amount, isIncome, category, note, occurredAt, updatedAt, deleted, dirty = false, billId = billId, goalId = goalId, source = source)

fun BillEntity.toRemote(userId: String) = RemoteBill(id, userId, name, amount, dueDay, updatedAt, deleted, category)

fun RemoteBill.toEntity() = BillEntity(id, name, amount, dueDay, updatedAt, deleted, dirty = false, category = category)

fun GoalEntity.toRemote(userId: String) = RemoteGoal(id, userId, name, target, deadline, monthlyAuto, createdAt, updatedAt, deleted)

fun RemoteGoal.toEntity() = GoalEntity(id, name, target, deadline, monthlyAuto, createdAt, updatedAt, deleted, dirty = false)

/** One row per user: the profile answers + which version of the photo is in Storage. */
@Serializable
data class RemoteProfile(
    @SerialName("user_id") val userId: String,
    @EncodeDefault val name: String = "",
    @EncodeDefault val gender: String? = null,
    @EncodeDefault @SerialName("age_range") val ageRange: String? = null,
    @EncodeDefault val occupation: String? = null,
    @EncodeDefault val income: String? = null,
    @EncodeDefault val living: String? = null,
    @EncodeDefault val transport: String? = null,
    @EncodeDefault val categories: List<String> = emptyList(),
    @EncodeDefault @SerialName("photo_version") val photoVersion: Long = 0L,
    // The money plan (added with schema update 2)
    @EncodeDefault val currency: String? = null,
    @EncodeDefault @SerialName("monthly_budget") val monthlyBudget: Double? = null,
    @EncodeDefault @SerialName("category_limits") val categoryLimits: Map<String, Double> = emptyMap(),
    @EncodeDefault val payday: Int? = null,
    @EncodeDefault @SerialName("expected_income") val expectedIncome: Double? = null,
    @SerialName("updated_at") val updatedAt: Long,
)
