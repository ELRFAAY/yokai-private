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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.util.system.setThemeByPref
import kotlinx.coroutines.launch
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
 * R (owner 1 Dec): the "i" (info) screen of every manga/manhwa. Same look as the profile: a BANNER with a small round PICTURE (both empty at
 * first, the owner adds them), then 3 swipeable pages: information (as many entries as he wants), maps and pictures (any number, side by
 * side in a grid, select 2+ and tap "قارن" to see them next to each other, each pinch-zoomable). Everything lives in
 * `filesDir/r_info/<source>_<hash of url>/` (info.json + picture files) and is in the backup (see [RMangaInfo.zipFor] / [RMangaInfo.unzipInto]).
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
            // which list a picked picture goes to: banner / avatar / maps / images
            var target by remember { mutableStateOf("maps") }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
                if (uris.isNullOrEmpty()) return@rememberLauncherForActivityResult
                runCatching {
                    dir.mkdirs()
                    val names = uris.mapIndexed { i, uri ->
                        val f = File(dir, "p_${System.currentTimeMillis()}_$i.img")
                        contentResolver.openInputStream(uri)?.use { inp -> f.outputStream().use { o -> inp.copyTo(o) } }
                        f.name
                    }
                    when (target) {
                        "banner" -> update(info.copy(banner = names.first()))
                        "avatar" -> update(info.copy(avatar = names.first()))
                        "maps" -> update(info.copy(maps = info.maps + names.map { RMangaInfo.Cap("", it) }))
                        else -> update(info.copy(images = info.images + names.map { RMangaInfo.Cap("", it) }))
                    }
                }
            }
            val pager = rememberPagerState(pageCount = { 3 })
            val scope = rememberCoroutineScope()
            YokaiTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // banner + round picture, like the profile
                        Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(150.dp).background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { target = "banner"; picker.launch("image/*") },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (info.banner.isNotBlank()) Pic(File(dir, info.banner), Modifier.fillMaxSize(), 1400, ContentScale.Crop)
                                else Text("＋ أضف بانر", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "←", fontSize = 24.sp, color = Color.White,
                                modifier = Modifier.statusBarsPadding().padding(8.dp).clip(CircleShape).background(Color(0x66000000)).clickable { finish() }.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                            Row(modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp), verticalAlignment = Alignment.Bottom) {
                                Box(
                                    modifier = Modifier.size(84.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface)
                                        .border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
                                        .clickable { target = "avatar"; picker.launch("image/*") },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (info.avatar.isNotBlank()) Pic(File(dir, info.avatar), Modifier.fillMaxSize(), 400, ContentScale.Crop)
                                    else Text("＋", fontSize = 28.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, modifier = Modifier.padding(start = 12.dp, bottom = 6.dp).width(220.dp))
                            }
                        }
                        // tabs
                        val labels = listOf("ⓘ المعلومات", "🗺 الخرائط", "🖼 الصور")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            labels.forEachIndexed { i, l ->
                                val sel = pager.currentPage == i
                                Column(modifier = Modifier.weight(1f).clickable { scope.launch { pager.animateScrollToPage(i) } }.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(l, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(6.dp))
                                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent))
                                }
                            }
                        }
                        HorizontalDivider()
                        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                            when (page) {
                                0 -> EntriesPage(info.entries) { update(info.copy(entries = it)) }
                                1 -> GalleryPage(
                                    dir, info.maps, "+ خريطة", "اسم الخريطة / المكان الحالي",
                                    onAdd = { target = "maps"; picker.launch("image/*") },
                                ) { update(info.copy(maps = it)) }
                                else -> GalleryPage(
                                    dir, info.images, "+ صورة", "اسم الصورة",
                                    onAdd = { target = "images"; picker.launch("image/*") },
                                ) { update(info.copy(images = it)) }
                            }
                        }
                    }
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

