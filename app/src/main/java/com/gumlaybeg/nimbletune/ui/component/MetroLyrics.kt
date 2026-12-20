package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumlaybeg.nimbletune.constants.LyricsAnimationStyle
import com.gumlaybeg.nimbletune.constants.LyricsFont
import com.gumlaybeg.nimbletune.lyrics.LyricsEntry
import com.gumlaybeg.nimbletune.ui.screens.settings.LyricsPosition
import com.gumlaybeg.nimbletune.ui.theme.lyricsFontFamily
import com.gumlaybeg.nimbletune.ui.theme.sfProLetterSpacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

data class HyphenGroupWord(
    val pos: Int,
    val groupSize: Int,
    val isLast: Boolean,
    val groupStartMs: Long,
    val groupEndMs: Long,
)

private data class MetroWordTimestamp(
    val text: String,
    val startTime: Double,
    val endTime: Double,
    val hasTrailingSpace: Boolean,
)

private fun String.containsRtl(): Boolean {
    for (c in this) {
        val directionality = Character.getDirectionality(c).toInt()
        if (directionality == Character.DIRECTIONALITY_RIGHT_TO_LEFT.toInt() ||
            directionality == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC.toInt()
        ) {
            return true
        }
    }
    return false
}

private fun String.containsComplexScript(): Boolean {
    for (c in this) {
        val code = c.code
        if (code in 0x0900..0x0FFF ||
            code in 0x1000..0x109F ||
            code in 0x1780..0x17FF ||
            code in 0x0600..0x06FF ||
            code in 0x0750..0x077F ||
            code in 0x08A0..0x08FF ||
            code in 0xFB50..0xFDFF ||
            code in 0xFE70..0xFEFF
        ) {
            return true
        }
    }
    return false
}

