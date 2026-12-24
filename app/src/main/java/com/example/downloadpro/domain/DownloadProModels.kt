package com.example.downloadpro.domain

import java.util.UUID

enum class DownloadPriority(val label: String, val sortOrder: Int) {
    HIGH("Tinggi", 0),
    NORMAL("Normal", 1),
    LOW("Rendah", 2)
}

enum class PostDownloadAction(val label: String) {
    NONE("Tidak Ada"),
    CLOSE_BROWSER("Tutup Browser"),
    SLEEP_HINT("Tidurkan Sistem"),
    SHUTDOWN_HINT("Matikan Perangkat")
}

enum class DownloadGroupMode(val label: String) {
    DATE("Tanggal"),
    DOMAIN("Domain"),
    NONE("Tanpa Grup")
}

enum class DownloadFilterStatus(val label: String) {
    ALL("Semua"),
    RUNNING("Berjalan"),
    PAUSED("Dijeda"),
    COMPLETED("Selesai"),
    FAILED("Gagal"),
    CANCELLED("Dihapus")
}

enum class SizeFilterRange(val label: String, val minBytes: Long) {
    ALL("Semua Ukuran", 0L),
    OVER_10MB("> 10 MB", 10L * 1024 * 1024),
    OVER_100MB("> 100 MB", 100L * 1024 * 1024),
    OVER_1GB("> 1 GB", 1024L * 1024 * 1024)
}

enum class ImageSaveFormat(val label: String, val ext: String) {
    PNG("PNG", "png"),
    JPG("JPG", "jpg"),
    WEBP("WebP", "webp")
}

enum class ConflictPolicy(val label: String) {
    ASK("Tanya"),
    OVERWRITE("Timpa"),
    RENAME("Ganti Nama"),
    SKIP("Lewati")
}

enum class TaskStatusPro(val label: String) {
    QUEUED("Antre"),
    RUNNING("Berjalan"),
    PAUSED("Dijeda"),
    VERIFYING("Verifikasi"),
    COMPLETED("Selesai"),
    FAILED("Gagal"),
    CANCELLED("Dibatalkan")
}

data class DownloadSegment(
    val index: Int,
    val startByte: Long,
    val endByte: Long,
    val downloadedBytes: Long = 0L,
    val completed: Boolean = false
)

data class DownloadDomainRule(
    val id: String = UUID.randomUUID().toString(),
    val domainPattern: String,
    val subfolder: String
)

data class DownloadProItem(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val mirrorUrls: List<String> = emptyList(),
    val filename: String,
    val sourceDomain: String,
    val mimeType: String = "application/octet-stream",
    val saveSubfolder: String = "Downloads",
    val localPath: String = "",
    val priority: DownloadPriority = DownloadPriority.NORMAL,
    val status: TaskStatusPro = TaskStatusPro.QUEUED,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val smoothedSpeedBps: Long = 0L,
    val diskWriteBps: Long = 0L,
    val etag: String = "",
    val sha256: String = "",
    val expectedChecksum: String = "",
    val lastModifiedHeader: String = "",
    val rawHeaders: String = "",
    val referrerOverride: String = "",
    val customCookieHeader: String = "",
    val customUserAgent: String = "",
    val proxyOverride: String = "",
    val pinned: Boolean = false,
    val notes: String = "",
    val tags: String = "",
    val segments: List<DownloadSegment> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val completedAtMs: Long = 0L,
    val retryCount: Int = 0,
    val keepPartialOnCancel: Boolean = false,
    val errorMessage: String = "",
    val isTorrent: Boolean = false,
    val sequentialTorrent: Boolean = false,
    val seedRatioLimit: Float = 1.0f
)

data class DownloadLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMs: Long = System.currentTimeMillis(),
    val itemId: String,
    val filename: String,
    val level: String,
    val message: String
)

data class DownloadProSettings(
    val maxSegments: Int = 8,
    val dynamicSegmentSplitting: Boolean = true,
    val perHostConnectionLimit: Int = 4,
    val bandwidthScheduleEnabled: Boolean = false,
    val dayBandwidthCapKbps: Int = 1024,
    val nightUnlimitedStartHour: Int = 23,
    val postDownloadAction: PostDownloadAction = PostDownloadAction.NONE,
    val autoCheckSidecarChecksum: Boolean = true,
    val pgpVerificationEnabled: Boolean = false,
    val preAllocateDiskSpace: Boolean = false,
    val sparseFileWriting: Boolean = true,
    val usePartExtensionGuard: Boolean = true,
    val atomicRenameOnComplete: Boolean = true,
    val preserveLastModified: Boolean = true,
    val sanitizeFilenames: Boolean = true,
    val maxFilenameLength: Int = 120,
    val autoFolderByDate: Boolean = false,
    val autoFolderByMime: Boolean = true,
    val detectDuplicateByEtagOrSize: Boolean = true,
    val smartSkipExisting: Boolean = true,
    val conflictPolicy: ConflictPolicy = ConflictPolicy.RENAME,
    val autoPauseOnMeteredMb: Int = 50,
    val autoPauseLowBatteryPercent: Int = 15,
    val autoResumeOnReconnect: Boolean = true,
    val silentDownloadMode: Boolean = false,
    val floatingDropzoneEnabled: Boolean = false,
    val miniFaviconProgress: Boolean = true,
    val autoDeleteInstallers30Days: Boolean = false,
    val warnAutoDownloadArchives: Boolean = true,
    val ramWriteBufferMb: Int = 4,
    val stallTimeoutSeconds: Int = 30,
    val dualStackIpv4Fallback: Boolean = true,
    val tlsSessionResume: Boolean = true,
    val lowMemoryStreamingMode: Boolean = true,
    val saveRawResponseHeaders: Boolean = false,
    val defaultProxyOverride: String = "",
    val bypassVpnDomains: String = "",
    val smbSharePath: String = "",
    val externalManagerScheme: String = "",
    val aria2RpcUrl: String = "http://127.0.0.1:6800/jsonrpc",
    val aria2RpcSecret: String = "",
    val btDhtPexEnabled: Boolean = true,
    val btEncryptionEnforced: Boolean = true,
    val btLocalPeerDiscovery: Boolean = true,
    val btDefaultSeedRatio: Float = 1.0f,
    val imageSaveFormat: ImageSaveFormat = ImageSaveFormat.PNG,
    val jpegQualityPercent: Int = 90,
    val stripColorProfile: Boolean = false,
    val batchMinImageWidth: Int = 800,
    val batchMinImageHeight: Int = 600,
    val batchZeroPadDigits: Int = 3,
    val batchDelayMs: Int = 500,
    val respectRobotsTxt: Boolean = true,
    val toastAutoHideSeconds: Int = 4,
    val soundAlertEnabled: Boolean = false,
    val customSoundPath: String = "",
    val totalAllTimeBytes: Long = 0L
)

data class DownloadProUiState(
    val settings: DownloadProSettings = DownloadProSettings(),
    val items: List<DownloadProItem> = emptyList(),
    val domainRules: List<DownloadDomainRule> = emptyList(),
    val logs: List<DownloadLogEntry> = emptyList(),
    val filterStatus: DownloadFilterStatus = DownloadFilterStatus.ALL,
    val sizeFilter: SizeFilterRange = SizeFilterRange.ALL,
    val groupMode: DownloadGroupMode = DownloadGroupMode.DATE,
    val searchQuery: String = "",
    val dropzoneVisible: Boolean = false,
    val extractedLinks: List<String> = emptyList(),
    val diskBottleneckWarning: Boolean = false,
    val statusBanner: String? = null
)
