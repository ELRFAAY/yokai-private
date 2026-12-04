package yokai.presentation.reader

import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.sign
import kotlin.math.absoluteValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import dev.icerock.moko.resources.compose.pluralStringResource
import dev.icerock.moko.resources.compose.stringResource
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.domain.manga.models.Manga
import eu.kanade.tachiyomi.ui.main.RFloatDragonView
import eu.kanade.tachiyomi.ui.reader.model.ChapterTransition
import eu.kanade.tachiyomi.ui.reader.viewer.missingChapterCount
import eu.kanade.tachiyomi.util.chapter.ChapterUtil.Companion.preferredChapterName
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.delay
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import yokai.i18n.MR
import yokai.util.secondaryItemAlpha

@Composable
fun ChapterTransition(
    manga: Manga,
    transition: ChapterTransition,
    currChapterDownloaded: Boolean,
    goingToChapterDownloaded: Boolean,
    readMillis: (() -> Long)? = null,
) {
    val currChapter = transition.from.chapter
    val goingToChapter = transition.to?.chapter
    val chapterGap = missingChapterCount(transition)

    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
      Column {
        RDhikr()
        when (transition) {
            is ChapterTransition.Prev -> {
                TransitionText(
                    manga = manga,
                    topLabel = stringResource(MR.strings.previous_title),
                    topChapter = goingToChapter,
                    topChapterDownloaded = goingToChapterDownloaded,
                    bottomLabel = stringResource(MR.strings.current_chapter),
                    bottomChapter = currChapter,
                    bottomChapterDownloaded = currChapterDownloaded,
                    fallbackLabel = stringResource(MR.strings.theres_no_previous_chapter),
                    chapterGap = chapterGap,
                )
            }
            is ChapterTransition.Next -> Column {
                if (readMillis != null) {
                    ReadTimeCard(readMillis)
                    Spacer(Modifier.height(VerticalSpacerSize))
                }
                TransitionText(
                    manga = manga,
                    topLabel = stringResource(MR.strings.finished_chapter),
                    topChapter = currChapter,
                    topChapterDownloaded = currChapterDownloaded,
                    bottomLabel = stringResource(MR.strings.next_title),
                    bottomChapter = goingToChapter,
                    bottomChapterDownloaded = goingToChapterDownloaded,
                    fallbackLabel = stringResource(MR.strings.theres_no_next_chapter),
                    chapterGap = chapterGap,
                    // owner 1 Dec: tap the finished chapter = open the chapter list of the reader (the reading combo is kept)
                    onTopClick = run {
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        { eu.kanade.tachiyomi.ui.reader.ReaderActivity.from(ctx)?.openChapterList() }
                    },
                )
            }
        }
    }
      }
}

