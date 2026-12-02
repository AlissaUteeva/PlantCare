package com.example.plantcare_f.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.plantcare_f.ui.screens.AddPlantScreen
import com.example.plantcare_f.ui.screens.CompassScreen
import com.example.plantcare_f.ui.screens.LibraryScreen
import com.example.plantcare_f.ui.screens.MenuScreen
import com.example.plantcare_f.ui.screens.PlantDetailScreen
import com.example.plantcare_f.ui.screens.ReminderEditScreen
import com.example.plantcare_f.ui.screens.RemindersScreen
import com.example.plantcare_f.ui.screens.SplashScreen
import kotlinx.coroutines.delay

/**
 * Экраны приложения (номера как в схеме с правками):
 * SCR-00 заставка, SCR-01 меню, SCR-02 добавление, SCR-03 библиотека, SCR-03a карточка,
 * SCR-04 компас, SCR-05 напоминания, SCR-05a новое/изменить напоминание.
 *
 * Маршрут хранится строкой, например "plant/12" или "reminder/0/5" (новое напоминание для растения 5).
 * Стек экранов сохраняется при повороте и смене темы.
 */
object Routes {
    const val MENU = "menu"
    const val ADD = "add"
    const val LIBRARY = "library"
    const val COMPASS = "compass"
    const val REMINDERS = "reminders"
    fun plant(id: Long) = "plant/$id"
    fun reminder(id: Long, plantId: Long? = null) = "reminder/$id/${plantId ?: 0}"
}

class Navigator(private val get: () -> List<String>, private val set: (List<String>) -> Unit) {
    val current: String get() = get().last()
    val canGoBack: Boolean get() = get().size > 1

    fun push(route: String) = set(get() + route)
    fun back() { if (canGoBack) set(get().dropLast(1)) }
    /** Заменить текущий экран (например, после добавления растения сразу открыть Библиотеку). */
    fun replace(route: String) = set(get().dropLast(1) + route)
}

@Composable
fun PlantCareApp() {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var stack by rememberSaveable { mutableStateOf(Routes.MENU) }

    val nav = Navigator(
        get = { stack.split('|') },
        set = { stack = it.joinToString("|") },
    )

    LaunchedEffect(Unit) {
        if (showSplash) {
            delay(1400)
            showSplash = false
        }
    }

    if (showSplash) {
        SplashScreen()
        return
    }

    BackHandler(enabled = nav.canGoBack) { nav.back() }

    AnimatedContent(
        targetState = nav.current,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screens",
    ) { route ->
        val parts = route.split('/')
        when (parts[0]) {
            Routes.MENU -> MenuScreen(onOpen = nav::push)
            Routes.ADD -> AddPlantScreen(
                onBack = nav::back,
                onAdded = { nav.replace(Routes.LIBRARY) },
            )
            Routes.LIBRARY -> LibraryScreen(
                onBack = nav::back,
                onOpenPlant = { nav.push(Routes.plant(it)) },
                onAdd = { nav.push(Routes.ADD) },
            )
            "plant" -> PlantDetailScreen(
                plantId = parts[1].toLong(),
                onBack = nav::back,
                onOpenReminder = { id, plantId -> nav.push(Routes.reminder(id, plantId)) },
            )
            Routes.COMPASS -> CompassScreen(onBack = nav::back)
            Routes.REMINDERS -> RemindersScreen(
                onBack = nav::back,
                onOpenReminder = { nav.push(Routes.reminder(it)) },
                onAddPlant = { nav.push(Routes.ADD) },
            )
            "reminder" -> ReminderEditScreen(
                reminderId = parts[1].toLong(),
                presetPlantId = parts.getOrNull(2)?.toLongOrNull()?.takeIf { it > 0 },
                onBack = nav::back,
            )
            else -> MenuScreen(onOpen = nav::push)
        }
    }
}
