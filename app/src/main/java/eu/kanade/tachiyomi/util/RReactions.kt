package eu.kanade.tachiyomi.util

import android.app.Activity
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.util.system.dpToPx
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * R (step 7): the small dragon's reaction stickers (`r_re_<name>`). A sticker pops over the screen for ~2 s (bounces in, wobbles, fades out; tap = gone).
 * Names: angry (combo broken) / cheer (level up) / heart (manga added to the library) / coffee (morning greeting) / bye (left the reader);
 * kiki, hysteric, point, smug, serious (mocking laugh, used inline by the end-of-chapter card); huff, shock, think, idea, scheme, party, stars spare.
 * [pending] is a sticker to show when the main screen is back (set while the reader is open); the strongest wins. Switch: `r_reactions`.
 */
object RReactions {
    private val RANK = listOf("cheer", "angry", "bye")

    @Volatile var pending: String? = null

    fun enabled(): Boolean = runCatching {
        Injekt.get<PreferencesHelper>().let { it.rReactions().get() && !it.rDragonsOff().get() }
    }.getOrDefault(false)

    /** keeps the strongest of the stickers waiting for the main screen */
    fun queue(name: String) {
        if (!enabled()) return
        val cur = pending
        // RANK: the lower the index, the stronger
        if (cur == null || RANK.indexOf(name) < RANK.indexOf(cur)) pending = name
    }

    fun popPending(activity: Activity) {
        val n = pending ?: return
        pending = null
        pop(activity, n)
    }

    /** once a day, 05:00-11:59, the first time the main screen shows */
    fun morningCoffee(activity: Activity) {
        if (!enabled()) return
        val prefs = runCatching { Injekt.get<PreferencesHelper>() }.getOrNull() ?: return
        val cal = java.util.Calendar.getInstance()
        if (cal.get(java.util.Calendar.HOUR_OF_DAY) !in 5..11) return
        val today = cal.get(java.util.Calendar.YEAR) * 1000 + cal.get(java.util.Calendar.DAY_OF_YEAR)
        if (prefs.rCoffeeDay().get() == today) return
        prefs.rCoffeeDay().set(today)
        pop(activity, "coffee")
    }

    /**
     * The little dragon drops down from the TOP of the screen holding its edge (`r_hang`) and asks a nosy question in a bubble. Pull him down
     * (drag) and he gives up ("خلاص مش عايز أعرف!"), then climbs back up. Left alone he climbs back after 7 s. Shown at most once every 6 h,
     * 1 time in 3 when the main screen returns. Switch: `r_reactions`.
     */
    fun hangMaybe(activity: Activity) {
        if (!enabled() || activity.isFinishing) return
        val sp = activity.getSharedPreferences("r_hang", Activity.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - sp.getLong("last", 0L) < 6 * 3600_000L || (0..2).random() != 0) return
        sp.edit().putLong("last", now).apply()
        hang(activity)
    }

    fun hang(activity: Activity) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val w = 200.dpToPx
        val h = (w * 360f / 395f).toInt()
        val lineOff = (h * 22f / 360f)
        val ctx = activity
        val box = FrameLayout(ctx).apply { elevation = 14.dpToPx.toFloat() }
        val img = ImageView(ctx).apply { setImageResource(activity.resources.getIdentifier("r_hang", "drawable", activity.packageName)) }
        val bubble = android.widget.TextView(ctx).apply {
            textSize = 13f
            setTextColor(0xFF222222.toInt())
            setPadding(12.dpToPx, 6.dpToPx, 12.dpToPx, 6.dpToPx)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = 16.dpToPx.toFloat(); setStroke(2, 0xFF222222.toInt()) }
            visibility = android.view.View.INVISIBLE
        }
        box.addView(img, FrameLayout.LayoutParams(w, h, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        box.addView(bubble, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = h - 6.dpToPx })
        val top = -lineOff
        box.translationY = -h.toFloat()
        root.addView(box, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = 0 })
        var done = false
        fun say(t: String) { bubble.text = t; bubble.visibility = android.view.View.VISIBLE }
        fun leave() {
            if (done) return
            done = true
            box.animate().cancel()
            box.animate().translationY(-h.toFloat()).setDuration(450).withEndAction { (box.parent as? ViewGroup)?.removeView(box) }.start()
        }
        box.animate().translationY(top).setDuration(520).setInterpolator(OvershootInterpolator(1.6f)).withEndAction {
            say(HANG_ASK.random())
            box.postDelayed({ leave() }, 7000L)
        }.start()
        var startY = 0f
        var pulled = false
        box.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> { startY = e.rawY; true }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val dy = (e.rawY - startY).coerceIn(0f, 120.dpToPx.toFloat())
                    box.animate().cancel()
                    box.translationY = top + dy * 0.7f
                    if (dy > 40.dpToPx && !pulled) { pulled = true; say(HANG_PULLED.random()) }
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    if (pulled) box.postDelayed({ leave() }, 1500L) else box.animate().translationY(top).setDuration(250).start()
                    if (!pulled) say(HANG_TAP.random())
                    true
                }
                else -> true
            }
        }
    }

    private val HANG_ASK = listOf("أنت بتقرأ إيه؟ 👀", "بتعمل إيه؟", "مين ده اللي بتقرأه؟", "وصلت فين في القصة؟", "قولّي.. فيه حاجة حلوة؟")
    private val HANG_TAP = listOf("هاه؟ قولّي!", "ماتقولّيش؟ 🥺", "طب بس شدّني لتحت..")
    private val HANG_PULLED = listOf("خلاص مش عايز أعرف! 😤", "آه آه! خلاص خلاص مش عايز أعرف", "سيبني.. مش فارق معايا أصلًا", "طب خلاص هسكت.. 😒", "أنت شديد كده ليه؟!")

    fun pop(activity: Activity, name: String, holdMs: Long = 1700L) {
        if (!enabled() || activity.isFinishing) return
        val res = activity.resources.getIdentifier("r_re_$name", "drawable", activity.packageName)
        if (res == 0) return
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val size = 130.dpToPx
        val img = ImageView(activity).apply {
            setImageResource(res)
            scaleX = 0f
            scaleY = 0f
            elevation = 12.dpToPx.toFloat()
            isClickable = true
        }
        root.addView(img, FrameLayout.LayoutParams(size, size, Gravity.BOTTOM or Gravity.END).apply { bottomMargin = 96.dpToPx; marginEnd = 12.dpToPx })
        img.pivotX = size / 2f
        img.pivotY = size.toFloat()
        fun gone() {
            img.animate().cancel()
            (img.parent as? ViewGroup)?.removeView(img)
        }
        img.setOnClickListener { gone() }
        img.animate().scaleX(1f).scaleY(1f).setDuration(380).setInterpolator(OvershootInterpolator(2.2f)).withEndAction {
            img.animate().rotation(6f).setDuration(220).withEndAction {
                img.animate().rotation(-6f).setDuration(320).withEndAction {
                    img.animate().rotation(0f).setDuration(220).setStartDelay(holdMs - 760L).withEndAction {
                        img.animate().alpha(0f).setStartDelay(0).setDuration(300).withEndAction { gone() }.start()
                    }.start()
                }.start()
            }.start()
        }.start()
    }
}
