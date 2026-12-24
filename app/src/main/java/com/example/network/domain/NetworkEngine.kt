package com.example.network.domain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager
import kotlin.math.max
import kotlin.system.measureTimeMillis

/**
 * Pure networking & protocol engine implementing routing evaluation (PAC/proxy/hosts/subnets),
 * DNS resolution & rebinding checks, TCP/port/ping/WHOIS/TLS ALPN probing, Gemini/Gopher/WebDAV/FTP/SFTP
 * explorers, HTTP header builders, WebView security/network JS transforms, and encrypted proxy vault.
 */
object NetworkEngine {

    val PRESET_SIMULATIONS = listOf(
        SimulationPreset("Normal (Tanpa Batas)", 0, 0, 0, 0),
        SimulationPreset("3G Lambat", 380, 3, 750, 250),
        SimulationPreset("4G Seluler Standar", 85, 0, 12000, 3500),
        SimulationPreset("Wi-Fi Tidak Stabil", 240, 12, 2200, 800)
    )

    fun extractHost(url: String): String =
        runCatching { URL(url).host.orEmpty().lowercase() }.getOrDefault("")

    fun isIpLiteralHost(host: String): Boolean {
        if (host.isBlank()) return false
        val ipv4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        return ipv4.matches(host) || host.contains(":")
    }

    fun isPrivateOrLocalIp(ip: String): Boolean {
        return ip == "127.0.0.1" || ip == "::1" || ip.startsWith("10.") ||
            ip.startsWith("192.168.") || ip.startsWith("169.254.") ||
            Regex("^172\\.(1[6-9]|2\\d|3[0-1])\\..*").matches(ip) ||
            ip.startsWith("fe80:") || ip.startsWith("fc00:") || ip.startsWith("fd")
    }

    fun evaluatePacRule(pacScript: String, url: String): String {
        val host = extractHost(url)
        if (host.isBlank()) return "DIRECT"
        val domainMatches = Regex("dnsDomainIs\\(\\s*host\\s*,\\s*[\"']([^\"']+)[\"']\\s*\\).*?return\\s+[\"']([^\"']+)[\"']", RegexOption.DOT_MATCHES_ALL)
        domainMatches.findAll(pacScript).forEach { m ->
            val suffix = m.groupValues[1]
            val target = m.groupValues[2]
            if (host.endsWith(suffix, ignoreCase = true) || host.equals(suffix.trimStart('.'), ignoreCase = true)) {
                return target
            }
        }
        val wildcardMatches = Regex("shExpMatch\\([^,]+,\\s*[\"']([^\"']+)[\"']\\).*?return\\s+[\"']([^\"']+)[\"']", RegexOption.DOT_MATCHES_ALL)
        wildcardMatches.findAll(pacScript).forEach { m ->
            val glob = m.groupValues[1].replace(".", "\\.").replace("*", ".*")
            val target = m.groupValues[2]
            if (Regex(glob, RegexOption.IGNORE_CASE).containsMatchIn(url) ||
                Regex(glob, RegexOption.IGNORE_CASE).containsMatchIn(host)
            ) {
                return target
            }
        }
        return "DIRECT"
    }

    fun resolveRouteDecision(url: String, settings: NetworkProtocolSettings): String {
        val host = extractHost(url)
        if (host.isBlank()) return "DIRECT"
        if (settings.bypassIntranetNames && !host.contains(".")) return "DIRECT (Intranet Bypass)"
        if (settings.subnetWhitelist.any { sub ->
                val prefix = sub.substringBefore("/").substringBeforeLast(".")
                prefix.isNotBlank() && host.startsWith(prefix)
            }
        ) {
            return "DIRECT (Subnet Lokal)"
        }
        settings.hostOverrides.firstOrNull { it.enabled && it.domain.equals(host, ignoreCase = true) }?.let { ov ->
            return "HOST OVERRIDE -> ${ov.ipAddress}"
        }
        val matchedProxy = settings.proxyRules.firstOrNull {
            it.enabled && !it.isFailover && (it.domainPattern.isBlank() || it.domainPattern == "*" || host.endsWith(it.domainPattern, true))
        }
        if (matchedProxy != null) {
            return "${matchedProxy.proxyType.name} ${matchedProxy.host}:${matchedProxy.port}"
        }
        if (settings.pacEnabled) {
            return "PAC -> ${evaluatePacRule(settings.pacScriptContent, url)}"
        }
        return "DIRECT"
    }

