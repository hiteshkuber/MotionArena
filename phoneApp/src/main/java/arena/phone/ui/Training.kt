package arena.phone.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import arena.*
import arena.Action.*
import arena.phone.*
import arena.phone.common.*
import kotlin.math.*
import kotlinx.coroutines.delay

fun Action.instruction() =
    when (this) {
        JAB -> "Punch straight forward with a steady wrist."
        CROSS -> "Punch forward with a gentle wrist turn."
        UPPERCUT -> "Lift your fist in a short upward arc."
        BLOCK ->
            "Hold your calibrated fist by your cheek for 0.35 seconds. Moving opens your guard."
        else -> "Return to guard."
    }

@Composable
fun Guide(p: Phone) =
    Page(p, "How to Play") {
        Tile {
            Title("Before you start", 25)
            Copy(
                "Pair through Galaxy Wearable. Fit the strap snugly, just above the wrist bone. Open Motion Arena on both devices and check Watch Connection. Prop up the phone outside punching range."
            )
            Copy(
                "Clear your space. Keep away from people and furniture. Use gentle, short motions. Stop for pain, dizziness or discomfort. This game is not a medical device."
            )
            Copy(
                "Choose Calibration. Hold your watch fist by your cheek, start the countdown, then move on GO. Return slowly to that same position between actions. Use the watch arm even if it differs from your dominant hand."
            )
            Copy(
                "For seated play, use a stable chair and turn on Seated Mode. For testing, choose Phone Test Mode and tap the action buttons."
            )
        }
        Tile {
            Title("Boxing", 30, Lime)
            p.sport.moves().forEach { Copy(it.label() + "  ·  " + it.instruction()) }
            Copy(
                "The watch estimates guard from stillness and orientation. It cannot measure your distance from your face. In phone test mode hold Guard to block."
            )
            Title("Combinations", 24, Ice)
            Copy(
                "Within 1.5 seconds per punch, try jab → cross, double jab → cross, jab or cross → uppercut, or jab → cross → uppercut. After a successful block, counter with cross or jab → cross."
            )
        }
        Tile {
            Title("Troubleshooting", 26)
            Copy(
                "No watch? Check Bluetooth, pairing, Play services and both apps, then tap Reconnect. Wear OS with an accelerometer and gyro is required. For missing permissions check Settings → Apps → Motion Arena → Permissions and sensor privacy controls."
            )
            Copy(
                "Missed motion? Return to guard, raise sensitivity or enable Small Movement Mode. Repeat calibration if you change wrists. Lower sensitivity if you see extra hits. Keep both screens awake. Pause anytime on either device."
            )
        }
    }

@Composable
fun Practice(p: Phone) =
    Page(p, "Practice") {
        val moves = p.sport.moves()
        val a = moves.getOrNull(p.index)
        val peer by p.link.peer.collectAsState()
        LaunchedEffect(peer.online, p.status, p.paused) {
            if (!p.test && !p.connected && !p.paused)
                p.pause("Watch disconnected. Open the watch app and check sensors.")
        }
        if (p.paused) {
            Copy(p.reason, Coral)
            if (!p.test) Key("Reconnect") { p.link.reconnect() }
            Key("Resume", color = Lime) { p.resume() }
            Key("Stop session") { p.go("Home") }
            return@Page
        }
        Tag(
            "${p.sport.label()}  ·  ${p.index} / ${moves.size}  ·  " +
                if (p.test) "Phone Test Mode" else "Watch"
        )
        Meter(p.index.toFloat() / moves.size)
        if (a == null) {
            Title("Practice complete!", 34, Lime)
            Key("Again") {
                p.index = 0
                p.feedback = ""
                p.sync()
            }
            Key("Home", color = Lime) { p.go("Home") }
            return@Page
        }
        LaunchedEffect(a, p.feedback) {
            delay(7500)
            if (p.feedback != "Try again · Start from guard position")
                p.feedback = "Try again · Start from guard position"
        }
        Tile {
            Title(a.label(), 30)
            Copy(a.instruction(), Color.White)

            Copy(
                p.feedback.ifEmpty { "Start from guard position" },
                if (p.feedback.startsWith("Detected")) Lime else Ice,
            )
        }
        if (p.test) Controls(p)
        else Copy("Sensors  ·  ${p.status.optString("sensor")}   /   Missing moves? Recalibrate.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Key("Pause", Modifier.weight(1f), Coral) { p.pause("Practice paused") }
            Key("Recalibrate", Modifier.weight(1f)) { p.go("Calibration") }
        }
    }
