package arena

import org.junit.Assert.*
import org.junit.Test

class ModelTest {
    @Test
    fun distinctControls() {
        val all = Sport.entries.flatMap { it.moves() }
        assertEquals(listOf(Action.JAB, Action.CROSS, Action.UPPERCUT, Action.BLOCK), all)
    }
}
