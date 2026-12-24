package com.example.data

import android.graphics.Bitmap
import java.util.UUID

const val HOME_URL = "wbroser://home"

enum class TileLayout(val label: String, val paneCount: Int) {
    SINGLE("Tunggal", 1),
    SPLIT_2("2 Layar", 2),
    SPLIT_3("3 Layar", 3),
    SPLIT_4("4 Layar", 4)
}

enum class TabBarMode(val label: String) {
    COMPACT("Standar"),
    MULTI_ROW("Multi-Baris"),
    VERTICAL("Vertikal"),
    TREE("Pohon Hierarki")
}

enum class ReaderTheme(val label: String, val bgHex: Long, val textHex: Long, val subtleHex: Long) {
    LIGHT("Terang", 0xFFFBFBFD, 0xFF0F172A, 0xFF64748B),
    SEPIA("Sepia", 0xFFF5EFE0, 0xFF3E3122, 0xFF7B6B56),
    DARK("Gelap", 0xFF0E1422, 0xFFE2E8F0, 0xFF94A3B8)
}

enum class ReaderFont(val label: String) {
    SANS("Sans"),
    MONO("Mono")
}

enum class FaviconOverride(val label: String, val symbol: String) {
    NONE("Otomatis", ""),
    STAR("Bintang", "★"),
    WORK("Kerja", "💼"),
    BOOK("Baca", "📖"),
    CODE("Kode", "⌘"),
    BOLT("Cepat", "⚡"),
    LOCK("Aman", "🔒"),
    HEART("Favorit", "♥"),
    GLOBE("Web", "🌐")
}

enum class AutoRefreshInterval(val label: String, val seconds: Int) {
    OFF("Mati", 0),
    SEC_10("10 detik", 10),
    SEC_30("30 detik", 30),
    SEC_60("1 menit", 60),
    MIN_5("5 menit", 300)
}

enum class AutoCloseDuration(val label: String, val days: Int) {
    NEVER("Tidak pernah", 0),
    DAY_1("1 hari", 1),
    DAY_7("7 hari", 7),
    DAY_30("30 hari", 30)
}

enum class PrintOrientation(val label: String) {
    PORTRAIT("Potret"),
    LANDSCAPE("Lanskap")
}

enum class PrintMargin(val label: String, val mils: Int) {
    NONE("Tanpa Margin", 0),
    NARROW("Sempit", 250),
    NORMAL("Normal", 500),
    WIDE("Lebar", 1000)
}

data class ContainerProfile(
    val id: String,
    val name: String,
    val colorHex: Long,
    val badge: String
)

object DefaultContainers {
    val PERSONAL = ContainerProfile("personal", "Pribadi", 0xFF3B82F6L, "P")
    val WORK = ContainerProfile("work", "Kerja", 0xFF10B981L, "K")
    val SHOPPING = ContainerProfile("shopping", "Belanja", 0xFFF59E0BL, "B")
    val BANKING = ContainerProfile("banking", "Finansial", 0xFFF43F5EL, "F")
    val INCOGNITO = ContainerProfile("incognito", "Penyamaran", 0xFF8B5CF6L, "Ø")

    val all = listOf(PERSONAL, WORK, SHOPPING, BANKING, INCOGNITO)
    fun byId(id: String): ContainerProfile = all.firstOrNull { it.id == id } ?: PERSONAL
}

data class BrowserWindow(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class Workspace(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long,
    val iconKey: String = "layers",
    val sortOrder: Int = 0
)

data class TabGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long,
    val workspaceId: String,
    val parentGroupId: String? = null,
    val isCollapsed: Boolean = false,
    val sortOrder: Int = 0
)

