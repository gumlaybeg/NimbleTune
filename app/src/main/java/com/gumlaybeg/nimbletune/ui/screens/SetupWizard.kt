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
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AppLanguageKey
import com.gumlaybeg.nimbletune.constants.FirstSetupPassed
import com.gumlaybeg.nimbletune.constants.SYSTEM_DEFAULT
import com.gumlaybeg.nimbletune.ui.component.AppLanguageBottomSheet
import com.gumlaybeg.nimbletune.ui.component.ModernSwitch
import com.gumlaybeg.nimbletune.ui.component.glassLiftSquash
import com.gumlaybeg.nimbletune.ui.fresnel.ContinuousRoundedRectangle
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

    val screenBackground = if (currentStep == 0 || currentStep == 2 || currentStep == 4) {
        if (colors.isDark) Color.Black else Color.White
    } else {
        colors.groupedBackground
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBackground),
    ) {
        // Subtle Apple Music top wash on Welcome / Ready screens
        if (currentStep == 0 || currentStep == 4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            1f to Color.Transparent,
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Minimal iOS top bar: borderless "< Back" + UIPageControl dots
            IosOnboardingTopBar(
                currentStep = currentStep,
                totalSteps = SETUP_STEP_COUNT,
                onBack = {
                    if (currentStep > 0) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentStep -= 1
                    }
                },
            )

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(280)) { if (forward) it / 3 else -it / 3 } +
                        fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { if (forward) -it / 4 else it / 4 } +
                            fadeOut(tween(150)))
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
private fun IosOnboardingTopBar(
    currentStep: Int,
    totalSteps: Int,
    onBack: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 12.dp),
    ) {
        if (currentStep > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.solar_chevron_left),
                    contentDescription = stringResource(R.string.action_back),
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.action_back),
                    style = IosTypography.body.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = colors.accent,
                )
            }
        }

        // Authentic UIPageControl dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.Center),
        ) {
            repeat(totalSteps) { index ->
                val isSelected = index == currentStep
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 16.dp else 6.dp,
                    animationSpec = tween(220),
                    label = "page_dot_w_$index",
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        colors.accent
                    } else {
                        colors.secondaryContent.copy(alpha = 0.28f)
                    },
                    animationSpec = tween(220),
                    label = "page_dot_c_$index",
                )
                Box(
                    modifier = Modifier
                        .size(width = dotWidth, height = 6.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
        }
    }
}

/**
 * Apple Music / OBWelcomeController primary rounded-rectangle tray button (50dp height, 14dp continuous corners).
 */
