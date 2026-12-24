package com.example.browser

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiSearchService
import com.example.ai.AiSearchState
import com.example.data.ActiveSheet
import com.example.data.AutoCloseDuration
import com.example.data.BookmarkItem
import com.example.data.BrowserRepository
import com.example.data.BrowserSettings
import com.example.data.BrowserWindow
import com.example.data.ClosedWindowSnapshot
import com.example.data.DefaultContainers
import com.example.data.FaviconOverride
import com.example.data.FindState
import com.example.data.HOME_URL
import com.example.data.HistoryEntry
import com.example.data.LinkPreviewState
import com.example.data.MiniBrowserState
import com.example.data.OmniboxSuggestion
import com.example.data.PrintSettings
import com.example.data.ReaderArticle
import com.example.data.ReaderBlock
import com.example.data.ReaderSettings
import com.example.data.RecentlyClosedTab
import com.example.data.SavedSession
import com.example.data.SearchEngine
import com.example.data.SendToSelfItem
import com.example.data.SiteRule
import com.example.data.SuggestionType
import com.example.data.TabBarMode
import com.example.data.TabGroup
import com.example.data.TabItem
import com.example.data.TileLayout
import com.example.data.Workspace
import com.example.tabs.domain.CloseFocusRedirect
import com.example.tabs.domain.ClosedGroupBackup
import com.example.tabs.domain.DoubleClickTabAction
import com.example.tabs.domain.NewTabPlacement
import com.example.tabs.domain.PowerTabEngine
import com.example.tabs.domain.PowerTabSettings
import com.example.tabs.domain.TabSortCriterion
import com.example.tabs.domain.TabUndoMoveRecord
import com.example.util.SmartOmniboxEngine
import com.example.util.WebPageScripts
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = BrowserRepository(application)
    private val aiSearch = AiSearchService()
    private val _uiState = MutableStateFlow(BrowserUiState(settings = repo.loadSettings()))
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var autoRefreshJob: Job? = null
    private var autoBackupJob: Job? = null
    private var aiJob: Job? = null
    var nicknameUrlResolver: ((String) -> String?)? = null
    var onQuickNoteCommand: ((String) -> Unit)? = null
    var onQuickTodoCommand: ((String) -> Unit)? = null
    var powerSettingsProvider: () -> PowerTabSettings = { PowerTabSettings() }
    var onTabOpenedBackgroundCallback: ((String) -> Unit)? = null
    var onTabViewedCallback: ((String) -> Unit)? = null
    var onTabLoadCompleteCallback: ((String, Boolean) -> Unit)? = null
    var onTabMovedUndoCallback: ((TabUndoMoveRecord) -> Unit)? = null
    var onGroupClosedUndoCallback: ((ClosedGroupBackup) -> Unit)? = null
    var onConfirmPinnedCloseCallback: ((TabItem) -> Unit)? = null
    var onDomainLastTabClosedCallback: ((String) -> Unit)? = null
    private val perTabRefreshJobs = HashMap<String, Job>()

    val webViewPool: WebViewPool = WebViewPool(
        context = application,
        callbacks = WebViewCallbacks(
            onTitleChanged = { tabId, title -> updateTabField(tabId) { it.copy(title = title) } },
            onUrlChanged = { tabId, url, canBack, canForward ->
                updateTabField(tabId) {
                    it.copy(url = url, canGoBack = canBack, canGoForward = canForward, isLoading = true)
                }
            },
            onProgressChanged = { tabId, progress ->
                updateTabField(tabId) { it.copy(progress = progress, isLoading = progress < 100) }
            },
            onPageFinished = { tabId, url, title, canBack, canForward ->
                val tab = _uiState.value.allTabs.firstOrNull { it.id == tabId }
                updateTabField(tabId, persist = true) {
                    it.copy(
                        url = url,
                        title = title,
                        canGoBack = canBack,
                        canGoForward = canForward,
                        isLoading = false,
                        progress = 100,
                        lastActiveAt = System.currentTimeMillis()
                    )
                }
                if (tab != null && !tab.isIncognito && url.startsWith("http") && webViewPool.shouldRecordHistoryUrl(url)) {
                    viewModelScope.launch {
                        repo.addHistory(HistoryEntry(title = title, url = url))
                    }
                }
                val isBg = tabId != _uiState.value.activeTabId
                if (url.startsWith("http")) onTabLoadCompleteCallback?.invoke(tabId, isBg)
                applySiteZoomIfPresent(tabId, url)
            },
            onOpenLinkNewTab = { url, background, parentTabId ->
                createTab(url = url, switchTo = !background, parentTabId = parentTabId)
            },
            onOpenLinkPreview = { url ->
                _uiState.update {
                    it.copy(
                        linkPreview = LinkPreviewState(
                            url = url,
                            title = SmartOmniboxEngine.extractHost(url),
                            host = SmartOmniboxEngine.extractHost(url)
                        )
                    )
                }
            },
            onReaderDetected = { tabId, detected ->
                updateTabField(tabId) { it.copy(readerDetected = detected) }
            },
            onAudioPlayingChanged = { tabId, playing ->
                updateTabField(tabId) { it.copy(isPlayingAudio = playing) }
            },
            onThumbnailCaptured = { tabId, bmp ->
                _uiState.update { it.copy(thumbnails = it.thumbnails + (tabId to bmp)) }
            },
            isTabLocked = { tabId ->
                _uiState.value.allTabs.firstOrNull { it.id == tabId }?.isLocked == true
            },
            shouldMuteHost = { host ->
                _uiState.value.siteRules[host.lowercase()]?.isMuted == true
            }
        )
    )

    init {
        initializeBrowser()
        observeDatabase()
        startAutoBackupLoop()
    }

    private fun initializeBrowser() {
        viewModelScope.launch {
            val unclean = repo.wasUncleanShutdown()
            repo.markSessionRunning(true)

            if (!repo.isSeeded()) {
                val mainWin = BrowserWindow(id = "win_main", name = "Jendela Utama")
                val wsGeneral = Workspace(id = "ws_general", name = "Umum", colorHex = 0xFF3B82F6L, sortOrder = 0)
                val wsWork = Workspace(id = "ws_work", name = "Kerja", colorHex = 0xFF10B981L, sortOrder = 1)
                val wsResearch = Workspace(id = "ws_research", name = "Riset", colorHex = 0xFF8B5CF6L, sortOrder = 2)
                repo.upsertWindow(mainWin)
                listOf(wsGeneral, wsWork, wsResearch).forEach { repo.upsertWorkspace(it) }

                listOf(
                    SearchEngine("se_google", "Google", "g", "https://www.google.com/search?q=%s", true),
                    SearchEngine("se_ddg", "DuckDuckGo", "ddg", "https://duckduckgo.com/?q=%s", false),
                    SearchEngine("se_yt", "YouTube", "yt", "https://www.youtube.com/results?search_query=%s", false),
                    SearchEngine("se_wiki", "Wikipedia", "w", "https://id.wikipedia.org/wiki/Special:Search?search=%s", false),
                    SearchEngine("se_gh", "GitHub", "gh", "https://github.com/search?q=%s", false)
                ).forEach { repo.upsertSearchEngine(it) }

                listOf(
                    BookmarkItem(title = "Wikipedia Indonesia", url = "https://id.wikipedia.org", folder = "Referensi"),
                    BookmarkItem(title = "GitHub", url = "https://github.com", folder = "Pengembangan"),
                    BookmarkItem(title = "MDN Web Docs", url = "https://developer.mozilla.org", folder = "Pengembangan"),
                    BookmarkItem(title = "Hacker News", url = "https://news.ycombinator.com", folder = "Berita")
                ).forEach { repo.upsertBookmark(it) }

                val homeTab = TabItem(
                    windowId = mainWin.id,
                    workspaceId = wsGeneral.id,
                    url = HOME_URL,
                    title = "Tab Baru",
                    sortOrder = 0
                )
                repo.upsertTab(homeTab)
                repo.markSeeded()
            } else {
                val existingTabs = repo.getTabsSnapshot()
                if (existingTabs.isEmpty()) {
                    repo.upsertTab(
                        TabItem(windowId = "win_main", workspaceId = "ws_general", url = HOME_URL, title = "Tab Baru")
                    )
                } else {
                    autoCloseExpiredTabs(existingTabs)
                    if (unclean && existingTabs.any { it.url != HOME_URL }) {
                        _uiState.update {
                            it.copy(
                                showRecoveryPrompt = true,
                                recoveryTabs = existingTabs.filter { t -> !t.isIncognito && t.url != HOME_URL }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            combine(
                repo.windows,
                repo.workspaces,
                repo.groups,
                repo.tabs,
                repo.recentlyClosed
            ) { windows, workspaces, groups, tabs, closed ->
                val cur = _uiState.value
                val winId = cur.activeWindowId.takeIf { id -> windows.any { it.id == id } }
                    ?: windows.firstOrNull()?.id.orEmpty()
                val wsId = cur.activeWorkspaceId.takeIf { id -> workspaces.any { it.id == id } }
                    ?: workspaces.firstOrNull()?.id.orEmpty()
                val wsTabs = tabs.filter { it.windowId == winId && it.workspaceId == wsId }
                val activeId = cur.activeTabId.takeIf { id -> wsTabs.any { it.id == id } }
                    ?: wsTabs.firstOrNull()?.id
                    ?: tabs.firstOrNull()?.id.orEmpty()
                val tiles = cur.tileTabIds.filter { id -> tabs.any { it.id == id } }.ifEmpty {
                    listOfNotNull(activeId.takeIf { it.isNotBlank() })
                }
                cur.copy(
                    isReady = windows.isNotEmpty() && workspaces.isNotEmpty(),
                    windows = windows,
                    activeWindowId = winId,
                    workspaces = workspaces,
                    activeWorkspaceId = wsId,
                    groups = groups,
                    allTabs = tabs,
                    activeTabId = activeId,
                    tileTabIds = tiles
                )
            }.collect { next -> _uiState.value = next }
        }

        viewModelScope.launch {
            combine(
                repo.searchEngines,
                repo.bookmarks,
                repo.history,
                repo.savedSessions,
                repo.sendToSelf
            ) { engines, bookmarks, history, sessions, inbox ->
                _uiState.update {
                    it.copy(
                        searchEngines = engines,
                        bookmarks = bookmarks,
                        history = history,
                        savedSessions = sessions,
                        sendToSelfItems = inbox
                    )
                }
            }.collect {}
        }

        viewModelScope.launch {
            repo.siteRules.collect { list ->
                _uiState.update { it.copy(siteRules = list.associateBy { r -> r.host }) }
            }
        }
    }

    private fun startAutoBackupLoop() {
        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch {
            while (true) {
                delay(120_000L)
                val tabs = _uiState.value.allTabs
                if (tabs.any { !it.isIncognito && it.url != HOME_URL }) {
                    repo.saveSession("Cadangan Otomatis", tabs, isAutoBackup = true)
                }
            }
        }
    }

    private suspend fun autoCloseExpiredTabs(tabs: List<TabItem>) {
        val duration = _uiState.value.settings.autoCloseDuration
        if (duration == AutoCloseDuration.NEVER) return
        val cutoff = System.currentTimeMillis() - duration.days * 86_400_000L
        val toClose = tabs.filter { !it.isPinned && !it.isLocked && it.lastActiveAt < cutoff && tabs.size > 1 }
        if (toClose.isNotEmpty()) {
            repo.deleteTabs(toClose.map { it.id })
        }
    }

    private fun updateTabField(
        tabId: String,
        persist: Boolean = false,
        transform: (TabItem) -> TabItem
    ) {
        var updated: TabItem? = null
        _uiState.update { state ->
            state.copy(
                allTabs = state.allTabs.map {
                    if (it.id == tabId) {
                        val next = transform(it)
                        updated = next
                        next
                    } else it
                }
            )
        }
        if (persist && updated != null) {
            viewModelScope.launch { repo.upsertTab(updated!!) }
        }
    }

    private fun applySiteZoomIfPresent(tabId: String, url: String) {
        val host = SmartOmniboxEngine.extractHost(url)
        val rule = _uiState.value.siteRules[host] ?: return
        if (rule.zoomPercent != 100) {
            webViewPool.setPageZoom(tabId, rule.zoomPercent)
            updateTabField(tabId, persist = true) { it.copy(pageZoomPercent = rule.zoomPercent) }
        }
    }

    // ---- Navigation & Omnibox ----

    fun setOmniboxFocused(focused: Boolean) {
        val currentUrl = _uiState.value.activeTab?.url.orEmpty()
        _uiState.update {
            it.copy(
                isOmniboxFocused = focused,
                omniboxQuery = if (focused) {
                    if (currentUrl == HOME_URL) "" else currentUrl
                } else ""
            )
        }
    }

    fun updateOmniboxQuery(query: String) {
        _uiState.update { it.copy(omniboxQuery = query) }
    }

    fun submitOmnibox(raw: String, forceSearch: Boolean = false) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val tab = _uiState.value.activeTab
        val engines = _uiState.value.searchEngines

        // Internal browser://flags / wbroser://flags page
        if (trimmed.equals("browser://flags", true) || trimmed.equals("wbroser://flags", true) || trimmed.equals("chrome://flags", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.DevToolsHub(5)) }
            return
        }
        if (trimmed.equals("wbroser://files", true) || trimmed.equals("file://", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.FileSystemHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://render", true) || trimmed.equals("wbroser://fonts", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.RenderHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://standards", true) || trimmed.equals("wbroser://webstd", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.WebStandardsHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://tabs", true) || trimmed.equals("wbroser://matrix", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.PowerTabHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://newtab", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "") }
            createTab()
            return
        }
        if (trimmed.equals("wbroser://incognito", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "") }
            createTab(isIncognito = true)
            return
        }
        if (trimmed.equals("wbroser://cookies", true) || trimmed.equals("wbroser://dataprivacy", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.DataPrivacyHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://security", true) || trimmed.equals("wbroser://sandbox", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.SecurityHardeningHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://pdf", true) || trimmed.equals("wbroser://docs", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.DocStudioHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://print", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.DocStudioHub(1)) }
            return
        }
        if (trimmed.equals("wbroser://omnibox", true) || trimmed.equals("wbroser://search", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.OmniboxProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://keybindings", true) || trimmed.equals("wbroser://gestures", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.OmniboxProHub(2)) }
            return
        }
        if (trimmed.equals("browser://policy", true) || trimmed.equals("wbroser://policy", true) ||
            trimmed.equals("chrome://policy", true) || trimmed.equals("wbroser://enterprise", true)
        ) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.EnterpriseHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://downloads-pro", true) || trimmed.equals("browser://downloads-pro", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.DownloadProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://vault", true) || trimmed.equals("browser://passwords", true) || trimmed.equals("wbroser://passwords", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.VaultProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://a11y", true) || trimmed.equals("browser://accessibility", true) || trimmed.equals("wbroser://accessibility", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.A11yProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://mobile", true) || trimmed.equals("browser://mobile", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.MobileProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://mail", true) || trimmed.equals("browser://mail", true) || trimmed.equals("wbroser://comm", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.CommProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://calendar", true) || trimmed.equals("browser://calendar", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.CommProHub(1)) }
            return
        }
        if (trimmed.equals("wbroser://rss", true) || trimmed.equals("browser://rss", true) || trimmed.equals("wbroser://feeds", true)) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.CommProHub(2)) }
            return
        }
        if (trimmed.equals("wbroser://internals", true) || trimmed.equals("browser://internals", true) ||
            trimmed.equals("wbroser://kernel", true) || trimmed.equals("wbroser://memory", true)
        ) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.KernelProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://media-internals", true) || trimmed.equals("browser://media-internals", true) ||
            trimmed.equals("wbroser://media", true) || trimmed.equals("wbroser://dsp", true)
        ) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.MediaProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://gpu", true) || trimmed.equals("browser://gpu", true) ||
            trimmed.equals("wbroser://webgl", true) || trimmed.equals("wbroser://webgpu", true)
        ) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.GpuProHub(0)) }
            return
        }
        if (trimmed.equals("wbroser://scripts", true) || trimmed.equals("browser://scripts", true) ||
            trimmed.equals("wbroser://userscripts", true) || trimmed.equals("wbroser://macros", true)
        ) {
            _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "", activeSheet = ActiveSheet.ScriptProHub(0)) }
            return
        }

        // Keyword "ai " routes directly to grounded AI search!
        if (trimmed.startsWith("ai ", ignoreCase = true)) {
            val aiPrompt = trimmed.substring(3).trim()
            if (aiPrompt.isNotEmpty()) {
                runAiGroundedSearch(aiPrompt)
                _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "") }
                return
            }
        }

        // Quick Omnibox "note <text>" and "todo <text>" commands (828)
        if (trimmed.startsWith("note ", ignoreCase = true)) {
            val noteBody = trimmed.substring(5).trim()
            if (noteBody.isNotEmpty()) {
                onQuickNoteCommand?.invoke(noteBody)
                _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "") }
                return
            }
        }
        if (trimmed.startsWith("todo ", ignoreCase = true)) {
            val taskTitle = trimmed.substring(5).trim()
            if (taskTitle.isNotEmpty()) {
                onQuickTodoCommand?.invoke(taskTitle)
                _uiState.update { it.copy(isOmniboxFocused = false, omniboxQuery = "") }
                return
            }
        }

        // Academic DOI Resolver (830)
        val doiTarget = if (!forceSearch) com.example.productivity.domain.ProductivityEngine.resolveDoiToUrl(trimmed) else null

        val nicknameTarget = if (!forceSearch) nicknameUrlResolver?.invoke(trimmed) else null
        val targetUrl = when {
            doiTarget != null -> doiTarget
            nicknameTarget != null -> nicknameTarget
            forceSearch -> {
                val def = engines.firstOrNull { it.isDefault }?.urlTemplate
                    ?: "https://www.google.com/search?q=%s"
                def.replace("%s", android.net.Uri.encode(trimmed))
            }
            else -> SmartOmniboxEngine.resolveInput(trimmed, engines)
        }

        if (tab == null) {
            createTab(url = targetUrl)
        } else {
            navigateTab(tab.id, targetUrl)
        }
        _uiState.update {
            it.copy(isOmniboxFocused = false, omniboxQuery = "", isReaderModeActive = false)
        }
    }

    fun navigateTab(tabId: String, url: String) {
        val target = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: return
        if (target.isLocked && target.url != HOME_URL && url != target.url) {
            createTab(url = url, switchTo = true, parentTabId = tabId)
            showToast("Tab terkunci — tautan dibuka di tab baru")
            return
        }
        val cleaned = if (url == HOME_URL) HOME_URL else url
        updateTabField(tabId, persist = true) {
            it.copy(
                url = cleaned,
                isHibernated = false,
                title = if (cleaned == HOME_URL) "Tab Baru" else it.title,
                lastActiveAt = System.currentTimeMillis()
            )
        }
        if (cleaned != HOME_URL) {
            webViewPool.loadUrl(tabId, cleaned)
        }
    }

    fun buildOmniboxSuggestions(query: String): List<OmniboxSuggestion> {
        val q = query.trim()
        val state = _uiState.value
        val results = mutableListOf<OmniboxSuggestion>()

        if (q.isEmpty()) {
            state.searchEngines.forEach { e ->
                results.add(
                    OmniboxSuggestion(
                        key = "eng_${e.id}",
                        type = SuggestionType.SEARCH_ENGINE,
                        title = "${e.keyword} — ${e.name}",
                        subtitle = "Ketik '${e.keyword} <kata kunci>'",
                        actionValue = "${e.keyword} "
                    )
                )
            }
            return results
        }

        SmartOmniboxEngine.evaluateMath(q)?.let { ans ->
            results.add(OmniboxSuggestion("calc", SuggestionType.CALC, "= $ans", "Kalkulator cepat", ans))
        }
        SmartOmniboxEngine.evaluateUnitConversion(q)?.let { ans ->
            results.add(OmniboxSuggestion("conv", SuggestionType.CONVERTER, "= $ans", "Konversi satuan", ans))
        }
        com.example.productivity.domain.ProductivityEngine.resolveDoiToUrl(q)?.let { doiUrl ->
            results.add(OmniboxSuggestion("doi_now", SuggestionType.BOOKMARK, "Buka DOI: $q", doiUrl, doiUrl))
        }
        if (q.startsWith("note ", ignoreCase = true) || q.startsWith("todo ", ignoreCase = true)) {
            val isNote = q.startsWith("note ", ignoreCase = true)
            results.add(
                OmniboxSuggestion(
                    key = "quick_prod",
                    type = SuggestionType.SEARCH_QUERY,
                    title = if (isNote) "Simpan ke Catatan Cepat" else "Tambah ke Daftar Tugas",
                    subtitle = q.drop(5).trim(),
                    actionValue = q
                )
            )
        }

        // Always offer AI Search Grounding right from the Smart Omnibox
        results.add(
            OmniboxSuggestion(
                key = "ai_now",
                type = SuggestionType.AI_SEARCH,
                title = "Tanya AI: \"$q\"",
                subtitle = "Jawaban terkini dengan sumber web",
                actionValue = q
            )
        )

        val ql = q.lowercase()
        state.allTabs.filter {
            it.url != HOME_URL && (it.displayTitle.lowercase().contains(ql) || it.url.lowercase().contains(ql))
        }.take(2).forEach { tab ->
            results.add(
                OmniboxSuggestion("tab_${tab.id}", SuggestionType.OPEN_TAB, tab.displayTitle, tab.url, tab.id)
            )
        }

        state.bookmarks.filter {
            it.title.lowercase().contains(ql) || it.url.lowercase().contains(ql)
        }.take(2).forEach { bm ->
            results.add(
                OmniboxSuggestion("bm_${bm.id}", SuggestionType.BOOKMARK, bm.title, bm.url, bm.url)
            )
        }

        state.history.filter {
            it.title.lowercase().contains(ql) || it.url.lowercase().contains(ql)
        }.distinctBy { it.url }.take(3).forEach { h ->
            results.add(
                OmniboxSuggestion("hist_${h.id}", SuggestionType.HISTORY, h.title, h.url, h.url)
            )
        }

        results.add(
            OmniboxSuggestion("search_def", SuggestionType.SEARCH_QUERY, "Cari \"$q\"", "Gunakan mesin pencari bawaan", q)
        )
        return results
    }

    fun getClipboardText(): String {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        return cm?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString()?.trim().orEmpty()
    }

    fun copyToClipboard(label: String, text: String, toast: String = "Disalin ke clipboard") {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        showToast(toast)
    }

    fun pasteAndGo() {
        val text = getClipboardText()
        if (text.isNotBlank()) submitOmnibox(text, forceSearch = false)
    }

    fun pasteAndSearch() {
        val text = getClipboardText()
        if (text.isNotBlank()) submitOmnibox(text, forceSearch = true)
    }

    fun runAiGroundedSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            aiSearch.searchGrounded(trimmed) { nextState ->
                _uiState.update { it.copy(aiSearchState = nextState) }
            }
        }
    }

    fun dismissAiSearch() {
        aiJob?.cancel()
        _uiState.update { it.copy(aiSearchState = AiSearchState.Idle) }
    }

    fun goBack() {
        val tab = _uiState.value.activeTab ?: return
        if (_uiState.value.isReaderModeActive) {
            _uiState.update { it.copy(isReaderModeActive = false) }
            return
        }
        if (!webViewPool.goBack(tab.id)) {
            if (tab.url != HOME_URL) navigateTab(tab.id, HOME_URL)
        }
    }

    fun goForward() {
        val tab = _uiState.value.activeTab ?: return
        webViewPool.goForward(tab.id)
    }

    fun reload(bypassCache: Boolean = false) {
        val tab = _uiState.value.activeTab ?: return
        if (tab.url == HOME_URL) return
        webViewPool.reload(tab.id, bypassCache)
        if (bypassCache) showToast("Muat ulang keras (abaikan cache)")
    }

    fun stopLoading() {
        _uiState.value.activeTab?.let { webViewPool.stopLoading(it.id) }
    }

    fun rewindToStart() {
        _uiState.value.activeTab?.let {
            webViewPool.rewindToStart(it.id)
            showToast("Kembali ke halaman pertama")
        }
    }

    fun fastForwardToEnd() {
        _uiState.value.activeTab?.let {
            webViewPool.fastForwardToEnd(it.id)
            showToast("Lompat ke halaman terakhir")
        }
    }

    fun openTabHistorySheet(isForward: Boolean) {
        val tab = _uiState.value.activeTab ?: return
        val nodes = webViewPool.getHistoryList(tab.id)
        _uiState.update {
            it.copy(tabHistoryNodes = nodes, activeSheet = ActiveSheet.TabHistory(isForward))
        }
    }

    fun jumpToTabHistoryIndex(index: Int) {
        _uiState.value.activeTab?.let { webViewPool.goToHistoryIndex(it.id, index) }
        dismissSheet()
    }

    fun scrollToTop() {
        _uiState.value.activeTab?.let { webViewPool.scrollToTop(it.id) }
    }

    fun scrollToBottom() {
        _uiState.value.activeTab?.let { webViewPool.scrollToBottom(it.id) }
    }

    fun setAutoRefresh(seconds: Int) {
        val tab = _uiState.value.activeTab ?: return
        updateTabField(tab.id, persist = true) { it.copy(autoRefreshSeconds = seconds) }
        autoRefreshJob?.cancel()
        if (seconds > 0) {
            autoRefreshJob = viewModelScope.launch {
                while (true) {
                    delay(seconds * 1000L)
                    val cur = _uiState.value.activeTab ?: break
                    if (cur.id == tab.id && cur.url != HOME_URL) {
                        webViewPool.reload(tab.id, bypassCache = false)
                    }
                }
            }
            showToast("Segarkan otomatis setiap ${seconds}d")
        } else {
            showToast("Segarkan otomatis dimatikan")
        }
    }

    // ---- External Intent ----

    fun handleIncomingUrl(url: String) {
        if (!url.startsWith("http")) return
        val targetWs = _uiState.value.settings.externalLinkWorkspaceId
            ?.takeIf { id -> _uiState.value.workspaces.any { it.id == id } }
            ?: _uiState.value.activeWorkspaceId
        if (targetWs.isNotBlank()) {
            _uiState.update { it.copy(activeWorkspaceId = targetWs) }
        }
        createTab(url = url, switchTo = true, workspaceIdOverride = targetWs)
    }

    // ---- Tabs, Stacking, Pinning, Locking, Hibernation, Mute ----

    fun createTab(
        url: String = HOME_URL,
        isIncognito: Boolean = false,
        containerId: String? = null,
        groupId: String? = null,
        stackId: String? = null,
        parentTabId: String? = null,
        switchTo: Boolean = true,
        workspaceIdOverride: String? = null,
        windowIdOverride: String? = null
    ) {
        val state = _uiState.value
        val ps = powerSettingsProvider()
        val winId = windowIdOverride ?: state.activeWindowId.ifBlank { "win_main" }
        val wsId = workspaceIdOverride ?: state.activeWorkspaceId.ifBlank { "ws_general" }

        if (ps.preventDuplicateTabs && url != HOME_URL && !isIncognito) {
            val existing = state.allTabs.firstOrNull {
                it.windowId == winId && !it.isIncognito && it.url.equals(url, ignoreCase = true)
            }
            if (existing != null) {
                selectTab(existing.id)
                showToast("Dialihkan ke tab yang sudah terbuka")
                return
            }
        }

        val inheritedGroupId = groupId ?: if (ps.autoGroupByOpener && parentTabId != null) {
            state.allTabs.firstOrNull { it.id == parentTabId }?.groupId
        } else null

        val effectiveContainer = when {
            isIncognito -> DefaultContainers.INCOGNITO.id
            containerId != null -> containerId
            else -> DefaultContainers.PERSONAL.id
        }
        val windowTabs = state.allTabs.filter { it.windowId == winId && it.workspaceId == wsId }
        val activeIdx = windowTabs.indexOfFirst { it.id == state.activeTabId }
        val insertSort = if (ps.newTabPlacement == NewTabPlacement.NEXT_TO_CURRENT && activeIdx >= 0) {
            (windowTabs[activeIdx].sortOrder + 1)
        } else {
            (windowTabs.maxOfOrNull { it.sortOrder } ?: -1) + 1
        }
        val tab = TabItem(
            windowId = winId,
            workspaceId = wsId,
            groupId = inheritedGroupId,
            stackId = stackId,
            parentTabId = parentTabId,
            containerId = effectiveContainer,
            url = url,
            title = if (url == HOME_URL) "Tab Baru" else SmartOmniboxEngine.extractHost(url).ifBlank { url },
            isIncognito = isIncognito,
            sortOrder = insertSort
        )
        viewModelScope.launch {
            if (ps.newTabPlacement == NewTabPlacement.NEXT_TO_CURRENT && activeIdx >= 0) {
                val shifted = windowTabs.drop(activeIdx + 1).map { it.copy(sortOrder = it.sortOrder + 1) }
                if (shifted.isNotEmpty()) repo.upsertTabs(shifted)
            }
            repo.upsertTab(tab)
        }
        if (switchTo) {
            _uiState.update {
                it.copy(
                    activeWindowId = winId,
                    activeWorkspaceId = wsId,
                    activeTabId = tab.id,
                    mruTabOrder = (listOf(tab.id) + it.mruTabOrder).distinct().take(30),
                    tileTabIds = if (it.tileLayout == TileLayout.SINGLE) listOf(tab.id) else it.tileTabIds,
                    isReaderModeActive = false,
                    isOmniboxFocused = (url == HOME_URL && ps.emptyNewTabAutoFocusAddress),
                    activeSheet = ActiveSheet.None
                )
            }
            onTabViewedCallback?.invoke(tab.id)
        } else {
            onTabOpenedBackgroundCallback?.invoke(tab.id)
        }
    }

    fun selectTab(tabId: String) {
        val tab = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: return
        onTabViewedCallback?.invoke(tabId)
        if (tab.isHibernated) {
            updateTabField(tabId, persist = true) {
                it.copy(isHibernated = false, lastActiveAt = System.currentTimeMillis())
            }
            showToast("Tab dibangunkan")
        } else {
            updateTabField(tabId, persist = true) { it.copy(lastActiveAt = System.currentTimeMillis()) }
        }
        _uiState.update { state ->
            val tiles = if (state.tileLayout == TileLayout.SINGLE) {
                listOf(tabId)
            } else {
                val mutable = state.tileTabIds.toMutableList()
                if (tabId !in mutable) {
                    if (mutable.size >= state.tileLayout.paneCount) mutable[0] = tabId else mutable.add(tabId)
                }
                mutable
            }
            state.copy(
                activeWindowId = tab.windowId,
                activeWorkspaceId = tab.workspaceId,
                activeTabId = tabId,
                tileTabIds = tiles,
                mruTabOrder = (listOf(tabId) + state.mruTabOrder).distinct().take(30),
                isReaderModeActive = false,
                activeSheet = ActiveSheet.None
            )
        }
    }

    fun cycleMruTab() {
        val state = _uiState.value
        val ps = powerSettingsProvider()
        val activeGroupId = state.activeTab?.groupId
        val pool = if (ps.cycleOnlyWithinActiveGroup && activeGroupId != null) {
            state.currentWindowTabs.filter { it.groupId == activeGroupId }
        } else {
            state.currentWindowTabs
        }
        val curIds = pool.map { it.id }.toSet()
        val ordered = state.mruTabOrder.filter { it in curIds }
        val nextId = ordered.getOrNull(1)
            ?: pool.firstOrNull { it.id != state.activeTabId }?.id
        if (nextId != null) selectTab(nextId)
    }

    fun closeTab(tabId: String, force: Boolean = false) {
        val state = _uiState.value
        val ps = powerSettingsProvider()
        val tab = state.allTabs.firstOrNull { it.id == tabId } ?: return
        if (tab.isLocked && !force) {
            showToast("Tab dikunci — buka kunci dulu untuk menutup")
            return
        }
        if (tab.isPinned && !force) {
            if (ps.confirmClosingPinnedTab && onConfirmPinnedCloseCallback != null) {
                onConfirmPinnedCloseCallback?.invoke(tab)
            } else {
                showToast("Tab disematkan — lepaskan sematan untuk menutup")
            }
            return
        }
        perTabRefreshJobs.remove(tabId)?.cancel()
        val curTabs = state.currentWindowTabs
        val closedIdx = curTabs.indexOfFirst { it.id == tabId }
        val nextFocusId = if (tabId == state.activeTabId) {
            val remainingInWin = curTabs.filter { it.id != tabId }
            when (ps.closeFocusRedirect) {
                CloseFocusRedirect.LEFT -> remainingInWin.getOrNull((closedIdx - 1).coerceAtLeast(0))?.id
                CloseFocusRedirect.RIGHT -> remainingInWin.getOrNull(closedIdx.coerceAtMost(remainingInWin.lastIndex))?.id
                CloseFocusRedirect.OPENER -> tab.parentTabId?.takeIf { pid -> remainingInWin.any { it.id == pid } }
                    ?: remainingInWin.firstOrNull()?.id
                CloseFocusRedirect.MRU -> state.mruTabOrder.firstOrNull { id -> remainingInWin.any { it.id == id } }
                    ?: remainingInWin.firstOrNull()?.id
            }
        } else null

        webViewPool.destroyTab(tabId)
        viewModelScope.launch {
            if (!tab.isIncognito && tab.url != HOME_URL) {
                repo.addRecentlyClosed(
                    RecentlyClosedTab(
                        title = tab.displayTitle,
                        url = tab.url,
                        workspaceId = tab.workspaceId
                    )
                )
            }
            repo.deleteTab(tabId)
            val remaining = state.allTabs.filter { it.id != tabId }
            val closedHost = SmartOmniboxEngine.extractHost(tab.url)
            if (closedHost.isNotBlank() && remaining.none { SmartOmniboxEngine.extractHost(it.url) == closedHost }) {
                onDomainLastTabClosedCallback?.invoke(closedHost)
            }
            if (remaining.none { it.windowId == state.activeWindowId && it.workspaceId == state.activeWorkspaceId }) {
                repo.upsertTab(
                    TabItem(windowId = state.activeWindowId, workspaceId = state.activeWorkspaceId, url = HOME_URL)
                )
            }
        }
        if (nextFocusId != null) {
            _uiState.update { it.copy(activeTabId = nextFocusId) }
        }
    }

    fun reopenClosedTab(item: RecentlyClosedTab) {
        viewModelScope.launch { repo.deleteRecentlyClosed(item.id) }
        createTab(url = item.url, workspaceIdOverride = item.workspaceId, switchTo = true)
    }

    fun reopenLastClosedTab() {
        _uiState.value.recentlyClosed.firstOrNull()?.let { reopenClosedTab(it) }
            ?: showToast("Tidak ada tab yang baru ditutup")
    }

    fun duplicateTab(tabId: String) {
        val tab = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: return
        createTab(
            url = tab.url,
            isIncognito = tab.isIncognito,
            containerId = tab.containerId,
            groupId = tab.groupId,
            parentTabId = tab.id,
            switchTo = true
        )
        showToast("Tab digandakan")
    }

    fun togglePin(tabId: String) {
        updateTabField(tabId, persist = true) { it.copy(isPinned = !it.isPinned) }
    }

    fun toggleLock(tabId: String) {
        updateTabField(tabId, persist = true) { it.copy(isLocked = !it.isLocked) }
    }

    fun toggleHibernate(tabId: String) {
        val tab = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: return
        if (tab.id == _uiState.value.activeTabId) {
            showToast("Pindah ke tab lain sebelum menidurkan tab ini")
            return
        }
        val next = !tab.isHibernated
        if (next) webViewPool.hibernate(tabId)
        updateTabField(tabId, persist = true) { it.copy(isHibernated = next) }
        showToast(if (next) "Tab ditidurkan (hemat RAM)" else "Tab diaktifkan kembali")
    }

    fun hibernateInactiveTabs() {
        val state = _uiState.value
        val ps = powerSettingsProvider()
        val targets = state.currentWindowTabs.filter {
            it.id != state.activeTabId &&
                !it.isHibernated &&
                it.url != HOME_URL &&
                !it.isPlayingAudio &&
                !PowerTabEngine.isHostAwakeWhitelisted(it.url, ps.awakeWhitelistDomains)
        }
        targets.forEach {
            webViewPool.hibernate(it.id)
            updateTabField(it.id, persist = true) { t -> t.copy(isHibernated = true) }
        }
        showToast("${targets.size} tab tidak aktif ditidurkan")
    }

    fun toggleMuteTab(tabId: String) {
        val tab = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: return
        val next = !tab.isMuted
        webViewPool.setMuted(tabId, next)
        updateTabField(tabId, persist = true) { it.copy(isMuted = next) }
    }

    fun muteOtherTabs() {
        val activeId = _uiState.value.activeTabId
        _uiState.value.allTabs.filter { it.id != activeId }.forEach { tab ->
            webViewPool.setMuted(tab.id, true)
            updateTabField(tab.id, persist = true) { it.copy(isMuted = true) }
        }
        showToast("Semua tab lain dibisukan")
    }

    fun toggleMuteEntireSite(url: String) {
        val host = SmartOmniboxEngine.extractHost(url)
        if (host.isBlank()) return
        val cur = _uiState.value.siteRules[host] ?: SiteRule(host = host)
        val next = cur.copy(isMuted = !cur.isMuted)
        viewModelScope.launch { repo.upsertSiteRule(next) }
        _uiState.value.allTabs.filter {
            SmartOmniboxEngine.extractHost(it.url) == host
        }.forEach {
            webViewPool.setMuted(it.id, next.isMuted)
            updateTabField(it.id, persist = true) { t -> t.copy(isMuted = next.isMuted) }
        }
        showToast(if (next.isMuted) "Situs $host dibisukan permanen" else "Suara situs $host diaktifkan")
    }

    fun closeTabsToRight(tabId: String) {
        val tabs = _uiState.value.currentWindowTabs
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx < 0 || idx >= tabs.lastIndex) return
        val ids = tabs.drop(idx + 1).filter { !it.isPinned && !it.isLocked }.map { it.id }
        deleteTabsBatch(ids, "${ids.size} tab di kanan ditutup")
    }

    fun closeTabsToLeft(tabId: String) {
        val tabs = _uiState.value.currentWindowTabs
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx <= 0) return
        val ids = tabs.take(idx).filter { !it.isPinned && !it.isLocked }.map { it.id }
        deleteTabsBatch(ids, "${ids.size} tab di kiri ditutup")
    }

    fun closeOtherTabs(keepTabId: String) {
        val ids = _uiState.value.currentWindowTabs
            .filter { it.id != keepTabId && !it.isPinned && !it.isLocked }
            .map { it.id }
        deleteTabsBatch(ids, "${ids.size} tab lain ditutup")
    }

    fun closeDuplicateTabs() {
        val seen = mutableSetOf<String>()
        val dupes = mutableListOf<String>()
        _uiState.value.currentWindowTabs.forEach { tab ->
            if (tab.url != HOME_URL && !seen.add(tab.url) && !tab.isLocked && !tab.isPinned) {
                dupes.add(tab.id)
            }
        }
        deleteTabsBatch(dupes, "${dupes.size} tab duplikat ditutup")
    }

    fun moveTabOrder(tabId: String, delta: Int) {
        val tabs = _uiState.value.currentWindowTabs.toMutableList()
        val idx = tabs.indexOfFirst { it.id == tabId }
        val target = (idx + delta).coerceIn(0, tabs.lastIndex)
        if (idx < 0 || idx == target) return
        val item = tabs.removeAt(idx)
        tabs.add(target, item)
        val reindexed = tabs.mapIndexed { i, t -> t.copy(sortOrder = i) }
        viewModelScope.launch { repo.upsertTabs(reindexed) }
    }

    // ---- Multi-Tab Selection & Stacking ----

    fun toggleMultiSelect(tabId: String) {
        _uiState.update { state ->
            val next = state.selectedTabIds.toMutableSet()
            if (!next.add(tabId)) next.remove(tabId)
            state.copy(selectedTabIds = next, isMultiSelectMode = next.isNotEmpty())
        }
    }

    fun clearMultiSelect() {
        _uiState.update { it.copy(selectedTabIds = emptySet(), isMultiSelectMode = false) }
    }

    fun stackSelectedTabs() {
        val ids = _uiState.value.selectedTabIds
        if (ids.size < 2) {
            showToast("Pilih minimal 2 tab untuk ditumpuk")
            return
        }
        val stackId = "stack_${UUID.randomUUID().toString().take(6)}"
        val updated = _uiState.value.allTabs.filter { it.id in ids }.map { it.copy(stackId = stackId) }
        viewModelScope.launch { repo.upsertTabs(updated) }
        clearMultiSelect()
        showToast("${updated.size} tab ditumpuk menjadi 1 slot")
    }

    fun closeSelectedTabs() {
        val ids = _uiState.value.selectedTabIds.filter { id ->
            val t = _uiState.value.allTabs.firstOrNull { it.id == id }
            t != null && !t.isLocked && !t.isPinned
        }
        deleteTabsBatch(ids, "${ids.size} tab terpilih ditutup")
        clearMultiSelect()
    }

    fun hibernateSelectedTabs() {
        val ids = _uiState.value.selectedTabIds.filter { it != _uiState.value.activeTabId }
        ids.forEach {
            webViewPool.hibernate(it)
            updateTabField(it, persist = true) { t -> t.copy(isHibernated = true) }
        }
        clearMultiSelect()
        showToast("${ids.size} tab ditidurkan")
    }

    fun updateTabCustomization(
        tabId: String,
        customTitle: String?,
        colorHex: Long?,
        faviconOverride: FaviconOverride,
        containerId: String,
        groupId: String?
    ) {
        updateTabField(tabId, persist = true) {
            it.copy(
                customTitle = customTitle?.takeIf { s -> s.isNotBlank() },
                colorHex = colorHex,
                faviconOverride = faviconOverride,
                containerId = containerId,
                groupId = groupId
            )
        }
        dismissSheet()
        showToast("Pengaturan tab disimpan")
    }

    private fun deleteTabsBatch(ids: List<String>, message: String) {
        if (ids.isEmpty()) {
            showToast("Tidak ada tab yang dapat ditutup")
            return
        }
        ids.forEach { webViewPool.destroyTab(it) }
        viewModelScope.launch { repo.deleteTabs(ids) }
        showToast(message)
    }

    // ---- Groups & Nested Groups ----

    fun createGroup(name: String, colorHex: Long, parentGroupId: String? = null) {
        val wsId = _uiState.value.activeWorkspaceId
        val group = TabGroup(
            name = name.ifBlank { "Grup Baru" },
            colorHex = colorHex,
            workspaceId = wsId,
            parentGroupId = parentGroupId,
            sortOrder = _uiState.value.groups.size
        )
        viewModelScope.launch {
            repo.upsertGroup(group)
            val selected = _uiState.value.selectedTabIds
            if (selected.isNotEmpty()) {
                val updated = _uiState.value.allTabs.filter { it.id in selected }.map { it.copy(groupId = group.id) }
                repo.upsertTabs(updated)
                clearMultiSelect()
            }
        }
        dismissSheet()
        showToast("Grup \"${group.name}\" dibuat")
    }

    fun toggleGroupCollapsed(groupId: String) {
        val g = _uiState.value.groups.firstOrNull { it.id == groupId } ?: return
        val ps = powerSettingsProvider()
        val expanding = g.isCollapsed
        viewModelScope.launch {
            if (expanding && ps.tabGroupAutoCollapseOthers) {
                val others = _uiState.value.groups.filter {
                    it.workspaceId == g.workspaceId && it.id != g.id && !it.isCollapsed
                }.map { it.copy(isCollapsed = true) }
                others.forEach { repo.upsertGroup(it) }
            }
            repo.upsertGroup(g.copy(isCollapsed = !g.isCollapsed))
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            val released = _uiState.value.allTabs.filter { it.groupId == groupId }.map { it.copy(groupId = null) }
            if (released.isNotEmpty()) repo.upsertTabs(released)
            repo.deleteGroup(groupId)
        }
    }

    // ---- Tab Tiling (Split Screen 2/3/4) ----

    fun setTileLayout(layout: TileLayout) {
        val state = _uiState.value
        val curTabs = state.currentWindowTabs
        val chosen = mutableListOf<String>()
        state.activeTab?.let { chosen.add(it.id) }
        curTabs.forEach { if (chosen.size < layout.paneCount && it.id !in chosen) chosen.add(it.id) }

        if (chosen.size < layout.paneCount) {
            val needed = layout.paneCount - chosen.size
            repeat(needed) {
                val extra = TabItem(
                    windowId = state.activeWindowId,
                    workspaceId = state.activeWorkspaceId,
                    url = HOME_URL,
                    title = "Panel ${chosen.size + 1}"
                )
                chosen.add(extra.id)
                viewModelScope.launch { repo.upsertTab(extra) }
            }
        }
        _uiState.update { it.copy(tileLayout = layout, tileTabIds = chosen) }
        showToast("Tata letak: ${layout.label}")
    }

    // ---- Workspaces & Windows ----

    fun createWorkspace(name: String, colorHex: Long) {
        val ws = Workspace(name = name.ifBlank { "Ruang Kerja" }, colorHex = colorHex, sortOrder = _uiState.value.workspaces.size)
        viewModelScope.launch {
            repo.upsertWorkspace(ws)
            repo.upsertTab(TabItem(windowId = _uiState.value.activeWindowId, workspaceId = ws.id, url = HOME_URL))
        }
        _uiState.update { it.copy(activeWorkspaceId = ws.id) }
        showToast("Ruang kerja \"${ws.name}\" aktif")
    }

    fun switchWorkspace(workspaceId: String) {
        val state = _uiState.value
        val oldWsId = state.activeWorkspaceId
        val ps = powerSettingsProvider()
        if (ps.workspaceAutoHibernation && oldWsId != workspaceId) {
            hibernateWorkspaceTabs(oldWsId, silent = true)
        }
        val firstTab = state.allTabs.firstOrNull {
            it.workspaceId == workspaceId && it.windowId == state.activeWindowId
        }
        _uiState.update {
            it.copy(
                activeWorkspaceId = workspaceId,
                activeTabId = firstTab?.id ?: it.activeTabId,
                activeSheet = ActiveSheet.None
            )
        }
        if (firstTab == null) createTab(workspaceIdOverride = workspaceId)
    }

    fun createWindow(name: String, moveTabId: String? = null) {
        val win = BrowserWindow(name = name.ifBlank { "Jendela ${_uiState.value.windows.size + 1}" })
        viewModelScope.launch {
            repo.upsertWindow(win)
            if (moveTabId != null) {
                val tab = _uiState.value.allTabs.firstOrNull { it.id == moveTabId }
                if (tab != null) {
                    repo.upsertTab(tab.copy(windowId = win.id))
                }
            } else {
                repo.upsertTab(
                    TabItem(windowId = win.id, workspaceId = _uiState.value.activeWorkspaceId, url = HOME_URL)
                )
            }
        }
        _uiState.update { it.copy(activeWindowId = win.id, activeSheet = ActiveSheet.None) }
        showToast(if (moveTabId != null) "Tab dipindah ke ${win.name}" else "${win.name} dibuka")
    }

    fun renameWindow(windowId: String, newName: String) {
        val w = _uiState.value.windows.firstOrNull { it.id == windowId } ?: return
        viewModelScope.launch { repo.upsertWindow(w.copy(name = newName.ifBlank { w.name })) }
    }

    fun switchWindow(windowId: String) {
        val firstTab = _uiState.value.allTabs.firstOrNull { it.windowId == windowId }
        _uiState.update {
            it.copy(
                activeWindowId = windowId,
                activeTabId = firstTab?.id ?: it.activeTabId,
                activeSheet = ActiveSheet.None
            )
        }
    }

    fun closeWindow(windowId: String) {
        val state = _uiState.value
        if (state.windows.size <= 1) {
            showToast("Minimal harus ada 1 jendela aktif")
            return
        }
        val win = state.windows.firstOrNull { it.id == windowId } ?: return
        val winTabs = state.allTabs.filter { it.windowId == windowId }
        val snap = ClosedWindowSnapshot(
            windowName = win.name,
            tabUrls = winTabs.filter { !it.isIncognito }.map { it.displayTitle to it.url }
        )
        winTabs.forEach { webViewPool.destroyTab(it.id) }
        viewModelScope.launch { repo.deleteWindow(windowId) }
        _uiState.update { it.copy(closedWindows = listOf(snap) + it.closedWindows.take(9)) }
        showToast("Jendela \"${win.name}\" ditutup")
    }

    fun reopenClosedWindow(snapshot: ClosedWindowSnapshot) {
        val win = BrowserWindow(name = snapshot.windowName)
        viewModelScope.launch {
            repo.upsertWindow(win)
            snapshot.tabUrls.ifEmpty { listOf("Tab Baru" to HOME_URL) }.forEachIndexed { i, (t, u) ->
                repo.upsertTab(
                    TabItem(
                        windowId = win.id,
                        workspaceId = _uiState.value.activeWorkspaceId,
                        title = t,
                        url = u,
                        sortOrder = i
                    )
                )
            }
        }
        _uiState.update {
            it.copy(
                activeWindowId = win.id,
                closedWindows = it.closedWindows.filterNot { w -> w.id == snapshot.id }
            )
        }
        showToast("Jendela \"${snapshot.windowName}\" dipulihkan")
    }

    // ---- Sessions & Crash Recovery ----

    fun saveCurrentSession(name: String) {
        val tabs = _uiState.value.allTabs
        viewModelScope.launch {
            repo.saveSession(name.ifBlank { "Sesi Tersimpan" }, tabs, isAutoBackup = false)
        }
        showToast("Sesi \"${name.ifBlank { "Sesi Tersimpan" }}\" disimpan")
    }

    fun restoreSession(session: SavedSession) {
        val arr = runCatching { JSONArray(session.tabsJson) }.getOrNull() ?: return
        val winId = _uiState.value.activeWindowId
        val wsId = _uiState.value.activeWorkspaceId
        viewModelScope.launch {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                repo.upsertTab(
                    TabItem(
                        windowId = winId,
                        workspaceId = obj.optString("workspaceId", wsId),
                        containerId = obj.optString("containerId", DefaultContainers.PERSONAL.id),
                        title = obj.optString("title", "Tab"),
                        url = obj.optString("url", HOME_URL),
                        isPinned = obj.optBoolean("isPinned", false),
                        sortOrder = 100 + i
                    )
                )
            }
        }
        dismissSheet()
        showToast("${arr.length()} tab dipulihkan dari sesi")
    }

    fun deleteSession(id: String) {
        viewModelScope.launch { repo.deleteSession(id) }
    }

    fun restoreRecoveryTabs(selectedIds: Set<String>) {
        val kept = _uiState.value.recoveryTabs.filter { it.id in selectedIds }
        val dropped = _uiState.value.recoveryTabs.filter { it.id !in selectedIds }.map { it.id }
        viewModelScope.launch {
            if (dropped.isNotEmpty()) repo.deleteTabs(dropped)
        }
        kept.firstOrNull()?.let { selectTab(it.id) }
        _uiState.update { it.copy(showRecoveryPrompt = false, recoveryTabs = emptyList()) }
        showToast("${kept.size} tab dipulihkan")
    }

    fun dismissRecoveryPrompt() {
        _uiState.update { it.copy(showRecoveryPrompt = false, recoveryTabs = emptyList()) }
    }

    // ---- Find in Page (Standard / Regex / Case Sensitive / Scrollbar Markers) ----

    fun showFindInPage() {
        _uiState.update { it.copy(findState = it.findState.copy(isVisible = true), activeSheet = ActiveSheet.None) }
    }

    fun closeFindInPage() {
        _uiState.value.activeTab?.let {
            webViewPool.getExisting(it.id)?.evaluateJavascript(WebPageScripts.CLEAR_FIND_HIGHLIGHTS, null)
        }
        _uiState.update { it.copy(findState = FindState()) }
    }

    fun updateFindQuery(
        query: String = _uiState.value.findState.query,
        useRegex: Boolean = _uiState.value.findState.useRegex,
        caseSensitive: Boolean = _uiState.value.findState.caseSensitive
    ) {
        _uiState.update {
            it.copy(findState = it.findState.copy(query = query, useRegex = useRegex, caseSensitive = caseSensitive, regexError = null))
        }
        val tabId = _uiState.value.activeTab?.id ?: return
        val wv = webViewPool.getExisting(tabId) ?: return
        if (query.isBlank()) {
            wv.evaluateJavascript(WebPageScripts.CLEAR_FIND_HIGHLIGHTS, null)
            _uiState.update {
                it.copy(findState = it.findState.copy(totalMatches = 0, currentMatch = 0, scrollbarMarkers = emptyList()))
            }
            return
        }
        wv.evaluateJavascript(WebPageScripts.findInPageAdvancedScript(query, caseSensitive, useRegex)) { raw ->
            val decoded = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrNull() ?: return@evaluateJavascript
            val obj = runCatching { JSONObject(decoded) }.getOrNull() ?: return@evaluateJavascript
            val markersArr = obj.optJSONArray("markers")
            val markers = if (markersArr != null) {
                (0 until markersArr.length()).map { markersArr.getDouble(it).toFloat() }
            } else emptyList()
            _uiState.update {
                it.copy(
                    findState = it.findState.copy(
                        totalMatches = obj.optInt("count", 0),
                        currentMatch = obj.optInt("idx", 0),
                        scrollbarMarkers = markers,
                        regexError = obj.optString("error").takeIf { e -> e.isNotBlank() }
                    )
                )
            }
        }
    }

    fun stepFindMatch(forward: Boolean) {
        val tabId = _uiState.value.activeTab?.id ?: return
        val wv = webViewPool.getExisting(tabId) ?: return
        wv.evaluateJavascript(WebPageScripts.stepFindMatchScript(forward)) { raw ->
            val decoded = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrNull() ?: return@evaluateJavascript
            val obj = runCatching { JSONObject(decoded) }.getOrNull() ?: return@evaluateJavascript
            _uiState.update {
                it.copy(
                    findState = it.findState.copy(
                        totalMatches = obj.optInt("count", it.findState.totalMatches),
                        currentMatch = obj.optInt("idx", it.findState.currentMatch)
                    )
                )
            }
        }
    }

    // ---- Reader Mode ----

    fun toggleReaderMode() {
        if (_uiState.value.isReaderModeActive) {
            _uiState.update { it.copy(isReaderModeActive = false) }
            return
        }
        val tab = _uiState.value.activeTab ?: return
        val wv = webViewPool.getExisting(tab.id)
        if (wv == null || tab.url == HOME_URL) {
            showToast("Buka artikel web untuk menggunakan Mode Baca")
            return
        }
        wv.evaluateJavascript(WebPageScripts.EXTRACT_READER_JSON) { raw ->
            val decoded = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrNull() ?: return@evaluateJavascript
            val obj = runCatching { JSONObject(decoded) }.getOrNull() ?: return@evaluateJavascript
            val blocksArr = obj.optJSONArray("blocks") ?: JSONArray()
            val blocks = mutableListOf<ReaderBlock>()
            var wordCount = 0
            for (i in 0 until blocksArr.length()) {
                val b = blocksArr.getJSONObject(i)
                val text = b.optString("x")
                wordCount += text.split(Regex("\\s+")).size
                when (b.optString("t")) {
                    "h" -> blocks.add(ReaderBlock.Heading(text, b.optInt("l", 2)))
                    "q" -> blocks.add(ReaderBlock.Quote(text))
                    else -> blocks.add(ReaderBlock.Paragraph(text))
                }
            }
            val article = ReaderArticle(
                title = obj.optString("title", tab.displayTitle),
                byline = obj.optString("byline"),
                siteName = obj.optString("siteName"),
                readMinutes = (wordCount / 200).coerceAtLeast(1),
                blocks = blocks
            )
            _uiState.update { it.copy(isReaderModeActive = true, readerArticle = article, activeSheet = ActiveSheet.None) }
        }
    }

    fun updateReaderSettings(transform: (ReaderSettings) -> ReaderSettings) {
        updateSettings { it.copy(readerSettings = transform(it.readerSettings)) }
    }

    // ---- Zoom, Fullscreen, Settings, Interaction Modes ----

    fun adjustTextZoom(delta: Int) {
        val tab = _uiState.value.activeTab ?: return
        val next = (tab.textZoomPercent + delta).coerceIn(60, 200)
        webViewPool.setTextZoom(tab.id, next)
        updateTabField(tab.id, persist = true) { it.copy(textZoomPercent = next) }
        showToast("Zoom teks: $next%")
    }

    fun adjustPageZoom(delta: Int) {
        val tab = _uiState.value.activeTab ?: return
        val next = (tab.pageZoomPercent + delta).coerceIn(60, 180)
        webViewPool.setPageZoom(tab.id, next)
        updateTabField(tab.id, persist = true) { it.copy(pageZoomPercent = next) }
        val host = SmartOmniboxEngine.extractHost(tab.url)
        if (host.isNotBlank()) {
            val cur = _uiState.value.siteRules[host] ?: SiteRule(host = host)
            viewModelScope.launch { repo.upsertSiteRule(cur.copy(zoomPercent = next)) }
        }
        showToast("Zoom situs: $next%")
    }

    fun toggleFullScreen() {
        _uiState.update { it.copy(isFullScreen = !it.isFullScreen, activeSheet = ActiveSheet.None) }
    }

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val next = transform(_uiState.value.settings)
        repo.persistSettings(next)
        _uiState.update { it.copy(settings = next) }
        webViewPool.applyInteractionModes(next.smoothScrolling, next.caretBrowsing, next.spatialNavigation)
    }

    fun updatePrintSettings(transform: (PrintSettings) -> PrintSettings) {
        updateSettings { it.copy(printSettings = transform(it.printSettings)) }
    }

    fun setTabBarMode(mode: TabBarMode) {
        updateSettings { it.copy(tabBarMode = mode) }
        showToast("Mode tab: ${mode.label}")
    }

    // ---- Bookmarks, History, Search Engines, Send-to-Self, Bulk URLs ----

    fun toggleBookmarkCurrent() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.url == HOME_URL) return
        viewModelScope.launch {
            if (_uiState.value.isCurrentBookmarked) {
                repo.deleteBookmarkByUrl(tab.url)
                showToast("Bookmark dihapus")
            } else {
                repo.upsertBookmark(BookmarkItem(title = tab.displayTitle, url = tab.url))
                showToast("Disimpan ke bookmark")
            }
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { repo.deleteBookmark(id) }
    }

    fun addImportedBookmarksBatch(items: List<Pair<String, String>>) {
        if (items.isEmpty()) return
        val existing = _uiState.value.bookmarks.map { it.url }.toSet()
        viewModelScope.launch {
            items.filter { it.second.startsWith("http") && it.second !in existing }.forEach { (title, url) ->
                repo.upsertBookmark(BookmarkItem(title = title.ifBlank { url }, url = url, folder = "Impor"))
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch { repo.clearHistory() }
        showToast("Riwayat dibersihkan")
    }

    fun deleteHistoryByRange(durationMs: Long) {
        viewModelScope.launch {
            if (durationMs <= 0L) {
                repo.clearHistory()
            } else {
                repo.deleteHistorySince(System.currentTimeMillis() - durationMs)
            }
        }
        showToast("Riwayat pada rentang waktu dihapus")
    }

    fun deleteHistoryByDomain(domain: String) {
        if (domain.isBlank()) return
        viewModelScope.launch { repo.deleteHistoryByDomain(domain) }
        showToast("Riwayat $domain dihapus")
    }

    fun renameTabCustomTitle(tabId: String, shortTitle: String) {
        updateTabField(tabId, persist = true) { it.copy(customTitle = shortTitle.takeIf { s -> s.isNotBlank() }) }
    }

    fun applyAiTabGroups(clusters: Map<String, List<String>>) {
        if (clusters.isEmpty()) return
        val wsId = _uiState.value.activeWorkspaceId
        val colors = listOf(0xFF3B82F6L, 0xFF10B981L, 0xFFF59E0BL, 0xFF8B5CF6L, 0xFFEC4899L)
        viewModelScope.launch {
            var idx = 0
            clusters.forEach { (groupName, tabIds) ->
                if (tabIds.isNotEmpty()) {
                    val g = TabGroup(
                        name = groupName,
                        colorHex = colors[idx % colors.size],
                        workspaceId = wsId,
                        sortOrder = _uiState.value.groups.size + idx
                    )
                    repo.upsertGroup(g)
                    val updatedTabs = _uiState.value.allTabs
                        .filter { it.id in tabIds }
                        .map { it.copy(groupId = g.id) }
                    if (updatedTabs.isNotEmpty()) repo.upsertTabs(updatedTabs)
                    idx++
                }
            }
        }
        showToast("${clusters.size} grup tab AI dibuat otomatis")
    }

    fun addSearchEngine(name: String, keyword: String, urlTemplate: String) {
        val cleanTemplate = if (urlTemplate.contains("%s")) urlTemplate else "$urlTemplate%s"
        viewModelScope.launch {
            repo.upsertSearchEngine(
                SearchEngine(name = name, keyword = keyword.lowercase().trim(), urlTemplate = cleanTemplate)
            )
        }
        showToast("Mesin pencari \"$name\" ditambahkan")
    }

    fun setDefaultSearchEngine(engineId: String) {
        viewModelScope.launch {
            _uiState.value.searchEngines.forEach { e ->
                repo.upsertSearchEngine(e.copy(isDefault = e.id == engineId))
            }
        }
        showToast("Mesin pencari bawaan diperbarui")
    }

    fun deleteSearchEngine(engineId: String) {
        viewModelScope.launch { repo.deleteSearchEngine(engineId) }
    }

    fun openMultipleUrls(rawText: String) {
        val urls = SmartOmniboxEngine.extractBulkUrls(rawText)
        if (urls.isEmpty()) {
            showToast("Tidak ditemukan URL yang valid")
            return
        }
        urls.forEachIndexed { i, url ->
            createTab(url = url, switchTo = i == 0)
        }
        dismissSheet()
        showToast("${urls.size} URL dibuka di tab baru")
    }

    fun sendCurrentTabToSelf(deviceLabel: String = "Perangkat Ini") {
        val tab = _uiState.value.activeTab ?: return
        if (tab.url == HOME_URL) return
        viewModelScope.launch {
            repo.addSendToSelf(
                SendToSelfItem(title = tab.displayTitle, url = tab.url, deviceLabel = deviceLabel)
            )
        }
        showToast("Tab dikirim ke antrean \"$deviceLabel\"")
    }

    fun deleteSendToSelf(id: String) {
        viewModelScope.launch { repo.deleteSendToSelf(id) }
    }

    fun copyCleanCurrentUrl() {
        val tab = _uiState.value.activeTab ?: return
        copyToClipboard("Clean URL", SmartOmniboxEngine.cleanTrackingParams(tab.url), "Tautan bersih disalin")
    }

    fun copyAllOpenUrls() {
        val urls = _uiState.value.currentWindowTabs
            .filter { it.url != HOME_URL }
            .joinToString("\n") { SmartOmniboxEngine.cleanTrackingParams(it.url) }
        if (urls.isBlank()) {
            showToast("Belum ada halaman web terbuka")
        } else {
            copyToClipboard("All Open URLs", urls, "Semua URL tab terbuka disalin")
        }
    }

    // ---- Mini Browser & Link Preview ----

    fun openMiniBrowser(url: String, title: String = "Jendela Mini") {
        _uiState.update { it.copy(miniBrowser = MiniBrowserState(url = url, title = title), linkPreview = null) }
    }

    fun closeMiniBrowser() {
        _uiState.update { it.copy(miniBrowser = null) }
    }

    fun dismissLinkPreview() {
        _uiState.update { it.copy(linkPreview = null) }
    }

    // ---- Sheets & Utility ----

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet, isOmniboxFocused = false) }
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.None) }
    }

    fun toggleBreadcrumbs() {
        _uiState.update { it.copy(showBreadcrumbs = !it.showBreadcrumbs) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun registerModuleHooks(hooks: WebViewModuleHooks) {
        webViewPool.setModuleHooks(hooks)
    }

    fun panicClearAllTabs() {
        webViewPool.destroyAll()
        runCatching {
            android.webkit.CookieManager.getInstance().removeAllCookies(null)
            android.webkit.CookieManager.getInstance().flush()
            android.webkit.WebStorage.getInstance().deleteAllData()
        }
        val state = _uiState.value
        val winId = state.activeWindowId.ifBlank { "win_main" }
        val wsId = state.activeWorkspaceId.ifBlank { "ws_general" }
        val freshTab = TabItem(windowId = winId, workspaceId = wsId, url = HOME_URL, title = "Tab Baru")
        viewModelScope.launch {
            repo.deleteTabs(state.allTabs.map { it.id })
            repo.clearHistory()
            repo.upsertTab(freshTab)
        }
        _uiState.update {
            it.copy(
                activeTabId = freshTab.id,
                tileLayout = TileLayout.SINGLE,
                tileTabIds = listOf(freshTab.id),
                thumbnails = emptyMap(),
                isReaderModeActive = false,
                miniBrowser = null,
                activeSheet = ActiveSheet.None
            )
        }
        showToast("Mode Panik: seluruh tab, cookie & riwayat dibersihkan")
    }

    fun onAppBackground() {
        repo.markSessionRunning(false)
        val tabs = _uiState.value.allTabs
        if (tabs.any { !it.isIncognito && it.url != HOME_URL }) {
            viewModelScope.launch {
                repo.saveSession("Cadangan Otomatis", tabs, isAutoBackup = true)
            }
        }
    }

    // ---- Kategori 15 Power Tab, Session & Window Engine Actions ----

    fun autoGroupTabsByDomain() {
        val state = _uiState.value
        val byDomain = state.currentWindowTabs
            .filter { it.url != HOME_URL }
            .groupBy { PowerTabEngine.extractDomainLabel(it.url) }
            .filter { it.value.size >= 2 }
        if (byDomain.isEmpty()) {
            showToast("Minimal 2 tab dengan domain sama untuk pengelompokan otomatis")
            return
        }
        val colors = listOf(0xFF3B82F6L, 0xFF10B981L, 0xFFF59E0BL, 0xFF8B5CF6L, 0xFFEC4899L)
        viewModelScope.launch {
            var idx = 0
            byDomain.forEach { (domain, domainTabs) ->
                val existing = state.groups.firstOrNull {
                    it.workspaceId == state.activeWorkspaceId && it.name.equals(domain, true)
                }
                val grp = existing ?: TabGroup(
                    name = domain,
                    colorHex = colors[idx % colors.size],
                    workspaceId = state.activeWorkspaceId,
                    sortOrder = state.groups.size + idx
                ).also { repo.upsertGroup(it) }
                repo.upsertTabs(domainTabs.map { it.copy(groupId = grp.id) })
                idx++
            }
        }
        showToast("${byDomain.size} grup domain dibuat otomatis")
    }

    fun unloadTabGroup(groupId: String) {
        val activeId = _uiState.value.activeTabId
        val ps = powerSettingsProvider()
        val targets = _uiState.value.allTabs.filter {
            it.groupId == groupId &&
                it.id != activeId &&
                !it.isHibernated &&
                !PowerTabEngine.isHostAwakeWhitelisted(it.url, ps.awakeWhitelistDomains)
        }
        targets.forEach {
            webViewPool.hibernate(it.id)
            updateTabField(it.id, persist = true) { t -> t.copy(isHibernated = true) }
        }
        showToast("${targets.size} tab dalam grup ditidurkan")
    }

    fun sortCurrentTabs(criterion: TabSortCriterion) {
        val sorted = PowerTabEngine.sortTabs(_uiState.value.currentWindowTabs, criterion)
        viewModelScope.launch { repo.upsertTabs(sorted) }
        showToast("Tab diurutkan: ${criterion.label}")
    }

    fun setAutoRefreshForTab(tabId: String, seconds: Int) {
        updateTabField(tabId, persist = true) { it.copy(autoRefreshSeconds = seconds) }
        perTabRefreshJobs.remove(tabId)?.cancel()
        if (seconds > 0) {
            perTabRefreshJobs[tabId] = viewModelScope.launch {
                while (true) {
                    delay(seconds * 1000L)
                    val t = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: break
                    if (!t.isHibernated && t.url != HOME_URL) {
                        webViewPool.reload(tabId, bypassCache = false)
                    }
                }
            }
            showToast("Auto-refresh tab diatur tiap ${seconds}d")
        } else {
            showToast("Auto-refresh tab dimatikan")
        }
    }

    fun stopAllAutoRefresh() {
        autoRefreshJob?.cancel()
        perTabRefreshJobs.values.forEach { it.cancel() }
        perTabRefreshJobs.clear()
        val updated = _uiState.value.allTabs.filter { it.autoRefreshSeconds > 0 }.map { it.copy(autoRefreshSeconds = 0) }
        if (updated.isNotEmpty()) viewModelScope.launch { repo.upsertTabs(updated) }
        showToast("Seluruh jadwal auto-refresh dihentikan")
    }

    fun mergeAllWindows() {
        val state = _uiState.value
        if (state.windows.size <= 1) {
            showToast("Hanya ada 1 jendela aktif")
            return
        }
        val mainWinId = state.activeWindowId
        val toMove = state.allTabs.filter { it.windowId != mainWinId }.map { it.copy(windowId = mainWinId) }
        val otherWinIds = state.windows.filter { it.id != mainWinId }.map { it.id }
        viewModelScope.launch {
            if (toMove.isNotEmpty()) repo.upsertTabs(toMove)
            otherWinIds.forEach { repo.deleteWindow(it) }
        }
        showToast("${toMove.size} tab digabung ke jendela utama")
    }

    fun moveTabToWindow(tabId: String, targetWindowId: String) {
        val tab = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: return
        onTabMovedUndoCallback?.invoke(
            TabUndoMoveRecord(tab.id, tab.sortOrder, tab.windowId, tab.workspaceId)
        )
        updateTabField(tabId, persist = true) { it.copy(windowId = targetWindowId) }
        showToast("Tab dipindahkan ke jendela tujuan")
    }

    fun moveTabToWorkspace(tabId: String, targetWorkspaceId: String) {
        val tab = _uiState.value.allTabs.firstOrNull { it.id == tabId } ?: return
        onTabMovedUndoCallback?.invoke(
            TabUndoMoveRecord(tab.id, tab.sortOrder, tab.windowId, tab.workspaceId)
        )
        updateTabField(tabId, persist = true) { it.copy(workspaceId = targetWorkspaceId, groupId = null) }
        showToast("Tab dipindahkan ke ruang kerja tujuan")
    }

    fun undoTabMove(record: TabUndoMoveRecord) {
        updateTabField(record.tabId, persist = true) {
            it.copy(
                sortOrder = record.previousSortOrder,
                windowId = record.previousWindowId,
                workspaceId = record.previousWorkspaceId
            )
        }
        showToast("Pemindahan tab terakhir dibatalkan")
    }

    fun swapSplitPanes() {
        val cur = _uiState.value.tileTabIds
        if (cur.size < 2) return
        val swapped = listOf(cur[1], cur[0]) + cur.drop(2)
        _uiState.update { it.copy(tileTabIds = swapped) }
        showToast("Posisi panel split ditukar")
    }

    fun detachSplitPane(tabId: String) {
        val cur = _uiState.value.tileTabIds.filter { it != tabId }
        val nextLayout = when {
            cur.size <= 1 -> TileLayout.SINGLE
            cur.size == 2 -> TileLayout.SPLIT_2
            cur.size == 3 -> TileLayout.SPLIT_3
            else -> TileLayout.SPLIT_4
        }
        _uiState.update { it.copy(tileLayout = nextLayout, tileTabIds = listOf(tabId), activeTabId = tabId) }
        showToast("Panel dilepas menjadi tab mandiri")
    }

    fun tileAllInActiveStack() {
        val stackId = _uiState.value.activeTab?.stackId
        val stackTabs = if (stackId != null) {
            _uiState.value.currentWindowTabs.filter { it.stackId == stackId }.take(4)
        } else {
            _uiState.value.currentWindowTabs.take(2)
        }
        if (stackTabs.size < 2) {
            showToast("Minimal 2 tab dalam tumpukan untuk ditampilkan split")
            return
        }
        val layout = when (stackTabs.size) {
            2 -> TileLayout.SPLIT_2
            3 -> TileLayout.SPLIT_3
            else -> TileLayout.SPLIT_4
        }
        _uiState.update { it.copy(tileLayout = layout, tileTabIds = stackTabs.map { t -> t.id }) }
        showToast("${stackTabs.size} tab tumpukan ditampilkan berdampingan")
    }

    fun renameGroupInline(groupId: String, newName: String) {
        val g = _uiState.value.groups.firstOrNull { it.id == groupId } ?: return
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch { repo.upsertGroup(g.copy(name = clean)) }
        showToast("Grup diubah menjadi \"$clean\"")
    }

    fun saveGroupAsBookmarkFolder(groupId: String) {
        val g = _uiState.value.groups.firstOrNull { it.id == groupId } ?: return
        val gTabs = _uiState.value.allTabs.filter { it.groupId == groupId && it.url.startsWith("http") }
        if (gTabs.isEmpty()) {
            showToast("Tidak ada URL web di grup ini untuk dibookmark")
            return
        }
        viewModelScope.launch {
            gTabs.forEach { t ->
                repo.upsertBookmark(BookmarkItem(title = t.displayTitle, url = t.url, folder = g.name))
            }
        }
        showToast("${gTabs.size} tab disimpan ke folder bookmark \"${g.name}\"")
    }

    fun openBookmarkFolderAsGroup(folderName: String) {
        val items = _uiState.value.bookmarks.filter { it.folder == folderName }
        if (items.isEmpty()) return
        val wsId = _uiState.value.activeWorkspaceId
        val winId = _uiState.value.activeWindowId
        val g = TabGroup(name = folderName, colorHex = 0xFF3B82F6L, workspaceId = wsId, sortOrder = _uiState.value.groups.size)
        viewModelScope.launch {
            repo.upsertGroup(g)
            items.forEachIndexed { i, bm ->
                repo.upsertTab(
                    TabItem(
                        windowId = winId,
                        workspaceId = wsId,
                        groupId = g.id,
                        title = bm.title,
                        url = bm.url,
                        sortOrder = _uiState.value.allTabs.size + i
                    )
                )
            }
        }
        showToast("Folder \"$folderName\" (${items.size} tab) dibuka sebagai grup")
    }

    fun moveGroupToNewWindow(groupId: String) {
        val g = _uiState.value.groups.firstOrNull { it.id == groupId } ?: return
        val gTabs = _uiState.value.allTabs.filter { it.groupId == groupId }
        if (gTabs.isEmpty()) return
        val newWin = BrowserWindow(name = "Grup: ${g.name}")
        viewModelScope.launch {
            repo.upsertWindow(newWin)
            repo.upsertTabs(gTabs.map { it.copy(windowId = newWin.id) })
        }
        _uiState.update { it.copy(activeWindowId = newWin.id, activeTabId = gTabs.first().id) }
        showToast("Grup \"${g.name}\" dipindah ke jendela baru")
    }

    fun closeGroupWithUndo(groupId: String) {
        val g = _uiState.value.groups.firstOrNull { it.id == groupId } ?: return
        val gTabs = _uiState.value.allTabs.filter { it.groupId == groupId }
        if (gTabs.isEmpty()) return
        onGroupClosedUndoCallback?.invoke(
            ClosedGroupBackup(
                groupName = g.name,
                groupColorHex = g.colorHex,
                workspaceId = g.workspaceId,
                tabs = gTabs.map { it.displayTitle to it.url }
            )
        )
        gTabs.forEach { webViewPool.destroyTab(it.id) }
        viewModelScope.launch {
            repo.deleteTabs(gTabs.map { it.id })
            repo.deleteGroup(groupId)
        }
        showToast("Grup \"${g.name}\" (${gTabs.size} tab) ditutup")
    }

    fun restoreClosedGroupBackup(backup: ClosedGroupBackup) {
        val winId = _uiState.value.activeWindowId
        val g = TabGroup(name = backup.groupName, colorHex = backup.groupColorHex, workspaceId = backup.workspaceId)
        viewModelScope.launch {
            repo.upsertGroup(g)
            backup.tabs.forEachIndexed { idx, (t, u) ->
                repo.upsertTab(
                    TabItem(
                        windowId = winId,
                        workspaceId = backup.workspaceId,
                        groupId = g.id,
                        title = t,
                        url = u,
                        sortOrder = _uiState.value.allTabs.size + idx
                    )
                )
            }
        }
        showToast("Grup \"${backup.groupName}\" dipulihkan")
    }

    fun hibernateWorkspaceTabs(workspaceId: String, silent: Boolean = false) {
        val ps = powerSettingsProvider()
        val targets = _uiState.value.allTabs.filter {
            it.workspaceId == workspaceId &&
                !it.isHibernated &&
                it.url != HOME_URL &&
                !it.isPlayingAudio &&
                !PowerTabEngine.isHostAwakeWhitelisted(it.url, ps.awakeWhitelistDomains)
        }
        targets.forEach {
            webViewPool.hibernate(it.id)
            updateTabField(it.id, persist = true) { t -> t.copy(isHibernated = true) }
        }
        if (!silent) showToast("${targets.size} tab di ruang kerja ditidurkan")
    }

    fun restoreSessionFromJson(tabsJson: String, merge: Boolean) {
        val arr = runCatching { JSONArray(tabsJson) }.getOrNull() ?: return
        val winId = _uiState.value.activeWindowId
        val wsId = _uiState.value.activeWorkspaceId
        viewModelScope.launch {
            if (!merge) {
                val curIds = _uiState.value.currentWindowTabs.map { it.id }
                curIds.forEach { webViewPool.destroyTab(it) }
                repo.deleteTabs(curIds)
            }
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                repo.upsertTab(
                    TabItem(
                        windowId = winId,
                        workspaceId = obj.optString("workspaceId", wsId),
                        containerId = obj.optString("containerId", DefaultContainers.PERSONAL.id),
                        title = obj.optString("title", "Tab"),
                        url = obj.optString("url", HOME_URL),
                        isPinned = obj.optBoolean("isPinned", false),
                        sortOrder = _uiState.value.allTabs.size + i
                    )
                )
            }
        }
        showToast("${arr.length()} tab dipulihkan (${if (merge) "digabung" else "mengganti sesi"})")
    }

    fun launchTemplateUrls(urls: List<String>, workspaceId: String) {
        urls.forEachIndexed { idx, u ->
            createTab(url = u, switchTo = idx == 0, workspaceIdOverride = workspaceId)
        }
        showToast("${urls.size} tab templat dibuka")
    }

    fun clearRecentlyClosedList() {
        viewModelScope.launch { repo.clearRecentlyClosed() }
        showToast("Daftar tab tertutup dibersihkan")
    }

    fun muteAllTabsGlobally() {
        val anyUnmuted = _uiState.value.allTabs.any { !it.isMuted }
        val targetMute = anyUnmuted
        _uiState.value.allTabs.forEach { tab ->
            webViewPool.setMuted(tab.id, targetMute)
            updateTabField(tab.id, persist = true) { it.copy(isMuted = targetMute) }
        }
        showToast(if (targetMute) "Seluruh audio di semua tab dibisukan" else "Audio semua tab diaktifkan")
    }

    fun switchWorkspaceRelative(delta: Int) {
        val list = _uiState.value.workspaces
        if (list.size <= 1) return
        val curIdx = list.indexOfFirst { it.id == _uiState.value.activeWorkspaceId }.coerceAtLeast(0)
        val nextIdx = ((curIdx + delta) % list.size + list.size) % list.size
        switchWorkspace(list[nextIdx].id)
    }

    fun jumpToTabIndex(oneBasedIndex: Int) {
        val tabs = _uiState.value.currentWindowTabs
        if (tabs.isEmpty()) return
        val target = if (oneBasedIndex >= 9) tabs.last()
        else tabs.getOrNull(oneBasedIndex - 1) ?: return
        selectTab(target.id)
    }

    fun handleDoubleClickTab(tab: TabItem) {
        when (powerSettingsProvider().doubleClickTabAction) {
            DoubleClickTabAction.NONE -> Unit
            DoubleClickTabAction.CLOSE -> closeTab(tab.id)
            DoubleClickTabAction.RELOAD -> webViewPool.reload(tab.id, bypassCache = false)
            DoubleClickTabAction.HIBERNATE -> toggleHibernate(tab.id)
            DoubleClickTabAction.DUPLICATE -> duplicateTab(tab.id)
        }
    }

    fun purgeHistoryByKeyword(keyword: String) {
        val q = keyword.trim()
        if (q.isBlank()) return
        val targets = _uiState.value.history.filter {
            it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true)
        }
        viewModelScope.launch {
            targets.forEach { repo.deleteHistory(it.id) }
        }
        showToast("${targets.size} entri riwayat berisi '$q' dihapus")
    }

    fun executeFullNuclearDataWipe() {
        perTabRefreshJobs.values.forEach { it.cancel() }
        perTabRefreshJobs.clear()
        webViewPool.destroyAll()
        viewModelScope.launch {
            val allTabIds = _uiState.value.allTabs.map { it.id }
            repo.deleteTabs(allTabIds)
            repo.clearHistory()
            repo.clearRecentlyClosed()
            _uiState.value.bookmarks.forEach { repo.deleteBookmark(it.id) }
            _uiState.value.savedSessions.forEach { repo.deleteSession(it.id) }
            val fresh = TabItem(windowId = _uiState.value.activeWindowId, workspaceId = _uiState.value.activeWorkspaceId, url = HOME_URL)
            repo.upsertTab(fresh)
            _uiState.update { it.copy(activeTabId = fresh.id, activeSheet = ActiveSheet.None) }
            showToast("Nuclear Data Wipe selesai — sesi bersih dimulai")
        }
    }

    fun triggerEmergencyKillSwitch() {
        perTabRefreshJobs.values.forEach { it.cancel() }
        perTabRefreshJobs.clear()
        val killed = webViewPool.emergencyKillAllRenderers()
        viewModelScope.launch {
            _uiState.value.allTabs.forEach { tab ->
                if (tab.isLoading || !tab.isHibernated) {
                    repo.upsertTab(tab.copy(isLoading = false, isHibernated = tab.url != HOME_URL))
                }
            }
        }
        showToast("Emergency Kill-Switch: $killed proses perender & jaringan tab dihentikan")
    }

    override fun onCleared() {
        super.onCleared()
        perTabRefreshJobs.values.forEach { it.cancel() }
        webViewPool.destroyAll()
    }
}
