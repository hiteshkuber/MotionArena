package arena

import arena.phone.calibration.*
import org.junit.Assert.*
import org.junit.Test

class CalibrationTest {
    val f = V(y = .48f)
    val r = V(.48f)
    val spin = V(z = .6f)

    fun sample(v: V = V(), rot: V = V()) = Sample(Q(), V(z = 9.8f), v, rot, 0f, 98)

    @Test
    fun retryAndPass() {
        val c = CalibrationManager()
        c.step = 0
        fun submit(s: Sample) = c.accept(s, Options(), 2)
        submit(sample().copy(noise = 3f))
        assertEquals(0, c.step)
        listOf(
                sample(),
                sample(f),
                sample(f * (-1f)),
                sample(r * (-1f)),
                sample(r),
                sample(rot = spin),
                sample(rot = spin * (-1f)),
                sample(f),
                sample(f),
                sample(V(z = .48f)),
                sample(V(z = .48f)),
            )
            .forEach { submit(it) }
        repeat(3) { submit(sample(r)) }
        assertEquals(11, c.step)
        submit(sample(f))
        submit(sample(r))
        val profile = submit(sample(rot = spin))!!
        assertEquals(3, profile.calibrationVersion)
        assertEquals(profile, CalibrationProfile.decode(profile.encode()))
        assertEquals(1f, profile.forwardVector.y, .001f)
    }
}
