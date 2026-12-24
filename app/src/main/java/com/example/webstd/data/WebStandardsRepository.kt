package com.example.webstd.data

import android.content.Context
import com.example.webstd.domain.ReferrerPolicyGranular
import com.example.webstd.domain.SchedulerPriorityMode
import com.example.webstd.domain.WebStandardsSettings
import org.json.JSONObject

class WebStandardsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_webstd_v1", Context.MODE_PRIVATE)

    fun loadSettings(): WebStandardsSettings {
        val raw = prefs.getString("settings_json", null) ?: return WebStandardsSettings()
        return runCatching {
            val o = JSONObject(raw)
            val d = WebStandardsSettings()
            d.copy(
                esLatestStrict = o.optBoolean("es", d.esLatestStrict),
                esModulesNative = o.optBoolean("esm", d.esModulesNative),
                importMapsEnabled = o.optBoolean("imp", d.importMapsEnabled),
                topLevelAwait = o.optBoolean("tla", d.topLevelAwait),
                wasmCoreEnabled = o.optBoolean("wasm", d.wasmCoreEnabled),
                wasmSimdMultiThread = o.optBoolean("wasmSimd", d.wasmSimdMultiThread),
                wasmGcExceptions = o.optBoolean("wasmGc", d.wasmGcExceptions),
                webWorkersDedicatedShared = o.optBoolean("workers", d.webWorkersDedicatedShared),
                serviceWorkerOfflineProxy = o.optBoolean("sw", d.serviceWorkerOfflineProxy),
                broadcastMessageChannel = o.optBoolean("bc", d.broadcastMessageChannel),
                fetchStreamsAbort = o.optBoolean("fetch", d.fetchStreamsAbort),
                compressionStreamsApi = o.optBoolean("comp", d.compressionStreamsApi),
                webCryptoSubtleHardware = o.optBoolean("crypto", d.webCryptoSubtleHardware),
                indexedDbOpfsAccess = o.optBoolean("opfs", d.indexedDbOpfsAccess),
                webLocksCacheApi = o.optBoolean("locks", d.webLocksCacheApi),
                webAnimationsApi = o.optBoolean("waapi", d.webAnimationsApi),
                observersSuiteEnabled = o.optBoolean("obs", d.observersSuiteEnabled),
                webComponentsShadowDom = o.optBoolean("wc", d.webComponentsShadowDom),
                dialogPopoverAccordion = o.optBoolean("dlg", d.dialogPopoverAccordion),
                intlTemporalUrlPattern = o.optBoolean("intl", d.intlTemporalUrlPattern),
                navigationHistoryApi = o.optBoolean("nav", d.navigationHistoryApi),
                clipboardAsyncApi = o.optBoolean("clip", d.clipboardAsyncApi),
                screenWakeLockAllowed = o.optBoolean("wake", d.screenWakeLockAllowed),
                fullscreenOrientationApi = o.optBoolean("fs", d.fullscreenOrientationApi),
                deviceMemoryNetworkHints = o.optBoolean("hints", d.deviceMemoryNetworkHints),
                pageLifecycleSendBeacon = o.optBoolean("beacon", d.pageLifecycleSendBeacon),
                webShareAndBadging = o.optBoolean("share", d.webShareAndBadging),
                eyeDropperVibrationApi = o.optBoolean("vib", d.eyeDropperVibrationApi),
                credentialPaymentWebOtp = o.optBoolean("cred", d.credentialPaymentWebOtp),
                geolocationMediaDevices = o.optBoolean("geo", d.geolocationMediaDevices),
                getDisplayMediaCapture = o.optBoolean("gdm", d.getDisplayMediaCapture),
                audioWorkletMediaRecorder = o.optBoolean("audio", d.audioWorkletMediaRecorder),
                mseEmeWebCodecs = o.optBoolean("mse", d.mseEmeWebCodecs),
                webTransportPushBgFetch = o.optBoolean("wt", d.webTransportPushBgFetch),
                schedulerPriorityMode = runCatching { SchedulerPriorityMode.valueOf(o.optString("sched")) }.getOrDefault(d.schedulerPriorityMode),
                sanitizerApiGuard = o.optBoolean("san", d.sanitizerApiGuard),
                trustedTypesEnforcement = o.optBoolean("tt", d.trustedTypesEnforcement),
                cspLevel3Reporting = o.optBoolean("csp", d.cspLevel3Reporting),
                coopCoepIsolation = o.optBoolean("coop", d.coopCoepIsolation),
                corpStrictResourcePolicy = o.optBoolean("corp", d.corpStrictResourcePolicy),
                permissionsPolicyIframeLock = o.optBoolean("permPol", d.permissionsPolicyIframeLock),
                referrerPolicy = runCatching { ReferrerPolicyGranular.valueOf(o.optString("refPol")) }.getOrDefault(d.referrerPolicy),
                fetchMetadataSecHeaders = o.optBoolean("secFetch", d.fetchMetadataSecHeaders)
            )
        }.getOrDefault(WebStandardsSettings())
    }

    fun saveSettings(s: WebStandardsSettings) {
        val o = JSONObject().apply {
            put("es", s.esLatestStrict)
            put("esm", s.esModulesNative)
            put("imp", s.importMapsEnabled)
            put("tla", s.topLevelAwait)
            put("wasm", s.wasmCoreEnabled)
            put("wasmSimd", s.wasmSimdMultiThread)
            put("wasmGc", s.wasmGcExceptions)
            put("workers", s.webWorkersDedicatedShared)
            put("sw", s.serviceWorkerOfflineProxy)
            put("bc", s.broadcastMessageChannel)
            put("fetch", s.fetchStreamsAbort)
            put("comp", s.compressionStreamsApi)
            put("crypto", s.webCryptoSubtleHardware)
            put("opfs", s.indexedDbOpfsAccess)
            put("locks", s.webLocksCacheApi)
            put("waapi", s.webAnimationsApi)
            put("obs", s.observersSuiteEnabled)
            put("wc", s.webComponentsShadowDom)
            put("dlg", s.dialogPopoverAccordion)
            put("intl", s.intlTemporalUrlPattern)
            put("nav", s.navigationHistoryApi)
            put("clip", s.clipboardAsyncApi)
            put("wake", s.screenWakeLockAllowed)
            put("fs", s.fullscreenOrientationApi)
            put("hints", s.deviceMemoryNetworkHints)
            put("beacon", s.pageLifecycleSendBeacon)
            put("share", s.webShareAndBadging)
            put("vib", s.eyeDropperVibrationApi)
            put("cred", s.credentialPaymentWebOtp)
            put("geo", s.geolocationMediaDevices)
            put("gdm", s.getDisplayMediaCapture)
            put("audio", s.audioWorkletMediaRecorder)
            put("mse", s.mseEmeWebCodecs)
            put("wt", s.webTransportPushBgFetch)
            put("sched", s.schedulerPriorityMode.name)
            put("san", s.sanitizerApiGuard)
            put("tt", s.trustedTypesEnforcement)
            put("csp", s.cspLevel3Reporting)
            put("coop", s.coopCoepIsolation)
            put("corp", s.corpStrictResourcePolicy)
            put("permPol", s.permissionsPolicyIframeLock)
            put("refPol", s.referrerPolicy.name)
            put("secFetch", s.fetchMetadataSecHeaders)
        }
        prefs.edit().putString("settings_json", o.toString()).apply()
    }
}
