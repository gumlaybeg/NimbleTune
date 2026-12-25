package com.gumlaybeg.nimbletune.ui.screens

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalDatabase
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.LyricsAnimationStyle
import com.gumlaybeg.nimbletune.constants.LyricsAnimationStyleKey
import com.gumlaybeg.nimbletune.constants.LyricsFont
import com.gumlaybeg.nimbletune.constants.LyricsFontKey
import com.gumlaybeg.nimbletune.db.entities.LyricsEntity
import com.gumlaybeg.nimbletune.extensions.togglePlayPause
import com.gumlaybeg.nimbletune.lyrics.LyricsUtils
import com.gumlaybeg.nimbletune.models.MediaMetadata
import com.gumlaybeg.nimbletune.ui.component.MetroLyricsLine
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelGroupedSection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelSegmentedControl
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.screens.settings.LyricsPosition
import com.gumlaybeg.nimbletune.utils.rememberEnumPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

private enum class TimingStudioMode {
    EDIT,
    LINE,
    WORD,
    PREVIEW,
}

private enum class TimingPreviewStyle(val label: String, val animationStyle: LyricsAnimationStyle?) {
    APPLE("Apple Music", LyricsAnimationStyle.APPLE),
    METRO("MetroLyrics", LyricsAnimationStyle.METRO_LYRICS),
    KARAOKE("Karaoke", LyricsAnimationStyle.KARAOKE),
    RAW("Raw LRC", null),
}

@Immutable
private data class TimingWord(
    val text: String,
    val startMs: Long? = null,
)

@Immutable
private data class TimingLine(
    val id: Int,
    val words: List<TimingWord>,
    val lineStartMs: Long? = null,
    val isBackground: Boolean = false,
) {
    val plainText: String get() = words.joinToString(" ") { it.text }
}

private data class StampHistoryEntry(
    val lineIndex: Int,
    val wordIndex: Int?,
    val previousLineStartMs: Long?,
    val previousWordStartMs: Long?,
)

private val LRC_TAG_STRIP = Regex("\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?]")
private val ELRC_WORD_STRIP = Regex("<\\d{1,2}:\\d{2}(?:[.:]\\d{1,3})?>")
private val EXISTING_LINE_TAG = Regex("^\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?](.*)$")
private val EXISTING_WORD_TAG = Regex("<(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?>([^<]*)")
private val TRAILING_PARENS_BG = Regex("^(.*?)\\s+(\\([^()]{1,}\\)|\\[[^\\[\\]]{1,}])[.,!?…]*\\s*$")
private val PURE_PARENS_BG = Regex("^\\s*(?:\\([^()]+\\)|\\[[^\\[\\]]+])[.,!?…]*\\s*$")

private fun parseMs(minStr: String, secStr: String, fracStr: String): Long {
    val min = minStr.toLongOrNull() ?: 0L
    val sec = secStr.toLongOrNull() ?: 0L
    val ms = when (fracStr.length) {
        0 -> 0L
        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
        else -> fracStr.take(3).toLongOrNull() ?: 0L
    }
    return min * 60_000L + sec * 1_000L + ms
}

private fun formatTimestampMs(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val minutes = clamped / 60_000L
    val seconds = (clamped % 60_000L) / 1_000L
    val millis = clamped % 1_000L
    return String.format(Locale.US, "%02d:%02d.%03d", minutes, seconds, millis)
}

private fun parseInitialTimingLines(raw: String): List<TimingLine> {
    var nextId = 0
    return raw.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("[offset:", ignoreCase = true) }
        .mapNotNull { line ->
            val match = EXISTING_LINE_TAG.find(line)
            if (match != null) {
                val lineMs = parseMs(match.groupValues[1], match.groupValues[2], match.groupValues[3])
                var body = match.groupValues[4].trim()
                val isBg = body.contains("{bg}")
                if (isBg) body = body.replace("{bg}", "").trim()

                val wordMatches = EXISTING_WORD_TAG.findAll(body).toList()
                val words = if (wordMatches.isNotEmpty()) {
                    wordMatches.mapNotNull { wm ->
                        val wText = wm.groupValues[4].trim()
                        if (wText.isEmpty()) null
                        else TimingWord(
                            text = wText,
                            startMs = parseMs(wm.groupValues[1], wm.groupValues[2], wm.groupValues[3])
                        )
                    }
                } else {
                    body.split(Regex("\\s+")).filter { it.isNotBlank() }.map { TimingWord(text = it, startMs = null) }
                }

                if (words.isEmpty()) null
                else TimingLine(
                    id = nextId++,
                    words = words,
                    lineStartMs = lineMs,
                    isBackground = isBg,
                )
            } else {
                var body = line.replace(LRC_TAG_STRIP, "").replace(ELRC_WORD_STRIP, "").trim()
                val isBg = body.contains("{bg}") || PURE_PARENS_BG.matches(body)
                if (body.contains("{bg}")) body = body.replace("{bg}", "").trim()
                val words = body.split(Regex("\\s+")).filter { it.isNotBlank() }.map { TimingWord(text = it, startMs = null) }
                if (words.isEmpty()) null
                else TimingLine(
                    id = nextId++,
                    words = words,
                    lineStartMs = null,
                    isBackground = isBg,
                )
            }
        }
}

