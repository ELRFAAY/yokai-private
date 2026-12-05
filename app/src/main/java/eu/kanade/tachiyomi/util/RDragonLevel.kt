package eu.kanade.tachiyomi.util

import eu.kanade.tachiyomi.R

/**
 * R: the little dragon grows with reading. Every chapter read is [XP_PER_CHAPTER] xp and every hour read is [XP_PER_HOUR] xp.
 * 12 stages (pictures r_lv_1 ... r_lv_12). The numbers are the first draft (not approved yet): change them here only.
 */
object RDragonLevel {
    // x10 of the first draft (owner approved): same pace for the old history, but numbers feel bigger
    const val XP_PER_CHAPTER = 10
    const val XP_PER_HOUR = 40

    /** xp needed to START each level (index 0 = level 1). */
    val STARTS = longArrayOf(0, 250, 1000, 3000, 8000, 20000, 45000, 90000, 150000, 250000, 400000, 700000)

    val PICTURES = intArrayOf(
        R.drawable.r_lv_1, R.drawable.r_lv_2, R.drawable.r_lv_3, R.drawable.r_lv_4, R.drawable.r_lv_5, R.drawable.r_lv_6,
        R.drawable.r_lv_7, R.drawable.r_lv_8, R.drawable.r_lv_9, R.drawable.r_lv_10, R.drawable.r_lv_11, R.drawable.r_lv_12,
    )

    /** History base + the combo bonus collected since the multiplier exists (`r_dragon_xp_bonus`). */
    /** owner 5 Dec: XP can never be negative and never overflow: every sum is clamped to 0..[MAX_XP]. */
    const val MAX_XP = 9_000_000_000_000_000_000L
    fun safeAdd(a: Long, b: Long): Long {
        val r = a + b
        // overflow check (signs of a and b equal but r differs) or out of range
        if ((a > 0 && b > 0 && r < 0) || (a < 0 && b < 0 && r >= 0)) return if (a > 0) MAX_XP else 0L
        return r.coerceIn(0L, MAX_XP)
    }

    fun xp(chapters: Int, readMs: Long, bonus: Long = 0L): Long =
        safeAdd(safeAdd(chapters.toLong() * XP_PER_CHAPTER, readMs * XP_PER_HOUR / 3_600_000L), bonus.coerceIn(0L, MAX_XP))

    class Info(val level: Int, val xp: Long, val levelStart: Long, val nextAt: Long?, val extra: Int = 0) {
        /** The level the owner sees: [level] stops at 12 (the last picture), [extra] are the endless levels after it. */
        val displayLevel get() = level + extra
        val left get() = nextAt?.let { it - xp }
        val progress get() = nextAt?.let { ((xp - levelStart).toFloat() / (it - levelStart)).coerceIn(0f, 1f) } ?: 1f
    }

    /** After the last picture (level 12) the levels go on, each one needing 1.5x more than the one before (the bar never gets stuck). */
    private const val EXTRA_GROWTH = 1.5

    /** xp that starts endless level number [k] after level 12 (k = 0 is level 12 itself). */
    fun extraStart(k: Int): Long = (STARTS.last() * Math.pow(EXTRA_GROWTH, k.toDouble())).toLong()

    fun info(xp: Long): Info {
        var level = 1
        for (i in STARTS.indices) if (xp >= STARTS[i]) level = i + 1
        if (level == STARTS.size) {
            var k = 0
            while (k < 200 && xp >= extraStart(k + 1)) k++
            return Info(level, xp, extraStart(k), extraStart(k + 1), k)
        }
        return Info(level, xp, STARTS[level - 1], STARTS.getOrNull(level))
    }

    // ---- unlimited XP (Long) + gold XP: every 1000 XP is one gold XP; the XP itself is never spent, gold is just 1000-step count ----
    private fun migrate(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper) {
        if (prefs.rDragonXpL().get() == 0L) prefs.rDragonXp().get().takeIf { it > 0 }?.let { prefs.rDragonXpL().set(it.toLong()) }
        if (prefs.rDragonXpBonusL().get() == 0L) prefs.rDragonXpBonus().get().takeIf { it > 0 }?.let { prefs.rDragonXpBonusL().set(it.toLong()) }
    }

