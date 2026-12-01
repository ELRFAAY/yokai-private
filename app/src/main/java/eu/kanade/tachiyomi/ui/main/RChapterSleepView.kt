package eu.kanade.tachiyomi.ui.main

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.View
import eu.kanade.tachiyomi.R
import kotlin.math.sin

/**
 * R (step 4): the little dragon on the chapter-transition card gets sleepy while the owner stays on that screen, no bed:
 *  0 - 4.5 s    AWAKE first: smiling, says goodnight in a bubble (onSay): "I'm going to sleep, you keep reading"
 *  4.5 - 14.5 s night cap, tired (yawns, rubs an eye)               SD frames  r_sd_*
 *  10 - 60 s    "gets a tea": fades out, comes back holding a glass, drinks, waves   SE frames  r_se_*
 *  from 60 s    drags a blanket over himself and goes to sleep, with floating z      r_cs_b0..b4 (S04), r_cs_s4 (S02), z drawn here
 * Every frame of every sheet already has the same scale (the standard dragon's hood width) and sits on the floor line of a 384 px canvas,
 * so it is drawn like a costume: k = box height / 384, bottom of the bitmap on the bottom of the view.
 * Nothing walks (the owner does not want the walking frames). Switch: Settings > R "التنين بين الشباتر: النعاس" (pref r_chapter_sleep).
 */
class RChapterSleepView(context: Context) : View(context) {

    /** height of the 384 px canvas in dp */
    var sizeDp = 64

    /** the text of the goodnight bubble (null = no bubble); the Compose side draws it above the dragon */
    var onSay: ((String?) -> Unit)? = null
    private val line = SAY.random()
    private val seed = (0..9).random()
    private var said: String? = null

    private val density = resources.displayMetrics.density
    private val t0 = SystemClock.uptimeMillis()
    private val cache = HashMap<Int, Bitmap?>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val dest = RectF()

