package com.example.plantcare_f.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.plantcare_f.data.CatalogPlant
import com.example.plantcare_f.data.LightLevel
import com.example.plantcare_f.data.PlantCatalog
import com.example.plantcare_f.data.PlantRepository
import com.example.plantcare_f.data.Reminder
import com.example.plantcare_f.data.ReminderType
import com.example.plantcare_f.data.UserPlant
import com.example.plantcare_f.data.currentWaterDays
import com.example.plantcare_f.reminders.ReminderScheduler
import com.example.plantcare_f.ui.components.PcBackground
import com.example.plantcare_f.ui.components.PcButton
import com.example.plantcare_f.ui.components.PcCard
import com.example.plantcare_f.ui.components.PcChips
import com.example.plantcare_f.ui.components.PcDialog
import com.example.plantcare_f.ui.components.PcHeader
import com.example.plantcare_f.ui.components.PcTextField
import com.example.plantcare_f.ui.components.VSpace
import com.example.plantcare_f.ui.rememberNotificationPermission
import com.example.plantcare_f.ui.theme.CardFill
import com.example.plantcare_f.ui.theme.TextBrown
import com.example.plantcare_f.ui.theme.TextBrownSoft
import kotlinx.coroutines.launch

/* SCR-02. Добавление растения.*/
@Composable
fun AddPlantScreen(onBack: () -> Unit, onAdded: () -> Unit) {
    val context = LocalContext.current
    val catalog = remember { PlantCatalog.get(context) }
    val repo = remember { PlantRepository.get(context) }
    val scope = rememberCoroutineScope()
    val askNotifications = rememberNotificationPermission()

    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var nickname by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var customMode by rememberSaveable { mutableStateOf(false) }
    var customDays by rememberSaveable { mutableStateOf("7") }
    var customLight by rememberSaveable { mutableStateOf<LightLevel?>(null) }
    var savedPlant by remember { mutableStateOf<Pair<Long, Int>?>(null) } // id растения и дни полива
    var saving by remember { mutableStateOf(false) }

    val selected: CatalogPlant? = catalog.get(selectedId) ?: catalog.findExact(query).takeIf { !customMode }
    val suggestions = if (selected == null && !customMode) catalog.search(query) else emptyList()
    val customDaysInt = customDays.toIntOrNull()?.takeIf { it in 1..90 }

    val canSave = !saving && when {
        customMode -> query.isNotBlank() && customDaysInt != null && customLight != null
        else -> selected != null
    }

    fun save() {
        saving = true
        scope.launch {
            val plant = if (customMode) {
                UserPlant(
                    catalogId = null,
                    name = query.trim(),
                    nickname = nickname.trim(),
                    notes = notes.trim(),
                    customWaterDays = customDaysInt,
                    customLight = customLight,
                )
            } else {
                val p = selected!!
                UserPlant(catalogId = p.id, name = p.nameRu, nickname = nickname.trim(), notes = notes.trim())
            }
            val id = repo.addPlant(plant)
            val days = if (customMode) customDaysInt ?: 7 else selected!!.currentWaterDays()
            savedPlant = id to days
            saving = false
        }
    }

    PcBackground {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            PcHeader("Добавление растения", onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                VSpace(8)
                PcTextField(
                    label = "Название:",
                    value = query,
                    onValueChange = {
                        query = it
                        if (selectedId != null && catalog.get(selectedId)?.nameRu != it) selectedId = null
                    },
                    placeholder = "Введите название...",
                )

                // Выпадающий список совпадений из базы.
                if (suggestions.isNotEmpty()) {
                    VSpace(6)
                    PcCard(fill = CardFill.copy(alpha = 0.55f)) {
                        suggestions.forEach { p ->
                            PcButton(
                                text = "${p.nameRu} · ${p.nameEn}",
                                onClick = {
                                    selectedId = p.id
                                    query = p.nameRu
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                fill = CardFill.copy(alpha = 0f),
                            )
                        }
                    }
                }

                // Растения нет в базе: предлагаем добавить своё.
                if (query.isNotBlank() && suggestions.isEmpty() && selected == null && !customMode) {
                    VSpace(10)
                    Text("В базе такого растения нет.", style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
                    VSpace(6)
                    PcButton("Добавить своё растение", { customMode = true }, Modifier.fillMaxWidth())
                }

                if (customMode) {
                    VSpace(14)
                    PcCard {
                        Text("Своё растение", style = MaterialTheme.typography.titleMedium, color = TextBrown)
                        VSpace(8)
                        PcTextField(
                            label = "Поливать раз в (дней):",
                            value = customDays,
                            onValueChange = { v -> customDays = v.filter { it.isDigit() }.take(2) },
                            placeholder = "7",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        VSpace(10)
                        Text("Сколько света нужно:", style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
                        VSpace(6)
                        PcChips(LightLevel.entries, customLight, { it.title }) { customLight = it }
                        VSpace(10)
                        PcButton("Искать в базе", { customMode = false; customLight = null }, Modifier.fillMaxWidth())
                    }
                }

                // Короткая справка о выбранном растении.
                if (selected != null && !customMode) {
                    VSpace(12)
                    PcCard {
                        Text("${selected.nameRu} · ${selected.nameEn}", style = MaterialTheme.typography.titleMedium, color = TextBrown)
                        Text(selected.latin, style = MaterialTheme.typography.bodySmall, color = TextBrownSoft)
                        VSpace(6)
                        Text(
                            "Полив: летом раз в ${selected.waterSummerDays} дн., зимой раз в ${selected.waterWinterDays} дн.",
                            style = MaterialTheme.typography.bodyMedium, color = TextBrown,
                        )
                        Text(
                            "Свет: " + selected.light.joinToString(", ") { it.title.lowercase() },
                            style = MaterialTheme.typography.bodyMedium, color = TextBrown,
                        )
                    }
                }

                VSpace(16)
                PcTextField(
                    label = "Своё имя или место (необязательно):",
                    value = nickname,
                    onValueChange = { nickname = it },
                    placeholder = "Например: кухня, у мамы...",
                )
                VSpace(14)
                PcTextField(
                    label = "Заметки:",
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = "Введите заметку...",
                    singleLine = false,
                )
                VSpace(24)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PcButton(
                    text = "Добавить растение",
                    onClick = ::save,
                    enabled = canSave,
                    large = true,
                    modifier = Modifier.fillMaxWidth(0.75f),
                )
            }
        }

        savedPlant?.let { (plantId, days) ->
            PcDialog(
                title = "Растение добавлено!",
                text = "Напоминать о поливе раз в $days дн. в 10:00?",
                confirm = "Да, напоминать",
                dismiss = "Не сейчас",
                onConfirm = {
                    askNotifications { granted ->
                        scope.launch {
                            val reminder = Reminder(
                                plantId = plantId,
                                type = ReminderType.WATER,
                                intervalDays = days,
                                hour = 10,
                                minute = 0,
                                nextAt = ReminderScheduler.firstAt(days, 10, 0, null),
                            )
                            val id = repo.saveReminder(reminder)
                            ReminderScheduler.schedule(context, reminder.copy(id = id))
                            if (!granted) {
                                Toast.makeText(
                                    context,
                                    "Напоминание сохранено, но уведомления выключены в настройках",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                            savedPlant = null
                            onAdded()
                        }
                    }
                },
                onDismiss = {
                    savedPlant = null
                    onAdded()
                },
            )
        }
    }
}
