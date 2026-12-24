package com.example.productivity.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class SyncMode(val label: String) {
    CLOUD_ACCOUNT("Akun Cloud"),
    P2P_LAN("P2P Wi-Fi LAN"),
    SELF_HOSTED("Server Mandiri")
}

enum class KanbanColumn(val label: String, val code: String) {
    TODO("Akan Dikerjakan", "TODO"),
    DOING("Sedang Jalan", "DOING"),
    DONE("Selesai", "DONE");

    companion object {
        fun fromCode(raw: String): KanbanColumn =
            entries.firstOrNull { it.code == raw || it.name == raw } ?: TODO
    }
}

enum class CitationStyle(val label: String) {
    APA("APA 7"),
    MLA("MLA 9"),
    CHICAGO("Chicago"),
    BIBTEX("BibTeX")
}

@Keep
@IgnoreExtraProperties
data class CloudSyncProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceLabel: String = "Android WBroser",
    val bookmarksCount: Long = 0L,
    val tabsCount: Long = 0L,
    val selectiveFlags: String = "BOOKMARKS,TABS,NOTES,TASKS,PASSWORDS,SETTINGS",
    val payloadSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudClipboardItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val content: String = "",
    val kind: String = "CLIPBOARD",
    val deviceName: String = "Perangkat Ini",
    val title: String? = null,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedTeamWorkspace(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val description: String = "",
    val tabsSummary: String = "",
    val bookmarksSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SelectiveSyncConfig(
    val bookmarks: Boolean = true,
    val history: Boolean = false,
    val passwords: Boolean = true,
    val extensions: Boolean = true,
    val openTabs: Boolean = true,
    val settings: Boolean = true,
    val notesAndTasks: Boolean = true
) {
    fun toFlagsCsv(): String = buildList {
        if (bookmarks) add("BOOKMARKS")
        if (history) add("HISTORY")
        if (passwords) add("PASSWORDS")
        if (extensions) add("EXTENSIONS")
        if (openTabs) add("TABS")
        if (settings) add("SETTINGS")
        if (notesAndTasks) add("NOTES_TASKS")
    }.joinToString(",")
}

data class SyncDiagnosticLog(
    val id: String = UUID.randomUUID().toString(),
    val channel: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val success: Boolean = true
)

data class OfflineSyncQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val entityType: String,
    val actionLabel: String,
    val payloadJson: String,
    val queuedAt: Long = System.currentTimeMillis()
)

data class SidebarNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val bodyMarkdown: String,
    val linkedUrl: String? = null,
    val clipQuote: String? = null,
    val pinned: Boolean = false,
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ProductivityTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val details: String = "",
    val column: KanbanColumn = KanbanColumn.TODO,
    val completed: Boolean = false,
    val priority: Int = 2, // 1=Low, 2=Normal, 3=High
    val dueDateMs: Long = 0L,
    val linkedUrl: String? = null,
    val billableMinutes: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class WebAnnotationItem(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val highlightText: String,
    val stickyNoteText: String,
    val colorHex: String = "#FDE047",
    val scrollPercent: Int = 10,
    val createdAt: Long = System.currentTimeMillis()
)

data class WhiteboardStroke(
    val points: List<Pair<Float, Float>>,
    val colorHex: Long,
    val strokeWidth: Float
)

data class VoiceMemoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val filePath: String,
    val durationSec: Int,
    val linkedUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class UserProfileEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorHex: Long,
    val routeDomains: List<String> = emptyList(),
    val isEnterpriseManaged: Boolean = false,
    val isTemporarySession: Boolean = false
)

data class FocusWellbeingState(
    val pomodoroRunning: Boolean = false,
    val pomodoroBreakPhase: Boolean = false,
    val pomodoroRemainingSec: Int = 25 * 60,
    val pomodoroFocusMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val completedPomodoros: Int = 0,
    val syncAmbientAudioWithFocus: Boolean = true,
    val dndEnabled: Boolean = false,
    val eyeStrain2020Enabled: Boolean = false,
    val eyeStrainRemainingSec: Int = 20 * 60,
    val showEyeBreakAlert: Boolean = false,
    val focusAllowlistDomains: List<String> = listOf("github.com", "developer.mozilla.org", "wikipedia.org", "docs.google.com"),
    val enforceAllowlistInFocus: Boolean = false,
    val siteTimeLimitsMin: Map<String, Int> = mapOf("youtube.com" to 45, "instagram.com" to 20),
    val dailySiteUsageSec: Map<String, Int> = emptyMap(),
    val billableMinutesToday: Int = 0,
    val activeBillingClient: String = "Proyek Internal",
    val streakDays: Int = 3
)

data class PresentationOverlayState(
    val presentationMode: Boolean = false,
    val laserPointerEnabled: Boolean = false,
    val screenAnnotationEnabled: Boolean = false,
    val splitScrollSyncEnabled: Boolean = false,
    val autoPrefixEmojiTitle: Boolean = false,
    val showWorldClockStrip: Boolean = false
)

data class CalendarAgendaItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val timeLabel: String,
    val meetingUrl: String? = null,
    val sourceUrl: String? = null
)

data class TextExpanderRule(
    val id: String = UUID.randomUUID().toString(),
    val shortcut: String,
    val expansion: String
)

data class AutofillFormProfile(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val address: String,
    val company: String = ""
)

data class FormDraftRecord(
    val url: String,
    val fieldsJson: String,
    val savedAt: Long = System.currentTimeMillis()
)

data class SnoozedTabEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val wakeAtMs: Long
)

