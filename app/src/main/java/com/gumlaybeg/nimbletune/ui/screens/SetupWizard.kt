package com.gumlaybeg.nimbletune.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.BuildConfig
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AppLanguageKey
import com.gumlaybeg.nimbletune.constants.FirstSetupPassed
import com.gumlaybeg.nimbletune.constants.SYSTEM_DEFAULT
import com.gumlaybeg.nimbletune.ui.component.AppLanguageBottomSheet
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.fresnel.ContinuousRoundedRectangle
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelGroupedSection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.IosTypography
import com.gumlaybeg.nimbletune.utils.LocaleHelper
import com.gumlaybeg.nimbletune.utils.rememberPreference
import kotlinx.coroutines.launch

private const val SETUP_STEP_COUNT = 5

@Composable
fun SetupWizard(
    navController: NavController,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = FresnelTheme.colors

    val (_, onFirstSetupPassedChange) = rememberPreference(FirstSetupPassed, defaultValue = false)
    val (storedLanguage) = rememberPreference(AppLanguageKey, defaultValue = SYSTEM_DEFAULT)
    val activeLanguageOption = remember(storedLanguage) {
        val tag = if (storedLanguage != SYSTEM_DEFAULT) {
            LocaleHelper.normalizeTag(storedLanguage)
        } else {
            LocaleHelper.getSavedLanguageTag(context)
        }
        LocaleHelper.findOption(tag)
    }

    var currentStep by remember { mutableIntStateOf(0) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    val audioPermission = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun checkNotificationsGranted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun checkAudioGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED

    var notificationsGranted by remember { mutableStateOf(checkNotificationsGranted()) }
    var audioGranted by remember { mutableStateOf(checkAudioGranted()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = checkNotificationsGranted()
                audioGranted = checkAudioGranted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted || checkNotificationsGranted()
    }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        audioGranted = granted || checkAudioGranted()
    }

    fun openAppSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openNotificationSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure { openAppSettings() }
    }

    fun finishSetup() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onFirstSetupPassedChange(true)
        navController.navigateUp()
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep -= 1
    }

    val progress by animateFloatAsState(
        targetValue = (currentStep + 1f) / SETUP_STEP_COUNT.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "setup_progress",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.groupedBackground),
    ) {
        // Lightweight ambient Apple Music-style accent glow behind the canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val primaryRadius = size.width * 0.78f
            val secondaryRadius = size.width * 0.64f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.14f),
                    radius = primaryRadius,
                ),
                radius = primaryRadius,
                center = Offset(size.width * 0.85f, size.height * 0.14f),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF5E5CE6).copy(alpha = if (colors.isDark) 0.15f else 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.82f),
                    radius = secondaryRadius,
                ),
                radius = secondaryRadius,
                center = Offset(size.width * 0.12f, size.height * 0.82f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar: Back button + thin iOS progress capsule
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (currentStep > 0) colors.elevatedBackground
                            else Color.Transparent,
                        )
                        .then(
                            if (currentStep > 0) {
                                Modifier
                                    .border(
                                        width = 0.5.dp,
                                        color = colors.separator.copy(alpha = 0.55f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentStep -= 1
                                    }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    if (currentStep > 0) {
                        Icon(
                            painter = painterResource(R.drawable.solar_chevron_left),
                            contentDescription = stringResource(R.string.action_back),
                            tint = colors.content,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.35f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                    )
                }

                Text(
                    text = "${currentStep + 1}/$SETUP_STEP_COUNT",
                    style = IosTypography.caption1.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.secondaryContent,
                    modifier = Modifier.width(34.dp),
                )
            }

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(260)) { if (forward) it / 4 else -it / 4 } +
                        fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { if (forward) -it / 6 else it / 6 } +
                            fadeOut(tween(160)))
                },
                modifier = Modifier.weight(1f),
                label = "setup_step",
            ) { step ->
                when (step) {
                    0 -> WelcomeStep(
                        languageLabel = if (activeLanguageOption.tag == SYSTEM_DEFAULT) {
                            stringResource(R.string.system_default)
                        } else {
                            activeLanguageOption.nativeName
                        },
                        onChooseLanguage = { showLanguageSheet = true },
                        onGetStarted = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 1
                        },
                    )
                    1 -> PermissionsStep(
                        notificationsGranted = notificationsGranted,
                        audioGranted = audioGranted,
                        onToggleNotifications = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                openNotificationSettings()
                            }
                        },
                        onToggleAudio = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!audioGranted) {
                                audioLauncher.launch(audioPermission)
                            } else {
                                openAppSettings()
                            }
                        },
                        onContinue = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 2
                        },
                    )
                    2 -> PrivacyTermsStep(
                        onAgreeContinue = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 3
                        },
                    )
                    3 -> CommunityStep(
                        onOpenUri = { url -> runCatching { uriHandler.openUri(url) } },
                        onContinue = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentStep = 4
                        },
                    )
                    else -> AllSetStep(
                        onFinish = ::finishSetup,
                    )
                }
            }
        }
    }

    if (showLanguageSheet) {
        AppLanguageBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
        )
    }
}

