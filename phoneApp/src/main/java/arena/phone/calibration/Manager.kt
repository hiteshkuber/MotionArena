package arena.phone.calibration

import androidx.compose.runtime.*
import arena.*
import kotlin.math.*

class CalibrationManager {
    var step by mutableIntStateOf(-2)
    var feedback by mutableStateOf("")
    var waiting by mutableStateOf(false)
    var token by mutableLongStateOf(0L)
    private val samples = mutableListOf<Sample>()
    private var correct = 0
    val prompt
        get() =
            steps.getOrNull(step)
                ?: when (step) {
                    -2 -> "Watch wrist"
                    -1 -> "Playing hand"
                    else -> "Calibration complete"
                }

    fun fail(reason: String): Nothing? {
        feedback = reason
        waiting = false
        return null
    }

    fun accept(s: Sample, o: Options, version: Int): CalibrationProfile? {
        waiting = false
        if (s.count < 35) return fail("Too few readings. Check sensor access and retry.")
        if (step == 0 && (s.noise > .72f || s.gravity.length !in 8f..11f))
            return fail("Keep still for two seconds. Rest your elbow and retry.")
        val q = (samples.firstOrNull()?.pose ?: s.pose).inv()
        val up = (samples.firstOrNull()?.gravity ?: s.gravity).unit()
        fun motion(i: Int) = q.rotate(samples[i].impulse).flat(up).unit()
        val vector = q.rotate(s.impulse).flat(up)
        if (step in 1..10) {
            if (step in 5..6) {
                if (s.spin.length < .12f)
                    return fail("Rotation too small. Turn gently a little further.")
                if (step == 6 && (s.spin.unit() dot samples[5].spin.unit()) > -.25f)
                    return fail("Wrong direction. Turn the opposite way.")
            } else {
                if (step in 9..10 && (q.rotate(s.impulse).unit() dot up) < .62f)
                    return fail("Lift your watch fist upward for the uppercut.")
                if (s.impulse.length < .075f || (step <= 4 && vector.length < .06f))
                    return fail("Movement too small. Start from guard position and retry.")
                val d = vector.unit()
                if (
                    (step == 2 && (motion(1) dot d) > -.32f) ||
                        (step == 3 && abs(motion(1) dot d) > .78f) ||
                        (step == 4 && (motion(3) dot d) > -.32f)
                )
                    return fail("Wrong direction. Return to neutral before moving.")
            }
        }
        if (step <= 10) {
            samples.add(s)
            step++
            feedback = "Detected"
            return null
        }
        val forward = (motion(1) - motion(2)).unit()
        val right = (motion(4) - motion(3)).flat(forward).unit()
        val axis = q.rotate(samples[5].spin - samples[6].spin).unit()
        val movement =
            (samples.subList(1, 5).map { it.impulse.length }.average().toFloat() * .34f).coerceIn(
                .065f,
                .35f,
            )
        val turn = ((samples[5].spin.length + samples[6].spin.length) * .2f).coerceIn(.085f, .45f)
        val ok =
            when (step) {
                11 -> (vector dot forward) >= movement && (vector.unit() dot forward) > .54f
                12 -> (vector dot right) <= -movement && (vector.unit() dot right) < -.54f
                else -> (q.rotate(s.spin) dot axis) >= turn
            }
        if (ok) correct++
        feedback = if (ok) "Detected" else "Wrong direction or too small"
        step++
        if (step < steps.size) return null
        if (correct < 2) {
            step = 11
            correct = 0
            return fail(
                "Fewer than two matches. Start from guard position. Retry just the three tests."
            )
        }
        feedback = "Passed · $correct of 3"
        fun limit(i: Int) =
            ((samples[i].impulse.length + samples[i + 1].impulse.length) * .185f).coerceIn(
                .09f,
                .75f,
            )
        return CalibrationProfile(
            o.wrist,
            o.hand,
            samples[0].pose,
            samples[0].gravity,
            forward,
            right * (-1f),
            right,
            axis,
            movement,
            limit(7),
            limit(9),
            turn,
            System.currentTimeMillis(),
            version + 1,
        )
    }
}