@Composable
private fun IosOnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prominent: Boolean = true,
) {
    val colors = FresnelTheme.colors
    val shape = ContinuousRoundedRectangle(14.dp)
    val bg = if (prominent) colors.accent else colors.systemGray5
    val fg = when {
        !prominent -> colors.content
        bg.luminance() > 0.65f -> Color.Black
        else -> Color.White
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .glassLiftSquash(
                interactionSource = interactionSource,
                liftScale = 1.015f,
                pressScale = 0.975f,
                squashStrength = 0.025f,
            )
            .clip(shape)
            .background(bg, shape)
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Text(
            text = text,
            style = IosTypography.headline.copy(
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = fg,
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
    val iconShape = ContinuousRoundedRectangle(20.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            .padding(bottom = 24.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(modifier = Modifier.height(18.dp))

            // Centered iOS App Icon Squircle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(78.dp)
                    .shadow(
                        elevation = if (colors.isDark) 0.dp else 12.dp,
                        shape = iconShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.18f),
                    )
                    .clip(iconShape)
                    .background(colorResource(R.color.ic_launcher_background), iconShape)
                    .border(0.5.dp, colors.separator.copy(alpha = 0.45f), iconShape),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.setup_welcome_app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(1.35f),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Centered Apple Music Welcome Title
            Text(
                text = "${stringResource(R.string.setup_welcome_title)}\n${stringResource(R.string.setup_welcome_app_name)}",
                style = IosTypography.largeTitle.copy(
                    fontSize = 33.sp,
                    lineHeight = 37.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                ),
                color = colors.content,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.setup_welcome_tagline),
                style = IosTypography.subheadline.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = colors.secondaryContent,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Spacer(modifier = Modifier.height(30.dp))

            // Authentic borderless iOS OBWelcomeController feature callouts
            Column(
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AppleWelcomeFeatureItem(
                    iconRes = R.drawable.solar_play,
                    tint = colors.accent,
                    title = stringResource(R.string.setup_feature_seamless_title),
                    description = stringResource(R.string.setup_feature_seamless_desc),
                )
                AppleWelcomeFeatureItem(
                    iconRes = R.drawable.solar_block,
                    tint = colors.accent,
                    title = stringResource(R.string.setup_feature_adfree_title),
                    description = stringResource(R.string.setup_feature_adfree_desc),
                )
                AppleWelcomeFeatureItem(
                    iconRes = R.drawable.solar_download,
                    tint = colors.accent,
                    title = stringResource(R.string.setup_feature_offline_title),
                    description = stringResource(R.string.setup_feature_offline_desc),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
        }

        // Clean single-row iOS language selector cell
        val langShape = ContinuousRoundedRectangle(12.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(langShape)
                .background(colors.groupedBackground)
                .border(0.5.dp, colors.separator.copy(alpha = 0.4f), langShape)
                .clickable(onClick = onChooseLanguage)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.solar_globe),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.setup_choose_language),
                style = IosTypography.subheadline.copy(fontWeight = FontWeight.Medium),
                color = colors.content,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = languageLabel,
                style = IosTypography.subheadline,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                painter = painterResource(R.drawable.solar_chevron_right),
                contentDescription = null,
                tint = colors.secondaryContent.copy(alpha = 0.55f),
                modifier = Modifier.size(14.dp),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        IosOnboardingPrimaryButton(
            text = stringResource(R.string.setup_btn_get_started),
            onClick = onGetStarted,
        )
    }
}

@Composable
private fun AppleWelcomeFeatureItem(
    @DrawableRes iconRes: Int,
    tint: Color,
    title: String,
    description: String,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(28.dp),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = IosTypography.subheadline.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.content,
            )
            Text(
                text = description,
                style = IosTypography.subheadline.copy(
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryContent,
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.setup_permissions_title),
            style = IosTypography.largeTitle.copy(
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp,
            ),
            color = colors.content,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.setup_permissions_desc),
            style = IosTypography.subheadline.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(26.dp))

        FresnelGroupedSection {
            IosPermissionCell(
                iconRes = R.drawable.solar_bell,
                badgeColor = Color(0xFFFF3B30),
                title = stringResource(R.string.setup_permission_notifications_title),
                description = if (notificationsGranted) {
                    stringResource(R.string.setup_permission_granted)
                } else {
                    stringResource(R.string.setup_permission_notifications_desc)
                },
                checked = notificationsGranted,
                onClick = onToggleNotifications,
            )
            FresnelHairlineDivider(insetStart = 58.dp)
            IosPermissionCell(
                iconRes = R.drawable.solar_folder,
                badgeColor = Color(0xFF007AFF),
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

        IosOnboardingPrimaryButton(
            text = stringResource(R.string.action_next),
            onClick = onContinue,
        )
    }
}

@Composable
private fun IosPermissionCell(
    @DrawableRes iconRes: Int,
    badgeColor: Color,
    title: String,
    description: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Authentic 29dp iOS Settings squircle badge
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(29.dp)
                .clip(ContinuousRoundedRectangle(7.dp))
                .background(badgeColor),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IosTypography.body.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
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

    val sections = listOf(
        R.string.setup_privacy_heading_1 to R.string.setup_privacy_body_1,
        R.string.setup_privacy_heading_2 to R.string.setup_privacy_body_2,
        R.string.setup_privacy_heading_3 to R.string.setup_privacy_body_3,
        R.string.setup_privacy_heading_4 to R.string.setup_privacy_body_4,
        R.string.setup_privacy_heading_5 to R.string.setup_privacy_body_5,
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Classic Apple Data & Privacy blue/accent shield emblem
        Icon(
            painter = painterResource(R.drawable.solar_shield),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(36.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.setup_privacy_title),
            style = IosTypography.title1.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
            ),
            color = colors.content,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.setup_privacy_desc),
            style = IosTypography.caption1,
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        val cardShape = ContinuousRoundedRectangle(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(cardShape)
                .background(colors.groupedBackground, cardShape)
                .border(0.5.dp, colors.separator.copy(alpha = 0.4f), cardShape),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                sections.forEach { (headingRes, bodyRes) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(headingRes),
                            style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.content,
                        )
                        Text(
                            text = stringResource(bodyRes),
                            style = IosTypography.footnote.copy(lineHeight = 18.sp),
                            color = colors.secondaryContent,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        IosOnboardingPrimaryButton(
            text = stringResource(
                if (hasScrolledToBottom) R.string.setup_btn_agree_continue
                else R.string.setup_btn_scroll_to_bottom,
            ),
            prominent = hasScrolledToBottom,
            onClick = {
                if (hasScrolledToBottom) {
                    onAgreeContinue()
                } else {
                    coroutineScope.launch {
                        scrollState.animateScrollTo(scrollState.maxValue, tween(450))
                    }
                }
            },
        )
    }
}

@Composable
private fun CommunityStep(
    onOpenUri: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val colors = FresnelTheme.colors

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.setup_community_title),
            style = IosTypography.largeTitle.copy(
                fontSize = 30.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp,
            ),
            color = colors.content,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.setup_community_desc),
            style = IosTypography.subheadline.copy(
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(26.dp))

        FresnelGroupedSection {
            IosLinkCell(
                iconRes = R.drawable.github,
                badgeColor = Color(0xFF2C2C2E),
                title = stringResource(R.string.setup_community_github_title),
                subtitle = stringResource(R.string.setup_community_github_desc),
                onClick = { onOpenUri("https://github.com/gumlaybeg/NimbleTune") },
            )
            FresnelHairlineDivider(insetStart = 58.dp)
            IosLinkCell(
                iconRes = R.drawable.user_rounded_linear,
                badgeColor = Color(0xFF007AFF),
                title = stringResource(R.string.setup_community_dev_title),
                subtitle = stringResource(R.string.setup_community_dev_desc),
                onClick = { onOpenUri("https://github.com/gumlaybeg") },
            )
            FresnelHairlineDivider(insetStart = 58.dp)
            IosLinkCell(
                iconRes = R.drawable.solar_code,
                badgeColor = Color(0xFF34C759),
                title = stringResource(R.string.setup_community_license_title),
                subtitle = stringResource(R.string.setup_community_license_desc),
                onClick = { onOpenUri("https://github.com/gumlaybeg/NimbleTune/blob/main/LICENSE") },
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        IosOnboardingPrimaryButton(
            text = stringResource(R.string.action_next),
            onClick = onContinue,
        )
    }
}

@Composable
private fun IosLinkCell(
    @DrawableRes iconRes: Int,
    badgeColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(29.dp)
                .clip(ContinuousRoundedRectangle(7.dp))
                .background(badgeColor),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = IosTypography.body.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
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
            tint = colors.secondaryContent.copy(alpha = 0.55f),
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun AllSetStep(
    onFinish: () -> Unit,
) {
    val colors = FresnelTheme.colors

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
            .padding(bottom = 24.dp),
    ) {
        Spacer(modifier = Modifier.weight(0.85f))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.14f)),
        ) {
            Icon(
                painter = painterResource(R.drawable.solar_check),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(36.dp),
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.setup_all_set_title),
            style = IosTypography.largeTitle.copy(
                fontSize = 34.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
            ),
            color = colors.content,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.setup_all_set_desc),
            style = IosTypography.body.copy(
                fontSize = 16.sp,
                lineHeight = 22.sp,
            ),
            color = colors.secondaryContent,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.weight(1f))

        IosOnboardingPrimaryButton(
            text = stringResource(R.string.setup_btn_start_listening),
            onClick = onFinish,
        )
    }
}