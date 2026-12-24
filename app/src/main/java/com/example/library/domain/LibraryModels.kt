package com.example.library.domain

import java.util.UUID

enum class BookmarkSortMode(val label: String) {
    ALPHABETICAL("Abjad A-Z"),
    DATE_ADDED("Terbaru"),
    VISIT_FREQUENCY("Sering Dikunjungi")
}

enum class ReadingFilter(val label: String) {
    ALL("Semua"),
    UNREAD("Belum Dibaca"),
    READ("Sudah Dibaca")
}

enum class HistoryViewMode(val label: String) {
    TIMELINE("Linimasa"),
    BY_DOMAIN("Per Situs"),
    JOURNEY("Topik Riset"),
    HEATMAP("Statistik & Heatmap")
}

enum class HistoryTimeRange(val label: String, val durationMs: Long) {
    LAST_HOUR("1 Jam Terakhir", 3_600_000L),
    LAST_24H("24 Jam", 86_400_000L),
    LAST_7D("7 Hari", 7L * 86_400_000L),
    LAST_4W("4 Minggu", 28L * 86_400_000L),
    ALL_TIME("Semua Waktu", Long.MAX_VALUE)
}

enum class DownloadCategory(val label: String, val subfolder: String) {
    ALL("Semua", ""),
    DOCUMENTS("Dokumen", "Dokumen"),
    IMAGES("Gambar", "Gambar"),
    VIDEOS("Video", "Video"),
    AUDIO("Musik", "Musik"),
    ARCHIVES("Arsip", "Arsip"),
    OTHER("Lainnya", "Lainnya")
}

enum class DownloadStatus(val label: String) {
    QUEUED("Antre"),
    SCHEDULED("Terjadwal"),
    DOWNLOADING("Mengunduh"),
    PAUSED("Dijeda"),
    COMPLETED("Selesai"),
    FAILED("Gagal")
}

enum class ImageConvertFormat(val label: String, val ext: String) {
    ORIGINAL("Asli (WebP/AVIF)", ""),
    PNG("Konversi ke PNG", "png"),
    JPG("Konversi ke JPG", "jpg")
}

data class BookmarkFolderNode(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val parentId: String? = null,
    val iconEmoji: String = "📁",
    val colorHex: Long = 0xFF3B82F6L,
    val sortOrder: Int = 0
)

data class RichBookmark(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val folderId: String = "root_general",
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val nickname: String = "",
    val fullTextSnippet: String = "",
    val faviconSymbol: String = "",
    val visitCount: Int = 0,
    val isPinnedFavorite: Boolean = false,
    val isSeparator: Boolean = false,
    val isDeadLink: Boolean = false,
    val isArchivedDead: Boolean = false,
    val isDeletedTrash: Boolean = false,
    val deletedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

data class SmartBookmarkFolder(
    val id: String,
    val name: String,
    val iconEmoji: String,
    val tagFilter: String? = null,
    val domainFilter: String? = null
)

data class ReadingListItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val offlineText: String = "",
    val estimatedMinutes: Int = 2,
    val isRead: Boolean = false,
    val highlights: List<String> = emptyList(),
    val savedAt: Long = System.currentTimeMillis()
)

data class WebCollectionItem(
    val id: String = UUID.randomUUID().toString(),
    val boardName: String,
    val title: String,
    val url: String,
    val highlightedQuote: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class RssFeedSource(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val feedUrl: String
)

data class RssArticleItem(
    val feedId: String,
    val feedTitle: String,
    val title: String,
    val link: String,
    val summary: String,
    val pubDate: String
)

data class HistoryRichSettings(
    val retentionDays: Int = 0, // 0 = forever
    val excludedDomains: Set<String> = emptySet(),
    val incognitoProtected: Boolean = true
)

data class HistoryRichIndex(
    val url: String,
    val fullTextSnippet: String = "",
    val topicGroup: String = "Umum"
)

data class DownloadTask(
    val id: String = UUID.randomUUID().toString(),
    val filename: String,
    val url: String,
    val sourceDomain: String,
    val category: DownloadCategory,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progressPercent: Int = 0,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = 0L,
    val sha256Hash: String = "",
    val filePath: String = "",
    val isIncognitoDownload: Boolean = false,
    val isSafeVerified: Boolean = true,
    val isMissingFile: Boolean = false,
    val isLockedIntegrity: Boolean = false,
    val scheduledStartHour: Int? = null,
    val subtitleUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class DetectedPageMedia(
    val url: String,
    val filename: String,
    val extension: String,
    val kindLabel: String
)

data class DownloadSettings(
    val multiThreadedConnections: Int = 4,
    val maxConcurrentDownloads: Int = 3,
    val perDownloadSpeedLimitKbps: Int = 0, // 0 = unlimited
    val autoCategorize: Boolean = true,
    val askWhereToSave: Boolean = false,
    val autoVerifyChecksum: Boolean = true,
    val autoRetryFailed: Boolean = true,
    val autoCleanCompleted: Boolean = false,
    val completionSoundEnabled: Boolean = true,
    val preventSleepDuringDownload: Boolean = true,
    val autoRenameDuplicates: Boolean = true,
    val saveImageFormat: ImageConvertFormat = ImageConvertFormat.ORIGINAL,
    val filenameTemplate: String = "{namafile}",
    val hideIncognitoDownloads: Boolean = true,
    val autoOpenExtensions: Set<String> = setOf("pdf"),
    val blacklistDomains: Set<String> = setOf("driveby-malware.example", "fake-codec.example"),
    val cloudSyncTarget: String = "Lokal Perangkat"
)
