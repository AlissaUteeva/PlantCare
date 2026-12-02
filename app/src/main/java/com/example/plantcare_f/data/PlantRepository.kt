package com.example.plantcare_f.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Данные пользователя: его растения, напоминания и сохранённые окна.
 * Хранятся в обычной SQLite на телефоне, интернет не нужен.
 *
 * [changes] увеличивается после каждой записи: экраны подписаны на него и перечитывают данные.
 */
class PlantRepository private constructor(context: Context) {

    private val helper = DbHelper(context.applicationContext)
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes.asStateFlow()

    private fun notifyChanged() {
        _changes.value = _changes.value + 1
    }

    // ---------- Растения ----------

    suspend fun plants(): List<UserPlant> = io {
        helper.readableDatabase.query("plants", null, null, null, null, null, "created_at DESC")
            .use { c -> c.map { it.toPlant() } }
    }

    suspend fun plant(id: Long): UserPlant? = io {
        helper.readableDatabase.query("plants", null, "id = ?", arrayOf(id.toString()), null, null, null)
            .use { c -> c.map { it.toPlant() }.firstOrNull() }
    }

    suspend fun addPlant(plant: UserPlant): Long = io {
        helper.writableDatabase.insert("plants", null, plant.toValues())
    }.also { notifyChanged() }

    suspend fun updatePlant(plant: UserPlant) {
        io {
            helper.writableDatabase.update("plants", plant.toValues(), "id = ?", arrayOf(plant.id.toString()))
        }
        notifyChanged()
    }

    /** Удаляет растение вместе с его напоминаниями. Возвращает id удалённых напоминаний, чтобы отменить их будильники. */
    suspend fun deletePlant(id: Long): List<Long> {
        val reminderIds = io {
            val db = helper.writableDatabase
            val ids = db.query("reminders", arrayOf("id"), "plant_id = ?", arrayOf(id.toString()), null, null, null)
                .use { c -> c.map { it.getLong(0) } }
            db.delete("reminders", "plant_id = ?", arrayOf(id.toString()))
            db.delete("plants", "id = ?", arrayOf(id.toString()))
            ids
        }
        notifyChanged()
        return reminderIds
    }

    suspend fun markWatered(plantId: Long, at: Long = System.currentTimeMillis()) {
        io {
            val v = ContentValues().apply { put("last_watered_at", at) }
            helper.writableDatabase.update("plants", v, "id = ?", arrayOf(plantId.toString()))
        }
        notifyChanged()
    }

    // ---------- Напоминания ----------

    suspend fun reminders(): List<Reminder> = io {
        helper.readableDatabase.query("reminders", null, null, null, null, null, "next_at ASC")
            .use { c -> c.map { it.toReminder() } }
    }

    suspend fun reminder(id: Long): Reminder? = io {
        helper.readableDatabase.query("reminders", null, "id = ?", arrayOf(id.toString()), null, null, null)
            .use { c -> c.map { it.toReminder() }.firstOrNull() }
    }

    suspend fun remindersForPlant(plantId: Long): List<Reminder> = io {
        helper.readableDatabase.query("reminders", null, "plant_id = ?", arrayOf(plantId.toString()), null, null, "next_at ASC")
            .use { c -> c.map { it.toReminder() } }
    }

    /** Добавляет или обновляет напоминание (по id). Возвращает id. */
    suspend fun saveReminder(r: Reminder): Long = io {
        val db = helper.writableDatabase
        if (r.id == 0L) db.insert("reminders", null, r.toValues())
        else {
            db.update("reminders", r.toValues(), "id = ?", arrayOf(r.id.toString()))
            r.id
        }
    }.also { notifyChanged() }

    suspend fun deleteReminder(id: Long) {
        io { helper.writableDatabase.delete("reminders", "id = ?", arrayOf(id.toString())) }
        notifyChanged()
    }

    // ---------- Окна ----------

    suspend fun windows(): List<SavedWindow> = io {
        helper.readableDatabase.query("windows", null, null, null, null, null, "created_at DESC")
            .use { c ->
                c.map {
                    SavedWindow(
                        id = it.getLong(it.getColumnIndexOrThrow("id")),
                        name = it.getString(it.getColumnIndexOrThrow("name")),
                        azimuth = it.getFloat(it.getColumnIndexOrThrow("azimuth")),
                        createdAt = it.getLong(it.getColumnIndexOrThrow("created_at")),
                    )
                }
            }
    }

