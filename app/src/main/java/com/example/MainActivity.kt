package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.browser.BrowserViewModel
import com.example.browser.WebViewModuleHooks
import com.example.customization.domain.AddressBarPosition
import com.example.customization.domain.CustomizationEngine
import com.example.customization.domain.ThemeMode
import com.example.customization.domain.ToastPosition
import com.example.customization.presentation.CustomizationSheetContent
import com.example.customization.presentation.CustomizationViewModel
import com.example.customization.presentation.WebPanelSidebarOverlay
import com.example.data.ActiveSheet
import com.example.data.HOME_URL
import com.example.data.SuggestionType
import com.example.data.TabBarMode
import com.example.data.TileLayout
import com.example.performance.presentation.PerformanceSheetContent
import com.example.performance.presentation.PerformanceViewModel
import com.example.privacy.presentation.AntiKeyloggerDialog
import com.example.privacy.presentation.CertificateDetailsDialog
import com.example.privacy.presentation.DownloadSafetyDialog
import com.example.privacy.presentation.PrivacyShieldSheetContent
import com.example.privacy.presentation.PrivacyVaultSheetContent
import com.example.privacy.presentation.PrivacyViewModel
import com.example.privacy.presentation.ProfileLockOverlay
import com.example.util.SmartOmniboxEngine
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.FloatingActionButton
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.result.PickVisualMediaRequest
import com.example.extensions.domain.ExtensionsEngine
import com.example.extensions.domain.NativePluginTool
import com.example.extensions.presentation.ExtensionsHubSheetContent
import com.example.extensions.presentation.ExtensionsViewModel
import com.example.extensions.presentation.NativePluginViewerDialog
import com.example.extensions.presentation.NativePluginWidgetDialog
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.example.library.domain.HistoryTimeRange
import com.example.library.presentation.BatchDownloadGrabberDialog
import com.example.library.presentation.LibraryHubSheetContent
import com.example.library.presentation.LibraryViewModel
import com.example.library.presentation.QuickBookmarkEditorDialog
import com.example.library.presentation.ZipArchivePreviewDialog
import com.example.devtools.domain.ConsoleSeverity
import com.example.devtools.domain.DevToolsEngine
import com.example.devtools.presentation.DevToolsDockedFloatingStrip
import com.example.devtools.presentation.DevToolsHubSheetContent
import com.example.devtools.presentation.DevToolsScreenshotDialog
import com.example.devtools.presentation.DevToolsViewModel
import com.example.media.domain.LocalMediaEntry
import com.example.media.domain.MediaEngine
import com.example.media.presentation.BrowserMediaHudOverlays
import com.example.media.presentation.GallerySlideshowDialog
import com.example.media.presentation.LocalMediaMetadataDialog
import com.example.media.presentation.MediaHubSheetContent
import com.example.media.presentation.MediaViewModel
import com.example.media.presentation.VideoSnapshotDialog
import com.example.media.presentation.WirelessCastDialog
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import com.example.media.domain.AmbientChannel
import android.app.KeyguardManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.experimental.domain.ExperimentalEngine
import com.example.experimental.presentation.ExperimentalHubSheetContent
import com.example.experimental.presentation.ExperimentalLiveOverlays
import com.example.experimental.presentation.ExperimentalViewModel
import com.example.network.domain.NetworkEngine
import com.example.network.presentation.NetworkHubSheetContent
import com.example.network.presentation.NetworkViewModel
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipboardManager
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.example.filesys.domain.FileSystemEngine
import com.example.filesys.presentation.FileSystemHubSheetContent
import com.example.filesys.presentation.FileSystemViewModel
import com.example.productivity.data.attemptSilentGoogleSignIn
import com.example.productivity.domain.ProductivityEngine
import com.example.productivity.presentation.ProductivityHubSheetContent
import com.example.productivity.presentation.ProductivityLiveOverlays
import com.example.productivity.presentation.ProductivityViewModel
import com.example.render.domain.RenderEngine
import com.example.render.presentation.RenderHubSheetContent
import com.example.render.presentation.RenderViewModel
import com.example.webstd.domain.WebStandardsEngine
import com.example.webstd.presentation.WebStandardsHubSheetContent
import com.example.webstd.presentation.WebStandardsViewModel
import com.example.data.TabItem
import com.example.tabs.domain.PowerTabEngine
import com.example.tabs.presentation.PowerTabHubSheetContent
import com.example.tabs.presentation.PowerTabViewModel
import com.example.dataprivacy.domain.DataPrivacyEngine
import com.example.dataprivacy.presentation.DataPrivacyHubSheetContent
import com.example.dataprivacy.presentation.DataPrivacyViewModel
import com.example.privacy.domain.DnsProvider
import com.example.securityhardening.domain.SecurityHardeningEngine
import com.example.securityhardening.domain.SecurityProfilePreset
import com.example.securityhardening.presentation.SecurityHardeningHubSheetContent
import com.example.securityhardening.presentation.SecurityHardeningViewModel
import com.example.docstudio.domain.DocStudioEngine
import com.example.docstudio.presentation.DocStudioHubSheetContent
import com.example.docstudio.presentation.DocStudioViewModel
import com.example.omniboxpro.domain.OmniboxProEngine
import com.example.omniboxpro.presentation.OmniboxProViewModel
import com.example.omniboxpro.presentation.QuickBookmarkFloatDialog
import com.example.enterprise.domain.EnterpriseEngine
import com.example.enterprise.presentation.EmergencyBroadcastBar
import com.example.enterprise.presentation.EnterpriseSessionLockOverlay
import com.example.enterprise.presentation.EnterpriseViewModel
import com.example.enterprise.presentation.ManagedOrganizationBanner
import com.example.enterprise.presentation.WorkProfileBadge
import com.example.downloadpro.domain.DownloadProEngine
import com.example.downloadpro.domain.TaskStatusPro
import com.example.downloadpro.presentation.DownloadDropzoneOverlay
import com.example.downloadpro.presentation.DownloadProViewModel
import com.example.vaultpro.domain.VaultProEngine
import com.example.vaultpro.presentation.VaultProViewModel
import com.example.a11ypro.domain.A11yProEngine
import com.example.a11ypro.presentation.A11yLiveOverlays
import com.example.a11ypro.presentation.A11yProViewModel
import com.example.mobilepro.presentation.MobileLiveOverlays
import com.example.mobilepro.presentation.MobileProViewModel
import com.example.commpro.presentation.CommProViewModel
import com.example.kernelpro.presentation.KernelProViewModel
import com.example.mediapro.presentation.MediaProViewModel
import com.example.gpupro.presentation.GpuProViewModel
import com.example.scriptpro.presentation.ScriptProViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import com.example.ui.components.AiGroundedAnswerCard
import com.example.ui.components.BookmarksHistorySheetContent
import com.example.ui.components.BrowserMenuSheetContent
import com.example.ui.components.CommandPaletteDialog
import com.example.ui.components.CreateGroupDialog
import com.example.ui.components.EditTabDialog
import com.example.ui.components.ExtendedSheetHubContent
import com.example.ui.components.FeatureHubSheetContent
import com.example.ui.components.FindInPageBar
import com.example.ui.components.WBrowserBottomNavigationBar
import com.example.ui.components.HorizontalTabStrip
import com.example.ui.components.LinkPreviewDialog
import com.example.ui.components.MiniBrowserFloatingWindow
import com.example.ui.components.OmniboxBar
import com.example.ui.components.OpenMultipleUrlsSheetContent
import com.example.ui.components.PaletteAction
import com.example.ui.components.PrintPreviewSheetContent
import com.example.ui.components.QrCodeSheetContent
import com.example.ui.components.ReaderModeOverlay
import com.example.ui.components.RecentlyClosedSheetContent
import com.example.ui.components.SaveExportSheetContent
import com.example.ui.components.SearchEnginesSheetContent
import com.example.ui.components.SendToSelfSheetContent
import com.example.ui.components.SessionsSheetContent
import com.example.ui.components.SettingsSheetContent
import com.example.ui.components.TabHistorySheetContent
import com.example.ui.components.TabRecoveryDialog
import com.example.ui.components.TabSwitcherPanel
import com.example.ui.components.VerticalTabRail
import com.example.ui.components.WebViewport
import com.example.ui.components.WindowsSheetContent
import com.example.ui.components.WorkspacesSheetContent
import com.example.ui.theme.WBroserTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()
    private val privacyViewModel: PrivacyViewModel by viewModels()
    private val performanceViewModel: PerformanceViewModel by viewModels()
    private val customizationViewModel: CustomizationViewModel by viewModels()
    private val libraryViewModel: LibraryViewModel by viewModels()
    private val extensionsViewModel: ExtensionsViewModel by viewModels()
    private val mediaViewModel: MediaViewModel by viewModels()
    private val devToolsViewModel: DevToolsViewModel by viewModels()
    private val productivityViewModel: ProductivityViewModel by viewModels()
    private val experimentalViewModel: ExperimentalViewModel by viewModels()
    private val networkViewModel: NetworkViewModel by viewModels()
    private val fileSystemViewModel: FileSystemViewModel by viewModels()
    private val renderViewModel: RenderViewModel by viewModels()
    private val webStandardsViewModel: WebStandardsViewModel by viewModels()
    private val powerTabViewModel: PowerTabViewModel by viewModels()
    private val dataPrivacyViewModel: DataPrivacyViewModel by viewModels()
    private val securityHardeningViewModel: SecurityHardeningViewModel by viewModels()
    private val docStudioViewModel: DocStudioViewModel by viewModels()
    private val omniboxProViewModel: OmniboxProViewModel by viewModels()
    private val enterpriseViewModel: EnterpriseViewModel by viewModels()
    private val downloadProViewModel: DownloadProViewModel by viewModels()
    private val vaultProViewModel: VaultProViewModel by viewModels()
    private val a11yProViewModel: A11yProViewModel by viewModels()
    private val mobileProViewModel: MobileProViewModel by viewModels()
    private val commProViewModel: CommProViewModel by viewModels()
    private val kernelProViewModel: KernelProViewModel by viewModels()
    private val mediaProViewModel: MediaProViewModel by viewModels()
    private val gpuProViewModel: GpuProViewModel by viewModels()
    private val scriptProViewModel: ScriptProViewModel by viewModels()
    private val pendingPinnedCloseTab = MutableStateFlow<TabItem?>(null)
    private var lastCtrlKTimestampMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // Step 2: Wire Clean Architecture Privacy, Performance, Customization, Library, Extensions & Media hooks
        viewModel.nicknameUrlResolver = { keyword -> libraryViewModel.resolveNicknameUrl(keyword) }
        viewModel.onQuickNoteCommand = { noteBody ->
            val tab = viewModel.uiState.value.activeTab
            productivityViewModel.saveNote(
                title = tab?.displayTitle ?: "Catatan Omnibox",
                body = noteBody,
                linkedUrl = tab?.url
            )
            viewModel.showToast("Catatan cepat disimpan")
        }
        viewModel.onQuickTodoCommand = { taskTitle ->
            val tab = viewModel.uiState.value.activeTab
            productivityViewModel.addTask(
                title = taskTitle,
                linkedUrl = tab?.url
            )
            viewModel.showToast("Tugas ditambahkan ke Kanban")
        }
        productivityViewModel.onSyncAmbientAudioCallback = { active ->
            if (active) mediaViewModel.toggleAmbientChannel(AmbientChannel.WHITE_NOISE, 0.35f)
            else mediaViewModel.stopAllAmbient()
        }
        productivityViewModel.onWakeSnoozedOrScheduledTab = { url, _ ->
            viewModel.createTab(url = url, switchTo = true)
        }
        mediaViewModel.onSleepTimerExpired = {
            viewModel.webViewPool.getLiveTabIds().forEach { tid ->
                viewModel.webViewPool.evaluateCustomJs(tid, "document.querySelectorAll('video,audio').forEach(function(e){e.pause();});")
            }
        }
        mediaViewModel.onRemoteMediaCommand = { targetTabId, cmd ->
            val tid = targetTabId ?: viewModel.uiState.value.activeTabId
            val script = when (cmd) {
                "PAUSE" -> "document.querySelectorAll('video,audio').forEach(function(e){e.pause();});"
                "NEXT" -> MediaEngine.NEXT_TRACK_JS
                else -> MediaEngine.PLAY_PAUSE_MEDIA_JS
            }
            viewModel.webViewPool.evaluateCustomJs(tid, script) {
                viewModel.webViewPool.inspectMediaTab(tid)
            }
        }
        viewModel.powerSettingsProvider = { powerTabViewModel.state.value.settings }
        viewModel.onTabOpenedBackgroundCallback = { tid -> powerTabViewModel.markTabOpenedUnread(tid) }
        viewModel.onTabViewedCallback = { tid -> powerTabViewModel.markTabViewed(tid) }
        viewModel.onTabLoadCompleteCallback = { tid, isBg -> powerTabViewModel.markTabLoadPulse(tid, isBg) }
        viewModel.onTabMovedUndoCallback = { rec -> powerTabViewModel.recordTabMoveForUndo(rec) }
        viewModel.onGroupClosedUndoCallback = { bak -> powerTabViewModel.recordClosedGroupBackup(bak) }
        viewModel.onConfirmPinnedCloseCallback = { tab -> pendingPinnedCloseTab.value = tab }
        viewModel.onDomainLastTabClosedCallback = { closedHost ->
            dataPrivacyViewModel.clearDataForSpecificHostOnExit(closedHost)
        }
        viewModel.registerModuleHooks(
            WebViewModuleHooks(
                getPrivacySettings = {
                    val ps = privacyViewModel.state.value.settings
                    if (productivityViewModel.state.value.enterprisePolicy.enforceHttpsOnly) {
                        ps.copy(httpsOnlyMode = true)
                    } else ps
                },
                getSiteJsEnabled = { host ->
                    privacyViewModel.state.value.siteRules[host]?.jsEnabled ?: true
                },
                getPerformanceSettings = { performanceViewModel.state.value.settings },
                getCustomizationSettings = { customizationViewModel.state.value.settings },
                shouldBlockRequest = { tabId, reqUrl, pageUrl ->
                    privacyViewModel.evaluateRequest(tabId, reqUrl, pageUrl).blocked
                },
                shouldRecordHistory = { url -> !libraryViewModel.isHostExcludedFromHistory(url) },
                onHttpsUpgraded = { privacyViewModel.recordHttpsUpgrade() },
                onDownloadDetected = { filename -> privacyViewModel.inspectDownload(filename) },
                onDownloadRequested = { url, filename, mimeType, isIncognito ->
                    libraryViewModel.enqueueDownload(url, filename, mimeType, isIncognito)
                },
                onSecurityWarning = { msg -> viewModel.showToast(msg) },
                onThemeColorChanged = { hex -> customizationViewModel.setDynamicSiteColor(hex) },
                onScrollPercentChanged = { pct -> customizationViewModel.setScrollPercent(pct) },
                resolveDecentralizedUrl = { url -> extensionsViewModel.resolveWeb3OrIpfsUrl(url) },
                getExtensionInjectionScripts = { url, isIncognito ->
                    val wsName = viewModel.uiState.value.activeWorkspace?.name ?: "Umum"
                    extensionsViewModel.getInjectionScriptsForPage(url, isIncognito, wsName)
                },
                getMediaInjectionScript = { tabId, url ->
                    mediaViewModel.getBuildInjectionForTab(tabId, url)
                },
                onMediaStateInspected = { tabId, title, url, rawJson ->
                    mediaViewModel.onMediaStateInspected(tabId, title, url, rawJson)
                },
                getDevToolsInjectionScript = { _ ->
                    if (productivityViewModel.state.value.enterprisePolicy.blockDeveloperTools) ""
                    else DevToolsEngine.buildDevToolsHookScript(devToolsViewModel.state.value)
                },
                onDevToolsPageNavigated = { url ->
                    devToolsViewModel.onPageNavigated(url)
                },
                onDevToolsDataPolled = { rawJson ->
                    devToolsViewModel.ingestPolledSnapshot(rawJson)
                },
                getProductivityScripts = { url ->
                    val ps = productivityViewModel.state.value
                    listOfNotNull(
                        ProductivityEngine.buildTextExpanderAndOtpScript(ps.textExpanders),
                        ProductivityEngine.buildInjectAnnotationsScript(ps.webAnnotations, url),
                        if (ps.presentation.presentationMode) ProductivityEngine.buildPresentationModeScript(true) else null
                    )
                },
                onOtpFieldDetected = {
                    if (productivityViewModel.state.value.totpEntries.isNotEmpty()) {
                        productivityViewModel.showBanner("Kolom 2FA/OTP terdeteksi! Buka tab Fokus, 2FA & PDF untuk menyalin kode TOTP.")
                    }
                },
                onFormDraftCaptured = { url, fieldsJson ->
                    productivityViewModel.saveFormDraft(url, fieldsJson)
                },
                getAccessibilityInjectionScript = { url ->
                    val es = experimentalViewModel.state.value
                    ExperimentalEngine.buildAccessibilityInjectionScript(
                        a11y = es.a11y,
                        host = SmartOmniboxEngine.extractHost(url),
                        ambientWarmth = es.ambientTrueToneEnabled,
                        userStyles = es.userStylePresets,
                        quirksHosts = es.quirksCompatHosts
                    )
                },
                getSavedScrollRatio = { url ->
                    experimentalViewModel.state.value.savedScrollPositions[url]
                },
                onScrollPositionCaptured = { url, ratio ->
                    experimentalViewModel.saveScrollRatio(url, ratio)
                },
                isNetworkOffline = {
                    networkViewModel.state.value.settings.offlineModeGlobal
                },
                shouldBlockScheme = { url ->
                    val s = networkViewModel.state.value.settings
                    val low = url.lowercase()
                    s.blockedSchemes.any { low.startsWith(it.lowercase()) }
                },
                shouldEnforceHttpsHsts = { host ->
                    host.isNotBlank() && networkViewModel.state.value.settings.hstsPinnedHosts.any { host.endsWith(it, ignoreCase = true) }
                },
                isSelfSignedWhitelisted = { host ->
                    host.isNotBlank() && networkViewModel.state.value.settings.selfSignedWhitelist.any { host.equals(it, ignoreCase = true) }
                },
                getCustomUserAgentForHost = { host ->
                    val map = networkViewModel.state.value.settings.customUaByDomain
                    map.entries.firstOrNull { host.endsWith(it.key, ignoreCase = true) }?.value
                },
                getNetworkExtraHeaders = { url ->
                    NetworkEngine.buildExtraRequestHeaders(url, networkViewModel.state.value.settings)
                },
                getNetworkInjectionScript = { url, isBgTab ->
                    NetworkEngine.buildNetworkInjectionScript(
                        networkViewModel.state.value.settings,
                        SmartOmniboxEngine.extractHost(url),
                        isBgTab
                    )
                },
                onRedirectChainStep = { fromUrl, toUrl, code ->
                    networkViewModel.recordRedirectHop(fromUrl, toUrl, code)
                },
                onHttpStatusObserved = { tabId, _, code ->
                    val title = viewModel.uiState.value.allTabs.firstOrNull { it.id == tabId }?.displayTitle ?: "Tab"
                    networkViewModel.recordTabStatus(tabId, title, code)
                },
                onDnsQueryObserved = { host ->
                    networkViewModel.recordObservedHostDns(host)
                },
                resolveHostOverrideUrl = { url ->
                    NetworkEngine.applyHostOverrideToUrl(url, networkViewModel.state.value.settings)
                },
                shouldAutoReloadHttpError = {
                    networkViewModel.state.value.settings.httpErrorAutoReload
                },
                shouldWarnIpLiteralHttps = {
                    networkViewModel.state.value.settings.ipLiteralHttpsWarn
                },
                allowCrossOriginLocalFiles = {
                    fileSystemViewModel.state.value.settings.allowCrossOriginLocalFiles
                },
                showHiddenLocalFiles = {
                    fileSystemViewModel.state.value.settings.showHiddenFiles
                },
                getRenderInjectionScript = { url ->
                    RenderEngine.buildRenderInjectionScript(
                        renderViewModel.state.value.settings,
                        SmartOmniboxEngine.extractHost(url)
                    )
                },
                onRenderMetricsPolled = { rawJson ->
                    renderViewModel.ingestPolledMetrics(rawJson)
                },
                getWebStandardsPolicyScript = {
                    WebStandardsEngine.buildPolicyInjectionScript(webStandardsViewModel.state.value.settings)
                },
                getWebStandardsExtraHeaders = {
                    WebStandardsEngine.buildExtraSecurityHeaders(webStandardsViewModel.state.value.settings)
                },
                getPowerTabProtectionScript = { url ->
                    PowerTabEngine.buildWindowScriptProtectionJs(
                        powerTabViewModel.state.value.settings,
                        SmartOmniboxEngine.extractHost(url)
                    )
                },
                getDataPrivacyScript = { tabId, url ->
                    val dpSt = dataPrivacyViewModel.state.value
                    val h = SmartOmniboxEngine.extractHost(url)
                    val lockedForHost = dpSt.lockedCookieKeys
                        .filter { it.startsWith("${h.lowercase()}|") }
                        .map { it.substringAfter('|') }
                        .toSet()
                    DataPrivacyEngine.buildRuntimeStorageAndPrivacyScript(
                        settings = dpSt.settings,
                        host = h,
                        lockedCookieNames = lockedForHost,
                        tabId = tabId
                    )
                },
                transformUrlForDataPrivacy = { url ->
                    val dps = dataPrivacyViewModel.state.value.settings
                    val noAmp = if (dps.ampLinkAutoBypass) DataPrivacyEngine.bypassAmpUrl(url) else url
                    DataPrivacyEngine.stripTrackingParams(noAmp, dps.trackingQueryParams)
                },
                shouldSuppressLinkPreviews = {
                    dataPrivacyViewModel.state.value.settings.disableAutomaticLinkPreviews
                },
                getSecurityHardeningScript = { url ->
                    SecurityHardeningEngine.buildSecurityHardeningJs(
                        securityHardeningViewModel.state.value.settings,
                        SmartOmniboxEngine.extractHost(url)
                    )
                },
                shouldBlockHardeningRequest = { reqUrl, pageUrl ->
                    val secSettings = securityHardeningViewModel.state.value.settings
                    val reqHost = SmartOmniboxEngine.extractHost(reqUrl)
                    val pageHost = SmartOmniboxEngine.extractHost(pageUrl)
                    when {
                        secSettings.localhostPortScanBlocker && SecurityHardeningEngine.shouldBlockLocalhostPortScan(reqUrl, pageUrl) -> {
                            securityHardeningViewModel.recordSecurityEvent("Localhost Port-Scan", pageHost, "Permintaan ke port lokal ($reqHost) diblokir")
                            "Permintaan port-scan localhost ($reqHost) diblokir"
                        }
                        secSettings.wsMixedContentBlock && SecurityHardeningEngine.shouldBlockWsMixedContent(reqUrl, pageUrl) -> {
                            securityHardeningViewModel.recordSecurityEvent("WebSocket Mixed Content", pageHost, "Koneksi ws:// tidak terenkripsi diblokir")
                            "Koneksi WebSocket ws:// di dalam HTTPS diblokir"
                        }
                        SecurityHardeningEngine.isBlockedByDnsSinkhole(reqHost, secSettings.dnsSinkholeHosts) -> {
                            securityHardeningViewModel.recordSecurityEvent("DNS Sinkhole", reqHost, "Domain diblokir oleh daftar hosts sinkhole lokal", "Sedang")
                            "Domain '$reqHost' diblokir oleh DNS Sinkhole"
                        }
                        else -> null
                    }
                },
                onAuditDownloadSecurity = { fname, origin, ref ->
                    securityHardeningViewModel.recordDownloadAudit(fname, origin, ref).cleanFilename
                },
                shouldForceSafeHardenedMode = {
                    val preset = securityHardeningViewModel.state.value.settings.activePreset
                    preset == SecurityProfilePreset.HARDENED_SAFE || preset == SecurityProfilePreset.LOCKDOWN
                },
                shouldDisableExtensionsOnUrl = { url ->
                    securityHardeningViewModel.state.value.settings.disableExtensionsOnLoginPages &&
                        SecurityHardeningEngine.isLoginOrSensitiveHost(url)
                },
                onSriFailureObserved = { failed ->
                    if (failed) securityHardeningViewModel.updateSriStatus(true)
                },
                onCertBypassLogged = { host, reason ->
                    securityHardeningViewModel.logCertBypassOverride(host, reason)
                },
                onNavigationPhishingCheck = { url ->
                    securityHardeningViewModel.inspectUrlWarnings(url)?.let { warning ->
                        viewModel.showToast(warning)
                    }
                },
                getOmniboxNavScript = {
                    OmniboxProEngine.buildKeyboardNavAndGesturesJs(omniboxProViewModel.state.value.settings)
                },
                onOpenSearchDiscovered = { rawJson ->
                    omniboxProViewModel.onOpenSearchProbeResult(rawJson)
                },
                getEnterpriseScript = { url ->
                    EnterpriseEngine.buildEnterpriseEnforcementJs(enterpriseViewModel.state.value.config, url)
                }
            )
        )

        enableEdgeToEdge()
        handleViewIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val privacyState by privacyViewModel.state.collectAsStateWithLifecycle()
            val perfState by performanceViewModel.state.collectAsStateWithLifecycle()
            val custState by customizationViewModel.state.collectAsStateWithLifecycle()
            val libState by libraryViewModel.state.collectAsStateWithLifecycle()
            val extState by extensionsViewModel.state.collectAsStateWithLifecycle()
            val pinnedCloseTarget by pendingPinnedCloseTab.collectAsStateWithLifecycle()
            val cust = custState.settings
            val systemDark = isSystemInDarkTheme()
            val darkTheme = state.settings.darkThemeOverride
                ?: CustomizationEngine.resolveEffectiveDarkTheme(cust, systemDark)
            val effectiveAccent = if (cust.dynamicWebsiteThemeColor && custState.dynamicSiteColorHex != null) {
                custState.dynamicSiteColorHex
            } else {
                cust.accentColorHex
            }

            LaunchedEffect(Unit) {
                performanceViewModel.markFirstFrameRendered()
            }

            // Apply Performance settings live to all WebViews
            LaunchedEffect(perfState.settings) {
                viewModel.webViewPool.applyPerformanceSettings(perfState.settings)
            }

            // Apply Customization CSS/Force-Dark live to all WebViews
            LaunchedEffect(
                cust.forceDarkWebContent,
                cust.darkModeExcludedHosts,
                cust.userContentCss,
                cust.customOverlayScrollbar,
                cust.showReadingProgressBar,
                cust.wideScreenMarginDp,
                cust.accentColorHex,
                cust.loadingBarColorHex
            ) {
                viewModel.webViewPool.applyCustomizationToAll(cust)
            }

            // Apply Always on Top / Keep Screen On (including during active downloads - 463)
            val keepScreenOn = state.settings.alwaysOnTop ||
                (libState.activeDownloadsCount > 0 && libState.downloadSettings.preventSleepDuringDownload)
            LaunchedEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Apply FLAG_SECURE screenshot blocker in Incognito or Vault screen when enabled
            val vaultFlagSecureState by vaultProViewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(
                privacyState.settings.blockScreenshotsInIncognito,
                state.activeTab?.isIncognito,
                vaultFlagSecureState.settings.maskInScreenshots,
                state.activeSheet
            ) {
                val blockIncognito = privacyState.settings.blockScreenshotsInIncognito && state.activeTab?.isIncognito == true
                val blockVault = vaultFlagSecureState.settings.maskInScreenshots && state.activeSheet is ActiveSheet.VaultProHub
                if (blockIncognito || blockVault) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            // Apply Full-Screen / Zen Focus immersive system bar hiding
            val immersive = state.isFullScreen || cust.zenFocusMode
            LaunchedEffect(immersive) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (immersive) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            WBroserTheme(
                darkTheme = darkTheme,
                incognito = state.activeTab?.isIncognito == true,
                dynamicColor = cust.dynamicMaterialYou,
                oledPureBlack = cust.themeMode == ThemeMode.OLED,
                accentColorHex = effectiveAccent,
                highContrast = cust.highContrastUi,
                cornerRadiusDp = cust.cornerRadiusDp,
                uiFontChoice = cust.uiFontChoice,
                uiFontScale = cust.uiFontScale
            ) {
                WBroserApp(
                    viewModel = viewModel,
                    privacyViewModel = privacyViewModel,
                    performanceViewModel = performanceViewModel,
                    customizationViewModel = customizationViewModel,
                    libraryViewModel = libraryViewModel,
                    extensionsViewModel = extensionsViewModel,
                    mediaViewModel = mediaViewModel,
                    devToolsViewModel = devToolsViewModel,
                    productivityViewModel = productivityViewModel,
                    experimentalViewModel = experimentalViewModel,
                    networkViewModel = networkViewModel,
                    fileSystemViewModel = fileSystemViewModel,
                    renderViewModel = renderViewModel,
                    webStandardsViewModel = webStandardsViewModel,
                    powerTabViewModel = powerTabViewModel,
                    dataPrivacyViewModel = dataPrivacyViewModel,
                    securityHardeningViewModel = securityHardeningViewModel,
                    docStudioViewModel = docStudioViewModel,
                    omniboxProViewModel = omniboxProViewModel,
                    enterpriseViewModel = enterpriseViewModel,
                    downloadProViewModel = downloadProViewModel,
                    vaultProViewModel = vaultProViewModel,
                    a11yProViewModel = a11yProViewModel,
                    mobileProViewModel = mobileProViewModel,
                    commProViewModel = commProViewModel,
                    kernelProViewModel = kernelProViewModel,
                    mediaProViewModel = mediaProViewModel,
                    gpuProViewModel = gpuProViewModel,
                    scriptProViewModel = scriptProViewModel,
                    pinnedCloseConfirmTab = pinnedCloseTarget,
                    onClearPinnedCloseConfirm = { pendingPinnedCloseTab.value = null },
                    onEnterPip = { enterBrowserPip() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val raw = intent.dataString ?: return
            when {
                raw.equals("wbroser://files", true) -> viewModel.openSheet(ActiveSheet.FileSystemHub(0))
                raw.equals("wbroser://render", true) -> viewModel.openSheet(ActiveSheet.RenderHub(0))
                raw.equals("wbroser://standards", true) -> viewModel.openSheet(ActiveSheet.WebStandardsHub(0))
                raw.equals("wbroser://tabs", true) || raw.equals("wbroser://matrix", true) ->
                    viewModel.openSheet(ActiveSheet.PowerTabHub(0))
                raw.equals("wbroser://cookies", true) || raw.equals("wbroser://dataprivacy", true) ->
                    viewModel.openSheet(ActiveSheet.DataPrivacyHub(0))
                raw.equals("wbroser://security", true) || raw.equals("wbroser://sandbox", true) ->
                    viewModel.openSheet(ActiveSheet.SecurityHardeningHub(0))
                raw.equals("wbroser://pdf", true) || raw.equals("wbroser://docs", true) ->
                    viewModel.openSheet(ActiveSheet.DocStudioHub(0))
                raw.equals("wbroser://print", true) ->
                    viewModel.openSheet(ActiveSheet.DocStudioHub(1))
                raw.equals("wbroser://mail", true) || raw.equals("wbroser://comm", true) ->
                    viewModel.openSheet(ActiveSheet.CommProHub(0))
                raw.equals("wbroser://calendar", true) ->
                    viewModel.openSheet(ActiveSheet.CommProHub(1))
                raw.equals("wbroser://rss", true) ->
                    viewModel.openSheet(ActiveSheet.CommProHub(2))
                raw.equals("wbroser://internals", true) || raw.equals("wbroser://kernel", true) || raw.equals("wbroser://memory", true) ->
                    viewModel.openSheet(ActiveSheet.KernelProHub(0))
                raw.equals("wbroser://media-internals", true) || raw.equals("wbroser://media", true) || raw.equals("wbroser://dsp", true) ->
                    viewModel.openSheet(ActiveSheet.MediaProHub(0))
                raw.equals("wbroser://gpu", true) || raw.equals("browser://gpu", true) || raw.equals("wbroser://webgl", true) || raw.equals("wbroser://webgpu", true) ->
                    viewModel.openSheet(ActiveSheet.GpuProHub(0))
                raw.equals("wbroser://scripts", true) || raw.equals("browser://scripts", true) || raw.equals("wbroser://userscripts", true) || raw.equals("wbroser://macros", true) ->
                    viewModel.openSheet(ActiveSheet.ScriptProHub(0))
                raw.equals("wbroser://newtab", true) -> viewModel.createTab()
                raw.equals("wbroser://incognito", true) -> viewModel.createTab(isIncognito = true)
                else -> viewModel.handleIncomingUrl(raw)
            }
        }
    }

    private fun enterBrowserPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }.onFailure {
                viewModel.showToast("Mode PiP tidak didukung pada perangkat ini")
            }
        } else {
            viewModel.showToast("Mode PiP membutuhkan Android 8.0+")
        }
    }

    override fun onStop() {
        super.onStop()
        vaultProViewModel.onAppBackgroundedOrScreenLocked()
        if (privacyViewModel.state.value.settings.autoDeleteCookiesOnExit) {
            privacyViewModel.clearAllCookiesAndStorage()
        }
        if (dataPrivacyViewModel.state.value.settings.encryptLocalProfileOnExit) {
            val st = viewModel.uiState.value
            val summary = JSONObject().apply {
                put("tabs", st.allTabs.size)
                put("bookmarks", st.bookmarks.size)
                put("history", st.history.size)
                put("ts", System.currentTimeMillis())
            }.toString()
            dataPrivacyViewModel.encryptLocalProfileVault("wbroser-auto-exit", summary)
        }
        libraryViewModel.clearIncognitoDownloadsIfNeeded()
        viewModel.onAppBackground()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        kernelProViewModel.onSystemMemoryPressure(level)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when {
                event.keyCode == KeyEvent.KEYCODE_F11 -> {
                    viewModel.toggleFullScreen(); return true
                }
                event.isCtrlPressed && event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_L -> {
                    viewModel.pasteAndGo(); return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_L -> {
                    viewModel.setOmniboxFocused(true); return true
                }
                event.isAltPressed && event.keyCode == KeyEvent.KEYCODE_D -> {
                    viewModel.setOmniboxFocused(true); return true
                }
                event.keyCode == KeyEvent.KEYCODE_F6 -> {
                    viewModel.setOmniboxFocused(true); return true
                }
                event.isAltPressed && event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_B -> {
                    val cur = omniboxProViewModel.state.value.quickBookmarkFloatOpen
                    omniboxProViewModel.toggleQuickBookmarkFloat(!cur)
                    return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_S &&
                    (System.currentTimeMillis() - lastCtrlKTimestampMs) < 1200L -> {
                    lastCtrlKTimestampMs = 0L
                    viewModel.openSheet(ActiveSheet.OmniboxProHub(2))
                    return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_K -> {
                    lastCtrlKTimestampMs = System.currentTimeMillis()
                    viewModel.openSheet(ActiveSheet.CommandPalette); return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_D -> {
                    libraryViewModel.openQuickBookmarkEditor(true); return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_TAB -> {
                    viewModel.cycleMruTab(); return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_F -> {
                    viewModel.showFindInPage(); return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_T -> {
                    viewModel.createTab(); return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_W -> {
                    viewModel.uiState.value.activeTab?.let { viewModel.closeTab(it.id) }; return true
                }
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_R -> {
                    viewModel.reload(bypassCache = event.isShiftPressed); return true
                }
                event.keyCode == KeyEvent.KEYCODE_F12 ||
                    (event.isCtrlPressed && event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_I) -> {
                    viewModel.openSheet(ActiveSheet.DevToolsHub(0)); return true
                }
                event.keyCode == KeyEvent.KEYCODE_F1 -> {
                    experimentalViewModel.toggleCheatsheet(true); return true
                }
                event.isCtrlPressed && event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_M -> {
                    viewModel.muteAllTabsGlobally(); return true
                }
                event.isAltPressed && event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> {
                    viewModel.switchWorkspaceRelative(-1); return true
                }
                event.isAltPressed && event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.switchWorkspaceRelative(1); return true
                }
                event.isCtrlPressed && event.keyCode in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> {
                    val idx = event.keyCode - KeyEvent.KEYCODE_1 + 1
                    viewModel.jumpToTabIndex(idx)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun WBroserApp(
    viewModel: BrowserViewModel,
    privacyViewModel: PrivacyViewModel,
    performanceViewModel: PerformanceViewModel,
    customizationViewModel: CustomizationViewModel,
    libraryViewModel: LibraryViewModel,
    extensionsViewModel: ExtensionsViewModel,
    mediaViewModel: MediaViewModel,
    devToolsViewModel: DevToolsViewModel,
    productivityViewModel: ProductivityViewModel,
    experimentalViewModel: ExperimentalViewModel,
    networkViewModel: NetworkViewModel,
    fileSystemViewModel: FileSystemViewModel,
    renderViewModel: RenderViewModel,
    webStandardsViewModel: WebStandardsViewModel,
    powerTabViewModel: PowerTabViewModel,
    dataPrivacyViewModel: DataPrivacyViewModel,
    securityHardeningViewModel: SecurityHardeningViewModel,
    docStudioViewModel: DocStudioViewModel,
    omniboxProViewModel: OmniboxProViewModel,
    enterpriseViewModel: EnterpriseViewModel,
    downloadProViewModel: DownloadProViewModel,
    vaultProViewModel: VaultProViewModel,
    a11yProViewModel: A11yProViewModel,
    mobileProViewModel: MobileProViewModel,
    commProViewModel: CommProViewModel,
    kernelProViewModel: KernelProViewModel,
    mediaProViewModel: MediaProViewModel,
    gpuProViewModel: GpuProViewModel,
    scriptProViewModel: ScriptProViewModel,
    pinnedCloseConfirmTab: TabItem?,
    onClearPinnedCloseConfirm: () -> Unit,
    onEnterPip: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val privacyState by privacyViewModel.state.collectAsStateWithLifecycle()
    val perfState by performanceViewModel.state.collectAsStateWithLifecycle()
    val custState by customizationViewModel.state.collectAsStateWithLifecycle()
    val libState by libraryViewModel.state.collectAsStateWithLifecycle()
    val extState by extensionsViewModel.state.collectAsStateWithLifecycle()
    val mediaState by mediaViewModel.state.collectAsStateWithLifecycle()
    val devState by devToolsViewModel.state.collectAsStateWithLifecycle()
    val prodState by productivityViewModel.state.collectAsStateWithLifecycle()
    val expState by experimentalViewModel.state.collectAsStateWithLifecycle()
    val netState by networkViewModel.state.collectAsStateWithLifecycle()
    val fsState by fileSystemViewModel.state.collectAsStateWithLifecycle()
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
    val cust = custState.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var clipboardSnapshot by remember { mutableStateOf("") }
    var pickedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }
    var pickedQrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedZipUri by remember { mutableStateOf<Uri?>(null) }
    var pendingAiImageInstruction by remember { mutableStateOf<String?>(null) }
    var previousObservedTabId by remember { mutableStateOf<String?>(null) }
    var showCastDialog by remember { mutableStateOf(false) }
    var editingLocalMetadata by remember { mutableStateOf<LocalMediaEntry?>(null) }
    var pendingMicPermissionAction by remember { mutableStateOf<String?>(null) }
    var pendingMergePdfUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingSplitPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pendingSplitRange by remember { mutableStateOf(1 to 2) }
    var pendingCompressPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImagesToPdfUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingBackupPassphrase by remember { mutableStateOf("wbroser2026") }
    var pendingSqlQuery by remember { mutableStateOf("") }
    var pendingBiometricTabId by remember { mutableStateOf<String?>(null) }
    var pendingBiometricAction by remember { mutableStateOf("UNLOCK") }
    val currentHost = remember(state.activeTab?.url) {
        SmartOmniboxEngine.extractHost(state.activeTab?.url.orEmpty())
    }

    LaunchedEffect(custState.notice) {
        val msg = custState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        customizationViewModel.consumeNotice()
    }
    LaunchedEffect(libState.notice) {
        val msg = libState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        libraryViewModel.consumeNotice()
    }
    LaunchedEffect(extState.notice) {
        val msg = extState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        extensionsViewModel.consumeNotice()
    }
    // AI Distraction Blocker (544)
    LaunchedEffect(currentHost, extState.aiSettings.distractionBlockerEnabled, extState.aiSettings.zeroAiMode) {
        if (extState.aiSettings.distractionBlockerEnabled && !extState.aiSettings.zeroAiMode &&
            currentHost.isNotBlank() && extState.aiSettings.distractionDomains.any { currentHost.endsWith(it) }
        ) {
            snackbarHostState.showSnackbar("Pengingat Fokus AI: Anda membuka $currentHost saat mode kerja aktif.")
        }
    }

    // SAF Pickers for Batch 6 Extensions & Native Plugins
    val sideloadPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                } ?: uri.lastPathSegment ?: "extension.zip"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                if (bytes.isNotEmpty()) extensionsViewModel.sideloadExtensionBytes(bytes, name)
            }.onFailure { extensionsViewModel.showNotice("Gagal membaca file ekstensi") }
        }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedPdfUri = uri
    }
    val epubPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "ebook.epub"
            context.contentResolver.openInputStream(uri)?.use { inp ->
                extensionsViewModel.loadEpubStream(inp, name)
            }
        }
    }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedZipUri = uri
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val aiInstr = pendingAiImageInstruction
            if (aiInstr != null) {
                pendingAiImageInstruction = null
                runCatching {
                    val bmp = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                    if (bmp != null) extensionsViewModel.analyzeBitmapWithAi(bmp, "Analisis Gambar AI", aiInstr)
                }
            } else {
                pickedImageUri = uri
            }
        }
    }
    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                pickedQrBitmap = context.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
            }
        }
    }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                val tabId = state.activeTab?.id
                if (tabId != null && state.activeTab?.url != HOME_URL) {
                    viewModel.webViewPool.extractPagePlainText(tabId) { txt ->
                        extensionsViewModel.runAiTask(spoken, "Konteks halaman (${state.activeTab?.title}):\n${txt.take(4500)}\n\nPertanyaan suara: $spoken")
                    }
                } else {
                    extensionsViewModel.runAiTask(spoken, spoken)
                }
            }
        }
    }

    // Batch 7 SAF & Runtime Permission Launchers (Media, Subtitles, Live Caption, Audio Record)
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                } ?: uri.lastPathSegment ?: "subtitle.srt"
                val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (txt.isNotBlank()) {
                    mediaViewModel.loadExternalSubtitleText(name, txt)
                    state.activeTab?.id?.let { viewModel.webViewPool.applyMediaToTab(it) }
                }
            }.onFailure { mediaViewModel.showBanner("Gagal memuat file subtitle") }
        }
    }
    val localMediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                } ?: uri.lastPathSegment ?: "media_lokal"
                val entry = mediaViewModel.addLocalMediaFromUri(uri, name)
                mediaViewModel.playLocalMedia(entry)
            }.onFailure { mediaViewModel.showBanner("Gagal membuka file media lokal") }
        }
    }
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingMicPermissionAction
        pendingMicPermissionAction = null
        if (granted) {
            when (action) {
                "LIVE_CAPTION" -> mediaViewModel.setLiveCaptionActive(true)
                "TAB_RECORD" -> mediaViewModel.toggleTabAudioRecording()
                "VOICE_MEMO" -> productivityViewModel.toggleVoiceMemoRecording(state.activeTab?.url)
            }
        } else {
            mediaViewModel.showBanner("Izin mikrofon ditolak; fitur rekam/transkrip memerlukan izin suara.")
        }
    }

    LaunchedEffect(Unit) {
        attemptSilentGoogleSignIn(context, CredentialManager.create(context), scope) { user ->
            if (user != null) {
                productivityViewModel.showBanner("Masuk otomatis sebagai ${user.displayName ?: user.email ?: "Akun Google"}")
            }
        }
    }

    LaunchedEffect(prodState.statusBanner) {
        val msg = prodState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        productivityViewModel.showBanner(null)
    }

    LaunchedEffect(state.activeTab?.url, prodState.focus.pomodoroRunning, prodState.focus.enforceAllowlistInFocus) {
        val url = state.activeTab?.url.orEmpty()
        if (url.startsWith("http")) {
            val alert = ProductivityEngine.computeSiteDistractionStatus(url, prodState.focus)
            if (alert != null) productivityViewModel.showBanner(alert)
            val routedProfile = productivityViewModel.findRoutedProfileForUrl(url)
            if (routedProfile != null && routedProfile.id != prodState.activeProfileId) {
                productivityViewModel.switchUserProfile(routedProfile.id)
            }
        }
    }

    LaunchedEffect(expState.statusBanner) {
        val msg = expState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        experimentalViewModel.showBanner(null)
    }

    LaunchedEffect(expState.a11y, expState.ambientTrueToneEnabled, expState.userStylePresets) {
        viewModel.webViewPool.applyAccessibilityToAll()
    }

    LaunchedEffect(netState.statusBanner) {
        val msg = netState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        networkViewModel.showBanner(null)
    }

    LaunchedEffect(netState.settings.offlineModeGlobal) {
        viewModel.webViewPool.applyNetworkModeToAll(netState.settings.offlineModeGlobal)
    }

    LaunchedEffect(netState.captivePortalDetected) {
        if (netState.captivePortalDetected) {
            snackbarHostState.showSnackbar("Captive Portal Wi-Fi terdeteksi! Buka halaman login hotspot jika diperlukan.")
        }
    }

    LaunchedEffect(currentHost, state.activeTabId) {
        networkViewModel.activeHostProvider = { currentHost }
        networkViewModel.activeTabProvider = {
            state.activeTab?.let { it.id to it.displayTitle }
        }
        networkViewModel.onAutoRetryOnlineRequested = {
            viewModel.webViewPool.reloadAllHttpTabs()
        }
    }

    LaunchedEffect(state.activeTab?.id, state.activeTab?.url) {
        while (true) {
            delay(1000L)
            if (currentHost.isNotBlank() && state.activeTab?.url?.startsWith("http") == true) {
                productivityViewModel.recordActiveHostSecond(currentHost)
            }
            state.activeTab?.let { curTab ->
                if (curTab.url.startsWith("http")) {
                    viewModel.webViewPool.captureScrollRatio(curTab.id, curTab.url)
                }
            }
            if (prodState.presentation.splitScrollSyncEnabled && state.tileLayout != TileLayout.SINGLE) {
                state.activeTabId.takeIf { it.isNotBlank() }?.let { tid ->
                    viewModel.webViewPool.syncSplitScroll(tid, state.tileTabIds)
                }
            }
        }
    }

    LaunchedEffect(state.activeTabId) {
        val prev = previousObservedTabId
        val next = state.activeTabId
        if (prev != null && prev != next) {
            mediaViewModel.onTabSwitched(prev, next)
        }
        previousObservedTabId = next
        if (next.isNotBlank()) {
            viewModel.webViewPool.inspectMediaTab(next, state.activeTab?.displayTitle.orEmpty())
        }
    }

    LaunchedEffect(mediaState.gamingSettings.gameModeBoost) {
        if (mediaState.gamingSettings.gameModeBoost) {
            viewModel.hibernateInactiveTabs()
        }
    }

    LaunchedEffect(mediaState.statusBanner) {
        val msg = mediaState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mediaViewModel.showBanner(null)
    }

    val harPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val txt = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (txt.isNotBlank()) devToolsViewModel.importHarLogs(txt)
            }.onFailure { devToolsViewModel.showBanner("Gagal membaca file .har") }
        }
    }

    // Batch 9 SAF Pickers (PDF Merge/Split/Compress/Images-to-PDF, AES Backup, Browser Bookmark Migration)
    val pdfMergeOutputLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { outUri ->
        val inputs = pendingMergePdfUris
        pendingMergePdfUris = emptyList()
        if (outUri != null && inputs.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(outUri)?.use { out ->
                    ProductivityEngine.mergePdfUris(context, inputs, out).onSuccess { count ->
                        productivityViewModel.showBanner("PDF digabungkan ($count halaman)")
                    }.onFailure { err ->
                        productivityViewModel.showBanner("Gagal gabung PDF: ${err.message}")
                    }
                }
            }
        }
    }
    val pdfMergeInputPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            pendingMergePdfUris = uris
            pdfMergeOutputLauncher.launch("wbroser_merged.pdf")
        }
    }
    val pdfSplitOutputLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { outUri ->
        val inp = pendingSplitPdfUri
        pendingSplitPdfUri = null
        if (outUri != null && inp != null) {
            runCatching {
                context.contentResolver.openOutputStream(outUri)?.use { out ->
                    ProductivityEngine.splitOrCompressPdf(context, inp, out, pendingSplitRange.first, pendingSplitRange.second, 1f)
                        .onSuccess { n -> productivityViewModel.showBanner("PDF dipotong ($n halaman)") }
                        .onFailure { err -> productivityViewModel.showBanner("Gagal potong PDF: ${err.message}") }
                }
            }
        }
    }
    val pdfSplitInputPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingSplitPdfUri = uri
            pdfSplitOutputLauncher.launch("wbroser_split.pdf")
        }
    }
    val pdfCompressOutputLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { outUri ->
        val inp = pendingCompressPdfUri
        pendingCompressPdfUri = null
        if (outUri != null && inp != null) {
            runCatching {
                context.contentResolver.openOutputStream(outUri)?.use { out ->
                    ProductivityEngine.splitOrCompressPdf(context, inp, out, scaleFactor = 0.65f)
                        .onSuccess { n -> productivityViewModel.showBanner("PDF dikompresi ($n halaman, skala 65%)") }
                        .onFailure { err -> productivityViewModel.showBanner("Gagal kompres PDF: ${err.message}") }
                }
            }
        }
    }
    val pdfCompressInputPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingCompressPdfUri = uri
            pdfCompressOutputLauncher.launch("wbroser_compressed.pdf")
        }
    }
    val imagesToPdfOutputLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { outUri ->
        val imgs = pendingImagesToPdfUris
        pendingImagesToPdfUris = emptyList()
        if (outUri != null && imgs.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(outUri)?.use { out ->
                    ProductivityEngine.imagesToPdf(context, imgs, out)
                        .onSuccess { n -> productivityViewModel.showBanner("$n gambar dikonversi ke PDF") }
                        .onFailure { err -> productivityViewModel.showBanner("Gagal konversi gambar: ${err.message}") }
                }
            }
        }
    }
    val imagesToPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        if (uris.isNotEmpty()) {
            pendingImagesToPdfUris = uris
            imagesToPdfOutputLauncher.launch("wbroser_images.pdf")
        }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val plain = productivityViewModel.exportFullStateJson(state.allTabs, state.bookmarks)
                val encrypted = ProductivityEngine.encryptBackupJson(plain, pendingBackupPassphrase.ifBlank { "wbroser2026" })
                context.contentResolver.openOutputStream(uri)?.use { it.write(encrypted.toByteArray(Charsets.UTF_8)) }
                productivityViewModel.showBanner("Profil terenkripsi AES-256 berhasil diekspor")
            }.onFailure { productivityViewModel.showBanner("Gagal mengekspor cadangan: ${it.message}") }
        }
    }
    val backupImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val decrypted = ProductivityEngine.decryptBackupJson(raw, pendingBackupPassphrase.ifBlank { "wbroser2026" }).getOrNull()
                if (decrypted != null) {
                    productivityViewModel.importFullStateJson(decrypted) { bms ->
                        viewModel.addImportedBookmarksBatch(bms)
                    }
                } else {
                    productivityViewModel.showBanner("Kata sandi cadangan salah atau format tidak valid")
                }
            }.onFailure { productivityViewModel.showBanner("Gagal membaca file cadangan") }
        }
    }
    val bookmarkImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val parsed = ProductivityEngine.parseImportedBookmarks(raw)
                if (parsed.isNotEmpty()) {
                    viewModel.addImportedBookmarksBatch(parsed)
                    libraryViewModel.importBookmarksRaw(raw)
                    productivityViewModel.showBanner("${parsed.size} bookmark Chrome/Firefox/Edge diimpor")
                } else {
                    productivityViewModel.showBanner("Tidak ada bookmark ditemukan di file tersebut")
                }
            }.onFailure { productivityViewModel.showBanner("Gagal membaca file bookmark") }
        }
    }

    LaunchedEffect(devState.statusBanner) {
        val msg = devState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        devToolsViewModel.showBanner(null)
    }

    // Batch 10 SAF Pickers, Biometric Device Credential & Voice Control Launchers
    val warcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                experimentalViewModel.setWarcRecords(ExperimentalEngine.inspectWarcStream(raw))
            }.onFailure { experimentalViewModel.showBanner("Gagal membaca arsip .warc") }
        }
    }
    val sqlitePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val summary = ExperimentalEngine.inspectSqliteFile(context, uri, pendingSqlQuery)
            experimentalViewModel.setSqliteSummary(summary)
        }
    }
    val universalCfgExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val json = experimentalViewModel.exportUniversalConfigJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                experimentalViewModel.showBanner("Konfigurasi .browsercfg berhasil diekspor")
            }.onFailure { experimentalViewModel.showBanner("Gagal mengekspor .browsercfg") }
        }
    }
    val universalCfgImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                experimentalViewModel.importUniversalConfigJson(raw)
            }.onFailure { experimentalViewModel.showBanner("Gagal membaca .browsercfg") }
        }
    }
    val biometricUnlockLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val tid = pendingBiometricTabId
        val act = pendingBiometricAction
        pendingBiometricTabId = null
        if (res.resultCode == Activity.RESULT_OK && tid != null) {
            if (act == "TOGGLE") experimentalViewModel.toggleBiometricLockForTab(tid)
            else experimentalViewModel.markTabBiometricUnlocked(tid)
        } else if (tid != null) {
            experimentalViewModel.showBanner("Verifikasi kunci perangkat dibatalkan")
        }
    }
    val requestDeviceCredentialForTab: (String, String) -> Unit = { tabId, action ->
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        @Suppress("DEPRECATION")
        val confirmIntent = if (km?.isDeviceSecure == true) {
            km.createConfirmDeviceCredentialIntent("Verifikasi Pemilik Tab", "Konfirmasi identitas untuk membuka atau mengunci tab privat.")
        } else null
        if (confirmIntent != null) {
            pendingBiometricTabId = tabId
            pendingBiometricAction = action
            biometricUnlockLauncher.launch(confirmIntent)
        } else {
            if (action == "TOGGLE") experimentalViewModel.toggleBiometricLockForTab(tabId)
            else experimentalViewModel.markTabBiometricUnlocked(tabId)
        }
    }
    val voiceCommandLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty().lowercase().trim()
            if (spoken.isNotBlank()) {
                when {
                    "tab baru" in spoken || "new tab" in spoken -> viewModel.createTab()
                    "kembali" in spoken || "back" in spoken -> viewModel.goBack()
                    "maju" in spoken || "forward" in spoken -> viewModel.goForward()
                    "segarkan" in spoken || "reload" in spoken || "refresh" in spoken -> viewModel.reload(false)
                    "mode baca" in spoken || "reader" in spoken -> viewModel.toggleReaderMode()
                    "gulir ke bawah" in spoken || "scroll down" in spoken -> state.activeTab?.let {
                        viewModel.webViewPool.evaluateCustomJs(it.id, "window.scrollBy({top: 520, behavior: 'smooth'});")
                    }
                    "gulir ke atas" in spoken || "scroll up" in spoken -> state.activeTab?.let {
                        viewModel.webViewPool.evaluateCustomJs(it.id, "window.scrollBy({top: -520, behavior: 'smooth'});")
                    }
                    else -> viewModel.submitOmnibox(spoken, forceSearch = false)
                }
                experimentalViewModel.showBanner("Perintah suara: \"$spoken\"")
            }
        }
    }

    // Batch 11 SAF Launchers (Diagnostic Report Export & Offline Cache Bundle Export/Import)
    val diagnosticReportExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            runCatching {
                val rep = NetworkEngine.buildDiagnosticReport(netState)
                context.contentResolver.openOutputStream(uri)?.use { it.write(rep.toByteArray(Charsets.UTF_8)) }
                networkViewModel.showBanner("Laporan diagnostik jaringan berhasil diekspor")
            }.onFailure { networkViewModel.showBanner("Gagal mengekspor laporan diagnostik") }
        }
    }
    val offlineCacheExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val tab = state.activeTab
            if (tab != null && tab.url.startsWith("http")) {
                viewModel.webViewPool.extractHtml(tab.id) { html ->
                    runCatching {
                        val pkg = NetworkEngine.buildOfflineCachePackage(netState.tabStats, mapOf(tab.url to html))
                        context.contentResolver.openOutputStream(uri)?.use { it.write(pkg.toByteArray(Charsets.UTF_8)) }
                        networkViewModel.showBanner("Paket cache offline halaman berhasil diekspor")
                    }.onFailure { networkViewModel.showBanner("Gagal mengekspor paket cache") }
                }
            } else {
                val pkg = NetworkEngine.buildOfflineCachePackage(netState.tabStats, emptyMap())
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(pkg.toByteArray(Charsets.UTF_8)) }
                    networkViewModel.showBanner("Paket statistik cache diekspor")
                }
            }
        }
    }
    val offlineCacheImportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val arr = JSONObject(raw).optJSONArray("pages")
                if (arr != null && arr.length() > 0) {
                    val first = arr.getJSONObject(0)
                    val targetUrl = first.optString("url")
                    if (targetUrl.isNotBlank()) viewModel.createTab(targetUrl, switchTo = true)
                    networkViewModel.showBanner("${arr.length()} halaman arsip cache offline dimuat")
                } else {
                    networkViewModel.showBanner("Paket cache tidak berisi halaman")
                }
            }.onFailure { networkViewModel.showBanner("Gagal membaca file paket cache") }
        }
    }

    // Batch 12 SAF & OS Integration Launchers
    LaunchedEffect(fsState.statusBanner) {
        val msg = fsState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        fileSystemViewModel.showBanner(null)
    }

    // Batch 13 & 14 Live Render & Web Standards Effects
    LaunchedEffect(renderState.statusBanner) {
        val msg = renderState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        renderViewModel.showBanner(null)
    }
    LaunchedEffect(webStdState.statusBanner) {
        val msg = webStdState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        webStandardsViewModel.showBanner(null)
    }
    LaunchedEffect(renderState.settings) {
        viewModel.webViewPool.applyRenderToAll()
    }
    LaunchedEffect(webStdState.settings) {
        viewModel.webViewPool.applyWebStandardsToAll()
    }
    LaunchedEffect(powerState.statusBanner) {
        val msg = powerState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        powerTabViewModel.showBanner(null)
    }
    LaunchedEffect(powerState.settings) {
        viewModel.webViewPool.applyPowerTabToAll()
    }
    LaunchedEffect(state.activeWindowId) {
        powerTabViewModel.recordWindowFocus(state.activeWindowId)
    }
    var pendingSessionExportContent by remember { mutableStateOf("") }
    val sessionExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingSessionExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingSessionExportContent.toByteArray(Charsets.UTF_8)) }
                powerTabViewModel.showBanner("Sesi tab berhasil diekspor ke perangkat")
            }.onFailure {
                powerTabViewModel.showBanner("Gagal mengekspor sesi tab")
            }
        }
    }
    LaunchedEffect(dpState.statusBanner) {
        val msg = dpState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        dataPrivacyViewModel.showBanner(null)
    }
    LaunchedEffect(dpState.settings) {
        viewModel.webViewPool.applyDataPrivacyToAll()
    }
    LaunchedEffect(state.activeSheet, state.activeTab?.url) {
        if (state.activeSheet is ActiveSheet.DataPrivacyHub) {
            clipboardSnapshot = viewModel.getClipboardText()
            dataPrivacyViewModel.refreshForActivePage(
                url = state.activeTab?.url.orEmpty(),
                containerId = state.activeTab?.containerId ?: "default",
                trackersBlocked = privacyState.stats.trackersBlocked,
                historyCount = state.history.size,
                downloadsCount = libState.downloads.size,
                openUrls = state.allTabs.map { it.url }
            )
        } else if (state.activeSheet is ActiveSheet.SecurityHardeningHub) {
            securityHardeningViewModel.refreshProcessMonitor(
                tabs = state.allTabs,
                liveTabIds = state.allTabs.filter { !it.isHibernated }.map { it.id }.toSet()
            )
        }
    }
    LaunchedEffect(secState.statusBanner) {
        val msg = secState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        securityHardeningViewModel.showBanner(null)
    }
    LaunchedEffect(secState.settings) {
        viewModel.webViewPool.applySecurityHardeningToAll()
    }
    LaunchedEffect(docState.statusBanner) {
        val msg = docState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        docStudioViewModel.showBanner(null)
    }
    var pendingDocPdfExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingDocTextExportContent by remember { mutableStateOf("") }
    val docPdfOpenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) docStudioViewModel.loadPdfUri(uri)
    }
    val docAnyOpenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) docStudioViewModel.openDocumentUri(uri)
    }
    val docPdfSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val bytes = pendingDocPdfExportBytes
        if (uri != null && bytes != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                docStudioViewModel.showBanner("Dokumen PDF baru berhasil disimpan")
            }.onFailure {
                docStudioViewModel.showBanner("Gagal menyimpan berkas PDF")
            }
        }
    }
    val docTextSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingDocTextExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingDocTextExportContent.toByteArray(Charsets.UTF_8)) }
                docStudioViewModel.showBanner("Dokumen teks berhasil diekspor")
            }.onFailure {
                docStudioViewModel.showBanner("Gagal mengekspor dokumen teks")
            }
        }
    }
    var pendingOmniboxJsonContent by remember { mutableStateOf("") }
    val omniboxJsonSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && pendingOmniboxJsonContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingOmniboxJsonContent.toByteArray(Charsets.UTF_8)) }
                omniboxProViewModel.showBanner("Konfigurasi JSON berhasil diekspor.")
            }.onFailure { omniboxProViewModel.showBanner("Gagal mengekspor berkas JSON.") }
        }
    }
    val omniboxEnginesImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { omniboxProViewModel.importEnginesJson(it) }
        }
    }
    val omniboxKeybindingsImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { omniboxProViewModel.importKeybindingsJson(it) }
        }
    }
    var pendingEnterpriseExportContent by remember { mutableStateOf("") }
    val enterpriseExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && pendingEnterpriseExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingEnterpriseExportContent.toByteArray(Charsets.UTF_8)) }
                enterpriseViewModel.showBanner("Berkas kebijakan/audit berhasil diekspor.")
            }.onFailure { enterpriseViewModel.showBanner("Gagal mengekspor berkas.") }
        }
    }
    var pendingDownloadProExportContent by remember { mutableStateOf("") }
    val downloadProExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && pendingDownloadProExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingDownloadProExportContent.toByteArray(Charsets.UTF_8)) }
                downloadProViewModel.showBanner("Riwayat/daftar unduhan berhasil diekspor.")
            }.onFailure { downloadProViewModel.showBanner("Gagal mengekspor berkas unduhan.") }
        }
    }
    val downloadBatchImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                val urls = DownloadProEngine.parseBatchUrls(text)
                downloadProViewModel.enqueueBatch(urls)
            }
        }
    }
    var pendingVaultExportContent by remember { mutableStateOf("") }
    val vaultExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null && pendingVaultExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingVaultExportContent.toByteArray(Charsets.UTF_8)) }
                vaultProViewModel.showBanner("Cadangan/ekspor brankas berhasil disimpan.")
            }.onFailure { vaultProViewModel.showBanner("Gagal menyimpan berkas brankas.") }
        }
    }
    val vaultCsvImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { vaultProViewModel.importCsvOrJson(it) }
        }
    }
    val vaultKdbxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.let { bytes ->
                val (_, info) = VaultProEngine.inspectKdbxHeader(bytes)
                vaultProViewModel.showBanner(info)
            }
        }
    }
    val vaultCertLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.let { bytes ->
                val fname = uri.lastPathSegment?.substringAfterLast('/') ?: "sertifikat.p12"
                vaultProViewModel.registerClientCert(fname, fname, bytes, 365L)
            }
        }
    }
    var pendingDataPrivacyExportContent by remember { mutableStateOf("") }
    val dataPrivacyExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingDataPrivacyExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingDataPrivacyExportContent.toByteArray(Charsets.UTF_8)) }
                dataPrivacyViewModel.showBanner("Berkas privasi/cookie berhasil diekspor")
            }.onFailure {
                dataPrivacyViewModel.showBanner("Gagal mengekspor berkas privasi")
            }
        }
    }
    var pendingArchiveExtractPassword by remember { mutableStateOf("") }
    var pendingExifStripCopy by remember { mutableStateOf(false) }
    var pendingShortcutExportContent by remember { mutableStateOf("") }
    var pendingSystemLogContent by remember { mutableStateOf("") }

    val fsTreePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val label = treeUri.lastPathSegment?.substringAfterLast(':') ?: "Folder Perangkat"
            fileSystemViewModel.addLocalBookmark(label, fileSystemViewModel.getSandboxDir("downloads").absolutePath)
            fileSystemViewModel.showBanner("Folder perangkat '$label' terhubung")
        }
    }
    val fsInspectArchivePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) fileSystemViewModel.inspectArchiveUri(uri)
    }
    val fsExtractArchivePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) fileSystemViewModel.extractArchiveUri(uri, pendingArchiveExtractPassword)
    }
    val fsHashPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) fileSystemViewModel.computeHashesFromUri(uri)
    }
    val fsExifPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) fileSystemViewModel.inspectAndStripExif(uri, pendingExifStripCopy)
    }
    val fsUrlShortcutExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingShortcutExportContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingShortcutExportContent.toByteArray(Charsets.UTF_8)) }
                fileSystemViewModel.showBanner("Pintasan .url berhasil diekspor")
            }
        }
    }
    val fsSystemLogExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null && pendingSystemLogContent.isNotBlank()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(pendingSystemLogContent.toByteArray(Charsets.UTF_8)) }
                fileSystemViewModel.showBanner("Log diagnostik sistem berhasil diekspor")
            }
        }
    }
    val postNotificationHelper: () -> Unit = {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel("wbroser_os_events", "Status Sistem & Unduhan", NotificationManager.IMPORTANCE_DEFAULT)
                nm.createNotificationChannel(ch)
            }
            val notif = NotificationCompat.Builder(context, "wbroser_os_events")
                .setSmallIcon(com.example.R.mipmap.ic_launcher)
                .setContentTitle("WBroser Terhubung ke OS")
                .setContentText("Layanan notifikasi sistem & pemantau unduhan aktif.")
                .setAutoCancel(true)
                .build()
            nm.notify(1201, notif)
            fileSystemViewModel.showBanner("Notifikasi sistem dikirim ke panel OS")
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) postNotificationHelper()
        else fileSystemViewModel.showBanner("Izin notifikasi ditolak; notifikasi OS tidak dapat ditampilkan")
    }

    // SAF Save HTML launcher
    val saveHtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val tabId = state.activeTab?.id ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.webViewPool.extractHtml(tabId) { html ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(html.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.showToast("Halaman disimpan sebagai HTML")
                }.onFailure {
                    viewModel.showToast("Gagal menyimpan file HTML")
                }
            }
        }
    }

    // SAF Save MHTML launcher
    val saveMhtmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("message/rfc822")
    ) { uri ->
        val tabId = state.activeTab?.id ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            val tmp = File(context.cacheDir, "page_archive.mht")
            viewModel.webViewPool.saveWebArchive(tabId, tmp.absolutePath) { savedPath ->
                if (savedPath != null && File(savedPath).exists()) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            File(savedPath).inputStream().use { inp -> inp.copyTo(out) }
                        }
                        viewModel.showToast("Halaman disimpan sebagai MHTML")
                    }.onFailure {
                        viewModel.showToast("Gagal menyimpan MHTML")
                    }
                } else {
                    viewModel.showToast("Arsip MHTML tidak tersedia untuk halaman ini")
                }
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    LaunchedEffect(privacyState.privacyNotice) {
        val msg = privacyState.privacyNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        privacyViewModel.consumeNotice()
    }

    LaunchedEffect(state.activeSheet, state.allTabs, state.activeTabId) {
        if (state.activeSheet == ActiveSheet.Performance) {
            performanceViewModel.refreshMetrics(
                tabs = state.allTabs,
                activeTabId = state.activeTabId,
                liveTabIds = viewModel.webViewPool.getLiveTabIds()
            )
        }
    }

    LaunchedEffect(state.isOmniboxFocused) {
        if (state.isOmniboxFocused) {
            clipboardSnapshot = viewModel.getClipboardText()
        }
    }

    // Back navigation priority: sheet -> palette -> reader -> find -> omnibox -> fullscreen -> web back
    BackHandler(
        enabled = state.activeSheet != ActiveSheet.None ||
            state.isReaderModeActive ||
            state.findState.isVisible ||
            state.isOmniboxFocused ||
            state.isFullScreen ||
            state.miniBrowser != null ||
            state.activeTab?.canGoBack == true ||
            (state.activeTab != null && state.activeTab?.url != HOME_URL)
    ) {
        when {
            state.activeSheet != ActiveSheet.None -> viewModel.dismissSheet()
            state.isOmniboxFocused -> viewModel.setOmniboxFocused(false)
            state.findState.isVisible -> viewModel.closeFindInPage()
            state.isReaderModeActive -> viewModel.toggleReaderMode()
            state.isFullScreen -> viewModel.toggleFullScreen()
            state.miniBrowser != null -> viewModel.closeMiniBrowser()
            else -> viewModel.goBack()
        }
    }

    val tiledTabs = remember(state.allTabs, state.tileTabIds) {
        state.tileTabIds.mapNotNull { id -> state.allTabs.firstOrNull { it.id == id } }
    }

    val suggestions = remember(
        state.omniboxQuery,
        omniProState,
        state.allTabs,
        state.groups,
        state.bookmarks,
        state.history,
        libState.downloads,
        currentHost
    ) {
        OmniboxProEngine.buildSuggestions(
            rawQuery = state.omniboxQuery,
            proState = omniProState,
            tabs = state.allTabs,
            groups = state.groups,
            bookmarks = state.bookmarks,
            history = state.history,
            downloads = libState.downloads,
            currentHost = currentHost
        )
    }

    val shareExternal: (String) -> Unit = { text ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan tautan"))
    }

    val commandActions = remember(state.activeTab, state.tileLayout, state.settings) {
        listOf(
            PaletteAction("cmd_new_tab", "Tab Baru", "Buka tab baru di ruang kerja aktif", "Perintah") { viewModel.createTab() },
            PaletteAction("cmd_incog", "Tab Penyamaran Baru", "Tab privat tanpa riwayat", "Perintah") { viewModel.createTab(isIncognito = true) },
            PaletteAction("cmd_reader", "Mode Baca (Reader Mode)", "Tampilan baca artikel bersih", "Perintah") { viewModel.toggleReaderMode() },
            PaletteAction("cmd_find", "Cari di Halaman (Regex)", "Cari teks dengan penanda scrollbar", "Perintah") { viewModel.showFindInPage() },
            PaletteAction("cmd_split2", "Split Screen 2 Layar", "Bagi tampilan menjadi 2 panel", "Perintah") { viewModel.setTileLayout(TileLayout.SPLIT_2) },
            PaletteAction("cmd_split4", "Split Screen 4 Layar", "Bagi tampilan menjadi 4 panel", "Perintah") { viewModel.setTileLayout(TileLayout.SPLIT_4) },
            PaletteAction("cmd_single", "Mode Layar Tunggal", "Keluar dari split screen", "Perintah") { viewModel.setTileLayout(TileLayout.SINGLE) },
            PaletteAction("cmd_vert", "Beralih ke Tab Vertikal", "Tampilkan tab secara vertikal", "Perintah") { viewModel.setTabBarMode(TabBarMode.VERTICAL) },
            PaletteAction("cmd_tree", "Beralih ke Tree Style Tabs", "Tampilkan hierarki induk-anak", "Perintah") { viewModel.setTabBarMode(TabBarMode.TREE) },
            PaletteAction("cmd_full", "Layar Penuh (F11)", "Sembunyikan antarmuka browser", "Perintah") { viewModel.toggleFullScreen() },
            PaletteAction("cmd_pip", "Picture-in-Picture (PiP)", "Layar melayang", "Perintah") { onEnterPip() },
            PaletteAction("cmd_hiber", "Tidurkan Tab Pasif", "Hemat RAM dan CPU", "Perintah") { viewModel.hibernateInactiveTabs() },
            PaletteAction("cmd_dup", "Tutup Tab Duplikat", "Bersihkan URL yang sama", "Perintah") { viewModel.closeDuplicateTabs() },
            PaletteAction("cmd_mute_other", "Bisukan Tab Lainnya", "Fokus audio di tab aktif", "Perintah") { viewModel.muteOtherTabs() },
            PaletteAction("cmd_hard_reload", "Muat Ulang Keras", "Abaikan cache lokal", "Perintah") { viewModel.reload(bypassCache = true) },
            PaletteAction("cmd_qr", "Kode QR Halaman", "Buat QR untuk dipindai ponsel", "Perintah") { viewModel.openSheet(ActiveSheet.QrCode) },
            PaletteAction("cmd_save", "Simpan Halaman", "HTML, MHTML, atau PDF", "Perintah") { viewModel.openSheet(ActiveSheet.SaveExport) },
            PaletteAction("cmd_sessions", "Sesi & Auto-Backup", "Simpan atau pulihkan sesi tab", "Perintah") { viewModel.openSheet(ActiveSheet.Sessions) },
            PaletteAction("cmd_ws", "Ruang Kerja (Workspaces)", "Beralih ruang kerja", "Perintah") { viewModel.openSheet(ActiveSheet.Workspaces) },
            PaletteAction("cmd_win", "Jendela Browser", "Kelola dan beri nama jendela", "Perintah") { viewModel.openSheet(ActiveSheet.Windows) },
            PaletteAction("cmd_bulk", "Buka Banyak URL", "Tempel daftar URL sekaligus", "Perintah") { viewModel.openSheet(ActiveSheet.OpenMultipleUrls) },
            PaletteAction("cmd_reopen", "Buka Kembali Tab Ditutup", "Pulihkan tab terakhir", "Perintah") { viewModel.reopenLastClosedTab() },
            PaletteAction("cmd_copy_all", "Salin Semua URL Terbuka", "Salin ke clipboard", "Perintah") { viewModel.copyAllOpenUrls() },
            PaletteAction("cmd_shield", "WBroser Shield (Privasi)", "Ad blocker, anti-tracker, firewall tab", "Privasi") { viewModel.openSheet(ActiveSheet.PrivacyShield) },
            PaletteAction("cmd_vault", "Vault Sandi, Kartu & DNS", "AES-256-GCM, DoH/DoT, laporan keamanan", "Privasi") { viewModel.openSheet(ActiveSheet.PrivacyVault) },
            PaletteAction("cmd_panic", "Tombol Panik (Hapus Semua)", "Tutup tab & bersihkan cookie/riwayat", "Privasi") { viewModel.panicClearAllTabs() },
            PaletteAction("cmd_perf", "Performa & Task Manager", "RAM, baterai, batas CPU/cache", "Performa") { viewModel.openSheet(ActiveSheet.Performance) },
            PaletteAction("cmd_perf_reset", "Reset Performa Sekali Klik", "Bersihkan cache & tidurkan tab pasif", "Performa") {
                viewModel.hibernateInactiveTabs()
                viewModel.webViewPool.freeMemoryAndCache()
                val freed = performanceViewModel.clearDiskCache()
                viewModel.showToast("Performa direset (~${freed} MB cache dibebaskan)")
            },
            PaletteAction("cmd_theme", "Tema & Kustomisasi UI", "OLED, aksen, bilah bawah, galeri, CSS", "Tema") { viewModel.openSheet(ActiveSheet.Customization) },
            PaletteAction("cmd_zen", "Mode Zen / Fokus", "Sembunyikan seluruh bilah antarmuka", "Tema") { customizationViewModel.toggleZenFocusMode() },
            PaletteAction("cmd_web_panels", "Sidebar Web Panels", "WhatsApp, Telegram, Notion melayang", "Tema") { customizationViewModel.toggleWebPanelSidebar() },
            PaletteAction("cmd_lib_bm", "Pustaka Bookmark & Koleksi", "Folder tak terbatas, Grid, Cek tautan mati", "Pustaka") { viewModel.openSheet(ActiveSheet.LibraryHub(0)) },
            PaletteAction("cmd_lib_quick_bm", "Editor Bookmark Cepat (Ctrl+D)", "Simpan dengan tag, catatan & kata kunci", "Pustaka") {
                viewModel.dismissSheet()
                libraryViewModel.openQuickBookmarkEditor(true)
            },
            PaletteAction("cmd_lib_read", "Daftar Baca Offline, Koleksi & RSS", "Baca offline, TTS Audio, RSS/OPML", "Pustaka") { viewModel.openSheet(ActiveSheet.LibraryHub(1)) },
            PaletteAction("cmd_lib_hist", "Riwayat & Heatmap Statistik", "Linimasa, per domain, hapus rentang", "Pustaka") { viewModel.openSheet(ActiveSheet.LibraryHub(2)) },
            PaletteAction("cmd_lib_dl", "Manajer Unduhan & Batch Grabber", "Resumable, Checksum, Grafik Kecepatan", "Pustaka") { viewModel.openSheet(ActiveSheet.LibraryHub(3)) },
            PaletteAction("cmd_ext_store", "Ekstensi & Userscript (MV2/MV3)", "Toko, Sideload .crx/.xpi, Editor Userscript", "Ekstensi") { viewModel.openSheet(ActiveSheet.ExtensionsHub(0)) },
            PaletteAction("cmd_ai_studio", "WBroser AI Studio (Sidebar)", "Ringkas halaman, Tab Organizer, Lens, Flashcard", "AI") { viewModel.openSheet(ActiveSheet.ExtensionsHub(2)) },
            PaletteAction("cmd_plugins", "Plugin Bawaan (PDF, EPUB, Cuaca, Web3)", "19 alat bawaan tanpa aplikasi luar", "Plugin") { viewModel.openSheet(ActiveSheet.ExtensionsHub(3)) },
            PaletteAction("cmd_media_hub", "Studio Media, PiP & Equalizer 10-Band", "Kontrol media global, EQ, volume 600%, ambient", "Media") { viewModel.openSheet(ActiveSheet.MediaHub(0)) },
            PaletteAction("cmd_media_gaming", "Mode Game, Gamepad & FPS HUD", "WebGPU, tombol stik, 60fps WebRTC, replay", "Gaming") { viewModel.openSheet(ActiveSheet.MediaHub(3)) },
            PaletteAction("cmd_media_diag", "Diagnostik Codec & HDR Video", "Cek AV1, VP9, HEVC, HDR10, DRM Widevine", "Media") { viewModel.openSheet(ActiveSheet.MediaHub(4)) },
            PaletteAction("cmd_dev_elements", "DevTools: Elements & CSS Inspector", "DOM editor, Box Model, Grid/Flex, WCAG kontras", "DevTools") { viewModel.openSheet(ActiveSheet.DevToolsHub(0)) },
            PaletteAction("cmd_dev_console", "DevTools: Console REPL & Breakpoints", "Jalankan JS, Live Expression, Pretty-Print", "DevTools") { viewModel.openSheet(ActiveSheet.DevToolsHub(1)) },
            PaletteAction("cmd_dev_net", "DevTools: Network, Waterfall & Mock API", "HAR, Throttling, Blokir URL, WebSocket, cURL", "DevTools") { viewModel.openSheet(ActiveSheet.DevToolsHub(2)) },
            PaletteAction("cmd_dev_audit", "DevTools: Lighthouse Audit & Device", "Responsive preview, Web Vitals, Heap snapshot", "DevTools") { viewModel.openSheet(ActiveSheet.DevToolsHub(3)) },
            PaletteAction("cmd_dev_flags", "Browser Flags (browser://flags)", "Fitur eksperimen WebGPU, Vulkan, BFCache, QUIC", "DevTools") { viewModel.openSheet(ActiveSheet.DevToolsHub(5)) },
            PaletteAction("cmd_prod_sync", "Cloud Sync, LAN P2P & Shared Workspace", "Google Sync, Clipboard Drop, Tim & Profil", "Produktivitas") { viewModel.openSheet(ActiveSheet.ProductivityHub(0)) },
            PaletteAction("cmd_prod_notes", "Catatan Sidebar, Kanban & Memo Suara", "Markdown, Web Clipping, Sticky Note & To-Do", "Produktivitas") { viewModel.openSheet(ActiveSheet.ProductivityHub(1)) },
            PaletteAction("cmd_prod_tools", "Pomodoro, TOTP 2FA, Sitasi & PDF Studio", "Timer Fokus, 2FA, Merge/Split/Compress PDF", "Produktivitas") { viewModel.openSheet(ActiveSheet.ProductivityHub(2)) },
            PaletteAction("cmd_prod_board", "Papan Tulis Kolaboratif (Whiteboard)", "Kanvas coretan bebas & anotasi cepat", "Produktivitas") { productivityViewModel.toggleWhiteboard(true) },
            PaletteAction("cmd_prod_briefing", "Ringkasan Briefing Pagi", "Lihat agenda rapat, tugas & streak produktivitas", "Produktivitas") { productivityViewModel.toggleMorningBriefing(true) },
            PaletteAction("cmd_exp_a11y", "Aksesibilitas, Read Aloud TTS & Terjemahan", "Bionic, Disleksia, Buta Warna, Vimium, RTL", "Aksesibilitas") { viewModel.openSheet(ActiveSheet.ExperimentalHub(0)) },
            PaletteAction("cmd_exp_labs", "Lab Eksperimen, Spasial 3D & Sandbox", "WebMCP, Mesh P2P, Time-Travel, WARC, SQLite", "Eksperimen") { viewModel.openSheet(ActiveSheet.ExperimentalHub(1)) },
            PaletteAction("cmd_exp_diag", "Diagnostik, Kiosk, Audit & .browsercfg", "Telemetry Zero-Track, Checksum APK, Impor/Ekspor", "Sistem") { viewModel.openSheet(ActiveSheet.ExperimentalHub(2)) },
            PaletteAction("cmd_exp_3d", "Galeri Tab Spasial 3D", "Tampilan kartu 3D perspektif untuk semua tab", "Eksperimen") { viewModel.dismissSheet(); experimentalViewModel.toggleSpatial3dGallery(true) },
            PaletteAction("cmd_exp_cheatsheet", "Cheatsheet Pintasan Power-User (F1)", "Lihat daftar pintasan keyboard & omnibox", "Sistem") { viewModel.dismissSheet(); experimentalViewModel.toggleCheatsheet(true) },
            PaletteAction("cmd_net_routing", "Protokol Jaringan: Proxy, PAC & DNS", "SOCKS5, Hosts, DNSSEC, DoQ, ECH, OHTTP", "Jaringan") { viewModel.openSheet(ActiveSheet.NetworkHub(0)) },
            PaletteAction("cmd_net_traffic", "Jaringan: Grafik Bandwidth & Kuota", "TrafficStats live, User-Agent, HTTP/2-3, Simulasi", "Jaringan") { viewModel.openSheet(ActiveSheet.NetworkHub(1)) },
            PaletteAction("cmd_net_tools", "Jaringan: TLS, Ping, WHOIS & Explorer", "Cert Pin, mTLS, WebRTC TURN, Gemini/WebDAV/FTP", "Jaringan") { viewModel.openSheet(ActiveSheet.NetworkHub(2)) },
            PaletteAction("cmd_net_flush_dns", "Flush Cache DNS Internal", "Kosongkan cache DNS tanpa restart browser", "Jaringan") { viewModel.dismissSheet(); networkViewModel.flushDnsCache() },
            PaletteAction("cmd_net_offline", "Alihkan Mode Offline Global", "Putus atau pulihkan akses jaringan browser", "Jaringan") {
                viewModel.dismissSheet()
                networkViewModel.updateSettings { it.copy(offlineModeGlobal = !it.offlineModeGlobal) }
            },
            PaletteAction("cmd_fs_explorer", "Penjelajah File Lokal (file://)", "Explorer dua panel, pratinjau kode, batch rename", "File & OS") { viewModel.openSheet(ActiveSheet.FileSystemHub(0)) },
            PaletteAction("cmd_fs_archive", "Arsip ZIP/TAR/ISO, Hash & EXIF", "Ekstrak arsip, verifikasi SHA-256, hapus GPS foto", "File & OS") { viewModel.openSheet(ActiveSheet.FileSystemHub(1)) },
            PaletteAction("cmd_fs_system", "Integrasi OS, Pintasan & Diagnostik", "Pin shortcut, font sistem, aturan unduhan domain", "File & OS") { viewModel.openSheet(ActiveSheet.FileSystemHub(2)) },
            PaletteAction("cmd_render_typo", "Tipografi, Variable Fonts & HarfBuzz", "Subpixel, ligatur, OpenType, BiDi, font lokal", "Tipografi") { viewModel.openSheet(ActiveSheet.RenderHub(0)) },
            PaletteAction("cmd_render_layout", "Mesin Tata Letak CSS & Grafis 2D/3D", "Subgrid, OKLCH mix, WebGL MSAA, V-Sync", "Grafis") { viewModel.openSheet(ActiveSheet.RenderHub(1)) },
            PaletteAction("cmd_render_print", "Cetak PDF Vektor & Diagnostik GPU", "Ukuran kertas, HUD DOM/layer, metrik halaman", "Grafis") { viewModel.openSheet(ActiveSheet.RenderHub(2)) },
            PaletteAction("cmd_webstd_probe", "Uji Kepatuhan Standar Web & JS Benchmark", "Cek ECMAScript, Wasm, Workers, OPFS, WebCodecs", "Standar Web") { viewModel.openSheet(ActiveSheet.WebStandardsHub(0)) },
            PaletteAction("cmd_webstd_apis", "Mesin JS, WebAssembly & API Web Modern", "Workers, Streams, IndexedDB, Shadow DOM, Observers", "Standar Web") { viewModel.openSheet(ActiveSheet.WebStandardsHub(1)) },
            PaletteAction("cmd_webstd_sec", "Kebijakan Keamanan Web & CSP Reporting", "Sanitizer, Trusted Types, COOP/COEP, Referrer", "Standar Web") { viewModel.openSheet(ActiveSheet.WebStandardsHub(2)) },
            PaletteAction("cmd_powertab_matrix", "Matriks Tab, Tumpukan & Grup Otomatis", "Kisi domain, usia tab, RAM, tidurkan grup", "Manajemen Tab") { viewModel.openSheet(ActiveSheet.PowerTabHub(0)) },
            PaletteAction("cmd_powertab_split", "Split Screen, Jendela & Snapshot Sesi", "Tukar panel, gabung jendela, diff sesi, templat", "Manajemen Tab") { viewModel.openSheet(ActiveSheet.PowerTabHub(1)) },
            PaletteAction("cmd_powertab_rules", "Aturan Perilaku Tab, Tree & Pintasan", "Redirect fokus, regex judul, proteksi skrip", "Manajemen Tab") { viewModel.openSheet(ActiveSheet.PowerTabHub(2)) },
            PaletteAction("cmd_powertab_autogroup", "Kelompokkan Tab Otomatis per Domain", "Satukan tab berdasarkan situs yang sama", "Manajemen Tab") { viewModel.dismissSheet(); viewModel.autoGroupTabsByDomain() },
            PaletteAction("cmd_powertab_mergewin", "Gabungkan Semua Jendela", "Pindahkan semua tab jendela ke jendela aktif", "Manajemen Tab") { viewModel.dismissSheet(); viewModel.mergeAllWindows() },
            PaletteAction("cmd_powertab_muteall", "Bisukan Audio Semua Tab (Ctrl+Shift+M)", "Senyapkan seluruh tab aktif di browser", "Manajemen Tab") { viewModel.dismissSheet(); viewModel.muteAllTabsGlobally() },
            PaletteAction("cmd_dp_cookies", "Editor Cookie, LocalStorage & IndexedDB", "Edit cookie, isolasi container, Service Worker, Cache API", "Privasi Data") { viewModel.openSheet(ActiveSheet.DataPrivacyHub(0)) },
            PaletteAction("cmd_dp_fingerprint", "Anti-Sidik Jari, AMP Bypass & Pelacak URL", "Canvas, WebGL, CPU/RAM mask, timezone spoof, beacon", "Privasi Data") { viewModel.openSheet(ActiveSheet.DataPrivacyHub(1)) },
            PaletteAction("cmd_dp_vault", "Vault AES-256, Izin Global & Nuclear Wipe", "Ukuran data MB, hapus selektif, audit, hapus permanen", "Privasi Data") { viewModel.openSheet(ActiveSheet.DataPrivacyHub(2)) },
            PaletteAction("cmd_sec_sandbox", "Keamanan Exploit, CFI/ASLR & Isolasi Sandbox", "Profil Hardened, Kill-Switch, Monitor Proses, Port Localhost", "Keamanan") { viewModel.openSheet(ActiveSheet.SecurityHardeningHub(0)) },
            PaletteAction("cmd_sec_phishing", "Perisai DOM, Anti-Phishing & Audit Unduhan", "Blokir eval/Wasm, IDN Homograph, RTLO, DNS Sinkhole", "Keamanan") { viewModel.openSheet(ActiveSheet.SecurityHardeningHub(1)) },
            PaletteAction("cmd_sec_audit", "Diagnostik Keamanan Mandiri & Diff Kebijakan", "Self-test browser, kunci Read-Only, audit bypass SSL", "Keamanan") { viewModel.openSheet(ActiveSheet.SecurityHardeningHub(2)) },
            PaletteAction("cmd_sec_killswitch", "Emergency Kill-Switch Renderer", "Hentikan seluruh proses halaman web secara paksa", "Keamanan") { viewModel.dismissSheet(); viewModel.triggerEmergencyKillSwitch() },
            PaletteAction("cmd_doc_pdf", "PDF Studio Native (Anotasi, AcroForm & Redaksi)", "Gulir kontinu, 2 halaman, tanda tangan & ekspor", "Dokumen & PDF") { viewModel.openSheet(ActiveSheet.DocStudioHub(0)) },
            PaletteAction("cmd_doc_print", "Cetak Pro: N-up, Duplex, Margin & Artikel PDF", "Pratinjau reflow, A4/F4/Letter, PDF memanjang", "Dokumen & PDF") { viewModel.openSheet(ActiveSheet.DocStudioHub(1)) },
            PaletteAction("cmd_doc_reader", "Pembaca Markdown, EPUB, CBZ, JSON, CSV & SRT", "Daftar isi MD, pohon JSON, komik RTL, geser subtitle", "Dokumen & PDF") { viewModel.openSheet(ActiveSheet.DocStudioHub(2)) },
            PaletteAction("cmd_doc_utils", "Utilitas Teks, JWT, Regex, Diff & Konverter", "Scratchpad multi-baris, UUID, Cron, Warna, Timestamp", "Dokumen & PDF") { viewModel.openSheet(ActiveSheet.DocStudioHub(3)) },
            PaletteAction("cmd_settings", "Pengaturan WBroser", "URL lengkap, smooth scroll, tema", "Perintah") { viewModel.openSheet(ActiveSheet.Settings) }
        )
    }

    val isImmersive = state.isFullScreen || cust.zenFocusMode
    val hideOmniboxHere = (state.activeTab?.url == HOME_URL && !state.isOmniboxFocused) || cust.hideAddressBarOnNewTab

    CompositionLocalProvider(
        LocalLayoutDirection provides if (expState.a11y.rtlLayoutOverride) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
    Scaffold(
        snackbarHost = {
            if (cust.toastPosition == ToastPosition.BOTTOM) {
                SnackbarHost(snackbarHostState)
            }
        },
        floatingActionButton = {
            if (cust.showFab && !isImmersive && state.activeSheet != ActiveSheet.TabSwitcher) {
                FloatingActionButton(
                    onClick = { viewModel.openSheet(ActiveSheet.CommandPalette) },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Filled.Terminal, contentDescription = "Aksi cepat")
                }
            }
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background
    ) { _ ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .then(
                    if (isImmersive) Modifier
                    else Modifier.statusBarsPadding().navigationBarsPadding()
                )
                .imePadding()
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val useVerticalRail = !isImmersive && !powerState.settings.popOutMinimalMode && (
                state.settings.tabBarMode == TabBarMode.VERTICAL ||
                    state.settings.tabBarMode == TabBarMode.TREE ||
                    isWideScreen
                )

            val chromeModifier = if (cust.gradientTitleBar) {
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = if (cust.glassmorphismEnabled) 0.22f else 0.14f),
                                MaterialTheme.colorScheme.surface.copy(alpha = if (cust.glassmorphismEnabled) 0.90f else 1f)
                            )
                        )
                    )
            } else {
                Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surface.copy(alpha = if (cust.glassmorphismEnabled) 0.92f else 1f)
                    )
            }

            val omniboxChromeBlock: @Composable () -> Unit = {
                if (!isImmersive && !hideOmniboxHere) {
                    Column(
                        modifier = chromeModifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        if (enterpriseState.config.emergencyBroadcast.isNotBlank()) {
                            EmergencyBroadcastBar(
                                message = enterpriseState.config.emergencyBroadcast,
                                onDismiss = { enterpriseViewModel.updateConfig { it.copy(emergencyBroadcast = "") } },
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        if (enterpriseState.config.workProfileBadgeEnabled) {
                            WorkProfileBadge(modifier = Modifier.padding(bottom = 4.dp))
                        }
                        OmniboxBar(
                            activeTab = state.activeTab,
                            isFocused = state.isOmniboxFocused,
                            query = state.omniboxQuery,
                            showFullUrl = state.settings.showFullUrl,
                            showBreadcrumbs = state.showBreadcrumbs,
                            searchEngines = state.searchEngines,
                            suggestions = suggestions,
                            clipboardText = clipboardSnapshot,
                            proState = omniProState,
                            isBookmarked = state.bookmarks.any { it.url == state.activeTab?.url },
                            onFocusToggle = { viewModel.setOmniboxFocused(it) },
                            onQueryChange = { viewModel.updateOmniboxQuery(it) },
                            onSubmit = { q, force ->
                                val trimmed = q.trim()
                                if (trimmed.startsWith("wbroser://", true) || trimmed.startsWith("browser://", true) ||
                                    trimmed.startsWith("chrome://", true) || trimmed.startsWith("ai ", true) ||
                                    trimmed.startsWith("note ", true) || trimmed.startsWith("todo ", true)
                                ) {
                                    viewModel.submitOmnibox(trimmed, force)
                                } else {
                                    val activeEng = omniProState.engines.firstOrNull { it.id == omniProState.selectedEngineId }
                                        ?: omniProState.engines.firstOrNull { it.isDefault }
                                    val resolved = OmniboxProEngine.resolveAdvancedInput(
                                        raw = trimmed,
                                        engines = omniProState.engines,
                                        selectedEngine = activeEng,
                                        settings = omniProState.settings,
                                        currentHost = currentHost
                                    )
                                    omniboxProViewModel.recordSearchQuery(trimmed)
                                    viewModel.submitOmnibox(resolved, force)
                                }
                            },
                            onSuggestionClick = { item ->
                                when (item.type) {
                                    SuggestionType.CALC, SuggestionType.CONVERTER -> {
                                        viewModel.copyToClipboard("Hasil", item.actionValue, "Hasil disalin: ${item.actionValue}")
                                        viewModel.setOmniboxFocused(false)
                                    }
                                    SuggestionType.AI_SEARCH -> {
                                        viewModel.runAiGroundedSearch(item.actionValue)
                                        viewModel.setOmniboxFocused(false)
                                    }
                                    SuggestionType.OPEN_TAB -> {
                                        viewModel.selectTab(item.actionValue)
                                        viewModel.setOmniboxFocused(false)
                                    }
                                    SuggestionType.SEARCH_ENGINE -> {
                                        if (item.actionValue.startsWith(">")) {
                                            when (item.actionValue.drop(1)) {
                                                "clear_cache" -> { viewModel.webViewPool.freeMemoryAndCache(); viewModel.showToast("Cache dibersihkan") }
                                                "toggle_dark_mode" -> viewModel.updateSettings { it.copy(darkThemeOverride = !(it.darkThemeOverride ?: false)) }
                                                "new_incognito" -> viewModel.createTab(isIncognito = true)
                                                "open_pdf" -> viewModel.openSheet(ActiveSheet.DocStudioHub(0))
                                                "open_settings" -> viewModel.openSheet(ActiveSheet.Settings)
                                                "open_omnibox_hub" -> viewModel.openSheet(ActiveSheet.OmniboxProHub(0))
                                                "copy_domain" -> viewModel.copyToClipboard("Domain", currentHost, "Domain disalin: $currentHost")
                                                "copy_title" -> state.activeTab?.let { viewModel.copyToClipboard("Judul", it.displayTitle, "Judul disalin") }
                                                "go_up_dir" -> state.activeTab?.let { viewModel.navigateTab(it.id, OmniboxProEngine.goUpOneDirectory(it.url)) }
                                                "go_site_root" -> state.activeTab?.let { viewModel.navigateTab(it.id, OmniboxProEngine.goToSiteRoot(it.url)) }
                                            }
                                            viewModel.setOmniboxFocused(false)
                                        } else {
                                            viewModel.updateOmniboxQuery(item.actionValue)
                                        }
                                    }
                                    SuggestionType.SEARCH_QUERY -> {
                                        omniboxProViewModel.recordSearchQuery(item.actionValue)
                                        val activeEng = omniProState.engines.firstOrNull { it.id == omniProState.selectedEngineId }
                                            ?: omniProState.engines.firstOrNull { it.isDefault }
                                        val resolved = OmniboxProEngine.resolveAdvancedInput(
                                            raw = item.actionValue,
                                            engines = omniProState.engines,
                                            selectedEngine = activeEng,
                                            settings = omniProState.settings,
                                            currentHost = currentHost
                                        )
                                        viewModel.submitOmnibox(resolved, forceSearch = true)
                                    }
                                    SuggestionType.BOOKMARK, SuggestionType.HISTORY -> {
                                        viewModel.submitOmnibox(item.actionValue, forceSearch = false)
                                    }
                                }
                            },
                            onPasteAndGo = { viewModel.pasteAndGo() },
                            onPasteAndSearch = { viewModel.pasteAndSearch() },
                            onToggleBreadcrumbs = { viewModel.toggleBreadcrumbs() },
                            onBreadcrumbClick = { url -> state.activeTab?.let { viewModel.navigateTab(it.id, url) } },
                            onReload = { bypass -> viewModel.reload(bypass) },
                            onStop = { viewModel.stopLoading() },
                            onOpenAiQuick = {
                                val current = state.activeTab?.displayTitle.orEmpty()
                                viewModel.setOmniboxFocused(true)
                                viewModel.updateOmniboxQuery(if (current.isNotBlank() && state.activeTab?.url != HOME_URL) "ai ringkas $current" else "ai ")
                            },
                            onSelectEngine = { omniboxProViewModel.selectActiveEngine(it) },
                            onRemoveSearchHistoryItem = { omniboxProViewModel.removeSearchHistoryItem(it) },
                            onClearSearchHistory = { omniboxProViewModel.clearSearchHistory() },
                            onSeparateSearchQueryChange = { omniboxProViewModel.setSeparateSearchQuery(it) },
                            onSeparateSearchSubmit = { q ->
                                val activeEng = omniProState.engines.firstOrNull { it.id == omniProState.selectedEngineId }
                                    ?: omniProState.engines.firstOrNull { it.isDefault }
                                omniboxProViewModel.recordSearchQuery(q)
                                val url = OmniboxProEngine.resolveAdvancedInput(
                                    raw = q,
                                    engines = omniProState.engines,
                                    selectedEngine = activeEng,
                                    settings = omniProState.settings,
                                    currentHost = currentHost
                                )
                                omniboxProViewModel.setSeparateSearchQuery("")
                                viewModel.submitOmnibox(url, forceSearch = true)
                            },
                            onToggleBookmark = { viewModel.toggleBookmarkCurrent() },
                            onOpenQr = { viewModel.openSheet(ActiveSheet.QrCode) },
                            onOpenOmniboxHub = { viewModel.openSheet(ActiveSheet.OmniboxProHub(0)) },
                            onOpenTranslate = { viewModel.openSheet(ActiveSheet.ExperimentalHub(1)) },
                            onOpenPasswords = { viewModel.openSheet(ActiveSheet.PrivacyVault) },
                            onGoHome = {
                                state.activeTab?.let { viewModel.navigateTab(it.id, HOME_URL) } ?: viewModel.createTab(HOME_URL)
                            },
                            tabCount = state.currentWindowTabs.size,
                            onOpenTabSwitcher = { viewModel.openSheet(ActiveSheet.TabSwitcher) },
                            onOpenMenu = { viewModel.openSheet(ActiveSheet.BrowserMenu) }
                        )

                        if (!useVerticalRail && !powerState.settings.popOutMinimalMode) {
                            HorizontalTabStrip(
                                tabs = state.currentWindowTabs,
                                activeTabId = state.activeTabId,
                                mode = state.settings.tabBarMode,
                                powerSettings = powerState.settings,
                                unreadTabIds = powerState.unreadTabIds,
                                loadPulseTabIds = powerState.loadCompletedPulseTabIds,
                                customBadges = powerState.customBadgesByTabId,
                                onSelectTab = { viewModel.selectTab(it) },
                                onCloseTab = { viewModel.closeTab(it) },
                                onToggleMute = { viewModel.toggleMuteTab(it) },
                                onNewTab = { viewModel.createTab() },
                                onDoubleClickTab = { viewModel.handleDoubleClickTab(it) }
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Toast Host when user chooses TOP toast position (387)
                if (cust.toastPosition == ToastPosition.TOP) {
                    SnackbarHost(snackbarHostState)
                }

                // Movable Address Bar: TOP position (315)
                if (cust.addressBarPosition == AddressBarPosition.TOP) {
                    omniboxChromeBlock()
                }

                // Grounded AI Search Answer Banner
                AiGroundedAnswerCard(
                    state = state.aiSearchState,
                    onOpenSource = { url -> viewModel.createTab(url = url, switchTo = true) },
                    onDismiss = { viewModel.dismissAiSearch() },
                    onRetry = { q -> viewModel.runAiGroundedSearch(q) },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )

                // Find in Page Bar
                AnimatedVisibility(visible = state.findState.isVisible) {
                    FindInPageBar(
                        state = state.findState,
                        onQueryChange = { q, r, c -> viewModel.updateFindQuery(q, r, c) },
                        onNext = { viewModel.stepFindMatch(true) },
                        onPrev = { viewModel.stepFindMatch(false) },
                        onClose = { viewModel.closeFindInPage() },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Main Content Area (optional docked Vertical / Tree Tab Rail + Live WebViewport)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useVerticalRail) {
                            VerticalTabRail(
                                tabs = state.currentWindowTabs,
                                activeTabId = state.activeTabId,
                                treeStyle = state.settings.tabBarMode == TabBarMode.TREE,
                                powerSettings = powerState.settings,
                                unreadTabIds = powerState.unreadTabIds,
                                collapsedParentIds = powerState.collapsedTreeParentIds,
                                onToggleCollapseParent = { powerTabViewModel.toggleTreeBranchCollapsed(it) },
                                onSelectTab = { viewModel.selectTab(it) },
                                onCloseTab = { viewModel.closeTab(it) },
                                onNewTab = { viewModel.createTab() }
                            )
                        }

                        WebViewport(
                            tileLayout = state.tileLayout,
                            activeTab = state.activeTab,
                            tiledTabs = tiledTabs,
                            webViewPool = viewModel.webViewPool,
                            settings = state.settings,
                            findState = state.findState,
                            isFullScreen = state.isFullScreen,
                            workspaces = state.workspaces,
                            activeWorkspace = state.activeWorkspace,
                            bookmarks = state.bookmarks,
                            recentlyClosed = state.recentlyClosed,
                            sendToSelfItems = state.sendToSelfItems,
                            onSelectPaneTab = { viewModel.selectTab(it) },
                            onFocusOmnibox = { viewModel.setOmniboxFocused(true) },
                            onOpenUrl = { url -> state.activeTab?.let { viewModel.navigateTab(it.id, url) } ?: viewModel.createTab(url) },
                            onSwitchWorkspace = { viewModel.switchWorkspace(it) },
                            onOpenCommandPalette = { viewModel.openSheet(ActiveSheet.CommandPalette) },
                            onOpenAiSearch = {
                                viewModel.setOmniboxFocused(true)
                                viewModel.updateOmniboxQuery("ai ")
                            },
                            onOpenSplitScreen = {
                                viewModel.setTileLayout(
                                    if (state.tileLayout == TileLayout.SINGLE) TileLayout.SPLIT_2
                                    else TileLayout.SINGLE
                                )
                            },
                            onOpenTabSwitcher = { viewModel.openSheet(ActiveSheet.TabSwitcher) },
                            onReopenClosed = { viewModel.reopenClosedTab(it) },
                            onEdgeBack = { viewModel.goBack() },
                            onEdgeForward = { viewModel.goForward() },
                            onScrollTop = { viewModel.scrollToTop() },
                            onScrollBottom = { viewModel.scrollToBottom() },
                            onExitFullScreen = { viewModel.toggleFullScreen() },
                            onWakeTab = { viewModel.selectTab(it) },
                            splitDirection = powerState.settings.splitDirection,
                            onSwapSplitPanes = { viewModel.swapSplitPanes() },
                            onDetachSplitPane = { viewModel.detachSplitPane(it) },
                            onOpenSheet = { viewModel.openSheet(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Reader Mode Overlay
                    if (state.isReaderModeActive && state.readerArticle != null) {
                        ReaderModeOverlay(
                            article = state.readerArticle!!,
                            settings = state.settings.readerSettings,
                            onUpdateSettings = { viewModel.updateReaderSettings(it) },
                            onClose = { viewModel.toggleReaderMode() }
                        )
                    }

                    // Floating Mini-Browser Popup Window
                    state.miniBrowser?.let { mini ->
                        MiniBrowserFloatingWindow(
                            state = mini,
                            onExpandToTab = { url ->
                                viewModel.closeMiniBrowser()
                                viewModel.createTab(url = url, switchTo = true)
                            },
                            onClose = { viewModel.closeMiniBrowser() },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(12.dp)
                        )
                    }

                    if (dlProState.settings.floatingDropzoneEnabled) {
                        val activeDlCount = dlProState.items.count { it.status == TaskStatusPro.RUNNING || it.status == TaskStatusPro.QUEUED }
                        DownloadDropzoneOverlay(
                            activeCount = activeDlCount,
                            onPasteDownload = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                                if (clipText.startsWith("http://", true) || clipText.startsWith("https://", true)) {
                                    downloadProViewModel.enqueueDownload(clipText)
                                }
                                viewModel.openSheet(ActiveSheet.DownloadProHub(0))
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 84.dp)
                        )
                    }

                    if (a11yProState.settings.brightnessDimmerPercent > 0 ||
                        a11yProState.settings.readingMaskEnabled ||
                        a11yProState.settings.readingLineGuideEnabled ||
                        a11yProState.settings.onScreenNavToolbar
                    ) {
                        A11yLiveOverlays(
                            settings = a11yProState.settings,
                            readingGuideFractionY = a11yProState.readingGuideFractionY,
                            onGuideDragY = { a11yProViewModel.setReadingGuideFraction(it) },
                            onScrollUp = {
                                state.activeTab?.let { tab ->
                                    viewModel.webViewPool.evaluateCustomJs(tab.id, A11yProEngine.buildOverlapScrollJs(false, a11yProState.settings.pageScrollOverlapPercent)) {}
                                }
                            },
                            onScrollDown = {
                                state.activeTab?.let { tab ->
                                    viewModel.webViewPool.evaluateCustomJs(tab.id, A11yProEngine.buildOverlapScrollJs(true, a11yProState.settings.pageScrollOverlapPercent)) {}
                                }
                            },
                            onBack = { viewModel.goBack() },
                            onForward = { viewModel.goForward() },
                            onReload = { viewModel.reload(false) },
                            onCloseTab = { state.activeTab?.let { viewModel.closeTab(it.id) } }
                        )
                    }

                    if (mobileProState.settings.floatingNavBubbleEnabled ||
                        (mobileProState.settings.showOfflinePill && mobileProState.diagnostics.isOffline) ||
                        (mobileProState.settings.lowBatteryOledDimming && mobileProState.diagnostics.batteryPercent in 1..19 && !mobileProState.diagnostics.isCharging)
                    ) {
                        MobileLiveOverlays(
                            settings = mobileProState.settings,
                            diagnostics = mobileProState.diagnostics,
                            onBack = { viewModel.goBack() },
                            onForward = { viewModel.goForward() },
                            onNewTab = { viewModel.createTab() },
                            onScanQr = { viewModel.openSheet(ActiveSheet.QrCode) },
                            onReload = { viewModel.reload(false) }
                        )
                    }

                    // Full-screen Visual Tab Switcher Panel
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.activeSheet == ActiveSheet.TabSwitcher,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        TabSwitcherPanel(
                            tabs = state.currentWindowTabs,
                            activeTabId = state.activeTabId,
                            groups = state.groups,
                            workspaces = state.workspaces,
                            activeWorkspaceId = state.activeWorkspaceId,
                            thumbnails = state.thumbnails,
                            selectedTabIds = state.selectedTabIds,
                            isMultiSelectMode = state.isMultiSelectMode,
                            recentlyClosedCount = state.recentlyClosed.size,
                            onSelectTab = { viewModel.selectTab(it) },
                            onCloseTab = { viewModel.closeTab(it) },
                            onNewTab = { incog -> viewModel.createTab(isIncognito = incog) },
                            onDuplicateTab = { viewModel.duplicateTab(it) },
                            onTogglePin = { viewModel.togglePin(it) },
                            onToggleLock = { viewModel.toggleLock(it) },
                            onToggleHibernate = { viewModel.toggleHibernate(it) },
                            onToggleMute = { viewModel.toggleMuteTab(it) },
                            onMuteOtherTabs = { viewModel.muteOtherTabs() },
                            onCloseTabsToRight = { viewModel.closeTabsToRight(it) },
                            onCloseTabsToLeft = { viewModel.closeTabsToLeft(it) },
                            onCloseOtherTabs = { viewModel.closeOtherTabs(it) },
                            onCloseDuplicates = { viewModel.closeDuplicateTabs() },
                            onHibernateInactive = { viewModel.hibernateInactiveTabs() },
                            onDetachToNewWindow = { tabId -> viewModel.createWindow("Jendela Baru", moveTabId = tabId) },
                            onMoveOrder = { id, d -> viewModel.moveTabOrder(id, d) },
                            onEditTab = { id -> viewModel.openSheet(ActiveSheet.EditTab(id)) },
                            onToggleMultiSelect = { viewModel.toggleMultiSelect(it) },
                            onClearMultiSelect = { viewModel.clearMultiSelect() },
                            onStackSelected = { viewModel.stackSelectedTabs() },
                            onCloseSelected = { viewModel.closeSelectedTabs() },
                            onHibernateSelected = { viewModel.hibernateSelectedTabs() },
                            onCreateGroup = { parent -> viewModel.openSheet(ActiveSheet.CreateGroup(parent)) },
                            onToggleGroupCollapsed = { viewModel.toggleGroupCollapsed(it) },
                            onSwitchWorkspace = { viewModel.switchWorkspace(it) },
                            onOpenRecentlyClosed = { viewModel.openSheet(ActiveSheet.RecentlyClosed) },
                            onClosePanel = { viewModel.dismissSheet() }
                        )
                    }

                    // Collapsible / Floating Web Panels Sidebar (317–319)
                    if (custState.isWebPanelOpen && !isImmersive) {
                        WebPanelSidebarOverlay(
                            panels = cust.webPanels,
                            activePanel = custState.activeWebPanel,
                            floating = cust.floatingSidebarMode,
                            cornerRadiusDp = cust.cornerRadiusDp,
                            onSelectPanel = { customizationViewModel.selectWebPanel(it) },
                            onAddPanel = { n, u -> customizationViewModel.addWebPanel(n, u) },
                            onRemovePanel = { customizationViewModel.removeWebPanel(it) },
                            onExpandToTab = { url ->
                                customizationViewModel.toggleWebPanelSidebar(false)
                                viewModel.createTab(url = url, switchTo = true)
                            },
                            onClose = { customizationViewModel.toggleWebPanelSidebar(false) },
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }

                    // Subtle Zen / Focus Mode Exit Button (357)
                    if (cust.zenFocusMode) {
                        IconButton(
                            onClick = { customizationViewModel.toggleZenFocusMode() },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f), CircleShape)
                        ) {
                            Icon(Icons.Filled.FullscreenExit, contentDescription = "Keluar mode Zen")
                        }
                    }

                    // Eye Comfort Overlay: Blue Light / Warm Sepia / Monochrome tint (378–380)
                    if (cust.blueLightFilterPercent > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFFFFA000).copy(alpha = cust.blueLightFilterPercent / 220f))
                        )
                    }
                    if (cust.sepiaOverlayPercent > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF704214).copy(alpha = cust.sepiaOverlayPercent / 220f))
                        )
                    }
                    if (cust.monochromeMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF808080).copy(alpha = 0.28f))
                        )
                    }

                    // Batch 7 Media, Multi-Window PiP, FPS/Histogram HUD & Live Caption Overlays
                    BrowserMediaHudOverlays(
                        mediaState = mediaState,
                        viewModel = mediaViewModel,
                        onPlayPauseTab = { tid ->
                            viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.PLAY_PAUSE_MEDIA_JS) {
                                viewModel.webViewPool.inspectMediaTab(tid)
                            }
                        },
                        onToggleMuteTab = { tid -> viewModel.toggleMuteTab(tid) },
                        onSeekTab = { tid, sec ->
                            viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.seekToSecJs(sec)) {
                                viewModel.webViewPool.inspectMediaTab(tid)
                            }
                        },
                        onSwitchToTab = { tid -> viewModel.selectTab(tid) },
                        onExportReplay = { mediaViewModel.exportReplayClipMarker() }
                    )

                    // Batch 8 Docked / Floating DevTools Status Strip (750)
                    if (!prodState.enterprisePolicy.blockDeveloperTools && (devState.isPanelDockedOpen || devState.settings.coreWebVitalsOverlay)) {
                        DevToolsDockedFloatingStrip(
                            dockMode = devState.settings.dockMode,
                            vitLcpMs = devState.vitalsReport.lcpMs,
                            vitCls = devState.vitalsReport.clsScore,
                            showVitals = devState.settings.coreWebVitalsOverlay,
                            consoleCount = devState.consoleLogs.size,
                            netCount = devState.networkLogs.size,
                            onExpandFullDevTools = { viewModel.openSheet(ActiveSheet.DevToolsHub(0)) },
                            onCloseDocked = {
                                devToolsViewModel.toggleDockedPanel(false)
                                devToolsViewModel.updateSettings { it.copy(coreWebVitalsOverlay = false) }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // Batch 9 Productivity Overlays (Pomodoro HUD, World Clock, 20-20-20 Alert, Laser/Screen Annotation, Whiteboard, Morning Briefing)
                    ProductivityLiveOverlays(
                        prodState = prodState,
                        viewModel = productivityViewModel,
                        onOpenProductivityHub = { viewModel.openSheet(ActiveSheet.ProductivityHub(2)) },
                        onOpenUrl = { u -> state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u) }
                    )

                    // Batch 10 Experimental & Accessibility Overlays (Weather Rain, Reading Ruler, Visual Bell, TTS Word Highlight, Biometric Tab Shield, Spatial 3D Gallery, Infinite Canvas, Emoji, F1 Cheatsheet, Tour)
                    ExperimentalLiveOverlays(
                        expState = expState,
                        tabs = state.allTabs,
                        activeTab = state.activeTab,
                        viewModel = experimentalViewModel,
                        onSelectTab = { tid -> viewModel.selectTab(tid) },
                        onOpenUrl = { u -> state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u) },
                        onCopyText = { txt -> viewModel.copyToClipboard("Simbol", txt, "Disalin ke clipboard") },
                        onRequestBiometricUnlock = { tab -> requestDeviceCredentialForTab(tab.id, "UNLOCK") }
                    )
                }

                // Optional Status Bar with Host, Zoom % & Scroll Position % (330, 352)
                if (cust.showStatusBar && !isImmersive && state.activeSheet != ActiveSheet.TabSwitcher) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = currentHost.ifBlank { "WBroser Siap" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = buildString {
                                append("Zoom ${state.activeTab?.pageZoomPercent ?: 100}%")
                                if (cust.showScrollPercentIndicator) append(" • Gulir ${custState.scrollPercent}%")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Movable Address Bar: BOTTOM position (315)
                if (cust.addressBarPosition == AddressBarPosition.BOTTOM) {
                    omniboxChromeBlock()
                }

                // Bottom Navigation Toolbar (Midnight Sapphire Glass 5-tab dock)
                if (!isImmersive && state.activeSheet != ActiveSheet.TabSwitcher) {
                    WBrowserBottomNavigationBar(
                        isHomePage = state.activeTab?.url == HOME_URL,
                        isFeatureHubActive = state.activeSheet is ActiveSheet.FeatureHub,
                        isMenuActive = state.activeSheet == ActiveSheet.BrowserMenu,
                        isIncognito = state.activeTab?.isIncognito == true,
                        canGoBack = state.activeTab?.canGoBack == true,
                        canGoForward = state.activeTab?.canGoForward == true,
                        tabCount = state.currentWindowTabs.size,
                        onGoHome = {
                            state.activeTab?.let { viewModel.navigateTab(it.id, HOME_URL) } ?: viewModel.createTab(HOME_URL)
                        },
                        onOpenFeatureHub = { viewModel.openSheet(ActiveSheet.FeatureHub("Semua")) },
                        onOpenTabSwitcher = { viewModel.openSheet(ActiveSheet.TabSwitcher) },
                        onCreateNewTab = { viewModel.createTab() },
                        onCycleMruTab = { viewModel.cycleMruTab() },
                        onOpenBookmarks = { viewModel.openSheet(ActiveSheet.LibraryHub(0)) },
                        onOpenMenu = { viewModel.openSheet(ActiveSheet.BrowserMenu) },
                        onBack = { viewModel.goBack() },
                        onBackLongClick = { viewModel.openTabHistorySheet(isForward = false) },
                        onForward = { viewModel.goForward() },
                        onForwardLongClick = { viewModel.openTabHistorySheet(isForward = true) }
                    )
                }
            }
        }
    }
    }

    // ---- Modal Sheets & Dialogs ----

    when (val sheet = state.activeSheet) {
        ActiveSheet.None, ActiveSheet.TabSwitcher -> Unit
        ActiveSheet.CommandPalette -> CommandPaletteDialog(
            tabs = state.allTabs,
            bookmarks = state.bookmarks,
            history = state.history,
            actions = commandActions,
            onSelectTab = { viewModel.selectTab(it) },
            onOpenUrl = { url -> state.activeTab?.let { viewModel.navigateTab(it.id, url) } ?: viewModel.createTab(url) },
            onRunAiSearch = { viewModel.runAiGroundedSearch(it) },
            onDismiss = { viewModel.dismissSheet() },
            recentCommandIds = omniProState.recentCommandIds,
            chainingEnabled = omniProState.settings.commandPaletteChaining,
            onToggleChaining = { enabled -> omniboxProViewModel.updateSettings { it.copy(commandPaletteChaining = enabled) } },
            onRecordRecentCommand = { omniboxProViewModel.recordRecentCommand(it) }
        )
        is ActiveSheet.EditTab -> {
            val tab = state.allTabs.firstOrNull { it.id == sheet.tabId }
            if (tab != null) {
                EditTabDialog(
                    tab = tab,
                    groups = state.groups.filter { it.workspaceId == state.activeWorkspaceId },
                    onSave = { t, c, f, cont, g -> viewModel.updateTabCustomization(tab.id, t, c, f, cont, g) },
                    onDismiss = { viewModel.dismissSheet() }
                )
            }
        }
        is ActiveSheet.CreateGroup -> CreateGroupDialog(
            isSubGroup = sheet.parentGroupId != null,
            onCreate = { name, color -> viewModel.createGroup(name, color, sheet.parentGroupId) },
            onDismiss = { viewModel.dismissSheet() }
        )
        else -> {
            ModalBottomSheet(
                onDismissRequest = { viewModel.dismissSheet() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                dragHandle = {
                    BottomSheetDefaults.DragHandle(
                        width = 36.dp,
                        height = 3.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            ) {
                when (sheet) {
                    ActiveSheet.BrowserMenu -> BrowserMenuSheetContent(
                        activeTab = state.activeTab,
                        isBookmarked = state.isCurrentBookmarked,
                        tileLayout = state.tileLayout,
                        settings = state.settings,
                        activeDownloadsCount = libState.activeDownloadsCount,
                        activeExtensionsCount = extState.activeExtensionsCount,
                        zeroAiMode = extState.aiSettings.zeroAiMode,
                        onBookmark = { viewModel.toggleBookmarkCurrent(); viewModel.dismissSheet() },
                        onOpenQuickBookmark = {
                            viewModel.dismissSheet()
                            libraryViewModel.openQuickBookmarkEditor(true)
                        },
                        onOpenMediaHub = { viewModel.openSheet(ActiveSheet.MediaHub(0)) },
                        onOpenDevTools = { viewModel.openSheet(ActiveSheet.DevToolsHub(0)) },
                        onReaderMode = { viewModel.toggleReaderMode() },
                        onFindInPage = { viewModel.showFindInPage() },
                        onFullScreen = { viewModel.toggleFullScreen() },
                        onEnterPip = { viewModel.dismissSheet(); onEnterPip() },
                        onToggleAlwaysOnTop = {
                            viewModel.updateSettings { it.copy(alwaysOnTop = !it.alwaysOnTop) }
                            viewModel.dismissSheet()
                        },
                        onHardReload = { viewModel.reload(bypassCache = true); viewModel.dismissSheet() },
                        onRewind = { viewModel.rewindToStart(); viewModel.dismissSheet() },
                        onFastForward = { viewModel.fastForwardToEnd(); viewModel.dismissSheet() },
                        onSetAutoRefresh = { sec -> viewModel.setAutoRefresh(sec); viewModel.dismissSheet() },
                        onAdjustPageZoom = { d -> viewModel.adjustPageZoom(d) },
                        onAdjustTextZoom = { d -> viewModel.adjustTextZoom(d) },
                        onMuteTab = { state.activeTab?.let { viewModel.toggleMuteTab(it.id) }; viewModel.dismissSheet() },
                        onMuteSite = { state.activeTab?.let { viewModel.toggleMuteEntireSite(it.url) }; viewModel.dismissSheet() },
                        onSetTileLayout = { l -> viewModel.setTileLayout(l); viewModel.dismissSheet() },
                        onSetTabBarMode = { m -> viewModel.setTabBarMode(m); viewModel.dismissSheet() },
                        onOpenQr = { viewModel.openSheet(ActiveSheet.QrCode) },
                        onShareCleanUrl = { viewModel.copyCleanCurrentUrl(); viewModel.dismissSheet() },
                        onCopyAllUrls = { viewModel.copyAllOpenUrls(); viewModel.dismissSheet() },
                        onSendToSelf = { viewModel.openSheet(ActiveSheet.SendToSelf) },
                        onOpenMultipleUrls = { viewModel.openSheet(ActiveSheet.OpenMultipleUrls) },
                        onOpenSaveExport = { viewModel.openSheet(ActiveSheet.SaveExport) },
                        onOpenPrintPreview = { viewModel.openSheet(ActiveSheet.PrintPreview) },
                        onOpenBookmarksHistory = { viewModel.openSheet(ActiveSheet.LibraryHub(0)) },
                        onOpenReadingList = { viewModel.openSheet(ActiveSheet.LibraryHub(1)) },
                        onOpenDownloads = { viewModel.openSheet(ActiveSheet.LibraryHub(3)) },
                        onOpenExtensions = { viewModel.openSheet(ActiveSheet.ExtensionsHub(0)) },
                        onOpenAiSidebar = { viewModel.openSheet(ActiveSheet.ExtensionsHub(2)) },
                        onOpenPlugins = { viewModel.openSheet(ActiveSheet.ExtensionsHub(3)) },
                        onOpenWorkspaces = { viewModel.openSheet(ActiveSheet.Workspaces) },
                        onOpenWindows = { viewModel.openSheet(ActiveSheet.Windows) },
                        onOpenSessions = { viewModel.openSheet(ActiveSheet.Sessions) },
                        onOpenSearchEngines = { viewModel.openSheet(ActiveSheet.SearchEngines) },
                        onOpenCommandPalette = { viewModel.openSheet(ActiveSheet.CommandPalette) },
                        onOpenSettings = { viewModel.openSheet(ActiveSheet.Settings) },
                        onOpenMiniBrowser = {
                            val url = state.activeTab?.url?.takeIf { it != HOME_URL } ?: "https://id.wikipedia.org"
                            viewModel.dismissSheet()
                            viewModel.openMiniBrowser(url, state.activeTab?.displayTitle ?: "Jendela Mini")
                        },
                        onOpenPrivacyShield = { viewModel.openSheet(ActiveSheet.PrivacyShield) },
                        onOpenPrivacyVault = { viewModel.openSheet(ActiveSheet.PrivacyVault) },
                        onOpenPerformance = { viewModel.openSheet(ActiveSheet.Performance) },
                        onOpenCustomization = { viewModel.openSheet(ActiveSheet.Customization) },
                        onOpenWebPanels = {
                            viewModel.dismissSheet()
                            customizationViewModel.toggleWebPanelSidebar(true)
                        },
                        onOpenProductivity = { viewModel.openSheet(ActiveSheet.ProductivityHub(0)) },
                        onOpenExperimental = { viewModel.openSheet(ActiveSheet.ExperimentalHub(0)) },
                        onOpenNetworkHub = { viewModel.openSheet(ActiveSheet.NetworkHub(0)) },
                        onOpenFileSystem = { viewModel.openSheet(ActiveSheet.FileSystemHub(0)) },
                        onOpenRenderHub = { viewModel.openSheet(ActiveSheet.RenderHub(0)) },
                        onOpenWebStandards = { viewModel.openSheet(ActiveSheet.WebStandardsHub(0)) },
                        onOpenPowerTabHub = { viewModel.openSheet(ActiveSheet.PowerTabHub(0)) },
                        onOpenDataPrivacyHub = { viewModel.openSheet(ActiveSheet.DataPrivacyHub(0)) },
                        onOpenSecurityHardening = { viewModel.openSheet(ActiveSheet.SecurityHardeningHub(0)) },
                        onOpenDocStudio = { viewModel.openSheet(ActiveSheet.DocStudioHub(0)) },
                        onOpenOmniboxPro = { viewModel.openSheet(ActiveSheet.OmniboxProHub(0)) },
                        onOpenEnterprise = { viewModel.openSheet(ActiveSheet.EnterpriseHub(0)) },
                        onOpenDownloadPro = { viewModel.openSheet(ActiveSheet.DownloadProHub(0)) },
                        onOpenVaultPro = { viewModel.openSheet(ActiveSheet.VaultProHub(0)) },
                        onOpenA11yPro = { viewModel.openSheet(ActiveSheet.A11yProHub(0)) },
                        onOpenMobilePro = { viewModel.openSheet(ActiveSheet.MobileProHub(0)) },
                        onOpenCommPro = { viewModel.openSheet(ActiveSheet.CommProHub(0)) },
                        onOpenKernelPro = { viewModel.openSheet(ActiveSheet.KernelProHub(0)) },
                        onOpenMediaPro = { viewModel.openSheet(ActiveSheet.MediaProHub(0)) },
                        onOpenGpuPro = { viewModel.openSheet(ActiveSheet.GpuProHub(0)) },
                        onOpenScriptPro = { viewModel.openSheet(ActiveSheet.ScriptProHub(0)) },
                        onDismiss = { viewModel.dismissSheet() },
                        onOpenFeatureHub = { viewModel.openSheet(ActiveSheet.FeatureHub("Semua")) },
                        onNewIncognitoTab = { viewModel.dismissSheet(); viewModel.createTab(isIncognito = true) },
                        onToggleForceDark = {
                            customizationViewModel.updateSettings { it.copy(forceDarkWebContent = !it.forceDarkWebContent) }
                            viewModel.dismissSheet()
                        },
                        onToggleSplitScreen = {
                            viewModel.setTileLayout(if (state.tileLayout == TileLayout.SINGLE) TileLayout.SPLIT_2 else TileLayout.SINGLE)
                            viewModel.dismissSheet()
                        },
                        onOpenTranslate = { viewModel.openSheet(ActiveSheet.ExperimentalHub(1)) }
                    )
                    is ActiveSheet.FeatureHub -> FeatureHubSheetContent(
                        initialCategory = sheet.initialCategory,
                        onOpenSheet = { target -> viewModel.openSheet(target) },
                        onOpenAiSearch = {
                            viewModel.dismissSheet()
                            viewModel.setOmniboxFocused(true)
                            viewModel.updateOmniboxQuery("ai ")
                        },
                        onCreateIncognitoTab = {
                            viewModel.dismissSheet()
                            viewModel.createTab(isIncognito = true)
                        },
                        onToggleForceDark = {
                            customizationViewModel.updateSettings { it.copy(forceDarkWebContent = !it.forceDarkWebContent) }
                            viewModel.dismissSheet()
                        },
                        onClose = { viewModel.dismissSheet() }
                    )
                    ActiveSheet.QrCode -> QrCodeSheetContent(
                        url = state.activeTab?.url ?: HOME_URL,
                        title = state.activeTab?.displayTitle ?: "WBroser",
                        onCopyClean = { viewModel.copyCleanCurrentUrl() },
                        onShareExternal = shareExternal
                    )
                    ActiveSheet.SaveExport -> SaveExportSheetContent(
                        onSaveHtml = { viewModel.dismissSheet(); saveHtmlLauncher.launch("wbroser_page.html") },
                        onSaveMhtml = { viewModel.dismissSheet(); saveMhtmlLauncher.launch("wbroser_page.mht") },
                        onSavePdf = {
                            viewModel.dismissSheet()
                            state.activeTab?.let { tab ->
                                val ok = viewModel.webViewPool.printOrSavePdf(tab.id, tab.displayTitle, state.settings.printSettings)
                                if (!ok) viewModel.showToast("Buka halaman web terlebih dahulu")
                            }
                        },
                        onOpenPrintPreview = { viewModel.openSheet(ActiveSheet.PrintPreview) }
                    )
                    ActiveSheet.PrintPreview -> PrintPreviewSheetContent(
                        settings = state.settings.printSettings,
                        onUpdate = { viewModel.updatePrintSettings(it) },
                        onPrintNow = {
                            viewModel.dismissSheet()
                            state.activeTab?.let { tab ->
                                viewModel.webViewPool.printOrSavePdf(tab.id, tab.displayTitle, state.settings.printSettings)
                            }
                        }
                    )
                    ActiveSheet.Workspaces -> WorkspacesSheetContent(
                        workspaces = state.workspaces,
                        activeWorkspaceId = state.activeWorkspaceId,
                        onSwitch = { viewModel.switchWorkspace(it) },
                        onCreate = { name, color -> viewModel.createWorkspace(name, color) }
                    )
                    ActiveSheet.Windows -> WindowsSheetContent(
                        windows = state.windows,
                        activeWindowId = state.activeWindowId,
                        closedWindows = state.closedWindows,
                        onSwitchWindow = { viewModel.switchWindow(it) },
                        onCreateWindow = { viewModel.createWindow(it) },
                        onRenameWindow = { id, n -> viewModel.renameWindow(id, n) },
                        onCloseWindow = { viewModel.closeWindow(it) },
                        onReopenClosedWindow = { viewModel.reopenClosedWindow(it) }
                    )
                    ActiveSheet.Sessions -> SessionsSheetContent(
                        sessions = state.savedSessions,
                        onSave = { viewModel.saveCurrentSession(it) },
                        onRestore = { viewModel.restoreSession(it) },
                        onDelete = { viewModel.deleteSession(it) }
                    )
                    ActiveSheet.SearchEngines -> SearchEnginesSheetContent(
                        engines = state.searchEngines,
                        onSetDefault = { viewModel.setDefaultSearchEngine(it) },
                        onAdd = { n, k, t -> viewModel.addSearchEngine(n, k, t) },
                        onDelete = { viewModel.deleteSearchEngine(it) }
                    )
                    ActiveSheet.BookmarksHistory -> BookmarksHistorySheetContent(
                        bookmarks = state.bookmarks,
                        history = state.history,
                        onOpenUrl = { url ->
                            viewModel.dismissSheet()
                            state.activeTab?.let { viewModel.navigateTab(it.id, url) } ?: viewModel.createTab(url)
                        },
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        onClearHistory = { viewModel.clearAllHistory() }
                    )
                    ActiveSheet.OpenMultipleUrls -> OpenMultipleUrlsSheetContent(
                        onOpenUrls = { viewModel.openMultipleUrls(it) }
                    )
                    ActiveSheet.SendToSelf -> SendToSelfSheetContent(
                        items = state.sendToSelfItems,
                        onSendCurrent = { viewModel.sendCurrentTabToSelf(it) },
                        onOpenUrl = { url ->
                            viewModel.dismissSheet()
                            viewModel.createTab(url = url, switchTo = true)
                        },
                        onDelete = { viewModel.deleteSendToSelf(it) }
                    )
                    ActiveSheet.RecentlyClosed -> RecentlyClosedSheetContent(
                        items = state.recentlyClosed,
                        onReopen = { viewModel.reopenClosedTab(it); viewModel.dismissSheet() }
                    )
                    is ActiveSheet.TabHistory -> TabHistorySheetContent(
                        nodes = state.tabHistoryNodes,
                        onJump = { viewModel.jumpToTabHistoryIndex(it) }
                    )
                    ActiveSheet.Settings -> SettingsSheetContent(
                        settings = state.settings,
                        workspaces = state.workspaces,
                        onUpdate = { viewModel.updateSettings(it) }
                    )
                    ActiveSheet.PrivacyShield -> PrivacyShieldSheetContent(
                        state = privacyState,
                        currentHost = currentHost,
                        onUpdateSettings = { privacyViewModel.updateSettings(it) },
                        onToggleSiteJs = { privacyViewModel.toggleSiteJs(it) },
                        onToggleCookieWhitelist = { privacyViewModel.toggleCookieWhitelist(it) },
                        onToggleFirewallDomain = { pageHost, target -> privacyViewModel.toggleFirewallDomain(pageHost, target) },
                        onClearDomainData = { privacyViewModel.clearDomainData(it) },
                        onOpenVault = { viewModel.openSheet(ActiveSheet.PrivacyVault) },
                        onShowCertificate = {
                            val tab = state.activeTab
                            if (tab != null) {
                                privacyViewModel.setCertificateInfo(
                                    viewModel.webViewPool.getCertificateInfo(tab.id, tab.url)
                                )
                            }
                        },
                        onPanicButton = { viewModel.panicClearAllTabs() }
                    )
                    ActiveSheet.PrivacyVault -> PrivacyVaultSheetContent(
                        state = privacyState,
                        currentHost = currentHost,
                        onUpdateSettings = { privacyViewModel.updateSettings(it) },
                        onAddPassword = { s, u, p -> privacyViewModel.addPassword(s, u, p) },
                        onDeletePassword = { privacyViewModel.deletePassword(it) },
                        onAddCard = { l, h, n, e -> privacyViewModel.addCard(l, h, n, e) },
                        onDeleteCard = { privacyViewModel.deleteCard(it) },
                        onAddFilterRule = { privacyViewModel.addCustomFilterRule(it) },
                        onRemoveFilterRule = { privacyViewModel.removeCustomFilterRule(it) },
                        onSetProfilePin = { privacyViewModel.setProfilePin(it) },
                        onSetMasterPassword = { privacyViewModel.setMasterPassword(it) },
                        onUnlockVault = { privacyViewModel.unlockVault(it) },
                        onGenerateAlias = { privacyViewModel.generateEmailAlias(it) },
                        onOpenAntiKeylogger = { privacyViewModel.showAntiKeyloggerKeyboard(true) },
                        onRevokeUnusedPermissions = { privacyViewModel.revokeUnusedPermissions() },
                        onCopyText = { label, text -> viewModel.copyToClipboard(label, text) },
                        onExportConfig = {
                            val json = privacyViewModel.exportConfigJson()
                            viewModel.copyToClipboard("WBroser Config JSON", json, "Konfigurasi JSON disalin ke clipboard")
                        },
                        onClearAllCookies = { privacyViewModel.clearAllCookiesAndStorage() }
                    )
                    ActiveSheet.Performance -> PerformanceSheetContent(
                        state = perfState,
                        onUpdateSettings = { performanceViewModel.updateSettings(it) },
                        onApplyLowSpecPreset = {
                            performanceViewModel.applyLowSpecPreset()
                            viewModel.showToast("Preset perangkat spesifikasi rendah aktif")
                        },
                        onOneClickReset = {
                            viewModel.hibernateInactiveTabs()
                            viewModel.webViewPool.freeMemoryAndCache()
                            val freed = performanceViewModel.clearDiskCache()
                            performanceViewModel.refreshMetrics(
                                state.allTabs,
                                state.activeTabId,
                                viewModel.webViewPool.getLiveTabIds()
                            )
                            viewModel.showToast("Reset selesai (~${freed} MB cache dibersihkan)")
                        },
                        onHibernateTab = { tabId ->
                            viewModel.toggleHibernate(tabId)
                            performanceViewModel.refreshMetrics(
                                state.allTabs,
                                state.activeTabId,
                                viewModel.webViewPool.getLiveTabIds()
                            )
                        },
                        onKillTabScript = { tabId ->
                            viewModel.webViewPool.stopLoading(tabId)
                            viewModel.showToast("Aktivitas skrip tab dihentikan")
                        },
                        onCloseTab = { tabId ->
                            viewModel.closeTab(tabId)
                            performanceViewModel.refreshMetrics(
                                state.allTabs,
                                state.activeTabId,
                                viewModel.webViewPool.getLiveTabIds()
                            )
                        }
                    )
                    ActiveSheet.Customization -> CustomizationSheetContent(
                        state = custState,
                        currentHost = currentHost,
                        onUpdateSettings = { customizationViewModel.updateSettings(it) },
                        onApplyPreset = { customizationViewModel.applyPreset(it) },
                        onApplyGalleryTheme = { customizationViewModel.applyGalleryTheme(it) },
                        onToggleDarkModeExclusion = { customizationViewModel.toggleDarkModeExclusion(it) },
                        onExportJson = {
                            val json = customizationViewModel.exportConfigJson()
                            viewModel.copyToClipboard("WBroser Theme JSON", json, "Konfigurasi tema JSON disalin")
                        },
                        onImportJson = { raw -> customizationViewModel.importConfigJson(raw) },
                        onResetDefault = { customizationViewModel.resetToDefault() },
                        onOpenWebPanels = {
                            viewModel.dismissSheet()
                            customizationViewModel.toggleWebPanelSidebar(true)
                        }
                    )
                    is ActiveSheet.LibraryHub -> LibraryHubSheetContent(
                        state = libState,
                        history = state.history,
                        currentHost = currentHost,
                        initialTab = sheet.initialTab,
                        onSelectFolder = { libraryViewModel.selectFolder(it) },
                        onCreateFolder = { n, p -> libraryViewModel.createFolder(n, p) },
                        onSetSortMode = { libraryViewModel.setSortMode(it) },
                        onToggleGrid = { libraryViewModel.toggleVisualBookmarkGrid() },
                        onToggleTrash = { libraryViewModel.toggleShowBookmarkTrash() },
                        onOpenUrl = { url ->
                            viewModel.dismissSheet()
                            libraryViewModel.recordBookmarkVisit(url)
                            state.activeTab?.let { viewModel.navigateTab(it.id, url) } ?: viewModel.createTab(url)
                        },
                        onOpenAllInFolder = { urls ->
                            viewModel.dismissSheet()
                            urls.forEachIndexed { idx, u -> viewModel.createTab(url = u, switchTo = idx == 0) }
                        },
                        onBookmarkAllOpenTabs = { libraryViewModel.bookmarkAllOpenTabs(state.currentWindowTabs) },
                        onAddCurrentToEditor = {
                            viewModel.dismissSheet()
                            libraryViewModel.openQuickBookmarkEditor(true)
                        },
                        onAddSeparator = { libraryViewModel.addSeparator(it) },
                        onMoveToTrash = { libraryViewModel.moveBookmarkToTrash(it) },
                        onRestoreFromTrash = { libraryViewModel.restoreBookmarkFromTrash(it) },
                        onScanDuplicates = { libraryViewModel.scanDuplicates() },
                        onDeduplicateAll = { libraryViewModel.deduplicateAll() },
                        onCheckDeadLinks = { libraryViewModel.checkBrokenBookmarks() },
                        onArchiveDeadLinks = { libraryViewModel.archiveDeadBookmarks() },
                        onExportBookmarksHtml = {
                            viewModel.copyToClipboard("Bookmarks HTML", libraryViewModel.exportBookmarksHtml(), "Bookmark HTML disalin")
                        },
                        onImportBookmarksRaw = { raw -> libraryViewModel.importBookmarksRaw(raw) },
                        onSaveCurrentToReadingList = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    libraryViewModel.addToReadingList(tab.displayTitle, tab.url, txt)
                                }
                            } else {
                                libraryViewModel.showNotice("Buka artikel web terlebih dahulu")
                            }
                        },
                        onSetReadingFilter = { libraryViewModel.setReadingFilter(it) },
                        onToggleReadingDone = { libraryViewModel.toggleReadingDone(it) },
                        onAddHighlight = { id, q -> libraryViewModel.addReadingHighlight(id, q) },
                        onSpeakItem = { libraryViewModel.toggleSpeakReadingItem(it) },
                        onDeleteReadingItem = { libraryViewModel.deleteReadingItem(it) },
                        onAddCurrentToCollection = { board, quote, note ->
                            val tab = state.activeTab
                            libraryViewModel.addToCollection(
                                board,
                                tab?.displayTitle ?: "Halaman Web",
                                tab?.url ?: HOME_URL,
                                quote,
                                note
                            )
                        },
                        onDeleteCollectionItem = { libraryViewModel.deleteCollectionItem(it) },
                        onRefreshRss = { libraryViewModel.refreshRssFeeds() },
                        onAddRssFeed = { t, u -> libraryViewModel.addRssFeed(t, u) },
                        onExportOpml = {
                            viewModel.copyToClipboard("WBroser OPML", libraryViewModel.exportOpml(), "OPML Feed disalin")
                        },
                        onImportOpml = { raw -> libraryViewModel.importOpml(raw) },
                        onSetHistoryViewMode = { libraryViewModel.setHistoryViewMode(it) },
                        onDeleteHistoryRange = { r ->
                            viewModel.deleteHistoryByRange(if (r == HistoryTimeRange.ALL_TIME) 0L else r.durationMs)
                        },
                        onDeleteHistoryDomain = { d -> viewModel.deleteHistoryByDomain(d) },
                        onToggleHistoryExcludeDomain = { libraryViewModel.toggleHistoryExcludedDomain(it) },
                        onExportHistoryCsv = {
                            viewModel.copyToClipboard("Riwayat CSV", libraryViewModel.exportHistoryCsv(state.history), "Riwayat CSV disalin")
                        },
                        onEnqueueDownload = { url, name, hour ->
                            libraryViewModel.enqueueDownload(url, name, null, state.activeTab?.isIncognito == true, hour)
                        },
                        onPauseDownload = { libraryViewModel.pauseDownload(it) },
                        onResumeDownload = { libraryViewModel.resumeDownload(it) },
                        onRefreshDownloadLink = { id, newUrl -> libraryViewModel.refreshDownloadLink(id, newUrl) },
                        onDeleteDownload = { id, phys -> libraryViewModel.deleteDownloadRecord(id, phys) },
                        onToggleSelectDownload = { libraryViewModel.toggleSelectDownload(it) },
                        onPauseSelectedDownloads = { libraryViewModel.pauseSelectedDownloads() },
                        onCleanCompletedDownloads = { libraryViewModel.cleanCompletedDownloadHistory() },
                        onPreviewArchive = { libraryViewModel.previewArchive(it) },
                        onCopyText = { text -> viewModel.copyToClipboard("URL Sumber", text, "Tautan disalin") },
                        onScanPageBatchMedia = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPageMediaLinks(tab.id) { media ->
                                    libraryViewModel.setDetectedMedia(media)
                                }
                            } else {
                                libraryViewModel.showNotice("Buka halaman web terlebih dahulu")
                            }
                        },
                        onUpdateDownloadSettings = { libraryViewModel.updateDownloadSettings(it) }
                    )
                    is ActiveSheet.ExtensionsHub, ActiveSheet.AiSidebar -> ExtensionsHubSheetContent(
                        state = extState,
                        activeTab = state.activeTab,
                        allTabs = state.allTabs,
                        history = state.history,
                        workspaceNames = state.workspaces.map { it.name },
                        initialTab = if (sheet is ActiveSheet.ExtensionsHub) sheet.initialTab else 2,
                        onToggleExtension = { extensionsViewModel.installOrToggleExtension(it) },
                        onUpdateExtension = { extensionsViewModel.updateExtension(it) },
                        onRollbackExtension = { extensionsViewModel.rollbackExtension(it) },
                        onPromoteSandbox = { extensionsViewModel.promoteFromSandbox(it) },
                        onTogglePauseAll = { extensionsViewModel.togglePauseAllExtensions() },
                        onToggleTelemetryBlocker = { extensionsViewModel.toggleTelemetryBlocker() },
                        onAutoUpdate = { extensionsViewModel.runAutoUpdateCheck() },
                        onPickSideloadFile = { sideloadPicker.launch(arrayOf("*/*")) },
                        onExportExtensionsBackup = {
                            viewModel.copyToClipboard("WBroser Ekstensi JSON", extensionsViewModel.exportExtensionsBackup(), "Cadangan ekstensi disalin")
                        },
                        onImportExtensionsBackup = { extensionsViewModel.importExtensionsBackup(it) },
                        onToggleUserscript = { extensionsViewModel.toggleUserscript(it) },
                        onSaveUserscript = { id, n, m, c -> extensionsViewModel.saveUserscript(id, n, m, c) },
                        onDeleteUserscript = { extensionsViewModel.deleteUserscript(it) },
                        onTestUserscript = { js ->
                            state.activeTab?.let {
                                viewModel.webViewPool.evaluateCustomJs(it.id, js)
                                extensionsViewModel.showNotice("Userscript dijalankan pada tab aktif")
                            }
                        },
                        onUpdateAiSettings = { extensionsViewModel.updateAiSettings(it) },
                        onRunAiWithPageContext = { label, instr ->
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    extensionsViewModel.runAiTask(label, "$instr\n\nJudul: ${tab.displayTitle}\nURL: ${tab.url}\nTeks halaman:\n${txt.take(6500)}")
                                }
                            } else {
                                extensionsViewModel.runAiTask(label, instr)
                            }
                        },
                        onAskAiCustom = { q ->
                            val tabsSummary = state.allTabs.filter { it.url.startsWith("http") }.take(6)
                                .joinToString("\n") { "- ${it.displayTitle} (${it.url})" }
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    extensionsViewModel.runAiTask(q, "Tab terbuka:\n$tabsSummary\n\nKonten tab aktif (${tab.displayTitle}):\n${txt.take(5500)}\n\nPertanyaan: $q")
                                }
                            } else {
                                extensionsViewModel.runAiTask(q, "Tab terbuka:\n$tabsSummary\n\nPertanyaan: $q")
                            }
                        },
                        onOrganizeTabsAi = {
                            extensionsViewModel.organizeTabsWithAi(state.currentWindowTabs) { clusters ->
                                viewModel.applyAiTabGroups(clusters)
                            }
                        },
                        onShortenTabTitlesAi = {
                            extensionsViewModel.shortenTabTitlesWithAi(state.currentWindowTabs) { id, shortTitle ->
                                viewModel.renameTabCustomTitle(id, shortTitle)
                            }
                        },
                        onGenerateFlashcardsAi = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    extensionsViewModel.generateFlashcardsFromPage(txt, tab.displayTitle)
                                }
                            } else {
                                extensionsViewModel.showNotice("Buka halaman materi/artikel terlebih dahulu")
                            }
                        },
                        onHighlightTakeawaysAi = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    extensionsViewModel.runAiTask(
                                        "Sorot 4 Kalimat Inti",
                                        "Pilih 4 kalimat paling penting persis seperti di teks dan tulis dipisahkan baris baru saja:\n${txt.take(5500)}"
                                    ) { out ->
                                        val phrases = out.lines().map { it.trim().trimStart('-', '*', '•', ' ') }.filter { it.length > 15 }
                                        viewModel.webViewPool.evaluateCustomJs(tab.id, ExtensionsEngine.buildHighlightTakeawaysScript(phrases))
                                    }
                                }
                            }
                        },
                        onSearchNaturalHistoryAi = { q -> extensionsViewModel.searchNaturalHistoryWithAi(q, state.history) },
                        onVisualLensActiveScreen = { instr ->
                            val bmp = state.activeTab?.let { viewModel.webViewPool.getThumbnail(it.id) }
                            if (bmp != null) extensionsViewModel.analyzeBitmapWithAi(bmp, "OCR Layar Tab Aktif", instr)
                            else extensionsViewModel.showNotice("Buka halaman web terlebih dahulu untuk OCR layar")
                        },
                        onPickImageForAi = { instr ->
                            pendingAiImageInstruction = instr
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onExtractTableCsv = {
                            val tab = state.activeTab
                            if (tab != null) {
                                viewModel.webViewPool.evaluateCustomJs(tab.id, ExtensionsEngine.extractHtmlTablesScript()) { raw ->
                                    val clean = raw.trim('"').replace("\\n", "\n").replace("\\\"", "\"")
                                    if (clean.isBlank()) extensionsViewModel.showNotice("Tidak ditemukan tabel HTML pada halaman ini")
                                    else viewModel.copyToClipboard("Tabel CSV", clean, "Tabel diekstrak ke CSV & disalin ke clipboard")
                                }
                            }
                        },
                        onApplyRegexToFind = { regexPattern ->
                            viewModel.dismissSheet()
                            viewModel.showFindInPage()
                            viewModel.updateFindQuery(query = regexPattern, useRegex = true, caseSensitive = false)
                        },
                        onSpeakPodcast = { txt -> extensionsViewModel.toggleSpeakAiPodcast(txt) },
                        onVoiceInputAi = {
                            runCatching {
                                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                }
                                voiceLauncher.launch(i)
                            }.onFailure { extensionsViewModel.showNotice("Pengenalan suara tidak tersedia di perangkat ini") }
                        },
                        onAddPromptTemplate = { sl, t, b -> extensionsViewModel.addPromptTemplate(sl, t, b) },
                        onClearAiChat = { extensionsViewModel.clearAiChatHistory() },
                        onAutoScrollPage = { wpm ->
                            val tabId = state.activeTab?.id
                            if (tabId != null) {
                                val pxPerTick = (wpm / 40).coerceIn(2, 14)
                                viewModel.webViewPool.evaluateCustomJs(
                                    tabId,
                                    "if(window.__wbAutoScroll){clearInterval(window.__wbAutoScroll);window.__wbAutoScroll=null;}else{window.__wbAutoScroll=setInterval(function(){window.scrollBy(0,$pxPerTick);},100);}"
                                )
                                extensionsViewModel.showNotice("Auto-Scroll baca ($wpm WPM) di-toggle")
                            }
                        },
                        onOpenPluginTool = { tool -> extensionsViewModel.openPluginTool(tool) },
                        onRefreshWeather = { extensionsViewModel.loadWeather() },
                        onTogglePomodoro = { extensionsViewModel.togglePomodoro() }
                    )
                    is ActiveSheet.MediaHub -> MediaHubSheetContent(
                        initialTab = sheet.initialTab,
                        mediaState = mediaState,
                        tabs = state.currentWindowTabs,
                        activeTab = state.activeTab,
                        viewModel = mediaViewModel,
                        onMediaPlayPauseTab = { tid ->
                            viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.PLAY_PAUSE_MEDIA_JS) {
                                viewModel.webViewPool.inspectMediaTab(tid)
                            }
                        },
                        onMediaNextTab = { tid ->
                            viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.NEXT_TRACK_JS) {
                                viewModel.webViewPool.inspectMediaTab(tid)
                            }
                        },
                        onSeekTabSec = { tid, sec ->
                            viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.seekToSecJs(sec)) {
                                viewModel.webViewPool.inspectMediaTab(tid)
                            }
                        },
                        onStepFrameTab = { tid, fwd ->
                            if (tid.isNotBlank()) viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.stepFrameJs(fwd))
                        },
                        onCaptureVideoSnapshot = { tid ->
                            if (tid.isNotBlank()) {
                                viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.CAPTURE_VIDEO_FRAME_JS) { raw ->
                                    val bmp = MediaEngine.decodeBase64DataUrlBitmap(raw)
                                    if (bmp != null) {
                                        mediaViewModel.pushReplayFrame(bmp)
                                        mediaViewModel.setCapturedSnapshot(bmp)
                                    } else {
                                        mediaViewModel.showBanner("Tidak ditemukan elemen video yang sedang diputar di tab ini.")
                                    }
                                }
                            }
                        },
                        onStartSlideshow = { tid ->
                            if (tid.isNotBlank()) {
                                viewModel.webViewPool.evaluateCustomJs(tid, MediaEngine.EXTRACT_GALLERY_IMAGES_JS) { raw ->
                                    val clean = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault(raw)
                                    val list = runCatching {
                                        val arr = JSONArray(clean)
                                        (0 until arr.length()).map { i -> arr.optString(i) }.filter { it.startsWith("http") }
                                    }.getOrDefault(emptyList())
                                    mediaViewModel.setSlideshowImages(list)
                                }
                            }
                        },
                        onReinjectTab = { tid ->
                            if (tid.isNotBlank()) viewModel.webViewPool.applyMediaToTab(tid)
                        },
                        onPickSubtitleFile = { subtitlePicker.launch(arrayOf("text/plain", "application/x-subrip", "text/vtt", "*/*")) },
                        onPickLocalMedia = { localMediaPicker.launch(arrayOf("video/*", "audio/*")) },
                        onToggleLiveCaptionWithPermission = {
                            if (mediaState.subtitleSettings.liveCaptionEnabled) {
                                mediaViewModel.setLiveCaptionActive(false)
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                mediaViewModel.setLiveCaptionActive(true)
                            } else {
                                pendingMicPermissionAction = "LIVE_CAPTION"
                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onToggleTabAudioRecordWithPermission = {
                            if (mediaState.isRecordingTabAudio) {
                                mediaViewModel.toggleTabAudioRecording()
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                mediaViewModel.toggleTabAudioRecording()
                            } else {
                                pendingMicPermissionAction = "TAB_RECORD"
                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onOpenCastDialog = { showCastDialog = true },
                        onEditLocalMetadata = { entry -> editingLocalMetadata = entry },
                        onOpenUrl = { u -> state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u) },
                        onExportReplayMarker = { mediaViewModel.exportReplayClipMarker() },
                        onDismiss = { viewModel.dismissSheet() }
                    )
                    is ActiveSheet.DevToolsHub -> DevToolsHubSheetContent(
                        initialTab = sheet.initialTab,
                        devState = devState,
                        currentUrl = state.activeTab?.url ?: HOME_URL,
                        viewModel = devToolsViewModel,
                        onRunJs = { js ->
                            val tid = state.activeTab?.id
                            if (tid != null) {
                                viewModel.webViewPool.evaluateCustomJs(tid, js) { res ->
                                    if (res.isNotBlank() && res != "null") {
                                        devToolsViewModel.appendConsoleLog(ConsoleSeverity.INFO, res, "REPL")
                                    }
                                    viewModel.webViewPool.pollDevToolsTab(tid)
                                }
                            }
                        },
                        onPollNow = {
                            state.activeTab?.id?.let { viewModel.webViewPool.pollDevToolsTab(it) }
                        },
                        onRunAudit = {
                            val tid = state.activeTab?.id
                            if (tid != null) {
                                viewModel.webViewPool.evaluateCustomJs(tid, DevToolsEngine.AUDIT_PAGE_LIGHTHOUSE_JS) { raw ->
                                    devToolsViewModel.ingestAuditJson(raw)
                                }
                            }
                        },
                        onRefreshStorageAndCookies = {
                            val tab = state.activeTab
                            if (tab != null) {
                                devToolsViewModel.refreshCookies(tab.url)
                                viewModel.webViewPool.evaluateCustomJs(tab.id, DevToolsEngine.INSPECT_STORAGE_AND_SW_JS) { raw ->
                                    devToolsViewModel.ingestStorageJson(raw)
                                }
                            }
                        },
                        onRefreshSeoSecurity = {
                            state.activeTab?.id?.let { tid ->
                                viewModel.webViewPool.evaluateCustomJs(tid, DevToolsEngine.INSPECT_SEO_SECURITY_JS) { raw ->
                                    devToolsViewModel.ingestSeoSecurityJson(raw)
                                }
                            }
                        },
                        onSearchGlobalSource = { q ->
                            state.activeTab?.id?.let { tid ->
                                viewModel.webViewPool.evaluateCustomJs(tid, DevToolsEngine.globalSourceSearchScript(q)) { raw ->
                                    devToolsViewModel.ingestSourceSearch(q, raw)
                                }
                            }
                        },
                        onCaptureFullPage = {
                            val tab = state.activeTab
                            if (tab != null) {
                                val bmp = viewModel.webViewPool.captureFullPageScreenshot(tab.id)
                                if (bmp != null) {
                                    devToolsViewModel.setCapturedScreenshot(bmp, "Full-Page Screenshot: ${tab.displayTitle}")
                                } else {
                                    devToolsViewModel.showBanner("Buka halaman web terlebih dahulu untuk mengambil tangkapan layar penuh.")
                                }
                            }
                        },
                        onImportHarFile = { harPicker.launch(arrayOf("application/json", "*/*")) },
                        onApplyUserAgent = { ua -> viewModel.webViewPool.setUserAgentForAll(ua) },
                        onOpenUrl = { u -> state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u) },
                        onCopyText = { txt -> viewModel.copyToClipboard("DevTools Output", txt, "Disalin ke clipboard") },
                        onReinject = { viewModel.webViewPool.applyDevToolsToAll() },
                        onOpenDockedMode = {
                            devToolsViewModel.toggleDockedPanel(true)
                            viewModel.dismissSheet()
                        },
                        onDismiss = { viewModel.dismissSheet() }
                    )
                    is ActiveSheet.ProductivityHub -> ProductivityHubSheetContent(
                        initialTab = sheet.initialTab,
                        prodState = prodState,
                        tabs = state.currentWindowTabs,
                        bookmarks = state.bookmarks,
                        activeTab = state.activeTab,
                        viewModel = productivityViewModel,
                        onOpenUrl = { u ->
                            viewModel.dismissSheet()
                            state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u)
                        },
                        onOpenUrlsBatch = { urls ->
                            viewModel.dismissSheet()
                            urls.forEachIndexed { idx, u -> viewModel.createTab(url = u, switchTo = idx == 0) }
                        },
                        onCopyText = { txt -> viewModel.copyToClipboard("Produktivitas", txt, "Disalin ke clipboard") },
                        onExportEncryptedBackup = { pass ->
                            pendingBackupPassphrase = pass
                            backupExportLauncher.launch("wbroser_backup.wbprofile.json")
                        },
                        onImportEncryptedBackup = { pass ->
                            pendingBackupPassphrase = pass
                            backupImportPicker.launch(arrayOf("application/json", "*/*"))
                        },
                        onImportBrowserBookmarks = {
                            bookmarkImportPicker.launch(arrayOf("text/html", "application/json", "*/*"))
                        },
                        onOpenQrPairing = { viewModel.openSheet(ActiveSheet.QrCode) },
                        onClipActivePageToNote = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.evaluateCustomJs(tab.id, ProductivityEngine.CLIP_SELECTION_OR_SUMMARY_JS) { raw ->
                                    val clean = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
                                    val obj = runCatching { JSONObject(clean) }.getOrNull()
                                    val quote = obj?.optString("selection").orEmpty().ifBlank { tab.displayTitle }
                                    productivityViewModel.saveNote(
                                        title = "Klip: ${tab.displayTitle.take(36)}",
                                        body = "> $quote\n\n- [ ] Tinjau referensi dari ${tab.url}",
                                        linkedUrl = tab.url,
                                        clipQuote = quote
                                    )
                                }
                            } else {
                                productivityViewModel.showBanner("Buka halaman web terlebih dahulu untuk kliping")
                            }
                        },
                        onToggleVoiceMemoWithPermission = {
                            if (prodState.isRecordingVoiceMemo) {
                                productivityViewModel.toggleVoiceMemoRecording(state.activeTab?.url)
                            } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                productivityViewModel.toggleVoiceMemoRecording(state.activeTab?.url)
                            } else {
                                pendingMicPermissionAction = "VOICE_MEMO"
                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onInjectAnnotations = {
                            state.activeTab?.let { tab ->
                                val js = ProductivityEngine.buildInjectAnnotationsScript(prodState.webAnnotations, tab.url)
                                viewModel.webViewPool.evaluateCustomJs(tab.id, js)
                                productivityViewModel.showBanner("Catatan tempel diterapkan di halaman")
                            }
                        },
                        onScanPageEvents = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    productivityViewModel.extractEventsFromPage(tab.displayTitle, tab.url, txt)
                                }
                            } else {
                                productivityViewModel.showBanner("Buka halaman acara/undangan terlebih dahulu")
                            }
                        },
                        onAutofillActivePage = {
                            val tab = state.activeTab
                            val prof = prodState.autofillProfiles.firstOrNull()
                            if (tab != null && tab.url.startsWith("http") && prof != null) {
                                viewModel.webViewPool.evaluateCustomJs(tab.id, ProductivityEngine.buildAutofillProfileScript(prof)) { res ->
                                    productivityViewModel.showBanner("Formulir diisi otomatis ($res kolom)")
                                }
                            } else {
                                productivityViewModel.showBanner("Buka halaman formulir terlebih dahulu")
                            }
                        },
                        onRestoreFormDraft = {
                            val tab = state.activeTab
                            val draft = tab?.let { prodState.formDrafts[it.url] }
                            if (tab != null && draft != null) {
                                viewModel.webViewPool.evaluateCustomJs(tab.id, ProductivityEngine.buildRestoreFormDraftScript(draft.fieldsJson)) {
                                    productivityViewModel.showBanner("Draf formulir dipulihkan ke halaman")
                                }
                            } else {
                                productivityViewModel.showBanner("Belum ada draf tersimpan untuk halaman ini")
                            }
                        },
                        onExtractTableMarkdown = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.evaluateCustomJs(tab.id, ProductivityEngine.EXTRACT_TABLE_AS_MARKDOWN_JS) { raw ->
                                    val clean = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
                                    if (clean.isBlank()) {
                                        productivityViewModel.showBanner("Tidak ditemukan tabel di halaman ini")
                                    } else {
                                        productivityViewModel.saveNote("Tabel: ${tab.displayTitle.take(30)}", clean, linkedUrl = tab.url)
                                        viewModel.copyToClipboard("Tabel Markdown", clean, "Tabel Markdown disalin & disimpan ke Catatan")
                                    }
                                }
                            }
                        },
                        onExtractRegexLinks = { pattern ->
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.evaluateCustomJs(tab.id, ProductivityEngine.extractRegexLinksScript(pattern)) { raw ->
                                    productivityViewModel.setExtractedLinks(raw)
                                }
                            } else {
                                productivityViewModel.showBanner("Buka halaman web terlebih dahulu")
                            }
                        },
                        onSnoozeCurrentTab = { mins ->
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                productivityViewModel.snoozeTab(tab.displayTitle, tab.url, mins)
                                viewModel.closeTab(tab.id)
                                viewModel.dismissSheet()
                            } else {
                                productivityViewModel.showBanner("Buka halaman web untuk ditunda")
                            }
                        },
                        onRunCommandMacro = { actionType ->
                            when (actionType) {
                                "CLIP_TO_NOTE" -> {
                                    val tab = state.activeTab
                                    if (tab != null && tab.url.startsWith("http")) {
                                        viewModel.webViewPool.evaluateCustomJs(tab.id, ProductivityEngine.CLIP_SELECTION_OR_SUMMARY_JS) { raw ->
                                            val clean = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
                                            val quote = runCatching { JSONObject(clean).optString("selection") }.getOrDefault(tab.displayTitle)
                                            productivityViewModel.saveNote("Makro Klip: ${tab.displayTitle.take(28)}", quote, linkedUrl = tab.url, clipQuote = quote)
                                        }
                                    }
                                }
                                "START_DEEP_WORK" -> {
                                    if (!prodState.focus.pomodoroRunning) productivityViewModel.togglePomodoro()
                                    productivityViewModel.updateFocusSettings(enforceAllowlist = true)
                                }
                                else -> {
                                    val urls = state.currentWindowTabs.filter { it.url.startsWith("http") }.joinToString("\n") { "- [${it.displayTitle}](${it.url})" }
                                    productivityViewModel.saveNote("Snapshot Riset", urls.ifBlank { "Tidak ada tab HTTP aktif." })
                                }
                            }
                        },
                        onPickPdfsToMerge = { pdfMergeInputPicker.launch(arrayOf("application/pdf")) },
                        onPickPdfToSplit = { fromP, toP ->
                            pendingSplitRange = fromP to toP
                            pdfSplitInputPicker.launch(arrayOf("application/pdf"))
                        },
                        onPickPdfToCompress = { pdfCompressInputPicker.launch(arrayOf("application/pdf")) },
                        onPickImagesToPdf = { imagesToPdfPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onDismiss = { viewModel.dismissSheet() }
                    )
                    is ActiveSheet.ExperimentalHub -> ExperimentalHubSheetContent(
                        initialTab = sheet.initialTab,
                        expState = expState,
                        activeTab = state.activeTab,
                        currentHost = currentHost,
                        viewModel = experimentalViewModel,
                        onOpenUrl = { u -> state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u) },
                        onRunPageJs = { js -> state.activeTab?.let { viewModel.webViewPool.evaluateCustomJs(it.id, js) } },
                        onReadAloudPage = {
                            if (expState.isReadAloudSpeaking) {
                                experimentalViewModel.startOrStopReadAloud("", "")
                            } else {
                                val tab = state.activeTab
                                if (tab != null && tab.url.startsWith("http")) {
                                    viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                        experimentalViewModel.startOrStopReadAloud(txt, tab.displayTitle)
                                    }
                                } else {
                                    experimentalViewModel.startOrStopReadAloud("Selamat datang di WBroser dengan dukungan pembaca suara natural.", "WBroser")
                                }
                            }
                        },
                        onTranslatePage = { offlineOnly ->
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    experimentalViewModel.translateContent(tab.displayTitle, txt, useOfflineOnly = offlineOnly)
                                }
                            } else {
                                experimentalViewModel.showBanner("Buka halaman web terlebih dahulu untuk diterjemahkan")
                            }
                        },
                        onReinjectA11y = { viewModel.webViewPool.applyAccessibilityToAll() },
                        onStartVoiceCommand = {
                            runCatching {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Ucapkan perintah (mis. tab baru, kembali, gulir ke bawah)...")
                                }
                                voiceCommandLauncher.launch(intent)
                            }.onFailure {
                                experimentalViewModel.showBanner("Layanan pengenal suara tidak tersedia di perangkat")
                            }
                        },
                        onCaptureTimeTravelSnapshot = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    experimentalViewModel.captureTimeTravelSnapshot(tab.url, tab.displayTitle, txt)
                                }
                            } else {
                                experimentalViewModel.showBanner("Buka halaman web untuk mengambil snapshot")
                            }
                        },
                        onCheckDiffMonitor = {
                            val tab = state.activeTab
                            if (tab != null && tab.url.startsWith("http")) {
                                viewModel.webViewPool.extractPagePlainText(tab.id) { txt ->
                                    experimentalViewModel.addOrCheckDiffMonitor(tab.url, tab.displayTitle, txt)
                                }
                            } else {
                                experimentalViewModel.showBanner("Buka halaman web untuk pemantau perubahan")
                            }
                        },
                        onPickWarcFile = { warcPicker.launch(arrayOf("*/*")) },
                        onPickSqliteFile = { sql ->
                            pendingSqlQuery = sql
                            sqlitePicker.launch(arrayOf("*/*"))
                        },
                        onPromptBiometricToggle = {
                            val tab = state.activeTab
                            if (tab != null) requestDeviceCredentialForTab(tab.id, "TOGGLE")
                            else experimentalViewModel.showBanner("Tidak ada tab aktif")
                        },
                        onOpenWaybackArchive = {
                            val u = state.activeTab?.url?.takeIf { it.startsWith("http") } ?: "https://example.com"
                            viewModel.createTab("https://web.archive.org/web/*/$u", switchTo = true)
                            viewModel.dismissSheet()
                        },
                        onCopyText = { txt -> viewModel.copyToClipboard("Lab Eksperimen", txt, "Disalin ke clipboard") },
                        onExportUniversalConfig = { universalCfgExportLauncher.launch("wbroser_config.browsercfg.json") },
                        onImportUniversalConfig = { universalCfgImportPicker.launch(arrayOf("application/json", "*/*")) },
                        onDismiss = { viewModel.dismissSheet() }
                    )
                    is ActiveSheet.NetworkHub -> NetworkHubSheetContent(
                        initialTab = sheet.initialTab,
                        netState = netState,
                        activeTab = state.activeTab,
                        currentHost = currentHost,
                        viewModel = networkViewModel,
                        onExportDiagnosticReport = { diagnosticReportExportLauncher.launch("wbroser_network_report.txt") },
                        onExportOfflineCache = { offlineCacheExportLauncher.launch("wbroser_offline_cache.json") },
                        onImportOfflineCache = { offlineCacheImportPicker.launch(arrayOf("application/json", "*/*")) },
                        onOpenUrl = { u -> state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u) },
                        onDismiss = { viewModel.dismissSheet() }
                    )
                    is ActiveSheet.FileSystemHub -> FileSystemHubSheetContent(
                        initialTab = sheet.initialTab,
                        fsState = fsState,
                        activeTab = state.activeTab,
                        viewModel = fileSystemViewModel,
                        onPickSafDirectory = { fsTreePicker.launch(null) },
                        onPickArchiveToInspect = { fsInspectArchivePicker.launch(arrayOf("*/*")) },
                        onPickArchiveToExtract = { pw ->
                            pendingArchiveExtractPassword = pw
                            fsExtractArchivePicker.launch(arrayOf("application/zip", "*/*"))
                        },
                        onPickFileForHash = { fsHashPicker.launch(arrayOf("*/*")) },
                        onPickPhotoForExif = { stripCopy ->
                            pendingExifStripCopy = stripCopy
                            fsExifPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onOpenInBrowserTab = { localUrl ->
                            viewModel.dismissSheet()
                            viewModel.createTab(url = localUrl, switchTo = true)
                        },
                        onOpenWithExternalApp = { path ->
                            runCatching {
                                val f = File(path)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                val mime = android.webkit.MimeTypeMap.getSingleton()
                                    .getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, mime)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Buka dengan aplikasi eksternal"))
                            }.onFailure { fileSystemViewModel.showBanner("Tidak ada aplikasi eksternal untuk membuka berkas ini") }
                        },
                        onPinWebsiteShortcut = { title, url ->
                            val ok = FileSystemEngine.pinWebsiteShortcut(context, title, url, fsState.settings.selectedIconVariant)
                            fileSystemViewModel.showBanner(
                                if (ok) "Permintaan sematkan '$title' dikirim ke layar utama"
                                else "Peluncur perangkat tidak mendukung sematkan otomatis"
                            )
                        },
                        onExportUrlShortcutFile = { title, url ->
                            pendingShortcutExportContent = FileSystemEngine.buildUrlShortcutFileContent(title, url)
                            fsUrlShortcutExportLauncher.launch("${title.take(20).ifBlank { "shortcut" }}.url")
                        },
                        onSendTestOsNotification = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                postNotificationHelper()
                            }
                        },
                        onAutoSaveClipboardImage = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clipUri = cm?.primaryClip?.getItemAt(0)?.uri
                            if (clipUri != null) {
                                val bytes = runCatching { context.contentResolver.openInputStream(clipUri)?.use { it.readBytes() } }.getOrNull()
                                if (bytes != null && bytes.isNotEmpty()) {
                                    val savedName = fileSystemViewModel.saveLatestClipboardImage(bytes)
                                    fileSystemViewModel.showBanner("Gambar clipboard disimpan sebagai $savedName")
                                } else {
                                    fileSystemViewModel.showBanner("Clipboard tidak berisi data gambar yang dapat dibaca")
                                }
                            } else {
                                fileSystemViewModel.showBanner("Salin gambar ke clipboard terlebih dahulu")
                            }
                        },
                        onUploadRecentScreenshot = {
                            val latest = fileSystemViewModel.getSandboxDir("screenshots").listFiles()
                                ?.filter { it.isFile }?.maxByOrNull { it.lastModified() }
                            if (latest != null) {
                                fileSystemViewModel.showBanner("Screenshot terbaru siap diunggah: ${latest.name}")
                            } else {
                                fsExifPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                        onExportSystemLog = { rep ->
                            pendingSystemLogContent = rep
                            fsSystemLogExportLauncher.launch("wbroser_system_diagnostics.txt")
                        },
                        onCopyText = { txt -> viewModel.copyToClipboard("WBroser File", txt, "Disalin ke clipboard") },
                        onDismiss = { viewModel.dismissSheet() }
                    )
                    is ActiveSheet.RenderHub,
                    is ActiveSheet.WebStandardsHub,
                    is ActiveSheet.PowerTabHub,
                    is ActiveSheet.DataPrivacyHub,
                    is ActiveSheet.SecurityHardeningHub,
                    is ActiveSheet.DocStudioHub,
                    is ActiveSheet.OmniboxProHub,
                    is ActiveSheet.EnterpriseHub,
                    is ActiveSheet.DownloadProHub,
                    is ActiveSheet.VaultProHub,
                    is ActiveSheet.A11yProHub,
                    is ActiveSheet.MobileProHub,
                    is ActiveSheet.CommProHub,
                    is ActiveSheet.KernelProHub,
                    is ActiveSheet.MediaProHub,
                    is ActiveSheet.GpuProHub,
                    is ActiveSheet.ScriptProHub -> ExtendedSheetHubContent(
                        sheet = sheet,
                        state = state,
                        currentHost = currentHost,
                        clipboardSnapshot = clipboardSnapshot,
                        viewModel = viewModel,
                        privacyViewModel = privacyViewModel,
                        libraryViewModel = libraryViewModel,
                        renderViewModel = renderViewModel,
                        webStandardsViewModel = webStandardsViewModel,
                        powerTabViewModel = powerTabViewModel,
                        dataPrivacyViewModel = dataPrivacyViewModel,
                        securityHardeningViewModel = securityHardeningViewModel,
                        docStudioViewModel = docStudioViewModel,
                        omniboxProViewModel = omniboxProViewModel,
                        enterpriseViewModel = enterpriseViewModel,
                        downloadProViewModel = downloadProViewModel,
                        onExportSessionText = { filename, text ->
                            pendingSessionExportContent = text
                            sessionExportLauncher.launch(filename)
                        },
                        onExportDataPrivacyText = { filename, text ->
                            pendingDataPrivacyExportContent = text
                            dataPrivacyExportLauncher.launch(filename)
                        },
                        onPickPdfFile = { docPdfOpenLauncher.launch(arrayOf("application/pdf")) },
                        onPickAnyDocument = { docAnyOpenLauncher.launch(arrayOf("*/*")) },
                        onExportPdfBytes = { name, bytes ->
                            pendingDocPdfExportBytes = bytes
                            docPdfSaveLauncher.launch(name)
                        },
                        onExportDocTextFile = { name, content ->
                            pendingDocTextExportContent = content
                            docTextSaveLauncher.launch(name)
                        },
                        onExportOmniboxJson = { name, content ->
                            pendingOmniboxJsonContent = content
                            omniboxJsonSaveLauncher.launch(name)
                        },
                        onImportOmniboxEnginesJson = { omniboxEnginesImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        onImportOmniboxKeybindingsJson = { omniboxKeybindingsImportLauncher.launch(arrayOf("application/json", "*/*")) },
                        onExportEnterpriseFile = { name, _, content ->
                            pendingEnterpriseExportContent = content
                            enterpriseExportLauncher.launch(name)
                        },
                        onImportDownloadBatchFile = {
                            downloadBatchImportLauncher.launch(arrayOf("text/plain", "text/csv", "*/*"))
                        },
                        onExportDownloadFile = { name, content ->
                            pendingDownloadProExportContent = content
                            downloadProExportLauncher.launch(name)
                        },
                        vaultProViewModel = vaultProViewModel,
                        onImportVaultCsvOrJson = { vaultCsvImportLauncher.launch(arrayOf("text/csv", "application/json", "*/*")) },
                        onInspectVaultKdbx = { vaultKdbxLauncher.launch(arrayOf("*/*")) },
                        onPickVaultClientCert = { vaultCertLauncher.launch(arrayOf("application/x-pkcs12", "*/*")) },
                        onExportVaultFile = { name, content ->
                            pendingVaultExportContent = content
                            vaultExportLauncher.launch(name)
                        },
                        a11yProViewModel = a11yProViewModel,
                        mobileProViewModel = mobileProViewModel,
                        commProViewModel = commProViewModel,
                        kernelProViewModel = kernelProViewModel,
                        mediaProViewModel = mediaProViewModel,
                        gpuProViewModel = gpuProViewModel,
                        scriptProViewModel = scriptProViewModel
                    )
                    else -> Unit
                }
            }
        }
    }

    if (omniProState.quickBookmarkFloatOpen) {
        QuickBookmarkFloatDialog(
            bookmarks = state.bookmarks,
            onOpenUrl = { url -> state.activeTab?.let { viewModel.navigateTab(it.id, url) } ?: viewModel.createTab(url) },
            onDismiss = { omniboxProViewModel.toggleQuickBookmarkFloat(false) }
        )
    }

    if (enterpriseState.isSessionLocked) {
        EnterpriseSessionLockOverlay(
            organizationName = enterpriseState.config.organizationName,
            contactEmail = enterpriseState.config.managedContactEmail,
            onUnlock = { enterpriseViewModel.setSessionLocked(false) }
        )
    }

    if (enterpriseState.config.managedBannerEnabled && state.activeSheet == ActiveSheet.Settings) {
        ManagedOrganizationBanner(
            organizationName = enterpriseState.config.organizationName,
            onOpenPolicyViewer = { viewModel.openSheet(ActiveSheet.EnterpriseHub(0)) }
        )
    }

    if (pinnedCloseConfirmTab != null) {
        AlertDialog(
            onDismissRequest = onClearPinnedCloseConfirm,
            title = { Text("Tutup Tab Tersemat?") },
            text = { Text("Tab \"${pinnedCloseConfirmTab.displayTitle}\" sedang disematkan (pinned). Yakin ingin menutupnya?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.closeTab(pinnedCloseConfirmTab.id, force = true)
                        onClearPinnedCloseConfirm()
                    },
                    modifier = Modifier.testTag("confirm_close_pinned_btn")
                ) {
                    Text("Tutup Tab")
                }
            },
            dismissButton = {
                TextButton(onClick = onClearPinnedCloseConfirm) {
                    Text("Batal")
                }
            }
        )
    }

    // Batch 5 Dialogs: Quick Bookmark Editor (Ctrl+D), Batch Grabber, Zip Preview
    if (libState.showQuickBookmarkEditor) {
        val tab = state.activeTab
        val url = tab?.url ?: HOME_URL
        val existing = libState.bookmarks.firstOrNull { it.url == url && !it.isDeletedTrash }
        QuickBookmarkEditorDialog(
            initialTitle = tab?.displayTitle ?: "Bookmark",
            initialUrl = url,
            existing = existing,
            folders = libState.folders,
            onSave = { t, fId, tags, notes, nick, fav ->
                if (tab != null && tab.url.startsWith("http")) {
                    viewModel.webViewPool.extractPagePlainText(tab.id) { snippet ->
                        libraryViewModel.saveOrUpdateBookmark(t, url, fId, tags, notes, nick, snippet, fav)
                    }
                } else {
                    libraryViewModel.saveOrUpdateBookmark(t, url, fId, tags, notes, nick, "", fav)
                }
            },
            onRemove = existing?.let { ex -> { libraryViewModel.moveBookmarkToTrash(ex.id) } },
            onDismiss = { libraryViewModel.openQuickBookmarkEditor(false) }
        )
    }

    if (libState.showBatchGrabberDialog) {
        BatchDownloadGrabberDialog(
            items = libState.detectedMedia,
            onDownloadSelected = { chosen ->
                libraryViewModel.dismissBatchGrabber()
                chosen.forEach { m ->
                    libraryViewModel.enqueueDownload(m.url, m.filename, null, state.activeTab?.isIncognito == true)
                }
            },
            onDismiss = { libraryViewModel.dismissBatchGrabber() }
        )
    }

    libState.zipPreviewTitle?.let { zTitle ->
        ZipArchivePreviewDialog(
            title = zTitle,
            entries = libState.zipPreviewEntries,
            onDismiss = { libraryViewModel.dismissArchivePreview() }
        )
    }

    // Batch 6 Native Plugin Tool Dialogs (556-576)
    extState.activePluginTool?.let { tool ->
        when (tool) {
            NativePluginTool.PDF_EDITOR,
            NativePluginTool.EPUB_READER,
            NativePluginTool.MARKDOWN_VIEWER,
            NativePluginTool.JSON_XML_TREE,
            NativePluginTool.CSV_TABLE_VIEWER,
            NativePluginTool.IMAGE_EXIF_TOOLS -> NativePluginViewerDialog(
                tool = tool,
                epubBook = extState.loadedEpub,
                pickedPdfUri = pickedPdfUri,
                pickedImageUri = pickedImageUri,
                onPickPdf = { pdfPicker.launch(arrayOf("application/pdf")) },
                onPickEpub = { epubPicker.launch(arrayOf("application/epub+zip", "text/plain", "*/*")) },
                onPickImage = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onOpenInAi = { prompt -> extensionsViewModel.runAiTask("Tanya Dokumen PDF", prompt) },
                onDismiss = { extensionsViewModel.openPluginTool(null) }
            )
            else -> NativePluginWidgetDialog(
                tool = tool,
                state = extState,
                activeTabBitmap = state.activeTab?.let { viewModel.webViewPool.getThumbnail(it.id) },
                vaultPasswords = privacyState.passwords,
                pickedQrBitmap = pickedQrBitmap,
                pickedZipUri = pickedZipUri,
                onPickQrImage = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onPickZipArchive = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                onOpenUrl = { u -> state.activeTab?.let { viewModel.navigateTab(it.id, u) } ?: viewModel.createTab(u) },
                onCopyText = { t -> viewModel.copyToClipboard("Plugin Output", t, "Disalin ke clipboard") },
                onRunSpeedTest = { extensionsViewModel.runSpeedTest() },
                onLookupDictionary = { w -> extensionsViewModel.lookupDictionary(w) },
                onTogglePodcast = { ep -> extensionsViewModel.togglePlayPodcast(ep) },
                onAddPodcast = { t, s, u -> extensionsViewModel.addPodcastEpisode(t, s, u) },
                onTogglePomodoro = { extensionsViewModel.togglePomodoro() },
                onResetPomodoro = { m -> extensionsViewModel.resetPomodoro(m) },
                onRefreshWeather = { c, la, lo -> extensionsViewModel.loadWeather(c, la, lo) },
                onCreateWeb3Wallet = { seed -> extensionsViewModel.createOrUpdateWeb3Wallet(seed) },
                onUpdateWeb3 = { ipfs, eth -> extensionsViewModel.updateWeb3Settings(ipfs, eth) },
                onDismiss = { extensionsViewModel.openPluginTool(null) }
            )
        }
    }

    // Batch 7 Media Dialogs (Video Snapshot, Local Metadata Editor, Gallery Slideshow, Cast/DLNA)
    mediaState.capturedSnapshot?.let { snapBmp ->
        VideoSnapshotDialog(
            bitmap = snapBmp,
            onSavePng = { mediaViewModel.saveSnapshotToDisk(snapBmp) },
            onDismiss = { mediaViewModel.setCapturedSnapshot(null) }
        )
    }

    editingLocalMetadata?.let { metaEntry ->
        LocalMediaMetadataDialog(
            entry = metaEntry,
            onSave = { t, a, al -> mediaViewModel.updateLocalMetadata(metaEntry.id, t, a, al) },
            onDismiss = { editingLocalMetadata = null }
        )
    }

    if (mediaState.slideshowImages.isNotEmpty()) {
        GallerySlideshowDialog(
            images = mediaState.slideshowImages,
            index = mediaState.slideshowIndex,
            onStep = { d -> mediaViewModel.stepSlideshow(d) },
            onOpenImageUrl = { u -> viewModel.createTab(u, switchTo = true) },
            onDismiss = { mediaViewModel.closeSlideshow() }
        )
    }

    if (showCastDialog) {
        WirelessCastDialog(
            mediaState = mediaState,
            onSelectAudioOut = { devId ->
                mediaState.audioOutputs.firstOrNull { it.id == devId }?.let {
                    mediaViewModel.selectAudioOutput(it)
                }
            },
            onDismiss = { showCastDialog = false }
        )
    }

    // Batch 8 DevTools Full-Page Screenshot Dialog (753, 754)
    devState.capturedScreenshot?.let { shot ->
        DevToolsScreenshotDialog(
            bitmap = shot,
            title = devState.capturedScreenshotTitle,
            onSavePng = { devToolsViewModel.saveScreenshotPng(shot) },
            onDismiss = { devToolsViewModel.setCapturedScreenshot(null, "") }
        )
    }

    // Link Preview Dialog
    state.linkPreview?.let { preview ->
        LinkPreviewDialog(
            preview = preview,
            onOpenForeground = { viewModel.dismissLinkPreview(); viewModel.createTab(preview.url, switchTo = true) },
            onOpenBackground = { viewModel.dismissLinkPreview(); viewModel.createTab(preview.url, switchTo = false) },
            onOpenIncognito = { viewModel.dismissLinkPreview(); viewModel.createTab(preview.url, isIncognito = true, switchTo = true) },
            onOpenMiniBrowser = { viewModel.openMiniBrowser(preview.url, preview.host) },
            onDismiss = { viewModel.dismissLinkPreview() }
        )
    }

    // Tab Recovery Prompt Dialog
    if (state.showRecoveryPrompt && state.recoveryTabs.isNotEmpty()) {
        TabRecoveryDialog(
            recoveryTabs = state.recoveryTabs,
            onRestore = { ids -> viewModel.restoreRecoveryTabs(ids) },
            onDismiss = { viewModel.dismissRecoveryPrompt() }
        )
    }

    // Batch 2 Security Dialogs
    privacyState.activeCertificate?.let { info ->
        CertificateDetailsDialog(
            info = info,
            onDismiss = { privacyViewModel.setCertificateInfo(null) }
        )
    }

    privacyState.downloadWarning?.let { warning ->
        DownloadSafetyDialog(
            result = warning,
            onDismiss = { privacyViewModel.dismissDownloadWarning() }
        )
    }

    if (privacyState.showAntiKeylogger) {
        AntiKeyloggerDialog(
            buffer = privacyState.antiKeyloggerBuffer,
            onBufferChange = { privacyViewModel.updateAntiKeyloggerBuffer(it) },
            onCopyAndClose = {
                viewModel.copyToClipboard("Input Aman", privacyState.antiKeyloggerBuffer, "Teks aman disalin")
                privacyViewModel.showAntiKeyloggerKeyboard(false)
            },
            onDismiss = { privacyViewModel.showAntiKeyloggerKeyboard(false) }
        )
    }

    // Profile PIN Lock Overlay
    if (privacyState.isProfileLocked) {
        ProfileLockOverlay(onUnlock = { pin -> privacyViewModel.unlockProfile(pin) })
    }
}