@Composable
private fun TransitionText(
    manga: Manga,
    topLabel: String,
    topChapter: Chapter?,
    topChapterDownloaded: Boolean,
    bottomLabel: String,
    bottomChapter: Chapter?,
    bottomChapterDownloaded: Boolean,
    fallbackLabel: String,
    chapterGap: Int,
    onTopClick: (() -> Unit)? = null,
) {
    Column (
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth(),
    ) {
        if (topChapter != null) {
            ChapterText(
                header = topLabel,
                name = topChapter.preferredChapterName(manga),
                scanlator = topChapter.scanlator,
                otherDownloaded = bottomChapterDownloaded,
                downloaded = topChapterDownloaded,
                onClick = onTopClick,
            )

            Spacer(Modifier.height(VerticalSpacerSize))
        } else {
            NoChapterNotification(
                text = fallbackLabel,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }

        if (bottomChapter != null) {
            if (chapterGap > 0) {
                ChapterGapWarning(
                    gapCount = chapterGap,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            Spacer(Modifier.height(VerticalSpacerSize))

            ChapterText(
                header = bottomLabel,
                name = bottomChapter.preferredChapterName(manga),
                scanlator = bottomChapter.scanlator,
                otherDownloaded = topChapterDownloaded,
                downloaded = bottomChapterDownloaded,
            )
        } else {
            NoChapterNotification(
                text = fallbackLabel,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun NoChapterNotification(
    text: String,
    modifier: Modifier = Modifier,
) {
    OutlinedCard (
        modifier = modifier,
        colors = CardColor,
    ) {
        Row (
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = null,
            )

            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ChapterGapWarning(
    gapCount: Int,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier,
        colors = CardColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                tint = MaterialTheme.colorScheme.error,
                contentDescription = null,
            )

            Text(
                text = pluralStringResource(MR.plurals.missing_chapters_warning, quantity = gapCount, gapCount),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ChapterHeaderText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun ChapterText(
    header: String,
    name: String,
    scanlator: String?,
    otherDownloaded: Boolean,
    downloaded: Boolean,
    onClick: (() -> Unit)? = null,
) {
    Column(modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier) {
        ChapterHeaderText(
            text = header,
            modifier = Modifier.padding(bottom = 4.dp),
        )

        Text(
            text = buildAnnotatedString {
                if (downloaded || otherDownloaded) {
                    if (downloaded) {
                        appendInlineContent(DOWNLOADED_ICON_ID)
                    } else {
                        appendInlineContent(ONLINE_ICON_ID)
                    }
                    append(' ')
                }
                append(name)
            },
            fontSize = 20.sp,
            maxLines = 5,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
            inlineContent = persistentMapOf(
                DOWNLOADED_ICON_ID to InlineTextContent(
                    Placeholder(
                        width = 22.sp,
                        height = 22.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(MR.strings.downloaded),
                    )
                },
                ONLINE_ICON_ID to InlineTextContent(
                    Placeholder(
                        width = 22.sp,
                        height = 22.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cloud,
                        contentDescription = stringResource(MR.strings.not_downloaded),
                    )
                },
            ),
        )

        scanlator?.let {
            Text(
                text = it,
                modifier = Modifier
                    .secondaryItemAlpha()
                    .padding(top = 2.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private val CardColor: CardColors
    @Composable
    get() = CardDefaults.outlinedCardColors(
        containerColor = Color.Transparent,
        contentColor = LocalContentColor.current,
    )

private val VerticalSpacerSize = 24.dp

/** R: the dhikr shown in the gap between every chapter and the next (Settings > R, `r_chapter_dhikr`). */
@Composable
private fun RDhikr() {
    val on = remember { runCatching { Injekt.get<PreferencesHelper>().rChapterDhikr().get() }.getOrDefault(true) }
    if (!on) return
    Text(
        text = "سبحان الله وبحمده سبحان الله العظيم",
        style = MaterialTheme.typography.titleMedium,
        color = Color(0xFF8BC34A),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = VerticalSpacerSize / 2),
    )
}

/** The little snake points at how long you spent in the chapter you just finished. */
@Composable
private fun ReadTimeCard(readMillis: () -> Long) {
    val safeMillis = { runCatching { readMillis() }.getOrDefault(0L) }
    var millis by remember { mutableStateOf(safeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            millis = safeMillis()
            delay(1000)
        }
    }
    if (millis < 5_000L) return

    // owner 1.10.x screenshot: the bubble overflowed the card edge and sat on the text. It now has its OWN strip ABOVE the whole row, on the dragon's side
    var say by remember { mutableStateOf<String?>(null) }
    val strip = remember { runCatching { Injekt.get<PreferencesHelper>().let { it.rChapterSleep().get() && !it.rDragonsOff().get() } }.getOrDefault(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
    if (strip) {
        Box(modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 8.dp), contentAlignment = Alignment.BottomStart) {
            say?.let {
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    color = androidx.compose.ui.graphics.Color.White,
                    shadowElevation = 2.dp,
                ) {
                    androidx.compose.material3.Text(
                        text = it,
                        color = androidx.compose.ui.graphics.Color(0xFF222222),
                        fontSize = 12.sp,
                        maxLines = 2,
                        modifier = Modifier.widthIn(max = 230.dp).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val floatOn = remember { runCatching { Injekt.get<PreferencesHelper>().let { it.rDragonFloat().get() && !it.rDragonsOff().get() } }.getOrDefault(true) }
        val sleepOn = remember { runCatching { Injekt.get<PreferencesHelper>().let { it.rChapterSleep().get() && !it.rDragonsOff().get() } }.getOrDefault(false) }
        // R (step 7): a chapter read in < 30 s = the small dragon laughs at you ("كيكيكي"): two laugh stickers swapping
        val quick = remember { millis < 30_000L && eu.kanade.tachiyomi.util.RReactions.enabled() }
        // R (step 7): N chapters in a row (10, 20, 30, 50, 75 ... rarer and rarer) = the small dragon cheers you on instead
        val cheer = remember { eu.kanade.tachiyomi.util.RReactions.enabled() && eu.kanade.tachiyomi.util.RXp.isCheerCount(eu.kanade.tachiyomi.util.RXp.lastCombo) }
        // R (owner 1 Dec): tap the dragon = a small bubble with what was bought in the shop (combo protection / XP booster) to switch on
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val rPrefs = remember { Injekt.get<PreferencesHelper>() }
        var rMenu by remember { mutableStateOf(false) }
        var rTick by remember { mutableStateOf(0) }
        // R (owner 1 Dec): turn the dragon with a drag (-1 = turned left .. 0 = front .. 1 = turned right): at +-1 he shows his back with the backpack
        val backpackOn = remember { runCatching { rPrefs.rCardBackpack().get() && !rPrefs.rDragonsOff().get() }.getOrDefault(true) }
        var rTurn by remember { mutableStateOf(0f) }
        var rBagOpen by remember { mutableStateOf(false) }
        val turnFrame = if (backpackOn) kotlin.math.round(kotlin.math.abs(rTurn) * 4f).toInt() else 0
        Box(contentAlignment = Alignment.Center) {
            if (turnFrame > 0) {
                val ids = intArrayOf(0, R.drawable.r_bp_1, R.drawable.r_bp_2, R.drawable.r_bp_3, R.drawable.r_bp_4)
                Image(
                    painter = painterResource(if (turnFrame >= 4 && rBagOpen) R.drawable.r_bp_5 else ids[turnFrame.coerceAtMost(4)]),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp).graphicsLayer(scaleX = if (rTurn < 0f) -1f else 1f),
                )
            } else if (cheer) {
                var frame by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(450)
                        frame = !frame
                    }
                }
                Image(
                    painter = rDragonPainter(if (frame) R.drawable.r_mst_party else R.drawable.r_mst_cheer),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                )
            } else if (quick) {
                var frame by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(450)
                        frame = !frame
                    }
                }
                Image(
                    painter = rDragonPainter(if (frame) R.drawable.r_mst_hysteric else R.drawable.r_mst_kiki),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                )
            } else if (sleepOn) {
                // R (step 4): sleepy dragon: night cap -> tea -> blanket -> sleep, the longer the owner stays on this screen; his words go to the strip above
                AndroidView(factory = { ctx -> eu.kanade.tachiyomi.ui.main.RChapterSleepView(ctx).apply { sizeDp = 64; onSay = { say = it } } })
            } else if (floatOn) {
                // text is after the dragon in the row: it points toward it (right in LTR, left in RTL)
                val textOnRight = LocalLayoutDirection.current == LayoutDirection.Ltr
                AndroidView(
                    factory = { ctx ->
                        RFloatDragonView(ctx).apply {
                            sizeDp = 64
                            pointing = true
                            hammer = runCatching { Injekt.get<PreferencesHelper>().rHammerMode().get() }.getOrDefault(false)
                        }
                    },
                    update = { it.pointRight = textOnRight },
                )
            } else {
                Image(
                    painter = rDragonPainter(R.drawable.r_mascot_happy),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                )
            }
            RDragonItemOverlay(
                rPrefs, rTick, rMenu, backpackOn, rTurn,
                onTurn = { rTurn = it },
                onTap = {
                    // only the BACK view opens the bag (flap open + sound + the bubble)
                    if (!backpackOn) {
                        rMenu = !rMenu
                    } else if (kotlin.math.abs(rTurn) >= 1f) {
                        rBagOpen = true
                        eu.kanade.tachiyomi.util.RBagSound.open(ctx)
                        rMenu = true
                    }
                },
                onChanged = { rTick++ },
                onDismiss = {
                    if (rBagOpen) eu.kanade.tachiyomi.util.RBagSound.close(ctx)
                    rBagOpen = false
                    rMenu = false
                },
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = "قعدت ${formatReadTime(millis)} في الفصل ده",
                style = MaterialTheme.typography.bodyLarge,
            )
            // R (owner 1 Dec): combo text is WRITTEN here beside the dragon (his bubble only holds his own words); kept to the same card size
            RComboLines()
        }
        RComboBadges()
    }
    }
}

private fun fmtClock(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
}

/** A dragon frame with the equipped shop accessories drawn on it (see RAccessories). */
@Composable
private fun rDragonPainter(id: Int): androidx.compose.ui.graphics.painter.Painter {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val worn = remember { Injekt.get<PreferencesHelper>() }.rShopCobra().get()
    val bmp = remember(id, worn) { eu.kanade.tachiyomi.util.RAccessories.decode(ctx, id) }
    return if (bmp != null) androidx.compose.ui.graphics.painter.BitmapPainter(bmp.asImageBitmap()) else painterResource(id)
}

/** Two short lines under the read time: the XP of this chapter and the combo. Everything else lives in the small badges. */
@Composable
private fun RComboLines() {
    val xp = eu.kanade.tachiyomi.util.RXp
    // the XP of the chapter arrives a moment AFTER the card is composed (the chapter is marked read asynchronously) and RXp.lastGain is a plain var,
    // so poll it: without this the card stays on the old value (0) and the "+XP" lines never show (owner 1 Dec)
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(400)
            tick++
        }
    }
    @Suppress("UNUSED_VARIABLE") val t = tick
    val gain = xp.lastGain
    if (gain <= 0) return
    val ctxC = androidx.compose.ui.platform.LocalContext.current
    val combo = maxOf(xp.lastCombo, xp.persistedCombo(ctxC))
    Text(
        text = "+${eu.kanade.tachiyomi.util.RDragonLevel.compact(gain)} XP",
        style = MaterialTheme.typography.bodyMedium,
        color = androidx.compose.ui.graphics.Color(0xFF8BC34A),
    )
    if (combo >= 2) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painter = painterResource(R.drawable.r_cb_combo), contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            val plural = if (combo in 3..10) "فصول" else "فصل"
            Text(
                text = "كومبو ×${eu.kanade.tachiyomi.util.RDragonLevel.compact(xp.currentMultiplier(ctxC, combo).toLong())} · $combo $plural",
                style = MaterialTheme.typography.bodySmall,
                color = androidx.compose.ui.graphics.Color(0xFFFF9800),
            )
        }
    }
}

/**
 * Effect markers ON the dragon + the tap menu (owner 1 Dec): a switched-on combo protection shows a small shield at his side, an active
 * XP booster shows the lightning coin above him. Tapping him opens a small bubble with what was bought in the shop; tap an item to switch it on.
 */
@Composable
private fun BoxScope.RDragonItemOverlay(
    prefs: PreferencesHelper,
    tick: Int,
    menu: Boolean,
    backpackOn: Boolean,
    turn: Float,
    onTurn: (Float) -> Unit,
    onTap: () -> Unit,
    onChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    @Suppress("UNUSED_VARIABLE") val t = tick
    val shields = prefs.rComboShields().get()
    val armed = prefs.rShieldArmed().get() && shields > 0
    val boostStock = prefs.rBoostStock().get()
    val boostLeft = prefs.rBoostUntil().get() - now
    val boostOn = boostLeft > 0
    // transparent layer over the dragon that takes the tap
    val density = androidx.compose.ui.platform.LocalDensity.current
    val dragPx = with(density) { 90.dp.toPx() }
    var live by remember { mutableStateOf(turn) }
    live = turn
    val turnNow = androidx.compose.runtime.rememberUpdatedState(turn)
    val tapNow = androidx.compose.runtime.rememberUpdatedState(onTap)
    Box(
        modifier = Modifier
            .matchParentSize()
            .pointerInput(backpackOn) { detectTapGestures(onTap = {
                    val tv = turnNow.value
                    // no backpack: a tap opens the bubble; with it: a tap on the front turns him, a tap on the back opens the bag
                    if (!backpackOn || tv.absoluteValue >= 1f) tapNow.value() else onTurn(if (tv == 0f) 1f else 0f)
                }) }
            .pointerInput(backpackOn) {
                if (backpackOn) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dx ->
                            change.consume()
                            live = (live + dx / dragPx).coerceIn(-1f, 1f)
                            onTurn(live)
                        },
                        onDragEnd = { onTurn(if (live.absoluteValue > 0.5f) live.sign else 0f) },
                        onDragCancel = { onTurn(if (live.absoluteValue > 0.5f) live.sign else 0f) },
                    )
                }
            },
    )
    if (menu) {
        androidx.compose.ui.window.Popup(
            alignment = Alignment.TopCenter,
            offset = androidx.compose.ui.unit.IntOffset(0, -140),
            onDismissRequest = onDismiss,
        ) {
            androidx.compose.material3.Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp), color = androidx.compose.ui.graphics.Color.White, shadowElevation = 4.dp) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (shields <= 0 && boostStock <= 0 && !boostOn) {
                        Text(text = "مفيش حاجة في الشنطة، اشتري من الشوب", color = androidx.compose.ui.graphics.Color(0xFF222222), fontSize = 12.sp)
                    }
                    if (shields > 0) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                if (eu.kanade.tachiyomi.util.RShop.armShield(prefs)) onChanged()
                                onDismiss()
                            }.padding(horizontal = 6.dp),
                        ) {
                            Image(painter = painterResource(R.drawable.r_cb_shield_on), contentDescription = null, modifier = Modifier.size(34.dp))
                            Text(text = if (armed) "شغّالة" else "×$shields", fontSize = 11.sp, color = androidx.compose.ui.graphics.Color(0xFF1565C0))
                        }
                    }
                    if (boostStock > 0 || boostOn) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                if (eu.kanade.tachiyomi.util.RShop.activateBoost(prefs)) onChanged()
                                onDismiss()
                            }.padding(horizontal = 6.dp),
                        ) {
                            Image(painter = painterResource(R.drawable.r_cb_boost), contentDescription = null, modifier = Modifier.size(34.dp))
                            // the time left shows only here, when the coin is looked at
                            Text(
                                text = (if (boostOn) fmtClock(boostLeft) else "") + (if (boostStock > 0) (if (boostOn) " · " else "") + "×$boostStock" else ""),
                                fontSize = 11.sp,
                                color = androidx.compose.ui.graphics.Color(0xFFB8860B),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** End of the card: a tiny bubble with an arrow counting down the combo time while a protection is on; a green "+XP" = what the booster added. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.RComboBadges() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { Injekt.get<PreferencesHelper>() }
    val xp = eu.kanade.tachiyomi.util.RXp
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val armed = prefs.rShieldArmed().get() && prefs.rComboShields().get() > 0
    val showShield = xp.lastGain > 0 && xp.lastCombo >= 2 && (armed || xp.lastShieldUsed)
    val showPlus = xp.lastBoosted && xp.lastGain > 0
    // owner 2 Dec: the booster/protection markers live HERE (a small column at the side), never on top of the dragon
    val boostOn = prefs.rBoostUntil().get() > now
    if (!showShield && !showPlus && !boostOn) return
    Spacer(Modifier.width(10.dp))
    // owner 1 Dec: the two badges sit at the BOTTOM-END corner of the card
    Column(modifier = Modifier.align(Alignment.Bottom), horizontalAlignment = Alignment.CenterHorizontally) {
        if (showShield) {
            val left = remember(now) { xp.comboRemainingMs(ctx) }
            // owner 2 Dec: the shield was too small and its bubble text was cut to one letter (the column is only as wide as the icon): the bubble
            // may overflow sideways (unbounded) and a tap on the shield explains it in words for a few seconds
            var explain by remember { mutableStateOf(0L) }
            val showExplain = now < explain
            androidx.compose.material3.Surface(
                modifier = Modifier.wrapContentWidth(Alignment.CenterHorizontally, unbounded = true),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                color = androidx.compose.ui.graphics.Color.White,
            ) {
                Text(
                    text = if (showExplain) {
                        if (xp.lastShieldUsed) "الدرع اتستخدم وأنقذ الكومبو" else "الدرع بيحمي الكومبو لو وقفت قراية.. متبقي ${fmtClock(left)}"
                    } else {
                        fmtClock(left)
                    },
                    color = androidx.compose.ui.graphics.Color(0xFF222222),
                    fontSize = 11.sp,
                    maxLines = 2,
                    modifier = Modifier.widthIn(max = 200.dp).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            androidx.compose.foundation.Canvas(modifier = Modifier.size(width = 10.dp, height = 5.dp)) {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width / 2f, size.height)
                    close()
                }
                drawPath(path, androidx.compose.ui.graphics.Color.White)
            }
            Image(
                painter = painterResource(if (xp.lastShieldUsed) R.drawable.r_cb_shield_used else R.drawable.r_cb_shield_on),
                contentDescription = null,
                modifier = Modifier.size(34.dp).clickable { explain = System.currentTimeMillis() + 5000L },
            )
        }
        if (boostOn) {
            Image(painter = painterResource(R.drawable.r_cb_boost), contentDescription = null, modifier = Modifier.size(30.dp))
        }
        if (showPlus) {
            Text(
                text = "+${eu.kanade.tachiyomi.util.RDragonLevel.compact(xp.lastComboPart)} ⚡",
                fontSize = 10.sp,
                color = androidx.compose.ui.graphics.Color(0xFF8BC34A),
                maxLines = 1,
            )
        }
    }
}

private fun formatReadTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return when {
        hours > 0 -> if (minutes > 0) "$hours ساعة و$minutes دقيقة" else "$hours ساعة"
        minutes > 0 -> "$minutes دقيقة"
        else -> "$seconds ثانية"
    }
}
private const val DOWNLOADED_ICON_ID = "downloaded"
private const val ONLINE_ICON_ID = "online"
