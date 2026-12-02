package com.example.plantcare_f.ui.screens

import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.plantcare_f.R
import com.example.plantcare_f.data.PlantCatalog
import com.example.plantcare_f.data.PlantRepository
import com.example.plantcare_f.data.Reminder
import com.example.plantcare_f.data.ReminderType
import com.example.plantcare_f.data.UserPlant
import com.example.plantcare_f.data.waterDays
import com.example.plantcare_f.reminders.ReminderScheduler
import com.example.plantcare_f.ui.components.PcBackground
import com.example.plantcare_f.ui.components.PcButton
import com.example.plantcare_f.ui.components.PcCard
import com.example.plantcare_f.ui.components.PcChips
import com.example.plantcare_f.ui.components.PcDialog
import com.example.plantcare_f.ui.components.PcHeader
import com.example.plantcare_f.ui.components.SectionTitle
import com.example.plantcare_f.ui.components.VSpace
import com.example.plantcare_f.ui.rememberNotificationPermission
import com.example.plantcare_f.ui.theme.ButtonFill
import com.example.plantcare_f.ui.theme.CreamBackground
import com.example.plantcare_f.ui.theme.Danger
import com.example.plantcare_f.ui.theme.LeafGreen
import com.example.plantcare_f.ui.theme.Tan
import com.example.plantcare_f.ui.theme.TextBrown
import com.example.plantcare_f.ui.theme.TextBrownSoft
import kotlinx.coroutines.launch

