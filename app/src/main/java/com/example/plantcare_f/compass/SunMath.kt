package com.example.plantcare_f.compass

import com.example.plantcare_f.data.LightLevel
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** 8 сторон света. Азимут: 0° = север, 90° = восток, по часовой стрелке. */
enum class Direction(val title: String, val short: String, val center: Float) {
    N("север", "С", 0f),
    NE("северо-восток", "СВ", 45f),
    E("восток", "В", 90f),
    SE("юго-восток", "ЮВ", 135f),
    S("юг", "Ю", 180f),
    SW("юго-запад", "ЮЗ", 225f),
    W("запад", "З", 270f),
    NW("северо-запад", "СЗ", 315f);

    companion object {
        fun fromAzimuth(azimuth: Float): Direction {
            val a = normalize(azimuth)
            val index = ((a + 22.5f) / 45f).toInt() % 8
            return entries[index]
        }
    }
}

fun normalize(deg: Float): Float = ((deg % 360f) + 360f) % 360f

/** Разница двух азимутов в диапазоне 0..180. */
fun angleDiff(a: Float, b: Float): Float {
    val d = abs(normalize(a) - normalize(b))
    return if (d > 180f) 360f - d else d
}

data class WindowVerdict(
    val direction: Direction,
    val light: LightLevel,
    val explanation: String,
)

/**
 * Сколько солнца получает окно, которое смотрит в сторону [azimuth].
 * В Южном полушарии солнце ходит по северной стороне неба, поэтому всё зеркально.
 */
fun judgeWindow(azimuth: Float, southernHemisphere: Boolean): WindowVerdict {
    val direction = Direction.fromAzimuth(azimuth)
    // Приводим к «северному» случаю: в Южном полушарии меняем север и юг местами.
    val effective = if (southernHemisphere) Direction.fromAzimuth(180f - azimuth) else direction
    val (light, text) = when (effective) {
        Direction.S -> LightLevel.DIRECT to
            "Самое солнечное окно: солнце светит большую часть дня. Летом в полдень может обжигать нежные листья."
        Direction.SE -> LightLevel.DIRECT to
            "Много солнца с утра до обеда. Хорошо подходит почти всем растениям, кроме тенелюбивых."
        Direction.SW -> LightLevel.DIRECT to
            "Солнце после обеда и вечером, самое жаркое время. Нежным растениям нужна лёгкая тюль."
        Direction.E -> LightLevel.BRIGHT to
            "Мягкое утреннее солнце, потом рассеянный свет. Отличное окно для большинства комнатных растений."
        Direction.W -> LightLevel.BRIGHT to
            "Солнце во второй половине дня, ярко и тепло. Летом вечером бывает жарко."
        Direction.NE -> LightLevel.PARTIAL to
            "Немного солнца рано утром, остальное время рассеянный свет. Подходит для полутени."
        Direction.NW -> LightLevel.PARTIAL to
            "Немного вечернего солнца летом, в остальное время рассеянный свет."
        Direction.N -> LightLevel.SHADE to
            "Прямого солнца почти не бывает. Подходит теневыносливым растениям, светолюбивым нужна досветка."
    }
    return WindowVerdict(direction, light, text)
}

/** Подходит ли растение с такими требованиями к свету этому окну. */
fun suits(window: LightLevel, plant: List<LightLevel>): Boolean = window in plant

/** Положение солнца: азимут (0° = север) и высота над горизонтом, в градусах. */
data class SunPosition(val azimuth: Float, val altitude: Float)

/** Формулы NOAA, точность около градуса, интернет не нужен. */
fun sunPosition(latitude: Double, longitude: Double, timeMillis: Long, tz: TimeZone = TimeZone.getDefault()): SunPosition {
    val cal = Calendar.getInstance(tz).apply { timeInMillis = timeMillis }
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val tzHours = tz.getOffset(timeMillis) / 3_600_000.0

    val g = 2 * Math.PI / 365.0 * (dayOfYear - 1 + (hour - 12) / 24.0)
    val eqTime = 229.18 * (0.000075 + 0.001868 * cos(g) - 0.032077 * sin(g) -
        0.014615 * cos(2 * g) - 0.040849 * sin(2 * g))
    val decl = 0.006918 - 0.399912 * cos(g) + 0.070257 * sin(g) - 0.006758 * cos(2 * g) +
        0.000907 * sin(2 * g) - 0.002697 * cos(3 * g) + 0.00148 * sin(3 * g)

    val timeOffset = eqTime + 4 * longitude - 60 * tzHours
    val trueSolarMinutes = hour * 60 + minute + timeOffset
    val hourAngle = Math.toRadians(trueSolarMinutes / 4.0 - 180.0)
    val lat = Math.toRadians(latitude)

    val cosZenith = (sin(lat) * sin(decl) + cos(lat) * cos(decl) * cos(hourAngle)).coerceIn(-1.0, 1.0)
    val zenith = acos(cosZenith)
    val azimuth = Math.toDegrees(atan2(sin(hourAngle), cos(hourAngle) * sin(lat) - tan(decl) * cos(lat))) + 180.0

    return SunPosition(
        azimuth = normalize(azimuth.toFloat()),
        altitude = (90.0 - Math.toDegrees(zenith)).toFloat(),
    )
}

/**
 * Интервал времени сегодня, когда солнце «заглядывает» в окно:
 * выше 5° над горизонтом и не дальше 70° от направления окна.
 * Возвращает пару (начало, конец) в миллисекундах или null, если солнца в окне сегодня нет.
 */
fun sunInWindowToday(latitude: Double, longitude: Double, windowAzimuth: Float): Pair<Long, Long>? {
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val step = 10 * 60_000L
    var first: Long? = null
    var last: Long? = null
    var t = start
    while (t < start + 24 * 3_600_000L) {
        val sun = sunPosition(latitude, longitude, t)
        if (sun.altitude > 5f && angleDiff(sun.azimuth, windowAzimuth) < 70f) {
            if (first == null) first = t
            last = t
        }
        t += step
    }
    return if (first != null && last != null) first to last else null
}
