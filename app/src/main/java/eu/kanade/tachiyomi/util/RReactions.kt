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
