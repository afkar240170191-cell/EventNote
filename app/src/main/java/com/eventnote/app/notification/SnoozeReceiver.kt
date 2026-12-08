package com.eventnote.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

class SnoozeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SNOOZE) return

        val id = intent.getLongExtra(AlarmReceiver.EXTRA_ID, -1L)
        if (id <= 0L) return
        val title = intent.getStringExtra(AlarmReceiver.EXTRA_TITLE).orEmpty()
        val location = intent.getStringExtra(AlarmReceiver.EXTRA_LOCATION).orEmpty()
        val time = intent.getLongExtra(AlarmReceiver.EXTRA_TIME, System.currentTimeMillis())
        val minutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 5).coerceAtLeast(1)

        NotificationManagerCompat.from(context).cancel(id.toInt())

        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        ReminderScheduler.scheduleAt(context, id, title, location, time, triggerAt)
    }

    companion object {
        const val ACTION_SNOOZE = "com.eventnote.app.ACTION_SNOOZE"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    }
}
