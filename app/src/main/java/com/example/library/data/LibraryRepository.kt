package com.example.library.data

import android.content.Context
import com.example.library.domain.BookmarkFolderNode
import com.example.library.domain.DownloadCategory
import com.example.library.domain.DownloadSettings
import com.example.library.domain.DownloadStatus
import com.example.library.domain.DownloadTask
import com.example.library.domain.HistoryRichSettings
import com.example.library.domain.ImageConvertFormat
import com.example.library.domain.ReadingListItem
import com.example.library.domain.RichBookmark
import com.example.library.domain.RssFeedSource
import com.example.library.domain.SmartBookmarkFolder
import com.example.library.domain.WebCollectionItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LibraryRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_library", Context.MODE_PRIVATE)

    fun loadFolders(): List<BookmarkFolderNode> {
        val raw = prefs.getString("folders", null) ?: return defaultFolders()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BookmarkFolderNode(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    parentId = o.optString("parentId").takeIf { it.isNotBlank() },
                    iconEmoji = o.optString("emoji", "📁"),
                    colorHex = o.optLong("color", 0xFF3B82F6L),
                    sortOrder = o.optInt("sortOrder", i)
                )
            }
        }.getOrDefault(defaultFolders())
    }

    fun saveFolders(list: List<BookmarkFolderNode>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("name", f.name)
                put("parentId", f.parentId.orEmpty())
                put("emoji", f.iconEmoji)
                put("color", f.colorHex)
                put("sortOrder", f.sortOrder)
            })
        }
        prefs.edit().putString("folders", arr.toString()).apply()
    }

    fun loadBookmarks(): List<RichBookmark> {
        val raw = prefs.getString("bookmarks", null) ?: return defaultBookmarks()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tagsArr = o.optJSONArray("tags") ?: JSONArray()
                val tags = (0 until tagsArr.length()).map { tagsArr.optString(it) }.filter { it.isNotBlank() }
                RichBookmark(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    url = o.getString("url"),
                    folderId = o.optString("folderId", "root_general"),
                    tags = tags,
                    notes = o.optString("notes", ""),
                    nickname = o.optString("nickname", ""),
                    fullTextSnippet = o.optString("snippet", ""),
                    faviconSymbol = o.optString("favicon", ""),
                    visitCount = o.optInt("visitCount", 0),
                    isPinnedFavorite = o.optBoolean("pinned", false),
                    isSeparator = o.optBoolean("separator", false),
                    isDeadLink = o.optBoolean("dead", false),
                    isArchivedDead = o.optBoolean("archivedDead", false),
                    isDeletedTrash = o.optBoolean("deleted", false),
                    deletedAt = o.optLong("deletedAt", 0L),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(defaultBookmarks())
    }

    fun saveBookmarks(list: List<RichBookmark>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("url", b.url)
                put("folderId", b.folderId)
                put("tags", JSONArray(b.tags))
                put("notes", b.notes)
                put("nickname", b.nickname)
                put("snippet", b.fullTextSnippet)
                put("favicon", b.faviconSymbol)
                put("visitCount", b.visitCount)
                put("pinned", b.isPinnedFavorite)
                put("separator", b.isSeparator)
                put("dead", b.isDeadLink)
                put("archivedDead", b.isArchivedDead)
                put("deleted", b.isDeletedTrash)
                put("deletedAt", b.deletedAt)
                put("createdAt", b.createdAt)
            })
        }
        val json = arr.toString()
        prefs.edit().putString("bookmarks", json).apply()
        // Auto-backup bookmarks locally (417)
        runCatching {
            File(context.filesDir, "bookmarks_autobackup.json").writeText(json)
        }
    }

    fun loadSmartFolders(): List<SmartBookmarkFolder> = listOf(
        SmartBookmarkFolder("sf_dev", "Pengembangan", "💻", tagFilter = "kode"),
        SmartBookmarkFolder("sf_design", "Desain & UI", "🎨", tagFilter = "desain"),
        SmartBookmarkFolder("sf_wiki", "Wikipedia", "📚", domainFilter = "wikipedia.org"),
        SmartBookmarkFolder("sf_yt", "Video YouTube", "▶️", domainFilter = "youtube.com")
    )

    fun loadReadingList(): List<ReadingListItem> {
        val raw = prefs.getString("reading_list", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val hl = o.optJSONArray("highlights")?.let { a ->
                    (0 until a.length()).map { a.optString(it) }
                }.orEmpty()
                ReadingListItem(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    url = o.getString("url"),
                    offlineText = o.optString("text", ""),
                    estimatedMinutes = o.optInt("minutes", 2),
                    isRead = o.optBoolean("isRead", false),
                    highlights = hl,
                    savedAt = o.optLong("savedAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveReadingList(list: List<ReadingListItem>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("url", r.url)
                put("text", r.offlineText)
                put("minutes", r.estimatedMinutes)
                put("isRead", r.isRead)
                put("highlights", JSONArray(r.highlights))
                put("savedAt", r.savedAt)
            })
        }
        prefs.edit().putString("reading_list", arr.toString()).apply()
    }

    fun loadCollections(): List<WebCollectionItem> {
        val raw = prefs.getString("collections", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WebCollectionItem(
                    id = o.getString("id"),
                    boardName = o.optString("board", "Riset Utama"),
                    title = o.getString("title"),
                    url = o.getString("url"),
                    highlightedQuote = o.optString("quote", ""),
                    note = o.optString("note", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCollections(list: List<WebCollectionItem>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("board", c.boardName)
                put("title", c.title)
                put("url", c.url)
                put("quote", c.highlightedQuote)
                put("note", c.note)
                put("createdAt", c.createdAt)
            })
        }
        prefs.edit().putString("collections", arr.toString()).apply()
    }

    fun loadRssFeeds(): List<RssFeedSource> {
        val raw = prefs.getString("rss_feeds", null) ?: return defaultFeeds()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RssFeedSource(o.getString("id"), o.getString("title"), o.getString("url"))
            }
        }.getOrDefault(defaultFeeds())
    }

    fun saveRssFeeds(list: List<RssFeedSource>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(JSONObject().apply {
                put("id", f.id)
                put("title", f.title)
                put("url", f.feedUrl)
            })
        }
        prefs.edit().putString("rss_feeds", arr.toString()).apply()
    }

    fun loadHistorySettings(): HistoryRichSettings {
        val raw = prefs.getString("history_settings", null) ?: return HistoryRichSettings()
        return runCatching {
            val o = JSONObject(raw)
            val ex = o.optJSONArray("excluded")?.let { a ->
                (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.toSet()
            }.orEmpty()
            HistoryRichSettings(
                retentionDays = o.optInt("retentionDays", 0),
                excludedDomains = ex,
                incognitoProtected = true
            )
        }.getOrDefault(HistoryRichSettings())
    }

    fun saveHistorySettings(s: HistoryRichSettings) {
        prefs.edit().putString(
            "history_settings",
            JSONObject().apply {
                put("retentionDays", s.retentionDays)
                put("excluded", JSONArray(s.excludedDomains.toList()))
            }.toString()
        ).apply()
    }

    fun loadDownloads(): List<DownloadTask> {
        val raw = prefs.getString("downloads", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val fp = o.optString("filePath", "")
                val statusName = o.optString("status", DownloadStatus.PAUSED.name)
                val parsedStatus = runCatching { DownloadStatus.valueOf(statusName) }.getOrDefault(DownloadStatus.PAUSED)
                val effectiveStatus = if (parsedStatus == DownloadStatus.DOWNLOADING) DownloadStatus.PAUSED else parsedStatus
                val missing = effectiveStatus == DownloadStatus.COMPLETED && fp.isNotBlank() && !File(fp).exists()
                DownloadTask(
                    id = o.getString("id"),
                    filename = o.getString("filename"),
                    url = o.getString("url"),
                    sourceDomain = o.optString("domain", ""),
                    category = runCatching { DownloadCategory.valueOf(o.optString("cat")) }.getOrDefault(DownloadCategory.OTHER),
                    status = effectiveStatus,
                    progressPercent = o.optInt("progress", 0),
                    bytesDownloaded = o.optLong("bytes", 0L),
                    totalBytes = o.optLong("total", -1L),
                    sha256Hash = o.optString("sha256", ""),
                    filePath = fp,
                    isIncognitoDownload = o.optBoolean("incog", false),
                    isSafeVerified = o.optBoolean("safe", true),
                    isMissingFile = missing,
                    scheduledStartHour = o.optInt("sched", -1).takeIf { it >= 0 },
                    subtitleUrl = o.optString("sub").takeIf { it.isNotBlank() },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDownloads(list: List<DownloadTask>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(JSONObject().apply {
                put("id", d.id)
                put("filename", d.filename)
                put("url", d.url)
                put("domain", d.sourceDomain)
                put("cat", d.category.name)
                put("status", d.status.name)
                put("progress", d.progressPercent)
                put("bytes", d.bytesDownloaded)
                put("total", d.totalBytes)
                put("sha256", d.sha256Hash)
                put("filePath", d.filePath)
                put("incog", d.isIncognitoDownload)
                put("safe", d.isSafeVerified)
                put("sched", d.scheduledStartHour ?: -1)
                put("sub", d.subtitleUrl.orEmpty())
                put("createdAt", d.createdAt)
            })
        }
        prefs.edit().putString("downloads", arr.toString()).apply()
    }

    fun loadDownloadSettings(): DownloadSettings {
        val raw = prefs.getString("dl_settings", null) ?: return DownloadSettings()
        return runCatching {
            val o = JSONObject(raw)
            val def = DownloadSettings()
            DownloadSettings(
                multiThreadedConnections = o.optInt("threads", def.multiThreadedConnections),
                maxConcurrentDownloads = o.optInt("concurrent", def.maxConcurrentDownloads),
                perDownloadSpeedLimitKbps = o.optInt("speedLimit", def.perDownloadSpeedLimitKbps),
                autoCategorize = o.optBoolean("autoCat", def.autoCategorize),
                askWhereToSave = o.optBoolean("askSave", def.askWhereToSave),
                autoVerifyChecksum = o.optBoolean("checksum", def.autoVerifyChecksum),
                autoRetryFailed = o.optBoolean("retry", def.autoRetryFailed),
                autoCleanCompleted = o.optBoolean("autoClean", def.autoCleanCompleted),
                completionSoundEnabled = o.optBoolean("sound", def.completionSoundEnabled),
                preventSleepDuringDownload = o.optBoolean("wake", def.preventSleepDuringDownload),
                autoRenameDuplicates = o.optBoolean("rename", def.autoRenameDuplicates),
                saveImageFormat = runCatching { ImageConvertFormat.valueOf(o.optString("imgFmt")) }.getOrDefault(def.saveImageFormat),
                filenameTemplate = o.optString("tpl", def.filenameTemplate),
                hideIncognitoDownloads = o.optBoolean("hideIncog", def.hideIncognitoDownloads),
                cloudSyncTarget = o.optString("cloud", def.cloudSyncTarget)
            )
        }.getOrDefault(DownloadSettings())
    }

    fun saveDownloadSettings(s: DownloadSettings) {
        prefs.edit().putString(
            "dl_settings",
            JSONObject().apply {
                put("threads", s.multiThreadedConnections)
                put("concurrent", s.maxConcurrentDownloads)
                put("speedLimit", s.perDownloadSpeedLimitKbps)
                put("autoCat", s.autoCategorize)
                put("askSave", s.askWhereToSave)
                put("checksum", s.autoVerifyChecksum)
                put("retry", s.autoRetryFailed)
                put("autoClean", s.autoCleanCompleted)
                put("sound", s.completionSoundEnabled)
                put("wake", s.preventSleepDuringDownload)
                put("rename", s.autoRenameDuplicates)
                put("imgFmt", s.saveImageFormat.name)
                put("tpl", s.filenameTemplate)
                put("hideIncog", s.hideIncognitoDownloads)
                put("cloud", s.cloudSyncTarget)
            }.toString()
        ).apply()
    }

    private fun defaultFolders(): List<BookmarkFolderNode> = listOf(
        BookmarkFolderNode("root_general", "Umum", null, "📁", 0xFF3B82F6L, 0),
        BookmarkFolderNode("root_dev", "Pengembangan", "root_general", "💻", 0xFF10B981L, 1),
        BookmarkFolderNode("root_ref", "Referensi", "root_general", "📚", 0xFF8B5CF6L, 2)
    )

    private fun defaultBookmarks(): List<RichBookmark> = listOf(
        RichBookmark(
            title = "GitHub",
            url = "https://github.com",
            folderId = "root_dev",
            tags = listOf("kode", "git"),
            notes = "Repositori kode sumber dan kolaborasi",
            nickname = "gh",
            visitCount = 12,
            isPinnedFavorite = true
        ),
        RichBookmark(
            title = "MDN Web Docs",
            url = "https://developer.mozilla.org",
            folderId = "root_dev",
            tags = listOf("kode", "desain"),
            notes = "Referensi resmi HTML, CSS, JavaScript",
            nickname = "mdn",
            visitCount = 8,
            isPinnedFavorite = true
        ),
        RichBookmark(
            title = "Wikipedia Indonesia",
            url = "https://id.wikipedia.org",
            folderId = "root_ref",
            tags = listOf("referensi", "artikel"),
            notes = "Ensiklopedia bebas",
            nickname = "wiki",
            visitCount = 15,
            isPinnedFavorite = true
        )
    )

    private fun defaultFeeds(): List<RssFeedSource> = listOf(
        RssFeedSource("rss_hn", "Hacker News", "https://hnrss.org/frontpage"),
        RssFeedSource("rss_android", "Android Developers Blog", "https://android-developers.googleblog.com/feeds/posts/default")
    )
}
