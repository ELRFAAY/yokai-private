package eu.kanade.tachiyomi.ui.manga

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt

/**
 * R (owner 1-2 Dec): the "i" (info) screen of every manga/manhwa. Like the profile: a BANNER with the round PICTURE sitting on its bottom
 * edge (middle) and the name right under it (both empty at first; they are changed only from the 3-dot menu, never by a stray tap), then
 * 3 swipeable pages: information (any number of entries), maps and pictures (any number, side by side in a grid; each picture has its own
 * 3-dot menu: rename / crop / delete; tick 2+ to compare, to JOIN them into one picture, or to tie them with a red string). The
 * "investigation board" puts the pictures on a cork board where they are dragged around, pinned, and linked by red strings.
 * Everything lives in `filesDir/r_info/<source>_<hash of url>/` (info.json + picture files) and is in the backup (see [RMangaInfo.zipFor]).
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
            var headMenu by remember { mutableStateOf(false) }
            YokaiTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // banner, with the round picture on its bottom edge (middle) and the name under it
                        Box(modifier = Modifier.fillMaxWidth().height(160.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                            if (info.banner.isNotBlank()) Pic(File(dir, info.banner), Modifier.fillMaxSize(), 1400, ContentScale.Crop)
                            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Scrim { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.clickable { finish() }.padding(10.dp)) }
                                Spacer(Modifier.weight(1f))
                                Box {
                                    Scrim { Icon(Icons.Filled.MoreVert, null, tint = Color.White, modifier = Modifier.clickable { headMenu = true }.padding(10.dp)) }
                                    DropdownMenu(expanded = headMenu, onDismissRequest = { headMenu = false }) {
                                        DropdownMenuItem(text = { Text(if (info.banner.isBlank()) "إضافة بانر" else "تغيير البانر") }, onClick = { headMenu = false; target = "banner"; picker.launch("image/*") })
                                        DropdownMenuItem(text = { Text(if (info.avatar.isBlank()) "إضافة صورة المانجا" else "تغيير صورة المانجا") }, onClick = { headMenu = false; target = "avatar"; picker.launch("image/*") })
                                        if (info.banner.isNotBlank()) DropdownMenuItem(text = { Text("إزالة البانر") }, onClick = { headMenu = false; File(dir, info.banner).delete(); update(info.copy(banner = "")) })
                                        if (info.avatar.isNotBlank()) DropdownMenuItem(text = { Text("إزالة صورة المانجا") }, onClick = { headMenu = false; File(dir, info.avatar).delete(); update(info.copy(avatar = "")) })
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.align(Alignment.BottomCenter).offset(y = 48.dp).size(96.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface).border(4.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (info.avatar.isNotBlank()) Pic(File(dir, info.avatar), Modifier.fillMaxSize(), 500, ContentScale.Crop)
                                else Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            }
                        }
                        Spacer(Modifier.height(54.dp))
                        Text(
                            title, style = MaterialTheme.typography.titleMedium, maxLines = 2, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        // tabs
                        val tabs = listOf(Icons.Outlined.Info to "المعلومات", Icons.Outlined.Map to "الخرائط", Icons.Outlined.PhotoLibrary to "الصور")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            tabs.forEachIndexed { i, (ic, l) ->
                                val sel = pager.currentPage == i
                                val col = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                Column(
                                    modifier = Modifier.weight(1f).clickable { scope.launch { pager.animateScrollToPage(i) } }.padding(top = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(ic, null, tint = col, modifier = Modifier.size(24.dp))
                                    Text(l, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = col)
                                    Spacer(Modifier.height(6.dp))
                                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent))
                                }
                            }
                        }
                        HorizontalDivider()
                        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                            when (page) {
                                0 -> EntriesPage(info.entries) { update(info.copy(entries = it)) }
                                1 -> GalleryPage(
                                    dir, info.maps, info.links,
                                    onAdd = { target = "maps"; picker.launch("image/*") },
                                    onLinks = { update(info.copy(links = it)) },
                                ) { update(info.copy(maps = it)) }
                                else -> GalleryPage(
                                    dir, info.images, info.links,
                                    onAdd = { target = "images"; picker.launch("image/*") },
                                    onLinks = { update(info.copy(links = it)) },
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

/** A dark round plate behind a white icon (so it can be seen over any banner). */
@Composable
private fun Scrim(content: @Composable () -> Unit) {
    Box(modifier = Modifier.clip(CircleShape).background(Color(0x66000000))) { content() }
}

