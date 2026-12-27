package arena.watch

import android.app.Application
import android.os.BatteryManager
import androidx.compose.runtime.*
import androidx.lifecycle.*
import arena.*
import kotlinx.coroutines.*
import org.json.JSONObject

class Watch(app: Application) : AndroidViewModel(app) {
    val link = Link(app, viewModelScope)
    val sensors = arena.watch.sensors.WristSensors(app)
    var frame: Frame? = null

    init {
        viewModelScope.launch {
            sensors.frames.collect {
                frame = it
                detect(it)
                debug(it)
                if (sampling) readings.add(it)
            }
        }
    }

    var page by mutableStateOf("Home")
    var sport by mutableStateOf(Sport.BOXING)
    var session = 0L
    var options by mutableStateOf(Options())
    val battery = app.getSystemService(BatteryManager::class.java)
    val store = LocalSettings(app)
    val heart = arena.watch.settings.Heart(app)

    fun enableHealth(on: Boolean) {
        heart.enabled = on
        heart.start()
        viewModelScope.launch { store.save(mapOf("health" to on.toString())) }
    }

    var profile by mutableStateOf<CalibrationProfile?>(null)
    var prompt by mutableStateOf("")
    var countdown by mutableStateOf("")
    var feedback by mutableStateOf("")
    var lastCapture = 0L
    var job: Job? = null
    val readings = mutableListOf<Frame>()
    var sampling = false
    var basis = Q()
    var needsAnchor = true
    var detector = arena.watch.movement.MovementRecognizer()
    var last by mutableStateOf("Ready")
    var confidence by mutableFloatStateOf(0f)
    var active by mutableStateOf(false)
    var paused by mutableStateOf(false)
    var test by mutableStateOf(false)
    var effort by mutableFloatStateOf(0f)

    @Suppress("DEPRECATION")
    fun buzz(ms: Long) {
        if (options.vibrate)
            getApplication<Application>()
                .getSystemService(android.os.Vibrator::class.java)
                .vibrate(android.os.VibrationEffect.createOneShot(ms, 100))
    }

    init {
        viewModelScope.launch {
            link.peer.collect {
                if (!it.online && active) {
                    buzz(120)
                    active = false
                }
            }
        }
    }

    private var lastDebug = 0L

    private fun debug(f: Frame) {
        if (page != "Diagnostics" || !link.peer.value.online || f.ms - lastDebug < 100) return
        lastDebug = f.ms
        fun vector(v: V) = String.format(java.util.Locale.US, "%.2f, %.2f, %.2f", v.x, v.y, v.z)
        val d =
            JSONObject()
                .put("accel", vector(f.accel))
                .put("gyro", vector(f.gyro))
                .put("filtered", vector(f.linear))
                .put("action", last)
                .put("confidence", confidence)
                .put("ms", f.ms)
        link.send(MotionEvent(kind = Kind.DEBUG, session = session, data = d))
    }

    private var lastGuard = 0L

    private fun detect(f: Frame) {
        val p = profile ?: return
        if (!active || !link.peer.value.online) return
        if (needsAnchor) {
            // A new sensor stream has a new arbitrary yaw. Anchor at the first quiet guard pose.
            if ((f.gravity.unit() dot p.up) < .96f) {
                last = "Raise face guard"
                return
            }
            if (f.gyro.length > .5f || f.linear.length > .8f) return
            basis = f.pose
            needsAnchor = false
        }
        val match = detector.update(f, basis, p, options, sport)
        if (match == null) {
            // Renew guard only while fresh frames still confirm the pose.
            if (page == "Game" && detector.guarding && f.ms - lastGuard >= 250) {
                lastGuard = f.ms
                link.send(
                    MotionEvent(
                        session = session,
                        action = Action.BLOCK,
                        calibrationVersion = p.calibrationVersion,
                    )
                )
            }
            return
        }
        if (match.action == Action.BLOCK) lastGuard = f.ms
        val action = match.action
        confidence = match.confidence
        last = if (action == Action.UNKNOWN) match.cue else action.label()
        if (action == Action.UNKNOWN) {
            if (page == "Practice" || page == "Diagnostics")
                link.send(
                    MotionEvent(
                        kind = Kind.FEEDBACK,
                        session = session,
                        data = JSONObject().put("cue", match.cue),
                    )
                )
            return
        }
        if (page != "Diagnostics" && action != Action.IDLE && action != Action.BLOCK) buzz(28)
        link.send(
            MotionEvent(
                session = session,
                sport = sport,
                action = action,
                directionX = match.direction.x,
                directionY = match.direction.y,
                directionZ = match.direction.z,
                speed = match.speed,
                rotation = match.rotation,
                confidence = confidence,
                calibrationVersion = p.calibrationVersion,
            )
        )
    }

