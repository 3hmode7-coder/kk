package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.BrowserExtensionEntity
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status5xx

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionsSheet(
    extensions: List<BrowserExtensionEntity>,
    onToggleExtension: (String, Boolean) -> Unit,
    onSaveCustomExtension: (
        existingId: String?,
        name: String,
        description: String,
        urlPattern: String,
        jsCode: String,
        cssCode: String,
        blockedDomainsCsv: String
    ) -> Unit,
    onDeleteCustomExtension: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingExtension by remember { mutableStateOf<BrowserExtensionEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مدير الإضافات (Add-ons)",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "متوافق مع سكربتات المحتوى وقواعد حجب النطاقات",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        editingExtension = null
                        showCreateDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmberOrange),
                    modifier = Modifier.testTag("extensions_add_custom_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("جديد", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(extensions, key = { it.id }) { ext ->
                    ExtensionItemCard(
                        extension = ext,
                        onToggle = { enabled -> onToggleExtension(ext.id, enabled) },
                        onEdit = {
                            editingExtension = ext
                            showCreateDialog = true
                        },
                        onDelete = { onDeleteCustomExtension(ext.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CustomExtensionDialog(
            initial = editingExtension,
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc, pattern, js, css, blocked ->
                onSaveCustomExtension(
                    editingExtension?.id,
                    name,
                    desc,
                    pattern,
                    js,
                    css,
                    blocked
                )
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ExtensionItemCard(
    extension: BrowserExtensionEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val accent = when (extension.iconKey) {
        "shield" -> Status2xx
        "dark_mode" -> Color(0xFF818CF8)
        "data_object" -> DevCyan
        "radar" -> EmberOrange
        "speed" -> Color(0xFFFBBF24)
        else -> DevCyan
    }

    GlassSurface(
        shape = RoundedCornerShape(18.dp),
        accentColor = if (extension.isEnabled) accent else null,
        elevated = extension.isEnabled,
        onClick = { expanded = !expanded },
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForKey(extension.iconKey),
                        contentDescription = extension.name,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = extension.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = extension.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Text(
                            text = "v${extension.version} • ${extension.urlPattern}",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = extension.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("ext_switch_${extension.id}")
                )
            }

            Text(
                text = extension.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    if (extension.blockedDomainsCsv.isNotBlank()) {
                        Text(
                            text = "نطاقات الحجب: ${extension.blockedDomainsCsv.take(180)}…",
                            style = MonoSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (extension.jsCode.isNotBlank()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.background
                            ) {
                                Text(
                                    text = extension.jsCode.take(280),
                                    style = MonoSmallStyle,
                                    color = DevCyan,
                                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                                )
                            }
                        }
                    }
                    if (!extension.isBuiltIn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onEdit) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تعديل")
                            }
                            TextButton(onClick = onDelete) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Status5xx, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حذف", color = Status5xx)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomExtensionDialog(
    initial: BrowserExtensionEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        urlPattern: String,
        jsCode: String,
        cssCode: String,
        blockedDomainsCsv: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var urlPattern by remember { mutableStateOf(initial?.urlPattern ?: "*") }
    var jsCode by remember { mutableStateOf(initial?.jsCode.orEmpty()) }
    var cssCode by remember { mutableStateOf(initial?.cssCode.orEmpty()) }
    var blockedDomains by remember { mutableStateOf(initial?.blockedDomainsCsv.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "إنشاء إضافة برمجية (UserScript)" else "تعديل الإضافة",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الإضافة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_ext_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("الوصف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = urlPattern,
                        onValueChange = { urlPattern = it },
                        label = { Text("URL Match Pattern (e.g. * or *.github.com)") },
                        singleLine = true,
                        textStyle = MonoSmallStyle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = jsCode,
                        onValueChange = { jsCode = it },
                        label = { Text("JavaScript Payload") },
                        placeholder = { Text("console.log('Vulpis Ext active!');", style = MonoSmallStyle) },
                        minLines = 3,
                        maxLines = 5,
                        textStyle = MonoSmallStyle,
                        modifier = Modifier.fillMaxWidth().testTag("custom_ext_js_input")
                    )
                    OutlinedTextField(
                        value = cssCode,
                        onValueChange = { cssCode = it },
                        label = { Text("Custom CSS Rules") },
                        placeholder = { Text("body { font-size: 16px; }", style = MonoSmallStyle) },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = MonoSmallStyle,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = blockedDomains,
                        onValueChange = { blockedDomains = it },
                        label = { Text("Blocked Domains (comma-separated)") },
                        placeholder = { Text("tracker.example.com, ads.site.net", style = MonoSmallStyle) },
                        singleLine = true,
                        textStyle = MonoSmallStyle,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description, urlPattern, jsCode, cssCode, blockedDomains) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("custom_ext_save_btn")
            ) {
                Text("حفظ وتفعيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

private fun iconForKey(key: String): ImageVector = when (key) {
    "shield" -> Icons.Default.Shield
    "dark_mode" -> Icons.Default.DarkMode
    "data_object" -> Icons.Default.DataObject
    "radar" -> Icons.Default.Radar
    "content_copy" -> Icons.Default.ContentCopy
    "speed" -> Icons.Default.Speed
    "code" -> Icons.Default.Code
    else -> Icons.Default.Extension
}
