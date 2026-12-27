package arena.watch.settings

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.*
import android.os.SystemClock
import androidx.compose.runtime.*

const val BODY = "android.permission.BODY_SENSORS"

interface HealthRepository {
    fun start()

    fun stop()

    val bpm: Int?
}

class Heart(private val context: Context) : HealthRepository, SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    private var reading: Int? = null
    private var updated = 0L
    var enabled by mutableStateOf(false)
    var visible = false
    var state by mutableStateOf("Off")
    override val bpm
        get() = reading?.takeIf { enabled && SystemClock.elapsedRealtime() - updated < 10000 }

    override fun start() {
        stop()
        if (!enabled || !visible) return
        if (context.checkSelfPermission(BODY) != PackageManager.PERMISSION_GRANTED) {
            state = "Permission missing"
            return
        }
        val sensor = manager.getDefaultSensor(Sensor.TYPE_HEART_RATE)
        state =
            if (
                sensor != null &&
                    runCatching {
                            manager.registerListener(
                                this,
                                sensor,
                                SensorManager.SENSOR_DELAY_NORMAL,
                            )
                        }
                        .getOrDefault(false)
            )
                "Granted"
            else "Unavailable"
    }

    override fun stop() {
        manager.unregisterListener(this)
        reading = null
        state = "Off"
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        if (event.accuracy > 0 && event.values[0] > 0) {
            reading = event.values[0].toInt()
            updated = SystemClock.elapsedRealtime()
        }
    }
}
