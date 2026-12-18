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

    val effectiveWords = remember(words, isBackground) {
        val resultWords = ArrayList<MetroWordTimestamp>(words.size)
        words.forEach { word ->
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
                    }
                } else {
                    resultWords.add(word)
                }
            } else {
                resultWords.add(word)
            }
        }
        resultWords
    }

    val wordCount = effectiveWords.size
    val wordStartMsArr = remember(effectiveWords) { LongArray(wordCount) { (effectiveWords[it].startTime * 1000).toLong() } }
    val wordEndMsArr = remember(effectiveWords) { LongArray(wordCount) { (effectiveWords[it].endTime * 1000).toLong() } }
    val wordIsHyphen = remember(effectiveWords) { BooleanArray(wordCount) { effectiveWords[it].text.endsWith("-") } }

    // Precompute char ranges for each word once per line text (no BreakIterator per activation)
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

        // Group each word into per-line bounding boxes so wrapped words sweep cleanly without per-glyph measurement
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
                    val left = minOf(bStart.left, bEnd.left)
                    val right = maxOf(bStart.right, bEnd.right)
                    val top = layoutResult.getLineTop(firstLine)
                    val bottom = layoutResult.getLineBottom(firstLine)
                    boxesPerWord[wIdx] = listOf(Rect(left, top, right, bottom))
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

        val isRtlText = remember(mainText) { mainText.containsRtl() }
        val wordProgressArr = remember(wordCount) { FloatArray(wordCount) }
        val isLineFullySungCheck = remember(layoutResult) { layoutResult }
        val lineCount = layoutResult.lineCount
        val lineLeftArr = remember(isLineFullySungCheck) { FloatArray(lineCount) { layoutResult.getLineLeft(it) } }
        val lineRightArr = remember(isLineFullySungCheck) { FloatArray(lineCount) { layoutResult.getLineRight(it) } }
        val lineTopArr = remember(isLineFullySungCheck) { FloatArray(lineCount) { layoutResult.getLineTop(it) } }
        val lineBottomArr = remember(isLineFullySungCheck) { FloatArray(lineCount) { layoutResult.getLineBottom(it) } }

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

            // Read playbackPositionProvider strictly in the draw phase for zero recomposition overhead
            val smoothPosition = playbackPositionProvider() + lyricsOffset

            // Base dimmed lyric layer (single GPU drawText call!)
            drawText(layoutResult, color = expressiveAccent.copy(alpha = focusedAlpha))

            var anyUnsung = false
            var lastActiveEndMs = Long.MIN_VALUE
            var activeWordIdx = -1
            for (wIdx in 0 until wordCount) {
                val startMs = wordStartMsArr[wIdx]
                val endMs = wordEndMsArr[wIdx]
                val p = when {
                    smoothPosition >= endMs -> 1f
                    smoothPosition <= startMs -> 0f
                    else -> ((smoothPosition - startMs).toFloat() / (endMs - startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                }
                wordProgressArr[wIdx] = p
                if (p < 1f) anyUnsung = true
                if (p > 0f && p < 1f) activeWordIdx = wIdx
                if (endMs > lastActiveEndMs) lastActiveEndMs = endMs
            }

            // Fast path: once every word has been sung, draw full bright text in one call
            if (!anyUnsung && wordCount > 0) {
                drawText(layoutResult, color = expressiveAccent)
                return@Canvas
            }

            // Draw bright sung / sweeping progress per word using precomputed bounding rects
            for (wIdx in 0 until wordCount) {
                val progress = wordProgressArr[wIdx]
                if (progress <= 0f) continue
                val boxes = wordLineBoxes[wIdx]
                if (boxes.isEmpty()) continue

                val isCurrentWord = wIdx == activeWordIdx
                val liftY = if (isCurrentWord) {
                    val pulse = sin(progress * PI.toFloat())
                    -pulse * 2.2f
                } else 0f

                for (rect in boxes) {
                    val width = (rect.right - rect.left).coerceAtLeast(1f)
                    if (isRtlText) {
                        val sweepLeft = if (progress >= 1f) rect.left else rect.right - width * progress
                        val feather = if (progress >= 1f) 0f else (width * 0.22f).coerceAtLeast(4f)
                        clipRect(left = sweepLeft, top = rect.top - 4f, right = rect.right + 2f, bottom = rect.bottom + 4f) {
                            withTransform({
                                if (liftY != 0f) translate(left = 0f, top = liftY)
                            }) {
                                drawText(layoutResult, color = expressiveAccent)
                            }
                        }
                        if (feather > 0f && progress < 1f) {
                            val softLeft = (sweepLeft - feather).coerceAtLeast(rect.left)
                            if (softLeft < sweepLeft) {
                                clipRect(left = softLeft, top = rect.top - 4f, right = sweepLeft, bottom = rect.bottom + 4f) {
                                    drawText(layoutResult, color = expressiveAccent.copy(alpha = 0.72f))
                                }
                            }
                        }
                    } else {
                        val sweepRight = if (progress >= 1f) rect.right + 2f else rect.left + width * progress
                        val softExtend = if (progress < 1f) (width * 0.18f).coerceAtLeast(4f) else 0f
                        val scaleAmt = if (isCurrentWord && !wordIsHyphen[wIdx]) {
                            1f + 0.025f * sin(progress * PI.toFloat())
                        } else 1f
                        withTransform({
                            if (liftY != 0f || scaleAmt != 1f) {
                                translate(left = 0f, top = liftY)
                                scale(
                                    scaleX = scaleAmt,
                                    scaleY = scaleAmt,
                                    pivot = Offset((rect.left + rect.right) / 2f, rect.bottom)
                                )
                            }
                        }) {
                            clipRect(left = rect.left - 2f, top = rect.top - 4f, right = sweepRight, bottom = rect.bottom + 4f) {
                                drawText(layoutResult, color = expressiveAccent)
                            }
                            if (softExtend > 0f) {
                                val featherRight = (sweepRight + softExtend).coerceAtMost(rect.right + 2f)
                                if (featherRight > sweepRight) {
                                    clipRect(left = sweepRight, top = rect.top - 4f, right = featherRight, bottom = rect.bottom + 4f) {
                                        drawText(layoutResult, color = expressiveAccent.copy(alpha = focusedAlpha + (1f - focusedAlpha) * 0.52f))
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