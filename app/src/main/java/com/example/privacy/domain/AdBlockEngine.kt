package com.example.privacy.domain

import android.net.Uri
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Pure domain engine implementing:
 * - Built-in Ad Blocker, Anti-Tracker, Social Embed Blocker, Cryptomining Blocker
 * - Offline Phishing & Malware Database
 * - Custom Filter List rule matching (EasyList / uBlock subset)
 * - Per-Tab Firewall & Local Network Access Restriction
 * - XSS URL Parameter Auditor & Homograph/Punycode Detector
 * - Download Malware / Unsafe File Type Scanner
 * - Password Strength, Reuse Audit, Strong Password Generator, Email Alias Generator
 * - Transparency Security Score Calculator
 */
object AdBlockEngine {

    private val AD_DOMAINS = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "adnxs.com", "adsrvr.org", "advertising.com", "adroll.com", "taboola.com", "outbrain.com",
        "criteo.com", "criteo.net", "pubmatic.com", "rubiconproject.com", "openx.net",
        "moatads.com", "amazon-adsystem.com", "mgid.com", "popads.net", "popcash.net", "propellerads.com"
    )

    private val TRACKER_DOMAINS = setOf(
        "google-analytics.com", "googletagmanager.com", "analytics.google.com", "hotjar.com",
        "mixpanel.com", "segment.io", "segment.com", "amplitude.com", "fullstory.com",
        "scorecardresearch.com", "quantserve.com", "newrelic.com", "nr-data.net", "clarity.ms",
        "pixel.wp.com", "bat.bing.com", "ads-twitter.com", "tiktokcdn-us.com"
    )

    private val SOCIAL_EMBED_DOMAINS = setOf(
        "connect.facebook.net", "platform.twitter.com", "platform.instagram.com",
        "platform.linkedin.com", "widgets.pinterest.com", "apis.google.com"
    )

    private val CRYPTO_DOMAINS = setOf(
        "coinhive.com", "coin-hive.com", "jsecoin.com", "cryptoloot.pro", "crypto-loot.com",
        "minero.cc", "webminepool.com", "ppoi.org", "authedmine.com"
    )

    private val PHISHING_KEYWORDS = listOf(
        "login-verify-account", "secure-bank-update", "free-crypto-giveaway", "wallet-restore-seed",
        "claim-prize-urgent", "verify-paypal-now", "appleid-unlock-alert"
    )

    private val DANGEROUS_EXTENSIONS = setOf(
        "exe", "bat", "cmd", "sh", "scr", "pif", "msi", "vbs", "js", "jar", "ps1", "hta", "apk"
    )

    private val PRIVATE_IP_REGEX = Regex("^(10\\.|127\\.|169\\.254\\.|192\\.168\\.|172\\.(1[6-9]|2\\d|3[01])\\.)")

    private val XSS_PATTERNS = listOf(
        "<script", "javascript:", "onerror=", "onload=", "document.cookie", "<iframe", "eval("
    )

    fun evaluateRequest(
        requestUrl: String,
        pageUrl: String,
        settings: PrivacySettings,
        firewallBlocked: Set<String>,
        customPatterns: List<String>
    ): BlockDecision {
        if (settings.safeModeEnabled) return BlockDecision(false)
        val uri = runCatching { Uri.parse(requestUrl) }.getOrNull() ?: return BlockDecision(false)
        val host = uri.host.orEmpty().lowercase()
        val path = uri.path.orEmpty().lowercase()
        val pageHost = runCatching { Uri.parse(pageUrl).host.orEmpty().lowercase() }.getOrDefault("")

        if (host.isBlank()) return BlockDecision(false)

        // Firewall per-tab
        if (firewallBlocked.any { host == it || host.endsWith(".$it") }) {
            return BlockDecision(true, BlockCategory.FIREWALL, "Firewall Tab: $host")
        }

        // Local network scan restriction for public websites
        if (settings.localNetworkBlock &&
            pageHost.isNotBlank() &&
            !isLocalHost(pageHost) &&
            isLocalHost(host)
        ) {
            return BlockDecision(true, BlockCategory.LOCAL_NETWORK, "Akses jaringan lokal diblokir")
        }

        // Mixed content block (HTTP asset inside HTTPS page)
        if (settings.mixedContentBlock &&
            pageUrl.startsWith("https://", ignoreCase = true) &&
            requestUrl.startsWith("http://", ignoreCase = true)
        ) {
            return BlockDecision(true, BlockCategory.MIXED_CONTENT, "Konten campuran HTTP diblokir")
        }

        // Disable external web fonts
        if (settings.disableWebFonts &&
            (path.endsWith(".woff") || path.endsWith(".woff2") || path.endsWith(".ttf") || path.endsWith(".otf") || host.contains("fonts.googleapis.com") || host.contains("fonts.gstatic.com"))
        ) {
            return BlockDecision(true, BlockCategory.FONT, "Font eksternal dinonaktifkan")
        }

        // Offline phishing check
        if (settings.phishingProtectionEnabled && isPhishingUrl(requestUrl)) {
            return BlockDecision(true, BlockCategory.PHISHING, "Terindikasi phishing/malware")
        }

        // Cryptomining blocker
        if (settings.cryptominingBlockerEnabled && matchesDomainSet(host, CRYPTO_DOMAINS)) {
            return BlockDecision(true, BlockCategory.CRYPTO, "Skrip cryptomining diblokir")
        }

        // Social media embeds
        if (settings.socialEmbedBlockerEnabled && matchesDomainSet(host, SOCIAL_EMBED_DOMAINS)) {
            return BlockDecision(true, BlockCategory.SOCIAL, "Widget pelacak sosial diblokir")
        }

        // Built-in Ad Blocker
        if (settings.adBlockerEnabled &&
            (matchesDomainSet(host, AD_DOMAINS) || path.contains("/ads/") || path.contains("adserver") || path.contains("banner_ad"))
        ) {
            return BlockDecision(true, BlockCategory.AD, "Iklan diblokir")
        }

        // Anti-Tracker Shield
        if (settings.antiTrackerEnabled && matchesDomainSet(host, TRACKER_DOMAINS)) {
            return BlockDecision(true, BlockCategory.TRACKER, "Pelacak pihak ketiga diblokir")
        }

        // Custom Filter Lists (EasyList subset: ||domain^ or substring)
        if (settings.adBlockerEnabled && customPatterns.isNotEmpty()) {
            for (rule in customPatterns) {
                val r = rule.trim().lowercase()
                if (r.isEmpty() || r.startsWith("!") || r.startsWith("[")) continue
                if (r.startsWith("||")) {
                    val domain = r.removePrefix("||").substringBefore("^").substringBefore("/")
                    if (domain.isNotBlank() && (host == domain || host.endsWith(".$domain"))) {
                        return BlockDecision(true, BlockCategory.AD, "Aturan kustom: $domain")
                    }
                } else if (requestUrl.lowercase().contains(r)) {
                    return BlockDecision(true, BlockCategory.AD, "Aturan kustom cocok")
                }
            }
        }

        return BlockDecision(false)
    }

    fun isPhishingUrl(url: String): Boolean {
        val low = url.lowercase()
        return PHISHING_KEYWORDS.any { low.contains(it) }
    }

    fun detectXssInUrl(url: String): Boolean {
        val decoded = runCatching { Uri.decode(url).lowercase() }.getOrDefault(url.lowercase())
        return XSS_PATTERNS.any { decoded.contains(it) }
    }

    fun detectHomographPunycode(url: String): Boolean {
        val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
        if (host.contains("xn--", ignoreCase = true)) return true
        val hasAscii = host.any { it.code in 0x41..0x7A }
        val hasNonLatinLookalike = host.any { it.code in 0x0370..0x04FF }
        return hasAscii && hasNonLatinLookalike
    }

    fun inspectDownload(filename: String): DownloadSafetyResult {
        val ext = filename.substringAfterLast('.', "").lowercase()
        return if (ext in DANGEROUS_EXTENSIONS) {
            DownloadSafetyResult(
                filename = filename,
                isDangerous = true,
                reason = "Tipe file .$ext berpotensi mengeksekusi kode berbahaya. Pastikan sumber terpercaya."
            )
        } else {
            DownloadSafetyResult(
                filename = filename,
                isDangerous = false,
                reason = "Ekstensi .$ext aman untuk disimpan (mode baca-saja disarankan)."
            )
        }
    }

    fun upgradeToHttpsIfNeeded(url: String, httpsOnly: Boolean): Pair<String, Boolean> {
        if (!httpsOnly) return url to false
        return if (url.startsWith("http://", ignoreCase = true)) {
            val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
            if (isLocalHost(host)) url to false
            else ("https://" + url.substring(7)) to true
        } else url to false
    }

    private fun isLocalHost(host: String): Boolean =
        host == "localhost" || host == "127.0.0.1" || PRIVATE_IP_REGEX.containsMatchIn(host)

    private fun matchesDomainSet(host: String, set: Set<String>): Boolean {
        return set.any { host == it || host.endsWith(".$it") }
    }

    // ---- Passwords, Hashing, Aliases ----

    fun hashSecret(secret: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(secret.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateStrongPassword(length: Int = 20): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*-_=+"
        val rng = SecureRandom()
        return (1..length.coerceIn(12, 48)).map { chars[rng.nextInt(chars.length)] }.joinToString("")
    }

    fun isWeakPassword(password: String): Boolean {
        if (password.length < 10) return true
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSym = password.any { !it.isLetterOrDigit() }
        val common = setOf("password", "123456", "12345678", "qwerty", "admin123", "indonesia")
        return password.lowercase() in common || listOf(hasUpper, hasLower, hasDigit, hasSym).count { it } < 3
    }

    fun auditPasswords(list: List<PasswordEntry>): List<PasswordEntry> {
        val counts = list.groupingBy { it.passwordPlain }.eachCount()
        return list.map { entry ->
            val weak = isWeakPassword(entry.passwordPlain)
            val reused = (counts[entry.passwordPlain] ?: 0) > 1
            val breachNote = if (entry.passwordPlain.length <= 8 && entry.passwordPlain.all { it.isDigit() }) {
                "Pola numerik pendek sangat rentan terhadap kebocoran publik."
            } else null
            entry.copy(isWeak = weak, isReused = reused, breachWarning = breachNote)
        }
    }

    fun generateEmailAlias(domainHint: String = "wbroser"): String {
        val rng = SecureRandom()
        val alphabet = "abcdefghijklmnopqrstuvwxyz0123456789"
        val tag = (1..7).map { alphabet[rng.nextInt(alphabet.length)] }.joinToString("")
        val cleanHint = domainHint.lowercase().filter { it.isLetterOrDigit() }.take(8).ifBlank { "web" }
        return "$cleanHint.$tag@alias.wbroser.local"
    }

    fun computeSecurityReport(settings: PrivacySettings, passwordAudit: List<PasswordEntry>): SecurityReport {
        val checks = listOf(
            settings.adBlockerEnabled to "Aktifkan Ad Blocker bawaan",
            settings.cosmeticFilteringEnabled to "Aktifkan Cosmetic Filtering",
            settings.antiTrackerEnabled to "Aktifkan Anti-Tracker Shield",
            settings.antiFingerprintingEnabled to "Aktifkan Anti-Fingerprinting",
            settings.blockThirdPartyCookies to "Blokir cookie pihak ketiga",
            settings.stripUrlTrackers to "Aktifkan penghapus parameter pelacak URL",
            settings.phishingProtectionEnabled to "Aktifkan perlindungan phishing & malware",
            settings.cryptominingBlockerEnabled to "Aktifkan Cryptomining Blocker",
            settings.webrtcIpLeakProtection to "Aktifkan proteksi kebocoran IP WebRTC",
            settings.globalPrivacyControl to "Aktifkan sinyal Global Privacy Control (GPC)",
            settings.httpsOnlyMode to "Pertimbangkan mengaktifkan Mode HTTPS-Only",
            (settings.dnsProvider != DnsProvider.SYSTEM) to "Gunakan DNS terenkripsi (Cloudflare / Quad9 / NextDNS)",
            settings.zeroTelemetryMode to "Aktifkan mode Zero-Telemetry",
            settings.blockScreenshotsInIncognito to "Aktifkan blokir tangkapan layar di mode penyamaran"
        )
        val active = checks.count { it.first }
        var score = ((active.toFloat() / checks.size.toFloat()) * 100).toInt()
        val weakCount = passwordAudit.count { it.isWeak }
        val reusedCount = passwordAudit.count { it.isReused }
        score = (score - weakCount * 3 - reusedCount * 4).coerceIn(0, 100)

        val recs = checks.filter { !it.first }.map { it.second }.toMutableList()
        if (weakCount > 0) recs.add("Perbarui $weakCount kata sandi lemah di Vault")
        if (reusedCount > 0) recs.add("Ganti $reusedCount kata sandi yang digunakan ulang")

        val grade = when {
            score >= 90 -> "A+"
            score >= 80 -> "A"
            score >= 70 -> "B"
            score >= 55 -> "C"
            else -> "D"
        }
        return SecurityReport(
            score = score,
            grade = grade,
            activeProtectionsCount = active,
            totalProtectionsCount = checks.size,
            recommendations = recs
        )
    }
}
