package arena

import arena.phone.game.*
import org.junit.Assert.*
import org.junit.Test

class HealthTest {
    @Test
    fun optional() {
        val e = arena.phone.health.Effort()
        e.add(null)
        assertNull(e.average)
        e.add(100)
        e.add(104)
        assertEquals(102, e.average)
    }
}

class BoxingTest {
    @Test
    fun combos() {
        for ((sequence, name) in
            mapOf(
                "JC" to "One two",
                "JJC" to "Double jab cross",
                "JCU" to "Rising finish",
                "CU" to "Power lift",
                "JU" to "Pop up",
                "GC" to "Counter cross",
                "GJC" to "Guard break",
            )) {
            val g = Boxing(1)
            sequence.forEach {
                g.input(
                    MotionEvent(
                        action =
                            when (it) {
                                'J' -> Action.JAB
                                'C' -> Action.CROSS
                                'U' -> Action.UPPERCUT
                                else -> Action.BLOCK
                            }
                    )
                )
                repeat(if (it == 'G') 62 else 9) { g.tick(.05f) }
            }
            assertEquals(name, g.cue)
            assertFalse(g.guard)
        }
    }

    @Test
    fun guardRelease() {
        val g = Boxing(1)
        g.input(MotionEvent(action = Action.BLOCK))
        repeat(65) { g.tick(.05f) }
        assertEquals(100, g.health)
        g.input(MotionEvent(action = Action.IDLE))
        repeat(70) { g.tick(.05f) }
        assertTrue(g.health < 100)
    }

    @Test
    fun duration() {
        for (m in Mode.entries) {
            val g = Boxing(2, m)
            g.input(MotionEvent(action = Action.JAB))
            g.tick(.05f)
            if (g.bag) assertTrue(g.swing != 0f)
            repeat(2600) { g.tick(.05f) }
            assertEquals(m != Mode.FREE, g.finished)
            if (g.bag) assertEquals(100, g.health)
        }
    }
}
