package com.example.gestionbudget.data.accounts

import android.content.Context
import com.example.gestionbudget.data.AgeRange
import com.example.gestionbudget.data.Bill
import com.example.gestionbudget.data.Currency
import com.example.gestionbudget.data.ExpenseCategory
import com.example.gestionbudget.data.Goal
import com.example.gestionbudget.data.IncomeSource
import com.example.gestionbudget.data.Gender
import com.example.gestionbudget.data.IncomeRange
import com.example.gestionbudget.data.Living
import com.example.gestionbudget.data.Occupation
import com.example.gestionbudget.data.Transaction
import com.example.gestionbudget.data.Transport
import com.example.gestionbudget.data.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Everything that belongs to one person: their profile, history, bills, goals and photo. */
class AccountSnapshot(
    val profile: UserSettings,
    val transactions: List<Transaction>,
    val bills: List<Bill>,
    val goals: List<Goal>,
    val photo: ByteArray?,
)

/**
 * Offline accounts have no server to keep their data, so when you switch away from one,
 * its data is packed into a file (accounts/<key>.json + <key>.jpg) and unpacked when you come back.
 * Cloud accounts don't need this: their data is downloaded again from Supabase.
 */
class LocalSnapshotStore(context: Context) {

    private val dir = File(context.filesDir, "accounts").apply { mkdirs() }

    private fun jsonFile(key: String) = File(dir, "${key.safe()}.json")
    private fun photoFile(key: String) = File(dir, "${key.safe()}.jpg")
    private fun String.safe() = replace(Regex("[^A-Za-z0-9_-]"), "_")

    fun has(key: String) = jsonFile(key).exists()

