package com.example.downloadpro.data

import android.content.Context
import com.example.downloadpro.domain.ConflictPolicy
import com.example.downloadpro.domain.DownloadDomainRule
import com.example.downloadpro.domain.DownloadLogEntry
import com.example.downloadpro.domain.DownloadPriority
import com.example.downloadpro.domain.DownloadProItem
import com.example.downloadpro.domain.DownloadProSettings
import com.example.downloadpro.domain.ImageSaveFormat
import com.example.downloadpro.domain.PostDownloadAction
import com.example.downloadpro.domain.TaskStatusPro
import org.json.JSONArray
import org.json.JSONObject

class DownloadProRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_download_pro", Context.MODE_PRIVATE)

    fun loadSettings(): DownloadProSettings {
        val raw = prefs.getString("settings", null) ?: return DownloadProSettings()
        return runCatching {
            val o = JSONObject(raw)
            DownloadProSettings(
                maxSegments = o.optInt("maxSeg", 8).coerceIn(1, 32),
                dynamicSegmentSplitting = o.optBoolean("dynSplit", true),
                perHostConnectionLimit = o.optInt("perHost", 4).coerceIn(1, 16),
                bandwidthScheduleEnabled = o.optBoolean("bwSched", false),
                dayBandwidthCapKbps = o.optInt("dayCap", 1024),
                nightUnlimitedStartHour = o.optInt("nightHour", 23).coerceIn(0, 23),
                postDownloadAction = PostDownloadAction.entries.firstOrNull { it.name == o.optString("postAct") } ?: PostDownloadAction.NONE,
                autoCheckSidecarChecksum = o.optBoolean("sidecar", true),
                pgpVerificationEnabled = o.optBoolean("pgp", false),
                preAllocateDiskSpace = o.optBoolean("preAlloc", false),
                sparseFileWriting = o.optBoolean("sparse", true),
                usePartExtensionGuard = o.optBoolean("partGuard", true),
                atomicRenameOnComplete = o.optBoolean("atomic", true),
                preserveLastModified = o.optBoolean("lastMod", true),
                sanitizeFilenames = o.optBoolean("sanitize", true),
                maxFilenameLength = o.optInt("maxFn", 120).coerceIn(32, 240),
                autoFolderByDate = o.optBoolean("dirDate", false),
                autoFolderByMime = o.optBoolean("dirMime", true),
                detectDuplicateByEtagOrSize = o.optBoolean("dupDetect", true),
                smartSkipExisting = o.optBoolean("smartSkip", true),
                conflictPolicy = ConflictPolicy.entries.firstOrNull { it.name == o.optString("conflict") } ?: ConflictPolicy.RENAME,
                autoPauseOnMeteredMb = o.optInt("meteredMb", 50),
                autoPauseLowBatteryPercent = o.optInt("lowBat", 15),
                autoResumeOnReconnect = o.optBoolean("autoRes", true),
                silentDownloadMode = o.optBoolean("silent", false),
                floatingDropzoneEnabled = o.optBoolean("dropzone", false),
                miniFaviconProgress = o.optBoolean("favProg", true),
                autoDeleteInstallers30Days = o.optBoolean("delInst", false),
                warnAutoDownloadArchives = o.optBoolean("warnArch", true),
                ramWriteBufferMb = o.optInt("ramBuf", 4).coerceIn(1, 32),
                stallTimeoutSeconds = o.optInt("stallSec", 30).coerceIn(5, 180),
                dualStackIpv4Fallback = o.optBoolean("ipv4Fb", true),
                tlsSessionResume = o.optBoolean("tlsRes", true),
                lowMemoryStreamingMode = o.optBoolean("lowMem", true),
                saveRawResponseHeaders = o.optBoolean("rawHdr", false),
                defaultProxyOverride = o.optString("proxy", ""),
                bypassVpnDomains = o.optString("bypassVpn", ""),
                smbSharePath = o.optString("smbPath", ""),
                externalManagerScheme = o.optString("extMgr", ""),
                aria2RpcUrl = o.optString("aria2Url", "http://127.0.0.1:6800/jsonrpc"),
                aria2RpcSecret = o.optString("aria2Sec", ""),
                btDhtPexEnabled = o.optBoolean("btDht", true),
                btEncryptionEnforced = o.optBoolean("btEnc", true),
                btLocalPeerDiscovery = o.optBoolean("btLpd", true),
                btDefaultSeedRatio = o.optDouble("btRatio", 1.0).toFloat(),
                imageSaveFormat = ImageSaveFormat.entries.firstOrNull { it.name == o.optString("imgFmt") } ?: ImageSaveFormat.PNG,
                jpegQualityPercent = o.optInt("jpgQ", 90).coerceIn(1, 100),
                stripColorProfile = o.optBoolean("stripIcc", false),
                batchMinImageWidth = o.optInt("minW", 800),
                batchMinImageHeight = o.optInt("minH", 600),
                batchZeroPadDigits = o.optInt("padD", 3).coerceIn(1, 6),
                batchDelayMs = o.optInt("delayMs", 500).coerceIn(0, 5000),
                respectRobotsTxt = o.optBoolean("robots", true),
                toastAutoHideSeconds = o.optInt("toastSec", 4).coerceIn(1, 15),
                soundAlertEnabled = o.optBoolean("sound", false),
                customSoundPath = o.optString("soundPath", ""),
                totalAllTimeBytes = o.optLong("allTimeBytes", 0L)
            )
        }.getOrDefault(DownloadProSettings())
    }

    fun saveSettings(s: DownloadProSettings) {
        val o = JSONObject().apply {
            put("maxSeg", s.maxSegments); put("dynSplit", s.dynamicSegmentSplitting); put("perHost", s.perHostConnectionLimit)
            put("bwSched", s.bandwidthScheduleEnabled); put("dayCap", s.dayBandwidthCapKbps); put("nightHour", s.nightUnlimitedStartHour)
            put("postAct", s.postDownloadAction.name); put("sidecar", s.autoCheckSidecarChecksum); put("pgp", s.pgpVerificationEnabled)
            put("preAlloc", s.preAllocateDiskSpace); put("sparse", s.sparseFileWriting); put("partGuard", s.usePartExtensionGuard)
            put("atomic", s.atomicRenameOnComplete); put("lastMod", s.preserveLastModified); put("sanitize", s.sanitizeFilenames)
            put("maxFn", s.maxFilenameLength); put("dirDate", s.autoFolderByDate); put("dirMime", s.autoFolderByMime)
            put("dupDetect", s.detectDuplicateByEtagOrSize); put("smartSkip", s.smartSkipExisting); put("conflict", s.conflictPolicy.name)
            put("meteredMb", s.autoPauseOnMeteredMb); put("lowBat", s.autoPauseLowBatteryPercent); put("autoRes", s.autoResumeOnReconnect)
            put("silent", s.silentDownloadMode); put("dropzone", s.floatingDropzoneEnabled); put("favProg", s.miniFaviconProgress)
            put("delInst", s.autoDeleteInstallers30Days); put("warnArch", s.warnAutoDownloadArchives); put("ramBuf", s.ramWriteBufferMb)
            put("stallSec", s.stallTimeoutSeconds); put("ipv4Fb", s.dualStackIpv4Fallback); put("tlsRes", s.tlsSessionResume)
            put("lowMem", s.lowMemoryStreamingMode); put("rawHdr", s.saveRawResponseHeaders); put("proxy", s.defaultProxyOverride)
            put("bypassVpn", s.bypassVpnDomains); put("smbPath", s.smbSharePath); put("extMgr", s.externalManagerScheme)
            put("aria2Url", s.aria2RpcUrl); put("aria2Sec", s.aria2RpcSecret); put("btDht", s.btDhtPexEnabled)
            put("btEnc", s.btEncryptionEnforced); put("btLpd", s.btLocalPeerDiscovery); put("btRatio", s.btDefaultSeedRatio.toDouble())
            put("imgFmt", s.imageSaveFormat.name); put("jpgQ", s.jpegQualityPercent); put("stripIcc", s.stripColorProfile)
            put("minW", s.batchMinImageWidth); put("minH", s.batchMinImageHeight); put("padD", s.batchZeroPadDigits)
            put("delayMs", s.batchDelayMs); put("robots", s.respectRobotsTxt); put("toastSec", s.toastAutoHideSeconds)
            put("sound", s.soundAlertEnabled); put("soundPath", s.customSoundPath); put("allTimeBytes", s.totalAllTimeBytes)
        }
        prefs.edit().putString("settings", o.toString()).apply()
    }

    fun loadItems(): List<DownloadProItem> {
        val raw = prefs.getString("items", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DownloadProItem(
                    id = o.optString("id"),
                    url = o.optString("url"),
                    filename = o.optString("filename"),
                    sourceDomain = o.optString("domain"),
                    mimeType = o.optString("mime", "application/octet-stream"),
                    saveSubfolder = o.optString("subfolder", "Downloads"),
                    localPath = o.optString("path"),
                    priority = DownloadPriority.entries.firstOrNull { it.name == o.optString("prio") } ?: DownloadPriority.NORMAL,
                    status = TaskStatusPro.entries.firstOrNull { it.name == o.optString("status") } ?: TaskStatusPro.PAUSED,
                    bytesDownloaded = o.optLong("dl"),
                    totalBytes = o.optLong("total", -1L),
                    etag = o.optString("etag"),
                    sha256 = o.optString("sha256"),
                    expectedChecksum = o.optString("expCk"),
                    rawHeaders = o.optString("rawHdr"),
                    pinned = o.optBoolean("pinned", false),
                    notes = o.optString("notes"),
                    tags = o.optString("tags"),
                    createdAtMs = o.optLong("created"),
                    completedAtMs = o.optLong("completed"),
                    errorMessage = o.optString("err")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveItems(list: List<DownloadProItem>) {
        val arr = JSONArray()
        list.take(150).forEach { itItem ->
            arr.put(JSONObject().apply {
                put("id", itItem.id); put("url", itItem.url); put("filename", itItem.filename)
                put("domain", itItem.sourceDomain); put("mime", itItem.mimeType); put("subfolder", itItem.saveSubfolder)
                put("path", itItem.localPath); put("prio", itItem.priority.name); put("status", itItem.status.name)
                put("dl", itItem.bytesDownloaded); put("total", itItem.totalBytes); put("etag", itItem.etag)
                put("sha256", itItem.sha256); put("expCk", itItem.expectedChecksum); put("rawHdr", itItem.rawHeaders)
                put("pinned", itItem.pinned); put("notes", itItem.notes); put("tags", itItem.tags)
                put("created", itItem.createdAtMs); put("completed", itItem.completedAtMs); put("err", itItem.errorMessage)
            })
        }
        prefs.edit().putString("items", arr.toString()).apply()
    }

    fun loadDomainRules(): List<DownloadDomainRule> {
        val raw = prefs.getString("domain_rules", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DownloadDomainRule(o.optString("id"), o.optString("domain"), o.optString("sub"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveDomainRules(list: List<DownloadDomainRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply { put("id", r.id); put("domain", r.domainPattern); put("sub", r.subfolder) })
        }
        prefs.edit().putString("domain_rules", arr.toString()).apply()
    }

    fun loadLogs(): List<DownloadLogEntry> {
        val raw = prefs.getString("logs", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DownloadLogEntry(o.optString("id"), o.optLong("ts"), o.optString("itemId"), o.optString("fn"), o.optString("lvl"), o.optString("msg"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveLogs(list: List<DownloadLogEntry>) {
        val arr = JSONArray()
        list.take(150).forEach { l ->
            arr.put(JSONObject().apply {
                put("id", l.id); put("ts", l.timestampMs); put("itemId", l.itemId)
                put("fn", l.filename); put("lvl", l.level); put("msg", l.message)
            })
        }
        prefs.edit().putString("logs", arr.toString()).apply()
    }
}
