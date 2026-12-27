package arena.phone.calibration

import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import arena.*
import arena.phone.Phone
import arena.phone.R
import arena.phone.common.*

@Composable
fun Wizard(p: Phone) =
    Page(p, "Calibration") {
        val c = p.cal
        val peer by p.link.peer.collectAsState()
        Tag("Step ${(c.step+3).coerceAtMost(16)} / 16")
        Meter((c.step + 2) / 16f)
        Tile {
            Title(c.prompt, 32)
            when (c.step) {
                -2,
                -1 -> {
                    val key = if (c.step == -2) "wrist" else "hand"
                    Copy(
                        if (c.step == -2) "Wear the watch snugly. Which wrist is it on?"
                        else
                            "Choose your playing hand. Always move the watch arm. Clear the area and use short, gentle motions."
                    )
                    Choices(
                        listOf("LEFT", "RIGHT"),
                        if (key == "wrist") p.options.wrist else p.options.hand,
                    ) {
                        p.save(key to it)
                    }
                    Key("Next", color = Lime) {
                        c.step++
                        p.sync()
                    }
                }
                steps.size -> {
                    Copy(c.feedback, Lime)
                    Key("Done", color = Lime) { p.go("Home") }
                }
                else -> {
                    val seconds = if (c.waiting) p.calibrationSeconds else null
                    val timer =
                        when (seconds) {
                            null -> "Preview"
                            4,
                            3 -> "Ready  ·  ${seconds - 2}"
                            2,
                            1 -> if (c.step == 0) "Hold  ·  ${seconds}s" else "GO  ·  ${seconds}s"
                            0 -> "Checking…"
                            else -> "Waiting for watch…"
                        }
                    Title(timer, if (c.waiting) 32 else 20, if (c.waiting) Lime else Ice)
                    CalibrationDemo(c.step, p.options.wrist == "LEFT", seconds)
                    Copy(instruction(c.step))
                    if (c.feedback.isNotEmpty())
                        Copy(c.feedback, if (c.feedback == "Detected") Lime else Coral)
                    if (!peer.online || p.status.optString("sensor") != "Ready") {
                        Copy(
                            "Watch disconnected or sensors not ready. Open the watch app and check sensor access.",
                            Coral,
                        )
                        Key("Reconnect") { p.link.reconnect() }
                    } else if (!c.waiting)
                        Key(
                            if (c.feedback != "" && c.feedback != "Detected") "Retry step"
                            else "Start countdown",
                            color = Lime,
                        ) {
                            p.capture()
                        }
                }
            }
        }
        Copy(
            "Start with your watch fist by your cheek. Move once on GO, then return slowly to guard."
        )
    }

private fun instruction(step: Int) =
    when (step) {
        0 -> "Hold your watch fist upright beside your cheek for two seconds."
        1,
        11 -> "Reach straight toward the phone with a steady wrist."
        2 -> "Pull your elbow back a little. Keep your fist clear of your face."
        3,
        12 -> "Slide your watch fist to your left at cheek height."
        4 -> "Slide your watch fist to your right at cheek height."
        5,
        13 -> "Turn your wrist clockwise as you see it. Keep your elbow still."
        6 -> "Turn your wrist counterclockwise as you see it."
        7 -> "Make one short, quick forward jab. Keep your wrist steady."
        8 -> "Punch forward and gently turn your wrist inward."
        else -> "Lift your watch fist in a short upward arc, clear of your chin."
    }

