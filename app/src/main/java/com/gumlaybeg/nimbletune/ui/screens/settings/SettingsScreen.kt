package com.gumlaybeg.nimbletune.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.component.ExpressiveSettingGroup
import com.gumlaybeg.nimbletune.ui.component.Material3SettingsItem
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.DebugLogLevel
import com.gumlaybeg.nimbletune.utils.DebugLogManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val fresnelColors = FresnelTheme.colors
    val scrollState = rememberScrollState()
    val collapseThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }
    val titleAlpha = (scrollState.value / collapseThresholdPx).coerceIn(0f, 1f)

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
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = fresnelColors.content,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            ExpressiveSettingGroup(
                title = stringResource(R.string.player_and_audio),
                items = listOf(
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Palette),
                        title = { Text(stringResource(R.string.appearance)) },
                        description = { Text(stringResource(R.string.theme)) },
                        onClick = { navController.navigate("settings/appearance") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.PlayArrow),
                        title = { Text(stringResource(R.string.player_and_audio)) },
                        description = { Text(stringResource(R.string.grp_audio)) },
                        onClick = { navController.navigate("settings/player") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Language),
                        title = { Text(stringResource(R.string.content)) },
                        description = { Text(stringResource(R.string.account)) },
                        onClick = { navController.navigate("settings/content") }
                    )
                )
            )

            ExpressiveSettingGroup(
                title = stringResource(R.string.lyrics_settings_title),
                items = listOf(
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Lyrics),
                        title = { Text(stringResource(R.string.lyrics_settings_title)) },
                        description = { Text(stringResource(R.string.lyrics_settings_desc)) },
                        onClick = { navController.navigate("settings/lyrics") }
                    )
                )
            )

            ExpressiveSettingGroup(
                title = stringResource(R.string.library),
                items = listOf(
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.SdCard),
                        title = { Text(stringResource(R.string.local_player_settings_title)) },
                        description = { Text(stringResource(R.string.auto_scanner_title)) },
                        onClick = { navController.navigate("settings/local") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Storage),
                        title = { Text(stringResource(R.string.storage)) },
                        description = { Text(stringResource(R.string.downloaded_songs)) },
                        onClick = { navController.navigate("settings/storage") }
                    )
                )
            )

            ExpressiveSettingGroup(
                title = stringResource(R.string.prefs_advanced),
                items = listOf(
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Security),
                        title = { Text(stringResource(R.string.privacy)) },
                        description = { Text(stringResource(R.string.pause_listen_history)) },
                        onClick = { navController.navigate("settings/privacy") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Restore),
                        title = { Text(stringResource(R.string.backup_restore)) },
                        description = { Text(stringResource(R.string.backup)) },
                        onClick = { navController.navigate("settings/backup_restore") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.WarningAmber),
                        title = { Text(stringResource(R.string.experimental_settings_title)) },
                        description = { Text(stringResource(R.string.dev_settings_title)) },
                        onClick = { navController.navigate("settings/experimental") }
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.BugReport),
                        title = { Text(stringResource(R.string.debug_logs_title)) },
                        description = {
                            val logs by DebugLogManager.logs.collectAsState()
                            val errCount = logs.count { it.level == DebugLogLevel.ERROR }
                            Text(
                                if (errCount > 0) stringResource(R.string.debug_logs_error_badge, errCount)
                                else stringResource(R.string.debug_logs_desc)
                            )
                        },
                        onClick = { navController.navigate("settings/debug_logs") },
                        modifier = Modifier.testTag("settings_debug_logs_item")
                    ),
                    Material3SettingsItem(
                        icon = rememberVectorPainter(Icons.Rounded.Info),
                        title = { Text(stringResource(R.string.about)) },
                        description = { Text(stringResource(R.string.info)) },
                        onClick = { navController.navigate("settings/about") }
                    )
                )
            )

            Spacer(modifier = Modifier.height(48.dp))
        }

        FresnelTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.settings),
            titleAlpha = titleAlpha,
        )
    }
}