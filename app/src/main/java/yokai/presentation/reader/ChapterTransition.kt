package yokai.presentation.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
        if (cheer) {
            var frame by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay(450)
                    frame = !frame
                }
            }
            Image(
                painter = painterResource(if (frame) R.drawable.r_mst_party else R.drawable.r_mst_cheer),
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
                painter = painterResource(if (frame) R.drawable.r_mst_hysteric else R.drawable.r_mst_kiki),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
        } else if (sleepOn) {
            // R (step 4): sleepy dragon: night cap -> tea -> blanket -> sleep, the longer the owner stays on this screen
            var say by remember { mutableStateOf<String?>(null) }
            // the bubble lives in its own reserved strip above the dragon (an offset bubble was clipped by the card)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.height(30.dp), contentAlignment = Alignment.BottomCenter) {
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
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                AndroidView(factory = { ctx -> eu.kanade.tachiyomi.ui.main.RChapterSleepView(ctx).apply { sizeDp = 64; onSay = { say = it } } })
            }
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
                painter = painterResource(R.drawable.r_mascot_happy),
                contentDescription = null,
                modifier = Modifier.size(64.dp),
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

private fun fmtClock(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
}

/** Two short lines under the read time: the XP of this chapter and the combo. Everything else lives in the small badges. */
@Composable
private fun RComboLines() {
    val xp = eu.kanade.tachiyomi.util.RXp
    val gain = xp.lastGain
    if (gain <= 0) return
    val combo = xp.lastCombo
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
                text = "كومبو ×${eu.kanade.tachiyomi.util.RDragonLevel.compact(xp.multiplier(combo).toLong())} · $combo $plural",
                style = MaterialTheme.typography.bodySmall,
                color = androidx.compose.ui.graphics.Color(0xFFFF9800),
            )
        }
    }
}

/**
 * Small badges at the end of the card (owner 1 Dec): combo-protection shield with a tiny bubble above it counting down the time left
 * before the combo breaks, and under it the XP booster coin. The booster time shows ONLY when the coin is tapped; while the booster
 * works a green "+XP" (what it added) sits under the coin.
 */
@Composable
private fun RComboBadges() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { Injekt.get<PreferencesHelper>() }
    val xp = eu.kanade.tachiyomi.util.RXp
    val combo = xp.lastCombo
    val shields = runCatching { prefs.rComboShields().get() }.getOrDefault(0)
    val showShield = xp.lastGain > 0 && combo >= 2 && (shields > 0 || xp.lastShieldUsed)
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val boostLeft = runCatching { prefs.rBoostUntil().get() - now }.getOrDefault(0L)
    val boostOn = boostLeft > 0
    if (!showShield && !boostOn) return
    var showTime by remember { mutableStateOf(false) }
    LaunchedEffect(showTime) {
        if (showTime) {
            delay(4000)
            showTime = false
        }
    }
    Spacer(Modifier.width(10.dp))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (showShield) {
            val left = remember(now) { xp.comboRemainingMs(ctx) }
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                color = androidx.compose.ui.graphics.Color.White,
            ) {
                Text(
                    text = if (xp.lastShieldUsed && left > 25 * 60_000L) "×$shields" else fmtClock(left),
                    color = androidx.compose.ui.graphics.Color(0xFF222222),
                    fontSize = 9.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            androidx.compose.foundation.Canvas(modifier = Modifier.size(width = 8.dp, height = 4.dp)) {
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
                modifier = Modifier.size(28.dp),
            )
        }
        if (boostOn) {
            if (showShield) Spacer(Modifier.height(4.dp))
            Image(
                painter = painterResource(R.drawable.r_cb_boost),
                contentDescription = null,
                modifier = Modifier
                    .size(26.dp)
                    .clickable { showTime = !showTime },
            )
            if (showTime) {
                Text(text = fmtClock(boostLeft), fontSize = 10.sp, color = androidx.compose.ui.graphics.Color(0xFFFFC107), maxLines = 1)
            } else if (xp.lastBoosted && xp.lastGain > 0) {
                Text(
                    text = "+${eu.kanade.tachiyomi.util.RDragonLevel.compact(xp.lastComboPart)}",
                    fontSize = 10.sp,
                    color = androidx.compose.ui.graphics.Color(0xFF8BC34A),
                    maxLines = 1,
                )
            }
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
