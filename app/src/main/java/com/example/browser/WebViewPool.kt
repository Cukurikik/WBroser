package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.net.http.SslError
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.customization.domain.CustomizationEngine
import com.example.customization.domain.CustomizationSettings
import com.example.data.HOME_URL
import com.example.data.PrintOrientation
import com.example.data.PrintSettings
import com.example.data.TabHistoryNode
import com.example.data.TabItem
import com.example.devtools.domain.DevToolsEngine
import com.example.library.domain.DetectedPageMedia
import com.example.media.domain.MediaEngine
import com.example.performance.domain.CacheStrategy
import com.example.performance.domain.PerformanceEngine
import com.example.performance.domain.PerformanceSettings
import com.example.privacy.domain.AdBlockEngine
import com.example.privacy.domain.CertificateInfo
import com.example.privacy.domain.PrivacyScripts
import com.example.privacy.domain.PrivacySettings
import com.example.util.SmartOmniboxEngine
import com.example.util.WebPageScripts
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Locale

class WebViewCallbacks(
    val onTitleChanged: (tabId: String, title: String) -> Unit,
    val onUrlChanged: (tabId: String, url: String, canBack: Boolean, canForward: Boolean) -> Unit,
    val onProgressChanged: (tabId: String, progress: Int) -> Unit,
    val onPageFinished: (tabId: String, url: String, title: String, canBack: Boolean, canForward: Boolean) -> Unit,
    val onOpenLinkNewTab: (url: String, background: Boolean, parentTabId: String) -> Unit,
    val onOpenLinkPreview: (url: String) -> Unit,
    val onReaderDetected: (tabId: String, detected: Boolean) -> Unit,
    val onAudioPlayingChanged: (tabId: String, playing: Boolean) -> Unit,
    val onThumbnailCaptured: (tabId: String, bitmap: Bitmap) -> Unit,
    val isTabLocked: (tabId: String) -> Boolean,
    val shouldMuteHost: (host: String) -> Boolean
)

/**
 * Optional decoupled hooks connecting Privacy, Performance, Customization, Library, and Extensions/AI engines to WebViewPool.
 */
class WebViewModuleHooks(
    val getPrivacySettings: () -> PrivacySettings = { PrivacySettings() },
    val getSiteJsEnabled: (host: String) -> Boolean = { true },
    val getPerformanceSettings: () -> PerformanceSettings = { PerformanceSettings() },
    val getCustomizationSettings: () -> CustomizationSettings = { CustomizationSettings() },
    val shouldBlockRequest: (tabId: String, requestUrl: String, pageUrl: String) -> Boolean = { _, _, _ -> false },
    val shouldRecordHistory: (url: String) -> Boolean = { true },
    val onHttpsUpgraded: () -> Unit = {},
    val onDownloadDetected: (filename: String) -> Unit = {},
    val onDownloadRequested: (url: String, filename: String, mimeType: String?, isIncognito: Boolean) -> Unit = { _, _, _, _ -> },
    val onSecurityWarning: (message: String) -> Unit = {},
    val onThemeColorChanged: (colorHex: Long?) -> Unit = {},
    val onScrollPercentChanged: (percent: Int) -> Unit = {},
    val resolveDecentralizedUrl: (url: String) -> String = { it },
    val getExtensionInjectionScripts: (url: String, isIncognito: Boolean) -> List<String> = { _, _ -> emptyList() },
    val getMediaInjectionScript: (tabId: String, url: String) -> String = { _, _ -> "" },
    val onMediaStateInspected: (tabId: String, title: String, url: String, rawJson: String) -> Unit = { _, _, _, _ -> },
    val getDevToolsInjectionScript: (url: String) -> String = { "" },
    val onDevToolsPageNavigated: (url: String) -> Unit = {},
    val onDevToolsDataPolled: (rawJson: String) -> Unit = {},
    val getProductivityScripts: (url: String) -> List<String> = { emptyList() },
    val onOtpFieldDetected: () -> Unit = {},
    val onFormDraftCaptured: (url: String, fieldsJson: String) -> Unit = { _, _ -> },
    val getAccessibilityInjectionScript: (url: String) -> String = { "" },
    val getSavedScrollRatio: (url: String) -> Float? = { null },
    val onScrollPositionCaptured: (url: String, ratio: Float) -> Unit = { _, _ -> },
    val isNetworkOffline: () -> Boolean = { false },
    val shouldBlockScheme: (url: String) -> Boolean = { false },
    val shouldEnforceHttpsHsts: (host: String) -> Boolean = { false },
    val isSelfSignedWhitelisted: (host: String) -> Boolean = { false },
    val getCustomUserAgentForHost: (host: String) -> String? = { null },
    val getNetworkExtraHeaders: (url: String) -> Map<String, String> = { emptyMap() },
    val getNetworkInjectionScript: (url: String, isBgTab: Boolean) -> String = { _, _ -> "" },
    val onRedirectChainStep: (fromUrl: String, toUrl: String, statusCode: Int) -> Unit = { _, _, _ -> },
    val onHttpStatusObserved: (tabId: String, url: String, statusCode: Int) -> Unit = { _, _, _ -> },
    val onDnsQueryObserved: (host: String) -> Unit = {},
    val resolveHostOverrideUrl: (url: String) -> String = { it },
    val shouldAutoReloadHttpError: () -> Boolean = { false },
    val shouldWarnIpLiteralHttps: () -> Boolean = { false },
    val allowCrossOriginLocalFiles: () -> Boolean = { false },
    val showHiddenLocalFiles: () -> Boolean = { false },
    val getRenderInjectionScript: (url: String) -> String = { "" },
    val onRenderMetricsPolled: (rawJson: String) -> Unit = {},
    val getWebStandardsPolicyScript: () -> String = { "" },
    val getWebStandardsExtraHeaders: () -> Map<String, String> = { emptyMap() },
    val getPowerTabProtectionScript: (url: String) -> String = { "" },
    val getDataPrivacyScript: (tabId: String, url: String) -> String = { _, _ -> "" },
    val transformUrlForDataPrivacy: (url: String) -> String = { it },
    val shouldSuppressLinkPreviews: () -> Boolean = { false },
    val getSecurityHardeningScript: (url: String) -> String = { "" },
    val shouldBlockHardeningRequest: (requestUrl: String, pageUrl: String) -> String? = { _, _ -> null },
    val onAuditDownloadSecurity: (filename: String, originUrl: String, referrerUrl: String) -> String = { f, _, _ -> f },
    val shouldForceSafeHardenedMode: () -> Boolean = { false },
    val shouldDisableExtensionsOnUrl: (url: String) -> Boolean = { false },
    val onSriFailureObserved: (failed: Boolean) -> Unit = {},
    val onCertBypassLogged: (host: String, reason: String) -> Unit = { _, _ -> },
    val onNavigationPhishingCheck: (url: String) -> Unit = {},
    val getOmniboxNavScript: () -> String = { "" },
    val onOpenSearchDiscovered: (rawJson: String) -> Unit = {},
    val getEnterpriseScript: (url: String) -> String = { "" }
)

