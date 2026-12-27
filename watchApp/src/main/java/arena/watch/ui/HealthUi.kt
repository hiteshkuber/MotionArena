package arena.watch.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.*
import arena.watch.*
import arena.watch.settings.*

@Composable
fun Health(w: Watch) {
    val h = w.heart
    var explain by remember { mutableStateOf(false) }
    var refused by remember { mutableStateOf(false) }
    val permission =
        rememberLauncherForActivityResult(RequestPermission()) { granted ->
            refused = !granted
            w.enableHealth(granted)
            explain = false
        }
    if (h.enabled && h.state != "Permission missing")
        Pad("Heart rate off", Muted) { w.enableHealth(false) }
    else if (!explain) Pad("Heart rate setup", Muted) { explain = true }
    else {
        Line(
            "Optional body sensor access reads your pulse during play for a phone summary. No medical use. Play works without it."
        )
        Pad("Enable") { permission.launch(BODY) }
        Pad("Skip", Muted) {
            w.enableHealth(false)
            explain = false
        }
    }
    if (refused || h.state == "Permission missing")
        Line("To retry, allow Body sensors in Settings → Apps → Motion Arena → Permissions.")
}
