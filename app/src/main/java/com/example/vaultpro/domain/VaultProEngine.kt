package com.example.vaultpro.domain

import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import java.util.Calendar
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.log2

object VaultProEngine {
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val KEY_BYTES = 32
    private val csprng = SecureRandom()

    private val INDONESIAN_WORDS = listOf(
        "angin", "awan", "bintang", "bunga", "cahaya", "daun", "embun", "fajar",
        "gema", "hutan", "intan", "jalan", "kabut", "langit", "matahari", "nirwana",
        "ombak", "pelangi", "qalbu", "rimba", "senja", "tanah", "udara", "warna",
        "zamrud", "batu", "cerah", "damai", "elok", "harum", "indah", "jernih",
        "karya", "laut", "mega", "nada", "padi", "rasa", "sinar", "teduh",
        "pulau", "bukit", "danau", "sungai", "pohon", "kunci", "perisai", "benteng"
    )

    private val ENGLISH_WORDS = listOf(
        "amber", "beacon", "cedar", "delta", "ember", "falcon", "glacier", "harbor",
        "island", "jasper", "kernel", "lantern", "meadow", "nebula", "orchid", "prism",
        "quartz", "ripple", "summit", "timber", "umbra", "vector", "willow", "zephyr",
        "anchor", "bridge", "canyon", "drift", "forest", "garden", "horizon", "ivory",
        "jungle", "knight", "lagoon", "marble", "north", "oxygen", "pebble", "raven",
        "silver", "temple", "valley", "winter", "aurora", "cipher", "shield", "vault"
    )

    private val MULTI_PART_TLDS = setOf(
        "co.id", "or.id", "ac.id", "go.id", "net.id", "web.id",
        "co.uk", "org.uk", "ac.uk", "gov.uk",
        "com.au", "net.au", "org.au", "co.jp", "ne.jp",
        "github.io", "blogspot.com", "pages.dev", "vercel.app", "netlify.app"
    )

    fun generateSalt(bytes: Int = SALT_BYTES): ByteArray = ByteArray(bytes).also { csprng.nextBytes(it) }

    fun mixEntropySeed(extraSeed: String): ByteArray {
        val osBytes = generateSalt(32)
        val md = MessageDigest.getInstance("SHA-256")
        md.update(osBytes)
        md.update(extraSeed.toByteArray(Charsets.UTF_8))
        md.update(System.nanoTime().toString().toByteArray(Charsets.UTF_8))
        return md.digest()
    }

