package com.eventnote.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/** Menjadwalkan notifikasi lokal menggunakan AlarmManager & BroadcastReceiver. */
object ReminderScheduler {

    fun schedule(
        context: Context,
        id: Long,
        title: String,
        location: String,
        dateTime: Long,
        reminderMinutes: Int = 15
    ) {
        val leadMs = reminderMinutes.coerceAtLeast(0) * 60_000L
        val triggerAt = (dateTime - leadMs).coerceAtLeast(System.currentTimeMillis() + 1_000L)
        scheduleAt(context, id, title, location, dateTime, triggerAt)
    }

    fun scheduleAt(
        context: Context,
        id: Long,
        title: String,
        location: String,
        eventTime: Long,
        triggerAtMillis: Long
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = buildPendingIntent(appContext, id, title, location, eventTime)

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    fun cancel(context: Context, id: Long) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = buildPendingIntent(appContext, id, "", "", 0L)
        alarmManager.cancel(pending)
    }

    private fun buildPendingIntent(
        context: Context,
        id: Long,
        title: String,
        location: String,
        eventTime: Long
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_ID, id)
            putExtra(AlarmReceiver.EXTRA_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_LOCATION, location)
            putExtra(AlarmReceiver.EXTRA_TIME, eventTime)
        }
        return PendingIntent.getBroadcast(
            context,
            id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
