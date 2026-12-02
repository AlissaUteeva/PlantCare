package com.example.plantcare_f.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.plantcare_f.reminders.Notifications

/**
 * Возвращает функцию, которая при необходимости спрашивает разрешение на уведомления
 * (Android 13+) и затем вызывает переданный колбэк с результатом.
 * Спрашиваем в момент создания напоминания, а не при запуске приложения.
 */
@Composable
fun rememberNotificationPermission(): ((granted: Boolean) -> Unit) -> Unit {
    val context = LocalContext.current
    val pending = remember { arrayOfNulls<(Boolean) -> Unit>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pending[0]?.invoke(granted)
        pending[0] = null
    }
    return { callback ->
        if (Notifications.hasPermission(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            callback(true)
        } else {
            pending[0] = callback
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
