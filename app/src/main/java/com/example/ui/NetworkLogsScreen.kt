package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.engine.NetworkPartitioner
import com.example.engine.NetworkRequestLog
import com.example.engine.PythonCodeGenerator
import com.example.engine.SiteConnectionGroup
import com.example.engine.UrlUtils
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status3xx
import com.example.ui.theme.Status4xx
import com.example.ui.theme.Status5xx
import com.example.ui.theme.StatusBlocked
import com.example.ui.theme.StatusPending
import com.example.ui.theme.VulpisAmbientCanvas
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StatusCategoryFilter(val label: String) {
    ALL("الكل"),
    SUCCESS("2xx"),
    REDIRECT("3xx"),
    ERROR("4xx / 5xx"),
    BLOCKED("محظور"),
    OKHTTP("OkHttp")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkLogsScreen(
    logs: List<NetworkRequestLog>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectLog: (String) -> Unit,
    onCaptureSampleOkHttp: () -> Unit,
    onClearAllLogs: () -> Unit,
    onNavigateBack: () -> Unit,
    onCopyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val strings = LocalAppStrings.current
    var statusFilter by remember { mutableStateOf(StatusCategoryFilter.ALL) }
    var showDomainAnalytics by remember { mutableStateOf(false) }
    var groupBySite by remember { mutableStateOf(false) }
    var collapsedHosts by remember { mutableStateOf<Set<String>>(emptySet()) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun copyAndNotify(text: String, message: String) {
        clipboard.setText(AnnotatedString(text))
        onCopyMessage(message)
        scope.launch {
            snackbarHostState.showSnackbar(message)
        }
    }

    val filteredLogs = remember(logs, statusFilter) {
        if (statusFilter == StatusCategoryFilter.ALL) {
            logs
        } else {
            logs.filter { log ->
                when (statusFilter) {
                    StatusCategoryFilter.ALL -> true
                    StatusCategoryFilter.SUCCESS -> (log.statusCode ?: 0) in 200..299
                    StatusCategoryFilter.REDIRECT -> (log.statusCode ?: 0) in 300..399
                    StatusCategoryFilter.ERROR -> (log.statusCode ?: 0) >= 400 || log.probeError != null
                    StatusCategoryFilter.BLOCKED -> log.isBlocked
                    StatusCategoryFilter.OKHTTP -> log.captureSource == "OKHTTP_INTERCEPTOR"
                }
            }
        }
    }

    val siteGroups = remember(filteredLogs, groupBySite) {
        if (groupBySite) NetworkPartitioner.partitionLogsByWebsite(filteredLogs) else emptyList()
    }

    val (successCount, errorCount, blockedCount) = remember(logs) {
        var succ = 0
        var err = 0
        var blk = 0
        for (i in logs.indices) {
            val item = logs[i]
            val code = item.statusCode ?: 0
            if (code in 200..299) succ++
            if (code >= 400 || item.probeError != null) err++
            if (item.isBlocked) blk++
        }
        Triple(succ, err, blk)
    }

    VulpisAmbientCanvas(modifier = modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("network_logs_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة للمتصفح"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = strings.networkLogsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Room DB • ${filteredLogs.size}",
                            style = MonoSmallStyle,
                            color = DevCyan
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDomainAnalytics = !showDomainAnalytics },
                        enabled = logs.isNotEmpty(),
                        modifier = Modifier.testTag("network_logs_domains_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "تحليل النطاقات",
                            tint = if (showDomainAnalytics) EmberOrange else DevCyan
                        )
                    }
                    IconButton(
                        onClick = {
                            val summary = UrlUtils.formatNetworkLogsSummary(filteredLogs)
                            if (summary.isNotBlank()) {
                                copyAndNotify(summary, "تم نسخ ${filteredLogs.size} اتصال إلى الحافظة")
                            }
                        },
                        enabled = filteredLogs.isNotEmpty(),
                        modifier = Modifier.testTag("network_logs_copy_all_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ جميع سجلات الشبكة",
                            tint = if (filteredLogs.isNotEmpty()) DevCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val pyScript = PythonCodeGenerator.generateBatchScript(filteredLogs)
                            if (pyScript.isNotBlank()) {
                                copyAndNotify(pyScript, strings.pythonCopiedMessage)
                            }
                        },
                        enabled = filteredLogs.isNotEmpty(),
                        modifier = Modifier.testTag("network_logs_export_python_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Code,
                            contentDescription = strings.actionCopyPython,
                            tint = if (filteredLogs.isNotEmpty()) Color(0xFFFACC15) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val harJson = UrlUtils.buildHarExportJson(filteredLogs)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "Vulpis Dev HAR 1.2 (${filteredLogs.size} requests)")
                                putExtra(Intent.EXTRA_TEXT, harJson)
                            }
                            context.startActivity(Intent.createChooser(intent, "تصدير ومشاركة HAR 1.2"))
                        },
                        enabled = filteredLogs.isNotEmpty(),
                        modifier = Modifier.testTag("network_logs_export_har_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "تصدير HAR 1.2 ومشاركته",
                            tint = if (filteredLogs.isNotEmpty()) Status2xx else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onCaptureSampleOkHttp,
                        modifier = Modifier.testTag("network_logs_capture_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.NetworkPing,
                            contentDescription = "التقاط اتصال HTTP عبر OkHttp",
                            tint = DevCyan
                        )
                    }
                    IconButton(
                        onClick = onClearAllLogs,
                        enabled = logs.isNotEmpty(),
                        modifier = Modifier.testTag("network_logs_clear_all_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "مسح جميع سجلات قاعدة البيانات"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Summary Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatTile(strings.networkStatTotal, logs.size.toString(), DevCyan, Modifier.weight(1f))
                    SummaryStatTile(strings.networkStatSuccess, successCount.toString(), Status2xx, Modifier.weight(1f))
                    SummaryStatTile(strings.networkStatErrors, errorCount.toString(), Status5xx, Modifier.weight(1f))
                    SummaryStatTile(strings.networkStatBlocked, blockedCount.toString(), StatusBlocked, Modifier.weight(1f))
                }

                // Room SQLite Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(strings.networkLogsSearchHint, style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "مسح البحث", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    textStyle = MonoCodeStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .testTag("network_logs_screen_search")
                )

                // Status Filter Chips + Website Grouping Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = groupBySite,
                        onClick = { groupBySite = !groupBySite },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AccountTree,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (groupBySite) "${strings.networkGroupBySite} (${siteGroups.size})" else strings.networkGroupBySite,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrivateViolet.copy(alpha = 0.24f),
                            selectedLabelColor = PrivateViolet
                        ),
                        modifier = Modifier.testTag("network_logs_group_by_site_chip")
                    )
                    StatusCategoryFilter.entries.forEach { category ->
                        FilterChip(
                            selected = statusFilter == category,
                            onClick = { statusFilter = category },
                            label = { Text(category.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmberOrange.copy(alpha = 0.22f),
                                selectedLabelColor = EmberOrange
                            ),
                            modifier = Modifier.testTag("network_logs_filter_${category.name.lowercase()}")
                        )
                    }
                }

                // Collapsible Domain Traffic Analytics Card
                AnimatedVisibility(visible = showDomainAnalytics && logs.isNotEmpty()) {
                    DomainBreakdownAnalyticsCard(
                        logs = filteredLogs.ifEmpty { logs },
                        onSelectDomain = { host -> onSearchQueryChange(host) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                if (filteredLogs.isEmpty()) {
                    EmptyNetworkLogsState(
                        hasSearchFilter = searchQuery.isNotBlank() || statusFilter != StatusCategoryFilter.ALL,
                        onCaptureSampleOkHttp = onCaptureSampleOkHttp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else if (groupBySite) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("network_logs_list"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        siteGroups.forEach { group ->
                            val isExpanded = group.host !in collapsedHosts
                            item(key = "logs_site_${group.host}", contentType = "site_header") {
                                NetworkLogsSiteGroupHeader(
                                    group = group,
                                    isExpanded = isExpanded,
                                    onToggle = {
                                        collapsedHosts = if (isExpanded) collapsedHosts + group.host else collapsedHosts - group.host
                                    },
                                    onCopySite = {
                                        val summary = UrlUtils.formatNetworkLogsSummary(group.requests)
                                        if (summary.isNotBlank()) {
                                            copyAndNotify(summary, "تم نسخ ${group.requests.size} اتصال لموقع ${group.host}")
                                        }
                                    }
                                )
                            }
                            if (isExpanded) {
                                items(
                                    items = group.requests,
                                    key = { it.id },
                                    contentType = { "log_card" }
                                ) { log ->
                                    NetworkLogCard(
                                        log = log,
                                        onClick = { onSelectLog(log.id) },
                                        onCopy = {
                                            copyAndNotify(
                                                UrlUtils.formatNetworkLogAsText(log),
                                                "تم نسخ نص الاتصال إلى الحافظة"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("network_logs_list"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = filteredLogs,
                            key = { it.id },
                            contentType = { "log_card" }
                        ) { log ->
                            NetworkLogCard(
                                log = log,
                                onClick = { onSelectLog(log.id) },
                                onCopy = {
                                    copyAndNotify(
                                        UrlUtils.formatNetworkLogAsText(log),
                                        "تم نسخ نص الاتصال إلى الحافظة"
                                    )
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        accentColor = accent,
        elevated = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NetworkLogCard(
    log: NetworkRequestLog,
    onClick: () -> Unit,
    onCopy: () -> Unit
) {
    val statusColor = when {
        log.isBlocked -> StatusBlocked
        log.statusCode == null -> StatusPending
        log.statusCode in 200..299 -> Status2xx
        log.statusCode in 300..399 -> Status3xx
        log.statusCode in 400..499 -> Status4xx
        log.statusCode >= 500 || log.probeError != null -> Status5xx
        else -> StatusPending
    }

    val statusCodeText = when {
        log.isBlocked -> "BLOCKED"
        log.statusCode != null && log.statusCode > 0 -> log.statusCode.toString()
        log.probeError != null -> "ERR"
        else -> "PENDING"
    }

    val formattedTimestamp = remember(log.timestamp) {
        formatLogTimestamp(log.timestamp)
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("network_log_item_${log.id}"),
        shape = RoundedCornerShape(16.dp),
        accentColor = statusColor,
        elevated = true,
        onClick = onClick
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Row: Status Code + HTTP Method + Security + Timestamp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = statusColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = statusCodeText,
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = EmberOrange.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = log.method,
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = EmberOrange,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        Icon(
                            imageVector = if (log.isHttps) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = if (log.isHttps) "HTTPS" else "HTTP",
                            tint = if (log.isHttps) Status2xx else Status4xx,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formattedTimestamp,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("network_log_copy_${log.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "نسخ نص الاتصال",
                                tint = DevCyan,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // URL Display
                Text(
                    text = log.url,
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Footer Metadata Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = log.resourceType,
                            style = MonoSmallStyle,
                            color = DevCyan
                        )
                        Text(
                            text = "• ${log.captureSource}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (log.durationMs != null) {
                            Text(
                                text = "${log.durationMs} ms",
                                style = MonoSmallStyle,
                                color = Status2xx
                            )
                        }
                        if (log.sizeBytes != null && log.sizeBytes > 0) {
                            Text(
                                text = UrlUtils.formatBytes(log.sizeBytes),
                                style = MonoSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyNetworkLogsState(
    hasSearchFilter: Boolean,
    onCaptureSampleOkHttp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(DevCyan.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = null,
                    tint = DevCyan,
                    modifier = Modifier.size(32.dp)
                )
            }
            val emptyStrings = LocalAppStrings.current
            Text(
                text = if (hasSearchFilter) emptyStrings.networkEmptyFilteredTitle else emptyStrings.networkEmptyTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!hasSearchFilter) {
                Button(
                    onClick = onCaptureSampleOkHttp,
                    colors = ButtonDefaults.buttonColors(containerColor = DevCyan, contentColor = Color(0xFF0C0E17)),
                    modifier = Modifier.testTag("network_logs_empty_capture_btn")
                ) {
                    Icon(Icons.Default.NetworkPing, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(emptyStrings.networkCaptureLiveBtn, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DomainBreakdownAnalyticsCard(
    logs: List<NetworkRequestLog>,
    onSelectDomain: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val domainStats = remember(logs) {
        logs.groupBy { it.host.ifBlank { "unknown" } }
            .map { (host, items) ->
                Triple(host, items.size, items.sumOf { it.sizeBytes ?: 0L })
            }
            .sortedByDescending { it.second }
            .take(5)
    }
    val maxCount = (domainStats.firstOrNull()?.second ?: 1).coerceAtLeast(1)

    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        accentColor = DevCyan,
        elevated = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "تحليل أعلى النطاقات اتصالاً (اضغط للتصفية)",
                style = MaterialTheme.typography.titleSmall,
                color = DevCyan
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                domainStats.forEach { (host, count, bytes) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDomain(host) }
                            .padding(vertical = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = host,
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$count req • ${UrlUtils.formatBytes(if (bytes > 0) bytes else null)}",
                                style = MonoSmallStyle,
                                color = EmberOrange
                            )
                        }
                        LinearProgressIndicator(
                            progress = { count.toFloat() / maxCount.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50)),
                            color = DevCyan,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkLogsSiteGroupHeader(
    group: SiteConnectionGroup,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onCopySite: () -> Unit
) {
    GlassSurface(
        shape = RoundedCornerShape(16.dp),
        accentColor = DevCyan,
        elevated = true,
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("network_logs_site_header_${group.host}")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "طي" else "توسيع",
                    tint = DevCyan,
                    modifier = Modifier.size(20.dp)
                )
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.host,
                        style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("${group.requests.size} طلب")
                            if (group.totalBytes > 0) append(" • ${UrlUtils.formatBytes(group.totalBytes)}")
                            if (group.avgDurationMs != null) append(" • ~${group.avgDurationMs}ms")
                            if (group.errorCount > 0) append(" • ${group.errorCount} خطأ")
                        },
                        style = MonoSmallStyle,
                        color = DevCyan
                    )
                }
                IconButton(
                    onClick = onCopySite,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ اتصالات النطاق",
                        tint = DevCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

fun formatLogTimestamp(epochMillis: Long): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    return formatter.format(Date(epochMillis))
}