@Composable
private fun CalibrationDemo(step: Int, left: Boolean, seconds: Int?) {
    val resources = LocalContext.current.resources
    val glove = remember(resources) { BitmapFactory.decodeResource(resources, R.drawable.gear) }
    val source = remember { Rect(0, 0, 627, 616) }
    val destination = remember { RectF(-46f, -39f, 46f, 53f) }
    val recording = seconds == 2 || seconds == 1
    val motion = remember(step, recording, seconds == null) { Animatable(0f) }
    LaunchedEffect(motion) {
        if (step == 0 || (seconds != null && !recording)) return@LaunchedEffect
        do {
            if (!recording) kotlinx.coroutines.delay(450)
            motion.animateTo(1f, tween(if (step == 7) 260 else 550))
            kotlinx.coroutines.delay(230)
            motion.animateTo(0f, tween(750))
        } while (seconds == null)
    }

    Canvas(Modifier.fillMaxWidth().height(144.dp).background(Ink, Round)) {
        val unit = minOf(size.width / 280f, size.height / 150f)
        val amount = motion.value
        val turn =
            when (step) {
                5,
                13 -> 1f
                6 -> -1f
                else -> 0f
            }
        val side =
            when (step) {
                3,
                12 -> -1f
                4 -> 1f
                else -> 0f
            }
        val rising = step == 9 || step == 10
        val depth =
            when (step) {
                1,
                7,
                8,
                11 -> 1f
                2 -> -1f
                else -> 0f
            }
        val inward = if (left) 1f else -1f
        val start = Offset(140f - side * 47f, if (rising) 95f else 69f + depth * 14f)
        val delta = Offset(side * 94f, if (rising) -53f else -depth * 30f)
        val fist =
            start +
                delta * amount +
                Offset(if (rising) inward * 40f * amount * (1f - amount) else 0f, 0f)
        val twist = turn * 55f + if (step == 8) inward * 34f else 0f
        withTransform({
            translate(center.x - 140f * unit, center.y - 75f * unit)
            scale(unit, unit, Offset.Zero)
        }) {
            if (side != 0f || delta.y != 0f) {
                val offset = if (side != 0f) Offset(0f, -49f) else Offset(65f, 0f)
                val direction = delta / delta.getDistance()
                val tip = start + delta + offset + direction * 9f
                val wing = Offset(-direction.y, direction.x) * 7f
                drawLine(Lime, start + offset - direction * 9f, tip, 4f, StrokeCap.Round)
                for (sign in listOf(-1f, 1f)) drawLine(
                    Lime,
                    tip,
                    tip - direction * 10f + wing * sign,
                    4f,
                    StrokeCap.Round,
                )
            }
            if (twist != 0f) {
                val sign = if (twist > 0f) 1f else -1f
                val pivot = if (step == 8) Offset(72f, 73f) else start
                val radius = if (step == 8) 22f else 55f
                val tip = pivot + Offset(radius * sign, 0f)
                drawArc(
                    Ice,
                    -90f,
                    90f * sign,
                    false,
                    pivot - Offset(radius, radius),
                    Size(radius * 2, radius * 2),
                    style = Stroke(4f),
                )
                for (dx in listOf(-7f, 7f)) drawLine(
                    Ice,
                    tip,
                    tip + Offset(dx, -9f),
                    4f,
                    StrokeCap.Round,
                )
            }
            if (step == 0) drawCircle(Ice, 55f, start, style = Stroke(3f))
            val wrist = fist + Offset(0f, 39f)
            drawLine(Edge, Offset(start.x - inward * 22f, 165f), wrist, 32f, StrokeCap.Round)
            rotate(twist * amount, fist) {
                scale(1f - depth * .22f * amount, 1f - depth * .22f * amount, fist) {
                    translate(fist.x, fist.y) {
                        scale(inward, 1f, Offset.Zero) {
                            drawContext.canvas.nativeCanvas.drawBitmap(
                                glove,
                                source,
                                destination,
                                null,
                            )
                        }
                        drawRoundRect(Ink, Offset(-23f, 34f), Size(37f, 16f), CornerRadius(4f))
                        drawCircle(Ice, 11f, Offset(-5f, 42f))
                        drawCircle(Ink, 8f, Offset(-5f, 42f))
                        drawLine(Ice, Offset(-5f, 36f), Offset(-5f, 42f), 2f)
                    }
                }
            }
        }
    }
}
