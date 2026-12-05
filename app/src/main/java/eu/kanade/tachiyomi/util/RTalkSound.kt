package eu.kanade.tachiyomi.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.sin

/**
 * The little dragon's "talking" sound (the same blips as the main mascot, see RMascotView.playBlip) for dragons that show a ready-made bubble:
 * [talk] plays one short blip per letter (same 38 ms pace as the mascot's typewriter), pitched up and down so it sounds like talking.
 * Off when the mascot sound switch is off or the phone is on silent/vibrate.
 */
object RTalkSound {
    private var pool: SoundPool? = null
    private var blipId = 0
    private var ready = false
    private var n = 0
    private val handler = Handler(Looper.getMainLooper())
    private val rates = floatArrayOf(1.0f, 1.18f, 0.9f, 1.32f, 1.08f)

    fun talk(context: Context, text: String) {
        if (RXp.hammerSilent()) return
        val app = context.applicationContext
        if (!runCatching { Injekt.get<PreferencesHelper>().rMascotSound().get() }.getOrDefault(false)) return
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val p = pool ?: create(app)?.also { pool = it } ?: return
        handler.removeCallbacksAndMessages(null)
        var delay = 0L
        for (c in text) {
            if (!c.isWhitespace()) {
                handler.postDelayed({
                    if (ready) p.play(blipId, 0.35f, 0.35f, 1, 0, rates[n++ % rates.size])
                }, delay)
            }
            delay += 38L
        }
    }

    private fun create(context: Context): SoundPool? = try {
        val p = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            .build()
        p.setOnLoadCompleteListener { _, id, status -> if (id == blipId) ready = status == 0 }
        val file = File(context.cacheDir, "r_talk_blip.wav")
        writeBlip(file)
        blipId = p.load(file.absolutePath, 1)
        p
    } catch (e: Throwable) {
        null
    }

    private fun writeBlip(file: File) {
        val sampleRate = 22050
        val len = sampleRate * 45 / 1000
        val data = ByteBuffer.allocate(len * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env = exp(-i.toDouble() / (len * 0.35)) * (1.0 - exp(-i / 40.0))
            val v = (sin(2.0 * Math.PI * 520.0 * t) * 0.8 + sin(2.0 * Math.PI * 1040.0 * t) * 0.2) * env
            data.putShort((v * 0.8 * Short.MAX_VALUE).toInt().toShort())
        }
        RandomAccessFile(file, "rw").use { f ->
            f.setLength(0)
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray()).putInt(36 + len * 2).put("WAVE".toByteArray())
            header.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            header.putInt(sampleRate).putInt(sampleRate * 2).putShort(2).putShort(16)
            header.put("data".toByteArray()).putInt(len * 2)
            f.write(header.array())
            f.write(data.array())
        }
    }
}
