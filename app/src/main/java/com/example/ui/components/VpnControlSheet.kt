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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.VpnDnsProfile
import com.example.engine.VpnRuntimeState
import com.example.engine.VpnStatus
import com.example.engine.VulpisVpnService
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DevCyan
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoSmallStyle
import com.example.ui.theme.PrivateViolet
import com.example.ui.theme.Status2xx
import com.example.ui.theme.Status5xx

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VpnControlSheet(
    vpnState: VpnRuntimeState,
    onSelectDnsProfile: (String) -> Unit,
    onUpdateProxyConfig: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var proxyHostInput by remember(vpnState.proxyHost) { mutableStateOf(vpnState.proxyHost) }
    var proxyPortInput by remember(vpnState.proxyPort) { mutableStateOf(if (vpnState.proxyPort > 0) vpnState.proxyPort.toString() else "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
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
                        imageVector = Icons.Default.VpnLock,
                        contentDescription = null,
                        tint = DevCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = strings.vpnTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (vpnState.isConnected) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Status2xx.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = strings.vpnConnected,
                            style = MonoSmallStyle.copy(fontWeight = FontWeight.Bold),
                            color = Status2xx,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Status Card
            GlassSurface(
                shape = RoundedCornerShape(20.dp),
                accentColor = if (vpnState.isConnected) Status2xx else DevCyan,
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = when (vpnState.status) {
                                    VpnStatus.CONNECTED -> strings.vpnConnected
                                    VpnStatus.CONNECTING -> strings.vpnConnecting
                                    VpnStatus.ERROR -> vpnState.lastError ?: "خطأ في الاتصال"
                                    VpnStatus.DISCONNECTED -> strings.vpnDisconnected
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (vpnState.isConnected) Status2xx else MaterialTheme.colorScheme.onSurface
                            )
                            if (vpnState.publicIp.isNotBlank()) {
                                Text(
                                    text = "IP: ${vpnState.publicIp} (${vpnState.latencyMs ?: 0}ms)",
                                    style = MonoCodeStyle,
                                    color = DevCyan
                                )
                            }
                        }
                        IconButton(
                            onClick = { VulpisVpnService.refreshPublicIp(context) },
                            enabled = vpnState.isConnected && !vpnState.isRefreshingIp,
                            modifier = Modifier.testTag("vpn_refresh_ip_btn")
                        ) {
                            if (vpnState.isRefreshingIp) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DevCyan)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "فحص IP", tint = DevCyan)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (vpnState.isConnected) {
                                VulpisVpnService.stopVpn(context)
                            } else {
                                onUpdateProxyConfig(proxyHostInput, proxyPortInput)
                                val profile = VpnDnsProfile.fromCode(vpnState.dnsProfile.code)
                                val portInt = proxyPortInput.toIntOrNull() ?: 0
                                VulpisVpnService.startVpn(context, profile, proxyHostInput, portInt)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (vpnState.isConnected) Status5xx else DevCyan,
                            contentColor = if (vpnState.isConnected) Color.White else Color(0xFF070A12)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("vpn_toggle_connect_btn")
                    ) {
                        Icon(
                            imageVector = if (vpnState.isConnected) Icons.Default.Security else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (vpnState.isConnected) strings.vpnDisconnect else strings.vpnConnect,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // DNS Profiles Section
            Text(
                text = "اختر مزود DNS المشفّر:",
                style = MaterialTheme.typography.titleSmall,
                color = EmberOrange
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VpnDnsProfile.entries.forEach { profile ->
                    val selected = vpnState.dnsProfile == profile
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        accentColor = if (selected) DevCyan else null,
                        onClick = { onSelectDnsProfile(profile.code) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vpn_dns_${profile.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = profile.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${profile.primaryDns} • ${profile.tagAr}",
                                    style = MonoSmallStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = DevCyan, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Optional Custom HTTP Proxy Section
            Text(
                text = "بروكسي HTTP اختياري (اختياري تماماً):",
                style = MaterialTheme.typography.titleSmall,
                color = PrivateViolet
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = proxyHostInput,
                    onValueChange = { proxyHostInput = it },
                    label = { Text("مضيف البروكسي (Host)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MonoSmallStyle,
                    modifier = Modifier
                        .weight(2f)
                        .testTag("vpn_proxy_host_input")
                )
                OutlinedTextField(
                    value = proxyPortInput,
                    onValueChange = { proxyPortInput = it },
                    label = { Text("المنفذ (Port)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MonoSmallStyle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vpn_proxy_port_input")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