    /**
     * owner 5 Dec: the combo once exploded the stored bonus (1.7e18, then it overflowed to a NEGATIVE number). One time only: if the
     * total (chapters + hours + bonus) is negative or absurd, the bonus is set so the total becomes 8 quintillion (owner 5 Dec: "رجّعه 8 كوانتيليون", about what he had before the overflow; the exact value is lost).
     */
    private const val RESTORE_XP = 8_000_000_000_000_000_000L

    fun repairIfBroken(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper, chapters: Int, readMs: Long) {
        if (prefs.rXpRepaired().get()) return
        val bonus = bonusXp(prefs)
        val total = safeAdd(xp(chapters, readMs, 0L), bonus.coerceAtLeast(0L))
        if (bonus < 0L || total < 0L || total > 9_000_000_000_000_000_000L) {
            prefs.rDragonXpBonusL().set((RESTORE_XP - xp(chapters, readMs, 0L)).coerceAtLeast(0L))
        }
        prefs.rXpRepaired().set(true)
    }

    fun totalXp(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper): Long { migrate(prefs); return prefs.rDragonXpL().get().coerceIn(0L, MAX_XP) }
    fun bonusXp(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper): Long { migrate(prefs); return prefs.rDragonXpBonusL().get() }
    fun setTotalXp(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper, v: Long) { prefs.rDragonXpL().set(v.coerceIn(0L, MAX_XP)) }

    /** Adds [gain] to the total and [extra] (the part beyond the plain chapter XP) to the bonus. */
    fun addXp(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper, gain: Long, extra: Long = gain) {
        migrate(prefs)
        prefs.rDragonXpBonusL().set(safeAdd(prefs.rDragonXpBonusL().get(), extra))
        prefs.rDragonXpL().set(safeAdd(prefs.rDragonXpL().get(), gain))
    }

    /** Gold COINS ever earned: 1 per 1000 XP of the whole history. It is a currency (a shop comes later), not XP. */
    const val XP_PER_STAR = 1_000_000L // owner 5 Dec: one blue star per million XP (was 1000)
    fun gold(xp: Long): Long = xp / XP_PER_STAR

    // owner 5 Dec: the old "coin" is now the BLUE STAR (1 per 1000 XP, spent in the shop). Every 1000 stars turn into 1 GOLD coin and LEAVE the star
    // balance, so the star number never gets huge. Derived (nothing extra is stored), so it heals itself when the XP is corrected. The level still
    // comes from the lifetime XP, which is never spent.
    const val STARS_PER_GOLD = 100_000_000_000L // owner 5 Dec: 100 billion stars = 1 gold coin

    /** Stars earned from XP minus stars spent in the shop, BEFORE the 1000-stars-to-gold step. */
    private fun starBase(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper): Long =
        (gold(totalXp(prefs)) - prefs.rGoldSpent().get()).coerceAtLeast(0L)

    /** Stars the owner can spend now (always below 1000, the rest became gold coins). */
    fun starBalance(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper): Long = starBase(prefs) % STARS_PER_GOLD

    /** Gold coins made so far from stars. */
    fun goldCoinsEarned(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper): Long = starBase(prefs) / STARS_PER_GOLD

    /** Gold coins the owner can spend now. */
    fun goldCoinBalance(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper): Long =
        (goldCoinsEarned(prefs) - prefs.rGoldCoinsSpent().get()).coerceAtLeast(0L)

    /** Kept for old callers: the spendable stars. */
    fun goldBalance(prefs: eu.kanade.tachiyomi.data.preference.PreferencesHelper): Long = starBalance(prefs)

    /** The whole number with separators (400,000), no K/M shortening. */
    fun full(v: Long): String = String.format(java.util.Locale.US, "%,d", v)

    /** 999 -> "999", 12345 -> "12.3K", then M, B, T, Qa, Qi, Sx, Sp, Oc (so a huge combo still fits a small label). */
    fun compact(v: Long): String {
        if (v < 10_000L) return String.format(java.util.Locale.US, "%,d", v)
        val units = arrayOf("K", "M", "B", "T", "Qa", "Qi")
        var d = v.toDouble()
        var i = -1
        while (d >= 1000.0 && i < units.lastIndex) { d /= 1000.0; i++ }
        return String.format(java.util.Locale.US, if (d >= 100) "%.0f%s" else if (d >= 10) "%.1f%s" else "%.2f%s", d, units[i])
    }

    /** ONE fixed size (dp) of the little dragon in every state and screen (owner 4 Dec): the size he had on the home screen (72 x 1.15). No setting, no level factor. */
    const val DRAGON_DP = 83
}
