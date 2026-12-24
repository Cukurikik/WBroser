package com.example.downloadpro.presentation

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.downloadpro.data.DownloadProRepository
import com.example.downloadpro.domain.DownloadDomainRule
import com.example.downloadpro.domain.DownloadFilterStatus
import com.example.downloadpro.domain.DownloadGroupMode
import com.example.downloadpro.domain.DownloadLogEntry
import com.example.downloadpro.domain.DownloadPriority
import com.example.downloadpro.domain.DownloadProEngine
import com.example.downloadpro.domain.DownloadProItem
import com.example.downloadpro.domain.DownloadProSettings
import com.example.downloadpro.domain.DownloadProUiState
import com.example.downloadpro.domain.SizeFilterRange
import com.example.downloadpro.domain.TaskStatusPro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DownloadProViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = DownloadProRepository(application.applicationContext)
    private val baseDownloadDir = File(application.applicationContext.getExternalFilesDir(null), "WBroserDownloads")
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _state = MutableStateFlow(
        DownloadProUiState(
            settings = repo.loadSettings(),
            items = repo.loadItems(),
            domainRules = repo.loadDomainRules(),
            logs = repo.loadLogs()
        )
    )
    val state: StateFlow<DownloadProUiState> = _state.asStateFlow()

    fun updateSettings(transform: (DownloadProSettings) -> DownloadProSettings) {
        _state.update { cur ->
            val updated = transform(cur.settings).copy(
                maxSegments = transform(cur.settings).maxSegments.coerceIn(1, 32),
                perHostConnectionLimit = transform(cur.settings).perHostConnectionLimit.coerceIn(1, 16),
                jpegQualityPercent = transform(cur.settings).jpegQualityPercent.coerceIn(1, 100)
            )
            repo.saveSettings(updated)
            cur.copy(
                settings = updated,
                dropzoneVisible = if (!updated.floatingDropzoneEnabled) false else cur.dropzoneVisible
            )
        }
    }

    fun setFilterStatus(status: DownloadFilterStatus) = _state.update { it.copy(filterStatus = status) }
    fun setSizeFilter(range: SizeFilterRange) = _state.update { it.copy(sizeFilter = range) }
    fun setGroupMode(mode: DownloadGroupMode) = _state.update { it.copy(groupMode = mode) }
    fun setSearchQuery(q: String) = _state.update { it.copy(searchQuery = q) }
    fun toggleDropzone(visible: Boolean) = _state.update { it.copy(dropzoneVisible = visible) }

    fun addDomainRule(domain: String, subfolder: String) {
        if (domain.isBlank() || subfolder.isBlank()) return
        val rule = DownloadDomainRule(UUID.randomUUID().toString(), domain.trim(), subfolder.trim())
        _state.update { cur ->
            val next = cur.domainRules + rule
            repo.saveDomainRules(next)
            cur.copy(domainRules = next, statusBanner = "Aturan folder domain disimpan.")
        }
    }

    fun removeDomainRule(id: String) {
        _state.update { cur ->
            val next = cur.domainRules.filterNot { it.id == id }
            repo.saveDomainRules(next)
            cur.copy(domainRules = next)
        }
    }

    fun enqueueDownload(
        url: String,
        priority: DownloadPriority = DownloadPriority.NORMAL,
        expectedChecksum: String = "",
        mirrorUrls: List<String> = emptyList(),
        referrerOverride: String = "",
        customCookieHeader: String = "",
        customUserAgent: String = "",
        proxyOverride: String = ""
    ) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true)) {
            showBanner("URL unduhan harus diawali http:// atau https://")
            return
        }
        val settings = _state.value.settings
        val domain = runCatching { Uri.parse(cleanUrl).host.orEmpty() }.getOrDefault("")
        val filename = DownloadProEngine.guessFilenameFromUrl(cleanUrl, maxLength = settings.maxFilenameLength)
        val subfolder = DownloadProEngine.resolveTargetSubfolder(cleanUrl, "", settings, _state.value.domainRules)
        val item = DownloadProItem(
            id = UUID.randomUUID().toString(),
            url = cleanUrl,
            mirrorUrls = mirrorUrls,
            filename = filename,
            sourceDomain = domain,
            saveSubfolder = subfolder,
            priority = priority,
            status = TaskStatusPro.QUEUED,
            expectedChecksum = expectedChecksum.trim(),
            referrerOverride = referrerOverride.trim(),
            customCookieHeader = customCookieHeader.trim(),
            customUserAgent = customUserAgent.trim(),
            proxyOverride = proxyOverride.trim()
        )
        _state.update { cur ->
            val next = (listOf(item) + cur.items).sortedWith(compareByDescending<DownloadProItem> { it.pinned }.thenBy { it.priority.sortOrder })
            repo.saveItems(next)
            cur.copy(items = next, statusBanner = "Ditambahkan ke antrean: $filename")
        }
        appendLog(item.id, item.filename, "INFO", "Ditambahkan ke antrean (${priority.label}) -> $cleanUrl")
        startItem(item.id)
    }

    fun enqueueBatch(urls: List<String>) {
        val valid = urls.filter { it.startsWith("http://", true) || it.startsWith("https://", true) }.distinct()
        if (valid.isEmpty()) {
            showBanner("Tidak ada URL valid untuk diimpor.")
            return
        }
        valid.forEach { enqueueDownload(it, DownloadPriority.NORMAL) }
        showBanner("${valid.size} tautan ditambahkan ke antrean unduhan.")
    }

    fun setItemPriority(itemId: String, priority: DownloadPriority) {
        updateItem(itemId) { it.copy(priority = priority) }
        appendLog(itemId, findFilename(itemId), "INFO", "Prioritas diubah menjadi ${priority.label}")
    }

    fun togglePinItem(itemId: String) {
        updateItem(itemId) { it.copy(pinned = !it.pinned) }
    }

    fun updateItemNotes(itemId: String, notes: String, tags: String) {
        updateItem(itemId) { it.copy(notes = notes, tags = tags) }
    }

    fun startItem(itemId: String) {
        if (activeJobs.containsKey(itemId)) return
        val item = _state.value.items.firstOrNull { it.id == itemId } ?: return
        val job = viewModelScope.launch(Dispatchers.IO) {
            runDownloadJob(item)
        }
        activeJobs[itemId] = job
    }

    fun pauseItem(itemId: String) {
        activeJobs.remove(itemId)?.cancel()
        updateItem(itemId) { it.copy(status = TaskStatusPro.PAUSED, smoothedSpeedBps = 0L) }
        appendLog(itemId, findFilename(itemId), "INFO", "Unduhan dijeda oleh pengguna")
    }

    fun pauseAll() {
        activeJobs.keys.toList().forEach { id -> pauseItem(id) }
        showBanner("Semua unduhan aktif dijeda.")
    }

    fun resumeAll() {
        _state.value.items
            .filter { it.status == TaskStatusPro.PAUSED || it.status == TaskStatusPro.QUEUED }
            .forEach { startItem(it.id) }
        showBanner("Melanjutkan semua unduhan tertunda.")
    }

    fun retryAllFailed() {
        val failed = _state.value.items.filter { it.status == TaskStatusPro.FAILED }
        failed.forEach { item ->
            updateItem(item.id) { it.copy(status = TaskStatusPro.QUEUED, errorMessage = "", retryCount = it.retryCount + 1) }
            startItem(item.id)
        }
        showBanner("Mencoba ulang ${failed.size} unduhan gagal.")
    }

    fun cancelItem(itemId: String, deletePartial: Boolean) {
        activeJobs.remove(itemId)?.cancel()
        val item = _state.value.items.firstOrNull { it.id == itemId }
        if (item != null && deletePartial && item.localPath.isNotBlank()) {
            runCatching {
                val f = File(item.localPath)
                if (f.exists()) f.delete()
                val p = File("${item.localPath}.part")
                if (p.exists()) p.delete()
            }
        }
        updateItem(itemId) {
            it.copy(
                status = TaskStatusPro.CANCELLED,
                smoothedSpeedBps = 0L,
                keepPartialOnCancel = !deletePartial
            )
        }
        appendLog(itemId, findFilename(itemId), "WARN", if (deletePartial) "Dibatalkan & file .part dihapus" else "Dibatalkan (data sementara disimpan)")
    }

    fun removeItem(itemId: String) {
        activeJobs.remove(itemId)?.cancel()
        _state.update { cur ->
            val next = cur.items.filterNot { it.id == itemId }
            repo.saveItems(next)
            cur.copy(items = next)
        }
    }

    fun ingestExtractedLinks(rawJson: String) {
        val links = runCatching {
            val cleaned = rawJson.trim().removeSurrounding("\"").replace("\\\"", "\"")
            val arr = JSONArray(cleaned)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
        _state.update {
            it.copy(
                extractedLinks = links,
                statusBanner = if (links.isEmpty()) "Tidak ditemukan tautan cocok di halaman aktif." else "${links.size} tautan berhasil diekstrak."
            )
        }
    }

    fun sendToAria2(url: String, filename: String) {
        val s = _state.value.settings
        viewModelScope.launch(Dispatchers.IO) {
            val payload = DownloadProEngine.buildAria2AddUriPayload(url, filename, s.aria2RpcSecret, emptyMap())
            val res = DownloadProEngine.sendToAria2Rpc(s.aria2RpcUrl, payload)
            res.onSuccess {
                appendLog("aria2", filename, "INFO", "Terkirim ke aria2 RPC")
                showBanner("Tautan berhasil dikirim ke aria2.")
            }.onFailure { err ->
                appendLog("aria2", filename, "ERROR", "Gagal RPC aria2: ${err.message}")
                showBanner("Gagal terhubung ke aria2: ${err.message}")
            }
        }
    }

    fun verifyItemChecksum(itemId: String, expected: String) {
        val item = _state.value.items.firstOrNull { it.id == itemId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(item.localPath)
            if (!file.exists()) {
                showBanner("Berkas lokal belum ditemukan.")
                return@launch
            }
            val actual = runCatching { DownloadProEngine.computeFileDigest(file, "SHA-256") }.getOrDefault("")
            val ok = expected.isBlank() || DownloadProEngine.verifyChecksum(file, expected)
            updateItem(itemId) { it.copy(sha256 = actual, expectedChecksum = expected) }
            appendLog(itemId, item.filename, if (ok) "INFO" else "ERROR", if (ok) "Integritas SHA-256 cocok" else "Checksum TIDAK cocok")
            showBanner(if (ok) "Checksum valid." else "Peringatan: checksum tidak cocok!")
        }
    }

    fun clearLogs() {
        repo.saveLogs(emptyList())
        _state.update { it.copy(logs = emptyList()) }
    }

    private suspend fun runDownloadJob(initial: DownloadProItem) {
        val s = _state.value.settings
        val urlsToTry = listOf(initial.url) + initial.mirrorUrls
        var lastError = ""
        for (targetUrl in urlsToTry) {
            try {
                executeSingleUrlTransfer(initial, targetUrl, s)
                activeJobs.remove(initial.id)
                return
            } catch (e: Exception) {
                lastError = e.message ?: "Galat transfer"
                appendLog(initial.id, initial.filename, "WARN", "Gagal pada $targetUrl: $lastError")
            }
        }
        updateItem(initial.id) { it.copy(status = TaskStatusPro.FAILED, smoothedSpeedBps = 0L, errorMessage = lastError) }
        appendLog(initial.id, initial.filename, "ERROR", "Unduhan gagal setelah seluruh mirror dicoba")
        activeJobs.remove(initial.id)
    }

    private suspend fun executeSingleUrlTransfer(item: DownloadProItem, targetUrl: String, s: DownloadProSettings) {
        val dir = File(baseDownloadDir, item.saveSubfolder.removePrefix("Downloads").trimStart('/'))
        if (!dir.exists()) dir.mkdirs()
        val destFile = File(dir, item.filename)
        val partFile = if (s.usePartExtensionGuard) File(dir, "${item.filename}.part") else destFile
        val existingLen = if (partFile.exists()) partFile.length() else 0L

        val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = (s.stallTimeoutSeconds * 1000).coerceIn(5_000, 120_000)
            if (existingLen > 0L) setRequestProperty("Range", "bytes=$existingLen-")
            if (item.referrerOverride.isNotBlank()) setRequestProperty("Referer", item.referrerOverride)
            if (item.customCookieHeader.isNotBlank()) setRequestProperty("Cookie", item.customCookieHeader)
            if (item.customUserAgent.isNotBlank()) setRequestProperty("User-Agent", item.customUserAgent)
        }
        conn.connect()
        val code = conn.responseCode
        val headersSummary = conn.headerFields.entries.joinToString("\n") { "${it.key ?: "Status"}: ${it.value.joinToString(", ")}" }
        val mime = conn.contentType.orEmpty()
        val etag = conn.getHeaderField("ETag").orEmpty()
        val contentLength = conn.contentLengthLong
        val total = when {
            code == HttpURLConnection.HTTP_PARTIAL && contentLength >= 0 -> existingLen + contentLength
            contentLength >= 0 -> contentLength
            else -> -1L
        }
        val finalName = DownloadProEngine.guessFilenameFromUrl(
            targetUrl,
            conn.getHeaderField("Content-Disposition"),
            s.maxFilenameLength
        )
        val segs = DownloadProEngine.planSegments(total, s.maxSegments)

        updateItem(item.id) {
            it.copy(
                filename = finalName,
                mimeType = mime,
                etag = etag,
                totalBytes = total,
                localPath = destFile.absolutePath,
                rawHeaders = headersSummary,
                segments = segs,
                status = TaskStatusPro.RUNNING,
                errorMessage = ""
            )
        }
        appendLog(item.id, finalName, "INFO", "HTTP $code • Total: ${DownloadProEngine.formatBytes(total)} • Segmen: ${segs.size}")

        if (s.saveRawResponseHeaders) {
            DownloadProEngine.saveRawHeadersSidecar(dir, finalName, headersSummary)
        }

        val startAt = if (code == HttpURLConnection.HTTP_PARTIAL) existingLen else 0L
        var downloaded = startAt
        var emaSpeed = 0.0
        var lastTickMs = System.currentTimeMillis()
        var lastTickBytes = downloaded
        val bufSize = (s.ramWriteBufferMb.coerceIn(1, 8)) * 1024 * 64
        val buffer = ByteArray(bufSize)

        RandomAccessFile(partFile, "rw").use { raf ->
            raf.seek(startAt)
            conn.inputStream.use { input ->
                while (viewModelScope.isActive) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    raf.write(buffer, 0, read)
                    downloaded += read
                    val now = System.currentTimeMillis()
                    val dt = now - lastTickMs
                    if (dt >= 350L) {
                        val instBps = ((downloaded - lastTickBytes) * 1000L / dt).coerceAtLeast(0L)
                        emaSpeed = if (emaSpeed == 0.0) instBps.toDouble() else (emaSpeed * 0.65 + instBps * 0.35)
                        lastTickMs = now
                        lastTickBytes = downloaded
                        updateItem(item.id) {
                            it.copy(bytesDownloaded = downloaded, smoothedSpeedBps = emaSpeed.toLong(), diskWriteBps = instBps)
                        }
                    }
                }
            }
        }
        conn.disconnect()

        if (s.usePartExtensionGuard && s.atomicRenameOnComplete && partFile != destFile) {
            if (destFile.exists()) destFile.delete()
            partFile.renameTo(destFile)
        }
        updateItem(item.id) { it.copy(status = TaskStatusPro.VERIFYING, bytesDownloaded = downloaded) }
        val sha256 = runCatching { DownloadProEngine.computeFileDigest(destFile, "SHA-256") }.getOrDefault("")
        val checksumOk = item.expectedChecksum.isBlank() || DownloadProEngine.verifyChecksum(destFile, item.expectedChecksum)

        _state.update { cur ->
            val nextSettings = cur.settings.copy(totalAllTimeBytes = cur.settings.totalAllTimeBytes + downloaded)
            repo.saveSettings(nextSettings)
            cur.copy(settings = nextSettings)
        }
        updateItem(item.id) {
            it.copy(
                status = if (checksumOk) TaskStatusPro.COMPLETED else TaskStatusPro.FAILED,
                bytesDownloaded = downloaded,
                totalBytes = if (total < 0) downloaded else total,
                sha256 = sha256,
                smoothedSpeedBps = 0L,
                completedAtMs = System.currentTimeMillis(),
                localPath = destFile.absolutePath,
                errorMessage = if (checksumOk) "" else "Checksum tidak cocok"
            )
        }
        appendLog(item.id, finalName, if (checksumOk) "INFO" else "ERROR", "Selesai • SHA-256: ${sha256.take(12)}...")
    }

    private fun updateItem(id: String, transform: (DownloadProItem) -> DownloadProItem) {
        _state.update { cur ->
            val next = cur.items.map { if (it.id == id) transform(it) else it }
            repo.saveItems(next)
            cur.copy(items = next)
        }
    }

    private fun appendLog(itemId: String, filename: String, level: String, message: String) {
        val entry = DownloadLogEntry(itemId = itemId, filename = filename, level = level, message = message)
        _state.update { cur ->
            val next = (listOf(entry) + cur.logs).take(150)
            repo.saveLogs(next)
            cur.copy(logs = next)
        }
    }

    private fun findFilename(id: String): String =
        _state.value.items.firstOrNull { it.id == id }?.filename ?: "unduhan"

    fun exportHistoryCsv(): String = DownloadProEngine.exportHistoryCsv(_state.value.items)
    fun exportHistoryJson(): String = DownloadProEngine.exportHistoryJson(_state.value.items)
    fun exportHistoryHtml(): String = DownloadProEngine.exportHistoryHtml(_state.value.items)
    fun exportFailedUrls(): String = DownloadProEngine.exportFailedUrls(_state.value.items)
    fun showBanner(msg: String?) { _state.update { it.copy(statusBanner = msg) } }
}
