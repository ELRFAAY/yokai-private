package eu.kanade.tachiyomi.ui.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import eu.kanade.tachiyomi.R
import kotlin.math.sin

/**
 * R: the little dragon that HANGS from the top edge while you read (Settings > R > "التنين المتدلّي").
 *
 * After some reading time he drops in from above and hangs from the top edge (swaying a little). If you drag him
 * and let go he FALLS with gravity (arms up), lands with the squash / bounce / dizzy / sitting frames of the E2 sheet
 * (`r_e2_*`), lies there for a moment and then walks off the side of the screen. If nobody touches him for about
 * 14 s he climbs back up by himself. Like [RReaderCobraView] it is a full-screen transparent overlay that only takes
 * a touch that lands ON the dragon, and it never shows while the reader menu is open.
 *
 * All pictures are the existing sheet frames (no body drawn in code). Hanging uses `r_mascot_scared` (hands up) until
 * the hanging pose of sheet S03 (bottom right, `branding/mascot-models/new-sheets-2026-11-29/`) is cut.
 */
class RReaderDropDragon(
    context: Context,
    private val enabled: () -> Boolean,
    private val canShow: () -> Boolean,
    private val sizeDp: () -> Int,
    private val afterMinutes: () -> Int,
) : View(context) {

    private enum class Mode { HIDDEN, DROP_IN, HANG, DRAG, FALL, LIE, WALK_OFF, CLIMB_UP }

    private val density = resources.displayMetrics.density
    private val handler = Handler(Looper.getMainLooper())
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val bitmaps = HashMap<Int, Bitmap?>()
    private val rect = RectF()
    private val hit = RectF()

    private var mode = Mode.HIDDEN
    private var modeSince = 0L
    private var lastFrame = 0L
    private var cx = 0f
    private var cy = 0f
    private var vx = 0f
    private var vy = 0f
    private var dragDx = 0f
    private var dragDy = 0f
    private var bounced = false
    private var walkDir = 1f
    private var tracker: VelocityTracker? = null

    // reading time counted only while the reader is in front
    private var running = false
    private var readMs = 0L
    private var resumedAt = 0L
    private var target = -1L

    private fun bmp(id: Int): Bitmap? = bitmaps.getOrPut(id) {
        try {
            BitmapFactory.decodeResource(resources, id)
        } catch (e: Throwable) {
            null
        }
    }

    private fun sizePx() = sizeDp().coerceIn(40, 160) * density

    private fun topInset(): Float = ViewCompat.getRootWindowInsets(this)
        ?.getInsets(WindowInsetsCompat.Type.systemBars())?.top?.toFloat() ?: (24f * density)

    private fun hangCy() = topInset() + sizePx() * 0.42f
    private fun floorCy() = height - sizePx() * 0.5f - 14f * density

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val now = SystemClock.uptimeMillis()
            if (mode == Mode.HIDDEN && enabled() && canShow()) {
                val total = readMs + (now - resumedAt)
                if (target < 0L) target = total + (afterMinutes().coerceIn(1, 60) * 60_000L * (0.8 + Math.random() * 0.4)).toLong()
                if (total >= target) {
                    appear(now)
                    // the next visit comes 12-20 minutes of reading later
                    target = total + 12 * 60_000L + (Math.random() * 8 * 60_000L).toLong()
                }
            }
            handler.postDelayed(this, 5000L)
        }
    }

    fun onActivityResume() {
        running = true
        resumedAt = SystemClock.uptimeMillis()
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 5000L)
    }

    fun onActivityPause() {
        if (running) readMs += SystemClock.uptimeMillis() - resumedAt
        running = false
        handler.removeCallbacks(tick)
        hideNow()
    }

    private fun hideNow() {
        mode = Mode.HIDDEN
        tracker?.recycle()
        tracker = null
        hit.setEmpty()
        invalidate()
    }

    private fun appear(now: Long) {
        if (width == 0 || height == 0) return
        val s = sizePx()
        cx = s * 0.8f + (Math.random() * (width - s * 1.6f).coerceAtLeast(1f)).toFloat()
        cy = -s
        vx = 0f
        vy = 0f
        bounced = false
        mode = Mode.DROP_IN
        modeSince = now
        lastFrame = now
        invalidate()
    }

    private fun step(now: Long, dt: Float) {
        val s = sizePx()
        when (mode) {
            Mode.DROP_IN -> {
                cy += 900f * density * dt
                if (cy >= hangCy()) {
                    cy = hangCy()
                    mode = Mode.HANG
                    modeSince = now
                }
            }
            Mode.HANG -> if (now - modeSince > 14_000L) {
                mode = Mode.CLIMB_UP
                modeSince = now
            }
            Mode.DRAG -> Unit // follows the finger (onTouchEvent)
            Mode.FALL -> {
                vy += 3000f * density * dt
                cy += vy * dt
                cx += vx * dt
                vx *= (1f - 0.6f * dt).coerceAtLeast(0f)
                if (cx < s / 2) {
                    cx = s / 2
                    vx = -vx * 0.5f
                } else if (cx > width - s / 2) {
                    cx = width - s / 2
                    vx = -vx * 0.5f
                }
                val floor = floorCy()
                if (cy >= floor) {
                    cy = floor
                    if (!bounced && vy > 700f * density) {
                        vy = -vy * 0.3f
                        bounced = true
                    } else {
                        vy = 0f
                        vx = 0f
                        mode = Mode.LIE
                        modeSince = now
                    }
                }
            }
            Mode.LIE -> if (now - modeSince > 2600L) {
                mode = Mode.WALK_OFF
                modeSince = now
                walkDir = if (cx < width / 2f) -1f else 1f
            }
            Mode.WALK_OFF -> {
                cx += walkDir * 230f * density * dt
                if (cx < -s || cx > width + s) hideNow()
            }
            Mode.CLIMB_UP -> {
                cy -= 600f * density * dt
                if (cy < -s) hideNow()
            }
            Mode.HIDDEN -> Unit
        }
    }

    private fun currentBitmap(now: Long): Bitmap? {
        val id = when (mode) {
            Mode.HIDDEN -> return null
            Mode.DROP_IN, Mode.HANG, Mode.CLIMB_UP -> R.drawable.r_mascot_scared
            Mode.DRAG -> R.drawable.r_mascot_shock
            Mode.FALL -> if (bounced) R.drawable.r_e2_4 else if ((now / 120L) % 2L == 0L) R.drawable.r_e2_0 else R.drawable.r_e2_1
            Mode.LIE -> when (val t = now - modeSince) {
                in 0L..129L -> R.drawable.r_e2_2 // squash + dust
                in 130L..269L -> R.drawable.r_e2_3 // max squash
                in 270L..519L -> R.drawable.r_e2_4 // bounce, dizzy
                in 520L..799L -> R.drawable.r_e2_5 // small bounce, relieved
                in 800L..1299L -> R.drawable.r_e2_6 // shaking his head
                else -> if (t >= 0L) R.drawable.r_e2_7 else R.drawable.r_e2_2 // sitting, waving
            }
            Mode.WALK_OFF -> R.drawable.r_mascot_happy
        }
        return bmp(id)
    }

    override fun onDraw(canvas: Canvas) {
        if (mode == Mode.HIDDEN) return
        val now = SystemClock.uptimeMillis()
        val dt = ((now - lastFrame) / 1000f).coerceIn(0.001f, 0.033f)
        lastFrame = now
        if (!enabled() || !canShow()) {
            hideNow()
            return
        }
        step(now, dt)
        val b = currentBitmap(now)
        if (b == null || mode == Mode.HIDDEN) return
        val s = sizePx()
        rect.set(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2)
        canvas.save()
        if (mode == Mode.HANG) canvas.rotate(sin(now / 380f) * 5f, cx, cy - s / 2) // swings from his hands
        canvas.drawBitmap(b, null, rect, paint)
        canvas.restore()
        hit.set(rect)
        postInvalidateOnAnimation()
    }

    /** Only a touch that lands ON the hanging dragon is taken; everything else goes through to the reader. */
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (mode != Mode.HANG && mode != Mode.CLIMB_UP) return false
                if (!hit.contains(e.x, e.y)) return false
                mode = Mode.DRAG
                dragDx = cx - e.x
                dragDy = cy - e.y
                tracker?.recycle()
                tracker = VelocityTracker.obtain().also { it.addMovement(e) }
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> if (mode == Mode.DRAG) {
                tracker?.addMovement(e)
                val s = sizePx()
                cx = (e.x + dragDx).coerceIn(s / 2, width - s / 2)
                cy = (e.y + dragDy).coerceIn(s / 2, floorCy())
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (mode == Mode.DRAG) {
                tracker?.computeCurrentVelocity(1000)
                val limit = 2500f * density
                vx = ((tracker?.xVelocity ?: 0f) * 0.6f).coerceIn(-limit, limit)
                vy = ((tracker?.yVelocity ?: 0f) * 0.6f).coerceIn(-limit, limit)
                tracker?.recycle()
                tracker = null
                bounced = false
                mode = Mode.FALL
                modeSince = SystemClock.uptimeMillis()
                return true
            }
        }
        return mode == Mode.DRAG
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        tracker?.recycle()
        tracker = null
        super.onDetachedFromWindow()
    }
}
