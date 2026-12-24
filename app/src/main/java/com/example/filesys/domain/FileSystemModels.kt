package com.example.filesys.domain

enum class ExplorerViewMode(val label: String) {
    LIST("Daftar"),
    GRID("Kisi")
}

enum class FileSortField(val label: String) {
    NAME("Nama"),
    SIZE("Ukuran"),
    MODIFIED("Diubah")
}

enum class CacheLocationMode(val label: String) {
    INTERNAL("Memori Internal"),
    EXTERNAL_APP("Penyimpanan Aplikasi Eksternal"),
    RAM_TEMP("Buffer Temp RAM")
}

enum class AppIconVariant(val label: String, val badgeSymbol: String) {
    CLASSIC("Klasik", "W"),
    MINIMAL("Minimalis", "WB"),
    MONOCHROME("Monokrom", "M"),
    RETRO("Retro", "R")
}

data class LocalFileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val extension: String,
    val isHidden: Boolean,
    val isSymlink: Boolean,
    val mimeType: String,
    val canRead: Boolean = true
)

data class LocalBookmarkEntry(
    val id: String,
    val label: String,
    val path: String,
    val safTreeUri: String? = null
)

data class ArchiveEntryItem(
    val path: String,
    val sizeBytes: Long,
    val compressedBytes: Long,
    val isDirectory: Boolean,
    val crc32Hex: String = "",
    val isEncrypted: Boolean = false
)

data class ArchiveInspectResult(
    val sourceName: String,
    val formatLabel: String,
    val requiresPassword: Boolean,
    val entries: List<ArchiveEntryItem>,
    val note: String = ""
)

data class FileHashReport(
    val fileName: String,
    val sizeBytes: Long,
    val md5: String,
    val sha1: String,
    val sha256: String,
    val sha512: String,
    val crc32: String
)

data class ExifMetadataReport(
    val fileName: String,
    val width: Int,
    val height: Int,
    val cameraMake: String,
    val cameraModel: String,
    val iso: String,
    val aperture: String,
    val shutterSpeed: String,
    val dateTaken: String,
    val gpsLatLon: String,
    val hasSensitiveTags: Boolean
)

data class StorageBreakdownItem(
    val category: String,
    val bytes: Long,
    val pathHint: String,
    val isLargeWarning: Boolean = false
)

data class DuplicateFileGroup(
    val sha256: String,
    val sizeBytes: Long,
    val paths: List<String>
)

enum class SyncDiffStatus(val label: String) {
    ONLY_LEFT("Hanya Kiri"),
    ONLY_RIGHT("Hanya Kanan"),
    MODIFIED("Berbeda"),
    IDENTICAL("Identik")
}

data class FolderSyncDiffItem(
    val relativePath: String,
    val status: SyncDiffStatus,
    val leftSize: Long,
    val rightSize: Long
)

data class DiffLineEntry(
    val tag: Char,
    val text: String
)

data class DomainDownloadRule(
    val id: String,
    val domain: String,
    val targetSubfolder: String,
    val filenameRegexPattern: String = "",
    val filenameReplacement: String = ""
)

data class CustomExternalAppRule(
    val id: String,
    val appLabel: String,
    val packageHint: String,
    val extensionsCsv: String
)

data class QuickPreviewPayload(
    val title: String,
    val path: String,
    val kind: PreviewKind,
    val textContent: String = "",
    val hexContent: String = "",
    val imagePath: String? = null,
    val exif: ExifMetadataReport? = null,
    val sizeBytes: Long = 0L,
    val encodingName: String = "UTF-8",
    val lineEndingLabel: String = "LF"
)

enum class PreviewKind {
    TEXT_CODE,
    IMAGE,
    HEX_BINARY,
    AUDIO_VIDEO,
    PDF_INFO
}

