package com.example.plantcare_f.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.plantcare_f.MainActivity
import com.example.plantcare_f.R
import com.example.plantcare_f.data.Reminder

object Notifications {

    private const val CHANNEL_ID = "plant_reminders"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Напоминания об уходе",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Полив, подкормка и другие напоминания о растениях" }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    /** На Android 13+ нужно разрешение POST_NOTIFICATIONS, на более старых оно выдано всегда. */
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun showReminder(context: Context, reminder: Reminder, plantName: String) {
        if (!hasPermission(context)) return
        createChannel(context)

        val open = PendingIntent.getActivity(
            context,
            reminder.id.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val done = PendingIntent.getBroadcast(
            context,
            reminder.id.toInt() + 100_000,
            Intent(context, ReminderReceiver::class.java)
                .setAction(ReminderReceiver.ACTION_DONE)
                .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_leaf)
            .setContentTitle("${reminder.type.verb}: $plantName")
            .setContentText("Нажмите «Готово», когда закончите")
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, "Готово", done)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(reminder.id.toInt(), notification)
        } catch (_: SecurityException) {
            // Разрешение отозвали между проверкой и показом.
        }
    }

    fun cancel(context: Context, reminderId: Long) {
        NotificationManagerCompat.from(context).cancel(reminderId.toInt())
    }
}
