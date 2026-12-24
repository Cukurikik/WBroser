package com.example.webstd.presentation

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.webstd.domain.ReferrerPolicyGranular
import com.example.webstd.domain.SchedulerPriorityMode
import com.example.webstd.domain.WebStandardsUiState

@Composable
fun WebStandardsApisPanel(
    state: WebStandardsUiState,
    viewModel: WebStandardsViewModel
) {
    val s = state.settings

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // 1. ECMAScript, Modules & WebAssembly
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Mesin JavaScript, ES Modules & WebAssembly", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                WebStdToggle("ECMAScript Terbaru, BigInt, WeakRef & FinalizationRegistry", s.esLatestStrict) { v ->
                    viewModel.updateSettings { it.copy(esLatestStrict = v) }
                }
                WebStdToggle("ES Modules Native, Dynamic import() & Top-Level await", s.esModulesNative && s.topLevelAwait) { v ->
                    viewModel.updateSettings { it.copy(esModulesNative = v, topLevelAwait = v) }
                }
                WebStdToggle("Import Maps & URLPattern Routing", s.importMapsEnabled && s.intlTemporalUrlPattern) { v ->
                    viewModel.updateSettings { it.copy(importMapsEnabled = v, intlTemporalUrlPattern = v) }
                }
                WebStdToggle("Mesin WebAssembly (Wasm) Core", s.wasmCoreEnabled) { v ->
                    viewModel.updateSettings { it.copy(wasmCoreEnabled = v) }
                }
                WebStdToggle("Wasm Multi-Threading (SharedArrayBuffer) & SIMD", s.wasmSimdMultiThread) { v ->
                    viewModel.updateSettings { it.copy(wasmSimdMultiThread = v) }
                }
                WebStdToggle("WasmGC (Kotlin/Dart) & Exception Handling Native", s.wasmGcExceptions) { v ->
                    viewModel.updateSettings { it.copy(wasmGcExceptions = v) }
                }
            }
        }

        // 2. Workers, Streams, Crypto & Client Storage
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Workers, Streams, Crypto & Penyimpanan Modern", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                WebStdToggle("Dedicated & Shared Web Workers", s.webWorkersDedicatedShared) { v ->
                    viewModel.updateSettings { it.copy(webWorkersDedicatedShared = v) }
                }
                WebStdToggle("Service Worker Offline Proxy & Cache API", s.serviceWorkerOfflineProxy && s.webLocksCacheApi) { v ->
                    viewModel.updateSettings { it.copy(serviceWorkerOfflineProxy = v, webLocksCacheApi = v) }
                }
                WebStdToggle("BroadcastChannel & MessageChannel Transferables", s.broadcastMessageChannel) { v ->
                    viewModel.updateSettings { it.copy(broadcastMessageChannel = v) }
                }
                WebStdToggle("Fetch Streaming, AbortController & Compression Streams", s.fetchStreamsAbort && s.compressionStreamsApi) { v ->
                    viewModel.updateSettings { it.copy(fetchStreamsAbort = v, compressionStreamsApi = v) }
                }
                WebStdToggle("Web Crypto API (SubtleCrypto AES/RSA/HMAC)", s.webCryptoSubtleHardware) { v ->
                    viewModel.updateSettings { it.copy(webCryptoSubtleHardware = v) }
                }
                WebStdToggle("IndexedDB, OPFS Virtual FS & File System Access API", s.indexedDbOpfsAccess) { v ->
                    viewModel.updateSettings { it.copy(indexedDbOpfsAccess = v) }
                }
            }
        }

        // 3. Observers, Web Components & Device/Media APIs
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Observers, Komponen Web & API Perangkat", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                WebStdToggle("WAAPI, Intersection, Resize, Mutation & Perf Observer", s.webAnimationsApi && s.observersSuiteEnabled) { v ->
                    viewModel.updateSettings { it.copy(webAnimationsApi = v, observersSuiteEnabled = v) }
                }
                WebStdToggle("Custom Elements, Shadow DOM, <dialog> & Popover API", s.webComponentsShadowDom && s.dialogPopoverAccordion) { v ->
                    viewModel.updateSettings { it.copy(webComponentsShadowDom = v, dialogPopoverAccordion = v) }
                }
                WebStdToggle("Navigation API, History API & Page Lifecycle/Beacon", s.navigationHistoryApi && s.pageLifecycleSendBeacon) { v ->
                    viewModel.updateSettings { it.copy(navigationHistoryApi = v, pageLifecycleSendBeacon = v) }
                }
                WebStdToggle("Async Clipboard, Web Share & Badging API", s.clipboardAsyncApi && s.webShareAndBadging) { v ->
                    viewModel.updateSettings { it.copy(clipboardAsyncApi = v, webShareAndBadging = v) }
                }
                WebStdToggle("Screen Wake Lock, Fullscreen & Orientasi Layar", s.screenWakeLockAllowed && s.fullscreenOrientationApi) { v ->
                    viewModel.updateSettings { it.copy(screenWakeLockAllowed = v, fullscreenOrientationApi = v) }
                }
                WebStdToggle("Izinkan Petunjuk Device Memory & Network Info", s.deviceMemoryNetworkHints) { v ->
                    viewModel.updateSettings { it.copy(deviceMemoryNetworkHints = v) }
                }
                WebStdToggle("EyeDropper & Vibration API", s.eyeDropperVibrationApi) { v ->
                    viewModel.updateSettings { it.copy(eyeDropperVibrationApi = v) }
                }
                WebStdToggle("Credential Management, Payment Request & WebOTP", s.credentialPaymentWebOtp) { v ->
                    viewModel.updateSettings { it.copy(credentialPaymentWebOtp = v) }
                }
                WebStdToggle("Geolocation, MediaDevices & Screen Capture", s.geolocationMediaDevices && s.getDisplayMediaCapture) { v ->
                    viewModel.updateSettings { it.copy(geolocationMediaDevices = v, getDisplayMediaCapture = v) }
                }
                WebStdToggle("AudioWorklet, MediaRecorder, MSE, EME & WebCodecs", s.audioWorkletMediaRecorder && s.mseEmeWebCodecs) { v ->
                    viewModel.updateSettings { it.copy(audioWorkletMediaRecorder = v, mseEmeWebCodecs = v) }
                }
                WebStdToggle("WebTransport (HTTP/3), Push & Background Fetch", s.webTransportPushBgFetch) { v ->
                    viewModel.updateSettings { it.copy(webTransportPushBgFetch = v) }
                }
                Text("Prioritas Scheduler API (scheduler.postTask):", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    SchedulerPriorityMode.entries.forEach { pm ->
                        FilterChip(
                            selected = s.schedulerPriorityMode == pm,
                            onClick = { viewModel.updateSettings { it.copy(schedulerPriorityMode = pm) } },
                            label = { Text(pm.label) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun WebSecurityPoliciesPanel(
    state: WebStandardsUiState,
    viewModel: WebStandardsViewModel
) {
    val s = state.settings

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sanitizer, Trusted Types, CSP & Isolasi Origin", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                WebStdToggle("Sanitizer API Native (Pencegahan XSS HTML)", s.sanitizerApiGuard) { v ->
                    viewModel.updateSettings { it.copy(sanitizerApiGuard = v) }
                }
                WebStdToggle("Penegakan Trusted Types (Blokir innerHTML/eval mentah)", s.trustedTypesEnforcement) { v ->
                    viewModel.updateSettings { it.copy(trustedTypesEnforcement = v) }
                }
                WebStdToggle("Audit Content Security Policy (CSP) Level 3", s.cspLevel3Reporting) { v ->
                    viewModel.updateSettings { it.copy(cspLevel3Reporting = v) }
                }
                WebStdToggle("Isolasi Cross-Origin (COOP & COEP)", s.coopCoepIsolation) { v ->
                    viewModel.updateSettings { it.copy(coopCoepIsolation = v) }
                }
                WebStdToggle("Cross-Origin Resource Policy (CORP) Ketat", s.corpStrictResourcePolicy) { v ->
                    viewModel.updateSettings { it.copy(corpStrictResourcePolicy = v) }
                }
                WebStdToggle("Permissions-Policy Iframe Pihak Ketiga (Kamera/Mikrofon)", s.permissionsPolicyIframeLock) { v ->
                    viewModel.updateSettings { it.copy(permissionsPolicyIframeLock = v) }
                }
                WebStdToggle("Header Fetch Metadata (Sec-Fetch-Site/Mode/Dest)", s.fetchMetadataSecHeaders) { v ->
                    viewModel.updateSettings { it.copy(fetchMetadataSecHeaders = v) }
                }
                Text("Kebijakan Referrer-Policy Granular:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ReferrerPolicyGranular.entries.forEach { rp ->
                        FilterChip(
                            selected = s.referrerPolicy == rp,
                            onClick = { viewModel.updateSettings { it.copy(referrerPolicy = rp) } },
                            label = { Text(rp.label) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun WebStdToggle(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}