private fun formatLinesToEnhancedLrc(lines: List<TimingLine>): String {
    return lines.joinToString("\n") { line ->
        val baseTime: Long = line.lineStartMs
            ?: line.words.firstNotNullOfOrNull { it.startMs }
            ?: return@joinToString "${if (line.isBackground) "{bg}" else ""}${line.plainText}"
        val bgTag = if (line.isBackground) "{bg}" else ""
        val hasWordTimes = line.words.any { it.startMs != null }
        if (hasWordTimes) {
            var fallbackMs: Long = baseTime
            val wordBody = line.words.joinToString(" ") { w ->
                val rawTs: Long = w.startMs ?: fallbackMs
                val ts = rawTs.coerceAtLeast(0L)
                fallbackMs = ts + 250L
                "<${formatTimestampMs(ts)}>${w.text}"
            }
            "[${formatTimestampMs(baseTime)}]$bgTag$wordBody"
        } else {
            "[${formatTimestampMs(baseTime)}]$bgTag${line.plainText}"
        }
    }
}

@Composable
fun LyricsTimingDialog(
    mediaMetadata: MediaMetadata,
    initialLyrics: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        )
    ) {
        LyricsTimingScreen(
            mediaMetadata = mediaMetadata,
            initialLyrics = initialLyrics,
            onDismiss = onDismiss,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LyricsTimingScreen(
    mediaMetadata: MediaMetadata,
    initialLyrics: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val colors = FresnelTheme.colors

    val userAnimationStyle by rememberEnumPreference(LyricsAnimationStyleKey, defaultValue = LyricsAnimationStyle.APPLE)
    val userLyricsFont by rememberEnumPreference(LyricsFontKey, defaultValue = LyricsFont.INTER)

    val isPlaying by (playerConnection?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) })
    val playerDuration by remember {
        mutableLongStateOf(playerConnection?.player?.duration?.takeIf { it > 0L } ?: (mediaMetadata.duration * 1000L).coerceAtLeast(1L))
    }

    var mode by remember { mutableStateOf(if (initialLyrics.isBlank()) TimingStudioMode.EDIT else TimingStudioMode.WORD) }
    var previewStyle by remember(userAnimationStyle) {
        mutableStateOf(
            when (userAnimationStyle) {
                LyricsAnimationStyle.METRO_LYRICS -> TimingPreviewStyle.METRO
                LyricsAnimationStyle.KARAOKE -> TimingPreviewStyle.KARAOKE
                else -> TimingPreviewStyle.APPLE
            }
        )
    }
    var rawTextDraft by remember(initialLyrics) {
        mutableStateOf(
            initialLyrics.lines().joinToString("\n") { line ->
                line.replace(LRC_TAG_STRIP, "")
                    .replace(ELRC_WORD_STRIP, "")
                    .trim()
            }.trim()
        )
    }

    val lines = remember {
        mutableStateListOf<TimingLine>().apply {
            addAll(parseInitialTimingLines(initialLyrics))
        }
    }
    var nextLineId by remember { mutableIntStateOf(lines.size + 1) }

    var activeLineIndex by remember { mutableIntStateOf(0) }
    var activeWordIndex by remember { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var positionMs by remember { mutableLongStateOf(playerConnection?.player?.currentPosition?.coerceAtLeast(0L) ?: 0L) }
    var sliderDragging by remember { mutableStateOf(false) }
    var sliderPositionMs by remember { mutableLongStateOf(0L) }
    val stampHistory = remember { mutableStateListOf<StampHistoryEntry>() }
    val listState = rememberLazyListState()

    // Track live position smoothly for accurate millisecond stamping
    LaunchedEffect(playerConnection, isPlaying) {
        while (isActive) {
            if (playerConnection != null) {
                val p = playerConnection.player.currentPosition.coerceAtLeast(0L)
                if (!sliderDragging) {
                    positionMs = p
                }
            }
            if (isPlaying) withFrameNanos { } else delay(80L)
        }
    }

    // Always restore default 1.0x playback speed when leaving the studio
    DisposableEffect(playerConnection) {
        onDispose {
            runCatching { playerConnection?.player?.setPlaybackSpeed(1.0f) }
        }
    }

    val previewListState = rememberLazyListState()

    fun syncDraftFromLines() {
        rawTextDraft = lines.joinToString("\n") { line ->
            val prefix = if (line.isBackground) "{bg}" else ""
            "$prefix${line.plainText}"
        }
    }

    fun applyDraftToLines() {
        val existingByText = lines.groupBy { it.plainText }
        val parsed = rawTextDraft.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { text ->
                val hasBg = text.contains("{bg}") || PURE_PARENS_BG.matches(text)
                val cleanText = text.replace("{bg}", "").trim()
                val existingMatch = existingByText[cleanText]?.firstOrNull()
                val tokens = cleanText.split(Regex("\\s+")).filter { it.isNotBlank() }
                val words = if (existingMatch != null && existingMatch.words.map { it.text } == tokens) {
                    // keep word timestamps intact when the user didn't actually touch the words
                    existingMatch.words
                } else {
                    tokens.map { wordText -> TimingWord(text = wordText, startMs = null) }
                }
                TimingLine(
                    id = nextLineId++,
                    words = words,
                    lineStartMs = existingMatch?.lineStartMs,
                    isBackground = if (hasBg) true else existingMatch?.isBackground ?: false,
                )
            }
            .filter { it.words.isNotEmpty() }
        lines.clear()
        lines.addAll(parsed)
        activeLineIndex = activeLineIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
        activeWordIndex = 0
        stampHistory.clear()
    }

    fun autoTagBackgroundLines() {
        var taggedCount = 0
        if (mode == TimingStudioMode.EDIT) {
            val out = mutableListOf<String>()
            rawTextDraft.lines().forEach { rawLine ->
                val t = rawLine.trim()
                if (t.isEmpty()) {
                    out += ""
                    return@forEach
                }
                if (t.contains("{bg}")) {
                    out += t
                    return@forEach
                }
                if (PURE_PARENS_BG.matches(t)) {
                    out += "{bg}$t"
                    taggedCount++
                    return@forEach
                }
                val trailingMatch = TRAILING_PARENS_BG.find(t)
                if (trailingMatch != null) {
                    val leadText = trailingMatch.groupValues[1].trim()
                    val bgText = trailingMatch.groupValues[2].trim()
                    if (leadText.isNotEmpty() && bgText.isNotEmpty()) {
                        out += leadText
                        out += "{bg}$bgText"
                        taggedCount++
                        return@forEach
                    }
                }
                out += t
            }
            rawTextDraft = out.joinToString("\n")
            applyDraftToLines()
        } else {
            val rebuilt = mutableListOf<TimingLine>()
            lines.forEach { line ->
                if (line.isBackground) {
                    rebuilt += line
                    return@forEach
                }
                val plain = line.plainText
                if (PURE_PARENS_BG.matches(plain)) {
                    rebuilt += line.copy(isBackground = true)
                    taggedCount++
                    return@forEach
                }
                val trailingMatch = TRAILING_PARENS_BG.find(plain)
                if (trailingMatch != null) {
                    val leadText = trailingMatch.groupValues[1].trim()
                    val bgText = trailingMatch.groupValues[2].trim()
                    val leadTokens = leadText.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val bgTokens = bgText.split(Regex("\\s+")).filter { it.isNotBlank() }
                    if (leadTokens.isNotEmpty() && bgTokens.isNotEmpty()) {
                        val leadWords = leadTokens.mapIndexed { i, tok ->
                            line.words.getOrNull(i)?.takeIf { it.text == tok } ?: TimingWord(tok)
                        }
                        val bgWords = bgTokens.mapIndexed { i, tok ->
                            line.words.getOrNull(leadTokens.size + i)?.takeIf { it.text == tok } ?: TimingWord(tok)
                        }
                        rebuilt += line.copy(words = leadWords, isBackground = false)
                        rebuilt += TimingLine(
                            id = nextLineId++,
                            words = bgWords,
                            lineStartMs = bgWords.firstNotNullOfOrNull { it.startMs },
                            isBackground = true,
                        )
                        taggedCount++
                        return@forEach
                    }
                }
                rebuilt += line
            }
            if (taggedCount > 0) {
                lines.clear()
                lines.addAll(rebuilt)
                activeLineIndex = activeLineIndex.coerceIn(0, (lines.size - 1).coerceAtLeast(0))
                activeWordIndex = 0
                syncDraftFromLines()
            }
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val msg = if (taggedCount > 0) {
            "Tagged $taggedCount background ${if (taggedCount == 1) "line" else "lines"}"
        } else {
            "No background vocals found"
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    fun stampNextLine() {
        if (lines.isEmpty() || activeLineIndex !in lines.indices) return
        val nowMs = (playerConnection?.player?.currentPosition ?: positionMs).coerceAtLeast(0L)
        val line = lines[activeLineIndex]
        stampHistory.add(
            StampHistoryEntry(
                lineIndex = activeLineIndex,
                wordIndex = null,
                previousLineStartMs = line.lineStartMs,
                previousWordStartMs = line.words.firstOrNull()?.startMs,
            )
        )
        lines[activeLineIndex] = line.copy(lineStartMs = nowMs)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (activeLineIndex < lines.lastIndex) {
            activeLineIndex++
            activeWordIndex = 0
        }
    }

    fun stampNextWord() {
        if (lines.isEmpty() || activeLineIndex !in lines.indices) return
        val nowMs = (playerConnection?.player?.currentPosition ?: positionMs).coerceAtLeast(0L)
        val line = lines[activeLineIndex]
        val wIdx = activeWordIndex.coerceIn(0, line.words.lastIndex)
        val prevWord = line.words[wIdx]
        stampHistory.add(
            StampHistoryEntry(
                lineIndex = activeLineIndex,
                wordIndex = wIdx,
                previousLineStartMs = line.lineStartMs,
                previousWordStartMs = prevWord.startMs,
            )
        )
        val updatedWords = line.words.toMutableList().apply {
            this[wIdx] = prevWord.copy(startMs = nowMs)
        }
        val updatedLineStart = if (wIdx == 0 || line.lineStartMs == null) nowMs else line.lineStartMs
        lines[activeLineIndex] = line.copy(lineStartMs = updatedLineStart, words = updatedWords)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        if (wIdx < line.words.lastIndex) {
            activeWordIndex = wIdx + 1
        } else if (activeLineIndex < lines.lastIndex) {
            activeLineIndex++
            activeWordIndex = 0
        }
    }

    fun undoLastStamp() {
        val last = stampHistory.removeLastOrNull() ?: return
        if (last.lineIndex !in lines.indices) return
        val line = lines[last.lineIndex]
        if (last.wordIndex == null) {
            lines[last.lineIndex] = line.copy(lineStartMs = last.previousLineStartMs)
            activeLineIndex = last.lineIndex
            activeWordIndex = 0
        } else {
            val wIdx = last.wordIndex.coerceIn(0, line.words.lastIndex)
            val updatedWords = line.words.toMutableList().apply {
                this[wIdx] = this[wIdx].copy(startMs = last.previousWordStartMs)
            }
            lines[last.lineIndex] = line.copy(lineStartMs = last.previousLineStartMs, words = updatedWords)
            activeLineIndex = last.lineIndex
            activeWordIndex = wIdx
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun toggleBackground(index: Int) {
        if (index !in lines.indices) return
        val line = lines[index]
        lines[index] = line.copy(isBackground = !line.isBackground)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun splitParentheticalBg(index: Int) {
        if (index !in lines.indices) return
        val line = lines[index]
        val match = TRAILING_PARENS_BG.find(line.plainText) ?: return
        val leadText = match.groupValues[1].trim()
        val bgText = match.groupValues[2].trim()
        if (leadText.isBlank() || bgText.isBlank()) return
        val leadWords = leadText.split(Regex("\\s+")).filter { it.isNotBlank() }.mapIndexed { i, tok ->
            line.words.getOrNull(i)?.takeIf { it.text == tok } ?: TimingWord(tok)
        }
        val bgWords = bgText.split(Regex("\\s+")).filter { it.isNotBlank() }.mapIndexed { i, tok ->
            line.words.getOrNull(leadWords.size + i)?.takeIf { it.text == tok } ?: TimingWord(tok)
        }
        lines[index] = line.copy(words = leadWords, isBackground = false)
        lines.add(
            index + 1,
            TimingLine(
                id = nextLineId++,
                words = bgWords,
                lineStartMs = bgWords.firstNotNullOfOrNull { it.startMs },
                isBackground = true,
            )
        )
        syncDraftFromLines()
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun saveLyrics() {
        val output = formatLinesToEnhancedLrc(lines)
        if (output.isBlank()) return
        database.query {
            upsert(LyricsEntity(id = mediaMetadata.id, lyrics = output))
        }
        Toast.makeText(context, context.getString(R.string.lyrics_timing_saved), Toast.LENGTH_SHORT).show()
        onDismiss()
    }

    // Keep the currently targeted line scrolled cleanly into view
    LaunchedEffect(activeLineIndex, mode) {
        if ((mode == TimingStudioMode.LINE || mode == TimingStudioMode.WORD) &&
            lines.isNotEmpty() && activeLineIndex in lines.indices
        ) {
            listState.animateScrollToItem((activeLineIndex - 1).coerceAtLeast(0))
        }
    }

    val topPadding = WindowInsets.systemBars.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
    val bottomPadding = WindowInsets.systemBars.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
    val formattedPreview = remember(mode, lines.toList()) {
        if (mode == TimingStudioMode.PREVIEW) formatLinesToEnhancedLrc(lines) else ""
    }
    val parsedPreviewEntries = remember(formattedPreview) {
        if (formattedPreview.isNotBlank()) LyricsUtils.parseLyrics(formattedPreview) else emptyList()
    }
    val previewCurrentIdx = remember(parsedPreviewEntries, positionMs) {
        if (parsedPreviewEntries.isNotEmpty()) {
            LyricsUtils.findCurrentLineIndex(parsedPreviewEntries, positionMs)
        } else -1
    }
    val previewActiveIndices = remember(parsedPreviewEntries, positionMs) {
        if (parsedPreviewEntries.isNotEmpty()) {
            LyricsUtils.findActiveLineIndices(parsedPreviewEntries, positionMs)
        } else emptySet()
    }

    LaunchedEffect(mode, previewCurrentIdx) {
        if (mode == TimingStudioMode.PREVIEW && previewCurrentIdx >= 0 && previewStyle != TimingPreviewStyle.RAW) {
            previewListState.animateScrollToItem((previewCurrentIdx - 1).coerceAtLeast(0))
        }
    }

    val totalLinesCount = lines.size
    val timedLinesCount = lines.count { it.lineStartMs != null || it.words.any { w -> w.startMs != null } }
    val totalWordsCount = lines.sumOf { it.words.size }
    val timedWordsCount = lines.sumOf { l -> l.words.count { it.startMs != null } }

    val segmentItems = remember {
        listOf(
            TimingStudioMode.EDIT to "Edit",
            TimingStudioMode.LINE to "Line",
            TimingStudioMode.WORD to "Word",
            TimingStudioMode.PREVIEW to "Preview",
        )
    }

    Surface(
        color = colors.groupedBackground,
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTag("lyrics_timing_studio")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = topPadding + 10.dp, start = 16.dp, end = 16.dp, bottom = 10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.elevatedBackground, CircleShape)
                        .border(0.5.dp, colors.separator, CircleShape)
                        .clickable(onClick = onDismiss)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.solar_chevron_left),
                        contentDescription = null,
                        tint = colors.content,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    if (!mediaMetadata.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = mediaMetadata.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.5.dp, colors.separator, RoundedCornerShape(8.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lyrics_timing_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = colors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = mediaMetadata.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = colors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                FresnelButton(
                    onClick = ::saveLyrics,
                    enabled = lines.isNotEmpty(),
                    emphasis = FresnelEmphasis.Prominent,
                    modifier = Modifier.testTag("lyrics_timing_save_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.solar_check),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.lyrics_timing_save),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Mode segmented control
            FresnelSegmentedControl(
                items = segmentItems,
                selected = mode,
                onSelected = { newMode ->
                    if (mode == TimingStudioMode.EDIT && newMode != TimingStudioMode.EDIT) {
                        applyDraftToLines()
                    } else if (newMode == TimingStudioMode.EDIT && mode != TimingStudioMode.EDIT) {
                        syncDraftFromLines()
                    }
                    mode = newMode
                },
                height = 36.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            // Quick utility bar across Edit / Line / Word modes
            if (mode != TimingStudioMode.PREVIEW) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    CompactStudioChip(
                        label = stringResource(R.string.lyrics_timing_auto_bg),
                        iconRes = R.drawable.solar_magic_wand,
                        onClick = ::autoTagBackgroundLines,
                    )
                    CompactStudioChip(
                        label = stringResource(R.string.lyrics_timing_clear_times),
                        iconRes = R.drawable.solar_refresh,
                        onClick = {
                            for (i in lines.indices) {
                                val l = lines[i]
                                lines[i] = l.copy(
                                    lineStartMs = null,
                                    words = l.words.map { it.copy(startMs = null) }
                                )
                            }
                            activeLineIndex = 0
                            activeWordIndex = 0
                            stampHistory.clear()
                            Toast.makeText(context, "Cleared timestamps", Toast.LENGTH_SHORT).show()
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    if (totalLinesCount > 0) {
                        val badgeText = if (mode == TimingStudioMode.WORD) {
                            "$timedWordsCount/$totalWordsCount"
                        } else {
                            "$timedLinesCount/$totalLinesCount"
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.content.copy(alpha = 0.06f))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (
                                    (mode == TimingStudioMode.WORD && timedWordsCount == totalWordsCount && totalWordsCount > 0) ||
                                    (mode != TimingStudioMode.WORD && timedLinesCount == totalLinesCount)
                                ) colors.accent else colors.secondaryContent,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main mode content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (mode) {
                    TimingStudioMode.EDIT -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.elevatedBackground)
                                    .border(0.5.dp, colors.separator, RoundedCornerShape(18.dp))
                                    .padding(16.dp)
                            ) {
                                if (rawTextDraft.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.lyrics_timing_paste_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.tertiaryContent,
                                    )
                                }
                                BasicTextField(
                                    value = rawTextDraft,
                                    onValueChange = { rawTextDraft = it },
                                    textStyle = TextStyle(
                                        color = colors.content,
                                        fontSize = 15.5.sp,
                                        lineHeight = 25.sp,
                                    ),
                                    cursorBrush = SolidColor(colors.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 380.dp)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    TimingStudioMode.LINE, TimingStudioMode.WORD -> {
                        if (lines.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.lyrics_timing_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryContent,
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed(
                                    items = lines,
                                    key = { _, item -> item.id }
                                ) { idx, line ->
                                    val isActive = idx == activeLineIndex
                                    val cardColor by animateColorAsState(
                                        targetValue = if (isActive) {
                                            colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.11f)
                                        } else {
                                            colors.elevatedBackground
                                        },
                                        animationSpec = tween(180),
                                        label = "timingLineBg"
                                    )
                                    val canSplitBg = TRAILING_PARENS_BG.containsMatchIn(line.plainText)

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cardColor)
                                            .border(
                                                width = if (isActive) 1.dp else 0.5.dp,
                                                color = if (isActive) colors.accent else colors.separator,
                                                shape = RoundedCornerShape(14.dp),
                                            )
                                            .clickable {
                                                activeLineIndex = idx
                                                activeWordIndex = 0
                                                line.lineStartMs?.let { ts ->
                                                    playerConnection?.player?.seekTo(ts)
                                                    positionMs = ts
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = line.lineStartMs?.let { "[${formatTimestampMs(it)}]" } ?: "[--:--.---]",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontFeatureSettings = "tnum",
                                                    fontSize = 11.sp,
                                                ),
                                                color = if (line.lineStartMs != null) colors.accent else colors.tertiaryContent,
                                            )

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (canSplitBg) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(colors.content.copy(alpha = 0.08f))
                                                            .clickable { splitParentheticalBg(idx) }
                                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.lyrics_timing_split_bg),
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = colors.content,
                                                        )
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (line.isBackground) colors.accent
                                                            else colors.content.copy(alpha = 0.08f)
                                                        )
                                                        .clickable { toggleBackground(idx) }
                                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(
                                                            if (line.isBackground) R.string.lyrics_timing_bg
                                                            else R.string.lyrics_timing_lead
                                                        ),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (line.isBackground) Color.White else colors.secondaryContent,
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(6.dp))

                                        if (mode == TimingStudioMode.WORD) {
                                            // wrap every word cleanly instead of making people scroll sideways like animals
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                line.words.forEachIndexed { wIdx, word ->
                                                    val isTargetWord = isActive && wIdx == activeWordIndex
                                                    val isTimed = word.startMs != null
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(
                                                                when {
                                                                    isTargetWord -> colors.accent
                                                                    isTimed -> colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                                                                    else -> colors.content.copy(alpha = 0.06f)
                                                                }
                                                            )
                                                            .border(
                                                                width = if (isTargetWord) 1.dp else 0.dp,
                                                                color = if (isTargetWord) colors.accent else Color.Transparent,
                                                                shape = RoundedCornerShape(10.dp),
                                                            )
                                                            .clickable {
                                                                activeLineIndex = idx
                                                                activeWordIndex = wIdx
                                                                word.startMs?.let { ts ->
                                                                    playerConnection?.player?.seekTo(ts)
                                                                    positionMs = ts
                                                                }
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Text(
                                                                text = word.text,
                                                                fontSize = 14.sp,
                                                                fontWeight = if (isTargetWord) FontWeight.Bold else FontWeight.Medium,
                                                                fontStyle = if (line.isBackground) FontStyle.Italic else FontStyle.Normal,
                                                                color = when {
                                                                    isTargetWord -> Color.White
                                                                    isTimed -> colors.accent
                                                                    else -> colors.content
                                                                }
                                                            )
                                                            if (isTimed) {
                                                                Text(
                                                                    text = formatTimestampMs(word.startMs!!),
                                                                    style = TextStyle(
                                                                        fontSize = 9.sp,
                                                                        fontFamily = FontFamily.Monospace,
                                                                        fontFeatureSettings = "tnum",
                                                                    ),
                                                                    color = if (isTargetWord) Color.White.copy(alpha = 0.85f) else colors.secondaryContent,
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = line.plainText,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = if (line.isBackground) 14.sp else 16.sp,
                                                    fontStyle = if (line.isBackground) FontStyle.Italic else FontStyle.Normal,
                                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                                ),
                                                color = if (line.lineStartMs != null || isActive) colors.content else colors.secondaryContent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    TimingStudioMode.PREVIEW -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            // Preview style switcher + copy button
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TimingPreviewStyle.entries.forEach { style ->
                                    val isSelected = previewStyle == style
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) colors.accent
                                                else colors.elevatedBackground
                                            )
                                            .border(
                                                width = 0.5.dp,
                                                color = if (isSelected) colors.accent else colors.separator,
                                                shape = CircleShape,
                                            )
                                            .clickable { previewStyle = style }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = style.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else colors.content,
                                        )
                                    }
                                }
                                CompactStudioChip(
                                    label = stringResource(R.string.lyrics_timing_copy),
                                    iconRes = R.drawable.solar_copy,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(formattedPreview))
                                        Toast.makeText(context, context.getString(R.string.lyrics_timing_copied), Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            if (previewStyle == TimingPreviewStyle.RAW) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    FresnelGroupedSection {
                                        Text(
                                            text = formattedPreview.ifBlank { stringResource(R.string.lyrics_timing_empty) },
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                lineHeight = 19.sp,
                                            ),
                                            color = colors.content,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                }
                            } else {
                                // live synced stage mimicking the real player surface
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Color(0xFF141418))
                                ) {
                                    if (!mediaMetadata.thumbnailUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = mediaMetadata.thumbnailUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            alpha = 0.28f,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color(0xB80E0E12),
                                                        Color(0x9E0E0E12),
                                                        Color(0xD80E0E12),
                                                    )
                                                )
                                            )
                                    )

                                    if (parsedPreviewEntries.isEmpty()) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(24.dp)
                                        ) {
                                            Text(
                                                text = if (lines.isEmpty()) {
                                                    stringResource(R.string.lyrics_timing_empty)
                                                } else {
                                                    "Stamp a line or word first to see the live ${previewStyle.label} preview."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.72f),
                                            )
                                        }
                                    } else {
                                        val selectedAnim = previewStyle.animationStyle ?: LyricsAnimationStyle.APPLE
                                        LazyColumn(
                                            state = previewListState,
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
                                            verticalArrangement = Arrangement.spacedBy(16.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            itemsIndexed(
                                                items = parsedPreviewEntries,
                                                key = { index, item -> "${item.time}_$index" }
                                            ) { idx, entry ->
                                                val nextEntryTime = parsedPreviewEntries.getOrNull(idx + 1)?.time
                                                val isActive = idx in previewActiveIndices || idx == previewCurrentIdx
                                                val distance = kotlin.math.abs(idx - previewCurrentIdx.coerceAtLeast(0))
                                                MetroLyricsLine(
                                                    entry = entry,
                                                    nextEntryTime = nextEntryTime,
                                                    playbackPositionProvider = { positionMs },
                                                    isSynced = true,
                                                    isActive = isActive,
                                                    distanceFromCurrent = distance,
                                                    lyricsTextPosition = LyricsPosition.LEFT,
                                                    textColor = Color.White,
                                                    showRomanized = false,
                                                    showTranslated = false,
                                                    onClick = {
                                                        playerConnection?.player?.seekTo(entry.time)
                                                        positionMs = entry.time
                                                    },
                                                    onLongClick = {},
                                                    isSelected = false,
                                                    isSelectionModeActive = false,
                                                    isAutoScrollActive = true,
                                                    expressiveAccent = Color.White,
                                                    bgVisible = true,
                                                    isLightBackground = false,
                                                    lyricsTextSize = 23f,
                                                    lyricsLineSpacing = 1.25f,
                                                    compactMode = false,
                                                    lyricsFont = userLyricsFont,
                                                    animationStyle = selectedAnim,
                                                    modifier = Modifier.fillMaxWidth(),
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

            // Bottom synced playback + tap-to-time dock
            Surface(
                color = colors.elevatedBackground,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.5.dp, colors.separator)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = bottomPadding + 12.dp)
                ) {
                    val displayedPos = if (sliderDragging) sliderPositionMs else positionMs
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatTimestampMs(displayedPos),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.accent,
                        )
                        Text(
                            text = formatTimestampMs(playerDuration),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum",
                            ),
                            color = colors.secondaryContent,
                        )
                    }

                    Slider(
                        value = displayedPos.coerceIn(0L, playerDuration).toFloat(),
                        valueRange = 0f..playerDuration.toFloat(),
                        onValueChange = {
                            sliderDragging = true
                            sliderPositionMs = it.toLong()
                        },
                        onValueChangeFinished = {
                            sliderDragging = false
                            positionMs = sliderPositionMs
                            playerConnection?.player?.seekTo(sliderPositionMs)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.content.copy(alpha = 0.14f),
                        ),
                        modifier = Modifier.height(28.dp)
                    )

                    // Playback transport + speed row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TransportIconCircle(
                                iconRes = R.drawable.solar_fast_rewind,
                                onClick = {
                                    val next = (positionMs - 2000L).coerceAtLeast(0L)
                                    positionMs = next
                                    playerConnection?.player?.seekTo(next)
                                }
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent, CircleShape)
                                    .clickable {
                                        playerConnection?.player?.togglePlayPause()
                                    }
                            ) {
                                Icon(
                                    painter = painterResource(if (isPlaying) R.drawable.solar_pause else R.drawable.solar_play),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            TransportIconCircle(
                                iconRes = R.drawable.solar_fast_forward,
                                onClick = {
                                    val next = (positionMs + 2000L).coerceAtMost(playerDuration)
                                    positionMs = next
                                    playerConnection?.player?.seekTo(next)
                                }
                            )
                        }

                        // Speed selector
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(0.5f, 0.75f, 1.0f).forEach { speed ->
                                val selected = playbackSpeed == speed
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) colors.accent else colors.content.copy(alpha = 0.08f))
                                        .clickable {
                                            playbackSpeed = speed
                                            playerConnection?.player?.setPlaybackSpeed(speed)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "${speed}x",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) Color.White else colors.secondaryContent,
                                    )
                                }
                            }
                        }
                    }

                    if (mode == TimingStudioMode.LINE || mode == TimingStudioMode.WORD) {
                        Spacer(Modifier.height(10.dp))
                        FresnelHairlineDivider(insetStart = 0.dp)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.content.copy(alpha = if (stampHistory.isNotEmpty()) 0.10f else 0.04f))
                                    .clickable(enabled = stampHistory.isNotEmpty(), onClick = ::undoLastStamp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.solar_replay),
                                    contentDescription = stringResource(R.string.lyrics_timing_undo),
                                    tint = if (stampHistory.isNotEmpty()) colors.content else colors.tertiaryContent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }

                            val targetLabel = if (lines.isNotEmpty() && activeLineIndex in lines.indices) {
                                val line = lines[activeLineIndex]
                                if (mode == TimingStudioMode.WORD) {
                                    val w = line.words.getOrNull(activeWordIndex)?.text ?: ""
                                    "${stringResource(R.string.lyrics_timing_stamp_word)}: \"$w\""
                                } else {
                                    stringResource(R.string.lyrics_timing_stamp_line)
                                }
                            } else {
                                stringResource(R.string.lyrics_timing_done)
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (lines.isNotEmpty()) colors.accent else colors.accent.copy(alpha = 0.35f))
                                    .clickable(enabled = lines.isNotEmpty()) {
                                        if (mode == TimingStudioMode.WORD) stampNextWord() else stampNextLine()
                                    }
                                    .testTag("lyrics_timing_stamp_button")
                            ) {
                                Text(
                                    text = targetLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportIconCircle(
    @androidx.annotation.DrawableRes iconRes: Int,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(colors.content.copy(alpha = 0.08f), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.content,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CompactStudioChip(
    label: String,
    @androidx.annotation.DrawableRes iconRes: Int,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.elevatedBackground, CircleShape)
            .border(0.5.dp, colors.separator, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.content,
        )
    }
}
