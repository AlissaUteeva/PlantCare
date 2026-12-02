package com.example.plantcare_f.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.plantcare_f.compass.CompassSensor
import com.example.plantcare_f.compass.Direction
import com.example.plantcare_f.compass.LocationHelper
import com.example.plantcare_f.compass.judgeWindow
import com.example.plantcare_f.compass.normalize
import com.example.plantcare_f.compass.suits
import com.example.plantcare_f.compass.sunInWindowToday
import com.example.plantcare_f.data.PlantCatalog
import com.example.plantcare_f.data.PlantRepository
import com.example.plantcare_f.data.SavedWindow
import com.example.plantcare_f.data.Settings
import com.example.plantcare_f.data.UserPlant
import com.example.plantcare_f.data.lightLevels
import com.example.plantcare_f.ui.components.PcBackground
import com.example.plantcare_f.ui.components.PcButton
import com.example.plantcare_f.ui.components.PcCard
import com.example.plantcare_f.ui.components.PcChips
import com.example.plantcare_f.ui.components.PcHeader
import com.example.plantcare_f.ui.components.PcTextField
import com.example.plantcare_f.ui.components.SectionTitle
import com.example.plantcare_f.ui.components.VSpace
import com.example.plantcare_f.ui.theme.ButtonFill
import com.example.plantcare_f.ui.theme.CardFill
import com.example.plantcare_f.ui.theme.Danger
import com.example.plantcare_f.ui.theme.LeafGreen
import com.example.plantcare_f.ui.theme.TanDark
import com.example.plantcare_f.ui.theme.TextBrown
import com.example.plantcare_f.ui.theme.TextBrownSoft
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class CompassMode { INTRO, MEASURING, RESULT, MANUAL }

/**
 * SCR-04. Компас: определяет, на какую сторону света смотрит окно и сколько там солнца.
 *
 * Как это работает: пользователь держит телефон у окна верхним краем (или камерой) к стеклу,
 * компас телефона даёт направление, а приблизительная геолокация нужна для поправки
 * на магнитный север, определения полушария и расчёта, когда солнце будет в окне.
 */
