package com.kopitiful.abomanager.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.kopitiful.abomanager.R
import com.kopitiful.abomanager.data.SubscriptionDatabase
import com.kopitiful.abomanager.data.SubscriptionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

const val CHANNEL_ID = "abo_alerts"
const val EXTRA_SUB_NAME = "sub_name"
const val EXTRA_SUB_PRICE = "sub_price"
const val EXTRA_IS_URGENT = "is_urgent"
const val EXTRA_IS_TRIAL = "is_trial"
const val EXTRA_NOTIFICATION_ID = "notification_id"

fun createNotificationChannel(context: Context) {
    val channel = NotificationChannel(CHANNEL_ID, "Abo-Erinnerungen", NotificationManager.IMPORTANCE_HIGH).apply {
        description = "Warnungen vor Abbuchungen und Testzeitraum-Ablauf"
        enableVibration(true)
    }
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
}

fun scheduleAlarms(context: Context, sub: SubscriptionEntity) {
    if (sub.isPaused || !sub.isActive) return
    val am = context.getSystemService(AlarmManager::class.java)

    // Reguläre Abbuchungs-Alarme: 7 Tage + 24h vorher
    fire(context, am, sub.nextBillingDate - 7 * DAY, notifId(sub.id, 1), sub.name, sub.effectivePrice, urgent = false, trial = false)
    fire(context, am, sub.nextBillingDate - DAY,     notifId(sub.id, 2), sub.name, sub.effectivePrice, urgent = true,  trial = false)

    // Trial-Alarme: 3 Tage + 24h vor Testzeitraum-Ende
    if (sub.isTrial && sub.trialEndDate != null) {
        fire(context, am, sub.trialEndDate - 3 * DAY, notifId(sub.id, 3), sub.name, sub.effectivePrice, urgent = false, trial = true)
        fire(context, am, sub.trialEndDate - DAY,      notifId(sub.id, 4), sub.name, sub.effectivePrice, urgent = true,  trial = true)
    }
}

fun cancelAlarms(context: Context, sub: SubscriptionEntity) {
    val am = context.getSystemService(AlarmManager::class.java)
    for (slot in 1..4) {
        val nid = notifId(sub.id, slot)
        val intent = buildIntent(context, nid, sub.name, sub.effectivePrice, urgent = false, trial = false)
        am.cancel(PendingIntent.getBroadcast(context, nid, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
    }
}

private fun fire(context: Context, am: AlarmManager, triggerAt: Long, nid: Int, name: String, price: Double, urgent: Boolean, trial: Boolean) {
    if (triggerAt <= System.currentTimeMillis()) return
    val pending = PendingIntent.getBroadcast(context, nid, buildIntent(context, nid, name, price, urgent, trial), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
}

private fun buildIntent(context: Context, nid: Int, name: String, price: Double, urgent: Boolean, trial: Boolean) =
    Intent(context, AlarmReceiver::class.java).apply {
        putExtra(EXTRA_SUB_NAME, name)
        putExtra(EXTRA_SUB_PRICE, price)
        putExtra(EXTRA_IS_URGENT, urgent)
        putExtra(EXTRA_IS_TRIAL, trial)
        putExtra(EXTRA_NOTIFICATION_ID, nid)
    }

private fun notifId(subId: Long, slot: Int) = (subId * 10 + slot).toInt()

private const val DAY = 24 * 60 * 60 * 1000L

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra(EXTRA_SUB_NAME) ?: return
        val price = intent.getDoubleExtra(EXTRA_SUB_PRICE, 0.0)
        val urgent = intent.getBooleanExtra(EXTRA_IS_URGENT, false)
        val trial = intent.getBooleanExtra(EXTRA_IS_TRIAL, false)
        val nid = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)

        val (title, text) = when {
            trial && urgent  -> "Testphase endet morgen!" to "Die Testphase von $name endet in 24h. Jetzt kündigen oder %.2f € werden fällig.".format(price)
            trial && !urgent -> "Testphase endet bald" to "$name: Noch 3 Tage bis zum Ende der Testphase (%.2f €).".format(price)
            urgent           -> "Abbuchung morgen!" to "$name wird in 24h mit %.2f € abgebucht.".format(price)
            else             -> "Erinnerung: $name" to "In 7 Tagen werden %.2f € abgebucht.".format(price)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(if (urgent) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (urgent) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()

        context.getSystemService(NotificationManager::class.java).notify(nid, notification)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        CoroutineScope(Dispatchers.IO).launch {
            SubscriptionDatabase.getDatabase(context).subscriptionDao().getAllActiveOnce()
                .forEach { scheduleAlarms(context, it) }
        }
    }
}
