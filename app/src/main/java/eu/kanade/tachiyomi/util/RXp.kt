package eu.kanade.tachiyomi.util

import android.content.Context
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * R: XP per finished chapter with a combo. A reading session = chapters finished with gaps under 30 minutes.
 * Doubles per chapter of the session: 10, 20, 40, 80... XP (owner, 24 Nov 15:08). Without the combo shield the multiplier stops at x30
 * (owner, 2 Dec); the shield lifts that cap for the rest of the combo. The base is
 * [RDragonLevel.XP_PER_CHAPTER]; the extra part is saved in `r_dragon_xp_bonus` so the history based total stays valid.
 */
object RXp {
    private const val SESSION_GAP_MS = 30 * 60 * 1000L

    /** What the last finished chapter gave (shown on the end card). */
    @Volatile var lastGain: Long = 0L
    @Volatile var lastMultiplier: Float = 1f
    @Volatile var lastCombo: Int = 0
    /** Card details (owner 1 Dec): the combo shield saved the combo on this chapter / the x2 booster was active / how the gain splits. */
    @Volatile var lastShieldUsed: Boolean = false
    @Volatile var lastBoosted: Boolean = false
    @Volatile var lastComboPart: Long = 0L // gain without the booster = base + what the combo added

    /** The reader sets this to animate the XP counter (gain, total xp after it); called on the main thread. */
    @Volatile var onGain: ((Long, Long) -> Unit)? = null

    /** A short retro "coin" sound (two square-wave notes), synthesized, no sound file needed. */
    /** Hammer mode (reader menu): no sound at all and no XP counter while reading (owner 5 Dec). */
    fun hammerSilent(): Boolean = runCatching { Injekt.get<PreferencesHelper>().rHammerMode().get() }.getOrDefault(false)

