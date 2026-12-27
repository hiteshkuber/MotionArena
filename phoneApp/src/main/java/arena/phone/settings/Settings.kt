package arena.phone.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.Slider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import arena.phone.*
import arena.phone.common.*

@Composable
fun Settings(p: Phone) =
    Page(p, "Settings") {
        Tile {
            Tag("Feedback")
            listOf(
                    "sound" to "Sound",
                    "music" to "Music",
                    "vibrate" to "Vibration",
                    "small" to "Small Movement Mode",
                    "seated" to "Seated Mode",
                )
                .forEach { (k, label) ->
                    val on = p.prefs[k]?.toBoolean() ?: (k in listOf("vibrate", "sound", "music"))
                    Key(
                        label + "   ·   " + if (on) "On" else "Off",
                        color = if (on) Lime else Edge,
                    ) {
                        p.save(k to (!on).toString())
                    }
                }
            Copy("Seated and small modes reduce the movement required. No footwork needed.")
        }
        Tile {
            var level by remember { mutableFloatStateOf(p.options.sensitivity) }
            Tag("Motion sensitivity   ${(level*100).toInt()}%")
            Slider(
                level,
                { level = it },
                onValueChangeFinished = { p.save("sensitivity" to level.toString()) },
            )
            Copy("Dominant hand")
            Choices(listOf("LEFT", "RIGHT"), p.options.hand) { p.save("hand" to it) }
            Copy("Watch wrist")
            Choices(listOf("LEFT", "RIGHT"), p.options.wrist) { p.save("wrist" to it) }
            Key("Recalibrate") { p.go("Calibration") }
        }
        var taps by remember { mutableIntStateOf(0) }
        Copy(
            "Motion Arena  ·  v2.0",
            mod = Modifier.clickable { if (++taps >= 7) p.go("Diagnostics") },
        )
        var confirm by remember { mutableStateOf(false) }
        if (confirm) {
            Copy(
                "Erase scores, XP and practice progress on this phone? Your settings and calibration will stay."
            )
            Key("Erase progress", color = Coral) {
                p.reset()
                confirm = false
            }
            Key("Cancel") { confirm = false }
        } else Key("Reset local progress") { confirm = true }
    }
