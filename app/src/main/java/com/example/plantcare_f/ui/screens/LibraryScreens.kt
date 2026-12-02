package com.example.plantcare_f.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.plantcare_f.data.CatalogPlant
import com.example.plantcare_f.data.PlantCatalog
import com.example.plantcare_f.data.PlantRepository
import com.example.plantcare_f.data.Reminder
import com.example.plantcare_f.data.UserPlant
import com.example.plantcare_f.data.lightLevels
import com.example.plantcare_f.data.waterDays
import com.example.plantcare_f.reminders.ReminderScheduler
import com.example.plantcare_f.ui.components.InfoRow
import com.example.plantcare_f.ui.components.PcBackground
import com.example.plantcare_f.ui.components.PcButton
import com.example.plantcare_f.ui.components.PcCard
import com.example.plantcare_f.ui.components.PcDialog
import com.example.plantcare_f.ui.components.PcHeader
import com.example.plantcare_f.ui.components.PcTextField
import com.example.plantcare_f.ui.components.PlantPhoto
import com.example.plantcare_f.ui.components.SectionTitle
import com.example.plantcare_f.ui.components.VSpace
import com.example.plantcare_f.ui.theme.CardFill
import com.example.plantcare_f.ui.theme.TanDark
import com.example.plantcare_f.ui.theme.TextBrown
import com.example.plantcare_f.ui.theme.TextBrownSoft
import com.example.plantcare_f.ui.theme.TrashFill
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** SCR-03. Библиотека: все растения пользователя. */
@Composable
fun LibraryScreen(onBack: () -> Unit, onOpenPlant: (Long) -> Unit, onAdd: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { PlantRepository.get(context) }
    val catalog = remember { PlantCatalog.get(context) }
    val changes by repo.changes.collectAsState()
    var plants by remember { mutableStateOf<List<UserPlant>?>(null) }
    LaunchedEffect(changes) { plants = repo.plants() }

    PcBackground {
        Column(Modifier.fillMaxSize()) {
            PcHeader("Библиотека", onBack)
            val list = plants
            when {
                list == null -> Unit
                list.isEmpty() -> EmptyLibrary(onAdd)
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(list, key = { it.id }) { plant ->
                        PlantRow(plant, catalog.get(plant.catalogId)) { onOpenPlant(plant.id) }
                    }
                    item {
                        PcButton("+ Добавить растение", onAdd, Modifier.fillMaxWidth().padding(top = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibrary(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VSpace(40)
        PlantPhoto(88)
        VSpace(16)
        Text("Здесь пока пусто", style = MaterialTheme.typography.titleLarge, color = TextBrown)
        VSpace(6)
        Text(
            "Добавьте первое растение, и здесь появится его карточка с советами по уходу.",
            style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft,
        )
        VSpace(20)
        PcButton("Добавить растение", onAdd, Modifier.fillMaxWidth())
    }
}

@Composable
private fun PlantRow(plant: UserPlant, catalog: CatalogPlant?, onClick: () -> Unit) {
    PcCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlantPhoto(52, image = catalog?.image)
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(plant.displayName, style = MaterialTheme.typography.titleMedium, color = TextBrown, maxLines = 1, overflow = TextOverflow.Ellipsis)
                HorizontalDivider(color = TanDark.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 3.dp))
                val second = plant.notes.ifBlank { "Полив раз в ${plant.waterDays(catalog)} дн." }
                Text(second, style = MaterialTheme.typography.bodySmall, color = TextBrownSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private val dateFormat get() = SimpleDateFormat("d MMMM, HH:mm", Locale.forLanguageTag("ru"))

fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

fun daysAgo(millis: Long): String {
    val days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - millis)
    return when (days) {
        0L -> "сегодня"
        1L -> "вчера"
        else -> "$days дн. назад"
    }
}

/** SCR-03a. Карточка растения: уход, заметки, напоминания, удаление. */
@Composable
fun PlantDetailScreen(plantId: Long, onBack: () -> Unit, onOpenReminder: (id: Long, plantId: Long) -> Unit) {
    val context = LocalContext.current
    val repo = remember { PlantRepository.get(context) }
    val catalogAll = remember { PlantCatalog.get(context) }
    val scope = rememberCoroutineScope()
    val changes by repo.changes.collectAsState()

    var plant by remember { mutableStateOf<UserPlant?>(null) }
    var reminders by remember { mutableStateOf<List<Reminder>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }

    LaunchedEffect(changes) {
        plant = repo.plant(plantId)
        reminders = repo.remindersForPlant(plantId)
        loaded = true
    }

    PcBackground {
        Column(Modifier.fillMaxSize()) {
            PcHeader("Библиотека", onBack)
            val p = plant
            if (p == null) {
                if (loaded) Text("Растение не найдено", Modifier.padding(24.dp), color = TextBrownSoft)
            } else {
            val info = catalogAll.get(p.catalogId)

            Box(Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                ) {
                    VSpace(6)
                    PcCard(fill = CardFill, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlantPhoto(64, image = info?.image)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(p.name, style = MaterialTheme.typography.titleLarge, color = TextBrown)
                                if (p.nickname.isNotBlank()) Text(p.nickname, style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
                                if (info != null) Text("${info.nameEn} · ${info.latin}", style = MaterialTheme.typography.bodySmall, color = TextBrownSoft)
                            }
                        }
                        HorizontalDivider(color = TanDark.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 10.dp))

                        val water = if (info != null)
                            "Летом раз в ${info.waterSummerDays} дн., зимой раз в ${info.waterWinterDays} дн.\n${info.wateringNote}"
                        else "Раз в ${p.waterDays(null)} дн."
                        InfoRow("Частота полива:", water)
                        InfoRow(
                            "Необходимость в солнечной стороне:",
                            p.lightLevels(info).joinToString(", ") { it.title.lowercase() } +
                                (info?.lightNote?.let { "\n$it" } ?: ""),
                        )
                        if (info != null) {
                            InfoRow("Описание:", info.description)
                            InfoRow("Влажность:", info.humidity)
                            InfoRow("Температура:", info.temperature)
                            InfoRow("Грунт:", info.soil)
                            InfoRow("Подкормка:", info.fertilizing)
                            InfoRow("Пересадка:", info.repotting)
                            InfoRow("Токсичность:", info.toxicity)
                        }
                    }

                    VSpace(12)
                    PcCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle("Полив")
                        Text(
                            p.lastWateredAt?.let { "Последний раз: ${daysAgo(it)}" } ?: "Ещё не отмечали",
                            style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft,
                        )
                        VSpace(8)
                        PcButton("Полито сегодня", { scope.launch { repo.markWatered(p.id) } }, Modifier.fillMaxWidth())
                    }

                    VSpace(12)
                    PcCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionTitle("Заметки", Modifier.weight(1f))
                            Text(
                                "Изменить",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TanDark,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { editing = true }.padding(6.dp),
                            )
                        }
                        Text(p.notes.ifBlank { "Заметок пока нет" }, style = MaterialTheme.typography.bodyLarge, color = if (p.notes.isBlank()) TextBrownSoft else TextBrown)
                    }

                    VSpace(12)
                    PcCard(modifier = Modifier.fillMaxWidth()) {
                        SectionTitle("Напоминания")
                        if (reminders.isEmpty()) {
                            Text("Напоминаний нет", style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
                        }
                        reminders.forEach { r ->
                            Text(
                                "${r.type.title}: раз в ${r.intervalDays} дн., следующее ${formatDate(r.nextAt)}" + if (!r.enabled) " (выкл.)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextBrown,
                                modifier = Modifier.fillMaxWidth().clickable { onOpenReminder(r.id, p.id) }.padding(vertical = 6.dp),
                            )
                        }
                        VSpace(6)
                        PcButton("+ Напоминание", { onOpenReminder(0, p.id) }, Modifier.fillMaxWidth())
                    }
                    VSpace(90)
                }

                // Кнопка удаления справа внизу, как на схеме.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(18.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(TrashFill)
                        .clickable { confirmDelete = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_trash), contentDescription = "Удалить растение", tint = TextBrown, modifier = Modifier.size(28.dp))
                }
            }

            if (confirmDelete) {
                PcDialog(
                    title = "Удалить растение?",
                    text = "«${p.displayName}» и его напоминания будут удалены.",
                    confirm = "Удалить",
                    dismiss = "Отмена",
                    onConfirm = {
                        confirmDelete = false
                        scope.launch {
                            val ids = repo.deletePlant(p.id)
                            ids.forEach { ReminderScheduler.cancel(context, it) }
                            onBack()
                        }
                    },
                    onDismiss = { confirmDelete = false },
                )
            }

            if (editing) {
                var nick by remember { mutableStateOf(p.nickname) }
                var notes by remember { mutableStateOf(p.notes) }
                PcDialog(
                    title = "Изменить",
                    confirm = "Сохранить",
                    dismiss = "Отмена",
                    onConfirm = {
                        editing = false
                        scope.launch { repo.updatePlant(p.copy(nickname = nick.trim(), notes = notes.trim())) }
                    },
                    onDismiss = { editing = false },
                    content = {
                        Column {
                            PcTextField("Своё имя или место:", nick, { nick = it }, "Например: кухня")
                            VSpace(10)
                            PcTextField("Заметки:", notes, { notes = it }, "Введите заметку...", singleLine = false)
                        }
                    },
                )
            }
            }
        }
    }
}

