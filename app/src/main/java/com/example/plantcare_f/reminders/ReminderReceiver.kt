package com.example.plantcare_f.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.plantcare_f.data.PlantRepository
import com.example.plantcare_f.data.ReminderType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * ACTION_FIRE: сработал будильник, показываем уведомление и планируем следующее.
 * ACTION_DONE: нажата кнопка «Готово» в уведомлении.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (id < 0) return
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_FIRE -> onFire(app, id)
                    ACTION_DONE -> onDone(app, id)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun onFire(context: Context, id: Long) {
        val repo = PlantRepository.get(context)
        val reminder = repo.reminder(id) ?: return
        if (!reminder.enabled) return
        val plant = repo.plant(reminder.plantId) ?: return
        Notifications.showReminder(context, reminder, plant.displayName)
        val next = reminder.copy(nextAt = ReminderScheduler.advance(reminder))
        repo.saveReminder(next)
        ReminderScheduler.schedule(context, next)
    }

    private suspend fun onDone(context: Context, id: Long) {
        Notifications.cancel(context, id)
        val repo = PlantRepository.get(context)
        val reminder = repo.reminder(id) ?: return
        if (reminder.type == ReminderType.WATER) repo.markWatered(reminder.plantId)
        // Отсчёт следующего интервала начинаем с момента, когда дело сделано.
        val next = reminder.copy(
            nextAt = ReminderScheduler.atTimeAfterDays(reminder.intervalDays, reminder.hour, reminder.minute)
        )
        repo.saveReminder(next)
        ReminderScheduler.schedule(context, next)
    }

    companion object {
        const val ACTION_FIRE = "com.example.plantcare_f.REMINDER_FIRE"
        const val ACTION_DONE = "com.example.plantcare_f.REMINDER_DONE"
        const val EXTRA_REMINDER_ID = "reminder_id"
    }
}