    private var synced = false

    init {
        viewModelScope.launch {
            val saved = store.load()
            heart.enabled = saved["health"].toBoolean()
            heart.start()
            if (!synced) profile = CalibrationProfile.decode(saved["profile"])
        }
    }

    fun calibration(j: JSONObject) {
        synced = true
        val encoded = j.optString("profile")
        if (encoded != (profile?.encode() ?: "")) {
            profile = CalibrationProfile.decode(encoded)
            viewModelScope.launch { store.save(mapOf("profile" to encoded)) }
        }
        prompt = j.optString("prompt")
        feedback = j.optString("feedback")
        val token = j.optLong("capture")
        if (token == 0L || page != "Calibration") {
            job?.cancel()
            sampling = false
            countdown = ""
        } else if (token != lastCapture) {
            lastCapture = token
            job?.cancel()
            job =
                viewModelScope.launch {
                    sampling = false
                    fun tick(seconds: Int, label: String) {
                        countdown = label
                        link.send(
                            MotionEvent(
                                kind = Kind.FEEDBACK,
                                session = session,
                                data = JSONObject().put("token", token).put("seconds", seconds),
                            )
                        )
                    }
                    tick(4, "2")
                    delay(1000)
                    tick(3, "1")
                    delay(1000)
                    readings.clear()
                    sampling = true
                    tick(2, "GO")
                    delay(1000)
                    tick(1, "GO")
                    delay(1000)
                    sampling = false
                    val sample = arena.watch.calibration.summarize(readings)
                    if (prompt == "Hold still") {
                        basis = sample.pose
                        needsAnchor = false
                    }
                    tick(0, "Checking…")
                    link.send(
                        MotionEvent(
                            kind = Kind.SAMPLE,
                            session = session,
                            data = sample.encode().put("token", token),
                        )
                    )
                }
        }
    }

    private var lastStateId = 0L
    var pong = 0L

    fun heartbeat(): MotionEvent {
        sensors.check()
        return MotionEvent(
            heartRate = if (active && (!test || page == "Diagnostics")) heart.bpm else null,
            kind = Kind.HEART,
            session = session,
            sport = sport,
            data =
                JSONObject()
                    .put("health", heart.state)
                    .put(
                        "battery",
                        battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
                    )
                    .put("pong", pong)
                    .put("sensor", sensors.state.value),
        )
    }

    init {
        viewModelScope.launch {
            link.messages.collect { e ->
                if (e.kind == Kind.STATE && e.eventId > lastStateId) {
                    lastStateId = e.eventId
                    if (session != e.session) {
                        detector = arena.watch.movement.MovementRecognizer()
                        last = "Ready"
                        confidence = 0f
                    }
                    paused = e.data.optBoolean("paused")
                    test = e.data.optBoolean("test")
                    effort = e.data.optDouble("effort", 0.0).toFloat()
                    active = e.data.optBoolean("active")
                    session = e.session
                    sport = e.sport
                    page = e.data.optString("page")
                    options =
                        Options.read(
                            e.data.keys().asSequence().associateWith { e.data.optString(it) }
                        )
                    calibration(e.data)
                    pong = e.data.optLong("ping")
                    link.send(heartbeat())
                    pong = 0L
                }
            }
        }
    }

    fun command(name: String) {
        link.send(
            MotionEvent(
                kind = Kind.COMMAND,
                session = session,
                sport = sport,
                data = JSONObject().put("cmd", name),
            )
        )
    }
}