@Composable
private fun WelcomeStep(
    languageLabel: String,
    onChooseLanguage: () -> Unit,
    onGetStarted: () -> Unit,
) {
    val colors = FresnelTheme.colors
    val iconShape = ContinuousRoundedRectangle(24.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.weight(0.55f))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(84.dp)
                .clip(iconShape)
                .background(colors.elevatedBackground, iconShape)
                .border(
                    width = 0.75.dp,
                    color = colors.separator.copy(alpha = 0.5f),
                    shape = iconShape,
                ),
        ) {
            Image(
                painter = painterResource(R.drawable.simple_tube_one),
                contentDescription = stringResource(R.string.setup_welcome_app_name),
                modifier = Modifier
                    .size(72.dp)
                    .clip(ContinuousRoundedRectangle(20.dp)),
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = stringResource(R.string.setup_welcome_hi_there),
            style = IosTypography.title2.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.3).sp,
            ),
            color = colors.secondaryContent,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.setup_welcome_title),
            style = IosTypography.largeTitle.copy(
                fontSize = 36.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.9).sp,
            ),
            color = colors.content,
        )

        Text(
            text = stringResource(R.string.setup_welcome_app_name),
            style = IosTypography.largeTitle.copy(
                fontSize = 40.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.1).sp,
            ),
            color = colors.accent,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.setup_welcome_tagline),
            style = IosTypography.body.copy(
                fontSize = 17.sp,
                lineHeight = 23.sp,
            ),
            color = colors.secondaryContent,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.elevatedBackground)
                .border(0.5.dp, colors.separator.copy(alpha = 0.5f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
            )
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = IosTypography.caption1.copy(fontWeight = FontWeight.SemiBold),
                color = colors.secondaryContent,
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Language picker pill row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(ContinuousRoundedRectangle(16.dp))
                .background(colors.elevatedBackground)
                .border(
                    width = 0.5.dp,
                    color = colors.separator.copy(alpha = 0.55f),
                    shape = ContinuousRoundedRectangle(16.dp),
                )
                .clickable(onClick = onChooseLanguage)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.14f)),
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_globe),
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.setup_choose_language),
                    style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.content,
                )
                Text(
                    text = stringResource(R.string.setup_choose_language_desc),
                    style = IosTypography.caption1,
                    color = colors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = languageLabel,
                style = IosTypography.subheadline.copy(fontWeight = FontWeight.Medium),
                color = colors.accent,
            )
            Icon(
                painter = painterResource(R.drawable.solar_chevron_right),
                contentDescription = null,
                tint = colors.secondaryContent.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        FresnelButton(
            onClick = onGetStarted,
            emphasis = FresnelEmphasis.Prominent,
            size = FresnelButtonSize.Large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.setup_btn_get_started),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    notificationsGranted: Boolean,
    audioGranted: Boolean,
    onToggleNotifications: () -> Unit,
    onToggleAudio: () -> Unit,
    onContinue: () -> Unit,
) {
    val colors = FresnelTheme.colors
    val heading = buildAnnotatedString {
        append(stringResource(R.string.setup_permissions_title))
        append("\n")
        withStyle(SpanStyle(color = colors.accent)) {
            append(stringResource(R.string.setup_permissions_highlight))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = heading,
            style = IosTypography.largeTitle.copy(
                fontSize = 34.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
            ),
            color = colors.content,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.setup_permissions_desc),
            style = IosTypography.body.copy(lineHeight = 22.sp),
            color = colors.secondaryContent,
        )

        Spacer(modifier = Modifier.height(26.dp))

        FresnelGroupedSection {
            SetupPermissionRow(
                iconRes = R.drawable.solar_bell,
                iconTint = Color(0xFFFF453A),
                title = stringResource(R.string.setup_permission_notifications_title),
                description = if (notificationsGranted) {
                    stringResource(R.string.setup_permission_granted)
                } else {
                    stringResource(R.string.setup_permission_notifications_desc)
                },
                checked = notificationsGranted,
                onClick = onToggleNotifications,
            )
            FresnelHairlineDivider(insetStart = 64.dp)
            SetupPermissionRow(
                iconRes = R.drawable.solar_folder,
                iconTint = Color(0xFF0A84FF),
                title = stringResource(R.string.setup_permission_local_title),
                description = if (audioGranted) {
                    stringResource(R.string.setup_permission_granted)
                } else {
                    stringResource(R.string.setup_permission_local_desc)
                },
                checked = audioGranted,
                onClick = onToggleAudio,
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        FresnelButton(
            onClick = onContinue,
            emphasis = FresnelEmphasis.Prominent,
            size = FresnelButtonSize.Large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.action_next),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SetupPermissionRow(
    iconRes: Int,
    iconTint: Color,
    title: String,
    description: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(ContinuousRoundedRectangle(10.dp))
                .background(iconTint.copy(alpha = 0.16f)),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
            )
            Text(
                text = description,
                style = IosTypography.caption1.copy(lineHeight = 16.sp),
                color = if (checked) colors.accent else colors.secondaryContent,
            )
        }
        ModernSwitch(
            checked = checked,
            onCheckedChange = { onClick() },
        )
    }
}

