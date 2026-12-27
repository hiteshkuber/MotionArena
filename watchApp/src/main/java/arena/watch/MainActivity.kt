package arena.watch

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.wear.compose.material.*
import arena.*

val Lime = Color(0xFFC2FF4C)
val Ink = Color(0xFF0C1024)
val Muted = Color(0xFFC2C9E9)
val Coral = Color(0xFFFF705F)

class MainActivity : ComponentActivity() {
    val w by viewModels<Watch>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { MaterialTheme { Controller(w) } }
    }

    override fun onResume() {
        super.onResume()
        w.heart.visible = true
        w.heart.start()
        w.basis = arena.Q()
        w.needsAnchor = true
        w.sensors.start()
        w.link.start(w::heartbeat)
    }

    override fun onPause() {
        if (w.active) w.command("pause")
        w.heart.visible = false
        w.heart.stop()
        w.sensors.stop()
        w.link.stop()
        super.onPause()
    }
}

@Composable
fun Line(s: String, color: Color = Muted, size: Int = 13) {
    Text(
        s,
        fontSize = size.sp,
        color = color,
        textAlign = TextAlign.Center,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
fun Pad(s: String, color: Color = Lime, click: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = click)
            .heightIn(min = 43.dp)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Line(s, Ink, 14)
    }
}

@Composable
fun Controller(w: Watch) {
    val peer by w.link.peer.collectAsState()
    val sensor by w.sensors.state.collectAsState()
    key(w.page, peer.online) {
        Column(
            Modifier.fillMaxSize()
                .background(Ink)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (w.page !in listOf("Game", "Practice") || w.test || !peer.online)
                Line("MOTION ARENA", Lime, 12)
            if (!peer.online) {
                Line("Phone disconnected", Coral, 15)
                Line("Open the phone app and check Bluetooth.")
                Pad("Reconnect") { w.link.reconnect() }
            } else if (sensor != "Ready") {
                Line(sensor, Coral, 16)
                Line(
                    "Requires a Wear OS accelerometer and gyro. Check sensor access in Settings, then retry or use Phone Test Mode."
                )
                Pad("Retry") {
                    w.needsAnchor = true
                    w.sensors.start()
                }
            } else {
                if (w.page == "Calibration") {
                    Line(w.prompt, Color.White, 17)
                    if (w.countdown != "") Line(w.countdown, Lime, 26)
                    else {
                        Line(w.feedback.ifEmpty { "Follow the phone" })
                        Line("Return to face guard")
                    }
                    return@Column
                }
                if (w.page in listOf("Game", "Practice") && !w.test) {
                    val icon =
                        when (w.sport) {
                            Sport.BOXING -> "🥊"
                        }
                    Line("$icon  Connected", Lime, 12)
                    Line(if (w.paused) "Paused" else w.last, Color.White, 16)
                    Line("Effort  ${(w.effort*100).toInt()}%")
                    Pad(if (w.paused) "Resume" else "Ⅱ  Pause") {
                        w.command(if (w.paused) "resume" else "pause")
                    }
                    Pad("Stop session", Coral) { w.command("stop") }
                    return@Column
                }
                Line(w.sport.label() + "  •  Online", Color.White, 14)
                if (w.page in listOf("Home", "Connection", "Results", "Setup"))
                    Pad("Start session") { w.command("start") }
                else Line("Continue on phone")
                if (w.page in listOf("Home", "Connection", "Settings"))
                    Pad("Calibrate", Muted) { w.command("calibrate") }
                var help by remember { mutableStateOf(false) }
                Pad("Help", Muted) { help = !help }
                if (help)
                    Line(
                        "Open both apps. Calibrate on the phone. Start in face guard. Use gentle motions and stop if uncomfortable."
                    )
                arena.watch.ui.Health(w)
            }
        }
    }
}
