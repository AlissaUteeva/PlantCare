package com.example.plantcare_f.data

import android.content.Context

/** Мелкие настройки, которые не нужно хранить в базе. */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("plantcare_settings", Context.MODE_PRIVATE)

    /** Полушарие, если геолокация недоступна. По умолчанию Северное. */
    var southernHemisphere: Boolean
        get() = prefs.getBoolean("southern", false)
        set(value) = prefs.edit().putBoolean("southern", value).apply()

    /** Последние известные координаты, чтобы не спрашивать местоположение каждый раз. */
    var lastLatitude: Double?
        get() = if (prefs.contains("lat")) prefs.getFloat("lat", 0f).toDouble() else null
        set(value) {
            prefs.edit().apply { if (value == null) remove("lat") else putFloat("lat", value.toFloat()) }.apply()
        }

    var lastLongitude: Double?
        get() = if (prefs.contains("lon")) prefs.getFloat("lon", 0f).toDouble() else null
        set(value) {
            prefs.edit().apply { if (value == null) remove("lon") else putFloat("lon", value.toFloat()) }.apply()
        }

    /** Спрашивали ли уже доступ к геолокации (чтобы не надоедать). */
    var locationAsked: Boolean
        get() = prefs.getBoolean("location_asked", false)
        set(value) = prefs.edit().putBoolean("location_asked", value).apply()
}
