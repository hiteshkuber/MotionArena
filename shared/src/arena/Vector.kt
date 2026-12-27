package arena

import kotlin.math.*
import org.json.JSONArray

data class V(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(v: V) = V(x + v.x, y + v.y, z + v.z)

    operator fun minus(v: V) = V(x - v.x, y - v.y, z - v.z)

    operator fun times(k: Float) = V(x * k, y * k, z * k)

    infix fun dot(v: V) = x * v.x + y * v.y + z * v.z

    infix fun cross(v: V) = V(y * v.z - z * v.y, z * v.x - x * v.z, x * v.y - y * v.x)

    val length
        get() = sqrt(this dot this)

    fun unit() = this * (1f / length.coerceAtLeast(.0001f))

    fun mix(v: V, w: Float) = this * (1 - w) + v * w

    fun flat(up: V) = this - up * (this dot up)

    fun json() = JSONArray(listOf(x, y, z))

    companion object {
        fun from(a: JSONArray) =
            V(a.getDouble(0).toFloat(), a.getDouble(1).toFloat(), a.getDouble(2).toFloat())

        fun from(a: FloatArray) = V(a[0], a[1], a[2])
    }
}

data class Q(val w: Float = 1f, val v: V = V()) {
    operator fun times(b: Q) = Q(w * b.w - (v dot b.v), b.v * w + v * b.w + (v cross b.v))

    fun inv() = Q(w, v * (-1f))

    fun unit(): Q {
        val k = 1f / sqrt(w * w + (v dot v)).coerceAtLeast(.0001f)
        return Q(w * k, v * k)
    }

    fun rotate(a: V) = (this * Q(0f, a) * inv()).v

    fun json() = JSONArray().put(w).put(v.json())

    companion object {
        fun from(a: JSONArray) = Q(a.getDouble(0).toFloat(), V.from(a.getJSONArray(1)))

        fun turn(r: V) = Q(cos(r.length / 2), r.unit() * sin(r.length / 2))
    }
}

data class Frame(
    val ms: Long,
    val accel: V,
    val gyro: V,
    val gravity: V,
    val linear: V,
    val pose: Q,
)

/** Gyro integration in a local frame, corrected for tilt by gravity, never magnetic north. */
class Fusion {
    private var pose = Q()
    private var last = 0L
    private var gravity = V()
    private var vertical = V()
    private var filtered = V()

    fun update(ms: Long, a: V, g: V, gravitySensor: V?): Frame {
        val dt = ((ms - last) * .001f).coerceIn(0f, .06f)
        val delta = Q.turn(g * dt)
        gravity = gravitySensor ?: if (last == 0L) a else delta.inv().rotate(gravity).mix(a, .038f)
        if (vertical.length < .9f) vertical = gravity.unit()
        pose = (pose * delta).unit()
        val correction = pose.rotate(gravity.unit()) cross vertical
        pose = (Q.turn(correction * .04f) * pose).unit()
        filtered = filtered.mix(pose.rotate(a - gravity), .38f)
        last = ms
        return Frame(ms, a, g, gravity, filtered, pose)
    }
}
