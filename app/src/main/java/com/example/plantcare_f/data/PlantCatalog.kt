package com.example.plantcare_f.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Встроенная база растений. Читается один раз из assets/plants.json.
 * Чтобы добавить растение, достаточно дописать объект в этот файл.
 */
class PlantCatalog(val plants: List<CatalogPlant>) {

    private val byId = plants.associateBy { it.id }

    fun get(id: String?): CatalogPlant? = id?.let { byId[it] }

    /**
     * Поиск по русскому, английскому и латинскому названию без учёта регистра и «ё».
     * Сначала идут растения, у которых название начинается с запроса.
     */
    fun search(query: String, limit: Int = 8): List<CatalogPlant> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        return plants
            .mapNotNull { p ->
                val names = listOf(p.nameRu, p.nameEn, p.latin).map(::normalize)
                when {
                    names.any { it.startsWith(q) } -> p to 0
                    names.any { n -> n.split(' ', '-').any { it.startsWith(q) } } -> p to 1
                    names.any { it.contains(q) } -> p to 2
                    else -> null
                }
            }
            .sortedWith(compareBy({ it.second }, { it.first.nameRu }))
            .take(limit)
            .map { it.first }
    }

    /** Точное совпадение с названием (если пользователь ввёл имя полностью, не выбрав из списка). */
    fun findExact(query: String): CatalogPlant? {
        val q = normalize(query)
        return plants.firstOrNull { p ->
            listOf(p.nameRu, p.nameEn, p.latin).any { normalize(it) == q }
        }
    }

    companion object {
        @Volatile
        private var instance: PlantCatalog? = null

        fun get(context: Context): PlantCatalog =
            instance ?: synchronized(this) {
                instance ?: load(context.applicationContext).also { instance = it }
            }

        private fun load(context: Context): PlantCatalog {
            val text = context.assets.open("plants.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONArray(text)
            val list = (0 until array.length()).map { parse(array.getJSONObject(it)) }
            return PlantCatalog(list)
        }

        private fun parse(o: JSONObject): CatalogPlant {
            val lightArray = o.getJSONArray("light")
            val light = (0 until lightArray.length()).mapNotNull { LightLevel.fromKey(lightArray.getString(it)) }
            return CatalogPlant(
                id = o.getString("id"),
                nameRu = o.getString("nameRu"),
                nameEn = o.getString("nameEn"),
                latin = o.optString("latin"),
                description = o.optString("description"),
                light = light,
                lightNote = o.optString("lightNote"),
                waterSummerDays = o.getInt("waterSummerDays"),
                waterWinterDays = o.getInt("waterWinterDays"),
                wateringNote = o.optString("wateringNote"),
                humidity = o.optString("humidity"),
                temperature = o.optString("temperature"),
                soil = o.optString("soil"),
                fertilizing = o.optString("fertilizing"),
                repotting = o.optString("repotting"),
                toxicity = o.optString("toxicity"),
                image = if (o.isNull("image")) null else o.optString("image").ifBlank { null },
            )
        }

        private fun normalize(s: String): String =
            s.trim().lowercase().replace('ё', 'е').replace(Regex("\\s+"), " ")
    }
}
