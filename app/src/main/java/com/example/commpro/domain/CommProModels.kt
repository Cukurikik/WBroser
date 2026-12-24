package com.example.commpro.domain

enum class MailProtocol(val label: String, val defaultPort: Int, val useTlsByDefault: Boolean) {
    IMAP("IMAP", 993, true),
    POP3("POP3", 995, true),
    SMTP("SMTP", 465, true),
    OAUTH2_IMAP("IMAP (OAuth2)", 993, true)
}

enum class MailFolder(val label: String) {
    INBOX("Kotak Masuk"),
    SENT("Terkirim"),
    DRAFT("Draf"),
    STARRED("Berbintang"),
    ARCHIVE("Arsip"),
    SPAM("Spam"),
    TRASH("Sampah")
}

enum class MailAuthStatus(val label: String) {
    PASS("PASS"),
    FAIL("FAIL"),
    SOFTFAIL("SOFTFAIL"),
    NONE("NONE")
}

enum class CalendarViewMode(val label: String) {
    MONTH("Bulan"),
    WEEK("Minggu"),
    DAY("Hari"),
    AGENDA("Agenda")
}

enum class FirstDayOfWeekOption(val label: String, val calendarDayConstant: Int) {
    MONDAY("Senin", java.util.Calendar.MONDAY),
    SUNDAY("Minggu", java.util.Calendar.SUNDAY)
}

enum class RecurrenceRule(val label: String, val rruleValue: String) {
    NONE("Tidak berulang", ""),
    DAILY("Harian", "FREQ=DAILY"),
    WEEKLY("Mingguan", "FREQ=WEEKLY"),
    MONTHLY("Bulanan", "FREQ=MONTHLY"),
    YEARLY("Tahunan", "FREQ=YEARLY")
}

enum class FeedType(val label: String) {
    RSS2("RSS 2.0"),
    ATOM("Atom"),
    JSON_FEED("JSON Feed")
}

enum class CommSectionTab(val label: String) {
    MAIL("Email"),
    CALENDAR("Kalender & Kontak"),
    FEEDS("RSS & Feed"),
    SETTINGS("Setelan")
}

enum class AutoPurgeDays(val label: String, val days: Int) {
    DAYS_30("30 hari", 30),
    DAYS_90("90 hari", 90),
    NEVER("Jangan hapus", 0)
}

enum class ProtocolHandlerMode(val label: String) {
    INTERNAL("Klien Internal"),
    ASK("Tanya Dulu"),
    EXTERNAL("Aplikasi Eksternal")
}

data class MailAccount(
    val id: String,
    val displayName: String,
    val emailAddress: String,
    val incomingProtocol: MailProtocol = MailProtocol.IMAP,
    val incomingHost: String = "",
    val incomingPort: Int = 993,
    val smtpHost: String = "",
    val smtpPort: Int = 465,
    val useTls: Boolean = true,
    val useOAuth2: Boolean = false,
    val oauthProvider: String = "",
    val accentColorHex: Long = 0xFF1976D2L,
    val quotaUsedMb: Int = 0,
    val quotaTotalMb: Int = 1024,
    val headersOnlyMode: Boolean = false,
    val lastDiagnosticResult: String = "",
    val lastCheckedAtMs: Long = 0L
)

data class MailMessage(
    val id: String,
    val accountId: String,
    val threadId: String,
    val folder: MailFolder = MailFolder.INBOX,
    val fromName: String,
    val fromAddress: String,
    val replyToAddress: String = "",
    val toAddresses: String,
    val subject: String,
    val plainTextBody: String,
    val htmlBody: String = "",
    val rawHeaders: String = "",
    val timestampMs: Long,
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val isFlagged: Boolean = false,
    val isArchived: Boolean = false,
    val hasAttachments: Boolean = false,
    val attachmentNames: List<String> = emptyList(),
    val attachmentTotalKb: Int = 0,
    val snoozedUntilMs: Long = 0L,
    val unsubscribeUrl: String = "",
    val isEncryptedPgp: Boolean = false,
    val isSignedSmime: Boolean = false
)

data class MailHeaderInspection(
    val spf: MailAuthStatus,
    val dkim: MailAuthStatus,
    val dmarc: MailAuthStatus,
    val listUnsubscribe: String,
    val phishingWarnings: List<String>,
    val remoteImageCount: Int
)

data class MailFilterRule(
    val id: String,
    val name: String,
    val matchField: String, // "from", "subject", "body"
    val keyword: String,
    val targetFolder: MailFolder = MailFolder.ARCHIVE,
    val markAsRead: Boolean = false,
    val enabled: Boolean = true
)

data class MailSignature(
    val id: String,
    val name: String,
    val content: String,
    val isDefault: Boolean = false
)