@Composable
fun CompassScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { PlantRepository.get(context) }
    val catalog = remember { PlantCatalog.get(context) }
    val settings = remember { Settings(context) }
    val sensor = remember { CompassSensor(context) }
    val scope = rememberCoroutineScope()
    val changes by repo.changes.collectAsState()

    var mode by rememberSaveable { mutableStateOf(CompassMode.INTRO) }
    var heading by remember { mutableFloatStateOf(0f) }
    var needsCalibration by remember { mutableStateOf(false) }
    var resultAzimuth by rememberSaveable { mutableFloatStateOf(0f) }
    var lat by remember { mutableStateOf(settings.lastLatitude) }
    var lon by remember { mutableStateOf(settings.lastLongitude) }
    var southern by remember { mutableStateOf(lat?.let { it < 0 } ?: settings.southernHemisphere) }
    var windows by remember { mutableStateOf<List<SavedWindow>>(emptyList()) }
    var myPlants by remember { mutableStateOf<List<UserPlant>>(emptyList()) }

    LaunchedEffect(changes) {
        windows = repo.windows()
        myPlants = repo.plants()
    }

    fun refreshLocation() {
        scope.launch {
            val loc = LocationHelper.coarseLocation(context) ?: return@launch
            lat = loc.latitude
            lon = loc.longitude
            settings.lastLatitude = loc.latitude
            settings.lastLongitude = loc.longitude
            southern = loc.latitude < 0
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        settings.locationAsked = true
        if (granted) refreshLocation()
        mode = CompassMode.MEASURING
    }

    fun startMeasuring() {
        when {
            !sensor.isAvailable -> mode = CompassMode.MANUAL
            LocationHelper.hasPermission(context) -> {
                refreshLocation()
                mode = CompassMode.MEASURING
            }
            !settings.locationAsked -> locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            else -> mode = CompassMode.MEASURING
        }
    }

    // Компас включён только пока идёт измерение, чтобы не тратить батарею.
    DisposableEffect(mode) {
        if (mode == CompassMode.MEASURING) {
            sensor.start(
                onHeading = { heading = it },
                onAccuracy = { needsCalibration = it },
            )
        }
        onDispose { sensor.stop() }
    }

    val declination = remember(lat, lon) {
        val la = lat
        val lo = lon
        if (la != null && lo != null) CompassSensor.declination(la, lo) else 0f
    }
    val trueHeading = normalize(heading + declination)

    PcBackground {
        Column(Modifier.fillMaxSize()) {
            PcHeader("Компас", onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (mode) {
                    CompassMode.INTRO -> Intro(
                        sensorAvailable = sensor.isAvailable,
                        windows = windows,
                        southern = southern,
                        onStart = ::startMeasuring,
                        onManual = { mode = CompassMode.MANUAL },
                        onOpenWindow = {
                            resultAzimuth = it.azimuth
                            mode = CompassMode.RESULT
                        },
                        onDeleteWindow = { w -> scope.launch { repo.deleteWindow(w.id) } },
                    )

                    CompassMode.MEASURING -> Measuring(
                        heading = trueHeading,
                        needsCalibration = needsCalibration,
                        hasLocation = lat != null,
                        onFix = {
                            resultAzimuth = trueHeading
                            mode = CompassMode.RESULT
                        },
                        onManual = { mode = CompassMode.MANUAL },
                    )

                    CompassMode.MANUAL -> Manual(
                        sensorAvailable = sensor.isAvailable,
                        onPick = {
                            resultAzimuth = it.center
                            mode = CompassMode.RESULT
                        },
                        onBackToCompass = { mode = CompassMode.MEASURING },
                    )

                    CompassMode.RESULT -> Result(
                        azimuth = resultAzimuth,
                        southern = southern,
                        hasLocation = lat != null,
                        lat = lat,
                        lon = lon,
                        myPlants = myPlants,
                        catalog = catalog,
                        onHemisphere = {
                            southern = it
                            settings.southernHemisphere = it
                        },
                        onSave = { name ->
                            scope.launch { repo.addWindow(SavedWindow(name = name, azimuth = resultAzimuth)) }
                        },
                        onAgain = { startMeasuring() },
                        onDone = { mode = CompassMode.INTRO },
                    )
                }
                VSpace(24)
            }
        }
    }
}

