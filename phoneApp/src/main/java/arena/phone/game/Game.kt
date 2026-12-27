package arena.phone.game

import arena.*
import arena.Action.*
import kotlin.math.*

enum class Mode(val title: String, val goal: String, val duration: Float = 30f) {
    FIGHT(
        "Fight",
        "Win two rounds by knockout or remaining health. Raise guard when the rival winds up.",
    ),
    FREE("Free training", "Practice on the heavy bag without a timer. Finish when ready.", 0f),
    COMBOS("Combo drills", "Follow each sequence in order. Keep gaps under 1.5 seconds.", 60f),
    SPEED("Speed bag", "Chain quick punches less than a second apart for bonus points."),
    HEAVY("Heavy bag", "Land crosses and uppercuts for double points.", 60f),
    DEFENSE("Defense", "Guard each incoming punch, then counter within 1.5 seconds.", 45f),
    ENDURANCE(
        "Endurance",
        "Keep punching for two minutes. Pace yourself and recover in guard.",
        120f,
    ),
}

private val chains =
    linkedMapOf(
        "JCU" to "Rising finish",
        "JJC" to "Double jab cross",
        "GJC" to "Guard break",
        "JC" to "One two",
        "JU" to "Pop up",
        "CU" to "Power lift",
        "GC" to "Counter cross",
    )
private val drills = listOf("JC", "JU", "CU", "JJC", "JCU")

class Boxing(val difficulty: Int, val mode: Mode = Mode.FIGHT) {
    val bag = mode != Mode.FIGHT && mode != Mode.DEFENSE
    var time = 0f
    var remaining = mode.duration
    var round = 1
    var wins = 0
    var losses = 0
    var score = 0
    var attempts = 0
    var hits = 0
    var perfect = 0
    val accuracy
        get() = 100 * hits / max(1, attempts)

    val xp
        get() = min(250, score / 10)

    var health = 100
    var enemy = 100
    var energy = 100f
    val effort
        get() = 1f - energy / 100

    var guard = false
    var finished = false
    val summary
        get() =
            if (mode != Mode.FIGHT) "Training complete"
            else if (wins > losses) "Victory" else if (wins == losses) "Draw" else "Defeat"

    var effect = 0
    var good = true
    var cue = ""
    var flash = 0f
    var interval = 0f
    var combo = 0
    var lastHit = -10f
    var shot = IDLE
    var impact = -10f
    var blocked = false
    var blocks = 0
    var swing = 0f
    private var velocity = 0f
    private var attackAt = 3f
    private var chain = ""
    private var drill = 0
    private var progress = 0
    private var counterUntil = -1f
    val warning
        get() = !bag && interval <= 0 && attackAt - time < 1.55f - .22f * difficulty

    val prompt
        get() =
            when {
                interval > 0 -> cue
                warning -> if (guard) "Hold guard" else "Block now!"
                flash > 0 -> cue
                mode == Mode.COMBOS ->
                    drills[drill]
                        .mapIndexed { i, c ->
                            if (i < progress) "✓"
                            else
                                when (c) {
                                    'J' -> "Jab"
                                    'C' -> "Cross"
                                    else -> "Upper"
                                }
                        }
                        .joinToString(" › ")
                guard -> "Guard up"
                else -> "Open"
            }

    private fun signal(text: String, ok: Boolean = true) {
        effect++
        good = ok
        cue = text
        flash = .58f
    }

    fun input(e: MotionEvent) {
        if (finished) return
        val a = e.action
        if (a == BLOCK || a == IDLE) {
            guard = a == BLOCK
            return
        }
        if (interval > 0 || a !in listOf(JAB, CROSS, UPPERCUT)) return
        guard = false
        attempts++
        val cost =
            when (a) {
                JAB -> 10
                CROSS -> 16
                else -> 19
            }
        if (energy < cost) {
            signal("Recover", false)
            return
        }
        energy -= cost
        val code =
            when (a) {
                JAB -> "J"
                CROSS -> "C"
                else -> "U"
            }
        if (time - lastHit > 1.5f) chain = ""
        if (time <= counterUntil) {
            chain = "G"
            counterUntil = -1f
        }
        chain = (chain + code).takeLast(3)
        val finish = chains.entries.firstOrNull { chain.endsWith(it.key) }
        if (finish != null) perfect++
        var points = cost + (finish?.key?.length ?: 0) * 10
        hits++
        combo++
        shot = a
        lastHit = time
        var label = finish?.value ?: a.label()
        when (mode) {
            Mode.COMBOS -> {
                val target = drills[drill]
                if (target[progress] == code.first()) progress++
                else {
                    progress = if (target.startsWith(code)) 1 else 0
                    label = "Retry"
                    points = 0
                }
                if (progress == target.length) {
                    points += 80
                    label = "Clean combo"
                    drill = (drill + 1) % drills.size
                    progress = 0
                }
            }
            Mode.SPEED -> points += min(combo, 12) * 3
            Mode.HEAVY -> if (a != JAB) points *= 2
            Mode.DEFENSE -> if (!chain.startsWith("G")) points = 0
            Mode.FIGHT -> enemy = max(0, enemy - cost / 2 - (finish?.key?.length ?: 0) * 2)
            else -> Unit
        }
        score += points
        velocity = (velocity + (if (a == JAB) -1 else 1) * cost * .065f).coerceIn(-2f, 2f)
        signal(label, points > 0)
        if (enemy == 0) bell()
    }

    private fun bell() {
        if (mode != Mode.FIGHT) {
            finished = true
            return
        }
        if (health > enemy) wins++ else if (health < enemy) losses++
        if (round == 3 || wins == 2 || losses == 2) {
            finished = true
            return
        }
        signal(
            if (health > enemy) "Round won" else if (health == enemy) "Even round" else "Round lost"
        )
        interval = 2f
    }

    fun tick(dt: Float) {
        if (finished) return
        time += dt
        flash -= dt
        if (interval > 0) {
            interval -= dt
            if (interval <= 0) {
                round++
                health = 100
                enemy = 100
                energy = 100f
                attackAt = time + 2.8f
                remaining = mode.duration
                counterUntil = -1f
            }
            return
        }
        if (time - lastHit > if (mode == Mode.SPEED) 1f else 1.5f) {
            combo = 0
            progress = 0
        }
        energy = min(100f, energy + dt * (if (guard) 26 else if (mode == Mode.ENDURANCE) 9 else 14))
        val k = if (mode == Mode.SPEED) 120f else 23f
        velocity -= dt * (k * swing + 3f * velocity)
        swing = (swing + velocity * dt).coerceIn(-.36f, .36f)
        if (!bag && time >= attackAt) {
            attackAt = time + 3.4f - .5f * difficulty + .35f * sin(time * 4)
            impact = time
            blocked = guard
            if (guard) {
                blocks++
                score += 30
                counterUntil = time + 1.5f
                signal("Blocked! Counter")
            } else {
                health = max(0, health - 12 - 5 * difficulty)
                combo = 0
                chain = ""
                signal("Hit!", false)
            }
        }
        if (mode.duration > 0) {
            remaining = max(0f, remaining - dt)
            if (remaining == 0f || (mode == Mode.FIGHT && health == 0)) bell()
        }
    }
}
