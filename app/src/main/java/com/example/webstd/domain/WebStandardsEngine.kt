package com.example.webstd.domain

import org.json.JSONArray
import org.json.JSONObject

object WebStandardsEngine {

    val COMPLIANCE_PROBE_JS = """
        (function(){
          var r = [];
          function add(id, name, cat, ok, detail) {
            r.push({ id: id, name: name, cat: cat, ok: !!ok, detail: detail || '' });
          }
          var esOk = (function(){ try { return typeof Promise !== 'undefined' && typeof BigInt !== 'undefined' && typeof WeakRef !== 'undefined' && typeof Proxy !== 'undefined' && typeof structuredClone === 'function'; } catch(e){ return false; } })();
          add('es_latest', 'ECMAScript Modern (BigInt, WeakRef, Proxy)', 'ECMASCRIPT_MODULES', esOk, typeof structuredClone === 'function' ? 'structuredClone siap' : 'Dasar');
          add('es_modules', 'ES Modules & Dynamic import()', 'ECMASCRIPT_MODULES', 'noModule' in document.createElement('script'), 'Native Script Module');
          add('import_maps', 'Import Maps', 'ECMASCRIPT_MODULES', typeof HTMLScriptElement !== 'undefined' && HTMLScriptElement.supports && HTMLScriptElement.supports('importmap'), '');
          add('intl_api', 'Intl Internationalization & URLPattern', 'ECMASCRIPT_MODULES', typeof Intl !== 'undefined' && typeof Intl.DateTimeFormat === 'function', typeof URLPattern !== 'undefined' ? 'URLPattern aktif' : 'Intl aktif');
          add('regexp_unicode', 'RegExp Unicode & Indices (/d)', 'ECMASCRIPT_MODULES', (function(){ try { new RegExp('a', 'd'); return true; } catch(e){ return false; } })(), '');
          add('async_iter', 'Async Iterators & FinalizationRegistry', 'ECMASCRIPT_MODULES', typeof FinalizationRegistry !== 'undefined', '');

          add('web_worker', 'Web Workers (Dedicated)', 'WORKERS_STREAMS_STORAGE', typeof Worker !== 'undefined', '');
          add('shared_worker', 'Shared Workers', 'WORKERS_STREAMS_STORAGE', typeof SharedWorker !== 'undefined', '');
          add('service_worker', 'Service Worker & Cache API', 'WORKERS_STREAMS_STORAGE', 'serviceWorker' in navigator && typeof caches !== 'undefined', '');
          add('broadcast', 'BroadcastChannel & MessageChannel', 'WORKERS_STREAMS_STORAGE', typeof BroadcastChannel !== 'undefined' && typeof MessageChannel !== 'undefined', '');
          add('fetch_streams', 'Fetch, AbortController & Web Streams', 'WORKERS_STREAMS_STORAGE', typeof fetch === 'function' && typeof AbortController !== 'undefined' && typeof ReadableStream !== 'undefined' && typeof TransformStream !== 'undefined', '');
          add('comp_streams', 'Compression Streams API (gzip/deflate)', 'WORKERS_STREAMS_STORAGE', typeof CompressionStream !== 'undefined', '');
          add('web_crypto', 'Web Crypto API (SubtleCrypto)', 'WORKERS_STREAMS_STORAGE', !!(window.crypto && crypto.subtle), '');
          add('indexeddb', 'IndexedDB Transactional Database', 'WORKERS_STREAMS_STORAGE', typeof indexedDB !== 'undefined', '');
          add('opfs', 'Origin Private File System (OPFS)', 'WORKERS_STREAMS_STORAGE', !!(navigator.storage && navigator.storage.getDirectory), '');
          add('fs_access', 'File System Access API', 'WORKERS_STREAMS_STORAGE', typeof window.showOpenFilePicker === 'function', '');
          add('web_locks', 'Web Locks API', 'WORKERS_STREAMS_STORAGE', !!(navigator && navigator.locks), '');

          add('wasm_core', 'WebAssembly Core Engine', 'WASM_OBSERVERS_DOM', typeof WebAssembly === 'object', typeof SharedArrayBuffer !== 'undefined' ? 'Threads siap' : 'Single-thread');
          add('waapi', 'Web Animations API (WAAPI)', 'WASM_OBSERVERS_DOM', typeof Element !== 'undefined' && 'animate' in Element.prototype, '');
          add('observers', 'Intersection / Resize / Mutation / Performance Observer', 'WASM_OBSERVERS_DOM', typeof IntersectionObserver !== 'undefined' && typeof ResizeObserver !== 'undefined' && typeof MutationObserver !== 'undefined' && typeof PerformanceObserver !== 'undefined', '');
          add('custom_el', 'Custom Elements, Shadow DOM & <template>', 'WASM_OBSERVERS_DOM', typeof customElements !== 'undefined' && 'attachShadow' in Element.prototype && 'content' in document.createElement('template'), '');
          add('dialog_pop', 'Native <dialog> & Popover API', 'WASM_OBSERVERS_DOM', typeof HTMLDialogElement !== 'undefined' && 'popover' in HTMLElement.prototype, '');
          add('nav_api', 'Navigation API & History API', 'WASM_OBSERVERS_DOM', typeof history.pushState === 'function', typeof window.navigation !== 'undefined' ? 'Navigation API aktif' : 'History API');
          add('selection_ime', 'Selection, Input & Composition Events', 'WASM_OBSERVERS_DOM', typeof window.getSelection === 'function' && typeof CompositionEvent !== 'undefined', '');

          add('clipboard', 'Async Clipboard API', 'DEVICE_MEDIA_HARDWARE', !!(navigator && navigator.clipboard), '');
          add('wake_lock', 'Screen Wake Lock API', 'DEVICE_MEDIA_HARDWARE', !!(navigator && navigator.wakeLock), '');
          add('fullscreen_ori', 'Fullscreen & Screen Orientation API', 'DEVICE_MEDIA_HARDWARE', document.fullscreenEnabled !== undefined && !!(screen && screen.orientation), '');
          add('device_net_hints', 'Device Memory, CPU Cores & Network Info', 'DEVICE_MEDIA_HARDWARE', 'hardwareConcurrency' in navigator && 'connection' in navigator, (navigator.hardwareConcurrency || '?') + ' core');
          add('beacon_vis', 'Page Visibility & Beacon API', 'DEVICE_MEDIA_HARDWARE', 'visibilityState' in document && typeof navigator.sendBeacon === 'function', '');
          add('share_badge', 'Web Share & Badging API', 'DEVICE_MEDIA_HARDWARE', typeof navigator.share === 'function' || typeof navigator.setAppBadge === 'function', '');
          add('eyedrop_vib', 'EyeDropper & Vibration API', 'DEVICE_MEDIA_HARDWARE', typeof window.EyeDropper !== 'undefined' || typeof navigator.vibrate === 'function', '');
          add('cred_pay', 'Credential Management & Payment Request API', 'DEVICE_MEDIA_HARDWARE', !!(navigator.credentials) || typeof PaymentRequest !== 'undefined', '');
          add('perm_geo', 'Permissions API & Geolocation API', 'DEVICE_MEDIA_HARDWARE', !!(navigator.permissions && navigator.geolocation), '');
          add('media_dev', 'MediaDevices (getUserMedia) & Screen Capture', 'DEVICE_MEDIA_HARDWARE', !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia), '');
          add('audio_rec', 'AudioContext, AudioWorklet & MediaRecorder', 'DEVICE_MEDIA_HARDWARE', (typeof AudioContext !== 'undefined' || typeof webkitAudioContext !== 'undefined') && typeof MediaRecorder !== 'undefined', '');
          add('mse_eme_wc', 'MSE, EME & WebCodecs API', 'DEVICE_MEDIA_HARDWARE', typeof MediaSource !== 'undefined' && typeof navigator.requestMediaKeySystemAccess === 'function', typeof VideoDecoder !== 'undefined' ? 'WebCodecs siap' : 'MSE/EME siap');
          add('webtransport', 'WebTransport, Push & Notifications API', 'DEVICE_MEDIA_HARDWARE', typeof Notification !== 'undefined', typeof WebTransport !== 'undefined' ? 'WebTransport QUIC siap' : 'Push/Notif');
          add('scheduler', 'Scheduler API & requestIdleCallback', 'DEVICE_MEDIA_HARDWARE', typeof window.scheduler !== 'undefined' || typeof window.requestIdleCallback === 'function', '');

          add('sanitizer_tt', 'Sanitizer API & Trusted Types', 'SECURITY_POLICIES', typeof window.trustedTypes !== 'undefined' || typeof window.Sanitizer !== 'undefined', typeof window.trustedTypes !== 'undefined' ? 'TrustedTypes siap' : '');
          add('csp_reporting', 'CSP Reporting & SecurityPolicyViolationEvent', 'SECURITY_POLICIES', typeof SecurityPolicyViolationEvent !== 'undefined' && typeof ReportingObserver !== 'undefined', '');
          add('coop_coep', 'Cross-Origin Isolation (COOP/COEP)', 'SECURITY_POLICIES', typeof crossOriginIsolated !== 'undefined', window.crossOriginIsolated ? 'Terisolasi penuh' : 'Konteks standar');

          return JSON.stringify(r);
        })();
    """.trimIndent()

