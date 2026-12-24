package com.example.util

import android.net.Uri
import com.example.data.HOME_URL
import com.example.data.SearchEngine
import java.text.DecimalFormat
import kotlin.math.pow

data class UrlDisplayParts(
    val scheme: String,
    val subdomain: String,
    val host: String,
    val pathAndQuery: String,
    val fullUrl: String
)

data class BreadcrumbSegment(
    val label: String,
    val fullUrl: String
)

object SmartOmniboxEngine {

    private val TRACKING_PARAMS = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
        "fbclid", "gclid", "dclid", "msclkid", "mc_cid", "mc_eid", "igshid", "si", "ref", "spm"
    )

    private val numberFormat = DecimalFormat("#,##0.######")

    fun resolveInput(raw: String, engines: List<SearchEngine>): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return HOME_URL
        if (trimmed.equals(HOME_URL, ignoreCase = true)) return HOME_URL

        // Check search engine keyword prefix (e.g. "yt lo-fi", "g kotlin")
        val firstSpace = trimmed.indexOf(' ')
        if (firstSpace > 0) {
            val kw = trimmed.substring(0, firstSpace).lowercase()
            val query = trimmed.substring(firstSpace + 1).trim()
            val match = engines.firstOrNull { it.keyword.equals(kw, ignoreCase = true) }
            if (match != null && query.isNotEmpty()) {
                return match.urlTemplate.replace("%s", Uri.encode(query))
            }
        }

        // Direct scheme URL
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }

        // Likely domain or localhost
        val noSpace = !trimmed.contains(' ')
        val looksLikeDomain = noSpace && (
            trimmed.equals("localhost", ignoreCase = true) ||
                trimmed.startsWith("localhost:", ignoreCase = true) ||
                Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:\\d+)?(/.*)?$").matches(trimmed) ||
                Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$").matches(trimmed)
            )
        if (looksLikeDomain) {
            val isLocal = trimmed.startsWith("localhost") || trimmed.startsWith("127.") || trimmed.startsWith("192.168.")
            return if (isLocal) "http://$trimmed" else "https://$trimmed"
        }

        // Fallback to default search engine
        val defaultEngine = engines.firstOrNull { it.isDefault } ?: engines.firstOrNull()
        val template = defaultEngine?.urlTemplate ?: "https://www.google.com/search?q=%s"
        return template.replace("%s", Uri.encode(trimmed))
    }

    fun cleanTrackingParams(url: String): String {
        if (url.isBlank() || url == HOME_URL) return url
        return runCatching {
            val uri = Uri.parse(url)
            if (uri.scheme !in listOf("http", "https")) return url
            val builder = uri.buildUpon().clearQuery()
            uri.queryParameterNames.forEach { param ->
                if (param.lowercase() !in TRACKING_PARAMS) {
                    uri.getQueryParameters(param).forEach { value ->
                        builder.appendQueryParameter(param, value)
                    }
                }
            }
            builder.build().toString()
        }.getOrDefault(url)
    }

    fun extractHost(url: String): String {
        if (url.isBlank() || url == HOME_URL) return ""
        return runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
    }

    fun splitUrlForDisplay(url: String, showFullUrl: Boolean): UrlDisplayParts {
        if (url == HOME_URL || url.isBlank()) {
            return UrlDisplayParts("", "", "WBroser", "", HOME_URL)
        }
        return runCatching {
            val uri = Uri.parse(url)
            val scheme = if (showFullUrl && !uri.scheme.isNullOrBlank()) "${uri.scheme}://" else ""
            val rawHost = uri.host.orEmpty()
            val cleanedHost = if (!showFullUrl) rawHost.removePrefix("www.") else rawHost
            val hostParts = cleanedHost.split(".")
            val subdomain: String
            val mainHost: String
            if (hostParts.size >= 3 && hostParts.last().length > 2) {
                subdomain = hostParts.dropLast(2).joinToString(".") + "."
                mainHost = hostParts.takeLast(2).joinToString(".")
            } else {
                subdomain = ""
                mainHost = cleanedHost.ifBlank { url }
            }
            val path = buildString {
                if (!uri.path.isNullOrBlank() && uri.path != "/") append(uri.path)
                if (!uri.query.isNullOrBlank()) append("?${uri.query}")
                if (!uri.fragment.isNullOrBlank()) append("#${uri.fragment}")
            }
            UrlDisplayParts(
                scheme = scheme,
                subdomain = subdomain,
                host = mainHost,
                pathAndQuery = path,
                fullUrl = url
            )
        }.getOrDefault(UrlDisplayParts("", "", url, "", url))
    }

    fun buildBreadcrumbs(url: String): List<BreadcrumbSegment> {
        if (url == HOME_URL || url.isBlank()) return emptyList()
        return runCatching {
            val uri = Uri.parse(url)
            val scheme = uri.scheme ?: return emptyList()
            val authority = uri.authority ?: return emptyList()
            val base = "$scheme://$authority"
            val result = mutableListOf(BreadcrumbSegment(authority.removePrefix("www."), base))
            val segments = uri.pathSegments.filter { it.isNotBlank() }
            var running = base
            segments.forEach { seg ->
                running = "$running/$seg"
                result.add(BreadcrumbSegment(seg, running))
            }
            result
        }.getOrDefault(emptyList())
    }

    fun extractBulkUrls(text: String): List<String> {
        val urlRegex = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)
        val fromRegex = urlRegex.findAll(text).map { it.value }.toList()
        if (fromRegex.isNotEmpty()) return fromRegex.distinct()
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && it.contains('.') && !it.contains(' ') }
            .map { if (it.startsWith("http")) it else "https://$it" }
            .distinct()
    }

    fun looksLikeMathExpression(input: String): Boolean {
        val s = input.trim()
        if (s.length < 3) return false
        return s.any { it in "+-*/^%" } &&
            Regex("^[0-9+\\-*/().^%\\s]+$").matches(s)
    }

    fun evaluateMath(raw: String): String? {
        if (!looksLikeMathExpression(raw)) return null
        return runCatching {
            val value = SafeMathParser(raw).parse()
            if (value.isNaN() || value.isInfinite()) null else numberFormat.format(value)
        }.getOrNull()
    }

    fun evaluateUnitConversion(raw: String): String? {
        val match = Regex(
            "^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([a-zA-Z°]+)\\s+(?:to|ke|in)\\s+([a-zA-Z°]+)\\s*$",
            RegexOption.IGNORE_CASE
        ).find(raw) ?: return null

        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = match.groupValues[2].lowercase().removePrefix("°")
        val to = match.groupValues[3].lowercase().removePrefix("°")
        if (from == to) return "${numberFormat.format(value)} $to"

        // Temperature
        val tempResult = convertTemperature(value, from, to)
        if (tempResult != null) return "${numberFormat.format(tempResult)} °${to.uppercase()}"

        // Length -> meters
        val lengthToMeters = mapOf(
            "mm" to 0.001, "cm" to 0.01, "m" to 1.0, "km" to 1000.0,
            "in" to 0.0254, "ft" to 0.3048, "yd" to 0.9144, "mi" to 1609.344
        )
        if (from in lengthToMeters && to in lengthToMeters) {
            val converted = value * lengthToMeters.getValue(from) / lengthToMeters.getValue(to)
            return "${numberFormat.format(converted)} $to"
        }

        // Mass -> grams
        val massToGrams = mapOf(
            "mg" to 0.001, "g" to 1.0, "kg" to 1000.0, "ton" to 1_000_000.0,
            "oz" to 28.349523125, "lb" to 453.59237, "lbs" to 453.59237
        )
        if (from in massToGrams && to in massToGrams) {
            val converted = value * massToGrams.getValue(from) / massToGrams.getValue(to)
            return "${numberFormat.format(converted)} $to"
        }

        // Data -> bytes (binary-friendly standard decimal steps for easy UI intuition)
        val dataToBytes = mapOf(
            "b" to 1.0, "kb" to 1024.0, "mb" to 1024.0.pow(2),
            "gb" to 1024.0.pow(3), "tb" to 1024.0.pow(4)
        )
        if (from in dataToBytes && to in dataToBytes) {
            val converted = value * dataToBytes.getValue(from) / dataToBytes.getValue(to)
            return "${numberFormat.format(converted)} ${to.uppercase()}"
        }

        // Speed -> m/s
        val speedToMs = mapOf(
            "m/s" to 1.0, "kmh" to 1.0 / 3.6, "kph" to 1.0 / 3.6, "mph" to 0.44704
        )
        if (from in speedToMs && to in speedToMs) {
            val converted = value * speedToMs.getValue(from) / speedToMs.getValue(to)
            return "${numberFormat.format(converted)} $to"
        }

        return null
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double? {
        val celsius = when (from) {
            "c" -> value
            "f" -> (value - 32.0) * 5.0 / 9.0
            "k" -> value - 273.15
            else -> return null
        }
        return when (to) {
            "c" -> celsius
            "f" -> celsius * 9.0 / 5.0 + 32.0
            "k" -> celsius + 273.15
            else -> null
        }
    }

    private class SafeMathParser(private val input: String) {
        private var pos = -1
        private var ch = 0

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < input.length) throw IllegalArgumentException("Unexpected char")
            return x
        }

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    eat('%'.code) -> x % parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing paren")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Invalid token")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
