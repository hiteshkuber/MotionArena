package arena

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import arena.phone.MainActivity
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenTest {
    @Test
    fun phoneFlow() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val view = activity.window.decorView
        val p = activity.p
        fun render(name: String) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(130, TimeUnit.MILLISECONDS)
            view.measure(
                View.MeasureSpec.makeMeasureSpec(780, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1688, View.MeasureSpec.EXACTLY),
            )
            view.layout(0, 0, 780, 1688)
            val b = Bitmap.createBitmap(780, 1688, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(b))
            val file = File("build/screens/$name.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(file.length() > 5000)
            b.recycle()
        }
        render("Splash")
        p.go("Home")
        render("Home")
        p.test = true
        p.go("Sports")
        render("Sports")
        p.prefs = mapOf("music" to "false", "sound" to "false", "safe" to "yes")
        for (mode in listOf(arena.phone.game.Mode.FIGHT, arena.phone.game.Mode.FREE)) {
            p.mode = mode
            p.begin()
            assertEquals("Game", p.screen)
            p.status = org.json.JSONObject().put("sensor", "Ready")
            p.link.peer.value = p.link.peer.value.copy(online = true)
            p.test = false
            render(mode.name)
            p.input(MotionEvent(action = Action.JAB))
            render(mode.name + "Hit")
            p.test = true
            render(mode.name + "Test")
            assertTrue(p.match.score > 0)
            p.pause("Break")
            assertTrue(p.paused)
            p.end()
        }
        render("Results")
        p.practice = true
        p.begin()
        render("Practice")
        assertEquals(0, p.index)
        p.input(MotionEvent(action = Action.JAB))
        assertEquals(1, p.index)
        controller.pause().stop().destroy()
    }
}
