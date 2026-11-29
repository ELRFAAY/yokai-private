package eu.kanade.tachiyomi.util

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import org.json.JSONArray
import org.json.JSONObject

/**
 * R (Google sync, step 1): ONE place that knows every R value worth syncing (all `r_*` keys of the default preferences:
 * name, banners, notes, favourites, XP, badges, shop, outfits, switches...) and WHEN each one was last changed.
 *
 * - [start] listens to the preferences and stamps every `r_*` change with the current time (also deletions = tombstones).
 *   The stamps live in their own small file, so the stamping never triggers itself.
 * - [snapshot] = JSON of every `r_*` value with its stamp: this is what a later step uploads.
 * - [merge] takes a remote snapshot: a remote value replaces the local one only when its stamp is NEWER (last change wins);
 *   it returns what changed locally and whether the local side has newer values that must be uploaded.
 *
 * Library / categories / history / tracking (step 6) are NOT here: they come from the app's backup.
 */
object RSyncStore {
    private const val META_FILE = "r_sync_meta"
    private const val META_TIMES = "times"
    private const val META_DEVICE = "device_id"
    private const val VERSION = 1

    /** Keys that never leave the phone (sync's own state, per-device runtime state). */
    private val LOCAL_ONLY_PREFIXES = listOf("r_sync_", "r_mascot_tf_seen", "r_last_open", "r_dragon_seen_level")

    private lateinit var prefs: SharedPreferences
    private lateinit var meta: SharedPreferences
    private var started = false
    @Volatile private var applying = false

    // keys written by [merge]: SharedPreferences tells its listeners LATER (on the main thread), so a flag is not enough;
    // each of these keys is skipped once, so a remote value keeps the remote stamp instead of "now"
    private val fromRemote = java.util.Collections.synchronizedSet(HashSet<String>())

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || !isSyncable(key)) return@OnSharedPreferenceChangeListener
        if (applying || fromRemote.remove(key)) return@OnSharedPreferenceChangeListener
        stamp(key, System.currentTimeMillis())
    }

    fun isSyncable(key: String) = key.startsWith("r_") && LOCAL_ONLY_PREFIXES.none { key.startsWith(it) }

    /** Call once from the Application. Safe to call twice. */
    @Synchronized
    fun start(context: Context) {
        if (started) return
        prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        meta = context.applicationContext.getSharedPreferences(META_FILE, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(listener) // SharedPreferences keeps listeners weakly: [listener] is a field, so it stays
        started = true
    }

    /** Stable random id of this phone (to tell who wrote what, and to ignore our own echo). */
    fun deviceId(): String {
        meta.getString(META_DEVICE, null)?.let { return it }
        val id = java.util.UUID.randomUUID().toString()
        meta.edit().putString(META_DEVICE, id).apply()
        return id
    }

    private fun times(): JSONObject = try { JSONObject(meta.getString(META_TIMES, "{}") ?: "{}") } catch (e: Exception) { JSONObject() }

    @Synchronized
    private fun stamp(key: String, t: Long) {
        val j = times()
        j.put(key, t)
        meta.edit().putString(META_TIMES, j.toString()).apply()
    }

    /** Last change of [key] (0 = never changed since sync was added: older than any real change). */
    fun modifiedAt(key: String): Long = times().optLong(key, 0L)

    /** The whole R state as JSON, every item with its type, value and stamp. A removed key becomes a tombstone. */
    @Synchronized
    fun snapshot(): JSONObject {
        val t = times()
        val items = JSONObject()
        val live = HashSet<String>()
        for ((key, value) in prefs.all) {
            if (!isSyncable(key) || value == null) continue
            live.add(key)
            val o = JSONObject().put("t", t.optLong(key, 0L))
            when (value) {
                is Boolean -> o.put("k", "b").put("v", value)
                is Int -> o.put("k", "i").put("v", value)
                is Long -> o.put("k", "l").put("v", value)
                is Float -> o.put("k", "f").put("v", value.toDouble())
                is String -> o.put("k", "s").put("v", value)
                is Set<*> -> o.put("k", "ss").put("v", JSONArray(value.map { it.toString() }))
                else -> continue
            }
            items.put(key, o)
        }
        // tombstones: stamped keys that no longer exist
        t.keys().forEach { key ->
            if (key !in live && isSyncable(key)) items.put(key, JSONObject().put("t", t.optLong(key)).put("k", "x"))
        }
        return JSONObject().put("version", VERSION).put("device", deviceId()).put("saved", System.currentTimeMillis()).put("items", items)
    }

    class MergeResult(
        /** keys whose local value was replaced by the remote one */
        val applied: List<String>,
        /** true when this phone has newer values than the remote snapshot (upload again after the merge) */
        val localIsNewer: Boolean,
    )

    /** Merge a remote [snapshot]: newer stamp wins per key. Equal stamps keep the local value. */
    @Synchronized
    fun merge(remote: JSONObject): MergeResult {
        val remoteItems = remote.optJSONObject("items") ?: return MergeResult(emptyList(), false)
        val localItems = snapshot().getJSONObject("items")
        val applied = ArrayList<String>()
        var localNewer = false
        val edit = prefs.edit()
        val newTimes = times()
        applying = true
        try {
            remoteItems.keys().forEach { key ->
                if (!isSyncable(key)) return@forEach
                val r = remoteItems.optJSONObject(key) ?: return@forEach
                val rt = r.optLong("t", 0L)
                val l = localItems.optJSONObject(key)
                val lt = l?.optLong("t", 0L) ?: -1L // absent locally = older than anything (even a never-stamped remote value)
                if (rt > lt) {
                    when (r.optString("k")) {
                        "b" -> edit.putBoolean(key, r.getBoolean("v"))
                        "i" -> edit.putInt(key, r.getInt("v"))
                        "l" -> edit.putLong(key, r.getLong("v"))
                        "f" -> edit.putFloat(key, r.getDouble("v").toFloat())
                        "s" -> edit.putString(key, r.getString("v"))
                        "ss" -> {
                            val a = r.getJSONArray("v")
                            edit.putStringSet(key, (0 until a.length()).map { a.getString(it) }.toSet())
                        }
                        "x" -> edit.remove(key)
                        else -> return@forEach
                    }
                    newTimes.put(key, rt)
                    fromRemote.add(key)
                    applied.add(key)
                } else if (lt > rt) {
                    localNewer = true
                }
            }
            // keys that exist only here: the remote has never seen them
            localItems.keys().forEach { key -> if (!remoteItems.has(key)) localNewer = true }
            edit.apply()
            meta.edit().putString(META_TIMES, newTimes.toString()).apply()
        } finally {
            applying = false
        }
        return MergeResult(applied, localNewer)
    }
}