    fun playCoin() {
        if (hammerSilent()) return
        try {
            val rate = 22050
            fun tone(freq: Double, ms: Int): ShortArray {
                val n = rate * ms / 1000
                return ShortArray(n) { i ->
                    val t = i / rate.toDouble()
                    val sq = if (Math.sin(2 * Math.PI * freq * t) >= 0) 1.0 else -1.0
                    val env = 1.0 - i.toDouble() / n
                    (sq * env * 5200).toInt().toShort()
                }
            }
            val pcm = tone(988.0, 90) + tone(1319.0, 320)
            val track = android.media.AudioTrack.Builder()
                .setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_GAME)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    android.media.AudioFormat.Builder()
                        .setSampleRate(rate)
                        .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.setNotificationMarkerPosition(pcm.size)
            track.setPlaybackPositionUpdateListener(object : android.media.AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: android.media.AudioTrack) { t.release() }
                override fun onPeriodicNotification(t: android.media.AudioTrack) {}
            })
            track.play()
        } catch (_: Exception) {
        }
    }

    /** Doubles with every chapter of the session: 1st x1 (10 XP), 2nd x2 (20), 3rd x4 (40), 4th x8 (80)... capped at x1024. */
    /** The small dragon cheers every 10 chapters in a row (10, 20, 30 ...). */
    fun isCheerCount(count: Int): Boolean = count > 0 && count % 10 == 0

    /** Without the shield the multiplier never goes above this (owner 2 Dec: "x30 at most, with the shield it goes on"). */
    const val MAX_FREE_MULTIPLIER = 30L

    /** With the shield the cap is lifted, but only up to this (owner 4 Dec: the XP exploded to 1.7e18 after ~57 chapters in a row with the shield): x100 and it stops. */
    const val MAX_SHIELD_MULTIPLIER = 100L

    fun multiplier(count: Int, uncapped: Boolean = false): Float {
        val raw = (1L shl (count - 1).coerceIn(0, MAX_DOUBLINGS)).toFloat()
        return minOf(raw, (if (uncapped) MAX_SHIELD_MULTIPLIER else MAX_FREE_MULTIPLIER).toFloat())
    }

    /** The multiplier of the running combo as it is now (reads the saved "shield lifted the cap" flag). */
    fun currentMultiplier(context: Context, count: Int): Float =
        multiplier(count, context.getSharedPreferences("r_xp", Context.MODE_PRIVATE).getBoolean("uncapped", false))

    /** x2 per chapter with no practical limit: 2^58 x 10 XP is the biggest value that still fits a Long. */
    private const val MAX_DOUBLINGS = 58

    /** XP of the [count]-th chapter of a session: 10, 20, 40, 80 ... (Long). */
    fun gainFor(count: Int, uncapped: Boolean = false): Long {
        val raw = RDragonLevel.XP_PER_CHAPTER.toLong() shl (count - 1).coerceIn(0, MAX_DOUBLINGS)
        return minOf(raw, RDragonLevel.XP_PER_CHAPTER * (if (uncapped) MAX_SHIELD_MULTIPLIER else MAX_FREE_MULTIPLIER))
    }

    /** Keeps a running combo alive while the owner does something else in the reader (e.g. opens the chapter list): refreshes the time of the last read. */
    fun touch(context: Context) {
        val sp = context.getSharedPreferences("r_xp", Context.MODE_PRIVATE)
        if (sp.getInt("count", 0) > 0 && System.currentTimeMillis() - sp.getLong("last", 0L) <= SESSION_GAP_MS) {
            sp.edit().putLong("last", System.currentTimeMillis()).apply()
        }
    }

    /** The running combo read from the saved prefs (survives the reader being recreated / the process dying): 0 when it already broke. */
    fun persistedCombo(context: Context): Int {
        val sp = context.getSharedPreferences("r_xp", Context.MODE_PRIVATE)
        val last = sp.getLong("last", 0L)
        return if (last > 0L && System.currentTimeMillis() - last <= SESSION_GAP_MS) sp.getInt("count", 0) else 0
    }

    /** Time left before the running combo breaks (30 min after the last finished chapter); 0 when there is no combo. */
    fun comboRemainingMs(context: Context): Long {
        val sp = context.getSharedPreferences("r_xp", Context.MODE_PRIVATE)
        val last = sp.getLong("last", 0L)
        if (last <= 0L || sp.getInt("count", 0) <= 0) return 0L
        return (SESSION_GAP_MS - (System.currentTimeMillis() - last)).coerceAtLeast(0L)
    }

    /** Call once when a chapter becomes read (it was not read before). Returns the xp gained. */
    fun onChapterRead(context: Context, prefs: PreferencesHelper = Injekt.get()): Long {
        val sp = context.getSharedPreferences("r_xp", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = sp.getLong("last", 0L)
        var keep = now - last <= SESSION_GAP_MS
        var shieldUsed = false
        // R shop: a combo shield (bought AND switched on by the owner from the chapter card) keeps the combo alive once after a long break
        if (!keep && last > 0L && sp.getInt("count", 0) > 0 && prefs.rShieldArmed().get() && prefs.rComboShields().get() > 0) {
            prefs.rComboShields().set(prefs.rComboShields().get() - 1)
            prefs.rShieldArmed().set(false)
            keep = true
            shieldUsed = true
        }
        val oldCount = sp.getInt("count", 0)
        val levelBefore = runCatching { RDragonLevel.info(RDragonLevel.totalXp(prefs)).displayLevel }.getOrDefault(0)
        // R reactions: a combo of 3+ chapters that just broke makes the small dragon angry (shown when the main screen is back)
        if (!keep && last > 0L && oldCount >= 3) RReactions.queue("angry")
        val count = (if (keep) sp.getInt("count", 0) else 0) + 1
        // the cap lifted by a shield stays lifted until this combo breaks
        var uncapped = keep && sp.getBoolean("uncapped", false)
        // the first time the multiplier would pass x30: an armed shield (bought, switched on by the owner) lifts the cap
        if (!uncapped && multiplier(count, true) > MAX_FREE_MULTIPLIER && prefs.rShieldArmed().get() && prefs.rComboShields().get() > 0) {
            prefs.rComboShields().set(prefs.rComboShields().get() - 1)
            prefs.rShieldArmed().set(false)
            uncapped = true
            shieldUsed = true
        }
        val mult = multiplier(count, uncapped)
        // R shop: x2 XP booster while it is active
        val boost = if (prefs.rBoostUntil().get() > now) 2L else 1L
        val gain = gainFor(count, uncapped) * boost
        val extra = gain - RDragonLevel.XP_PER_CHAPTER
        sp.edit().putLong("last", now).putInt("count", count).putBoolean("uncapped", uncapped).apply()
        RDragonLevel.addXp(prefs, gain, extra)
        lastGain = gain
        lastMultiplier = mult
        lastCombo = count
        lastShieldUsed = shieldUsed
        lastBoosted = boost > 1L
        lastComboPart = gainFor(count, uncapped)
        // R reactions: cheering when this chapter raised the level
        if (levelBefore > 0 && runCatching { RDragonLevel.info(RDragonLevel.totalXp(prefs)).displayLevel }.getOrDefault(0) > levelBefore) RReactions.queue("cheer")
        onGain?.let { cb ->
            val total = RDragonLevel.totalXp(prefs)
            android.os.Handler(android.os.Looper.getMainLooper()).post { cb(gain, total) }
        }
        return gain
    }
}
