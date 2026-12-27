package arena.phone.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.*
import arena.*
import arena.phone.*
import arena.phone.common.*
import arena.phone.game.*

@Composable
fun Home(p: Phone) {
    val peer by p.link.peer.collectAsState()
    val xp = p.prefs["xp"]?.toIntOrNull() ?: 0
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(arena.phone.R.drawable.mark),
                "Motion Arena logo",
                Modifier.size(43.dp),
            )
            Spacer(Modifier.width(7.dp))
            Tag("Level ${1+xp/250}")
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.clip(Round)
                    .background(Panel)
                    .clickable { p.go("Connection") }
                    .padding(12.dp)
            ) {
                Tag(
                    if (peer.online) "● Watch online" else "○ Connect watch",
                    if (peer.online) Lime else Muted,
                )
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.48f).clip(Round)) {
            val unit = maxWidth.value / 360
            val res = LocalContext.current.resources
            val art = remember { Art(res) }
            Canvas(Modifier.fillMaxSize()) {
                art.render(
                    drawContext.canvas.nativeCanvas,
                    size.width,
                    size.height,
                    Boxing(0),
                    true,
                )
                drawRect(Brush.horizontalGradient(listOf(Ink, Color.Transparent)))
            }
            Column(Modifier.padding(start = (16 * unit).dp, top = (20 * unit).dp)) {
                Tag("Boxing", Ice)
                Title("Motion", (62 * unit).toInt())
                Title("Arena", (76 * unit).toInt(), Lime, Modifier.offset(y = (-19 * unit).dp))
            }
            Copy(
                "First-person boxing",
                Color.White,
                (13 * unit).toInt().coerceAtLeast(11),
                Modifier.align(Alignment.BottomStart).padding(16.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Fight", "Training").forEachIndexed { i, label ->
                Row(
                    Modifier.weight(if (i == 0) 1.2f else 1f)
                        .clip(Round)
                        .background(if (i == 0) Lime else Violet)
                        .clickable {
                            p.mode = Mode.FIGHT
                            p.test = false
                            p.go(if (i == 1) "Sports" else "Setup")
                        }
                        .padding(horizontal = 16.dp, vertical = 17.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Title(label, if (i == 0) 27 else 24, Ink, Modifier.weight(1f))
                    Canvas(Modifier.size(19.dp)) {
                        val v = size.width
                        val path =
                            Path().apply {
                                moveTo(0f, 0f)
                                lineTo(v, v / 2)
                                lineTo(0f, v)
                                close()
                            }
                        if (i == 0) drawPath(path, Ink)
                        else {
                            drawCircle(
                                Ink,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(v * .14f),
                            )
                            drawCircle(Ink, v * .2f)
                        }
                    }
                }
            }
        }
        Tile {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Tag("Recent score", Muted)
                Tag("${xp%250} / 250 XP", Lime)
            }
            Title(p.prefs["recent"] ?: "No matches yet", 25)
            Meter((xp % 250) / 250f)
        }
        listOf(
                "How to Play" to "Guide",
                "Watch Connection" to "Connection",
                "Calibration" to "Calibration",
                "Settings" to "Settings",
            )
            .chunked(2)
            .forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { (label, page) ->
                        Key(label, Modifier.weight(1f), Panel) { p.go(page) }
                    }
                }
            }
        Key("Phone Test Mode", color = Edge) {
            p.test = true

            p.mode = Mode.FIGHT
            p.go("Setup")
        }
    }
}

@Composable
fun Sports(p: Phone) =
    Page(p, "Training Arena") {
        Mode.entries.drop(1).forEach { m ->
            Tile {
                Key(m.title, color = Ice) {
                    p.mode = m
                    p.go("Setup")
                }
                Copy(m.goal)
            }
        }
    }

@Composable
fun Setup(p: Phone) =
    Page(p, p.mode.title) {
        Choices(listOf("Watch", "Phone test"), if (p.test) "Phone test" else "Watch") {
            p.test = it != "Watch"
        }
        Copy(p.mode.goal)
        if (p.mode == Mode.FIGHT || p.mode == Mode.DEFENSE) {
            val levels = listOf("Easy", "Normal", "Hard")
            Choices(levels, levels[p.difficulty]) { p.difficulty = levels.indexOf(it) }
        }
        if (!p.test)
            Copy(
                "Prop your phone upright beyond reach of your punches. Start with your watch fist still in front of your cheek."
            )
        Copy("Personal best  ·  " + (p.prefs["best" + p.mode.name] ?: "—"))
        Key(
            when {
                !p.test && !p.connected -> "Connect watch"
                !p.test && !p.calibrated -> "Calibrate"
                p.mode == Mode.FIGHT -> "Start match"
                else -> "Start training"
            },
            color = Lime,
        ) {
            p.begin()
        }
        Key("Training Arena") { p.go("Sports") }
        Key("Learn moves") {
            p.practice = true
            p.begin()
        }
        Key("How to Play") { p.go("Guide") }
    }
