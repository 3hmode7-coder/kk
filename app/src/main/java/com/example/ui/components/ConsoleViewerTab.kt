package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.engine.ConsoleLogEntry
import com.example.engine.ConsoleSeverity
import com.example.engine.UrlUtils
import com.example.ui.theme.ConsoleCommand
import com.example.ui.theme.ConsoleError
import com.example.ui.theme.ConsoleInfo
import com.example.ui.theme.ConsoleLog
import com.example.ui.theme.ConsoleWarn
import com.example.ui.theme.DevCyan
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.Status2xx
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal enum class ConsoleLevelFilter(val tagSuffix: String, val label: String) {
    ALL("all", "All"),
    ERROR("error", "Errors"),
    WARN("warn", "Warn"),
    INFO("info", "Info"),
    LOG("log", "Log")
}

internal fun formatConsoleTimestamp(timestampMs: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    return formatter.format(Date(timestampMs))
}

@Composable
internal fun ConsoleTab(
    logs: List<ConsoleLogEntry>,
    onRunCommand: (String) -> Unit,
    onClear: () -> Unit,
    onCopyMessage: (String) -> Unit
) {
    var commandInput by remember { mutableStateOf("") }
    var commandHistory by remember { mutableStateOf<List<String>>(emptyList()) }
    var historyIndex by remember { mutableIntStateOf(-1) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ConsoleLevelFilter.ALL) }
    var isStreamPaused by remember { mutableStateOf(false) }
    var pausedSnapshot by remember { mutableStateOf<List<ConsoleLogEntry>>(emptyList()) }
    var autoScroll by remember { mutableStateOf(true) }

    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    // Freeze displayed log stream when paused without dropping incoming events.
    val displayedSourceLogs = if (isStreamPaused) pausedSnapshot else logs
    val pendingWhilePaused = if (isStreamPaused) (logs.size - pausedSnapshot.size).coerceAtLeast(0) else 0

    // Live per-level counts computed over the displayed stream.
    val errorCount = remember(displayedSourceLogs) {
        displayedSourceLogs.count { it.severity == ConsoleSeverity.ERROR }
    }
    val warnCount = remember(displayedSourceLogs) {
        displayedSourceLogs.count { it.severity == ConsoleSeverity.WARN }
    }
    val infoCount = remember(displayedSourceLogs) {
        displayedSourceLogs.count { it.severity == ConsoleSeverity.INFO }
    }
    val logCount = remember(displayedSourceLogs) {
        displayedSourceLogs.count {
            it.severity == ConsoleSeverity.LOG ||
                it.severity == ConsoleSeverity.COMMAND ||
                it.severity == ConsoleSeverity.RESULT
        }
    }

    val filteredLogs = remember(displayedSourceLogs, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        displayedSourceLogs.filter { entry ->
            val matchesLevel = when (selectedFilter) {
                ConsoleLevelFilter.ALL -> true
                ConsoleLevelFilter.ERROR -> entry.severity == ConsoleSeverity.ERROR
                ConsoleLevelFilter.WARN -> entry.severity == ConsoleSeverity.WARN
                ConsoleLevelFilter.INFO -> entry.severity == ConsoleSeverity.INFO
                ConsoleLevelFilter.LOG -> entry.severity == ConsoleSeverity.LOG ||
                    entry.severity == ConsoleSeverity.COMMAND ||
                    entry.severity == ConsoleSeverity.RESULT
            }
            if (!matchesLevel) {
                false
            } else if (q.isEmpty()) {
                true
            } else {
                entry.message.lowercase(Locale.ROOT).contains(q) ||
                    entry.source.lowercase(Locale.ROOT).contains(q) ||
                    entry.stackTrace.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    LaunchedEffect(filteredLogs.size, autoScroll, isStreamPaused) {
        if (autoScroll && !isStreamPaused && filteredLogs.isNotEmpty()) {
            listState.animateScrollToItem(filteredLogs.lastIndex)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "console_live_pulse")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "console_live_dot_alpha"
    )

    fun submitCommand() {
        val trimmed = commandInput.trim()
        if (trimmed.isNotEmpty()) {
            onRunCommand(trimmed)
            commandHistory = (commandHistory + trimmed).takeLast(40)
            historyIndex = -1
            commandInput = ""
            if (isStreamPaused) {
                isStreamPaused = false
                pausedSnapshot = emptyList()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Real-time stream status & toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = (if (isStreamPaused) ConsoleWarn else Status2xx).copy(alpha = 0.14f),
                modifier = Modifier
                    .border(
                        width = 0.8.dp,
                        color = (if (isStreamPaused) ConsoleWarn else Status2xx).copy(alpha = 0.45f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .testTag("console_live_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(if (isStreamPaused) 1f else liveDotAlpha)
                            .clip(CircleShape)
                            .background(if (isStreamPaused) ConsoleWarn else Status2xx)
                    )
                    Text(
                        text = if (isStreamPaused) {
                            if (pendingWhilePaused > 0) "PAUSED (+$pendingWhilePaused)" else "PAUSED"
                        } else {
                            "LIVE • ${displayedSourceLogs.size}"
                        },
                        style = MonoSmallStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isStreamPaused) ConsoleWarn else Status2xx
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isStreamPaused) {
                            isStreamPaused = false
                            pausedSnapshot = emptyList()
                        } else {
                            pausedSnapshot = logs
                            isStreamPaused = true
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("console_pause_btn")
                ) {
                    Icon(
                        imageVector = if (isStreamPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (isStreamPaused) "Resume live console stream" else "Pause live console stream",
                        tint = if (isStreamPaused) ConsoleWarn else DevCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { autoScroll = !autoScroll },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("console_autoscroll_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.VerticalAlignBottom,
                        contentDescription = if (autoScroll) "Disable auto-scroll" else "Enable auto-scroll",
                        tint = if (autoScroll) Status2xx else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val allText = UrlUtils.formatConsoleLogsAsText(filteredLogs)
                        if (allText.isNotBlank()) {
                            clipboard.setText(AnnotatedString(allText))
                            onCopyMessage("تم نسخ سجل الطرفية (${filteredLogs.size})")
                        }
                    },
                    enabled = filteredLogs.isNotEmpty(),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("console_copy_all_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy console logs",
                        tint = DevCyan,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val allText = UrlUtils.formatConsoleLogsAsText(filteredLogs)
                        if (allText.isNotBlank()) {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Vulpis Dev Console Logs (${filteredLogs.size})")
                                putExtra(Intent.EXTRA_TEXT, allText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Console Logs"))
                        }
                    },
                    enabled = filteredLogs.isNotEmpty(),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("console_export_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Export console logs",
                        tint = Status2xx,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = {
                        pausedSnapshot = emptyList()
                        isStreamPaused = false
                        onClear()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("console_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear console logs",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Real-time search box
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter console output, source, or stack...", style = MonoSmallStyle) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search console output",
                        modifier = Modifier.size(16.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("console_search_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear console search",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                textStyle = MonoSmallStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .testTag("console_search_input")
            )
        }

        // Severity filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ConsoleLevelFilter.entries.forEach { level ->
                val count = when (level) {
                    ConsoleLevelFilter.ALL -> displayedSourceLogs.size
                    ConsoleLevelFilter.ERROR -> errorCount
                    ConsoleLevelFilter.WARN -> warnCount
                    ConsoleLevelFilter.INFO -> infoCount
                    ConsoleLevelFilter.LOG -> logCount
                }
                val accent = when (level) {
                    ConsoleLevelFilter.ALL -> DevCyan
                    ConsoleLevelFilter.ERROR -> ConsoleError
                    ConsoleLevelFilter.WARN -> ConsoleWarn
                    ConsoleLevelFilter.INFO -> ConsoleInfo
                    ConsoleLevelFilter.LOG -> ConsoleLog
                }
                FilterChip(
                    selected = selectedFilter == level,
                    onClick = { selectedFilter = level },
                    label = {
                        Text(
                            text = "${level.label} ($count)",
                            style = MonoSmallStyle,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = accent
                    ),
                    modifier = Modifier.testTag("console_filter_${level.tagSuffix}")
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        // Live console stream list
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (displayedSourceLogs.isEmpty()) {
                            "Listening for live JavaScript console output (log, warn, error, uncaught exceptions) from the active page."
                        } else {
                            "No console entries match the current filter."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("console_log_list"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredLogs, key = { it.id }) { entry ->
                            ConsoleLogRow(
                                entry = entry,
                                onCopy = {
                                    val txt = if (entry.stackTrace.isNotBlank()) {
                                        "${entry.message}\n${entry.stackTrace}"
                                    } else {
                                        entry.message
                                    }
                                    clipboard.setText(AnnotatedString(txt))
                                    onCopyMessage("تم نسخ سطر الطرفية")
                                }
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        // Bottom JS REPL with command history navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    placeholder = { Text("> console.log(document.title)", style = MonoSmallStyle) },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitCommand() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("console_repl_input")
                )
            }
            if (commandHistory.isNotEmpty()) {
                IconButton(
                    onClick = {
                        val nextIdx = if (historyIndex == -1) {
                            commandHistory.lastIndex
                        } else {
                            (historyIndex - 1).coerceAtLeast(0)
                        }
                        historyIndex = nextIdx
                        commandInput = commandHistory[nextIdx]
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("console_history_prev_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Previous command",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (historyIndex >= 0 && historyIndex < commandHistory.lastIndex) {
                            historyIndex += 1
                            commandInput = commandHistory[historyIndex]
                        } else {
                            historyIndex = -1
                            commandInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("console_history_next_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Next command",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(
                onClick = { submitCommand() },
                modifier = Modifier
                    .size(44.dp)
                    .testTag("console_run_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Run JavaScript",
                    tint = DevCyan
                )
            }
        }
    }
}

@Composable
private fun ConsoleLogRow(
    entry: ConsoleLogEntry,
    onCopy: () -> Unit
) {
    val color = when (entry.severity) {
        ConsoleSeverity.ERROR -> ConsoleError
        ConsoleSeverity.WARN -> ConsoleWarn
        ConsoleSeverity.INFO -> ConsoleInfo
        ConsoleSeverity.COMMAND -> ConsoleCommand
        ConsoleSeverity.RESULT -> Status2xx
        ConsoleSeverity.LOG -> MaterialTheme.colorScheme.onSurface
    }
    val badgeLabel = when (entry.severity) {
        ConsoleSeverity.COMMAND -> "CMD"
        ConsoleSeverity.RESULT -> "RES"
        ConsoleSeverity.ERROR -> "ERR"
        ConsoleSeverity.WARN -> "WRN"
        ConsoleSeverity.INFO -> "INF"
        ConsoleSeverity.LOG -> "LOG"
    }
    val timestampText = remember(entry.timestamp) { formatConsoleTimestamp(entry.timestamp) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.8.dp,
                color = color.copy(alpha = 0.28f),
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("console_entry_${entry.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = color.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MonoSmallStyle,
                            fontWeight = FontWeight.Bold,
                            color = color,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = timestampText,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.source.isNotBlank()) {
                        val sourceLabel = if (entry.lineNumber > 0) {
                            "${entry.source}:${entry.lineNumber}"
                        } else {
                            entry.source
                        }
                        Text(
                            text = sourceLabel,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("console_copy_entry_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy log line",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = entry.message,
                        style = MonoCodeStyle,
                        color = color
                    )
                    if (entry.stackTrace.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = entry.stackTrace,
                                style = MonoSmallStyle,
                                color = ConsoleError.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
