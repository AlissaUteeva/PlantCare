package com.example.plantcare_f.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.plantcare_f.data.PlantRepository
import com.example.plantcare_f.data.Reminder
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Планирует напоминания через AlarmManager.
 *
 * Используется неточный будильник (setAndAllowWhileIdle): ему не нужно разрешение на точные
 * будильники, а опоздание на несколько минут для полива не важно.
 */
object ReminderScheduler {

    private val DAY_MS = TimeUnit.DAYS.toMillis(1)

    /** Ближайший момент hh:mm начиная с [from] (сегодня, если время ещё не прошло, иначе завтра). */
    fun nextAtTime(hour: Int, minute: Int, from: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = from
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= from) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    /** Время hh:mm через [days] дней от [from]. */
    fun atTimeAfterDays(days: Int, hour: Int, minute: Int, from: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = from
            add(Calendar.DAY_OF_YEAR, days)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Первое срабатывание нового напоминания: через интервал после последнего полива,
     * а если полив неизвестен, то в ближайшие hh:mm.
     */
    fun firstAt(intervalDays: Int, hour: Int, minute: Int, lastDoneAt: Long?): Long {
        val now = System.currentTimeMillis()
        if (lastDoneAt != null) {
            val planned = atTimeAfterDays(intervalDays, hour, minute, lastDoneAt)
            if (planned > now) return planned
        }
        return nextAtTime(hour, minute, now)
    }

    /** Следующее срабатывание после текущего, пропуская всё, что уже в прошлом. */
    fun advance(r: Reminder, now: Long = System.currentTimeMillis()): Long {
        var next = r.nextAt
        val step = r.intervalDays.coerceAtLeast(1) * DAY_MS
        while (next <= now) next += step
        // Пересчитываем через календарь, чтобы переход на летнее/зимнее время не сдвигал час.
        val cal = Calendar.getInstance().apply {
            timeInMillis = next
            set(Calendar.HOUR_OF_DAY, r.hour)
            set(Calendar.MINUTE, r.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun schedule(context: Context, r: Reminder) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context, r.id)
        am.cancel(pi)
        if (r.enabled) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.nextAt, pi)
        }
    }

    fun cancel(context: Context, reminderId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pendingIntent(context, reminderId))
        Notifications.cancel(context, reminderId)
    }

    /** После перезагрузки телефона или смены времени все будильники нужно поставить заново. */
    suspend fun rescheduleAll(context: Context) {
        val repo = PlantRepository.get(context)
        val now = System.currentTimeMillis()
        for (r in repo.reminders()) {
            val fixed = if (r.nextAt <= now) r.copy(nextAt = advance(r, now)) else r
            if (fixed != r) repo.saveReminder(fixed)
            schedule(context, fixed)
        }
    }

    private fun pendingIntent(context: Context, reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_FIRE)
            .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
