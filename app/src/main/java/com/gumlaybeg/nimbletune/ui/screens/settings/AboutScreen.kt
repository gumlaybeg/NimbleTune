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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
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
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioIconButton
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTheme
import com.gumlaybeg.nimbletune.ui.glasmio.GlasmioTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val uriHandler = LocalUriHandler.current
    val glasmioColors = GlasmioTheme.colors
    val scrollState = rememberScrollState()
    val collapseThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val titleAlpha = (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f)
    val heroShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glasmioColors.groupedBackground)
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
                color = glasmioColors.content,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(glasmioColors.elevatedBackground, heroShape)
                    .border(
                        width = 0.5.dp,
                        color = glasmioColors.separator.copy(alpha = if (glasmioColors.isDark) 0.45f else 0.55f),
                        shape = heroShape
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.simple_tube_one),
                    contentDescription = null,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NimbleTune",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = glasmioColors.content
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.FLAVOR}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = glasmioColors.secondaryContent
                    )
                }
                GlasmioIconButton(
                    onClick = { uriHandler.openUri("https://github.com/gumlaybeg/NimbleTune") },
                    size = 40.dp,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.github),
                        contentDescription = "GitHub",
                        tint = glasmioColors.content,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            ExpressiveSettingGroup(
                title = stringResource(R.string.info),
                items = listOf(
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Person),
                        title = { Text("Developer") },
                        description = { Text("gumlaybeg") },
                        onClick = { uriHandler.openUri("https://github.com/gumlaybeg") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Code),
                        title = { Text("GitHub Repository") },
                        description = { Text("gumlaybeg/NimbleTune") },
                        onClick = { uriHandler.openUri("https://github.com/gumlaybeg/NimbleTune") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Favorite),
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
                        icon = rememberVectorPainter(Icons.Rounded.History),
                        title = { Text(stringResource(R.string.Changelog)) },
                        description = { Text("View releases, beta builds, and commits") },
                        onClick = { navController.navigate("settings/changelog") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Description),
                        title = { Text("License") },
                        description = { Text("GNU General Public License v3.0") },
                        onClick = { uriHandler.openUri("https://github.com/gumlaybeg/NimbleTune/blob/main/LICENSE") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Info),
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

        GlasmioTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.about),
            titleAlpha = titleAlpha,
        )
    }
}