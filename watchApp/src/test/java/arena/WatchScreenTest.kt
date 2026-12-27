package arena

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import arena.watch.MainActivity
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w216dp-h216dp-round-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WatchScreenTest {
    @Test
    fun watchFlow() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = controller.get()
        val view = a.window.decorView
        fun render(name: String) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(160, TimeUnit.MILLISECONDS)
            val side = View.MeasureSpec.makeMeasureSpec(432, View.MeasureSpec.EXACTLY)
            view.measure(side, side)
            view.layout(0, 0, 432, 432)
            val b = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(b))
            val file = File("build/screens/$name.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(file.length() > 1800)
            b.recycle()
        }
        render("Offline")
        a.w.link.peer.value = Peer("Phone", "test", true)
        a.w.sensors.state.value = "Ready"
        render("Controller")
        a.w.page = "Game"
        render("Session")
        controller.pause().stop().destroy()
    }
}
