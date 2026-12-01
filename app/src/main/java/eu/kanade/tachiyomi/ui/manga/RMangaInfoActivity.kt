package eu.kanade.tachiyomi.ui.manga

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.util.system.setThemeByPref
import org.json.JSONArray
import org.json.JSONObject
import uy.kohesive.injekt.injectLazy
import yokai.presentation.theme.YokaiTheme
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * R (owner 1 Dec): the "i" (info) screen of every manga/manhwa: the power system, the maps (several side by side, the world grows),
 * notes / text and pictures. Everything lives in `filesDir/r_info/<source>_<hash of url>/` (info.json + the picture files) and is
 * included in the backup (see [RMangaInfo.zipFor] / [RMangaInfo.unzipInto], used by PreferenceBackupCreator / Restorer).
 */
class RMangaInfoActivity : AppCompatActivity() {
    private val preferences: PreferencesHelper by injectLazy()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setThemeByPref(preferences)
        val source = intent.getLongExtra(EXTRA_SOURCE, 0L)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val dir = RMangaInfo.dir(this, source, url)
        setContent {
            var info by remember { mutableStateOf(RMangaInfo.load(dir)) }
            fun update(n: RMangaInfo.Info) {
                info = n
                RMangaInfo.save(dir, n)
            }
            var pickMap by remember { mutableStateOf(true) }
            var editCap by remember { mutableStateOf<Int?>(null) }
            var viewing by remember { mutableStateOf<String?>(null) }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                runCatching {
                    dir.mkdirs()
                    val f = File(dir, "p_${System.currentTimeMillis()}.img")
                    contentResolver.openInputStream(uri)?.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                    if (pickMap) update(info.copy(maps = info.maps + RMangaInfo.Cap("", f.name))) else update(info.copy(images = info.images + f.name))
                }
            }
            YokaiTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.statusBarsPadding().verticalScroll(rememberScrollState())) {
                        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("←", fontSize = 26.sp, modifier = Modifier.clickable { finish() }.padding(12.dp))
                            Column {
                                Text("ⓘ معلومات", style = MaterialTheme.typography.titleLarge)
                                Text(title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                        HorizontalDivider()
                        Section("⚡ نظام القوة")
                        OutlinedTextField(
                            value = info.power,
                            onValueChange = { update(info.copy(power = it)) },
                            placeholder = { Text("مستويات القوة، الرتب، القدرات...") },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            minLines = 3,
                        )
                        Section("🗺 الخرائط (اضغط للتكبير)")
                        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(info.maps) { i, cap ->
                                Column(modifier = Modifier.width(220.dp)) {
                                    PictureBox(File(dir, cap.file), Modifier.height(160.dp).fillMaxWidth()) { viewing = cap.file }
                                    Text(cap.title.ifBlank { "بدون اسم" }, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    Row {
                                        Text("✏", fontSize = 18.sp, modifier = Modifier.clickable { editCap = i }.padding(6.dp))
                                        Text("🗑", fontSize = 18.sp, modifier = Modifier.clickable {
                                            File(dir, cap.file).delete()
                                            update(info.copy(maps = info.maps.filterIndexed { k, _ -> k != i }))
                                        }.padding(6.dp))
                                    }
                                }
                            }
                            item {
                                AddBox("+ خريطة") {
                                    pickMap = true
                                    picker.launch("image/*")
                                }
                            }
                        }
                        Section("📝 ملاحظات وكلام")
                        OutlinedTextField(
                            value = info.notes,
                            onValueChange = { update(info.copy(notes = it)) },
                            placeholder = { Text("أي حاجة تحب تفتكرها عن العمل...") },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            minLines = 5,
                        )
                        Section("🖼 صور")
                        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(info.images) { i, name ->
                                Column(modifier = Modifier.width(140.dp)) {
                                    PictureBox(File(dir, name), Modifier.height(140.dp).fillMaxWidth()) { viewing = name }
                                    Text("🗑", fontSize = 18.sp, modifier = Modifier.clickable {
                                        File(dir, name).delete()
                                        update(info.copy(images = info.images.filterIndexed { k, _ -> k != i }))
                                    }.padding(6.dp))
                                }
                            }
                            item {
                                AddBox("+ صورة") {
                                    pickMap = false
                                    picker.launch("image/*")
                                }
                            }
                        }
                        Spacer(Modifier.height(40.dp))
                    }
                    editCap?.let { idx ->
                        var text by remember(idx) { mutableStateOf(info.maps.getOrNull(idx)?.title.orEmpty()) }
                        AlertDialog(
                            onDismissRequest = { editCap = null },
                            title = { Text("اسم الخريطة / المكان الحالي") },
                            text = { OutlinedTextField(value = text, onValueChange = { text = it }) },
                            confirmButton = {
                                TextButton(onClick = {
                                    update(info.copy(maps = info.maps.mapIndexed { k, c -> if (k == idx) c.copy(title = text) else c }))
                                    editCap = null
                                }) { Text("حفظ") }
                            },
                            dismissButton = { TextButton(onClick = { editCap = null }) { Text("إلغاء") } },
                        )
                    }
                    viewing?.let { name -> FullPicture(File(dir, name)) { viewing = null } }
                }
            }
        }
    }

    companion object {
        const val EXTRA_SOURCE = "source"
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"

        fun open(context: Context, source: Long, url: String, title: String) {
            context.startActivity(
                Intent(context, RMangaInfoActivity::class.java)
                    .putExtra(EXTRA_SOURCE, source).putExtra(EXTRA_URL, url).putExtra(EXTRA_TITLE, title),
            )
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
}

@Composable
private fun AddBox(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.width(120.dp).height(140.dp).clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(label, style = MaterialTheme.typography.bodyMedium) }
}

