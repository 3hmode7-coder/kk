package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.engine.NetworkRequestLog
import com.example.engine.UrlUtils
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status4xx
import com.example.ui.theme.Status5xx
import com.example.ui.theme.StatusBlocked

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkDetailSheet(
    request: NetworkRequestLog,
    isProbing: Boolean,
    onProbeNow: () -> Unit,
    onCopyCurl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "محلل تفاصيل الاتصال",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // URL & Badges
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgePill(request.method, EmberOrange)
                            if (request.isBlocked) {
                                BadgePill("BLOCKED", StatusBlocked)
                            } else if (request.statusCode != null && request.statusCode > 0) {
                                val c = if (request.statusCode < 400) Status2xx else Status5xx
                                BadgePill("${request.statusCode} ${request.statusText}", c)
                            }
                            if (request.protocol.isNotBlank()) {
                                BadgePill(request.protocol, DevCyan)
                            }
                            if (request.tlsVersion.isNotBlank()) {
                                BadgePill(request.tlsVersion, Status2xx)
                            }
                            if (request.isPersisted) {
                                BadgePill("Room DB", DevCyan)
                            }
                        }
                        Text(
                            text = "مصدر الالتقاط: ${request.captureSource}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = request.url,
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (request.blockedByRule.isNotBlank()) {
                            Text(
                                text = "تم الحجب بواسطة: ${request.blockedByRule}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusBlocked
                            )
                        }
                    }
                }
            }

            // Action Buttons: Live OkHttp Probe + Copy cURL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onProbeNow,
                    enabled = !isProbing,
                    colors = ButtonDefaults.buttonColors(containerColor = DevCyan, contentColor = Color(0xFF0C0E17)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("network_live_probe_btn")
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF0C0E17)
                        )
                    } else {
                        Icon(Icons.Default.NetworkPing, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فحص حي (OkHttp)", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = {
                        val curl = UrlUtils.buildCurlCommand(request)
                        clipboard.setText(AnnotatedString(curl))
                        onCopyCurl("تم نسخ أمر cURL إلى الحافظة")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("network_copy_curl_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("نسخ كـ cURL", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (request.probeError != null) {
                Text(
                    text = "خطأ الفحص: ${request.probeError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Status5xx
                )
            }

            // Telemetry Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallInfoCard("النوع", request.resourceType, Modifier.weight(1f))
                SmallInfoCard("الزمن", request.durationMs?.let { "${it} ms" } ?: "—", Modifier.weight(1f))
                SmallInfoCard("الحجم", UrlUtils.formatBytes(request.sizeBytes), Modifier.weight(1f))
                SmallInfoCard("تحويلات", request.redirectCount.toString(), Modifier.weight(1f))
            }

            if (request.cipherSuite.isNotBlank()) {
                Text(
                    text = "تشفير TLS: ${request.cipherSuite}",
                    style = MonoSmallStyle,
                    color = Status2xx
                )
            }

            // Security Headers Audit (when response headers are available)
            if (request.responseHeaders.isNotEmpty()) {
                SecurityHeadersAuditCard(responseHeaders = request.responseHeaders)
            }

            HeadersSection(title = "ترويسات الطلب (Request Headers)", headers = request.requestHeaders)
            HeadersSection(title = "ترويسات الاستجابة (Response Headers)", headers = request.responseHeaders)

            if (request.requestBodyPreview.isNotBlank()) {
                CodePreviewBlock("حمولة الطلب (Request Payload)", request.requestBodyPreview)
            }
            if (request.responseBodyPreview.isNotBlank()) {
                CodePreviewBlock("معاينة الاستجابة (Response Preview)", request.responseBodyPreview)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BadgePill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.18f)
    ) {
        Text(
            text = text,
            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SmallInfoCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SecurityHeadersAuditCard(responseHeaders: Map<String, String>) {
    val lowerKeys = responseHeaders.keys.map { it.lowercase() }.toSet()
    val checks = listOf(
        "Strict-Transport-Security (HSTS)" to ("strict-transport-security" in lowerKeys),
        "Content-Security-Policy (CSP)" to ("content-security-policy" in lowerKeys),
        "X-Content-Type-Options" to ("x-content-type-options" in lowerKeys),
        "X-Frame-Options" to ("x-frame-options" in lowerKeys)
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = DevCyan, modifier = Modifier.size(18.dp))
                Text("تدقيق ترويسات الأمان", style = MaterialTheme.typography.titleSmall, color = DevCyan)
            }
            checks.forEach { (name, present) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = name, style = MonoSmallStyle)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (present) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (present) Status2xx else Status4xx,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (present) "موجود" else "غير مضبوط",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (present) Status2xx else Status4xx
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeadersSection(title: String, headers: Map<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = "$title (${headers.size})", style = MaterialTheme.typography.titleSmall, color = EmberOrange)
        if (headers.isEmpty()) {
            Text(
                text = "اضغط «فحص حي (OkHttp)» لجلب جميع ترويسات الخادم الكاملة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        headers.entries.forEach { (k, v) ->
                            Column {
                                Text(text = k, style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold), color = DevCyan)
                                Text(text = v, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface)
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
private fun CodePreviewBlock(title: String, content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = DevCyan)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Text(
                    text = content,
                    style = MonoSmallStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                )
            }
        }
    }
}
