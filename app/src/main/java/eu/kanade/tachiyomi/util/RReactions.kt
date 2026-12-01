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
     * (drag) and he gives up ("خلاص مش عايز أعرف!"), then climbs back up. Left alone he climbs back after 7 s. Only called by the READER (owner 1 Dec), at most once every 6 h,
     * 1 time in 3 when a chapter is opened. Switch: `r_reactions`.
     */
    fun hangMaybe(activity: Activity) {
        if (!enabled() || activity.isFinishing) return
        val sp = activity.getSharedPreferences("r_hang", Activity.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - sp.getLong("last", 0L) < 6 * 3600_000L || (0..2).random() != 0) return
        sp.edit().putLong("last", now).apply()
        // owner 1 Dec: ONLY while reading: he drops in 45-150 s after the reader opened
        activity.window.decorView.postDelayed({ if (!activity.isFinishing) hang(activity) }, (45_000L..150_000L).random())
    }

    fun hang(activity: Activity) {
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        // the SAME size as the little dragon (Settings > R > size): his picture box is that many dp, the dragon fills ~87% of it
        val dragonDp = runCatching { Injekt.get<PreferencesHelper>().rDragonSize().get() }.getOrDefault(64).coerceIn(40, 160)
        val h = (dragonDp * 0.87f).dpToPx.toInt()
        val w = (h * 330f / 372f).toInt()
        val lineOff = (h * 0.03f) // the fist sits on the very top edge of the picture
        val ctx = activity
        val box = FrameLayout(ctx).apply { elevation = 14.dpToPx.toFloat() }
        // r_hang_0..7 (new look, owner sheet 584211): 0 laughs, 1 calm, 2 asks (mouth open), 3 curious, 4 pulled (grimace), 5 gives up (waves), 6/7 smirk
        val frames = IntArray(8) { activity.resources.getIdentifier("r_hang_$it", "drawable", activity.packageName) }
        val img = ImageView(ctx).apply { setImageResource(frames[0]) }
        fun frame(i: Int) { if (frames[i] != 0) img.setImageResource(frames[i]) }
        val bubble = android.widget.TextView(ctx).apply {
            textSize = 11f
            setTextColor(0xFF222222.toInt())
            setPadding(9.dpToPx, 4.dpToPx, 9.dpToPx, 4.dpToPx)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(0xFFFFFFFF.toInt()); cornerRadius = 16.dpToPx.toFloat(); setStroke(2, 0xFF222222.toInt()) }
            visibility = android.view.View.INVISIBLE
        }
        box.addView(img, FrameLayout.LayoutParams(w, h, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        box.addView(bubble, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = h - 6.dpToPx })
        val top = -lineOff
        box.translationY = -h.toFloat()
        root.addView(box, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = 0 })
        var done = false
        var pulled = false
        fun say(t: String) { bubble.text = t; bubble.visibility = android.view.View.VISIBLE; RTalkSound.talk(activity, t) }
        fun leave() {
            if (done) return
            done = true
            frame(7)
            box.animate().cancel()
            box.animate().translationY(-h.toFloat()).setDuration(450).withEndAction { (box.parent as? ViewGroup)?.removeView(box) }.start()
        }
        box.animate().translationY(top).setDuration(520).setInterpolator(OvershootInterpolator(1.6f)).withEndAction {
            say(HANG_ASK.random())
            frame(2)
            box.postDelayed({ if (!done && !pulled) frame(1) }, 2500L)
            box.postDelayed({ leave() }, 7000L)
        }.start()
        var startY = 0f
        box.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> { startY = e.rawY; true }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val dy = (e.rawY - startY).coerceIn(0f, 120.dpToPx.toFloat())
                    box.animate().cancel()
                    box.translationY = top + dy * 0.7f
                    if (dy > 40.dpToPx && !pulled) { pulled = true; frame(4); say(HANG_PULLED.random()); box.postDelayed({ frame(5) }, 900L) }
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    if (pulled) box.postDelayed({ leave() }, 1500L) else box.animate().translationY(top).setDuration(250).start()
                    if (!pulled) { frame(3); say(HANG_TAP.random()) }
                    true
                }
                else -> true
            }
        }
    }

    private val HANG_ASK = listOf("أنت بتقرأ إيه؟ 👀", "بتعمل إيه؟", "مين ده اللي بتقرأه؟", "وصلت فين في القصة؟", "قولّي.. فيه حاجة حلوة؟")
    private val HANG_TAP = listOf("هاه؟ قولّي!", "ماتقولّيش؟ 🥺", "طب بس شدّني لتحت..")
    private val HANG_PULLED = listOf("خلاص مش عايز أعرف! 😤", "آه آه! خلاص خلاص مش عايز أعرف", "سيبني.. مش فارق معايا أصلًا", "طب خلاص هسكت.. 😒", "أنت شديد كده ليه؟!")

    /** owner 1 Dec: no big sticker overlay any more: the little dragon on screen turns into the reaction (see RMascotView.feel) */
    fun pop(activity: Activity, name: String, holdMs: Long = 4000L) {
        if (!enabled() || activity.isFinishing) return
        (activity as? eu.kanade.tachiyomi.ui.main.MainActivity)?.rMascotFeel(name, holdMs)
    }
}
