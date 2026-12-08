package com.eventnote.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.eventnote.app.R
import com.eventnote.app.ui.detail.EventDetailActivity
import com.eventnote.app.util.DateUtils

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    @SuppressLint("MissingPermission")
    override fun doWork(): Result {
        val ctx = applicationContext
        val id = inputData.getLong(KEY_ID, -1L)
        if (id < 0) return Result.failure()

        // Izin ditolak / notifikasi dimatikan: aplikasi tetap berjalan normal, pengingat dilewati.
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return Result.success()
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return Result.success()

        createChannel(ctx)

        val title = inputData.getString(KEY_TITLE).orEmpty()
        val location = inputData.getString(KEY_LOCATION).orEmpty()
        val time = inputData.getLong(KEY_TIME, 0L)

        val pendingIntent = TaskStackBuilder.create(ctx)
            .addNextIntentWithParentStack(EventDetailActivity.intent(ctx, id))
            .getPendingIntent(id.toInt(), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val notification = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(ctx.getString(R.string.notif_title, title))
            .setContentText(ctx.getString(R.string.notif_text, DateUtils.formatTime(time), location))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(ctx).notify(id.toInt(), notification)
        return Result.success()
    }

    private fun createChannel(ctx: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            ctx.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = ctx.getString(R.string.notif_channel_desc) }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "event_reminders"
        const val KEY_ID = "id"
        const val KEY_TITLE = "title"
        const val KEY_LOCATION = "location"
        const val KEY_TIME = "time"
    }
}
