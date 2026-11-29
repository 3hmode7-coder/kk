package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.BrowserExtensionEntity
import com.example.engine.BrowserTab
import com.example.engine.ConsoleLogEntry
import com.example.engine.ConsoleSeverity
import com.example.engine.DevToolsDockState
import com.example.engine.DevToolsTab
import com.example.engine.DomSummary
import com.example.engine.NetworkFilter
import com.example.engine.NetworkRequestLog
import com.example.engine.PerformanceSnapshot
import com.example.engine.StorageSnapshot
import com.example.engine.UrlUtils
import com.example.ui.theme.ConsoleCommand
import com.example.ui.theme.ConsoleError
import com.example.ui.theme.ConsoleInfo
import com.example.ui.theme.ConsoleLog
import com.example.ui.theme.ConsoleWarn
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status3xx
import com.example.ui.theme.Status4xx
import com.example.ui.theme.Status5xx
import com.example.ui.theme.StatusBlocked
import com.example.ui.theme.StatusPending

import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import com.example.engine.SecurityAuditSnapshot
import com.example.engine.SourceBundleSnapshot
import com.example.ui.theme.PrivateViolet

@Composable
fun DevToolsPanel(
    activeTab: BrowserTab,
    dockState: DevToolsDockState,
    selectedTab: DevToolsTab,
    networkLogs: List<NetworkRequestLog>,
    networkFilter: NetworkFilter,
    networkSearchQuery: String,
    isRecording: Boolean,
    showAllStoredLogs: Boolean,
    totalStoredLogsCount: Int,
    consoleLogs: List<ConsoleLogEntry>,
    domSummary: DomSummary?,
    sourceBundle: SourceBundleSnapshot?,
    storageSnapshot: StorageSnapshot?,
    performanceSnapshot: PerformanceSnapshot?,
    securityAudit: SecurityAuditSnapshot?,
    isAuditingSecurity: Boolean,
    extensions: List<BrowserExtensionEntity>,
    onSelectTab: (DevToolsTab) -> Unit,
    onCycleHeight: () -> Unit,
    onClose: () -> Unit,
    onToggleRecording: () -> Unit,
    onToggleShowAllStoredLogs: (Boolean) -> Unit,
    onCaptureViaOkHttp: () -> Unit,
    onOpenApiComposer: () -> Unit,
    onOpenFullLogsScreen: () -> Unit,
    onClearNetwork: () -> Unit,
    onFilterChange: (NetworkFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onInspectRequest: (String) -> Unit,
    onRunConsoleCommand: (String) -> Unit,
    onClearConsole: () -> Unit,
    onRefreshSnapshots: () -> Unit,
    onRunCssQuery: (String) -> Unit,
    onInspectElement: (String) -> Unit,
    onEditDomLocally: (selector: String, action: String, property: String, value: String) -> Unit,
    onDeleteStorageItem: (storageType: String, key: String) -> Unit,
    onClearWebStorage: (storageType: String) -> Unit,
    onRunSecurityAudit: () -> Unit,
    onToggleExtension: (String, Boolean) -> Unit,
    onCopyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
        accentColor = DevCyan,
        elevated = true
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Subtle glass handle bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(DevCyan.copy(alpha = 0.45f))
                )
            }
            // DevTools Studio Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) Status5xx else StatusPending)
                    )
                    Text(
                        text = "أدوات المطور — DevTools",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleRecording,
                        modifier = Modifier.testTag("devtools_record_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = "تسجيل طلبات الشبكة",
                            tint = if (isRecording) Status5xx else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onRefreshSnapshots,
                        modifier = Modifier.testTag("devtools_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تحديث البيانات",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onCycleHeight,
                        modifier = Modifier.testTag("devtools_height_toggle")
                    ) {
                        Icon(
                            imageVector = if (dockState == DevToolsDockState.EXPANDED) {
                                Icons.Default.UnfoldLess
                            } else {
                                Icons.Default.UnfoldMore
                            },
                            contentDescription = "تغيير حجم لوحة المطور",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("devtools_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق أدوات المطور",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // DevTools Tabs
            ScrollableTabRow(
                selectedTabIndex = DevToolsTab.entries.indexOf(selectedTab),
                edgePadding = 8.dp,
                containerColor = Color.Transparent,
                contentColor = DevCyan
            ) {
                DevToolsTab.entries.forEach { tab ->
                    val badgeCount = when (tab) {
                        DevToolsTab.NETWORK -> networkLogs.size
                        DevToolsTab.CONSOLE -> consoleLogs.size
                        else -> 0
                    }
                    Tab(
                        selected = tab == selectedTab,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.testTag("devtools_tab_${tab.name.lowercase()}"),
                        text = {
                            Text(
                                text = if (badgeCount > 0) "${tab.labelAr} ($badgeCount)" else tab.labelAr,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    DevToolsTab.NETWORK -> NetworkMonitorTab(
                        logs = networkLogs,
                        filter = networkFilter,
                        searchQuery = networkSearchQuery,
                        showAllStoredLogs = showAllStoredLogs,
                        totalStoredLogsCount = totalStoredLogsCount,
                        onToggleShowAllStoredLogs = onToggleShowAllStoredLogs,
                        onCaptureViaOkHttp = onCaptureViaOkHttp,
                        onOpenApiComposer = onOpenApiComposer,
                        onOpenFullLogsScreen = onOpenFullLogsScreen,
                        onFilterChange = onFilterChange,
                        onSearchChange = onSearchChange,
                        onClear = onClearNetwork,
                        onInspectRequest = onInspectRequest,
                        onCopyMessage = onCopyMessage
                    )

                    DevToolsTab.CONSOLE -> ConsoleTab(
                        logs = consoleLogs,
                        onRunCommand = onRunConsoleCommand,
                        onClear = onClearConsole,
                        onCopyMessage = onCopyMessage
                    )

                    DevToolsTab.ELEMENTS -> ElementsTab(
                        activeTab = activeTab,
                        domSummary = domSummary,
                        onRefresh = onRefreshSnapshots,
                        onRunCssQuery = onRunCssQuery,
                        onInspectElement = onInspectElement,
                        onEditDomLocally = onEditDomLocally,
                        onCopyHtml = onCopyMessage
                    )

                    DevToolsTab.SOURCE -> SourceViewerTab(
                        activeTab = activeTab,
                        sourceBundle = sourceBundle,
                        onRefresh = onRefreshSnapshots,
                        onCopyMessage = onCopyMessage
                    )

                    DevToolsTab.STORAGE -> StorageTab(
                        activeTab = activeTab,
                        storage = storageSnapshot,
                        onDeleteStorageItem = onDeleteStorageItem,
                        onClearWebStorage = onClearWebStorage,
                        onCopyMessage = onCopyMessage
                    )

                    DevToolsTab.PERFORMANCE -> PerformanceAndExtensionsTab(
                        performance = performanceSnapshot,
                        extensions = extensions,
                        onToggleExtension = onToggleExtension,
                        onRefresh = onRefreshSnapshots
                    )

                    DevToolsTab.SECURITY -> SecurityAnalyzerTab(
                        activeTab = activeTab,
                        audit = securityAudit,
                        isAuditing = isAuditingSecurity,
                        onRunAudit = onRunSecurityAudit,
                        onCopyMessage = onCopyMessage
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkMonitorTab(
    logs: List<NetworkRequestLog>,
    filter: NetworkFilter,
    searchQuery: String,
    showAllStoredLogs: Boolean,
    totalStoredLogsCount: Int,
    onToggleShowAllStoredLogs: (Boolean) -> Unit,
    onCaptureViaOkHttp: () -> Unit,
    onOpenApiComposer: () -> Unit,
    onOpenFullLogsScreen: () -> Unit,
    onFilterChange: (NetworkFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onClear: () -> Unit,
    onInspectRequest: (String) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val filtered = remember(logs, filter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        logs.filter { log ->
            val matchesFilter = when (filter) {
                NetworkFilter.ALL -> true
                NetworkFilter.XHR_FETCH -> log.resourceType == "XHR/Fetch"
                NetworkFilter.SCRIPT -> log.resourceType == "Script"
                NetworkFilter.STYLE -> log.resourceType == "Stylesheet"
                NetworkFilter.IMAGE -> log.resourceType == "Image"
                NetworkFilter.BLOCKED -> log.isBlocked
                NetworkFilter.ERRORS -> (log.statusCode ?: 0) >= 400
            }
            val matchesQuery = q.isEmpty() ||
                log.url.lowercase().contains(q) ||
                log.host.lowercase().contains(q) ||
                log.method.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val blockedCount = logs.count { it.isBlocked }
    val totalBytes = logs.sumOf { it.sizeBytes ?: 0L }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search + Copy All + HAR Export + API Composer + OkHttp Capture + Full Screen + Clear Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("تصفية الروابط أو النطاق…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MonoSmallStyle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("network_search_input")
            )
            IconButton(
                onClick = {
                    val summary = UrlUtils.formatNetworkLogsSummary(filtered)
                    if (summary.isNotBlank()) {
                        clipboard.setText(AnnotatedString(summary))
                        onCopyMessage("تم نسخ ${filtered.size} اتصال إلى الحافظة")
                    }
                },
                enabled = filtered.isNotEmpty(),
                modifier = Modifier.size(40.dp).testTag("devtools_copy_all_network_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "نسخ جميع اتصالات الشبكة",
                    tint = if (filtered.isNotEmpty()) DevCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = {
                    val harJson = UrlUtils.buildHarExportJson(filtered)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "Vulpis Dev HAR 1.2 Export (${filtered.size} requests)")
                        putExtra(Intent.EXTRA_TEXT, harJson)
                    }
                    context.startActivity(Intent.createChooser(intent, "تصدير ومشاركة ملف HAR"))
                },
                enabled = filtered.isNotEmpty(),
                modifier = Modifier.size(40.dp).testTag("devtools_export_har_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "تصدير HAR 1.2 ومشاركته",
                    tint = if (filtered.isNotEmpty()) Status2xx else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onOpenApiComposer,
                modifier = Modifier.size(40.dp).testTag("devtools_api_composer_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Api,
                    contentDescription = "فتح مختبر طلبات API",
                    tint = DevCyan,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onCaptureViaOkHttp,
                modifier = Modifier.size(40.dp).testTag("network_okhttp_capture_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.NetworkPing,
                    contentDescription = "التقاط فحص HTTP عبر OkHttp وحفظه في Room",
                    tint = DevCyan,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(
                onClick = onOpenFullLogsScreen,
                modifier = Modifier.size(40.dp).testTag("network_open_full_screen_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "فتح شاشة سجل اتصالات الشبكة الكاملة",
                    tint = EmberOrange,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(40.dp).testTag("network_clear_btn")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "مسح سجل الشبكة", modifier = Modifier.size(19.dp))
            }
        }

        // Scope Toggle (Current Tab vs All Room DB) + Resource Filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = showAllStoredLogs,
                onClick = { onToggleShowAllStoredLogs(!showAllStoredLogs) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = if (showAllStoredLogs) "Room DB ($totalStoredLogsCount)" else "التبويب الحالي",
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmberOrange.copy(alpha = 0.22f),
                    selectedLabelColor = EmberOrange
                ),
                modifier = Modifier.testTag("network_room_scope_chip")
            )
            NetworkFilter.entries.forEach { item ->
                FilterChip(
                    selected = item == filter,
                    onClick = { onFilterChange(item) },
                    label = { Text(item.labelAr, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DevCyan.copy(alpha = 0.2f),
                        selectedLabelColor = DevCyan
                    )
                )
            }
        }

        // Telemetry Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "الطلبات: ${filtered.size}/${logs.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "المحجوبة: $blockedCount",
                style = MaterialTheme.typography.labelMedium,
                color = if (blockedCount > 0) StatusBlocked else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "الحجم: ${UrlUtils.formatBytes(if (totalBytes > 0) totalBytes else null)}",
                style = MonoSmallStyle,
                color = DevCyan
            )
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد اتصالات مسجلة حالياً. تصفح أي موقع ويب لرصد طلبات HTTP و Fetch/XHR والروابط المحجوبة فورياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(filtered, key = { it.id }) { log ->
                    NetworkLogRow(
                        log = log,
                        onClick = { onInspectRequest(log.id) },
                        onCopy = {
                            clipboard.setText(AnnotatedString(UrlUtils.formatNetworkLogAsText(log)))
                            onCopyMessage("تم نسخ تفاصيل الاتصال إلى الحافظة")
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                }
            }
        }
    }
}

@Composable
private fun NetworkLogRow(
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
        log.statusCode >= 500 -> Status5xx
        else -> StatusPending
    }
    val statusLabel = when {
        log.isBlocked -> "BLK"
        log.statusCode != null && log.statusCode > 0 -> log.statusCode.toString()
        else -> "REQ"
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Status badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusColor.copy(alpha = 0.18f),
                border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
            ) {
                Text(
                    text = statusLabel,
                    style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                    color = statusColor,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }

            // Method + Host + Path
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = log.method,
                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                        color = EmberOrange
                    )
                    Text(
                        text = log.path,
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = log.host,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "• ${log.resourceType}",
                        style = MonoSmallStyle,
                        color = DevCyan.copy(alpha = 0.85f)
                    )
                    if (log.isPersisted) {
                        val sourceTag = when (log.captureSource) {
                            "OKHTTP_INTERCEPTOR" -> "OkHttp•DB"
                            "JS_FETCH_XHR" -> "XHR•DB"
                            else -> "DB"
                        }
                        Text(
                            text = "[$sourceTag]",
                            style = MonoSmallStyle,
                            color = EmberOrange.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // Latency / Size
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = log.durationMs?.let { "${it}ms" } ?: if (log.isHttps) "TLS" else "HTTP",
                    style = MonoSmallStyle,
                    color = if (log.isHttps) Status2xx else Status4xx
                )
                Text(
                    text = UrlUtils.formatBytes(log.sizeBytes),
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1-tap Copy Connection Text button
            IconButton(
                onClick = onCopy,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("network_row_copy_${log.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "نسخ نص الاتصال",
                    tint = DevCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ConsoleTab(
    logs: List<ConsoleLogEntry>,
    onRunCommand: (String) -> Unit,
    onClear: () -> Unit,
    onCopyMessage: (String) -> Unit
) {
    var commandInput by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    placeholder = { Text("document.title", style = MonoSmallStyle) },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (commandInput.isNotBlank()) {
                            onRunCommand(commandInput)
                            commandInput = ""
                        }
                    }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("console_repl_input")
                )
            }
            IconButton(
                onClick = {
                    if (commandInput.isNotBlank()) {
                        onRunCommand(commandInput)
                        commandInput = ""
                    }
                },
                modifier = Modifier.size(40.dp).testTag("console_run_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "تنفيذ كود JavaScript", tint = DevCyan)
            }
            IconButton(
                onClick = {
                    val allText = UrlUtils.formatConsoleLogsAsText(logs)
                    if (allText.isNotBlank()) {
                        clipboard.setText(AnnotatedString(allText))
                        onCopyMessage("تم نسخ سجل الطرفية مع Stack Traces")
                    }
                },
                enabled = logs.isNotEmpty(),
                modifier = Modifier.size(40.dp).testTag("console_copy_all_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ سجل الطرفية", tint = DevCyan, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    val allText = UrlUtils.formatConsoleLogsAsText(logs)
                    if (allText.isNotBlank()) {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Vulpis Dev Console Logs (${logs.size})")
                            putExtra(Intent.EXTRA_TEXT, allText)
                        }
                        context.startActivity(Intent.createChooser(intent, "حفظ ومشاركة سجلات الطرفية"))
                    }
                },
                enabled = logs.isNotEmpty(),
                modifier = Modifier.size(40.dp).testTag("console_export_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = "حفظ ومشاركة سجلات الطرفية", tint = Status2xx, modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(40.dp).testTag("console_clear_btn")
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "مسح الطرفية", modifier = Modifier.size(18.dp))
            }
        }

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "سجل الطرفية فارغ. جرّب تنفيذ document.title أو document.links.length — يتم التقاط الأخطاء و Stack Traces تلقائياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(logs, key = { it.id }) { entry ->
                        val color = when (entry.severity) {
                            ConsoleSeverity.ERROR -> ConsoleError
                            ConsoleSeverity.WARN -> ConsoleWarn
                            ConsoleSeverity.INFO -> ConsoleInfo
                            ConsoleSeverity.COMMAND -> ConsoleCommand
                            ConsoleSeverity.RESULT -> Status2xx
                            ConsoleSeverity.LOG -> ConsoleLog
                        }
                        val prefix = when (entry.severity) {
                            ConsoleSeverity.COMMAND -> ">"
                            ConsoleSeverity.RESULT -> "←"
                            ConsoleSeverity.ERROR -> "✕"
                            ConsoleSeverity.WARN -> "⚠"
                            ConsoleSeverity.INFO -> "ℹ"
                            ConsoleSeverity.LOG -> "•"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = color.copy(alpha = 0.08f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = prefix, style = MonoCodeStyle, color = color)
                                SelectionContainer(modifier = Modifier.weight(1f)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(text = entry.message, style = MonoCodeStyle, color = color)
                                        if (entry.source.isNotBlank()) {
                                            Text(
                                                text = if (entry.lineNumber > 0) "${entry.source}:${entry.lineNumber}" else entry.source,
                                                style = MonoSmallStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (entry.stackTrace.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f)
                                            ) {
                                                Text(
                                                    text = entry.stackTrace,
                                                    style = MonoSmallStyle,
                                                    color = ConsoleError.copy(alpha = 0.9f),
                                                    modifier = Modifier.padding(6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val txt = if (entry.stackTrace.isNotBlank()) {
                                            "${entry.message}\n${entry.stackTrace}"
                                        } else {
                                            entry.message
                                        }
                                        clipboard.setText(AnnotatedString(txt))
                                        onCopyMessage("تم نسخ سطر الطرفية")
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "نسخ السطر",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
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
private fun ElementsTab(
    activeTab: BrowserTab,
    domSummary: DomSummary?,
    onRefresh: () -> Unit,
    onRunCssQuery: (String) -> Unit,
    onInspectElement: (String) -> Unit,
    onEditDomLocally: (selector: String, action: String, property: String, value: String) -> Unit,
    onCopyHtml: (String) -> Unit
) {
    var selectorInput by remember { mutableStateOf("h1") }
    var editAction by remember { mutableStateOf("setText") }
    var editProperty by remember { mutableStateOf("color") }
    var editValue by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeTab.isHome) {
            Text(
                text = "افتح أي صفحة ويب لفحص عناصر DOM والخصائص والـ CSS المحسوب وتعديل العناصر محلياً.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        // Live CSS Selector Query + Inspect Element
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = selectorInput,
                    onValueChange = { selectorInput = it },
                    label = { Text("CSS Selector (e.g. h1, .header, #main)") },
                    singleLine = true,
                    textStyle = MonoCodeStyle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("elements_css_selector_input")
                )
            }
            IconButton(
                onClick = { onRunCssQuery(selectorInput) },
                modifier = Modifier.size(42.dp).testTag("elements_run_selector_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "بحث querySelectorAll", tint = DevCyan)
            }
            IconButton(
                onClick = { onInspectElement(selectorInput) },
                modifier = Modifier.size(42.dp).testTag("elements_inspect_css_btn")
            ) {
                Icon(Icons.Default.ManageSearch, contentDescription = "فحص الخصائص و CSS المحسوب", tint = PrivateViolet)
            }
        }

        // Inspected Element Attributes & Computed CSS Card
        val inspected = domSummary?.inspectedElement
        if (inspected != null) {
            GlassSurface(
                shape = RoundedCornerShape(16.dp),
                accentColor = PrivateViolet,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (inspected.tagName.isNotBlank()) {
                            "العنصر: <${inspected.tagName}> (${inspected.selector})"
                        } else {
                            inspected.statusMessage
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = DevCyan
                    )
                    if (inspected.statusMessage.isNotBlank() && inspected.tagName.isNotBlank()) {
                        Text(
                            text = inspected.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Status2xx
                        )
                    }
                    if (inspected.attributes.isNotEmpty()) {
                        Text("الخصائص (Attributes)", style = MaterialTheme.typography.labelLarge, color = EmberOrange)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                inspected.attributes.forEach { (k, v) ->
                                    Text("$k=\"$v\"", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                    if (inspected.computedStyles.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Text("أنماط CSS المحسوبة (Computed Styles)", style = MaterialTheme.typography.labelLarge, color = PrivateViolet)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                inspected.computedStyles.forEach { (prop, valText) ->
                                    Text("$prop: $valText;", style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Local DOM Editor
        GlassSurface(
            shape = RoundedCornerShape(16.dp),
            accentColor = EmberOrange,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                    Text("تعديل DOM محلياً (للعنصر المطابق للمحدد)", style = MaterialTheme.typography.titleSmall, color = EmberOrange)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val actions = listOf(
                        "setText" to "تعديل النص",
                        "setStyle" to "تعديل CSS",
                        "setAttr" to "تعيين خاصية",
                        "removeElement" to "حذف العنصر"
                    )
                    actions.forEach { (key, label) ->
                        FilterChip(
                            selected = editAction == key,
                            onClick = { editAction = key },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (editAction == "setStyle" || editAction == "setAttr") {
                        OutlinedTextField(
                            value = editProperty,
                            onValueChange = { editProperty = it },
                            label = { Text(if (editAction == "setStyle") "CSS Property (e.g. color, background)" else "Attribute (e.g. class, href)") },
                            singleLine = true,
                            textStyle = MonoSmallStyle,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (editAction != "removeElement") {
                        OutlinedTextField(
                            value = editValue,
                            onValueChange = { editValue = it },
                            label = { Text(if (editAction == "setText") "New Text Content" else "Value") },
                            singleLine = true,
                            textStyle = MonoSmallStyle,
                            modifier = Modifier.fillMaxWidth().testTag("dom_edit_value_input")
                        )
                    }
                }

                Button(
                    onClick = { onEditDomLocally(selectorInput, editAction, editProperty, editValue) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmberOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dom_apply_local_edit_btn")
                ) {
                    Text("تطبيق التعديل المحلي على الصفحة")
                }
            }
        }

        if (domSummary != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricBox("روابط", domSummary.linkCount.toString(), DevCyan, Modifier.weight(1f))
                MetricBox("سكربتات", domSummary.scriptCount.toString(), EmberOrange, Modifier.weight(1f))
                MetricBox("صور", domSummary.imageCount.toString(), Status2xx, Modifier.weight(1f))
                MetricBox("Meta", domSummary.metaCount.toString(), Status3xx, Modifier.weight(1f))
            }

            if (domSummary.queryResults.isNotEmpty()) {
                Text(
                    text = "نتائج المحدد: ${domSummary.lastSelector}",
                    style = MaterialTheme.typography.titleSmall,
                    color = DevCyan
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            domSummary.queryResults.forEach { item ->
                                Text(text = item, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مقتطف HTML الحي",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row {
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(domSummary.htmlPreview))
                        onCopyHtml("تم نسخ مقتطف HTML")
                    }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ HTML", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث DOM", modifier = Modifier.size(18.dp))
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = domSummary.htmlPreview.ifBlank { "اضغط تحديث لجلب شجرة HTML" },
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        } else {
            Text(
                text = "جاري قراءة شجرة DOM… اضغط زر التحديث بالأعلى إذا لم تظهر البيانات.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StorageTab(
    activeTab: BrowserTab,
    storage: StorageSnapshot?,
    onDeleteStorageItem: (storageType: String, key: String) -> Unit,
    onClearWebStorage: (storageType: String) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeTab.isHome) {
            Text(
                text = "افتح موقع ويب لإدارة Cookies و LocalStorage و SessionStorage وحذف المفاتيح مباشرة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        KeyValueEditableSection(
            title = "ملفات تعريف الارتباط (Cookies: ${storage?.cookies?.size ?: 0})",
            items = storage?.cookies.orEmpty(),
            emptyText = "لا توجد ملفات Cookies مسجلة لهذا الموقع.",
            onDeleteKey = { key -> onDeleteStorageItem("cookies", key) },
            onClearAll = { onClearWebStorage("cookies") },
            onCopyKey = { k, v ->
                clipboard.setText(AnnotatedString("$k=$v"))
                onCopyMessage("تم نسخ Cookie: $k")
            }
        )

        KeyValueEditableSection(
            title = "التخزين المحلي (localStorage: ${storage?.localStorage?.size ?: 0})",
            items = storage?.localStorage.orEmpty(),
            emptyText = "لا توجد مفاتيح في localStorage.",
            onDeleteKey = { key -> onDeleteStorageItem("local", key) },
            onClearAll = { onClearWebStorage("local") },
            onCopyKey = { k, v ->
                clipboard.setText(AnnotatedString("$k: $v"))
                onCopyMessage("تم نسخ مفتاح localStorage: $k")
            }
        )

        KeyValueEditableSection(
            title = "تخزين الجلسة (sessionStorage: ${storage?.sessionStorage?.size ?: 0})",
            items = storage?.sessionStorage.orEmpty(),
            emptyText = "لا توجد مفاتيح في sessionStorage.",
            onDeleteKey = { key -> onDeleteStorageItem("session", key) },
            onClearAll = { onClearWebStorage("session") },
            onCopyKey = { k, v ->
                clipboard.setText(AnnotatedString("$k: $v"))
                onCopyMessage("تم نسخ مفتاح sessionStorage: $k")
            }
        )
    }
}

@Composable
private fun KeyValueEditableSection(
    title: String,
    items: List<Pair<String, String>>,
    emptyText: String,
    onDeleteKey: (String) -> Unit,
    onClearAll: () -> Unit,
    onCopyKey: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = DevCyan)
            if (items.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Text("مسح الكل", color = Status5xx, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (items.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items.forEach { (k, v) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = k, style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold), color = EmberOrange)
                                    Text(
                                        text = v.ifBlank { "(empty)" },
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onCopyKey(k, v) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "نسخ", tint = DevCyan, modifier = Modifier.size(15.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteKey(k) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف المفتاح", tint = Status5xx, modifier = Modifier.size(15.dp))
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceAndExtensionsTab(
    performance: PerformanceSnapshot?,
    extensions: List<BrowserExtensionEntity>,
    onToggleExtension: (String, Boolean) -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "قياسات الأداء وزمن التحميل (Navigation Timing)",
            style = MaterialTheme.typography.titleSmall,
            color = DevCyan
        )

        if (performance != null && performance.capturedAt > 0L) {
            val maxMs = maxOf(performance.loadMs, performance.domReadyMs, performance.ttfbMs, 100L).toFloat()
            TimingBar("DNS Lookup", performance.dnsMs, maxMs, Status3xx)
            TimingBar("TCP Handshake", performance.tcpMs, maxMs, EmberOrange)
            TimingBar("TTFB (أول بايت)", performance.ttfbMs, maxMs, DevCyan)
            TimingBar("DOM Ready", performance.domReadyMs, maxMs, Status2xx)
            TimingBar("Full Page Load", performance.loadMs, maxMs, Status4xx)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricBox("عناصر DOM", performance.domNodes.toString(), DevCyan, Modifier.weight(1f))
                MetricBox("الموارد", performance.resourceCount.toString(), EmberOrange, Modifier.weight(1f))
            }

            if (performance.resources.isNotEmpty()) {
                Text(
                    text = "تحليل الموارد المحمّلة (أحدث ${performance.resources.size} مورد)",
                    style = MaterialTheme.typography.titleSmall,
                    color = PrivateViolet
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            performance.resources.sortedByDescending { it.durationMs }.take(12).forEach { res ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = UrlUtils.extractPath(res.name).ifBlank { res.name },
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${res.initiatorType} • ${UrlUtils.formatBytes(res.transferSize.takeIf { it > 0 })}",
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${res.durationMs}ms",
                                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                        color = if (res.durationMs > 300) Status4xx else Status2xx
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            }
                        }
                    }
                }
            }

            if (performance.detectedStack.isNotEmpty()) {
                Text(
                    text = "التقنيات المكتشفة في الصفحة",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    performance.detectedStack.forEach { tech ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = DevCyan.copy(alpha = 0.16f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DevCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = tech,
                                style = MonoSmallStyle,
                                color = DevCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = "افتح موقع ويب ثم اضغط تحديث لعرض مخطط زمن الاتصال وتحليل الموارد والتقنيات المكتشفة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        Text(
            text = "التحكم السريع بالإضافات على الصفحة",
            style = MaterialTheme.typography.titleSmall,
            color = EmberOrange
        )
        extensions.forEach { ext ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = ext.name, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = ext.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = ext.isEnabled,
                    onCheckedChange = { onToggleExtension(ext.id, it) }
                )
            }
        }
    }
}

@Composable
private fun TimingBar(label: String, ms: Long, maxMs: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall)
            Text(text = "${ms} ms", style = MonoSmallStyle, color = color)
        }
        LinearProgressIndicator(
            progress = { (ms / maxMs).coerceIn(0.03f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun MetricBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MonoCodeStyle.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
