package arena

import org.junit.Assert.*
import org.junit.Test

class FusionTest {
    @Test
    fun gravityAndGyro() {
        val f = Fusion()
        val g = V(z = 9.8f)
        var frame = f.update(1, g, V(), null)
        assertEquals(0f, frame.linear.length, .001f)
        repeat(50) { frame = f.update(it * 20L + 21, g, V(z = 1.5708f), g) }
        assertEquals(1f, frame.pose.rotate(V(1f)).y, .001f)
        assertEquals(0f, frame.linear.length, .001f)
    }
}
