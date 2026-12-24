package com.example.commpro.data

import android.content.Context
import android.content.SharedPreferences
import com.example.commpro.domain.AutoPurgeDays
import com.example.commpro.domain.CalendarAccount
import com.example.commpro.domain.CalendarEvent
import com.example.commpro.domain.CalendarViewMode
import com.example.commpro.domain.ChatRoomConfig
import com.example.commpro.domain.CommProSettings
import com.example.commpro.domain.ContactGroup
import com.example.commpro.domain.ContactRecord
import com.example.commpro.domain.FeedArticle
import com.example.commpro.domain.FeedSource
import com.example.commpro.domain.FeedType
import com.example.commpro.domain.FirstDayOfWeekOption
import com.example.commpro.domain.MailAccount
import com.example.commpro.domain.MailDraft
import com.example.commpro.domain.MailFilterRule
import com.example.commpro.domain.MailFolder
import com.example.commpro.domain.MailMessage
import com.example.commpro.domain.MailProtocol
import com.example.commpro.domain.MailSignature
import com.example.commpro.domain.ProtocolHandlerMode
import com.example.commpro.domain.RecurrenceRule
import org.json.JSONArray
import org.json.JSONObject

class CommProRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wbroser_commpro_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): CommProSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return CommProSettings()
        return try {
            val o = JSONObject(raw)
            val mutedArr = o.optJSONArray("rssMutedKeywords") ?: JSONArray()
            val muted = (0 until mutedArr.length()).mapNotNull { mutedArr.optString(it).takeIf(String::isNotBlank) }
            CommProSettings(
                moduleEnabled = o.optBoolean("moduleEnabled", true),
                plainTextOnlyDefault = o.optBoolean("plainTextOnlyDefault", true),
                blockRemoteImages = o.optBoolean("blockRemoteImages", true),
                blockReadReceipts = o.optBoolean("blockReadReceipts", true),
                disableExternalCssInMail = o.optBoolean("disableExternalCssInMail", true),
                pgpEnabled = o.optBoolean("pgpEnabled", false),
                smimeEnabled = o.optBoolean("smimeEnabled", false),
                undoSendDelaySeconds = o.optInt("undoSendDelaySeconds", 10).coerceIn(5, 30),
                attachmentWarningMb = o.optInt("attachmentWarningMb", 10).coerceIn(1, 100),
                draftAutoSaveSeconds = o.optInt("draftAutoSaveSeconds", 10).coerceIn(5, 60),
                quietHoursEnabled = o.optBoolean("quietHoursEnabled", false),
                quietHoursStartHour = o.optInt("quietHoursStartHour", 22).coerceIn(0, 23),
                quietHoursEndHour = o.optInt("quietHoursEndHour", 7).coerceIn(0, 23),
                headersOnlyDefault = o.optBoolean("headersOnlyDefault", false),
                calendarViewMode = enumOrDefault(o.optString("calendarViewMode"), CalendarViewMode.AGENDA),
                firstDayOfWeek = enumOrDefault(o.optString("firstDayOfWeek"), FirstDayOfWeekOption.MONDAY),
                showWeekNumbers = o.optBoolean("showWeekNumbers", true),
                secondaryTimezoneId = o.optString("secondaryTimezoneId", "UTC"),
                rssLazyLoadImages = o.optBoolean("rssLazyLoadImages", true),
                rssOfflineImageCache = o.optBoolean("rssOfflineImageCache", false),
                rssCleanCssView = o.optBoolean("rssCleanCssView", true),
                rssAutoPurge = enumOrDefault(o.optString("rssAutoPurge"), AutoPurgeDays.DAYS_30),
                rssKeyboardHintsEnabled = o.optBoolean("rssKeyboardHintsEnabled", true),
                rssMutedKeywords = muted,
                mailtoHandler = enumOrDefault(o.optString("mailtoHandler"), ProtocolHandlerMode.ASK),
                telHandler = enumOrDefault(o.optString("telHandler"), ProtocolHandlerMode.ASK),
                webcalHandler = enumOrDefault(o.optString("webcalHandler"), ProtocolHandlerMode.ASK),
                newsletterConversionEnabled = o.optBoolean("newsletterConversionEnabled", true)
            )
        } catch (_: Exception) {
            CommProSettings()
        }
    }

    fun saveSettings(s: CommProSettings) {
        val o = JSONObject().apply {
            put("moduleEnabled", s.moduleEnabled)
            put("plainTextOnlyDefault", s.plainTextOnlyDefault)
            put("blockRemoteImages", s.blockRemoteImages)
            put("blockReadReceipts", s.blockReadReceipts)
            put("disableExternalCssInMail", s.disableExternalCssInMail)
            put("pgpEnabled", s.pgpEnabled)
            put("smimeEnabled", s.smimeEnabled)
            put("undoSendDelaySeconds", s.undoSendDelaySeconds)
            put("attachmentWarningMb", s.attachmentWarningMb)
            put("draftAutoSaveSeconds", s.draftAutoSaveSeconds)
            put("quietHoursEnabled", s.quietHoursEnabled)
            put("quietHoursStartHour", s.quietHoursStartHour)
            put("quietHoursEndHour", s.quietHoursEndHour)
            put("headersOnlyDefault", s.headersOnlyDefault)
            put("calendarViewMode", s.calendarViewMode.name)
            put("firstDayOfWeek", s.firstDayOfWeek.name)
            put("showWeekNumbers", s.showWeekNumbers)
            put("secondaryTimezoneId", s.secondaryTimezoneId)
            put("rssLazyLoadImages", s.rssLazyLoadImages)
            put("rssOfflineImageCache", s.rssOfflineImageCache)
            put("rssCleanCssView", s.rssCleanCssView)
            put("rssAutoPurge", s.rssAutoPurge.name)
            put("rssKeyboardHintsEnabled", s.rssKeyboardHintsEnabled)
            put("rssMutedKeywords", JSONArray(s.rssMutedKeywords))
            put("mailtoHandler", s.mailtoHandler.name)
            put("telHandler", s.telHandler.name)
            put("webcalHandler", s.webcalHandler.name)
            put("newsletterConversionEnabled", s.newsletterConversionEnabled)
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    // Only stores non-secret account metadata (no passwords or OAuth tokens).
    fun loadAccounts(): List<MailAccount> = readList(KEY_ACCOUNTS) { o ->
        MailAccount(
            id = o.optString("id"),
            displayName = o.optString("displayName"),
            emailAddress = o.optString("emailAddress"),
            incomingProtocol = enumOrDefault(o.optString("incomingProtocol"), MailProtocol.IMAP),
            incomingHost = o.optString("incomingHost"),
            incomingPort = o.optInt("incomingPort", 993),
            smtpHost = o.optString("smtpHost"),
            smtpPort = o.optInt("smtpPort", 465),
            useTls = o.optBoolean("useTls", true),
            useOAuth2 = o.optBoolean("useOAuth2", false),
            oauthProvider = o.optString("oauthProvider"),
            accentColorHex = o.optLong("accentColorHex", 0xFF1976D2L),
            quotaUsedMb = o.optInt("quotaUsedMb", 0),
            quotaTotalMb = o.optInt("quotaTotalMb", 1024),
            headersOnlyMode = o.optBoolean("headersOnlyMode", false),
            lastDiagnosticResult = o.optString("lastDiagnosticResult"),
            lastCheckedAtMs = o.optLong("lastCheckedAtMs", 0L)
        )
    }

    fun saveAccounts(items: List<MailAccount>) = writeList(KEY_ACCOUNTS, items) { a ->
        JSONObject().apply {
            put("id", a.id)
            put("displayName", a.displayName)
            put("emailAddress", a.emailAddress)
            put("incomingProtocol", a.incomingProtocol.name)
            put("incomingHost", a.incomingHost)
            put("incomingPort", a.incomingPort)
            put("smtpHost", a.smtpHost)
            put("smtpPort", a.smtpPort)
            put("useTls", a.useTls)
            put("useOAuth2", a.useOAuth2)
            put("oauthProvider", a.oauthProvider)
            put("accentColorHex", a.accentColorHex)
            put("quotaUsedMb", a.quotaUsedMb)
            put("quotaTotalMb", a.quotaTotalMb)
            put("headersOnlyMode", a.headersOnlyMode)
            put("lastDiagnosticResult", a.lastDiagnosticResult)
            put("lastCheckedAtMs", a.lastCheckedAtMs)
        }
    }

    fun loadMessages(): List<MailMessage> = readList(KEY_MESSAGES) { o ->
        val attArr = o.optJSONArray("attachmentNames") ?: JSONArray()
        MailMessage(
            id = o.optString("id"),
            accountId = o.optString("accountId"),
            threadId = o.optString("threadId"),
            folder = enumOrDefault(o.optString("folder"), MailFolder.INBOX),
            fromName = o.optString("fromName"),
            fromAddress = o.optString("fromAddress"),
            replyToAddress = o.optString("replyToAddress"),
            toAddresses = o.optString("toAddresses"),
            subject = o.optString("subject"),
            plainTextBody = o.optString("plainTextBody"),
            htmlBody = o.optString("htmlBody"),
            rawHeaders = o.optString("rawHeaders"),
            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
            isRead = o.optBoolean("isRead", false),
            isStarred = o.optBoolean("isStarred", false),
            isFlagged = o.optBoolean("isFlagged", false),
            isArchived = o.optBoolean("isArchived", false),
            hasAttachments = o.optBoolean("hasAttachments", false),
            attachmentNames = (0 until attArr.length()).mapNotNull { attArr.optString(it).takeIf(String::isNotBlank) },
            attachmentTotalKb = o.optInt("attachmentTotalKb", 0),
            snoozedUntilMs = o.optLong("snoozedUntilMs", 0L),
            unsubscribeUrl = o.optString("unsubscribeUrl"),
            isEncryptedPgp = o.optBoolean("isEncryptedPgp", false),
            isSignedSmime = o.optBoolean("isSignedSmime", false)
        )
    }

    fun saveMessages(items: List<MailMessage>) = writeList(KEY_MESSAGES, items.take(300)) { m ->
        JSONObject().apply {
            put("id", m.id)
            put("accountId", m.accountId)
            put("threadId", m.threadId)
            put("folder", m.folder.name)
            put("fromName", m.fromName)
            put("fromAddress", m.fromAddress)
            put("replyToAddress", m.replyToAddress)
            put("toAddresses", m.toAddresses)
            put("subject", m.subject)
            put("plainTextBody", m.plainTextBody)
            put("htmlBody", m.htmlBody)
            put("rawHeaders", m.rawHeaders)
            put("timestampMs", m.timestampMs)
            put("isRead", m.isRead)
            put("isStarred", m.isStarred)
            put("isFlagged", m.isFlagged)
            put("isArchived", m.isArchived)
            put("hasAttachments", m.hasAttachments)
            put("attachmentNames", JSONArray(m.attachmentNames))
            put("attachmentTotalKb", m.attachmentTotalKb)
            put("snoozedUntilMs", m.snoozedUntilMs)
            put("unsubscribeUrl", m.unsubscribeUrl)
            put("isEncryptedPgp", m.isEncryptedPgp)
            put("isSignedSmime", m.isSignedSmime)
        }
    }

    fun loadFilterRules(): List<MailFilterRule> = readList(KEY_FILTERS) { o ->
        MailFilterRule(
            id = o.optString("id"),
            name = o.optString("name"),
            matchField = o.optString("matchField", "subject"),
            keyword = o.optString("keyword"),
            targetFolder = enumOrDefault(o.optString("targetFolder"), MailFolder.ARCHIVE),
            markAsRead = o.optBoolean("markAsRead", false),
            enabled = o.optBoolean("enabled", true)
        )
    }

    fun saveFilterRules(items: List<MailFilterRule>) = writeList(KEY_FILTERS, items) { r ->
        JSONObject().apply {
            put("id", r.id)
            put("name", r.name)
            put("matchField", r.matchField)
            put("keyword", r.keyword)
            put("targetFolder", r.targetFolder.name)
            put("markAsRead", r.markAsRead)
            put("enabled", r.enabled)
        }
    }

    fun loadSignatures(): List<MailSignature> {
        val list = readList(KEY_SIGNATURES) { o ->
            MailSignature(
                id = o.optString("id"),
                name = o.optString("name"),
                content = o.optString("content"),
                isDefault = o.optBoolean("isDefault", false)
            )
        }
        return list.ifEmpty {
            listOf(MailSignature("sig_default", "Standar", "Dikirim dari WBroser", true))
        }
    }

    fun saveSignatures(items: List<MailSignature>) = writeList(KEY_SIGNATURES, items) { s ->
        JSONObject().apply {
            put("id", s.id)
            put("name", s.name)
            put("content", s.content)
            put("isDefault", s.isDefault)
        }
    }

    fun loadDraft(): MailDraft? {
        val raw = prefs.getString(KEY_DRAFT, null) ?: return null
        return try {
            val o = JSONObject(raw)
            val attArr = o.optJSONArray("attachmentNames") ?: JSONArray()
            MailDraft(
                id = o.optString("id"),
                accountId = o.optString("accountId"),
                to = o.optString("to"),
                subject = o.optString("subject"),
                body = o.optString("body"),
                useMarkdown = o.optBoolean("useMarkdown", false),
                signatureId = o.optString("signatureId").takeIf(String::isNotBlank),
                attachmentNames = (0 until attArr.length()).mapNotNull { attArr.optString(it).takeIf(String::isNotBlank) },
                attachmentTotalKb = o.optInt("attachmentTotalKb", 0),
                updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveDraft(draft: MailDraft?) {
        if (draft == null) {
            prefs.edit().remove(KEY_DRAFT).apply()
            return
        }
        val o = JSONObject().apply {
            put("id", draft.id)
            put("accountId", draft.accountId)
            put("to", draft.to)
            put("subject", draft.subject)
            put("body", draft.body)
            put("useMarkdown", draft.useMarkdown)
            put("signatureId", draft.signatureId.orEmpty())
            put("attachmentNames", JSONArray(draft.attachmentNames))
            put("attachmentTotalKb", draft.attachmentTotalKb)
            put("updatedAtMs", draft.updatedAtMs)
        }
        prefs.edit().putString(KEY_DRAFT, o.toString()).apply()
    }

    fun loadCalendars(): List<CalendarAccount> {
        val list = readList(KEY_CALENDARS) { o ->
            CalendarAccount(
                id = o.optString("id"),
                name = o.optString("name"),
                calDavUrl = o.optString("calDavUrl"),
                cardDavUrl = o.optString("cardDavUrl"),
                colorHex = o.optLong("colorHex", 0xFF00796BL),
                isVisible = o.optBoolean("isVisible", true),
                isPrimary = o.optBoolean("isPrimary", false)
            )
        }
        return list.ifEmpty {
            listOf(CalendarAccount("cal_local", "Kalender Pribadi", colorHex = 0xFF00796BL, isPrimary = true))
        }
    }

    fun saveCalendars(items: List<CalendarAccount>) = writeList(KEY_CALENDARS, items) { c ->
        JSONObject().apply {
            put("id", c.id)
            put("name", c.name)
            put("calDavUrl", c.calDavUrl)
            put("cardDavUrl", c.cardDavUrl)
            put("colorHex", c.colorHex)
            put("isVisible", c.isVisible)
            put("isPrimary", c.isPrimary)
        }
    }

    fun loadEvents(): List<CalendarEvent> = readList(KEY_EVENTS) { o ->
        CalendarEvent(
            id = o.optString("id"),
            calendarId = o.optString("calendarId"),
            title = o.optString("title"),
            description = o.optString("description"),
            location = o.optString("location"),
            meetingUrl = o.optString("meetingUrl"),
            startTimeMs = o.optLong("startTimeMs"),
            endTimeMs = o.optLong("endTimeMs"),
            isAllDay = o.optBoolean("isAllDay", false),
            timezoneId = o.optString("timezoneId", java.util.TimeZone.getDefault().id),
            recurrence = enumOrDefault(o.optString("recurrence"), RecurrenceRule.NONE),
            reminderMinutesBefore = o.optInt("reminderMinutesBefore", 15),
            isBusy = o.optBoolean("isBusy", true),
            pendingSync = o.optBoolean("pendingSync", false)
        )
    }

    fun saveEvents(items: List<CalendarEvent>) = writeList(KEY_EVENTS, items) { e ->
        JSONObject().apply {
            put("id", e.id)
            put("calendarId", e.calendarId)
            put("title", e.title)
            put("description", e.description)
            put("location", e.location)
            put("meetingUrl", e.meetingUrl)
            put("startTimeMs", e.startTimeMs)
            put("endTimeMs", e.endTimeMs)
            put("isAllDay", e.isAllDay)
            put("timezoneId", e.timezoneId)
            put("recurrence", e.recurrence.name)
            put("reminderMinutesBefore", e.reminderMinutesBefore)
            put("isBusy", e.isBusy)
            put("pendingSync", e.pendingSync)
        }
    }

    fun loadContactGroups(): List<ContactGroup> {
        val list = readList(KEY_CONTACT_GROUPS) { o ->
            ContactGroup(id = o.optString("id"), name = o.optString("name"))
        }
        return list.ifEmpty {
            listOf(
                ContactGroup("grp_family", "Keluarga"),
                ContactGroup("grp_work", "Pekerjaan")
            )
        }
    }

    fun saveContactGroups(items: List<ContactGroup>) = writeList(KEY_CONTACT_GROUPS, items) { g ->
        JSONObject().apply {
            put("id", g.id)
            put("name", g.name)
        }
    }

    fun loadContacts(): List<ContactRecord> = readList(KEY_CONTACTS) { o ->
        ContactRecord(
            id = o.optString("id"),
            fullName = o.optString("fullName"),
            email = o.optString("email"),
            phone = o.optString("phone"),
            organization = o.optString("organization"),
            birthdayMmDd = o.optString("birthdayMmDd"),
            notes = o.optString("notes"),
            groupId = o.optString("groupId")
        )
    }

    fun saveContacts(items: List<ContactRecord>) = writeList(KEY_CONTACTS, items) { c ->
        JSONObject().apply {
            put("id", c.id)
            put("fullName", c.fullName)
            put("email", c.email)
            put("phone", c.phone)
            put("organization", c.organization)
            put("birthdayMmDd", c.birthdayMmDd)
            put("notes", c.notes)
            put("groupId", c.groupId)
        }
    }

    fun loadFeedSources(): List<FeedSource> = readList(KEY_FEED_SOURCES) { o ->
        FeedSource(
            id = o.optString("id"),
            title = o.optString("title"),
            url = o.optString("url"),
            folder = o.optString("folder", "Umum"),
            feedType = enumOrDefault(o.optString("feedType"), FeedType.RSS2),
            refreshIntervalMinutes = o.optInt("refreshIntervalMinutes", 60),
            fetchFullContent = o.optBoolean("fetchFullContent", false),
            isPodcast = o.optBoolean("isPodcast", false),
            failureCount = o.optInt("failureCount", 0),
            lastError = o.optString("lastError"),
            lastFetchedAtMs = o.optLong("lastFetchedAtMs", 0L)
        )
    }

    fun saveFeedSources(items: List<FeedSource>) = writeList(KEY_FEED_SOURCES, items) { f ->
        JSONObject().apply {
            put("id", f.id)
            put("title", f.title)
            put("url", f.url)
            put("folder", f.folder)
            put("feedType", f.feedType.name)
            put("refreshIntervalMinutes", f.refreshIntervalMinutes)
            put("fetchFullContent", f.fetchFullContent)
            put("isPodcast", f.isPodcast)
            put("failureCount", f.failureCount)
            put("lastError", f.lastError)
            put("lastFetchedAtMs", f.lastFetchedAtMs)
        }
    }

    fun loadFeedArticles(): List<FeedArticle> = readList(KEY_FEED_ARTICLES) { o ->
        FeedArticle(
            id = o.optString("id"),
            sourceId = o.optString("sourceId"),
            sourceTitle = o.optString("sourceTitle"),
            folder = o.optString("folder"),
            title = o.optString("title"),
            link = o.optString("link"),
            summary = o.optString("summary"),
            content = o.optString("content"),
            author = o.optString("author"),
            publishedAtMs = o.optLong("publishedAtMs", System.currentTimeMillis()),
            guidHash = o.optString("guidHash"),
            isRead = o.optBoolean("isRead", false),
            isStarred = o.optBoolean("isStarred", false),
            enclosureUrl = o.optString("enclosureUrl"),
            enclosureType = o.optString("enclosureType"),
            imageUrl = o.optString("imageUrl")
        )
    }

    fun saveFeedArticles(items: List<FeedArticle>) = writeList(KEY_FEED_ARTICLES, items.take(400)) { a ->
        JSONObject().apply {
            put("id", a.id)
            put("sourceId", a.sourceId)
            put("sourceTitle", a.sourceTitle)
            put("folder", a.folder)
            put("title", a.title)
            put("link", a.link)
            put("summary", a.summary)
            put("content", a.content)
            put("author", a.author)
            put("publishedAtMs", a.publishedAtMs)
            put("guidHash", a.guidHash)
            put("isRead", a.isRead)
            put("isStarred", a.isStarred)
            put("enclosureUrl", a.enclosureUrl)
            put("enclosureType", a.enclosureType)
            put("imageUrl", a.imageUrl)
        }
    }

    fun loadChatRooms(): List<ChatRoomConfig> = readList(KEY_CHAT_ROOMS) { o ->
        ChatRoomConfig(
            id = o.optString("id"),
            protocol = o.optString("protocol", "XMPP"),
            serverHost = o.optString("serverHost"),
            port = o.optInt("port", 5222),
            roomName = o.optString("roomName"),
            nickname = o.optString("nickname"),
            useTls = o.optBoolean("useTls", true),
            notes = o.optString("notes")
        )
    }

    fun saveChatRooms(items: List<ChatRoomConfig>) = writeList(KEY_CHAT_ROOMS, items) { r ->
        JSONObject().apply {
            put("id", r.id)
            put("protocol", r.protocol)
            put("serverHost", r.serverHost)
            put("port", r.port)
            put("roomName", r.roomName)
            put("nickname", r.nickname)
            put("useTls", r.useTls)
            put("notes", r.notes)
        }
    }

    private inline fun <T> readList(key: String, parser: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx -> arr.optJSONObject(idx)?.let(parser) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private inline fun <T> writeList(key: String, items: List<T>, serializer: (T) -> JSONObject) {
        val arr = JSONArray()
        items.forEach { arr.put(serializer(it)) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(raw: String, fallback: E): E =
        runCatching { enumValueOf<E>(raw) }.getOrDefault(fallback)

    companion object {
        private const val KEY_SETTINGS = "settings"
        private const val KEY_ACCOUNTS = "accounts"
        private const val KEY_MESSAGES = "messages"
        private const val KEY_FILTERS = "filters"
        private const val KEY_SIGNATURES = "signatures"
        private const val KEY_DRAFT = "active_draft"
        private const val KEY_CALENDARS = "calendars"
        private const val KEY_EVENTS = "events"
        private const val KEY_CONTACT_GROUPS = "contact_groups"
        private const val KEY_CONTACTS = "contacts"
        private const val KEY_FEED_SOURCES = "feed_sources"
        private const val KEY_FEED_ARTICLES = "feed_articles"
        private const val KEY_CHAT_ROOMS = "chat_rooms"
    }
}
