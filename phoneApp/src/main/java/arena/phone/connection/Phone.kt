package arena.phone

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import arena.*
import arena.phone.game.*
import kotlinx.coroutines.*
import org.json.JSONObject

class Phone(app: Application) : AndroidViewModel(app) {
    val link = Link(app, viewModelScope)
    val store = LocalSettings(app)
    var prefs by mutableStateOf(emptyMap<String, String>())
    val options
        get() = Options.read(prefs)

    var ready by mutableStateOf(false)
    var screen by mutableStateOf("Splash")
    var sport by mutableStateOf(Sport.BOXING)
    var session = System.currentTimeMillis()
    var status by mutableStateOf(JSONObject())
    var lastMessage by mutableStateOf("Waiting for watch")
    var latency by mutableLongStateOf(0L)
    var lastMove by mutableStateOf<MotionEvent?>(null)
    var match by mutableStateOf(Boxing(0))
    var mode by mutableStateOf(Mode.FIGHT)
    var difficulty by mutableIntStateOf(1)
    var test by mutableStateOf(false)
    var paused by mutableStateOf(false)
    var reason by mutableStateOf("")
    var earned by mutableIntStateOf(0)
    var effort = arena.phone.health.Effort()
    var pulse by mutableStateOf<Int?>(null)
    val connected
        get() = link.peer.value.online && status.optString("sensor") == "Ready"

    val calibrated
        get() =
            profile?.let { it.watchWrist == options.wrist && it.playingHand == options.hand } ==
                true

    var practice by mutableStateOf(false)
    var feedback by mutableStateOf("")
    var index by mutableIntStateOf(0)
    val target
        get() = sport.moves().getOrNull(index)

    fun reset() {
        val records =
            prefs.keys
                .filter { it.startsWith("practice") || it.startsWith("best") }
                .map { it to "0" }
        save("xp" to "0", "recent" to "No matches yet", *records.toTypedArray())
    }

    var diagnostics by mutableStateOf(JSONObject())
    var traceStatus by mutableStateOf("")
    var recording by mutableStateOf(false)
    private val trace = mutableListOf<String>()

    fun record() {
        if (!connected || recording) {
            traceStatus = "Connect the watch first"
            return
        }
        recording = true
        trace.clear()
        traceStatus = "Recording…"
        viewModelScope.launch {
            delay(10000)
            recording = false
            if (trace.isEmpty()) {
                traceStatus = "No frames received"
                return@launch
            }
            val data = trace.joinToString("\n")
            traceStatus =
                runCatching {
                        withContext(Dispatchers.IO) {
                            java.io
                                .File(getApplication<Application>().filesDir, "motion.jsonl")
                                .writeText(data)
                        }
                        "Saved ${trace.size} frames · motion.jsonl"
                    }
                    .getOrDefault("Could not save trace")
        }
    }

    var feedbackSink: arena.phone.common.Feedback? = null
    private var guardExpires = 0f
    var seconds = 0
    var cooldown by mutableStateOf(false)

    fun advanceReminder() {
        if (screen in listOf("Game", "Practice") && !paused) {
            seconds++
            if (seconds >= 300) cooldown = true
            if (seconds >= 900) {
                seconds = 0
                pause("15 minutes of active play. Rest and cool down before continuing.")
            }
        }
    }

    private fun audio() {
        feedbackSink?.music(screen == "Game" && !paused && prefs["music"] != "false")
    }

    private fun fx(previous: Int) {
        if (match.effect != previous)
            feedbackSink?.pulse(match.good, prefs["sound"] != "false", options.vibrate)
    }

    fun begin() {
        if (!test && !connected) {
            go("Connection")
            return
        }
        if (!test && !calibrated) {
            go("Calibration")
            return
        }
        if (prefs["safe"] != "yes") {
            go("Safety")
            return
        }
        paused = false
        if (practice) {
            index =
                prefs["practice$sport"]?.toIntOrNull()?.takeIf { it in sport.moves().indices } ?: 0
            feedback = ""
            go("Practice")
            return
        }
        guardExpires = 0f
        effort = arena.phone.health.Effort()
        sport = Sport.BOXING
        match = Boxing(difficulty, mode)
        go("Game")
    }

    fun input(e: MotionEvent) {
        if (screen == "Practice" && !paused && target != null && e.action != Action.IDLE) {
            if (e.action == target) {
                feedback = "Detected · " + e.action.label()
                index++
                session++
                save("practice$sport" to index.toString())
            } else if (e.action != Action.BLOCK) feedback = "Try again · Wrong direction"
            return
        }
        if (paused || screen != "Game") return
        if (!test && e.action == Action.BLOCK) guardExpires = match.time + .7f
        val previous = match.effect
        match.input(e)
        fx(previous)
    }

    fun tick(dt: Float) {
        if (paused || screen != "Game") return
        if (!test && !connected) {
            pause("Watch disconnected. Check the watch app and sensors.")
            return
        }
        val previous = match.effect
        if (!test && match.guard && match.time >= guardExpires)
            match.input(MotionEvent(action = Action.IDLE))
        match.tick(dt)
        fx(previous)
        if (match.finished) end()
    }

    fun end() {
        if (screen == "Practice") {
            go("Home")
            return
        }
        if (screen != "Game") return
        earned = if (match.finished) match.xp else 0
        go("Results")
        if (match.finished) {
            val best = "best" + mode.name
            save(
                "recent" to (mode.title + "   ·   " + match.score),
                "xp" to ((prefs["xp"]?.toIntOrNull() ?: 0) + earned).toString(),
                best to maxOf(match.score, prefs[best]?.toIntOrNull() ?: 0).toString(),
            )
        }
    }

