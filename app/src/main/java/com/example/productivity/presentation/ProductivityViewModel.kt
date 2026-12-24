package com.example.productivity.presentation

import android.app.Application
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookmarkItem
import com.example.data.HOME_URL
import com.example.data.TabItem
import com.example.productivity.data.FirestoreSyncRepository
import com.example.productivity.data.ProductivityRepository
import com.example.productivity.data.authStateFlow
import com.example.productivity.domain.AutofillFormProfile
import com.example.productivity.domain.CalendarAgendaItem
import com.example.productivity.domain.CitationStyle
import com.example.productivity.domain.CloudClipboardItem
import com.example.productivity.domain.CommandMacro
import com.example.productivity.domain.EnterprisePolicyState
import com.example.productivity.domain.FormDraftRecord
import com.example.productivity.domain.KanbanColumn
import com.example.productivity.domain.OfflineSyncQueueItem
import com.example.productivity.domain.ProductivityEngine
import com.example.productivity.domain.ProductivityState
import com.example.productivity.domain.ProductivityTask
import com.example.productivity.domain.ScheduledPageEntry
import com.example.productivity.domain.SelectiveSyncConfig
import com.example.productivity.domain.SharedTeamWorkspace
import com.example.productivity.domain.SidebarNote
import com.example.productivity.domain.SnoozedTabEntry
import com.example.productivity.domain.SyncDiagnosticLog
import com.example.productivity.domain.SyncMode
import com.example.productivity.domain.TextExpanderRule
import com.example.productivity.domain.TotpEntry
import com.example.productivity.domain.UserProfileEntry
import com.example.productivity.domain.VoiceMemoItem
import com.example.productivity.domain.WebAnnotationItem
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.ServerSocket
import java.util.Calendar
import java.util.UUID

class ProductivityViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val localRepo = ProductivityRepository(application)
    private val firestoreRepo = FirestoreSyncRepository(application)
    private val _state = MutableStateFlow(localRepo.loadState())
    val state: StateFlow<ProductivityState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var cloudListenersJob: Job? = null
    private var lanServerSocket: ServerSocket? = null
    private var voiceRecorder: MediaRecorder? = null
    private var activeRecordingPath: String? = null
    private var activeRecordingStartMs: Long = 0L
    private var memoPlayer: MediaPlayer? = null

    var onSyncAmbientAudioCallback: ((Boolean) -> Unit)? = null
    var onWakeSnoozedOrScheduledTab: ((String, String) -> Unit)? = null

    init {
        refreshLanAddress()
        observeFirebaseAuth()
        startBackgroundClockLoop()
    }

    private fun refreshLanAddress() {
        viewModelScope.launch(Dispatchers.IO) {
            val ip = ProductivityEngine.getLocalIpv4Address()
            _state.update { it.copy(lanIpAddress = ip) }
        }
    }

    private fun observeFirebaseAuth() {
        viewModelScope.launch {
            Firebase.auth.authStateFlow().collect { user ->
                cloudListenersJob?.cancel()
                if (user == null) {
                    _state.update {
                        it.copy(
                            signedInUid = null,
                            signedInEmail = null,
                            signedInName = null,
                            sharedWorkspaces = emptyList(),
                            clipboardHistory = emptyList()
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            signedInUid = user.uid,
                            signedInEmail = user.email,
                            signedInName = user.displayName
                        )
                    }
                    startAuthenticatedListeners(user.uid)
                }
            }
        }
    }

    private fun startAuthenticatedListeners(uid: String) {
        cloudListenersJob?.cancel()
        cloudListenersJob = viewModelScope.launch {
            launch {
                firestoreRepo.observeCloudClipboard(uid)
                    .catch { err ->
                        if (err is CancellationException && err.cause == null) throw err
                        appendSyncLog("Cloud Clipboard", err.localizedMessage ?: "Gagal memuat clipboard cloud", false)
                    }
                    .collect { items ->
                        _state.update { it.copy(clipboardHistory = items) }
                    }
            }
            launch {
                firestoreRepo.observeSharedWorkspaces(uid)
                    .catch { err ->
                        if (err is CancellationException && err.cause == null) throw err
                        appendSyncLog("Shared Workspace", err.localizedMessage ?: "Gagal memuat workspace tim", false)
                    }
                    .collect { workspaces ->
                        _state.update { it.copy(sharedWorkspaces = workspaces) }
                    }
            }
            launch {
                firestoreRepo.observeCloudNotes(uid)
                    .catch { err ->
                        if (err is CancellationException && err.cause == null) throw err
                        appendSyncLog("Cloud Notes", err.localizedMessage ?: "Gagal memuat catatan cloud", false)
                    }
                    .collect { cloudNotes ->
                        if (cloudNotes.isNotEmpty()) {
                            updateAndPersist { cur ->
                                val merged = (cloudNotes + cur.notes).distinctBy { it.id }
                                cur.copy(notes = merged)
                            }
                        }
                    }
            }
            launch {
                firestoreRepo.observeCloudTasks(uid)
                    .catch { err ->
                        if (err is CancellationException && err.cause == null) throw err
                        appendSyncLog("Cloud Tasks", err.localizedMessage ?: "Gagal memuat tugas cloud", false)
                    }
                    .collect { cloudTasks ->
                        if (cloudTasks.isNotEmpty()) {
                            updateAndPersist { cur ->
                                val merged = (cloudTasks + cur.tasks).distinctBy { it.id }
                                cur.copy(tasks = merged)
                            }
                        }
                    }
            }
        }
    }

    private fun startBackgroundClockLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var secCounter = 0
            while (true) {
                delay(1000L)
                secCounter++
                val cur = _state.value

                // 1. Pomodoro countdown
                if (cur.focus.pomodoroRunning) {
                    val nextRem = cur.focus.pomodoroRemainingSec - 1
                    if (nextRem <= 0) {
                        val enteringBreak = !cur.focus.pomodoroBreakPhase
                        val nextSec = (if (enteringBreak) cur.focus.pomodoroBreakMinutes else cur.focus.pomodoroFocusMinutes) * 60
                        val nextDone = if (enteringBreak) cur.focus.completedPomodoros + 1 else cur.focus.completedPomodoros
                        updateAndPersist {
                            it.copy(
                                focus = it.focus.copy(
                                    pomodoroBreakPhase = enteringBreak,
                                    pomodoroRemainingSec = nextSec,
                                    completedPomodoros = nextDone
                                ),
                                statusBanner = if (enteringBreak) "Pomodoro selesai! Waktunya istirahat ${cur.focus.pomodoroBreakMinutes} menit."
                                else "Istirahat selesai! Kembali ke sesi fokus."
                            )
                        }
                        if (cur.focus.syncAmbientAudioWithFocus) {
                            onSyncAmbientAudioCallback?.invoke(!enteringBreak)
                        }
                    } else {
                        _state.update {
                            it.copy(focus = it.focus.copy(pomodoroRemainingSec = nextRem))
                        }
                    }
                }

                // 2. 20-20-20 Eye-Strain reminder
                if (cur.focus.eyeStrain2020Enabled) {
                    val rem = cur.focus.eyeStrainRemainingSec - 1
                    if (rem <= 0) {
                        _state.update {
                            it.copy(
                                focus = it.focus.copy(
                                    eyeStrainRemainingSec = 20 * 60,
                                    showEyeBreakAlert = true
                                )
                            )
                        }
                    } else {
                        _state.update { it.copy(focus = it.focus.copy(eyeStrainRemainingSec = rem)) }
                    }
                }

                // 3. Every 60s check snoozed tabs, scheduled pages, & increment billable minute
                if (secCounter % 60 == 0) {
                    val now = System.currentTimeMillis()
                    val dueSnoozed = cur.snoozedTabs.filter { it.wakeAtMs <= now }
                    if (dueSnoozed.isNotEmpty()) {
                        dueSnoozed.forEach { s -> onWakeSnoozedOrScheduledTab?.invoke(s.url, s.title) }
                        updateAndPersist { it.copy(snoozedTabs = it.snoozedTabs.filterNot { x -> x.wakeAtMs <= now }) }
                        showBanner("${dueSnoozed.size} tab yang ditunda kini aktif kembali")
                    }
                    val cal = Calendar.getInstance()
                    val hr = cal.get(Calendar.HOUR_OF_DAY)
                    val mn = cal.get(Calendar.MINUTE)
                    cur.scheduledPages.filter { it.enabled && it.hourOfDay == hr && it.minute == mn }.forEach { sp ->
                        onWakeSnoozedOrScheduledTab?.invoke(sp.url, sp.title)
                    }
                    if (cur.focus.pomodoroRunning && !cur.focus.pomodoroBreakPhase) {
                        updateAndPersist { it.copy(focus = it.focus.copy(billableMinutesToday = it.focus.billableMinutesToday + 1)) }
                    }
                }
            }
        }
    }

    private fun updateAndPersist(transform: (ProductivityState) -> ProductivityState) {
        val next = transform(_state.value)
        _state.value = next
        localRepo.saveState(next)
    }

    private fun appendSyncLog(channel: String, msg: String, ok: Boolean = true) {
        val log = SyncDiagnosticLog(channel = channel, message = msg, success = ok)
        _state.update { it.copy(syncLogs = (listOf(log) + it.syncLogs).take(30)) }
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    // ---- Track Site Time Usage ----

    fun recordActiveHostSecond(host: String) {
        if (host.isBlank()) return
        val key = host.lowercase().removePrefix("www.")
        _state.update { cur ->
            val nextUsage = cur.focus.dailySiteUsageSec.toMutableMap()
            nextUsage[key] = (nextUsage[key] ?: 0) + 1
            cur.copy(focus = cur.focus.copy(dailySiteUsageSec = nextUsage))
        }
    }

    // ---- Sync: Cloud, P2P LAN, Self-Hosted, Queue, Backup, Migration (801-804, 819-825, 881-884) ----

    fun setSyncMode(mode: SyncMode) {
        updateAndPersist { it.copy(syncMode = mode) }
    }

    fun updateSelectiveSync(config: SelectiveSyncConfig) {
        updateAndPersist { it.copy(selectiveSync = config) }
    }

    fun updateSelfHostedConfig(endpoint: String, token: String) {
        updateAndPersist { it.copy(selfHostedEndpoint = endpoint.trim(), selfHostedToken = token.trim()) }
        showBanner("Konfigurasi server sinkronisasi mandiri disimpan")
    }

    fun updateLanPeerAddress(addr: String) {
        updateAndPersist { it.copy(lanPeerAddress = addr.trim()) }
    }

    fun buildSyncPayloadJson(tabs: List<TabItem>, bookmarks: List<BookmarkItem>): String {
        val cur = _state.value
        return JSONObject().apply {
            put("app", "WBroser")
            put("exportedAt", System.currentTimeMillis())
            put("selective", cur.selectiveSync.toFlagsCsv())
            if (cur.selectiveSync.openTabs) {
                put("tabs", JSONArray().apply {
                    tabs.filter { !it.isIncognito }.take(80).forEach { t ->
                        put(JSONObject().apply { put("title", t.displayTitle); put("url", t.url) })
                    }
                })
            }
            if (cur.selectiveSync.bookmarks) {
                put("bookmarks", JSONArray().apply {
                    bookmarks.take(200).forEach { b ->
                        put(JSONObject().apply { put("title", b.title); put("url", b.url); put("folder", b.folder) })
                    }
                })
            }
            if (cur.selectiveSync.notesAndTasks) {
                put("notes", JSONArray().apply {
                    cur.notes.take(100).forEach { n ->
                        put(JSONObject().apply { put("id", n.id); put("title", n.title); put("body", n.bodyMarkdown); put("url", n.linkedUrl.orEmpty()) })
                    }
                })
                put("tasks", JSONArray().apply {
                    cur.tasks.take(100).forEach { t ->
                        put(JSONObject().apply { put("id", t.id); put("title", t.title); put("col", t.column.code); put("done", t.completed) })
                    }
                })
            }
        }.toString()
    }

    fun runSyncNow(tabs: List<TabItem>, bookmarks: List<BookmarkItem>) {
        val cur = _state.value
        val payload = buildSyncPayloadJson(tabs, bookmarks)
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true) }
            when (cur.syncMode) {
                SyncMode.CLOUD_ACCOUNT -> {
                    if (cur.signedInUid.isNullOrBlank()) {
                        enqueueOfflineAction("SYNC_PROFILE", "Sinkronkan ${tabs.size} tab & ${bookmarks.size} bookmark", payload)
                        _state.update { it.copy(isSyncing = false) }
                        showBanner("Belum masuk akun Google; sinkronisasi dimasukkan ke antrean offline.")
                        return@launch
                    }
                    val res = firestoreRepo.upsertSyncSnapshot(
                        deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".take(60),
                        bookmarksCount = bookmarks.size.toLong(),
                        tabsCount = tabs.count { !it.isIncognito }.toLong(),
                        selectiveFlags = cur.selectiveSync.toFlagsCsv(),
                        payloadSummary = payload.take(45000)
                    )
                    if (res.isSuccess) {
                        val snap = firestoreRepo.fetchSyncSnapshot().getOrNull()
                        // Also flush offline queue items
                        cur.notes.take(15).forEach { n -> firestoreRepo.saveNoteCloud(n) }
                        cur.tasks.take(15).forEach { t -> firestoreRepo.saveTaskCloud(t) }
                        updateAndPersist {
                            it.copy(
                                isSyncing = false,
                                lastSyncTimestamp = System.currentTimeMillis(),
                                cloudSyncProfile = snap,
                                offlineQueue = emptyList()
                            )
                        }
                        appendSyncLog("Cloud Account", "Sukses menyinkronkan ${tabs.size} tab, catatan, & tugas ke Cloud.", true)
                        showBanner("Sinkronisasi Cloud berhasil!")
                    } else {
                        val errMsg = res.exceptionOrNull()?.localizedMessage ?: "Gagal sinkronisasi cloud"
                        enqueueOfflineAction("SYNC_PROFILE", "Retry Sync Cloud", payload)
                        _state.update { it.copy(isSyncing = false) }
                        appendSyncLog("Cloud Account", errMsg, false)
                        showBanner(errMsg)
                    }
                }
                SyncMode.P2P_LAN -> {
                    val peer = cur.lanPeerAddress
                    if (peer.isBlank()) {
                        _state.update { it.copy(isSyncing = false) }
                        showBanner("Masukkan alamat IP:Port perangkat LAN tujuan (misal 192.168.1.12:8765)")
                        return@launch
                    }
                    launch(Dispatchers.IO) {
                        val res = ProductivityEngine.exchangeSyncPayloadHttp(peer, payload)
                        res.onSuccess {
                            updateAndPersist { it.copy(isSyncing = false, lastSyncTimestamp = System.currentTimeMillis()) }
                            appendSyncLog("P2P LAN", "Berhasil mengirim paket sinkronisasi ke $peer", true)
                            showBanner("P2P LAN Sync ke $peer sukses!")
                        }.onFailure { err ->
                            _state.update { it.copy(isSyncing = false) }
                            appendSyncLog("P2P LAN", err.message ?: "Koneksi LAN gagal", false)
                            showBanner("P2P LAN gagal: ${err.message}")
                        }
                    }
                }
                SyncMode.SELF_HOSTED -> {
                    val endpoint = cur.selfHostedEndpoint
                    if (endpoint.isBlank()) {
                        _state.update { it.copy(isSyncing = false) }
                        showBanner("Isi URL endpoint Server Mandiri terlebih dahulu")
                        return@launch
                    }
                    launch(Dispatchers.IO) {
                        val res = ProductivityEngine.exchangeSyncPayloadHttp(endpoint, payload, cur.selfHostedToken)
                        res.onSuccess {
                            updateAndPersist { it.copy(isSyncing = false, lastSyncTimestamp = System.currentTimeMillis()) }
                            appendSyncLog("Self-Hosted", "Sinkronisasi ke $endpoint berhasil", true)
                            showBanner("Self-Hosted Sync berhasil!")
                        }.onFailure { err ->
                            _state.update { it.copy(isSyncing = false) }
                            appendSyncLog("Self-Hosted", err.message ?: "Server gagal dijangkau", false)
                            showBanner("Self-Hosted gagal: ${err.message}")
                        }
                    }
                }
            }
        }
    }

    fun toggleLanSyncServer(tabs: List<TabItem>, bookmarks: List<BookmarkItem>, onReceivePayload: (String) -> Unit) {
        if (lanServerSocket != null) {
            runCatching { lanServerSocket?.close() }
            lanServerSocket = null
            _state.update { it.copy(lanServerRunning = false) }
            appendSyncLog("LAN Server", "Server P2P LAN dimatikan", true)
            showBanner("Server P2P Wi-Fi LAN dimatikan")
            return
        }
        val port = _state.value.lanPort
        val server = ProductivityEngine.startLanSyncServer(
            port = port,
            payloadProvider = { buildSyncPayloadJson(tabs, bookmarks) },
            onIncomingSyncPayload = { incomingJson ->
                viewModelScope.launch {
                    appendSyncLog("LAN Server", "Menerima paket data LAN (${incomingJson.length} byte)", true)
                    onReceivePayload(incomingJson)
                }
            }
        )
        if (server != null) {
            lanServerSocket = server
            refreshLanAddress()
            _state.update { it.copy(lanServerRunning = true) }
            appendSyncLog("LAN Server", "Server mendengarkan di ${_state.value.lanIpAddress}:$port", true)
            showBanner("Server P2P LAN aktif di ${_state.value.lanIpAddress}:$port")
        } else {
            showBanner("Gagal membuka port P2P LAN $port")
        }
    }

    private fun enqueueOfflineAction(entityType: String, actionLabel: String, payloadJson: String) {
        val item = OfflineSyncQueueItem(entityType = entityType, actionLabel = actionLabel, payloadJson = payloadJson)
        updateAndPersist { it.copy(offlineQueue = (listOf(item) + it.offlineQueue).take(40)) }
    }

    fun pushCloudClipboardOrDrop(content: String, kind: String, title: String? = null) {
        if (content.isBlank()) return
        val uid = _state.value.signedInUid
        if (uid.isNullOrBlank()) {
            enqueueOfflineAction("CLIPBOARD", "Kirim $kind: ${content.take(30)}", content)
            showBanner("Masuk Google untuk menyinkronkan ke perangkat lain (disimpan ke antrean)")
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.pushClipboardOrDrop(content, kind, "${Build.MANUFACTURER} ${Build.MODEL}", title)
            if (res.isSuccess) showBanner("Terkirim ke Cloud Clipboard / Drop!")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Gagal mengirim ke cloud")
        }
    }

    fun deleteCloudClipboardItem(id: String) {
        viewModelScope.launch { firestoreRepo.deleteClipboardItem(id) }
    }

    fun createSharedWorkspace(name: String, desc: String, tabs: List<TabItem>, bookmarks: List<BookmarkItem>) {
        if (_state.value.signedInUid.isNullOrBlank()) {
            showBanner("Masuk dengan Google terlebih dahulu untuk membuat Shared Workspace")
            return
        }
        val tabLines = tabs.filter { it.url != HOME_URL && !it.isIncognito }.take(20).joinToString("\n") { "${it.displayTitle}|${it.url}" }
        val bmLines = bookmarks.take(20).joinToString("\n") { "${it.title}|${it.url}" }
        viewModelScope.launch {
            val res = firestoreRepo.createSharedWorkspace(name, desc, tabLines, bmLines)
            if (res.isSuccess) showBanner("Workspace tim \"$name\" dibuat di cloud")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Gagal membuat workspace")
        }
    }

    fun inviteMemberToSharedWorkspace(ws: SharedTeamWorkspace, memberUid: String) {
        viewModelScope.launch {
            val res = firestoreRepo.inviteMemberToWorkspace(ws, memberUid)
            if (res.isSuccess) showBanner("Anggota ditambahkan ke ${ws.name}")
            else showBanner(res.exceptionOrNull()?.localizedMessage ?: "Gagal mengundang anggota")
        }
    }

    fun deleteSharedWorkspace(id: String) {
        viewModelScope.launch { firestoreRepo.deleteSharedWorkspace(id) }
    }

    // ---- Notes, Web Clipping & Sticky Annotations (805-808, 827, 856, 879) ----

    fun saveNote(
        title: String,
        body: String,
        linkedUrl: String? = null,
        clipQuote: String? = null,
        noteId: String? = null,
        pinned: Boolean = false
    ) {
        val note = SidebarNote(
            id = noteId ?: UUID.randomUUID().toString(),
            title = title.ifBlank { "Catatan Cepat" },
            bodyMarkdown = body,
            linkedUrl = linkedUrl?.takeIf { it.startsWith("http") },
            clipQuote = clipQuote?.takeIf { it.isNotBlank() },
            pinned = pinned,
            updatedAt = System.currentTimeMillis()
        )
        updateAndPersist { cur ->
            val rest = cur.notes.filterNot { it.id == note.id }
            cur.copy(notes = listOf(note) + rest)
        }
        if (!_state.value.signedInUid.isNullOrBlank()) {
            viewModelScope.launch { firestoreRepo.saveNoteCloud(note) }
        }
        showBanner("Catatan \"${note.title}\" disimpan")
    }

    fun toggleMarkdownCheckboxInNote(noteId: String, lineIndex: Int) {
        val target = _state.value.notes.firstOrNull { it.id == noteId } ?: return
        val lines = target.bodyMarkdown.lines().toMutableList()
        val line = lines.getOrNull(lineIndex) ?: return
        lines[lineIndex] = when {
            line.contains("- [ ]") -> line.replaceFirst("- [ ]", "- [x]")
            line.contains("- [x]") -> line.replaceFirst("- [x]", "- [ ]")
            else -> line
        }
        saveNote(target.title, lines.joinToString("\n"), target.linkedUrl, target.clipQuote, target.id, target.pinned)
    }

    fun deleteNote(noteId: String) {
        updateAndPersist { it.copy(notes = it.notes.filterNot { n -> n.id == noteId }) }
        if (!_state.value.signedInUid.isNullOrBlank()) {
            viewModelScope.launch { firestoreRepo.deleteNoteCloud(noteId) }
        }
    }

    fun addWebAnnotation(url: String, highlight: String, stickyText: String, colorHex: String) {
        if (!url.startsWith("http")) return
        val ann = WebAnnotationItem(url = url, highlightText = highlight, stickyNoteText = stickyText, colorHex = colorHex)
        updateAndPersist { it.copy(webAnnotations = listOf(ann) + it.webAnnotations) }
        showBanner("Catatan tempel ditambahkan ke halaman")
    }

    fun deleteWebAnnotation(id: String) {
        updateAndPersist { it.copy(webAnnotations = it.webAnnotations.filterNot { a -> a.id == id }) }
    }

    // ---- To-Do List & Kanban Board (809, 843, 880) ----

    fun addTask(title: String, details: String = "", priority: Int = 2, column: KanbanColumn = KanbanColumn.TODO, linkedUrl: String? = null) {
        if (title.isBlank()) return
        val task = ProductivityTask(
            title = title.trim(),
            details = details.trim(),
            column = column,
            completed = column == KanbanColumn.DONE,
            priority = priority.coerceIn(1, 3),
            linkedUrl = linkedUrl?.takeIf { it.startsWith("http") }
        )
        updateAndPersist { it.copy(tasks = listOf(task) + it.tasks) }
        if (!_state.value.signedInUid.isNullOrBlank()) {
            viewModelScope.launch { firestoreRepo.saveTaskCloud(task) }
        }
        showBanner("Tugas \"${task.title}\" ditambahkan")
    }

    fun moveTaskColumn(taskId: String, nextColumn: KanbanColumn) {
        val updated = _state.value.tasks.firstOrNull { it.id == taskId }?.copy(
            column = nextColumn,
            completed = nextColumn == KanbanColumn.DONE,
            updatedAt = System.currentTimeMillis()
        ) ?: return
        updateAndPersist { cur ->
            cur.copy(tasks = cur.tasks.map { if (it.id == taskId) updated else it })
        }
        if (!_state.value.signedInUid.isNullOrBlank()) {
            viewModelScope.launch { firestoreRepo.saveTaskCloud(updated) }
        }
    }

    fun toggleTaskCompleted(taskId: String) {
        val existing = _state.value.tasks.firstOrNull { it.id == taskId } ?: return
        moveTaskColumn(taskId, if (existing.completed) KanbanColumn.TODO else KanbanColumn.DONE)
    }

    fun deleteTask(taskId: String) {
        updateAndPersist { it.copy(tasks = it.tasks.filterNot { t -> t.id == taskId }) }
        if (!_state.value.signedInUid.isNullOrBlank()) {
            viewModelScope.launch { firestoreRepo.deleteTaskCloud(taskId) }
        }
    }

    // ---- Focus, Pomodoro, 20-20-20, Site Limits, Presentation, Voice Memos (810-816, 845, 851-855, 885-890) ----

    fun togglePomodoro() {
        val cur = _state.value.focus
        val nextRunning = !cur.pomodoroRunning
        updateAndPersist {
            it.copy(focus = cur.copy(pomodoroRunning = nextRunning, dndEnabled = nextRunning))
        }
        if (cur.syncAmbientAudioWithFocus) {
            onSyncAmbientAudioCallback?.invoke(nextRunning && !cur.pomodoroBreakPhase)
        }
        showBanner(if (nextRunning) "Timer Fokus Pomodoro berjalan" else "Pomodoro dijeda")
    }

    fun resetPomodoro(minutes: Int = 25) {
        val safe = minutes.coerceIn(5, 90)
        updateAndPersist {
            it.copy(
                focus = it.focus.copy(
                    pomodoroRunning = false,
                    pomodoroBreakPhase = false,
                    pomodoroFocusMinutes = safe,
                    pomodoroRemainingSec = safe * 60
                )
            )
        }
        onSyncAmbientAudioCallback?.invoke(false)
    }

    fun toggleEyeStrain2020() {
        val next = !_state.value.focus.eyeStrain2020Enabled
        updateAndPersist {
            it.copy(focus = it.focus.copy(eyeStrain2020Enabled = next, eyeStrainRemainingSec = 20 * 60, showEyeBreakAlert = false))
        }
        showBanner(if (next) "Pengingat mata 20-20-20 aktif" else "Pengingat mata dimatikan")
    }

    fun dismissEyeBreakAlert() {
        _state.update { it.copy(focus = it.focus.copy(showEyeBreakAlert = false, eyeStrainRemainingSec = 20 * 60)) }
    }

    fun updateFocusSettings(
        enforceAllowlist: Boolean = _state.value.focus.enforceAllowlistInFocus,
        syncAmbient: Boolean = _state.value.focus.syncAmbientAudioWithFocus,
        billingClient: String = _state.value.focus.activeBillingClient
    ) {
        updateAndPersist {
            it.copy(
                focus = it.focus.copy(
                    enforceAllowlistInFocus = enforceAllowlist,
                    syncAmbientAudioWithFocus = syncAmbient,
                    activeBillingClient = billingClient
                )
            )
        }
    }

    fun addSiteTimeLimit(domain: String, minutes: Int) {
        val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/").removePrefix("www.")
        if (clean.isBlank()) return
        updateAndPersist { cur ->
            val next = cur.focus.siteTimeLimitsMin.toMutableMap()
            next[clean] = minutes.coerceIn(5, 480)
            cur.copy(focus = cur.focus.copy(siteTimeLimitsMin = next))
        }
        showBanner("Batas waktu harian $clean: ${minutes}m")
    }

    fun togglePresentationFlag(
        presentation: Boolean = _state.value.presentation.presentationMode,
        laser: Boolean = _state.value.presentation.laserPointerEnabled,
        annotation: Boolean = _state.value.presentation.screenAnnotationEnabled,
        splitScrollSync: Boolean = _state.value.presentation.splitScrollSyncEnabled,
        emojiPrefix: Boolean = _state.value.presentation.autoPrefixEmojiTitle,
        worldClock: Boolean = _state.value.presentation.showWorldClockStrip
    ) {
        updateAndPersist {
            it.copy(
                presentation = it.presentation.copy(
                    presentationMode = presentation,
                    laserPointerEnabled = laser,
                    screenAnnotationEnabled = annotation,
                    splitScrollSyncEnabled = splitScrollSync,
                    autoPrefixEmojiTitle = emojiPrefix,
                    showWorldClockStrip = worldClock
                )
            )
        }
    }

    fun toggleWhiteboard(visible: Boolean) {
        _state.update { it.copy(whiteboardVisible = visible) }
    }

    fun toggleMorningBriefing(visible: Boolean) {
        _state.update { it.copy(morningBriefingVisible = visible) }
    }

    fun toggleVoiceMemoRecording(linkedUrl: String? = null) {
        if (_state.value.isRecordingVoiceMemo) {
            runCatching {
                voiceRecorder?.stop()
                voiceRecorder?.release()
            }
            voiceRecorder = null
            val path = activeRecordingPath.orEmpty()
            val dur = ((System.currentTimeMillis() - activeRecordingStartMs) / 1000L).toInt().coerceAtLeast(1)
            if (path.isNotBlank() && File(path).exists()) {
                val memo = VoiceMemoItem(
                    title = "Memo Suara (${dur}d)",
                    filePath = path,
                    durationSec = dur,
                    linkedUrl = linkedUrl?.takeIf { it.startsWith("http") }
                )
                updateAndPersist { it.copy(isRecordingVoiceMemo = false, voiceMemos = listOf(memo) + it.voiceMemos) }
                showBanner("Memo suara ${dur}d disimpan")
            } else {
                _state.update { it.copy(isRecordingVoiceMemo = false) }
            }
            return
        }

        val dir = File(getApplication<Application>().filesDir, "voice_memos").apply { mkdirs() }
        val outFile = File(dir, "memo_${System.currentTimeMillis()}.m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(getApplication())
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        runCatching {
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(outFile.absolutePath)
            rec.prepare()
            rec.start()
            voiceRecorder = rec
            activeRecordingPath = outFile.absolutePath
            activeRecordingStartMs = System.currentTimeMillis()
            _state.update { it.copy(isRecordingVoiceMemo = true) }
            showBanner("Merekam memo suara...")
        }.onFailure {
            rec.release()
            showBanner("Gagal memulai perekaman memo suara: ${it.message}")
        }
    }

    fun playVoiceMemo(memo: VoiceMemoItem) {
        runCatching {
            memoPlayer?.release()
            memoPlayer = MediaPlayer().apply {
                setDataSource(memo.filePath)
                prepare()
                start()
            }
            showBanner("Memutar ${memo.title}...")
        }.onFailure { showBanner("File audio memo tidak dapat diputar") }
    }

    fun deleteVoiceMemo(id: String) {
        val target = _state.value.voiceMemos.firstOrNull { it.id == id }
        target?.let { runCatching { File(it.filePath).delete() } }
        updateAndPersist { it.copy(voiceMemos = it.voiceMemos.filterNot { m -> m.id == id }) }
    }

    // ---- Automation, Expanders, Autofill, Drafts, Snooze, Profiles, TOTP, Citations (817-899) ----

    fun addTextExpander(shortcut: String, expansion: String) {
        val sc = shortcut.trim()
        if (sc.isBlank() || expansion.isBlank()) return
        updateAndPersist {
            it.copy(textExpanders = listOf(TextExpanderRule(shortcut = sc, expansion = expansion)) + it.textExpanders)
        }
        showBanner("Pintasan teks \"$sc\" ditambahkan")
    }

    fun deleteTextExpander(id: String) {
        updateAndPersist { it.copy(textExpanders = it.textExpanders.filterNot { r -> r.id == id }) }
    }

    fun addAutofillProfile(label: String, name: String, email: String, phone: String, address: String, company: String) {
        val prof = AutofillFormProfile(
            label = label.ifBlank { "Profil Baru" },
            fullName = name,
            email = email,
            phone = phone,
            address = address,
            company = company
        )
        updateAndPersist { it.copy(autofillProfiles = listOf(prof) + it.autofillProfiles) }
        showBanner("Profil isi-otomatis \"${prof.label}\" disimpan")
    }

    fun saveFormDraft(url: String, fieldsJson: String) {
        if (!url.startsWith("http") || fieldsJson.isBlank()) return
        _state.update { cur ->
            val next = cur.formDrafts.toMutableMap()
            next[url] = FormDraftRecord(url, fieldsJson)
            cur.copy(formDrafts = next)
        }
    }

    fun snoozeTab(title: String, url: String, delayMinutes: Int) {
        if (!url.startsWith("http")) return
        val entry = SnoozedTabEntry(
            title = title,
            url = url,
            wakeAtMs = System.currentTimeMillis() + delayMinutes * 60_000L
        )
        updateAndPersist { it.copy(snoozedTabs = listOf(entry) + it.snoozedTabs) }
        showBanner("Tab \"$title\" ditunda selama ${delayMinutes}m")
    }

    fun addScheduledPage(title: String, url: String, hour: Int, minute: Int) {
        if (!url.startsWith("http")) return
        val entry = ScheduledPageEntry(
            title = title.ifBlank { url },
            url = url,
            hourOfDay = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59)
        )
        updateAndPersist { it.copy(scheduledPages = listOf(entry) + it.scheduledPages) }
        showBanner("Halaman dijadwalkan setiap %02d:%02d".format(entry.hourOfDay, entry.minute))
    }

    fun deleteScheduledPage(id: String) {
        updateAndPersist { it.copy(scheduledPages = it.scheduledPages.filterNot { s -> s.id == id }) }
    }

    fun addUserProfile(name: String, routeDomainsCsv: String, isTemp: Boolean = false) {
        val domains = routeDomainsCsv.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
        val colors = listOf(0xFF3B82F6L, 0xFF10B981L, 0xFFF59E0BL, 0xFFEC4899L, 0xFF06B6D4L)
        val entry = UserProfileEntry(
            name = name.ifBlank { "Profil Baru" },
            colorHex = colors[_state.value.profiles.size % colors.size],
            routeDomains = domains,
            isTemporarySession = isTemp
        )
        updateAndPersist { it.copy(profiles = it.profiles + entry, activeProfileId = entry.id) }
        showBanner("Profil \"${entry.name}\" dibuat & aktif")
    }

    fun switchUserProfile(profileId: String) {
        updateAndPersist { it.copy(activeProfileId = profileId) }
        val name = _state.value.profiles.firstOrNull { it.id == profileId }?.name ?: "Profil"
        showBanner("Beralih ke profil $name")
    }

    fun findRoutedProfileForUrl(url: String): UserProfileEntry? {
        if (!url.startsWith("http")) return null
        val host = runCatching { android.net.Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
        return _state.value.profiles.firstOrNull { prof ->
            prof.routeDomains.any { d -> host.endsWith(d) }
        }
    }

    fun addTotpEntry(issuer: String, account: String, secretBase32: String) {
        val cleanSecret = secretBase32.uppercase().replace(Regex("[^A-Z2-7]"), "")
        if (cleanSecret.length < 8) {
            showBanner("Secret Base32 TOTP minimal 8 karakter")
            return
        }
        val entry = TotpEntry(issuer = issuer.ifBlank { "Layanan" }, account = account.ifBlank { "akun" }, secretBase32 = cleanSecret)
        updateAndPersist { it.copy(totpEntries = listOf(entry) + it.totpEntries) }
        showBanner("Token 2FA ${entry.issuer} ditambahkan")
    }

    fun deleteTotpEntry(id: String) {
        updateAndPersist { it.copy(totpEntries = it.totpEntries.filterNot { t -> t.id == id }) }
    }

    fun generateCitation(style: CitationStyle, title: String, url: String, author: String) {
        val out = ProductivityEngine.formatCitation(style, title, url, author)
        _state.update { it.copy(citationOutput = out) }
    }

    fun shortenCurrentUrl(url: String) {
        if (!url.startsWith("http")) {
            showBanner("Buka halaman HTTP/HTTPS terlebih dahulu")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            ProductivityEngine.shortenUrlOnline(url).onSuccess { short ->
                _state.update { it.copy(shortenedUrlResult = short) }
                showBanner("URL diperpendek: $short")
            }.onFailure { err ->
                showBanner("Gagal memperpendek URL: ${err.message}")
            }
        }
    }

    fun setExtractedLinks(rawJson: String) {
        val clean = runCatching { JSONObject("{\"v\":$rawJson}").getString("v") }.getOrDefault(rawJson)
        val links = runCatching {
            val arr = JSONArray(clean)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
        _state.update { it.copy(extractedLinks = links) }
        showBanner("${links.size} tautan diekstrak dari halaman")
    }

    fun computeDocumentDiff(leftText: String, rightText: String) {
        val diff = ProductivityEngine.computeLineDiff(leftText, rightText)
        _state.update { it.copy(diffOutput = diff) }
    }

    fun extractEventsFromPage(pageTitle: String, pageUrl: String, pageText: String) {
        val found = ProductivityEngine.extractEventsAndMeetingsFromText(pageTitle, pageUrl, pageText)
        if (found.isEmpty()) {
            showBanner("Tidak ada jadwal/tautan rapat yang terdeteksi pada halaman ini")
        } else {
            updateAndPersist { it.copy(agenda = (found + it.agenda).distinctBy { a -> a.title + a.timeLabel }.take(20)) }
            showBanner("${found.size} jadwal rapat ditambahkan ke Agenda")
        }
    }

    fun addAgendaManual(title: String, timeLabel: String, meetingUrl: String?) {
        if (title.isBlank()) return
        val item = CalendarAgendaItem(title = title.trim(), timeLabel = timeLabel.ifBlank { "Hari ini" }, meetingUrl = meetingUrl?.takeIf { it.startsWith("http") })
        updateAndPersist { it.copy(agenda = listOf(item) + it.agenda) }
    }

    fun updateEnterprisePolicy(policy: EnterprisePolicyState) {
        updateAndPersist { it.copy(enterprisePolicy = policy) }
        showBanner("Kebijakan organisasi diperbarui")
    }

    fun exportFullStateJson(tabs: List<TabItem>, bookmarks: List<BookmarkItem>): String =
        buildSyncPayloadJson(tabs, bookmarks)

    fun importFullStateJson(rawJson: String, onBookmarksImported: (List<Pair<String, String>>) -> Unit) {
        runCatching {
            val obj = JSONObject(rawJson)
            val bms = mutableListOf<Pair<String, String>>()
            obj.optJSONArray("bookmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val b = arr.optJSONObject(i) ?: continue
                    bms.add(b.optString("title", "Bookmark") to b.optString("url"))
                }
            }
            if (bms.isNotEmpty()) onBookmarksImported(bms)
            obj.optJSONArray("notes")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val n = arr.optJSONObject(i) ?: continue
                    saveNote(n.optString("title"), n.optString("body"), n.optString("url"), noteId = n.optString("id").takeIf { it.isNotBlank() })
                }
            }
            showBanner("Data profil & sinkronisasi dipulihkan (${bms.size} bookmark)")
        }.onFailure {
            showBanner("Format file cadangan tidak valid atau kata sandi salah")
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        cloudListenersJob?.cancel()
        runCatching { lanServerSocket?.close() }
        runCatching { voiceRecorder?.release() }
        runCatching { memoPlayer?.release() }
    }
}
