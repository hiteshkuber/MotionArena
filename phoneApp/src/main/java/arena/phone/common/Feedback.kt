package arena.phone.common

import android.content.Context
import android.media.*
import android.os.*
import arena.phone.R

/** Resources belong to the foreground activity, not the retained game state. */
class Feedback(val context: Context) {
    private var player: MediaPlayer? = null
    private var pool: SoundPool? = null
    private var hit = 0
    private var miss = 0

    fun start() {
        pool =
            SoundPool.Builder()
                .setMaxStreams(3)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
        hit = pool!!.load(context, R.raw.hit, 1)
        miss = pool!!.load(context, R.raw.miss, 1)
    }

    fun music(enabled: Boolean) {
        if (enabled && player == null)
            player =
                MediaPlayer.create(context, R.raw.arena_loop)?.apply {
                    isLooping = true
                    setVolume(.21f, .21f)
                    start()
                }
        if (!enabled) {
            player?.release()
            player = null
        }
    }

    @Suppress("DEPRECATION")
    fun pulse(ok: Boolean, sound: Boolean, vibration: Boolean) {
        if (sound) pool?.play(if (ok) hit else miss, .78f, .78f, 0, 0, 1f)
        if (vibration)
            context
                .getSystemService(Vibrator::class.java)
                .vibrate(VibrationEffect.createOneShot(if (ok) 19 else 47, 100))
    }

    fun close() {
        music(false)
        pool?.release()
        pool = null
    }
}