    suspend fun save(key: String, snapshot: AccountSnapshot) = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("profile", snapshot.profile.toJson())
            .put("transactions", JSONArray().also { a -> snapshot.transactions.forEach { a.put(it.toJson()) } })
            .put("bills", JSONArray().also { a -> snapshot.bills.forEach { a.put(it.toJson()) } })
            .put("goals", JSONArray().also { a -> snapshot.goals.forEach { a.put(it.toJson()) } })
        jsonFile(key).writeText(json.toString())
        if (snapshot.photo != null) photoFile(key).writeBytes(snapshot.photo) else photoFile(key).delete()
    }

    suspend fun load(key: String): AccountSnapshot? = withContext(Dispatchers.IO) {
        val file = jsonFile(key)
        if (!file.exists()) return@withContext null
        runCatching {
            val json = JSONObject(file.readText())
            AccountSnapshot(
                profile = profileFromJson(json.getJSONObject("profile")),
                transactions = json.getJSONArray("transactions").let { a -> (0 until a.length()).map { transactionFromJson(a.getJSONObject(it)) } },
                bills = json.getJSONArray("bills").let { a -> (0 until a.length()).map { billFromJson(a.getJSONObject(it)) } },
                // Files saved by older versions have no goals: optJSONArray returns null, so we use an empty list.
                goals = json.optJSONArray("goals")?.let { a -> (0 until a.length()).map { goalFromJson(a.getJSONObject(it)) } } ?: emptyList(),
                photo = photoFile(key).takeIf { it.exists() }?.readBytes(),
            )
        }.getOrNull()
    }

    suspend fun delete(key: String) = withContext(Dispatchers.IO) {
        jsonFile(key).delete()
        photoFile(key).delete()
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) { dir.listFiles()?.forEach { it.delete() } }

    // ---- JSON by hand: small, readable, no extra library ----

    private fun UserSettings.toJson() = JSONObject()
        .put("name", name)
        .put("gender", gender?.name ?: JSONObject.NULL)
        .put("age", ageRange?.name ?: JSONObject.NULL)
        .put("occupation", occupation?.name ?: JSONObject.NULL)
        .put("income", income?.name ?: JSONObject.NULL)
        .put("living", living?.name ?: JSONObject.NULL)
        .put("transport", transport?.name ?: JSONObject.NULL)
        .put("categories", JSONArray(categories.map { it.name }))
        .put("currency", currency.name)
        .put("budget", monthlyBudget ?: JSONObject.NULL)
        .put("limits", JSONObject().also { o -> categoryLimits.forEach { (cat, amount) -> o.put(cat.name, amount) } })
        .put("payday", payday ?: JSONObject.NULL)
        .put("expectedIncome", expectedIncome ?: JSONObject.NULL)

    private fun profileFromJson(o: JSONObject) = UserSettings(
        onboarded = true,
        name = o.optString("name"),
        gender = enumOf<Gender>(o.str("gender")),
        ageRange = enumOf<AgeRange>(o.str("age")),
        occupation = enumOf<Occupation>(o.str("occupation")),
        income = enumOf<IncomeRange>(o.str("income")),
        living = enumOf<Living>(o.str("living")),
        transport = enumOf<Transport>(o.str("transport")),
        categories = o.optJSONArray("categories")?.let { a -> (0 until a.length()).mapNotNull { enumOf<ExpenseCategory>(a.getString(it)) } }?.toSet() ?: emptySet(),
        currency = enumOf<Currency>(o.str("currency")) ?: Currency.TND,
        monthlyBudget = o.dbl("budget"),
        categoryLimits = o.optJSONObject("limits")?.let { l ->
            l.keys().asSequence().mapNotNull { key -> enumOf<ExpenseCategory>(key)?.let { it to l.getDouble(key) } }.toMap()
        } ?: emptyMap(),
        payday = if (o.isNull("payday") || !o.has("payday")) null else o.getInt("payday"),
        expectedIncome = o.dbl("expectedIncome"),
    )

    private fun Transaction.toJson() = JSONObject()
        .put("id", id).put("amount", amount).put("income", isIncome)
        .put("category", category?.name ?: JSONObject.NULL).put("note", note).put("time", timestamp)
        .put("bill", billId ?: JSONObject.NULL).put("goal", goalId ?: JSONObject.NULL)
        .put("source", source?.name ?: JSONObject.NULL)

    private fun transactionFromJson(o: JSONObject) = Transaction(
        id = o.getString("id"),
        amount = o.getDouble("amount"),
        isIncome = o.getBoolean("income"),
        category = enumOf<ExpenseCategory>(o.str("category")),
        note = o.optString("note"),
        timestamp = o.getLong("time"),
        billId = o.str("bill"),
        goalId = o.str("goal"),
        source = enumOf<IncomeSource>(o.str("source")),
    )

    private fun Bill.toJson() = JSONObject().put("id", id).put("name", name).put("amount", amount).put("day", dueDay)
        .put("category", category?.name ?: JSONObject.NULL)

    private fun billFromJson(o: JSONObject) = Bill(
        o.getString("id"), o.getString("name"), o.getDouble("amount"), o.getInt("day"),
        enumOf<ExpenseCategory>(o.str("category")),
    )

    private fun Goal.toJson() = JSONObject().put("id", id).put("name", name).put("target", target)
        .put("deadline", deadline ?: JSONObject.NULL).put("auto", monthlyAuto).put("created", createdAt)

    private fun goalFromJson(o: JSONObject) = Goal(
        id = o.getString("id"),
        name = o.getString("name"),
        target = o.getDouble("target"),
        deadline = if (o.isNull("deadline")) null else o.getLong("deadline"),
        monthlyAuto = o.optDouble("auto", 0.0),
        createdAt = o.optLong("created"),
    )

    // isNull is also true for a missing key, so old files simply give null.
    private fun JSONObject.str(name: String): String? = if (isNull(name)) null else optString(name)
    private fun JSONObject.dbl(name: String): Double? = if (isNull(name)) null else optDouble(name)
}

private inline fun <reified T : Enum<T>> enumOf(name: String?): T? = enumValues<T>().firstOrNull { it.name == name }
