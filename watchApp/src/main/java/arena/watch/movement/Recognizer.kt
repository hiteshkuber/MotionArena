package arena.watch.movement

import arena.*
import arena.Action.*
import kotlin.math.*

data class Result(
    val action: Action,
    val direction: V,
    val speed: Float,
    val rotation: Float,
    val confidence: Float,
    val cue: String,
)

/** Directions are right, forward and up in the player's learned reference frame. */
class MovementRecognizer {
    private var start = 0L
    private var last = 0L
    private var quiet = 0L
    private var readyAt = 0L
    private var velocity = V()
    private var peak = V()
    private var angle = 0f
    private var turn = 0f
    var guarding = false
        private set

    fun update(f: Frame, basis: Q, p: CalibrationProfile, o: Options, sport: Sport): Result? {
        val inv = basis.inv()
        val a = p.axes(inv.rotate(f.linear))
        val spin = inv.rotate(f.pose.rotate(f.gyro)) dot p.rotationAxis
        val active = a.length > .72f * o.scale || abs(spin) > .56f * o.scale
        val now = f.ms
        val dt = ((now - last) * .001f).coerceIn(.005f, .06f)
        last = now
        if (now < readyAt) return null
        if (active) quiet = 0L else if (quiet == 0L) quiet = now
        val neutral =
            abs((inv * f.pose).w) > .982f &&
                (f.gravity.unit() dot p.up) > .96f &&
                f.gyro.length < .45f
        if (!neutral) quiet = 0L
        if (guarding && (!neutral || active)) {
            guarding = false
            return Result(IDLE, V(), 0f, 0f, 1f, "")
        }
        if (start == 0L && !active) {
            if (!guarding && sport == Sport.BOXING && neutral && quiet > 0L && now - quiet >= 350) {
                guarding = true
                return Result(BLOCK, V(), 0f, 0f, 1f, "Guard")
            }
            return null
        }
        if (start == 0L) start = now
        velocity += a * dt
        angle += spin * dt
        if (abs(angle) > abs(turn)) turn = angle
        if (velocity.length > peak.length) peak = velocity
        val elapsed = now - start
        val slowing = peak.length > .065f && velocity.length < peak.length * .72f
        if (elapsed < 300 && !(elapsed >= 80 && (slowing || (quiet > 0 && now - quiet >= 55))))
            return null
        val result = classify(sport, peak, turn, p, o)
        start = 0
        velocity = V()
        peak = V()
        angle = 0f
        turn = 0f
        quiet = 0L
        readyAt = now + if (result.action == UNKNOWN) 150 else 315
        return result
    }

    fun classify(sport: Sport, v: V, r: Float, p: CalibrationProfile, o: Options): Result {
        val d = v.unit()
        val speed = v.length
        val t = r / (p.rotationThreshold * o.scale)
        val threshold = if (d.z > .62f) p.uppercutThreshold else p.punchThreshold
        val signal = speed / (threshold * o.scale)
        val twist = abs(t) >= 1f
        val action =
            when {
                signal < .55f -> UNKNOWN
                d.z > .62f -> UPPERCUT
                d.y > .60f -> if (twist) CROSS else JAB
                else -> UNKNOWN
            }
        val confidence = if (action == UNKNOWN) 0f else (.1f + .55f * signal).coerceIn(0f, 1f)
        val cue =
            when {
                speed < .045f && !twist -> "Movement too small"
                action == UNKNOWN -> "Wrong direction"
                confidence < o.confidence -> "Move a little faster"
                else -> "Great!"
            }
        return Result(
            if (confidence < o.confidence) UNKNOWN else action,
            d,
            speed,
            r,
            confidence,
            cue,
        )
    }
}
