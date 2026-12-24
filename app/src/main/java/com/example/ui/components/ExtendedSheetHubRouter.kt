package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.downloadpro.domain.DownloadProEngine
import com.example.downloadpro.presentation.DownloadProHubSheetContent
import com.example.downloadpro.presentation.DownloadProViewModel
import com.example.vaultpro.domain.VaultProEngine
import com.example.vaultpro.presentation.VaultProHubSheetContent
import com.example.vaultpro.presentation.VaultProViewModel
import com.example.a11ypro.domain.A11yProEngine
import com.example.a11ypro.presentation.A11yProHubSheetContent
import com.example.a11ypro.presentation.A11yProViewModel
import com.example.mobilepro.domain.MobileProEngine
import com.example.mobilepro.presentation.MobileProHubSheetContent
import com.example.mobilepro.presentation.MobileProViewModel
import com.example.commpro.domain.CommProEngine
import com.example.commpro.presentation.CommProHubSheetContent
import com.example.commpro.presentation.CommProViewModel
import com.example.kernelpro.presentation.KernelProHubSheetContent
import com.example.kernelpro.presentation.KernelProViewModel
import com.example.mediapro.domain.MediaProEngine
import com.example.mediapro.presentation.MediaProHubSheetContent
import com.example.mediapro.presentation.MediaProViewModel
import com.example.gpupro.domain.GpuJsInjector
import com.example.gpupro.presentation.GpuProHubSheetContent
import com.example.gpupro.presentation.GpuProViewModel
import com.example.scriptpro.domain.ScriptProEngine
import com.example.scriptpro.presentation.ScriptProHubSheetContent
import com.example.scriptpro.presentation.ScriptProViewModel
import com.example.enterprise.presentation.EnterpriseHubSheetContent
import com.example.enterprise.presentation.EnterpriseViewModel
import com.example.library.presentation.LibraryViewModel
import com.example.omniboxpro.presentation.OmniboxProHubSheetContent
import com.example.omniboxpro.presentation.OmniboxProViewModel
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
    omniboxProViewModel: OmniboxProViewModel,
    enterpriseViewModel: EnterpriseViewModel,
    downloadProViewModel: DownloadProViewModel,
    onExportSessionText: (filename: String, content: String) -> Unit,
    onExportDataPrivacyText: (filename: String, content: String) -> Unit,
    onPickPdfFile: () -> Unit,
    onPickAnyDocument: () -> Unit,
    onExportPdfBytes: (filename: String, bytes: ByteArray) -> Unit,
    onExportDocTextFile: (filename: String, content: String) -> Unit,
    onExportOmniboxJson: (filename: String, content: String) -> Unit,
    onImportOmniboxEnginesJson: () -> Unit,
    onImportOmniboxKeybindingsJson: () -> Unit,
    onExportEnterpriseFile: (filename: String, mimeType: String, content: String) -> Unit,
    onImportDownloadBatchFile: () -> Unit,
    onExportDownloadFile: (filename: String, content: String) -> Unit,
    vaultProViewModel: VaultProViewModel,
    onImportVaultCsvOrJson: () -> Unit,
    onInspectVaultKdbx: () -> Unit,
    onPickVaultClientCert: () -> Unit,
    onExportVaultFile: (filename: String, content: String) -> Unit,
    a11yProViewModel: A11yProViewModel,
    mobileProViewModel: MobileProViewModel,
    commProViewModel: CommProViewModel,
    kernelProViewModel: KernelProViewModel,
    mediaProViewModel: MediaProViewModel,
    gpuProViewModel: GpuProViewModel,
    scriptProViewModel: ScriptProViewModel
) {
    val context = LocalContext.current

    var pendingA11yExportContent by remember { mutableStateOf("") }
    val a11yExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && pendingA11yExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingA11yExportContent.toByteArray(Charsets.UTF_8)) }
                a11yProViewModel.showBanner("Berkas aksesibilitas berhasil diekspor.")
            }.onFailure { a11yProViewModel.showBanner("Gagal mengekspor berkas.") }
        }
    }
    val a11yProfileImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { a11yProViewModel.importProfileJson(it) }
        }
    }
    var pendingMobileZipBytes by remember { mutableStateOf<ByteArray?>(null) }
    val mobileZipExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val bytes = pendingMobileZipBytes
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                mobileProViewModel.showBanner("Cadangan portabel (.zip) berhasil disimpan.")
            }.onFailure { mobileProViewModel.showBanner("Gagal menyimpan berkas ZIP.") }
        }
    }
    var pendingCommExportContent by remember { mutableStateOf("") }
    val commExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingCommExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingCommExportContent.toByteArray(Charsets.UTF_8)) }
                commProViewModel.showStatus("Berkas berhasil diekspor.")
            }.onFailure { commProViewModel.showStatus("Gagal menyimpan berkas ekspor.") }
        }
    }
    val commIcsImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { commProViewModel.importIcs(it) }
        }
    }
    val commVcfImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { commProViewModel.importVcf(it) }
        }
    }
    val commOpmlImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { commProViewModel.importOpml(it) }
        }
    }
    var pendingKernelJsonContent by remember { mutableStateOf("") }
    val kernelJsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && pendingKernelJsonContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingKernelJsonContent.toByteArray(Charsets.UTF_8)) }
                kernelProViewModel.showStatus("Laporan diagnostik & trace JSON disimpan.")
            }.onFailure { kernelProViewModel.showStatus("Gagal menyimpan berkas JSON.") }
        }
    }
    val mediaProLocalFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) mediaProViewModel.inspectLocalMediaUri(uri)
    }
    val mediaProSubtitleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.let { mediaProViewModel.importSubtitlesBytes(it) }
        }
    }
    var pendingMediaProJsonContent by remember { mutableStateOf("") }
    val mediaProJsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && pendingMediaProJsonContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingMediaProJsonContent.toByteArray(Charsets.UTF_8)) }
                mediaProViewModel.showStatus("Laporan media-internals JSON disimpan.")
            }.onFailure { mediaProViewModel.showStatus("Gagal menyimpan berkas JSON.") }
        }
    }
    var pendingGpuReportContent by remember { mutableStateOf("") }
    val gpuReportExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingGpuReportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingGpuReportContent.toByteArray(Charsets.UTF_8)) }
                gpuProViewModel.showStatus("Laporan diagnostik GPU berhasil disimpan.")
            }.onFailure { gpuProViewModel.showStatus("Gagal menyimpan laporan GPU.") }
        }
    }
    val scriptPackagePickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "paket.zip" } ?: "paket.zip"
            runCatching {
                context.contentResolver.openInputStream(uri)?.let { stream ->
                    scriptProViewModel.inspectPackageStream(fileName, stream)
                } ?: scriptProViewModel.setStatus("Tidak dapat membuka berkas paket.")
            }.onFailure { scriptProViewModel.setStatus("Gagal membaca paket lokal.") }
        }
    }
    var pendingScriptExportContent by remember { mutableStateOf("") }
    val scriptTextExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingScriptExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingScriptExportContent.toByteArray(Charsets.UTF_8)) }
                scriptProViewModel.setStatus("Berkas skrip/diagnostik berhasil diekspor.")
            }.onFailure { scriptProViewModel.setStatus("Gagal mengekspor berkas.") }
        }
    }

    val onExportA11yFile: (String, String) -> Unit = { name, content ->
        pendingA11yExportContent = content
        a11yExportLauncher.launch(name)
    }
    val onImportA11yProfile: () -> Unit = { a11yProfileImportLauncher.launch(arrayOf("application/json", "*/*")) }
    val onExportMobileZip: (String, ByteArray) -> Unit = { name, bytes ->
        pendingMobileZipBytes = bytes
        mobileZipExportLauncher.launch(name)
    }
    val onExportCommText: (String, String) -> Unit = { name, content ->
        pendingCommExportContent = content
        commExportLauncher.launch(name)
    }
    val onImportCommIcs: () -> Unit = { commIcsImportLauncher.launch(arrayOf("text/calendar", "*/*")) }
    val onImportCommVcf: () -> Unit = { commVcfImportLauncher.launch(arrayOf("text/vcard", "text/x-vcard", "*/*")) }
    val onImportCommOpml: () -> Unit = { commOpmlImportLauncher.launch(arrayOf("text/xml", "application/xml", "*/*")) }
    val onExportKernelJson: (String, String) -> Unit = { name, content ->
        pendingKernelJsonContent = content
        kernelJsonExportLauncher.launch(name)
    }
    val onPickMediaProLocalFile: () -> Unit = { mediaProLocalFileLauncher.launch(arrayOf("audio/*", "video/*", "*/*")) }
    val onPickMediaProSubtitleFile: () -> Unit = { mediaProSubtitleLauncher.launch(arrayOf("text/vtt", "application/x-subrip", "application/ttml+xml", "text/plain", "*/*")) }
    val onExportMediaProJson: (String, String) -> Unit = { name, content ->
        pendingMediaProJsonContent = content
        mediaProJsonExportLauncher.launch(name)
    }
    val onExportGpuReport: (String, String) -> Unit = { name, content ->
        pendingGpuReportContent = content
        gpuReportExportLauncher.launch(name)
    }
    val onPickScriptPackageZip: () -> Unit = {
        scriptPackagePickLauncher.launch(arrayOf("application/zip", "application/x-chrome-extension", "application/x-xpinstall", "*/*"))
    }
    val onExportScriptText: (String, String) -> Unit = { name, content ->
        pendingScriptExportContent = content
        scriptTextExportLauncher.launch(name)
    }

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
    val omniProState by omniboxProViewModel.state.collectAsStateWithLifecycle()
    val enterpriseState by enterpriseViewModel.state.collectAsStateWithLifecycle()
    val dlProState by downloadProViewModel.state.collectAsStateWithLifecycle()
    val vaultProState by vaultProViewModel.state.collectAsStateWithLifecycle()
    val a11yProState by a11yProViewModel.state.collectAsStateWithLifecycle()
    val mobileProState by mobileProViewModel.state.collectAsStateWithLifecycle()
    val commProState by commProViewModel.state.collectAsStateWithLifecycle()
    val kernelProState by kernelProViewModel.state.collectAsStateWithLifecycle()
    val mediaProState by mediaProViewModel.state.collectAsStateWithLifecycle()
    val gpuProState by gpuProViewModel.state.collectAsStateWithLifecycle()
    val scriptProState by scriptProViewModel.uiState.collectAsStateWithLifecycle()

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

        is ActiveSheet.OmniboxProHub -> OmniboxProHubSheetContent(
            state = omniProState,
            initialTab = sheet.initialTab,
            onUpdateSettings = { omniboxProViewModel.updateSettings(it) },
            onAddOrUpdateEngine = { omniboxProViewModel.addOrUpdateEngine(it) },
            onDeleteEngine = { omniboxProViewModel.deleteEngine(it) },
            onSetDefaultEngine = { omniboxProViewModel.setDefaultEngine(it) },
            onAcceptOpenSearch = { omniboxProViewModel.acceptDiscoveredOpenSearch() },
            onDismissOpenSearch = { omniboxProViewModel.dismissDiscoveredOpenSearch() },
            onAddPinnedDomain = { pfx, title, url -> omniboxProViewModel.addPinnedDomain(pfx, title, url) },
            onRemovePinnedDomain = { omniboxProViewModel.removePinnedDomain(it) },
            onClearSearchHistory = { omniboxProViewModel.clearSearchHistory() },
            onAddGesture = { pat, lbl, act -> omniboxProViewModel.addOrUpdateGesture(pat, lbl, act) },
            onDeleteGesture = { omniboxProViewModel.deleteGesture(it) },
            onTriggerGestureAction = { act ->
                when (act) {
                    "back" -> viewModel.goBack()
                    "forward" -> viewModel.goForward()
                    "reload" -> viewModel.reload(false)
                    "new_tab" -> viewModel.createTab()
                    "close_tab" -> state.activeTab?.let { viewModel.closeTab(it.id) }
                    "scroll_top" -> state.activeTab?.let { viewModel.webViewPool.evaluateCustomJs(it.id, "window.scrollTo({top:0,behavior:'smooth'})") {} }
                    "scroll_bottom" -> state.activeTab?.let { viewModel.webViewPool.evaluateCustomJs(it.id, "window.scrollTo({top:document.body.scrollHeight,behavior:'smooth'})") {} }
                }
            },
            onUpdateKeybinding = { id, sc -> omniboxProViewModel.updateKeybinding(id, sc) },
            onResetKeybindings = { omniboxProViewModel.resetKeybindingsAndGestures() },
            onExportEnginesJson = {
                onExportOmniboxJson("wbroser_search_engines.json", omniboxProViewModel.exportEnginesJson())
            },
            onImportEnginesJson = onImportOmniboxEnginesJson,
            onExportKeybindingsJson = {
                onExportOmniboxJson("wbroser_keybindings_gestures.json", omniboxProViewModel.exportKeybindingsJson())
            },
            onImportKeybindingsJson = onImportOmniboxKeybindingsJson,
            onDismissBanner = { omniboxProViewModel.showBanner(null) },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.EnterpriseHub -> EnterpriseHubSheetContent(
            state = enterpriseState,
            initialTab = sheet.initialTab,
            onUpdateConfig = { enterpriseViewModel.updateConfig(it) },
            onReloadPolicies = { enterpriseViewModel.reloadPolicies() },
            onOpenUrl = { url ->
                viewModel.dismissSheet()
                state.activeTab?.let { viewModel.navigateTab(it.id, url) } ?: viewModel.createTab(url)
            },
            onAddManagedBookmark = { t, u -> enterpriseViewModel.addManagedBookmark(t, u) },
            onRemoveManagedBookmark = { enterpriseViewModel.removeManagedBookmark(it) },
            onLockSessionNow = {
                viewModel.dismissSheet()
                enterpriseViewModel.setSessionLocked(true)
            },
            onTestUrlPolicy = { enterpriseViewModel.testUrlPolicy(it) },
            onScanDlpSample = { enterpriseViewModel.scanDlpSample(it) },
            onAddClientCertRule = { d, i -> enterpriseViewModel.addClientCertRule(d, i) },
            onRemoveClientCertRule = { enterpriseViewModel.removeClientCertRule(it) },
            onValidatePolicyJson = { enterpriseViewModel.validatePolicyJson(it) },
            onExportFile = onExportEnterpriseFile,
            onGetAdmx = { enterpriseViewModel.exportAdmx() },
            onGetAdml = { enterpriseViewModel.exportAdml() },
            onGetMacPlist = { enterpriseViewModel.exportMacPlist() },
            onGetLinuxJson = { enterpriseViewModel.exportLinuxJson() },
            onGetDualBrowserXml = { enterpriseViewModel.exportDualBrowserXml() },
            onGetAuditJson = { enterpriseViewModel.exportAuditJson() },
            onGetComplianceReport = { enterpriseViewModel.exportComplianceReport() },
            onClearAuditLogs = { enterpriseViewModel.clearAuditLogs() },
            onDismissBanner = { enterpriseViewModel.showBanner(null) },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.DownloadProHub -> DownloadProHubSheetContent(
            state = dlProState,
            initialTab = sheet.initialTab,
            onEnqueueUrl = { url, priority, checksum ->
                downloadProViewModel.enqueueDownload(url = url, priority = priority, expectedChecksum = checksum)
            },
            onEnqueueBatch = { urls -> downloadProViewModel.enqueueBatch(urls) },
            onStart = { downloadProViewModel.startItem(it) },
            onPause = { downloadProViewModel.pauseItem(it) },
            onPauseAll = { downloadProViewModel.pauseAll() },
            onResumeAll = { downloadProViewModel.resumeAll() },
            onRetryAllFailed = { downloadProViewModel.retryAllFailed() },
            onCancel = { id, deletePartial -> downloadProViewModel.cancelItem(id, deletePartial) },
            onTogglePin = { downloadProViewModel.togglePinItem(it) },
            onSetPriority = { id, priority -> downloadProViewModel.setItemPriority(id, priority) },
            onUpdateNotes = { id, notes, tags -> downloadProViewModel.updateItemNotes(id, notes, tags) },
            onVerifyChecksum = { id, expected -> downloadProViewModel.verifyItemChecksum(id, expected) },
            onCopyText = { text, banner ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("wbroser_dl", text))
                downloadProViewModel.showBanner(banner)
            },
            onSetFilterStatus = { downloadProViewModel.setFilterStatus(it) },
            onSetSizeFilter = { downloadProViewModel.setSizeFilter(it) },
            onSetGroupMode = { downloadProViewModel.setGroupMode(it) },
            onSetSearchQuery = { downloadProViewModel.setSearchQuery(it) },
            onSendToAria2 = { url, filename -> downloadProViewModel.sendToAria2(url, filename) },
            onImportBatchFile = onImportDownloadBatchFile,
            onExtractLinksFromActiveTab = { regex ->
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, DownloadProEngine.buildLinkExtractorJs(regex)) { raw ->
                        downloadProViewModel.ingestExtractedLinks(raw)
                    }
                } else {
                    downloadProViewModel.showBanner("Buka halaman web aktif terlebih dahulu untuk mengekstrak tautan.")
                }
            },
            onExportFile = onExportDownloadFile,
            onGetHistoryCsv = { downloadProViewModel.exportHistoryCsv() },
            onGetHistoryHtml = { downloadProViewModel.exportHistoryHtml() },
            onGetHistoryJson = { downloadProViewModel.exportHistoryJson() },
            onGetFailedUrls = { downloadProViewModel.exportFailedUrls() },
            onUpdateSettings = { downloadProViewModel.updateSettings(it) },
            onAddDomainRule = { d, f -> downloadProViewModel.addDomainRule(d, f) },
            onRemoveDomainRule = { downloadProViewModel.removeDomainRule(it) },
            onClearLogs = { downloadProViewModel.clearLogs() },
            onDismissBanner = { downloadProViewModel.showBanner(null) },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.VaultProHub -> VaultProHubSheetContent(
            state = vaultProState,
            initialTab = sheet.initialTab,
            activeUrl = state.activeTab?.url ?: HOME_URL,
            onInitializeVault = { pw, seed -> vaultProViewModel.initializeVault(pw, seed) },
            onUnlockVault = { pw -> vaultProViewModel.unlockVault(pw) },
            onLockVault = { vaultProViewModel.lockVault() },
            onSetSearch = { vaultProViewModel.setSearchQuery(it) },
            onSetFilter = { vaultProViewModel.setFilterMode(it) },
            onSetSort = { vaultProViewModel.setSortMode(it) },
            onSetFolder = { vaultProViewModel.setSelectedFolder(it) },
            onToggleCompact = { vaultProViewModel.updateSettings { it.copy(compactView = !it.compactView) } },
            onUpsertEntry = { vaultProViewModel.upsertEntry(it) },
            onMoveToTrash = { vaultProViewModel.moveToTrash(it) },
            onRestoreFromTrash = { vaultProViewModel.restoreFromTrash(it) },
            onDeletePermanently = { vaultProViewModel.deletePermanently(it) },
            onTogglePin = { vaultProViewModel.togglePin(it) },
            onToggleSelect = { vaultProViewModel.toggleSelectEntry(it) },
            onClearSelection = { vaultProViewModel.clearSelection() },
            onBulkMove = { vaultProViewModel.bulkMoveToFolder(it) },
            onBulkDelete = { vaultProViewModel.bulkDeleteToTrash() },
            onBulkExportSelected = {
                onExportVaultFile("wbroser_vault_pilihan.csv", vaultProViewModel.buildPlainCsvExport(selectedOnly = true))
            },
            onCopySensitive = { label, value, banner -> vaultProViewModel.copySensitive(label, value, banner) },
            onAutofillEntry = { entry ->
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    val host = VaultProEngine.extractHost(entry.url.ifBlank { tab.url })
                    val js = VaultProEngine.buildVaultAutofillJs(
                        username = entry.username,
                        password = entry.password,
                        autoSubmit = vaultProState.settings.autoSubmitLoginForm,
                        blockCrossOrigin = vaultProState.settings.blockCrossOriginFill,
                        delayMs = vaultProState.settings.autofillDelayMs,
                        expectedOriginHost = host
                    )
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) { res ->
                        vaultProViewModel.markUsed(entry.id)
                        if (vaultProState.settings.autoCopyTotpOnFill && entry.totpSecret.isNotBlank()) {
                            val code = VaultProEngine.generateTotp(entry.totpSecret, entry.totpAlgorithm, entry.totpDigits, entry.totpPeriodSec)
                            vaultProViewModel.copySensitive("totp", code, "Kredensial diisi & kode 2FA disalin")
                        } else {
                            vaultProViewModel.showBanner(if (res.contains("BLOCKED")) "Diblokir: asal domain berbeda!" else "Kredensial diisikan ke halaman.")
                        }
                    }
                    viewModel.dismissSheet()
                } else {
                    vaultProViewModel.showBanner("Buka halaman login web terlebih dahulu untuk autofill.")
                }
            },
            onOpenUrl = { url ->
                viewModel.dismissSheet()
                state.activeTab?.let { viewModel.navigateTab(it.id, url) } ?: viewModel.createTab(url)
            },
            onToggleRecoveryUsed = { eid, cid -> vaultProViewModel.toggleRecoveryCodeUsed(eid, cid) },
            onAddTotp = { lbl, sec, alg, dig, per -> vaultProViewModel.addOrUpdateTotp(null, lbl, sec, alg, dig, per) },
            onRequestQrScan = {
                viewModel.dismissSheet()
                viewModel.openSheet(ActiveSheet.QrCode)
            },
            onCreatePasskey = { rp, user -> vaultProViewModel.createLocalPasskey(rp, user) },
            onRemovePasskey = { vaultProViewModel.removePasskey(it) },
            onExportPasskeys = { onExportVaultFile("wbroser_passkeys.json", vaultProViewModel.exportPasskeysJson()) },
            onPickClientCert = onPickVaultClientCert,
            onRemoveClientCert = { vaultProViewModel.removeClientCert(it) },
            onAddSshKey = { lbl, pub -> vaultProViewModel.addSshKey(lbl, pub) },
            onRemoveSshKey = { vaultProViewModel.removeSshKey(it) },
            onImportCsvOrJson = onImportVaultCsvOrJson,
            onInspectKdbx = onInspectVaultKdbx,
            onExportEncryptedVault = { pw -> onExportVaultFile("wbroser_vault_encrypted.json", vaultProViewModel.buildEncryptedVaultExport(pw)) },
            onExportPaperBackup = { onExportVaultFile("wbroser_vault_paper_backup.html", vaultProViewModel.buildPaperBackupHtml()) },
            onExportPlainCsvConfirmed = { masterPw, onDone ->
                vaultProViewModel.verifyMasterPasswordForAction(masterPw) { ok ->
                    if (ok) onExportVaultFile("wbroser_vault_plain.csv", vaultProViewModel.buildPlainCsvExport())
                    onDone(ok)
                }
            },
            onResolveConflict = { c, keepIncoming -> vaultProViewModel.resolveConflict(c, keepIncoming) },
            onRunHealthCheck = { vaultProViewModel.runHealthCheck() },
            onUpdateSettings = { vaultProViewModel.updateSettings(it) },
            onSetFallbackPin = { vaultProViewModel.setFallbackPin(it) },
            onDismissBanner = { vaultProViewModel.showBanner(null) },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.A11yProHub -> A11yProHubSheetContent(
            state = a11yProState,
            initialTab = sheet.initialTab,
            currentHost = currentHost,
            onUpdateSettings = { a11yProViewModel.updateSettings(it) },
            onApplyToActiveTab = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    val scale = a11yProViewModel.getSiteFontScale(currentHost)
                    val js = A11yProEngine.buildAccessibilityInjectionJs(a11yProState.settings, scale)
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) {
                        a11yProViewModel.showBanner("Setelan aksesibilitas diterapkan ke halaman aktif.")
                    }
                } else {
                    a11yProViewModel.showBanner("Buka halaman web terlebih dahulu untuk menerapkan setelan.")
                }
            },
            onScanHeadings = {
                state.activeTab?.let { tab ->
                    viewModel.webViewPool.evaluateCustomJs(tab.id, A11yProEngine.EXTRACT_HEADINGS_JS) { raw ->
                        a11yProViewModel.ingestHeadings(raw)
                    }
                }
            },
            onJumpToHeading = { idx ->
                state.activeTab?.let { tab ->
                    viewModel.webViewPool.evaluateCustomJs(tab.id, A11yProEngine.buildJumpToHeadingJs(idx)) {}
                }
            },
            onScanLandmarks = {
                state.activeTab?.let { tab ->
                    viewModel.webViewPool.evaluateCustomJs(tab.id, A11yProEngine.EXTRACT_LANDMARKS_JS) { raw ->
                        a11yProViewModel.ingestLandmarks(raw)
                    }
                }
            },
            onJumpToLandmark = { idx ->
                state.activeTab?.let { tab ->
                    viewModel.webViewPool.evaluateCustomJs(tab.id, A11yProEngine.buildJumpToLandmarkJs(idx)) {}
                }
            },
            onRunAudit = {
                state.activeTab?.let { tab ->
                    viewModel.webViewPool.evaluateCustomJs(tab.id, A11yProEngine.AUDIT_A11Y_JS) { raw ->
                        a11yProViewModel.ingestAudit(raw)
                    }
                }
            },
            onSetSiteFontScale = { host, pct ->
                a11yProViewModel.setSiteFontMultiplier(host, pct)
                state.activeTab?.let { tab ->
                    val js = A11yProEngine.buildAccessibilityInjectionJs(a11yProState.settings, pct)
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) {}
                }
            },
            onTranscriptSearch = { a11yProViewModel.setTranscriptSearch(it) },
            onExportTranscript = { onExportA11yFile("wbroser_transcript.txt", a11yProViewModel.exportTranscriptTxt()) },
            onPlayTestCue = { a11yProViewModel.playAudioCue(it) },
            onExportProfile = { onExportA11yFile("wbroser_a11y_profile.json", a11yProViewModel.exportProfileJson()) },
            onImportProfile = onImportA11yProfile,
            onRunDiagnostics = { a11yProViewModel.runDiagnostics() },
            onDismissBanner = { a11yProViewModel.showBanner(null) },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.MobileProHub -> MobileProHubSheetContent(
            state = mobileProState,
            initialTab = sheet.initialTab,
            currentHost = currentHost,
            onUpdateSettings = { mobileProViewModel.updateSettings(it) },
            onToggleBottomItem = { mobileProViewModel.toggleBottomToolbarItem(it) },
            onSetSiteDesktop = { host, desk -> mobileProViewModel.setSiteDesktopMode(host, desk) },
            onResetSiteDesktop = { mobileProViewModel.resetSiteDesktopMode(it) },
            onApplyMobileJs = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    val isDesk = mobileProViewModel.isDesktopForHost(currentHost)
                    val js = MobileProEngine.buildMobileInjectionJs(mobileProState.settings, isDesk)
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) {
                        mobileProViewModel.showBanner("Setelan tampilan seluler diterapkan ke halaman.")
                    }
                } else {
                    mobileProViewModel.showBanner("Buka halaman web terlebih dahulu untuk menerapkan setelan.")
                }
            },
            onSwitchProfile = { mobileProViewModel.switchProfile(it) },
            onRefreshDiag = { mobileProViewModel.refreshDiagnostics() },
            onExportPortableZip = {
                val bmJson = org.json.JSONArray().apply {
                    state.bookmarks.forEach { b ->
                        put(org.json.JSONObject().apply {
                            put("title", b.title); put("url", b.url); put("folder", b.folder)
                        })
                    }
                }.toString(2)
                val zipBytes = mobileProViewModel.buildPortableZip(
                    bookmarkCount = state.bookmarks.size,
                    historyCount = state.history.size,
                    bookmarksJson = bmJson
                )
                onExportMobileZip("wbroser_mobile_backup.zip", zipBytes)
            },
            onDismissBanner = { mobileProViewModel.showBanner(null) },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.CommProHub -> CommProHubSheetContent(
            state = commProState,
            initialTab = sheet.initialTab,
            vm = commProViewModel,
            onAutoDiscoverFromPage = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, CommProEngine.feedAutoDiscoveryJs()) { res ->
                        commProViewModel.handleAutoDiscoveredFeedsJson(res)
                    }
                } else {
                    commProViewModel.showStatus("Buka halaman web terlebih dahulu untuk mendeteksi feed RSS/Atom.")
                }
            },
            onExportEml = { msgId, subject ->
                commProViewModel.exportMessageEml(msgId)?.let { eml ->
                    val safeName = subject.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(32).ifBlank { "email" }
                    onExportCommText("$safeName.eml", eml)
                }
            },
            onExportMbox = {
                onExportCommText("wbroser_mail_archive.mbox", commProViewModel.exportAllMailMbox())
            },
            onImportIcs = onImportCommIcs,
            onExportIcs = { onExportCommText("wbroser_calendar.ics", commProViewModel.exportIcs()) },
            onImportVcf = onImportCommVcf,
            onExportVcf = { onExportCommText("wbroser_contacts.vcf", commProViewModel.exportVcf()) },
            onImportOpml = onImportCommOpml,
            onExportOpml = { onExportCommText("wbroser_feeds.opml", commProViewModel.exportOpml()) },
            onOpenUrl = { rawUrl ->
                val trimmed = rawUrl.trim()
                when {
                    trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) -> {
                        viewModel.dismissSheet()
                        state.activeTab?.let { viewModel.navigateTab(it.id, trimmed) } ?: viewModel.createTab(trimmed)
                    }
                    trimmed.startsWith("mailto:", true) || trimmed.startsWith("tel:", true) || trimmed.startsWith("webcal://", true) -> {
                        runCatching {
                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(trimmed))
                            context.startActivity(intent)
                        }.onFailure {
                            commProViewModel.showStatus("Tidak ada aplikasi eksternal untuk menangani tautan ini.")
                        }
                    }
                    else -> commProViewModel.showStatus("Skema tautan tidak didukung.")
                }
            },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.KernelProHub -> KernelProHubSheetContent(
            state = kernelProState,
            initialTab = sheet.initialTab,
            openTabCount = state.allTabs.size,
            vm = kernelProViewModel,
            onClearWebViewCache = {
                viewModel.webViewPool.freeMemoryAndCache()
                kernelProViewModel.showStatus("Cache WebView dibersihkan & sinyal freeMemory dikirim.")
                kernelProViewModel.recordTrace("webview", "freeMemoryAndCache", "tabs=${state.allTabs.size}")
                kernelProViewModel.refreshTelemetry(openTabCount = state.allTabs.size, reason = "post_wv_trim")
            },
            onExportJson = {
                onExportKernelJson("wbroser_internals_trace.json", kernelProViewModel.exportDiagnosticsJson())
            },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.MediaProHub -> MediaProHubSheetContent(
            state = mediaProState,
            initialTab = sheet.initialTab,
            activeMediaTabs = state.allTabs
                .filter { it.url.startsWith("http") }
                .sortedByDescending { it.id == state.activeTabId }
                .map { it.displayTitle to it.url },
            vm = mediaProViewModel,
            onPickLocalMedia = onPickMediaProLocalFile,
            onPickSubtitleFile = onPickMediaProSubtitleFile,
            onApplyPlayerJs = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    val js = MediaProEngine.buildMediaPlayerInjectionJs(mediaProState.settings)
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) {
                        mediaProViewModel.showStatus("Optimasi pemutar media diterapkan ke tab aktif.")
                    }
                } else {
                    mediaProViewModel.showStatus("Buka halaman web terlebih dahulu untuk menerapkan kontrol pemutar.")
                }
            },
            onExportJson = {
                onExportMediaProJson("wbroser_media_internals.json", mediaProViewModel.exportMediaDiagnosticsJson())
            },
            onResetMediaSubsystem = {
                state.activeTab?.let { tab ->
                    if (tab.url.startsWith("http")) {
                        viewModel.webViewPool.evaluateCustomJs(tab.id, MediaProEngine.buildPauseAllMediaJs()) {}
                    }
                }
                viewModel.webViewPool.freeMemoryAndCache()
                mediaProViewModel.refreshAudioHardware()
                mediaProViewModel.refreshCodecInventory()
                mediaProViewModel.showStatus("Subsistem audio & video direset serta cache media dibersihkan.")
            },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.GpuProHub -> GpuProHubSheetContent(
            state = gpuProState,
            initialTab = sheet.initialTab,
            vm = gpuProViewModel,
            onApplyWebViewHook = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    val js = GpuJsInjector.buildShimJs(gpuProState.settings)
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) { raw ->
                        gpuProViewModel.recordHookResult(raw)
                    }
                } else {
                    gpuProViewModel.showStatus("Buka halaman web terlebih dahulu untuk menerapkan kebijakan GPU.")
                }
            },
            onExportReport = {
                onExportGpuReport("wbroser_gpu_report.txt", gpuProViewModel.exportGpuDiagnosticsReport())
            },
            onClose = { viewModel.dismissSheet() }
        )

        is ActiveSheet.ScriptProHub -> ScriptProHubSheetContent(
            state = scriptProState,
            initialTab = sheet.initialTab,
            activeTabId = state.activeTabId.orEmpty(),
            activeUrl = state.activeTab?.url ?: HOME_URL,
            activeTitle = state.activeTab?.displayTitle.orEmpty(),
            vm = scriptProViewModel,
            onInjectActivePage = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    val js = scriptProViewModel.buildInjectionJsForPage(tab.url, tab.id)
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) { raw ->
                        scriptProViewModel.setStatus("Skrip & gaya diterapkan ($raw)")
                    }
                } else {
                    scriptProViewModel.setStatus("Buka halaman web terlebih dahulu untuk menyuntikkan skrip.")
                }
            },
            onActivateElementZapper = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, ScriptProEngine.buildElementZapperJs()) {
                        scriptProViewModel.setStatus("Zapper aktif — ketuk elemen yang ingin disembunyikan.")
                    }
                    viewModel.dismissSheet()
                } else {
                    scriptProViewModel.setStatus("Buka halaman web untuk memakai Element Zapper.")
                }
            },
            onRunTableScraper = {
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, ScriptProEngine.buildTableScraperJs()) { raw ->
                        scriptProViewModel.onScrapedTableJson(raw)
                    }
                } else {
                    scriptProViewModel.setStatus("Buka halaman web yang memiliki tabel HTML.")
                }
            },
            onRunMacroJs = { js, label ->
                val tab = state.activeTab
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.evaluateCustomJs(tab.id, js) { raw ->
                        scriptProViewModel.setStatus("Makro \"$label\" dijalankan: $raw")
                        scriptProViewModel.addLog("macro", "INFO", "$label -> $raw")
                    }
                } else {
                    scriptProViewModel.setStatus("Buka halaman web untuk menjalankan makro.")
                }
            },
            onPickPackageZip = onPickScriptPackageZip,
            onExportText = onExportScriptText,
            onCopyText = { text ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(android.content.ClipData.newPlainText("WBroser Script", text))
                scriptProViewModel.setStatus("Disalin ke clipboard.")
            },
            onClose = { viewModel.dismissSheet() }
        )

        else -> Unit
    }
}