/** Page 1: any number of information entries (a title and a text each): power system, characters, timeline... */
@Composable
private fun EntriesPage(entries: List<RMangaInfo.Entry>, onChange: (List<RMangaInfo.Entry>) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        itemsIndexed(entries) { i, e ->
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = e.title, onValueChange = { v -> onChange(entries.mapIndexed { k, x -> if (k == i) x.copy(title = v) else x }) },
                            placeholder = { Text("العنوان (نظام القوة، الشخصيات...)") }, singleLine = true, modifier = Modifier.weight(1f),
                        )
                        Text("🗑", fontSize = 20.sp, modifier = Modifier.clickable { onChange(entries.filterIndexed { k, _ -> k != i }) }.padding(10.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = e.text, onValueChange = { v -> onChange(entries.mapIndexed { k, x -> if (k == i) x.copy(text = v) else x }) },
                        placeholder = { Text("اكتب المعلومة...") }, minLines = 3, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item {
            Text(
                "+ معلومة جديدة", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable { onChange(entries + RMangaInfo.Entry("", "")) }.padding(16.dp),
            )
        }
    }
}

/** Pages 2 and 3: pictures in a 2-column grid (side by side). Tap = full screen; tick 2+ and press "قارن" to put them next to each other. */
@Composable
private fun GalleryPage(
    dir: File,
    list: List<RMangaInfo.Cap>,
    addLabel: String,
    captionTitle: String,
    onAdd: () -> Unit,
    onChange: (List<RMangaInfo.Cap>) -> Unit,
) {
    val selected = remember { mutableStateListOf<Int>() }
    var viewing by remember { mutableStateOf<Int?>(null) }
    var comparing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Int?>(null) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(addLabel, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.clickable { onAdd() }.padding(8.dp))
            Spacer(Modifier.weight(1f))
            val ok = selected.size >= 2
            Text(
                "قارن (${selected.size})", style = MaterialTheme.typography.titleSmall,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(enabled = ok) { comparing = true }.padding(8.dp),
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2), contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(list) { i, cap ->
                val on = i in selected
                Column {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium).then(if (on) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium) else Modifier)) {
                        Pic(File(dir, cap.file), Modifier.fillMaxSize().clickable { viewing = i }, 900, ContentScale.Crop)
                        Text(
                            if (on) "☑" else "☐", fontSize = 22.sp, color = Color.White,
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp).clip(CircleShape).background(Color(0x88000000)).clickable { if (on) selected.remove(i) else selected.add(i) }.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(cap.title.ifBlank { "بدون اسم" }, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    Row {
                        Text("✏", fontSize = 18.sp, modifier = Modifier.clickable { editing = i }.padding(6.dp))
                        Text("🗑", fontSize = 18.sp, modifier = Modifier.clickable {
                            File(dir, cap.file).delete()
                            selected.clear()
                            onChange(list.filterIndexed { k, _ -> k != i })
                        }.padding(6.dp))
                    }
                }
            }
        }
    }
    editing?.let { idx ->
        var text by remember(idx) { mutableStateOf(list.getOrNull(idx)?.title.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(captionTitle) },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }) },
            confirmButton = { TextButton(onClick = { onChange(list.mapIndexed { k, c -> if (k == idx) c.copy(title = text) else c }); editing = null }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("إلغاء") } },
        )
    }
    viewing?.let { idx -> list.getOrNull(idx)?.let { ZoomDialog(listOf(File(dir, it.file) to it.title)) { viewing = null } } }
    if (comparing) {
        val files = selected.sorted().mapNotNull { list.getOrNull(it) }.map { File(dir, it.file) to it.title }
        ZoomDialog(files) { comparing = false }
    }
}

/** Full screen: one picture, or several side by side (each one pinch-zoomable on its own) for comparing. */
@Composable
private fun ZoomDialog(items: List<Pair<File, String>>, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Row(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 44.dp)) {
                items.forEach { (file, cap) ->
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        ZoomPic(file, Modifier.weight(1f).fillMaxWidth())
                        if (cap.isNotBlank()) Text(cap, color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(4.dp))
                    }
                }
            }
            Text("✕", fontSize = 28.sp, color = Color.White, modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().clickable { onClose() }.padding(12.dp))
        }
    }
}

@Composable
private fun ZoomPic(file: File, modifier: Modifier) {
    val bmp = remember(file.path) { RMangaInfo.decode(file, 2400) }
    var scale by remember { mutableStateOf(1f) }
    var ox by remember { mutableStateOf(0f) }
    var oy by remember { mutableStateOf(0f) }
    Box(modifier = modifier.clip(androidx.compose.ui.graphics.RectangleShape)) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit,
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
    }
}

@Composable
private fun Pic(file: File, modifier: Modifier, max: Int, scale: ContentScale) {
    val bmp = remember(file.path) { RMangaInfo.decode(file, max) }
    if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = scale, modifier = modifier)
    else Box(modifier, contentAlignment = Alignment.Center) { Text("⚠") }
}

object RMangaInfo {
    data class Cap(val title: String, val file: String)
    data class Entry(val title: String, val text: String)
    data class Info(
        val banner: String = "",
        val avatar: String = "",
        val entries: List<Entry> = emptyList(),
        val maps: List<Cap> = emptyList(),
        val images: List<Cap> = emptyList(),
    )

    fun key(source: Long, url: String) = "${source}_${Integer.toHexString(url.hashCode())}"

    fun dir(context: Context, source: Long, url: String) = File(context.filesDir, "r_info/" + key(source, url))

    fun load(dir: File): Info = runCatching {
        val o = JSONObject(File(dir, "info.json").readText())
        fun caps(name: String): List<Cap> {
            val arr = o.optJSONArray(name) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                val v = arr.get(i)
                when (v) {
                    is JSONObject -> Cap(v.optString("title"), v.optString("file"))
                    is String -> Cap("", v) // the first version stored plain file names
                    else -> null
                }
            }
        }
        val entries = mutableListOf<Entry>()
        val arr = o.optJSONArray("entries")
        if (arr != null) for (i in 0 until arr.length()) entries += Entry(arr.getJSONObject(i).optString("title"), arr.getJSONObject(i).optString("text"))
        // the first version had a power-system text and a notes text
        if (o.optString("power").isNotBlank()) entries.add(0, Entry("نظام القوة", o.optString("power")))
        if (o.optString("notes").isNotBlank()) entries += Entry("ملاحظات", o.optString("notes"))
        Info(o.optString("banner"), o.optString("avatar"), entries, caps("maps"), caps("images"))
    }.getOrDefault(Info())

    fun save(dir: File, info: Info) {
        runCatching {
            dir.mkdirs()
            val o = JSONObject()
            o.put("banner", info.banner)
            o.put("avatar", info.avatar)
            o.put("entries", JSONArray().apply { info.entries.forEach { put(JSONObject().put("title", it.title).put("text", it.text)) } })
            o.put("maps", JSONArray().apply { info.maps.forEach { put(JSONObject().put("title", it.title).put("file", it.file)) } })
            o.put("images", JSONArray().apply { info.images.forEach { put(JSONObject().put("title", it.title).put("file", it.file)) } })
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