private fun mi(label: String, act: () -> Unit): Pair<String, () -> Unit> = label to act

/** A "⋮" button with a drop-down menu: [items] are (label, action) pairs. */
@Composable
private fun Dots(tint: Color, items: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    Box {
        Icon(Icons.Filled.MoreVert, null, tint = tint, modifier = Modifier.clickable { open = true }.padding(8.dp))
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items.forEach { (label, act) -> DropdownMenuItem(text = { Text(label) }, onClick = { open = false; act() }) }
        }
    }
}

/** A square tile with an icon: the "add" button at the start of a list. */
@Composable
private fun AddTile(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
        Text(label, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Page 1: any number of information entries (a title and a text each): power system, characters, timeline... */
@Composable
private fun EntriesPage(entries: List<RMangaInfo.Entry>, onChange: (List<RMangaInfo.Entry>) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item {
            AddTile(Icons.Outlined.NoteAdd, "معلومة جديدة", Modifier.fillMaxWidth().height(76.dp)) { onChange(listOf(RMangaInfo.Entry("", "")) + entries) }
        }
        itemsIndexed(entries) { i, e ->
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.padding(start = 12.dp, top = 6.dp, end = 4.dp, bottom = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = e.title, onValueChange = { v -> onChange(entries.mapIndexed { k, x -> if (k == i) x.copy(title = v) else x }) },
                            placeholder = { Text("العنوان (نظام القوة، الشخصيات...)") }, singleLine = true, modifier = Modifier.weight(1f),
                        )
                        Dots(
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            buildList {
                                if (i > 0) add(mi("تحريك لفوق") { onChange(entries.toMutableList().also { l -> l.add(i - 1, l.removeAt(i)) }) })
                                if (i < entries.size - 1) add(mi("تحريك لتحت") { onChange(entries.toMutableList().also { l -> l.add(i + 1, l.removeAt(i)) }) })
                                add(mi("حذف") { onChange(entries.filterIndexed { k, _ -> k != i }) })
                            },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = e.text, onValueChange = { v -> onChange(entries.mapIndexed { k, x -> if (k == i) x.copy(text = v) else x }) },
                        placeholder = { Text("اكتب المعلومة...") }, minLines = 3, modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    )
                }
            }
        }
    }
}

/**
 * Pages 2 and 3: pictures in a 2-column grid (side by side), the first tile adds pictures. Tap = full screen; tick 2+ and use "قارن"
 * to see them next to each other; the top "⋮" can JOIN the ticked ones into one picture, tie them with a red string, or open the board.
 */
