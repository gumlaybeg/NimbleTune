package com.gumlaybeg.nimbletune.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.LocalPlayerConnection
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.extensions.toMediaItem
import com.gumlaybeg.nimbletune.models.toMediaMetadata
import com.gumlaybeg.nimbletune.playback.queues.YouTubeQueue
import com.gumlaybeg.nimbletune.recognition.RecognitionSource
import com.gumlaybeg.nimbletune.recognition.RecognizedTrack
import com.gumlaybeg.nimbletune.ui.glasmio.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioButtonSize
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioChip
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioHairlineDivider
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioIconButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioSegmentedControl
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTopBar
import com.gumlaybeg.nimbletune.ui.glasmio.glasmioInteractiveSurface
import com.gumlaybeg.nimbletune.viewmodels.MusicRecognitionMode
import com.gumlaybeg.nimbletune.viewmodels.MusicRecognitionViewModel
import com.gumlaybeg.nimbletune.viewmodels.RecognitionPhase
import com.music.innertube.models.WatchEndpoint
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MusicRecognitionScreen(
    navController: NavController,
    viewModel: MusicRecognitionViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val uiState by viewModel.uiState.collectAsState()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) {
                viewModel.onSpeechRmsChanged(rmsdB)
            }
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onError(error: Int) {
                viewModel.onSpeechError(error)
            }
            override fun onResults(results: Bundle?) {
                val best = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                viewModel.onSpeechFinal(best)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                viewModel.onSpeechPartial(partial)
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        onDispose {
            speechRecognizer?.destroy()
            viewModel.stopListening()
        }
    }

    fun beginListeningSession() {
        when (uiState.mode) {
            MusicRecognitionMode.MATCH_AUDIO -> {
                speechRecognizer?.cancel()
                viewModel.startAudioCaptureForShazam()
            }
            MusicRecognitionMode.HUM -> {
                speechRecognizer?.cancel()
                viewModel.startHumSession()
            }
            MusicRecognitionMode.SING -> {
                if (speechRecognizer != null) {
                    viewModel.startSingSession()
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                    }
                    speechRecognizer.startListening(intent)
                } else {
                    viewModel.reportSingUnavailable()
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            beginListeningSession()
        }
    }

    fun playTrack(track: RecognizedTrack) {
        val song = track.youtubeSong?.takeUnless { it.isPremiumLocked }
        if (song != null && playerConnection != null) {
            playerConnection.playQueue(
                YouTubeQueue(
                    endpoint = WatchEndpoint(videoId = song.id),
                    preloadItem = song.toMediaMetadata(),
                )
            )
        } else {
            val q = "${track.title} ${track.artist}".trim()
            if (q.isNotBlank()) {
                navController.navigate("search/${android.net.Uri.encode(q)}")
            }
        }
    }

    val glasmioColors = GlasmioTheme.colors
    val statusBarTop = WindowInsets.systemBars.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    val lazyListState = rememberLazyListState()
    val titleAlpha by remember {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                lazyListState.firstVisibleItemScrollOffset > 70 -> 1f
                else -> (lazyListState.firstVisibleItemScrollOffset / 70f).coerceIn(0f, 1f)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glasmioColors.groupedBackground)
    ) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 62.dp,
                bottom = awareInsets.calculateBottomPadding() + 28.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "recognition_title") {
                Text(
                    text = stringResource(R.string.music_recognition),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = glasmioColors.content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(horizontal = 4.dp)
                )
            }

            item(key = "recognition_mode_switch") {
                GlasmioSegmentedControl(
                    items = listOf(
                        MusicRecognitionMode.MATCH_AUDIO to stringResource(R.string.recognition_mode_shazam),
                        MusicRecognitionMode.SING to stringResource(R.string.recognition_mode_sing),
                        MusicRecognitionMode.HUM to stringResource(R.string.recognition_mode_hum),
                    ),
                    selectedKey = uiState.mode,
                    onSelected = { mode ->
                        speechRecognizer?.cancel()
                        viewModel.selectMode(mode)
                    },
                    itemModifier = { _, mode ->
                        Modifier.testTag(
                            when (mode) {
                                MusicRecognitionMode.MATCH_AUDIO -> "mode_match_audio_button"
                                MusicRecognitionMode.SING -> "mode_sing_button"
                                MusicRecognitionMode.HUM -> "mode_hum_button"
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                )
            }

            item(key = "recognition_hero") {
                if (!hasMicPermission) {
                    val cardShape = RoundedCornerShape(22.dp)
                    Surface(
                        shape = cardShape,
                        color = glasmioColors.elevatedBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .border(
                                width = 0.5.dp,
                                color = glasmioColors.separator.copy(alpha = if (glasmioColors.isDark) 0.45f else 0.55f),
                                shape = cardShape,
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(glasmioColors.accent.copy(alpha = if (glasmioColors.isDark) 0.22f else 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = glasmioColors.accent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.recognition_mic_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = glasmioColors.content,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.recognition_mic_permission_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = glasmioColors.secondaryContent,
                                textAlign = TextAlign.Center
                            )
                            GlasmioButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                emphasis = GlassEmphasis.Prominent,
                                size = GlasmioButtonSize.Large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("grant_mic_permission_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.recognition_grant_permission),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    RecognitionOrbHero(
                        mode = uiState.mode,
                        phase = uiState.phase,
                        audioLevel = uiState.audioLevel,
                        detectedNote = uiState.detectedNote,
                        detectedFreqHz = uiState.detectedFreqHz,
                        noteHistory = uiState.noteHistory,
                        humContour = uiState.humContour,
                        heardLyrics = uiState.heardLyrics,
                        elapsedSeconds = uiState.elapsedSeconds,
                        onToggleListen = {
                            if (uiState.phase == RecognitionPhase.LISTENING) {
                                speechRecognizer?.cancel()
                                if (uiState.mode == MusicRecognitionMode.HUM && uiState.elapsedSeconds >= 2) {
                                    viewModel.stopAndIdentifyHum()
                                } else {
                                    viewModel.stopListening()
                                }
                            } else if (uiState.phase == RecognitionPhase.IDENTIFYING) {
                                speechRecognizer?.cancel()
                                viewModel.stopListening()
                            } else {
                                beginListeningSession()
                            }
                        }
                    )
                }
            }

            if (uiState.mode == MusicRecognitionMode.SING) {
                item(key = "sing_lyrics_input") {
                    OutlinedTextField(
                        value = uiState.editableLyricsQuery,
                        onValueChange = viewModel::onEditableLyricsChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.recognition_search_lyrics_hint),
                                color = glasmioColors.secondaryContent,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = glasmioColors.elevatedBackground,
                            unfocusedContainerColor = glasmioColors.elevatedBackground,
                            focusedBorderColor = glasmioColors.accent,
                            unfocusedBorderColor = glasmioColors.separator.copy(alpha = 0.6f),
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { viewModel.searchManualLyrics(uiState.editableLyricsQuery) }
                        ),
                        trailingIcon = {
                            GlasmioIconButton(
                                onClick = { viewModel.searchManualLyrics(uiState.editableLyricsQuery) },
                                enabled = uiState.editableLyricsQuery.isNotBlank(),
                                size = 36.dp,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("search_sung_lyrics_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.recognition_search_lyrics_action),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .testTag("sung_lyrics_input")
                    )
                }
            } else if (uiState.mode == MusicRecognitionMode.HUM &&
                (uiState.noteHistory.isNotEmpty() || uiState.phase == RecognitionPhase.NO_MATCH)
            ) {
                item(key = "hum_hint_input_item") {
                    OutlinedTextField(
                        value = uiState.humHintQuery,
                        onValueChange = viewModel::onHumHintChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.recognition_hum_hint),
                                color = glasmioColors.secondaryContent,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = glasmioColors.elevatedBackground,
                            unfocusedContainerColor = glasmioColors.elevatedBackground,
                            focusedBorderColor = glasmioColors.accent,
                            unfocusedBorderColor = glasmioColors.separator.copy(alpha = 0.6f),
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { viewModel.identifyHumWithHint(uiState.humHintQuery) }
                        ),
                        trailingIcon = {
                            GlasmioIconButton(
                                onClick = { viewModel.identifyHumWithHint(uiState.humHintQuery) },
                                enabled = uiState.humHintQuery.isNotBlank(),
                                size = 36.dp,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .testTag("search_hum_hint_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.search),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .testTag("hum_hint_input")
                    )
                }
            }

            if (uiState.phase == RecognitionPhase.NO_MATCH || uiState.phase == RecognitionPhase.ERROR) {
                item(key = "recognition_error_card") {
                    val noMatchText = when (uiState.mode) {
                        MusicRecognitionMode.SING -> stringResource(R.string.recognition_sing_no_match)
                        MusicRecognitionMode.HUM -> {
                            val summary = uiState.humContour.ifBlank {
                                uiState.noteHistory.joinToString(" ").ifBlank { "—" }
                            }
                            stringResource(R.string.recognition_hum_no_match, summary)
                        }
                        MusicRecognitionMode.MATCH_AUDIO -> stringResource(R.string.recognition_no_match)
                    }
                    val errorCardShape = RoundedCornerShape(20.dp)
                    Surface(
                        color = glasmioColors.elevatedBackground,
                        shape = errorCardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .border(
                                width = 0.5.dp,
                                color = glasmioColors.separator.copy(alpha = if (glasmioColors.isDark) 0.45f else 0.55f),
                                shape = errorCardShape,
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = uiState.errorMessage ?: noMatchText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = glasmioColors.secondaryContent,
                                textAlign = TextAlign.Center
                            )
                            GlasmioButton(
                                onClick = {
                                    if (hasMicPermission) beginListeningSession()
                                    else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                emphasis = GlassEmphasis.Regular,
                                size = GlasmioButtonSize.Medium,
                                modifier = Modifier.testTag("recognition_retry_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.recognition_try_again))
                            }
                        }
                    }
                }
            }

            val primaryMatch = uiState.primaryMatch
            if (primaryMatch != null) {
                item(key = "primary_match") {
                    PrimaryMatchCard(
                        track = primaryMatch,
                        onPlayNow = { playTrack(primaryMatch) },
                        onPlayNext = {
                            val song = primaryMatch.youtubeSong
                            if (song != null && playerConnection != null) {
                                playerConnection.enqueueNext(song.toMediaItem())
                            }
                        },
                        onSearchTrack = {
                            val q = "${primaryMatch.title} ${primaryMatch.artist}".trim()
                            navController.navigate("search/${android.net.Uri.encode(q)}")
                        }
                    )
                }
            }

            if (uiState.otherMatches.isNotEmpty()) {
                item(key = "other_matches_header") {
                    Text(
                        text = stringResource(R.string.recognition_other_matches),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = glasmioColors.content,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .padding(horizontal = 4.dp)
                    )
                }
                itemsIndexed(uiState.otherMatches) { index, track ->
                    MatchListRow(
                        track = track,
                        isFirst = index == 0,
                        isLast = index == uiState.otherMatches.lastIndex,
                        onClick = { playTrack(track) }
                    )
                }
            }

            if (uiState.recentDiscoveries.isNotEmpty() && uiState.primaryMatch == null) {
                item(key = "recent_discoveries_header") {
                    Text(
                        text = stringResource(R.string.recognition_recent),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = glasmioColors.content,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .padding(horizontal = 4.dp)
                    )
                }
                itemsIndexed(uiState.recentDiscoveries) { index, track ->
                    MatchListRow(
                        track = track,
                        isFirst = index == 0,
                        isLast = index == uiState.recentDiscoveries.lastIndex,
                        onClick = { playTrack(track) }
                    )
                }
            }
        }

        GlasmioTopBar(
            onBack = {
                speechRecognizer?.cancel()
                viewModel.stopListening()
                navController.navigateUp()
            },
            backButtonModifier = Modifier.testTag("recognize_back_button"),
            title = stringResource(R.string.music_recognition),
            titleAlpha = titleAlpha,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecognitionOrbHero(
    mode: MusicRecognitionMode,
    phase: RecognitionPhase,
    audioLevel: Float,
    detectedNote: String?,
    detectedFreqHz: Float?,
    noteHistory: List<String>,
    humContour: String,
    heardLyrics: String,
    elapsedSeconds: Int,
    onToggleListen: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val isListening = phase == RecognitionPhase.LISTENING || phase == RecognitionPhase.IDENTIFYING
    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale"
    )
    val smoothLevel by animateFloatAsState(
        targetValue = audioLevel,
        animationSpec = tween(120),
        label = "micLevel"
    )

    val heroShape = RoundedCornerShape(24.dp)
    Surface(
        shape = heroShape,
        color = colors.elevatedBackground,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                shape = heroShape,
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(210.dp)
            ) {
                if (isListening) {
                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .scale(0.88f + smoothLevel * 0.24f)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.12f))
                    )
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .scale(pulse * (0.94f + smoothLevel * 0.14f))
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.22f))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.09f))
                    )
                }

                val orbInteractionSource = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(130.dp)
                        .glasmioInteractiveSurface(
                            shape = CircleShape,
                            interactionSource = orbInteractionSource,
                            selected = isListening,
                            surfaceTint = colors.accent,
                            fallbackColor = colors.accent,
                            liftScale = 1.06f,
                            pressScale = 0.92f,
                            squashStrength = 0.06f,
                        )
                        .clickable(
                            interactionSource = orbInteractionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onToggleListen,
                        )
                        .testTag("recognition_listen_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        colors.accent,
                                        colors.accent.copy(alpha = 0.82f),
                                    )
                                ),
                                CircleShape
                            )
                    ) {
                        if (phase == RecognitionPhase.IDENTIFYING) {
                            ContainedLoadingIndicator(modifier = Modifier.size(52.dp))
                        } else {
                            Icon(
                                imageVector = when {
                                    isListening -> Icons.Rounded.Stop
                                    mode == MusicRecognitionMode.MATCH_AUDIO -> Icons.Rounded.GraphicEq
                                    mode == MusicRecognitionMode.SING -> Icons.Rounded.Mic
                                    else -> Icons.Rounded.MusicNote
                                },
                                contentDescription = stringResource(
                                    if (isListening) R.string.recognition_stop else R.string.music_recognition
                                ),
                                tint = Color.White,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = when (phase) {
                    RecognitionPhase.IDENTIFYING -> stringResource(R.string.recognition_identifying)
                    RecognitionPhase.LISTENING -> when (mode) {
                        MusicRecognitionMode.HUM -> "${stringResource(R.string.recognition_listening_hum)} (${elapsedSeconds}s)"
                        MusicRecognitionMode.SING -> stringResource(R.string.recognition_listening_sing)
                        MusicRecognitionMode.MATCH_AUDIO -> "${stringResource(R.string.recognition_listening)} (${elapsedSeconds}s)"
                    }
                    else -> when (mode) {
                        MusicRecognitionMode.MATCH_AUDIO -> stringResource(R.string.recognition_tap_to_listen)
                        MusicRecognitionMode.SING -> stringResource(R.string.recognition_tap_to_sing)
                        MusicRecognitionMode.HUM -> stringResource(R.string.recognition_tap_to_hum)
                    }
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.content,
                textAlign = TextAlign.Center
            )

            AnimatedVisibility(
                visible = (isListening || mode == MusicRecognitionMode.HUM) &&
                    (detectedNote != null || noteHistory.isNotEmpty() || humContour.isNotEmpty())
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (detectedNote != null) {
                            GlasmioChip(
                                label = if (detectedFreqHz != null) {
                                    "$detectedNote · ${detectedFreqHz.toInt()} Hz"
                                } else detectedNote,
                                selected = true,
                                onClick = {},
                            )
                        }
                        if (noteHistory.size > 1) {
                            Text(
                                text = noteHistory.takeLast(5).joinToString(" → "),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.secondaryContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (humContour.length > 1) {
                        Surface(
                            color = colors.systemGray5,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.recognition_hum_contour_label)}: $humContour",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = colors.content,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = heardLyrics.isNotBlank() && mode == MusicRecognitionMode.SING) {
                Surface(
                    color = colors.systemGray5,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "\"$heardLyrics\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.content,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryMatchCard(
    track: RecognizedTrack,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onSearchTrack: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val matchShape = RoundedCornerShape(22.dp)
    Surface(
        shape = matchShape,
        color = colors.elevatedBackground,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .border(
                width = 0.5.dp,
                color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                shape = matchShape,
            )
            .testTag("recognition_result_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.systemGray5)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = stringResource(
                            when (track.source) {
                                RecognitionSource.SHAZAM -> R.string.recognition_source_shazam
                                RecognitionSource.HUM_MELODY -> R.string.recognition_source_hum
                                RecognitionSource.LYRICS_AND_YTM -> R.string.recognition_source_lyrics
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (track.artist.isNotBlank()) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!track.album.isNullOrBlank()) {
                        Text(
                            text = track.album,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.tertiaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!track.lyricsSnippet.isNullOrBlank()) {
                Text(
                    text = track.lyricsSnippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryContent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlasmioButton(
                    onClick = onPlayNow,
                    emphasis = GlassEmphasis.Prominent,
                    size = GlasmioButtonSize.Large,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("recognition_play_now_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(stringResource(R.string.recognition_play_now), fontWeight = FontWeight.Bold)
                }
                if (track.youtubeSong?.isPremiumLocked == false) {
                    GlasmioButton(
                        onClick = onPlayNext,
                        emphasis = GlassEmphasis.Regular,
                        size = GlasmioButtonSize.Large,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recognition_play_next_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            stringResource(R.string.recognition_play_next),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent
                        )
                    }
                } else {
                    GlasmioButton(
                        onClick = onSearchTrack,
                        emphasis = GlassEmphasis.Regular,
                        size = GlasmioButtonSize.Large,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            stringResource(R.string.search),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchListRow(
    track: RecognizedTrack,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val shape = RoundedCornerShape(
        topStart = if (isFirst) 18.dp else 0.dp,
        topEnd = if (isFirst) 18.dp else 0.dp,
        bottomStart = if (isLast) 18.dp else 0.dp,
        bottomEnd = if (isLast) 18.dp else 0.dp,
    )
    Surface(
        shape = shape,
        color = colors.elevatedBackground,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 60.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.systemGray5)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!track.lyricsSnippet.isNullOrBlank()) {
                        Text(
                            text = track.lyricsSnippet,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.recognition_play_now),
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (!isLast) {
                GlasmioHairlineDivider(insetStart = 74.dp)
            }
        }
    }
}