data class FileSystemSettings(
    val explorerViewMode: ExplorerViewMode = ExplorerViewMode.LIST,
    val sortField: FileSortField = FileSortField.NAME,
    val sortAscending: Boolean = true,
    val showHiddenFiles: Boolean = false,
    val dualPaneEnabled: Boolean = false,
    val allowCrossOriginLocalFiles: Boolean = false,
    val followSymlinksSafely: Boolean = true,
    val watchFolderEnabled: Boolean = false,
    val watchFolderPath: String = "",
    val useSystemPrintDialog: Boolean = false,
    val silentPrintPosMode: Boolean = false,
    val rawDownloadFallback: Boolean = true,
    val cacheLocationMode: CacheLocationMode = CacheLocationMode.INTERNAL,
    val customProfileDirHint: String = "./Profile",
    val readOnlyProfileMode: Boolean = false,
    val autoSaveDragImage: Boolean = true,
    val executableQuarantineTag: Boolean = true,
    val clipboardPreserveRichText: Boolean = true,
    val plainTextPasteDefault: Boolean = false,
    val lowDiskIoPriority: Boolean = false,
    val autoFlushOnShutdown: Boolean = true,
    val portableRelativeMode: Boolean = false,
    val systemIdleDetectionAllowed: Boolean = false,
    val batterySaverAutoPowerPlan: Boolean = true,
    val preventSleepOnlyActiveVideo: Boolean = true,
    val accessibilityBridgeEnabled: Boolean = true,
    val separateAppAudioSession: Boolean = true,
    val osDarkModeRealTimeSync: Boolean = true,
    val systemProxySync: Boolean = true,
    val rememberUploadFolderPerDomain: Boolean = true,
    val singleInstanceEnforcement: Boolean = true,
    val selectedIconVariant: AppIconVariant = AppIconVariant.CLASSIC,
    val profileBadgeLabel: String = "Pribadi",
    val cliLaunchFlags: String = "--single-instance --profile=default",
    val domainDownloadRules: List<DomainDownloadRule> = listOf(
        DomainDownloadRule("rule_gh", "github.com", "Code", "\\s+", "_")
    ),
    val customExternalApps: List<CustomExternalAppRule> = listOf(
        CustomExternalAppRule("app_code", "Editor Teks / Kode", "", "txt,md,json,py,js,kt,xml"),
        CustomExternalAppRule("app_media", "Pemutar Media Eksternal", "", "mp4,mkv,mp3,flac,webm")
    ),
    val localBookmarks: List<LocalBookmarkEntry> = emptyList(),
    val uploadDomainLastFolder: Map<String, String> = emptyMap()
)

data class FileSystemUiState(
    val settings: FileSystemSettings = FileSystemSettings(),
    val leftPath: String = "",
    val rightPath: String = "",
    val leftItems: List<LocalFileItem> = emptyList(),
    val rightItems: List<LocalFileItem> = emptyList(),
    val searchQuery: String = "",
    val extensionFilter: String = "",
    val selectedPaths: Set<String> = emptySet(),
    val quickPreview: QuickPreviewPayload? = null,
    val archiveResult: ArchiveInspectResult? = null,
    val hashReport: FileHashReport? = null,
    val hashCompareTarget: String = "",
    val hashCompareMatch: Boolean? = null,
    val base64TextInput: String = "",
    val base64Output: String = "",
    val exifReport: ExifMetadataReport? = null,
    val storageBreakdown: List<StorageBreakdownItem> = emptyList(),
    val duplicateGroups: List<DuplicateFileGroup> = emptyList(),
    val syncDiffs: List<FolderSyncDiffItem> = emptyList(),
    val fileDiffLines: List<DiffLineEntry> = emptyList(),
    val zeroByteFiles: List<LocalFileItem> = emptyList(),
    val treeAsciiPreview: String = "",
    val systemFonts: List<String> = emptyList(),
    val systemDiagnosticsReport: String = "",
    val batterySaverActive: Boolean = false,
    val systemProxySummary: String = "Langsung (Tanpa Proxy OS)",
    val statusBanner: String? = null
)
