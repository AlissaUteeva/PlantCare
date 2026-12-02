package com.example.plantcare_f.data

import java.util.Calendar

/** Сколько света нужно растению. Те же категории выдаёт Компас для окна. */
enum class LightLevel(val title: String, val hint: String) {
    DIRECT("Прямое солнце", "несколько часов прямых лучей"),
    BRIGHT("Яркий рассеянный", "много света, но без полуденного солнца"),
    PARTIAL("Полутень", "мягкий свет, солнце лишь утром или вечером"),
    SHADE("Тень", "мало света, вдали от окна или северное окно");

    companion object {
        fun fromKey(key: String): LightLevel? = entries.firstOrNull { it.name == key }
    }
}

/** Запись из встроенной базы растений (assets/plants.json). */
data class CatalogPlant(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val latin: String,
    val description: String,
    val light: List<LightLevel>,
    val lightNote: String,
    val waterSummerDays: Int,
    val waterWinterDays: Int,
    val wateringNote: String,
    val humidity: String,
    val temperature: String,
    val soil: String,
    val fertilizing: String,
    val repotting: String,
    val toxicity: String,
    /** Имя картинки в assets/plants/ (например "monstera.webp"). Пока у всех null. */
    val image: String?,
)

/** Растение пользователя в Библиотеке. */
data class UserPlant(
    val id: Long = 0,
    /** id из базы или null, если растение добавлено вручную. */
    val catalogId: String?,
    /** Название (из базы на русском или введённое вручную). */
    val name: String,
    /** Своё имя или место: «Кухня», «Фикус у мамы». Необязательно. */
    val nickname: String = "",
    val notes: String = "",
    /** Для растений, добавленных вручную. Для растений из базы берётся из каталога. */
    val customWaterDays: Int? = null,
    val customLight: LightLevel? = null,
    val lastWateredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val displayName: String get() = if (nickname.isBlank()) name else "$name · $nickname"
}

enum class ReminderType(val title: String, val verb: String) {
    WATER("Полив", "Пора полить"),
    FERTILIZE("Подкормка", "Пора подкормить"),
    SPRAY("Опрыскивание", "Пора опрыскать"),
    REPOT("Пересадка", "Пора пересадить");

    companion object {
        fun fromKey(key: String): ReminderType = entries.firstOrNull { it.name == key } ?: WATER
    }
}

data class Reminder(
    val id: Long = 0,
    val plantId: Long,
    val type: ReminderType = ReminderType.WATER,
    val intervalDays: Int,
    val hour: Int = 10,
    val minute: Int = 0,
    val enabled: Boolean = true,
    /** Когда сработает в следующий раз (миллисекунды). */
    val nextAt: Long,
)

/** Сохранённое окно из Компаса. */
data class SavedWindow(
    val id: Long = 0,
    val name: String,
    val azimuth: Float,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Апрель–сентябрь считаем «летом», остальное «зимой» (для Северного полушария). */
fun isSummerSeason(now: Calendar = Calendar.getInstance()): Boolean =
    now.get(Calendar.MONTH) in Calendar.APRIL..Calendar.SEPTEMBER

fun CatalogPlant.currentWaterDays(): Int =
    if (isSummerSeason()) waterSummerDays else waterWinterDays

/** Частота полива растения пользователя с учётом сезона. */
fun UserPlant.waterDays(catalog: CatalogPlant?): Int =
    customWaterDays ?: catalog?.currentWaterDays() ?: 7

fun UserPlant.lightLevels(catalog: CatalogPlant?): List<LightLevel> =
    catalog?.light ?: listOfNotNull(customLight)
