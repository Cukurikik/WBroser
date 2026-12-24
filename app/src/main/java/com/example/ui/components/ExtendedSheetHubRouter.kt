package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserUiState
import com.example.browser.BrowserViewModel
import com.example.data.ActiveSheet
import com.example.data.HOME_URL
import com.example.dataprivacy.domain.DataPrivacyEngine
import com.example.dataprivacy.presentation.DataPrivacyHubSheetContent
import com.example.dataprivacy.presentation.DataPrivacyViewModel
import com.example.docstudio.domain.DocStudioEngine
import com.example.docstudio.presentation.DocStudioHubSheetContent
import com.example.docstudio.presentation.DocStudioViewModel
import com.example.library.presentation.LibraryViewModel
import com.example.privacy.domain.DnsProvider
import com.example.privacy.presentation.PrivacyViewModel
import com.example.render.presentation.RenderHubSheetContent
import com.example.render.presentation.RenderViewModel
import com.example.securityhardening.presentation.SecurityHardeningHubSheetContent
import com.example.securityhardening.presentation.SecurityHardeningViewModel
import com.example.tabs.presentation.PowerTabHubSheetContent
import com.example.tabs.presentation.PowerTabViewModel
import com.example.webstd.domain.WebStandardsEngine
import com.example.webstd.presentation.WebStandardsHubSheetContent
import com.example.webstd.presentation.WebStandardsViewModel
import org.json.JSONObject

