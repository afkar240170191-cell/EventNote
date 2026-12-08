package com.eventnote.app.notification

import android.Manifest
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
import com.eventnote.app.R
import com.eventnote.app.ui.detail.EventDetailActivity
import com.eventnote.app.util.DateUtils

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val id = intent.getLongExtra(EXTRA_ID, -1L)
        if (id <= 0L) return
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank {
            context.getString(R.string.app_name)
        }
        val location = intent.getStringExtra(EXTRA_LOCATION).orEmpty()
        val time = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())

        val detailIntent = Intent(context, EventDetailActivity::class.java)
            .putExtra("extra_event_id", id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val contentPending = PendingIntent.getActivity(
            context,
            id.toInt(),
            detailIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, ReminderWorker.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(context.getString(R.string.notif_title, title))
            .setContentText(context.getString(R.string.notif_text, DateUtils.formatTime(time), location))
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "5m", snoozePendingIntent(context, id, title, location, time, 5, 1))
            .addAction(0, "10m", snoozePendingIntent(context, id, title, location, time, 10, 2))
            .addAction(0, "30m", snoozePendingIntent(context, id, title, location, time, 30, 3))

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ReminderWorker.CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }

        NotificationManagerCompat.from(context).notify(id.toInt(), builder.build())
    }

    private fun snoozePendingIntent(
        context: Context,
        id: Long,
        title: String,
        location: String,
        time: Long,
        minutes: Int,
        reqOffset: Int
    ): PendingIntent {
        val snoozeIntent = Intent(context, SnoozeReceiver::class.java).apply {
            action = SnoozeReceiver.ACTION_SNOOZE
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_LOCATION, location)
            putExtra(EXTRA_TIME, time)
            putExtra(SnoozeReceiver.EXTRA_SNOOZE_MINUTES, minutes)
        }
        return PendingIntent.getBroadcast(
            context,
            (id.toInt() * 10) + reqOffset,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_ID = "extra_event_id"
        const val EXTRA_TITLE = "extra_event_title"
        const val EXTRA_LOCATION = "extra_event_location"
        const val EXTRA_TIME = "extra_event_time"
    }
}