/** SCR-05. Список напоминаний. */
@Composable
fun RemindersScreen(onBack: () -> Unit, onOpenReminder: (Long) -> Unit, onAddPlant: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { PlantRepository.get(context) }
    val scope = rememberCoroutineScope()
    val changes by repo.changes.collectAsState()
    var reminders by remember { mutableStateOf<List<Reminder>>(emptyList()) }
    var plants by remember { mutableStateOf<Map<Long, UserPlant>>(emptyMap()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(changes) {
        reminders = repo.reminders()
        plants = repo.plants().associateBy { it.id }
        loaded = true
    }

    PcBackground {
        Column(Modifier.fillMaxSize()) {
            PcHeader("Напоминания", onBack)
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    // Кнопка «+ Новое напоминание», как на схеме.
                    PcCard(
                        onClick = { if (plants.isEmpty()) onAddPlant() else onOpenReminder(0) },
                        fill = ButtonFill,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Tan),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(painterResource(R.drawable.ic_plus), contentDescription = null, tint = CreamBackground, modifier = Modifier.size(22.dp))
                            }
                            Text(
                                if (plants.isEmpty() && loaded) "Сначала добавьте растение" else "Новое напоминание",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextBrown,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
                if (loaded && reminders.isEmpty()) {
                    item {
                        Text(
                            "Напоминаний пока нет. Их удобно создавать сразу при добавлении растения.",
                            style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
                items(reminders, key = { it.id }) { r ->
                    val plant = plants[r.plantId]
                    PcCard(onClick = { onOpenReminder(r.id) }, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    plant?.displayName ?: "Растение",
                                    style = MaterialTheme.typography.titleMedium, color = TextBrown,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${r.type.title} раз в ${r.intervalDays} дн. в ${"%02d:%02d".format(r.hour, r.minute)}",
                                    style = MaterialTheme.typography.bodySmall, color = TextBrownSoft,
                                )
                                if (r.enabled) {
                                    Text("Следующее: ${formatDate(r.nextAt)}", style = MaterialTheme.typography.bodySmall, color = LeafGreen)
                                }
                            }
                            Switch(
                                checked = r.enabled,
                                onCheckedChange = { on ->
                                    scope.launch {
                                        val updated = r.copy(
                                            enabled = on,
                                            nextAt = if (on) ReminderScheduler.advance(r) else r.nextAt,
                                        )
                                        repo.saveReminder(updated)
                                        ReminderScheduler.schedule(context, updated)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CreamBackground,
                                    checkedTrackColor = LeafGreen,
                                    uncheckedThumbColor = Tan,
                                    uncheckedTrackColor = ButtonFill,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * SCR-05a. Создание и изменение напоминания: растение, что делать, как часто и во сколько.
 * @param reminderId 0 для нового напоминания
 * @param presetPlantId растение, выбранное заранее (если открыли из карточки растения)
 */
@Composable
fun ReminderEditScreen(reminderId: Long, presetPlantId: Long?, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { PlantRepository.get(context) }
    val catalog = remember { PlantCatalog.get(context) }
    val scope = rememberCoroutineScope()
    val askNotifications = rememberNotificationPermission()

    var plants by remember { mutableStateOf<List<UserPlant>>(emptyList()) }
    var existing by remember { mutableStateOf<Reminder?>(null) }
    var plantId by remember { mutableStateOf(presetPlantId) }
    var type by remember { mutableStateOf(ReminderType.WATER) }
    var interval by remember { mutableIntStateOf(7) }
    var hour by remember { mutableIntStateOf(10) }
    var minute by remember { mutableIntStateOf(0) }
    var enabled by remember { mutableStateOf(true) }
    var intervalTouched by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        plants = repo.plants()
        if (reminderId != 0L) {
            repo.reminder(reminderId)?.let { r ->
                existing = r
                plantId = r.plantId
                type = r.type
                interval = r.intervalDays
                hour = r.hour
                minute = r.minute
                enabled = r.enabled
                intervalTouched = true
            }
        }
    }

    // Для полива подставляем частоту из базы, пока пользователь не менял её сам.
    LaunchedEffect(plantId, type, plants) {
        if (intervalTouched) return@LaunchedEffect
        val plant = plants.firstOrNull { it.id == plantId } ?: return@LaunchedEffect
        interval = when (type) {
            ReminderType.WATER -> plant.waterDays(catalog.get(plant.catalogId))
            ReminderType.SPRAY -> 3
            ReminderType.FERTILIZE -> 14
            ReminderType.REPOT -> 365
        }
    }

    fun save() {
        val pid = plantId ?: return
        askNotifications { granted ->
            scope.launch {
                val base = existing
                val sameSchedule = base != null && base.intervalDays == interval && base.hour == hour && base.minute == minute
                val lastWatered = plants.firstOrNull { it.id == pid }?.lastWateredAt
                val nextAt = when {
                    sameSchedule && base!!.nextAt > System.currentTimeMillis() -> base.nextAt
                    type == ReminderType.WATER -> ReminderScheduler.firstAt(interval, hour, minute, lastWatered)
                    else -> ReminderScheduler.nextAtTime(hour, minute)
                }
                val r = Reminder(
                    id = base?.id ?: 0,
                    plantId = pid,
                    type = type,
                    intervalDays = interval,
                    hour = hour,
                    minute = minute,
                    enabled = enabled,
                    nextAt = nextAt,
                )
                val id = repo.saveReminder(r)
                ReminderScheduler.schedule(context, r.copy(id = id))
                if (!granted) {
                    Toast.makeText(context, "Уведомления выключены: напоминание сохранено, но не придёт", Toast.LENGTH_LONG).show()
                }
                onBack()
            }
        }
    }

    PcBackground {
        Column(Modifier.fillMaxSize()) {
            PcHeader(if (reminderId == 0L) "Новое напоминание" else "Напоминание", onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                SectionTitle("Растение")
                if (plants.isEmpty()) {
                    Text("В библиотеке нет растений.", style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
                }
                plants.forEach { p ->
                    val selected = p.id == plantId
                    Text(
                        p.displayName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextBrown,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Tan else ButtonFill.copy(alpha = 0.6f))
                            .clickable { plantId = p.id }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }

                SectionTitle("Что сделать")
                PcChips(ReminderType.entries, type, { it.title }) {
                    if (it != type) intervalTouched = false
                    type = it
                }

                SectionTitle("Как часто")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PcButton("−", { interval = (interval - 1).coerceAtLeast(1); intervalTouched = true })
                    Text("раз в $interval дн.", style = MaterialTheme.typography.titleMedium, color = TextBrown)
                    PcButton("+", { interval = (interval + 1).coerceAtMost(365); intervalTouched = true })
                }

                SectionTitle("Во сколько")
                PcButton(
                    "%02d:%02d".format(hour, minute),
                    {
                        TimePickerDialog(context, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                    },
                )

                VSpace(12)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Включено", style = MaterialTheme.typography.titleMedium, color = TextBrown, modifier = Modifier.weight(1f))
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CreamBackground,
                            checkedTrackColor = LeafGreen,
                            uncheckedThumbColor = Tan,
                            uncheckedTrackColor = ButtonFill,
                        ),
                    )
                }

                if (existing != null) {
                    VSpace(16)
                    Text(
                        "Удалить напоминание",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Danger,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { confirmDelete = true }.padding(8.dp),
                    )
                }
                VSpace(20)
            }
            PcButton(
                "Сохранить",
                ::save,
                Modifier.fillMaxWidth().padding(20.dp),
                enabled = plantId != null,
                large = true,
            )
        }

        if (confirmDelete) {
            PcDialog(
                title = "Удалить напоминание?",
                confirm = "Удалить",
                dismiss = "Отмена",
                onConfirm = {
                    confirmDelete = false
                    scope.launch {
                        ReminderScheduler.cancel(context, reminderId)
                        repo.deleteReminder(reminderId)
                        onBack()
                    }
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }
}
