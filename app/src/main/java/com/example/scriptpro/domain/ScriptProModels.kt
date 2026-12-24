package com.example.scriptpro.domain

enum class RunAtTiming(val value: String, val label: String) {
    DOCUMENT_START("document-start", "Start"),
    DOCUMENT_BODY("document-body", "Body"),
    DOCUMENT_END("document-end", "End"),
    DOCUMENT_IDLE("document-idle", "Idle")
}

enum class StyleScopeMode(val label: String) {
    DOMAIN("Domain"),
    PREFIX("Awalan URL"),
    REGEX("Regex")
}

enum class HeaderRuleAction(val label: String) {
    SET("Ubah/Tambah"),
    REMOVE("Hapus")
}

enum class MacroActionType(val label: String) {
    CLICK("Klik"),
    TYPE("Ketik"),
    SCROLL("Gulir"),
    WAIT("Tunggu"),
    IF_EXISTS("Jika Ada")
}

enum class TabFormatMode(val label: String) {
    MARKDOWN("Markdown"),
    HTML("HTML"),
    ORG("Org-mode"),
    BBCODE("BBCode"),
    WIKI("Wiki")
}

data class UserscriptItem(
    val id: String,
    val name: String,
    val namespace: String = "local",
    val version: String = "1.0.0",
    val description: String = "",
    val matches: List<String> = listOf("*://*/*"),
    val excludes: List<String> = emptyList(),
    val connectHosts: List<String> = emptyList(),
    val runAt: RunAtTiming = RunAtTiming.DOCUMENT_END,
    val requireUrls: List<String> = emptyList(),
    val updateUrl: String = "",
    val source: String,
    val enabled: Boolean = true,
    val isolatedWorld: Boolean = true,
    val consolePrefix: Boolean = true,
    val disabledTabIds: Set<String> = emptySet(),
    val gmStorage: Map<String, String> = emptyMap(),
    val sha256Hex: String = "",
    val sriExpected: String = "",
    val lastUpdateStatus: String = ""
)

data class UserstyleItem(
    val id: String,
    val name: String,
    val scopePattern: String,
    val scopeMode: StyleScopeMode = StyleScopeMode.DOMAIN,
    val css: String,
    val variables: Map<String, String> = emptyMap(),
    val enabled: Boolean = true,
    val overrideImportant: Boolean = true
)

data class ElementHideRule(
    val id: String,
    val domain: String,
    val selector: String,
    val enabled: Boolean = true,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class RedirectRule(
    val id: String,
    val name: String,
    val regexPattern: String,
    val replacement: String,
    val enabled: Boolean = true
)

data class HeaderRule(
    val id: String,
    val domain: String,
    val headerName: String,
    val headerValue: String,
    val action: HeaderRuleAction = HeaderRuleAction.SET,
    val enabled: Boolean = true
)

data class CookieAutoRule(
    val id: String,
    val domain: String,
    val keepNamesCsv: String,
    val enabled: Boolean = true
)

data class MacroStep(
    val id: String,
    val action: MacroActionType,
    val selector: String = "",
    val value: String = "",
    val delayMs: Int = 250
)

data class MacroItem(
    val id: String,
    val name: String,
    val steps: List<MacroStep>,
    val speedMultiplier: Float = 1.0f,
    val loopCount: Int = 1,
    val enabled: Boolean = true
)

data class ExtensionGroupProfile(
    val id: String,
    val name: String,
    val description: String,
    val active: Boolean = false
)

data class ScriptLogEntry(
    val timestampMs: Long,
    val source: String,
    val level: String,
    val message: String
)

data class ScriptProSettings(
    val safeModeDisableAll: Boolean = false,
    val disabledInPrivateDefault: Boolean = true,
    val pauseOnBatterySaver: Boolean = true,
    val developerMode: Boolean = false,
    val webAccessibleGuard: Boolean = true,
    val encryptStorageOption: Boolean = false,
    val autoRefreshPauseOnInput: Boolean = true,
    val dynamicRuleLimitOverride: Int = 30000,
    val executionTimeLimitMs: Int = 3000,
    val autoDisableUnusedDays: Int = 60,
    val storeMirrorUrl: String = "",
    val blocklistPatterns: List<String> = listOf(
        "chrome://*",
        "wbroser://*",
        "*://*.bank*/*",
        "*://accounts.google.com/*"
    )
)

data class ScriptValidationResult(
    val valid: Boolean,
    val errors: List<String>,
    val warnings: List<String>,
    val parsedName: String,
    val parsedVersion: String,
    val matches: List<String>,
    val sha256Hex: String
)

data class LocalPackageReport(
    val fileName: String,
    val manifestName: String,
    val manifestVersion: String,
    val permissions: List<String>,
    val files: List<String>,
    val rawManifestJson: String,
    val sha256Hex: String,
    val traversalBlocked: Boolean
)

data class ScriptProUiState(
    val settings: ScriptProSettings = ScriptProSettings(),
    val userscripts: List<UserscriptItem> = emptyList(),
    val userstyles: List<UserstyleItem> = emptyList(),
    val elementHideRules: List<ElementHideRule> = emptyList(),
    val undoHideStack: List<ElementHideRule> = emptyList(),
    val redirectRules: List<RedirectRule> = emptyList(),
    val headerRules: List<HeaderRule> = emptyList(),
    val cookieRules: List<CookieAutoRule> = emptyList(),
    val macros: List<MacroItem> = emptyList(),
    val profiles: List<ExtensionGroupProfile> = emptyList(),
    val logs: List<ScriptLogEntry> = emptyList(),
    val lastValidation: ScriptValidationResult? = null,
    val lastPackageReport: LocalPackageReport? = null,
    val lastScrapedOutput: String = "",
    val lastFormattedTabText: String = "",
    val statusMessage: String = ""
)

val DEFAULT_SAMPLE_USERSCRIPT = """// ==UserScript==
// @name         Pembersih Tampilan Artikel
// @namespace    wbroser.local
// @version      1.0.0
// @description  Menyederhanakan jarak baca dan menandai tautan eksternal
// @match        *://*/*
// @run-at       document-end
// ==/UserScript==

GM_addStyle("article { line-height: 1.7; }");
console.log("Skrip baca aktif pada " + location.hostname);"""

val DEFAULT_SAMPLE_USERSTYLE = """/* @var accent #1F4BFF */
a:hover {
  text-decoration-color: var(--accent);
}
::selection {
  background: rgba(31, 75, 255, 0.16);
}"""
