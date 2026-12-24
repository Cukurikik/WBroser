package com.example.network.presentation

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.data.NetworkRepository
import com.example.network.domain.CertPinEntry
import com.example.network.domain.ClientCertProfile
import com.example.network.domain.CustomHeaderRule
import com.example.network.domain.DomainProxyRule
import com.example.network.domain.HostOverrideRule
import com.example.network.domain.NetworkEngine
import com.example.network.domain.NetworkEventLog
import com.example.network.domain.NetworkProtocolSettings
import com.example.network.domain.NetworkUiState
import com.example.network.domain.ProxyType
import com.example.network.domain.RedirectHopEntry
import com.example.network.domain.SimulationPreset
import com.example.network.domain.SplitHorizonDnsRule
import com.example.network.domain.TabNetworkStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class NetworkViewModel(application: Application) : AndroidViewModel(application) {

    private val appCtx = application.applicationContext
    private val repo = NetworkRepository(appCtx)

    private val _state = MutableStateFlow(
        NetworkUiState(
            settings = repo.loadSettings(),
            totalMonthlyBytes = repo.loadMonthlyBytes(),
            domainUsageBytes = repo.loadDomainUsage()
        )
    )
    val state: StateFlow<NetworkUiState> = _state.asStateFlow()

    var onAutoRetryOnlineRequested: (() -> Unit)? = null
    var activeHostProvider: () -> String = { "" }
    var activeTabProvider: () -> Pair<String, String>? = { null }

    private val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var lastUidRx = TrafficStats.getUidRxBytes(Process.myUid()).coerceAtLeast(0L)
    private var lastUidTx = TrafficStats.getUidTxBytes(Process.myUid()).coerceAtLeast(0L)
    private var wasOffline = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val (online, metered, captive) = NetworkEngine.checkConnectivityAndCaptivePortal(appCtx)
            appendEvent(
                "Koneksi Tersedia",
                if (metered) "Terhubung ke jaringan seluler/terukur" else "Terhubung ke Wi-Fi / jaringan tak terukur"
            )
            _state.update { it.copy(isNetworkOnline = online, isConnectionMetered = metered, captivePortalDetected = captive) }
            if (wasOffline && _state.value.settings.offlineAutoRetry) {
                wasOffline = false
                viewModelScope.launch(Dispatchers.Main) {
                    onAutoRetryOnlineRequested?.invoke()
                }
                showBanner("Koneksi kembali aktif — memuat ulang tab yang terputus")
            }
            refreshSystemNetworkDetails()
        }

        override fun onLost(network: Network) {
            wasOffline = true
            appendEvent("Koneksi Terputus", "Tidak ada jaringan aktif")
            _state.update { it.copy(isNetworkOnline = false, captivePortalDetected = false) }
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            val captive = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
            _state.update { it.copy(isConnectionMetered = metered, captivePortalDetected = captive) }
        }
    }

    init {
        runCatching { cm?.registerDefaultNetworkCallback(networkCallback) }
        refreshSystemNetworkDetails()
        startTrafficSampler()
    }

    private fun startTrafficSampler() {
        viewModelScope.launch(Dispatchers.IO) {
            var ticks = 0
            while (isActive) {
                delay(1000L)
                val curRx = TrafficStats.getUidRxBytes(Process.myUid()).coerceAtLeast(0L)
                val curTx = TrafficStats.getUidTxBytes(Process.myUid()).coerceAtLeast(0L)
                val dRx = (curRx - lastUidRx).coerceAtLeast(0L)
                val dTx = (curTx - lastUidTx).coerceAtLeast(0L)
                lastUidRx = curRx
                lastUidTx = curTx

                val rxKbps = (dRx * 8f) / 1000f
                val txKbps = (dTx * 8f) / 1000f
                val deltaTotal = dRx + dTx
                val curHost = activeHostProvider()
                val activeTab = activeTabProvider()

                _state.update { cur ->
                    val nextMonthly = cur.totalMonthlyBytes + deltaTotal
                    val nextDomains = if (deltaTotal > 0 && curHost.isNotBlank()) {
                        cur.domainUsageBytes.toMutableMap().apply {
                            put(curHost, (get(curHost) ?: 0L) + deltaTotal)
                        }
                    } else cur.domainUsageBytes

                    val nextTabs = if (activeTab != null) {
                        val (tid, title) = activeTab
                        val existing = cur.tabStats[tid] ?: TabNetworkStats(tid, title)
                        cur.tabStats.toMutableMap().apply {
                            put(tid, existing.copy(title = title, rxBytes = existing.rxBytes + dRx, txBytes = existing.txBytes + dTx))
                        }
                    } else cur.tabStats

                    val quotaExceeded = nextMonthly > cur.settings.monthlyQuotaLimitMb.toLong() * 1024L * 1024L
                    cur.copy(
                        rxBandwidthHistoryKbps = (cur.rxBandwidthHistoryKbps.drop(1) + rxKbps),
                        txBandwidthHistoryKbps = (cur.txBandwidthHistoryKbps.drop(1) + txKbps),
                        currentRxKbps = rxKbps,
                        currentTxKbps = txKbps,
                        totalMonthlyBytes = nextMonthly,
                        domainUsageBytes = nextDomains,
                        tabStats = nextTabs,
                        quotaAlertTriggered = quotaExceeded
                    )
                }
                ticks++
                if (ticks % 10 == 0 && deltaTotal > 0) {
                    repo.saveMonthlyBytes(_state.value.totalMonthlyBytes)
                    repo.saveDomainUsage(_state.value.domainUsageBytes)
                }
            }
        }
    }

    fun refreshSystemNetworkDetails() {
        viewModelScope.launch(Dispatchers.IO) {
            val (ifaces, ipv6Report) = NetworkEngine.inspectSystemInterfacesAndIpv6()
            val (online, metered, captive) = NetworkEngine.checkConnectivityAndCaptivePortal(appCtx)
            _state.update {
                it.copy(
                    activeInterfaces = ifaces,
                    ipv6PrivacyReport = ipv6Report,
                    isNetworkOnline = online,
                    isConnectionMetered = metered,
                    captivePortalDetected = captive
                )
            }
        }
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    private fun appendEvent(title: String, detail: String) {
        _state.update {
            it.copy(eventTimeline = (listOf(NetworkEventLog(title = title, detail = detail)) + it.eventTimeline).take(35))
        }
    }

    fun updateSettings(transform: (NetworkProtocolSettings) -> NetworkProtocolSettings) {
        val next = transform(_state.value.settings)
        _state.update { it.copy(settings = next) }
        repo.saveSettings(next)
    }

    // 1001, 1002, 1058, 1059: Proxy Rules & Latency Testing
    fun addProxyRule(domainPattern: String, type: ProxyType, host: String, port: Int, username: String, password: String, remoteDns: Boolean, isFailover: Boolean) {
        if (host.isBlank()) return
        val rule = DomainProxyRule(
            domainPattern = domainPattern.trim().ifBlank { "*" },
            proxyType = type,
            host = host.trim(),
            port = port.coerceIn(1, 65535),
            username = username.trim(),
            remoteDns = remoteDns,
            isFailover = isFailover
        )
        updateSettings { it.copy(proxyRules = it.proxyRules + rule) }
        if (username.isNotBlank() && password.isNotBlank()) {
            val nextCreds = _state.value.proxyVaultCredentials.toMutableMap().apply { put(rule.id, password) }
            _state.update { it.copy(proxyVaultCredentials = nextCreds) }
        }
        appendEvent("Aturan Proxy Ditambahkan", "${rule.domainPattern} -> ${rule.proxyType.name} ${rule.host}:${rule.port}")
        showBanner("Aturan proxy ${rule.host}:${rule.port} disimpan")
    }

    fun toggleProxyRule(id: String) {
        updateSettings { s ->
            s.copy(proxyRules = s.proxyRules.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
        }
    }

    fun removeProxyRule(id: String) {
        updateSettings { s -> s.copy(proxyRules = s.proxyRules.filterNot { it.id == id }) }
    }

    fun testAllProxyLatencies() {
        val rules = _state.value.settings.proxyRules
        if (rules.isEmpty()) {
            showBanner("Belum ada server proxy untuk diuji")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isToolRunning = true) }
            val updated = rules.map { r -> r.copy(lastLatencyMs = NetworkEngine.runProxyLatencyCheck(r)) }
            updateSettings { it.copy(proxyRules = updated) }
            _state.update { it.copy(isToolRunning = false) }
            showBanner("Uji latensi ${updated.size} server proxy selesai")
        }
    }

    // 1088: Encrypted Proxy Vault
    fun saveOrUnlockProxyVault(passphrase: String, saveNew: Boolean) {
        if (passphrase.isBlank()) {
            showBanner("Masukkan frasa sandi vault")
            return
        }
        if (saveNew || repo.loadEncryptedProxyVault() == null) {
            val blob = NetworkEngine.encryptVaultMap(_state.value.proxyVaultCredentials, passphrase)
            repo.saveEncryptedProxyVault(blob)
            _state.update { it.copy(proxyVaultUnlocked = true) }
            showBanner("Brankas kredensial proxy dienkripsi (AES-256-GCM)")
        } else {
            val blob = repo.loadEncryptedProxyVault().orEmpty()
            NetworkEngine.decryptVaultMap(blob, passphrase).onSuccess { map ->
                _state.update { it.copy(proxyVaultUnlocked = true, proxyVaultCredentials = map) }
                showBanner("Brankas proxy dibuka (${map.size} kredensial)")
            }.onFailure {
                showBanner("Frasa sandi vault proxy salah")
            }
        }
    }

    // 1004: Custom Hosts Override
    fun addHostOverride(domain: String, ip: String) {
        if (domain.isBlank() || ip.isBlank()) return
        val rule = HostOverrideRule(domain = domain.trim().lowercase(), ipAddress = ip.trim())
        updateSettings { it.copy(hostOverrides = listOf(rule) + it.hostOverrides) }
        showBanner("Override Hosts: ${rule.domain} -> ${rule.ipAddress}")
    }

    fun removeHostOverride(id: String) {
        updateSettings { s -> s.copy(hostOverrides = s.hostOverrides.filterNot { it.id == id }) }
    }

    // 1015, 1016, 1017: DNS Lookup, Cache Flush & Split-Horizon
    fun runManualDnsLookup(domain: String) {
        if (domain.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val log = NetworkEngine.resolveDnsReal(domain, _state.value.settings)
            _state.update { cur ->
                val nextCache = cur.dnsCacheEntries.toMutableMap().apply { put(log.domain, log.resolvedIps) }
                cur.copy(
                    dnsQueryLogs = (listOf(log) + cur.dnsQueryLogs).take(40),
                    dnsCacheEntries = nextCache
                )
            }
        }
    }

    fun recordObservedHostDns(host: String) {
        if (host.isBlank() || _state.value.dnsCacheEntries.containsKey(host)) return
        runManualDnsLookup(host)
    }

    fun flushDnsCache() {
        _state.update { it.copy(dnsCacheEntries = emptyMap()) }
        appendEvent("Flush Cache DNS", "Seluruh entri cache DNS internal dikosongkan")
        showBanner("Cache DNS internal dikosongkan")
    }

    fun addSplitHorizonRule(suffix: String, resolverIp: String, useDoH: Boolean) {
        if (suffix.isBlank() || resolverIp.isBlank()) return
        val rule = SplitHorizonDnsRule(domainSuffix = suffix.trim(), resolverIp = resolverIp.trim(), useDoH = useDoH)
        updateSettings { it.copy(splitHorizonRules = it.splitHorizonRules + rule) }
        showBanner("Aturan Split-Horizon untuk '${rule.domainSuffix}' disimpan")
    }

    fun removeSplitHorizonRule(id: String) {
        updateSettings { s -> s.copy(splitHorizonRules = s.splitHorizonRules.filterNot { it.id == id }) }
    }

    // 1024, 1028: Custom UA & Custom Request Header
    fun setDomainUserAgent(domain: String, ua: String) {
        if (domain.isBlank()) return
        updateSettings { s ->
            val next = s.customUaByDomain.toMutableMap()
            if (ua.isBlank()) next.remove(domain.trim().lowercase()) else next[domain.trim().lowercase()] = ua.trim()
            s.copy(customUaByDomain = next)
        }
        showBanner("User-Agent untuk ${domain.trim()} diperbarui")
    }

    fun addCustomHeader(domainPattern: String, name: String, value: String) {
        if (name.isBlank()) return
        val r = CustomHeaderRule(domainPattern = domainPattern.trim().ifBlank { "*" }, headerName = name.trim(), headerValue = value.trim())
        updateSettings { it.copy(customRequestHeaders = it.customRequestHeaders + r) }
        showBanner("Header kustom '${r.headerName}' ditambahkan")
    }

    fun removeCustomHeader(id: String) {
        updateSettings { s -> s.copy(customRequestHeaders = s.customRequestHeaders.filterNot { it.id == id }) }
    }

    // 1041, 1042, 1043, 1078: Cert Pin, Self-Signed Whitelist, mTLS, HSTS
    fun addCertPin(host: String, sha256: String) {
        if (host.isBlank() || sha256.isBlank()) return
        val entry = CertPinEntry(host = host.trim().lowercase(), sha256Fingerprint = sha256.trim())
        updateSettings { it.copy(certPins = listOf(entry) + it.certPins) }
        showBanner("Pin sertifikat SHA-256 disimpan untuk ${entry.host}")
    }

    fun removeCertPin(id: String) {
        updateSettings { s -> s.copy(certPins = s.certPins.filterNot { it.id == id }) }
    }

    fun addSelfSignedHost(host: String) {
        val h = host.trim().lowercase()
        if (h.isBlank()) return
        updateSettings { it.copy(selfSignedWhitelist = (it.selfSignedWhitelist + h).distinct()) }
        showBanner("$h ditambahkan ke pengecualian Self-Signed")
    }

    fun removeSelfSignedHost(host: String) {
        updateSettings { it.copy(selfSignedWhitelist = it.selfSignedWhitelist - host) }
    }

    fun addClientCert(alias: String, hostPattern: String, cn: String) {
        if (alias.isBlank() || cn.isBlank()) return
        val c = ClientCertProfile(alias = alias.trim(), hostPattern = hostPattern.trim().ifBlank { "*" }, subjectCn = cn.trim())
        updateSettings { it.copy(clientCerts = it.clientCerts + c) }
        showBanner("Profil sertifikat klien mTLS '${c.alias}' ditambahkan")
    }

    fun addHstsHost(host: String) {
        val h = host.trim().lowercase()
        if (h.isBlank()) return
        updateSettings { it.copy(hstsPinnedHosts = (it.hstsPinnedHosts + h).distinct()) }
        showBanner("$h dikunci ke HSTS (wajib HTTPS)")
    }

    fun removeHstsHost(host: String) {
        updateSettings { it.copy(hstsPinnedHosts = it.hstsPinnedHosts - host) }
    }

    // 1051, 1052: Redirects & HTTP Status
    fun recordRedirectHop(fromUrl: String, toUrl: String, statusCode: Int) {
        _state.update {
            it.copy(redirectChain = (listOf(RedirectHopEntry(fromUrl = fromUrl, toUrl = toUrl, statusCode = statusCode)) + it.redirectChain).take(30))
        }
    }

    fun recordTabStatus(tabId: String, title: String, statusCode: Int) {
        _state.update { cur ->
            val prev = cur.tabStats[tabId] ?: TabNetworkStats(tabId, title)
            cur.copy(tabStats = cur.tabStats + (tabId to prev.copy(title = title, lastStatusCode = statusCode)))
        }
    }

    // 1055, 1056, 1057, 1071: Ping, Port, WHOIS, TLS ALPN
    fun runPingOrPortCheck(host: String, port: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isToolRunning = true, utilityToolOutput = "Menjalankan pengujian TCP ke $host:$port...") }
            val res = NetworkEngine.runPingAndPortCheck(host, port)
            _state.update { it.copy(isToolRunning = false, utilityToolOutput = res) }
        }
    }

    fun runWhois(domain: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isToolRunning = true, utilityToolOutput = "Menanyakan WHOIS & DNS untuk $domain...") }
            val res = NetworkEngine.runWhoisLookup(domain)
            _state.update { it.copy(isToolRunning = false, utilityToolOutput = res) }
        }
    }

    fun runTlsAlpnInspect(host: String, autoPin: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isToolRunning = true, tlsAlpnReport = "Menginspeksi jabat tangan TLS pada $host:443...") }
            val (report, sha256) = NetworkEngine.inspectTlsAlpnAndCert(host, 443)
            _state.update { it.copy(isToolRunning = false, tlsAlpnReport = report) }
            if (autoPin && sha256 != null) {
                addCertPin(host, sha256)
            }
        }
    }

    // 1020-1023: Remote Protocol Explorer (FTP/FTPS/SFTP/WebDAV/Gemini/Gopher)
    fun exploreProtocol(protocol: String, hostOrUrl: String, port: Int, user: String, pass: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(isToolRunning = true, remoteExplorerOutput = "Menghubungkan ke $protocol://$hostOrUrl...") }
            val (out, links) = NetworkEngine.exploreRemoteProtocol(protocol, hostOrUrl, port, user, pass)
            _state.update { it.copy(isToolRunning = false, remoteExplorerOutput = out, remoteExplorerLinks = links) }
        }
    }

    fun applySimPreset(preset: SimulationPreset) {
        updateSettings { it.copy(simPreset = preset) }
        appendEvent("Simulasi Jaringan", "${preset.name} (${preset.latencyMs}ms, Loss ${preset.packetLossPct}%)")
        showBanner("Preset simulasi '${preset.name}' aktif")
    }

    fun resetMonthlyUsage() {
        repo.saveMonthlyBytes(0L)
        repo.saveDomainUsage(emptyMap())
        _state.update { it.copy(totalMonthlyBytes = 0L, domainUsageBytes = emptyMap(), quotaAlertTriggered = false) }
        showBanner("Statistik kuota bulanan direset")
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { cm?.unregisterNetworkCallback(networkCallback) }
    }
}