data class ScheduledPageEntry(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val hourOfDay: Int,
    val minute: Int,
    val enabled: Boolean = true
)

data class TotpEntry(
    val id: String = UUID.randomUUID().toString(),
    val issuer: String,
    val account: String,
    val secretBase32: String,
    val periodSec: Int = 30
)

data class WindowLayoutPreset(
    val id: String,
    val name: String,
    val description: String,
    val paneCount: Int,
    val suggestedUrls: List<String>
)

data class CommandMacro(
    val id: String,
    val name: String,
    val stepsDescription: String,
    val actionType: String
)

data class EnterprisePolicyState(
    val enforceHttpsOnly: Boolean = false,
    val disableIncognito: Boolean = false,
    val blockDeveloperTools: Boolean = false,
    val organizationName: String = "WBroser Teams",
    val managedTeamLinks: List<Pair<String, String>> = listOf(
        "Portal Tim" to "https://github.com",
        "Dokumentasi API" to "https://developer.mozilla.org"
    )
)

data class ProductivityState(
    val signedInUid: String? = null,
    val signedInEmail: String? = null,
    val signedInName: String? = null,
    val syncMode: SyncMode = SyncMode.CLOUD_ACCOUNT,
    val selectiveSync: SelectiveSyncConfig = SelectiveSyncConfig(),
    val cloudSyncProfile: CloudSyncProfile? = null,
    val lastSyncTimestamp: Long = 0L,
    val isSyncing: Boolean = false,
    val lanServerRunning: Boolean = false,
    val lanIpAddress: String = "127.0.0.1",
    val lanPort: Int = 8765,
    val lanPeerAddress: String = "",
    val selfHostedEndpoint: String = "",
    val selfHostedToken: String = "",
    val offlineQueue: List<OfflineSyncQueueItem> = emptyList(),
    val syncLogs: List<SyncDiagnosticLog> = emptyList(),
    val clipboardHistory: List<CloudClipboardItem> = emptyList(),
    val sharedWorkspaces: List<SharedTeamWorkspace> = emptyList(),
    val notes: List<SidebarNote> = emptyList(),
    val tasks: List<ProductivityTask> = emptyList(),
    val webAnnotations: List<WebAnnotationItem> = emptyList(),
    val voiceMemos: List<VoiceMemoItem> = emptyList(),
    val isRecordingVoiceMemo: Boolean = false,
    val profiles: List<UserProfileEntry> = listOf(
        UserProfileEntry("prof_default", "Utama", 0xFF3B82F6L),
        UserProfileEntry("prof_work", "Kantor & Klien", 0xFF10B981L, listOf("github.com", "gitlab.com")),
        UserProfileEntry("prof_research", "Riset Akademik", 0xFF8B5CF6L, listOf("scholar.google.com", "arxiv.org"))
    ),
    val activeProfileId: String = "prof_default",
    val focus: FocusWellbeingState = FocusWellbeingState(),
    val presentation: PresentationOverlayState = PresentationOverlayState(),
    val agenda: List<CalendarAgendaItem> = emptyList(),
    val textExpanders: List<TextExpanderRule> = listOf(
        TextExpanderRule("exp_1", ";sig", "Salam hangat,\nDikirim via WBroser"),
        TextExpanderRule("exp_2", ";meet", "Mohon jadwalkan rapat di kalender kita minggu ini.")
    ),
    val autofillProfiles: List<AutofillFormProfile> = listOf(
        AutofillFormProfile("af_1", "Profil Kerja", "Pengguna WBroser", "tim@example.com", "+628120000000", "Jl. Produktivitas No. 9, Jakarta", "WBroser Studio")
    ),
    val formDrafts: Map<String, FormDraftRecord> = emptyMap(),
    val snoozedTabs: List<SnoozedTabEntry> = emptyList(),
    val scheduledPages: List<ScheduledPageEntry> = emptyList(),
    val totpEntries: List<TotpEntry> = listOf(
        TotpEntry("totp_demo", "GitHub", "dev@wbroser", "JBSWY3DPEHPK3PXP")
    ),
    val layoutPresets: List<WindowLayoutPreset> = listOf(
        WindowLayoutPreset("lay_research", "Riset 2-Panel", "Wikipedia + Catatan Cepat", 2, listOf("https://id.wikipedia.org", "https://scholar.google.com")),
        WindowLayoutPreset("lay_dev", "Studio Kode 3-Panel", "GitHub + MDN + Console", 3, listOf("https://github.com", "https://developer.mozilla.org", "https://news.ycombinator.com"))
    ),
    val commandMacros: List<CommandMacro> = listOf(
        CommandMacro("mac_clip_note", "Klip Halaman -> Catatan", "Ekstrak teks terpilih + simpan catatan linked URL", "CLIP_TO_NOTE"),
        CommandMacro("mac_focus_pack", "Mulai Sesi Deep Work", "Aktifkan Pomodoro 25m + DND + Blokir Distraksi", "START_DEEP_WORK"),
        CommandMacro("mac_clean_research", "Tutup & Simpan Riset", "Klip URL terbuka ke Workspace Riset", "SNAPSHOT_RESEARCH")
    ),
    val enterprisePolicy: EnterprisePolicyState = EnterprisePolicyState(),
    val shortenedUrlResult: String? = null,
    val extractedLinks: List<String> = emptyList(),
    val citationOutput: String = "",
    val diffOutput: String = "",
    val morningBriefingVisible: Boolean = false,
    val whiteboardVisible: Boolean = false,
    val statusBanner: String? = null
)
