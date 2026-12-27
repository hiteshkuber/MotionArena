package arena

import java.util.concurrent.atomic.AtomicLong
import org.json.JSONObject

const val PATH = "/motion_arena/movement"
const val HEARTBEAT = 2000L
const val TIMEOUT = 6500L

private val serial = AtomicLong(System.currentTimeMillis() * 1000)

enum class Kind {
    HEART,
    STATE,
    MOVE,
    COMMAND,
    SAMPLE,
    DEBUG,
    FEEDBACK,
}

data class MotionEvent(
    val eventId: Long = serial.incrementAndGet(),
    val timestamp: Long = System.currentTimeMillis(),
    val sport: Sport = Sport.BOXING,
    val action: Action = Action.IDLE,
    val directionX: Float = 0f,
    val directionY: Float = 0f,
    val directionZ: Float = 0f,
    val speed: Float = 0f,
    val rotation: Float = 0f,
    val confidence: Float = 1f,
    val heartRate: Int? = null,
    val calibrationVersion: Int = 0,
    val kind: Kind = Kind.MOVE,
    val session: Long = 0,
    val data: JSONObject = JSONObject(),
) {
    fun bytes() =
        JSONObject()
            .put("id", eventId)
            .put("t", timestamp)
            .put("s", sport.name)
            .put("a", action.name)
            .put("x", directionX)
            .put("y", directionY)
            .put("z", directionZ)
            .put("v", speed)
            .put("r", rotation)
            .put("c", confidence)
            .put("hr", heartRate)
            .put("cal", calibrationVersion)
            .put("kind", kind.name)
            .put("session", session)
            .put("data", data)
            .toString()
            .toByteArray()

    companion object {
        fun parse(bytes: ByteArray) =
            runCatching {
                    require(bytes.size <= 32000)
                    val j = JSONObject(String(bytes, Charsets.UTF_8))
                    MotionEvent(
                        j.getLong("id"),
                        j.getLong("t"),
                        Sport.valueOf(j.getString("s")),
                        Action.valueOf(j.getString("a")),
                        j.f("x"),
                        j.f("y"),
                        j.f("z"),
                        j.f("v"),
                        j.f("r"),
                        j.f("c").also { require(it in 0f..1f) },
                        j.optInt("hr").takeIf { it > 0 },
                        j.getInt("cal"),
                        Kind.valueOf(j.getString("kind")),
                        j.getLong("session"),
                        j.getJSONObject("data"),
                    )
                }
                .getOrNull()
    }
}

fun JSONObject.f(key: String) = getDouble(key).toFloat().also { require(it.isFinite()) }

class RecentIds {
    private val seen = LinkedHashSet<Long>()

    fun fresh(id: Long): Boolean {
        if (!seen.add(id)) return false
        if (seen.size > 128) seen.remove(seen.first())
        return true
    }
}