data class TabItem(
    val id: String = UUID.randomUUID().toString(),
    val windowId: String,
    val workspaceId: String,
    val groupId: String? = null,
    val stackId: String? = null,
    val parentTabId: String? = null,
    val containerId: String = DefaultContainers.PERSONAL.id,
    val url: String = HOME_URL,
    val title: String = "Tab Baru",
    val customTitle: String? = null,
    val colorHex: Long? = null,
    val faviconOverride: FaviconOverride = FaviconOverride.NONE,
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val isIncognito: Boolean = false,
    val isHibernated: Boolean = false,
    val isMuted: Boolean = false,
    val isPlayingAudio: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val textZoomPercent: Int = 100,
    val pageZoomPercent: Int = 100,
    val autoRefreshSeconds: Int = 0,
    val readerDetected: Boolean = false,
    val sortOrder: Int = 0,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
) {
    val displayTitle: String
        get() = customTitle?.takeIf { it.isNotBlank() } ?: title.ifBlank {
            if (url == HOME_URL) "Tab Baru" else url.substringAfter("://").substringBefore("/")
        }
}

data class TabHistoryNode(
    val index: Int,
    val title: String,
    val url: String,
    val isCurrent: Boolean
)

data class RecentlyClosedTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val workspaceId: String,
    val isIncognito: Boolean = false,
    val closedAt: Long = System.currentTimeMillis()
)

data class ClosedWindowSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val windowName: String,
    val tabUrls: List<Pair<String, String>>,
    val closedAt: Long = System.currentTimeMillis()
)

data class SearchEngine(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val keyword: String,
    val urlTemplate: String,
    val isDefault: Boolean = false
)

data class BookmarkItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val folder: String = "Umum",
    val createdAt: Long = System.currentTimeMillis()
)

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class SavedSession(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tabsJson: String,
    val tabCount: Int,
    val isAutoBackup: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

data class SendToSelfItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val deviceLabel: String = "Perangkat Ini",
    val createdAt: Long = System.currentTimeMillis()
)

data class SiteRule(
    val host: String,
    val isMuted: Boolean = false,
    val zoomPercent: Int = 100
)

data class ReaderArticle(
    val title: String,
    val byline: String = "",
    val siteName: String = "",
    val readMinutes: Int = 1,
    val blocks: List<ReaderBlock>
)

sealed class ReaderBlock {
    data class Heading(val text: String, val level: Int) : ReaderBlock()
    data class Paragraph(val text: String) : ReaderBlock()
    data class Quote(val text: String) : ReaderBlock()
}

data class FindState(
    val isVisible: Boolean = false,
    val query: String = "",
    val useRegex: Boolean = false,
    val caseSensitive: Boolean = false,
    val currentMatch: Int = 0,
    val totalMatches: Int = 0,
    val scrollbarMarkers: List<Float> = emptyList(),
    val regexError: String? = null
)

data class ReaderSettings(
    val theme: ReaderTheme = ReaderTheme.DARK,
    val font: ReaderFont = ReaderFont.SANS,
    val fontSizeSp: Int = 17,
    val lineHeightMultiplier: Float = 1.6f,
    val horizontalPaddingDp: Int = 20,
    val autoDetectEnabled: Boolean = true
)

data class PrintSettings(
    val orientation: PrintOrientation = PrintOrientation.PORTRAIT,
    val margin: PrintMargin = PrintMargin.NORMAL,
    val includeHeaderFooter: Boolean = false
)

data class BrowserSettings(
    val showFullUrl: Boolean = false,
    val smoothScrolling: Boolean = true,
    val spatialNavigation: Boolean = false,
    val caretBrowsing: Boolean = false,
    val edgeSwipeEnabled: Boolean = true,
    val alwaysOnTop: Boolean = false,
    val tabBarMode: TabBarMode = TabBarMode.COMPACT,
    val autoCloseDuration: AutoCloseDuration = AutoCloseDuration.NEVER,
    val externalLinkWorkspaceId: String? = null,
    val darkThemeOverride: Boolean? = null,
    val readerSettings: ReaderSettings = ReaderSettings(),
    val printSettings: PrintSettings = PrintSettings()
)