@Composable
private fun GalleryPage(
    dir: File,
    list: List<RMangaInfo.Cap>,
    links: List<Pair<String, String>>,
    onAdd: () -> Unit,
    onLinks: (List<Pair<String, String>>) -> Unit,
    onChange: (List<RMangaInfo.Cap>) -> Unit,
) {
    val selected = remember { mutableStateListOf<String>() } // file names
    var viewing by remember { mutableStateOf<Int?>(null) }
    var comparing by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Int?>(null) }
    var cropping by remember { mutableStateOf<Int?>(null) }
    var board by remember { mutableStateOf(false) }
    val chosen = list.filter { it.file in selected }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            val ok = chosen.size >= 2
            Text(
                "قارن (${chosen.size})", style = MaterialTheme.typography.titleSmall,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(enabled = ok) { comparing = true }.padding(vertical = 12.dp),
            )
            Spacer(Modifier.weight(1f))
            Dots(
                MaterialTheme.colorScheme.onSurfaceVariant,
                buildList {
                    add(mi("لوحة التحقيق (دبابيس وخيوط)") { board = true })
                    if (chosen.size >= 2) {
                        add(mi("ضم المحدد جنب بعض في صورة") {
                            RMangaInfo.merge(dir, chosen.map { it.file }, true)?.let { n -> onChange(list + RMangaInfo.Cap("", n)); selected.clear() }
                        })
                        add(mi("ضم المحدد فوق بعض في صورة") {
                            RMangaInfo.merge(dir, chosen.map { it.file }, false)?.let { n -> onChange(list + RMangaInfo.Cap("", n)); selected.clear() }
                        })
                        add(mi("ربط المحدد بخيط أحمر") {
                            val fresh = chosen.zipWithNext().map { it.first.file to it.second.file }.filter { p -> links.none { (a, b) -> (a == p.first && b == p.second) || (a == p.second && b == p.first) } }
                            onLinks(links + fresh)
                            selected.clear()
                        })
                    }
                    if (chosen.isNotEmpty()) add(mi("إلغاء التحديد") { selected.clear() })
                },
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2), contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(1) }) {
                AddTile(Icons.Outlined.AddPhotoAlternate, "إضافة صور", Modifier.fillMaxWidth().aspectRatio(1f)) { onAdd() }
            }
            itemsIndexed(list) { i, cap ->
                val on = cap.file in selected
                Column {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium).then(if (on) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium) else Modifier)) {
                        Pic(File(dir, cap.file), Modifier.fillMaxSize().clickable { viewing = i }, 900, ContentScale.Crop)
                        Text(
                            if (on) "☑" else "☐", fontSize = 20.sp, color = Color.White,
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp).clip(CircleShape).background(Color(0x88000000))
                                .clickable { if (on) selected.remove(cap.file) else selected.add(cap.file) }.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(cap.title.ifBlank { "بدون اسم" }, style = MaterialTheme.typography.bodySmall, maxLines = 2, modifier = Modifier.weight(1f).padding(start = 4.dp))
                        Dots(
                            MaterialTheme.colorScheme.onSurfaceVariant,
                            listOf(
                                mi("تسمية") { renaming = i },
                                mi("قص") { cropping = i },
                                mi("حذف") {
                                    File(dir, cap.file).delete()
                                    selected.remove(cap.file)
                                    onLinks(links.filter { it.first != cap.file && it.second != cap.file })
                                    onChange(list.filterIndexed { k, _ -> k != i })
                                },
                            ),
                        )
                    }
                }
            }
        }
    }
    renaming?.let { idx ->
        var text by remember(idx) { mutableStateOf(list.getOrNull(idx)?.title.orEmpty()) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("الاسم / المكان") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }) },
            confirmButton = { TextButton(onClick = { onChange(list.mapIndexed { k, c -> if (k == idx) c.copy(title = text) else c }); renaming = null }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("إلغاء") } },
        )
    }
    cropping?.let { idx ->
        list.getOrNull(idx)?.let { cap ->
            CropDialog(dir, cap, onClose = { cropping = null }) { newName ->
                onLinks(links.map { (a, b) -> (if (a == cap.file) newName else a) to (if (b == cap.file) newName else b) })
                onChange(list.mapIndexed { k, c -> if (k == idx) c.copy(file = newName) else c })
                selected.remove(cap.file)
                cropping = null
            }
        }
    }
    viewing?.let { idx -> list.getOrNull(idx)?.let { ZoomDialog(listOf(File(dir, it.file) to it.title)) { viewing = null } } }
    if (comparing) ZoomDialog(chosen.map { File(dir, it.file) to it.title }) { comparing = false }
    if (board) BoardDialog(dir, list, links, onLinks, onChange) { board = false }
}

