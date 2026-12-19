package com.gumlaybeg.nimbletune.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.constants.AppLanguageKey
import com.gumlaybeg.nimbletune.constants.SYSTEM_DEFAULT
import com.gumlaybeg.nimbletune.ui.fresnel.ContinuousRoundedRectangle
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelGroupedSection
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelHairlineDivider
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelModalBottomSheet
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.IosTypography
import com.gumlaybeg.nimbletune.utils.AppLanguageOption
import com.gumlaybeg.nimbletune.utils.LocaleHelper
import com.gumlaybeg.nimbletune.utils.rememberPreference

@Composable
fun AppLanguageBottomSheet(
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val fresnelColors = FresnelTheme.colors
    val (storedLanguage) = rememberPreference(AppLanguageKey, defaultValue = SYSTEM_DEFAULT)
    val activeTag = remember(storedLanguage) {
        if (storedLanguage != SYSTEM_DEFAULT) LocaleHelper.normalizeTag(storedLanguage)
        else LocaleHelper.getSavedLanguageTag(context)
    }

    FresnelModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = fresnelColors.groupedBackground,
        modifier = Modifier.testTag("app_language_sheet"),
    ) { dismissSheet ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // iOS-style navigation header with centered title & prominent Done pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(fresnelColors.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.solar_globe),
                            contentDescription = null,
                            tint = fresnelColors.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_language),
                        style = IosTypography.title3.copy(fontWeight = FontWeight.Bold),
                        color = fresnelColors.content,
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(50))
                        .background(fresnelColors.elevatedBackground)
                        .clickable { dismissSheet() }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("app_language_done_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.app_language_done),
                        style = IosTypography.subheadline.copy(fontWeight = FontWeight.SemiBold),
                        color = fresnelColors.accent,
                    )
                }
            }

            Text(
                text = stringResource(R.string.app_language_desc),
                style = IosTypography.subheadline,
                color = fresnelColors.secondaryContent,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val systemOption = LocaleHelper.supportedLanguages.first()
                FresnelGroupedSection {
                    IosLanguageRow(
                        option = systemOption,
                        titleOverride = stringResource(R.string.system_default),
                        subtitleOverride = stringResource(R.string.app_language_system_subtitle),
                        selected = activeTag == SYSTEM_DEFAULT,
                        onClick = {
                            LocaleHelper.setAppLanguage(context, SYSTEM_DEFAULT, recreateActivity = true)
                            dismissSheet()
                        },
                    )
                }

                val languageOptions = LocaleHelper.supportedLanguages.drop(1)
                FresnelGroupedSection {
                    languageOptions.forEachIndexed { index, option ->
                        if (index > 0) {
                            FresnelHairlineDivider(insetStart = 18.dp)
                        }
                        IosLanguageRow(
                            option = option,
                            titleOverride = option.nativeName,
                            subtitleOverride = option.englishName,
                            selected = activeTag == option.tag,
                            onClick = {
                                LocaleHelper.setAppLanguage(context, option.tag, recreateActivity = true)
                                dismissSheet()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IosLanguageRow(
    option: AppLanguageOption,
    titleOverride: String,
    subtitleOverride: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val fresnelColors = FresnelTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(ContinuousRoundedRectangle(12.dp))
            .background(
                if (selected) fresnelColors.accent.copy(alpha = if (fresnelColors.isDark) 0.14f else 0.08f)
                else androidx.compose.ui.graphics.Color.Transparent
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("app_language_option_${option.tag}"),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = titleOverride,
                style = IosTypography.body.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 16.sp,
                ),
                color = if (selected) fresnelColors.accent else fresnelColors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitleOverride,
                style = IosTypography.caption.copy(fontSize = 12.5.sp),
                color = fresnelColors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(12.dp))

        AnimatedVisibility(
            visible = selected,
            enter = fadeIn() + scaleIn(spring()),
            exit = fadeOut() + scaleOut(),
        ) {
            Icon(
                painter = painterResource(R.drawable.check_circle_bold_duotone),
                contentDescription = null,
                tint = fresnelColors.accent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
