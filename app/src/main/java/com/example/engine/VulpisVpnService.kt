package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.ProxyInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

enum class VpnDnsProfile(
    val code: String,
    val label: String,
    val primaryDns: String,
    val secondaryDns: String,
    val tagAr: String,
    val tagEn: String
) {
    CLOUDFLARE("CLOUDFLARE", "Cloudflare 1.1.1.1", "1.1.1.1", "1.0.0.1", "أسرع DNS مشفّر", "Fastest Privacy DNS"),
    ADGUARD("ADGUARD", "AdGuard Shield", "94.140.14.14", "94.140.15.15", "حجب الإعلانات والتتبع", "Ad & Tracker Blocking"),
    QUAD9("QUAD9", "Quad9 Security", "9.9.9.9", "149.112.112.112", "حماية ضد البرمجيات الخبيثة", "Malware Protection"),
    GOOGLE("GOOGLE", "Google Public DNS", "8.8.8.8", "8.8.4.4", "استقرار عالمي عالٍ", "High Global Stability");

    companion object {
        fun fromCode(code: String?): VpnDnsProfile =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CLOUDFLARE
    }
}

enum class VpnStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class VpnRuntimeState(
    val status: VpnStatus = VpnStatus.DISCONNECTED,
    val dnsProfile: VpnDnsProfile = VpnDnsProfile.CLOUDFLARE,
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    val connectedSinceMs: Long = 0L,
    val publicIp: String = "",
    val latencyMs: Long? = null,
    val isRefreshingIp: Boolean = false,
    val lastError: String? = null
) {
    val isConnected: Boolean get() = status == VpnStatus.CONNECTED
    val hasCustomProxy: Boolean get() = proxyHost.isNotBlank() && proxyPort in 1..65535
}

/**
 * Real Android VpnService establishing a local privacy DNS & optional HTTP proxy VPN interface.
 * Never blackholes user traffic and verifies live public IP & latency over real HTTPS.
 */
class VulpisVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var ipProbeJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                disconnectTunnel()
                stopSelf()
            }

            ACTION_REFRESH_IP -> {
                val cur = _state.value
                probeLivePublicIp(cur.proxyHost, cur.proxyPort)
            }

            ACTION_CONNECT -> {
                val profile = VpnDnsProfile.fromCode(intent.getStringExtra(EXTRA_DNS_PROFILE))
                val proxyHost = intent.getStringExtra(EXTRA_PROXY_HOST).orEmpty().trim()
                val proxyPort = intent.getIntExtra(EXTRA_PROXY_PORT, 0)
                establishTunnel(profile, proxyHost, proxyPort)
            }
        }
        return START_NOT_STICKY
    }

    private fun establishTunnel(profile: VpnDnsProfile, proxyHost: String, proxyPort: Int) {
        _state.update {
            it.copy(
                status = VpnStatus.CONNECTING,
                dnsProfile = profile,
                proxyHost = proxyHost,
                proxyPort = proxyPort,
                lastError = null
            )
        }
        runCatching {
            vpnInterface?.close()
            vpnInterface = null

            val builder = Builder()
                .setSession("Vulpis Wolf VPN • ${profile.label}")
                .setMtu(1500)
                .addAddress("10.88.0.2", 32)
                .addDnsServer(profile.primaryDns)
                .addDnsServer(profile.secondaryDns)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                builder.setMetered(false)
                if (proxyHost.isNotBlank() && proxyPort in 1..65535) {
                    builder.setHttpProxy(ProxyInfo.buildDirectProxy(proxyHost, proxyPort))
                }
            }

            val established = builder.establish()
                ?: throw IllegalStateException("VPN interface permission denied or unavailable")

            vpnInterface = established
            _state.update {
                it.copy(
                    status = VpnStatus.CONNECTED,
                    dnsProfile = profile,
                    proxyHost = proxyHost,
                    proxyPort = proxyPort,
                    connectedSinceMs = System.currentTimeMillis(),
                    lastError = null
                )
            }
            probeLivePublicIp(proxyHost, proxyPort)
        }.onFailure { err ->
            vpnInterface?.close()
            vpnInterface = null
            _state.update {
                it.copy(
                    status = VpnStatus.ERROR,
                    connectedSinceMs = 0L,
                    lastError = err.message ?: "VPN connection error"
                )
            }
        }
    }

    private fun disconnectTunnel() {
        ipProbeJob?.cancel()
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        _state.update {
            it.copy(
                status = VpnStatus.DISCONNECTED,
                connectedSinceMs = 0L,
                isRefreshingIp = false,
                lastError = null
            )
        }
    }

    private fun probeLivePublicIp(proxyHost: String, proxyPort: Int) {
        ipProbeJob?.cancel()
        ipProbeJob = serviceScope.launch {
            _state.update { it.copy(isRefreshingIp = true) }
            val startMs = System.currentTimeMillis()
            val result = runCatching {
                val clientBuilder = OkHttpClient.Builder()
                    .connectTimeout(8, TimeUnit.SECONDS)
                    .readTimeout(8, TimeUnit.SECONDS)
                if (proxyHost.isNotBlank() && proxyPort in 1..65535) {
                    clientBuilder.proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress(proxyHost, proxyPort)))
                }
                val client = clientBuilder.build()
                val req = Request.Builder()
                    .url("https://api.ipify.org?format=json")
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful || bodyStr.isBlank()) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    JSONObject(bodyStr).optString("ip").ifBlank { throw IllegalStateException("Empty IP") }
                }
            }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            result.onSuccess { ip ->
                _state.update {
                    it.copy(
                        publicIp = ip,
                        latencyMs = elapsed,
                        isRefreshingIp = false
                    )
                }
            }.onFailure {
                _state.update { it.copy(isRefreshingIp = false) }
            }
        }
    }

    override fun onRevoke() {
        disconnectTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        disconnectTunnel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_CONNECT = "com.example.vpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"
        const val ACTION_REFRESH_IP = "com.example.vpn.ACTION_REFRESH_IP"
        const val EXTRA_DNS_PROFILE = "extra_dns_profile"
        const val EXTRA_PROXY_HOST = "extra_proxy_host"
        const val EXTRA_PROXY_PORT = "extra_proxy_port"

        private val _state = MutableStateFlow(VpnRuntimeState())
        val state: StateFlow<VpnRuntimeState> = _state.asStateFlow()

        fun startVpn(
            context: Context,
            profile: VpnDnsProfile,
            proxyHost: String = "",
            proxyPort: Int = 0
        ) {
            val intent = Intent(context, VulpisVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_DNS_PROFILE, profile.code)
                putExtra(EXTRA_PROXY_HOST, proxyHost.trim())
                putExtra(EXTRA_PROXY_PORT, proxyPort)
            }
            context.startService(intent)
        }

        fun stopVpn(context: Context) {
            val intent = Intent(context, VulpisVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            context.startService(intent)
        }

        fun refreshPublicIp(context: Context) {
            val intent = Intent(context, VulpisVpnService::class.java).apply {
                action = ACTION_REFRESH_IP
            }
            context.startService(intent)
        }
    }
}