@Composable
private fun PrivacyTermsStep(
    onAgreeContinue: () -> Unit,
) {
    val colors = FresnelTheme.colors
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val reachedBottom by remember {
        derivedStateOf {
            scrollState.maxValue == 0 || scrollState.value >= (scrollState.maxValue - 24).coerceAtLeast(0)
        }
    }
    var hasScrolledToBottom by remember { mutableStateOf(false) }
    if (reachedBottom) {
        hasScrolledToBottom = true
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (hasScrolledToBottom) -90f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "privacy_chevron",
    )

    val sections = listOf(
        R.string.setup_privacy_heading_1 to R.string.setup_privacy_body_1,
        R.string.setup_privacy_heading_2 to R.string.setup_privacy_body_2,
        R.string.setup_privacy_heading_3 to R.string.setup_privacy_body_3,
        R.string.setup_privacy_heading_4 to R.string.setup_privacy_body_4,
        R.string.setup_privacy_heading_5 to R.string.setup_privacy_body_5,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(ContinuousRoundedRectangle(12.dp))
                    .background(colors.accent.copy(alpha = 0.14f)),
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_shield),
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.setup_privacy_title),
                    style = IosTypography.title1.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                    ),
                    color = colors.content,
                )
                Text(
                    text = stringResource(R.string.setup_privacy_desc),
                    style = IosTypography.caption1,
                    color = colors.secondaryContent,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(ContinuousRoundedRectangle(20.dp))
                .background(colors.elevatedBackground)
                .border(
                    width = 0.5.dp,
                    color = colors.separator.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                    shape = ContinuousRoundedRectangle(20.dp),
                ),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                sections.forEach { (headingRes, bodyRes) ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = stringResource(headingRes),
                            style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.content,
                        )
                        Text(
                            text = stringResource(bodyRes),
                            style = IosTypography.subheadline.copy(lineHeight = 20.sp),
                            color = colors.secondaryContent,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        FresnelButton(
            onClick = {
                if (hasScrolledToBottom) {
                    onAgreeContinue()
                } else {
                    coroutineScope.launch {
                        scrollState.animateScrollTo(scrollState.maxValue, tween(450))
                    }
                }
            },
            emphasis = if (hasScrolledToBottom) FresnelEmphasis.Prominent else FresnelEmphasis.Regular,
            size = FresnelButtonSize.Large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    if (hasScrolledToBottom) R.string.setup_btn_agree_continue
                    else R.string.setup_btn_scroll_to_bottom,
                ),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                painter = painterResource(R.drawable.solar_chevron_down),
                contentDescription = null,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }
    }
}

