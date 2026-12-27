package arena

import org.junit.Assert.*
import org.junit.Test

class ProtocolTest {
    @Test
    fun roundTrip() {
        val e =
            MotionEvent(session = 19, action = Action.UPPERCUT, confidence = .76f, heartRate = 84)
        val d = MotionEvent.parse(e.bytes())!!
        assertEquals(e.eventId, d.eventId)
        assertEquals(19L, d.session)
        assertEquals(e.action, d.action)
        assertEquals(e.heartRate, d.heartRate)
        assertNull(MotionEvent.parse(MotionEvent().bytes())!!.heartRate)
        assertNull(MotionEvent.parse(MotionEvent(confidence = 1.5f).bytes()))
        assertNull(MotionEvent.parse(byteArrayOf(0)))
    }

    @Test
    fun replay() {
        val ids = RecentIds()
        assertTrue(ids.fresh(10))
        assertFalse(ids.fresh(10))
        assertTrue(ids.fresh(12))
    }
}
