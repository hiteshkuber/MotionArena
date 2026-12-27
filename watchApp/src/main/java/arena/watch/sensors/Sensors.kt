package arena.watch.sensors

import android.content.Context
import android.hardware.*
import arena.*
import kotlinx.coroutines.flow.*

interface SensorRepository {
    val frames: SharedFlow<Frame>
    val state: StateFlow<String>

    fun start()

    fun stop()
}

class WristSensors(context: Context) : SensorRepository, SensorEventListener {
    private val manager = context.getSystemService(SensorManager::class.java)
    override val frames = MutableSharedFlow<Frame>(extraBufferCapacity = 32)
    override val state = MutableStateFlow("Checking")
    private var gravity: V? = null
    private var gyro = V()
    private var fusion = Fusion()
    private var gyroAt = 0L
    private var gotGyro = false
    var lastSample = 0L

    fun check() {
        if (
            state.value in listOf("Ready", "Checking") &&
                android.os.SystemClock.elapsedRealtime() - lastSample > 1800
        )
            state.value = "No readings"
    }

    override fun start() {
        stop()
        gravity = null
        gyro = V()
        gotGyro = false
        fusion = Fusion()
        state.value = "Checking"
        fun listen(type: Int) =
            manager.getDefaultSensor(type)?.let { manager.registerListener(this, it, 20000) } ==
                true
        try {
            if (!listen(Sensor.TYPE_GYROSCOPE) || !listen(Sensor.TYPE_ACCELEROMETER)) {
                stop()
                state.value = "Sensor unavailable"
                return
            }
            listen(Sensor.TYPE_GRAVITY)
            lastSample = android.os.SystemClock.elapsedRealtime()
        } catch (_: SecurityException) {
            stop()
            state.value = "Permission missing"
        }
    }

    override fun stop() {
        manager.unregisterListener(this)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(e: SensorEvent) {
        val value = V.from(e.values)
        when (e.sensor.type) {
            Sensor.TYPE_GRAVITY -> gravity = value
            Sensor.TYPE_GYROSCOPE -> {
                gyro = value
                gyroAt = e.timestamp
                gotGyro = true
            }
            Sensor.TYPE_ACCELEROMETER ->
                if (gotGyro && e.timestamp - gyroAt < 500000000L) {
                    state.value = "Ready"
                    lastSample = android.os.SystemClock.elapsedRealtime()
                    frames.tryEmit(fusion.update(e.timestamp / 1000000, value, gyro, gravity))
                }
        }
    }
}
