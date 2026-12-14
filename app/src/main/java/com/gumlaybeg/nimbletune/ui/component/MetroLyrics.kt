package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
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
        animationSpec = tween(durationMillis = 300),
        label = "lineAlpha"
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
            val wordDurationSec = 0.18
            val wordStaggerSec = 0.03
            val startTimeSec = entry.time / 1000.0
            words.mapIndexed { idx, wordText ->
                MetroWordTimestamp(
                    text = wordText,
                    startTime = startTimeSec + (idx * wordStaggerSec),
                    endTime = startTimeSec + (idx * wordStaggerSec) + wordDurationSec,
                    hasTrailingSpace = idx < words.size - 1
                )
            }
        }
    }

    @Composable
    fun LyricContent() {
        Column(
            modifier = itemModifier,
            horizontalAlignment = agentAlignment
        ) {
            val baseLineColor = expressiveAccent.copy(alpha = if (entry.isBackground) focusedAlpha else animatedAlpha)

            if (isSynced && effectiveWords.isNotEmpty() && isActive && mainText.isNotEmpty()) {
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
                    alignment = agentTextAlign
                )
            } else {
                Text(
                    text = mainText,
                    style = lyricStyle,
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
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val (effectiveWords, effectiveToOriginalIdx) = remember(words, isBackground) {
        val resultWords = ArrayList<MetroWordTimestamp>(words.size)
        val resultMap = ArrayList<Int>(words.size)
        words.forEachIndexed { originalIdx, word ->
            val shouldSplit = word.text.contains('-') && word.text.length > 1 &&
                (!word.hasTrailingSpace || words.size == 1)
            if (shouldSplit) {
                val segments = mutableListOf<String>()
                var start = 0
                for (i in 0 until word.text.length) {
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
                        resultMap.add(originalIdx)
                    }
                } else {
                    resultWords.add(word)
                    resultMap.add(originalIdx)
                }
            } else {
                resultWords.add(word)
                resultMap.add(originalIdx)
            }
        }
        resultWords to resultMap.toIntArray()
    }

    val graphemeClusters = remember(mainText) { mainText.toGraphemeClusters() }
    val clusterCount = graphemeClusters.size

    val clusterCharOffsets = remember(mainText) {
        IntArray(clusterCount).also { offsets ->
            var charOffset = 0
            graphemeClusters.forEachIndexed { i, cluster ->
                offsets[i] = charOffset
                charOffset += cluster.length
            }
        }
    }

    val charToWordData = remember(mainText, effectiveWords, isBackground, graphemeClusters, clusterCharOffsets) {
        val wordIdxMap = IntArray(clusterCount) { -1 }
        val charInWordMap = IntArray(clusterCount)
        val wordLenMap = IntArray(clusterCount) { 1 }
        var currentPos = 0
        var clCursor = 0
        effectiveWords.forEachIndexed { wordIdx, word ->
            val rawWordText = word.text.let {
                if (isBackground) {
                    var t = it
                    if (wordIdx == 0) t = t.removePrefix("(")
                    if (wordIdx == effectiveWords.size - 1) t = t.removeSuffix(")")
                    t
                } else it
            }
            val indexInMain = mainText.indexOf(rawWordText, currentPos)
            if (indexInMain != -1) {
                val wordEndInMain = indexInMain + rawWordText.length
                while (clCursor < clusterCount && clusterCharOffsets[clCursor] < indexInMain) {
                    clCursor++
                }
                val wordClusterIndices = mutableListOf<Int>()
                while (clCursor < clusterCount && clusterCharOffsets[clCursor] < wordEndInMain) {
                    wordClusterIndices.add(clCursor)
                    clCursor++
                }
                val wordClusterLen = wordClusterIndices.size
                wordClusterIndices.forEachIndexed { posInWord, clIdx ->
                    wordIdxMap[clIdx] = wordIdx
                    charInWordMap[clIdx] = posInWord
                    wordLenMap[clIdx] = wordClusterLen
                }
                if (clCursor < clusterCount && clusterCharOffsets[clCursor] == wordEndInMain &&
                    wordEndInMain < mainText.length && mainText[wordEndInMain] == ' '
                ) {
                    val spaceClIdx = clCursor
                    wordIdxMap[spaceClIdx] = wordIdx
                    charInWordMap[spaceClIdx] = wordClusterLen
                    wordLenMap[spaceClIdx] = wordClusterLen + 1
                    clCursor++
                }
                currentPos = wordEndInMain
            }
        }
        Triple(wordIdxMap, charInWordMap, wordLenMap)
    }

    val hyphenGroupData = remember(effectiveWords) {
        val map = mutableMapOf<Int, HyphenGroupWord>()
        var currentGroup = mutableListOf<Int>()
        effectiveWords.forEachIndexed { wordIdx, word ->
            currentGroup.add(wordIdx)
            if (!word.text.endsWith("-")) {
                if (currentGroup.size > 1) {
                    val groupSize = currentGroup.size
                    val groupStartMs = (effectiveWords[currentGroup.first()].startTime * 1000).toLong()
                    val groupEndMs = (word.endTime * 1000).toLong()
                    currentGroup.forEachIndexed { pos, idx ->
                        map[idx] = HyphenGroupWord(pos, groupSize, pos == groupSize - 1, groupStartMs, groupEndMs)
                    }
                }
                currentGroup = mutableListOf()
            }
        }
        map
    }

    val isRtlText = remember(mainText) { mainText.containsRtl() }
    val isComplexScript = remember(mainText) { mainText.containsComplexScript() }

    // Pre-allocated scratch buffers reused across frames to avoid GC churn inside Canvas.
    val wordCount = effectiveWords.size
    val wordSungFactors = remember(wordCount) { FloatArray(wordCount) }
    val wordIsSung = remember(wordCount) { BooleanArray(wordCount) }
    val wordIsActive = remember(wordCount) { BooleanArray(wordCount) }
    val wordStartMsArr = remember(effectiveWords) { LongArray(wordCount) { (effectiveWords[it].startTime * 1000).toLong() } }
    val wordEndMsArr = remember(effectiveWords) { LongArray(wordCount) { (effectiveWords[it].endTime * 1000).toLong() } }

    val origWordCount = words.size
    val wordWobbles = remember(origWordCount) { FloatArray(origWordCount) }
    val origStartMsArr = remember(words) { LongArray(origWordCount) { (words[it].startTime * 1000).toLong() } }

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

        val letterLayouts = remember(mainText, lyricStyle, isRtlText, isComplexScript) {
            if (isRtlText || isComplexScript) emptyList()
            else graphemeClusters.map { cluster -> textMeasurer.measure(cluster, lyricStyle) }
        }

        val charBoundsArr = remember(layoutResult, clusterCharOffsets) {
            Array<Rect>(clusterCount) { i ->
                layoutResult.getBoundingBox(clusterCharOffsets[i])
            }
        }
        val charLineArr = remember(layoutResult, clusterCharOffsets) {
            IntArray(clusterCount) { i ->
                layoutResult.getLineForOffset(clusterCharOffsets[i])
            }
        }

        val lineCount = layoutResult.lineCount
        val lineCurrentPushes = remember(lineCount) { FloatArray(lineCount) }
        val lineTotalPushes = remember(lineCount) { FloatArray(lineCount) }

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

            // Read playbackPositionProvider ONLY on the active line so inactive lines never redraw per frame.
            val smoothPosition = playbackPositionProvider() + lyricsOffset
            val wallTime = System.currentTimeMillis()
            val (wordIdxMap, charInWordMap, wordLenMap) = charToWordData

            for (wIdx in 0 until wordCount) {
                val wStartMs = wordStartMsArr[wIdx]
                val wEndMs = wordEndMsArr[wIdx]
                val sung = smoothPosition > wEndMs
                val active = !sung && smoothPosition >= wStartMs
                wordIsSung[wIdx] = sung
                wordIsActive[wIdx] = active
                wordSungFactors[wIdx] = when {
                    sung -> 1f
                    active -> ((smoothPosition - wStartMs).toFloat() / (wEndMs - wStartMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    else -> 0f
                }
            }

            if (isRtlText) {
                drawText(layoutResult, color = lineColor.copy(alpha = focusedAlpha))
                for (wIdx in 0 until wordCount) {
                    val sungFactor = wordSungFactors[wIdx]
                    val sung = wordIsSung[wIdx]
                    val active = wordIsActive[wIdx]
                    if (!sung && (!active || sungFactor <= 0f)) continue

                    var left = Float.MAX_VALUE
                    var right = Float.MIN_VALUE
                    var top = Float.MAX_VALUE
                    var bottom = Float.MIN_VALUE
                    var found = false

                    for (i in 0 until clusterCount) {
                        if (wordIdxMap[i] == wIdx) {
                            val bounds = charBoundsArr[i]
                            if (bounds.left < left) left = bounds.left
                            if (bounds.right > right) right = bounds.right
                            if (bounds.top < top) top = bounds.top
                            if (bounds.bottom > bottom) bottom = bounds.bottom
                            found = true
                        }
                    }

                    if (found) {
                        val color = if (sung) expressiveAccent else expressiveAccent.copy(alpha = focusedAlpha + (1f - focusedAlpha) * sungFactor)
                        clipRect(left = left, top = top, right = right, bottom = bottom) {
                            drawText(layoutResult, color = color)
                        }
                    }
                }
                return@Canvas
            }

            if (isComplexScript) {
                drawText(layoutResult, color = lineColor.copy(alpha = focusedAlpha))
                for (wIdx in 0 until wordCount) {
                    val sungFactor = wordSungFactors[wIdx]
                    val sung = wordIsSung[wIdx]
                    val active = wordIsActive[wIdx]
                    if (!sung && (!active || sungFactor <= 0f)) continue

                    var left = Float.MAX_VALUE
                    var right = Float.MIN_VALUE
                    var top = Float.MAX_VALUE
                    var bottom = Float.MIN_VALUE
                    var found = false

                    for (i in 0 until clusterCount) {
                        if (wordIdxMap[i] == wIdx) {
                            val bounds = charBoundsArr[i]
                            if (bounds.left < left) left = bounds.left
                            if (bounds.right > right) right = bounds.right
                            if (bounds.top < top) top = bounds.top
                            if (bounds.bottom > bottom) bottom = bounds.bottom
                            found = true
                        }
                    }

                    if (found) {
                        if (sung) {
                            clipRect(left = left, top = top, right = right, bottom = bottom) {
                                drawText(layoutResult, color = expressiveAccent)
                            }
                        } else {
                            val sweepX = left + (right - left) * sungFactor
                            if (sweepX > left) {
                                clipRect(left = left, top = top, right = sweepX, bottom = bottom) {
                                    drawText(layoutResult, color = expressiveAccent)
                                }
                            }
                        }
                    }
                }
                return@Canvas
            }

            for (wIdx in 0 until origWordCount) {
                val timeSinceStart = (smoothPosition - origStartMsArr[wIdx]).toFloat()
                wordWobbles[wIdx] = if (timeSinceStart in 0f..750f) {
                    if (timeSinceStart < 125f) timeSinceStart / 125f
                    else (1f - (timeSinceStart - 125f) / 625f).coerceAtLeast(0f)
                } else 0f
            }

            for (l in 0 until lineCount) {
                lineTotalPushes[l] = 0f
                lineCurrentPushes[l] = 0f
            }

            // Pass 1: compute total horizontal push per line for center/right alignment correction.
            for (i in 0 until clusterCount) {
                val lineIdx = charLineArr[i]
                val wordIdx = wordIdxMap[i]
                val originalWordIdx = if (wordIdx != -1) effectiveToOriginalIdx[wordIdx] else -1
                val sungFactor = if (wordIdx != -1) wordSungFactors[wordIdx] else 0f
                val isWordSung = if (wordIdx != -1) wordIsSung[wordIdx] else false
                val wobble = if (originalWordIdx != -1) wordWobbles[originalWordIdx] else 0f

                var crescendoDeltaX = 0f
                val groupWord = if (wordIdx != -1) hyphenGroupData[wordIdx] else null
                if (groupWord != null) {
                    val timeSinceEnd = (smoothPosition - groupWord.groupEndMs).toFloat()
                    val pOut = (timeSinceEnd / 600f).coerceIn(0f, 1f)
                    val peakScale = 0.06f
                    val baseScalePerSegment = 0.012f
                    if (pOut > 0f) {
                        val totalAtEnd = groupWord.pos * baseScalePerSegment + peakScale
                        crescendoDeltaX = totalAtEnd * exp(-2.5f * pOut) * cos(10.0f * pOut * PI.toFloat()) * (1f - pOut)
                    } else if (groupWord.isLast) {
                        val base = groupWord.pos * baseScalePerSegment
                        crescendoDeltaX = base + peakScale * (1f - exp(-2.5f * sungFactor) * cos(10.0f * sungFactor * PI.toFloat()) * (1f - sungFactor))
                    } else {
                        val boost = if (sungFactor > 0f) 0.02f * (1f - sungFactor) else 0f
                        crescendoDeltaX = (groupWord.pos * baseScalePerSegment) + boost
                    }
                }

                var nudgeScale = 0f
                if (wordIdx != -1 && !isWordSung && sungFactor > 0f) {
                    val sMs = wordStartMsArr[wordIdx].toDouble()
                    val dur = (wordEndMsArr[wordIdx] - wordStartMsArr[wordIdx]).coerceAtLeast(100L).toDouble()
                    val wProg = (smoothPosition.toDouble() - sMs) / dur
                    val cInW = charInWordMap[i].toDouble()
                    val wLen = wordLenMap[i].toDouble()
                    val charLp = ((wProg - cInW / wLen) * wLen).coerceIn(0.0, 1.0).toFloat()
                    nudgeScale = 0.038f * sin(charLp * PI.toFloat()) * exp(-3f * charLp)
                }

                val charScaleX = 1f + (wobble * 0.025f) + crescendoDeltaX + (nudgeScale * 0.3f)
                lineTotalPushes[lineIdx] += charBoundsArr[i].width * (charScaleX - 1f)
            }

            // Pass 2: draw each grapheme cluster using hardware-cached TextLayoutResult (zero CPU BlurMaskFilter).
            for (i in 0 until clusterCount) {
                val lineIdx = charLineArr[i]
                val charBounds = charBoundsArr[i]
                val wordIdx = wordIdxMap[i]
                val originalWordIdx = if (wordIdx != -1) effectiveToOriginalIdx[wordIdx] else -1

                val alignShift = when (alignment) {
                    TextAlign.Center -> -lineTotalPushes[lineIdx] / 2f
                    TextAlign.Right -> -lineTotalPushes[lineIdx]
                    else -> 0f
                }

                val sungFactor = if (wordIdx != -1) wordSungFactors[wordIdx] else 0f
                val isWordSung = if (wordIdx != -1) wordIsSung[wordIdx] else false
                val wobble = if (originalWordIdx != -1) wordWobbles[originalWordIdx] else 0f
                val wobbleX = wobble * 0.025f
                val wobbleY = wobble * 0.015f

                val charLp = if (wordIdx != -1) {
                    val sMs = wordStartMsArr[wordIdx].toDouble()
                    val dur = (wordEndMsArr[wordIdx] - wordStartMsArr[wordIdx]).coerceAtLeast(100L).toDouble()
                    val wProg = (smoothPosition.toDouble() - sMs) / dur
                    val cInW = charInWordMap[i].toDouble()
                    val wLen = wordLenMap[i].toDouble()
                    ((wProg - cInW / wLen) * wLen).coerceIn(0.0, 1.0).toFloat()
                } else 0f

                var crescendoDeltaX = 0f
                var crescendoDeltaY = 0f
                val groupWord = if (wordIdx != -1) hyphenGroupData[wordIdx] else null
                if (groupWord != null) {
                    val timeSinceEnd = (smoothPosition - groupWord.groupEndMs).toFloat()
                    val pOut = (timeSinceEnd / 600f).coerceIn(0f, 1f)
                    val peakScale = 0.06f
                    val baseScalePerSegment = 0.012f
                    if (pOut > 0f) {
                        val totalAtEnd = groupWord.pos * baseScalePerSegment + peakScale
                        val springOut = totalAtEnd * exp(-3.5f * pOut) * cos(5.0f * pOut * PI.toFloat()) * (1f - pOut)
                        crescendoDeltaX = springOut
                        crescendoDeltaY = springOut
                    } else if (groupWord.isLast) {
                        val base = groupWord.pos * baseScalePerSegment
                        val springPart = peakScale * (1f - exp(-3.5f * sungFactor) * cos(5.0f * sungFactor * PI.toFloat()) * (1f - sungFactor))
                        crescendoDeltaX = base + springPart
                        crescendoDeltaY = base + springPart
                    } else {
                        val boost = if (sungFactor > 0f) 0.02f * (1f - sungFactor) else 0f
                        val base = (groupWord.pos * baseScalePerSegment) + boost
                        crescendoDeltaX = base
                        crescendoDeltaY = base
                    }
                }

                val nudgeScale = if (wordIdx != -1 && !isWordSung && sungFactor > 0f) {
                    0.038f * sin(charLp * PI.toFloat()) * exp(-3f * charLp)
                } else 0f

                val charScaleX = 1f + wobbleX + crescendoDeltaX + nudgeScale * 0.3f
                val charScaleY = 1f + wobbleY + crescendoDeltaY + nudgeScale

                val waveOffset = if (groupWord != null) {
                    val timeInGroup = (smoothPosition - groupWord.groupStartMs).toFloat()
                    val timeToGroupEnd = (groupWord.groupEndMs - smoothPosition).toFloat()
                    val waveFade = (timeInGroup / 200f).coerceIn(0f, 1f) * (timeToGroupEnd / 200f).coerceIn(0f, 1f)
                    if (waveFade > 0.01f) {
                        sin(wallTime * 0.006f + i * 0.4f) * 3.24f * waveFade
                    } else 0f
                } else 0f

                val letterLayout = letterLayouts[i]
                withTransform({
                    translate(
                        left = alignShift + lineCurrentPushes[lineIdx] + charBounds.left,
                        top = charBounds.top + waveOffset
                    )
                    if (wordIdx != -1 && (charScaleX != 1f || charScaleY != 1f)) {
                        scale(
                            charScaleX,
                            charScaleY,
                            pivot = Offset(charBounds.width / 2f, charBounds.height)
                        )
                    }
                }) {
                    // Subtle GPU-cached emphasis bloom for sustained syllables (replaces CPU BlurMaskFilter).
                    if (wordIdx != -1 && !isWordSung && sungFactor > 0.001f) {
                        val dur = (wordEndMsArr[wordIdx] - wordStartMsArr[wordIdx]).toFloat()
                        if (dur > 320f) {
                            val wordLenText = effectiveWords[wordIdx].text.length.coerceAtLeast(1)
                            val impactRatio = dur / wordLenText
                            val fadeFactor = (sungFactor * 5f).coerceIn(0f, 1f) * ((1f - sungFactor) * 8f).coerceIn(0f, 1f)
                            val impactFactor = (((impactRatio - 100f) / 250f).coerceIn(0f, 1f) * 0.6f +
                                ((dur - 300f) / 1500f).coerceIn(0f, 1f) * 0.4f).coerceIn(0f, 1f) * fadeFactor
                            if (impactFactor > 0.02f) {
                                withTransform({
                                    scale(1.04f, 1.04f, pivot = Offset(charBounds.width / 2f, charBounds.height / 2f))
                                }) {
                                    drawText(
                                        letterLayout,
                                        color = expressiveAccent.copy(alpha = (0.22f * impactFactor).coerceIn(0f, 0.25f))
                                    )
                                }
                            }
                        }
                    }

                    val baseAlpha = if (isWordSung || charLp > 0.99f) 1f else (focusedAlpha + (1f - focusedAlpha) * sungFactor)
                    drawText(
                        letterLayout,
                        color = expressiveAccent.copy(alpha = if (wordIdx == -1) focusedAlpha else baseAlpha)
                    )

                    // Crisp 2-pass left-to-right sweep (replaces 12-pass clipRect gradient).
                    if (!isWordSung && charLp > 0f && charLp < 1f) {
                        val fXL = charBounds.width * charLp
                        val featherWidth = (charBounds.width * 0.25f).coerceAtLeast(1f)
                        val solidEnd = (fXL - featherWidth).coerceAtLeast(0f)
                        if (solidEnd > 0.5f) {
                            clipRect(left = 0f, top = 0f, right = solidEnd, bottom = charBounds.height) {
                                drawText(letterLayout, color = expressiveAccent)
                            }
                        }
                        val featherEnd = fXL.coerceAtMost(charBounds.width)
                        if (featherEnd > solidEnd + 0.5f) {
                            clipRect(left = solidEnd, top = 0f, right = featherEnd, bottom = charBounds.height) {
                                drawText(letterLayout, color = expressiveAccent.copy(alpha = 0.72f))
                            }
                        }
                    }
                }
                lineCurrentPushes[lineIdx] += charBounds.width * (charScaleX - 1f)
            }
        }
    }
}