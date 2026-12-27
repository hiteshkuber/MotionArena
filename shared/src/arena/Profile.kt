package arena

import kotlin.math.*
import org.json.JSONObject

data class CalibrationProfile(
    val watchWrist: String,
    val playingHand: String,
    val neutralQuaternion: Q,
    val neutralAcceleration: V,
    val forwardVector: V,
    val leftVector: V,
    val rightVector: V,
    val rotationAxis: V,
    val movementThreshold: Float,
    val punchThreshold: Float,
    val uppercutThreshold: Float,
    val rotationThreshold: Float,
    val calibrationTimestamp: Long,
    val calibrationVersion: Int,
) {
    val up
        get() = neutralAcceleration.unit()

    fun axes(local: V) = V(local dot rightVector, local dot forwardVector, local dot up)

    fun encode() =
        JSONObject()
            .put("w", watchWrist)
            .put("h", playingHand)
            .put("q", neutralQuaternion.json())
            .put("a", neutralAcceleration.json())
            .put("f", forwardVector.json())
            .put("l", leftVector.json())
            .put("r", rightVector.json())
            .put("axis", rotationAxis.json())
            .put("m", movementThreshold)
            .put("p", punchThreshold)
            .put("s", uppercutThreshold)
            .put("t", rotationThreshold)
            .put("date", calibrationTimestamp)
            .put("version", calibrationVersion)
            .toString()

    companion object {
        fun decode(raw: String?) =
            runCatching {
                    val j = JSONObject(raw!!)
                    fun v(name: String) = V.from(j.getJSONArray(name))
                    CalibrationProfile(
                        j.getString("w"),
                        j.getString("h"),
                        Q.from(j.getJSONArray("q")),
                        v("a"),
                        v("f"),
                        v("l"),
                        v("r"),
                        v("axis"),
                        j.f("m"),
                        j.f("p"),
                        j.f("s"),
                        j.f("t"),
                        j.getLong("date"),
                        j.getInt("version"),
                    )
                }
                .getOrNull()
    }
}

val steps =
    listOf(
        "Hold still",
        "Move forward",
        "Move backward",
        "Move left",
        "Move right",
        "Rotate clockwise",
        "Rotate counterclockwise",
        "Gentle jab",
        "Gentle cross",
        "Gentle uppercut",
        "Repeat uppercut",
        "Test · Forward",
        "Test · Left",
        "Test · Clockwise",
    )

data class Sample(
    val pose: Q,
    val gravity: V,
    val impulse: V,
    val spin: V,
    val noise: Float,
    val count: Int,
) {
    fun encode() =
        JSONObject()
            .put("q", pose.json())
            .put("g", gravity.json())
            .put("i", impulse.json())
            .put("s", spin.json())
            .put("n", noise)
            .put("count", count)

    companion object {
        fun read(j: JSONObject) =
            Sample(
                Q.from(j.getJSONArray("q")),
                V.from(j.getJSONArray("g")),
                V.from(j.getJSONArray("i")),
                V.from(j.getJSONArray("s")),
                j.f("n"),
                j.getInt("count"),
            )
    }
}
