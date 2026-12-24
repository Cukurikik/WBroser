package com.example.extensions.domain

import java.util.UUID

enum class ExtensionOrigin(val label: String) {
    WBROSER_VERIFIED("WBroser Store"),
    CHROME_WEB_STORE("Chrome Web Store"),
    FIREFOX_ADDONS("Firefox Add-ons"),
    LOCAL_SIDELOAD("Sideload Lokal")
}

enum class ManifestStandard(val label: String) {
    MV2("Manifest V2"),
    MV3("Manifest V3")
}

enum class ExtensionSiteScope(val label: String) {
    ALL_SITES("Semua Situs"),
    ON_CLICK("Saat Diklik"),
    SPECIFIC_DOMAINS("Domain Tertentu")
}

enum class ExtensionConflictKind(val label: String) {
    AD_BLOCKER("Pemblokir Iklan"),
    DARK_MODE("Tema Gelap Web"),
    PROXY_ROUTING("Pengubah Jaringan/Proxy"),
    USER_AGENT("Pengubah Identitas")
}

data class ExtensionRecord(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val author: String = "WBroser Verified",
    val version: String = "1.0.0",
    val previousVersion: String? = null,
    val origin: ExtensionOrigin = ExtensionOrigin.WBROSER_VERIFIED,
    val manifest: ManifestStandard = ManifestStandard.MV3,
    val conflictKind: ExtensionConflictKind? = null,
    val isInstalled: Boolean = true,
    val isEnabled: Boolean = true,
    val allowInIncognito: Boolean = false,
    val siteScope: ExtensionSiteScope = ExtensionSiteScope.ALL_SITES,
    val allowedDomains: List<String> = emptyList(),
    val assignedWorkspaceProfile: String = "Semua",
    val autoUpdate: Boolean = true,
    val versionPinned: Boolean = false,
    val shortcutKey: String = "",
    val hasSidebarPanel: Boolean = false,
    val contextMenuGrouped: Boolean = true,
    val autoSleepWhenInactive: Boolean = true,
    val nativeMessagingAllowed: Boolean = false,
    val crashIsolated: Boolean = true,
    val sandboxTrialMode: Boolean = false,
    val trustScore: Int = 95,
    val activeUsersCount: Int = 120_000,
    val cpuQuotaPercent: Int = 12,
    val ramEstimateMb: Int = 18,
    val permissions: List<String> = listOf("activeTab", "storage"),
    val blockedTelemetryCount: Int = 0,
    val scriptBody: String = "",
    val previousScriptBody: String = ""
)

data class ExtensionConflictWarning(
    val kind: ExtensionConflictKind,
    val extensionNames: List<String>,
    val recommendation: String
)

data class ExtensionConsoleLog(
    val id: String = UUID.randomUUID().toString(),
    val extensionName: String,
    val level: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class UserscriptItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val matchPattern: String = "*://*/*",
    val enabled: Boolean = true,
    val code: String,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class AiModelTier(val label: String, val modelId: String) {
    HYDROGEN_BALANCED("Gemini 4 Hydrogen (Seimbang)", "gemini-4-hydrogen"),
    FLASH_LITE_FAST("Gemini 3.5 Flash-Lite (Cepat)", "gemini-3.5-flash-lite"),
    CUSTOM_BYOK("Custom API (BYOK)", "custom"),
    LOCAL_OLLAMA("Lokal On-Device / Ollama", "llama3.2")
}

enum class AiProviderType(val label: String) {
    FIREBASE_AI("Firebase AI Logic (Default)"),
    OPENAI_COMPAT("OpenAI / Kompatibel"),
    ANTHROPIC_COMPAT("Anthropic Claude"),
    LOCAL_OLLAMA("Ollama / WebGPU Lokal")
}

data class AiPromptTemplate(
    val id: String = UUID.randomUUID().toString(),
    val slashTrigger: String,
    val title: String,
    val promptBody: String
)

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" | "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val redactedPiiCount: Int = 0
)

data class AiFlashcard(
    val question: String,
    val answer: String
)

