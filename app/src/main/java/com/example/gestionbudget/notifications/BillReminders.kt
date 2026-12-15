package com.example.gestionbudget.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.gestionbudget.GestionBudgetApplication
import com.example.gestionbudget.MainActivity
import com.example.gestionbudget.R
import com.example.gestionbudget.data.BillStatus
import com.example.gestionbudget.data.billStatuses
import com.example.gestionbudget.data.money
import com.example.gestionbudget.data.resolve
import com.example.gestionbudget.ui.locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/*
 * BILL REMINDERS
 *
 * Android doesn't let an app run all the time. Instead we ask the ALARM MANAGER (part of the system)
 * to wake us up once a day, around 9:00. When it does, it sends a "broadcast" to our
 * BillReminderReceiver, which checks the bills and posts a notification if one is due soon.
 *
 * "Inexact" alarm = Android may shift it a little to batch it with other apps' work. That saves
 * battery and needs no special permission (exact alarms do).
 *
 * Alarms are forgotten when the phone restarts, so BootReceiver schedules it again after a reboot.
 */
object BillReminders {
    private const val CHANNEL_ID = "bills"
    private const val REQUEST_CODE = 42

    private fun pendingIntent(context: Context) = PendingIntent.getBroadcast(
        context, REQUEST_CODE,
        Intent(context, BillReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun schedule(context: Context) {
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        context.getSystemService(AlarmManager::class.java)?.setInexactRepeating(
            AlarmManager.RTC_WAKEUP, next.timeInMillis, AlarmManager.INTERVAL_DAY, pendingIntent(context),
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)?.cancel(pendingIntent(context))
    }

    /** Checks the bills right now and notifies about the ones due within the chosen number of days. */
    suspend fun checkNow(context: Context) {
        val container = (context.applicationContext as GestionBudgetApplication).container
        val settings = container.preferences.settings.first()
        if (!settings.notifications) return
        val due = billStatuses(container.bills.bills.first(), container.transactions.transactions.first())
            .filter { !it.paid && it.daysUntilDue in 0..settings.reminderDays }
        if (due.isEmpty()) return

        // The notification must speak the app's language, not necessarily the phone's.
        val config = android.content.res.Configuration(context.resources.configuration).apply { setLocale(settings.language.locale()) }
        val res = context.createConfigurationContext(config).resources
        due.forEach { post(context, res, it, settings.currency) }
    }

    private fun post(context: Context, res: android.content.res.Resources, status: BillStatus, currency: com.example.gestionbudget.data.Currency) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = NotificationManagerCompat.from(context)
        if (Build.VERSION.SDK_INT >= 26) {
            // A channel is a category of notifications the user can mute separately in the phone settings.
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, res.getString(R.string.notif_channel_bills), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            context, status.bill.id.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = when (status.daysUntilDue) {
            0 -> res.getString(R.string.notif_bill_today, status.bill.name)
            1 -> res.getString(R.string.notif_bill_tomorrow, status.bill.name)
            else -> res.getQuantityString(R.plurals.notif_bill_in_days, status.daysUntilDue, status.bill.name, status.daysUntilDue)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(res.getString(R.string.notif_bill_text, currency.money(status.bill.amount).resolve(res)))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        // One notification per bill (same id = replaced, not stacked, if it fires again).
        manager.notify(status.bill.id.hashCode(), notification)
    }
}

/** Woken by the daily alarm. goAsync() gives us a few seconds to read the database in the background. */
class BillReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                BillReminders.checkNow(context)
            } finally {
                pending.finish()
            }
        }
    }
}

/** After a reboot (or an app update), put the daily alarm back if reminders are on. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = (context.applicationContext as GestionBudgetApplication).container
                if (container.preferences.settings.first().notifications) BillReminders.schedule(context)
            } finally {
                pending.finish()
            }
        }
    }
}
