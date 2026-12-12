package com.gumlaybeg.nimbletune.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.gumlaybeg.nimbletune.ui.component.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import com.gumlaybeg.nimbletune.ui.component.IconButton
import androidx.compose.material3.MaterialTheme
import com.gumlaybeg.nimbletune.ui.component.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.gumlaybeg.nimbletune.ui.component.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import com.gumlaybeg.nimbletune.ui.component.glassContainerColor
import com.gumlaybeg.nimbletune.ui.component.glassTopAppBarColors
import com.gumlaybeg.nimbletune.ui.component.glassTopBarSurface
import com.gumlaybeg.nimbletune.ui.component.interactiveGlassSurface
import com.gumlaybeg.nimbletune.ui.component.pointerGlassLiftSquash
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.gumlaybeg.nimbletune.LocalPlayerAwareWindowInsets
import com.gumlaybeg.nimbletune.R
import com.gumlaybeg.nimbletune.ui.component.listItemShape
import com.gumlaybeg.nimbletune.ui.utils.backToMain
import com.gumlaybeg.nimbletune.utils.CrashRecorder
import com.gumlaybeg.nimbletune.utils.DebugLogEntry
import com.gumlaybeg.nimbletune.utils.DebugLogLevel
import com.gumlaybeg.nimbletune.utils.DebugLogManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogFilterTab {
    ALL,
    ERRORS,
    WARNINGS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugLogsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val allLogs by DebugLogManager.logs.collectAsState()
    var crashLog by remember { mutableStateOf(CrashRecorder.getCrashLog(context)) }
    var selectedFilter by remember { mutableStateOf(LogFilterTab.ALL) }
    var crashExpanded by remember { mutableStateOf(false) }
    val expandedIds = remember { mutableStateMapOf<Long, Boolean>() }

    val errorCount = remember(allLogs) { allLogs.count { it.level == DebugLogLevel.ERROR } }
    val warnCount = remember(allLogs) { allLogs.count { it.level == DebugLogLevel.WARN } }

    val filteredLogs = remember(allLogs, selectedFilter) {
        when (selectedFilter) {
            LogFilterTab.ALL -> allLogs
            LogFilterTab.ERRORS -> allLogs.filter { it.level == DebugLogLevel.ERROR }
            LogFilterTab.WARNINGS -> allLogs.filter { it.level == DebugLogLevel.WARN }
        }
    }

    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }

    fun copyText(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, R.string.debug_logs_copied, Toast.LENGTH_SHORT).show()
    }

    val screenBackdrop = rememberLayerBackdrop()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                top = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding(),
                bottom = 32.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .layerBackdrop(screenBackdrop)
        ) {
            item(key = "debug_header") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.debug_logs_title),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerGlassLiftSquash()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (errorCount > 0 || !crashLog.isNullOrBlank()) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (errorCount > 0 || !crashLog.isNullOrBlank()) {
                                                Icons.Rounded.BugReport
                                            } else {
                                                Icons.Rounded.CheckCircle
                                            },
                                            contentDescription = null,
                                            tint = if (errorCount > 0 || !crashLog.isNullOrBlank()) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            }
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(
                                            R.string.debug_logs_summary,
                                            errorCount,
                                            warnCount,
                                            allLogs.size
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = stringResource(R.string.debug_logs_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        copyText("NimbleTune Debug Logs", DebugLogManager.exportAllText(context))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("debug_logs_copy_all")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.debug_logs_copy_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val export = DebugLogManager.exportAllText(context)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "NimbleTune Debug & Error Logs")
                                            putExtra(Intent.EXTRA_TEXT, export)
                                        }
                                        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("debug_logs_share")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.share), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = selectedFilter == LogFilterTab.ALL,
                            onClick = { selectedFilter = LogFilterTab.ALL },
                            label = { Text("${stringResource(R.string.debug_logs_filter_all)} (${allLogs.size})") },
                            modifier = Modifier.testTag("debug_filter_all")
                        )
                        FilterChip(
                            selected = selectedFilter == LogFilterTab.ERRORS,
                            onClick = { selectedFilter = LogFilterTab.ERRORS },
                            label = { Text("${stringResource(R.string.debug_logs_filter_errors)} ($errorCount)") },
                            modifier = Modifier.testTag("debug_filter_errors")
                        )
                        FilterChip(
                            selected = selectedFilter == LogFilterTab.WARNINGS,
                            onClick = { selectedFilter = LogFilterTab.WARNINGS },
                            label = { Text("${stringResource(R.string.debug_logs_filter_warnings)} ($warnCount)") },
                            modifier = Modifier.testTag("debug_filter_warnings")
                        )
                    }
                }
            }

            if (!crashLog.isNullOrBlank()) {
                item(key = "crash_report_card") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debug_crash_report_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { crashExpanded = !crashExpanded }
                                    .padding(vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.debug_logs_last_crash),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (crashExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }

                            AnimatedVisibility(visible = crashExpanded) {
                                SelectionContainer {
                                    Text(
                                        text = crashLog.orEmpty(),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { copyText("Crash Report", crashLog.orEmpty()) }) {
                                    Text(stringResource(R.string.debug_logs_copy))
                                }
                                TextButton(
                                    onClick = {
                                        CrashRecorder.clearCrashLog(context)
                                        crashLog = null
                                    }
                                ) {
                                    Text(stringResource(R.string.debug_logs_clear_crash))
                                }
                            }
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item(key = "debug_empty") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.debug_logs_empty),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.debug_logs_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredLogs,
                    key = { _, item -> item.id }
                ) { index, entry ->
                    val isExpanded = expandedIds[entry.id] == true
                    DebugLogEntryRow(
                        entry = entry,
                        formattedTime = timeFormatter.format(Date(entry.timestampMs)),
                        isExpanded = isExpanded,
                        shape = listItemShape(index = index, total = filteredLogs.size),
                        onToggleExpand = { expandedIds[entry.id] = !isExpanded },
                        onCopy = {
                            val txt = buildString {
                                append("[${entry.level.label}] [${entry.tag}] ${entry.message}")
                                if (!entry.stackTrace.isNullOrBlank()) {
                                    appendLine()
                                    append(entry.stackTrace)
                                }
                            }
                            copyText("Log Entry", txt)
                        }
                    )
                }
            }
        }

        TopAppBar(
            title = { },
            navigationIcon = {
                com.gumlaybeg.nimbletune.ui.component.IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        DebugLogManager.clear()
                        CrashRecorder.clearCrashLog(context)
                        crashLog = null
                        Toast.makeText(context, R.string.debug_logs_cleared, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("debug_logs_clear_all")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.debug_logs_clear_all)
                    )
                }
            },
            colors = glassTopAppBarColors(),
            modifier = Modifier.glassTopBarSurface(screenBackdrop),
            scrollBehavior = scrollBehavior
        )
    }
}

@Composable
private fun DebugLogEntryRow(
    entry: DebugLogEntry,
    formattedTime: String,
    isExpanded: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    onToggleExpand: () -> Unit,
    onCopy: () -> Unit,
) {
    val containerColor = when (entry.level) {
        DebugLogLevel.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.36f)
        DebugLogLevel.WARN -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
        DebugLogLevel.INFO -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val badgeColor = when (entry.level) {
        DebugLogLevel.ERROR -> MaterialTheme.colorScheme.error
        DebugLogLevel.WARN -> MaterialTheme.colorScheme.tertiary
        DebugLogLevel.INFO -> MaterialTheme.colorScheme.primary
    }
    val levelIcon = when (entry.level) {
        DebugLogLevel.ERROR -> Icons.Rounded.ErrorOutline
        DebugLogLevel.WARN -> Icons.Rounded.WarningAmber
        DebugLogLevel.INFO -> Icons.Rounded.Info
    }

    Surface(
        shape = shape,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onToggleExpand)
            .testTag("debug_log_item_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = levelIcon,
                    contentDescription = entry.level.label,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = entry.tag,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.debug_logs_copy),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(visible = isExpanded && !entry.stackTrace.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = entry.stackTrace.orEmpty(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