data class LinkPreviewState(
    val url: String,
    val title: String = "Memuat pratinjau...",
    val host: String = ""
)

data class MiniBrowserState(
    val url: String,
    val title: String = "Jendela Mini",
    val isLoading: Boolean = true
)

data class OmniboxSuggestion(
    val key: String,
    val type: SuggestionType,
    val title: String,
    val subtitle: String,
    val actionValue: String
)

enum class SuggestionType {
    CALC,
    CONVERTER,
    AI_SEARCH,
    OPEN_TAB,
    BOOKMARK,
    HISTORY,
    SEARCH_ENGINE,
    SEARCH_QUERY
}

data class TabRuntimeInfo(
    val thumbnail: Bitmap? = null
)

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data object TabSwitcher : ActiveSheet
    data object BrowserMenu : ActiveSheet
    data class FeatureHub(val initialCategory: String = "Semua") : ActiveSheet
    data object CommandPalette : ActiveSheet
    data object BookmarksHistory : ActiveSheet
    data object Workspaces : ActiveSheet
    data object Windows : ActiveSheet
    data object Sessions : ActiveSheet
    data object SearchEngines : ActiveSheet
    data object OpenMultipleUrls : ActiveSheet
    data object SendToSelf : ActiveSheet
    data object QrCode : ActiveSheet
    data object SaveExport : ActiveSheet
    data object PrintPreview : ActiveSheet
    data object Settings : ActiveSheet
    data object RecentlyClosed : ActiveSheet
    data class TabHistory(val isForward: Boolean) : ActiveSheet
    data class EditTab(val tabId: String) : ActiveSheet
    data class CreateGroup(val parentGroupId: String? = null) : ActiveSheet
    data object ReaderTypography : ActiveSheet
    data object PrivacyShield : ActiveSheet
    data object PrivacyVault : ActiveSheet
    data object Performance : ActiveSheet
    data object Customization : ActiveSheet
    data class LibraryHub(val initialTab: Int = 0) : ActiveSheet
    data class ExtensionsHub(val initialTab: Int = 0) : ActiveSheet
    data class MediaHub(val initialTab: Int = 0) : ActiveSheet
    data class DevToolsHub(val initialTab: Int = 0) : ActiveSheet
    data class ProductivityHub(val initialTab: Int = 0) : ActiveSheet
    data class ExperimentalHub(val initialTab: Int = 0) : ActiveSheet
    data class NetworkHub(val initialTab: Int = 0) : ActiveSheet
    data class FileSystemHub(val initialTab: Int = 0) : ActiveSheet
    data class RenderHub(val initialTab: Int = 0) : ActiveSheet
    data class WebStandardsHub(val initialTab: Int = 0) : ActiveSheet
    data class PowerTabHub(val initialTab: Int = 0) : ActiveSheet
    data class DataPrivacyHub(val initialTab: Int = 0) : ActiveSheet
    data class SecurityHardeningHub(val initialTab: Int = 0) : ActiveSheet
    data class DocStudioHub(val initialTab: Int = 0) : ActiveSheet
    data class OmniboxProHub(val initialTab: Int = 0) : ActiveSheet
    data class EnterpriseHub(val initialTab: Int = 0) : ActiveSheet
    data class DownloadProHub(val initialTab: Int = 0) : ActiveSheet
    data class VaultProHub(val initialTab: Int = 0) : ActiveSheet
    data class A11yProHub(val initialTab: Int = 0) : ActiveSheet
    data class MobileProHub(val initialTab: Int = 0) : ActiveSheet
    data class CommProHub(val initialTab: Int = 0) : ActiveSheet
    data class KernelProHub(val initialTab: Int = 0) : ActiveSheet
    data class MediaProHub(val initialTab: Int = 0) : ActiveSheet
    data class GpuProHub(val initialTab: Int = 0) : ActiveSheet
    data class ScriptProHub(val initialTab: Int = 0) : ActiveSheet
    data object AiSidebar : ActiveSheet
}
