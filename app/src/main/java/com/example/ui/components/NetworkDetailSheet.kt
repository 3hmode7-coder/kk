package com.example.ui.components

import android.content.Intent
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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NetworkPing
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.NetworkRequestLog
import com.example.engine.UrlUtils
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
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
    onEditAndReplay: () -> Unit,
    onCopyCurl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    fun copyToClipboard(text: String, confirmation: String) {
        clipboard.setText(AnnotatedString(text))
        onCopyCurl(confirmation)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "محلل تفاصيل الاتصال",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row {
                    IconButton(
                        onClick = {
                            copyToClipboard(
                                UrlUtils.formatNetworkLogAsText(request),
                                "تم نسخ نص الاتصال بالكامل"
                            )
                        },
                        modifier = Modifier.testTag("network_copy_header_quick_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy_text),
                            tint = DevCyan
                        )
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Vulpis Network Log: ${request.method} ${request.host}")
                                putExtra(Intent.EXTRA_TEXT, UrlUtils.formatNetworkLogAsText(request))
                            }
                            context.startActivity(Intent.createChooser(intent, "مشاركة تفاصيل الاتصال"))
                        },
                        modifier = Modifier.testTag("network_share_detail_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة تقرير الاتصال",
                            tint = EmberOrange
                        )
                    }
                }
            }

            // Frosted Crystal URL & Badges Card (text is directly selectable too!)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    accentColor = DevCyan,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        SelectionContainer {
                            Text(
                                text = request.url,
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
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

            // Primary Actions: Live OkHttp Probe + Edit & Replay in API Composer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onProbeNow,
                    enabled = !isProbing,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DevCyan, contentColor = Color(0xFF070A12)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("network_live_probe_btn")
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF070A12)
                        )
                    } else {
                        Icon(Icons.Default.NetworkPing, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("فحص حي", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onEditAndReplay,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrivateViolet, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("network_edit_replay_btn")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_edit_replay), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }

            // Dedicated Copy Actions Row: Copy URL + Copy Full Text + Copy cURL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { copyToClipboard(request.url, "تم نسخ رابط الاتصال") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("network_copy_url_btn")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نسخ الرابط", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        copyToClipboard(
                            UrlUtils.formatNetworkLogAsText(request),
                            "تم نسخ النص الكامل للاتصال"
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("network_copy_full_text_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نسخ النص", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        copyToClipboard(
                            UrlUtils.buildCurlCommand(request),
                            "تم نسخ أمر cURL إلى الحافظة"
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("network_copy_curl_btn")
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("cURL", style = MaterialTheme.typography.labelMedium, maxLines = 1)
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
                SelectionContainer {
                    Text(
                        text = "تشفير TLS: ${request.cipherSuite}",
                        style = MonoSmallStyle,
                        color = Status2xx
                    )
                }
            }

            // Security Headers Audit (when response headers are available)
            if (request.responseHeaders.isNotEmpty()) {
                SecurityHeadersAuditCard(responseHeaders = request.responseHeaders)
            }

            HeadersSection(
                title = "ترويسات الطلب (Request Headers)",
                headers = request.requestHeaders,
                copyTag = "copy_request_headers_btn",
                onCopy = { text -> copyToClipboard(text, "تم نسخ ترويسات الطلب") }
            )
            HeadersSection(
                title = "ترويسات الاستجابة (Response Headers)",
                headers = request.responseHeaders,
                copyTag = "copy_response_headers_btn",
                onCopy = { text -> copyToClipboard(text, "تم نسخ ترويسات الاستجابة") }
            )

            if (request.requestBodyPreview.isNotBlank()) {
                val prettyReq = remember(request.requestBodyPreview) {
                    UrlUtils.prettyPrintJsonIfPossible(request.requestBodyPreview)
                }
                CodePreviewBlock(
                    title = "حمولة الطلب (Request Payload)",
                    content = prettyReq,
                    copyTag = "copy_request_body_btn",
                    onCopy = { copyToClipboard(prettyReq, "تم نسخ حمولة الطلب") }
                )
            }
            if (request.responseBodyPreview.isNotBlank()) {
                val prettyResp = remember(request.responseBodyPreview) {
                    UrlUtils.prettyPrintJsonIfPossible(request.responseBodyPreview)
                }
                CodePreviewBlock(
                    title = "معاينة الاستجابة (JSON / Text)",
                    content = prettyResp,
                    copyTag = "copy_response_body_btn",
                    onCopy = { copyToClipboard(prettyResp, "تم نسخ نص الاستجابة") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BadgePill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = color.copy(alpha = 0.18f)
    ) {
        Text(
            text = text,
            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SmallInfoCard(label: String, value: String, modifier: Modifier = Modifier) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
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

    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        accentColor = DevCyan,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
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
private fun HeadersSection(
    title: String,
    headers: Map<String, String>,
    copyTag: String,
    onCopy: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "$title (${headers.size})", style = MaterialTheme.typography.titleSmall, color = EmberOrange)
            if (headers.isNotEmpty()) {
                IconButton(
                    onClick = {
                        val formatted = headers.entries.joinToString("\n") { (k, v) -> "$k: $v" }
                        onCopy(formatted)
                    },
                    modifier = Modifier.size(36.dp).testTag(copyTag)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "نسخ $title",
                        tint = DevCyan,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (headers.isEmpty()) {
            Text(
                text = "اضغط «فحص حي عبر OkHttp» لجلب جميع ترويسات الخادم الكاملة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectionContainer {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            headers.entries.forEach { (k, v) ->
                                Column {
                                    Text(text = k, style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold), color = DevCyan)
                                    Text(text = v, style = MonoSmallStyle, color = MaterialTheme.colorScheme.onSurface)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodePreviewBlock(
    title: String,
    content: String,
    copyTag: String,
    onCopy: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = DevCyan)
            IconButton(
                onClick = onCopy,
                modifier = Modifier.size(36.dp).testTag(copyTag)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "نسخ $title",
                    tint = DevCyan,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            GlassSurface(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SelectionContainer {
                    Text(
                        text = content,
                        style = MonoSmallStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}
