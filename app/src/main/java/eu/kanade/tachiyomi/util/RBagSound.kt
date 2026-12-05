package eu.kanade.tachiyomi.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random
import kotlin.math.exp
import kotlin.math.sin

/**
 * The little dragon's backpack sounds (owner 1 Dec), synthesized, no sound file needed: [open] = leather flap rustle + buckle click + two rising
 * sparkle notes; [close] = buckle snap + a soft thud. Follows Settings > R mascot sound and the phone's silent mode.
 */
object RBagSound {
    private var pool: SoundPool? = null
    private var openId = 0
    private var closeId = 0
    private var loaded = 0

    fun open(context: Context) = play(context, true)

    fun close(context: Context) = play(context, false)

    private fun play(context: Context, open: Boolean) {
        if (RXp.hammerSilent()) return
        val app = context.applicationContext
        if (!runCatching { Injekt.get<PreferencesHelper>().rMascotSound().get() }.getOrDefault(false)) return
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val p = pool ?: create(app)?.also { pool = it } ?: return
        val id = if (open) openId else closeId
        if (loaded >= 2) p.play(id, 0.7f, 0.7f, 1, 0, 1f)
    }

    private fun create(context: Context): SoundPool? = try {
        val p = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            .build()
        p.setOnLoadCompleteListener { _, _, status -> if (status == 0) loaded++ }
        val fo = File(context.cacheDir, "r_bag_open.wav")
        val fc = File(context.cacheDir, "r_bag_close.wav")
        writeWav(fo, synth(true))
        writeWav(fc, synth(false))
        openId = p.load(fo.absolutePath, 1)
        closeId = p.load(fc.absolutePath, 1)
        p
    } catch (e: Throwable) {
        null
    }

    private const val RATE = 22050

    private fun synth(open: Boolean): ShortArray {
        val ms = if (open) 520 else 300
        val len = RATE * ms / 1000
        val out = DoubleArray(len)
        val rnd = Random(if (open) 7 else 9)
        fun at(ms: Int) = RATE * ms / 1000
        if (open) {
            // flap rustle: low-passed noise swelling 0..140 ms
            var lp = 0.0
            for (i in 0 until at(160)) {
                lp += (rnd.nextDouble() * 2 - 1 - lp) * 0.25
                val env = sin(Math.PI * i / at(160))
                out[i] += lp * env * 0.9
            }
            // buckle click
            click(out, at(150), 2600.0, 0.8)
            // two rising sparkle notes
            note(out, at(230), 988.0, 150, 0.5)
            note(out, at(330), 1480.0, 190, 0.45)
        } else {
            // buckle snap, then the flap thud
            click(out, at(10), 2200.0, 0.9)
            note(out, at(40), 150.0, 200, 0.9)
            var lp = 0.0
            for (i in at(20) until at(140)) {
                lp += (rnd.nextDouble() * 2 - 1 - lp) * 0.12
                out[i] += lp * exp(-(i - at(20)).toDouble() / at(50)) * 0.5
            }
        }
        return ShortArray(len) { (out[it].coerceIn(-1.0, 1.0) * 0.8 * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun click(out: DoubleArray, start: Int, freq: Double, amp: Double) {
        val n = RATE * 18 / 1000
        for (i in 0 until n) {
            if (start + i >= out.size) break
            out[start + i] += sin(2.0 * Math.PI * freq * i / RATE) * exp(-i.toDouble() / (n * 0.2)) * amp
        }
    }

    private fun note(out: DoubleArray, start: Int, freq: Double, ms: Int, amp: Double) {
        val n = RATE * ms / 1000
        for (i in 0 until n) {
            if (start + i >= out.size) break
            val env = exp(-i.toDouble() / (n * 0.35)) * (1.0 - exp(-i / 60.0))
            out[start + i] += (sin(2.0 * Math.PI * freq * i / RATE) * 0.8 + sin(2.0 * Math.PI * freq * 2 * i / RATE) * 0.2) * env * amp
        }
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val data = ByteBuffer.allocate(pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { data.putShort(it) }
        RandomAccessFile(file, "rw").use { f ->
            f.setLength(0)
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray()).putInt(36 + pcm.size * 2).put("WAVE".toByteArray())
            header.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            header.putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            header.put("data".toByteArray()).putInt(pcm.size * 2)
            f.write(header.array())
            f.write(data.array())
        }
    }
}