    suspend fun addWindow(w: SavedWindow): Long = io {
        val v = ContentValues().apply {
            put("name", w.name)
            put("azimuth", w.azimuth)
            put("created_at", w.createdAt)
        }
        helper.writableDatabase.insert("windows", null, v)
    }.also { notifyChanged() }

    suspend fun deleteWindow(id: Long) {
        io { helper.writableDatabase.delete("windows", "id = ?", arrayOf(id.toString())) }
        notifyChanged()
    }

    // ---------- Внутреннее ----------

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private inline fun <T> Cursor.map(transform: (Cursor) -> T): List<T> {
        val out = ArrayList<T>(count)
        while (moveToNext()) out += transform(this)
        return out
    }

    private fun Cursor.longOrNull(column: String): Long? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getLong(i)
    }

    private fun Cursor.intOrNull(column: String): Int? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getInt(i)
    }

    private fun Cursor.str(column: String): String? {
        val i = getColumnIndexOrThrow(column)
        return if (isNull(i)) null else getString(i)
    }

    private fun Cursor.toPlant() = UserPlant(
        id = getLong(getColumnIndexOrThrow("id")),
        catalogId = str("catalog_id"),
        name = str("name").orEmpty(),
        nickname = str("nickname").orEmpty(),
        notes = str("notes").orEmpty(),
        customWaterDays = intOrNull("custom_water_days"),
        customLight = str("custom_light")?.let { LightLevel.fromKey(it) },
        lastWateredAt = longOrNull("last_watered_at"),
        createdAt = getLong(getColumnIndexOrThrow("created_at")),
    )

    private fun UserPlant.toValues() = ContentValues().apply {
        put("catalog_id", catalogId)
        put("name", name)
        put("nickname", nickname)
        put("notes", notes)
        if (customWaterDays != null) put("custom_water_days", customWaterDays) else putNull("custom_water_days")
        put("custom_light", customLight?.name)
        if (lastWateredAt != null) put("last_watered_at", lastWateredAt) else putNull("last_watered_at")
        put("created_at", createdAt)
    }

    private fun Cursor.toReminder() = Reminder(
        id = getLong(getColumnIndexOrThrow("id")),
        plantId = getLong(getColumnIndexOrThrow("plant_id")),
        type = ReminderType.fromKey(str("type").orEmpty()),
        intervalDays = getInt(getColumnIndexOrThrow("interval_days")),
        hour = getInt(getColumnIndexOrThrow("hour")),
        minute = getInt(getColumnIndexOrThrow("minute")),
        enabled = getInt(getColumnIndexOrThrow("enabled")) == 1,
        nextAt = getLong(getColumnIndexOrThrow("next_at")),
    )

    private fun Reminder.toValues() = ContentValues().apply {
        put("plant_id", plantId)
        put("type", type.name)
        put("interval_days", intervalDays)
        put("hour", hour)
        put("minute", minute)
        put("enabled", if (enabled) 1 else 0)
        put("next_at", nextAt)
    }

    private class DbHelper(context: Context) : SQLiteOpenHelper(context, "plantcare.db", null, 1) {
        override fun onConfigure(db: SQLiteDatabase) {
            db.setForeignKeyConstraintsEnabled(true)
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE plants (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    catalog_id TEXT,
                    name TEXT NOT NULL,
                    nickname TEXT NOT NULL DEFAULT '',
                    notes TEXT NOT NULL DEFAULT '',
                    custom_water_days INTEGER,
                    custom_light TEXT,
                    last_watered_at INTEGER,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE reminders (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    plant_id INTEGER NOT NULL REFERENCES plants(id) ON DELETE CASCADE,
                    type TEXT NOT NULL,
                    interval_days INTEGER NOT NULL,
                    hour INTEGER NOT NULL,
                    minute INTEGER NOT NULL,
                    enabled INTEGER NOT NULL DEFAULT 1,
                    next_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE windows (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    azimuth REAL NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // Миграции появятся, когда изменится схема. Сейчас версия одна.
        }
    }

    companion object {
        @Volatile
        private var instance: PlantRepository? = null

        fun get(context: Context): PlantRepository =
            instance ?: synchronized(this) {
                instance ?: PlantRepository(context).also { instance = it }
            }
    }
}