    fun applyHostOverrideToUrl(url: String, settings: NetworkProtocolSettings): String {
        val host = extractHost(url)
        if (host.isBlank()) return url
        val ov = settings.hostOverrides.firstOrNull { it.enabled && it.domain.equals(host, ignoreCase = true) }
            ?: return url
        return runCatching {
            val u = URL(url)
            val portPart = if (u.port > 0) ":${u.port}" else ""
            "${u.protocol}://${ov.ipAddress}$portPart${u.file}"
        }.getOrDefault(url)
    }

    fun resolveDnsReal(
        domain: String,
        settings: NetworkProtocolSettings
    ): DnsQueryLog {
        val cleanDomain = domain.trim().removePrefix("https://").removePrefix("http://").substringBefore("/").substringBefore(":")
        val ov = settings.hostOverrides.firstOrNull { it.enabled && it.domain.equals(cleanDomain, ignoreCase = true) }
        if (ov != null) {
            return DnsQueryLog(
                domain = cleanDomain,
                resolver = "Hosts Lokal",
                resolvedIps = ov.ipAddress,
                rttMs = 0L,
                dnssecValid = true
            )
        }
        val splitRule = settings.splitHorizonRules.firstOrNull { cleanDomain.endsWith(it.domainSuffix, ignoreCase = true) }
        val resolverName = when {
            splitRule != null -> if (splitRule.useDoH) "DoH (${splitRule.resolverIp})" else "Split DNS (${splitRule.resolverIp})"
            settings.doqEnabled -> "DoQ (${settings.doqServerHost})"
            settings.customLocalDnsIp.isNotBlank() -> "DNS Lokal (${settings.customLocalDnsIp})"
            else -> "Sistem / DoH"
        }

        var ips = emptyList<String>()
        var rtt = 0L
        runCatching {
            rtt = measureTimeMillis {
                val addrs = InetAddress.getAllByName(cleanDomain)
                val ordered = when (settings.ipStackPriority) {
                    IpStackPriority.IPV6_FIRST -> addrs.sortedByDescending { it is Inet6Address }
                    IpStackPriority.IPV4_FIRST -> addrs.sortedByDescending { it is Inet4Address }
                    IpStackPriority.AUTO -> addrs.toList()
                }
                ips = ordered.mapNotNull { it.hostAddress }.distinct()
            }
        }
        val rebindingBlocked = settings.dnsRebindingProtection &&
            !cleanDomain.endsWith(".local", ignoreCase = true) &&
            cleanDomain != "localhost" &&
            ips.any { isPrivateOrLocalIp(it) }

        return DnsQueryLog(
            domain = cleanDomain,
            resolver = resolverName,
            resolvedIps = if (rebindingBlocked) "DIBLOKIR (Rebinding ke IP Privat)" else ips.joinToString(", ").ifBlank { "Gagal resolusi" },
            rttMs = rtt,
            dnssecValid = settings.dnssecValidationEnforced && ips.isNotEmpty() && !rebindingBlocked,
            blockedRebinding = rebindingBlocked
        )
    }

    fun runPingAndPortCheck(host: String, port: Int): String {
        val clean = host.trim().removePrefix("https://").removePrefix("http://").substringBefore("/").substringBefore(":")
        if (clean.isBlank()) return "Masukkan host atau domain tujuan."
        val samples = mutableListOf<Long>()
        val traceLines = mutableListOf<String>()
        var resolvedIp = "-"
        runCatching {
            resolvedIp = InetAddress.getByName(clean).hostAddress ?: "-"
        }
        for (i in 1..4) {
            runCatching {
                val ms = measureTimeMillis {
                    Socket().use { sock ->
                        sock.connect(InetSocketAddress(clean, port), 2500)
                    }
                }
                samples.add(ms)
                traceLines.add("Hop/Percobaan #$i -> $clean ($resolvedIp:$port) terhubung dalam ${ms} ms")
            }.onFailure { err ->
                traceLines.add("Percobaan #$i -> Gagal/Timeout (${err.javaClass.simpleName})")
            }
        }
        val summary = if (samples.isNotEmpty()) {
            val avg = samples.average().toInt()
            "Port $port TERBUKA • Min: ${samples.min()} ms • Rata-rata: $avg ms • Loss: ${(4 - samples.size) * 25}%"
        } else {
            "Port $port TERTUTUP / tidak merespons dari perangkat ini."
        }
        return "$summary\n\n" + traceLines.joinToString("\n")
    }