@Composable
private fun Intro(
    sensorAvailable: Boolean,
    windows: List<SavedWindow>,
    southern: Boolean,
    onStart: () -> Unit,
    onManual: () -> Unit,
    onOpenWindow: (SavedWindow) -> Unit,
    onDeleteWindow: (SavedWindow) -> Unit,
) {
    VSpace(24)
    Text(
        "Узнайте, на какую сторону выходит окно и какие растения будут там счастливы.",
        style = MaterialTheme.typography.bodyLarge, color = TextBrownSoft, textAlign = TextAlign.Center,
    )
    VSpace(28)
    PcButton("Определить солнечную сторону", onStart, Modifier.fillMaxWidth(), large = true)
    VSpace(12)
    if (!sensorAvailable) {
        Text(
            "В этом телефоне нет компаса, сторону можно выбрать вручную.",
            style = MaterialTheme.typography.bodySmall, color = Danger, textAlign = TextAlign.Center,
        )
        VSpace(8)
    }
    Text(
        "Выбрать сторону вручную",
        style = MaterialTheme.typography.bodyMedium, color = TanDark,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onManual).padding(8.dp),
    )

    if (windows.isNotEmpty()) {
        VSpace(20)
        SectionTitle("Мои окна", Modifier.fillMaxWidth())
        windows.forEach { w ->
            val verdict = judgeWindow(w.azimuth, southern)
            PcCard(onClick = { onOpenWindow(w) }, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(w.name, style = MaterialTheme.typography.titleMedium, color = TextBrown)
                        Text(
                            "${verdict.direction.title.replaceFirstChar { it.uppercase() }} · ${verdict.light.title.lowercase()}",
                            style = MaterialTheme.typography.bodySmall, color = TextBrownSoft,
                        )
                    }
                    Text(
                        "✕",
                        color = TextBrownSoft,
                        modifier = Modifier.clip(CircleShape).clickable { onDeleteWindow(w) }.padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Measuring(
    heading: Float,
    needsCalibration: Boolean,
    hasLocation: Boolean,
    onFix: () -> Unit,
    onManual: () -> Unit,
) {
    VSpace(12)
    Text(
        "Встаньте лицом к окну и держите телефон экраном вверх, верхним краем к стеклу. " +
            "Можно и вертикально, камерой к окну.",
        style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft, textAlign = TextAlign.Center,
    )
    VSpace(20)
    CompassDial(heading)
    VSpace(16)
    val dir = Direction.fromAzimuth(heading)
    Text(
        "${dir.title.replaceFirstChar { it.uppercase() }}, ${heading.roundToInt()}°",
        style = MaterialTheme.typography.titleLarge, color = TextBrown,
    )
    if (needsCalibration) {
        VSpace(8)
        Text(
            "Компас неточен. Отойдите от батарей и техники и поводите телефоном в воздухе «восьмёркой».",
            style = MaterialTheme.typography.bodySmall, color = Danger, textAlign = TextAlign.Center,
        )
    }
    if (!hasLocation) {
        VSpace(8)
        Text(
            "Без геолокации направление может отличаться на несколько градусов: это не мешает определить сторону.",
            style = MaterialTheme.typography.bodySmall, color = TextBrownSoft, textAlign = TextAlign.Center,
        )
    }
    VSpace(20)
    PcButton("Зафиксировать", onFix, Modifier.fillMaxWidth(), large = true)
    VSpace(8)
    Text(
        "Выбрать сторону вручную",
        style = MaterialTheme.typography.bodyMedium, color = TanDark,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onManual).padding(8.dp),
    )
}

/** Круг компаса: буквы поворачиваются, стрелка сверху показывает, куда смотрит телефон. */
@Composable
private fun CompassDial(heading: Float) {
    Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(230.dp)
                .rotate(-heading)
                .clip(CircleShape)
                .background(ButtonFill),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(TanDark.copy(alpha = 0.5f), radius = r - 4.dp.toPx(), center = c, style = Stroke(2.dp.toPx()))
                for (i in 0 until 72) {
                    val angle = Math.toRadians(i * 5.0 - 90)
                    val long = i % 9 == 0
                    val inner = r - (if (long) 22.dp else 12.dp).toPx()
                    val outer = r - 6.dp.toPx()
                    drawLine(
                        color = TanDark.copy(alpha = if (long) 0.9f else 0.4f),
                        start = Offset(c.x + inner * kotlin.math.cos(angle).toFloat(), c.y + inner * kotlin.math.sin(angle).toFloat()),
                        end = Offset(c.x + outer * kotlin.math.cos(angle).toFloat(), c.y + outer * kotlin.math.sin(angle).toFloat()),
                        strokeWidth = (if (long) 2.dp else 1.dp).toPx(),
                    )
                }
            }
            Text("С", Modifier.align(Alignment.TopCenter).padding(top = 28.dp), style = MaterialTheme.typography.titleLarge, color = Danger)
            Text("Ю", Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp), style = MaterialTheme.typography.titleLarge, color = TextBrown)
            Text("В", Modifier.align(Alignment.CenterEnd).padding(end = 30.dp), style = MaterialTheme.typography.titleLarge, color = TextBrown)
            Text("З", Modifier.align(Alignment.CenterStart).padding(start = 30.dp), style = MaterialTheme.typography.titleLarge, color = TextBrown)
        }
        // Неподвижная стрелка: направление верхнего края телефона.
        Canvas(Modifier.size(250.dp)) {
            val w = size.width
            val path = Path().apply {
                moveTo(w / 2, 0f)
                lineTo(w / 2 - 12.dp.toPx(), 22.dp.toPx())
                lineTo(w / 2 + 12.dp.toPx(), 22.dp.toPx())
                close()
            }
            drawPath(path, LeafGreen)
            drawCircle(LeafGreen, radius = 6.dp.toPx())
        }
    }
}