private fun String.toGraphemeClusters(): List<String> {
    if (isEmpty()) return emptyList()
    val result = ArrayList<String>(length)
    val it = java.text.BreakIterator.getCharacterInstance()
    it.setText(this)
    var start = it.first()
    var end = it.next()
    while (end != java.text.BreakIterator.DONE) {
        result.add(substring(start, end))
        start = end
        end = it.next()
    }
    return result
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MetroLyricsLine(
    entry: LyricsEntry,
    nextEntryTime: Long?,
    playbackPositionProvider: () -> Long,
    lyricsOffset: Long = 0L,
    isSynced: Boolean,
    isActive: Boolean,
    distanceFromCurrent: Int,
    lyricsTextPosition: LyricsPosition,
    textColor: Color,
    showRomanized: Boolean,
    showTranslated: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean,
    isSelectionModeActive: Boolean,
    isAutoScrollActive: Boolean,
    expressiveAccent: Color,
    bgVisible: Boolean = true,
    isLightBackground: Boolean = false,
    romanizeAsMain: Boolean = false,
    lyricsTextSize: Float = 24f,
    lyricsLineSpacing: Float = 1.3f,
    compactMode: Boolean = false,
    lyricsFont: LyricsFont = LyricsFont.INTER,
    animationStyle: LyricsAnimationStyle = LyricsAnimationStyle.METRO_LYRICS,
    modifier: Modifier = Modifier,
) {
    val romanizedTextState by entry.romanizedTextFlow.collectAsState()
    val isRomanizedAvailable = romanizedTextState != null

    val mainTextRaw = if (showRomanized && romanizeAsMain && isRomanizedAvailable) romanizedTextState else entry.text
    val subTextRaw = if (showRomanized && romanizeAsMain && isRomanizedAvailable) entry.text else if (showRomanized) romanizedTextState else null

    val mainText = remember(mainTextRaw, entry.isBackground) {
        if (entry.isBackground) mainTextRaw?.removePrefix("(")?.removeSuffix(")") ?: "" else mainTextRaw ?: ""
    }
    val subText = remember(subTextRaw, entry.isBackground) {
        if (entry.isBackground) subTextRaw?.removePrefix("(")?.removeSuffix(")") else subTextRaw
    }

    val focusedAlpha = if (entry.isBackground) {
        0.55f
    } else if (isLightBackground) {
        0.52f
    } else {
        0.40f
    }
    val activeAlpha = 1f

    val targetAlpha = when {
        !isSynced || (isSelectionModeActive && isSelected) -> 1f
        entry.isBackground || isActive -> activeAlpha
        animationStyle == LyricsAnimationStyle.NONE -> {
            if (isLightBackground) 0.48f else 0.36f
        }
        animationStyle == LyricsAnimationStyle.FADE -> {
            if (isLightBackground) {
                when (distanceFromCurrent) {
                    0 -> 0.56f
                    1 -> 0.36f
                    2 -> 0.22f
                    else -> 0.14f
                }
            } else {
                when (distanceFromCurrent) {
                    0 -> 0.48f
                    1 -> 0.26f
                    2 -> 0.16f
                    else -> 0.10f
                }
            }
        }
        animationStyle == LyricsAnimationStyle.GLOW -> {
            if (isLightBackground) {
                when (distanceFromCurrent) {
                    0 -> 0.42f
                    1 -> 0.26f
                    else -> 0.18f
                }
            } else {
                when (distanceFromCurrent) {
                    0 -> 0.34f
                    1 -> 0.18f
                    else -> 0.11f
                }
            }
        }
        isAutoScrollActive && distanceFromCurrent >= 0 -> {
            if (isLightBackground) {
                when (distanceFromCurrent) {
                    0 -> focusedAlpha
                    1, 2 -> 0.42f
                    3 -> 0.34f
                    4 -> 0.28f
                    else -> 0.22f
                }
            } else {
                when (distanceFromCurrent) {
                    0 -> focusedAlpha
                    1, 2 -> 0.28f
                    3 -> 0.20f
                    4 -> 0.15f
                    else -> 0.11f
                }
            }
        }
        else -> if (isLightBackground) 0.45f else 0.32f
    }

    val animatedAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = when (animationStyle) {
            LyricsAnimationStyle.NONE -> snap()
            LyricsAnimationStyle.FADE -> tween(durationMillis = 680, easing = FastOutSlowInEasing)
            LyricsAnimationStyle.GLOW -> tween(durationMillis = 480, easing = FastOutSlowInEasing)
            LyricsAnimationStyle.SLIDE -> tween(durationMillis = 360, easing = FastOutSlowInEasing)
            else -> tween(durationMillis = 300)
        },
        label = "lineAlpha"
    )

    val lineScale by animateFloatAsState(
        targetValue = when {
            compactMode || animationStyle == LyricsAnimationStyle.NONE -> 1f
            animationStyle == LyricsAnimationStyle.APPLE && isActive && !entry.isBackground -> 1.035f
            animationStyle == LyricsAnimationStyle.GLOW && isActive && !entry.isBackground -> 1.045f
            animationStyle == LyricsAnimationStyle.SLIDE && isActive && !entry.isBackground -> 1.03f
            animationStyle == LyricsAnimationStyle.FADE && !isActive && !entry.isBackground -> 0.96f
            animationStyle == LyricsAnimationStyle.KARAOKE && isActive && !entry.isBackground -> 1.02f
            else -> 1f
        },
        animationSpec = when (animationStyle) {
            LyricsAnimationStyle.NONE -> snap()
            LyricsAnimationStyle.FADE -> tween(durationMillis = 680, easing = FastOutSlowInEasing)
            LyricsAnimationStyle.SLIDE -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            LyricsAnimationStyle.KARAOKE -> spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium)
            else -> spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "lineScale"
    )

    val slideOffsetX by animateFloatAsState(
        targetValue = when {
            compactMode || animationStyle != LyricsAnimationStyle.SLIDE || isActive -> 0f
            entry.agent == "v2" || lyricsTextPosition == LyricsPosition.RIGHT -> 38f
            lyricsTextPosition == LyricsPosition.CENTER -> 0f
            else -> -38f
        },
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "lineSlideOffsetX"
    )

    val slideOffsetY by animateFloatAsState(
        targetValue = when {
            compactMode || isActive || entry.isBackground -> 0f
            animationStyle == LyricsAnimationStyle.SLIDE -> (10f + (distanceFromCurrent.coerceIn(0, 4) * 3.5f))
            animationStyle == LyricsAnimationStyle.FADE -> 12f
            else -> 0f
        },
        animationSpec = when (animationStyle) {
            LyricsAnimationStyle.FADE -> tween(durationMillis = 680, easing = FastOutSlowInEasing)
            LyricsAnimationStyle.SLIDE -> spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            else -> snap()
        },
        label = "lineSlideOffsetY"
    )

    val metroTextSize = if (compactMode) lyricsTextSize.coerceIn(12f, 22f) else (lyricsTextSize * 1.45f).coerceIn(16f, 56f)
    val lineSpacingFactor = if (compactMode) 1.0f else lyricsLineSpacing.coerceIn(1.0f, 2.0f)

    val itemModifier = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(if (compactMode) 8.dp else 16.dp))
        .combinedClickable(
            enabled = true,
            onClick = onClick,
            onLongClick = onLongClick
        )
        .background(
            if (isSelected && isSelectionModeActive)
                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            else Color.Transparent
        )
        .padding(
            start = if (compactMode) 0.dp else 24.dp,
            end = if (compactMode) 0.dp else 24.dp,
            top = if (compactMode) 2.dp else if (entry.isBackground) 0.dp else (8 * lineSpacingFactor).dp,
            bottom = if (compactMode) 2.dp else if (entry.isBackground) 2.dp else (8 * lineSpacingFactor).dp
        )

    val agentAlignment = when {
        entry.isBackground -> Alignment.CenterHorizontally
        entry.agent == "v1" -> Alignment.Start
        entry.agent == "v2" -> Alignment.End
        entry.agent == "v1000" -> Alignment.CenterHorizontally
        else -> when (lyricsTextPosition) {
            LyricsPosition.LEFT -> Alignment.Start
            LyricsPosition.CENTER -> Alignment.CenterHorizontally
            LyricsPosition.RIGHT -> Alignment.End
        }
    }

    val agentTextAlign = when {
        entry.isBackground -> TextAlign.Center
        entry.agent == "v1" -> TextAlign.Left
        entry.agent == "v2" -> TextAlign.Right
        entry.agent == "v1000" -> TextAlign.Center
        else -> when (lyricsTextPosition) {
            LyricsPosition.LEFT -> TextAlign.Left
            LyricsPosition.CENTER -> TextAlign.Center
            LyricsPosition.RIGHT -> TextAlign.Right
        }
    }

    val fontFamily = remember(lyricsFont) { lyricsFontFamily(lyricsFont) }
    val effectiveMainSize = if (entry.isBackground) metroTextSize * 0.7f else metroTextSize
    val lyricStyle = remember(entry.isBackground, agentTextAlign, metroTextSize, lineSpacingFactor, lyricsFont) {
        TextStyle(
            fontFamily = fontFamily,
            fontSize = effectiveMainSize.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = if (entry.isBackground) FontStyle.Italic else FontStyle.Normal,
            lineHeight = (effectiveMainSize * lineSpacingFactor).sp,
            letterSpacing = if (lyricsFont == LyricsFont.INTER) {
                sfProLetterSpacing(effectiveMainSize)
            } else {
                TextUnit.Unspecified
            },
            textAlign = agentTextAlign,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
                alignment = LineHeightStyle.Alignment.Center,
                trim = LineHeightStyle.Trim.Both
            )
        )
    }

    val wordList = entry.words
    val effectiveWords: List<MetroWordTimestamp> = remember(
        wordList,
        mainText,
        entry.time,
        nextEntryTime,
        showRomanized,
        romanizeAsMain,
        isRomanizedAvailable
    ) {
        if (
            wordList != null && wordList.isNotEmpty() &&
            (!showRomanized || !romanizeAsMain || !isRomanizedAvailable || mainText == entry.text)
        ) {
            wordList.mapIndexed { idx, word ->
                MetroWordTimestamp(
                    text = word.text,
                    startTime = word.startTime,
                    endTime = word.endTime,
                    hasTrailingSpace = idx < wordList.size - 1
                )
            }
        } else {
            val words = mainText.split(Regex("\\s+")).filter { it.isNotBlank() }
            val startTimeSec = entry.time / 1000.0
            val fallbackTotalSec = if (nextEntryTime != null && nextEntryTime > entry.time) {
                ((nextEntryTime - entry.time) / 1000.0).coerceIn(0.6, 5.5)
            } else {
                (words.size * 0.34).coerceIn(0.8, 4.0)
            }
            val perWord = if (words.isNotEmpty()) fallbackTotalSec / words.size else 0.25
            words.mapIndexed { idx, wordText ->
                MetroWordTimestamp(
                    text = wordText,
                    startTime = startTimeSec + (idx * perWord),
                    endTime = startTimeSec + ((idx + 1) * perWord),
                    hasTrailingSpace = idx < words.size - 1
                )
            }
        }
    }

    @Composable
    fun LyricContent() {
        Column(
            modifier = itemModifier.graphicsLayer {
                scaleX = lineScale
                scaleY = lineScale
                translationX = slideOffsetX
                translationY = slideOffsetY
            },
            horizontalAlignment = agentAlignment
        ) {
            val baseLineColor = expressiveAccent.copy(alpha = if (entry.isBackground) focusedAlpha else animatedAlpha)
            val useWordCanvas = isSynced && effectiveWords.isNotEmpty() && isActive && mainText.isNotEmpty() &&
                (animationStyle == LyricsAnimationStyle.METRO_LYRICS ||
                    animationStyle == LyricsAnimationStyle.APPLE ||
                    animationStyle == LyricsAnimationStyle.KARAOKE ||
                    animationStyle == LyricsAnimationStyle.GLOW)

            if (useWordCanvas) {
                WordLevelCanvasLyrics(
                    mainText = mainText,
                    words = effectiveWords,
                    isActiveLine = true,
                    playbackPositionProvider = playbackPositionProvider,
                    lyricsOffset = lyricsOffset,
                    lyricStyle = lyricStyle,
                    lineColor = if (!entry.isBackground) expressiveAccent else baseLineColor,
                    expressiveAccent = expressiveAccent,
                    isBackground = entry.isBackground,
                    focusedAlpha = focusedAlpha,
                    alignment = agentTextAlign,
                    animationStyle = animationStyle,
                )
            } else {
                val styledText = when {
                    animationStyle == LyricsAnimationStyle.GLOW && isActive && !entry.isBackground -> {
                        lyricStyle.copy(
                            shadow = Shadow(
                                color = expressiveAccent.copy(alpha = 0.82f),
                                offset = Offset.Zero,
                                blurRadius = 34f,
                            )
                        )
                    }
                    animationStyle == LyricsAnimationStyle.SLIDE && isActive && !entry.isBackground -> {
                        lyricStyle.copy(
                            shadow = Shadow(
                                color = expressiveAccent.copy(alpha = 0.25f),
                                offset = Offset(0f, 3f),
                                blurRadius = 10f,
                            )
                        )
                    }
                    else -> lyricStyle
                }
                Text(
                    text = mainText,
                    style = styledText,
                    color = if (isActive && !entry.isBackground) expressiveAccent else baseLineColor,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (subText != null) {
                val subTextSize = (metroTextSize * 0.5f).coerceIn(11f, 26f)
                Text(
                    text = subText,
                    fontFamily = fontFamily,
                    fontSize = subTextSize.sp,
                    letterSpacing = if (lyricsFont == LyricsFont.INTER) sfProLetterSpacing(subTextSize) else TextUnit.Unspecified,
                    color = baseLineColor.copy(alpha = 0.6f),
                    textAlign = agentTextAlign,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .fillMaxWidth(),
                    lineHeight = (subTextSize * lineSpacingFactor.coerceAtMost(1.3f)).sp
                )
            }

            if (showTranslated) {
                val translatedText by entry.translatedTextFlow.collectAsState()
                val translatedSize = (metroTextSize * 0.45f).coerceIn(11f, 24f)
                translatedText?.let { translated ->
                    Text(
                        text = translated,
                        fontFamily = fontFamily,
                        fontSize = translatedSize.sp,
                        letterSpacing = if (lyricsFont == LyricsFont.INTER) sfProLetterSpacing(translatedSize) else TextUnit.Unspecified,
                        color = expressiveAccent.copy(alpha = 0.8f),
                        textAlign = agentTextAlign,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .fillMaxWidth(),
                        lineHeight = (translatedSize * lineSpacingFactor.coerceAtMost(1.3f)).sp
                    )
                }
            }
        }
    }

    if (entry.isBackground) {
        AnimatedVisibility(
            visible = bgVisible,
            enter = fadeIn(tween(durationMillis = 250, delayMillis = 100)),
            exit = fadeOut(tween(250))
        ) {
            LyricContent()
        }
    } else {
        LyricContent()
    }
}

@Composable
private fun WordLevelCanvasLyrics(
    mainText: String,
    words: List<MetroWordTimestamp>,
    isActiveLine: Boolean,
    playbackPositionProvider: () -> Long,
    lyricsOffset: Long = 0L,
    lyricStyle: TextStyle,
    lineColor: Color,
    expressiveAccent: Color,
    isBackground: Boolean,
    focusedAlpha: Float,
    alignment: TextAlign,
    animationStyle: LyricsAnimationStyle = LyricsAnimationStyle.METRO_LYRICS,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val (effectiveWords, effectiveToOriginalIdx) = remember(words, isBackground) {
        val resultWords = ArrayList<MetroWordTimestamp>(words.size)
        val resultOrigIdx = ArrayList<Int>(words.size)
        words.forEachIndexed { origIdx, word ->
            val shouldSplit = word.text.contains('-') && word.text.length > 1 &&
                (!word.hasTrailingSpace || words.size == 1)
            if (shouldSplit) {
                val segments = mutableListOf<String>()
                var start = 0
                for (i in word.text.indices) {
                    if (word.text[i] == '-') {
                        segments.add(word.text.substring(start, i + 1))
                        start = i + 1
                    }
                }
                if (start < word.text.length) {
                    segments.add(word.text.substring(start))
                }
                if (segments.size > 1) {
                    val totalDuration = word.endTime - word.startTime
                    val segmentDuration = totalDuration / segments.size
                    segments.forEachIndexed { index, segmentText ->
                        resultWords.add(
                            MetroWordTimestamp(
                                text = segmentText,
                                startTime = word.startTime + index * segmentDuration,
                                endTime = word.startTime + (index + 1) * segmentDuration,
                                hasTrailingSpace = if (index == segments.size - 1) word.hasTrailingSpace else false
                            )
                        )
                        resultOrigIdx.add(origIdx)
                    }
                } else {
                    resultWords.add(word)
                    resultOrigIdx.add(origIdx)
                }
            } else {
                resultWords.add(word)
                resultOrigIdx.add(origIdx)
            }
        }
        resultWords to resultOrigIdx
    }

    val isRtlText = remember(mainText) { mainText.containsRtl() }
    val isComplexScript = remember(mainText) { mainText.containsComplexScript() }

    val graphemeClusters = remember(mainText) { mainText.toGraphemeClusters() }
    val clusterCount = graphemeClusters.size

    val clusterCharOffsets = remember(graphemeClusters) {
        val arr = IntArray(clusterCount)
        var off = 0
        for (i in 0 until clusterCount) {
            arr[i] = off
            off += graphemeClusters[i].length
        }
        arr
    }

    val charToWordData = remember(mainText, effectiveWords, isBackground) {
        val wordIdxMap = IntArray(mainText.length) { -1 }
        val charInWordMap = IntArray(mainText.length) { 0 }
        val wordLenMap = IntArray(mainText.length) { 1 }
        var searchCursor = 0
        effectiveWords.forEachIndexed { wIdx, word ->
            val rawWord = if (isBackground) {
                var t = word.text
                if (wIdx == 0) t = t.removePrefix("(")
                if (wIdx == effectiveWords.size - 1) t = t.removeSuffix(")")
                t
            } else word.text
            val start = mainText.indexOf(rawWord, searchCursor)
            if (start != -1) {
                val len = rawWord.length.coerceAtLeast(1)
                for (k in 0 until len) {
                    val pos = start + k
                    if (pos < mainText.length) {
                        wordIdxMap[pos] = wIdx
                        charInWordMap[pos] = k
                        wordLenMap[pos] = len
                    }
                }
                searchCursor = (start + rawWord.length).coerceAtMost(mainText.length)
            }
        }
        Triple(wordIdxMap, charInWordMap, wordLenMap)
    }

    val hyphenGroupData = remember(effectiveWords, effectiveToOriginalIdx) {
        val map = HashMap<Int, HyphenGroupWord>()
        val groups = effectiveWords.indices.groupBy { effectiveToOriginalIdx[it] }
        groups.values.forEach { indices ->
            if (indices.size > 1) {
                val gStart = (effectiveWords[indices.first()].startTime * 1000).toLong()
                val gEnd = (effectiveWords[indices.last()].endTime * 1000).toLong()
                indices.forEachIndexed { pos, wIdx ->
                    map[wIdx] = HyphenGroupWord(
                        pos = pos,
                        groupSize = indices.size,
                        isLast = pos == indices.size - 1,
                        groupStartMs = gStart,
                        groupEndMs = gEnd
                    )
                }
            }
        }
        map
    }

    val wordCount = effectiveWords.size
    val wordStartMsArr = remember(effectiveWords) { LongArray(wordCount) { (effectiveWords[it].startTime * 1000).toLong() } }
    val wordEndMsArr = remember(effectiveWords) { LongArray(wordCount) { (effectiveWords[it].endTime * 1000).toLong() } }
    val wordIsHyphen = remember(effectiveWords) { BooleanArray(wordCount) { effectiveWords[it].text.endsWith("-") } }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val layoutResult = remember(mainText, maxWidthPx, lyricStyle) {
            textMeasurer.measure(
                text = mainText,
                style = lyricStyle,
                constraints = Constraints(minWidth = maxWidthPx, maxWidth = maxWidthPx),
                softWrap = true
            )
        }

        val letterLayouts: Array<TextLayoutResult?> = remember(graphemeClusters, lyricStyle, isComplexScript, isRtlText, animationStyle) {
            if (isComplexScript || isRtlText || animationStyle != LyricsAnimationStyle.METRO_LYRICS) {
                emptyArray()
            } else {
                Array(clusterCount) { i ->
                    val cluster = graphemeClusters[i]
                    if (cluster.isBlank()) null
                    else textMeasurer.measure(text = cluster, style = lyricStyle)
                }
            }
        }

        val clusterLineArr = remember(layoutResult, clusterCharOffsets) {
            IntArray(clusterCount) { i ->
                val charIdx = clusterCharOffsets[i].coerceIn(0, (mainText.length - 1).coerceAtLeast(0))
                if (mainText.isEmpty()) 0 else layoutResult.getLineForOffset(charIdx)
            }
        }
        val clusterBoxArr = remember(layoutResult, clusterCharOffsets) {
            Array(clusterCount) { i ->
                val charIdx = clusterCharOffsets[i].coerceIn(0, (mainText.length - 1).coerceAtLeast(0))
                if (mainText.isEmpty()) Rect.Zero else layoutResult.getBoundingBox(charIdx)
            }
        }
        val clusterWordIdxArr = remember(charToWordData, clusterCharOffsets) {
            val map = charToWordData.first
            IntArray(clusterCount) { i ->
                val charIdx = clusterCharOffsets[i]
                if (charIdx in map.indices) map[charIdx] else -1
            }
        }
        val clusterCharInWordArr = remember(charToWordData, clusterCharOffsets) {
            val map = charToWordData.second
            IntArray(clusterCount) { i ->
                val charIdx = clusterCharOffsets[i]
                if (charIdx in map.indices) map[charIdx] else 0
            }
        }
        val clusterWordLenArr = remember(charToWordData, clusterCharOffsets) {
            val map = charToWordData.third
            IntArray(clusterCount) { i ->
                val charIdx = clusterCharOffsets[i]
                if (charIdx in map.indices) map[charIdx] else 1
            }
        }

        // Precompute word line bounding boxes for APPLE / KARAOKE / GLOW / RTL / complex script modes
        val wordCharRanges = remember(mainText, effectiveWords, isBackground) {
            val ranges = ArrayList<IntRange>(wordCount)
            var cursor = 0
            effectiveWords.forEachIndexed { idx, word ->
                val rawWord = if (isBackground) {
                    var t = word.text
                    if (idx == 0) t = t.removePrefix("(")
                    if (idx == wordCount - 1) t = t.removeSuffix(")")
                    t
                } else word.text
                val start = mainText.indexOf(rawWord, cursor)
                if (start != -1) {
                    val end = (start + rawWord.length - 1).coerceAtLeast(start)
                    ranges.add(start..end)
                    cursor = (start + rawWord.length).coerceAtMost(mainText.length)
                } else {
                    ranges.add(IntRange.EMPTY)
                }
            }
            ranges
        }

        val wordLineBoxes = remember(layoutResult, wordCharRanges) {
            val boxesPerWord = Array(wordCount) { emptyList<Rect>() }
            val textLen = mainText.length
            for (wIdx in 0 until wordCount) {
                val range = wordCharRanges[wIdx]
                if (range.isEmpty() || textLen == 0) continue
                val startOffset = range.first.coerceIn(0, textLen - 1)
                val endOffset = range.last.coerceIn(startOffset, textLen - 1)
                val firstLine = layoutResult.getLineForOffset(startOffset)
                val lastLine = layoutResult.getLineForOffset(endOffset)
                if (firstLine == lastLine) {
                    val bStart = layoutResult.getBoundingBox(startOffset)
                    val bEnd = layoutResult.getBoundingBox(endOffset)
                    boxesPerWord[wIdx] = listOf(
                        Rect(
                            left = minOf(bStart.left, bEnd.left),
                            top = layoutResult.getLineTop(firstLine),
                            right = maxOf(bStart.right, bEnd.right),
                            bottom = layoutResult.getLineBottom(firstLine),
                        )
                    )
                } else {
                    val rects = ArrayList<Rect>(lastLine - firstLine + 1)
                    for (line in firstLine..lastLine) {
                        val lineStartOff = layoutResult.getLineStart(line)
                        val lineEndOff = (layoutResult.getLineEnd(line, visibleEnd = true) - 1).coerceAtLeast(lineStartOff)
                        val segStart = maxOf(startOffset, lineStartOff).coerceIn(0, textLen - 1)
                        val segEnd = minOf(endOffset, lineEndOff).coerceIn(segStart, textLen - 1)
                        val bStart = layoutResult.getBoundingBox(segStart)
                        val bEnd = layoutResult.getBoundingBox(segEnd)
                        rects.add(
                            Rect(
                                left = minOf(bStart.left, bEnd.left),
                                top = layoutResult.getLineTop(line),
                                right = maxOf(bStart.right, bEnd.right),
                                bottom = layoutResult.getLineBottom(line),
                            )
                        )
                    }
                    boxesPerWord[wIdx] = rects
                }
            }
            boxesPerWord
        }

        val lineCount = layoutResult.lineCount
        val lineTopArr = remember(layoutResult) { FloatArray(lineCount) { layoutResult.getLineTop(it) } }
        val lineBottomArr = remember(layoutResult) { FloatArray(lineCount) { layoutResult.getLineBottom(it) } }
        val lineTotalPushes = remember(lineCount) { FloatArray(lineCount) }
        val wordProgressArr = remember(wordCount) { FloatArray(wordCount) }
        val wordWobbleXArr = remember(wordCount) { FloatArray(wordCount) }
        val wordWobbleYArr = remember(wordCount) { FloatArray(wordCount) }
        val wordScaleExtraArr = remember(wordCount) { FloatArray(wordCount) }
        val wordWaveYArr = remember(wordCount) { FloatArray(wordCount) }

        val glowStyle = remember(lyricStyle, expressiveAccent) {
            lyricStyle.copy(
                shadow = Shadow(
                    color = expressiveAccent.copy(alpha = 0.85f),
                    offset = Offset.Zero,
                    blurRadius = 18f,
                )
            )
        }
        val glowOuterStyle = remember(lyricStyle, expressiveAccent) {
            lyricStyle.copy(
                shadow = Shadow(
                    color = expressiveAccent.copy(alpha = 0.55f),
                    offset = Offset.Zero,
                    blurRadius = 42f,
                )
            )
        }
        val glowLayoutResult = remember(mainText, maxWidthPx, glowStyle, animationStyle) {
            if (animationStyle == LyricsAnimationStyle.GLOW) {
                textMeasurer.measure(
                    text = mainText,
                    style = glowStyle,
                    constraints = Constraints(minWidth = maxWidthPx, maxWidth = maxWidthPx),
                    softWrap = true
                )
            } else {
                null
            }
        }
        val glowOuterLayoutResult = remember(mainText, maxWidthPx, glowOuterStyle, animationStyle) {
            if (animationStyle == LyricsAnimationStyle.GLOW) {
                textMeasurer.measure(
                    text = mainText,
                    style = glowOuterStyle,
                    constraints = Constraints(minWidth = maxWidthPx, maxWidth = maxWidthPx),
                    softWrap = true
                )
            } else {
                null
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { layoutResult.size.height.toDp() })
                .graphicsLayer { clip = false }
        ) {
            if (mainText.isEmpty()) return@Canvas
            if (!isActiveLine) {
                drawText(layoutResult, color = lineColor)
                return@Canvas
            }

            val smoothPosition = playbackPositionProvider() + lyricsOffset
            val wallTime = System.nanoTime() / 1_000_000.0

            // Word progress & MetroLyrics physics computation
            var anyUnsung = false
            var activeWordIdx = -1
            for (wIdx in 0 until wordCount) {
                val startMs = wordStartMsArr[wIdx]
                val endMs = wordEndMsArr[wIdx]
                val durationMs = (endMs - startMs).coerceAtLeast(1L)
                val p = when {
                    smoothPosition >= endMs -> 1f
                    smoothPosition <= startMs -> 0f
                    else -> ((smoothPosition - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
                }
                wordProgressArr[wIdx] = p
                if (p < 1f) anyUnsung = true
                if (p > 0f && p < 1f) activeWordIdx = wIdx

                // Per-word expressive wobble (attack 125ms, decay 625ms)
                val timeSinceStart = (smoothPosition - startMs).toFloat()
                if (animationStyle == LyricsAnimationStyle.METRO_LYRICS && timeSinceStart in 0f..750f) {
                    val wobble = if (timeSinceStart <= 125f) {
                        val t = timeSinceStart / 125f
                        sin(t * PI.toFloat() * 0.5f)
                    } else {
                        val t = (timeSinceStart - 125f) / 625f
                        cos(t * PI.toFloat() * 0.5f) * exp(-2.8f * t)
                    }
                    wordWobbleXArr[wIdx] = wobble * 0.025f
                    wordWobbleYArr[wIdx] = wobble * 0.015f
                } else {
                    wordWobbleXArr[wIdx] = 0f
                    wordWobbleYArr[wIdx] = 0f
                }

                // Hyphen crescendo spring + sustained wave
                val hGroup = hyphenGroupData[wIdx]
                if (animationStyle == LyricsAnimationStyle.METRO_LYRICS && hGroup != null) {
                    val posRatio = hGroup.pos.toFloat() / (hGroup.groupSize - 1).coerceAtLeast(1)
                    val peakScale = 0.06f
                    val baseScalePerSegment = 0.012f
                    val gDuration = (hGroup.groupEndMs - hGroup.groupStartMs).coerceAtLeast(1L)
                    val gProgress = ((smoothPosition - hGroup.groupStartMs).toFloat() / gDuration).coerceIn(0f, 1f)
                    val scaleRamp = if (p > 0f) {
                        val pOut = ((smoothPosition - startMs).toFloat() / durationMs.coerceAtLeast(220L)).coerceIn(0f, 1f)
                        val springBounce = exp(-3.5f * pOut) * cos(5.0f * pOut * PI.toFloat()) * (1f - pOut)
                        val segmentTarget = baseScalePerSegment * (hGroup.pos + 1)
                        val crescendo = if (hGroup.isLast) peakScale * gProgress else segmentTarget * p
                        (crescendo + springBounce * 0.022f).coerceAtLeast(0f)
                    } else 0f
                    wordScaleExtraArr[wIdx] = scaleRamp

                    val waveFade = if (smoothPosition in hGroup.groupStartMs..(hGroup.groupEndMs + 350L)) {
                        val distFromEnd = (hGroup.groupEndMs + 350L - smoothPosition).toFloat() / 350f
                        (gProgress * distFromEnd.coerceIn(0f, 1f)).coerceIn(0f, 1f)
                    } else 0f
                    wordWaveYArr[wIdx] = sin(wallTime * 0.006 + hGroup.pos * 0.4).toFloat() * 3.24f * waveFade * (0.4f + 0.6f * posRatio)
                } else {
                    wordScaleExtraArr[wIdx] = 0f
                    wordWaveYArr[wIdx] = 0f
                }
            }

            // Original expressive per-grapheme MetroLyrics rendering
            if (animationStyle == LyricsAnimationStyle.METRO_LYRICS && !isRtlText && !isComplexScript && letterLayouts.isNotEmpty()) {
                for (l in 0 until lineCount) lineTotalPushes[l] = 0f

                // Pass 1: compute total horizontal expansion per line for center/right alignment
                for (i in 0 until clusterCount) {
                    val letterLayout = letterLayouts[i] ?: continue
                    val wIdx = clusterWordIdxArr[i]
                    if (wIdx !in 0 until wordCount) continue
                    val p = wordProgressArr[wIdx]
                    if (p <= 0f) continue
                    val box = clusterBoxArr[i]
                    val line = clusterLineArr[i]
                    val charInWord = clusterCharInWordArr[i]
                    val wordLen = clusterWordLenArr[i]
                    val charStart = charInWord.toFloat() / wordLen.coerceAtLeast(1)
                    val charEnd = (charInWord + 1).toFloat() / wordLen.coerceAtLeast(1)
                    val charLp = ((p - charStart) / (charEnd - charStart).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                    val nudge = if (charLp > 0f && charLp < 1f) {
                        0.038f * sin(charLp * PI.toFloat()) * exp(-3f * charLp)
                    } else 0f
                    val scaleX = 1f + wordWobbleXArr[wIdx] + wordScaleExtraArr[wIdx] + nudge
                    if (scaleX > 1f) {
                        lineTotalPushes[line] += (box.width * (scaleX - 1f))
                    }
                }

                // Pass 2: draw each grapheme with wobble, crescendo wave, soft bloom, and 2-pass feathered sweep
                var currentLine = -1
                var runningPush = 0f
                for (i in 0 until clusterCount) {
                    val letterLayout = letterLayouts[i] ?: continue
                    val line = clusterLineArr[i]
                    val box = clusterBoxArr[i]
                    if (line != currentLine) {
                        currentLine = line
                        runningPush = when (alignment) {
                            TextAlign.Center -> -lineTotalPushes[line] * 0.5f
                            TextAlign.Right, TextAlign.End -> -lineTotalPushes[line]
                            else -> 0f
                        }
                    }

                    val wIdx = clusterWordIdxArr[i]
                    val p = if (wIdx in 0 until wordCount) wordProgressArr[wIdx] else 0f
                    val charInWord = clusterCharInWordArr[i]
                    val wordLen = clusterWordLenArr[i]
                    val charStart = charInWord.toFloat() / wordLen.coerceAtLeast(1)
                    val charEnd = (charInWord + 1).toFloat() / wordLen.coerceAtLeast(1)
                    val charProgress = if (p <= 0f) 0f else if (p >= 1f) 1f else {
                        ((p - charStart) / (charEnd - charStart).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                    }

                    val wobbleX = if (wIdx in 0 until wordCount) wordWobbleXArr[wIdx] else 0f
                    val wobbleY = if (wIdx in 0 until wordCount) wordWobbleYArr[wIdx] else 0f
                    val extraScale = if (wIdx in 0 until wordCount) wordScaleExtraArr[wIdx] else 0f
                    val waveY = if (wIdx in 0 until wordCount) wordWaveYArr[wIdx] else 0f
                    val nudge = if (charProgress > 0f && charProgress < 1f) {
                        0.038f * sin(charProgress * PI.toFloat()) * exp(-3f * charProgress)
                    } else 0f

                    val sx = 1f + wobbleX + extraScale + nudge
                    val sy = 1f + wobbleY + extraScale + nudge
                    val extraWidth = box.width * (sx - 1f)
                    val drawLeft = box.left + runningPush
                    val drawTop = lineTopArr[line] + (lineBottomArr[line] - lineTopArr[line] - letterLayout.size.height) * 0.5f
                    val pivotX = letterLayout.size.width * 0.5f
                    val pivotY = letterLayout.size.height * 0.85f
                    val liftY = if (charProgress > 0f && charProgress < 1f) {
                        -2.6f * sin(charProgress * PI.toFloat())
                    } else 0f

                    val isSustained = wIdx in 0 until wordCount && (wordEndMsArr[wIdx] - wordStartMsArr[wIdx]) >= 450L
                    val impactFactor = if (isSustained && charProgress > 0f && charProgress < 1f) {
                        sin(charProgress * PI.toFloat())
                    } else 0f

                    withTransform({
                        translate(left = drawLeft, top = drawTop + waveY + liftY)
                        if (sx != 1f || sy != 1f) {
                            scale(scaleX = sx, scaleY = sy, pivot = Offset(pivotX, pivotY))
                        }
                    }) {
                        // Sustained-syllable soft bloom
                        if (impactFactor > 0.05f) {
                            scale(scaleX = 1.04f, scaleY = 1.04f, pivot = Offset(pivotX, letterLayout.size.height * 0.5f)) {
                                drawText(
                                    letterLayout,
                                    color = expressiveAccent.copy(alpha = 0.22f * impactFactor)
                                )
                            }
                        }

                        // Base glyph with focused/sung alpha interpolation
                        val sungFactor = if (charProgress >= 1f) 1f else 0f
                        val baseAlpha = focusedAlpha + (1f - focusedAlpha) * sungFactor
                        drawText(letterLayout, color = expressiveAccent.copy(alpha = if (charProgress >= 1f) 1f else focusedAlpha.coerceAtLeast(baseAlpha * 0.99f)))

                        // 2-pass feathered horizontal sweep inside active grapheme
                        if (charProgress > 0f && charProgress < 1f) {
                            val gw = letterLayout.size.width.toFloat().coerceAtLeast(1f)
                            val gh = letterLayout.size.height.toFloat()
                            val featherWidth = 0.25f
                            val leadEdge = (gw * (charProgress + featherWidth * 0.5f)).coerceIn(0f, gw)
                            val coreEdge = (gw * (charProgress - featherWidth * 0.5f)).coerceIn(0f, gw)

                            if (coreEdge > 0f) {
                                clipRect(left = -2f, top = -4f, right = coreEdge, bottom = gh + 4f) {
                                    drawText(letterLayout, color = expressiveAccent)
                                }
                            }
                            if (leadEdge > coreEdge) {
                                clipRect(left = coreEdge, top = -4f, right = leadEdge, bottom = gh + 4f) {
                                    drawText(
                                        letterLayout,
                                        color = expressiveAccent.copy(alpha = focusedAlpha + (1f - focusedAlpha) * 0.55f)
                                    )
                                }
                            }
                        }
                    }

                    if (extraWidth > 0f) runningPush += extraWidth
                }
                return@Canvas
            }

            // APPLE / KARAOKE / GLOW / RTL / Complex script sweep modes
            val baseColor = expressiveAccent.copy(alpha = focusedAlpha)
            drawText(layoutResult, color = baseColor)

            val glowPulse = if (animationStyle == LyricsAnimationStyle.GLOW) {
                0.76f + 0.24f * sin(wallTime * 0.0042).toFloat()
            } else 1f

            if (!anyUnsung && wordCount > 0) {
                if (animationStyle == LyricsAnimationStyle.GLOW && glowLayoutResult != null) {
                    glowOuterLayoutResult?.let {
                        drawText(it, color = expressiveAccent.copy(alpha = 0.58f * glowPulse))
                    }
                    drawText(glowLayoutResult, color = expressiveAccent)
                } else {
                    drawText(layoutResult, color = expressiveAccent)
                }
                return@Canvas
            }

            for (wIdx in 0 until wordCount) {
                val progress = wordProgressArr[wIdx]
                if (progress <= 0f) continue
                val boxes = wordLineBoxes[wIdx]
                if (boxes.isEmpty()) continue

                val isCurrentWord = wIdx == activeWordIdx
                val liftY = when (animationStyle) {
                    LyricsAnimationStyle.KARAOKE -> if (isCurrentWord) -5.4f * sin(progress * PI.toFloat()) else 0f
                    LyricsAnimationStyle.GLOW -> if (isCurrentWord) -1.8f * sin(progress * PI.toFloat()) else 0f
                    LyricsAnimationStyle.METRO_LYRICS -> if (isCurrentWord) -2.2f * sin(progress * PI.toFloat()) else 0f
                    else -> 0f
                }
                val scaleAmt = when (animationStyle) {
                    LyricsAnimationStyle.KARAOKE -> if (isCurrentWord && !wordIsHyphen[wIdx]) 1f + 0.06f * sin(progress * PI.toFloat()) else 1f
                    LyricsAnimationStyle.GLOW -> if (isCurrentWord) 1f + 0.04f * sin(progress * PI.toFloat()) else 1f
                    else -> 1f
                }

                for (rect in boxes) {
                    val width = (rect.right - rect.left).coerceAtLeast(1f)
                    val activeDrawLayout = if (animationStyle == LyricsAnimationStyle.GLOW && glowLayoutResult != null) {
                        glowLayoutResult
                    } else {
                        layoutResult
                    }

                    // Karaoke stage highlight pill + underline sweep + bouncing indicator ball
                    if (animationStyle == LyricsAnimationStyle.KARAOKE && isCurrentWord) {
                        val pillAlpha = (0.20f * sin(progress * PI.toFloat())).coerceIn(0f, 0.22f)
                        drawRoundRect(
                            color = expressiveAccent.copy(alpha = pillAlpha),
                            topLeft = Offset(rect.left - 5f, rect.top + 1f + liftY),
                            size = Size(width + 10f, (rect.bottom - rect.top).coerceAtLeast(4f) - 2f),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
                    }

                    if (isRtlText) {
                        val sweepLeft = if (progress >= 1f) rect.left - 2f else rect.right - width * progress
                        val feather = if (progress >= 1f || animationStyle == LyricsAnimationStyle.KARAOKE) 0f else (width * 0.24f).coerceAtLeast(5f)
                        withTransform({
                            if (liftY != 0f || scaleAmt != 1f) {
                                translate(left = 0f, top = liftY)
                                scale(scaleX = scaleAmt, scaleY = scaleAmt, pivot = Offset((rect.left + rect.right) / 2f, rect.bottom))
                            }
                        }) {
                            clipRect(left = sweepLeft, top = rect.top - 8f, right = rect.right + 4f, bottom = rect.bottom + 8f) {
                                if (animationStyle == LyricsAnimationStyle.GLOW && glowOuterLayoutResult != null) {
                                    drawText(glowOuterLayoutResult, color = expressiveAccent.copy(alpha = 0.62f * glowPulse))
                                }
                                drawText(activeDrawLayout, color = expressiveAccent)
                            }
                            if (feather > 0f && progress < 1f) {
                                val softLeft = (sweepLeft - feather).coerceAtLeast(rect.left)
                                if (softLeft < sweepLeft) {
                                    clipRect(left = softLeft, top = rect.top - 8f, right = sweepLeft, bottom = rect.bottom + 8f) {
                                        drawText(layoutResult, color = expressiveAccent.copy(alpha = focusedAlpha + (1f - focusedAlpha) * 0.58f))
                                    }
                                }
                            }
                        }
                        if (animationStyle == LyricsAnimationStyle.KARAOKE) {
                            val barLeft = if (progress >= 1f) rect.left else rect.right - width * progress
                            drawRoundRect(
                                color = expressiveAccent.copy(alpha = if (isCurrentWord) 0.95f else 0.55f),
                                topLeft = Offset(barLeft, rect.bottom - 3f + liftY * 0.35f),
                                size = Size((rect.right - barLeft).coerceAtLeast(1f), 4f),
                                cornerRadius = CornerRadius(2f, 2f),
                            )
                            if (isCurrentWord && progress < 1f) {
                                val bounceArc = sin(progress * PI.toFloat())
                                drawCircle(
                                    color = expressiveAccent,
                                    radius = 5.5f,
                                    center = Offset(barLeft, rect.top - 6f - bounceArc * 9f),
                                )
                            }
                        }
                    } else {
                        val sweepRight = if (progress >= 1f) rect.right + 2f else rect.left + width * progress
                        val feather = if (progress < 1f && animationStyle != LyricsAnimationStyle.KARAOKE) (width * 0.24f).coerceAtLeast(5f) else 0f
                        withTransform({
                            if (liftY != 0f || scaleAmt != 1f) {
                                translate(left = 0f, top = liftY)
                                scale(scaleX = scaleAmt, scaleY = scaleAmt, pivot = Offset((rect.left + rect.right) / 2f, rect.bottom))
                            }
                        }) {
                            clipRect(left = rect.left - 4f, top = rect.top - 8f, right = sweepRight, bottom = rect.bottom + 8f) {
                                if (animationStyle == LyricsAnimationStyle.GLOW && glowOuterLayoutResult != null) {
                                    drawText(glowOuterLayoutResult, color = expressiveAccent.copy(alpha = 0.62f * glowPulse))
                                }
                                drawText(activeDrawLayout, color = expressiveAccent)
                            }
                            if (feather > 0f) {
                                val featherRight = (sweepRight + feather).coerceAtMost(rect.right + 2f)
                                if (featherRight > sweepRight) {
                                    clipRect(left = sweepRight, top = rect.top - 8f, right = featherRight, bottom = rect.bottom + 8f) {
                                        drawText(layoutResult, color = expressiveAccent.copy(alpha = focusedAlpha + (1f - focusedAlpha) * 0.56f))
                                    }
                                }
                            }
                        }
                        if (animationStyle == LyricsAnimationStyle.KARAOKE) {
                            val barWidth = (sweepRight - rect.left).coerceIn(1f, width)
                            drawRoundRect(
                                color = expressiveAccent.copy(alpha = if (isCurrentWord) 0.95f else 0.55f),
                                topLeft = Offset(rect.left, rect.bottom - 3f + liftY * 0.35f),
                                size = Size(barWidth, 4f),
                                cornerRadius = CornerRadius(2f, 2f),
                            )
                            if (isCurrentWord && progress < 1f) {
                                val bounceArc = sin(progress * PI.toFloat())
                                drawCircle(
                                    color = expressiveAccent,
                                    radius = 5.5f,
                                    center = Offset((rect.left + width * progress).coerceIn(rect.left, rect.right), rect.top - 6f - bounceArc * 9f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}