/**
 * Manages live Android WebView instances keyed by tabId so switching tabs,
 * 2/3/4-pane split tiling, hibernation, zoom, mute, privacy shields, and performance engines
 * operate on real web views.
 */
class WebViewPool(
    private val context: Context,
    private val callbacks: WebViewCallbacks
) {
    private val views = LinkedHashMap<String, WebView>()
    private val thumbnails = HashMap<String, Bitmap>()
    private val lastPageUrls = HashMap<String, String>()
    private var moduleHooks: WebViewModuleHooks = WebViewModuleHooks()

    fun setModuleHooks(hooks: WebViewModuleHooks) {
        moduleHooks = hooks
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(
        tab: TabItem,
        smoothScroll: Boolean,
        caretBrowsing: Boolean,
        spatialNav: Boolean
    ): WebView {
        views[tab.id]?.let { existing ->
            (existing.parent as? ViewGroup)?.removeView(existing)
            return existing
        }

        val priv = moduleHooks.getPrivacySettings()
        val perf = moduleHooks.getPerformanceSettings()
        val host = SmartOmniboxEngine.extractHost(tab.url)
        val siteJs = if (host.isNotBlank()) moduleHooks.getSiteJsEnabled(host) else true

        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setLayerType(
                if (perf.hardwareAccelerationEnabled) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_SOFTWARE,
                null
            )
            settings.apply {
                javaScriptEnabled = siteJs
                domStorageEnabled = !tab.isIncognito && !priv.guestModeEnabled
                databaseEnabled = !tab.isIncognito && !priv.guestModeEnabled
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                mediaPlaybackRequiresUserGesture = priv.popupRedirectBlocker
                mixedContentMode = if (priv.mixedContentBlock) {
                    WebSettings.MIXED_CONTENT_NEVER_ALLOW
                } else {
                    WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                textZoom = tab.textZoomPercent
                loadsImagesAutomatically = !perf.noImageBrowsing
                blockNetworkImage = perf.noImageBrowsing
                javaScriptCanOpenWindowsAutomatically = !priv.popupRedirectBlocker
                cacheMode = resolveCacheMode(tab.isIncognito, perf)
                allowFileAccess = true
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = moduleHooks.allowCrossOriginLocalFiles()
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = moduleHooks.allowCrossOriginLocalFiles()
                if (tab.isIncognito || priv.guestModeEnabled) {
                    saveFormData = false
                }
            }

            val block3p = tab.isIncognito || (priv.blockThirdPartyCookies && host !in priv.cookieWhitelist)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, !block3p)

            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                val rawName = contentDisposition
                    ?.substringAfter("filename=", "")
                    ?.trim('"', ' ')
                    ?.takeIf { it.isNotBlank() }
                    ?: Uri.parse(url).lastPathSegment
                    ?: "unduhan.bin"
                val pageUrl = lastPageUrls[tab.id].orEmpty().ifBlank { tab.url }
                val safeName = moduleHooks.onAuditDownloadSecurity(rawName, url, pageUrl)
                moduleHooks.onDownloadDetected(safeName)
                moduleHooks.onDownloadRequested(url, safeName, mimeType, tab.isIncognito)
            }

            setOnLongClickListener {
                if (moduleHooks.shouldSuppressLinkPreviews()) return@setOnLongClickListener false
                val hit = hitTestResult
                val extra = hit.extra
                if ((hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                        hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                    !extra.isNullOrBlank()
                ) {
                    callbacks.onOpenLinkPreview(extra)
                    true
                } else {
                    false
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    val clean = title?.trim().orEmpty()
                    if (clean.isNotEmpty()) {
                        callbacks.onTitleChanged(tab.id, clean)
                    }
                }

                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    callbacks.onProgressChanged(tab.id, newProgress)
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val reqUrl = request?.url?.toString().orEmpty()
                    if (reqUrl.isBlank() || reqUrl.startsWith("about:") || reqUrl.startsWith("data:")) {
                        return null
                    }
                    val pageUrl = lastPageUrls[tab.id].orEmpty().ifBlank { tab.url }
                    val hardeningReason = moduleHooks.shouldBlockHardeningRequest(reqUrl, pageUrl)
                    if (hardeningReason != null) {
                        moduleHooks.onSecurityWarning(hardeningReason)
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                    if (moduleHooks.shouldBlockRequest(tab.id, reqUrl, pageUrl)) {
                        return WebResourceResponse(
                            "text/plain",
                            "utf-8",
                            ByteArrayInputStream(ByteArray(0))
                        )
                    }
                    return null
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val rawTarget = request?.url?.toString().orEmpty()
                    if (rawTarget.isBlank()) return false
                    if (moduleHooks.shouldBlockScheme(rawTarget)) {
                        moduleHooks.onSecurityWarning("Skema URL berbahaya diblokir oleh kebijakan jaringan")
                        return true
                    }
                    val resolvedDecentralized = moduleHooks.resolveDecentralizedUrl(rawTarget)
                    if (resolvedDecentralized != rawTarget && request?.isForMainFrame == true) {
                        view?.loadUrl(resolvedDecentralized)
                        return true
                    }
                    val scheme = Uri.parse(resolvedDecentralized).scheme?.lowercase().orEmpty()
                    if (scheme == "file") {
                        val filePath = Uri.parse(resolvedDecentralized).path
                        val f = filePath?.let { java.io.File(it) }
                        if (f != null && f.exists() && f.isDirectory) {
                            val html = com.example.filesys.domain.FileSystemEngine.generateDirectoryIndexHtml(
                                f, moduleHooks.showHiddenLocalFiles()
                            )
                            view?.loadDataWithBaseURL(resolvedDecentralized, html, "text/html", "utf-8", resolvedDecentralized)
                            return true
                        }
                        return false
                    }
                    if (scheme != "http" && scheme != "https" && scheme != "about") {
                        return true
                    }

                    val curPriv = moduleHooks.getPrivacySettings()
                    if (curPriv.xssAuditorEnabled && AdBlockEngine.detectXssInUrl(rawTarget)) {
                        moduleHooks.onSecurityWarning("Pola XSS mencurigakan pada tautan diblokir")
                        return true
                    }
                    if (curPriv.homographProtection && AdBlockEngine.detectHomographPunycode(rawTarget)) {
                        moduleHooks.onSecurityWarning("Peringatan: domain menggunakan karakter Punycode/homograf")
                    }

                    var target = if (curPriv.stripUrlTrackers) {
                        SmartOmniboxEngine.cleanTrackingParams(rawTarget)
                    } else rawTarget
                    target = moduleHooks.transformUrlForDataPrivacy(target)

                    val hostForHsts = SmartOmniboxEngine.extractHost(target)
                    val forceHsts = moduleHooks.shouldEnforceHttpsHsts(hostForHsts)
                    val (upgraded, didUpgrade) = AdBlockEngine.upgradeToHttpsIfNeeded(target, curPriv.httpsOnlyMode || forceHsts)
                    if (didUpgrade) {
                        target = upgraded
                        moduleHooks.onHttpsUpgraded()
                    }
                    if (target.startsWith("https://") && moduleHooks.shouldWarnIpLiteralHttps() &&
                        com.example.network.domain.NetworkEngine.isIpLiteralHost(hostForHsts)
                    ) {
                        moduleHooks.onSecurityWarning("Peringatan HTTPS pada alamat IP langsung: $hostForHsts")
                    }
                    target = moduleHooks.resolveHostOverrideUrl(target)

                    if (request?.isForMainFrame == true) {
                        val prevUrl = lastPageUrls[tab.id].orEmpty()
                        if (prevUrl.isNotBlank() && prevUrl != target) {
                            moduleHooks.onRedirectChainStep(prevUrl, target, if (didUpgrade) 307 else 302)
                        }
                    }

                    if (callbacks.isTabLocked(tab.id) &&
                        request?.isForMainFrame == true &&
                        request.hasGesture()
                    ) {
                        callbacks.onOpenLinkNewTab(target, false, tab.id)
                        return true
                    }

                    if (target != rawTarget && request?.isForMainFrame == true) {
                        val headers = LinkedHashMap<String, String>().apply {
                            putAll(moduleHooks.getWebStandardsExtraHeaders())
                            putAll(moduleHooks.getNetworkExtraHeaders(target))
                        }
                        if (headers.isNotEmpty()) view?.loadUrl(target, headers) else view?.loadUrl(target)
                        return true
                    }
                    return false
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    if (request?.isForMainFrame == true && errorResponse != null) {
                        val code = errorResponse.statusCode
                        val u = request.url?.toString().orEmpty()
                        moduleHooks.onHttpStatusObserved(tab.id, u, code)
                        if ((code == 502 || code == 503) && moduleHooks.shouldAutoReloadHttpError()) {
                            moduleHooks.onSecurityWarning("Galat HTTP $code terdeteksi — memuat ulang otomatis...")
                            view?.postDelayed({ view.reload() }, 2000L)
                        }
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    val host = runCatching { Uri.parse(error?.url.orEmpty()).host.orEmpty() }.getOrDefault("")
                    if (moduleHooks.isSelfSignedWhitelisted(host)) {
                        moduleHooks.onSecurityWarning("Sertifikat Self-Signed diizinkan untuk $host")
                        moduleHooks.onCertBypassLogged(host, "Whitelist Self-Signed")
                        handler?.proceed()
                    } else if (moduleHooks.getPrivacySettings().allowExpiredSslBypass) {
                        moduleHooks.onSecurityWarning("Sertifikat SSL bermasalah dilewati atas izin pengguna")
                        moduleHooks.onCertBypassLogged(host, "Izin Manual Sertifikat SSL")
                        handler?.proceed()
                    } else {
                        moduleHooks.onSecurityWarning("Koneksi SSL tidak aman diblokir")
                        handler?.cancel()
                    }
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    val u = url.orEmpty()
                    if (u.isNotBlank() && view != null) {
                        lastPageUrls[tab.id] = u
                        val pageHost = SmartOmniboxEngine.extractHost(u)
                        val hardenedOff = moduleHooks.shouldForceSafeHardenedMode()
                        view.settings.javaScriptEnabled =
                            if (hardenedOff) false
                            else if (pageHost.isNotBlank()) moduleHooks.getSiteJsEnabled(pageHost)
                            else true
                        moduleHooks.onNavigationPhishingCheck(u)
                        moduleHooks.getCustomUserAgentForHost(pageHost)?.let { customUa ->
                            if (view.settings.userAgentString != customUa) {
                                view.settings.userAgentString = customUa
                            }
                        }
                        if (pageHost.isNotBlank() && u.startsWith("http")) {
                            moduleHooks.onDnsQueryObserved(pageHost)
                        }
                        moduleHooks.onDevToolsPageNavigated(u)
                        callbacks.onUrlChanged(tab.id, u, view.canGoBack(), view.canGoForward())
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val u = url.orEmpty()
                    if (view == null) return
                    lastPageUrls[tab.id] = u
                    val pageTitle = view.title.orEmpty().ifBlank { u }
                    callbacks.onPageFinished(
                        tab.id,
                        u,
                        pageTitle,
                        view.canGoBack(),
                        view.canGoForward()
                    )
                    // Apply persisted interaction modes
                    view.evaluateJavascript(WebPageScripts.setSmoothScrollScript(smoothScroll), null)
                    view.evaluateJavascript(WebPageScripts.setCaretBrowsingScript(caretBrowsing), null)
                    view.evaluateJavascript(WebPageScripts.setSpatialNavigationScript(spatialNav), null)

                    // Inject Batch 2 Privacy & Anti-Fingerprinting protections
                    view.evaluateJavascript(
                        PrivacyScripts.buildPrivacyInjectionScript(moduleHooks.getPrivacySettings()),
                        null
                    )
                    // Inject Batch 3 Performance & Rendering optimizations
                    view.evaluateJavascript(
                        PerformanceEngine.buildOptimizationScript(moduleHooks.getPerformanceSettings()),
                        null
                    )

                    val host = runCatching { Uri.parse(u).host.orEmpty() }.getOrDefault("")
                    // Inject Batch 4 UI/Web Customization (Force Dark, userContent.css, scrollbar, reading progress)
                    val cust = moduleHooks.getCustomizationSettings()
                    view.evaluateJavascript(
                        CustomizationEngine.buildWebCustomizationScript(cust, host),
                        null
                    )
                    if (cust.dynamicWebsiteThemeColor) {
                        view.evaluateJavascript(CustomizationEngine.EXTRACT_THEME_COLOR_JS) { raw ->
                            moduleHooks.onThemeColorChanged(CustomizationEngine.parseHexColor(raw))
                        }
                    } else {
                        moduleHooks.onThemeColorChanged(null)
                    }
                    if (cust.showScrollPercentIndicator) {
                        view.evaluateJavascript(CustomizationEngine.GET_SCROLL_PERCENT_JS) { raw ->
                            val pct = raw?.trim('"')?.toIntOrNull() ?: 0
                            moduleHooks.onScrollPercentChanged(pct)
                        }
                    }

                    val effectiveMute = tab.isMuted || callbacks.shouldMuteHost(host)
                    view.evaluateJavascript(WebPageScripts.setAudioMutedScript(effectiveMute), null)

                    // Reader auto-detection
                    view.evaluateJavascript(WebPageScripts.DETECT_READER_ARTICLE) { result ->
                        callbacks.onReaderDetected(tab.id, result?.trim('"') == "1")
                    }
                    // Audio detection
                    view.evaluateJavascript(WebPageScripts.DETECT_AUDIO_PLAYING) { result ->
                        callbacks.onAudioPlayingChanged(tab.id, result?.trim('"') == "1")
                    }

                    // Inject Batch 6 Extensions & Userscripts (sandboxed away from internal wbroser:// pages & login pages)
                    if (u.startsWith("http://") || u.startsWith("https://")) {
                        if (!moduleHooks.shouldDisableExtensionsOnUrl(u) && !moduleHooks.shouldForceSafeHardenedMode()) {
                            moduleHooks.getExtensionInjectionScripts(u, tab.isIncognito).forEach { js ->
                                if (js.isNotBlank()) view.evaluateJavascript(js, null)
                            }
                        }
                        val mediaJs = moduleHooks.getMediaInjectionScript(tab.id, u)
                        if (mediaJs.isNotBlank()) view.evaluateJavascript(mediaJs, null)
                        view.evaluateJavascript(MediaEngine.INSPECT_MEDIA_STATE_JS) { raw ->
                            if (!raw.isNullOrBlank()) {
                                moduleHooks.onMediaStateInspected(tab.id, pageTitle, u, raw)
                            }
                        }
                        val devJs = moduleHooks.getDevToolsInjectionScript(u)
                        if (devJs.isNotBlank()) view.evaluateJavascript(devJs, null)
                        view.evaluateJavascript(DevToolsEngine.POLL_DEVTOOLS_DATA_JS) { raw ->
                            if (!raw.isNullOrBlank()) moduleHooks.onDevToolsDataPolled(raw)
                        }
                        // Inject Batch 9 Productivity Scripts (Expanders, OTP detector, Sticky Annotations)
                        moduleHooks.getProductivityScripts(u).forEach { js ->
                            if (js.isNotBlank()) {
                                view.evaluateJavascript(js) { res ->
                                    if (res?.contains("OTP_DETECTED") == true) {
                                        moduleHooks.onOtpFieldDetected()
                                    }
                                }
                            }
                        }
                        if (!tab.isIncognito) {
                            view.evaluateJavascript(com.example.productivity.domain.ProductivityEngine.EXTRACT_FORM_DRAFT_JS) { raw ->
                                val clean = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
                                val obj = runCatching { JSONObject(clean) }.getOrNull()
                                if (obj != null && obj.optInt("count", 0) > 0) {
                                    moduleHooks.onFormDraftCaptured(u, obj.optJSONObject("fields")?.toString().orEmpty())
                                }
                            }
                        }
                        val a11yJs = moduleHooks.getAccessibilityInjectionScript(u)
                        if (a11yJs.isNotBlank()) view.evaluateJavascript(a11yJs, null)
                        val netJs = moduleHooks.getNetworkInjectionScript(u, false)
                        if (netJs.isNotBlank()) view.evaluateJavascript(netJs, null)
                        val renderJs = moduleHooks.getRenderInjectionScript(u)
                        if (renderJs.isNotBlank()) view.evaluateJavascript(renderJs, null)
                        val webStdJs = moduleHooks.getWebStandardsPolicyScript()
                        if (webStdJs.isNotBlank()) view.evaluateJavascript(webStdJs, null)
                        val powerTabJs = moduleHooks.getPowerTabProtectionScript(u)
                        if (powerTabJs.isNotBlank()) view.evaluateJavascript(powerTabJs, null)
                        val dpJs = moduleHooks.getDataPrivacyScript(tab.id, u)
                        if (dpJs.isNotBlank()) view.evaluateJavascript(dpJs, null)
                        val secJs = moduleHooks.getSecurityHardeningScript(u)
                        if (secJs.isNotBlank()) view.evaluateJavascript(secJs, null)
                        view.evaluateJavascript("Boolean(window.__wbSriFailed)") { raw ->
                            moduleHooks.onSriFailureObserved(raw == "true")
                        }
                        val omniNavJs = moduleHooks.getOmniboxNavScript()
                        if (omniNavJs.isNotBlank()) view.evaluateJavascript(omniNavJs, null)
                        val entJs = moduleHooks.getEnterpriseScript(u)
                        if (entJs.isNotBlank()) view.evaluateJavascript(entJs, null)
                        view.evaluateJavascript(com.example.omniboxpro.domain.OmniboxProEngine.OPENSEARCH_PROBE_JS) { raw ->
                            if (!raw.isNullOrBlank() && raw != "\"\"" && raw != "null") {
                                moduleHooks.onOpenSearchDiscovered(raw)
                            }
                        }
                        moduleHooks.onHttpStatusObserved(tab.id, u, 200)
                        moduleHooks.getSavedScrollRatio(u)?.takeIf { it > 0.02f }?.let { ratio ->
                            view.postDelayed({
                                view.evaluateJavascript(com.example.productivity.domain.ProductivityEngine.buildScrollToRatioScript(ratio), null)
                            }, 350L)
                        }
                    }

                    captureThumbnail(tab.id, view)
                }
            }
        }

        views[tab.id] = webView
        if (tab.url != HOME_URL && tab.url.isNotBlank()) {
            val resolved = moduleHooks.resolveDecentralizedUrl(tab.url)
            lastPageUrls[tab.id] = resolved
            webView.loadUrl(resolved)
        }
        return webView
    }

    private fun resolveCacheMode(isIncognito: Boolean, perf: PerformanceSettings): Int {
        if (isIncognito) return WebSettings.LOAD_NO_CACHE
        return when {
            perf.offlineFallbackCache && perf.cacheStrategy == CacheStrategy.OFFLINE_FIRST ->
                WebSettings.LOAD_CACHE_ELSE_NETWORK
            perf.lowDataLiteMode -> WebSettings.LOAD_CACHE_ELSE_NETWORK
            else -> WebSettings.LOAD_DEFAULT
        }
    }

    fun getExisting(tabId: String): WebView? = views[tabId]

    fun getThumbnail(tabId: String): Bitmap? = thumbnails[tabId]

    fun captureThumbnail(tabId: String, webView: WebView? = views[tabId]) {
        val wv = webView ?: return
        if (wv.width <= 0 || wv.height <= 0) return
        runCatching {
            val targetW = 320
            val targetH = 200
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            val scaleX = targetW.toFloat() / wv.width.toFloat()
            val scaleY = targetH.toFloat() / wv.height.toFloat()
            canvas.scale(scaleX, scaleY)
            wv.draw(canvas)
            thumbnails[tabId] = bmp
            callbacks.onThumbnailCaptured(tabId, bmp)
        }
    }

    fun loadUrl(tabId: String, url: String) {
        val dec = moduleHooks.resolveDecentralizedUrl(url)
        val privacyTransformed = moduleHooks.transformUrlForDataPrivacy(dec)
        val resolved = moduleHooks.resolveHostOverrideUrl(privacyTransformed)
        views[tabId]?.let { wv ->
            val corsLocal = moduleHooks.allowCrossOriginLocalFiles()
            @Suppress("DEPRECATION")
            wv.settings.allowFileAccessFromFileURLs = corsLocal
            @Suppress("DEPRECATION")
            wv.settings.allowUniversalAccessFromFileURLs = corsLocal
            if (resolved.startsWith("file://")) {
                val p = Uri.parse(resolved).path
                val f = p?.let { java.io.File(it) }
                if (f != null && f.exists() && f.isDirectory) {
                    val html = com.example.filesys.domain.FileSystemEngine.generateDirectoryIndexHtml(
                        f, moduleHooks.showHiddenLocalFiles()
                    )
                    wv.loadDataWithBaseURL(resolved, html, "text/html", "utf-8", resolved)
                    return
                }
                wv.loadUrl(resolved)
                return
            }
            val offline = moduleHooks.isNetworkOffline()
            wv.setNetworkAvailable(!offline)
            wv.settings.cacheMode = if (offline) WebSettings.LOAD_CACHE_ONLY else WebSettings.LOAD_DEFAULT
            val headers = LinkedHashMap<String, String>().apply {
                putAll(moduleHooks.getWebStandardsExtraHeaders())
                putAll(moduleHooks.getNetworkExtraHeaders(resolved))
            }
            if (headers.isNotEmpty()) wv.loadUrl(resolved, headers) else wv.loadUrl(resolved)
        }
    }

    fun reload(tabId: String, bypassCache: Boolean = false) {
        views[tabId]?.let { wv ->
            if (bypassCache) {
                wv.clearCache(false)
                wv.settings.cacheMode = WebSettings.LOAD_NO_CACHE
                wv.reload()
                wv.postDelayed({ wv.settings.cacheMode = WebSettings.LOAD_DEFAULT }, 2000)
            } else {
                wv.reload()
            }
        }
    }

    fun stopLoading(tabId: String) {
        views[tabId]?.stopLoading()
    }

    fun goBack(tabId: String): Boolean {
        val wv = views[tabId] ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else false
    }

    fun goForward(tabId: String): Boolean {
        val wv = views[tabId] ?: return false
        return if (wv.canGoForward()) {
            wv.goForward()
            true
        } else false
    }

    fun rewindToStart(tabId: String) {
        val wv = views[tabId] ?: return
        val list = wv.copyBackForwardList()
        if (list.currentIndex > 0) {
            wv.goBackOrForward(-list.currentIndex)
        }
    }

    fun fastForwardToEnd(tabId: String) {
        val wv = views[tabId] ?: return
        val list = wv.copyBackForwardList()
        val steps = list.size - 1 - list.currentIndex
        if (steps > 0) {
            wv.goBackOrForward(steps)
        }
    }

    fun goToHistoryIndex(tabId: String, targetIndex: Int) {
        val wv = views[tabId] ?: return
        val list = wv.copyBackForwardList()
        val diff = targetIndex - list.currentIndex
        if (diff != 0 && targetIndex in 0 until list.size) {
            wv.goBackOrForward(diff)
        }
    }

    fun getHistoryList(tabId: String): List<TabHistoryNode> {
        val wv = views[tabId] ?: return emptyList()
        val list = wv.copyBackForwardList()
        return (0 until list.size).mapNotNull { i ->
            val item = list.getItemAtIndex(i) ?: return@mapNotNull null
            TabHistoryNode(
                index = i,
                title = item.title.orEmpty().ifBlank { item.url.orEmpty() },
                url = item.url.orEmpty(),
                isCurrent = i == list.currentIndex
            )
        }
    }

    fun scrollToTop(tabId: String) {
        views[tabId]?.evaluateJavascript("window.scrollTo({top:0,behavior:'smooth'});", null)
    }

    fun scrollToBottom(tabId: String) {
        views[tabId]?.evaluateJavascript(
            "window.scrollTo({top:document.documentElement.scrollHeight,behavior:'smooth'});",
            null
        )
    }

    fun setMuted(tabId: String, muted: Boolean) {
        views[tabId]?.evaluateJavascript(WebPageScripts.setAudioMutedScript(muted), null)
    }

    fun setTextZoom(tabId: String, percent: Int) {
        views[tabId]?.settings?.textZoom = percent.coerceIn(50, 220)
    }

    fun setPageZoom(tabId: String, percent: Int) {
        val wv = views[tabId] ?: return
        wv.evaluateJavascript("document.body.style.zoom='${percent.coerceIn(50, 200)}%';", null)
    }

    fun applyInteractionModes(smoothScroll: Boolean, caretBrowsing: Boolean, spatialNav: Boolean) {
        views.values.forEach { wv ->
            wv.evaluateJavascript(WebPageScripts.setSmoothScrollScript(smoothScroll), null)
            wv.evaluateJavascript(WebPageScripts.setCaretBrowsingScript(caretBrowsing), null)
            wv.evaluateJavascript(WebPageScripts.setSpatialNavigationScript(spatialNav), null)
        }
    }

    fun extractHtml(tabId: String, onResult: (String) -> Unit) {
        val wv = views[tabId]
        if (wv == null) {
            onResult("")
            return
        }
        wv.evaluateJavascript(WebPageScripts.EXTRACT_HTML) { raw ->
            val decoded = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
            onResult(decoded)
        }
    }

    fun extractPagePlainText(tabId: String, onResult: (String) -> Unit) {
        val wv = views[tabId]
        if (wv == null) {
            onResult("")
            return
        }
        wv.evaluateJavascript(WebPageScripts.EXTRACT_PLAIN_TEXT_JS) { raw ->
            val decoded = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
            onResult(decoded)
        }
    }

    fun extractPageMediaLinks(tabId: String, onResult: (List<DetectedPageMedia>) -> Unit) {
        val wv = views[tabId]
        if (wv == null) {
            onResult(emptyList())
            return
        }
        wv.evaluateJavascript(WebPageScripts.EXTRACT_MEDIA_LINKS_JS) { raw ->
            val decoded = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("[]")
            val parsed = runCatching {
                val arr = JSONArray(decoded)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    DetectedPageMedia(
                        url = o.optString("url"),
                        filename = o.optString("filename", "file"),
                        extension = o.optString("ext", ""),
                        kindLabel = o.optString("kind", "Lainnya")
                    )
                }
            }.getOrDefault(emptyList())
            onResult(parsed)
        }
    }

    fun evaluateCustomJs(tabId: String, js: String, onResult: (String) -> Unit = {}) {
        val wv = views[tabId]
        if (wv == null) {
            onResult("")
            return
        }
        wv.evaluateJavascript(js) { raw -> onResult(raw.orEmpty()) }
    }

    fun shouldRecordHistoryUrl(url: String): Boolean = moduleHooks.shouldRecordHistory(url)

    fun saveWebArchive(tabId: String, filePath: String, onComplete: (String?) -> Unit) {
        val wv = views[tabId]
        if (wv == null) {
            onComplete(null)
            return
        }
        wv.saveWebArchive(filePath, false) { saved -> onComplete(saved) }
    }

    fun printOrSavePdf(tabId: String, jobName: String, settings: PrintSettings): Boolean {
        val wv = views[tabId] ?: return false
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val adapter = wv.createPrintDocumentAdapter(jobName)
        val mediaSize = if (settings.orientation == PrintOrientation.LANDSCAPE) {
            PrintAttributes.MediaSize.ISO_A4.asLandscape()
        } else {
            PrintAttributes.MediaSize.ISO_A4.asPortrait()
        }
        val m = settings.margin.mils
        val attrs = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins(m, m, m, m))
            .build()
        printManager.print(jobName, adapter, attrs)
        return true
    }

    fun getLiveTabIds(): Set<String> = views.keys.toSet()

    fun getCertificateInfo(tabId: String, fallbackUrl: String): CertificateInfo {
        val wv = views[tabId]
        val cert = wv?.certificate
        val url = lastPageUrls[tabId].orEmpty().ifBlank { fallbackUrl }
        val host = SmartOmniboxEngine.extractHost(url).ifBlank { "localhost" }
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return if (cert != null) {
            CertificateInfo(
                host = host,
                issuedTo = cert.issuedTo?.cName.orEmpty().ifBlank { host },
                issuedBy = cert.issuedBy?.cName.orEmpty().ifBlank { cert.issuedBy?.oName.orEmpty().ifBlank { "Otoritas CA" } },
                validFrom = cert.validNotBeforeDate?.let { fmt.format(it) }.orEmpty().ifBlank { "-" },
                validTo = cert.validNotAfterDate?.let { fmt.format(it) }.orEmpty().ifBlank { "-" },
                isEvOrVerified = url.startsWith("https://", ignoreCase = true),
                protocol = "TLS / HTTPS"
            )
        } else {
            val isHttps = url.startsWith("https://", ignoreCase = true)
            CertificateInfo(
                host = host,
                issuedTo = host,
                issuedBy = if (isHttps) "Terverifikasi oleh Android WebView" else "Koneksi HTTP tidak terenkripsi",
                validFrom = "-",
                validTo = "-",
                isEvOrVerified = isHttps,
                protocol = if (isHttps) "HTTPS" else "HTTP (Tidak Aman)"
            )
        }
    }

    fun applyPerformanceSettings(perf: PerformanceSettings) {
        views.values.forEach { wv ->
            wv.setLayerType(
                if (perf.hardwareAccelerationEnabled) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_SOFTWARE,
                null
            )
            wv.settings.loadsImagesAutomatically = !perf.noImageBrowsing
            wv.settings.blockNetworkImage = perf.noImageBrowsing
            wv.settings.cacheMode = resolveCacheMode(false, perf)
            if (perf.energySaverEnabled) {
                wv.pauseTimers()
            } else {
                wv.resumeTimers()
            }
        }
    }

    fun applyCustomizationToAll(settings: CustomizationSettings) {
        views.forEach { (tabId, wv) ->
            val host = SmartOmniboxEngine.extractHost(lastPageUrls[tabId].orEmpty())
            wv.evaluateJavascript(CustomizationEngine.buildWebCustomizationScript(settings, host), null)
        }
    }

    fun applyMediaToTab(tabId: String) {
        val wv = views[tabId] ?: return
        val u = lastPageUrls[tabId].orEmpty()
        val js = moduleHooks.getMediaInjectionScript(tabId, u)
        if (js.isNotBlank()) wv.evaluateJavascript(js, null)
    }

    fun applyMediaToAll() {
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            val js = moduleHooks.getMediaInjectionScript(tabId, u)
            if (js.isNotBlank()) wv.evaluateJavascript(js, null)
        }
    }

    fun inspectMediaTab(tabId: String, fallbackTitle: String = "") {
        val wv = views[tabId] ?: return
        val u = lastPageUrls[tabId].orEmpty()
        val title = wv.title.orEmpty().ifBlank { fallbackTitle }
        wv.evaluateJavascript(MediaEngine.INSPECT_MEDIA_STATE_JS) { raw ->
            if (!raw.isNullOrBlank()) {
                moduleHooks.onMediaStateInspected(tabId, title, u, raw)
            }
        }
    }

    fun applyDevToolsToAll() {
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            val js = moduleHooks.getDevToolsInjectionScript(u)
            if (js.isNotBlank()) wv.evaluateJavascript(js, null)
        }
    }

    fun pollDevToolsTab(tabId: String) {
        val wv = views[tabId] ?: return
        wv.evaluateJavascript(DevToolsEngine.POLL_DEVTOOLS_DATA_JS) { raw ->
            if (!raw.isNullOrBlank()) moduleHooks.onDevToolsDataPolled(raw)
        }
    }

    fun setUserAgentForAll(ua: String) {
        views.values.forEach { wv ->
            wv.settings.userAgentString = ua.ifBlank { null }
            wv.reload()
        }
    }

    fun captureFullPageScreenshot(tabId: String): Bitmap? {
        val wv = views[tabId] ?: return null
        return DevToolsEngine.captureFullPageBitmap(wv)
    }

    fun captureFormDraftForTab(tabId: String, url: String) {
        val wv = views[tabId] ?: return
        if (!url.startsWith("http")) return
        wv.evaluateJavascript(com.example.productivity.domain.ProductivityEngine.EXTRACT_FORM_DRAFT_JS) { raw ->
            val clean = runCatching { JSONObject("{\"v\":$raw}").getString("v") }.getOrDefault("")
            val obj = runCatching { JSONObject(clean) }.getOrNull()
            if (obj != null && obj.optInt("count", 0) > 0) {
                moduleHooks.onFormDraftCaptured(url, obj.optJSONObject("fields")?.toString().orEmpty())
            }
        }
    }

    fun syncSplitScroll(sourceTabId: String, siblingTabIds: List<String>) {
        val src = views[sourceTabId] ?: return
        val targets = siblingTabIds.filter { it != sourceTabId }
        if (targets.isEmpty()) return
        src.evaluateJavascript("(function(){var max=Math.max(1,document.documentElement.scrollHeight-window.innerHeight);return String((window.scrollY||0)/max);})();") { raw ->
            val ratio = raw?.trim('"')?.toFloatOrNull() ?: return@evaluateJavascript
            val js = com.example.productivity.domain.ProductivityEngine.buildScrollToRatioScript(ratio)
            targets.forEach { tid -> views[tid]?.evaluateJavascript(js, null) }
        }
    }

    fun applyAccessibilityToAll() {
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            val js = moduleHooks.getAccessibilityInjectionScript(u)
            if (js.isNotBlank()) wv.evaluateJavascript(js, null)
        }
    }

    fun captureScrollRatio(tabId: String, url: String) {
        val wv = views[tabId] ?: return
        if (!url.startsWith("http")) return
        wv.evaluateJavascript("(function(){var max=Math.max(1,document.documentElement.scrollHeight-window.innerHeight);return String((window.scrollY||0)/max);})();") { raw ->
            val ratio = raw?.trim('"')?.toFloatOrNull() ?: return@evaluateJavascript
            moduleHooks.onScrollPositionCaptured(url, ratio)
        }
    }

    fun freeMemoryAndCache() {
        views.values.forEach { wv ->
            wv.clearCache(true)
            wv.freeMemory()
        }
        System.gc()
    }

    fun applyNetworkModeToAll(offline: Boolean) {
        views.values.forEach { wv ->
            wv.setNetworkAvailable(!offline)
            wv.settings.cacheMode = if (offline) WebSettings.LOAD_CACHE_ONLY else WebSettings.LOAD_DEFAULT
        }
    }

    fun reloadAllHttpTabs() {
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            if (u.startsWith("http")) wv.reload()
        }
    }

    fun applyRenderToAll() {
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            if (u.startsWith("http")) {
                val js = moduleHooks.getRenderInjectionScript(u)
                if (js.isNotBlank()) wv.evaluateJavascript(js, null)
            }
        }
    }

    fun pollRenderMetrics(tabId: String) {
        val wv = views[tabId] ?: return
        wv.evaluateJavascript(com.example.render.domain.RenderEngine.COLLECT_METRICS_JS) { raw ->
            if (!raw.isNullOrBlank()) moduleHooks.onRenderMetricsPolled(raw)
        }
    }

    fun applyWebStandardsToAll() {
        val js = moduleHooks.getWebStandardsPolicyScript()
        if (js.isBlank()) return
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            if (u.startsWith("http")) wv.evaluateJavascript(js, null)
        }
    }

    fun applyPowerTabToAll() {
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            if (u.startsWith("http")) {
                val js = moduleHooks.getPowerTabProtectionScript(u)
                if (js.isNotBlank()) wv.evaluateJavascript(js, null)
            }
        }
    }

    fun applyDataPrivacyToAll() {
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            if (u.startsWith("http")) {
                val js = moduleHooks.getDataPrivacyScript(tabId, u)
                if (js.isNotBlank()) wv.evaluateJavascript(js, null)
            }
        }
    }

    fun purgeSslAndDiskCache() {
        views.values.forEach { wv ->
            wv.clearSslPreferences()
            wv.clearCache(true)
        }
    }

    fun applySecurityHardeningToAll() {
        val forceSafe = moduleHooks.shouldForceSafeHardenedMode()
        views.forEach { (tabId, wv) ->
            val u = lastPageUrls[tabId].orEmpty()
            if (u.startsWith("http")) {
                wv.settings.javaScriptEnabled = !forceSafe && moduleHooks.getSiteJsEnabled(SmartOmniboxEngine.extractHost(u))
                val js = moduleHooks.getSecurityHardeningScript(u)
                if (js.isNotBlank()) wv.evaluateJavascript(js, null)
            }
        }
    }

    fun emergencyKillAllRenderers(): Int {
        val count = views.size
        views.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        views.clear()
        lastPageUrls.clear()
        return count
    }

    fun createPrintAdapterForTab(tabId: String, jobName: String): android.print.PrintDocumentAdapter? =
        views[tabId]?.createPrintDocumentAdapter(jobName)

    fun printHtmlDocument(
        jobName: String,
        htmlContent: String,
        onAdapterReady: (android.print.PrintDocumentAdapter) -> Unit
    ) {
        val offscreen = WebView(context)
        offscreen.settings.javaScriptEnabled = false
        offscreen.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val adapter = offscreen.createPrintDocumentAdapter(jobName)
                onAdapterReady(adapter)
            }
        }
        offscreen.loadDataWithBaseURL(null, htmlContent, "text/html", "utf-8", null)
    }

    fun printTabWithRenderOptions(
        tabId: String,
        jobName: String,
        paperSize: com.example.render.domain.PrintPaperSize,
        orientation: com.example.render.domain.PrintOrientation
    ): Boolean {
        val wv = views[tabId] ?: return false
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val adapter = wv.createPrintDocumentAdapter(jobName)
        val baseSize = when (paperSize) {
            com.example.render.domain.PrintPaperSize.A4 -> PrintAttributes.MediaSize.ISO_A4
            com.example.render.domain.PrintPaperSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
            com.example.render.domain.PrintPaperSize.LEGAL -> PrintAttributes.MediaSize.NA_LEGAL
        }
        val mediaSize = if (orientation == com.example.render.domain.PrintOrientation.LANDSCAPE) {
            baseSize.asLandscape()
        } else {
            baseSize.asPortrait()
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .build()
        printManager.print(jobName, adapter, attrs)
        return true
    }

    fun hibernate(tabId: String) {
        lastPageUrls.remove(tabId)
        views.remove(tabId)?.let { wv ->
            captureThumbnail(tabId, wv)
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.onPause()
            wv.destroy()
        }
    }

    fun destroyTab(tabId: String) {
        thumbnails.remove(tabId)
        lastPageUrls.remove(tabId)
        views.remove(tabId)?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
    }

    fun destroyAll() {
        views.values.forEach { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        views.clear()
        thumbnails.clear()
        lastPageUrls.clear()
    }
}