data class AiSettings(
    val zeroAiMode: Boolean = false,
    val modelTier: AiModelTier = AiModelTier.HYDROGEN_BALANCED,
    val providerType: AiProviderType = AiProviderType.FIREBASE_AI,
    val customApiEndpoint: String = "http://localhost:11434/api/generate",
    val customApiKey: String = "",
    val customModelName: String = "gpt-4o-mini",
    val piiRedactorEnabled: Boolean = true,
    val encryptChatHistory: Boolean = true,
    val autoShortenTabTitles: Boolean = false,
    val distractionBlockerEnabled: Boolean = false,
    val distractionDomains: Set<String> = setOf("tiktok.com", "instagram.com", "youtube.com"),
    val cookieConsentAutoNegotiate: Boolean = false,
    val autoScrollWpm: Int = 220
)

enum class NativePluginTool(val title: String, val subtitle: String, val category: String) {
    PDF_EDITOR("Editor & Penanda PDF", "Buka PDF lokal, sorot & tanda tangan kanvas", "Dokumen"),
    EPUB_READER("Pembaca EPUB & E-Book", "Baca file .epub/.txt dengan daftar bab", "Dokumen"),
    MARKDOWN_VIEWER("Penampil Markdown (.md)", "Render tabel, heading & blok kode rapi", "Dokumen"),
    JSON_XML_TREE("Formatter JSON & XML", "Pohon terstruktur lipat-buka untuk API", "Developer"),
    CSV_TABLE_VIEWER("Penampil Tabel CSV/TSV", "Kisi spreadsheet bisa dicari & diurutkan", "Data"),
    IMAGE_EXIF_TOOLS("Penampil Gambar & EXIF", "Putar, balik & inspeksi metadata EXIF", "Media"),
    COLOR_PICKER("Pemilih Warna (Eyedropper)", "Ambil kode HEX, RGB, HSL dari tab aktif", "Desain"),
    UNIT_CALC_SCRATCHPAD("Kalkulator & Scratchpad", "Kalkulator ilmiah, konverter & catatan cepat", "Utilitas"),
    DICTIONARY_THESAURUS("Kamus & Tesaurus", "Definisi kata & sinonim instan", "Bahasa"),
    SCREENSHOT_ANNOTATION("Tangkapan Layar & Anotasi", "Coret panah, teks & blur di cuplikan tab", "Media"),
    SCREEN_RECORDER("Perekam Bingkai Tab", "Tangkap rangkaian bingkai sesi tab aktif", "Media"),
    SPEED_TEST("Tes Kecepatan Jaringan", "Ukur ping, kecepatan unduh & stabilitas", "Jaringan"),
    QR_SCANNER("Pemindai Kode QR", "Pindai QR dari gambar untuk buka tautan", "Utilitas"),
    PASSWORD_HEALTH("Audit Kesehatan Sandi", "Skor kekuatan & deteksi sandi ganda Vault", "Keamanan"),
    ARCHIVE_EXTRACTOR("Ekstraktor Arsip (.zip)", "Ekstrak isi file .zip ke folder Unduhan", "Utilitas"),
    PODCAST_PLAYER("Pemutar Podcast Latar", "Putar audio podcast sambil menjelajah", "Media"),
    WORLD_CLOCK_POMODORO("Jam Dunia & Pomodoro", "Zona waktu global, stopwatch & pengatur waktu", "Produktivitas"),
    WEATHER_WIDGET("Widget Cuaca Lokal", "Prakiraan suhu & curah hujan real-time", "Utilitas"),
    WEB3_WALLET_IPFS("Dompet Web3 & IPFS/.eth", "Dompet non-kustodial terisolasi & gerbang ipfs://", "Web3")
}

data class PodcastEpisode(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val showName: String,
    val audioUrl: String
)

data class WeatherSnapshot(
    val location: String,
    val tempC: Double,
    val windKmh: Double,
    val conditionLabel: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class SpeedTestResult(
    val pingMs: Long,
    val downloadMbps: Double,
    val uploadMbpsEstimate: Double
)

data class Web3WalletState(
    val enabled: Boolean = false,
    val ipfsGatewayEnabled: Boolean = true,
    val ensDotEthEnabled: Boolean = true,
    val address: String = "",
    val networkLabel: String = "Ethereum Sepolia (Sandbox Non-Kustodial)",
    val seedHint: String = ""
)

data class EpubBookData(
    val title: String,
    val chapters: List<Pair<String, String>>
)
