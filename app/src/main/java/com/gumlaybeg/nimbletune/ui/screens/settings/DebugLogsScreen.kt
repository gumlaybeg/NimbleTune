package com.gumlaybeg.nimbletune.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.res.painterResource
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
import com.gumlaybeg.nimbletune.ui.fresnel.GlassEmphasis
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelButtonSize
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelChip
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelIconButton
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTheme
import com.gumlaybeg.nimbletune.ui.fresnel.FresnelTopBar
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

    val fresnelColors = FresnelTheme.colors
    val listState = rememberLazyListState()
    val titleAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 120f).coerceIn(0f, 1f)
        }
    }
    val cardShape = RoundedCornerShape(18.dp)
    val hairlineBorderColor = fresnelColors.separator.copy(alpha = if (fresnelColors.isDark) 0.45f else 0.55f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fresnelColors.groupedBackground)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding() + 56.dp,
                bottom = 32.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        ) {
            item(key = "debug_header") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.debug_logs_title),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = fresnelColors.content,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(fresnelColors.elevatedBackground, cardShape)
                            .border(0.5.dp, hairlineBorderColor, cardShape)
                            .padding(16.dp),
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
                                    fresnelColors.accent.copy(alpha = 0.14f)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (errorCount > 0 || !crashLog.isNullOrBlank()) {
                                        Icon(
                                            imageVector = Icons.Rounded.BugReport,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    } else {
                                        Icon(
                                            painter = painterResource(R.drawable.check_circle_bold_duotone),
                                            contentDescription = null,
                                            tint = fresnelColors.accent,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = fresnelColors.content
                                )
                                Text(
                                    text = stringResource(R.string.debug_logs_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = fresnelColors.secondaryContent
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FresnelButton(
                                onClick = {
                                    copyText("NimbleTune Debug Logs", DebugLogManager.exportAllText(context))
                                },
                                emphasis = GlassEmphasis.Prominent,
                                size = FresnelButtonSize.Medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("debug_logs_copy_all")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(stringResource(R.string.debug_logs_copy_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            FresnelButton(
                                onClick = {
                                    val export = DebugLogManager.exportAllText(context)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "NimbleTune Debug & Error Logs")
                                        putExtra(Intent.EXTRA_TEXT, export)
                                    }
                                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
                                },
                                size = FresnelButtonSize.Medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("debug_logs_share")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(stringResource(R.string.share), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FresnelChip(
                            label = "${stringResource(R.string.debug_logs_filter_all)} (${allLogs.size})",
                            selected = selectedFilter == LogFilterTab.ALL,
                            onClick = { selectedFilter = LogFilterTab.ALL },
                            modifier = Modifier.testTag("debug_filter_all")
                        )
                        FresnelChip(
                            label = "${stringResource(R.string.debug_logs_filter_errors)} ($errorCount)",
                            selected = selectedFilter == LogFilterTab.ERRORS,
                            onClick = { selectedFilter = LogFilterTab.ERRORS },
                            modifier = Modifier.testTag("debug_filter_errors")
                        )
                        FresnelChip(
                            label = "${stringResource(R.string.debug_logs_filter_warnings)} ($warnCount)",
                            selected = selectedFilter == LogFilterTab.WARNINGS,
                            onClick = { selectedFilter = LogFilterTab.WARNINGS },
                            modifier = Modifier.testTag("debug_filter_warnings")
                        )
                    }
                }
            }

            if (!crashLog.isNullOrBlank()) {
                item(key = "crash_report_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(cardShape)
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f), cardShape)
                            .padding(16.dp)
                            .testTag("debug_crash_report_card"),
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
                            FresnelButton(
                                onClick = { copyText("Crash Report", crashLog.orEmpty()) },
                                size = FresnelButtonSize.Small,
                            ) {
                                Text(stringResource(R.string.debug_logs_copy))
                            }
                            FresnelButton(
                                onClick = {
                                    CrashRecorder.clearCrashLog(context)
                                    crashLog = null
                                },
                                destructive = true,
                                size = FresnelButtonSize.Small,
                            ) {
                                Text(stringResource(R.string.debug_logs_clear_crash))
                            }
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item(key = "debug_empty") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .clip(cardShape)
                            .background(fresnelColors.elevatedBackground, cardShape)
                            .border(0.5.dp, hairlineBorderColor, cardShape)
                            .padding(32.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.check_circle_bold_duotone),
                            contentDescription = null,
                            tint = fresnelColors.accent,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = stringResource(R.string.debug_logs_empty),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = fresnelColors.content
                        )
                        Text(
                            text = stringResource(R.string.debug_logs_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = fresnelColors.secondaryContent
                        )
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
                        shape = listItemShape(index = index, total = filteredLogs.size, cornerRadius = 18.dp, innerRadius = 4.dp),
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

        FresnelTopBar(
            onBack = { navController.navigateUp() },
            onBackLongClick = { navController.backToMain() },
            title = stringResource(R.string.debug_logs_title),
            titleAlpha = titleAlpha,
            trailingContent = {
                FresnelIconButton(
                    onClick = {
                        DebugLogManager.clear()
                        CrashRecorder.clearCrashLog(context)
                        crashLog = null
                        Toast.makeText(context, R.string.debug_logs_cleared, Toast.LENGTH_SHORT).show()
                    },
                    size = 40.dp,
                    modifier = Modifier.testTag("debug_logs_clear_all")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.debug_logs_clear_all),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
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
    val fresnelColors = FresnelTheme.colors
    val containerColor = when (entry.level) {
        DebugLogLevel.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.36f)
        DebugLogLevel.WARN -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
        DebugLogLevel.INFO -> fresnelColors.elevatedBackground
    }
    val badgeColor = when (entry.level) {
        DebugLogLevel.ERROR -> MaterialTheme.colorScheme.error
        DebugLogLevel.WARN -> MaterialTheme.colorScheme.tertiary
        DebugLogLevel.INFO -> fresnelColors.accent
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
            .border(0.5.dp, fresnelColors.separator.copy(alpha = 0.4f), shape)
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
                    color = fresnelColors.secondaryContent
                )
                FresnelIconButton(
                    onClick = onCopy,
                    size = 34.dp,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.debug_logs_copy),
                        modifier = Modifier.size(16.dp),
                        tint = fresnelColors.secondaryContent
                    )
                }
            }

            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodyMedium,
                color = fresnelColors.content,
                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(visible = isExpanded && !entry.stackTrace.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = fresnelColors.groupedBackground,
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
                            color = fresnelColors.secondaryContent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}