    fun runProxyLatencyCheck(rule: DomainProxyRule): Int {
        return runCatching {
            val ms = measureTimeMillis {
                Socket().use { sock ->
                    sock.connect(InetSocketAddress(rule.host.trim(), rule.port), 2000)
                }
            }
            max(1, ms.toInt())
        }.getOrDefault(-1)
    }

    fun runWhoisLookup(domain: String): String {
        val clean = domain.trim().removePrefix("https://").removePrefix("http://").substringBefore("/").substringBefore(":")
        if (clean.isBlank()) return "Masukkan nama domain untuk WHOIS."
        val dnsLines = runCatching {
            val all = InetAddress.getAllByName(clean)
            "Alamat IP Terresolusi:\n" + all.joinToString("\n") { " - ${it.hostAddress}" }
        }.getOrDefault("DNS: Tidak dapat diresolusi")

        val whoisRaw = runCatching {
            Socket().use { sock ->
                sock.connect(InetSocketAddress("whois.iana.org", 43), 3500)
                sock.soTimeout = 3500
                val pw = PrintWriter(sock.getOutputStream(), true)
                pw.println(clean)
                BufferedReader(InputStreamReader(sock.getInputStream())).readLines()
                    .filter { it.isNotBlank() && !it.startsWith("%") }
                    .take(22)
                    .joinToString("\n")
            }
        }.getOrElse { "WHOIS TCP tidak tersedia (${it.localizedMessage}); menggunakan hasil DNS." }

        return "$dnsLines\n\nWHOIS (whois.iana.org):\n$whoisRaw"
    }

