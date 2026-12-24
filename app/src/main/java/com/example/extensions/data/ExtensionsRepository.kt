package com.example.extensions.data

import android.content.Context
import com.example.extensions.domain.AiChatMessage
import com.example.extensions.domain.AiModelTier
import com.example.extensions.domain.AiPromptTemplate
import com.example.extensions.domain.AiProviderType
import com.example.extensions.domain.AiSettings
import com.example.extensions.domain.ExtensionConflictKind
import com.example.extensions.domain.ExtensionOrigin
import com.example.extensions.domain.ExtensionRecord
import com.example.extensions.domain.ExtensionSiteScope
import com.example.extensions.domain.ExtensionsEngine
import com.example.extensions.domain.ManifestStandard
import com.example.extensions.domain.PodcastEpisode
import com.example.extensions.domain.UserscriptItem
import com.example.extensions.domain.Web3WalletState
import org.json.JSONArray
import org.json.JSONObject

class ExtensionsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_extensions_prefs", Context.MODE_PRIVATE)

    fun loadExtensions(): List<ExtensionRecord> {
        val raw = prefs.getString("extensions_json", null)
        if (raw.isNullOrBlank()) return defaultExtensions()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> parseExtension(arr.getJSONObject(i)) }
        }.getOrDefault(defaultExtensions()).ifEmpty { defaultExtensions() }
    }

    fun saveExtensions(list: List<ExtensionRecord>) {
        val arr = JSONArray()
        list.forEach { e -> arr.put(serializeExtension(e)) }
        prefs.edit().putString("extensions_json", arr.toString()).apply()
    }

    fun loadUserscripts(): List<UserscriptItem> {
        val raw = prefs.getString("userscripts_json", null)
        if (raw.isNullOrBlank()) return defaultUserscripts()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                UserscriptItem(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    matchPattern = o.optString("matchPattern", "*://*/*"),
                    enabled = o.optBoolean("enabled", true),
                    code = o.optString("code", ""),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(defaultUserscripts()).ifEmpty { defaultUserscripts() }
    }

    fun saveUserscripts(list: List<UserscriptItem>) {
        val arr = JSONArray()
        list.forEach { u ->
            arr.put(
                JSONObject().apply {
                    put("id", u.id)
                    put("name", u.name)
                    put("matchPattern", u.matchPattern)
                    put("enabled", u.enabled)
                    put("code", u.code)
                    put("updatedAt", u.updatedAt)
                }
            )
        }
        prefs.edit().putString("userscripts_json", arr.toString()).apply()
    }

    fun loadAiSettings(): AiSettings {
        val raw = prefs.getString("ai_settings_json", null) ?: return AiSettings()
        return runCatching {
            val o = JSONObject(raw)
            val domArr = o.optJSONArray("distractionDomains")
            val domains = if (domArr != null) {
                (0 until domArr.length()).map { domArr.getString(it) }.toSet()
            } else AiSettings().distractionDomains
            AiSettings(
                zeroAiMode = o.optBoolean("zeroAiMode", false),
                modelTier = runCatching { AiModelTier.valueOf(o.optString("modelTier")) }.getOrDefault(AiModelTier.HYDROGEN_BALANCED),
                providerType = runCatching { AiProviderType.valueOf(o.optString("providerType")) }.getOrDefault(AiProviderType.FIREBASE_AI),
                customApiEndpoint = o.optString("customApiEndpoint", "http://localhost:11434/api/generate"),
                customApiKey = o.optString("customApiKey", ""),
                customModelName = o.optString("customModelName", "gpt-4o-mini"),
                piiRedactorEnabled = o.optBoolean("piiRedactorEnabled", true),
                encryptChatHistory = o.optBoolean("encryptChatHistory", true),
                autoShortenTabTitles = o.optBoolean("autoShortenTabTitles", false),
                distractionBlockerEnabled = o.optBoolean("distractionBlockerEnabled", false),
                distractionDomains = domains,
                cookieConsentAutoNegotiate = o.optBoolean("cookieConsentAutoNegotiate", false),
                autoScrollWpm = o.optInt("autoScrollWpm", 220)
            )
        }.getOrDefault(AiSettings())
    }

    fun saveAiSettings(s: AiSettings) {
        val o = JSONObject().apply {
            put("zeroAiMode", s.zeroAiMode)
            put("modelTier", s.modelTier.name)
            put("providerType", s.providerType.name)
            put("customApiEndpoint", s.customApiEndpoint)
            put("customApiKey", s.customApiKey)
            put("customModelName", s.customModelName)
            put("piiRedactorEnabled", s.piiRedactorEnabled)
            put("encryptChatHistory", s.encryptChatHistory)
            put("autoShortenTabTitles", s.autoShortenTabTitles)
            put("distractionBlockerEnabled", s.distractionBlockerEnabled)
            put("distractionDomains", JSONArray(s.distractionDomains.toList()))
            put("cookieConsentAutoNegotiate", s.cookieConsentAutoNegotiate)
            put("autoScrollWpm", s.autoScrollWpm)
        }
        prefs.edit().putString("ai_settings_json", o.toString()).apply()
    }

    fun loadPromptLibrary(): List<AiPromptTemplate> {
        val raw = prefs.getString("ai_prompts_json", null)
        if (raw.isNullOrBlank()) return defaultPrompts()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AiPromptTemplate(
                    id = o.getString("id"),
                    slashTrigger = o.getString("slashTrigger"),
                    title = o.getString("title"),
                    promptBody = o.getString("promptBody")
                )
            }
        }.getOrDefault(defaultPrompts()).ifEmpty { defaultPrompts() }
    }

    fun savePromptLibrary(list: List<AiPromptTemplate>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("slashTrigger", p.slashTrigger)
                    put("title", p.title)
                    put("promptBody", p.promptBody)
                }
            )
        }
        prefs.edit().putString("ai_prompts_json", arr.toString()).apply()
    }

    fun loadChatHistory(encrypted: Boolean): List<AiChatMessage> {
        val stored = prefs.getString("ai_chat_history", null) ?: return emptyList()
        val raw = if (encrypted) ExtensionsEngine.decryptAesGcm(stored) else stored
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AiChatMessage(
                    id = o.getString("id"),
                    role = o.getString("role"),
                    content = o.getString("content"),
                    timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                    redactedPiiCount = o.optInt("redactedPiiCount", 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveChatHistory(messages: List<AiChatMessage>, encrypt: Boolean) {
        val arr = JSONArray()
        messages.takeLast(40).forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("role", m.role)
                    put("content", m.content)
                    put("timestamp", m.timestamp)
                    put("redactedPiiCount", m.redactedPiiCount)
                }
            )
        }
        val payload = if (encrypt) ExtensionsEngine.encryptAesGcm(arr.toString()) else arr.toString()
        prefs.edit().putString("ai_chat_history", payload).apply()
    }

    fun loadWeb3Wallet(): Web3WalletState {
        val raw = prefs.getString("web3_wallet_json", null) ?: return Web3WalletState()
        return runCatching {
            val o = JSONObject(raw)
            Web3WalletState(
                enabled = o.optBoolean("enabled", false),
                ipfsGatewayEnabled = o.optBoolean("ipfsGatewayEnabled", true),
                ensDotEthEnabled = o.optBoolean("ensDotEthEnabled", true),
                address = o.optString("address", ""),
                seedHint = o.optString("seedHint", "")
            )
        }.getOrDefault(Web3WalletState())
    }

    fun saveWeb3Wallet(w: Web3WalletState) {
        prefs.edit().putString(
            "web3_wallet_json",
            JSONObject().apply {
                put("enabled", w.enabled)
                put("ipfsGatewayEnabled", w.ipfsGatewayEnabled)
                put("ensDotEthEnabled", w.ensDotEthEnabled)
                put("address", w.address)
                put("seedHint", w.seedHint)
            }.toString()
        ).apply()
    }

    fun loadPodcasts(): List<PodcastEpisode> {
        val raw = prefs.getString("podcasts_json", null)
        if (raw.isNullOrBlank()) return defaultPodcasts()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PodcastEpisode(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    showName = o.getString("showName"),
                    audioUrl = o.getString("audioUrl")
                )
            }
        }.getOrDefault(defaultPodcasts())
    }

    fun savePodcasts(list: List<PodcastEpisode>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("showName", p.showName)
                    put("audioUrl", p.audioUrl)
                }
            )
        }
        prefs.edit().putString("podcasts_json", arr.toString()).apply()
    }

    fun exportExtensionsBackupJson(extensions: List<ExtensionRecord>, scripts: List<UserscriptItem>): String {
        return JSONObject().apply {
            put("schema", "wbroser-extensions-backup-v1")
            put("exportedAt", System.currentTimeMillis())
            put("extensions", JSONArray().apply { extensions.forEach { put(serializeExtension(it)) } })
            put("userscripts", JSONArray().apply {
                scripts.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("name", u.name)
                        put("matchPattern", u.matchPattern)
                        put("enabled", u.enabled)
                        put("code", u.code)
                    })
                }
            })
        }.toString(2)
    }

    fun importExtensionsBackupJson(raw: String): Pair<List<ExtensionRecord>, List<UserscriptItem>>? = runCatching {
        val o = JSONObject(raw)
        val extArr = o.optJSONArray("extensions") ?: JSONArray()
        val exts = (0 until extArr.length()).mapNotNull { parseExtension(extArr.getJSONObject(it)) }
        val usArr = o.optJSONArray("userscripts") ?: JSONArray()
        val scripts = (0 until usArr.length()).map { i ->
            val u = usArr.getJSONObject(i)
            UserscriptItem(
                id = u.optString("id", java.util.UUID.randomUUID().toString()),
                name = u.getString("name"),
                matchPattern = u.optString("matchPattern", "*://*/*"),
                enabled = u.optBoolean("enabled", true),
                code = u.optString("code", "")
            )
        }
        exts to scripts
    }.getOrNull()

    private fun serializeExtension(e: ExtensionRecord): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("name", e.name)
        put("description", e.description)
        put("author", e.author)
        put("version", e.version)
        put("previousVersion", e.previousVersion ?: "")
        put("origin", e.origin.name)
        put("manifest", e.manifest.name)
        put("conflictKind", e.conflictKind?.name ?: "")
        put("isInstalled", e.isInstalled)
        put("isEnabled", e.isEnabled)
        put("allowInIncognito", e.allowInIncognito)
        put("siteScope", e.siteScope.name)
        put("allowedDomains", JSONArray(e.allowedDomains))
        put("assignedWorkspaceProfile", e.assignedWorkspaceProfile)
        put("autoUpdate", e.autoUpdate)
        put("versionPinned", e.versionPinned)
        put("shortcutKey", e.shortcutKey)
        put("hasSidebarPanel", e.hasSidebarPanel)
        put("contextMenuGrouped", e.contextMenuGrouped)
        put("autoSleepWhenInactive", e.autoSleepWhenInactive)
        put("nativeMessagingAllowed", e.nativeMessagingAllowed)
        put("sandboxTrialMode", e.sandboxTrialMode)
        put("trustScore", e.trustScore)
        put("activeUsersCount", e.activeUsersCount)
        put("cpuQuotaPercent", e.cpuQuotaPercent)
        put("ramEstimateMb", e.ramEstimateMb)
        put("permissions", JSONArray(e.permissions))
        put("blockedTelemetryCount", e.blockedTelemetryCount)
        put("scriptBody", e.scriptBody)
        put("previousScriptBody", e.previousScriptBody)
    }

    private fun parseExtension(o: JSONObject): ExtensionRecord? = runCatching {
        val permsArr = o.optJSONArray("permissions")
        val perms = if (permsArr != null) (0 until permsArr.length()).map { permsArr.getString(it) } else emptyList()
        val domArr = o.optJSONArray("allowedDomains")
        val doms = if (domArr != null) (0 until domArr.length()).map { domArr.getString(it) } else emptyList()
        ExtensionRecord(
            id = o.getString("id"),
            name = o.getString("name"),
            description = o.optString("description", ""),
            author = o.optString("author", "WBroser"),
            version = o.optString("version", "1.0.0"),
            previousVersion = o.optString("previousVersion").takeIf { it.isNotBlank() },
            origin = runCatching { ExtensionOrigin.valueOf(o.optString("origin")) }.getOrDefault(ExtensionOrigin.WBROSER_VERIFIED),
            manifest = runCatching { ManifestStandard.valueOf(o.optString("manifest")) }.getOrDefault(ManifestStandard.MV3),
            conflictKind = o.optString("conflictKind").takeIf { it.isNotBlank() }?.let { runCatching { ExtensionConflictKind.valueOf(it) }.getOrNull() },
            isInstalled = o.optBoolean("isInstalled", true),
            isEnabled = o.optBoolean("isEnabled", true),
            allowInIncognito = o.optBoolean("allowInIncognito", false),
            siteScope = runCatching { ExtensionSiteScope.valueOf(o.optString("siteScope")) }.getOrDefault(ExtensionSiteScope.ALL_SITES),
            allowedDomains = doms,
            assignedWorkspaceProfile = o.optString("assignedWorkspaceProfile", "Semua"),
            autoUpdate = o.optBoolean("autoUpdate", true),
            versionPinned = o.optBoolean("versionPinned", false),
            shortcutKey = o.optString("shortcutKey", ""),
            hasSidebarPanel = o.optBoolean("hasSidebarPanel", false),
            contextMenuGrouped = o.optBoolean("contextMenuGrouped", true),
            autoSleepWhenInactive = o.optBoolean("autoSleepWhenInactive", true),
            nativeMessagingAllowed = o.optBoolean("nativeMessagingAllowed", false),
            sandboxTrialMode = o.optBoolean("sandboxTrialMode", false),
            trustScore = o.optInt("trustScore", 94),
            activeUsersCount = o.optInt("activeUsersCount", 50_000),
            cpuQuotaPercent = o.optInt("cpuQuotaPercent", 10),
            ramEstimateMb = o.optInt("ramEstimateMb", 16),
            permissions = perms,
            blockedTelemetryCount = o.optInt("blockedTelemetryCount", 0),
            scriptBody = o.optString("scriptBody", ""),
            previousScriptBody = o.optString("previousScriptBody", "")
        )
    }.getOrNull()

    private fun defaultExtensions(): List<ExtensionRecord> = listOf(
        ExtensionRecord(
            id = "ext_ublock_mv2",
            name = "uBlock Shield Engine (MV2)",
            description = "Pemblokir iklan & elemen kosmetik agresif dengan dukungan penuh Manifest V2.",
            author = "OpenPrivacy Team",
            version = "1.58.0",
            previousVersion = "1.57.2",
            origin = ExtensionOrigin.FIREFOX_ADDONS,
            manifest = ManifestStandard.MV2,
            conflictKind = ExtensionConflictKind.AD_BLOCKER,
            isInstalled = true,
            isEnabled = true,
            allowInIncognito = true,
            shortcutKey = "Alt+U",
            trustScore = 99,
            activeUsersCount = 3_400_000,
            cpuQuotaPercent = 8,
            ramEstimateMb = 14,
            permissions = listOf("webRequest", "webRequestBlocking", "storage", "<all_urls>"),
            blockedTelemetryCount = 3,
            scriptBody = "document.querySelectorAll('[id*=\"ad-\"], .sponsored-slot').forEach(function(e){e.style.display='none';});",
            previousScriptBody = "console.log('uBlock MV2 1.57.2 active');"
        ),
        ExtensionRecord(
            id = "ext_dark_reader_cws",
            name = "Adaptive Dark Reader",
            description = "Mengubah kontras gambar & CSS situs terang menjadi gelap nyaman.",
            author = "DarkReader Labs",
            version = "4.9.86",
            previousVersion = "4.9.80",
            origin = ExtensionOrigin.CHROME_WEB_STORE,
            manifest = ManifestStandard.MV3,
            conflictKind = ExtensionConflictKind.DARK_MODE,
            isInstalled = true,
            isEnabled = false,
            assignedWorkspaceProfile = "Riset",
            shortcutKey = "Alt+Shift+D",
            hasSidebarPanel = true,
            trustScore = 97,
            activeUsersCount = 5_100_000,
            cpuQuotaPercent = 15,
            ramEstimateMb = 24,
            permissions = listOf("activeTab", "scripting", "storage"),
            scriptBody = "document.documentElement.style.filter='invert(0.92) hue-rotate(180deg)';"
        ),
        ExtensionRecord(
            id = "ext_cookie_reject",
            name = "Consent-O-Matic Auto Reject",
            description = "Menolak banner persetujuan cookie non-esensial secara otomatis.",
            author = "WBroser Store",
            version = "2.1.0",
            origin = ExtensionOrigin.WBROSER_VERIFIED,
            manifest = ManifestStandard.MV3,
            isInstalled = true,
            isEnabled = true,
            trustScore = 98,
            activeUsersCount = 890_000,
            cpuQuotaPercent = 4,
            ramEstimateMb = 6,
            permissions = listOf("scripting", "storage"),
            scriptBody = ExtensionsEngine.COOKIE_ESSENTIAL_NEGOTIATOR_JS
        ),
        ExtensionRecord(
            id = "ext_sponsor_skip",
            name = "Video Sponsor & Intro Skipper",
            description = "Lewati segmen sponsor & tombol 'Skip Intro' otomatis di pemutar video web.",
            author = "Community WebExt",
            version = "5.4.1",
            origin = ExtensionOrigin.CHROME_WEB_STORE,
            manifest = ManifestStandard.MV3,
            isInstalled = false,
            isEnabled = false,
            siteScope = ExtensionSiteScope.SPECIFIC_DOMAINS,
            allowedDomains = listOf("youtube.com"),
            trustScore = 96,
            activeUsersCount = 2_200_000,
            permissions = listOf("activeTab", "storage"),
            scriptBody = "setInterval(function(){ var b=document.querySelector('.ytp-skip-ad-button'); if(b) b.click(); }, 1000);"
        ),
        ExtensionRecord(
            id = "ext_code_dev_helper",
            name = "GitHub & StackOverflow Dev Helper",
            description = "Tambahkan tombol salin cepat & ringkasan struktur file untuk profil Kerja.",
            author = "WBroser Store",
            version = "1.3.2",
            origin = ExtensionOrigin.WBROSER_VERIFIED,
            manifest = ManifestStandard.MV3,
            isInstalled = true,
            isEnabled = true,
            assignedWorkspaceProfile = "Kerja",
            siteScope = ExtensionSiteScope.SPECIFIC_DOMAINS,
            allowedDomains = listOf("github.com", "stackoverflow.com"),
            hasSidebarPanel = true,
            trustScore = 95,
            activeUsersCount = 410_000,
            permissions = listOf("clipboardWrite", "activeTab"),
            scriptBody = "document.querySelectorAll('pre').forEach(function(p){p.style.borderLeft='3px solid #3B82F6';});"
        )
    )

    private fun defaultUserscripts(): List<UserscriptItem> = listOf(
        UserscriptItem(
            id = "us_clean_links",
            name = "Bersihkan Parameter Pelacak Tautan",
            matchPattern = "*://*/*",
            enabled = true,
            code = "// ==UserScript==\n// @name Bersihkan UTM Links\n// @match *://*/*\ndocument.querySelectorAll('a[href*=\"utm_\"]').forEach(function(a){ try{ var u=new URL(a.href); ['utm_source','utm_medium','utm_campaign','fbclid'].forEach(function(k){u.searchParams.delete(k);}); a.href=u.toString(); }catch(e){} });"
        ),
        UserscriptItem(
            id = "us_scroll_top",
            name = "Sorot Paragraf Fokus saat Klik Ganda",
            matchPattern = "*://*/*",
            enabled = false,
            code = "// ==UserScript==\n// @name DoubleClick Highlight\n// @match *://*/*\ndocument.addEventListener('dblclick', function(e){ if(e.target && e.target.tagName==='P'){ e.target.style.background='rgba(59,130,246,0.14)'; } });"
        )
    )

    private fun defaultPrompts(): List<AiPromptTemplate> = listOf(
        AiPromptTemplate("p_ringkas", "/ringkas", "Ringkas Halaman Utama", "Ringkas halaman web ini dalam 5 poin inti Bahasa Indonesia beserta kesimpulan praktis."),
        AiPromptTemplate("p_jelaskan", "/sederhana", "Jelaskan Seperti untuk Pemula", "Ubah dan jelaskan isi teks ini dengan bahasa yang sangat sederhana, mudah dipahami pelajar."),
        AiPromptTemplate("p_kritik", "/prokontra", "Analisis Kelebihan & Kekurangan", "Identifikasi kelebihan, kekurangan, dan potensi bias dari artikel atau produk ini."),
        AiPromptTemplate("p_kuis", "/kuis", "Buat 5 Soal Latihan", "Buatkan 5 pertanyaan flashcard / kuis singkat beserta jawabannya dari materi halaman ini.")
    )

    private fun defaultPodcasts(): List<PodcastEpisode> = listOf(
        PodcastEpisode(
            id = "pod_1",
            title = "Pengantar Web Terbuka & Privasi Browser",
            showName = "WBroser Tech Radio",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
        ),
        PodcastEpisode(
            id = "pod_2",
            title = "Arsitektur Multi-Proses & Efisiensi Memori",
            showName = "Engineering Deep Dive",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3"
        )
    )
}
