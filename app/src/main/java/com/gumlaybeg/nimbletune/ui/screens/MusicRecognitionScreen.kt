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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.gumlaybeg.nimbletune.ui.component.Button
import com.gumlaybeg.nimbletune.ui.component.FilledTonalButton
import com.gumlaybeg.nimbletune.ui.component.IconButton
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassLiftSquash
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.liquidGlassRim
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.gumlaybeg.nimbletune.viewmodels.MusicRecognitionMode
import com.gumlaybeg.nimbletune.viewmodels.MusicRecognitionViewModel
import com.gumlaybeg.nimbletune.viewmodels.RecognitionPhase
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.music.innertube.models.WatchEndpoint
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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

    val screenBackdrop = rememberLayerBackdrop()
    val awareInsets = LocalPlayerAwareWindowInsets.current.asPaddingValues()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(screenBackdrop),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = awareInsets.calculateTopPadding() + 12.dp,
                bottom = awareInsets.calculateBottomPadding() + 24.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                ) {
                    ToggleButton(
                        checked = uiState.mode == MusicRecognitionMode.MATCH_AUDIO,
                        onCheckedChange = {
                            speechRecognizer?.cancel()
                            viewModel.selectMode(MusicRecognitionMode.MATCH_AUDIO)
                        },
                        shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .pointerGlassLiftSquash(selected = uiState.mode == MusicRecognitionMode.MATCH_AUDIO)
                            .testTag("mode_match_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.recognition_mode_shazam),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (uiState.mode == MusicRecognitionMode.MATCH_AUDIO) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    ToggleButton(
                        checked = uiState.mode == MusicRecognitionMode.SING,
                        onCheckedChange = {
                            speechRecognizer?.cancel()
                            viewModel.selectMode(MusicRecognitionMode.SING)
                        },
                        shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .pointerGlassLiftSquash(selected = uiState.mode == MusicRecognitionMode.SING)
                            .testTag("mode_sing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.recognition_mode_sing),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (uiState.mode == MusicRecognitionMode.SING) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    ToggleButton(
                        checked = uiState.mode == MusicRecognitionMode.HUM,
                        onCheckedChange = {
                            speechRecognizer?.cancel()
                            viewModel.selectMode(MusicRecognitionMode.HUM)
                        },
                        shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .pointerGlassLiftSquash(selected = uiState.mode == MusicRecognitionMode.HUM)
                            .testTag("mode_hum_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.recognition_mode_hum),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (uiState.mode == MusicRecognitionMode.HUM) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            item {
                if (!hasMicPermission) {
                    val cardShape = RoundedCornerShape(32.dp)
                    Surface(
                        shape = cardShape,
                        color = glassContainerColor(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .interactiveGlassSurface(shape = cardShape)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = MaterialShapes.Cookie9Sided.toShape(),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.recognition_mic_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.recognition_mic_permission_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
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
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.editableLyricsQuery,
                            onValueChange = viewModel::onEditableLyricsChange,
                            placeholder = { Text(stringResource(R.string.recognition_search_lyrics_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { viewModel.searchManualLyrics(uiState.editableLyricsQuery) }
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = { viewModel.searchManualLyrics(uiState.editableLyricsQuery) },
                                    enabled = uiState.editableLyricsQuery.isNotBlank(),
                                    modifier = Modifier.testTag("search_sung_lyrics_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.recognition_search_lyrics_action)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sung_lyrics_input")
                        )
                    }
                }
            } else if (uiState.mode == MusicRecognitionMode.HUM &&
                (uiState.noteHistory.isNotEmpty() || uiState.phase == RecognitionPhase.NO_MATCH)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.humHintQuery,
                            onValueChange = viewModel::onHumHintChange,
                            placeholder = { Text(stringResource(R.string.recognition_hum_hint)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { viewModel.identifyHumWithHint(uiState.humHintQuery) }
                            ),
                            trailingIcon = {
                                IconButton(
                                    onClick = { viewModel.identifyHumWithHint(uiState.humHintQuery) },
                                    enabled = uiState.humHintQuery.isNotBlank(),
                                    modifier = Modifier.testTag("search_hum_hint_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.search)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hum_hint_input")
                        )
                    }
                }
            }

            if (uiState.phase == RecognitionPhase.NO_MATCH || uiState.phase == RecognitionPhase.ERROR) {
                item {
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
                        color = glassContainerColor(MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = errorCardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .interactiveGlassSurface(
                                shape = errorCardShape,
                                fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (hasMicPermission) beginListeningSession()
                                    else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("recognition_retry_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.recognition_try_again))
                            }
                        }
                    }
                }
            }

            val primaryMatch = uiState.primaryMatch
            if (primaryMatch != null) {
                item {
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
                item {
                    Text(
                        text = stringResource(R.string.recognition_other_matches),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    )
                }
                itemsIndexed(uiState.otherMatches) { index, track ->
                    MatchListRow(
                        track = track,
                        shape = listItemShape(index = index, total = uiState.otherMatches.size),
                        onClick = { playTrack(track) }
                    )
                }
            }

            if (uiState.recentDiscoveries.isNotEmpty() && uiState.primaryMatch == null) {
                item {
                    Text(
                        text = stringResource(R.string.recognition_recent),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    )
                }
                itemsIndexed(uiState.recentDiscoveries) { index, track ->
                    MatchListRow(
                        track = track,
                        shape = listItemShape(index = index, total = uiState.recentDiscoveries.size),
                        onClick = { playTrack(track) }
                    )
                }
            }
        }

        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.music_recognition),
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        speechRecognizer?.cancel()
                        viewModel.stopListening()
                        navController.navigateUp()
                    },
                    modifier = Modifier.testTag("recognize_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            },
            colors = glassTopAppBarColors(
                fallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                scrolledFallbackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            ),
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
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

    val auraShape = MaterialShapes.Cookie9Sided.toShape()
    val heroShape = RoundedCornerShape(32.dp)
    Surface(
        shape = heroShape,
        color = glassContainerColor(),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .interactiveGlassSurface(shape = heroShape, selected = isListening)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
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
                            .clip(auraShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .scale(pulse * (0.94f + smoothLevel * 0.14f))
                            .clip(auraShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .clip(auraShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    )
                }

                val orbInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Surface(
                    onClick = onToggleListen,
                    interactionSource = orbInteractionSource,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(128.dp)
                        .glassLiftSquash(
                            interactionSource = orbInteractionSource,
                            selected = isListening,
                            liftScale = 1.05f,
                            pressScale = 0.92f,
                            squashStrength = 0.06f,
                        )
                        .liquidGlassRim(CircleShape)
                        .testTag("recognition_listen_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                )
                            )
                        )
                    ) {
                        if (phase == RecognitionPhase.IDENTIFYING) {
                            ContainedLoadingIndicator(modifier = Modifier.size(56.dp))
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
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(48.dp)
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
                        FilterChip(
                            selected = true,
                            onClick = {},
                            label = {
                                Text(
                                    text = if (detectedFreqHz != null) {
                                        "$detectedNote · ${detectedFreqHz.toInt()} Hz"
                                    } else detectedNote
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    if (noteHistory.size > 1) {
                        Text(
                            text = noteHistory.takeLast(5).joinToString(" → "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (humContour.length > 1) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.recognition_hum_contour_label)}: $humContour",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = heardLyrics.isNotBlank() && mode == MusicRecognitionMode.SING) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "\"$heardLyrics\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrimaryMatchCard(
    track: RecognizedTrack,
    onPlayNow: () -> Unit,
    onPlayNext: () -> Unit,
    onSearchTrack: () -> Unit,
) {
    val matchShape = RoundedCornerShape(32.dp)
    Surface(
        shape = matchShape,
        color = glassContainerColor(),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .interactiveGlassSurface(shape = matchShape, selected = true)
            .testTag("recognition_result_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AsyncImage(
                    model = track.coverUrl,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (track.artist.isNotBlank()) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!track.album.isNullOrBlank()) {
                        Text(
                            text = track.album,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                Button(
                    onClick = onPlayNow,
                    shape = RoundedCornerShape(
                        topStart = 24.dp,
                        bottomStart = 24.dp,
                        topEnd = 8.dp,
                        bottomEnd = 8.dp
                    ),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("recognition_play_now_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.recognition_play_now), fontWeight = FontWeight.Bold)
                }
                if (track.youtubeSong?.isPremiumLocked == false) {
                    FilledTonalButton(
                        onClick = onPlayNext,
                        shape = RoundedCornerShape(
                            topStart = 8.dp,
                            bottomStart = 8.dp,
                            topEnd = 24.dp,
                            bottomEnd = 24.dp
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("recognition_play_next_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.recognition_play_next), fontWeight = FontWeight.Bold)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onSearchTrack,
                        shape = RoundedCornerShape(
                            topStart = 8.dp,
                            bottomStart = 8.dp,
                            topEnd = 24.dp,
                            bottomEnd = 24.dp
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.search), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchListRow(
    track: RecognizedTrack,
    shape: androidx.compose.foundation.shape.CornerBasedShape,
    onClick: () -> Unit,
) {
    Surface(
        shape = shape,
        color = glassContainerColor(),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .pointerGlassLiftSquash()
            .interactiveGlassSurface(shape = shape)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = track.coverUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!track.lyricsSnippet.isNullOrBlank()) {
                    Text(
                        text = track.lyricsSnippet,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.recognition_play_now),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
