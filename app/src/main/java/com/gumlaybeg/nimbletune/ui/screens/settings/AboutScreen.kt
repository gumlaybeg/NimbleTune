package com.gumlaybeg.nimbletune.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.BuildConfig
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.component.ExpressiveSettingGroup
import com.gumlaybeg.nimbletune.ui.component.Material3SettingsItem
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val uriHandler = LocalUriHandler.current
    val fresnelColors = FresnelTheme.colors
    val scrollState = rememberScrollState()
    val collapseThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val titleAlpha = (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f)
    val heroShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(52.dp))

            Text(
                text = stringResource(R.string.about),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = fresnelColors.content,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(fresnelColors.elevatedBackground, heroShape)
                    .border(
                        width = 0.5.dp,
                        color = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f),
                        shape = heroShape
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colorResource(R.color.ic_launcher_background), CircleShape)
                        .border(
                            width = 0.5.dp,
                            color = fresnelColors.separator.copy(alpha = 0.45f),
                            shape = CircleShape,
                        ),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(1.35f),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NimbleTune",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = fresnelColors.content
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.FLAVOR}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = fresnelColors.secondaryContent
                    )
                }
                FresnelIconButton(
                    onClick = { uriHandler.openUri("https://github.com/gumlaybeg/NimbleTune") },
                    size = 40.dp,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.github),
                        contentDescription = "GitHub",
                        tint = fresnelColors.content,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            ExpressiveSettingGroup(
                title = stringResource(R.string.info),
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.user_rounded_linear),
                        title = { Text("Developer") },
                        description = { Text("gumlaybeg") },
                        onClick = { uriHandler.openUri("https://github.com/gumlaybeg") }
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_code),
                        title = { Text("GitHub Repository") },
                        description = { Text("gumlaybeg/NimbleTune") },
                        onClick = { uriHandler.openUri("https://github.com/gumlaybeg/NimbleTune") }
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_heart_bold),
                        title = { Text("Special Thanks") },
                        description = { Text("Zion Huang (InnerTune) & Samyak Kamble (Simple-Tube)") },
                        onClick = { uriHandler.openUri("https://github.com/z-huang/InnerTune") }
                    )
                )
            )

            ExpressiveSettingGroup(
                title = "App Information",
                items = listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_history),
                        title = { Text(stringResource(R.string.Changelog)) },
                        description = { Text("View releases, beta builds, and commits") },
                        onClick = { navController.navigate("settings/changelog") }
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_description),
                        title = { Text("License") },
                        description = { Text("GNU General Public License v3.0") },
                        onClick = { uriHandler.openUri("https://github.com/gumlaybeg/NimbleTune/blob/main/LICENSE") }
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.solar_info),
                        title = { Text("Version Code") },
                        trailingContent = { Text(BuildConfig.VERSION_CODE.toString()) }
                    )
                )
            )

            if (BuildConfig.DEBUG) {
                val debugInfo = listOf(
                    "Device: ${Build.BRAND} ${Build.DEVICE} (${Build.MODEL})",
                    "Manufacturer: ${Build.MANUFACTURER}",
                    "Android SDK: ${Build.VERSION.SDK_INT} (${Build.ID})",
                    "ABIs: ${Build.SUPPORTED_ABIS.joinToString()}"
                )
                ExpressiveSettingGroup(
                    title = "Device Info (Debug)",
                    items = debugInfo.map { infoText ->
                        Material3SettingsItem(
                            title = { Text(infoText, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(48.dp))
        }

        FresnelTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.about),
            titleAlpha = titleAlpha,
        )
    }
}