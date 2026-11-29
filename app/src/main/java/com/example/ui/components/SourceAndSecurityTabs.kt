package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.engine.BrowserTab
import com.example.engine.SecurityAuditSnapshot
import com.example.engine.SourceBundleSnapshot
import com.example.engine.SourceKind
import com.example.engine.UrlUtils
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status4xx
import com.example.ui.theme.Status5xx

@Composable
fun SourceViewerTab(
    activeTab: BrowserTab,
    sourceBundle: SourceBundleSnapshot?,
    onRefresh: () -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedKind by remember { mutableStateOf(SourceKind.HTML) }
    var searchQuery by remember { mutableStateOf("") }
    var prettify by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (activeTab.isHome) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "افتح موقع ويب لاستعراض الكود المصدري (HTML / CSS / JS / JSON) مع تلوين الأكواد والبحث والتنسيق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        // Source Language Chips + Format + Copy + Refresh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SourceKind.entries.forEach { kind ->
                FilterChip(
                    selected = selectedKind == kind,
                    onClick = { selectedKind = kind },
                    label = { Text(kind.label, style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrivateViolet.copy(alpha = 0.24f),
                        selectedLabelColor = DevCyan
                    ),
                    modifier = Modifier.testTag("source_kind_${kind.name.lowercase()}")
                )
            }
            FilterChip(
                selected = prettify,
                onClick = { prettify = !prettify },
                leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp)) },
                label = { Text("تنسيق", style = MaterialTheme.typography.labelMedium) },
                modifier = Modifier.testTag("source_format_toggle")
            )
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.size(38.dp).testTag("source_refresh_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "تحديث المصدر", tint = DevCyan, modifier = Modifier.size(18.dp))
            }
        }

        val rawCode = when (selectedKind) {
            SourceKind.HTML -> sourceBundle?.html.orEmpty()
            SourceKind.CSS -> sourceBundle?.css.orEmpty()
            SourceKind.JS -> sourceBundle?.javascript.orEmpty()
            SourceKind.JSON -> sourceBundle?.json.orEmpty()
        }

        val displayedCode = remember(rawCode, selectedKind, prettify) {
            if (prettify && rawCode.isNotBlank()) UrlUtils.formatCodePretty(rawCode, selectedKind) else rawCode
        }
        val matchCount = remember(displayedCode, searchQuery) {
            CodeSyntaxHighlighter.countMatches(displayedCode, searchQuery)
        }
        val highlighted = remember(displayedCode, selectedKind, searchQuery) {
            CodeSyntaxHighlighter.highlight(displayedCode, selectedKind, searchQuery)
        }

        // Search inside source + Copy button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("بحث داخل كود ${selectedKind.label}…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp)) },
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        Text(
                            text = "$matchCount",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = if (matchCount > 0) Status2xx else Status4xx,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MonoSmallStyle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("source_search_input")
            )
            IconButton(
                onClick = {
                    if (displayedCode.isNotBlank()) {
                        clipboard.setText(AnnotatedString(displayedCode))
                        onCopyMessage("تم نسخ كود ${selectedKind.label} إلى الحافظة")
                    }
                },
                enabled = displayedCode.isNotBlank(),
                modifier = Modifier.size(40.dp).testTag("source_copy_btn")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الكود المصدري", tint = DevCyan, modifier = Modifier.size(18.dp))
            }
        }

        // Code Viewport
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (displayedCode.isBlank()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "لا يوجد محتوى ${selectedKind.label} مستخرج حالياً — اضغط زر التحديث بالأعلى.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text = highlighted,
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityAnalyzerTab(
    activeTab: BrowserTab,
    audit: SecurityAuditSnapshot?,
    isAuditing: Boolean,
    onRunAudit: () -> Unit,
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
                text = "افتح أي موقع ويب لتحليل HTTPS وترويسات الأمان (CSP / HSTS) واكتشاف المحتوى المختلط Mixed Content.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }

        // Security Score + Action Row
        val score = audit?.score ?: if (activeTab.isSecure) 60 else 15
        val scoreColor = when {
            score >= 80 -> Status2xx
            score >= 50 -> Status4xx
            else -> Status5xx
        }

        GlassSurface(
            shape = RoundedCornerShape(18.dp),
            accentColor = scoreColor,
            elevated = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (activeTab.isSecure) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = if (activeTab.isSecure) Status2xx else Status5xx
                        )
                        Column {
                            Text(
                                text = if (activeTab.isSecure) "اتصال مشفر HTTPS / TLS" else "تحذير: اتصال HTTP غير مشفر",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (activeTab.isSecure) Status2xx else Status5xx
                            )
                            if (activeTab.tlsIssuedBy.isNotBlank()) {
                                Text(
                                    text = "CA: ${activeTab.tlsIssuedBy} • حتى ${activeTab.tlsValidUntil.ifBlank { "—" }}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scoreColor.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "$score/100",
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = scoreColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRunAudit,
                        enabled = !isAuditing,
                        modifier = Modifier.weight(1f).testTag("security_run_audit_btn")
                    ) {
                        if (isAuditing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = DevCyan)
                        } else {
                            Icon(Icons.Default.Security, contentDescription = null, tint = DevCyan, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فحص ترويسات الأمان والـ Mixed Content", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = {
                            val report = buildString {
                                appendLine("Security Audit: ${activeTab.url}")
                                appendLine("Score: $score/100 | HTTPS: ${activeTab.isSecure}")
                                audit?.headerChecks?.forEach {
                                    appendLine("${if (it.present) "[OK]" else "[MISSING]"} ${it.headerName}: ${it.value.ifBlank { "none" }}")
                                }
                                if (!audit?.mixedContentUrls.isNullOrEmpty()) {
                                    appendLine("Mixed Content (${audit!!.mixedContentUrls.size}):")
                                    audit.mixedContentUrls.forEach { appendLine("  - $it") }
                                }
                            }.trim()
                            clipboard.setText(AnnotatedString(report))
                            onCopyMessage("تم نسخ تقرير الأمان إلى الحافظة")
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ التقرير", tint = DevCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Non-destructive Security Warnings
        if (audit != null && audit.warnings.isNotEmpty()) {
            GlassSurface(
                shape = RoundedCornerShape(16.dp),
                accentColor = Status4xx,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "تحذيرات أمنية (${audit.warnings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Status4xx
                    )
                    audit.warnings.forEach { warning ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Status4xx, modifier = Modifier.size(16.dp))
                            Text(text = warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // Mixed Content List
        if (audit != null && audit.mixedContentUrls.isNotEmpty()) {
            Text(
                text = "موارد غير مشفرة مكتشفة (Mixed Content: ${audit.mixedContentUrls.size})",
                style = MaterialTheme.typography.titleSmall,
                color = Status5xx
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Status5xx.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Status5xx.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        audit.mixedContentUrls.forEach { url ->
                            Text(text = url, style = MonoSmallStyle, color = Status5xx)
                        }
                    }
                }
            }
        }

        // Security Headers Audit Table
        Text(
            text = "تحليل ترويسات الأمان (Security Headers)",
            style = MaterialTheme.typography.titleSmall,
            color = DevCyan
        )

        if (audit == null || audit.headerChecks.isEmpty()) {
            Text(
                text = "اضغط زر الفحص بالأعلى لتحليل ترويسات CSP و HSTS و X-Frame-Options مباشرة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            audit.headerChecks.forEach { check ->
                val tint = if (check.present) Status2xx else Status4xx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = check.headerName,
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = if (check.present) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = check.noteAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (check.value.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = check.value.take(260),
                                    style = MonoSmallStyle,
                                    color = EmberOrange
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