/** Crop: four sliders cut the left / top / right / bottom edges, the shaded part is what goes away. */
@Composable
private fun CropDialog(dir: File, cap: RMangaInfo.Cap, onClose: () -> Unit, onDone: (String) -> Unit) {
    val bmp = remember(cap.file) { RMangaInfo.decode(File(dir, cap.file), 1600) }
    var l by remember { mutableStateOf(0f) }
    var t by remember { mutableStateOf(0f) }
    var r by remember { mutableStateOf(0f) }
    var b by remember { mutableStateOf(0f) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(12.dp)) {
                if (bmp != null) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.aspectRatio(bmp.width.toFloat() / bmp.height)) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val shade = Color(0xAA000000)
                                val w = size.width
                                val h = size.height
                                drawRect(shade, Offset(0f, 0f), androidx.compose.ui.geometry.Size(w * l, h))
                                drawRect(shade, Offset(w * (1f - r), 0f), androidx.compose.ui.geometry.Size(w * r, h))
                                drawRect(shade, Offset(w * l, 0f), androidx.compose.ui.geometry.Size(w * (1f - l - r), h * t))
                                drawRect(shade, Offset(w * l, h * (1f - b)), androidx.compose.ui.geometry.Size(w * (1f - l - r), h * b))
                                drawRect(Color.White, Offset(w * l, h * t), androidx.compose.ui.geometry.Size(w * (1f - l - r), h * (1f - t - b)), style = Stroke(3f))
                            }
                        }
                    }
                }
                Text("يمين / شمال / فوق / تحت: شد الشريط عشان تقص الحتة دي", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Text("من الشمال", color = Color.White, fontSize = 12.sp)
                Slider(value = l, onValueChange = { l = it.coerceAtMost(0.9f - r) }, valueRange = 0f..0.9f)
                Text("من اليمين", color = Color.White, fontSize = 12.sp)
                Slider(value = r, onValueChange = { r = it.coerceAtMost(0.9f - l) }, valueRange = 0f..0.9f)
                Text("من فوق", color = Color.White, fontSize = 12.sp)
                Slider(value = t, onValueChange = { t = it.coerceAtMost(0.9f - b) }, valueRange = 0f..0.9f)
                Text("من تحت", color = Color.White, fontSize = 12.sp)
                Slider(value = b, onValueChange = { b = it.coerceAtMost(0.9f - t) }, valueRange = 0f..0.9f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onClose) { Text("إلغاء") }
                    TextButton(onClick = { RMangaInfo.crop(dir, cap.file, l, t, r, b)?.let { onDone(it) } ?: onClose() }) { Text("قص وحفظ") }
                }
            }
        }
    }
}

/**
 * The investigation board: a cork board where every picture is a pinned photo you drag around. "ربط" mode: tap one photo then another to tie
 * them with a red string (tap the same two again to cut it).
 */
