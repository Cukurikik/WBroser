package com.example.dataprivacy.domain

import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object DataPrivacyEngine {

    fun matchesWildcardHost(host: String, pattern: String): Boolean {
        val cleanHost = host.trim().lowercase().removePrefix("www.")
        val cleanPattern = pattern.trim().lowercase()
        if (cleanHost.isBlank() || cleanPattern.isBlank()) return false
        return if (cleanPattern.startsWith("*.")) {
            val base = cleanPattern.removePrefix("*.")
            cleanHost == base || cleanHost.endsWith(".$base")
        } else {
            cleanHost == cleanPattern
        }
    }

    fun isHostMatchedInList(host: String, patterns: List<String>): Boolean =
        patterns.any { matchesWildcardHost(host, it) }

    fun parseCookieString(
        host: String,
        rawCookieHeader: String?,
        lockedKeys: Set<String>,
        containerId: String = "default",
        sessionOnlyMode: Boolean = false,
        enforceSameSiteLax: Boolean = true,
        isHttps: Boolean = true
    ): List<CookieRecord> {
        if (rawCookieHeader.isNullOrBlank()) return emptyList()
        val domain = host.ifBlank { "localhost" }
        return rawCookieHeader.split(";").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val name = part.substring(0, idx).trim()
            val value = part.substring(idx + 1).trim()
            if (name.isEmpty()) return@mapNotNull null
            val key = "${domain.lowercase()}|$name"
            CookieRecord(
                name = name,
                value = value,
                domain = domain,
                path = "/",
                isHttpOnly = name.startsWith("__Host-") || name.startsWith("__Secure-") || name.contains("sess", true),
                isSecure = isHttps || name.startsWith("__Secure-") || name.startsWith("__Host-"),
                sameSite = if (enforceSameSiteLax) "Lax" else "None",
                isSessionOnly = sessionOnlyMode,
                isReadOnlyLocked = key in lockedKeys,
                containerId = containerId
            )
        }
    }

    fun exportCookiesJson(cookies: List<CookieRecord>): String {
        val arr = JSONArray()
        cookies.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("name", c.name)
                    put("value", c.value)
                    put("domain", c.domain)
                    put("path", c.path)
                    put("httpOnly", c.isHttpOnly)
                    put("secure", c.isSecure)
                    put("sameSite", c.sameSite)
                    put("session", c.isSessionOnly)
                    put("locked", c.isReadOnlyLocked)
                }
            )
        }
        return arr.toString(2)
    }

    fun exportCookiesNetscape(cookies: List<CookieRecord>): String {
        val sb = StringBuilder("# Netscape HTTP Cookie File\n# Ekspor WBroser\n\n")
        val exp = (System.currentTimeMillis() / 1000L) + 86400L * 7L
        cookies.forEach { c ->
            val flag = if (c.domain.startsWith(".")) "TRUE" else "FALSE"
            val sec = if (c.isSecure) "TRUE" else "FALSE"
            val expiry = if (c.isSessionOnly) 0L else exp
            sb.append("${c.domain}\t$flag\t${c.path}\t$sec\t$expiry\t${c.name}\t${c.value}\n")
        }
        return sb.toString()
    }

    fun importCookiesJsonOrNetscape(raw: String, fallbackHost: String): List<CookieRecord> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return emptyList()
        val list = mutableListOf<CookieRecord>()
        if (trimmed.startsWith("[")) {
            runCatching {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").trim()
                    if (name.isEmpty()) continue
                    list.add(
                        CookieRecord(
                            name = name,
                            value = o.optString("value"),
                            domain = o.optString("domain", fallbackHost).ifBlank { fallbackHost },
                            path = o.optString("path", "/").ifBlank { "/" },
                            isHttpOnly = o.optBoolean("httpOnly", false),
                            isSecure = o.optBoolean("secure", false),
                            sameSite = o.optString("sameSite", "Lax"),
                            isSessionOnly = o.optBoolean("session", false)
                        )
                    )
                }
            }
            return list
        }
        trimmed.lines().forEach { line ->
            val l = line.trim()
            if (l.isEmpty() || l.startsWith("#")) return@forEach
            val cols = l.split("\t")
            if (cols.size >= 7) {
                list.add(
                    CookieRecord(
                        domain = cols[0].trim().ifBlank { fallbackHost },
                        path = cols[2].trim().ifBlank { "/" },
                        isSecure = cols[3].equals("TRUE", ignoreCase = true),
                        isSessionOnly = cols[4].toLongOrNull() == 0L,
                        name = cols[5].trim(),
                        value = cols[6].trim()
                    )
                )
            } else if (l.contains("=")) {
                val idx = l.indexOf('=')
                val k = l.substring(0, idx).trim()
                val v = l.substring(idx + 1).trim()
                if (k.isNotEmpty()) {
                    list.add(CookieRecord(name = k, value = v, domain = fallbackHost))
                }
            }
        }
        return list
    }

    fun stripTrackingParams(rawUrl: String, trackingParams: List<String>): String {
        val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return rawUrl
        if (parsed.queryParameterNames.isEmpty()) return rawUrl
        val blockedSet = trackingParams.map { it.lowercase() }.toSet()
        val builder = parsed.buildUpon().clearQuery()
        var changed = false
        parsed.queryParameterNames.forEach { key ->
            val lower = key.lowercase()
            if (lower in blockedSet || lower.startsWith("utm_")) {
                changed = true
            } else {
                parsed.getQueryParameters(key).forEach { value ->
                    builder.appendQueryParameter(key, value)
                }
            }
        }
        return if (changed) builder.build().toString() else rawUrl
    }

    fun bypassAmpUrl(rawUrl: String): String {
        val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return rawUrl
        val host = parsed.host?.lowercase().orEmpty()
        val path = parsed.path.orEmpty()
        if (host.contains("google.") && path.startsWith("/amp/s/")) {
            val target = path.removePrefix("/amp/s/")
            val q = parsed.encodedQuery?.let { "?$it" }.orEmpty()
            return "https://$target$q"
        }
        if (host.endsWith(".cdn.ampproject.org") && path.contains("/s/")) {
            val target = path.substringAfter("/s/")
            if (target.contains(".")) return "https://$target"
        }
        if (host.startsWith("amp.") && host.count { it == '.' } >= 2) {
            return rawUrl.replaceFirst("://amp.", "://")
        }
        return rawUrl
    }

    fun computeHashPrefix(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray(Charsets.UTF_8))
        return digest.take(4).joinToString("") { "%02X".format(it) }
    }

    fun computeSitePrivacyScore(
        host: String,
        isHttps: Boolean,
        cookieCount: Int,
        trackersBlocked: Int,
        settings: DataPrivacySettings
    ): Int {
        var score = 100
        if (!isHttps && host.isNotBlank()) score -= 28
        if (cookieCount > 20) score -= 12 else if (cookieCount > 8) score -= 5
        if (trackersBlocked > 10) score -= 8
        if (!settings.thirdPartyStoragePartitioning) score -= 6
        if (!settings.blockBeaconApi) score -= 4
        if (!settings.canvasReadbackRandomize) score -= 4
        if (!settings.enforceSameSiteLaxDefault) score -= 5
        return score.coerceIn(15, 100)
    }

    fun encryptLocalProfileSnapshot(plainJson: String, passphrase: String): String {
        val cleanPass = passphrase.ifBlank { "wbroser-vault-key" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(cleanPass.toCharArray(), salt, 12000, 256)
        val keyBytes = factory.generateSecret(spec).encoded
        val secretKey = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        return JSONObject().apply {
            put("alg", "AES-256-GCM")
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            put("ts", System.currentTimeMillis())
        }.toString(2)
    }

    fun exportPrivacyAuditJson(state: DataPrivacyUiState): String {
        val s = state.settings
        return JSONObject().apply {
            put("exportedAt", System.currentTimeMillis())
            put("activeHost", state.activeHost)
            put("activePrivacyScore", state.activePrivacyScore)
            put("cookieMaxAge", s.cookieMaxAgePreset.name)
            put("sessionOnlyCookies", s.sessionOnlyCookiesMode)
            put("containerIsolation", s.cookieContainerIsolation)
            put("thirdPartyPartitioning", s.thirdPartyStoragePartitioning)
            put("firstPartySetsBlocked", s.blockFirstPartySets)
            put("sameSiteDefaultLax", s.enforceSameSiteLaxDefault)
            put("secureFlagEnforced", s.enforceSecureFlag)
            put("indexedDbQuotaMb", s.indexedDbQuotaMb)
            put("fingerprintDefenses", JSONObject().apply {
                put("fontDefense", s.fontFingerprintingDefense)
                put("screenRounding", s.screenResolutionRounding)
                put("languageNorm", s.normalizeAcceptLanguage)
                put("hardwareConcurrencyMask", s.hardwareConcurrencyMask)
                put("deviceMemoryMaskGb", s.deviceMemoryMaskGb)
                put("batteryBlocked", s.disableBatteryApi)
                put("sensorsBlocked", s.blockSensorApis)
                put("canvasNoise", s.canvasReadbackRandomize)
                put("clientRectsNoise", s.clientRectsNoise)
                put("webglMask", s.webglRendererMaskString)
                put("beaconBlocked", s.blockBeaconApi)
            })
            put("totalEstimatedDataMb", state.dataBreakdown.totalMb)
            put("clipboardAuditCount", state.clipboardLogs.size)
            put("hardwareAuditCount", state.hardwareLogs.size)
            put("crashLogsCount", state.crashLogs.size)
        }.toString(2)
    }

    fun exportPrivacyAuditCsv(state: DataPrivacyUiState): String {
        val s = state.settings
        val rows = listOf(
            "Kebijakan,Nilai",
            "Host Aktif,${state.activeHost.ifBlank { "-" }}",
            "Skor Privasi Aktif,${state.activePrivacyScore}",
            "Batas Usia Cookie,${s.cookieMaxAgePreset.label}",
            "Mode Cookie Sesi Saja,${s.sessionOnlyCookiesMode}",
            "Isolasi Cookie Container,${s.cookieContainerIsolation}",
            "Partisi Storage Pihak Ketiga,${s.thirdPartyStoragePartitioning}",
            "Blokir First-Party Sets,${s.blockFirstPartySets}",
            "Kuota Maks IndexedDB (MB),${s.indexedDbQuotaMb}",
            "Pertahanan Sidik Jari Font,${s.fontFingerprintingDefense}",
            "Pembulatan Resolusi Layar,${s.screenResolutionRounding}",
            "Masking CPU Core,${s.hardwareConcurrencyMask}",
            "Masking Memori Perangkat (GB),${s.deviceMemoryMaskGb}",
            "Blokir Beacon API,${s.blockBeaconApi}",
            "Total Estimasi Data Lokal (MB),${String.format("%.2f", state.dataBreakdown.totalMb)}"
        )
        return rows.joinToString("\n")
    }

    fun parseInspectionJson(host: String, rawJson: String): SiteStorageInspection {
        val cleaned = rawJson.trim().removePrefix("\"").removeSuffix("\"")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
        val obj = runCatching { JSONObject(cleaned) }.getOrElse { return SiteStorageInspection(host = host) }
        val ls = mutableListOf<StorageKeyValueItem>()
        val lsArr = obj.optJSONArray("localStorage") ?: JSONArray()
        for (i in 0 until lsArr.length()) {
            val item = lsArr.optJSONObject(i) ?: continue
            ls.add(StorageKeyValueItem(item.optString("k"), item.optString("v"), item.optInt("b")))
        }
        val ss = mutableListOf<StorageKeyValueItem>()
        val ssArr = obj.optJSONArray("sessionStorage") ?: JSONArray()
        for (i in 0 until ssArr.length()) {
            val item = ssArr.optJSONObject(i) ?: continue
            ss.add(StorageKeyValueItem(item.optString("k"), item.optString("v"), item.optInt("b")))
        }
        val idbs = mutableListOf<IndexedDbRecord>()
        val dbArr = obj.optJSONArray("indexedDbs") ?: JSONArray()
        for (i in 0 until dbArr.length()) {
            val item = dbArr.optJSONObject(i) ?: continue
            idbs.add(
                IndexedDbRecord(
                    dbName = item.optString("name", "db"),
                    version = item.optInt("version", 1),
                    estimatedBytes = item.optLong("bytes", 0L)
                )
            )
        }
        val caches = mutableListOf<String>()
        val cArr = obj.optJSONArray("caches") ?: JSONArray()
        for (i in 0 until cArr.length()) {
            cArr.optString(i)?.takeIf { it.isNotBlank() }?.let { caches.add(it) }
        }
        val oversize = mutableListOf<String>()
        val oArr = obj.optJSONArray("oversizedCookies") ?: JSONArray()
        for (i in 0 until oArr.length()) {
            oArr.optString(i)?.takeIf { it.isNotBlank() }?.let { oversize.add(it) }
        }
        val swCount = obj.optInt("swCount", 0)
        val totalBytes = ls.sumOf { it.byteSize.toLong() } + ss.sumOf { it.byteSize.toLong() } +
            idbs.sumOf { it.estimatedBytes } + (caches.size * 64_000L)
        return SiteStorageInspection(
            host = host,
            localStorage = ls,
            sessionStorage = ss,
            indexedDbs = idbs,
            cacheApiNames = caches,
            serviceWorkerCount = swCount,
            estimatedTotalBytes = totalBytes,
            oversizedCookieAlerts = oversize
        )
    }

    const val INSPECT_SITE_STORAGE_JS = """
        (async function(){
          try {
            var ls=[];
            for(var i=0;i<localStorage.length;i++){
              var k=localStorage.key(i);
              var v=localStorage.getItem(k)||'';
              ls.push({k:k,v:v.slice(0,180),b:k.length+v.length});
            }
            var ss=[];
            for(var j=0;j<sessionStorage.length;j++){
              var sk=sessionStorage.key(j);
              var sv=sessionStorage.getItem(sk)||'';
              ss.push({k:sk,v:sv.slice(0,180),b:sk.length+sv.length});
            }
            var dbs=[];
            if(window.indexedDB && indexedDB.databases){
              try{
                var list=await indexedDB.databases();
                dbs=list.map(function(d){return {name:d.name||'default',version:d.version||1,bytes:16384};});
              }catch(e){}
            }
            var cacheNames=[];
            if(window.caches && caches.keys){
              try{cacheNames=await caches.keys();}catch(e){}
            }
            var swCount=0;
            if(navigator.serviceWorker && navigator.serviceWorker.getRegistrations){
              try{var regs=await navigator.serviceWorker.getRegistrations();swCount=regs.length;}catch(e){}
            }
            var oversized=[];
            (document.cookie||'').split(';').forEach(function(c){
              var t=c.trim();
              if(t.length>4096){oversized.push(t.split('=')[0]+' ('+t.length+' B)');}
            });
            return JSON.stringify({localStorage:ls,sessionStorage:ss,indexedDbs:dbs,caches:cacheNames,swCount:swCount,oversizedCookies:oversized});
          }catch(e){
            return JSON.stringify({localStorage:[],sessionStorage:[],indexedDbs:[],caches:[],swCount:0,oversizedCookies:[]});
          }
        })();
    """

    fun buildRemoveLocalStorageKeyJs(key: String): String {
        val escaped = key.replace("\\", "\\\\").replace("'", "\\'")
        return "try{localStorage.removeItem('$escaped');}catch(e){}"
    }

    const val CLEAR_SESSION_STORAGE_JS = "try{sessionStorage.clear();}catch(e){}"
    const val CLEAR_CACHE_API_JS = "try{if(window.caches){caches.keys().then(function(ks){ks.forEach(function(k){caches.delete(k);});});}}catch(e){}"
    const val UNREGISTER_SW_JS = "try{if(navigator.serviceWorker){navigator.serviceWorker.getRegistrations().then(function(rs){rs.forEach(function(r){r.unregister();});});}}catch(e){}"

    fun buildRuntimeStorageAndPrivacyScript(
        settings: DataPrivacySettings,
        host: String,
        lockedCookieNames: Set<String>,
        tabId: String
    ): String {
        val sb = StringBuilder("(function(){try{")

        // 1. Cookie size warning, read-only locks, SameSite=Lax default, max-age override & session-only rule
        val lockedJson = JSONArray(lockedCookieNames.toList()).toString()
        val maxSec = settings.cookieMaxAgePreset.maxSeconds ?: -1L
        val sessionOnlyForHost = settings.sessionOnlyCookiesMode && !isHostMatchedInList(host, settings.cookieSessionExceptions)
        sb.append(
            """
            if(!window.__wbCookieShieldInstalled){
              window.__wbCookieShieldInstalled=true;
              var lockedList=$lockedJson;
              var desc=Object.getOwnPropertyDescriptor(Document.prototype,'cookie')||Object.getOwnPropertyDescriptor(HTMLDocument.prototype,'cookie');
              if(desc && desc.set && desc.get){
                Object.defineProperty(document,'cookie',{
                  configurable:true,
                  get:function(){return desc.get.call(document);},
                  set:function(val){
                    var s=String(val||'');
                    var cName=s.split('=')[0].trim();
                    if(lockedList.indexOf(cName)>=0){console.warn('[WBroser] Cookie terkunci read-only: '+cName);return;}
                    if(${settings.warnCookieSizeOver4Kb} && s.length>4096){console.warn('[WBroser] Peringatan ukuran cookie > 4KB: '+cName);}
                    if(${settings.enforceSameSiteLaxDefault} && !/samesite=/i.test(s)){s+='; SameSite=Lax';}
                    if(${settings.enforceSecureFlag} && location.protocol!=='https:' && /;\s*secure/i.test(s)){return;}
                    if($sessionOnlyForHost){s=s.replace(/;\s*(max-age|expires)=[^;]*/gi,'');}
                    else if($maxSec>0 && /max-age=(\d+)/i.test(s)){
                      s=s.replace(/max-age=(\d+)/gi,function(_,n){return 'max-age='+Math.min(Number(n),$maxSec);});
                    }
                    return desc.set.call(document,s);
                  }
                });
              }
            }
            """.trimIndent()
        )

        // 2. Third-party Storage Partitioning & Storage Access API Prompt
        if (settings.thirdPartyStoragePartitioning && host.isNotBlank()) {
            sb.append("try{if(window.top!==window.self){window.__wbPartitionKey='$host';}}catch(e){}")
        }
        if (settings.storageAccessApiPrompt && host.isNotBlank()) {
            sb.append(
                """
                if(document.requestStorageAccess && !window.__wbStorageAccessHook){
                  window.__wbStorageAccessHook=true;
                  var origReqSa=document.requestStorageAccess.bind(document);
                  document.requestStorageAccess=function(){
                    if(!confirm('Izinkan frame pihak ketiga mengakses cookie situs ini?')) return Promise.reject(new DOMException('Ditolak pengguna','NotAllowedError'));
                    return origReqSa();
                  };
                }
                """.trimIndent()
            )
        }

        // 3. Block Flash / Legacy Shared Objects & Autofill Disable per site
        if (settings.blockLegacySharedObjects) {
            sb.append("try{window.ActiveXObject=undefined;}catch(e){}")
        }
        if (isHostMatchedInList(host, settings.autofillDisabledDomains)) {
            sb.append("document.querySelectorAll('form,input').forEach(function(el){el.setAttribute('autocomplete','off');});")
        }

        // 4. Cross-site window.name reset & history.length spoofing
        if (settings.resetWindowNameCrossSite) {
            sb.append(
                """
                try{
                  if(document.referrer){
                    var refHost=new URL(document.referrer).hostname;
                    if(refHost && refHost!==location.hostname){window.name='';}
                  }
                }catch(e){}
                """.trimIndent()
            )
        }
        if (settings.spoofHistoryLength) {
            sb.append("try{Object.defineProperty(history,'length',{get:function(){return 1;},configurable:true});}catch(e){}")
        }

        // 5. :visited CSS privacy shield & Cookie banner hide / deterministic reject
        if (settings.protectVisitedLinkCss) {
            sb.append(
                """
                if(!document.getElementById('__wb_visited_shield')){
                  var vs=document.createElement('style');vs.id='__wb_visited_shield';
                  vs.textContent='a:visited{color:inherit!important;}';
                  (document.head||document.documentElement).appendChild(vs);
                }
                """.trimIndent()
            )
        }
        if (settings.cookieBannerHideOnly || settings.cookieBannerAutoRejectRules) {
            val autoClickJs = if (settings.cookieBannerAutoRejectRules) {
                """
                var rej=/(reject all|decline all|deny all|only essential|necessary only|tolak semua)/i;
                document.querySelectorAll('button,a[role="button"]').forEach(function(b){
                  var txt=(b.innerText||'').trim();
                  if(txt && txt.length<42 && rej.test(txt)){try{b.click();}catch(e){}}
                });
                """.trimIndent()
            } else ""
            sb.append(
                """
                $autoClickJs
                document.querySelectorAll('[id*="cookie-consent"],[class*="cookie-banner"],[id*="onetrust"],[class*="qc-cmp"]').forEach(function(el){
                  el.style.display='none';
                });
                """.trimIndent()
            )
        }

        // 6. Anti-Fingerprinting suite
        if (settings.screenResolutionRounding) {
            sb.append(
                """
                try{
                  var rw=Math.round((screen.width||1280)/100)*100;
                  var rh=Math.round((screen.height||720)/100)*100;
                  Object.defineProperty(screen,'width',{get:function(){return rw;},configurable:true});
                  Object.defineProperty(screen,'height',{get:function(){return rh;},configurable:true});
                  Object.defineProperty(screen,'availWidth',{get:function(){return rw;},configurable:true});
                  Object.defineProperty(screen,'availHeight',{get:function(){return rh;},configurable:true});
                }catch(e){}
                """.trimIndent()
            )
        }
        if (settings.normalizeAcceptLanguage) {
            sb.append(
                """
                try{
                  Object.defineProperty(navigator,'language',{get:function(){return 'en-US';},configurable:true});
                  Object.defineProperty(navigator,'languages',{get:function(){return ['en-US','en'];},configurable:true});
                }catch(e){}
                """.trimIndent()
            )
        }
        if (settings.hardwareConcurrencyMask > 0) {
            sb.append("try{Object.defineProperty(navigator,'hardwareConcurrency',{get:function(){return ${settings.hardwareConcurrencyMask};},configurable:true});}catch(e){}")
        }
        if (settings.deviceMemoryMaskGb > 0) {
            sb.append("try{Object.defineProperty(navigator,'deviceMemory',{get:function(){return ${settings.deviceMemoryMaskGb};},configurable:true});}catch(e){}")
        }
        if (settings.disableBatteryApi) {
            sb.append("try{navigator.getBattery=undefined;}catch(e){}")
        }
        if (settings.blockSensorApis) {
            sb.append("try{window.Accelerometer=undefined;window.Gyroscope=undefined;window.Magnetometer=undefined;window.LinearAccelerationSensor=undefined;}catch(e){}")
        }
        if (settings.gamepadPrivacyGate) {
            sb.append("try{var origGp=navigator.getGamepads;window.__wbGpUnlocked=false;window.addEventListener('gamepadconnected',function(){window.__wbGpUnlocked=true;},{once:true});navigator.getGamepads=function(){return window.__wbGpUnlocked&&origGp?origGp.call(navigator):[];};}catch(e){}")
        }
        if (settings.mediaDevicesEnumLock && !windowHostIsLocal(host)) {
            sb.append(
                """
                if(navigator.mediaDevices && navigator.mediaDevices.enumerateDevices && !window.__wbEnumHook){
                  window.__wbEnumHook=true;
                  var origEnum=navigator.mediaDevices.enumerateDevices.bind(navigator.mediaDevices);
                  navigator.mediaDevices.enumerateDevices=function(){
                    return origEnum().then(function(list){
                      return list.map(function(d){return {deviceId:'',kind:d.kind,label:'',groupId:''};});
                    });
                  };
                }
                """.trimIndent()
            )
        }
        if (settings.disableWebSpeechApi) {
            sb.append("try{window.SpeechRecognition=undefined;window.webkitSpeechRecognition=undefined;}catch(e){}")
        }
        if (settings.fontFingerprintingDefense) {
            sb.append("try{if(document.fonts && document.fonts.check){var origFc=document.fonts.check.bind(document.fonts);document.fonts.check=function(f){return /(sans-serif|serif|monospace|roboto|arial)/i.test(f)?origFc(f):false;};}}catch(e){}")
        }
        if (settings.canvasReadbackRandomize) {
            sb.append(
                """
                if(!window.__wbDpCanvas){
                  window.__wbDpCanvas=true;
                  var oToUrl=HTMLCanvasElement.prototype.toDataURL;
                  HTMLCanvasElement.prototype.toDataURL=function(){
                    if(${settings.canvasPromptHiddenExtract} && (this.offsetParent===null || this.width<16)){
                      console.warn('[WBroser] Ekstraksi Canvas tersembunyi dideteksi');
                    }
                    try{var c=this.getContext('2d');if(c){c.fillStyle='rgba(127,127,127,0.01)';c.fillRect(0,0,1,1);}}catch(e){}
                    return oToUrl.apply(this,arguments);
                  };
                }
                """.trimIndent()
            )
        }
        if (settings.clientRectsNoise) {
            sb.append(
                """
                if(!window.__wbRectsNoise){
                  window.__wbRectsNoise=true;
                  var oRect=Element.prototype.getBoundingClientRect;
                  Element.prototype.getBoundingClientRect=function(){
                    var r=oRect.apply(this,arguments);
                    return {x:r.x+0.0001,y:r.y+0.0001,width:r.width,height:r.height,top:r.top,right:r.right,bottom:r.bottom,left:r.left,toJSON:function(){return this;}};
                  };
                }
                """.trimIndent()
            )
        }
        if (settings.webglRendererMaskString.isNotBlank()) {
            val safeMask = settings.webglRendererMaskString.replace("'", "")
            sb.append(
                """
                if(window.WebGLRenderingContext && !window.__wbWebglCustomMask){
                  window.__wbWebglCustomMask=true;
                  var oGetP=WebGLRenderingContext.prototype.getParameter;
                  WebGLRenderingContext.prototype.getParameter=function(p){
                    if(p===37446) return '$safeMask';
                    return oGetP.apply(this,arguments);
                  };
                }
                """.trimIndent()
            )
        }
        val spoofTz = settings.spoofedTimezoneByDomain.entries
            .firstOrNull { matchesWildcardHost(host, it.key) }?.value
        if (!spoofTz.isNullOrBlank()) {
            val safeTz = spoofTz.replace("'", "")
            sb.append(
                """
                try{
                  var origFmt=Intl.DateTimeFormat;
                  Intl.DateTimeFormat=function(l,o){var inst=new origFmt(l,o);var r=inst.resolvedOptions.bind(inst);inst.resolvedOptions=function(){var x=r();x.timeZone='$safeTz';return x;};return inst;};
                  Date.prototype.getTimezoneOffset=function(){return 0;};
                }catch(e){}
                """.trimIndent()
            )
        }

        // 7. Beacon API & <a ping> & Clipboard write guard & Idle/Window/MIDI/NFC/File warning
        if (settings.blockBeaconApi) {
            sb.append("try{navigator.sendBeacon=function(){return false;};}catch(e){}")
        }
        if (settings.blockPingAttribute) {
            sb.append("document.querySelectorAll('a[ping]').forEach(function(a){a.removeAttribute('ping');});")
        }
        if (settings.restrictClipboardWriteWithoutGesture) {
            sb.append(
                """
                if(navigator.clipboard && navigator.clipboard.writeText && !window.__wbClipWriteGuard){
                  window.__wbClipWriteGuard=true;
                  var origWt=navigator.clipboard.writeText.bind(navigator.clipboard);
                  navigator.clipboard.writeText=function(txt){
                    if(navigator.userActivation && !navigator.userActivation.isActive){
                      return Promise.reject(new DOMException('Penulisan clipboard tanpa interaksi diblokir','NotAllowedError'));
                    }
                    return origWt(txt);
                  };
                }
                """.trimIndent()
            )
        }
        if (settings.blockIdleDetectionApi) {
            sb.append("try{window.IdleDetector=undefined;}catch(e){}")
        }
        if (settings.promptWindowManagementApi) {
            sb.append("try{if(window.getScreenDetails){var ogd=window.getScreenDetails;window.getScreenDetails=function(){return confirm('Izinkan situs membaca tata letak multi-layar?')?ogd():Promise.reject('Denied');};}}catch(e){}")
        }
        if (settings.midiSysExSeparateGate && !windowHostIsLocal(host)) {
            sb.append("try{if(navigator.requestMIDIAccess){var om=navigator.requestMIDIAccess.bind(navigator);navigator.requestMIDIAccess=function(opts){if(opts&&opts.sysex&&!confirm('Izinkan akses MIDI SysEx tingkat lanjut?'))return Promise.reject('Denied');return om(opts);};}}catch(e){}")
        }
        if (settings.nfcRequireConfirmation) {
            sb.append("try{if(window.NDEFReader){var ONfc=window.NDEFReader;window.NDEFReader=function(){if(!confirm('Izinkan situs membaca tag NFC?'))throw new DOMException('NFC ditolak','NotAllowedError');return new ONfc();};}}catch(e){}")
        }
        if (settings.warnLocalFileAccessBanner && host.isBlank()) {
            sb.append(
                """
                if(location.protocol==='file:' && !document.getElementById('__wb_file_warn')){
                  var b=document.createElement('div');b.id='__wb_file_warn';
                  b.style.cssText='position:fixed;top:0;left:0;right:0;z-index:2147483647;background:#B3261E;color:#fff;padding:6px 12px;font:600 12px sans-serif;text-align:center;';
                  b.textContent='Peringatan Privasi: Halaman mengakses protokol file lokal perangkat';
                  (document.body||document.documentElement).appendChild(b);
                }
                """.trimIndent()
            )
        }
        // Container tag marker for runtime inspection
        sb.append("window.__wbDataPrivacyTab='${tabId.replace("'", "")}';")
        sb.append("}catch(err){}})();")
        return sb.toString()
    }

    private fun windowHostIsLocal(host: String): Boolean =
        host.isBlank() || host == "localhost" || host == "127.0.0.1"
}