private fun Modifier.androidxBackground(color: androidx.compose.ui.graphics.Color): Modifier = this.then(Modifier.background(color))

@Composable
private fun PictureBox(file: File, modifier: Modifier, onClick: () -> Unit) {
    val bmp = remember(file.path) { RMangaInfo.decode(file, 900) }
    Box(modifier = modifier.clip(MaterialTheme.shapes.medium).clickable { onClick() }, contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Text("⚠")
    }
}

@Composable
private fun FullPicture(file: File, onClose: () -> Unit) {
    val bmp = remember(file.path) { RMangaInfo.decode(file, 2400) }
    var scale by remember { mutableStateOf(1f) }
    var ox by remember { mutableStateOf(0f) }
    var oy by remember { mutableStateOf(0f) }
    Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().androidxBackground(androidx.compose.ui.graphics.Color.Black)) {
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 6f)
                                ox += pan.x
                                oy += pan.y
                            }
                        }
                        .graphicsLayer(scaleX = scale, scaleY = scale, translationX = ox, translationY = oy),
                )
            }
            Text("✕", fontSize = 28.sp, color = androidx.compose.ui.graphics.Color.White, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().clickable { onClose() }.padding(16.dp))
        }
    }
}

object RMangaInfo {
    data class Cap(val title: String, val file: String)
    data class Info(val power: String = "", val notes: String = "", val maps: List<Cap> = emptyList(), val images: List<String> = emptyList())

    fun key(source: Long, url: String) = "${source}_${Integer.toHexString(url.hashCode())}"

    fun dir(context: Context, source: Long, url: String) = File(context.filesDir, "r_info/" + key(source, url))

    fun load(dir: File): Info = runCatching {
        val o = JSONObject(File(dir, "info.json").readText())
        val maps = o.optJSONArray("maps") ?: JSONArray()
        val imgs = o.optJSONArray("images") ?: JSONArray()
        Info(
            o.optString("power"),
            o.optString("notes"),
            (0 until maps.length()).map { Cap(maps.getJSONObject(it).optString("title"), maps.getJSONObject(it).optString("file")) },
            (0 until imgs.length()).map { imgs.getString(it) },
        )
    }.getOrDefault(Info())

    fun save(dir: File, info: Info) {
        runCatching {
            dir.mkdirs()
            val o = JSONObject()
            o.put("power", info.power)
            o.put("notes", info.notes)
            o.put("maps", JSONArray().apply { info.maps.forEach { put(JSONObject().put("title", it.title).put("file", it.file)) } })
            o.put("images", JSONArray().apply { info.images.forEach { put(it) } })
            File(dir, "info.json").writeText(o.toString())
        }
    }

    fun decode(file: File, max: Int): android.graphics.Bitmap? = runCatching {
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, b)
        var s = 1
        while (b.outWidth / (s * 2) >= max || b.outHeight / (s * 2) >= max) s *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = s })
    }.getOrNull()

    /** The whole folder of one manga as a zip (for the backup). */
    fun zipFor(dir: File): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            dir.listFiles()?.filter { it.isFile }?.forEach { f ->
                z.putNextEntry(ZipEntry(f.name))
                z.write(f.readBytes())
                z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    fun unzipInto(dir: File, bytes: ByteArray) {
        dir.mkdirs()
        ZipInputStream(ByteArrayInputStream(bytes)).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (!e.isDirectory && !e.name.contains('/') && !e.name.contains("..")) File(dir, e.name).writeBytes(z.readBytes())
                e = z.nextEntry
            }
        }
    }
}
