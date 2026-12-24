package com.example.omniboxpro.domain

import java.util.UUID

enum class SearchHttpMethod(val label: String) {
    GET("GET"),
    POST("POST")
}

enum class SearchEncoding(val label: String, val charsetName: String) {
    UTF_8("UTF-8", "UTF-8"),
    SHIFT_JIS("Shift-JIS", "Shift_JIS"),
    WINDOWS_1252("Windows-1252", "windows-1252")
}

enum class KeywordTriggerMode(val label: String) {
    SPACE("Spasi"),
    TAB("Tab"),
    BOTH("Spasi / Tab")
}

data class OmniboxEngineProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val bangKeyword: String,
    val urlTemplate: String,
    val iconBadge: String = "G",
    val httpMethod: SearchHttpMethod = SearchHttpMethod.GET,
    val postBodyTemplate: String = "q=%s",
    val encoding: SearchEncoding = SearchEncoding.UTF_8,
    val suggestionsEnabled: Boolean = true,
    val isDefault: Boolean = false,
    val isSecondary: Boolean = false,
    val discoveredFromOpenSearch: Boolean = false
)

data class DiscoveredOpenSearch(
    val host: String,
    val title: String,
    val urlTemplate: String
)

data class PinnedDomainRule(
    val id: String = UUID.randomUUID().toString(),
    val triggerPrefix: String,
    val title: String,
    val url: String
)

data class MouseGestureRule(
    val id: String = UUID.randomUUID().toString(),
    val pattern: String, // e.g., "L", "R", "DR", "DL", "U"
    val label: String,
    val actionId: String
)

data class KeybindingEntry(
    val id: String,
    val label: String,
    val shortcut: String, // e.g., "Ctrl+K", "Ctrl+K Ctrl+S"
    val category: String,
    val actionId: String
)

data class OmniboxProSettings(
    val separateSearchBar: Boolean = false,
    val domainOnlyAutocomplete: Boolean = false,
    val disableInlineAutocomplete: Boolean = false,
    val stripProtocolDisplay: Boolean = true,
    val clickToSelectAll: Boolean = true,
    val customDomainSuffix: String = ".id",
    val shiftEnterSuffix: String = ".net",
    val showSecurityLabel: Boolean = true,
    val showSearchTermHighlight: Boolean = true,
    val maxSuggestionsLimit: Int = 8,
    val showSuggestionDescription: Boolean = true,
    val keywordTriggerMode: KeywordTriggerMode = KeywordTriggerMode.BOTH,
    val disableNetworkQueries: Boolean = true,
    val localhostHttpDefault: Boolean = true,
    val bookmarkPriorityBoost: Boolean = true,
    val frecencyScoringEnabled: Boolean = true,
    val autoHideOnScroll: Boolean = false,
    val readOnlyLockMode: Boolean = false,
    val linkHintsEnabled: Boolean = true,
    val linkHintsChars: String = "asdfjkl;",
    val viScrollingEnabled: Boolean = true,
    val mouseGestureTrailEnabled: Boolean = true,
    val mouseGestureHintEnabled: Boolean = true,
    val rockerGestureEnabled: Boolean = false,
    val edgeScrollTabSwitching: Boolean = false,
    val mouseSideBackAction: String = "back",
    val mouseSideForwardAction: String = "forward",
    val scrollAccelerationEnabled: Boolean = true,
    val tiltWheelHorizontalScroll: Boolean = true,
    val navigationLoopGuard: Boolean = true,
    val commandPaletteChaining: Boolean = false,
    val showPwaInstallIcon: Boolean = true,
    val showTranslateIcon: Boolean = true,
    val showPasswordKeyIcon: Boolean = true,
    val showPopupBlockedIcon: Boolean = true,
    val showCameraMicActivePill: Boolean = true
)

data class OmniboxProUiState(
    val settings: OmniboxProSettings = OmniboxProSettings(),
    val engines: List<OmniboxEngineProfile> = emptyList(),
    val selectedEngineId: String = "",
    val searchHistory: List<String> = emptyList(),
    val recentCommandIds: List<String> = emptyList(),
    val pinnedDomains: List<PinnedDomainRule> = emptyList(),
    val mouseGestures: List<MouseGestureRule> = emptyList(),
    val keybindings: List<KeybindingEntry> = emptyList(),
    val keybindingConflicts: List<String> = emptyList(),
    val discoveredOpenSearch: DiscoveredOpenSearch? = null,
    val quickBookmarkFloatOpen: Boolean = false,
    val separateSearchQuery: String = "",
    val blockedPopupCountOnPage: Int = 0,
    val activeCameraMicIndicator: Boolean = false,
    val pwaInstallableOnPage: Boolean = false,
    val mixedContentBlockedOnPage: Boolean = false,
    val statusBanner: String? = null
)

data class ResolvedCommandMatch(
    val id: String,
    val title: String,
    val subtitle: String,
    val actionKey: String
)

data class OmniboxSecurityBadge(
    val label: String,
    val level: SecurityBadgeLevel
)

enum class SecurityBadgeLevel {
    SECURE, WARNING_EXPIRY, INSECURE, LOCAL_FILE, INTERNAL
}
