package arena

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.arenaData by preferencesDataStore(name = "motion_arena")

interface SettingsRepository {
    suspend fun load(): Map<String, String>

    suspend fun save(values: Map<String, String>)
}

class LocalSettings(context: Context) : SettingsRepository {
    private val store = context.applicationContext.arenaData

    override suspend fun load() =
        store.data.first().asMap().mapKeys { it.key.name }.mapValues { it.value.toString() }

    override suspend fun save(values: Map<String, String>) {
        store.edit { prefs -> values.forEach { (k, v) -> prefs[stringPreferencesKey(k)] = v } }
    }
}

data class Options(
    val wrist: String = "LEFT",
    val hand: String = "RIGHT",
    val sensitivity: Float = .5f,
    val small: Boolean = false,
    val seated: Boolean = false,
    val vibrate: Boolean = true,
) {
    val confidence
        get() = .75f - .3f * sensitivity

    val scale
        get() = (1.25f - .5f * sensitivity) * (if (small || seated) .62f else 1f)

    fun map() =
        mapOf(
            "wrist" to wrist,
            "hand" to hand,
            "sensitivity" to sensitivity.toString(),
            "small" to small.toString(),
            "seated" to seated.toString(),
            "vibrate" to vibrate.toString(),
        )

    companion object {
        fun read(m: Map<String, String>) =
            Options(
                m["wrist"] ?: "LEFT",
                m["hand"] ?: "RIGHT",
                m["sensitivity"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: .5f,
                m["small"].toBoolean(),
                m["seated"].toBoolean(),
                m["vibrate"] != "false",
            )
    }
}
