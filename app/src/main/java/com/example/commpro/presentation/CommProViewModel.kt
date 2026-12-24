package com.example.commpro.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.commpro.data.CommProRepository
import com.example.commpro.domain.AutoPurgeDays
import com.example.commpro.domain.CalendarAccount
import com.example.commpro.domain.CalendarEvent
import com.example.commpro.domain.ChatRoomConfig
import com.example.commpro.domain.CommProEngine
import com.example.commpro.domain.CommProSettings
import com.example.commpro.domain.CommProUiState
import com.example.commpro.domain.CommSectionTab
import com.example.commpro.domain.ContactGroup
import com.example.commpro.domain.ContactRecord
import com.example.commpro.domain.FeedArticle
import com.example.commpro.domain.FeedSource
import com.example.commpro.domain.FeedType
import com.example.commpro.domain.MailAccount
import com.example.commpro.domain.MailDraft
import com.example.commpro.domain.MailFilterRule
import com.example.commpro.domain.MailFolder
import com.example.commpro.domain.MailMessage
import com.example.commpro.domain.MailProtocol
import com.example.commpro.domain.MailSignature
import com.example.commpro.domain.PendingSendState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class CommProViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = CommProRepository(application.applicationContext)

    private val _state = MutableStateFlow(
        CommProUiState(
            settings = repo.loadSettings(),
            accounts = repo.loadAccounts(),
            messages = repo.loadMessages(),
            filterRules = repo.loadFilterRules(),
            signatures = repo.loadSignatures(),
            activeDraft = repo.loadDraft(),
            calendars = repo.loadCalendars(),
            events = repo.loadEvents(),
            contacts = repo.loadContacts(),
            contactGroups = repo.loadContactGroups(),
            feedSources = repo.loadFeedSources(),
            feedArticles = repo.loadFeedArticles(),
            chatRooms = repo.loadChatRooms()
        )
    )
    val state: StateFlow<CommProUiState> = _state.asStateFlow()

    private var undoSendJob: Job? = null

    init {
        autoPurgeReadFeedHistory()
    }

    fun selectTab(tab: CommSectionTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun showStatus(msg: String?) {
        _state.update { it.copy(lastStatusMessage = msg) }
    }

    fun updateSettings(transform: (CommProSettings) -> CommProSettings) {
        val next = transform(_state.value.settings)
        repo.saveSettings(next)
        _state.update { it.copy(settings = next) }
        if (next.rssAutoPurge != AutoPurgeDays.NEVER) {
            autoPurgeReadFeedHistory()
        }
    }

    fun setUnifiedSearchQuery(q: String) {
        _state.update { it.copy(unifiedSearchQuery = q) }
    }

    // ---- Mail Accounts ----

    fun addMailAccount(
        displayName: String,
        email: String,
        protocol: MailProtocol,
        incomingHost: String,
        incomingPort: Int,
        smtpHost: String,
        smtpPort: Int,
        useTls: Boolean,
        useOAuth2: Boolean,
        oauthProvider: String,
        accentColorHex: Long
    ) {
        val cleanEmail = email.trim()
        if (!CommProEngine.isValidEmail(cleanEmail)) {
            showStatus("Alamat email tidak valid.")
            return
        }
        val account = MailAccount(
            id = "acc_${UUID.randomUUID().toString().take(8)}",
            displayName = displayName.trim().ifBlank { cleanEmail.substringBefore('@') },
            emailAddress = cleanEmail,
            incomingProtocol = protocol,
            incomingHost = incomingHost.trim(),
            incomingPort = incomingPort.coerceIn(1, 65535),
            smtpHost = smtpHost.trim(),
            smtpPort = smtpPort.coerceIn(1, 65535),
            useTls = useTls,
            useOAuth2 = useOAuth2,
            oauthProvider = oauthProvider.trim(),
            accentColorHex = accentColorHex,
            headersOnlyMode = _state.value.settings.headersOnlyDefault
        )
        val next = _state.value.accounts + account
        repo.saveAccounts(next)
        _state.update { it.copy(accounts = next, lastStatusMessage = "Akun ${account.emailAddress} tersimpan (tanpa menyimpan kata sandi).") }
    }

    fun removeMailAccount(accountId: String) {
        val nextAccounts = _state.value.accounts.filterNot { it.id == accountId }
        val nextMsgs = _state.value.messages.filterNot { it.accountId == accountId }
        repo.saveAccounts(nextAccounts)
        repo.saveMessages(nextMsgs)
        _state.update {
            it.copy(
                accounts = nextAccounts,
                messages = nextMsgs,
                selectedAccountId = if (it.selectedAccountId == accountId) null else it.selectedAccountId,
                lastStatusMessage = "Akun dihapus."
            )
        }
    }

    fun testAccountConnection(accountId: String) {
        val acc = _state.value.accounts.firstOrNull { it.id == accountId } ?: return
        if (acc.incomingHost.isBlank()) {
            showStatus("Host server belum diatur untuk ${acc.displayName}.")
            return
        }
        _state.update { it.copy(isTestingConnection = true) }
        viewModelScope.launch {
            val (inOk, inMsg) = withContext(Dispatchers.IO) {
                CommProEngine.testServerReachable(acc.incomingHost, acc.incomingPort, acc.useTls)
            }
            val smtpMsg = if (acc.smtpHost.isNotBlank()) {
                val (_, sMsg) = withContext(Dispatchers.IO) {
                    CommProEngine.testServerReachable(acc.smtpHost, acc.smtpPort, acc.useTls)
                }
                " | SMTP: $sMsg"
            } else ""
            val summary = "${acc.incomingProtocol.label}: $inMsg$smtpMsg"
            val next = _state.value.accounts.map {
                if (it.id == accountId) it.copy(
                    lastDiagnosticResult = summary,
                    lastCheckedAtMs = System.currentTimeMillis()
                ) else it
            }
            repo.saveAccounts(next)
            _state.update {
                it.copy(
                    accounts = next,
                    isTestingConnection = false,
                    lastStatusMessage = if (inOk) "Diagnostik selesai: server terjangkau." else "Diagnostik selesai: server tidak terjangkau."
                )
            }
        }
    }

    // ---- Mail Messages / Composer / Filters ----

    fun selectAccount(accountId: String?) {
        _state.update { it.copy(selectedAccountId = accountId) }
    }

    fun selectFolder(folder: MailFolder) {
        _state.update { it.copy(selectedFolder = folder) }
    }

    fun setMailSearch(query: String) {
        _state.update { it.copy(mailSearchQuery = query) }
    }

    fun toggleMailOnlyFlagged() {
        _state.update { it.copy(mailOnlyFlagged = !it.mailOnlyFlagged) }
    }

    fun toggleThreadGrouping() {
        _state.update { it.copy(threadGroupingEnabled = !it.threadGroupingEnabled) }
    }

    fun toggleMessageRead(msgId: String) = updateMessage(msgId) { it.copy(isRead = !it.isRead) }
    fun markMessageRead(msgId: String) = updateMessage(msgId) { it.copy(isRead = true) }
    fun toggleMessageStar(msgId: String) = updateMessage(msgId) { it.copy(isStarred = !it.isStarred) }
    fun toggleMessageFlag(msgId: String) = updateMessage(msgId) { it.copy(isFlagged = !it.isFlagged) }

    fun archiveMessage(msgId: String) = updateMessage(msgId) {
        it.copy(folder = MailFolder.ARCHIVE, isArchived = true)
    }

    fun moveMessageToFolder(msgId: String, folder: MailFolder) = updateMessage(msgId) {
        it.copy(folder = folder, isArchived = folder == MailFolder.ARCHIVE)
    }

    fun snoozeMessage(msgId: String, hoursFromNow: Int) {
        val until = System.currentTimeMillis() + hoursFromNow * 3_600_000L
        updateMessage(msgId) { it.copy(snoozedUntilMs = until) }
        showStatus("Pesan ditunda selama $hoursFromNow jam.")
    }

    fun deleteMessagePermanently(msgId: String) {
        val next = _state.value.messages.filterNot { it.id == msgId }
        repo.saveMessages(next)
        _state.update { it.copy(messages = next, lastStatusMessage = "Pesan dihapus dari cache lokal.") }
    }

    private fun updateMessage(msgId: String, transform: (MailMessage) -> MailMessage) {
        val next = _state.value.messages.map { if (it.id == msgId) transform(it) else it }
        repo.saveMessages(next)
        _state.update { it.copy(messages = next) }
    }

    fun saveDraft(draft: MailDraft) {
        val updated = draft.copy(updatedAtMs = System.currentTimeMillis())
        repo.saveDraft(updated)
        _state.update { it.copy(activeDraft = updated) }
    }

    fun clearDraft() {
        repo.saveDraft(null)
        _state.update { it.copy(activeDraft = null) }
    }

    fun queueSendMail(accountId: String, to: String, subject: String, body: String) {
        val cleanTo = to.trim()
        if (cleanTo.isBlank() || !cleanTo.split(',').all { CommProEngine.isValidEmail(it.trim()) }) {
            showStatus("Masukkan alamat tujuan email yang valid.")
            return
        }
        val delaySec = _state.value.settings.undoSendDelaySeconds.coerceIn(5, 30)
        undoSendJob?.cancel()
        _state.update {
            it.copy(pendingSend = PendingSendState(accountId, cleanTo, subject.trim(), body, delaySec))
        }
        undoSendJob = viewModelScope.launch {
            var remaining = delaySec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { st ->
                    st.copy(pendingSend = st.pendingSend?.copy(secondsRemaining = remaining))
                }
            }
            finalizeSendMail()
        }
    }

    fun cancelPendingSend() {
        undoSendJob?.cancel()
        undoSendJob = null
        val pending = _state.value.pendingSend ?: return
        val draft = MailDraft(
            id = "dr_${UUID.randomUUID().toString().take(8)}",
            accountId = pending.accountId,
            to = pending.to,
            subject = pending.subject,
            body = pending.body
        )
        repo.saveDraft(draft)
        _state.update {
            it.copy(
                pendingSend = null,
                activeDraft = draft,
                lastStatusMessage = "Pengiriman dibatalkan dan dikembalikan ke Draf."
            )
        }
    }

    private fun finalizeSendMail() {
        val pending = _state.value.pendingSend ?: return
        val acc = _state.value.accounts.firstOrNull { it.id == pending.accountId }
        val sentMsg = MailMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            accountId = acc?.id ?: "local",
            threadId = "thr_${CommProEngine.sha256Short(pending.subject.lowercase())}",
            folder = MailFolder.SENT,
            fromName = acc?.displayName ?: "Saya",
            fromAddress = acc?.emailAddress ?: "lokal@wbroser.local",
            toAddresses = pending.to,
            subject = pending.subject.ifBlank { "(Tanpa Subjek)" },
            plainTextBody = pending.body,
            timestampMs = System.currentTimeMillis(),
            isRead = true,
            isEncryptedPgp = _state.value.settings.pgpEnabled,
            isSignedSmime = _state.value.settings.smimeEnabled
        )
        val next = listOf(sentMsg) + _state.value.messages
        repo.saveMessages(next)
        repo.saveDraft(null)
        _state.update {
            it.copy(
                messages = next,
                activeDraft = null,
                pendingSend = null,
                lastStatusMessage = "Pesan disimpan ke folder Terkirim (antrean SMTP lokal)."
            )
        }
    }

    fun importLocalNewsletterToFeed(msgId: String) {
        val msg = _state.value.messages.firstOrNull { it.id == msgId } ?: return
        val article = CommProEngine.convertNewsletterMailToFeedArticle(msg)
        if (_state.value.feedArticles.any { it.guidHash == article.guidHash }) {
            showStatus("Buletin ini sudah ada di Pembaca RSS.")
            return
        }
        val next = listOf(article) + _state.value.feedArticles
        repo.saveFeedArticles(next)
        _state.update { it.copy(feedArticles = next, lastStatusMessage = "Buletin dikirim ke folder RSS 'Buletin'.") }
    }

    fun addFilterRule(name: String, field: String, keyword: String, folder: MailFolder, markRead: Boolean) {
        if (keyword.isBlank()) return
        val rule = MailFilterRule(
            id = "flt_${UUID.randomUUID().toString().take(6)}",
            name = name.trim().ifBlank { "Aturan $keyword" },
            matchField = field,
            keyword = keyword.trim(),
            targetFolder = folder,
            markAsRead = markRead
        )
        val nextRules = _state.value.filterRules + rule
        val nextMsgs = _state.value.messages.map { CommProEngine.applyFilterRules(it, listOf(rule)) }
        repo.saveFilterRules(nextRules)
        repo.saveMessages(nextMsgs)
        _state.update { it.copy(filterRules = nextRules, messages = nextMsgs, lastStatusMessage = "Aturan filter ditambahkan.") }
    }

    fun removeFilterRule(ruleId: String) {
        val next = _state.value.filterRules.filterNot { it.id == ruleId }
        repo.saveFilterRules(next)
        _state.update { it.copy(filterRules = next) }
    }

    fun addSignature(name: String, content: String, setDefault: Boolean) {
        if (content.isBlank()) return
        val sig = MailSignature(
            id = "sig_${UUID.randomUUID().toString().take(6)}",
            name = name.trim().ifBlank { "Tanda Tangan" },
            content = content.trim(),
            isDefault = setDefault
        )
        val next = (if (setDefault) _state.value.signatures.map { it.copy(isDefault = false) } else _state.value.signatures) + sig
        repo.saveSignatures(next)
        _state.update { it.copy(signatures = next, lastStatusMessage = "Tanda tangan disimpan.") }
    }

    fun exportAllMailMbox(): String = CommProEngine.exportMessagesToMbox(_state.value.messages)

    fun exportMessageEml(msgId: String): String? =
        _state.value.messages.firstOrNull { it.id == msgId }?.let { CommProEngine.exportMessageToEml(it) }

    // ---- Calendar & Contacts ----

    fun setCalendarSearch(q: String) {
        _state.update { it.copy(calendarSearchQuery = q) }
    }

    fun addCalendarAccount(name: String, calDavUrl: String, cardDavUrl: String, colorHex: Long) {
        if (name.isBlank()) return
        val cal = CalendarAccount(
            id = "cal_${UUID.randomUUID().toString().take(6)}",
            name = name.trim(),
            calDavUrl = calDavUrl.trim(),
            cardDavUrl = cardDavUrl.trim(),
            colorHex = colorHex
        )
        val next = _state.value.calendars + cal
        repo.saveCalendars(next)
        _state.update { it.copy(calendars = next, lastStatusMessage = "Kalender '${cal.name}' ditambahkan.") }
    }

    fun toggleCalendarVisibility(calendarId: String) {
        val next = _state.value.calendars.map {
            if (it.id == calendarId) it.copy(isVisible = !it.isVisible) else it
        }
        repo.saveCalendars(next)
        _state.update { it.copy(calendars = next) }
    }

    fun quickAddNaturalEvent(input: String) {
        val targetCal = _state.value.calendars.firstOrNull { it.isPrimary }?.id
            ?: _state.value.calendars.firstOrNull()?.id
            ?: "cal_local"
        val ev = CommProEngine.parseNaturalCalendarInput(input, targetCal)
        if (ev == null) {
            showStatus("Ketik acara misalnya: Rapat Proyek 25/12 10:00")
            return
        }
        val next = (listOf(ev) + _state.value.events).sortedBy { it.startTimeMs }
        repo.saveEvents(next)
        _state.update { it.copy(events = next, lastStatusMessage = "Acara '${ev.title}' ditambahkan.") }
    }

    fun addCalendarEvent(event: CalendarEvent) {
        val detected = event.copy(
            meetingUrl = event.meetingUrl.ifBlank { CommProEngine.detectMeetingUrl("${event.description} ${event.location}") }
        )
        val next = (listOf(detected) + _state.value.events).sortedBy { it.startTimeMs }
        repo.saveEvents(next)
        _state.update { it.copy(events = next, lastStatusMessage = "Acara '${detected.title}' disimpan.") }
    }

    fun duplicateEvent(eventId: String) {
        val src = _state.value.events.firstOrNull { it.id == eventId } ?: return
        val copy = src.copy(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            title = "${src.title} (Salinan)",
            startTimeMs = src.startTimeMs + 86_400_000L,
            endTimeMs = src.endTimeMs + 86_400_000L
        )
        val next = (_state.value.events + copy).sortedBy { it.startTimeMs }
        repo.saveEvents(next)
        _state.update { it.copy(events = next, lastStatusMessage = "Acara diduplikasi ke hari berikutnya.") }
    }

    fun deleteEvent(eventId: String) {
        val next = _state.value.events.filterNot { it.id == eventId }
        repo.saveEvents(next)
        _state.update { it.copy(events = next) }
    }

    fun exportIcs(): String = CommProEngine.exportEventsToIcs(_state.value.events)

    fun importIcs(raw: String) {
        val targetCal = _state.value.calendars.firstOrNull()?.id ?: "cal_local"
        val imported = CommProEngine.importEventsFromIcs(raw, targetCal)
        if (imported.isEmpty()) {
            showStatus("Tidak ada acara valid di berkas ICS.")
            return
        }
        val next = (_state.value.events + imported).sortedBy { it.startTimeMs }
        repo.saveEvents(next)
        _state.update { it.copy(events = next, lastStatusMessage = "${imported.size} acara diimpor dari ICS.") }
    }

    fun selectContactGroup(groupId: String?) {
        _state.update { it.copy(selectedContactGroupId = groupId) }
    }

    fun addContactGroup(name: String) {
        if (name.isBlank()) return
        val next = _state.value.contactGroups + ContactGroup("grp_${UUID.randomUUID().toString().take(6)}", name.trim())
        repo.saveContactGroups(next)
        _state.update { it.copy(contactGroups = next) }
    }

    fun addContact(contact: ContactRecord) {
        if (contact.fullName.isBlank()) return
        val next = (_state.value.contacts + contact).sortedBy { it.fullName.lowercase() }
        repo.saveContacts(next)
        _state.update { it.copy(contacts = next, lastStatusMessage = "Kontak '${contact.fullName}' disimpan.") }
    }

    fun deleteContact(contactId: String) {
        val next = _state.value.contacts.filterNot { it.id == contactId }
        repo.saveContacts(next)
        _state.update { it.copy(contacts = next) }
    }

    fun mergeDuplicateContacts() {
        val (merged, removed) = CommProEngine.mergeDuplicateContacts(_state.value.contacts)
        repo.saveContacts(merged)
        _state.update {
            it.copy(
                contacts = merged,
                lastStatusMessage = if (removed > 0) "$removed kontak ganda berhasil digabungkan." else "Tidak ditemukan kontak ganda."
            )
        }
    }

    fun exportVcf(): String = CommProEngine.exportContactsToVcf(_state.value.contacts)

    fun importVcf(raw: String) {
        val imported = CommProEngine.importContactsFromVcf(raw)
        if (imported.isEmpty()) {
            showStatus("Tidak ada kontak valid di berkas vCard.")
            return
        }
        val next = (_state.value.contacts + imported).sortedBy { it.fullName.lowercase() }
        repo.saveContacts(next)
        _state.update { it.copy(contacts = next, lastStatusMessage = "${imported.size} kontak diimpor dari vCard.") }
    }

    // ---- RSS / Atom / JSON Feeds ----

    fun selectFeedFolder(folder: String?) {
        _state.update { it.copy(selectedFeedFolder = folder) }
    }

    fun setFeedSearch(q: String) {
        _state.update { it.copy(feedSearchQuery = q) }
    }

    fun toggleFeedUnreadOnly() {
        _state.update { it.copy(feedUnreadOnly = !it.feedUnreadOnly) }
    }

    fun toggleFeedStarredOnly() {
        _state.update { it.copy(feedStarredOnly = !it.feedStarredOnly) }
    }

    fun toggleFeedZenMode() {
        _state.update { it.copy(feedZenMode = !it.feedZenMode) }
    }

    fun addFeedSource(title: String, url: String, folder: String, refreshMinutes: Int, isPodcast: Boolean) {
        val cleanUrl = url.trim()
        if (!CommProEngine.isSafeWebUrl(cleanUrl)) {
            showStatus("URL feed harus menggunakan http:// atau https://.")
            return
        }
        val src = FeedSource(
            id = "src_${CommProEngine.sha256Short(cleanUrl)}",
            title = title.trim().ifBlank { cleanUrl.substringAfter("://").substringBefore('/') },
            url = cleanUrl,
            folder = folder.trim().ifBlank { "Umum" },
            feedType = if (cleanUrl.endsWith(".json", true)) FeedType.JSON_FEED else FeedType.RSS2,
            refreshIntervalMinutes = refreshMinutes.coerceIn(15, 1440),
            isPodcast = isPodcast
        )
        if (_state.value.feedSources.any { it.url == src.url }) {
            showStatus("Feed ini sudah ada dalam daftar langganan.")
            return
        }
        val next = _state.value.feedSources + src
        repo.saveFeedSources(next)
        _state.update { it.copy(feedSources = next, lastStatusMessage = "Feed '${src.title}' ditambahkan.") }
        refreshFeedSource(src.id)
    }

    fun removeFeedSource(sourceId: String) {
        val nextSources = _state.value.feedSources.filterNot { it.id == sourceId }
        val nextArticles = _state.value.feedArticles.filterNot { it.sourceId == sourceId }
        repo.saveFeedSources(nextSources)
        repo.saveFeedArticles(nextArticles)
        _state.update { it.copy(feedSources = nextSources, feedArticles = nextArticles) }
    }

    fun refreshAllFeeds() {
        val sources = _state.value.feedSources
        if (sources.isEmpty()) {
            showStatus("Tambahkan URL RSS/Atom/JSON Feed terlebih dahulu.")
            return
        }
        _state.update { it.copy(isRefreshingFeeds = true) }
        viewModelScope.launch {
            var addedTotal = 0
            var failedTotal = 0
            val existingHashes = _state.value.feedArticles.map { it.guidHash }.toMutableSet()
            val newArticles = mutableListOf<FeedArticle>()
            val updatedSources = mutableListOf<FeedSource>()

            for (src in sources) {
                val res = fetchSingleFeed(src)
                if (res.isSuccess) {
                    val (feedType, items) = res.getOrThrow()
                    val fresh = items.filter { existingHashes.add(it.guidHash) }
                    addedTotal += fresh.size
                    newArticles.addAll(fresh)
                    updatedSources.add(
                        src.copy(
                            feedType = feedType,
                            failureCount = 0,
                            lastError = "",
                            lastFetchedAtMs = System.currentTimeMillis()
                        )
                    )
                } else {
                    failedTotal++
                    updatedSources.add(
                        src.copy(
                            failureCount = src.failureCount + 1,
                            lastError = res.exceptionOrNull()?.message ?: "Gagal memuat"
                        )
                    )
                }
            }

            val mergedArticles = (newArticles + _state.value.feedArticles)
                .sortedByDescending { it.publishedAtMs }
                .take(400)
            repo.saveFeedSources(updatedSources)
            repo.saveFeedArticles(mergedArticles)
            _state.update {
                it.copy(
                    feedSources = updatedSources,
                    feedArticles = mergedArticles,
                    isRefreshingFeeds = false,
                    lastStatusMessage = "Sinkronisasi selesai: $addedTotal artikel baru" +
                        if (failedTotal > 0) ", $failedTotal feed gagal." else "."
                )
            }
        }
    }

    fun refreshFeedSource(sourceId: String) {
        val src = _state.value.feedSources.firstOrNull { it.id == sourceId } ?: return
        _state.update { it.copy(isRefreshingFeeds = true) }
        viewModelScope.launch {
            val res = fetchSingleFeed(src)
            if (res.isSuccess) {
                val (feedType, items) = res.getOrThrow()
                val existingHashes = _state.value.feedArticles.map { it.guidHash }.toMutableSet()
                val fresh = items.filter { existingHashes.add(it.guidHash) }
                val updatedSources = _state.value.feedSources.map {
                    if (it.id == sourceId) it.copy(
                        feedType = feedType,
                        failureCount = 0,
                        lastError = "",
                        lastFetchedAtMs = System.currentTimeMillis()
                    ) else it
                }
                val mergedArticles = (fresh + _state.value.feedArticles)
                    .sortedByDescending { it.publishedAtMs }
                    .take(400)
                repo.saveFeedSources(updatedSources)
                repo.saveFeedArticles(mergedArticles)
                _state.update {
                    it.copy(
                        feedSources = updatedSources,
                        feedArticles = mergedArticles,
                        isRefreshingFeeds = false,
                        lastStatusMessage = "${fresh.size} artikel baru dari ${src.title}."
                    )
                }
            } else {
                val err = res.exceptionOrNull()?.message ?: "Gagal memuat feed"
                val updatedSources = _state.value.feedSources.map {
                    if (it.id == sourceId) it.copy(failureCount = it.failureCount + 1, lastError = err) else it
                }
                repo.saveFeedSources(updatedSources)
                _state.update {
                    it.copy(
                        feedSources = updatedSources,
                        isRefreshingFeeds = false,
                        lastStatusMessage = "Gagal memuat ${src.title}: $err"
                    )
                }
            }
        }
    }

    private suspend fun fetchSingleFeed(source: FeedSource): Result<Pair<FeedType, List<FeedArticle>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(CommProEngine.isSafeWebUrl(source.url)) { "URL tidak valid" }
                val conn = (URL(source.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "WBroser-RSS/1.0")
                    setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/feed+json, application/xml, text/xml")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) error("HTTP $code")
                    val maxBytes = 2 * 1024 * 1024
                    val out = ByteArrayOutputStream()
                    BufferedInputStream(conn.inputStream).use { input ->
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > maxBytes) break
                            out.write(buf, 0, read)
                        }
                    }
                    val body = out.toString(Charsets.UTF_8.name())
                    CommProEngine.parseFeedPayload(source, body)
                } finally {
                    conn.disconnect()
                }
            }
        }

    fun handleAutoDiscoveredFeedsJson(jsonStr: String) {
        try {
            val cleaned = jsonStr.trim().removeSurrounding("\"").replace("\\\"", "\"")
            val arr = JSONArray(cleaned)
            if (arr.length() == 0) {
                showStatus("Tidak ditemukan tag RSS/Atom/JSON Feed pada halaman ini.")
                return
            }
            var added = 0
            val existingUrls = _state.value.feedSources.map { it.url }.toMutableSet()
            val next = _state.value.feedSources.toMutableList()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url")
                if (!CommProEngine.isSafeWebUrl(url) || !existingUrls.add(url)) continue
                val title = obj.optString("title").ifBlank { url }
                val type = obj.optString("type").lowercase()
                next.add(
                    FeedSource(
                        id = "src_${CommProEngine.sha256Short(url)}",
                        title = title,
                        url = url,
                        folder = "Terdeteksi",
                        feedType = when {
                            type.contains("atom") -> FeedType.ATOM
                            type.contains("json") -> FeedType.JSON_FEED
                            else -> FeedType.RSS2
                        }
                    )
                )
                added++
            }
            repo.saveFeedSources(next)
            _state.update {
                it.copy(
                    feedSources = next,
                    selectedTab = CommSectionTab.FEEDS,
                    lastStatusMessage = if (added > 0) "$added feed otomatis ditambahkan." else "Semua feed halaman sudah terdaftar."
                )
            }
        } catch (_: Exception) {
            showStatus("Tidak ada feed yang dapat diproses dari halaman ini.")
        }
    }

    fun markArticleRead(articleId: String) = updateArticle(articleId) { it.copy(isRead = true) }
    fun toggleArticleRead(articleId: String) = updateArticle(articleId) { it.copy(isRead = !it.isRead) }
    fun toggleArticleStar(articleId: String) = updateArticle(articleId) { it.copy(isStarred = !it.isStarred) }

    private fun updateArticle(articleId: String, transform: (FeedArticle) -> FeedArticle) {
        val next = _state.value.feedArticles.map { if (it.id == articleId) transform(it) else it }
        repo.saveFeedArticles(next)
        _state.update { it.copy(feedArticles = next) }
    }

    fun markFolderRead(folder: String?) {
        val next = _state.value.feedArticles.map {
            if (folder == null || it.folder == folder) it.copy(isRead = true) else it
        }
        repo.saveFeedArticles(next)
        _state.update {
            it.copy(
                feedArticles = next,
                lastStatusMessage = "Semua artikel ${folder ?: "di semua folder"} ditandai sudah dibaca."
            )
        }
    }

    fun addMutedKeyword(keyword: String) {
        val kw = keyword.trim()
        if (kw.isBlank()) return
        val current = _state.value.settings.rssMutedKeywords
        if (current.any { it.equals(kw, true) }) return
        updateSettings { it.copy(rssMutedKeywords = it.rssMutedKeywords + kw) }
    }

    fun removeMutedKeyword(keyword: String) {
        updateSettings { it.copy(rssMutedKeywords = it.rssMutedKeywords.filterNot { k -> k == keyword }) }
    }

    fun exportOpml(): String = CommProEngine.exportOpml(_state.value.feedSources)

    fun importOpml(raw: String) {
        val imported = CommProEngine.importOpml(raw)
        if (imported.isEmpty()) {
            showStatus("Tidak ada feed valid di berkas OPML.")
            return
        }
        val existingUrls = _state.value.feedSources.map { it.url }.toSet()
        val fresh = imported.filterNot { it.url in existingUrls }
        val next = _state.value.feedSources + fresh
        repo.saveFeedSources(next)
        _state.update { it.copy(feedSources = next, lastStatusMessage = "${fresh.size} langganan diimpor dari OPML.") }
    }

    private fun autoPurgeReadFeedHistory() {
        val days = _state.value.settings.rssAutoPurge.days
        if (days <= 0) return
        val cutoff = System.currentTimeMillis() - days * 86_400_000L
        val next = _state.value.feedArticles.filterNot { it.isRead && !it.isStarred && it.publishedAtMs < cutoff }
        if (next.size != _state.value.feedArticles.size) {
            repo.saveFeedArticles(next)
            _state.update { it.copy(feedArticles = next) }
        }
    }

    // ---- Optional Chat Rooms (XMPP / IRC / WebRTC P2P) ----

    fun addChatRoom(protocol: String, host: String, port: Int, room: String, nickname: String, useTls: Boolean, notes: String) {
        if (host.isBlank() || room.isBlank()) {
            showStatus("Host server dan nama ruang wajib diisi.")
            return
        }
        val cfg = ChatRoomConfig(
            id = "chat_${UUID.randomUUID().toString().take(6)}",
            protocol = protocol,
            serverHost = host.trim(),
            port = port.coerceIn(1, 65535),
            roomName = room.trim(),
            nickname = nickname.trim().ifBlank { "pengguna" },
            useTls = useTls,
            notes = notes.trim()
        )
        val next = _state.value.chatRooms + cfg
        repo.saveChatRooms(next)
        _state.update { it.copy(chatRooms = next, lastStatusMessage = "Ruang $protocol '${cfg.roomName}' tersimpan.") }
    }

    fun removeChatRoom(roomId: String) {
        val next = _state.value.chatRooms.filterNot { it.id == roomId }
        repo.saveChatRooms(next)
        _state.update { it.copy(chatRooms = next) }
    }
}
