package com.example.gestionbudget.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.net.Uri
import com.example.gestionbudget.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Writes entries as a CSV file (opens in Excel, Google Sheets, Numbers...).
 *
 * CSV rules that matter:
 *  - one line per entry, values separated by commas;
 *  - a value containing a comma, a quote or a line break is wrapped in quotes, and its quotes doubled;
 *  - the file starts with a BOM (3 invisible bytes) so Excel knows it's UTF-8 and shows Arabic correctly.
 *
 * Amounts use a dot and no thousands separator (1250.50), which every spreadsheet understands.
 */
object CsvExport {

    suspend fun write(context: Context, uri: Uri, items: List<Transaction>, bills: List<Bill>, goals: List<Goal>): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = (context.applicationContext as com.example.gestionbudget.GestionBudgetApplication)
                    .container.preferences.settings.first()
                val res = resourcesFor(context, Locale.forLanguageTag(settings.language.tag))
                val csv = build(res, items, bills, goals, settings.currency)
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                    out.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("Couldn't open the file")
                true
            }.getOrDefault(false)
        }

    fun build(res: Resources, items: List<Transaction>, bills: List<Bill>, goals: List<Goal>, currency: Currency): String {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val time = SimpleDateFormat("HH:mm", Locale.US)
        val billNames = bills.associate { it.id to it.name }
        val goalNames = goals.associate { it.id to it.name }
        val header = listOf(
            R.string.csv_date, R.string.csv_time, R.string.csv_type, R.string.csv_category,
            R.string.csv_amount, R.string.csv_currency, R.string.csv_note, R.string.csv_linked,
        ).map { res.getString(it) }
        val rows = items.sortedBy { it.timestamp }.map { tx ->
            val type = when {
                tx.goalId != null && tx.isIncome -> R.string.csv_type_withdrawal
                tx.goalId != null -> R.string.csv_type_saving
                tx.isIncome -> R.string.csv_type_income
                tx.billId != null -> R.string.csv_type_bill
                else -> R.string.csv_type_expense
            }
            val what = when {
                tx.isIncome && tx.goalId == null -> tx.source?.let { res.getString(it.label) }
                else -> tx.category?.let { res.getString(it.label) }
            }
            // Money in is positive, money out negative: a SUM() of the column gives your balance.
            val signed = if (tx.isIncome) tx.amount else -tx.amount
            listOf(
                day.format(Date(tx.timestamp)),
                time.format(Date(tx.timestamp)),
                res.getString(type),
                what.orEmpty(),
                String.format(Locale.US, "%.2f", signed),
                currency.code,
                tx.note,
                tx.billId?.let { billNames[it] } ?: tx.goalId?.let { goalNames[it] } ?: "",
            )
        }
        return (listOf(header) + rows).joinToString("\r\n") { row -> row.joinToString(",") { cell(it) } } + "\r\n"
    }

    private fun cell(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + value.replace("\"", "\"\"") + "\"" else value

    private fun resourcesFor(context: Context, locale: Locale): Resources {
        val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
        return context.createConfigurationContext(config).resources
    }
}
