package com.example.plantcare_f

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.example.plantcare_f.reminders.Notifications
import com.example.plantcare_f.reminders.ReminderScheduler
import com.example.plantcare_f.ui.PlantCareApp
import com.example.plantcare_f.ui.theme.PlantCareTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Фон приложения светлый всегда, поэтому значки в строке состояния тёмные.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        Notifications.createChannel(this)
        if (savedInstanceState == null) {
            // На случай, если будильники потерялись (например, после обновления приложения).
            lifecycleScope.launch { ReminderScheduler.rescheduleAll(applicationContext) }
        }
        setContent {
            PlantCareTheme {
                PlantCareApp()
            }
        }
    }
}
