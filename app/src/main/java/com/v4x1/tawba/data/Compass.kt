package com.v4x1.tawba.data

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.v4x1.tawba.domain.Place
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/** [heading] is where the top of the screen points, in degrees from true north. */
data class CompassReading(val heading: Double, val needsCalibration: Boolean)

@Singleton
class Compass @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val rotation: Sensor? = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val magnetometer: Sensor? = manager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val available: Boolean get() = rotation != null && magnetometer != null

    fun readings(place: Place): Flow<CompassReading> = callbackFlow {
        val sensors = manager
        val rotationSensor = rotation
        if (sensors == null || rotationSensor == null) {
            close()
            return@callbackFlow
        }
        // Magnetic north differs from true north by an amount that depends on the place.
        val declination = GeomagneticField(
            place.latitude.toFloat(),
            place.longitude.toFloat(),
            0f,
            System.currentTimeMillis(),
        ).declination
        val display = context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)

        val matrix = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    accuracy = event.accuracy
                    return
                }
                SensorManager.getRotationMatrixFromVector(matrix, event.values)
                val (x, y) = when (display?.rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(matrix, x, y, remapped)
                SensorManager.getOrientation(remapped, orientation)
                val heading = (Math.toDegrees(orientation[0].toDouble()) + declination + 360) % 360
                trySend(CompassReading(heading, accuracy < SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM))
            }

            override fun onAccuracyChanged(sensor: Sensor, value: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) accuracy = value
            }
        }

        sensors.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        magnetometer?.let { sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        awaitClose { sensors.unregisterListener(listener) }
    }.conflate()
}