    fun deriveKey(
        secretChars: CharArray,
        salt: ByteArray,
        iterations: Int = 120_000
    ): ByteArray {
        val spec = PBEKeySpec(secretChars, salt, iterations.coerceAtLeast(60_000), KEY_BYTES * 8)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun zeroFill(bytes: ByteArray?) {
        if (bytes != null) Arrays.fill(bytes, 0.toByte())
    }

    fun zeroFill(chars: CharArray?) {
        if (chars != null) Arrays.fill(chars, '\u0000')
    }

    fun sha256Hex(data: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    fun encryptAesGcm(plaintext: String, keyBytes: ByteArray): String {
        val iv = generateSalt(GCM_IV_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val out = ByteArray(iv.size + ct.size)
        System.arraycopy(iv, 0, out, 0, iv.size)
        System.arraycopy(ct, 0, out, iv.size, ct.size)
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    fun decryptAesGcm(encoded: String, keyBytes: ByteArray): String {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        require(raw.size > GCM_IV_BYTES) { "Format terenkripsi tidak valid" }
        val iv = raw.copyOfRange(0, GCM_IV_BYTES)
        val ct = raw.copyOfRange(GCM_IV_BYTES, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    fun encryptWithPassword(plaintext: String, password: String, iterations: Int = 120_000): JSONObject {
        val salt = generateSalt()
        val chars = password.toCharArray()
        val key = deriveKey(chars, salt, iterations)
        return try {
            val payload = encryptAesGcm(plaintext, key)
            JSONObject().apply {
                put("format", "wbroser-vault-encrypted-v1")
                put("kdf", "PBKDF2WithHmacSHA256")
                put("iterations", iterations)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("cipher", "AES-256-GCM")
                put("payload", payload)
                put("checksum", sha256Hex(payload))
            }
        } finally {
            zeroFill(chars)
            zeroFill(key)
        }
    }

    fun decryptWithPassword(envelopeJson: String, password: String): String {
        val obj = JSONObject(envelopeJson)
        val iterations = obj.optInt("iterations", 120_000)
        val salt = Base64.decode(obj.getString("salt"), Base64.NO_WRAP)
        val payload = obj.getString("payload")
        val expectedChecksum = obj.optString("checksum", "")
        if (expectedChecksum.isNotBlank() && !expectedChecksum.equals(sha256Hex(payload), true)) {
            error("Checksum integritas berkas tidak cocok")
        }
        val chars = password.toCharArray()
        val key = deriveKey(chars, salt, iterations)
        return try {
            decryptAesGcm(payload, key)
        } finally {
            zeroFill(chars)
            zeroFill(key)
        }
    }

    fun generatePassword(
        mode: PasswordGenMode,
        length: Int,
        includeUpper: Boolean,
        includeDigits: Boolean,
        includeSymbols: Boolean,
        excludeAmbiguous: Boolean,
        customSymbols: String,
        wordCount: Int,
        wordlistLang: WordlistLang,
        customWordsCsv: String
    ): String {
        return when (mode) {
            PasswordGenMode.DICEWARE -> {
                val base = when (wordlistLang) {
                    WordlistLang.INDONESIAN -> INDONESIAN_WORDS
                    WordlistLang.ENGLISH -> ENGLISH_WORDS
                    WordlistLang.CUSTOM -> customWordsCsv.split(',', ';', '\n')
                        .map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { INDONESIAN_WORDS }
                }
                val n = wordCount.coerceIn(3, 10)
                (0 until n).joinToString("-") { base[csprng.nextInt(base.size)] } +
                    if (includeDigits) "-${csprng.nextInt(90) + 10}" else ""
            }
            PasswordGenMode.PRONOUNCEABLE -> {
                val cons = if (excludeAmbiguous) "bcdfghjkmnpqrstvwxyz" else "bcdfghjklmnpqrstvwxyz"
                val vows = "aeiou"
                val sb = StringBuilder()
                val target = length.coerceIn(8, 32)
                var i = 0
                while (sb.length < target) {
                    val c = if (i % 2 == 0) cons[csprng.nextInt(cons.length)] else vows[csprng.nextInt(vows.length)]
                    sb.append(if (includeUpper && i == 0) c.uppercaseChar() else c)
                    i++
                }
                if (includeDigits && sb.length >= 2) sb.setCharAt(sb.lastIndex, ('2'..'9').elementAt(csprng.nextInt(8)))
                sb.toString()
            }
            PasswordGenMode.RANDOM -> {
                var lower = "abcdefghijklmnopqrstuvwxyz"
                var upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
                var digits = "0123456789"
                var syms = customSymbols.ifBlank { "!@#$%^&*()-_=+[]{}" }
                if (excludeAmbiguous) {
                    val ambig = setOf('0', 'O', 'o', 'l', '1', 'I')
                    lower = lower.filterNot { it in ambig }
                    upper = upper.filterNot { it in ambig }
                    digits = digits.filterNot { it in ambig }
                    syms = syms.filterNot { it in ambig }
                }
                val pool = buildString {
                    append(lower)
                    if (includeUpper) append(upper)
                    if (includeDigits) append(digits)
                    if (includeSymbols) append(syms)
                }.ifBlank { lower }
                val target = length.coerceIn(6, 64)
                CharArray(target) { pool[csprng.nextInt(pool.length)] }.concatToString()
            }
        }
    }

    fun calculateEntropyBits(password: String): Double {
        if (password.isEmpty()) return 0.0
        var pool = 0
        if (password.any { it.isLowerCase() }) pool += 26
        if (password.any { it.isUpperCase() }) pool += 26
        if (password.any { it.isDigit() }) pool += 10
        if (password.any { !it.isLetterOrDigit() }) pool += 32
        if (pool == 0) pool = 10
        return password.length * log2(pool.toDouble())
    }

    fun entropyLabel(bits: Double): String = when {
        bits < 40 -> "Sangat Lemah"
        bits < 60 -> "Lemah"
        bits < 80 -> "Sedang"
        bits < 100 -> "Kuat"
        else -> "Sangat Kuat"
    }

    fun isWeakPassword(password: String): Boolean =
        password.isNotEmpty() && (password.length < 12 || calculateEntropyBits(password) < 55.0)

    fun formatPasswordAge(updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val days = ((nowMs - updatedAtMs).coerceAtLeast(0L) / 86_400_000L)
        return when {
            days == 0L -> "Diperbarui hari ini"
            days < 30L -> "$days hari lalu"
            days < 365L -> "${days / 30L} bulan lalu"
            else -> "${days / 365L} tahun lalu"
        }
    }

    fun generateTotp(
        secretBase32: String,
        algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
        digits: Int = 6,
        periodSec: Int = 30,
        epochSec: Long = System.currentTimeMillis() / 1000L
    ): String {
        val key = decodeBase32(secretBase32)
        if (key.isEmpty()) return "------"
        val period = periodSec.coerceIn(10, 120)
        val counter = epochSec / period
        val data = ByteBuffer.allocate(8).putLong(counter).array()
        return try {
            val mac = Mac.getInstance(algorithm.jcaName)
            mac.init(SecretKeySpec(key, algorithm.jcaName))
            val hash = mac.doFinal(data)
            val offset = hash[hash.size - 1].toInt() and 0x0F
            val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)
            val d = if (digits == 8) 8 else 6
            val mod = if (d == 8) 100_000_000 else 1_000_000
            (binary % mod).toString().padStart(d, '0')
        } catch (_: Exception) {
            "------"
        } finally {
            zeroFill(key)
        }
    }

    fun parseOtpAuthUri(uriString: String): Triple<String, String, Triple<TotpAlgorithm, Int, Int>>? {
        if (!uriString.trim().startsWith("otpauth://totp/", true)) return null
        val uri = runCatching { Uri.parse(uriString.trim()) }.getOrNull() ?: return null
        val secret = uri.getQueryParameter("secret")?.trim().orEmpty()
        if (secret.isBlank()) return null
        val label = uri.path?.trimStart('/').orEmpty().ifBlank { "Akun 2FA" }
        val algStr = uri.getQueryParameter("algorithm").orEmpty().uppercase(Locale.US)
        val alg = when (algStr) {
            "SHA256" -> TotpAlgorithm.SHA256
            "SHA512" -> TotpAlgorithm.SHA512
            else -> TotpAlgorithm.SHA1
        }
        val digits = uri.getQueryParameter("digits")?.toIntOrNull()?.let { if (it == 8) 8 else 6 } ?: 6
        val period = uri.getQueryParameter("period")?.toIntOrNull()?.coerceIn(10, 120) ?: 30
        return Triple(label, secret, Triple(alg, digits, period))
    }

    fun decodeBase32(input: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val clean = input.uppercase(Locale.US).replace(Regex("[^A-Z2-7]"), "")
        if (clean.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>(clean.length * 5 / 8)
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            val v = alphabet.indexOf(ch)
            if (v < 0) continue
            buffer = (buffer shl 5) or v
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }

    fun extractHost(urlOrDomain: String): String {
        val t = urlOrDomain.trim().lowercase(Locale.US)
        if (t.isBlank()) return ""
        val withScheme = if (t.contains("://")) t else "https://$t"
        return runCatching { Uri.parse(withScheme).host.orEmpty() }.getOrDefault(t.substringBefore('/'))
    }

    fun extractEtldPlusOne(urlOrDomain: String): String {
        val host = extractHost(urlOrDomain).removePrefix("www.")
        val parts = host.split('.').filter { it.isNotBlank() }
        if (parts.size <= 2) return host
        val lastTwo = "${parts[parts.size - 2]}.${parts.last()}"
        return if (lastTwo in MULTI_PART_TLDS && parts.size >= 3) {
            "${parts[parts.size - 3]}.$lastTwo"
        } else lastTwo
    }

    fun matchesEntryUrl(entry: VaultEntry, pageUrl: String): Boolean {
        if (entry.isInTrash || entry.ignoreFormAutofill || pageUrl.isBlank()) return false
        val neverList = entry.neverMatchUrls.split(',', ';', '\n').map { it.trim().lowercase(Locale.US) }.filter { it.isNotEmpty() }
        val pageLower = pageUrl.lowercase(Locale.US)
        if (neverList.any { pageLower.contains(it) }) return false

        val pageHost = extractHost(pageUrl)
        val aliasHosts = entry.aliasDomains.split(',', ';', '\n').map { extractHost(it) }.filter { it.isNotEmpty() }
        val candidates = (listOf(entry.url) + aliasHosts).filter { it.isNotBlank() }
        if (candidates.isEmpty()) return false

        return when (entry.urlMatchMode) {
            UrlMatchMode.EXACT_URL -> candidates.any {
                pageLower.substringBefore('#').substringBefore('?') == it.lowercase(Locale.US).substringBefore('#').substringBefore('?')
            }
            UrlMatchMode.ETLD_PLUS_ONE -> {
                val pEtld = extractEtldPlusOne(pageHost)
                candidates.any { pEtld.isNotEmpty() && pEtld == extractEtldPlusOne(it) }
            }
            UrlMatchMode.REGEX -> {
                val rx = entry.urlRegex.trim()
                if (rx.isEmpty()) false else runCatching { Regex(rx, RegexOption.IGNORE_CASE).containsMatchIn(pageUrl) }.getOrDefault(false)
            }
            UrlMatchMode.DOMAIN -> candidates.any { c ->
                val ch = extractHost(c).removePrefix("www.")
                val ph = pageHost.removePrefix("www.")
                ch.isNotEmpty() && (ph == ch || ph.endsWith(".$ch"))
            }
        }
    }

    fun computeAuditSummary(
        entries: List<VaultEntry>,
        certs: List<ClientCertRecord>,
        settings: VaultProSettings,
        nowMs: Long = System.currentTimeMillis()
    ): VaultAuditSummary {
        val active = entries.filterNot { it.isInTrash }
        val hashCounts = active.filter { it.password.isNotEmpty() }
            .groupingBy { sha256Hex(it.password) }
            .eachCount()
        val expiryMs = settings.expiryReminderDays * 86_400_000L
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val curY = cal.get(Calendar.YEAR)
        val curM = cal.get(Calendar.MONTH) + 1
        val expiringCards = active.count {
            it.category == VaultCategory.CARD && it.cardExpiryYear > 0 &&
                (it.cardExpiryYear < curY || (it.cardExpiryYear == curY && it.cardExpiryMonth <= curM))
        }
        val expiringCerts = certs.count { it.expiresAtMs - nowMs <= 30L * 86_400_000L }
        return VaultAuditSummary(
            totalEntries = active.size,
            weakCount = active.count { isWeakPassword(it.password) },
            reusedCount = active.count { it.password.isNotEmpty() && (hashCounts[sha256Hex(it.password)] ?: 0) > 1 },
            missing2faCount = active.count { it.category == VaultCategory.LOGIN && it.totpSecret.isBlank() && !it.usernameOnly },
            expiringPasswordCount = active.count { it.password.isNotEmpty() && nowMs - it.updatedAtMs >= expiryMs },
            expiringCardCount = expiringCards,
            expiringCertCount = expiringCerts,
            trashCount = entries.count { it.isInTrash }
        )
    }

    fun maskCardNumber(number: String): String {
        val digits = number.filter { it.isDigit() }
        if (digits.length < 4) return "••••"
        val tail = digits.takeLast(4)
        return "•••• •••• •••• $tail"
    }

    fun inspectKdbxHeader(bytes: ByteArray): Pair<Boolean, String> {
        if (bytes.size < 12) return false to "Ukuran berkas terlalu kecil untuk format KeePass (.kdbx)."
        val buf = ByteBuffer.wrap(bytes.copyOfRange(0, 12)).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val sig1 = buf.int
        val sig2 = buf.int
        val version = buf.int
        val isKdbx = (sig1 == 0x9AA2D903.toInt()) && (sig2 == 0xB54BFB67.toInt())
        return if (isKdbx) {
            val major = (version ushr 16) and 0xFFFF
            val minor = version and 0xFFFF
            true to "Header KeePass valid terdeteksi (KDBX $major.$minor, ${bytes.size} byte)."
        } else {
            false to "Tanda tangan biner tidak cocok dengan format .kdbx."
        }
    }

    fun computeSshFingerprint(publicKey: String): String {
        val parts = publicKey.trim().split(Regex("\\s+"))
        val b64 = parts.getOrNull(1) ?: return "Format kunci publik tidak valid"
        return runCatching {
            val decoded = Base64.decode(b64, Base64.DEFAULT)
            val digest = MessageDigest.getInstance("SHA-256").digest(decoded)
            "SHA256:" + Base64.encodeToString(digest, Base64.NO_WRAP or Base64.NO_PADDING)
        }.getOrDefault("Gagal menghitung sidik jari")
    }

    fun detectSshAlgorithm(publicKey: String): String = when {
        publicKey.trim().startsWith("ssh-ed25519") -> "Ed25519"
        publicKey.trim().startsWith("ssh-rsa") -> "RSA"
        publicKey.trim().startsWith("ecdsa-") -> "ECDSA"
        else -> "SSH"
    }

    fun parseCsvOrJsonImport(rawText: String): List<VaultEntry> {
        val trimmed = rawText.trim()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            return runCatching {
                val arr = if (trimmed.startsWith("[")) JSONArray(trimmed)
                else JSONObject(trimmed).optJSONArray("items") ?: JSONObject(trimmed).optJSONArray("entries") ?: JSONArray()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val login = o.optJSONObject("login")
                    val title = o.optString("title", o.optString("name", "Akun Impor")).ifBlank { "Akun Impor" }
                    val url = login?.optJSONArray("uris")?.optJSONObject(0)?.optString("uri")
                        ?: o.optString("url", "")
                    val user = login?.optString("username") ?: o.optString("username", "")
                    val pass = login?.optString("password") ?: o.optString("password", "")
                    val totp = login?.optString("totp") ?: o.optString("totpSecret", "")
                    val notes = o.optString("notes", "")
                    val folder = o.optString("folder", "Impor").ifBlank { "Impor" }
                    VaultEntry(title = title, url = url, username = user, password = pass, totpSecret = totp, notes = notes, folder = folder)
                }
            }.getOrDefault(emptyList())
        }
        // CSV fallback (Chrome/Firefox/Bitwarden/KeePass headers; CVV intentionally dropped)
        val lines = trimmed.lines().filter { it.isNotBlank() }
        if (lines.size < 2) return emptyList()
        val headers = splitCsvLine(lines.first()).map { it.lowercase(Locale.US) }
        val iTitle = headers.indexOfFirst { it in listOf("name", "title", "account") }
        val iUrl = headers.indexOfFirst { it in listOf("url", "login_uri", "website", "uri") }
        val iUser = headers.indexOfFirst { it in listOf("username", "login_username", "user") }
        val iPass = headers.indexOfFirst { it in listOf("password", "login_password", "pass") }
        val iTotp = headers.indexOfFirst { it in listOf("totp", "login_totp", "otp") }
        val iNote = headers.indexOfFirst { it in listOf("notes", "note", "comment") }
        return lines.drop(1).mapNotNull { line ->
            val cols = splitCsvLine(line)
            if (cols.isEmpty()) return@mapNotNull null
            val url = cols.getOrNull(iUrl).orEmpty()
            val title = cols.getOrNull(iTitle).orEmpty().ifBlank { extractHost(url).ifBlank { "Akun Impor" } }
            VaultEntry(
                title = title,
                url = url,
                username = cols.getOrNull(iUser).orEmpty(),
                password = cols.getOrNull(iPass).orEmpty(),
                totpSecret = cols.getOrNull(iTotp).orEmpty(),
                notes = cols.getOrNull(iNote).orEmpty(),
                folder = "Impor"
            )
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"'); i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out.add(cur.toString().trim()); cur.clear() }
                else -> cur.append(c)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    fun entriesToJson(entries: List<VaultEntry>): String {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id); put("title", e.title); put("category", e.category.name)
                put("folder", e.folder); put("tags", e.tags); put("url", e.url)
                put("aliasDomains", e.aliasDomains); put("neverMatchUrls", e.neverMatchUrls)
                put("urlMatchMode", e.urlMatchMode.name); put("urlRegex", e.urlRegex)
                put("changePasswordUrl", e.changePasswordUrl); put("passwordRuleNotes", e.passwordRuleNotes)
                put("username", e.username); put("password", e.password); put("usernameOnly", e.usernameOnly)
                put("totpSecret", e.totpSecret); put("totpAlgorithm", e.totpAlgorithm.name)
                put("totpDigits", e.totpDigits); put("totpPeriodSec", e.totpPeriodSec)
                put("notes", e.notes); put("pinned", e.pinned)
                put("cardNumber", e.cardNumber); put("cardHolder", e.cardHolder)
                put("cardExpiryMonth", e.cardExpiryMonth); put("cardExpiryYear", e.cardExpiryYear)
                put("docNumber", e.docNumber); put("docType", e.docType)
                put("ibanNumber", e.ibanNumber); put("swiftCode", e.swiftCode); put("bankName", e.bankName)
                put("wifiSsid", e.wifiSsid); put("licenseKey", e.licenseKey)
                put("serverHost", e.serverHost); put("serverPort", e.serverPort); put("databaseName", e.databaseName)
                put("ignoreFormAutofill", e.ignoreFormAutofill)
                put("createdAtMs", e.createdAtMs); put("updatedAtMs", e.updatedAtMs)
                put("lastUsedAtMs", e.lastUsedAtMs); put("deletedAtMs", e.deletedAtMs)
                put("recoveryCodes", JSONArray().apply {
                    e.recoveryCodes.forEach { rc -> put(JSONObject().apply { put("id", rc.id); put("code", rc.code); put("used", rc.used) }) }
                })
                put("customFields", JSONArray().apply {
                    e.customFields.forEach { cf -> put(JSONObject().apply { put("id", cf.id); put("label", cf.label); put("value", cf.value); put("isSecret", cf.isSecret) }) }
                })
                put("passwordHistory", JSONArray().apply {
                    e.passwordHistory.take(10).forEach { h -> put(JSONObject().apply { put("password", h.password); put("changedAtMs", h.changedAtMs) }) }
                })
            })
        }
        return arr.toString()
    }

    fun entriesFromJson(json: String): List<VaultEntry> {
        val arr = JSONArray(json)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val recArr = o.optJSONArray("recoveryCodes") ?: JSONArray()
            val recs = (0 until recArr.length()).mapNotNull { j ->
                recArr.optJSONObject(j)?.let { r ->
                    VaultRecoveryCode(r.optString("id"), r.optString("code"), r.optBoolean("used", false))
                }
            }
            val cfArr = o.optJSONArray("customFields") ?: JSONArray()
            val cfs = (0 until cfArr.length()).mapNotNull { j ->
                cfArr.optJSONObject(j)?.let { c ->
                    VaultCustomField(c.optString("id"), c.optString("label"), c.optString("value"), c.optBoolean("isSecret", true))
                }
            }
            val hArr = o.optJSONArray("passwordHistory") ?: JSONArray()
            val hist = (0 until hArr.length()).mapNotNull { j ->
                hArr.optJSONObject(j)?.let { h ->
                    VaultHistoryItem(h.optString("password"), h.optLong("changedAtMs", 0L))
                }
            }
            VaultEntry(
                id = o.optString("id"),
                title = o.optString("title", "Entri"),
                category = runCatching { VaultCategory.valueOf(o.optString("category")) }.getOrDefault(VaultCategory.LOGIN),
                folder = o.optString("folder", "Umum"),
                tags = o.optString("tags", ""),
                url = o.optString("url", ""),
                aliasDomains = o.optString("aliasDomains", ""),
                neverMatchUrls = o.optString("neverMatchUrls", ""),
                urlMatchMode = runCatching { UrlMatchMode.valueOf(o.optString("urlMatchMode")) }.getOrDefault(UrlMatchMode.DOMAIN),
                urlRegex = o.optString("urlRegex", ""),
                changePasswordUrl = o.optString("changePasswordUrl", ""),
                passwordRuleNotes = o.optString("passwordRuleNotes", ""),
                username = o.optString("username", ""),
                password = o.optString("password", ""),
                usernameOnly = o.optBoolean("usernameOnly", false),
                totpSecret = o.optString("totpSecret", ""),
                totpAlgorithm = runCatching { TotpAlgorithm.valueOf(o.optString("totpAlgorithm")) }.getOrDefault(TotpAlgorithm.SHA1),
                totpDigits = o.optInt("totpDigits", 6),
                totpPeriodSec = o.optInt("totpPeriodSec", 30),
                recoveryCodes = recs,
                customFields = cfs,
                passwordHistory = hist,
                notes = o.optString("notes", ""),
                pinned = o.optBoolean("pinned", false),
                cardNumber = o.optString("cardNumber", ""),
                cardHolder = o.optString("cardHolder", ""),
                cardExpiryMonth = o.optInt("cardExpiryMonth", 0),
                cardExpiryYear = o.optInt("cardExpiryYear", 0),
                docNumber = o.optString("docNumber", ""),
                docType = o.optString("docType", ""),
                ibanNumber = o.optString("ibanNumber", ""),
                swiftCode = o.optString("swiftCode", ""),
                bankName = o.optString("bankName", ""),
                wifiSsid = o.optString("wifiSsid", ""),
                licenseKey = o.optString("licenseKey", ""),
                serverHost = o.optString("serverHost", ""),
                serverPort = o.optString("serverPort", ""),
                databaseName = o.optString("databaseName", ""),
                ignoreFormAutofill = o.optBoolean("ignoreFormAutofill", false),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
                lastUsedAtMs = o.optLong("lastUsedAtMs", 0L),
                deletedAtMs = o.optLong("deletedAtMs", 0L)
            )
        }
    }

    fun exportPlainCsv(entries: List<VaultEntry>): String {
        val sb = StringBuilder("title,url,username,password,totp,folder,notes\n")
        entries.filterNot { it.isInTrash }.forEach { e ->
            fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
            sb.append("${esc(e.title)},${esc(e.url)},${esc(e.username)},${esc(e.password)},${esc(e.totpSecret)},${esc(e.folder)},${esc(e.notes)}\n")
        }
        return sb.toString()
    }

    fun exportPaperBackupHtml(entries: List<VaultEntry>): String {
        fun esc(v: String) = v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;")
        val rows = entries.filterNot { it.isInTrash }.joinToString("\n") { e ->
            val codes = e.recoveryCodes.filterNot { it.used }.joinToString(", ") { esc(it.code) }
            "<tr><td>${esc(e.title)}</td><td>${esc(e.url)}</td><td>${esc(e.username)}</td><td><code>${esc(e.password)}</code></td><td>${if (codes.isNotBlank()) codes else "-"}</td></tr>"
        }
        return """
            <!DOCTYPE html><html lang="id"><head><meta charset="utf-8"><title>Cadangan Kertas Brankas</title>
            <style>body{font-family:sans-serif;padding:24px}table{width:100%;border-collapse:collapse}th,td{border:1px solid #999;padding:6px;text-align:left;font-size:12px}code{font-family:monospace}</style>
            </head><body><h2>Lembar Cadangan Kertas Brankas</h2><p>Simpan lembar ini di tempat fisik yang aman dan terpisah dari perangkat.</p>
            <table><thead><tr><th>Akun</th><th>URL</th><th>Pengguna</th><th>Sandi</th><th>Kode Pemulihan</th></tr></thead><tbody>$rows</tbody></table></body></html>
        """.trimIndent()
    }

    fun buildVaultAutofillJs(
        username: String,
        password: String,
        autoSubmit: Boolean,
        blockCrossOrigin: Boolean,
        delayMs: Int,
        expectedOriginHost: String
    ): String {
        val u = JSONObject.quote(username)
        val p = JSONObject.quote(password)
        val h = JSONObject.quote(expectedOriginHost.lowercase(Locale.US))
        val d = delayMs.coerceIn(0, 3000)
        return """
            (function(){
              var expected=$h, blockX=$blockCrossOrigin;
              if(blockX && expected && location.hostname.toLowerCase().indexOf(expected)===-1){return 'BLOCKED_CROSS_ORIGIN';}
              setTimeout(function(){
                var pInput=document.querySelector('input[type="password"]');
                var uInput=document.querySelector('input[type="email"],input[name*="user" i],input[name*="email" i],input[autocomplete="username"],input[type="text"]');
                if(uInput){uInput.focus();uInput.value=$u;uInput.dispatchEvent(new Event('input',{bubbles:true}));uInput.dispatchEvent(new Event('change',{bubbles:true}));}
                if(pInput){pInput.focus();pInput.value=$p;pInput.dispatchEvent(new Event('input',{bubbles:true}));pInput.dispatchEvent(new Event('change',{bubbles:true}));
                  if($autoSubmit && pInput.form){pInput.form.submit();}
                }
              }, $d);
              return 'OK';
            })();
        """.trimIndent()
    }

    fun buildPasswordFieldHardeningJs(settings: VaultProSettings): String = """
        (function(){
          var pInputs=document.querySelectorAll('input[type="password"]');
          var isHttp=location.protocol==='http:';
          pInputs.forEach(function(el){
            if(${settings.disableFormHistoryOnPassword}){el.setAttribute('autocomplete','off');}
            if(${settings.showHttpInsecureWarning} && isHttp && !el.dataset.wbHttpWarn){
              el.dataset.wbHttpWarn='1';
              var w=document.createElement('div');
              w.textContent='Peringatan: halaman HTTP tidak terenkripsi';
              w.style.cssText='color:#b3261e;font-size:11px;margin-top:2px;font-weight:600;';
              el.parentNode && el.parentNode.insertBefore(w,el.nextSibling);
            }
            if(${settings.disablePasswordPeek}){
              el.style.setProperty('-webkit-text-security','disc');
            }else if(${settings.showPasswordEyeIcon} && !el.dataset.wbEye){
              el.dataset.wbEye='1';
              var btn=document.createElement('button');
              btn.type='button'; btn.textContent='Lihat';
              btn.style.cssText='margin-left:6px;font-size:11px;padding:2px 6px;cursor:pointer;';
              btn.onclick=function(ev){ev.preventDefault();el.type=el.type==='password'?'text':'password';btn.textContent=el.type==='password'?'Lihat':'Sembunyi';};
              el.parentNode && el.parentNode.insertBefore(btn,el.nextSibling);
            }
          });
          return pInputs.length;
        })();
    """.trimIndent()

    fun runSelfTest(): List<VaultHealthCheckItem> {
        val checks = mutableListOf<VaultHealthCheckItem>()
        val k1 = deriveKey("self-test-key".toCharArray(), generateSalt(), 60_000)
        val encOk = runCatching {
            val sample = "uji-enkripsi-lokal"
            val ct = encryptAesGcm(sample, k1)
            decryptAesGcm(ct, k1) == sample
        }.getOrDefault(false)
        zeroFill(k1)
        checks.add(VaultHealthCheckItem("Enkripsi AES-256-GCM", encOk, if (encOk) "Siklus enkripsi/dekripsi valid" else "Gagal"))

        val s1 = sha256Hex(generateSalt(32))
        val s2 = sha256Hex(generateSalt(32))
        checks.add(VaultHealthCheckItem("Generator Acak CSPRNG", s1 != s2, if (s1 != s2) "Entropi unik terverifikasi" else "Duplikat"))

        // RFC 6238 SHA-1 test vector (secret = "12345678901234567890", T = 59s -> 287082)
        val rfcCode = generateTotp("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", TotpAlgorithm.SHA1, 6, 30, 59L)
        checks.add(VaultHealthCheckItem("Mesin TOTP (RFC 6238)", rfcCode == "287082", "Hasil uji: $rfcCode"))

        val etldOk = extractEtldPlusOne("https://sub.app.github.io/login") == "app.github.io"
        checks.add(VaultHealthCheckItem("Pengelompokan Domain eTLD+1", etldOk, if (etldOk) "Akurat untuk subdomain publik" else "Gagal"))
        return checks
    }
}