data class MailDraft(
    val id: String,
    val accountId: String,
    val to: String = "",
    val subject: String = "",
    val body: String = "",
    val useMarkdown: Boolean = false,
    val signatureId: String? = null,
    val attachmentNames: List<String> = emptyList(),
    val attachmentTotalKb: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class CalendarAccount(
    val id: String,
    val name: String,
    val calDavUrl: String = "",
    val cardDavUrl: String = "",
    val colorHex: Long = 0xFF00796BL,
    val isVisible: Boolean = true,
    val isPrimary: Boolean = false
)

data class CalendarEvent(
    val id: String,
    val calendarId: String,
    val title: String,
    val description: String = "",
    val location: String = "",
    val meetingUrl: String = "",
    val startTimeMs: Long,
    val endTimeMs: Long,
    val isAllDay: Boolean = false,
    val timezoneId: String = java.util.TimeZone.getDefault().id,
    val recurrence: RecurrenceRule = RecurrenceRule.NONE,
    val reminderMinutesBefore: Int = 15,
    val isBusy: Boolean = true,
    val pendingSync: Boolean = false
)

data class ContactGroup(
    val id: String,
    val name: String
)

data class ContactRecord(
    val id: String,
    val fullName: String,
    val email: String = "",
    val phone: String = "",
    val organization: String = "",
    val birthdayMmDd: String = "", // e.g., "12-25" or "1995-12-25"
    val notes: String = "",
    val groupId: String = ""
)

data class FeedSource(
    val id: String,
    val title: String,
    val url: String,
    val folder: String = "Umum",
    val feedType: FeedType = FeedType.RSS2,
    val refreshIntervalMinutes: Int = 60,
    val fetchFullContent: Boolean = false,
    val isPodcast: Boolean = false,
    val failureCount: Int = 0,
    val lastError: String = "",
    val lastFetchedAtMs: Long = 0L
)

data class FeedArticle(
    val id: String,
    val sourceId: String,
    val sourceTitle: String,
    val folder: String,
    val title: String,
    val link: String,
    val summary: String,
    val content: String = "",
    val author: String = "",
    val publishedAtMs: Long,
    val guidHash: String,
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val enclosureUrl: String = "",
    val enclosureType: String = "",
    val imageUrl: String = ""
)

data class ChatRoomConfig(
    val id: String,
    val protocol: String, // "XMPP", "IRC", "WebRTC P2P"
    val serverHost: String,
    val port: Int,
    val roomName: String,
    val nickname: String,
    val useTls: Boolean = true,
    val notes: String = ""
)

data class CommProSettings(
    val moduleEnabled: Boolean = true,
    val plainTextOnlyDefault: Boolean = true,
    val blockRemoteImages: Boolean = true,
    val blockReadReceipts: Boolean = true,
    val disableExternalCssInMail: Boolean = true,
    val pgpEnabled: Boolean = false,
    val smimeEnabled: Boolean = false,
    val undoSendDelaySeconds: Int = 10,
    val attachmentWarningMb: Int = 10,
    val draftAutoSaveSeconds: Int = 10,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 7,
    val headersOnlyDefault: Boolean = false,
    val calendarViewMode: CalendarViewMode = CalendarViewMode.AGENDA,
    val firstDayOfWeek: FirstDayOfWeekOption = FirstDayOfWeekOption.MONDAY,
    val showWeekNumbers: Boolean = true,
    val secondaryTimezoneId: String = "UTC",
    val rssLazyLoadImages: Boolean = true,
    val rssOfflineImageCache: Boolean = false,
    val rssCleanCssView: Boolean = true,
    val rssAutoPurge: AutoPurgeDays = AutoPurgeDays.DAYS_30,
    val rssKeyboardHintsEnabled: Boolean = true,
    val rssMutedKeywords: List<String> = emptyList(),
    val mailtoHandler: ProtocolHandlerMode = ProtocolHandlerMode.ASK,
    val telHandler: ProtocolHandlerMode = ProtocolHandlerMode.ASK,
    val webcalHandler: ProtocolHandlerMode = ProtocolHandlerMode.ASK,
    val newsletterConversionEnabled: Boolean = true
)

data class UnifiedSearchResult(
    val id: String,
    val kind: String, // "Email", "Kalender", "Kontak", "RSS"
    val title: String,
    val subtitle: String,
    val targetTab: CommSectionTab
)

data class PendingSendState(
    val accountId: String,
    val to: String,
    val subject: String,
    val body: String,
    val secondsRemaining: Int
)

data class CommProUiState(
    val settings: CommProSettings = CommProSettings(),
    val accounts: List<MailAccount> = emptyList(),
    val messages: List<MailMessage> = emptyList(),
    val filterRules: List<MailFilterRule> = emptyList(),
    val signatures: List<MailSignature> = emptyList(),
    val activeDraft: MailDraft? = null,
    val calendars: List<CalendarAccount> = emptyList(),
    val events: List<CalendarEvent> = emptyList(),
    val contacts: List<ContactRecord> = emptyList(),
    val contactGroups: List<ContactGroup> = emptyList(),
    val feedSources: List<FeedSource> = emptyList(),
    val feedArticles: List<FeedArticle> = emptyList(),
    val chatRooms: List<ChatRoomConfig> = emptyList(),
    val selectedTab: CommSectionTab = CommSectionTab.MAIL,
    val selectedAccountId: String? = null, // null = Unified Inbox
    val selectedFolder: MailFolder = MailFolder.INBOX,
    val mailSearchQuery: String = "",
    val mailOnlyFlagged: Boolean = false,
    val threadGroupingEnabled: Boolean = true,
    val calendarSearchQuery: String = "",
    val selectedContactGroupId: String? = null,
    val selectedFeedFolder: String? = null,
    val feedSearchQuery: String = "",
    val feedUnreadOnly: Boolean = false,
    val feedStarredOnly: Boolean = false,
    val feedZenMode: Boolean = false,
    val unifiedSearchQuery: String = "",
    val isRefreshingFeeds: Boolean = false,
    val isTestingConnection: Boolean = false,
    val pendingSend: PendingSendState? = null,
    val lastStatusMessage: String? = null
)
