package arena.phone

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import arena.phone.common.*
import arena.phone.ui.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    val p by viewModels<Phone>()
    private val effects by lazy { Feedback(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            LaunchedEffect(p) {
                while (true) {
                    delay(1000)
                    p.advanceReminder()
                }
            }
            MaterialTheme(
                colorScheme = darkColorScheme(primary = Lime, background = Ink, surface = Panel)
            ) {
                Box(Modifier.fillMaxSize().background(Ink).safeDrawingPadding()) {
                    key(p.screen) {
                        BackHandler(p.screen != "Home") { p.back() }
                        when (p.screen) {
                            "Splash" -> {
                                LaunchedEffect(p.ready) {
                                    if (p.ready) {
                                        delay(1300)
                                        p.go("Home")
                                    }
                                }
                                Column(
                                    Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Image(
                                        androidx.compose.ui.res.painterResource(
                                            arena.phone.R.drawable.mark
                                        ),
                                        "Motion Arena logo",
                                        Modifier.size(94.dp),
                                    )
                                    Title("Motion Arena", 60, Lime)
                                    Copy("Checking watch connection…")
                                }
                            }
                            "Connection" -> Connection(p)
                            "Calibration" -> arena.phone.calibration.Wizard(p)
                            "Game" -> Play(p)
                            "Results" -> Results(p)
                            "Safety" -> Safety(p)
                            "Diagnostics" -> arena.phone.data.Diagnostics(p)
                            "Sports" -> Sports(p)
                            "Setup" -> Setup(p)
                            "Settings" -> arena.phone.settings.Settings(p)
                            "Practice" -> Practice(p)
                            "Guide" -> Guide(p)
                            else -> Home(p)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        effects.start()
        p.feedbackSink = effects
        p.link.start(p::state)
    }

    override fun onPause() {
        p.pause("Phone inactive")
        p.link.stop()
        p.feedbackSink = null
        effects.close()
        super.onPause()
    }
}

@Composable
fun Connection(p: Phone) =
    Page(p, "Watch connection") {
        val peer by p.link.peer.collectAsState()
        Tile {
            Tag(if (peer.online) "Connected" else "Disconnected", if (peer.online) Lime else Coral)
            Title(peer.name.ifEmpty { "No watch detected" }, 26)
            Copy(
                "Wearable link  ·  " +
                    if (peer.id.isBlank()) "Unavailable" else "Paired node detected"
            )
            Copy("Last message  ·  ${p.lastMessage}")
            Copy(
                "Motion sensors  ·  " +
                    if (peer.online) p.status.optString("sensor", "Checking") else "Unknown"
            )
            Copy("Motion permission  ·  Standard motion sensors need no runtime grant.")
            if (peer.online && p.status.optString("sensor") != "Ready")
                Copy(
                    "Wear OS requires both an accelerometer and a gyroscope. Check watch sensor access, then retry or use Phone Test Mode.",
                    Coral,
                )
            if (peer.online && !p.calibrated) Key("Calibrate") { p.go("Calibration") }
            Copy("Health access  ·  " + p.status.optString("health", "Off"))
            if (peer.problem.isNotEmpty()) Copy(peer.problem, Coral)
        }
        Copy(
            "Pair in Galaxy Wearable, turn Bluetooth on and open Motion Arena on your watch. Keep both apps visible. The Wearable link can also use Wi-Fi."
        )
        Key("Phone Test Mode") {
            p.test = true
            p.begin()
        }
        Key("Reconnect", color = Lime) { p.link.reconnect() }
    }
