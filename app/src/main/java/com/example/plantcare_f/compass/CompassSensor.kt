package com.example.plantcare_f.compass

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Компас телефона. Отдаёт магнитный азимут верхнего края телефона (0° = север).
 *
 * Если телефон держат вертикально (камерой к окну), система координат переворачивается,
 * и азимут считается по направлению задней камеры. Так можно и положить телефон на подоконник,
 * и навести его на окно.
 */
class CompassSensor(context: Context) {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    /** false, если в телефоне нет магнитометра: тогда остаётся только ручной выбор стороны. */
    val isAvailable: Boolean = magnetSensor != null && (rotationSensor != null || accelSensor != null)

    private var listener: SensorEventListener? = null

    /**
     * @param onHeading магнитный азимут в градусах (сглаженный)
     * @param onAccuracy true, если компас нужно откалибровать
     */
    fun start(onHeading: (Float) -> Unit, onAccuracy: (needsCalibration: Boolean) -> Unit) {
        val sm = sensorManager ?: return
        stop()

        val rotation = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        // Сглаживаем через синус и косинус, чтобы не было скачка между 359° и 0°.
        var smoothSin = 0f
        var smoothCos = 1f
        var initialized = false

        fun emitFromRotation() {
            SensorManager.getOrientation(rotation, orientation)
            val pitch = Math.toDegrees(orientation[1].toDouble())
            val matrix = if (abs(pitch) > 50) {
                // Телефон стоит вертикально: считаем направление задней камеры.
                SensorManager.remapCoordinateSystem(rotation, SensorManager.AXIS_X, SensorManager.AXIS_Z, remapped)
                remapped
            } else rotation
            SensorManager.getOrientation(matrix, orientation)
            val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val rad = Math.toRadians(azimuth.toDouble())
            if (!initialized) {
                smoothSin = sin(rad).toFloat()
                smoothCos = cos(rad).toFloat()
                initialized = true
            } else {
                val k = 0.15f
                smoothSin += k * (sin(rad).toFloat() - smoothSin)
                smoothCos += k * (cos(rad).toFloat() - smoothCos)
            }
            val smoothed = Math.toDegrees(atan2(smoothSin.toDouble(), smoothCos.toDouble())).toFloat()
            onHeading(normalize(smoothed))
        }

        val l = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotation, event.values)
                        emitFromRotation()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        if (rotationSensor == null && hasGravity &&
                            SensorManager.getRotationMatrix(rotation, null, gravity, geomagnetic)
                        ) emitFromRotation()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    onAccuracy(accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW)
                }
            }
        }
        listener = l

        if (rotationSensor != null) {
            sm.registerListener(l, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sm.registerListener(l, it, SensorManager.SENSOR_DELAY_UI) }
        }
        // Магнитометр слушаем всегда: от него приходят события о точности.
        magnetSensor?.let { sm.registerListener(l, it, SensorManager.SENSOR_DELAY_UI) }
    }

    fun stop() {
        listener?.let { sensorManager?.unregisterListener(it) }
        listener = null
    }

    companion object {
        /** Магнитное склонение: насколько магнитный север отличается от географического в этом месте. */
        fun declination(latitude: Double, longitude: Double): Float =
            GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis()).declination
    }
}
