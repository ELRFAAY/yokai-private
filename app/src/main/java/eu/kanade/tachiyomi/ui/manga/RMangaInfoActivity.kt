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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.wrapContentSize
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
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.util.storage.getUriCompat
import eu.kanade.tachiyomi.util.system.setThemeByPref
import yokai.domain.manga.models.cover
import yokai.presentation.manga.components.MangaCover
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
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
            var info by remember { mutableStateOf(RMangaInfo.load(dir).copy(title = title, source = source, url = url)) }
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
                    when {
                        target.startsWith("entry:") -> {
                            val id = target.removePrefix("entry:")
                            update(info.copy(entries = info.entries.map { if (it.id == id) it.copy(pics = it.pics + names) else it }))
                        }
                        else -> Unit
                    }
                    when (target) {
                        "banner" -> {
                            // owner 5 Dec: every picked picture is ANOTHER banner (the first one fills an empty slot)
                            if (info.banner.isBlank()) update(info.copy(banner = names.first(), moreBanners = info.moreBanners + names.drop(1)))
                            else update(info.copy(moreBanners = info.moreBanners + names))
                        }
                        "avatar" -> update(info.copy(avatar = names.first()))
                        "maps" -> update(info.copy(maps = info.maps + names.map { RMangaInfo.Cap("", it) }))
                        "images" -> update(info.copy(images = info.images + names.map { RMangaInfo.Cap("", it) }))
                    }
                }
            }
            // owner 3 Dec: import a zip made by "نسخة ⓘ كاملة" (merged into what is here, nothing is replaced)
            val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                val merged = runCatching {
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                    RMangaInfo.importMerge(dir, bytes)
                }.getOrNull()
                if (merged == null) android.widget.Toast.makeText(this@RMangaInfoActivity, "الملف ده مش نسخة ⓘ صالحة", android.widget.Toast.LENGTH_LONG).show()
                else {
                    info = merged.copy(title = title, source = source, url = url)
                    android.widget.Toast.makeText(this@RMangaInfoActivity, "تم الدمج", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            // the notes written on chapters (reader's 3-dot menu > chapter note): (chapter url, chapter name, text)
            var chNotes by remember { mutableStateOf(emptyList<ChNote>()) }
            LaunchedEffect(Unit) { chNotes = withContext(Dispatchers.IO) { loadChapterNotes(source, url) } }
            val pager = rememberPagerState(pageCount = { 4 })
            var boardFull by remember { mutableStateOf(false) } // owner 3 Dec: the investigation board full screen / split
            var boardRatio by remember { mutableStateOf(1f) }
            val scope = rememberCoroutineScope()
            var headMenu by remember { mutableStateOf(false) }
            var showLink by remember { mutableStateOf(false) }
            RInfoTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (showLink) LinkMangaDialog(source, url, info, { update(it) }) { showLink = false }
                        // banner, with the round picture on its bottom edge (middle) and the name under it
                        // owner 5 Dec: any number of banners (swipe), each shown WHOLE at its real shape (never cropped); a very tall one is shrunk to fit half the screen
                        val banners = info.banners
                        val bannerPager = rememberPagerState(pageCount = { maxOf(1, banners.size) })
                        val aspects = remember(banners) { banners.map { RMangaInfo.aspect(File(dir, it)) } }
                        val cfg = androidx.compose.ui.platform.LocalConfiguration.current
                        val curAspect = aspects.getOrNull(bannerPager.currentPage)
                        val wantH = if (curAspect == null) 160.dp else minOf((cfg.screenWidthDp / curAspect).dp, (cfg.screenHeightDp * 0.5f).dp)
                        val headH by androidx.compose.animation.core.animateDpAsState(wantH, label = "bannerH")
                        Box(modifier = Modifier.fillMaxWidth().height(headH).background(MaterialTheme.colorScheme.surfaceVariant)) {
                            if (banners.isNotEmpty()) HorizontalPager(state = bannerPager, modifier = Modifier.fillMaxSize()) { pg ->
                                banners.getOrNull(pg)?.let { Pic(File(dir, it), Modifier.fillMaxSize(), 1400, ContentScale.Fit) }
                            }
                            if (banners.size > 1) Row(
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                banners.indices.forEach { d ->
                                    Box(Modifier.size(if (d == bannerPager.currentPage) 8.dp else 6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (d == bannerPager.currentPage) 0.95f else 0.5f)))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Scrim { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.clickable { finish() }.padding(10.dp)) }
                                Spacer(Modifier.weight(1f))
                                // the chain link: tie this manga to another one of the same world
                                Scrim { Icon(Icons.Outlined.Link, null, tint = Color.White, modifier = Modifier.clickable { showLink = true }.padding(10.dp)) }
                                Spacer(Modifier.width(8.dp))
                                Box {
                                    Scrim { Icon(Icons.Filled.MoreVert, null, tint = Color.White, modifier = Modifier.clickable { headMenu = true }.padding(10.dp)) }
                                    DropdownMenu(expanded = headMenu, onDismissRequest = { headMenu = false }) {
                                        DropdownMenuItem(text = { Text("إضافة بانر (أكتر من واحد)") }, onClick = { headMenu = false; target = "banner"; picker.launch("image/*") })
                                        DropdownMenuItem(text = { Text(if (info.avatar.isBlank()) "إضافة صورة المانجا" else "تغيير صورة المانجا") }, onClick = { headMenu = false; target = "avatar"; picker.launch("image/*") })
                                        DropdownMenuItem(text = { Text("عرض التحقيق كامل / نصّ الشاشة") }, onClick = { headMenu = false; boardFull = true })
                                        DropdownMenuItem(text = { Text("تصدير PDF (مشاركة)") }, onClick = { headMenu = false; sharePdf(dir, title, info, chNotes) })
                                        DropdownMenuItem(text = { Text("تصدير كملف نصي (مشاركة)") }, onClick = { headMenu = false; shareText(title, info, chNotes) })
                                        DropdownMenuItem(text = { Text("نسخة ⓘ كاملة (ملف zip)") }, onClick = { headMenu = false; shareZip(dir, title) })
                                        DropdownMenuItem(text = { Text("استيراد نسخة ⓘ (دمج)") }, onClick = { headMenu = false; zipPicker.launch("*/*") })
                                        if (banners.isNotEmpty()) DropdownMenuItem(text = { Text(if (banners.size > 1) "إزالة البانر ده" else "إزالة البانر") }, onClick = {
                                            headMenu = false
                                            val gone = banners.getOrNull(bannerPager.currentPage)
                                            if (gone != null) {
                                                File(dir, gone).delete()
                                                val rest = banners.filter { it != gone }
                                                update(info.copy(banner = rest.firstOrNull().orEmpty(), moreBanners = rest.drop(1)))
                                            }
                                        })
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
                        val tabs = listOf(Icons.Outlined.Info to "المعلومات", Icons.Outlined.Map to "الخرائط", Icons.Outlined.PhotoLibrary to "الصور", Icons.Outlined.Search to "التحقيق")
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
                                0 -> EntriesPage(
                                    dir, info.entries, chNotes,
                                    gallery = info.images + info.maps, links = info.links,
                                    onLinks = { update(info.copy(links = it)) },
                                    onAddPics = { id -> target = "entry:$id"; picker.launch("image/*") },
                                    onOpenChapter = { num -> openChapter(source, url, num) },
                                    onEditNote = { cu, text ->
                                        eu.kanade.tachiyomi.util.RChapterNotes.set(source, url, cu, text)
                                        chNotes = chNotes.mapNotNull { n -> if (n.url != cu) n else if (text.isBlank()) null else n.copy(text = text) }
                                    },
                                ) { update(info.copy(entries = it)) }
                                1 -> GalleryPage(
                                    dir, info.maps, info.links, info.entries,
                                    onAdd = { target = "maps"; picker.launch("image/*") },
                                    onLinks = { update(info.copy(links = it)) },
                                ) { update(info.copy(maps = it)) }
                                3 -> InvestigationPage(dir, info, chNotes, onFull = { boardRatio = 1f; boardFull = true }) { update(it) }
                                else -> GalleryPage(
                                    dir, info.images, info.links, info.entries,
                                    onAdd = { target = "images"; picker.launch("image/*") },
                                    onLinks = { update(info.copy(links = it)) },
                                ) { update(info.copy(images = it)) }
                            }
                        }
                        if (boardFull) {
                            // owner 3 Dec: the investigation board over the WHOLE screen or only a part of it (1/4, 1/2, 3/4), the information list takes the rest
                            androidx.compose.ui.window.Dialog(
                                onDismissRequest = { boardFull = false },
                                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                            ) {
                                androidx.compose.material3.Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            listOf(0.25f to "¼", 0.5f to "½", 0.75f to "¾", 1f to "كامل").forEach { (r, l) ->
                                                Text(
                                                    l,
                                                    color = if (boardRatio == r) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (boardRatio == r) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.clickable { boardRatio = r }.padding(horizontal = 12.dp, vertical = 10.dp),
                                                )
                                            }
                                            Spacer(Modifier.weight(1f))
                                            Text("إغلاق ✕", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { boardFull = false }.padding(12.dp))
                                        }
                                        Box(modifier = Modifier.weight(boardRatio).fillMaxWidth()) { InvestigationPage(dir, info, chNotes) { update(it) } }
                                        if (boardRatio < 1f) {
                                            HorizontalDivider()
                                            Box(modifier = Modifier.weight(1f - boardRatio).fillMaxWidth()) {
                                                EntriesPage(
                                                    dir, info.entries, chNotes,
                                                    gallery = info.images + info.maps, links = info.links,
                                                    onLinks = { update(info.copy(links = it)) },
                                                    onAddPics = { id -> target = "entry:$id"; picker.launch("image/*") },
                                                    onOpenChapter = { num -> openChapter(source, url, num) },
                                                    onEditNote = { cu, text ->
                                                        eu.kanade.tachiyomi.util.RChapterNotes.set(source, url, cu, text)
                                                        chNotes = chNotes.mapNotNull { n -> if (n.url != cu) n else if (text.isBlank()) null else n.copy(text = text) }
                                                    },
                                                ) { update(info.copy(entries = it)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** Everything of this manga as one text file, handed to the share sheet. */
    private fun shareText(title: String, info: RMangaInfo.Info, chNotes: List<ChNote>) {
        runCatching {
            val text = exportText(title, info, chNotes)
            val safe = title.filter { it.isLetterOrDigit() || it == ' ' }.trim().ifBlank { "manga" }.take(40)
            val f = File(cacheDir, "$safe - info.txt")
            f.writeText(text)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, f.getUriCompat(this@RMangaInfoActivity))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, title))
        }
    }

    /** The whole info folder of this manga as one zip, handed to the share sheet (can be imported on another phone). */
    private fun shareZip(dir: File, title: String) {
        runCatching {
            val safe = title.filter { it.isLetterOrDigit() || it == ' ' }.trim().ifBlank { "manga" }.take(40)
            val f = File(cacheDir, "$safe - info.zip")
            f.writeBytes(RMangaInfo.zipFor(dir))
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/zip"
                putExtra(Intent.EXTRA_STREAM, f.getUriCompat(this@RMangaInfoActivity))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(send, title))
        }
    }

    /** Everything of this manga as a PDF (banner, picture and name first), handed to the share sheet. */
    private fun sharePdf(dir: File, title: String, info: RMangaInfo.Info, chNotes: List<ChNote>) {
        android.widget.Toast.makeText(this, "جاري تجهيز الـ PDF...", android.widget.Toast.LENGTH_SHORT).show()
        Thread {
            val file = runCatching {
                val safe = title.filter { it.isLetterOrDigit() || it == ' ' }.trim().ifBlank { "manga" }.take(40)
                val f = File(cacheDir, "$safe - info.pdf")
                buildPdf(dir, title, info, chNotes, f)
                f
            }.getOrNull()
            runOnUiThread {
                if (file == null) {
                    android.widget.Toast.makeText(this, "تعذّر تصدير الـ PDF", android.widget.Toast.LENGTH_LONG).show()
                } else {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, file.getUriCompat(this@RMangaInfoActivity))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(send, title))
                }
            }
        }.start()
    }

    /** Opens the reader on the chapter with this number (a toast when it is not in the database). */
    private fun openChapter(source: Long, url: String, number: String) {
        val n = number.toFloatOrNull() ?: return
        kotlinx.coroutines.MainScope().launch {
            val found = withContext(Dispatchers.IO) {
                runCatching {
                    val manga = Injekt.get<yokai.domain.manga.MangaRepository>().getMangaByUrlAndSource(url, source) ?: return@runCatching null
                    val chapters = manga.id?.let { Injekt.get<yokai.domain.chapter.ChapterRepository>().getChapters(it, false) }.orEmpty()
                    chapters.firstOrNull { it.chapter_number == n }?.let { manga to it }
                }.getOrNull()
            }
            if (found == null) android.widget.Toast.makeText(this@RMangaInfoActivity, "الفصل ده مش موجود في القايمة", android.widget.Toast.LENGTH_SHORT).show()
            else startActivity(eu.kanade.tachiyomi.ui.reader.ReaderActivity.newIntent(this@RMangaInfoActivity, found.first, found.second))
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

private fun exportText(title: String, info: RMangaInfo.Info, chNotes: List<ChNote>): String {
    val sb = StringBuilder()
    sb.append(title).append("\n").append("=".repeat(title.length.coerceIn(3, 40))).append("\n\n")
    val entries = info.entries.sortedByDescending { it.pinned }
    if (entries.isNotEmpty()) {
        sb.append("# المعلومات\n\n")
        entries.forEach { e ->
            sb.append(if (e.pinned) "📌 " else "").append(typeLabel(e.type)).append(" - ").append(e.title.ifBlank { "بدون عنوان" })
            if (e.chapter.isNotBlank()) sb.append("  (فصل ").append(e.chapter).append(")")
            sb.append("\n").append(e.text).append("\n")
            if (e.pics.isNotEmpty()) sb.append("🖼 ").append(e.pics.size).append(" صورة مرفقة\n")
            sb.append("\n")
        }
    }
    if (chNotes.isNotEmpty()) {
        sb.append("# ملاحظات الفصول\n\n")
        chNotes.forEach { n ->
            sb.append(n.number?.let { "فصل ${fmtChapterNumber(it)} - " } ?: "").append(n.name).append("\n").append(n.text).append("\n\n")
        }
    }
    val names = (info.maps.map { "خريطة: " + it.title.ifBlank { "بدون اسم" } } + info.images.map { "صورة: " + it.title.ifBlank { "بدون اسم" } })
    if (names.isNotEmpty()) sb.append("# الصور والخرائط\n").append(names.joinToString("\n")).append("\n\n")
    fun label(id: String): String = info.entries.firstOrNull { it.id == id }?.title?.ifBlank { "ملاحظة" }
        ?: (info.images + info.maps).firstOrNull { it.file == id }?.title?.ifBlank { "صورة" }
        ?: chNotes.firstOrNull { "ch:" + it.url == id }?.let { c -> c.number?.let { "فصل ${fmtChapterNumber(it)}" } ?: c.name }
        ?: "—"
    if (info.links.isNotEmpty() || info.ext.isNotEmpty()) {
        sb.append("# الروابط\n")
        info.links.forEach { sb.append(label(it.a)).append("  <->  ").append(label(it.b)).append("\n") }
        info.ext.forEach { sb.append(label(it.node)).append("  ->  ").append(it.title).append(" / ").append(it.label).append("\n") }
    }
    return sb.toString()
}

// -------------------------------------------------------------------------------------------------------------
// PDF export (owner 2 Dec): the banner, the cover picture and the manga name first, then the information, the chapter
// notes, the pictures, the maps, the strings and the whole investigation board as one picture. PdfDocument only.
// -------------------------------------------------------------------------------------------------------------
private fun buildNodes(info: RMangaInfo.Info, chNotes: List<ChNote>): List<Node> {
        val all = ArrayList<Node>()
        fun def(i: Int) = Offset(16f + (i % 3) * 150f, 24f + (i / 3) * 150f)
        info.entries.forEach { all.add(Node(it.id, it.title.ifBlank { "ملاحظة" }, null, it.text, it.x, it.y, def(all.size), it.type, pic = it.pics.firstOrNull())) }
        // owner 5 Dec: a picture tied (by a string) to an information entry shows that entry's words on the picture itself
        fun captionOf(file: String): String = info.links.mapNotNull { l ->
            val other = if (l.a == file) l.b else if (l.b == file) l.a else return@mapNotNull null
            info.entries.firstOrNull { it.id == other }?.let { e -> e.title.ifBlank { "ملاحظة" } + (if (e.text.isNotBlank()) ": " + e.text.trim().replace('\n', ' ') else "") }
        }.distinct().take(2).joinToString("\n")
        // the picture of the tied entry (if it has one) rides in the same strip, so both pictures show, joined by the black strip
        fun captionPicOf(file: String): String? = info.links.firstNotNullOfOrNull { l ->
            val other = if (l.a == file) l.b else if (l.b == file) l.a else return@firstNotNullOfOrNull null
            info.entries.firstOrNull { it.id == other }?.pics?.firstOrNull()
        }
        info.images.forEach { all.add(Node(it.file, it.title.ifBlank { "صورة" }, it.file, "", it.x, it.y, def(all.size), "img", caption = captionOf(it.file), captionPic = captionPicOf(it.file))) }
        info.maps.forEach { all.add(Node(it.file, it.title.ifBlank { "خريطة" }, it.file, "", it.x, it.y, def(all.size), "map", caption = captionOf(it.file), captionPic = captionPicOf(it.file))) }
        // the notes written on chapters are pins too
        chNotes.forEach { c ->
            val cp = info.cpos[c.url]
            all.add(Node("ch:" + c.url, c.number?.let { "فصل ${fmtChapterNumber(it)}" } ?: c.name, null, c.text, cp?.first ?: -1f, cp?.second ?: -1f, def(all.size), "ch"))
        }
    return all
}

private fun decodeScaled(file: File, maxPx: Int): android.graphics.Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    var sample = 1
    while (bounds.outWidth / sample > maxPx * 2 || bounds.outHeight / sample > maxPx * 2) sample *= 2
    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
}.getOrNull()

/** Draws [b] filling [dst] (cropping the overflow from the middle). */
private fun drawCrop(c: android.graphics.Canvas, b: android.graphics.Bitmap, dst: android.graphics.RectF, paint: android.graphics.Paint) {
    val scale = maxOf(dst.width() / b.width, dst.height() / b.height)
    val sw = dst.width() / scale
    val sh = dst.height() / scale
    val sx = (b.width - sw) / 2f
    val sy = (b.height - sh) / 2f
    c.drawBitmap(b, android.graphics.Rect(sx.toInt(), sy.toInt(), (sx + sw).toInt(), (sy + sh).toInt()), dst, paint)
}

/** The whole board (pins, pictures, notes, coloured strings) as one picture, same layout as the screen. */
private fun renderBoard(dir: File, info: RMangaInfo.Info, chNotes: List<ChNote>): android.graphics.Bitmap {
    val s = 1.2f // pixels per dp
    val bmp = android.graphics.Bitmap.createBitmap((900 * s).toInt(), (1400 * s).toInt(), android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.drawColor(0xFF5D4037.toInt())
    val nodes = buildNodes(info, chNotes)
    fun posOf(n: Node) = if (n.x >= 0f) Offset(n.x, n.y) else n.def
    val line = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 3f * s
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    info.links.forEach { l ->
        val na = nodes.firstOrNull { it.id == l.a } ?: return@forEach
        val nb = nodes.firstOrNull { it.id == l.b } ?: return@forEach
        val pa = posOf(na)
        val pb = posOf(nb)
        val sx = (pa.x + 60f) * s
        val sy = (pa.y + 6f) * s
        val ex = (pb.x + 60f) * s
        val ey = (pb.y + 6f) * s
        val path = android.graphics.Path().apply { moveTo(sx, sy); quadTo((sx + ex) / 2f, (sy + ey) / 2f + 40f * s, ex, ey) }
        line.color = LINK_COLORS[l.color.coerceIn(0, LINK_COLORS.size - 1)].toArgb()
        c.drawPath(path, line)
    }
    val fill = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val dot = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD32F2F.toInt() }
    val picPaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    val titlePaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt()
        textSize = 12f * s
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val bodyPaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF333333.toInt()
        textSize = 11f * s
    }
    nodes.forEach { n ->
        val p = posOf(n)
        val isNote = n.file == null
        val w = (if (isNote) 140f else 120f) * s
        val h = (if (isNote) 100f else 120f) * s
        val l = p.x * s
        val t = p.y * s
        fill.color = (if (n.id.startsWith("ch:")) 0xFFB3E5FC else if (isNote) 0xFFFFF59D else 0xFFFAFAFA).toInt()
        c.drawRect(l, t, l + w, t + h, fill)
        val pad = 5f * s
        val file = n.file
        if (file != null) {
            decodeScaled(File(dir, file), 400)?.let { b ->
                drawCrop(c, b, android.graphics.RectF(l + pad, t + pad, l + w - pad, t + h - pad), picPaint)
                b.recycle()
            }
            if (n.caption.isNotBlank() || n.captionPic != null) {
                val cp = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 9f * s }
                val thumb = if (n.captionPic != null) 30f * s else 0f
                val lay = android.text.StaticLayout.Builder.obtain(n.caption.ifBlank { " " }, 0, n.caption.ifBlank { " " }.length, cp, (w - 2 * pad - 6f * s - thumb).toInt().coerceAtLeast(10))
                    .setMaxLines(3).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
                val sh = maxOf(lay.height.toFloat(), thumb) + 3f * s
                val top = t + h - pad - sh
                c.drawRect(l + pad, top, l + w - pad, t + h - pad, android.graphics.Paint().apply { color = 0xB3000000.toInt() })
                var tx = l + pad + 2f * s
                n.captionPic?.let { np -> decodeScaled(File(dir, np), 200)?.let { b2 -> drawCrop(c, b2, android.graphics.RectF(tx, top + 1.5f * s, tx + thumb, top + 1.5f * s + thumb), picPaint); b2.recycle(); tx += thumb + 2f * s } }
                c.save(); c.translate(tx, top + 1.5f * s); lay.draw(c); c.restore()
            }
        } else {
            val iw = (w - 2 * pad).toInt()
            c.save()
            c.translate(l + pad, t + pad)
            val npic = n.pic
            if (npic != null) {
                decodeScaled(File(dir, npic), 300)?.let { b ->
                    drawCrop(c, b, android.graphics.RectF(0f, 0f, iw.toFloat(), 40f * s), picPaint)
                    b.recycle()
                }
                c.translate(0f, 42f * s)
            }
            val head = android.text.StaticLayout.Builder.obtain(n.label, 0, n.label.length, titlePaint, iw)
                .setMaxLines(1).setEllipsize(android.text.TextUtils.TruncateAt.END).build()
            head.draw(c)
            c.translate(0f, head.height.toFloat())
            android.text.StaticLayout.Builder.obtain(n.text, 0, n.text.length, bodyPaint, iw)
                .setMaxLines(if (n.pic != null) 2 else 4).setEllipsize(android.text.TextUtils.TruncateAt.END).build().draw(c)
            c.restore()
        }
        c.drawCircle(l + w / 2f, t - 2f * s, 7f * s, dot)
    }
    return bmp
}

private fun buildPdf(dir: File, title: String, info: RMangaInfo.Info, chNotes: List<ChNote>, out: File) {
    val doc = android.graphics.pdf.PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 36f
    val contentW = pageW - 2 * margin
    var page: android.graphics.pdf.PdfDocument.Page? = null
    var canvas: android.graphics.Canvas? = null
    var pageNo = 0
    var y = 0f
    val picPaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    val linePaint = android.graphics.Paint().apply { color = 0xFF9E9E9E.toInt(); strokeWidth = 0.8f }

    fun newPage() {
        page?.let { doc.finishPage(it) }
        pageNo += 1
        val p = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pageW, pageH, pageNo).create())
        page = p
        canvas = p.canvas
        y = margin
    }
    fun cv(): android.graphics.Canvas = canvas!!
    fun ensure(h: Float) {
        if (page == null || y + h > pageH - margin) newPage()
    }
    fun text(s: String, size: Float, bold: Boolean, color: Int, center: Boolean = false) {
        if (s.isBlank()) return
        val paint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
        }
        val layout = android.text.StaticLayout.Builder.obtain(s, 0, s.length, paint, contentW.toInt())
            .setAlignment(if (center) android.text.Layout.Alignment.ALIGN_CENTER else android.text.Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .build()
        var line = 0
        while (line < layout.lineCount) {
            ensure((layout.getLineBottom(line) - layout.getLineTop(line)).toFloat())
            val room = pageH - margin - y
            var last = line
            while (last + 1 < layout.lineCount && layout.getLineBottom(last + 1) - layout.getLineTop(line) <= room) last++
            val top = layout.getLineTop(line).toFloat()
            val bottom = layout.getLineBottom(last).toFloat()
            val c = cv()
            c.save()
            c.translate(margin, y - top)
            c.clipRect(0f, top, contentW, bottom)
            layout.draw(c)
            c.restore()
            y += bottom - top
            line = last + 1
            if (line < layout.lineCount) newPage()
        }
        y += 5f
    }
    fun heading(s: String) {
        ensure(46f)
        y += 8f
        text(s, 16f, true, 0xFF1B5E20.toInt())
        cv().drawLine(margin, y - 3f, margin + contentW, y - 3f, linePaint)
        y += 6f
    }
    fun image(file: File, maxH: Float) {
        val b = decodeScaled(file, 1200) ?: return
        val sc = minOf(contentW / b.width, maxH / b.height)
        val w = b.width * sc
        val h = b.height * sc
        ensure(h + 4f)
        val left = margin + (contentW - w) / 2f
        cv().drawBitmap(b, null, android.graphics.RectF(left, y, left + w, y + h), picPaint)
        y += h + 8f
        b.recycle()
    }

    // ---- page 1: banner, round cover picture on its bottom edge, the manga name
    newPage()
    val bannerBmp = info.banner.takeIf { it.isNotBlank() }?.let { decodeScaled(File(dir, it), 1400) }
    // owner 5 Dec: the banner keeps its real shape (height follows its aspect; only extreme shapes get a mild crop)
    val bannerH = bannerBmp?.let { (pageW.toFloat() * it.height / it.width).coerceIn(110f, 300f) } ?: 190f
    val bannerRect = android.graphics.RectF(0f, 0f, pageW.toFloat(), bannerH)
    if (bannerBmp != null) {
        drawCrop(cv(), bannerBmp, bannerRect, picPaint)
        bannerBmp.recycle()
    } else {
        cv().drawRect(bannerRect, android.graphics.Paint().apply { color = 0xFFE0E0E0.toInt() })
    }
    val radius = 48f
    val cx = pageW / 2f
    val cy = bannerH
    cv().drawCircle(cx, cy, radius + 3f, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
    val avatarBmp = info.avatar.takeIf { it.isNotBlank() }?.let { decodeScaled(File(dir, it), 600) }
    if (avatarBmp != null) {
        val circle = android.graphics.Path().apply { addCircle(cx, cy, radius, android.graphics.Path.Direction.CW) }
        cv().save()
        cv().clipPath(circle)
        drawCrop(cv(), avatarBmp, android.graphics.RectF(cx - radius, cy - radius, cx + radius, cy + radius), picPaint)
        cv().restore()
        avatarBmp.recycle()
    } else {
        cv().drawCircle(cx, cy, radius, android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFBDBDBD.toInt() })
    }
    y = cy + radius + 16f
    text(title, 22f, true, 0xFF000000.toInt(), center = true)
    y += 6f
    // the other banners, each whole
    info.moreBanners.forEach { n -> if (n.isNotBlank()) image(File(dir, n), 320f) }

    // ---- the information
    val entries = info.entries.sortedByDescending { it.pinned }
    if (entries.isNotEmpty()) {
        heading("المعلومات")
        entries.forEach { e ->
            val head = (if (e.pinned) "★ " else "") + typeLabel(e.type) + " - " + e.title.ifBlank { "بدون عنوان" } +
                (if (e.chapter.isNotBlank()) "  (فصل ${e.chapter})" else "")
            text(head, 13f, true, 0xFF000000.toInt())
            text(e.text, 12f, false, 0xFF333333.toInt())
            e.pics.forEach { image(File(dir, it), 240f) }
            y += 4f
        }
    }
    // ---- the notes written on chapters
    if (chNotes.isNotEmpty()) {
        heading("ملاحظات الفصول")
        chNotes.forEach { n ->
            text((n.number?.let { "فصل ${fmtChapterNumber(it)} - " } ?: "") + n.name, 13f, true, 0xFF000000.toInt())
            text(n.text, 12f, false, 0xFF333333.toInt())
            y += 4f
        }
    }
    // ---- pictures and maps
    if (info.images.isNotEmpty()) {
        heading("الصور")
        info.images.forEach { c ->
            if (c.title.isNotBlank()) text(c.title, 12f, true, 0xFF000000.toInt())
            image(File(dir, c.file), 360f)
        }
    }
    if (info.maps.isNotEmpty()) {
        heading("الخرائط")
        info.maps.forEach { c ->
            if (c.title.isNotBlank()) text(c.title, 12f, true, 0xFF000000.toInt())
            image(File(dir, c.file), 360f)
        }
    }
    // ---- the strings (links) as a list
    val nodes = buildNodes(info, chNotes)
    fun label(id: String): String = nodes.firstOrNull { it.id == id }?.label ?: "—"
    if (info.links.isNotEmpty() || info.ext.isNotEmpty()) {
        heading("الروابط")
        info.links.forEach { text(label(it.a) + "  —  " + label(it.b), 12f, false, 0xFF333333.toInt()) }
        info.ext.forEach { text(label(it.node) + "  ←  " + it.title + " / " + it.label, 12f, false, 0xFF333333.toInt()) }
    }
    // ---- the whole investigation board as one picture on its own page
    if (nodes.isNotEmpty()) {
        newPage()
        text("لوحة التحقيق", 16f, true, 0xFF1B5E20.toInt())
        val board = renderBoard(dir, info, chNotes)
        val sc = minOf(contentW / board.width, (pageH - margin - y) / board.height)
        val w = board.width * sc
        val h = board.height * sc
        val left = margin + (contentW - w) / 2f
        cv().drawBitmap(board, null, android.graphics.RectF(left, y, left + w, y + h), picPaint)
        board.recycle()
    }
    page?.let { doc.finishPage(it) }
    out.outputStream().use { doc.writeTo(it) }
    doc.close()
}

