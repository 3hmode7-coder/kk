package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DownloadEntity
import com.example.data.SitePermissionEntity
import com.example.engine.UrlUtils
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status5xx
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserManagerSheet(
    currentHost: String,
    downloads: List<DownloadEntity>,
    sitePermissions: List<SitePermissionEntity>,
    onDeleteDownload: (Long) -> Unit,
    onClearDownloads: () -> Unit,
    onUpsertSitePermission: (SitePermissionEntity) -> Unit,
    onDeleteSitePermission: (String) -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSection by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مدير التنزيلات وأذونات المواقع", style = MaterialTheme.typography.titleLarge)
                if (selectedSection == 0 && downloads.isNotEmpty()) {
                    TextButton(onClick = onClearDownloads) {
                        Text("مسح الكل", color = Status5xx)
                    }
                }
            }

            TabRow(selectedTabIndex = selectedSection) {
                Tab(
                    selected = selectedSection == 0,
                    onClick = { selectedSection = 0 },
                    text = { Text("التنزيلات (${downloads.size})") },
                    icon = { Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("manager_downloads_tab")
                )
                Tab(
                    selected = selectedSection == 1,
                    onClick = { selectedSection = 1 },
                    text = { Text("أذونات المواقع (${sitePermissions.size})") },
                    icon = { Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("manager_permissions_tab")
                )
            }

            if (selectedSection == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(380.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (downloads.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد تنزيلات مسجلة بعد. أي ملف تقوم بتنزيله من المتصفح سيظهر هنا تلقائياً عبر Android DownloadManager.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        items(downloads, key = { it.id }) { item ->
                            GlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                accentColor = DevCyan,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = item.fileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.url,
                                            style = MonoSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = item.status,
                                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                                color = Status2xx
                                            )
                                            Text(
                                                text = UrlUtils.formatBytes(item.sizeBytes.takeIf { it > 0 }),
                                                style = MonoSmallStyle,
                                                color = DevCyan
                                            )
                                            Text(
                                                text = dateFmt.format(Date(item.createdAt)),
                                                style = MonoSmallStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(item.url))
                                            onCopyMessage("تم نسخ رابط التنزيل")
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ رابط الملف", tint = DevCyan, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteDownload(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف السجل", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (currentHost.isNotBlank() && !currentHost.startsWith("vulpis://")) {
                        val existingForCurrent = sitePermissions.firstOrNull { it.host.equals(currentHost, ignoreCase = true) }
                        if (existingForCurrent == null) {
                            Button(
                                onClick = {
                                    onUpsertSitePermission(SitePermissionEntity(host = currentHost))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrivateViolet, contentColor = Color.White),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("permissions_add_current_site_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إضافة قواعد أذونات للموقع الحالي ($currentHost)")
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (sitePermissions.isEmpty()) {
                            item {
                                Text(
                                    text = "السياسة الافتراضية الآمنة: يتم رفض طلبات الكاميرا والميكروفون والموقع الجغرافي تلقائياً ما لم تمنح إذناً صريحاً للموقع هنا.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            items(sitePermissions, key = { it.host }) { rule ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, PrivateViolet.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rule.host,
                                                style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                                                color = DevCyan
                                            )
                                            IconButton(
                                                onClick = { onDeleteSitePermission(rule.host) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف القاعدة", tint = Status5xx, modifier = Modifier.size(17.dp))
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                        PermissionToggleLine("JavaScript", rule.allowJavaScript) {
                                            onUpsertSitePermission(rule.copy(allowJavaScript = it))
                                        }
                                        PermissionToggleLine("ملفات تعريف الارتباط (Cookies)", rule.allowCookies) {
                                            onUpsertSitePermission(rule.copy(allowCookies = it))
                                        }
                                        PermissionToggleLine("الكاميرا والميكروفون (Media)", rule.allowMedia) {
                                            onUpsertSitePermission(rule.copy(allowMedia = it))
                                        }
                                        PermissionToggleLine("الموقع الجغرافي (Geolocation)", rule.allowLocation) {
                                            onUpsertSitePermission(rule.copy(allowLocation = it))
                                        }
                                    }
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
private fun PermissionToggleLine(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (checked) EmberOrange else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
