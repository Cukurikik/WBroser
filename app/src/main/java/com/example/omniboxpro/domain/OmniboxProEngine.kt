package com.example.omniboxpro.domain

import android.net.Uri
import com.example.data.BookmarkItem
import com.example.data.HOME_URL
import com.example.data.HistoryEntry
import com.example.data.OmniboxSuggestion
import com.example.data.SuggestionType
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.library.domain.DownloadTask
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.DecimalFormat
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object OmniboxProEngine {

    private val formatter = DecimalFormat("#,##0.######")

    val DEFAULT_ENGINES = listOf(
        OmniboxEngineProfile("eng_google", "Google", "!g", "https://www.google.com/search?q=%s", "G", isDefault = true),
        OmniboxEngineProfile("eng_ddg", "DuckDuckGo", "!ddg", "https://duckduckgo.com/?q=%s", "D", isSecondary = true),
        OmniboxEngineProfile("eng_wiki", "Wikipedia", "!w", "https://id.wikipedia.org/wiki/Special:Search?search=%s", "W", isSecondary = true),
        OmniboxEngineProfile("eng_gh", "GitHub", "!gh", "https://github.com/search?q=%s", "GH", isSecondary = true),
        OmniboxEngineProfile("eng_mdn", "MDN Web Docs", "!mdn", "https://developer.mozilla.org/en-US/search?q=%s", "MD", isSecondary = true),
        OmniboxEngineProfile("eng_yt", "YouTube", "!yt", "https://www.youtube.com/results?search_query=%s", "YT", isSecondary = true),
        OmniboxEngineProfile("eng_maps", "Maps", "!map", "https://www.google.com/maps/search/%s", "M", isSecondary = true)
    )

    val DEFAULT_GESTURES = listOf(
        MouseGestureRule("g_back", "L", "Kembali ke Halaman Sebelumnya", "back"),
        MouseGestureRule("g_fwd", "R", "Maju ke Halaman Berikutnya", "forward"),
        MouseGestureRule("g_close", "DR", "Tutup Tab Aktif", "close_tab"),
        MouseGestureRule("g_new", "U", "Buka Tab Baru", "new_tab"),
        MouseGestureRule("g_reload", "DU", "Muat Ulang Halaman", "reload"),
        MouseGestureRule("g_top", "UU", "Gulir ke Paling Atas", "scroll_top"),
        MouseGestureRule("g_bottom", "DD", "Gulir ke Paling Bawah", "scroll_bottom")
    )

    val DEFAULT_KEYBINDINGS = listOf(
        KeybindingEntry("kb_omnibox", "Fokus Bilah Alamat", "Ctrl+L", "Navigasi", "focus_omnibox"),
        KeybindingEntry("kb_omnibox_alt", "Fokus Bilah Alamat (Alt)", "Alt+D", "Navigasi", "focus_omnibox"),
        KeybindingEntry("kb_omnibox_f6", "Fokus Bilah Alamat (F6)", "F6", "Navigasi", "focus_omnibox"),
        KeybindingEntry("kb_paste_go", "Tempel & Buka URL", "Ctrl+Shift+L", "Omnibox", "paste_and_go"),
        KeybindingEntry("kb_palette", "Palet Perintah Cepat", "Ctrl+K", "Perintah", "command_palette"),
        KeybindingEntry("kb_keys_chord", "Pengaturan Pintasan (Chord)", "Ctrl+K Ctrl+S", "Perintah", "open_omnibox_hub"),
        KeybindingEntry("kb_quick_bm", "Pencarian Bookmark Mengambang", "Alt+Shift+B", "Bookmark", "quick_bookmark_float"),
        KeybindingEntry("kb_new_tab", "Tab Baru", "Ctrl+T", "Tab", "new_tab"),
        KeybindingEntry("kb_close_tab", "Tutup Tab Aktif", "Ctrl+W", "Tab", "close_tab"),
        KeybindingEntry("kb_find", "Cari di Halaman", "Ctrl+F", "Halaman", "find_in_page"),
        KeybindingEntry("kb_last_tab", "Beralih ke Tab Terakhir", "Ctrl+Shift+Tab", "Tab", "switch_last_tab")
    )

    val SETTINGS_COMMANDS = listOf(
        ResolvedCommandMatch("cmd_clear_cache", "clear cache", "Bersihkan cache dan data sementara", "clear_cache"),
        ResolvedCommandMatch("cmd_dark_mode", "dark mode", "Alihkan mode gelap / terang", "toggle_dark_mode"),
        ResolvedCommandMatch("cmd_new_incognito", "new incognito", "Buka tab penyamaran baru", "new_incognito"),
        ResolvedCommandMatch("cmd_open_pdf", "open pdf studio", "Buka Studio Dokumen & PDF", "open_pdf"),
        ResolvedCommandMatch("cmd_open_settings", "settings", "Buka pengaturan browser", "open_settings"),
        ResolvedCommandMatch("cmd_open_omnibox", "omnibox manager", "Atur mesin pencari, gestur & pintasan", "open_omnibox_hub"),
        ResolvedCommandMatch("cmd_copy_domain", "copy domain", "Salin nama domain tab aktif", "copy_domain"),
        ResolvedCommandMatch("cmd_copy_title", "copy title", "Salin judul halaman aktif", "copy_title"),
        ResolvedCommandMatch("cmd_go_up", "go up", "Naik satu tingkat direktori URL", "go_up_dir"),
        ResolvedCommandMatch("cmd_go_root", "go root", "Kembali ke beranda utama domain", "go_site_root")
    )

    fun isPunycodeOrNonAsciiHost(url: String): Boolean {
        val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
        return host.contains("xn--", ignoreCase = true) || host.any { it.code > 127 }
    }

    fun extractSearchTermIfMatches(url: String, engines: List<OmniboxEngineProfile>): String? {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase()?.removePrefix("www.").orEmpty()
        if (host.isBlank()) return null
        val matched = engines.any { eng ->
            val eh = runCatching { Uri.parse(eng.urlTemplate.replace("%s", "x")).host?.lowercase()?.removePrefix("www.").orEmpty() }.getOrDefault("")
            eh.isNotBlank() && host == eh
        }
        if (!matched) return null
        return uri.getQueryParameter("q")
            ?: uri.getQueryParameter("search")
            ?: uri.getQueryParameter("search_query")
    }

    fun computeSecurityBadge(url: String, hasExpiryWarning: Boolean = false): OmniboxSecurityBadge {
        val lower = url.lowercase()
        return when {
            lower.isBlank() || lower == HOME_URL || lower.startsWith("wbroser://") ->
                OmniboxSecurityBadge("Internal", SecurityBadgeLevel.INTERNAL)
            lower.startsWith("file://") || lower.startsWith("content://") ->
                OmniboxSecurityBadge("File Lokal", SecurityBadgeLevel.LOCAL_FILE)
            lower.startsWith("https://") && hasExpiryWarning ->
                OmniboxSecurityBadge("Sertifikat Segera Habis", SecurityBadgeLevel.WARNING_EXPIRY)
            lower.startsWith("https://") ->
                OmniboxSecurityBadge("Aman", SecurityBadgeLevel.SECURE)
            else ->
                OmniboxSecurityBadge("Tidak Aman", SecurityBadgeLevel.INSECURE)
        }
    }

    fun encodeQueryForEngine(query: String, encoding: SearchEncoding): String =
        runCatching { URLEncoder.encode(query, encoding.charsetName) }.getOrDefault(Uri.encode(query))

    fun buildEngineSearchUrl(engine: OmniboxEngineProfile, query: String): String {
        val encoded = encodeQueryForEngine(query, engine.encoding)
        return if (engine.urlTemplate.contains("%s")) {
            engine.urlTemplate.replace("%s", encoded)
        } else {
            "${engine.urlTemplate}$encoded"
        }
    }

    fun resolveAdvancedInput(
        raw: String,
        engines: List<OmniboxEngineProfile>,
        selectedEngine: OmniboxEngineProfile?,
        settings: OmniboxProSettings,
        currentHost: String,
        appendSuffixOverride: String? = null
    ): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return HOME_URL
        if (trimmed.equals(HOME_URL, true) || trimmed.startsWith("wbroser://", true) || trimmed.startsWith("file://", true)) {
            return trimmed
        }

        // Localhost port shortcut e.g. :3000 or :8080/api
        if (Regex("^:\\d{2,5}(/.*)?$").matches(trimmed)) {
            return "http://localhost$trimmed"
        }

        // site: shortcut expands against current active tab host
        if (trimmed.equals("site:", true) && currentHost.isNotBlank()) {
            val eng = selectedEngine ?: engines.firstOrNull { it.isDefault } ?: DEFAULT_ENGINES.first()
            return buildEngineSearchUrl(eng, "site:$currentHost")
        }

        // Bang keyword (!w, !gh, !mdn) or standard keyword prefix
        val firstSpace = trimmed.indexOf(' ')
        if (firstSpace > 0) {
            val kw = trimmed.substring(0, firstSpace).lowercase()
            val q = trimmed.substring(firstSpace + 1).trim()
            val match = engines.firstOrNull {
                it.bangKeyword.equals(kw, true) || it.bangKeyword.removePrefix("!").equals(kw, true)
            }
            if (match != null && q.isNotEmpty()) {
                return buildEngineSearchUrl(match, q)
            }
        }

        // Suffix autocomplete shortcut (Ctrl+Enter -> .com, Shift+Enter -> custom suffix)
        if (!appendSuffixOverride.isNullOrBlank() && !trimmed.contains(' ') && !trimmed.startsWith("http")) {
            val base = trimmed.removePrefix("www.").substringBefore('/')
            val domain = if (base.contains('.')) base else "www.$base$appendSuffixOverride"
            return "https://$domain"
        }

        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            return trimmed
        }

        val noSpace = !trimmed.contains(' ')
        val isLocal = trimmed.startsWith("localhost", true) ||
            trimmed.startsWith("127.") ||
            trimmed.startsWith("192.168.") ||
            trimmed.startsWith("10.")
        val looksLikeDomain = noSpace && (
            trimmed.equals("localhost", true) ||
                trimmed.startsWith("localhost:", true) ||
                Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:\\d+)?(/.*)?$").matches(trimmed) ||
                Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$").matches(trimmed)
            )
        if (looksLikeDomain) {
            return if (isLocal && settings.localhostHttpDefault) "http://$trimmed" else "https://$trimmed"
        }

        val activeEng = selectedEngine ?: engines.firstOrNull { it.isDefault } ?: DEFAULT_ENGINES.first()
        return buildEngineSearchUrl(activeEng, trimmed)
    }

    fun evaluateScientificMath(raw: String): String? {
        val s = raw.trim().lowercase()
        if (s.length < 2) return null
        if (!Regex("^[0-9a-z+\\-*/().^%,\\s]+$").matches(s)) return null
        if (!s.any { it in "+-*/^()" } && !Regex("(sin|cos|tan|sqrt|abs|log|ln|pi)").containsMatchIn(s)) return null
        return runCatching {
            val value = SciMathParser(s).parse()
            if (value.isNaN() || value.isInfinite()) null else formatter.format(value)
        }.getOrNull()
    }

    fun evaluateBaseConversion(raw: String): String? {
        val m = Regex("^\\s*(0x[0-9a-f]+|0b[01]+|\\d+)\\s+(?:to|ke|in)\\s+(hex|dec|bin|oct)\\s*$", RegexOption.IGNORE_CASE)
            .find(raw.trim()) ?: return null
        val numStr = m.groupValues[1].lowercase()
        val target = m.groupValues[2].lowercase()
        val value = runCatching {
            when {
                numStr.startsWith("0x") -> numStr.drop(2).toLong(16)
                numStr.startsWith("0b") -> numStr.drop(2).toLong(2)
                else -> numStr.toLong(10)
            }
        }.getOrNull() ?: return null
        return when (target) {
            "hex" -> "0x${value.toString(16).uppercase()}"
            "bin" -> "0b${value.toString(2)}"
            "oct" -> "0o${value.toString(8)}"
            "dec" -> value.toString(10)
            else -> null
        }
    }

    fun computeFrecencyScore(visitCount: Int, lastVisitedMs: Long, nowMs: Long = System.currentTimeMillis()): Double {
        val ageHours = ((nowMs - lastVisitedMs).coerceAtLeast(0L)) / 3_600_000.0
        val recencyWeight = when {
            ageHours < 1 -> 4.0
            ageHours < 24 -> 2.5
            ageHours < 168 -> 1.5
            ageHours < 720 -> 1.0
            else -> 0.5
        }
        return (visitCount.coerceAtLeast(1)) * recencyWeight
    }

    fun buildSuggestions(
        rawQuery: String,
        proState: OmniboxProUiState,
        tabs: List<TabItem>,
        groups: List<TabGroup>,
        bookmarks: List<BookmarkItem>,
        history: List<HistoryEntry>,
        downloads: List<DownloadTask>,
        currentHost: String
    ): List<OmniboxSuggestion> {
        val settings = proState.settings
        val q = rawQuery.trim()
        val ql = q.lowercase()
        val limit = settings.maxSuggestionsLimit.coerceIn(3, 15)
        val out = mutableListOf<OmniboxSuggestion>()

        if (q.isEmpty()) {
            // Search History Dropdown when clicking empty omnibox
            proState.searchHistory.take(4).forEach { kw ->
                out.add(OmniboxSuggestion("sh_$kw", SuggestionType.SEARCH_QUERY, kw, "Riwayat pencarian", kw))
            }
            if (currentHost.isNotBlank()) {
                out.add(
                    OmniboxSuggestion(
                        "site_quick",
                        SuggestionType.SEARCH_ENGINE,
                        "site:$currentHost",
                        "Cari hanya di dalam situs ini",
                        "site:$currentHost "
                    )
                )
            }
            return out.take(limit)
        }

        // Single-letter Pinned Domain Rule
        proState.pinnedDomains.firstOrNull { it.triggerPrefix.equals(ql, true) }?.let { pin ->
            out.add(OmniboxSuggestion("pin_${pin.id}", SuggestionType.BOOKMARK, pin.title, "Disematkan • ${pin.url}", pin.url))
        }

        // Scientific Calculator & Base Converter
        evaluateScientificMath(q)?.let { ans ->
            out.add(OmniboxSuggestion("scicalc", SuggestionType.CALC, "= $ans", "Ketuk untuk salin hasil hitungan", ans))
        }
        evaluateBaseConversion(q)?.let { conv ->
            out.add(OmniboxSuggestion("baseconv", SuggestionType.CONVERTER, "= $conv", "Ketuk untuk salin konversi bilangan", conv))
        }

        // Prefix: > Settings / Action commands
        if (q.startsWith(">")) {
            val sub = q.drop(1).trim().lowercase()
            SETTINGS_COMMANDS
                .filter { sub.isEmpty() || fuzzyMatches(it.title, sub) || it.subtitle.lowercase().contains(sub) }
                .forEach { cmd ->
                    out.add(OmniboxSuggestion(cmd.id, SuggestionType.SEARCH_ENGINE, "> ${cmd.title}", cmd.subtitle, ">${cmd.actionKey}"))
                }
            return out.take(limit)
        }

        // Prefix: % Open Tabs (supports group name filtering)
        if (q.startsWith("%")) {
            val sub = q.drop(1).trim().lowercase()
            val groupNames = groups.associate { it.id to it.name.lowercase() }
            tabs.filter { t ->
                val gName = groupNames[t.groupId].orEmpty()
                sub.isEmpty() || fuzzyMatches(t.displayTitle, sub) || t.url.lowercase().contains(sub) || gName.contains(sub)
            }.forEach { tab ->
                val grp = groupNames[tab.groupId]?.takeIf { it.isNotBlank() }?.let { "Grup $it • " }.orEmpty()
                out.add(OmniboxSuggestion("tab_${tab.id}", SuggestionType.OPEN_TAB, tab.displayTitle, "${grp}Beralih ke Tab Ini • ${tab.url}", tab.id))
            }
            return out.take(limit)
        }

        // Prefix: * Bookmarks only
        if (q.startsWith("*")) {
            val sub = q.drop(1).trim().lowercase()
            bookmarks.filter { sub.isEmpty() || fuzzyMatches(it.title, sub) || it.url.lowercase().contains(sub) }
                .forEach { bm ->
                    val desc = if (settings.showSuggestionDescription) bm.url else bm.folder.ifBlank { "Bookmark" }
                    out.add(OmniboxSuggestion("bm_${bm.id}", SuggestionType.BOOKMARK, bm.title, desc, bm.url))
                }
            return out.take(limit)
        }

        // Prefix: ^ History only
        if (q.startsWith("^")) {
            val sub = q.drop(1).trim().lowercase()
            history.distinctBy { it.url }
                .filter { sub.isEmpty() || fuzzyMatches(it.title, sub) || it.url.lowercase().contains(sub) }
                .forEach { h ->
                    val displayUrl = if (settings.domainOnlyAutocomplete) extractDomainOnly(h.url) else h.url
                    val desc = if (settings.showSuggestionDescription) displayUrl else "Riwayat"
                    out.add(OmniboxSuggestion("hist_${h.id}", SuggestionType.HISTORY, h.title, desc, if (settings.domainOnlyAutocomplete) "https://$displayUrl" else h.url))
                }
            return out.take(limit)
        }

        // Prefix: $ Downloads search
        if (q.startsWith("$")) {
            val sub = q.drop(1).trim().lowercase()
            downloads.filter { sub.isEmpty() || it.filename.lowercase().contains(sub) }
                .forEach { dl ->
                    out.add(OmniboxSuggestion("dl_${dl.id}", SuggestionType.HISTORY, dl.filename, "Unduhan • ${dl.status.name}", dl.url))
                }
            return out.take(limit)
        }

        // Localhost port shortcut preview
        if (Regex("^:\\d{2,5}(/.*)?$").matches(q)) {
            out.add(OmniboxSuggestion("local_port", SuggestionType.BOOKMARK, "http://localhost$q", "Pintasan server lokal", "http://localhost$q"))
        }

        // Open Tabs match ("Beralih ke Tab Ini")
        tabs.filter { it.displayTitle.lowercase().contains(ql) || it.url.lowercase().contains(ql) }
            .take(2)
            .forEach { tab ->
                out.add(OmniboxSuggestion("tab_${tab.id}", SuggestionType.OPEN_TAB, tab.displayTitle, "Beralih ke Tab Ini", tab.id))
            }

        // Bang engine hints
        if (q.startsWith("!")) {
            proState.engines.filter { it.bangKeyword.lowercase().startsWith(ql) }.forEach { eng ->
                out.add(OmniboxSuggestion("eng_${eng.id}", SuggestionType.SEARCH_ENGINE, "${eng.bangKeyword} · ${eng.name}", "Gunakan mesin pencari ${eng.name}", "${eng.bangKeyword} "))
            }
        }

        // Bookmarks (boosted priority if enabled)
        val matchedBookmarks = bookmarks
            .filter { fuzzyMatches(it.title, ql) || it.url.lowercase().contains(ql) }
            .map { bm ->
                val desc = if (settings.showSuggestionDescription) bm.url else "Bookmark"
                OmniboxSuggestion("bm_${bm.id}", SuggestionType.BOOKMARK, bm.title, desc, bm.url)
            }

        // History with Frecency scoring
        val groupedHist = history.groupBy { it.url }
        val scoredHist = groupedHist.entries
            .mapNotNull { (_, entries) ->
                val newest = entries.maxByOrNull { it.visitedAt } ?: return@mapNotNull null
                val score = if (settings.frecencyScoringEnabled) computeFrecencyScore(entries.size, newest.visitedAt) else newest.visitedAt.toDouble()
                newest to score
            }
            .filter { (h, _) -> h.title.lowercase().contains(ql) || h.url.lowercase().contains(ql) }
            .sortedByDescending { it.second }
            .map { (h, _) ->
                val targetUrl = if (settings.domainOnlyAutocomplete) "https://${extractDomainOnly(h.url)}" else h.url
                val desc = if (settings.showSuggestionDescription) (if (settings.domainOnlyAutocomplete) extractDomainOnly(h.url) else h.url) else "Riwayat"
                OmniboxSuggestion("hist_${h.id}", SuggestionType.HISTORY, h.title, desc, targetUrl)
            }

        if (settings.bookmarkPriorityBoost) {
            out.addAll(matchedBookmarks.take(4))
            out.addAll(scoredHist.take(4))
        } else {
            out.addAll(scoredHist.take(4))
            out.addAll(matchedBookmarks.take(4))
        }

        // Default search query preview (respecting disableNetworkQueries note)
        val activeEngine = proState.engines.firstOrNull { it.id == proState.selectedEngineId }
            ?: proState.engines.firstOrNull { it.isDefault }
            ?: DEFAULT_ENGINES.first()
        val privacyNote = if (settings.disableNetworkQueries) " • Tanpa kueri jaringan otomatis" else ""
        out.add(OmniboxSuggestion("search_act", SuggestionType.SEARCH_QUERY, "Cari \"$q\" di ${activeEngine.name}", "${activeEngine.bangKeyword}$privacyNote", q))

        return out.distinctBy { it.key }.take(limit)
    }

    fun fuzzyMatches(text: String, pattern: String): Boolean {
        val t = text.lowercase()
        val p = pattern.lowercase().trim()
        if (p.isEmpty()) return true
        if (t.contains(p)) return true
        var pi = 0
        for (ch in t) {
            if (ch == p[pi]) {
                pi++
                if (pi == p.length) return true
            }
        }
        return false
    }

    fun extractDomainOnly(url: String): String =
        runCatching { Uri.parse(url).host?.removePrefix("www.").orEmpty() }.getOrDefault(url)

    fun goUpOneDirectory(url: String): String = runCatching {
        val uri = Uri.parse(url)
        val segs = uri.pathSegments.filter { it.isNotBlank() }
        if (segs.isEmpty()) return url
        val newPath = if (segs.size == 1) "" else "/" + segs.dropLast(1).joinToString("/")
        "${uri.scheme}://${uri.authority}$newPath"
    }.getOrDefault(url)

    fun goToSiteRoot(url: String): String = runCatching {
        val uri = Uri.parse(url)
        if (uri.scheme.isNullOrBlank() || uri.authority.isNullOrBlank()) return url
        "${uri.scheme}://${uri.authority}/"
    }.getOrDefault(url)

    fun checkKeybindingConflicts(list: List<KeybindingEntry>): List<String> {
        return list.groupBy { it.shortcut.trim().lowercase() }
            .filter { it.key.isNotBlank() && it.value.size > 1 && it.value.map { v -> v.actionId }.distinct().size > 1 }
            .map { (shortcut, entries) ->
                "Konflik pintasan '${shortcut.uppercase()}': ${entries.joinToString(", ") { it.label }}"
            }
    }

    fun exportEnginesToJson(engines: List<OmniboxEngineProfile>): String {
        val arr = JSONArray()
        engines.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("bangKeyword", e.bangKeyword)
                put("urlTemplate", e.urlTemplate)
                put("iconBadge", e.iconBadge)
                put("httpMethod", e.httpMethod.name)
                put("postBodyTemplate", e.postBodyTemplate)
                put("encoding", e.encoding.name)
                put("suggestionsEnabled", e.suggestionsEnabled)
                put("isDefault", e.isDefault)
            })
        }
        return arr.toString(2)
    }

    fun importEnginesFromJson(raw: String): List<OmniboxEngineProfile> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            OmniboxEngineProfile(
                id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                name = o.optString("name", "Mesin Kustom"),
                bangKeyword = o.optString("bangKeyword", "!k"),
                urlTemplate = o.optString("urlTemplate", "https://www.google.com/search?q=%s"),
                iconBadge = o.optString("iconBadge", "K"),
                httpMethod = SearchHttpMethod.entries.firstOrNull { it.name == o.optString("httpMethod") } ?: SearchHttpMethod.GET,
                postBodyTemplate = o.optString("postBodyTemplate", "q=%s"),
                encoding = SearchEncoding.entries.firstOrNull { it.name == o.optString("encoding") } ?: SearchEncoding.UTF_8,
                suggestionsEnabled = o.optBoolean("suggestionsEnabled", true),
                isDefault = o.optBoolean("isDefault", false)
            )
        }
    }.getOrDefault(emptyList())

    fun exportKeybindingsAndGesturesJson(
        keybindings: List<KeybindingEntry>,
        gestures: List<MouseGestureRule>
    ): String {
        val root = JSONObject()
        val kbArr = JSONArray()
        keybindings.forEach { kb ->
            kbArr.put(JSONObject().apply {
                put("id", kb.id); put("label", kb.label); put("shortcut", kb.shortcut)
                put("category", kb.category); put("actionId", kb.actionId)
            })
        }
        val gArr = JSONArray()
        gestures.forEach { g ->
            gArr.put(JSONObject().apply {
                put("id", g.id); put("pattern", g.pattern); put("label", g.label); put("actionId", g.actionId)
            })
        }
        root.put("keybindings", kbArr)
        root.put("mouseGestures", gArr)
        return root.toString(2)
    }

    fun importKeybindingsAndGesturesJson(raw: String): Pair<List<KeybindingEntry>, List<MouseGestureRule>>? = runCatching {
        val root = JSONObject(raw)
        val kbArr = root.optJSONArray("keybindings") ?: JSONArray()
        val kbs = (0 until kbArr.length()).map { i ->
            val o = kbArr.getJSONObject(i)
            KeybindingEntry(
                id = o.optString("id"),
                label = o.optString("label"),
                shortcut = o.optString("shortcut"),
                category = o.optString("category", "Umum"),
                actionId = o.optString("actionId")
            )
        }
        val gArr = root.optJSONArray("mouseGestures") ?: JSONArray()
        val gs = (0 until gArr.length()).map { i ->
            val o = gArr.getJSONObject(i)
            MouseGestureRule(
                id = o.optString("id"),
                pattern = o.optString("pattern"),
                label = o.optString("label"),
                actionId = o.optString("actionId")
            )
        }
        kbs to gs
    }.getOrNull()

    // JavaScript probes & Vi/Link Hints/Mouse Gesture runtime injection
    val OPENSEARCH_PROBE_JS = """
        (function(){
          try{
            var link=document.querySelector('link[rel="search"][type="application/opensearchdescription+xml"]');
            if(link){
              return JSON.stringify({host:location.hostname,title:link.title||document.title||location.hostname,urlTemplate:'https://'+location.hostname+'/search?q=%s'});
            }
            var form=document.querySelector('form input[type="search"],form input[name="q"]');
            if(form && form.form){
              var action=form.form.action||('https://'+location.hostname+'/search');
              var name=form.name||'q';
              return JSON.stringify({host:location.hostname,title:location.hostname,urlTemplate:action+(action.indexOf('?')>=0?'&':'?')+name+'=%s'});
            }
            return '';
          }catch(e){return '';}
        })();
    """.trimIndent()

    fun buildKeyboardNavAndGesturesJs(settings: OmniboxProSettings): String {
        val hintChars = settings.linkHintsChars.filter { it.isLetter() }.ifBlank { "asdfjkl;" }
        return """
            (function(){
              if(window.__wbOmniNavReady) return;
              window.__wbOmniNavReady=true;
              var marks={};
              var pendingG=false;
              var pendingM=false;
              var pendingMarkJump=false;
              var hintOverlay=null;
              var hintNewTab=false;
              var hintMap={};
              function clearHints(){
                if(hintOverlay){hintOverlay.remove();hintOverlay=null;}
                hintMap={};
              }
              function showHints(inNewTab){
                clearHints();
                hintNewTab=inNewTab;
                hintOverlay=document.createElement('div');
                hintOverlay.style.cssText='position:fixed;inset:0;pointer-events:none;z-index:2147483646;';
                var chars='$hintChars';
                var links=Array.prototype.slice.call(document.querySelectorAll('a[href],button')).slice(0,chars.length*chars.length);
                var idx=0;
                links.forEach(function(el){
                  var r=el.getBoundingClientRect();
                  if(r.width<8||r.height<8||r.top<0||r.top>window.innerHeight) return;
                  var code=chars[idx%chars.length]+(idx>=chars.length?chars[Math.floor(idx/chars.length)%chars.length]:'');
                  idx++;
                  hintMap[code]=el;
                  var badge=document.createElement('span');
                  badge.textContent=code.toUpperCase();
                  badge.style.cssText='position:fixed;left:'+Math.max(0,r.left)+'px;top:'+Math.max(0,r.top)+'px;background:#FFE042;color:#111;font:bold 11px monospace;padding:1px 4px;border-radius:3px;border:1px solid #111;';
                  hintOverlay.appendChild(badge);
                });
                document.body.appendChild(hintOverlay);
              }
              function isEditable(el){
                if(!el) return false;
                var t=(el.tagName||'').toLowerCase();
                return t==='input'||t==='textarea'||t==='select'||el.isContentEditable;
              }
              document.addEventListener('keydown',function(e){
                if(e.key==='Escape'){
                  clearHints();
                  if(isEditable(document.activeElement)){document.activeElement.blur();}
                  return;
                }
                if(isEditable(document.activeElement)) return;
                if(e.ctrlKey||e.metaKey||e.altKey) return;
                if(hintOverlay){
                  var lk=e.key.toLowerCase();
                  if(hintMap[lk]){
                    e.preventDefault();
                    var target=hintMap[lk];
                    clearHints();
                    if(hintNewTab && target.href){window.open(target.href,'_blank');}
                    else{target.click();}
                    return;
                  }
                }
                if(${settings.linkHintsEnabled}){
                  if(e.key==='f'){e.preventDefault();showHints(false);return;}
                  if(e.key==='F'){e.preventDefault();showHints(true);return;}
                }
                if(${settings.viScrollingEnabled}){
                  if(pendingMarkJump){marks[e.key]!==undefined&&window.scrollTo(0,marks[e.key]);pendingMarkJump=false;return;}
                  if(pendingM){marks[e.key]=window.scrollY;pendingM=false;return;}
                  if(pendingG){
                    pendingG=false;
                    if(e.key==='g'){window.scrollTo({top:0,behavior:'smooth'});return;}
                    if(e.key==='i'){var inp=document.querySelector('input[type="text"],input[type="search"],textarea');if(inp){e.preventDefault();inp.focus();}return;}
                  }
                  if(e.key==='g'){pendingG=true;setTimeout(function(){pendingG=false;},600);return;}
                  if(e.key==='m'){pendingM=true;return;}
                  if(e.key==="'"){pendingMarkJump=true;return;}
                  if(e.key==='j'){window.scrollBy({top:90,behavior:'smooth'});}
                  else if(e.key==='k'){window.scrollBy({top:-90,behavior:'smooth'});}
                  else if(e.key==='h'){window.scrollBy({top:0,left:-90,behavior:'smooth'});}
                  else if(e.key==='l'){window.scrollBy({top:0,left:90,behavior:'smooth'});}
                  else if(e.key==='d'){window.scrollBy({top:window.innerHeight/2,behavior:'smooth'});}
                  else if(e.key==='u'){window.scrollBy({top:-window.innerHeight/2,behavior:'smooth'});}
                  else if(e.key==='G'){window.scrollTo({top:document.body.scrollHeight,behavior:'smooth'});}
                  else if(e.key===']'){var n=document.querySelector('a[rel="next"]');if(n) n.click();}
                  else if(e.key==='['){var p=document.querySelector('a[rel="prev"]');if(p) p.click();}
                }
              },true);
            })();
        """.trimIndent()
    }

    private class SciMathParser(private val input: String) {
        private var pos = -1
        private var ch = 0

        fun parse(): Double {
            nextChar()
            val x = parseExpr()
            if (pos < input.length) throw IllegalArgumentException("bad token")
            return x
        }

        private fun nextChar() { ch = if (++pos < input.length) input[pos].code else -1 }
        private fun eat(c: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == c) { nextChar(); return true }
            return false
        }

        private fun parseExpr(): Double {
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
            val start = pos
            if (eat('('.code)) {
                x = parseExpr()
                if (!eat(')'.code)) throw IllegalArgumentException("missing )")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(start, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code) {
                while (ch in 'a'.code..'z'.code) nextChar()
                val fn = input.substring(start, pos)
                x = when (fn) {
                    "pi" -> PI
                    "e" -> kotlin.math.E
                    else -> {
                        val arg = parseFactor()
                        when (fn) {
                            "sin" -> sin(arg * PI / 180.0)
                            "cos" -> cos(arg * PI / 180.0)
                            "tan" -> tan(arg * PI / 180.0)
                            "sqrt" -> sqrt(arg)
                            "abs" -> abs(arg)
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            else -> throw IllegalArgumentException("unknown fn $fn")
                        }
                    }
                }
            } else {
                throw IllegalArgumentException("unexpected char")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
