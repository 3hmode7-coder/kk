package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.engine.ApiAuthType
import com.example.engine.ApiComposerDraft
import com.example.engine.NetworkProbeResult
import com.example.engine.PythonCodeGenerator
import com.example.engine.UrlUtils
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status4xx
import com.example.ui.theme.Status5xx

private val HTTP_METHODS = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiComposerSheet(
    draft: ApiComposerDraft,
    result: NetworkProbeResult?,
    isExecuting: Boolean,
    isHardwareKeystoreReady: Boolean,
    onDraftChange: ((ApiComposerDraft) -> ApiComposerDraft) -> Unit,
    onSaveAuthKeystore: () -> Unit,
    onClearAuthKeystore: () -> Unit,
    onSendRequest: () -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val supportsBody = draft.method in setOf("POST", "PUT", "PATCH", "DELETE")
    var revealSecret by remember { mutableStateOf(false) }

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
            Text(
                text = strings.apiExplorerTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = strings.apiExplorerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // HTTP Method Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HTTP_METHODS.forEach { method ->
                    FilterChip(
                        selected = draft.method == method,
                        onClick = { onDraftChange { it.copy(method = method) } },
                        label = {
                            Text(
                                text = method,
                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmberOrange.copy(alpha = 0.22f),
                            selectedLabelColor = EmberOrange
                        ),
                        modifier = Modifier.testTag("api_method_${method.lowercase()}")
                    )
                }
            }

            // Endpoint URL + Query Parameters + Headers + Body
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = draft.url,
                    onValueChange = { value -> onDraftChange { it.copy(url = value) } },
                    label = { Text("Endpoint URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MonoCodeStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_composer_url_input")
                )

                OutlinedTextField(
                    value = draft.queryParamsText,
                    onValueChange = { value -> onDraftChange { it.copy(queryParamsText = value) } },
                    label = { Text("Query Parameters (key=value per line)") },
                    placeholder = { Text("page=1\nlimit=20", style = MonoSmallStyle) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MonoSmallStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_composer_params_input")
                )
            }

            // Authentication Card (Android Keystore encrypted)
            GlassSurface(
                shape = RoundedCornerShape(18.dp),
                accentColor = PrivateViolet,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = PrivateViolet, modifier = Modifier.size(17.dp))
                            Text(strings.apiAuthSectionTitle, style = MaterialTheme.typography.titleSmall)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Status2xx.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Status2xx.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Status2xx, modifier = Modifier.size(11.dp))
                                Text(
                                    text = if (isHardwareKeystoreReady) "Keystore AES-GCM" else "Local AES",
                                    style = MonoSmallStyle,
                                    color = Status2xx
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ApiAuthType.entries.forEach { type ->
                            FilterChip(
                                selected = draft.authType == type,
                                onClick = { onDraftChange { it.copy(authType = type) } },
                                label = { Text(strings.labelForApiAuth(type), style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrivateViolet.copy(alpha = 0.24f),
                                    selectedLabelColor = DevCyan
                                ),
                                modifier = Modifier.testTag("api_auth_${type.name.lowercase()}")
                            )
                        }
                    }

                    if (draft.authType != ApiAuthType.NONE) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            if (draft.authType == ApiAuthType.BEARER) {
                                OutlinedTextField(
                                    value = draft.bearerToken,
                                    onValueChange = { v -> onDraftChange { it.copy(bearerToken = v) } },
                                    label = { Text("Bearer Token (Redacted in logs)") },
                                    singleLine = true,
                                    visualTransformation = if (revealSecret) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { revealSecret = !revealSecret }) {
                                            Icon(
                                                imageVector = if (revealSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "إظهار أو إخفاء الرمز"
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = MonoSmallStyle,
                                    modifier = Modifier.fillMaxWidth().testTag("api_auth_bearer_input")
                                )
                            } else if (draft.authType == ApiAuthType.API_KEY) {
                                OutlinedTextField(
                                    value = draft.apiKeyHeader,
                                    onValueChange = { v -> onDraftChange { it.copy(apiKeyHeader = v) } },
                                    label = { Text("Header Name (e.g. X-API-Key)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = MonoSmallStyle,
                                    modifier = Modifier.fillMaxWidth().testTag("api_auth_key_header_input")
                                )
                                OutlinedTextField(
                                    value = draft.apiKeyValue,
                                    onValueChange = { v -> onDraftChange { it.copy(apiKeyValue = v) } },
                                    label = { Text("API Key Value (Redacted in logs)") },
                                    singleLine = true,
                                    visualTransformation = if (revealSecret) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { revealSecret = !revealSecret }) {
                                            Icon(
                                                imageVector = if (revealSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "إظهار أو إخفاء المفتاح"
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = MonoSmallStyle,
                                    modifier = Modifier.fillMaxWidth().testTag("api_auth_key_value_input")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = onSaveAuthKeystore,
                                modifier = Modifier.testTag("api_auth_save_keystore_btn")
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.apiSaveEncryptedLabel, style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(onClick = onClearAuthKeystore) {
                                Text(strings.apiClearKeysLabel, color = Status5xx, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = draft.headersText,
                    onValueChange = { value -> onDraftChange { it.copy(headersText = value) } },
                    label = { Text("Headers (Key: Value per line)") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MonoSmallStyle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_composer_headers_input")
                )

                if (supportsBody) {
                    OutlinedTextField(
                        value = draft.bodyText,
                        onValueChange = { value -> onDraftChange { it.copy(bodyText = value) } },
                        label = { Text("Request Body (JSON / Text)") },
                        placeholder = { Text("""{"key": "value"}""", style = MonoSmallStyle) },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        textStyle = MonoSmallStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("api_composer_body_input")
                    )
                }
            }

            // Send Request + Copy as Python Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendRequest,
                    enabled = !isExecuting && draft.url.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DevCyan,
                        contentColor = Color(0xFF070A12)
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("api_composer_send_btn")
                ) {
                    if (isExecuting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF070A12)
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${strings.apiSendNowLabel} (${draft.method})", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val pyCode = PythonCodeGenerator.generateFromApiDraft(draft)
                        clipboard.setText(AnnotatedString(pyCode))
                        onCopyMessage(strings.pythonCopiedMessage)
                    },
                    enabled = draft.url.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("api_composer_copy_python_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.actionCopyPython, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            // Live Response Preview Card
            if (result != null) {
                val statusColor = when {
                    result.errorMessage != null -> Status5xx
                    result.statusCode in 200..299 -> Status2xx
                    result.statusCode in 400..499 -> Status4xx
                    else -> Status5xx
                }
                val formattedBody = remember(result.bodyPreview) {
                    UrlUtils.prettyPrintJsonIfPossible(result.bodyPreview)
                }
                val shareableText = remember(draft.url, draft.method, result, formattedBody) {
                    buildString {
                        appendLine("${draft.method} ${UrlUtils.appendQueryParams(draft.url, draft.queryParamsText)}")
                        appendLine("Status: ${result.statusCode} ${result.statusText}")
                        appendLine("Duration: ${result.durationMs} ms | Size: ${UrlUtils.formatBytes(result.sizeBytes)}")
                        if (result.responseHeaders.isNotEmpty()) {
                            appendLine("\n--- Response Headers ---")
                            result.responseHeaders.forEach { (k, v) -> appendLine("$k: $v") }
                        }
                        if (formattedBody.isNotBlank()) {
                            appendLine("\n--- Response Body ---")
                            appendLine(formattedBody)
                        }
                    }.trim()
                }

                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    accentColor = statusColor,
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = statusColor.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = if (result.statusCode > 0) "${result.statusCode} ${result.statusText}" else "ERROR",
                                        style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = "${result.durationMs}ms • ${UrlUtils.formatBytes(result.sizeBytes)}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(shareableText))
                                        onCopyMessage("تم نسخ استجابة API بالكامل")
                                    },
                                    modifier = Modifier.size(36.dp).testTag("api_composer_copy_response_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الاستجابة", tint = DevCyan, modifier = Modifier.size(17.dp))
                                }
                                IconButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "API Response: ${draft.method} ${draft.url}")
                                            putExtra(Intent.EXTRA_TEXT, shareableText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "مشاركة استجابة API"))
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "مشاركة الاستجابة", tint = EmberOrange, modifier = Modifier.size(17.dp))
                                }
                            }
                        }

                        if (result.errorMessage != null) {
                            Text(
                                text = result.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Status5xx
                            )
                        }

                        if (result.responseHeaders.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Text(
                                text = "${strings.apiResponseHeadersLabel} (${result.responseHeaders.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmberOrange
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                SelectionContainer {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        result.responseHeaders.entries.take(12).forEach { (k, v) ->
                                            Text(
                                                text = "$k: $v",
                                                style = MonoSmallStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (formattedBody.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Text(
                                text = "${strings.apiResponseBodyLabel} (JSON / Text)",
                                style = MaterialTheme.typography.labelLarge,
                                color = DevCyan
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                SelectionContainer {
                                    Text(
                                        text = formattedBody,
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
