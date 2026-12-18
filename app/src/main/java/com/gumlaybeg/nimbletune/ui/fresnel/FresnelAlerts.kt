package com.gumlaybeg.nimbletune.ui.fresnel

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.kyant.backdrop.Backdrop

enum class FresnelAlertButtonLayout { SideBySide, Stacked }
enum class FresnelAlertButtonRole { Default, Cancel, Destructive }

data class FresnelAlertButtonSpec(
    val label: String,
    val onClick: () -> Unit,
    val role: FresnelAlertButtonRole = FresnelAlertButtonRole.Default,
    val enabled: Boolean = true,
)

/**
 * 1:1 Fresnel Alert Dialog matching Apple Cupertino Alert geometry and spring presentation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FresnelAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    buttons: (@Composable RowScope.() -> Unit)? = null,
    scrollableContent: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scale = remember { Animatable(0.85f) }
    val opacity = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 420f))
    }
    LaunchedEffect(Unit) {
        opacity.animateTo(1f, spring(dampingRatio = 1f, stiffness = 500f))
    }

    val hostDensity = LocalDensity.current
    val hostColors = LocalGlassColors.current
    val hostAppearance = LocalGlassAppearance.current
    val hostDimensions = LocalGlassDimensions.current
    val hostTextStyles = LocalFresnelTextStyles.current
    val hostLetterSpacing = LocalFresnelLetterSpacing.current
    val hostShapes = LocalFresnelShapes.current
    val hostSpacing = LocalFresnelSpacing.current

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogView = LocalView.current
        val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (dialogWindow != null) {
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                dialogWindow.setDimAmount(0f)
                @Suppress("DEPRECATION")
                dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    dialogWindow.isStatusBarContrastEnforced = false
                    dialogWindow.isNavigationBarContrastEnforced = false
                }
                dialogWindow.setBackgroundDrawableResource(android.R.color.transparent)
                dialogWindow.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                WindowCompat.getInsetsController(dialogWindow, dialogView).apply {
                    isAppearanceLightStatusBars = !hostColors.isDark
                    isAppearanceLightNavigationBars = !hostColors.isDark
                }
            }
        }

        CompositionLocalProvider(
            LocalDensity provides hostDensity,
            LocalGlassColors provides hostColors,
            LocalGlassAppearance provides hostAppearance,
            LocalGlassDimensions provides hostDimensions,
            LocalFresnelTextStyles provides hostTextStyles,
            LocalFresnelLetterSpacing provides hostLetterSpacing,
            LocalFresnelShapes provides hostShapes,
            LocalFresnelSpacing provides hostSpacing,
        ) {
        val colors = LocalGlassColors.current
        val shape = ContinuousRoundedRectangle(26.dp)
        val scrimAlpha = (if (colors.isDark) 0.40f else 0.24f) * opacity.value

        FresnelTextSelectionHost(
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = onDismissRequest,
                    ),
                contentAlignment = Alignment.Center,
            ) {
            Box(
                modifier = modifier
                    .widthIn(min = 300.dp, max = 400.dp)
                    .fillMaxWidth(0.90f)
                    .wrapContentHeight()
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = opacity.value
                    }
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {},
                    )
                    .clip(shape)
                    .background(colors.elevatedBackground, shape),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .then(if (scrollableContent) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                            .padding(top = 22.dp, start = 20.dp, end = 20.dp, bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (icon != null) {
                            Box(
                                modifier = Modifier.padding(bottom = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                icon()
                            }
                        }

                        if (title != null) {
                            CompositionLocalProvider(LocalContentColor provides colors.content) {
                                ProvideTextStyle(
                                    IosTypography.headline.copy(
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                    )
                                ) {
                                    title()
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        CompositionLocalProvider(LocalContentColor provides colors.secondaryContent) {
                            ProvideTextStyle(
                                IosTypography.subheadline.copy(
                                    textAlign = TextAlign.Center,
                                )
                            ) {
                                content()
                            }
                        }
                    }

                    if (buttons != null) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = colors.separator.copy(alpha = 0.55f),
                        )
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            buttons(this)
                        }
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
fun FresnelAlertButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: FresnelAlertButtonRole = FresnelAlertButtonRole.Default,
    enabled: Boolean = true,
) {
    val colors = LocalGlassColors.current
    val textColor = when {
        !enabled -> colors.tertiaryContent
        role == FresnelAlertButtonRole.Destructive -> colors.destructive
        role == FresnelAlertButtonRole.Cancel -> colors.secondaryContent
        else -> colors.accent
    }

    Box(
        modifier = modifier
            .widthIn(min = 72.dp)
            .heightIn(min = 44.dp)
            .clip(Capsule())
            .clickable(
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = IosTypography.body,
            fontWeight = if (role == FresnelAlertButtonRole.Default) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
        )
    }
}