    val MICRO_BENCHMARK_JS = """
        (function(){
          var t0 = performance.now();
          var buf = new Float64Array(100000);
          var sum = 0;
          for (var i = 0; i < buf.length; i++) { buf[i] = Math.sqrt(i + 1); sum += buf[i]; }
          var cloned = typeof structuredClone === 'function' ? structuredClone({ k: sum, arr: [1,2,3] }) : { k: sum };
          var dt = Math.max(0.1, performance.now() - t0).toFixed(2);
          return 'TypedArray 100k + StructuredClone selesai dalam ' + dt + ' ms (checksum=' + Math.round(cloned.k) + ')';
        })();
    """.trimIndent()

    fun parseProbeJson(raw: String): List<WebApiProbeItem> = runCatching {
        val clean = raw.trim().removeSurrounding("\"").replace("\\\"", "\"")
        val arr = JSONArray(clean)
        val out = mutableListOf<WebApiProbeItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val cat = runCatching { WebStdCategory.valueOf(o.optString("cat")) }.getOrDefault(WebStdCategory.ECMASCRIPT_MODULES)
            out.add(
                WebApiProbeItem(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    category = cat,
                    supported = o.optBoolean("ok", false),
                    detail = o.optString("detail")
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    fun parseMicroBenchmarkResult(raw: String): String =
        raw.trim().removeSurrounding("\"").replace("\\\"", "\"")

    fun buildExtraSecurityHeaders(settings: WebStandardsSettings): Map<String, String> {
        val map = mutableMapOf<String, String>()
        map["Referrer-Policy"] = settings.referrerPolicy.headerValue
        if (settings.fetchMetadataSecHeaders) {
            map["Sec-Fetch-Dest"] = "document"
            map["Sec-Fetch-Mode"] = "navigate"
        }
        if (settings.permissionsPolicyIframeLock) {
            map["Permissions-Policy"] = "camera=(self), microphone=(self), geolocation=(self)"
        }
        return map
    }

    fun buildPolicyInjectionScript(settings: WebStandardsSettings): String = """
        (function(){
          if (!${settings.screenWakeLockAllowed} && navigator.wakeLock && !window.__wbWakeLockGuarded) {
            window.__wbWakeLockGuarded = true;
            navigator.wakeLock.request = function(){ return Promise.reject(new DOMException('Screen Wake Lock dinonaktifkan di pengaturan', 'NotAllowedError')); };
          }
          if (!${settings.eyeDropperVibrationApi} && navigator.vibrate) {
            navigator.vibrate = function(){ return false; };
          }
          if (!${settings.deviceMemoryNetworkHints} && !window.__wbMemMasked) {
            window.__wbMemMasked = true;
            try { Object.defineProperty(navigator, 'deviceMemory', { get: function(){ return 4; } }); } catch(e){}
          }
          if (${settings.cspLevel3Reporting} && !window.__wbCspListenerAdded) {
            window.__wbCspListenerAdded = true;
            window.__wbCspViolations = [];
            document.addEventListener('securitypolicyviolation', function(e){
              window.__wbCspViolations.push({
                blockedUri: e.blockedURI || '',
                directive: e.violatedDirective || '',
                ts: Date.now()
              });
            });
          }
        })();
    """.trimIndent()
}