@Composable
fun ExtendedSheetHubContent(
    sheet: ActiveSheet,
    state: BrowserUiState,
    currentHost: String,
    clipboardSnapshot: String,
    viewModel: BrowserViewModel,
    privacyViewModel: PrivacyViewModel,
    libraryViewModel: LibraryViewModel,
    renderViewModel: RenderViewModel,
    webStandardsViewModel: WebStandardsViewModel,
    powerTabViewModel: PowerTabViewModel,
    dataPrivacyViewModel: DataPrivacyViewModel,
    securityHardeningViewModel: SecurityHardeningViewModel,
    docStudioViewModel: DocStudioViewModel,
    onExportSessionText: (filename: String, content: String) -> Unit,
    onExportDataPrivacyText: (filename: String, content: String) -> Unit,
    onPickPdfFile: () -> Unit,
    onPickAnyDocument: () -> Unit,
    onExportPdfBytes: (filename: String, bytes: ByteArray) -> Unit,
    onExportDocTextFile: (filename: String, content: String) -> Unit
) {
    val context = LocalContext.current
    val privacyState by privacyViewModel.state.collectAsStateWithLifecycle()
    val libState by libraryViewModel.state.collectAsStateWithLifecycle()
    val renderState by renderViewModel.state.collectAsStateWithLifecycle()
    val webStdState by webStandardsViewModel.state.collectAsStateWithLifecycle()
    val powerState by powerTabViewModel.state.collectAsStateWithLifecycle()
    val dpState by dataPrivacyViewModel.state.collectAsStateWithLifecycle()
    val secState by securityHardeningViewModel.state.collectAsStateWithLifecycle()
    val docState by docStudioViewModel.state.collectAsStateWithLifecycle()
    val docRenderedBitmaps by docStudioViewModel.renderedBitmaps.collectAsStateWithLifecycle()
    val docComicBitmap by docStudioViewModel.comicPageBitmap.collectAsStateWithLifecycle()

    when (sheet) {
        is ActiveSheet.RenderHub -> RenderHubSheetContent(
            initialTab = sheet.initialTab,
            renderState = renderState,
            currentHost = currentHost,
            viewModel = renderViewModel,
            onPollActiveTabMetrics = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.pollRenderMetrics(tab.id)
                    renderViewModel.showBanner("Metrik DOM & GPU tab aktif diperbarui")
                } else {
                    renderViewModel.refreshDiagnostics()
                    renderViewModel.showBanner("Diagnostik perangkat diperbarui (buka halaman web untuk metrik DOM)")
                }
            },
            onTriggerPrintOrVectorPdf = {
                val tab = state.activeTab
                if (tab != null && tab.url != HOME_URL) {
                    viewModel.dismissSheet()
                    val ok = viewModel.webViewPool.printTabWithRenderOptions(
                        tabId = tab.id,
                        jobName = tab.displayTitle,
                        paperSize = renderState.settings.printPaperSize,
                        orientation = renderState.settings.printOrientation
                    )
                    if (!ok) renderViewModel.showBanner("Gagal memulai layanan cetak sistem")
                } else {
                    renderViewModel.showBanner("Buka halaman web terlebih dahulu untuk mencetak PDF vektor")
                }
            },
            onDismiss = { viewModel.dismissSheet() }
        )

        is ActiveSheet.WebStandardsHub -> WebStandardsHubSheetContent(
            initialTab = sheet.initialTab,
            webStdState = webStdState,
            viewModel = webStandardsViewModel,
            onRunComplianceSuite = {
                val tab = state.activeTab
                if (tab != null && tab.url != HOME_URL) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, WebStandardsEngine.COMPLIANCE_PROBE_JS) { raw ->
                        if (raw.isNotBlank()) webStandardsViewModel.ingestProbeResults(raw)
                        else webStandardsViewModel.showBanner("Halaman aktif tidak mengembalikan hasil probe")
                    }
                } else {
                    webStandardsViewModel.showBanner("Buka halaman web terlebih dahulu untuk menguji dukungan API di mesin WebView")
                }
            },
            onRunJsBenchmark = {
                val tab = state.activeTab
                if (tab != null && tab.url != HOME_URL) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, WebStandardsEngine.MICRO_BENCHMARK_JS) { raw ->
                        if (raw.isNotBlank()) webStandardsViewModel.ingestBenchmarkResult(raw)
                        else webStandardsViewModel.showBanner("Benchmark JS gagal dieksekusi pada tab ini")
                    }
                } else {
                    webStandardsViewModel.showBanner("Buka halaman web terlebih dahulu untuk menjalankan benchmark JS")
                }
            },
            onPollCspViolations = {
                val tab = state.activeTab
                if (tab != null && tab.url != HOME_URL) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, "JSON.stringify(window.__wbCspViolations || [])") { raw ->
                        webStandardsViewModel.ingestCspViolations(raw, currentHost.ifBlank { "halaman" })
                        webStandardsViewModel.showBanner("Laporan pelanggaran CSP tab aktif disegarkan")
                    }
                } else {
                    webStandardsViewModel.showBanner("Buka halaman web untuk memeriksa laporan pelanggaran CSP")
                }
            },
            onDismiss = { viewModel.dismissSheet() }
        )

        is ActiveSheet.PowerTabHub -> PowerTabHubSheetContent(
            initialTab = sheet.initialTab,
            powerState = powerState,
            allTabs = state.allTabs,
            windowTabs = state.currentWindowTabs,
            activeTab = state.activeTab,
            groups = state.groups,
            workspaces = state.workspaces,
            windows = state.windows,
            activeWindowId = state.activeWindowId,
            activeWorkspaceId = state.activeWorkspaceId,
            savedSessions = state.savedSessions,
            recentlyClosed = state.recentlyClosed,
            bookmarkFolders = state.bookmarks.map { it.folder }.filter { it.isNotBlank() }.distinct(),
            tileLayout = state.tileLayout,
            viewModel = powerTabViewModel,
            onSelectTab = { viewModel.selectTab(it); viewModel.dismissSheet() },
            onCloseTab = { viewModel.closeTab(it) },
            onHibernateTab = { tid ->
                val target = state.allTabs.firstOrNull { it.id == tid }
                if (target != null && !target.isHibernated) viewModel.toggleHibernate(tid)
            },
            onHibernateAllInactive = { viewModel.hibernateInactiveTabs() },
            onUnloadTabGroup = { viewModel.unloadTabGroup(it) },
            onAutoGroupByDomain = { viewModel.autoGroupTabsByDomain() },
            onSortTabs = { viewModel.sortCurrentTabs(it) },
            onSetTabRefreshInterval = { tid, sec -> viewModel.setAutoRefreshForTab(tid, sec) },
            onStopAllAutoRefresh = { viewModel.stopAllAutoRefresh() },
            onToggleMuteTab = { viewModel.toggleMuteTab(it) },
            onMoveTabToWindow = { tid, wid -> viewModel.moveTabToWindow(tid, wid) },
            onMoveTabToWorkspace = { tid, wsid -> viewModel.moveTabToWorkspace(tid, wsid) },
            onRenameGroup = { gid, name -> viewModel.renameGroupInline(gid, name) },
            onSaveGroupAsBookmarkFolder = { viewModel.saveGroupAsBookmarkFolder(it) },
            onOpenBookmarkFolderAsGroup = { viewModel.openBookmarkFolderAsGroup(it) },
            onMoveGroupToNewWindow = { viewModel.moveGroupToNewWindow(it) },
            onCloseGroupWithUndo = { viewModel.closeGroupWithUndo(it) },
            onUndoCloseGroup = {
                powerState.lastClosedGroup?.let {
                    viewModel.restoreClosedGroupBackup(it)
                    powerTabViewModel.clearClosedGroupBackup()
                }
            },
            onUndoLastTabMove = {
                powerState.lastUndoMove?.let {
                    viewModel.undoTabMove(it)
                    powerTabViewModel.clearUndoMove()
                }
            },
            onHibernateWorkspace = { viewModel.hibernateWorkspaceTabs(it) },
            onSwitchWorkspace = { viewModel.switchWorkspace(it) },
            onSetTileLayout = { viewModel.setTileLayout(it) },
            onSwapSplitPanes = { viewModel.swapSplitPanes() },
            onDetachSplitPane = { viewModel.detachSplitPane(it) },
            onTileActiveStack = { viewModel.tileAllInActiveStack() },
            onMergeAllWindows = { viewModel.mergeAllWindows() },
            onRestoreTabsJson = { json, merge -> viewModel.restoreSessionFromJson(json, merge) },
            onLaunchTemplateUrls = { urls, wsId -> viewModel.launchTemplateUrls(urls, wsId) },
            onImportUrlTextList = { viewModel.openMultipleUrls(it) },
            onExportSessionText = onExportSessionText,
            onReopenClosedTab = { viewModel.reopenClosedTab(it) },
            onClearRecentlyClosed = { viewModel.clearRecentlyClosedList() },
            onDismiss = { viewModel.dismissSheet() }
        )

        is ActiveSheet.DataPrivacyHub -> DataPrivacyHubSheetContent(
            initialTab = sheet.initialTab,
            dpState = dpState,
            activeUrl = state.activeTab?.url ?: HOME_URL,
            clipboardUrlText = clipboardSnapshot,
            viewModel = dataPrivacyViewModel,
            onRefreshInspection = {
                val tab = state.activeTab
                dataPrivacyViewModel.refreshForActivePage(
                    url = tab?.url.orEmpty(),
                    containerId = tab?.containerId ?: "default",
                    trackersBlocked = privacyState.stats.trackersBlocked,
                    historyCount = state.history.size,
                    downloadsCount = libState.downloads.size,
                    openUrls = state.allTabs.map { it.url }
                )
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, DataPrivacyEngine.INSPECT_SITE_STORAGE_JS) { raw ->
                        dataPrivacyViewModel.ingestSiteStorageInspection(currentHost.ifBlank { "halaman" }, raw)
                        dataPrivacyViewModel.showBanner("Pemindaian LocalStorage, IndexedDB & PWA selesai")
                    }
                } else {
                    dataPrivacyViewModel.showBanner("Data cookie & ukuran lokal diperbarui")
                }
            },
            onRemoveLocalStorageKey = { key ->
                state.activeTab?.let { t ->
                    viewModel.webViewPool.evaluateCustomJs(t.id, DataPrivacyEngine.buildRemoveLocalStorageKeyJs(key)) {
                        viewModel.webViewPool.evaluateCustomJs(t.id, DataPrivacyEngine.INSPECT_SITE_STORAGE_JS) { raw ->
                            dataPrivacyViewModel.ingestSiteStorageInspection(currentHost, raw)
                        }
                    }
                }
            },
            onClearSessionStorage = {
                state.activeTab?.let { t ->
                    viewModel.webViewPool.evaluateCustomJs(t.id, DataPrivacyEngine.CLEAR_SESSION_STORAGE_JS) {
                        dataPrivacyViewModel.showBanner("SessionStorage tab aktif dibersihkan")
                    }
                }
            },
            onClearCacheApi = {
                state.activeTab?.let { t ->
                    viewModel.webViewPool.evaluateCustomJs(t.id, DataPrivacyEngine.CLEAR_CACHE_API_JS) {
                        dataPrivacyViewModel.showBanner("Cache API PWA situs ini dihapus tanpa menghapus cookie login")
                    }
                }
            },
            onUnregisterServiceWorkers = {
                state.activeTab?.let { t ->
                    viewModel.webViewPool.evaluateCustomJs(t.id, DataPrivacyEngine.UNREGISTER_SW_JS) {
                        dataPrivacyViewModel.showBanner("Service Worker situs dibatalkan pendaftarannya")
                    }
                }
            },
            onCopyCleanCurrentUrl = {
                val raw = state.activeTab?.url ?: HOME_URL
                val clean = dataPrivacyViewModel.cleanUrlAndSave(raw)
                viewModel.copyToClipboard("URL Bersih", clean, "URL bersih disalin tanpa pelacak")
            },
            onOpenCleanClipboardUrl = { cleanUrl ->
                viewModel.dismissSheet()
                viewModel.createTab(url = cleanUrl, switchTo = true)
            },
            onPurgeHistoryByKeyword = { kw -> viewModel.purgeHistoryByKeyword(kw) },
            onClearDownloadHistoryOnly = { libraryViewModel.cleanCompletedDownloadHistory() },
            onClearDrmMediaLicenses = {
                viewModel.webViewPool.purgeSslAndDiskCache()
                dataPrivacyViewModel.showBanner("Cache lisensi media DRM sementara dibersihkan")
            },
            onPurgeSslSessionCache = {
                viewModel.webViewPool.purgeSslAndDiskCache()
                dataPrivacyViewModel.showBanner("Cache sesi SSL/TLS dikosongkan untuk jabat tangan baru")
            },
            onResetSitePermissions = { host ->
                privacyViewModel.resetSitePermissions(host)
                dataPrivacyViewModel.showBanner("Izin situs '$host' direset ke Tanya Setiap Kali")
            },
            onEncryptProfileVaultNow = { pass ->
                val summary = JSONObject().apply {
                    put("tabs", state.allTabs.size)
                    put("bookmarks", state.bookmarks.size)
                    put("history", state.history.size)
                    put("ts", System.currentTimeMillis())
                }.toString()
                dataPrivacyViewModel.encryptLocalProfileVault(pass, summary)
            },
            onExportTextFile = onExportDataPrivacyText,
            onNuclearWipeConfirmed = {
                dataPrivacyViewModel.executeNuclearWipe()
                viewModel.executeFullNuclearDataWipe()
            },
            onDismiss = { viewModel.dismissSheet() }
        )

        is ActiveSheet.SecurityHardeningHub -> SecurityHardeningHubSheetContent(
            initialTab = sheet.initialTab,
            secState = secState,
            activeUrl = state.activeTab?.url ?: HOME_URL,
            httpsOnlyEnabled = privacyState.settings.httpsOnlyMode,
            dohEnabled = privacyState.settings.dnsProvider != DnsProvider.SYSTEM,
            viewModel = securityHardeningViewModel,
            onRefreshProcesses = {
                securityHardeningViewModel.refreshProcessMonitor(
                    tabs = state.allTabs,
                    liveTabIds = state.allTabs.filter { !it.isHibernated }.map { it.id }.toSet()
                )
            },
            onTriggerEmergencyKillSwitch = {
                viewModel.triggerEmergencyKillSwitch()
                securityHardeningViewModel.refreshProcessMonitor(
                    tabs = state.allTabs,
                    liveTabIds = emptySet()
                )
            },
            onDismiss = { viewModel.dismissSheet() }
        )

        is ActiveSheet.DocStudioHub -> DocStudioHubSheetContent(
            initialTab = sheet.initialTab,
            docState = docState,
            renderedBitmaps = docRenderedBitmaps,
            comicBitmap = docComicBitmap,
            activeTitle = state.activeTab?.displayTitle ?: "WBroser",
            activeUrl = state.activeTab?.url ?: HOME_URL,
            viewModel = docStudioViewModel,
            onPickPdfFile = onPickPdfFile,
            onExportPdfBytes = onExportPdfBytes,
            onDispatchPrintJob = {
                val tab = state.activeTab
                val title = tab?.displayTitle ?: "Dokumen_WBroser"
                val adapter = tab?.let { viewModel.webViewPool.createPrintAdapterForTab(it.id, title) }
                if (adapter != null) {
                    DocStudioEngine.dispatchSystemPrintJob(context, title, adapter, docState.printSettings)
                    docStudioViewModel.notifyPrintSpoolerSent(title)
                } else {
                    docStudioViewModel.showBanner("Buka halaman web aktif terlebih dahulu untuk mencetak")
                }
            },
            onSaveCleanArticlePdf = {
                val tab = state.activeTab
                val title = (tab?.displayTitle ?: "Artikel_Bersih").take(32)
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, DocStudioEngine.buildCleanArticleExportHtmlJs(true)) { raw ->
                        val html = runCatching { org.json.JSONTokener(raw).nextValue()?.toString().orEmpty() }.getOrDefault(raw)
                        if (html.isNotBlank()) {
                            viewModel.webViewPool.printHtmlDocument(title, html) { adapter ->
                                DocStudioEngine.dispatchSystemPrintJob(context, title, adapter, docState.printSettings)
                                docStudioViewModel.notifyPrintSpoolerSent(title)
                            }
                        }
                    }
                } else {
                    docStudioViewModel.showBanner("Buka artikel web terlebih dahulu untuk mengekspor PDF bersih")
                }
            },
            onSaveFullSingleLongPdf = {
                val tab = state.activeTab
                val title = (tab?.displayTitle ?: "Halaman_Penuh").take(32)
                val adapter = tab?.let { viewModel.webViewPool.createPrintAdapterForTab(it.id, "${title}_panjang") }
                if (adapter != null) {
                    val longSettings = docState.printSettings.copy(singleLongPdfMode = true, pageRangeExpr = "semua")
                    DocStudioEngine.dispatchSystemPrintJob(context, "${title}_panjang", adapter, longSettings)
                    docStudioViewModel.notifyPrintSpoolerSent("${title}_panjang")
                } else {
                    docStudioViewModel.showBanner("Buka halaman web terlebih dahulu")
                }
            },
            onPickAnyDocument = onPickAnyDocument,
            onExportTextFile = onExportDocTextFile,
            onExportMarkdownPdf = { title, html ->
                viewModel.webViewPool.printHtmlDocument(title, html) { adapter ->
                    DocStudioEngine.dispatchSystemPrintJob(context, title, adapter, docState.printSettings)
                    docStudioViewModel.notifyPrintSpoolerSent(title)
                }
            },
            onRunWebCopyAction = { mode ->
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, DocStudioEngine.buildSelectionActionJs(mode)) { raw ->
                        val txt = runCatching { org.json.JSONTokener(raw).nextValue()?.toString().orEmpty() }.getOrDefault(raw)
                        if (txt.isNotBlank()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("wbroser_sel", txt))
                            docStudioViewModel.showBanner("Hasil salinan ($mode) disalin ke papan klip")
                        } else {
                            docStudioViewModel.showBanner("Sorot teks atau tabel di halaman web terlebih dahulu")
                        }
                    }
                } else {
                    docStudioViewModel.showBanner("Buka halaman web aktif terlebih dahulu")
                }
            },
            onRunWebTextareaReplace = { find, replace ->
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, DocStudioEngine.buildTextareaFindReplaceJs(find, replace)) { raw ->
                        docStudioViewModel.showBanner("Penggantian teks pada textarea web selesai ($raw kecocokan)")
                    }
                } else {
                    docStudioViewModel.showBanner("Buka halaman web dengan kolom teks terlebih dahulu")
                }
            },
            onCopyToClipboard = { text, banner ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("wbroser_doc", text))
                docStudioViewModel.showBanner(banner)
            },
            onDismiss = { viewModel.dismissSheet() }
        )

        else -> Unit
    }
}