@Composable
private fun CommunityStep(
    onOpenUri: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val colors = FresnelTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.setup_community_title),
            style = IosTypography.largeTitle.copy(
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
            ),
            color = colors.content,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.setup_community_desc),
            style = IosTypography.body.copy(lineHeight = 22.sp),
            color = colors.secondaryContent,
        )

        Spacer(modifier = Modifier.height(26.dp))

        FresnelGroupedSection {
            SetupLinkRow(
                iconRes = R.drawable.github,
                iconTint = colors.content,
                title = stringResource(R.string.setup_community_github_title),
                subtitle = stringResource(R.string.setup_community_github_desc),
                onClick = { onOpenUri("https://github.com/gumlaybeg/NimbleTune") },
            )
            FresnelHairlineDivider(insetStart = 64.dp)
            SetupLinkRow(
                iconRes = R.drawable.user_rounded_linear,
                iconTint = Color(0xFF0A84FF),
                title = stringResource(R.string.setup_community_dev_title),
                subtitle = stringResource(R.string.setup_community_dev_desc),
                onClick = { onOpenUri("https://github.com/gumlaybeg") },
            )
            FresnelHairlineDivider(insetStart = 64.dp)
            SetupLinkRow(
                iconRes = R.drawable.solar_code,
                iconTint = Color(0xFF30D158),
                title = stringResource(R.string.setup_community_license_title),
                subtitle = stringResource(R.string.setup_community_license_desc),
                onClick = { onOpenUri("https://github.com/gumlaybeg/NimbleTune/blob/main/LICENSE") },
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        FresnelButton(
            onClick = onContinue,
            emphasis = FresnelEmphasis.Prominent,
            size = FresnelButtonSize.Large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.action_next),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SetupLinkRow(
    iconRes: Int,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(ContinuousRoundedRectangle(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
            )
            Text(
                text = subtitle,
                style = IosTypography.caption1,
                color = colors.secondaryContent,
            )
        }
        Icon(
            painter = painterResource(R.drawable.solar_chevron_right),
            contentDescription = null,
            tint = colors.secondaryContent.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun AllSetStep(
    onFinish: () -> Unit,
) {
    val colors = FresnelTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(22.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.15f)),
        ) {
            Icon(
                painter = painterResource(R.drawable.solar_check),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(32.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.setup_all_set_title),
            style = IosTypography.largeTitle.copy(
                fontSize = 36.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.9).sp,
            ),
            color = colors.content,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.setup_all_set_desc),
            style = IosTypography.body.copy(lineHeight = 22.sp),
            color = colors.secondaryContent,
        )

        Spacer(modifier = Modifier.height(26.dp))

        FresnelGroupedSection {
            SetupFeatureRow(
                iconRes = R.drawable.solar_play,
                iconTint = colors.accent,
                title = stringResource(R.string.setup_feature_seamless_title),
                description = stringResource(R.string.setup_feature_seamless_desc),
            )
            FresnelHairlineDivider(insetStart = 64.dp)
            SetupFeatureRow(
                iconRes = R.drawable.solar_block,
                iconTint = Color(0xFFFF9F0A),
                title = stringResource(R.string.setup_feature_adfree_title),
                description = stringResource(R.string.setup_feature_adfree_desc),
            )
            FresnelHairlineDivider(insetStart = 64.dp)
            SetupFeatureRow(
                iconRes = R.drawable.solar_download,
                iconTint = Color(0xFF30D158),
                title = stringResource(R.string.setup_feature_offline_title),
                description = stringResource(R.string.setup_feature_offline_desc),
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        FresnelButton(
            onClick = onFinish,
            emphasis = FresnelEmphasis.Prominent,
            size = FresnelButtonSize.Large,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.setup_btn_start_listening),
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SetupFeatureRow(
    iconRes: Int,
    iconTint: Color,
    title: String,
    description: String,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(ContinuousRoundedRectangle(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IosTypography.headline.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
            )
            Text(
                text = description,
                style = IosTypography.caption1.copy(lineHeight = 16.sp),
                color = colors.secondaryContent,
            )
        }
    }
}