    private fun bmp(id: Int): Bitmap? = cache.getOrPut(id) { runCatching { eu.kanade.tachiyomi.util.RAccessories.decode(context, id) }.getOrNull() }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((sizeDp * 1.35f * density).toInt(), (sizeDp * 1.15f * density).toInt())
    }

    /** tea time (05:00-18:59, owner 1 Dec): he sits with his tea and cheers you on; no sleep. Otherwise: goodnight -> night cap -> blanket (no tea: nobody drinks tea before bed) */
    private val morning = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) in 5..18

    /** owner sheet 584209: full, 3/4, half (sip), 1/4, almost empty (sip), empty: p 0..1 over the 10 s of drinking */
    private fun glassFrame(p: Float): Int = GLASS[(p.coerceIn(0f, 0.999f) * GLASS.size).toInt()]

    private fun teaFrame(u: Long): Int = when {
        u < 2500L -> R.drawable.r_se_3 // smiles, hands down
        u < 4000L -> R.drawable.r_se_g0 // full glass, steam
        else -> glassFrame(((u - 4000L) / 10_000f).coerceIn(0f, 1f))
    }

    /** frame (resource id) for [t] ms after the intro of the night version */
    private fun nightFrame(t: Long): Int {
        if (t < CAP_END) return CAP_LOOP[((t / 900L) % CAP_LOOP.size).toInt()]
        val u = t - CAP_END
        return when {
            u < 2200L -> R.drawable.r_cs_b0
            u < 4400L -> R.drawable.r_cs_b1
            u < 6600L -> R.drawable.r_cs_b2
            u < 9200L -> R.drawable.r_cs_b3
            u < 11700L -> R.drawable.r_cs_b4
            else -> R.drawable.r_cs_s4
        }
    }

    override fun onDraw(canvas: Canvas) {
        val raw = SystemClock.uptimeMillis() - t0
        val sayNow: String?
        val id: Int
        var t = 0L
        var alpha = 1f
        var dx = 0f
        if (morning) {
            // tea time: 20 s cycle: new glass (fade in) -> drinks -> "the glass is empty" -> fades out to fetch another -> away -> back
            if (raw < 2500L) {
                id = R.drawable.r_se_3 // smiles, hands down
                sayNow = if (raw in 500L until 2300L) CHEER[seed % CHEER.size] else null
            } else {
                // 16 s cycle: comes in from the side with a new glass -> drinks 10 s -> "empty" -> walks off to the side to fetch another -> away
                val c = raw - 2500L
                val cyc = (c / TEA_CYCLE).toInt()
                val u = c % TEA_CYCLE
                val dir = if (cyc % 2 == 0) 1f else -1f // alternates: right, left
                id = when {
                    u < 1200L -> R.drawable.r_se_g0
                    u < 11200L -> glassFrame((u - 1200L) / 10_000f) // the tea goes down step by step over 10 s (full -> empty)
                    u < 13000L -> R.drawable.r_se_g5 // the glass is empty
                    else -> R.drawable.r_se_3
                }
                when {
                    u < 600L -> { val p = u / 600f; alpha = p; dx = -dir * (1f - p) * 0.7f } // walks in from the side he left by
                    u in 13000L..13800L -> { val p = (u - 13000L) / 800f; alpha = 1f - p; dx = dir * p * 0.7f } // walks off
                    u > 13800L -> alpha = 0f
                }
                val tick = (u / 4000L).toInt()
                sayNow = when {
                    u in 11400L until 12900L -> EMPTY[(cyc + seed) % EMPTY.size]
                    u in 1000L until 11200L && u % 4000L in 300L until 3000L ->
                        // first glass: cheers; later glasses: he gets impatient and nags you
                        if (cyc >= 1 && (tick + cyc) % 2 == 1) NAG[(cyc * 3 + tick + seed) % NAG.size] else CHEER[(cyc * 3 + tick + seed) % CHEER.size]
                    else -> null
                }
            }
        } else {
            t = (raw - INTRO_END).coerceAtLeast(0L)
            id = if (raw < INTRO_END) R.drawable.r_se_3 else nightFrame(t)
            sayNow = if (raw in 400L until INTRO_END - 300L) line else null
        }
        if (sayNow != said) {
            said = sayNow
            onSay?.invoke(sayNow)
            if (sayNow != null) eu.kanade.tachiyomi.util.RTalkSound.talk(context, sayNow)
        }
        val b = bmp(id)
        val k = sizeDp * density / 384f
        if (b != null) {
            val w = b.width * k
            val h = b.height * k
            var breathe = 1f
            if (!morning && id == R.drawable.r_cs_s4) breathe = 1f + 0.025f * sin((t - CAP_END - SLEEP_AFTER) / 650.0).toFloat() // sleeping: slow breathing
            if (!morning && raw < INTRO_END) breathe = 1f + 0.02f * sin(raw / 380.0).toFloat() // awake: gentle bob
            val sh = dx * w
            dest.set((width - w) / 2f + sh, height - h * breathe, (width + w) / 2f + sh, height.toFloat())
            paint.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
            canvas.drawBitmap(b, null, dest, paint)
        }
        if (!morning && id == R.drawable.r_cs_s4) drawZ(canvas, t)
        postInvalidateOnAnimation()
    }

    /** three "z" rising from his head one after the other, fading out */
    private fun drawZ(canvas: Canvas, sleepT: Long) {
        for (i in 0 until 3) {
            val p = (((sleepT / 1900f) + i / 3f) % 1f)
            zPaint.alpha = (255 * (1f - p) * (if (p < 0.15f) p / 0.15f else 1f)).toInt().coerceIn(0, 255)
            zPaint.textSize = (9f + 7f * p + i * 2f) * density
            val x = width * 0.72f + p * 8f * density
            val y = height * 0.38f - p * height * 0.34f
            canvas.drawText(if (i % 2 == 0) "z" else "Z", x, y, zPaint)
        }
    }

    private companion object {
        val CHEER = listOf("كمّل كمّل.. عاش! 👏", "عاش يا بطل.. كمّل", "كمّل.. أنا بتفرج عليك", "ده انت وحش! كمّل", "كمّل كمّل.. لسه بدري")
        val EMPTY = listOf("ثواني.. هروح أعمل ريلود للشاي وأرجع ☕", "الكباية خلصت! هجيب غيرها وراجع", "كباية تانية.. استنّى ثواني", "هروح أجيب شاي تاني.. إوعى تنام")
        val NAG = listOf("يا عم يلا كمّل خلّصها بسرعة!", "إنت لسه واقف هنا ليه؟!", "كمّل يا عم.. الفصل مش هيتقري لوحده", "أنا خلّصت كباية وإنت لسه ما خلّصتش صفحة؟", "يلا يلا.. الشاي بيبرد!", "إنت بتفكّر في إيه؟ كمّل!")
        val SAY = listOf("هنام أنا.. تصبح على خير 😴", "أسيبك تقرأ.. أنا هنام شوية", "عيني بتقفل.. تصبح على خير", "كمّل أنت.. وأنا هنام 😴", "تصبح على خير يا بطل")
        const val TEA_CYCLE = 16_000L
        const val INTRO_END = 4_500L
        const val CAP_END = 10_000L
        const val SLEEP_AFTER = 11_700L

        // night cap frames of the SD sheet: sleepy, yawn, yawn with a hand, tear, rubs an eye, eyes closed
        val CAP_LOOP = intArrayOf(
            R.drawable.r_sd_0, R.drawable.r_sd_0, R.drawable.r_sd_1, R.drawable.r_sd_2, R.drawable.r_sd_2,
            R.drawable.r_sd_3, R.drawable.r_sd_4, R.drawable.r_sd_0, R.drawable.r_sd_5, R.drawable.r_sd_0,
        )

        // SE tea frames: 4 holds the glass, 5 drinks, 6 holds the glass smiling
        val GLASS = intArrayOf(R.drawable.r_se_g0, R.drawable.r_se_g1, R.drawable.r_se_g2, R.drawable.r_se_g3, R.drawable.r_se_g4, R.drawable.r_se_g5)
        val TEA_DRINK = intArrayOf(R.drawable.r_se_5, R.drawable.r_se_6, R.drawable.r_se_5, R.drawable.r_se_6, R.drawable.r_se_5, R.drawable.r_se_6, R.drawable.r_se_5, R.drawable.r_se_6)
    }
}