@Composable
private fun Manual(sensorAvailable: Boolean, onPick: (Direction) -> Unit, onBackToCompass: () -> Unit) {
    VSpace(16)
    Text(
        "Куда выходит окно? Подсказка: если солнце встаёт в это окно утром, это восток.",
        style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft, textAlign = TextAlign.Center,
    )
    VSpace(16)
    PcChips(
        options = listOf(Direction.N, Direction.NE, Direction.E, Direction.SE, Direction.S, Direction.SW, Direction.W, Direction.NW),
        selected = null,
        label = { it.title.replaceFirstChar { c -> c.uppercase() } },
        onSelect = onPick,
    )
    if (sensorAvailable) {
        VSpace(16)
        PcButton("Определить по компасу", onBackToCompass, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Result(
    azimuth: Float,
    southern: Boolean,
    hasLocation: Boolean,
    lat: Double?,
    lon: Double?,
    myPlants: List<UserPlant>,
    catalog: PlantCatalog,
    onHemisphere: (Boolean) -> Unit,
    onSave: (String) -> Unit,
    onAgain: () -> Unit,
    onDone: () -> Unit,
) {
    val verdict = judgeWindow(azimuth, southern)
    var windowName by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    VSpace(12)
    PcCard(fill = CardFill, modifier = Modifier.fillMaxWidth()) {
        Text("Ваша солнечная сторона:", style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
        Text(
            "${verdict.direction.title.replaceFirstChar { it.uppercase() }} (${azimuth.roundToInt()}°)",
            style = MaterialTheme.typography.headlineMedium, color = TextBrown,
        )
        VSpace(4)
        Text("Свет: ${verdict.light.title.lowercase()}", style = MaterialTheme.typography.titleMedium, color = LeafGreen)
        VSpace(6)
        Text(verdict.explanation, style = MaterialTheme.typography.bodyLarge, color = TextBrown)

        if (lat != null && lon != null) {
            val sun = remember(azimuth, lat, lon) { sunInWindowToday(lat, lon, azimuth) }
            VSpace(8)
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            Text(
                if (sun == null) "Сегодня прямое солнце в это окно почти не попадает."
                else "Сегодня солнце в окне примерно с ${fmt.format(Date(sun.first))} до ${fmt.format(Date(sun.second))}.",
                style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft,
            )
        }
    }

    if (!hasLocation) {
        VSpace(10)
        Text("Полушарие:", style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft, modifier = Modifier.fillMaxWidth())
        VSpace(4)
        PcChips(listOf(false, true), southern, { if (it) "Южное" else "Северное" }, onHemisphere)
    }

    // Растения пользователя: подходят или нет.
    if (myPlants.isNotEmpty()) {
        val (good, bad) = myPlants.partition { p -> suits(verdict.light, p.lightLevels(catalog.get(p.catalogId))) }
        VSpace(12)
        PcCard(modifier = Modifier.fillMaxWidth()) {
            SectionTitle("Ваши растения")
            Text(
                "Подходят: " + (good.joinToString(", ") { it.displayName }.ifBlank { "нет" }),
                style = MaterialTheme.typography.bodyMedium, color = TextBrown,
            )
            VSpace(4)
            Text(
                "Лучше в другое место: " + (bad.joinToString(", ") { it.displayName }.ifBlank { "нет" }),
                style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft,
            )
        }
    }

    // Что можно завести для этого окна.
    val ideas = catalog.plants.filter { suits(verdict.light, it.light) }.map { it.nameRu }
    VSpace(12)
    PcCard(modifier = Modifier.fillMaxWidth()) {
        SectionTitle("Хорошо растут у такого окна")
        Text(ideas.take(12).joinToString(", ") + if (ideas.size > 12) " и другие" else "", style = MaterialTheme.typography.bodyMedium, color = TextBrown)
    }

    VSpace(14)
    if (!saved) {
        PcTextField("Сохранить окно как:", windowName, { windowName = it }, "Например: кухня")
        VSpace(8)
        PcButton(
            "Сохранить окно",
            {
                onSave(windowName.trim())
                saved = true
            },
            Modifier.fillMaxWidth(),
            enabled = windowName.isNotBlank(),
        )
    } else {
        Text("Окно сохранено", style = MaterialTheme.typography.bodyMedium, color = LeafGreen)
    }
    VSpace(10)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        PcButton("Измерить снова", onAgain, Modifier.weight(1f))
        PcButton("Готово", onDone, Modifier.weight(1f))
    }
}
