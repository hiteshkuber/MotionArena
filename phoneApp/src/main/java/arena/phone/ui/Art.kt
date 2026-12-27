package arena.phone.ui

import android.content.res.Resources
import android.graphics.*
import arena.Action
import arena.phone.R
import arena.phone.game.*
import kotlin.math.*

class Art(res: Resources) {
    private val ring = BitmapFactory.decodeResource(res, R.drawable.ring)
    private val rival = BitmapFactory.decodeResource(res, R.drawable.rival)
    private val gear = BitmapFactory.decodeResource(res, R.drawable.gear)
    private val paint = Paint().apply { isFilterBitmap = false }
    private val target = RectF()
    private val src = Rect()

    private fun Canvas.sprite(
        atlas: Bitmap,
        i: Int,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        flip: Boolean = false,
    ) {
        val l = i % 2 * 627
        val top = if (i < 2) 0 else if (atlas === gear && i == 3) 661 else 625
        val bottom = if (i >= 2) 1254 else if (atlas === gear) 616 else 622
        src.set(l, top, l + 627, bottom)
        target.set(-w / 2, 0f, w / 2, h)
        save()
        translate(x, y)
        if (flip) scale(-1f, 1f)
        drawBitmap(atlas, src, target, paint)
        restore()
    }

    fun render(c: Canvas, width: Float, height: Float, g: Boxing, cover: Boolean = false) =
        with(c) {
            save()
            val t = g.time
            val h = height * 360 / width
            scale(width / 360, width / 360)
            target.set(0f, 0f, 360f, h)
            drawBitmap(ring, null, target, paint)
            val age = t - g.lastHit
            val hurt = t - g.impact
            val punch = sin(PI * (age / .36f).coerceIn(0f, 1f)).toFloat()
            val bob = sin(t * 4) * 4
            if (cover) {
                sprite(rival, 0, 278f, 8f, 426f, 426f)
            } else {
                if (g.bag) {
                    val speed = g.mode == Mode.SPEED
                    save()
                    rotate(g.swing * 57f, 180f, h * .13f)
                    val y = if (speed) h * .25f else h * .21f
                    paint.strokeWidth = 5f
                    paint.color = 0xff8487a5.toInt()
                    val w = if (speed) 175f else min(h * .61f, 440f)
                    val pivot = h * .13f
                    drawLine(180f, 0f, 180f, pivot, paint)
                    for (side in listOf(-1, 1)) {
                        val x = 180f + side * (if (speed) 0f else w * .098f)
                        val end = y + w * .052f
                        paint.color = 0xff242037.toInt()
                        paint.strokeWidth = 7f
                        drawLine(180f, pivot, x, end, paint)
                        paint.color = 0xffb0aec5.toInt()
                        paint.strokeWidth = 3f
                        drawLine(180f, pivot, x, end, paint)
                    }
                    sprite(gear, if (speed) 3 else 2, 180f, y, w, w)
                    restore()
                } else {
                    val i =
                        when {
                            hurt < 0.28f -> 1
                            age >= 0.11f && age <= 0.36f -> 2
                            g.warning -> 3
                            else -> 0
                        }
                    val w = min(800f, h * 1.12f) + (if (i == 1) 90 else 0)
                    sprite(rival, i, 180f + sin(t * 2) * 13, h * .245f + bob, w, w)
                }
                for (side in listOf(-1, 1)) {
                    val moving = side == (if (g.shot == Action.JAB) -1 else 1)
                    val u = if (moving) punch else 0f
                    val upper = moving && g.shot == Action.UPPERCUT
                    val y = if (g.guard) h * .355f else h * .65f + bob * (side)
                    val x =
                        180 + side * ((if (g.guard) 69f else 134f) - u * (if (upper) 126 else 100))
                    val top = y * (1 - u) + h * (if (upper) .29f else .34f) * u
                    save()
                    translate(x, top)
                    rotate(-side * u * (if (upper) 8 else 21).toFloat())
                    val w = if (g.guard) 224f else 246f + 26 * u
                    sprite(
                        gear,
                        if (u > 0.32f) 1 else 0,
                        0f,
                        0f,
                        w,
                        max(w, (h - top) * 1.05f),
                        side > 0,
                    )
                    restore()
                }
                if (age >= 0.11f && age <= 0.34f) {
                    val f = (age - .11f) / .23f
                    for (i in 0..17) {
                        val a = i * 2.4f
                        val radius = 24 + f * (35 + 7 * (i % 5))
                        val x = 180 + radius * cos(a)
                        val y = h * .37f + radius * sin(a) + 30 * f * f
                        paint.color = if (i % 2 == 0) Color.WHITE else 0xffffca32.toInt()
                        drawRect(x, y, x + 7 * (1 - f), y + 7 * (1 - f), paint)
                    }
                }
                if (hurt < 0.20f) drawColor(if (g.blocked) 0x5533e8ff else 0x66ff2030)
            }
            restore()
        }
}
