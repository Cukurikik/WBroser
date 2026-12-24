package com.example.filesys.data

import android.content.Context
import com.example.filesys.domain.AppIconVariant
import com.example.filesys.domain.CacheLocationMode
import com.example.filesys.domain.CustomExternalAppRule
import com.example.filesys.domain.DomainDownloadRule
import com.example.filesys.domain.ExplorerViewMode
import com.example.filesys.domain.FileSortField
import com.example.filesys.domain.FileSystemSettings
import com.example.filesys.domain.LocalBookmarkEntry
import org.json.JSONArray
import org.json.JSONObject

class FileSystemRepository(context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_filesys_v1", Context.MODE_PRIVATE)

    fun loadSettings(): FileSystemSettings {
        val raw = prefs.getString("settings_json", null) ?: return FileSystemSettings()
        return runCatching {
            val o = JSONObject(raw)
            val rules = mutableListOf<DomainDownloadRule>()
            o.optJSONArray("domainRules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val r = arr.getJSONObject(i)
                    rules.add(
                        DomainDownloadRule(
                            id = r.optString("id"),
                            domain = r.optString("dom"),
                            targetSubfolder = r.optString("sub"),
                            filenameRegexPattern = r.optString("rx"),
                            filenameReplacement = r.optString("rp")
                        )
                    )
                }
            }
            val apps = mutableListOf<CustomExternalAppRule>()
            o.optJSONArray("customApps")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.getJSONObject(i)
                    apps.add(
                        CustomExternalAppRule(
                            id = a.optString("id"),
                            appLabel = a.optString("label"),
                            packageHint = a.optString("pkg"),
                            extensionsCsv = a.optString("ext")
                        )
                    )
                }
            }
            val bms = mutableListOf<LocalBookmarkEntry>()
            o.optJSONArray("localBookmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val b = arr.getJSONObject(i)
                    bms.add(
                        LocalBookmarkEntry(
                            id = b.optString("id"),
                            label = b.optString("label"),
                            path = b.optString("path"),
                            safTreeUri = b.optString("uri").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
            val uploadMap = mutableMapOf<String, String>()
            o.optJSONObject("uploadFolders")?.let { uo ->
                val keys = uo.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    uploadMap[k] = uo.optString(k)
                }
            }
            val def = FileSystemSettings()
            FileSystemSettings(
                explorerViewMode = runCatching { ExplorerViewMode.valueOf(o.optString("viewMode")) }.getOrDefault(def.explorerViewMode),
                sortField = runCatching { FileSortField.valueOf(o.optString("sortField")) }.getOrDefault(def.sortField),
                sortAscending = o.optBoolean("sortAsc", def.sortAscending),
                showHiddenFiles = o.optBoolean("showHidden", def.showHiddenFiles),
                dualPaneEnabled = o.optBoolean("dualPane", def.dualPaneEnabled),
                allowCrossOriginLocalFiles = o.optBoolean("corsLocal", def.allowCrossOriginLocalFiles),
                followSymlinksSafely = o.optBoolean("symlinks", def.followSymlinksSafely),
                watchFolderEnabled = o.optBoolean("watchEn", def.watchFolderEnabled),
                watchFolderPath = o.optString("watchPath", def.watchFolderPath),
                useSystemPrintDialog = o.optBoolean("sysPrint", def.useSystemPrintDialog),
                silentPrintPosMode = o.optBoolean("silentPrint", def.silentPrintPosMode),
                rawDownloadFallback = o.optBoolean("rawDl", def.rawDownloadFallback),
                cacheLocationMode = runCatching { CacheLocationMode.valueOf(o.optString("cacheLoc")) }.getOrDefault(def.cacheLocationMode),
                customProfileDirHint = o.optString("profDir", def.customProfileDirHint),
                readOnlyProfileMode = o.optBoolean("roProf", def.readOnlyProfileMode),
                autoSaveDragImage = o.optBoolean("dragSave", def.autoSaveDragImage),
                executableQuarantineTag = o.optBoolean("quarantine", def.executableQuarantineTag),
                clipboardPreserveRichText = o.optBoolean("richClip", def.clipboardPreserveRichText),
                plainTextPasteDefault = o.optBoolean("plainPaste", def.plainTextPasteDefault),
                lowDiskIoPriority = o.optBoolean("lowIo", def.lowDiskIoPriority),
                autoFlushOnShutdown = o.optBoolean("autoFlush", def.autoFlushOnShutdown),
                portableRelativeMode = o.optBoolean("portable", def.portableRelativeMode),
                systemIdleDetectionAllowed = o.optBoolean("idleDet", def.systemIdleDetectionAllowed),
                batterySaverAutoPowerPlan = o.optBoolean("batPlan", def.batterySaverAutoPowerPlan),
                preventSleepOnlyActiveVideo = o.optBoolean("sleepVid", def.preventSleepOnlyActiveVideo),
                accessibilityBridgeEnabled = o.optBoolean("a11yBridge", def.accessibilityBridgeEnabled),
                separateAppAudioSession = o.optBoolean("sepAudio", def.separateAppAudioSession),
                osDarkModeRealTimeSync = o.optBoolean("darkSync", def.osDarkModeRealTimeSync),
                systemProxySync = o.optBoolean("proxySync", def.systemProxySync),
                rememberUploadFolderPerDomain = o.optBoolean("remUp", def.rememberUploadFolderPerDomain),
                singleInstanceEnforcement = o.optBoolean("singleInst", def.singleInstanceEnforcement),
                selectedIconVariant = runCatching { AppIconVariant.valueOf(o.optString("iconVar")) }.getOrDefault(def.selectedIconVariant),
                profileBadgeLabel = o.optString("profBadge", def.profileBadgeLabel),
                cliLaunchFlags = o.optString("cliFlags", def.cliLaunchFlags),
                domainDownloadRules = if (rules.isEmpty()) def.domainDownloadRules else rules,
                customExternalApps = if (apps.isEmpty()) def.customExternalApps else apps,
                localBookmarks = bms,
                uploadDomainLastFolder = uploadMap
            )
        }.getOrDefault(FileSystemSettings())
    }

    fun saveSettings(s: FileSystemSettings) {
        if (s.readOnlyProfileMode) return
        val o = JSONObject().apply {
            put("viewMode", s.explorerViewMode.name)
            put("sortField", s.sortField.name)
            put("sortAsc", s.sortAscending)
            put("showHidden", s.showHiddenFiles)
            put("dualPane", s.dualPaneEnabled)
            put("corsLocal", s.allowCrossOriginLocalFiles)
            put("symlinks", s.followSymlinksSafely)
            put("watchEn", s.watchFolderEnabled)
            put("watchPath", s.watchFolderPath)
            put("sysPrint", s.useSystemPrintDialog)
            put("silentPrint", s.silentPrintPosMode)
            put("rawDl", s.rawDownloadFallback)
            put("cacheLoc", s.cacheLocationMode.name)
            put("profDir", s.customProfileDirHint)
            put("roProf", s.readOnlyProfileMode)
            put("dragSave", s.autoSaveDragImage)
            put("quarantine", s.executableQuarantineTag)
            put("richClip", s.clipboardPreserveRichText)
            put("plainPaste", s.plainTextPasteDefault)
            put("lowIo", s.lowDiskIoPriority)
            put("autoFlush", s.autoFlushOnShutdown)
            put("portable", s.portableRelativeMode)
            put("idleDet", s.systemIdleDetectionAllowed)
            put("batPlan", s.batterySaverAutoPowerPlan)
            put("sleepVid", s.preventSleepOnlyActiveVideo)
            put("a11yBridge", s.accessibilityBridgeEnabled)
            put("sepAudio", s.separateAppAudioSession)
            put("darkSync", s.osDarkModeRealTimeSync)
            put("proxySync", s.systemProxySync)
            put("remUp", s.rememberUploadFolderPerDomain)
            put("singleInst", s.singleInstanceEnforcement)
            put("iconVar", s.selectedIconVariant.name)
            put("profBadge", s.profileBadgeLabel)
            put("cliFlags", s.cliLaunchFlags)
            put("domainRules", JSONArray().apply {
                s.domainDownloadRules.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("dom", r.domain)
                        put("sub", r.targetSubfolder)
                        put("rx", r.filenameRegexPattern)
                        put("rp", r.filenameReplacement)
                    })
                }
            })
            put("customApps", JSONArray().apply {
                s.customExternalApps.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("label", a.appLabel)
                        put("pkg", a.packageHint)
                        put("ext", a.extensionsCsv)
                    })
                }
            })
            put("localBookmarks", JSONArray().apply {
                s.localBookmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("label", b.label)
                        put("path", b.path)
                        put("uri", b.safTreeUri.orEmpty())
                    })
                }
            })
            put("uploadFolders", JSONObject().apply {
                s.uploadDomainLastFolder.forEach { (k, v) -> put(k, v) }
            })
        }
        prefs.edit().putString("settings_json", o.toString()).apply()
    }
}