/** The text size of the information (owner 2 Dec): A- / A+ in the editor, kept between launches. */
private object InfoFont {
    var sp by mutableStateOf(-1)
    fun load(ctx: android.content.Context) {
        if (sp < 0) sp = ctx.getSharedPreferences("r_info", android.content.Context.MODE_PRIVATE).getInt("font", 14)
    }
    fun change(ctx: android.content.Context, d: Int) {
        load(ctx)
        sp = (sp + d).coerceIn(10, 30)
        ctx.getSharedPreferences("r_info", android.content.Context.MODE_PRIVATE).edit().putInt("font", sp).apply()
    }
}

private val CHAPTER_REF = Regex("""(?:فصل|الفصل|chapter|ch\.?)\s*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)

/** Every "فصل N" written in the text becomes a blue link: tap = opens the reader on that chapter. One text can point to as many chapters as it likes. */
@Composable
private fun ChapterLinks(text: String, onOpen: (String) -> Unit) {
    val nums = CHAPTER_REF.findAll(text).map { it.groupValues[1] }.distinct().toList()
    if (nums.isEmpty()) return
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(end = 8.dp)) {
        nums.forEach { n ->
            Text("فصل $n ▶", color = Color(0xFF1E88E5), fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onOpen(n) }.padding(horizontal = 8.dp, vertical = 6.dp))
        }
    }
}

// -------------------------------------------------------------------------------------------------------------
// Lists in the information text (owner 2 Dec): "1. " numbering, "• " / "- " bullets, "[ ] " / "[x] " check boxes. Enter at the END of a list line
// starts the next item (numbers count up, boxes start unchecked); Enter on an empty item ends the list.
// -------------------------------------------------------------------------------------------------------------
private val LIST_RE = Regex("""^(\s*)(?:(\d+)([.)])|([•\-*])|\[( |x|X)\]) (.*)$""")

private fun autoList(old: String, new: String): String {
    if (new.length != old.length + 1 || !new.endsWith("\n") || !new.startsWith(old)) return new // only: Enter pressed at the very end
    val line = old.substringAfterLast('\n')
    val m = LIST_RE.matchEntire(line) ?: return new
    val indent = m.groupValues[1]
    if (m.groupValues[6].isBlank()) return old.dropLast(line.length) // empty item: end of the list (remove the marker)
    val next = when {
        m.groupValues[2].isNotEmpty() -> "${m.groupValues[2].toInt() + 1}${m.groupValues[3]} "
        m.groupValues[4].isNotEmpty() -> "${m.groupValues[4]} "
        else -> "[ ] "
    }
    return new + indent + next
}

private fun appendLine(text: String, marker: String): String =
    if (text.isEmpty() || text.endsWith("\n")) text + marker else "$text\n$marker"

/** The check box lines of [text] as real, tappable check boxes (a tap rewrites that line's [ ] / [x]). */
@Composable
private fun CheckLines(text: String, onChange: (String) -> Unit) {
    val lines = text.split("\n")
    val boxes = lines.withIndex().filter { it.value.trimStart().let { t -> t.startsWith("[ ] ") || t.startsWith("[x] ") || t.startsWith("[X] ") } }
    if (boxes.isEmpty()) return
    Column(modifier = Modifier.padding(top = 4.dp, end = 8.dp)) {
        boxes.forEach { (i, l) ->
            val t = l.trimStart()
            val checked = !t.startsWith("[ ] ")
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                val copy = lines.toMutableList()
                copy[i] = l.replaceFirst(if (checked) Regex("\\[[xX]\\] ") else Regex("\\[ \\] "), if (checked) "[ ] " else "[x] ")
                onChange(copy.joinToString("\n"))
            }) {
                androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = null)
                Text(t.drop(4), fontSize = InfoFont.sp.sp, modifier = Modifier.padding(start = 4.dp), textDecoration = if (checked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------------------
// Joint investigation (owner 2 Dec): the pins of two tied manga on ONE board, each manga on its own side (blue / orange
// border), tied with strings. Stored apart in `r_info/_joint/` so neither manga's own board changes.
// -------------------------------------------------------------------------------------------------------------
@Composable
private fun JointBoard(ctx: android.content.Context, a: RMangaInfo.Info, rel: RMangaInfo.Rel, onClose: () -> Unit) {
    val density = LocalDensity.current.density
    val dirA = remember { RMangaInfo.dir(ctx, a.source, a.url) }
    val dirB = remember { RMangaInfo.dir(ctx, rel.source, rel.url) }
    val b = remember { RMangaInfo.load(dirB) }
    val keyA = remember { RMangaInfo.key(a.source, a.url) }
    val keyB = remember { RMangaInfo.key(rel.source, rel.url) }
    val file = remember { RMangaInfo.jointFile(ctx, a, rel) }
    var joint by remember { mutableStateOf(RMangaInfo.loadJoint(file)) }
    fun commit(j: RMangaInfo.Joint) {
        joint = j
        RMangaInfo.saveJoint(file, j)
    }
    val nodes = remember {
        val out = ArrayList<Node>()
        listOf(Triple(0, a, keyA), Triple(1, b, keyB)).forEach { (side, info, key) ->
            buildNodes(info, emptyList()).forEachIndexed { i, n ->
                val def = Offset((if (side == 0) 20f else 470f) + (i % 3) * 140f, 70f + (i / 3) * 150f)
                out.add(Node(key + "|" + n.id, n.label, n.file, n.text, -1f, -1f, def, n.type, side))
            }
        }
        out
    }
    val pos = remember { mutableStateMapOf<String, Offset>().apply { joint.pos.forEach { (k, v) -> put(k, Offset(v.first, v.second)) } } }
    fun posOf(n: Node): Offset = pos[n.id] ?: n.def
    fun savePos() {
        commit(joint.copy(pos = nodes.associate { n -> val o = posOf(n); n.id to (o.x to o.y) }))
    }
    // every pin gets its first place once and for all
    LaunchedEffect(Unit) {
        if (nodes.any { pos[it.id] == null }) {
            nodes.forEach { if (pos[it.id] == null) pos[it.id] = it.def }
            savePos()
        }
    }
    fun labelOf(id: String): String = nodes.firstOrNull { it.id == id }?.label ?: "—"
    // the strings already made between the pins of these two manga from the single boards
    val extLines = remember(a, rel) {
        a.ext.filter { it.source == rel.source && it.url == rel.url }.map { Triple(keyA + "|" + it.node, keyB + "|" + it.otherNode, it.color) }
    }

    var moveMode by remember { mutableStateOf(false) }
    var linkMode by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf<String?>(null) }
    var colorIdx by remember { mutableStateOf(0) }
    var open by remember { mutableStateOf<String?>(null) }
    var editLink by remember { mutableStateOf<RMangaInfo.Link?>(null) }
    var scale by remember { mutableStateOf(0f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var fitTick by remember { mutableStateOf(0) }
    val labelPaint = remember(density) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f * density
            color = 0xFFFFFFFF.toInt()
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            setShadowLayer(4f * density, 0f, 0f, 0xFF000000.toInt())
        }
    }
    val sideColors = listOf(Color(0xFF1976D2), Color(0xFFF57C00))

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("تحقيق مشترك", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp).weight(1f))
                    Text("إغلاق", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onClose() }.padding(10.dp))
                }
                Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(sideColors[0]))
                    Text(a.title.ifBlank { "المانجا دي" }, modifier = Modifier.padding(horizontal = 6.dp), fontSize = 13.sp)
                    Text("×", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(modifier = Modifier.padding(start = 6.dp).size(12.dp).clip(CircleShape).background(sideColors[1]))
                    Text(b.title.ifBlank { rel.title }, modifier = Modifier.padding(horizontal = 6.dp), fontSize = 13.sp)
                }
                OutlinedTextField(
                    value = joint.gap, onValueChange = { commit(joint.copy(gap = it)) }, singleLine = true,
                    label = { Text("الفارق الزمني بين الأحداث (مثلًا: 100 سنة)") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    LINK_COLORS.forEachIndexed { i, c ->
                        Box(
                            modifier = Modifier.padding(8.dp).size(26.dp).clip(CircleShape).background(c)
                                .then(if (i == colorIdx) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                                .clickable { colorIdx = i },
                        )
                    }
                    ToolIcon(Icons.Outlined.OpenWith, "تحريك", "اسحب الدبابيس وحرّكها على اللوحة", active = moveMode) { moveMode = !moveMode; if (moveMode) { linkMode = false; first = null } }
                    ToolIcon(Icons.Outlined.Link, "ربط", "اختار لون وبعدها اضغط دبوسين عشان تربطهم بخيط (ضغط تاني عليهم يقطع الخيط)", active = linkMode) { linkMode = !linkMode; first = null; if (linkMode) moveMode = false }
                    ToolIcon(Icons.Outlined.FitScreen, "ملاءمة", "يظبط الزوم عشان كل اللوحة تبان قدامك") { fitTick++ }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF5D4037)).clipToBounds()) {
                        val areaW = constraints.maxWidth.toFloat()
                        val areaH = constraints.maxHeight.toFloat()
                        val fit = minOf(areaW / (900f * density), areaH / (1400f * density)).coerceAtLeast(0.05f)
                        fun clampPan(p: Offset, sc: Float): Offset {
                            val bw = 900f * density * sc
                            val bh = 1400f * density * sc
                            val x = p.x.coerceIn(96f - bw, areaW - 96f) // free: drag the board anywhere (a corner always stays visible)
                            val y = p.y.coerceIn(96f - bh, areaH - 96f)
                            return Offset(x, y)
                        }
                        LaunchedEffect(fit, fitTick) {
                            scale = fit
                            pan = Offset((areaW - 900f * density * fit) / 2f, (areaH - 1400f * density * fit) / 2f)
                        }
                        val sc = if (scale == 0f) fit else scale
                        val shownPan = if (scale == 0f) Offset((areaW - 900f * density * fit) / 2f, (areaH - 1400f * density * fit) / 2f) else pan
                        Box(
                            modifier = Modifier.matchParentSize().pointerInput(fit) {
                                detectTransformGestures { centroid, panChange, zoom, _ ->
                                    val s0 = if (scale == 0f) fit else scale
                                    val s1 = (s0 * zoom).coerceIn(fit * 0.15f, 12f)
                                    val moved = centroid - (centroid - pan) * (s1 / s0) + panChange
                                    scale = s1
                                    pan = clampPan(moved, s1)
                                }
                            },
                        ) {
                            Box(
                                modifier = Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).size(900.dp, 1400.dp).graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0f)
                                    scaleX = sc
                                    scaleY = sc
                                    translationX = shownPan.x
                                    translationY = shownPan.y
                                },
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    fun draw(la: String, lb: String, color: Color, wdp: Float, label: String, sag: Float = 40f) {
                                        val na = nodes.firstOrNull { it.id == la } ?: return
                                        val nb = nodes.firstOrNull { it.id == lb } ?: return
                                        val pa = posOf(na)
                                        val pb = posOf(nb)
                                        val sp = Offset((pa.x + 60f) * density, (pa.y + 6f) * density)
                                        val ep = Offset((pb.x + 60f) * density, (pb.y + 6f) * density)
                                        val mid = Offset((sp.x + ep.x) / 2f, (sp.y + ep.y) / 2f + sag * density)
                                        val path = Path().apply { moveTo(sp.x, sp.y); quadraticTo(mid.x, mid.y, ep.x, ep.y) }
                                        drawPath(path, color, style = Stroke(width = wdp * density, cap = StrokeCap.Round))
                                        if (label.isNotBlank()) {
                                            val mx = 0.25f * sp.x + 0.5f * mid.x + 0.25f * ep.x
                                            val my = 0.25f * sp.y + 0.5f * mid.y + 0.25f * ep.y
                                            drawContext.canvas.nativeCanvas.drawText(label, mx, my - 4f * density, labelPaint)
                                        }
                                    }
                                    // the strings that already exist between the two single boards: thin white
                                    extLines.forEach { (x, y, c) -> draw(x, y, LINK_COLORS[c.coerceIn(0, LINK_COLORS.size - 1)].copy(alpha = 0.75f), 3f, "") }
                                    joint.links.forEach { l ->
                                        draw(l.a, l.b, LINK_COLORS[l.color.coerceIn(0, LINK_COLORS.size - 1)], when (l.width) { 2 -> 5f; 3 -> 8f; else -> 3f }, l.label, sagOf(joint.links, l))
                                    }
                                }
                                Text(a.title.ifBlank { "المانجا دي" }, color = sideColors[0], fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1,
                                    modifier = Modifier.absoluteOffset { IntOffset((20f * density).roundToInt(), (12f * density).roundToInt()) }.width(400.dp))
                                Text(b.title.ifBlank { rel.title }, color = sideColors[1], fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1,
                                    modifier = Modifier.absoluteOffset { IntOffset((470f * density).roundToInt(), (12f * density).roundToInt()) }.width(400.dp))
                                nodes.forEach { n ->
                                    val p = posOf(n)
                                    val isNote = n.file == null
                                    Box(
                                        modifier = Modifier
                                            .absoluteOffset { IntOffset((p.x * density).roundToInt(), (p.y * density).roundToInt()) }
                                            .size(width = if (isNote) 140.dp else 120.dp, height = if (isNote) 100.dp else 120.dp)
                                            .background(if (isNote) Color(0xFFFFF59D) else Color(0xFFFAFAFA))
                                            .border(3.dp, sideColors[n.side])
                                            .padding(5.dp)
                                            .then(if (first == n.id) Modifier.border(3.dp, Color(0xFFFF5252)) else Modifier)
                                            .pointerInput(n.id, linkMode, colorIdx, moveMode) {
                                                detectTapGestures(onTap = {
                                                    if (moveMode) {
                                                        open = n.id
                                                    } else if (!linkMode) {
                                                        open = n.id
                                                    } else {
                                                        val f = first
                                                        if (f == null) first = n.id
                                                        else {
                                                            if (f != n.id) {
                                                                val cur = joint.links
                                                                // one string PER COLOUR between two pins: a blue and a red one can both join the same two pictures (same colour again = cut it)
                                                val same = cur.firstOrNull { ((it.a == f && it.b == n.id) || (it.a == n.id && it.b == f)) && it.color == colorIdx }
                                                                val next = when {
                                                                    same == null -> cur + RMangaInfo.Link(f, n.id, colorIdx)
                                                                    same.color == colorIdx -> cur - same
                                                                    else -> cur.map { if (it == same) it.copy(color = colorIdx) else it }
                                                                }
                                                                commit(joint.copy(links = next))
                                                            }
                                                            first = null
                                                        }
                                                    }
                                                })
                                            }
                                            .pointerInput(n.id, moveMode) {
                                                if (moveMode) {
                                                    detectDragGestures(
                                                        onDrag = { change, drag ->
                                                            change.consume()
                                                            val cur = posOf(n)
                                                            pos[n.id] = Offset((cur.x + drag.x / density).coerceIn(0f, 760f), (cur.y + drag.y / density).coerceIn(0f, 1290f))
                                                        },
                                                        onDragEnd = { savePos() },
                                                    )
                                                }
                                            },
                                    ) {
                                        if (n.file != null) Pic(File(if (n.side == 0) dirA else dirB, n.file), Modifier.fillMaxSize(), 400, ContentScale.Crop)
                                        else Column {
                                            Text(n.label, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                            Text(n.text, color = Color(0xFF333333), fontSize = 11.sp, maxLines = 4)
                                        }
                                        Box(
                                            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-9).dp).size(14.dp).clip(CircleShape)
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
    }

    // one pin opened
    open?.let { id ->
        val n = nodes.firstOrNull { it.id == id }
        if (n == null) open = null else {
            val mine = joint.links.filter { it.a == id || it.b == id }
            AlertDialog(
                onDismissRequest = { open = null },
                title = { Text(n.label) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(if (n.side == 0) a.title else b.title.ifBlank { rel.title }, color = sideColors[n.side], fontSize = 12.sp)
                        if (n.file != null) Pic(File(if (n.side == 0) dirA else dirB, n.file), Modifier.fillMaxWidth().height(220.dp), 900, ContentScale.Fit)
                        if (n.text.isNotBlank()) Text(n.text)
                        if (mine.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text("مربوط بـ:", fontWeight = FontWeight.Bold)
                        }
                        mine.forEach { l ->
                            val other = if (l.a == id) l.b else l.a
                            Row(modifier = Modifier.fillMaxWidth().clickable { open = other }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(LINK_COLORS[l.color.coerceIn(0, LINK_COLORS.size - 1)]))
                                Text(labelOf(other) + if (l.label.isNotBlank()) "  (${l.label})" else "", modifier = Modifier.padding(start = 8.dp).weight(1f))
                                Text("✎", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { editLink = l }.padding(8.dp))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { open = null }) { Text("إغلاق") } },
            )
        }
    }

    // edit one joint string: a word on it, thickness, colour, or cut it
    editLink?.let { l ->
        var label by remember(l) { mutableStateOf(l.label) }
        var width by remember(l) { mutableStateOf(l.width) }
        var color by remember(l) { mutableStateOf(l.color) }
        AlertDialog(
            onDismissRequest = { editLink = null },
            title = { Text(labelOf(l.a) + " — " + labelOf(l.b)) },
            text = {
                Column {
                    OutlinedTextField(value = label, onValueChange = { label = it }, singleLine = true, label = { Text("كلمة على الخيط (مثلًا: بعدها بـ 100 سنة)") })
                    Row(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(1 to "رفيع", 2 to "وسط", 3 to "سميك").forEach { (w, name) ->
                            Text(
                                name,
                                color = if (width == w) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (width == w) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.clickable { width = w }.padding(6.dp),
                            )
                        }
                    }
                    Row(modifier = Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LINK_COLORS.forEachIndexed { i, c ->
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(c)
                                    .then(if (i == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                                    .clickable { color = i },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    commit(joint.copy(links = joint.links.map { if (it == l) it.copy(label = label.trim(), width = width, color = color) else it }))
                    editLink = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = {
                    commit(joint.copy(links = joint.links - l))
                    editLink = null
                }) { Text("قطع الخيط", color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

// -------------------------------------------------------------------------------------------------------------
// Compare workspace (owner 2 Dec): nothing is joined automatically. The chosen pictures start side by side; he moves,
// zooms, turns, flips and fades each one by hand, and saves the whole view as a NEW picture only when he wants.
// -------------------------------------------------------------------------------------------------------------
private data class CmpLayer(
    val file: String,
    val bmp: android.graphics.Bitmap,
    val ox: Float,
    val oy: Float,
    val scale: Float,
    val rot: Float,
    val flip: Boolean = false,
    val alpha: Float = 1f,
)

private fun drawCmp(c: android.graphics.Canvas, layers: List<CmpLayer>, w: Float, h: Float, paint: android.graphics.Paint, frame: android.graphics.Paint?, sel: Int) {
    layers.forEachIndexed { i, l ->
        c.save()
        c.translate(w / 2f + l.ox, h / 2f + l.oy)
        c.rotate(l.rot)
        c.scale(if (l.flip) -l.scale else l.scale, l.scale)
        paint.alpha = (l.alpha * 255f).toInt().coerceIn(0, 255)
        c.drawBitmap(l.bmp, -l.bmp.width / 2f, -l.bmp.height / 2f, paint)
        if (frame != null && i == sel) {
            frame.strokeWidth = 3f / l.scale
            c.drawRect(-l.bmp.width / 2f, -l.bmp.height / 2f, l.bmp.width / 2f, l.bmp.height / 2f, frame)
        }
        c.restore()
    }
    paint.alpha = 255
}

@Composable
private fun CompareWorkspace(dir: File, files: List<String>, onClose: () -> Unit, onSaved: (String) -> Unit) {
    val bitmaps = remember { files.mapNotNull { f -> RMangaInfo.decode(File(dir, f), 1600)?.let { f to it } } }
    val layers = remember { mutableStateListOf<CmpLayer>() }
    var sel by remember { mutableStateOf(0) }
    var areaW by remember { mutableStateOf(0) }
    var areaH by remember { mutableStateOf(0) }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG) }
    val frame = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            color = 0xFF00E5FF.toInt()
        }
    }
    val ctx = LocalContext.current

    // the starting arrangement: side by side, each one fitted into its own cell
    fun arrange() {
        if (areaW == 0 || areaH == 0 || bitmaps.isEmpty()) return
        layers.clear()
        val n = bitmaps.size
        val cell = areaW.toFloat() / n
        bitmaps.forEachIndexed { i, (f, b) ->
            val sc = minOf(cell / b.width, areaH.toFloat() / b.height) * 0.95f
            layers.add(CmpLayer(f, b, (i + 0.5f) * cell - areaW / 2f, 0f, sc, 0f))
        }
        sel = 0
    }
    LaunchedEffect(areaW, areaH) { if (layers.isEmpty()) arrange() }
    fun edit(change: (CmpLayer) -> CmpLayer) {
        if (sel in layers.indices) layers[sel] = change(layers[sel])
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF202020)) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("مساحة المقارنة", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp).weight(1f))
                    Text(
                        "حفظ كصورة", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            if (areaW > 0 && areaH > 0 && layers.isNotEmpty()) {
                                val out = android.graphics.Bitmap.createBitmap(areaW, areaH, android.graphics.Bitmap.Config.ARGB_8888)
                                val c = android.graphics.Canvas(out)
                                c.drawColor(0xFF202020.toInt())
                                drawCmp(c, layers.toList(), areaW.toFloat(), areaH.toFloat(), paint, null, -1)
                                val name = RMangaInfo.saveBitmap(dir, out, "cmp")
                                out.recycle()
                                android.widget.Toast.makeText(ctx, "اتحفظت كصورة جديدة", android.widget.Toast.LENGTH_SHORT).show()
                                onSaved(name)
                            }
                        }.padding(10.dp),
                    )
                    Text("إغلاق", color = Color.White, modifier = Modifier.clickable { onClose() }.padding(10.dp))
                }
                Text(
                    "اختار صورة من تحت، واسحب بصباع لتحريكها، وبصباعين للتكبير واللف.",
                    color = Color(0xFFBDBDBD), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    areaW = constraints.maxWidth
                    areaH = constraints.maxHeight
                    Canvas(
                        modifier = Modifier.fillMaxSize().pointerInput(sel) {
                            detectTransformGestures { _, panChange, zoom, rotation ->
                                edit { l -> l.copy(ox = l.ox + panChange.x, oy = l.oy + panChange.y, scale = (l.scale * zoom).coerceIn(0.03f, 30f), rot = l.rot + rotation) }
                            }
                        },
                    ) {
                        drawContext.canvas.nativeCanvas.drawColor(0xFF202020.toInt())
                        drawCmp(drawContext.canvas.nativeCanvas, layers.toList(), size.width, size.height, paint, frame, sel)
                    }
                }
                // which picture is being edited
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    layers.forEachIndexed { i, _ ->
                        Text(
                            "${i + 1}",
                            color = if (i == sel) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(CircleShape).background(if (i == sel) Color(0xFF00E5FF) else Color(0xFF424242)).clickable { sel = i }.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    @Composable
                    fun tool(name: String, action: () -> Unit) {
                        Text(name, color = Color(0xFF80D8FF), modifier = Modifier.clickable { action() }.padding(horizontal = 12.dp, vertical = 10.dp))
                    }
                    tool("لف ↻ 90") { edit { it.copy(rot = it.rot + 90f) } }
                    tool("لف ↺ 90") { edit { it.copy(rot = it.rot - 90f) } }
                    tool("لف +5") { edit { it.copy(rot = it.rot + 5f) } }
                    tool("لف -5") { edit { it.copy(rot = it.rot - 5f) } }
                    tool("قلب ↔") { edit { it.copy(flip = !it.flip) } }
                    tool("+ كبّر") { edit { it.copy(scale = (it.scale * 1.15f).coerceAtMost(30f)) } }
                    tool("− صغّر") { edit { it.copy(scale = (it.scale / 1.15f).coerceAtLeast(0.03f)) } }
                    tool("شفاف") { edit { it.copy(alpha = if (it.alpha < 1f) 1f else 0.5f) } }
                    tool("قدّام") {
                        if (sel in layers.indices && sel < layers.lastIndex) {
                            val l = layers.removeAt(sel)
                            layers.add(sel + 1, l)
                            sel += 1
                        }
                    }
                    tool("ورا") {
                        if (sel in layers.indices && sel > 0) {
                            val l = layers.removeAt(sel)
                            layers.add(sel - 1, l)
                            sel -= 1
                        }
                    }
                    tool("رجّع الترتيب") { arrange() }
                    tool("شيل من المقارنة") {
                        if (sel in layers.indices && layers.size > 1) {
                            layers.removeAt(sel)
                            sel = sel.coerceAtMost(layers.lastIndex)
                        }
                    }
                }
            }
        }
    }
}

/** A note written on a chapter: [number] is the chapter number (null when the chapter is no longer in the database). */
private data class ChNote(val url: String, val name: String, val text: String, val number: Float?)

private fun fmtChapterNumber(n: Float): String = if (n == n.toInt().toFloat()) n.toInt().toString() else n.toString()

/** The chapter notes of one manga, in chapter order. */
private suspend fun loadChapterNotes(source: Long, url: String): List<ChNote> {
    return try {
        val prefs: PreferencesHelper = Injekt.get()
        val json = JSONObject(prefs.rChapterNotes().get())
        val prefix = "$source|$url|"
        val found = json.keys().asSequence().filter { it.startsWith(prefix) }.map { it.removePrefix(prefix) to json.optString(it) }.filter { it.second.isNotBlank() }.toList()
        if (found.isEmpty()) return emptyList()
        val manga = Injekt.get<yokai.domain.manga.MangaRepository>().getMangaByUrlAndSource(url, source)
        val chapters = manga?.id?.let { Injekt.get<yokai.domain.chapter.ChapterRepository>().getChapters(it, false) }.orEmpty()
        found.map { (cu, text) ->
            val ch = chapters.firstOrNull { it.url == cu }
            ChNote(cu, ch?.name ?: cu, text, ch?.chapter_number?.takeIf { it >= 0f })
        }.sortedBy { it.number ?: Float.MAX_VALUE }
    } catch (e: Throwable) {
        emptyList()
    }
}

/**
 * The look of the whole info screen (owner 2 Dec): pure switched-off black, dark-grey cards, and the logo's green (#51D163) as the one
 * accent colour (titles, links, the selected tab, buttons). Everything inside (dialogs too) reads these colours.
 */
@Composable
private fun RInfoTheme(content: @Composable () -> Unit) {
    YokaiTheme {
        val green = Color(0xFF51D163)
        val cs = MaterialTheme.colorScheme.copy(
            background = Color.Black, onBackground = Color(0xFFEDEDED),
            surface = Color.Black, onSurface = Color(0xFFEDEDED),
            surfaceVariant = Color(0xFF141414), onSurfaceVariant = Color(0xFFA8A8A8),
            surfaceContainer = Color(0xFF141414), surfaceContainerHigh = Color(0xFF1C1C1C), surfaceContainerHighest = Color(0xFF242424),
            primary = green, onPrimary = Color.Black,
            primaryContainer = Color(0xFF12301A), onPrimaryContainer = green,
            secondaryContainer = Color(0xFF141414), onSecondaryContainer = Color(0xFFEDEDED),
            outline = Color(0xFF3A3A3A), outlineVariant = Color(0xFF262626),
        )
        MaterialTheme(colorScheme = cs, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) { content() }
    }
}

/**
 * "Link to another manga" (owner 2 Dec): the chain-link icon at the top of the info screen. Manga / manhwa of the same world (stories apart in
 * time) are tied together; the other one does NOT need to have any information yet. Type a name, pick it from the list with its cover.
 * The link is saved on BOTH sides, the linked ones open from here, and their boards can be tied pin to pin (التحقيق > ربط بمانجا تانية).
 */
@Composable
private fun LinkMangaDialog(source: Long, url: String, info: RMangaInfo.Info, update: (RMangaInfo.Info) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var all by remember { mutableStateOf(emptyList<eu.kanade.tachiyomi.domain.manga.models.Manga>()) }
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        all = withContext(Dispatchers.IO) { runCatching { Injekt.get<yokai.domain.manga.MangaRepository>().getMangaList() }.getOrDefault(emptyList()) }
    }
    val linked = info.related
    fun isLinked(m: eu.kanade.tachiyomi.domain.manga.models.Manga) = linked.any { it.source == m.source && it.url == m.url }
    val q = query.trim()
    val results = if (q.isEmpty()) emptyList() else all
        .filter { it.title.contains(q, true) && !(it.source == source && it.url == url) && !isLinked(it) }
        .take(40)

    fun link(m: eu.kanade.tachiyomi.domain.manga.models.Manga) {
        val me = info
        update(me.copy(related = me.related + RMangaInfo.Rel(m.source, m.url, m.title)))
        val od = RMangaInfo.dir(ctx, m.source, m.url)
        val oi = RMangaInfo.load(od)
        RMangaInfo.save(
            od,
            oi.copy(
                title = oi.title.ifBlank { m.title }, source = m.source, url = m.url,
                related = if (oi.related.any { it.source == me.source && it.url == me.url }) oi.related else oi.related + RMangaInfo.Rel(me.source, me.url, me.title),
            ),
        )
    }
    fun unlink(r: RMangaInfo.Rel) {
        update(info.copy(related = info.related.filterNot { it.source == r.source && it.url == r.url }))
        val od = RMangaInfo.dir(ctx, r.source, r.url)
        val oi = RMangaInfo.load(od)
        RMangaInfo.save(od, oi.copy(related = oi.related.filterNot { it.source == info.source && it.url == info.url }))
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✕", fontSize = 24.sp, modifier = Modifier.clickable { onClose() }.padding(10.dp))
                    Text("ربط بمانجا / مانهوا", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp))
                }
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text("اكتب اسم المانجا اللي عايز تربطها...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                )
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                    if (results.isNotEmpty()) {
                        item { Text("نتايج البحث", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                        itemsIndexed(results) { _, m ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant).clickable { link(m); query = "" }.padding(8.dp),
                            ) {
                                MangaCover(data = m.cover(), modifier = Modifier.width(48.dp).height(68.dp), contentDescription = m.title)
                                Text(m.title, maxLines = 2, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                                Text("ربط", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (q.isNotEmpty()) {
                        item { Text("مفيش مانجا بالاسم ده في المكتبة.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    item { Text("المرتبطة (${linked.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp)) }
                    if (linked.isEmpty()) item { Text("لسه مفيش. اكتب اسم فوق واختار.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    itemsIndexed(linked) { _, r ->
                        val m = all.firstOrNull { it.source == r.source && it.url == r.url }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { RMangaInfoActivity.open(ctx, r.source, r.url, r.title) }.padding(8.dp),
                        ) {
                            if (m != null) MangaCover(data = m.cover(), modifier = Modifier.width(48.dp).height(68.dp), contentDescription = r.title)
                            else Box(modifier = Modifier.width(48.dp).height(68.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surface))
                            Text(r.title, maxLines = 2, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                            Text("فتح ▶", color = MaterialTheme.colorScheme.primary)
                            Text("✕", fontSize = 18.sp, modifier = Modifier.clickable { unlink(r) }.padding(12.dp))
                        }
                    }
                }
            }
        }
    }
}

/** A dark round plate behind a white icon (so it can be seen over any banner). */
/** A round tool button: just a logo; a long press tells its name and what it does (owner 3 Dec). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ToolIcon(icon: ImageVector, label: String, hint: String, active: Boolean = false, onClick: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier.padding(horizontal = 3.dp).size(44.dp).clip(CircleShape)
            .background(if (active) primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(onClick = onClick, onLongClick = { android.widget.Toast.makeText(ctx, "$label: $hint", android.widget.Toast.LENGTH_LONG).show() }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (active) primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
    }
}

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
private val ENTRY_TYPES = listOf("" to "📄 عام", "char" to "👤 شخصية", "power" to "⚡ قوة", "place" to "📍 مكان", "event" to "📅 حدث")

private class TLItem(val num: Float?, val label: String, val title: String, val text: String, val id: String?, val note: String?, val type: String)

private fun typeColor(t: String) = Color(
    when (t) { "char" -> 0xFF42A5F5; "power" -> 0xFFFFB300; "place" -> 0xFF66BB6A; "event" -> 0xFFEF5350; "ch" -> 0xFF29B6F6; else -> 0xFF9E9E9E },
)

private fun typeLabel(t: String) = ENTRY_TYPES.firstOrNull { it.first == t }?.second ?: ENTRY_TYPES[0].second

/**
 * Page 1 (owner 2 Dec, "option 2"): a grid of cards, two side by side. Each card = the entry's first picture (or its type icon), the title,
 * two lines of text, a chapter pill and a pin mark. Tap a card = the full editor ([EntryDialog]): type, pin, pictures (any number), title,
 * the text with lists / check boxes / chapter links, the chapter number. Search box + type chips on top; chapter notes are blue cards.
 */
@Composable
private fun EntriesPage(
    dir: File,
    entries: List<RMangaInfo.Entry>,
    chNotes: List<ChNote>,
    gallery: List<RMangaInfo.Cap>,
    links: List<RMangaInfo.Link>,
    onLinks: (List<RMangaInfo.Link>) -> Unit,
    onEditNote: (String, String) -> Unit,
    onOpenChapter: (String) -> Unit,
    onAddPics: (String) -> Unit,
    onChange: (List<RMangaInfo.Entry>) -> Unit,
) {
    InfoFont.load(androidx.compose.ui.platform.LocalContext.current)
    var editingNote by remember { mutableStateOf<String?>(null) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<String?>(null) } // null = all types
    var chapterFilter by remember { mutableStateOf<String?>(null) } // owner 3 Dec: "الفصول ▾"
    var chMenu by remember { mutableStateOf(false) }
    var timeline by remember { mutableStateOf(false) }
    val q = query.trim()
    val chapterOpts = (entries.map { it.chapter.trim() } + chNotes.mapNotNull { n -> n.number?.let { fmtChapterNumber(it) } })
        .filter { it.isNotBlank() }.distinct().sortedBy { it.toFloatOrNull() ?: Float.MAX_VALUE }
    val shown = entries
        .filter {
            (filter == null || it.type == filter) && (chapterFilter == null || it.chapter.trim() == chapterFilter) &&
                (q.isEmpty() || it.title.contains(q, true) || it.text.contains(q, true) || typeLabel(it.type).contains(q, true) || it.chapter.trim() == q)
        }
        .sortedByDescending { it.pinned } // stable: pinned first, the rest keep their order
    // one search over everything: the matching pictures and maps (by their name) show up too
    val picsShown = if (q.isEmpty() || filter != null || chapterFilter != null) emptyList() else gallery.filter { it.title.contains(q, true) }
    val notesShown = chNotes.filter { (chapterFilter == null || it.number?.let { n -> fmtChapterNumber(n) } == chapterFilter) && filter == null && (q.isEmpty() || it.name.contains(q, true) || it.text.contains(q, true) || (it.number?.let { n -> fmtChapterNumber(n) == q } == true)) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2), contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("ابحث في المعلومات والملاحظات...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<String?>(null) + ENTRY_TYPES.map { it.first }).forEach { t ->
                    val sel = filter == t
                    Text(
                        if (t == null) "الكل" else typeLabel(t), fontSize = 13.sp,
                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { filter = t }.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (chapterOpts.isNotEmpty()) {
                    Box {
                        val on = chapterFilter != null
                        Text(
                            if (on) "فصل $chapterFilter ▾" else "الفصول ▾", fontSize = 13.sp,
                            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(50))
                                .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { chMenu = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                        DropdownMenu(expanded = chMenu, onDismissRequest = { chMenu = false }) {
                            DropdownMenuItem(text = { Text("كل الفصول") }, onClick = { chMenu = false; chapterFilter = null })
                            chapterOpts.forEach { c -> DropdownMenuItem(text = { Text("فصل $c") }, onClick = { chMenu = false; chapterFilter = c }) }
                        }
                    }
                }
                Text(
                    "🕒 خط زمني", fontSize = 13.sp,
                    color = if (timeline) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (timeline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { timeline = !timeline }.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (picsShown.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("🖼 صور وخرائط مطابقة (${picsShown.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        picsShown.forEach { c ->
                            Column(modifier = Modifier.width(90.dp)) {
                                Pic(File(dir, c.file), Modifier.size(90.dp).clip(MaterialTheme.shapes.small), 300, ContentScale.Crop)
                                Text(c.title, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        if (timeline) {
            // entries and chapter notes in the order of their chapters; the ones without a chapter go last
            val tl = (shown.map { TLItem(it.chapter.trim().toFloatOrNull(), it.chapter.trim(), it.title.ifBlank { "بدون عنوان" }, it.text, it.id, null, it.type) } +
                notesShown.map { TLItem(it.number, it.number?.let { n -> fmtChapterNumber(n) }.orEmpty(), it.name, it.text, null, it.url, "ch") })
                .sortedBy { it.num ?: Float.MAX_VALUE }
            itemsIndexed(tl, span = { _, _ -> GridItemSpan(maxLineSpan) }) { _, t ->
                Row(modifier = Modifier.fillMaxWidth().clickable { if (t.id != null) editingId = t.id else editingNote = t.note }, verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.width(54.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (t.label.isBlank()) "—" else "فصل ${t.label}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Box(modifier = Modifier.padding(top = 4.dp).size(10.dp).clip(CircleShape).background(typeColor(t.type)))
                        Box(modifier = Modifier.width(2.dp).height(34.dp).background(MaterialTheme.colorScheme.surfaceVariant))
                    }
                    Column(modifier = Modifier.weight(1f).padding(bottom = 10.dp)) {
                        Text(t.title, fontWeight = FontWeight.Bold)
                        if (t.text.isNotBlank()) Text(t.text, fontSize = 12.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (!timeline) item {
            AddTile(Icons.Outlined.NoteAdd, "معلومة جديدة", Modifier.fillMaxWidth().aspectRatio(1.15f)) {
                val fresh = RMangaInfo.Entry("", "", type = filter ?: "")
                onChange(listOf(fresh) + entries)
                editingId = fresh.id
            }
        }
        if (!timeline) itemsIndexed(shown, key = { _, e -> e.id }) { _, e ->
            Surface(
                shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable { editingId = e.id },
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(typeColor(e.type))) // the colour of the type
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.15f)) {
                        if (e.pics.isNotEmpty()) {
                            Pic(File(dir, e.pics[0]), Modifier.fillMaxSize(), 600, ContentScale.Crop)
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                Text(typeLabel(e.type).substringBefore(' '), fontSize = 40.sp)
                            }
                        }
                        if (e.pinned) Text("📌", modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                        if (e.pics.size > 1) {
                            Text(
                                "🖼 ${e.pics.size}", color = Color.White, fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(50)).background(Color(0x88000000)).padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                        if (e.chapter.isNotBlank()) {
                            Text(
                                "فصل ${e.chapter}", color = MaterialTheme.colorScheme.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(e.title.ifBlank { "بدون عنوان" }, fontWeight = FontWeight.Bold, maxLines = 2)
                        if (e.text.isNotBlank()) {
                            Text(e.text, fontSize = 12.sp, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
        }
        if (notesShown.isNotEmpty() && !timeline) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("📝 ملاحظات الفصول (${notesShown.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
            }
            // owner 2 Dec: the chapter notes stay a plain list (full-width rows), not cards in the grid
            itemsIndexed(notesShown, span = { _, _ -> GridItemSpan(maxLineSpan) }) { _, n ->
                Column(modifier = Modifier.fillMaxWidth().clickable { editingNote = n.url }.padding(vertical = 8.dp, horizontal = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (n.number != null) {
                            Text(
                                "فصل ${fmtChapterNumber(n.number)}", color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary).padding(horizontal = 10.dp, vertical = 2.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(n.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                    Text(n.text, modifier = Modifier.padding(top = 4.dp))
                    HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
    editingId?.let { id ->
        val cur = entries.firstOrNull { it.id == id }
        if (cur == null) editingId = null
        else EntryDialog(
            dir, cur, gallery, links, onLinks,
            onUpdate = { f -> onChange(entries.map { if (it.id == id) f(it) else it }) },
            onDelete = {
                cur.pics.forEach { File(dir, it).delete() }
                onChange(entries.filter { it.id != id })
                editingId = null
            },
            onAddPics = { onAddPics(id) },
            onOpenChapter = onOpenChapter,
            onClose = { editingId = null },
        )
    }
    editingNote?.let { cu ->
        val cur = chNotes.firstOrNull { it.url == cu }
        var text by remember(cu) { mutableStateOf(cur?.text.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text(cur?.name.orEmpty()) },
            text = { OutlinedTextField(value = text, onValueChange = { text = autoList(text, it) }, minLines = 4, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { onEditNote(cu, text); editingNote = null }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { editingNote = null }) { Text("إلغاء") } },
        )
    }
}

/** Pick (tick) any number of options: used to tie information to pictures and pictures to information. */
@Composable
private fun TickDialog(
    dir: File,
    title: String,
    options: List<Triple<String, String, String?>>, // id, label, picture file (null = none)
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (options.isEmpty()) Text("مفيش حاجة تتربط لسه.")
                options.forEach { (id, label, file) ->
                    Row(modifier = Modifier.fillMaxWidth().clickable { onToggle(id) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Checkbox(checked = id in selected, onCheckedChange = null)
                        if (file != null) Pic(File(dir, file), Modifier.padding(start = 8.dp).size(48.dp).clip(MaterialTheme.shapes.small), 200, ContentScale.Crop)
                        Text(label, maxLines = 2, modifier = Modifier.padding(start = 10.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("تم") } },
    )
}

/** How far (dp) a string sags: several strings between the same two pins hang at different depths so every colour stays visible. */
private fun sagOf(links: List<RMangaInfo.Link>, l: RMangaInfo.Link): Float {
    val same = links.filter { (it.a == l.a && it.b == l.b) || (it.a == l.b && it.b == l.a) }
    return 40f + same.indexOf(l).coerceAtLeast(0) * 34f
}

private fun toggleLink(links: List<RMangaInfo.Link>, a: String, b: String): List<RMangaInfo.Link> {
    val same = links.firstOrNull { (it.a == a && it.b == b) || (it.a == b && it.b == a) }
    return if (same != null) links - same else links + RMangaInfo.Link(a, b, 0)
}

/** The full editor of one information entry (opened from its card). */
@Composable
private fun EntryDialog(
    dir: File,
    e: RMangaInfo.Entry,
    gallery: List<RMangaInfo.Cap>,
    links: List<RMangaInfo.Link>,
    onLinks: (List<RMangaInfo.Link>) -> Unit,
    onUpdate: ((RMangaInfo.Entry) -> RMangaInfo.Entry) -> Unit,
    onDelete: () -> Unit,
    onAddPics: () -> Unit,
    onOpenChapter: (String) -> Unit,
    onClose: () -> Unit,
) {
    var typeMenu by remember { mutableStateOf(false) }
    var zoom by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pickPics by remember { mutableStateOf(false) }
    val linkedFiles = links.filter { it.a == e.id || it.b == e.id }.map { if (it.a == e.id) it.b else it.a }.filter { f -> gallery.any { it.file == f } }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✕", fontSize = 24.sp, modifier = Modifier.clickable { onClose() }.padding(10.dp))
                    Spacer(Modifier.weight(1f))
                    Box {
                        Text(
                            typeLabel(e.type), fontSize = 13.sp, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant).clickable { typeMenu = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                        DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                            ENTRY_TYPES.forEach { (k, label) -> DropdownMenuItem(text = { Text(label) }, onClick = { typeMenu = false; onUpdate { it.copy(type = k) } }) }
                        }
                    }
                    Text(
                        "📌", fontSize = 20.sp,
                        modifier = Modifier.graphicsLayer(alpha = if (e.pinned) 1f else 0.3f).clickable { onUpdate { it.copy(pinned = !it.pinned) } }.padding(10.dp),
                    )
                    Dots(MaterialTheme.colorScheme.onSurfaceVariant, listOf(mi("حذف المعلومة") { confirmDelete = true }))
                }
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    // pictures: any number, side by side
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AddTile(Icons.Outlined.AddPhotoAlternate, "صور", Modifier.size(110.dp)) { onAddPics() }
                        e.pics.forEach { f ->
                            Box(modifier = Modifier.size(110.dp).clip(MaterialTheme.shapes.medium)) {
                                Pic(File(dir, f), Modifier.fillMaxSize().clickable { zoom = f }, 500, ContentScale.Crop)
                                Text(
                                    "✕", color = Color.White, fontSize = 14.sp,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).background(Color(0x99000000))
                                        .clickable { File(dir, f).delete(); onUpdate { it.copy(pics = it.pics - f) } }.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = e.title, onValueChange = { v -> onUpdate { it.copy(title = v) } },
                        placeholder = { Text("العنوان (نظام القوة، اسم الشخصية...)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    // lists: buttons add a marker; Enter at the end of a list line continues it (1. 2. 3. / bullets / check boxes)
                    Row {
                        TextButton(onClick = { onUpdate { it.copy(text = appendLine(it.text, "[ ] ")) } }) { Text("☐ مربع") }
                        TextButton(onClick = { onUpdate { it.copy(text = appendLine(it.text, "• ")) } }) { Text("• نقطة") }
                        TextButton(onClick = { onUpdate { it.copy(text = appendLine(it.text, "1. ")) } }) { Text("1. رقم") }
                        val fctx = androidx.compose.ui.platform.LocalContext.current
                        TextButton(onClick = { InfoFont.change(fctx, -1) }) { Text("A-") }
                        TextButton(onClick = { InfoFont.change(fctx, +1) }) { Text("A+") }
                    }
                    OutlinedTextField(
                        value = e.text, onValueChange = { v -> onUpdate { it.copy(text = autoList(it.text, v)) } },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = InfoFont.sp.sp),
                        placeholder = { Text("اكتب المعلومة...") }, minLines = 5, modifier = Modifier.fillMaxWidth(),
                    )
                    CheckLines(e.text) { v -> onUpdate { it.copy(text = v) } }
                    ChapterLinks(e.text, onOpenChapter)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text("عن الفصل:", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = e.chapter, onValueChange = { v -> onUpdate { it.copy(chapter = v.filter { c -> c.isDigit() || c == '.' }) } },
                            singleLine = true, placeholder = { Text("رقم") }, modifier = Modifier.padding(horizontal = 8.dp).width(100.dp),
                        )
                        if (e.chapter.isNotBlank()) {
                            Text("فتح الفصل ▶", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onOpenChapter(e.chapter) }.padding(8.dp))
                        }
                    }
                    // pictures of the gallery (images / maps) tied to this information
                    Text("🔗 صور من المعرض مربوطة بالمعلومة دي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AddTile(Icons.Outlined.Link, "ربط بصورة", Modifier.size(110.dp)) { pickPics = true }
                        linkedFiles.forEach { f ->
                            Pic(File(dir, f), Modifier.size(110.dp).clip(MaterialTheme.shapes.medium).clickable { zoom = f }, 500, ContentScale.Crop)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
    if (pickPics) {
        TickDialog(
            dir, "اربط صور بالمعلومة",
            gallery.map { Triple(it.file, it.title.ifBlank { "بدون اسم" }, it.file) },
            linkedFiles.toSet(), { f -> onLinks(toggleLink(links, e.id, f)) }, { pickPics = false },
        )
    }
    zoom?.let { f -> ZoomDialog(listOf(File(dir, f) to "")) { zoom = null } }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف المعلومة؟") },
            text = { Text("هتتمسح مع صورها.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } },
        )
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
    links: List<RMangaInfo.Link>,
    entries: List<RMangaInfo.Entry>,
    onAdd: () -> Unit,
    onLinks: (List<RMangaInfo.Link>) -> Unit,
    onChange: (List<RMangaInfo.Cap>) -> Unit,
) {
    var tying by remember { mutableStateOf<Int?>(null) } // picture index whose information links are being edited
    val selected = remember { mutableStateListOf<String>() } // file names
    var viewing by remember { mutableStateOf<Int?>(null) }
    var comparing by remember { mutableStateOf(false) }
    var workspace by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Int?>(null) }
    var cropping by remember { mutableStateOf<Int?>(null) }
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
                    if (chosen.size >= 2) {
                        // no automatic joining (owner 2 Dec): he places, turns, zooms and compares the pictures by hand, then saves when he wants
                        add(mi("مساحة المقارنة (حرّك ولُف واحفظ)") { workspace = true })
                        add(mi("ربط المحدد بخيط (يظهر في التحقيق)") {
                            val fresh = chosen.zipWithNext().map { RMangaInfo.Link(it.first.file, it.second.file, 0) }
                                .filter { p -> links.none { l -> (l.a == p.a && l.b == p.b) || (l.a == p.b && l.b == p.a) } }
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
                                mi("ربط بمعلومة") { tying = i },
                                mi("حذف") {
                                    File(dir, cap.file).delete()
                                    selected.remove(cap.file)
                                    onLinks(links.filter { it.a != cap.file && it.b != cap.file })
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
                onLinks(links.map { l -> l.copy(a = if (l.a == cap.file) newName else l.a, b = if (l.b == cap.file) newName else l.b) })
                onChange(list.mapIndexed { k, c -> if (k == idx) c.copy(file = newName) else c })
                selected.remove(cap.file)
                cropping = null
            }
        }
    }
    tying?.let { idx ->
        list.getOrNull(idx)?.let { cap ->
            val mine = links.filter { it.a == cap.file || it.b == cap.file }.map { if (it.a == cap.file) it.b else it.a }.toSet()
            TickDialog(
                dir, "اربط الصورة بمعلومات",
                entries.map { Triple(it.id, it.title.ifBlank { "معلومة بدون عنوان" }, null) },
                mine, { id -> onLinks(toggleLink(links, cap.file, id)) }, { tying = null },
            )
        }
    }
    viewing?.let { idx ->
        list.getOrNull(idx)?.let { cap ->
            // the information tied to this picture is written under it
            val info = links.filter { it.a == cap.file || it.b == cap.file }.mapNotNull { l ->
                val id = if (l.a == cap.file) l.b else l.a
                entries.firstOrNull { it.id == id }?.let { e -> e.title.ifBlank { "معلومة" } + (if (e.text.isNotBlank()) ": " + e.text.take(200) else "") }
            }
            ZoomDialog(listOf(File(dir, cap.file) to (listOf(cap.title) + info).filter { it.isNotBlank() }.joinToString("\n"))) { viewing = null }
        }
    }
    if (comparing) ZoomDialog(chosen.map { File(dir, it.file) to it.title }) { comparing = false }
    if (workspace) {
        CompareWorkspace(dir, chosen.map { it.file }, onClose = { workspace = false }) { name ->
            onChange(list + RMangaInfo.Cap("مقارنة", name))
            selected.clear()
            workspace = false
        }
    }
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

// The colour of a string is saved as an INDEX into this list: only ever add colours at the END.
private val LINK_COLORS = listOf(
    Color(0xFFD32F2F), Color(0xFF1976D2), Color(0xFF388E3C), Color(0xFFF9A825),
    Color(0xFF00ACC1), Color(0xFF7B1FA2), Color(0xFFEC407A), Color(0xFFEF6C00),
    Color(0xFFAEEA00), Color(0xFFFAFAFA), Color(0xFF212121), Color(0xFF283593),
    Color(0xFF69F0AE), Color(0xFF18FFFF), Color(0xFFD500F9), Color(0xFFFFD600),
    Color(0xFFFF7043), Color(0xFF40C4FF), Color(0xFF880E4F), Color(0xFF827717),
    Color(0xFFB0BEC5),
)

private class Node(val id: String, val label: String, val file: String?, val text: String, val x: Float, val y: Float, val def: Offset, val type: String = "", val side: Int = 0, val pic: String? = null, val caption: String = "", val captionPic: String? = null)

/**
 * The INVESTIGATION mode (owner 2 Dec): a cork board with every note, picture and map of this manga pinned on it. Drag them around;
 * "ربط" mode + a colour = tap two pins to tie them with a string of that colour (tap the same two again to cut it). Tap a pin to read it
 * with everything tied to it, jump along a string, or tie it to a pin of ANOTHER manga's board. "عرض كامل" lists everything at once.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun InvestigationPage(dir: File, info: RMangaInfo.Info, chNotes: List<ChNote>, onFull: (() -> Unit)? = null, update: (RMangaInfo.Info) -> Unit) {
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    val infoNow = rememberUpdatedState(info)
    val nodes = remember(info.entries, info.images, info.maps, info.cpos, chNotes) { buildNodes(info, chNotes) }
    val pos = remember { mutableStateMapOf<String, Offset>() }
    fun posOf(n: Node): Offset = pos[n.id] ?: if (n.x >= 0f) Offset(n.x, n.y) else n.def
    val nodesNow = rememberUpdatedState(nodes)
    fun saveAll() {
        val cur = infoNow.value
        update(
            cur.copy(
                entries = cur.entries.map { e -> pos[e.id]?.let { e.copy(x = it.x, y = it.y) } ?: e },
                images = cur.images.map { c -> pos[c.file]?.let { c.copy(x = it.x, y = it.y) } ?: c },
                maps = cur.maps.map { c -> pos[c.file]?.let { c.copy(x = it.x, y = it.y) } ?: c },
                cpos = cur.cpos + nodesNow.value.filter { it.id.startsWith("ch:") }.mapNotNull { n -> pos[n.id]?.let { n.id.removePrefix("ch:") to (it.x to it.y) } },
            ),
        )
    }
    var linkMode by remember { mutableStateOf(false) }
    // R (owner 2 Dec): the pictures stay where they are; they move only while this mode is on
    var moveMode by remember { mutableStateOf(false) }
    // zoom / pan of the board (R, owner 2 Dec: the board must show on the whole screen, pinch to zoom, drag to move)
    var scale by remember { mutableStateOf(0f) } // 0 = not fitted yet
    var pan by remember { mutableStateOf(Offset.Zero) }
    var fitTick by remember { mutableStateOf(0) }
    var barsHidden by remember { mutableStateOf(false) }
    var arrangeAsk by remember { mutableStateOf(false) }
    var editLink by remember { mutableStateOf<RMangaInfo.Link?>(null) }
    var typeFilter by remember { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var jointAsk by remember { mutableStateOf(false) }
    var jointWith by remember { mutableStateOf<RMangaInfo.Rel?>(null) }
    val labelPaint = remember(density) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 13f * density
            color = 0xFFFFFFFF.toInt()
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
            setShadowLayer(4f * density, 0f, 0f, 0xFF000000.toInt())
        }
    }
    // a pin that has no saved place gets its first place once and for all (it used to be recomputed from its index, so pins shifted)
    LaunchedEffect(nodes) {
        var placed = false
        nodes.forEach { n ->
            if (n.x < 0f && pos[n.id] == null) {
                pos[n.id] = n.def
                placed = true
            }
        }
        if (placed) saveAll()
    }
    val ctxTip = androidx.compose.ui.platform.LocalContext.current
    var colorIdx by remember { mutableStateOf(0) }
    var colorsOpen by remember { mutableStateOf(true) } // the colour dots can be hidden with the palette button
    var filterColor by remember { mutableStateOf<Int?>(null) } // show this colour's strings, the others fade or stay
    var filterFade by remember { mutableStateOf(true) } // true: the others fade; false: the chosen colour is made to stand out
    var colorFilterAsk by remember { mutableStateOf(false) }
    // the pins at the ends of the chosen colour's strings: strings of other colours that touch them stay a bit visible
    val hotPins: Set<String> = filterColor?.let { fc -> info.links.filter { it.color == fc }.flatMap { listOf(it.a, it.b) }.toSet() } ?: emptySet()
    var first by remember { mutableStateOf<String?>(null) }
    var open by remember { mutableStateOf<String?>(null) }
    var full by remember { mutableStateOf(false) }
    var crossFor by remember { mutableStateOf<String?>(null) }
    fun labelOf(id: String) = nodes.firstOrNull { it.id == id }?.label ?: "—"

    Column(modifier = Modifier.fillMaxSize()) {
        // owner 3 Dec: drag the options UP and the board takes the whole screen; drag down (or tap the small arrow) to bring them back
        if (!barsHidden) {
            Column(modifier = Modifier.pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -6f) barsHidden = true } }) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            // the palette button shows / hides the colour dots (hidden, they take no room and only the chosen colour shows)
            ToolIcon(Icons.Outlined.Palette, "الألوان", "يظهر ويخفي ألوان الخيوط", active = colorsOpen) { colorsOpen = !colorsOpen }
            if (colorsOpen) {
                Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            LINK_COLORS.forEachIndexed { i, c ->
                Box(
                    modifier = Modifier.padding(end = 8.dp).size(24.dp).clip(CircleShape).background(c)
                        .then(if (i == colorIdx) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                        .combinedClickable(onClick = { colorIdx = i }, onLongClick = { android.widget.Toast.makeText(ctxTip, "لون الخيط: اختار اللون قبل ما تربط دبوسين", android.widget.Toast.LENGTH_LONG).show() }),
                )
            }
                }
            } else {
                Box(modifier = Modifier.padding(start = 8.dp).size(24.dp).clip(CircleShape).background(LINK_COLORS[colorIdx.coerceIn(0, LINK_COLORS.size - 1)]))
                Spacer(Modifier.weight(1f))
            }
            ToolIcon(Icons.Outlined.FilterAlt, "فلتر الألوان", "اعرض لون واحد بس والباقي يبهت، أو خلّيه يبرز", active = filterColor != null) { colorFilterAsk = true }
            ToolIcon(Icons.Outlined.OpenWith, "تحريك", "اسحب الدبابيس وحرّكها على اللوحة", active = moveMode) { moveMode = !moveMode; selected.clear(); if (moveMode) { linkMode = false; first = null } }
            ToolIcon(Icons.Outlined.Link, "ربط", "اختار لون وبعدها اضغط دبوسين عشان تربطهم بخيط (ضغط تاني عليهم يقطع الخيط)", active = linkMode) { linkMode = !linkMode; first = null; if (linkMode) moveMode = false }
        }
        // second row: tools (scrolls sideways when it does not fit)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ToolIcon(Icons.Outlined.FitScreen, "ملاءمة", "يظبط الزوم عشان كل اللوحة تبان قدامك") { fitTick++ }
            if (onFull != null) ToolIcon(Icons.Outlined.Fullscreen, "ملء الشاشة", "يفتح اللوحة على الشاشة كلها أو على جزء منها (¼ ½ ¾)") { onFull() }
            ToolIcon(Icons.Outlined.AutoFixHigh, "ترتيب", "يرتب الدبابيس على اللوحة تلقائيًا") { if (nodes.isNotEmpty()) arrangeAsk = true }
            ToolIcon(Icons.Outlined.Search, "بحث", "دوّر في الدبابيس وباقيها يبهت", active = searchOpen) { searchOpen = !searchOpen; if (!searchOpen) query = "" }
            ToolIcon(Icons.Outlined.Group, "تحقيق مشترك", "يعرض لوحة المانجا المربوطة بيها جنب لوحتك") { jointAsk = true }
            ToolIcon(Icons.Outlined.FormatListBulleted, "قائمة", "يفتح كل الدبابيس كقايمة") { full = true }
            if (selected.isNotEmpty()) {
                Text("إلغاء التحديد (${selected.size})", color = MaterialTheme.colorScheme.error, modifier = Modifier.clickable { selected.clear() }.padding(10.dp))
            }
        }
        if (searchOpen) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                label = { Text("دوّر في اللوحة") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
        }
        // third row: show one kind of pins only (the others fade)
        val presentTypes = nodes.map { it.type }.distinct()
        if (presentTypes.size > 1) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<String?>(null) + presentTypes).forEach { t ->
                    val name = when (t) {
                        null -> "الكل"
                        "img" -> "🖼 صور"
                        "map" -> "🗺 خرائط"
                        "ch" -> "💬 الفصول"
                        else -> typeLabel(t)
                    }
                    Text(
                        name,
                        color = if (typeFilter == t) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (typeFilter == t) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { typeFilter = t }.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (nodes.isEmpty()) {
            Text(
                "ضيف معلومات وصور وخرائط الأول، وبعدين اربطهم هنا بدبابيس وخيوط.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(24.dp),
            )
        }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().height(24.dp).clickable { barsHidden = false }
                    .pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy > 6f) barsHidden = false } },
                contentAlignment = Alignment.Center,
            ) { Text("⌄ الخيارات", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        // the board is always left-to-right: in the RTL app the pins were mirrored while the strings and the drag were not
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFF5D4037)).clipToBounds()) {
            val areaW = constraints.maxWidth.toFloat()
            val areaH = constraints.maxHeight.toFloat()
            // the scale at which the whole board is on the screen
            val fit = minOf(areaW / (900f * density), areaH / (1400f * density)).coerceAtLeast(0.05f)
            fun clampPan(p: Offset, sc: Float): Offset {
                val bw = 900f * density * sc
                val bh = 1400f * density * sc
                val x = p.x.coerceIn(96f - bw, areaW - 96f) // free: drag the board anywhere (a corner always stays visible)
                val y = p.y.coerceIn(96f - bh, areaH - 96f)
                return Offset(x, y)
            }
            LaunchedEffect(fit, fitTick) {
                scale = fit
                pan = Offset((areaW - 900f * density * fit) / 2f, (areaH - 1400f * density * fit) / 2f)
            }
            val sc = if (scale == 0f) fit else scale
            val shownPan = if (scale == 0f) Offset((areaW - 900f * density * fit) / 2f, (areaH - 1400f * density * fit) / 2f) else pan
            Box(
                modifier = Modifier.matchParentSize().pointerInput(fit) {
                    detectTransformGestures { centroid, panChange, zoom, _ ->
                        val s0 = if (scale == 0f) fit else scale
                        val s1 = (s0 * zoom).coerceIn(fit * 0.15f, 12f)
                        // the point under the fingers stays under the fingers while zooming
                        val moved = centroid - (centroid - pan) * (s1 / s0) + panChange
                        scale = s1
                        pan = clampPan(moved, s1)
                    }
                },
            ) {
            Box(
                modifier = Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).size(900.dp, 1400.dp).graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = sc
                    scaleY = sc
                    translationX = shownPan.x
                    translationY = shownPan.y
                },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    infoNow.value.links.forEach { l ->
                        val na = nodesNow.value.firstOrNull { it.id == l.a }
                        val nb = nodesNow.value.firstOrNull { it.id == l.b }
                        if (na != null && nb != null) {
                            val pa = posOf(na)
                            val pb = posOf(nb)
                            val sp = Offset((pa.x + 60f) * density, (pa.y + 6f) * density)
                            val ep = Offset((pb.x + 60f) * density, (pb.y + 6f) * density)
                            val mid = Offset((sp.x + ep.x) / 2f, (sp.y + ep.y) / 2f + sagOf(infoNow.value.links, l) * density)
                            val path = Path().apply { moveTo(sp.x, sp.y); quadraticTo(mid.x, mid.y, ep.x, ep.y) }
                            val fc = filterColor
                            val isHot = fc != null && l.color == fc
                            val isRelated = fc != null && !isHot && (l.a in hotPins || l.b in hotPins)
                            val strength = when {
                                fc == null || isHot -> 1f
                                isRelated -> if (filterFade) 0.55f else 0.8f // tied to the chosen colour: faint but clearer than the rest
                                else -> if (filterFade) 0.14f else 0.5f
                            }
                            val wdp = when (l.width) { 2 -> 5f; 3 -> 8f; else -> 3f } * (if (isHot && !filterFade) 1.7f else 1f)
                            drawPath(path, LINK_COLORS[l.color.coerceIn(0, LINK_COLORS.size - 1)].copy(alpha = strength), style = Stroke(width = wdp * density, cap = StrokeCap.Round))
                            if (l.label.isNotBlank()) {
                                // the middle of the curve
                                val mx = 0.25f * sp.x + 0.5f * mid.x + 0.25f * ep.x
                                val my = 0.25f * sp.y + 0.5f * mid.y + 0.25f * ep.y
                                labelPaint.alpha = (strength * 255f).toInt()
                                drawContext.canvas.nativeCanvas.drawText(l.label, mx, my - 4f * density, labelPaint)
                                labelPaint.alpha = 255
                            }
                        }
                    }
                }
                nodes.forEach { n ->
                    val p = posOf(n)
                    val marked = first == n.id
                    val q = query.trim()
                    val matches = q.isNotEmpty() && (n.label.contains(q, true) || n.text.contains(q, true))
                    val dim = (typeFilter != null && n.type != typeFilter) || (q.isNotEmpty() && !matches) || (filterColor != null && filterFade && n.id !in hotPins)
                    val isNote = n.file == null
                    val hasExt = info.ext.any { it.node == n.id }
                    Box(
                        modifier = Modifier
                            .absoluteOffset { IntOffset((p.x * density).roundToInt(), (p.y * density).roundToInt()) } // absolute: never mirrored, the drag and the strings are physical too
                            .alpha(if (dim) 0.22f else 1f)
                            .size(width = if (isNote) 140.dp else 120.dp, height = if (isNote) 100.dp else 120.dp)
                            .background(if (n.id.startsWith("ch:")) Color(0xFFB3E5FC) else if (isNote) Color(0xFFFFF59D) else Color(0xFFFAFAFA))
                            .padding(5.dp)
                            .then(if (marked) Modifier.border(3.dp, Color(0xFFFF5252)) else Modifier)
                            .then(if (matches) Modifier.border(4.dp, Color(0xFFFFEB3B)) else Modifier)
                            .then(if (selected.contains(n.id)) Modifier.border(4.dp, Color(0xFF00E5FF)) else Modifier)
                            .pointerInput(n.id, linkMode, colorIdx, moveMode) {
                                detectTapGestures(onTap = {
                                    if (moveMode) {
                                        if (selected.contains(n.id)) selected.remove(n.id) else selected.add(n.id)
                                    } else if (!linkMode) {
                                        open = n.id
                                    } else {
                                        val f = first
                                        if (f == null) first = n.id
                                        else {
                                            if (f != n.id) {
                                                val cur = infoNow.value.links
                                                // one string PER COLOUR between two pins: a blue and a red one can both join the same two pictures (same colour again = cut it)
                                                val same = cur.firstOrNull { ((it.a == f && it.b == n.id) || (it.a == n.id && it.b == f)) && it.color == colorIdx }
                                                val next = when {
                                                    same == null -> cur + RMangaInfo.Link(f, n.id, colorIdx)
                                                    same.color == colorIdx -> cur - same
                                                    else -> cur.map { if (it == same) it.copy(color = colorIdx) else it }
                                                }
                                                update(infoNow.value.copy(links = next))
                                            }
                                            first = null
                                        }
                                    }
                                })
                            }
                            .pointerInput(n.id, moveMode) {
                                if (moveMode) {
                                    detectDragGestures(
                                        onDrag = { change, drag ->
                                            change.consume()
                                            // a ticked pin moves together with all the other ticked pins
                                            val ids = if (selected.contains(n.id)) selected.toList() else listOf(n.id)
                                            ids.forEach { id ->
                                                val nd = nodesNow.value.firstOrNull { it.id == id } ?: return@forEach
                                                val cur = posOf(nd)
                                                pos[id] = Offset((cur.x + drag.x / density).coerceIn(0f, 760f), (cur.y + drag.y / density).coerceIn(0f, 1290f))
                                            }
                                        },
                                        onDragEnd = { saveAll() },
                                    )
                                }
                            },
                    ) {
                        if (n.file != null) {
                            Pic(File(dir, n.file), Modifier.fillMaxSize(), 400, ContentScale.Crop)
                            if (n.caption.isNotBlank() || n.captionPic != null) Row(
                                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xB3000000)).padding(horizontal = 3.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                n.captionPic?.let { cp -> Pic(File(dir, cp), Modifier.size(34.dp).clip(RoundedCornerShape(3.dp)), 200, ContentScale.Crop); Spacer(Modifier.width(3.dp)) }
                                Text(n.caption, color = Color.White, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                        } else Column {
                            // owner 3 Dec: the note's first picture shows on its pin
                            if (n.pic != null) Pic(File(dir, n.pic), Modifier.fillMaxWidth().height(50.dp), 300, ContentScale.Crop)
                            Text(n.label, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            Text(n.text, color = Color(0xFF333333), fontSize = 11.sp, maxLines = if (n.pic != null) 2 else 4)
                        }
                        if (hasExt) Text("↗", color = Color(0xFF1976D2), fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomEnd))
                        if (n.type == "char" || n.type == "power" || n.type == "place" || n.type == "event") {
                            Text(typeLabel(n.type).substringBefore(' '), fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomStart))
                        }
                        Box(
                            modifier = Modifier.align(Alignment.TopCenter).offset(y = (-9).dp).size(14.dp).clip(CircleShape)
                                .background(Color(0xFFD32F2F)).border(1.dp, Color(0xFF8E0000), CircleShape),
                        )
                    }
                }
            }
            }
        }
        }
    }

    // joint investigation: pick one of the manga this one is tied to
    if (jointAsk) {
        AlertDialog(
            onDismissRequest = { jointAsk = false },
            title = { Text("تحقيق مشترك مع...") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (info.related.isEmpty()) Text("اربط المانجا دي بمانجا تانية الأول (أيقونة السلسلة في الشاشة دي)، وبعدين ترجع هنا.")
                    info.related.forEach { r ->
                        Text(r.title.ifBlank { "بدون اسم" }, modifier = Modifier.fillMaxWidth().clickable { jointAsk = false; jointWith = r }.padding(vertical = 12.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { jointAsk = false }) { Text("إلغاء") } },
        )
    }
    jointWith?.let { r -> JointBoard(ctx, info, r) { jointWith = null } }

    // colour filter of the strings
    if (colorFilterAsk) {
        AlertDialog(
            onDismissRequest = { colorFilterAsk = false },
            title = { Text("فلتر ألوان الخيوط") },
            text = {
                Column {
                    Text("اختار لون:", fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "الكل",
                            color = if (filterColor == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (filterColor == null) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clickable { filterColor = null }.padding(8.dp),
                        )
                        LINK_COLORS.forEachIndexed { i, c ->
                            Box(
                                modifier = Modifier.size(30.dp).clip(CircleShape).background(c)
                                    .then(if (filterColor == i) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                                    .clickable { filterColor = i },
                            )
                        }
                    }
                    Text("الباقي:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
                    Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            "يبهت",
                            color = if (filterFade) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (filterFade) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clickable { filterFade = true }.padding(8.dp),
                        )
                        Text(
                            "يفضل ظاهر واللون المختار يبرز",
                            color = if (!filterFade) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (!filterFade) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clickable { filterFade = false }.padding(8.dp),
                        )
                    }
                    Text(
                        "الخيوط اللي من لون تاني ومربوطة بنفس دبابيس اللون المختار بتفضل باينة خافتة، وأوضح من الباقي.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp),
                    )
                }
            },
            confirmButton = { TextButton(onClick = { colorFilterAsk = false }) { Text("تمام") } },
        )
    }

    // auto-arrange: tied pins stay together, in tidy rows; strings and notes are untouched
    if (arrangeAsk) {
        AlertDialog(
            onDismissRequest = { arrangeAsk = false },
            title = { Text("ترتيب الدبابيس تلقائيًا؟") },
            text = { Text("هيتغير مكان كل الدبابيس: المربوطين ببعض هيتحطوا جنب بعض في صفوف مرتبة. الخيوط والمعلومات مش هتتأثر.") },
            confirmButton = {
                TextButton(onClick = {
                    arrangeAsk = false
                    val ids = nodesNow.value.map { it.id }
                    val parent = HashMap<String, String>()
                    ids.forEach { parent[it] = it }
                    fun find(x: String): String {
                        var r = x
                        while (parent[r] != r) r = parent[r]!!
                        return r
                    }
                    infoNow.value.links.forEach { l ->
                        if (parent.containsKey(l.a) && parent.containsKey(l.b)) parent[find(l.a)] = find(l.b)
                    }
                    val groups = ids.groupBy { find(it) }.values.sortedByDescending { it.size }
                    val cols = 5
                    var rows = 0
                    groups.forEach { rows += (it.size + cols - 1) / cols }
                    val cellH = if (rows <= 1) 150f else minOf(150f, 1266f / (rows - 1))
                    var row = 0
                    groups.forEach { g ->
                        g.forEachIndexed { i, id -> pos[id] = Offset(16f + (i % cols) * 170f, 24f + (row + i / cols) * cellH) }
                        row += (g.size + cols - 1) / cols
                    }
                    saveAll()
                    fitTick++
                }) { Text("رتّب") }
            },
            dismissButton = { TextButton(onClick = { arrangeAsk = false }) { Text("إلغاء") } },
        )
    }

    // one pin opened: its content + everything tied to it
    open?.let { id ->
        val n = nodes.firstOrNull { it.id == id }
        if (n == null) open = null else {
            val mine = info.links.filter { it.a == id || it.b == id }
            val exts = info.ext.filter { it.node == id }
            AlertDialog(
                onDismissRequest = { open = null },
                title = { Text(n.label) },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        if (n.file != null) Pic(File(dir, n.file), Modifier.fillMaxWidth().height(220.dp), 900, ContentScale.Fit)
                        info.entries.firstOrNull { it.id == id }?.pics?.forEach { Pic(File(dir, it), Modifier.fillMaxWidth().height(200.dp).padding(bottom = 6.dp), 900, ContentScale.Fit) }
                        if (n.text.isNotBlank()) Text(n.text)
                        if (mine.isNotEmpty() || exts.isNotEmpty()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text("مربوط بـ:", fontWeight = FontWeight.Bold)
                        }
                        mine.forEach { l ->
                            val other = if (l.a == id) l.b else l.a
                            Row(modifier = Modifier.fillMaxWidth().clickable { open = other }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(LINK_COLORS[l.color.coerceIn(0, LINK_COLORS.size - 1)]))
                                Text(
                                    labelOf(other) + if (l.label.isNotBlank()) "  (${l.label})" else "",
                                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                                )
                                Text("✎", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { editLink = l }.padding(8.dp))
                            }
                        }
                        exts.forEach { x ->
                            Text(
                                "↗ ${x.title} · ${x.label}", color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth().clickable { RMangaInfoActivity.open(ctx, x.source, x.url, x.title) }.padding(vertical = 8.dp),
                            )
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { open = null }) { Text("إغلاق") } },
                dismissButton = { TextButton(onClick = { crossFor = id; open = null }) { Text("ربط بمانجا تانية") } },
            )
        }
    }

    // edit one string: a word on it, thickness, colour, or cut it
    editLink?.let { l ->
        var label by remember(l) { mutableStateOf(l.label) }
        var width by remember(l) { mutableStateOf(l.width) }
        var color by remember(l) { mutableStateOf(l.color) }
        AlertDialog(
            onDismissRequest = { editLink = null },
            title = { Text(labelOf(l.a) + " — " + labelOf(l.b)) },
            text = {
                Column {
                    OutlinedTextField(value = label, onValueChange = { label = it }, singleLine = true, label = { Text("كلمة على الخيط (مثلًا: السبب)") })
                    Row(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(1 to "رفيع", 2 to "وسط", 3 to "سميك").forEach { (w, name) ->
                            Text(
                                name,
                                color = if (width == w) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (width == w) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.clickable { width = w }.padding(6.dp),
                            )
                        }
                    }
                    Row(modifier = Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LINK_COLORS.forEachIndexed { i, c ->
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(c)
                                    .then(if (i == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                                    .clickable { color = i },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cur = infoNow.value.links
                    update(infoNow.value.copy(links = cur.map { if (it == l) it.copy(label = label.trim(), width = width, color = color) else it }))
                    editLink = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = {
                    update(infoNow.value.copy(links = infoNow.value.links - l))
                    editLink = null
                }) { Text("قطع الخيط", color = MaterialTheme.colorScheme.error) }
            },
        )
    }

    // tie a pin to a pin of another manga (saved on both sides)
    crossFor?.let { id ->
        val others = remember { RMangaInfo.listOthers(ctx, dir) }
        var picked by remember { mutableStateOf<RMangaInfo.Info?>(null) }
        AlertDialog(
            onDismissRequest = { crossFor = null },
            title = { Text(if (picked == null) "اختار المانجا" else picked!!.title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val pk = picked
                    if (pk == null) {
                        if (others.isEmpty()) Text("مفيش مانجا تانية فيها معلومات لسه.")
                        others.forEach { o ->
                            Text(o.title.ifBlank { "بدون اسم" }, modifier = Modifier.fillMaxWidth().clickable { picked = o }.padding(vertical = 10.dp))
                        }
                    } else {
                        val items = pk.entries.map { it.id to it.title.ifBlank { "ملاحظة" } } +
                            pk.images.map { it.file to it.title.ifBlank { "صورة" } } + pk.maps.map { it.file to it.title.ifBlank { "خريطة" } }
                        if (items.isEmpty()) Text("المانجا دي فاضية.")
                        items.forEach { (oid, olabel) ->
                            Text(
                                olabel,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    val me = infoNow.value
                                    update(me.copy(ext = me.ext + RMangaInfo.Ext(id, pk.source, pk.url, pk.title, oid, olabel, colorIdx)))
                                    val otherDir = RMangaInfo.dir(ctx, pk.source, pk.url)
                                    val oi = RMangaInfo.load(otherDir)
                                    RMangaInfo.save(otherDir, oi.copy(ext = oi.ext + RMangaInfo.Ext(oid, me.source, me.url, me.title, id, labelOf(id), colorIdx)))
                                    crossFor = null
                                }.padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { crossFor = null }) { Text("إلغاء") } },
        )
    }

    if (full) {
        Dialog(onDismissRequest = { full = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("عرض كامل", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp).weight(1f))
                        Text("إغلاق", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { full = false }.padding(10.dp))
                    }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        if (info.entries.isNotEmpty()) item { Text("المعلومات", fontWeight = FontWeight.Bold) }
                        itemsIndexed(info.entries) { _, e ->
                            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text(e.title.ifBlank { "ملاحظة" }, fontWeight = FontWeight.Bold)
                                    Text(e.text)
                                }
                            }
                        }
                        val pics = info.images + info.maps
                        if (pics.isNotEmpty()) item { Text("الصور والخرائط", fontWeight = FontWeight.Bold) }
                        itemsIndexed(pics) { _, c ->
                            Column {
                                Pic(File(dir, c.file), Modifier.fillMaxWidth().height(200.dp), 900, ContentScale.Fit)
                                Text(c.title.ifBlank { "بدون اسم" }, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (info.links.isNotEmpty() || info.ext.isNotEmpty()) item { Text("الروابط", fontWeight = FontWeight.Bold) }
                        itemsIndexed(info.links) { _, l ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(LINK_COLORS[l.color.coerceIn(0, LINK_COLORS.size - 1)]))
                                Text("${labelOf(l.a)}  ↔  ${labelOf(l.b)}", modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                        itemsIndexed(info.ext) { _, x ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { RMangaInfoActivity.open(ctx, x.source, x.url, x.title) }.padding(vertical = 4.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(LINK_COLORS[x.color.coerceIn(0, LINK_COLORS.size - 1)]))
                                Text("${labelOf(x.node)}  ↗  ${x.title} · ${x.label}", modifier = Modifier.padding(start = 8.dp))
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
                        if (cap.isNotBlank()) Text(cap, color = Color.White, fontSize = 12.sp, maxLines = 8, modifier = Modifier.padding(4.dp))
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
    /** width / height of a stored picture without loading it (1.0 if it cannot be read) */
    fun aspect(file: File): Float = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, o)
        if (o.outWidth > 0 && o.outHeight > 0) o.outWidth.toFloat() / o.outHeight else 1f
    }.getOrDefault(1f)

    /** x / y = the picture's place on the investigation board in dp (-1 = not placed yet) */
    data class Cap(val title: String, val file: String, val x: Float = -1f, val y: Float = -1f)
    data class Entry(
        val title: String,
        val text: String,
        val id: String = java.util.UUID.randomUUID().toString().take(8),
        val x: Float = -1f,
        val y: Float = -1f,
        /** "" general, char, power, place, event */
        val type: String = "",
        val pinned: Boolean = false,
        /** the chapter number this information is about ("" = none) */
        val chapter: String = "",
        /** picture file names (in the manga's info folder) shown on the card and in the editor */
        val pics: List<String> = emptyList(),
    )

    /** Another manga of the same world this one is tied to. */
    data class Rel(val source: Long, val url: String, val title: String)

    /** A string between two nodes of this manga's board (node id = picture file name or note id); [color] indexes the string colours. */
    data class Link(val a: String, val b: String, val color: Int = 0, val label: String = "", val width: Int = 1)

    /** A string from a node here to a node of ANOTHER manga's board. */
    data class Ext(val node: String, val source: Long, val url: String, val title: String, val otherNode: String, val label: String, val color: Int = 0)
    data class Info(
        val banner: String = "",
        val avatar: String = "",
        val entries: List<Entry> = emptyList(),
        val maps: List<Cap> = emptyList(),
        val images: List<Cap> = emptyList(),
        val links: List<Link> = emptyList(),
        val ext: List<Ext> = emptyList(),
        /** board positions of the chapter-note pins (chapter url -> x, y in dp) */
        val cpos: Map<String, Pair<Float, Float>> = emptyMap(),
        val related: List<Rel> = emptyList(),
        // who this folder belongs to (so another manga can link here and open it)
        val title: String = "",
        val source: Long = 0L,
        val url: String = "",
        /** owner 5 Dec: more banners after the first one ([banner]); the header swipes between them, each at its real shape */
        val moreBanners: List<String> = emptyList(),
    ) {
        val banners: List<String> get() = listOfNotNull(banner.ifBlank { null }) + moreBanners.filter { it.isNotBlank() }
    }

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
        if (arr != null) for (i in 0 until arr.length()) {
            val eo = arr.getJSONObject(i)
            val id = eo.optString("id")
            entries += Entry(
                eo.optString("title"), eo.optString("text"),
                if (id.isBlank()) java.util.UUID.randomUUID().toString().take(8) else id,
                eo.optDouble("x", -1.0).toFloat(), eo.optDouble("y", -1.0).toFloat(),
                eo.optString("type"), eo.optBoolean("pinned", false), eo.optString("chapter"),
                eo.optJSONArray("pics")?.let { pa -> (0 until pa.length()).map { k -> pa.optString(k) } }.orEmpty(),
            )
        }
        // the first version had a power-system text and a notes text
        if (o.optString("power").isNotBlank()) entries.add(0, Entry("نظام القوة", o.optString("power")))
        if (o.optString("notes").isNotBlank()) entries += Entry("ملاحظات", o.optString("notes"))
        val links = mutableListOf<Link>()
        val la = o.optJSONArray("links")
        if (la != null) for (i in 0 until la.length()) la.optJSONArray(i)?.let { links += Link(it.optString(0), it.optString(1), it.optInt(2, 0), it.optString(3, ""), it.optInt(4, 1)) }
        val ext = mutableListOf<Ext>()
        val xa = o.optJSONArray("ext")
        if (xa != null) for (i in 0 until xa.length()) xa.optJSONObject(i)?.let {
            ext += Ext(it.optString("node"), it.optLong("source"), it.optString("url"), it.optString("title"), it.optString("otherNode"), it.optString("label"), it.optInt("color", 0))
        }
        val related = mutableListOf<Rel>()
        o.optJSONArray("related")?.let { ra -> for (i in 0 until ra.length()) ra.optJSONObject(i)?.let { related += Rel(it.optLong("source"), it.optString("url"), it.optString("title")) } }
        val cpos = HashMap<String, Pair<Float, Float>>()
        o.optJSONObject("cpos")?.let { co -> co.keys().forEach { k -> co.optJSONArray(k)?.let { a -> cpos[k] = a.optDouble(0).toFloat() to a.optDouble(1).toFloat() } } }
        Info(o.optString("banner"), o.optString("avatar"), entries, caps("maps"), caps("images"), links, ext, cpos, related, o.optString("title"), o.optLong("source"), o.optString("url"),
            o.optJSONArray("moreBanners")?.let { ba -> (0 until ba.length()).map { k -> ba.optString(k) } }.orEmpty())
    }.getOrDefault(Info())

    fun save(dir: File, info: Info) {
        runCatching {
            dir.mkdirs()
            val o = JSONObject()
            o.put("banner", info.banner)
            o.put("moreBanners", JSONArray().apply { info.moreBanners.forEach { put(it) } })
            o.put("avatar", info.avatar)
            o.put("title", info.title)
            o.put("related", JSONArray().apply { info.related.forEach { put(JSONObject().put("source", it.source).put("url", it.url).put("title", it.title)) } })
            o.put("cpos", JSONObject().apply { info.cpos.forEach { (k, v) -> put(k, JSONArray().put(v.first.toDouble()).put(v.second.toDouble())) } })
            o.put("source", info.source)
            o.put("url", info.url)
            o.put("entries", JSONArray().apply { info.entries.forEach { put(JSONObject().put("title", it.title).put("text", it.text).put("id", it.id).put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("type", it.type).put("pinned", it.pinned).put("chapter", it.chapter).put("pics", JSONArray(it.pics))) } })
            o.put("ext", JSONArray().apply {
                info.ext.forEach { put(JSONObject().put("node", it.node).put("source", it.source).put("url", it.url).put("title", it.title).put("otherNode", it.otherNode).put("label", it.label).put("color", it.color)) }
            })
            fun capJson(c: Cap) = JSONObject().put("title", c.title).put("file", c.file).put("x", c.x.toDouble()).put("y", c.y.toDouble())
            o.put("maps", JSONArray().apply { info.maps.forEach { put(capJson(it)) } })
            o.put("images", JSONArray().apply { info.images.forEach { put(capJson(it)) } })
            o.put("links", JSONArray().apply { info.links.forEach { put(JSONArray().put(it.a).put(it.b).put(it.color).put(it.label).put(it.width)) } })
            File(dir, "info.json").writeText(o.toString())
        }
    }

    /** Every OTHER manga that has an info folder (with its title and address), for linking boards together. */
    fun listOthers(context: Context, except: File): List<Info> {
        val root = File(context.filesDir, "r_info")
        return (root.listFiles() ?: emptyArray()).filter { it.isDirectory && it.path != except.path }
            .map { load(it) }.filter { it.url.isNotBlank() }
    }

    /** The joint investigation board of two tied manga: the places of the pins of BOTH, the strings between any of them, the time gap. Pin ids are `<manga key>|<pin id>`. */
    data class Joint(val pos: Map<String, Pair<Float, Float>> = emptyMap(), val links: List<Link> = emptyList(), val gap: String = "")

    fun jointFile(context: Context, a: Info, b: Rel): File {
        val names = listOf(key(a.source, a.url), key(b.source, b.url)).sorted()
        return File(context.filesDir, "r_info/_joint/${names[0]}__${names[1]}.json")
    }

    fun loadJoint(f: File): Joint = runCatching {
        val o = JSONObject(f.readText())
        val pos = HashMap<String, Pair<Float, Float>>()
        o.optJSONObject("pos")?.let { po -> po.keys().forEach { k -> po.optJSONArray(k)?.let { pos[k] = it.optDouble(0).toFloat() to it.optDouble(1).toFloat() } } }
        val links = mutableListOf<Link>()
        o.optJSONArray("links")?.let { la ->
            for (i in 0 until la.length()) la.optJSONArray(i)?.let { links += Link(it.optString(0), it.optString(1), it.optInt(2, 0), it.optString(3, ""), it.optInt(4, 1)) }
        }
        Joint(pos, links, o.optString("gap"))
    }.getOrDefault(Joint())

    fun saveJoint(f: File, j: Joint) {
        runCatching {
            f.parentFile?.mkdirs()
            val o = JSONObject()
            o.put("gap", j.gap)
            o.put("pos", JSONObject().apply { j.pos.forEach { (k, v) -> put(k, JSONArray().put(v.first.toDouble()).put(v.second.toDouble())) } })
            o.put("links", JSONArray().apply { j.links.forEach { put(JSONArray().put(it.a).put(it.b).put(it.color).put(it.label).put(it.width)) } })
            f.writeText(o.toString())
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

    /** Merges a zip made by [zipFor] into [dir]: new notes / pictures / strings are added, nothing that is already here is replaced. */
    fun importMerge(dir: File, bytes: ByteArray): Info? {
        val tmp = File(dir.parentFile, "tmp_import_" + System.currentTimeMillis())
        return try {
            unzipInto(tmp, bytes)
            if (!File(tmp, "info.json").exists()) return null
            val inc = load(tmp)
            val cur = load(dir)
            dir.mkdirs()
            tmp.listFiles()?.filter { it.isFile && it.name != "info.json" && !File(dir, it.name).exists() }?.forEach { it.copyTo(File(dir, it.name)) }
            val merged = cur.copy(
                banner = cur.banner.ifBlank { inc.banner },
                moreBanners = (cur.moreBanners + (if (cur.banner.isNotBlank()) listOf(inc.banner) else emptyList()) + inc.moreBanners)
                    .filter { it.isNotBlank() && it != (cur.banner.ifBlank { inc.banner }) }.distinct(),
                avatar = cur.avatar.ifBlank { inc.avatar },
                entries = cur.entries + inc.entries.filter { e -> cur.entries.none { it.id == e.id } },
                maps = cur.maps + inc.maps.filter { c -> cur.maps.none { it.file == c.file } },
                images = cur.images + inc.images.filter { c -> cur.images.none { it.file == c.file } },
                links = cur.links + inc.links.filter { l -> cur.links.none { it == l } },
                ext = cur.ext + inc.ext.filter { x -> cur.ext.none { it == x } },
                cpos = inc.cpos + cur.cpos,
                related = cur.related + inc.related.filter { r -> cur.related.none { it.url == r.url && it.source == r.source } },
            )
            save(dir, merged)
            merged
        } catch (e: Exception) {
            null
        } finally {
            tmp.deleteRecursively()
        }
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

    /** Saves [bmp] as a new picture file of this manga's info folder and returns its file name. */
    fun saveBitmap(dir: File, bmp: android.graphics.Bitmap, tag: String): String = saveJpeg(dir, bmp, tag)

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