@Composable
private fun BoardDialog(
    dir: File,
    list: List<RMangaInfo.Cap>,
    links: List<Pair<String, String>>,
    onLinks: (List<Pair<String, String>>) -> Unit,
    onChange: (List<RMangaInfo.Cap>) -> Unit,
    onClose: () -> Unit,
) {
    val density = LocalDensity.current.density
    val cardDp = 120f
    val pos = remember {
        mutableStateMapOf<String, Offset>().apply {
            list.forEachIndexed { i, c -> put(c.file, if (c.x >= 0f) Offset(c.x, c.y) else Offset(16f + (i % 3) * 130f, 24f + (i / 3) * 160f)) }
        }
    }
    var linkMode by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf<String?>(null) }
    val linksNow = rememberUpdatedState(links)
    val listNow = rememberUpdatedState(list)
    fun saveAll() = onChange(listNow.value.map { c -> pos[c.file]?.let { c.copy(x = it.x, y = it.y) } ?: c })
    Dialog(onDismissRequest = { saveAll(); onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF5D4037)) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("لوحة التحقيق", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp))
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (linkMode) "ربط: شغّال" else "ربط",
                        color = if (linkMode) Color(0xFFFF8A80) else Color.White,
                        modifier = Modifier.clickable { linkMode = !linkMode; first = null }.padding(10.dp),
                    )
                    Text("تم", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { saveAll(); onClose() }.padding(10.dp))
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
                    Box(modifier = Modifier.size(900.dp, 1400.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            linksNow.value.forEach { (a, bb) ->
                                val pa = pos[a]
                                val pb = pos[bb]
                                if (pa != null && pb != null) {
                                    val s = Offset((pa.x + cardDp / 2) * density, (pa.y + 6f) * density)
                                    val e = Offset((pb.x + cardDp / 2) * density, (pb.y + 6f) * density)
                                    val mid = Offset((s.x + e.x) / 2f, (s.y + e.y) / 2f + 40f * density)
                                    val path = Path().apply { moveTo(s.x, s.y); quadraticTo(mid.x, mid.y, e.x, e.y) }
                                    drawPath(path, Color(0xFFD32F2F), style = Stroke(width = 3f * density, cap = StrokeCap.Round))
                                }
                            }
                        }
                        list.forEach { cap ->
                            val p = pos[cap.file] ?: Offset(16f, 16f)
                            val marked = first == cap.file
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset((p.x * density).roundToInt(), (p.y * density).roundToInt()) }
                                    .size(cardDp.dp)
                                    .background(Color(0xFFFAFAFA))
                                    .padding(5.dp)
                                    .then(if (marked) Modifier.border(3.dp, Color(0xFFFF5252)) else Modifier)
                                    .pointerInput(cap.file, linkMode) {
                                        detectTapGestures(onTap = {
                                            if (linkMode) {
                                                val f = first
                                                if (f == null) first = cap.file
                                                else {
                                                    if (f != cap.file) {
                                                        val has = linksNow.value.any { (a, b2) -> (a == f && b2 == cap.file) || (a == cap.file && b2 == f) }
                                                        onLinks(
                                                            if (has) linksNow.value.filterNot { (a, b2) -> (a == f && b2 == cap.file) || (a == cap.file && b2 == f) }
                                                            else linksNow.value + (f to cap.file),
                                                        )
                                                    }
                                                    first = null
                                                }
                                            }
                                        })
                                    }
                                    .pointerInput(cap.file) {
                                        detectDragGestures(
                                            onDrag = { change, drag ->
                                                change.consume()
                                                val cur = pos[cap.file] ?: Offset(16f, 16f)
                                                pos[cap.file] = Offset((cur.x + drag.x / density).coerceIn(0f, 780f), (cur.y + drag.y / density).coerceIn(0f, 1280f))
                                            },
                                            onDragEnd = { saveAll() },
                                        )
                                    },
                            ) {
                                Pic(File(dir, cap.file), Modifier.fillMaxSize(), 400, ContentScale.Crop)
                                // the red pin
                                Box(
                                    modifier = Modifier.align(Alignment.TopCenter).offset(y = (-4).dp).size(14.dp).clip(CircleShape)
                                        .background(Color(0xFFD32F2F)).border(1.dp, Color(0xFF8E0000), CircleShape),
                                )
                            }
                        }
                    }
                }
            }
        }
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
    Box(modifier = modifier.clip(RectangleShape)) {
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
    /** x / y = the picture's place on the investigation board in dp (-1 = not placed yet) */
    data class Cap(val title: String, val file: String, val x: Float = -1f, val y: Float = -1f)
    data class Entry(val title: String, val text: String)
    data class Info(
        val banner: String = "",
        val avatar: String = "",
        val entries: List<Entry> = emptyList(),
        val maps: List<Cap> = emptyList(),
        val images: List<Cap> = emptyList(),
        /** red strings between two pictures of the board (file names) */
        val links: List<Pair<String, String>> = emptyList(),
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
                    is JSONObject -> Cap(v.optString("title"), v.optString("file"), v.optDouble("x", -1.0).toFloat(), v.optDouble("y", -1.0).toFloat())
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
        val links = mutableListOf<Pair<String, String>>()
        val la = o.optJSONArray("links")
        if (la != null) for (i in 0 until la.length()) la.optJSONArray(i)?.let { links += it.optString(0) to it.optString(1) }
        Info(o.optString("banner"), o.optString("avatar"), entries, caps("maps"), caps("images"), links)
    }.getOrDefault(Info())

    fun save(dir: File, info: Info) {
        runCatching {
            dir.mkdirs()
            val o = JSONObject()
            o.put("banner", info.banner)
            o.put("avatar", info.avatar)
            o.put("entries", JSONArray().apply { info.entries.forEach { put(JSONObject().put("title", it.title).put("text", it.text)) } })
            fun capJson(c: Cap) = JSONObject().put("title", c.title).put("file", c.file).put("x", c.x.toDouble()).put("y", c.y.toDouble())
            o.put("maps", JSONArray().apply { info.maps.forEach { put(capJson(it)) } })
            o.put("images", JSONArray().apply { info.images.forEach { put(capJson(it)) } })
            o.put("links", JSONArray().apply { info.links.forEach { put(JSONArray().put(it.first).put(it.second)) } })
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

    private fun saveJpeg(dir: File, bmp: android.graphics.Bitmap, tag: String): String {
        val f = File(dir, "p_${System.currentTimeMillis()}_$tag.img")
        f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }
        return f.name
    }

    /** Joins 2+ pictures into one: side by side (same height) or one above the other (same width). Returns the new file name. */
    fun merge(dir: File, files: List<String>, horizontal: Boolean): String? {
        return try {
            val bmps = files.mapNotNull { decode(File(dir, it), 2000) }
            if (bmps.size < 2) return null
            val sizes: List<Pair<Int, Int>>
            if (horizontal) {
                val h = bmps.minOf { it.height }
                sizes = bmps.map { (it.width.toFloat() * h / it.height).toInt() to h }
            } else {
                val w = bmps.minOf { it.width }
                sizes = bmps.map { w to (it.height.toFloat() * w / it.width).toInt() }
            }
            var totalW = if (horizontal) sizes.sumOf { it.first } else sizes[0].first
            var totalH = if (horizontal) sizes[0].second else sizes.sumOf { it.second }
            val k = minOf(1f, 8000f / maxOf(totalW, totalH))
            totalW = (totalW * k).toInt()
            totalH = (totalH * k).toInt()
            val out = android.graphics.Bitmap.createBitmap(totalW, totalH, android.graphics.Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(out)
            c.drawColor(android.graphics.Color.BLACK)
            val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
            var pos = 0
            bmps.forEachIndexed { i, b ->
                val w = (sizes[i].first * k).toInt()
                val h = (sizes[i].second * k).toInt()
                val dst = if (horizontal) android.graphics.Rect(pos, 0, pos + w, h) else android.graphics.Rect(0, pos, w, pos + h)
                c.drawBitmap(b, null, dst, paint)
                pos += if (horizontal) w else h
            }
            saveJpeg(dir, out, "m")
        } catch (e: Throwable) {
            null
        }
    }

    /** Cuts a picture to the given fractions of its sides (the old file is replaced). Returns the new file name. */
    fun crop(dir: File, file: String, l: Float, t: Float, r: Float, b: Float): String? {
        return try {
            val bmp = decode(File(dir, file), 4000) ?: return null
            val x = (bmp.width * l).toInt().coerceIn(0, bmp.width - 2)
            val y = (bmp.height * t).toInt().coerceIn(0, bmp.height - 2)
            val w = (bmp.width * (1f - l - r)).toInt().coerceIn(1, bmp.width - x)
            val h = (bmp.height * (1f - t - b)).toInt().coerceIn(1, bmp.height - y)
            val name = saveJpeg(dir, android.graphics.Bitmap.createBitmap(bmp, x, y, w, h), "c")
            File(dir, file).delete()
            name
        } catch (e: Throwable) {
            null
        }
    }
}
