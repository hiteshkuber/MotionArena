package arena.phone.data

import androidx.compose.runtime.*
import arena.phone.*
import arena.phone.common.*
import kotlinx.coroutines.*

@Composable
fun Diagnostics(p: Phone) =
    Page(p, "Diagnostics") {
        val peer by p.link.peer.collectAsState()
        Tile {
            Tag("Watch link")
            Copy(
                "Node  ·  ${peer.name} ${peer.id}\nBattery  ·  ${p.status.optInt("battery")}%\nRound trip  ·  ${p.latency} ms\nSensor  ·  ${p.status.optString("sensor")}"
            )
            p.pulse?.let { Copy("Heart rate  ·  $it bpm") }
        }
        val d = p.diagnostics
        Tile {
            Tag("Sensor trace   /   10 Hz")
            Copy(
                "Accel m/s²   ${d.optString("accel","—")}\nGyro rad/s   ${d.optString("gyro","—")}\nFiltered   ${d.optString("filtered","—")}"
            )
            Copy(
                "Detected  ·  ${d.optString("action","—")}\nConfidence  ·  ${d.optDouble("confidence",0.0)}"
            )
            p.lastMove?.let {
                Copy(
                    "Last movement  ·  ${it.action}   ${it.timestamp}\nSpeed  ·  ${it.speed}\nRotation  ·  ${it.rotation}"
                )
            }
        }
        Copy(
            "Keep the watch open. Recording replaces the prior 10-second trace in app-private files. No heart data is recorded."
        )
        if (!p.recording) Key("Record 10 seconds", color = Lime) { p.record() }
        Copy(p.traceStatus)
    }
