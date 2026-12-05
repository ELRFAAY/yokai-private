package eu.kanade.tachiyomi.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import kotlin.math.max
import kotlin.math.min

/**
 * The cobra accessories (owner 1 Dec) as OVERLAYS: every equipped item is drawn on the little dragon in whatever picture he is shown
 * (home, reader, between chapters, reactions, profile) by [decode], which is the one place that loads a dragon frame.
 * One item per slot (hat / eyes / neck / cape); the shop keeps the equipped ids as a comma list in `rShopCobra`.
 * The hood is found from the alpha of the frame itself (widest opaque run near the top), so it works for every frame that looks at the viewer.
 */
object RAccessories {
    enum class Slot { HAT, EYES, NECK, BEHIND, HALO, WINGS, SHOULDERS }

    /** [width] relative to the hood width, [top] = where the item's TOP edge (or bottom edge when [fromBottom]) lies, in hood widths below the hood top. */
    class Spec(val file: String, val slot: Slot, val width: Float, val y: Float, val fromBottom: Boolean = false, val dx: Float = 0f)

    val SPECS: Map<String, Spec> = mapOf(
        "cobra_viking" to Spec("r_acc_viking", Slot.HAT, 1.12f, 0.30f, true),
        "cobra_detective" to Spec("r_acc_detective", Slot.HAT, 1.00f, 0.30f, true),
        "cobra_fedora" to Spec("r_acc_fedora", Slot.HAT, 1.22f, 0.32f, true),
        "cobra_propeller" to Spec("r_acc_propeller", Slot.HAT, 0.86f, 0.30f, true),
        "cobra_pirate" to Spec("r_acc_pirate", Slot.HAT, 1.22f, 0.32f, true),
        "cobra_jester" to Spec("r_acc_jester", Slot.HAT, 1.05f, 0.32f, true),
        "cobra_cap" to Spec("r_acc_cap", Slot.HAT, 0.64f, 0.24f, true),
        "cobra_sunglasses" to Spec("r_acc_sunglasses", Slot.EYES, 0.74f, 0.30f),
        "cobra_vr" to Spec("r_acc_vr", Slot.EYES, 0.82f, 0.27f),
        "cobra_monocle" to Spec("r_acc_monocle", Slot.EYES, 0.26f, 0.31f, dx = 0.17f),
        "cobra_pearls" to Spec("r_acc_pearls", Slot.NECK, 0.74f, 0.58f),
        "cobra_beads" to Spec("r_acc_beads", Slot.NECK, 0.52f, 0.60f),
        "cobra_bowtie" to Spec("r_acc_bowtie", Slot.NECK, 0.30f, 0.62f),
        "cobra_cape" to Spec("r_acc_cape", Slot.BEHIND, 1.38f, 0.55f),
        // owner 5 Dec: premium items (gold coins); numbers measured by branding/tools/make_premium_overlays_2026_12_05.py (shoulders set by hand)
        "cobra_g_crown" to Spec("r_acc_g_crown", Slot.HAT, 0.71f, 0.23f, true),
        "cobra_g_dragonhorn" to Spec("r_acc_g_dragonhorn", Slot.HAT, 0.92f, 0.36f, true),
        "cobra_g_wizard" to Spec("r_acc_g_wizard", Slot.HAT, 1.23f, 0.28f, true),
        "cobra_g_kabuto" to Spec("r_acc_g_kabuto", Slot.HAT, 1.13f, 0.71f, true),
        "cobra_g_pharaoh" to Spec("r_acc_g_pharaoh", Slot.HAT, 1.14f, 0.85f, true),
        "cobra_g_halo" to Spec("r_acc_g_halo", Slot.HALO, 0.67f, -0.04f, true),
        "cobra_g_wings" to Spec("r_acc_g_wings", Slot.WINGS, 1.61f, 0.40f),
        "cobra_g_royalcape" to Spec("r_acc_g_royalcape", Slot.BEHIND, 1.36f, -0.06f),
        "cobra_g_monocle" to Spec("r_acc_g_gmonocle", Slot.EYES, 0.38f, 0.20f, dx = 0.19f),
        "cobra_g_glasses" to Spec("r_acc_g_goldglasses", Slot.EYES, 0.68f, 0.22f),
        "cobra_g_necklace" to Spec("r_acc_g_necklace", Slot.NECK, 0.87f, 0.37f),
        "cobra_g_shoulders" to Spec("r_acc_g_shoulders", Slot.SHOULDERS, 0.95f, 0.66f),
    )

    /** frames that are NOT a front view of the dragon (night cap, sleeping, back/side, hanging by one hand, icons): no accessories there */
    private val SKIP_PREFIX = listOf("r_sd_", "r_bedcap_", "r_cs_", "r_sl_", "r_bp_", "r_cb_", "r_hang_", "r_peek_", "r_acc_", "r_shop_", "r_cobra_acc_")

