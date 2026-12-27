package arena.phone.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import arena.*
import arena.phone.*
import arena.phone.common.*
import arena.phone.game.*

@Composable
fun Play(p: Phone) {
    val g = p.match
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(g, p.paused) {
        if (p.paused) return@LaunchedEffect
        var before = withFrameNanos { it }
        while (!g.finished && !p.paused) {
            frame = withFrameNanos { it }
            p.tick(((frame - before) * 1e-9f).coerceIn(0f, .1f))
            before = frame
        }
    }
    if (p.paused) {
        Page(p, "Paused") {
            Copy(p.reason)
            if (!p.test) {
                val peer by p.link.peer.collectAsState()
                Copy(
                    if (peer.online) "Sensors · " + p.status.optString("sensor")
                    else "Watch disconnected"
                )
                Key("Reconnect") { p.link.reconnect() }
                Key("End and recalibrate") { p.go("Calibration") }
            }
            Key("Resume", color = Lime) { p.resume() }
            Key("End session") { p.end() }
        }
        return
    }

    val res = LocalContext.current.resources
    val art = remember { Art(res) }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE") val clock = frame
            art.render(drawContext.canvas.nativeCanvas, size.width, size.height, g)
        }
        @Suppress("UNUSED_VARIABLE") val hud = frame
        Column(
            Modifier.fillMaxWidth().background(Ink.copy(alpha = .85f)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Tag(
                        if (g.mode == Mode.FIGHT) "Round ${g.round}/3   •   ${g.wins} – ${g.losses}"
                        else g.mode.title
                    )
                    Title(
                        "${g.score} PTS   /   ${if(g.mode==Mode.FREE)g.time.toInt() else kotlin.math.ceil(g.remaining).toInt()}s",
                        26,
                    )
                }
                Key("Ⅱ  Pause", Modifier.width(102.dp), Coral) { p.pause("Take a breather") }
            }
            if (!g.bag)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Tag("You  ${g.health}")
                        Meter(g.health / 100f)
                    }
                    Column(Modifier.weight(1f)) {
                        Tag(
                            if (g.mode == Mode.DEFENSE) "Blocks  ${g.blocks}"
                            else "Rival  ${g.enemy}",
                            Coral,
                        )
                        if (g.mode == Mode.FIGHT) Meter(g.enemy / 100f, Coral)
                    }
                }
            Tag("Stamina    •    ${g.combo}× combo", Ice)
            Meter(g.energy / 100, Ice)
        }
        Column(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Ink.copy(alpha = .84f))
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Title(g.prompt, 26, if (g.warning && !g.guard) Coral else Lime)
            if (g.mode == Mode.FREE)
                Key("Finish training") {
                    g.finished = true
                    p.end()
                }
            if (p.test) Controls(p)
        }
    }
}

@Composable
fun Controls(p: Phone) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        p.sport.moves().take(3).forEach { a ->
            Key(a.label(), Modifier.weight(1f)) { p.input(MotionEvent(action = a)) }
        }
    }
    Box(
        Modifier.fillMaxWidth()
            .background(Edge, Round)
            .pointerInput(p.match) {
                detectTapGestures(
                    onPress = {
                        p.input(MotionEvent(action = Action.BLOCK))
                        try {
                            tryAwaitRelease()
                        } finally {
                            p.input(MotionEvent(action = Action.IDLE))
                        }
                    }
                )
            }
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Tag("Hold guard", Ice)
    }
}

@Composable
fun Safety(p: Phone) =
    Page(p, "Play safely") {
        Title("Make space.", 42, Lime)
        Copy(
            "Keep space around you clear. Use gentle movements. Do not swing near other people. Stop if you feel pain, dizziness, or discomfort. Motion Arena is a game and not a medical device."
        )
        Copy(
            "Boxing works with small motions. Keep the phone secure and within reach for emergency pause. Use a stable chair in seated mode."
        )
        Key("Small Movement Mode · " + if (p.options.small) "On" else "Off") {
            p.save("small" to (!p.options.small).toString())
        }
        Key("I’m ready", color = Lime) {
            p.save("safe" to "yes")
            p.begin()
        }
    }

@Composable
fun Results(p: Phone) =
    Page(p, "Results") {
        val g = p.match
        Tile {
            Tag(g.mode.title)
            Title("${g.score} PTS", 60, Lime)
            Title(if (g.finished) g.summary else "Session ended", 26)
            Copy(
                "Accuracy   ${g.accuracy}%\nSuccessful moves   ${g.hits} / ${g.attempts}\nCombinations   ${g.perfect}"
            )
            p.effort.average?.let { Copy("Mean pulse  ·  $it bpm. For play only.") }
            Title("+${p.earned} XP", 28, Violet)
        }
        if (g.finished) {
            val key = "best" + g.mode.name
            Copy("Personal best   " + p.prefs[key].orEmpty())
        }
        if (p.cooldown) Copy("Cool down. Rest your wrist, breathe and take a water break.", Ice)
        Key("Replay", color = Lime) { p.begin() }
        Key("Home") { p.go("Home") }
    }
