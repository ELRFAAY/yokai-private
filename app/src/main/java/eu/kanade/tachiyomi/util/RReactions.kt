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
        val dragonDp = RDragonLevel.DRAGON_DP
        val h = (dragonDp * 0.87f).dpToPx.toInt()
        val w = (h * 330f / 372f).toInt()
        val lineOff = (h * 0.03f) // the fist sits on the very top edge of the picture
        val ctx = activity
        val box = FrameLayout(ctx).apply { elevation = 14.dpToPx.toFloat(); clipChildren = false; clipToPadding = false }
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
        var falling = false

        // owner 4 Dec: pulled hard = he FALLS to the bottom of the screen, lands, then does a random thing and says a random line
        fun puff() {
            val cx = box.x + box.width / 2f
            val cy = box.y + h * 0.6f
            repeat(7) { n ->
                val d = 26.dpToPx
                val v = android.view.View(ctx).apply {
                    background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(if (n % 2 == 0) 0xE6F2F2F2.toInt() else 0xE6B8B8B8.toInt()) }
                    elevation = 16.dpToPx.toFloat()
                }
                root.addView(v, FrameLayout.LayoutParams(d, d).apply { leftMargin = (cx - d / 2f).toInt(); topMargin = (cy - d / 2f).toInt() })
                val ang = Math.toRadians((n * 360.0 / 7) + (0..30).random())
                val dist = (26..48).random().dpToPx.toFloat()
                v.animate().translationX((Math.cos(ang) * dist).toFloat()).translationY((Math.sin(ang) * dist).toFloat())
                    .scaleX(2.4f).scaleY(2.4f).alpha(0f).setDuration(650).withEndAction { root.removeView(v) }.start()
            }
        }
        fun finish() { (box.parent as? ViewGroup)?.removeView(box) }
        fun poofAway() {
            val ninja = activity.resources.getIdentifier("r_tf_ninja", "drawable", activity.packageName)
            if (ninja != 0) img.setImageResource(ninja)
            img.rotation = 0f
            box.postDelayed({
                puff()
                box.animate().alpha(0f).scaleX(0.2f).scaleY(0.2f).setDuration(220).withEndAction { finish() }.start()
            }, 350L)
        }
        fun walkAway() {
            val dir = if ((0..1).random() == 0) -1 else 1
            val groundY = box.translationY
            val dist = dir * (root.width.toFloat() + w)
            box.animate().translationX(dist).setDuration(2200).setInterpolator(android.view.animation.LinearInterpolator()).withEndAction { finish() }.start()
            android.animation.ValueAnimator.ofFloat(0f, (Math.PI * 8).toFloat()).apply {
                duration = 2200
                addUpdateListener { a -> img.translationY = -Math.abs(Math.sin((a.animatedValue as Float).toDouble())).toFloat() * 7.dpToPx }
                start()
            }
            img.scaleX = if (dir < 0) 1f else -1f
            box.translationY = groundY
        }
        fun wobble(amplitude: Float) {
            android.animation.ObjectAnimator.ofFloat(box, "translationX", 0f, -amplitude, amplitude, -amplitude * 0.7f, amplitude * 0.7f, 0f).setDuration(650).start()
        }
        fun afterLanding() {
            // the bubble goes ABOVE the picture now that he sits at the bottom edge
            val line = HANG_FALL_SAY.random()
            bubble.visibility = android.view.View.INVISIBLE
            bubble.text = line
            bubble.post {
                (bubble.layoutParams as FrameLayout.LayoutParams).topMargin = -bubble.height - 4.dpToPx
                bubble.requestLayout()
                bubble.visibility = android.view.View.VISIBLE
                RTalkSound.talk(activity, line)
            }
            when ((0..3).random()) {
                // 1: curled up and shaking from the hit, then gets up and walks off
                0 -> { frame(4); wobble(7.dpToPx.toFloat()); box.postDelayed({ frame(1) }, 1500L); box.postDelayed({ walkAway() }, 2600L) }
                // 2: shakes himself off, waves it away, walks off
                1 -> {
                    frame(5)
                    android.animation.ObjectAnimator.ofFloat(img, "rotation", 0f, -12f, 12f, -9f, 9f, 0f).setDuration(900).start()
                    box.postDelayed({ frame(6) }, 1300L); box.postDelayed({ walkAway() }, 2600L)
                }
                // 3: plays dead (lies on his side), then a ninja smoke
                2 -> {
                    frame(1)
                    img.pivotX = w / 2f; img.pivotY = h.toFloat()
                    img.animate().rotation(82f).setDuration(350).start()
                    box.postDelayed({ poofAway() }, 2600L)
                }
                // 4: gets up fast and vanishes in ninja smoke
                else -> { frame(4); box.postDelayed({ frame(2) }, 700L); box.postDelayed({ poofAway() }, 1700L) }
            }
        }
        fun fall() {
            if (falling) return
            falling = true
            done = true
            box.animate().cancel()
            bubble.visibility = android.view.View.INVISIBLE
            frame(4)
            val bottomInset = androidx.core.view.ViewCompat.getRootWindowInsets(root)
                ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
            val ground = (root.height - bottomInset - h - 10.dpToPx).toFloat().coerceAtLeast(box.translationY)
            val spin = if ((0..1).random() == 0) 1 else -1
            img.pivotX = w / 2f; img.pivotY = h / 2f
            img.animate().rotation(spin * 540f).setDuration(620).start()
            box.animate().translationY(ground).setDuration(620).setInterpolator(android.view.animation.AccelerateInterpolator(1.3f)).withEndAction {
                img.animate().cancel()
                img.rotation = 0f
                // squash on landing
                img.pivotY = h.toFloat()
                img.scaleY = 0.65f
                img.animate().scaleY(1f).setDuration(380).setInterpolator(OvershootInterpolator(2.4f)).start()
                box.postDelayed({ afterLanding() }, 450L)
            }.start()
        }
        box.setOnTouchListener { _, e ->
            if (falling) return@setOnTouchListener true
            when (e.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> { startY = e.rawY; true }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val dy = (e.rawY - startY).coerceIn(0f, 120.dpToPx.toFloat())
                    box.animate().cancel()
                    box.translationY = top + dy * 0.7f
                    if (dy > 40.dpToPx && !pulled) { pulled = true; fall() }
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    if (!pulled) { box.animate().translationY(top).setDuration(250).start(); frame(3); say(HANG_TAP.random()) }
                    true
                }
                else -> true
            }
        }
    }

    private val HANG_ASK = listOf("أنت بتقرأ إيه؟ 👀", "بتعمل إيه؟", "مين ده اللي بتقرأه؟", "وصلت فين في القصة؟", "قولّي.. فيه حاجة حلوة؟")
    private val HANG_TAP = listOf("هاه؟ قولّي!", "ماتقولّيش؟ 🥺", "طب بس شدّني لتحت..")
    private val HANG_FALL_SAY = listOf(
        "آه ضهري! 😵 مش هسألك تاني..",
        "طب كنت بسأل بس.. مش ذنبي إني وقعت",
        "أنا كده كده كنت ماشي أصلًا 😤",
        "خلاص، هروح أسأل التنين الحكيم",
        "مفيش حد بيحب الفضول بقى..",
    )

    /** owner 1 Dec: no big sticker overlay any more: the little dragon on screen turns into the reaction (see RMascotView.feel) */
    fun pop(activity: Activity, name: String, holdMs: Long = 4000L) {
        if (!enabled() || activity.isFinishing) return
        (activity as? eu.kanade.tachiyomi.ui.main.MainActivity)?.rMascotFeel(name, holdMs)
    }
}
