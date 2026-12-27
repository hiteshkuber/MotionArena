package arena

import arena.Action.*
import arena.watch.movement.*
import org.junit.Assert.*
import org.junit.Test

class RecognizerTest {
    val p =
        CalibrationProfile(
            "LEFT",
            "RIGHT",
            Q(),
            V(z = 9.8f),
            V(y = 1f),
            V(-1f),
            V(1f),
            V(z = 1f),
            .1f,
            .2f,
            .2f,
            .2f,
            1,
            1,
        )
    val detector = MovementRecognizer()

    @Test
    fun actions() {
        fun action(s: Sport, v: V, r: Float = 0f) = detector.classify(s, v, r, p, Options()).action
        assertEquals(JAB, action(Sport.BOXING, V(y = .5f)))
        assertEquals(CROSS, action(Sport.BOXING, V(y = .5f), .3f))
        assertEquals(UNKNOWN, action(Sport.BOXING, V(y = .02f)))
        assertEquals(UPPERCUT, action(Sport.BOXING, V(z = .5f)))
        assertEquals(UNKNOWN, action(Sport.BOXING, V(), -.3f))
        assertEquals(.60f, Options().confidence, .001f)
    }

    @Test
    fun impulseProducesOneAction() {
        val results =
            (1..27).mapNotNull { n ->
                val a =
                    V(
                        y =
                            when (n) {
                                in 2..7 -> 4f
                                in 8..12 -> -4f
                                else -> 0f
                            }
                    )
                detector.update(
                    Frame(1000L + n * 20, V(), V(), p.neutralAcceleration, a, Q()),
                    Q(),
                    p,
                    Options(),
                    Sport.BOXING,
                )
            }
        assertEquals(listOf(JAB), results.map { it.action })
    }
}

class MotionWindowTest {
    @Test
    fun firstStrokeSurvivesReturn() {
        val frames =
            (1..100).map { n ->
                val a =
                    when (n) {
                        in 12..20 -> V(y = 3f)
                        in 21..29 -> V(y = -3f)
                        in 45..66 -> V(y = -4f)
                        else -> V()
                    }
                Frame(n * 20L, V(z = 9.8f), V(), V(z = 9.8f), a, Q())
            }
        val result = arena.watch.calibration.summarize(frames)
        assertEquals(.54f, result.impulse.y, .001f)
        assertEquals(9.8f, result.gravity.z, .01f)
        assertEquals(100, result.count)
    }

    @Test
    fun noRepeatGuard() {
        val p = RecognizerTest().p
        val d = MovementRecognizer()
        val actions =
            (1..80).mapNotNull {
                d.update(
                        Frame(20L * it, V(), V(), p.neutralAcceleration, V(), Q()),
                        Q(),
                        p,
                        Options(),
                        Sport.BOXING,
                    )
                    ?.action
            }
        assertEquals(listOf(BLOCK), actions)
    }
}

class GuardTest {
    @Test
    fun requiresCalibratedTiltAndReleases() {
        val p = RecognizerTest().p
        val d = MovementRecognizer()
        val events =
            (1..60).mapNotNull { n ->
                val gravity = if (n in 25..50) p.neutralAcceleration else V(y = 9.8f)
                d.update(
                        Frame(n * 20L, V(), V(), gravity, V(), Q()),
                        Q(),
                        p,
                        Options(),
                        Sport.BOXING,
                    )
                    ?.action
            }
        assertEquals(listOf(BLOCK, IDLE), events)
    }
}
