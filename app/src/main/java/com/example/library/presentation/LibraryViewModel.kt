package com.example.library.presentation

import android.app.Application
import android.media.RingtoneManager
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HistoryEntry
import com.example.data.TabItem
import com.example.library.data.LibraryRepository
import com.example.library.domain.BookmarkFolderNode
import com.example.library.domain.BookmarkSortMode
import com.example.library.domain.DetectedPageMedia
import com.example.library.domain.DownloadCategory
import com.example.library.domain.DownloadSettings
import com.example.library.domain.DownloadStatus
import com.example.library.domain.DownloadTask
import com.example.library.domain.HistoryRichSettings
import com.example.library.domain.HistoryTimeRange
import com.example.library.domain.HistoryViewMode
import com.example.library.domain.LibraryEngine
import com.example.library.domain.ReadingFilter
import com.example.library.domain.ReadingListItem
import com.example.library.domain.RichBookmark
import com.example.library.domain.RssArticleItem
import com.example.library.domain.RssFeedSource
import com.example.library.domain.SmartBookmarkFolder
import com.example.library.domain.WebCollectionItem
import com.example.util.SmartOmniboxEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class LibraryUiState(
    val folders: List<BookmarkFolderNode> = emptyList(),
    val activeFolderId: String = "root_general",
    val bookmarks: List<RichBookmark> = emptyList(),
    val smartFolders: List<SmartBookmarkFolder> = emptyList(),
    val sortMode: BookmarkSortMode = BookmarkSortMode.DATE_ADDED,
    val visualBookmarkGrid: Boolean = true,
    val showBookmarkTrash: Boolean = false,
    val duplicateClusters: List<List<RichBookmark>> = emptyList(),
    val isCheckingDeadLinks: Boolean = false,
    val readingList: List<ReadingListItem> = emptyList(),
    val readingFilter: ReadingFilter = ReadingFilter.ALL,
    val isSpeakingReadingItemId: String? = null,
    val collections: List<WebCollectionItem> = emptyList(),
    val rssFeeds: List<RssFeedSource> = emptyList(),
    val rssArticles: List<RssArticleItem> = emptyList(),
    val isLoadingRss: Boolean = false,
    val historySettings: HistoryRichSettings = HistoryRichSettings(),
    val historyViewMode: HistoryViewMode = HistoryViewMode.TIMELINE,
    val downloads: List<DownloadTask> = emptyList(),
    val downloadSettings: DownloadSettings = DownloadSettings(),
    val selectedDownloadIds: Set<String> = emptySet(),
    val speedGraphSamples: List<Long> = List(20) { 0L },
    val zipPreviewTitle: String? = null,
    val zipPreviewEntries: List<String> = emptyList(),
    val detectedMedia: List<DetectedPageMedia> = emptyList(),
    val showQuickBookmarkEditor: Boolean = false,
    val showBatchGrabberDialog: Boolean = false,
    val notice: String? = null
) {
    val activeDownloadsCount: Int
        get() = downloads.count { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
}

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = LibraryRepository(application)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _state = MutableStateFlow(
        LibraryUiState(
            folders = repo.loadFolders(),
            bookmarks = repo.loadBookmarks(),
            smartFolders = repo.loadSmartFolders(),
            readingList = repo.loadReadingList(),
            collections = repo.loadCollections(),
            rssFeeds = repo.loadRssFeeds(),
            historySettings = repo.loadHistorySettings(),
            downloads = repo.loadDownloads(),
            downloadSettings = repo.loadDownloadSettings()
        )
    )
    val state: StateFlow<LibraryUiState> = _state.asStateFlow()

    init {
        tts = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("id", "ID")
                ttsReady = true
            }
        }
    }

    // ---- Bookmarks (401–411, 416–425, 483–496) ----

    fun selectFolder(folderId: String) {
        _state.update { it.copy(activeFolderId = folderId, showBookmarkTrash = false) }
    }

    fun createFolder(name: String, parentId: String?, emoji: String = "📁") {
        val clean = name.trim().ifBlank { "Folder Baru" }
        val node = BookmarkFolderNode(name = clean, parentId = parentId, iconEmoji = emoji)
        val next = _state.value.folders + node
        repo.saveFolders(next)
        _state.update { it.copy(folders = next, activeFolderId = node.id) }
        showNotice("Folder \"$clean\" dibuat")
    }

    fun setSortMode(mode: BookmarkSortMode) {
        _state.update { it.copy(sortMode = mode) }
    }

    fun toggleVisualBookmarkGrid() {
        _state.update { it.copy(visualBookmarkGrid = !it.visualBookmarkGrid) }
    }

    fun toggleShowBookmarkTrash() {
        _state.update { it.copy(showBookmarkTrash = !it.showBookmarkTrash) }
    }

    fun saveOrUpdateBookmark(
        title: String,
        url: String,
        folderId: String,
        tagsRaw: String,
        notes: String,
        nickname: String,
        snippet: String = "",
        faviconSymbol: String = ""
    ) {
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val existing = _state.value.bookmarks.firstOrNull { it.url == url && !it.isDeletedTrash }
        val updatedItem = if (existing != null) {
            existing.copy(
                title = title.ifBlank { existing.title },
                folderId = folderId,
                tags = tags,
                notes = notes,
                nickname = nickname.trim().lowercase(),
                fullTextSnippet = snippet.ifBlank { existing.fullTextSnippet },
                faviconSymbol = faviconSymbol.ifBlank { existing.faviconSymbol }
            )
        } else {
            RichBookmark(
                title = title.ifBlank { SmartOmniboxEngine.extractHost(url) },
                url = url,
                folderId = folderId,
                tags = tags,
                notes = notes,
                nickname = nickname.trim().lowercase(),
                fullTextSnippet = snippet,
                faviconSymbol = faviconSymbol
            )
        }
        val next = if (existing != null) {
            _state.value.bookmarks.map { if (it.id == existing.id) updatedItem else it }
        } else {
            listOf(updatedItem) + _state.value.bookmarks
        }
        repo.saveBookmarks(next)
        _state.update { it.copy(bookmarks = next, showQuickBookmarkEditor = false) }
        showNotice("Bookmark disimpan")
    }

    fun addSeparator(folderId: String) {
        val sep = RichBookmark(title = "Pemisah", url = "wbroser://separator/${UUID.randomUUID()}", folderId = folderId, isSeparator = true)
        val next = _state.value.bookmarks + sep
        repo.saveBookmarks(next)
        _state.update { it.copy(bookmarks = next) }
    }

    fun moveBookmarkToTrash(id: String) {
        val next = _state.value.bookmarks.map {
            if (it.id == id) it.copy(isDeletedTrash = true, deletedAt = System.currentTimeMillis()) else it
        }
        repo.saveBookmarks(next)
        _state.update { it.copy(bookmarks = next, showQuickBookmarkEditor = false) }
        showNotice("Dipindah ke sampah bookmark")
    }

    fun deleteBookmarkByUrlInstant(url: String) {
        val target = _state.value.bookmarks.firstOrNull { it.url == url && !it.isDeletedTrash } ?: return
        moveBookmarkToTrash(target.id)
    }

    fun restoreBookmarkFromTrash(id: String) {
        val next = _state.value.bookmarks.map {
            if (it.id == id) it.copy(isDeletedTrash = false) else it
        }
        repo.saveBookmarks(next)
        _state.update { it.copy(bookmarks = next) }
        showNotice("Bookmark dipulihkan")
    }

    fun bookmarkAllOpenTabs(tabs: List<TabItem>) {
        val valid = tabs.filter { !it.isIncognito && it.url.startsWith("http") }
        if (valid.isEmpty()) {
            showToastLike("Tidak ada tab web terbuka")
            return
        }
        val folder = BookmarkFolderNode(name = "Sesi ${valid.size} Tab", parentId = "root_general", iconEmoji = "🗂️")
        val nextFolders = _state.value.folders + folder
        val newBookmarks = valid.map { t ->
            RichBookmark(title = t.displayTitle, url = t.url, folderId = folder.id)
        }
        val nextBookmarks = newBookmarks + _state.value.bookmarks
        repo.saveFolders(nextFolders)
        repo.saveBookmarks(nextBookmarks)
        _state.update { it.copy(folders = nextFolders, bookmarks = nextBookmarks, activeFolderId = folder.id) }
        showNotice("${valid.size} tab disimpan ke folder \"${folder.name}\"")
    }

    fun scanDuplicates() {
        val dupes = LibraryEngine.findDuplicates(_state.value.bookmarks)
        _state.update { it.copy(duplicateClusters = dupes) }
        showNotice(if (dupes.isEmpty()) "Tidak ditemukan bookmark duplikat" else "${dupes.size} kelompok duplikat ditemukan")
    }

    fun deduplicateAll() {
        val seen = mutableSetOf<String>()
        val kept = _state.value.bookmarks.filter { b ->
            if (b.isDeletedTrash || b.isSeparator) true
            else seen.add(b.url.trim().trimEnd('/').lowercase())
        }
        val removed = _state.value.bookmarks.size - kept.size
        repo.saveBookmarks(kept)
        _state.update { it.copy(bookmarks = kept, duplicateClusters = emptyList()) }
        showNotice("$removed bookmark duplikat dibersihkan")
    }

    fun checkBrokenBookmarks() {
        if (_state.value.isCheckingDeadLinks) return
        _state.update { it.copy(isCheckingDeadLinks = true) }
        viewModelScope.launch {
            val current = _state.value.bookmarks
            val updated = withContext(Dispatchers.IO) {
                current.map { b ->
                    if (b.isDeletedTrash || b.isSeparator || !b.url.startsWith("http")) b
                    else {
                        val alive = LibraryEngine.checkUrlAliveBlocking(b.url)
                        b.copy(isDeadLink = !alive)
                    }
                }
            }
            repo.saveBookmarks(updated)
            val deadCount = updated.count { it.isDeadLink && !it.isDeletedTrash }
            _state.update { it.copy(bookmarks = updated, isCheckingDeadLinks = false) }
            showNotice("Pemeriksaan selesai: $deadCount tautan tidak merespons")
        }
    }

    fun archiveDeadBookmarks() {
        val folderId = "archive_dead"
        val folders = if (_state.value.folders.none { it.id == folderId }) {
            _state.value.folders + BookmarkFolderNode(folderId, "Arsip Tautan Mati", "root_general", "🗄️")
        } else _state.value.folders
        val next = _state.value.bookmarks.map { b ->
            if (b.isDeadLink) b.copy(folderId = folderId, isArchivedDead = true) else b
        }
        repo.saveFolders(folders)
        repo.saveBookmarks(next)
        _state.update { it.copy(folders = folders, bookmarks = next) }
        showNotice("Tautan mati dipindahkan ke Arsip")
    }

    fun recordBookmarkVisit(url: String) {
        val next = _state.value.bookmarks.map { b ->
            if (b.url == url) b.copy(visitCount = b.visitCount + 1) else b
        }
        repo.saveBookmarks(next)
        _state.update { it.copy(bookmarks = next) }
    }

    fun resolveNicknameUrl(keyword: String): String? {
        val k = keyword.trim().lowercase()
        if (k.isBlank()) return null
        return _state.value.bookmarks.firstOrNull { !it.isDeletedTrash && it.nickname == k }?.url
    }

    fun exportBookmarksHtml(): String = LibraryEngine.exportBookmarksHtml(_state.value.bookmarks)

    fun importBookmarksRaw(raw: String): Int {
        val imported = LibraryEngine.importBookmarksHtmlOrJson(raw)
        if (imported.isEmpty()) return 0
        val next = imported + _state.value.bookmarks
        repo.saveBookmarks(next)
        _state.update { it.copy(bookmarks = next) }
        showNotice("${imported.size} bookmark berhasil diimpor")
        return imported.size
    }

    // ---- Reading List, Audio Sync (TTS), Collections & RSS/OPML (412–419, 497–498) ----

    fun setReadingFilter(filter: ReadingFilter) {
        _state.update { it.copy(readingFilter = filter) }
    }

    fun addToReadingList(title: String, url: String, extractedText: String) {
        val words = extractedText.split(Regex("\\s+")).size
        val mins = (words / 180).coerceAtLeast(1)
        val item = ReadingListItem(
            title = title.ifBlank { SmartOmniboxEngine.extractHost(url) },
            url = url,
            offlineText = extractedText.take(12_000),
            estimatedMinutes = mins
        )
        val next = listOf(item) + _state.value.readingList.filterNot { it.url == url }
        repo.saveReadingList(next)
        _state.update { it.copy(readingList = next) }
        showNotice("Disimpan untuk dibaca offline (~$mins mnt)")
    }

    fun toggleReadingDone(id: String) {
        val next = _state.value.readingList.map { if (it.id == id) it.copy(isRead = !it.isRead) else it }
        repo.saveReadingList(next)
        _state.update { it.copy(readingList = next) }
    }

    fun addReadingHighlight(id: String, quote: String) {
        if (quote.isBlank()) return
        val next = _state.value.readingList.map {
            if (it.id == id) it.copy(highlights = it.highlights + quote.trim()) else it
        }
        repo.saveReadingList(next)
        _state.update { it.copy(readingList = next) }
        showNotice("Sorotan disimpan ke artikel")
    }

    fun deleteReadingItem(id: String) {
        val next = _state.value.readingList.filterNot { it.id == id }
        repo.saveReadingList(next)
        _state.update { it.copy(readingList = next) }
    }

    fun toggleSpeakReadingItem(item: ReadingListItem) {
        if (_state.value.isSpeakingReadingItemId == item.id) {
            tts?.stop()
            _state.update { it.copy(isSpeakingReadingItemId = null) }
            return
        }
        if (!ttsReady) {
            showNotice("Mesin suara TTS sedang disiapkan")
            return
        }
        val speech = "${item.title}. ${item.offlineText.ifBlank { "Artikel tersimpan untuk dibaca dari ${item.url}" }}".take(3500)
        tts?.speak(speech, TextToSpeech.QUEUE_FLUSH, null, item.id)
        _state.update { it.copy(isSpeakingReadingItemId = item.id) }
    }

    fun addToCollection(boardName: String, title: String, url: String, quote: String, note: String) {
        val item = WebCollectionItem(
            boardName = boardName.ifBlank { "Papan Riset" },
            title = title,
            url = url,
            highlightedQuote = quote,
            note = note
        )
        val next = listOf(item) + _state.value.collections
        repo.saveCollections(next)
        _state.update { it.copy(collections = next) }
        showNotice("Ditambahkan ke Koleksi \"${item.boardName}\"")
    }

    fun deleteCollectionItem(id: String) {
        val next = _state.value.collections.filterNot { it.id == id }
        repo.saveCollections(next)
        _state.update { it.copy(collections = next) }
    }

    fun refreshRssFeeds() {
        if (_state.value.isLoadingRss) return
        _state.update { it.copy(isLoadingRss = true) }
        viewModelScope.launch {
            val feeds = _state.value.rssFeeds
            val all = withContext(Dispatchers.IO) {
                feeds.flatMap { LibraryEngine.fetchAndParseFeedBlocking(it) }
            }
            _state.update { it.copy(rssArticles = all, isLoadingRss = false) }
            showNotice("${all.size} artikel RSS/Atom dimuat")
        }
    }

    fun addRssFeed(title: String, feedUrl: String) {
        val cleanUrl = if (feedUrl.startsWith("http")) feedUrl.trim() else "https://${feedUrl.trim()}"
        val f = RssFeedSource(title = title.ifBlank { SmartOmniboxEngine.extractHost(cleanUrl) }, feedUrl = cleanUrl)
        val next = _state.value.rssFeeds + f
        repo.saveRssFeeds(next)
        _state.update { it.copy(rssFeeds = next) }
        refreshRssFeeds()
    }

    fun exportOpml(): String = LibraryEngine.exportOpml(_state.value.rssFeeds)

    fun importOpml(raw: String) {
        val parsed = LibraryEngine.importOpml(raw)
        if (parsed.isEmpty()) return
        val next = (_state.value.rssFeeds + parsed).distinctBy { it.feedUrl }
        repo.saveRssFeeds(next)
        _state.update { it.copy(rssFeeds = next) }
        refreshRssFeeds()
    }

    // ---- History Analytics & Exclusion (426–440, 487) ----

    fun setHistoryViewMode(mode: HistoryViewMode) {
        _state.update { it.copy(historyViewMode = mode) }
    }

    fun updateHistorySettings(transform: (HistoryRichSettings) -> HistoryRichSettings) {
        val next = transform(_state.value.historySettings)
        repo.saveHistorySettings(next)
        _state.update { it.copy(historySettings = next) }
    }

    fun toggleHistoryExcludedDomain(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        updateHistorySettings { s ->
            val next = if (clean in s.excludedDomains) s.excludedDomains - clean else s.excludedDomains + clean
            s.copy(excludedDomains = next)
        }
    }

    fun isHostExcludedFromHistory(url: String): Boolean {
        val host = SmartOmniboxEngine.extractHost(url)
        return host.isNotBlank() && _state.value.historySettings.excludedDomains.any {
            host == it || host.endsWith(".$it")
        }
    }

    fun exportHistoryCsv(entries: List<HistoryEntry>): String = LibraryEngine.exportHistoryCsv(entries)

    // ---- Download Manager (441–500) ----

    fun updateDownloadSettings(transform: (DownloadSettings) -> DownloadSettings) {
        val next = transform(_state.value.downloadSettings)
        repo.saveDownloadSettings(next)
        _state.update { it.copy(downloadSettings = next) }
    }

    fun enqueueDownload(
        url: String,
        rawFilename: String,
        mimeType: String? = null,
        isIncognito: Boolean = false,
        scheduledHour: Int? = null
    ) {
        val domain = SmartOmniboxEngine.extractHost(url)
        val settings = _state.value.downloadSettings
        if (domain in settings.blacklistDomains) {
            showNotice("Unduhan otomatis dari $domain diblokir (Blacklist)")
            return
        }

        val fixedExtName = LibraryEngine.fixMissingExtension(rawFilename, mimeType)
        val templated = LibraryEngine.applyFilenameTemplate(settings.filenameTemplate, fixedExtName, domain)
        val category = LibraryEngine.categorizeFilename(templated)
        val dir = LibraryEngine.getDownloadDirectory(getApplication(), category, settings.autoCategorize)
        val outFile = LibraryEngine.ensureUniqueFile(dir, templated, settings.autoRenameDuplicates)

        val freeMb = LibraryEngine.getAvailableStorageMb(getApplication())
        if (freeMb < 20) {
            showNotice("Peringatan ruang penyimpanan rendah (${freeMb} MB tersisa)")
        }

        val isDupWarning = _state.value.downloads.any { it.url == url && it.status == DownloadStatus.COMPLETED }
        if (isDupWarning) {
            showNotice("File ini sudah pernah diunduh sebelumnya — otomatis diganti nama")
        }

        val task = DownloadTask(
            filename = outFile.name,
            url = url,
            sourceDomain = domain,
            category = category,
            status = if (scheduledHour != null) DownloadStatus.SCHEDULED else DownloadStatus.QUEUED,
            filePath = outFile.absolutePath,
            isIncognitoDownload = isIncognito,
            scheduledStartHour = scheduledHour
        )
        val next = listOf(task) + _state.value.downloads
        repo.saveDownloads(next)
        _state.update { it.copy(downloads = next) }
        if (scheduledHour == null) {
            startDownloadTask(task.id)
        } else {
            showNotice("Unduhan dijadwalkan untuk pukul ${scheduledHour}:00")
        }
    }

    fun startDownloadTask(taskId: String) {
        val task = _state.value.downloads.firstOrNull { it.id == taskId } ?: return
        activeJobs[taskId]?.cancel()
        val job = viewModelScope.launch(Dispatchers.IO) {
            runResumableDownload(task)
        }
        activeJobs[taskId] = job
    }

    fun pauseDownload(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        updateTask(taskId) { it.copy(status = DownloadStatus.PAUSED, speedBytesPerSec = 0L, isLockedIntegrity = false) }
    }

    fun resumeDownload(taskId: String) {
        startDownloadTask(taskId)
    }

    fun refreshDownloadLink(taskId: String, newUrl: String) {
        updateTask(taskId) { it.copy(url = newUrl.trim(), status = DownloadStatus.PAUSED) }
        startDownloadTask(taskId)
    }

    fun toggleSelectDownload(taskId: String) {
        _state.update { cur ->
            val next = cur.selectedDownloadIds.toMutableSet()
            if (!next.add(taskId)) next.remove(taskId)
            cur.copy(selectedDownloadIds = next)
        }
    }

    fun pauseSelectedDownloads() {
        _state.value.selectedDownloadIds.forEach { pauseDownload(it) }
        _state.update { it.copy(selectedDownloadIds = emptySet()) }
    }

    fun deleteDownloadRecord(taskId: String, deletePhysicalFile: Boolean) {
        activeJobs.remove(taskId)?.cancel()
        val target = _state.value.downloads.firstOrNull { it.id == taskId }
        if (deletePhysicalFile && target != null && target.filePath.isNotBlank()) {
            runCatching { File(target.filePath).delete() }
        }
        val next = _state.value.downloads.filterNot { it.id == taskId }
        repo.saveDownloads(next)
        _state.update { it.copy(downloads = next) }
    }

    fun cleanCompletedDownloadHistory() {
        val next = _state.value.downloads.filterNot { it.status == DownloadStatus.COMPLETED }
        repo.saveDownloads(next)
        _state.update { it.copy(downloads = next) }
        showNotice("Daftar unduhan selesai dibersihkan (file tetap aman)")
    }

    fun previewArchive(task: DownloadTask) {
        val entries = LibraryEngine.previewZipEntries(File(task.filePath))
        _state.update {
            it.copy(
                zipPreviewTitle = task.filename,
                zipPreviewEntries = entries.ifEmpty { listOf("Arsip tidak dapat dibaca atau bukan format .zip") }
            )
        }
    }

    fun dismissArchivePreview() {
        _state.update { it.copy(zipPreviewTitle = null, zipPreviewEntries = emptyList()) }
    }

    fun openQuickBookmarkEditor(show: Boolean) {
        _state.update { it.copy(showQuickBookmarkEditor = show) }
    }

    fun setDetectedMedia(items: List<DetectedPageMedia>) {
        _state.update { it.copy(detectedMedia = items, showBatchGrabberDialog = true) }
    }

    fun dismissBatchGrabber() {
        _state.update { it.copy(showBatchGrabberDialog = false) }
    }

    fun clearIncognitoDownloadsIfNeeded() {
        if (!_state.value.downloadSettings.hideIncognitoDownloads) return
        val next = _state.value.downloads.filterNot { it.isIncognitoDownload }
        if (next.size != _state.value.downloads.size) {
            repo.saveDownloads(next)
            _state.update { it.copy(downloads = next) }
        }
    }

    private suspend fun runResumableDownload(initial: DownloadTask) {
        val settings = _state.value.downloadSettings
        var attempt = 0
        val maxAttempts = if (settings.autoRetryFailed) 3 else 1

        while (attempt < maxAttempts) {
            attempt++
            val file = File(initial.filePath)
            file.parentFile?.mkdirs()
            val existingLen = if (file.exists()) file.length() else 0L

            updateTask(initial.id) {
                it.copy(status = DownloadStatus.DOWNLOADING, isLockedIntegrity = true, bytesDownloaded = existingLen)
            }

            val result = runCatching {
                val conn = (URL(initial.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    setRequestProperty("User-Agent", "WBroser/1.0")
                    if (existingLen > 0L) {
                        setRequestProperty("Range", "bytes=$existingLen-")
                    }
                }
                val code = conn.responseCode
                val append = code == HttpURLConnection.HTTP_PARTIAL && existingLen > 0L
                val startBytes = if (append) existingLen else 0L
                val contentLen = conn.contentLengthLong
                val total = if (contentLen > 0L) startBytes + contentLen else -1L

                RandomAccessFile(file, "rw").use { raf ->
                    if (append) raf.seek(startBytes) else raf.setLength(0L)
                    conn.inputStream.use { inp ->
                        val buf = ByteArray(16 * 1024)
                        var copied = startBytes
                        var lastMarkTime = System.currentTimeMillis()
                        var lastMarkBytes = copied

                        while (true) {
                            val read = inp.read(buf)
                            if (read == -1) break
                            raf.write(buf, 0, read)
                            copied += read

                            val now = System.currentTimeMillis()
                            if (now - lastMarkTime >= 400L) {
                                val elapsedSec = ((now - lastMarkTime) / 1000.0).coerceAtLeast(0.1)
                                val speed = ((copied - lastMarkBytes) / elapsedSec).toLong()
                                val pct = if (total > 0L) ((copied * 100L) / total).toInt().coerceIn(0, 99) else 50
                                val eta = if (total > 0L && speed > 0L) ((total - copied) / speed) else 0L
                                updateTask(initial.id) {
                                    it.copy(
                                        bytesDownloaded = copied,
                                        totalBytes = total,
                                        progressPercent = pct,
                                        speedBytesPerSec = speed,
                                        etaSeconds = eta
                                    )
                                }
                                _state.update { s ->
                                    s.copy(speedGraphSamples = (s.speedGraphSamples.drop(1) + speed))
                                }
                                if (settings.perDownloadSpeedLimitKbps > 0) {
                                    val targetMs = (read / (settings.perDownloadSpeedLimitKbps.toDouble() * 1.024)).toLong()
                                    if (targetMs > 1L) delay(targetMs.coerceAtMost(250L))
                                }
                                lastMarkTime = now
                                lastMarkBytes = copied
                            }
                        }
                    }
                }
                conn.disconnect()

                val finalFile = if (initial.category == DownloadCategory.IMAGES) {
                    LibraryEngine.convertImageFileIfNeeded(file, settings.saveImageFormat)
                } else file
                val sha = if (settings.autoVerifyChecksum) LibraryEngine.computeSha256(finalFile) else ""

                updateTask(initial.id) {
                    it.copy(
                        filename = finalFile.name,
                        filePath = finalFile.absolutePath,
                        status = DownloadStatus.COMPLETED,
                        progressPercent = 100,
                        bytesDownloaded = finalFile.length(),
                        totalBytes = finalFile.length(),
                        speedBytesPerSec = 0L,
                        etaSeconds = 0L,
                        sha256Hash = sha,
                        isSafeVerified = true,
                        isLockedIntegrity = false
                    )
                }
                if (settings.completionSoundEnabled) playCompletionSound()
                showNotice("Unduhan selesai: ${finalFile.name}")
            }

            if (result.isSuccess) break
            if (attempt >= maxAttempts) {
                updateTask(initial.id) {
                    it.copy(status = DownloadStatus.FAILED, speedBytesPerSec = 0L, isLockedIntegrity = false)
                }
                showNotice("Unduhan gagal: ${initial.filename}")
            } else {
                delay(1500L)
            }
        }
        activeJobs.remove(initial.id)
    }

    private fun updateTask(taskId: String, transform: (DownloadTask) -> DownloadTask) {
        _state.update { s ->
            val next = s.downloads.map { if (it.id == taskId) transform(it) else it }
            repo.saveDownloads(next)
            s.copy(downloads = next)
        }
    }

    private fun playCompletionSound() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(getApplication(), uri)?.play()
        }
    }

    fun showNotice(msg: String) {
        _state.update { it.copy(notice = msg) }
    }

    private fun showToastLike(msg: String) = showNotice(msg)

    fun consumeNotice() {
        _state.update { it.copy(notice = null) }
    }

    override fun onCleared() {
        super.onCleared()
        activeJobs.values.forEach { it.cancel() }
        tts?.shutdown()
    }
}