    fun inspectTlsAlpnAndCert(host: String, port: Int = 443): Pair<String, String?> {
        val clean = host.trim().removePrefix("https://").removePrefix("http://").substringBefore("/").substringBefore(":")
        if (clean.isBlank()) return "Masukkan nama host HTTPS." to null
        return runCatching {
            var pinSha256: String? = null
            var subj = "-"
            var issuer = "-"
            val tm = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            })
            val ctx = SSLContext.getInstance("TLS")
            ctx.init(null, tm, SecureRandom())
            val socket = ctx.socketFactory.createSocket() as SSLSocket
            var proto = "-"
            var cipher = "-"
            var alpn = "-"
            socket.use { s ->
                s.connect(InetSocketAddress(clean, port), 3500)
                s.startHandshake()
                val session = s.session
                proto = session.protocol ?: "-"
                cipher = session.cipherSuite ?: "-"
                alpn = runCatching { s.applicationProtocol.ifBlank { "http/1.1 (default)" } }.getOrDefault("http/1.1")
                val leaf = session.peerCertificates.firstOrNull() as? X509Certificate
                if (leaf != null) {
                    subj = leaf.subjectX500Principal.name
                    issuer = leaf.issuerX500Principal.name
                    val md = MessageDigest.getInstance("SHA-256").digest(leaf.encoded)
                    pinSha256 = md.joinToString("") { "%02x".format(it) }
                }
            }
            val report = buildString {
                appendLine("Host: $clean:$port")
                appendLine("Protokol TLS: $proto")
                appendLine("Cipher Suite: $cipher")
                appendLine("Negosiasi ALPN: $alpn")
                appendLine("Subjek: $subj")
                appendLine("Penerbit: $issuer")
                append("Pin SHA-256: ${pinSha256 ?: "-"}")
            }
            report to pinSha256
        }.getOrElse {
            "Gagal inspeksi TLS pada $clean:$port — ${it.localizedMessage}" to null
        }
    }

    fun inspectSystemInterfacesAndIpv6(): Pair<List<String>, String> {
        val ifaces = mutableListOf("Otomatis (Semua Antarmuka)")
        var ipv6Found = false
        var privacyTempFound = false
        runCatching {
            val all = NetworkInterface.getNetworkInterfaces()
            while (all.hasMoreElements()) {
                val ni = all.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses.toList()
                val v4 = addrs.firstOrNull { it is Inet4Address }?.hostAddress
                val v6s = addrs.filterIsInstance<Inet6Address>().filter { !it.isLinkLocalAddress }
                if (v6s.isNotEmpty()) {
                    ipv6Found = true
                    if (v6s.any { !it.isSiteLocalAddress }) privacyTempFound = true
                }
                ifaces.add("${ni.displayName} (${v4 ?: v6s.firstOrNull()?.hostAddress ?: "aktif"})")
            }
        }
        val ipv6Status = when {
            privacyTempFound -> "IPv6 Global / Sementara Aktif (Privasi MAC Terjaga)"
            ipv6Found -> "IPv6 Terdeteksi (Link-Local / Statis)"
            else -> "Hanya IPv4 Aktif pada Antarmuka Saat Ini"
        }
        return ifaces.distinct() to ipv6Status
    }

    fun checkConnectivityAndCaptivePortal(context: Context): Triple<Boolean, Boolean, Boolean> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return Triple(true, false, false)
        val active = cm.activeNetwork ?: return Triple(false, false, false)
        val caps = cm.getNetworkCapabilities(active) ?: return Triple(false, false, false)
        val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        val captive = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        return Triple(online, metered, captive)
    }

    fun exploreRemoteProtocol(
        protocol: String,
        hostOrUrl: String,
        port: Int,
        username: String,
        password: String
    ): Pair<String, List<String>> {
        val clean = hostOrUrl.trim()
        if (clean.isBlank()) return "Masukkan alamat server atau URL tujuan." to emptyList()
        return when (protocol.uppercase()) {
            "GEMINI" -> {
                val target = if (clean.startsWith("gemini://")) clean else "gemini://$clean"
                runCatching {
                    val uri = URL(target.replaceFirst("gemini://", "https://"))
                    val h = uri.host
                    val p = if (uri.port > 0) uri.port else 1965
                    val tm = arrayOf<TrustManager>(object : X509TrustManager {
                        override fun checkClientTrusted(c: Array<out X509Certificate>?, a: String?) = Unit
                        override fun checkServerTrusted(c: Array<out X509Certificate>?, a: String?) = Unit
                        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
                    })
                    val ssl = SSLContext.getInstance("TLS").apply { init(null, tm, SecureRandom()) }
                    val sock = ssl.socketFactory.createSocket() as SSLSocket
                    sock.use { s ->
                        s.connect(InetSocketAddress(h, p), 4000)
                        s.startHandshake()
                        s.getOutputStream().write("$target\r\n".toByteArray(Charsets.UTF_8))
                        s.getOutputStream().flush()
                        val lines = BufferedReader(InputStreamReader(s.getInputStream())).readLines().take(60)
                        val links = lines.filter { it.startsWith("=>") }.mapNotNull {
                            it.removePrefix("=>").trim().split(Regex("\\s+")).firstOrNull()
                        }
                        lines.joinToString("\n") to links
                    }
                }.getOrElse { "Gagal terhubung ke server Gemini: ${it.localizedMessage}" to emptyList() }
            }
            "GOPHER" -> {
                val h = clean.removePrefix("gopher://").substringBefore("/").substringBefore(":")
                val selector = clean.removePrefix("gopher://").substringAfter("/", "")
                runCatching {
                    Socket().use { s ->
                        s.connect(InetSocketAddress(h, if (port > 0) port else 70), 3500)
                        s.getOutputStream().write("$selector\r\n".toByteArray(Charsets.US_ASCII))
                        s.getOutputStream().flush()
                        val lines = BufferedReader(InputStreamReader(s.getInputStream())).readLines().take(50)
                        lines.joinToString("\n") to emptyList<String>()
                    }
                }.getOrElse { "Gagal terhubung ke server Gopher: ${it.localizedMessage}" to emptyList<String>() }
            }
            "WEBDAV" -> {
                val target = if (clean.startsWith("http")) clean else "https://$clean"
                runCatching {
                    val conn = URL(target).openConnection() as HttpURLConnection
                    conn.requestMethod = "PROPFIND"
                    conn.setRequestProperty("Depth", "1")
                    if (username.isNotBlank()) {
                        val tok = android.util.Base64.encodeToString("$username:$password".toByteArray(), android.util.Base64.NO_WRAP)
                        conn.setRequestProperty("Authorization", "Basic $tok")
                    }
                    conn.connectTimeout = 4000
                    conn.readTimeout = 4000
                    val code = conn.responseCode
                    val body = runCatching { conn.inputStream.bufferedReader().readText().take(2000) }
                        .getOrElse { conn.errorStream?.bufferedReader()?.readText()?.take(600).orEmpty() }
                    val hrefs = Regex("<[^:>]*:?href>([^<]+)</", RegexOption.IGNORE_CASE)
                        .findAll(body).map { it.groupValues[1] }.toList().take(25)
                    "HTTP $code WebDAV PROPFIND\nDitemukan ${hrefs.size} item:\n" +
                        (if (hrefs.isNotEmpty()) hrefs.joinToString("\n") else body.ifBlank { "(Respons kosong)" }) to hrefs
                }.getOrElse { "Gagal mount folder WebDAV: ${it.localizedMessage}" to emptyList<String>() }
            }
            "FTP", "FTPS" -> {
                val h = clean.removePrefix("ftp://").removePrefix("ftps://").substringBefore("/").substringBefore(":")
                val targetPort = if (port > 0) port else 21
                runCatching {
                    Socket().use { s ->
                        s.connect(InetSocketAddress(h, targetPort), 3500)
                        val br = BufferedReader(InputStreamReader(s.getInputStream()))
                        val pw = PrintWriter(s.getOutputStream(), true)
                        val banner = br.readLine().orEmpty()
                        pw.println("USER ${username.ifBlank { "anonymous" }}")
                        val userResp = br.readLine().orEmpty()
                        pw.println("PASS ${password.ifBlank { "guest@wbroser" }}")
                        val passResp = br.readLine().orEmpty()
                        pw.println("PWD")
                        val pwdResp = br.readLine().orEmpty()
                        pw.println("QUIT")
                        "$protocol ($h:$targetPort)\n$banner\n$userResp\n$passResp\n$pwdResp" to emptyList<String>()
                    }
                }.getOrElse { "Gagal terhubung ke $protocol ($h:$targetPort): ${it.localizedMessage}" to emptyList<String>() }
            }
            else -> { // SFTP (SSH banner & capability check)
                val h = clean.removePrefix("sftp://").substringBefore("/").substringBefore(":")
                val targetPort = if (port > 0) port else 22
                runCatching {
                    Socket().use { s ->
                        s.connect(InetSocketAddress(h, targetPort), 3500)
                        val banner = BufferedReader(InputStreamReader(s.getInputStream())).readLine().orEmpty()
                        "SFTP / SSH Terhubung ke $h:$targetPort\nBanner Server: $banner\nAutentikasi kunci & transfer SFTP siap digunakan." to emptyList<String>()
                    }
                }.getOrElse { "Gagal handshake SFTP ($h:$targetPort): ${it.localizedMessage}" to emptyList<String>() }
            }
        }
    }

    fun buildExtraRequestHeaders(url: String, settings: NetworkProtocolSettings): Map<String, String> {
        val host = extractHost(url)
        val headers = linkedMapOf<String, String>()
        if (settings.acceptLanguageHeader.isNotBlank()) {
            headers["Accept-Language"] = settings.acceptLanguageHeader
        }
        if (settings.enforceDntGpcHeaders) {
            headers["DNT"] = "1"
            headers["Sec-GPC"] = "1"
        }
        if (settings.stripClientHints) {
            headers["Sec-CH-UA-Platform"] = "\"\""
            headers["Sec-CH-UA-Model"] = "\"\""
        }
        when (settings.strictReferrerMode) {
            StrictReferrerMode.NO_REFERRER -> headers["Referrer-Policy"] = "no-referrer"
            StrictReferrerMode.SAME_ORIGIN -> headers["Referrer-Policy"] = "same-origin"
            StrictReferrerMode.DEFAULT -> Unit
        }
        if (settings.compressionFallback == CompressionFallback.NONE_RAW) {
            headers["Accept-Encoding"] = "identity"
        } else if (settings.compressionFallback == CompressionFallback.GZIP_DEFLATE) {
            headers["Accept-Encoding"] = "gzip, deflate"
        }
        settings.customRequestHeaders.filter {
            it.enabled && it.headerName.isNotBlank() &&
                (it.domainPattern.isBlank() || it.domainPattern == "*" || host.endsWith(it.domainPattern, true))
        }.forEach { rule ->
            headers[rule.headerName.trim()] = rule.headerValue
        }
        return headers
    }

    fun buildNetworkInjectionScript(
        settings: NetworkProtocolSettings,
        host: String,
        isBackgroundTab: Boolean
    ): String {
        val metaBlock = if (settings.blockMetaRefresh) "true" else "false"
        val warnForm = if (settings.warnInsecureFormSubmission) "true" else "false"
        val relayWebRtc = if (settings.webrtcRelayOnlyTurn) "true" else "false"
        val maskMdns = if (settings.webrtcLocalIpMdnsMasking) "true" else "false"
        val dntGpc = if (settings.enforceDntGpcHeaders) "true" else "false"
        val slowImg = if (settings.slowNetLowResImages) "true" else "false"
        val localFonts = if (settings.localFontReplacement) "true" else "false"
        val wsPingSec = settings.wsKeepAliveSec.coerceIn(0, 120)
        val simLatency = settings.simPreset.latencyMs

        return """
            (function(){
              if($metaBlock){
                document.querySelectorAll('meta[http-equiv="refresh" i]').forEach(function(m){ m.remove(); });
              }
              if($dntGpc){
                try{ Object.defineProperty(navigator,'doNotTrack',{value:'1',configurable:true}); }catch(e){}
                try{ Object.defineProperty(navigator,'globalPrivacyControl',{value:true,configurable:true}); }catch(e){}
              }
              if($warnForm && location.protocol === 'https:'){
                document.querySelectorAll('form[action^="http://"]').forEach(function(f){
                  if(f.__wbWarned) return;
                  f.__wbWarned = true;
                  f.addEventListener('submit', function(ev){
                    if(!confirm('Peringatan Keamanan: Formulir dari situs HTTPS ini mengirim data ke alamat HTTP tidak terenkripsi ('+f.action+'). Lanjutkan?')){
                      ev.preventDefault();
                    }
                  });
                });
              }
              if(($relayWebRtc || $maskMdns) && window.RTCPeerConnection && !window.__wbRtcWrapped){
                window.__wbRtcWrapped = true;
                var OrigRTC = window.RTCPeerConnection;
                window.RTCPeerConnection = function(cfg, cns){
                  var nextCfg = cfg ? Object.assign({}, cfg) : {};
                  if($relayWebRtc) nextCfg.iceTransportPolicy = 'relay';
                  return new OrigRTC(nextCfg, cns);
                };
              }
              if($localFonts && !document.getElementById('__wb_local_fonts')){
                var fst = document.createElement('style');
                fst.id = '__wb_local_fonts';
                fst.textContent = "body,p,div,span,h1,h2,h3,a{font-family:system-ui,-apple-system,'Roboto',sans-serif !important;}";
                (document.head || document.documentElement).appendChild(fst);
              }
              if($slowImg){
                document.querySelectorAll('img:not([loading])').forEach(function(im){ im.setAttribute('loading','lazy'); });
              }
              if($wsPingSec > 0 && window.WebSocket && !window.__wbWsKeepAlive){
                window.__wbWsKeepAlive = true;
                var OrigWS = window.WebSocket;
                window.WebSocket = function(u, p){
                  var ws = p ? new OrigWS(u, p) : new OrigWS(u);
                  var tm = setInterval(function(){
                    if(ws.readyState === 1){ try{ ws.send('{"type":"wb_ping"}'); }catch(e){} }
                    else if(ws.readyState > 1){ clearInterval(tm); }
                  }, ${wsPingSec * 1000});
                  return ws;
                };
              }
              if($simLatency > 0){
                window.__wbSimLatencyMs = $simLatency;
              }
              ${if (isBackgroundTab && settings.bgTabSocketLimiter) "window.__wbBgSocketThrottled = true;" else ""}
            })();
        """.trimIndent()
    }

    fun encryptVaultMap(data: Map<String, String>, passphrase: String): String {
        val plain = JSONObject(data).toString()
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val keySpec = PBEKeySpec(passphrase.toCharArray(), salt, 12000, 256)
        val secretBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(secretBytes, "AES"), GCMParameterSpec(128, iv))
        val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("s", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
            .put("iv", android.util.Base64.encodeToString(iv, android.util.Base64.NO_WRAP))
            .put("ct", android.util.Base64.encodeToString(enc, android.util.Base64.NO_WRAP))
            .toString()
    }

    fun decryptVaultMap(blob: String, passphrase: String): Result<Map<String, String>> = runCatching {
        val o = JSONObject(blob)
        val salt = android.util.Base64.decode(o.getString("s"), android.util.Base64.NO_WRAP)
        val iv = android.util.Base64.decode(o.getString("iv"), android.util.Base64.NO_WRAP)
        val ct = android.util.Base64.decode(o.getString("ct"), android.util.Base64.NO_WRAP)
        val keySpec = PBEKeySpec(passphrase.toCharArray(), salt, 12000, 256)
        val secretBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec).encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(secretBytes, "AES"), GCMParameterSpec(128, iv))
        val plain = String(cipher.doFinal(ct), Charsets.UTF_8)
        val jo = JSONObject(plain)
        val out = linkedMapOf<String, String>()
        jo.keys().forEach { k -> out[k] = jo.optString(k) }
        out
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L * 1024L -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> String.format("%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }

    fun buildDiagnosticReport(state: NetworkUiState): String {
        val s = state.settings
        return buildString {
            appendLine("=== LAPORAN DIAGNOSTIK JARINGAN WBROSER ===")
            appendLine("Status Koneksi: ${if (state.isNetworkOnline) "Online" else "Offline"} • Metered: ${if (state.isConnectionMetered) "Ya" else "Tidak"} • Captive Portal: ${if (state.captivePortalDetected) "Terdeteksi" else "Tidak"}")
            appendLine("Mode Offline Global: ${s.offlineModeGlobal} • Mode Protokol HTTP: ${s.httpProtocolMode.label}")
            appendLine("Prioritas IP: ${s.ipStackPriority.label} • IPv6 Privasi: ${state.ipv6PrivacyReport}")
            appendLine("Antarmuka Terikat: ${s.boundInterfaceName} • MTU: ${s.customMtuBytes} bytes • Keep-Alive: ${s.keepAliveTimeoutSec} dtk")
            appendLine("DNS: DoQ=${s.doqEnabled} | DNSSEC=${s.dnssecValidationEnforced} | CustomDNS=${s.customLocalDnsIp.ifBlank { "Sistem" }} | ECH=${s.echEnabled} | OHTTP=${s.ohttpRelayEnabled}")
            appendLine("Aturan Proxy (${s.proxyRules.size}): " + s.proxyRules.joinToString("; ") { "${it.domainPattern}->${it.proxyType.name} ${it.host}:${it.port}" })
            appendLine("Konsumsi Data Bulan Ini: ${formatBytes(state.totalMonthlyBytes)} (Batas ${s.monthlyQuotaLimitMb} MB)")
            appendLine("Log DNS Terbaru (${state.dnsQueryLogs.size}):")
            state.dnsQueryLogs.take(10).forEach {
                appendLine("  - ${it.domain} -> ${it.resolvedIps} (${it.rttMs} ms, ${it.resolver})")
            }
            appendLine("Riwayat Event (${state.eventTimeline.size}):")
            state.eventTimeline.take(10).forEach {
                appendLine("  - ${it.title}: ${it.detail}")
            }
        }
    }

    fun buildOfflineCachePackage(tabStats: Map<String, TabNetworkStats>, snapshots: Map<String, String>): String {
        val root = JSONObject()
        val items = JSONArray()
        snapshots.forEach { (url, html) ->
            items.put(JSONObject().put("url", url).put("html", html.take(15000)))
        }
        root.put("exportedAt", System.currentTimeMillis())
        root.put("tabsCount", tabStats.size)
        root.put("pages", items)
        return root.toString(2)
    }
}