    fun pause(why: String) {
        if (screen != "Game" && screen != "Practice") return
        reason = why
        paused = true
        session++
        audio()
        sync()
    }

    fun resume() {
        if (!test && !connected) {
            reason = "Watch disconnected. Open both apps and reconnect."
            return
        }
        match.input(MotionEvent(action = Action.IDLE))
        paused = false
        session++
        audio()
        sync()
    }

    fun back() {
        if (screen in listOf("Game", "Practice")) pause("Paused safely") else go("Home")
    }

    init {
        viewModelScope.launch {
            prefs = store.load()
            ready = true
            if ("unlocked" !in prefs) save("unlocked" to Mode.entries.joinToString(",") { it.name })
            sync()
        }
        viewModelScope.launch { link.messages.collect(::receive) }
    }

    fun save(vararg items: Pair<String, String>) {
        prefs += items
        viewModelScope.launch { store.save(items.toMap()) }
        sync()
    }

    var cal by mutableStateOf(arena.phone.calibration.CalibrationManager())
    val profile
        get() = CalibrationProfile.decode(prefs["guardProfile"])

    // 4 and 3 are preparation, 2 and 1 are capture, 0 is processing.
    var calibrationSeconds by mutableIntStateOf(5)
        private set

    fun capture() {
        calibrationSeconds = 5
        val active = cal
        active.waiting = true
        active.feedback = ""
        val id = System.currentTimeMillis()
        active.token = id
        sync()
        viewModelScope.launch {
            delay(8500)
            if (active.waiting && active.token == id) {
                active.fail("No sample received. Check the watch and retry this step.")
                sync()
            }
        }
    }

    fun state() =
        MotionEvent(
            kind = Kind.STATE,
            sport = sport,
            session = session,
            data =
                JSONObject(options.map())
                    .put("page", screen)
                    .put(
                        "active",
                        (screen in listOf("Game", "Practice") && !test && !paused) ||
                            screen == "Diagnostics",
                    )
                    .put("paused", paused)
                    .put("test", test)
                    .put("effort", match.effort)
                    .put("profile", prefs["guardProfile"] ?: "")
                    .put("prompt", cal.prompt)
                    .put("capture", if (screen == "Calibration" && cal.waiting) cal.token else 0L)
                    .put("feedback", cal.feedback)
                    .put("ping", SystemClock.elapsedRealtime()),
        )

    fun sync() {
        if (link.peer.value.online) link.send(state())
    }

    fun go(page: String) {
        if (page == "Calibration") cal = arena.phone.calibration.CalibrationManager()
        if (page == "Home") {
            practice = false
            paused = false
        }
        if (page == "Results") paused = false
        if (page == "Diagnostics") diagnostics = JSONObject()
        if (page == "Game" || page == "Practice") lastMove = null
        screen = page
        session++
        audio()
        sync()
    }

    fun receive(e: MotionEvent) {
        lastMessage =
            "${e.kind.label()} · ${java.text.DateFormat.getTimeInstance().format(java.util.Date())}"
        when (e.kind) {
            Kind.COMMAND ->
                if (e.session == session || e.data.optString("cmd") == "pause")
                    when (e.data.optString("cmd")) {
                        "calibrate" ->
                            if (screen in listOf("Home", "Connection", "Settings"))
                                go("Calibration")
                        "start" ->
                            if (screen in listOf("Home", "Connection", "Setup", "Results")) {
                                test = false
                                begin()
                            }
                        "pause" -> if (!test) pause("Paused on watch")
                        "resume" -> if (!test && screen in listOf("Game", "Practice")) resume()
                        "stop" -> if (!test) end()
                    }
            Kind.SAMPLE ->
                if (
                    screen == "Calibration" &&
                        e.session == session &&
                        cal.waiting &&
                        cal.token == e.data.optLong("token")
                ) {
                    runCatching {
                            cal.accept(
                                Sample.read(e.data),
                                options,
                                profile?.calibrationVersion ?: 0,
                            )
                        }
                        .onFailure { cal.fail("Incomplete reading. Retry this step.") }
                        .getOrNull()
                        ?.let { save("guardProfile" to it.encode()) }
                    sync()
                }
            Kind.HEART -> {
                status = e.data
                pulse = e.heartRate
                if (e.session == session && screen == "Game" && !test && !paused) effort.add(pulse)
                val pong = e.data.optLong("pong")
                if (pong > 0) latency = SystemClock.elapsedRealtime() - pong
            }
            Kind.DEBUG ->
                if (screen == "Diagnostics" && e.session == session) {
                    diagnostics = e.data
                    if (recording) trace.add(e.data.toString())
                }
            Kind.FEEDBACK ->
                if (
                    screen == "Calibration" &&
                        cal.waiting &&
                        e.session == session &&
                        e.data.optLong("token") == cal.token
                ) {
                    val seconds = e.data.optInt("seconds", -1)
                    if (seconds in 0 until calibrationSeconds) calibrationSeconds = seconds
                } else if (e.session == session && screen == "Practice")
                    feedback =
                        when (e.data.optString("cue")) {
                            "Movement too small" -> "Too small · Movement too small"
                            "Move a little faster" -> "Too slow · Move a little faster"
                            else -> "Try again · Wrong direction"
                        }
            Kind.MOVE ->
                if (session == e.session && sport == e.sport && e.confidence >= options.confidence)
                    if (
                        (!test || screen == "Diagnostics") &&
                            calibrated &&
                            e.calibrationVersion == profile?.calibrationVersion
                    ) {
                        lastMove = e
                        input(e)
                    }
            else -> Unit
        }
    }
}