    private val cache = HashMap<String, Bitmap>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun equipped(prefs: PreferencesHelper): List<String> =
        runCatching { prefs.rShopCobra().get() }.getOrDefault("").split(',').filter { it in SPECS }

    /** The frame [id] with the equipped accessories on it (the plain frame when nothing fits). Never throws. */
    fun decode(context: Context, id: Int): Bitmap? {
        val res = context.resources
        val plain = runCatching { BitmapFactory.decodeResource(res, id) }.getOrNull() ?: return null
        return try {
            val items = equipped(Injekt.get())
            if (items.isEmpty()) return plain
            val name = runCatching { res.getResourceEntryName(id) }.getOrDefault("")
            if (SKIP_PREFIX.any { name.startsWith(it) }) return plain
            val key = "$id|${items.joinToString(",")}"
            cache[key]?.let { return it }
            val out = draw(context, plain, items) ?: return plain
            cache[key] = out
            out
        } catch (e: Throwable) {
            plain
        }
    }

    private fun draw(context: Context, base: Bitmap, items: List<String>): Bitmap? {
        val w = base.width
        val h = base.height
        val px = IntArray(w * h)
        base.getPixels(px, 0, w, 0, 0, w, h)
        fun opaque(x: Int, y: Int) = (px[y * w + x] ushr 24) > 40
        // bounding box of the opaque part
        var top = -1
        var bottom = -1
        for (y in 0 until h) {
            var any = false
            for (x in 0 until w) if (opaque(x, y)) { any = true; break }
            if (any) { if (top < 0) top = y; bottom = y }
        }
        if (top < 0) return null
        // the hood: the widest contiguous opaque run in a row, searched in the top 40% of the picture; the first row that reaches 70% of it is the hood top
        fun widestRun(y: Int): IntArray {
            var best = 0
            var bestStart = 0
            var start = -1
            for (x in 0..w) {
                val on = x < w && opaque(x, y)
                if (on && start < 0) start = x
                if (!on && start >= 0) {
                    if (x - start > best) { best = x - start; bestStart = start }
                    start = -1
                }
            }
            return intArrayOf(best, bestStart)
        }
        val searchEnd = min(bottom, top + ((bottom - top) * 0.45f).toInt())
        var maxRun = 0
        var maxStart = 0
        for (y in top..searchEnd) {
            val r = widestRun(y)
            if (r[0] > maxRun) { maxRun = r[0]; maxStart = r[1] }
        }
        if (maxRun < w / 6) return null
        var hoodTop = top
        for (y in top..searchEnd) if (widestRun(y)[0] >= maxRun * 0.7f) { hoodTop = y; break }
        val hw = maxRun.toFloat()
        val cx = maxStart + hw / 2f

        class Placed(val bmp: Bitmap, val rect: RectF, val behind: Boolean)
        val placed = ArrayList<Placed>()
        for (id in items) {
            val s = SPECS[id] ?: continue
            val rid = context.resources.getIdentifier(s.file, "drawable", context.packageName)
            if (rid == 0) continue
            val b = BitmapFactory.decodeResource(context.resources, rid) ?: continue
            val iw = s.width * hw
            val ih = iw * b.height / b.width
            val left = cx + s.dx * hw - iw / 2f
            val ty = hoodTop + s.y * hw
            val r = if (s.fromBottom) RectF(left, ty - ih, left + iw, ty) else RectF(left, ty, left + iw, ty + ih)
            placed += Placed(b, r, s.slot == Slot.BEHIND || s.slot == Slot.WINGS)
        }
        if (placed.isEmpty()) return null
        // everything must fit in the same picture: when an item sticks out (tall hat), the whole dragon + items is scaled down a little, bottom-centred
        val union = RectF(0f, top.toFloat(), w.toFloat(), (bottom + 1).toFloat())
        placed.forEach { union.union(it.rect) }
        val vs = if (union.top < 0f) (bottom + 1f) / ((bottom + 1f) - union.top) else 1f
        val scale = min(1f, min(w / union.width(), vs))
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val m = Matrix()
        m.postTranslate(w / 2f - (union.left + union.right) / 2f, 0f) // centre the dragon + items, then shrink about the bottom-centre
        m.postScale(scale, scale, w / 2f, (bottom + 1).toFloat())
        c.concat(m)
        placed.filter { it.behind }.forEach { c.drawBitmap(it.bmp, null, it.rect, paint) }
        c.drawBitmap(base, 0f, 0f, paint)
        placed.filter { !it.behind }.forEach { c.drawBitmap(it.bmp, null, it.rect, paint) }
        return out
    }

    fun clear() = cache.clear()
}
