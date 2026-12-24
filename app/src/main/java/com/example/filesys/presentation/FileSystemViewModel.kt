package com.example.filesys.presentation

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.filesys.data.FileSystemRepository
import com.example.filesys.domain.AppIconVariant
import com.example.filesys.domain.CustomExternalAppRule
import com.example.filesys.domain.DomainDownloadRule
import com.example.filesys.domain.FileSortField
import com.example.filesys.domain.FileSystemEngine
import com.example.filesys.domain.FileSystemSettings
import com.example.filesys.domain.FileSystemUiState
import com.example.filesys.domain.LocalBookmarkEntry
import com.example.filesys.domain.LocalFileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.UUID

class FileSystemViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = FileSystemRepository(application)
    private val sandboxDirs = FileSystemEngine.ensureSandboxStructure(application)

    private val _state = MutableStateFlow(FileSystemUiState())
    val state: StateFlow<FileSystemUiState> = _state.asStateFlow()

    init {
        val loaded = repo.loadSettings()
        val defaultLeft = sandboxDirs["downloads"]?.absolutePath ?: application.filesDir.absolutePath
        val defaultRight = sandboxDirs["projects"]?.absolutePath ?: application.cacheDir.absolutePath
        val defaultWatch = loaded.watchFolderPath.ifBlank { sandboxDirs["watch"]?.absolutePath.orEmpty() }
        val defaultBookmarks = if (loaded.localBookmarks.isEmpty()) {
            listOf(
                LocalBookmarkEntry("bm_dl", "Unduhan", defaultLeft),
                LocalBookmarkEntry("bm_proj", "Proyek", defaultRight),
                LocalBookmarkEntry("bm_shot", "Tangkapan Layar", sandboxDirs["screenshots"]?.absolutePath.orEmpty()),
                LocalBookmarkEntry("bm_watch", "Folder Pantau", defaultWatch)
            )
        } else loaded.localBookmarks

        val initSettings = loaded.copy(
            watchFolderPath = defaultWatch,
            localBookmarks = defaultBookmarks
        )
        _state.update {
            it.copy(
                settings = initSettings,
                leftPath = defaultLeft,
                rightPath = defaultRight
            )
        }
        FileSystemEngine.updateOsJumpListShortcuts(application)
        refreshDirectories()
        refreshSystemStatus()
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    fun updateSettings(transform: (FileSystemSettings) -> FileSystemSettings) {
        val updated = transform(_state.value.settings)
        repo.saveSettings(updated)
        _state.update { it.copy(settings = updated) }
        refreshDirectories()
    }

    fun refreshDirectories() {
        val cur = _state.value
        val s = cur.settings
        viewModelScope.launch(Dispatchers.IO) {
            val left = FileSystemEngine.listDirectory(
                cur.leftPath, s.showHiddenFiles, s.followSymlinksSafely,
                cur.searchQuery, cur.extensionFilter, s.sortField, s.sortAscending
            )
            val right = FileSystemEngine.listDirectory(
                cur.rightPath, s.showHiddenFiles, s.followSymlinksSafely,
                "", "", s.sortField, s.sortAscending
            )
            val zeroBytes = (left + right).filter { !it.isDirectory && it.sizeBytes == 0L }.distinctBy { it.path }
            _state.update { it.copy(leftItems = left, rightItems = right, zeroByteFiles = zeroBytes) }
        }
    }

    fun navigateLeft(path: String) {
        _state.update { it.copy(leftPath = path, selectedPaths = emptySet()) }
        refreshDirectories()
    }

    fun navigateRight(path: String) {
        _state.update { it.copy(rightPath = path) }
        refreshDirectories()
    }

    fun goUpLeft() {
        val cur = File(_state.value.leftPath)
        val rootPath = sandboxDirs["root"]?.absolutePath ?: getApplication<Application>().filesDir.absolutePath
        val parent = cur.parentFile
        if (parent != null && parent.absolutePath.startsWith(rootPath.substringBeforeLast('/'))) {
            navigateLeft(parent.absolutePath)
        }
    }

    fun setSearchAndFilter(query: String, ext: String) {
        _state.update { it.copy(searchQuery = query, extensionFilter = ext) }
        refreshDirectories()
    }

    fun setSort(field: FileSortField) {
        updateSettings {
            if (it.sortField == field) it.copy(sortAscending = !it.sortAscending)
            else it.copy(sortField = field, sortAscending = true)
        }
    }

    fun toggleSelection(path: String) {
        _state.update {
            val next = if (path in it.selectedPaths) it.selectedPaths - path else it.selectedPaths + path
            it.copy(selectedPaths = next)
        }
    }

    fun clearSelection() {
        _state.update { it.copy(selectedPaths = emptySet()) }
    }

    fun createTextFileInLeft(fileName: String, content: String) {
        val clean = fileName.trim().ifBlank { "catatan_${System.currentTimeMillis() % 10000}.txt" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        viewModelScope.launch(Dispatchers.IO) {
            val target = File(_state.value.leftPath, clean)
            runCatching {
                target.writeText(content, Charsets.UTF_8)
            }.onSuccess {
                refreshDirectories()
                showBanner("Berkas ${target.name} disimpan")
            }.onFailure {
                showBanner("Gagal menyimpan berkas: ${it.message}")
            }
        }
    }

    fun createSubfolderInLeft(folderName: String) {
        val clean = folderName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val dir = File(_state.value.leftPath, clean)
            if (dir.mkdirs()) {
                refreshDirectories()
                showBanner("Folder $clean dibuat")
            } else {
                showBanner("Folder sudah ada atau gagal dibuat")
            }
        }
    }

    fun copySelectedToRight(move: Boolean) {
        val selected = _state.value.selectedPaths.toList()
        val destDir = File(_state.value.rightPath)
        if (selected.isEmpty() || !destDir.isDirectory) {
            showBanner("Pilih minimal 1 file di panel kiri")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            var done = 0
            selected.forEach { p ->
                val src = File(p)
                if (!src.exists()) return@forEach
                val dst = File(destDir, src.name)
                runCatching {
                    if (src.isDirectory) src.copyRecursively(dst, overwrite = true)
                    else src.copyTo(dst, overwrite = true)
                    if (move) {
                        if (src.isDirectory) src.deleteRecursively() else src.delete()
                    }
                    done++
                }
            }
            _state.update { it.copy(selectedPaths = emptySet()) }
            refreshDirectories()
            showBanner(if (move) "$done item dipindahkan ke ${destDir.name}" else "$done item disalin ke ${destDir.name}")
        }
    }

    fun deleteFileSafe(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val f = File(path)
            val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
            refreshDirectories()
            showBanner(if (ok) "${f.name} dihapus" else "Gagal menghapus ${f.name} (mungkin terkunci)")
        }
    }

    fun openQuickPreview(item: LocalFileItem) {
        if (item.isDirectory) {
            navigateLeft(item.path)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val payload = FileSystemEngine.buildQuickPreview(File(item.path))
            _state.update { it.copy(quickPreview = payload) }
        }
    }

    fun dismissQuickPreview() {
        _state.update { it.copy(quickPreview = null) }
    }

    fun saveEditedTextFile(path: String, newText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(path).writeText(newText, Charsets.UTF_8) }
                .onSuccess {
                    openQuickPreview(
                        LocalFileItem(File(path).name, path, false, File(path).length(), System.currentTimeMillis(), File(path).extension, false, false, "text/plain")
                    )
                    refreshDirectories()
                    showBanner("Perubahan teks disimpan ke disk")
                }
                .onFailure { showBanner("Gagal menyimpan berkas: ${it.message}") }
        }
    }

    fun convertLineEndingsForPreview(path: String, toCrlf: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (FileSystemEngine.convertLineEndings(File(path), toCrlf)) {
                openQuickPreview(
                    LocalFileItem(File(path).name, path, false, File(path).length(), System.currentTimeMillis(), File(path).extension, false, false, "text/plain")
                )
                showBanner(if (toCrlf) "Dikonversi ke CRLF (Windows)" else "Dikonversi ke LF (Unix/macOS)")
            }
        }
    }

    fun convertEncodingToUtf8(path: String, sourceCharset: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (FileSystemEngine.convertCharsetToUtf8(File(path), sourceCharset)) {
                openQuickPreview(
                    LocalFileItem(File(path).name, path, false, File(path).length(), System.currentTimeMillis(), File(path).extension, false, false, "text/plain")
                )
                showBanner("Encoding dikonversi dari $sourceCharset ke UTF-8")
            } else {
                showBanner("Gagal mengonversi encoding")
            }
        }
    }

    fun batchRenameSelected(prefix: String, suffix: String, regexFind: String, regexReplace: String) {
        val selected = _state.value.selectedPaths.toList()
        if (selected.isEmpty()) {
            showBanner("Pilih berkas terlebih dahulu untuk ganti nama massal")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val cnt = FileSystemEngine.batchRename(selected, prefix, suffix, regexFind, regexReplace, 1)
            _state.update { it.copy(selectedPaths = emptySet()) }
            refreshDirectories()
            showBanner("$cnt berkas berhasil diganti namanya")
        }
    }

    fun zipSelectedFiles(zipName: String) {
        val selected = _state.value.selectedPaths.map { File(it) }.filter { it.exists() }
        if (selected.isEmpty()) {
            showBanner("Pilih berkas yang ingin dikompres menjadi ZIP")
            return
        }
        val cleanZip = zipName.trim().ifBlank { "arsip_${System.currentTimeMillis() % 10000}.zip" }
            .let { if (it.endsWith(".zip", true)) it else "$it.zip" }
        viewModelScope.launch(Dispatchers.IO) {
            val outZip = File(_state.value.leftPath, cleanZip)
            val count = FileSystemEngine.createZip(selected, outZip)
            _state.update { it.copy(selectedPaths = emptySet()) }
            refreshDirectories()
            showBanner("$count berkas dikompres ke $cleanZip")
        }
    }

    fun inspectArchiveUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val name = resolveDisplayName(uri) ?: "arsip.zip"
            val result = FileSystemEngine.inspectArchiveStream(name) {
                ctx.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Tidak dapat membuka arsip")
            }
            _state.update { it.copy(archiveResult = result) }
            showBanner("${result.formatLabel}: ${result.note}")
        }
    }

    fun inspectArchiveLocal(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val f = File(path)
            val result = FileSystemEngine.inspectArchiveStream(f.name) { FileInputStream(f) }
            _state.update { it.copy(archiveResult = result) }
            showBanner("${result.formatLabel}: ${result.note}")
        }
    }

    fun extractArchiveUri(uri: Uri, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val name = resolveDisplayName(uri)?.substringBeforeLast('.') ?: "ekstrak"
            val dest = File(_state.value.leftPath, name)
            val (_, msg) = FileSystemEngine.extractZipWithPasswordCheck(
                { ctx.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Stream gagal") },
                dest,
                password
            )
            refreshDirectories()
            showBanner(msg)
        }
    }

    fun computeHashesFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val name = resolveDisplayName(uri) ?: "berkas"
            runCatching {
                val inp = ctx.contentResolver.openInputStream(uri) ?: return@launch
                FileSystemEngine.computeHashes(name, inp)
            }.onSuccess { rep ->
                val cmp = _state.value.hashCompareTarget.trim()
                val match = computeHashMatch(rep, cmp)
                _state.update { it.copy(hashReport = rep, hashCompareMatch = match) }
                showBanner("Hash dihitung untuk $name")
            }.onFailure { showBanner("Gagal menghitung hash berkas") }
        }
    }

    fun computeHashesFromLocal(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val f = File(path)
            runCatching { FileSystemEngine.computeHashes(f.name, FileInputStream(f)) }
                .onSuccess { rep ->
                    val cmp = _state.value.hashCompareTarget.trim()
                    _state.update { it.copy(hashReport = rep, hashCompareMatch = computeHashMatch(rep, cmp)) }
                }
        }
    }

    fun compareHashWith(expected: String) {
        val rep = _state.value.hashReport
        _state.update { it.copy(hashCompareTarget = expected, hashCompareMatch = if (rep != null) computeHashMatch(rep, expected) else null) }
    }

    private fun computeHashMatch(rep: com.example.filesys.domain.FileHashReport, expected: String): Boolean? {
        val clean = expected.trim().lowercase()
        if (clean.isBlank()) return null
        return listOf(rep.md5, rep.sha1, rep.sha256, rep.sha512, rep.crc32.lowercase()).any { it == clean }
    }

    fun encodeBase64Input(txt: String) {
        _state.update { it.copy(base64TextInput = txt, base64Output = FileSystemEngine.encodeBase64Text(txt)) }
    }

    fun decodeBase64Input(b64: String) {
        _state.update { it.copy(base64TextInput = b64, base64Output = FileSystemEngine.decodeBase64Text(b64)) }
    }

    fun encodeFileBase64(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val out = FileSystemEngine.encodeFileBase64(File(path))
            _state.update { it.copy(base64Output = out) }
            showBanner("Berkas dikonversi ke Base64 (${out.length} karakter)")
        }
    }

    fun inspectAndStripExif(uri: Uri, stripCopy: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val ctx = getApplication<Application>()
            val name = resolveDisplayName(uri) ?: "foto.jpg"
            val temp = File(ctx.cacheDir, "exif_tmp_$name")
            ctx.contentResolver.openInputStream(uri)?.use { inp ->
                temp.outputStream().use { out -> inp.copyTo(out) }
            }
            val report = FileSystemEngine.readExif(temp)
            _state.update { it.copy(exifReport = report) }
            if (stripCopy) {
                val cleanOut = File(sandboxDirs["downloads"], "clean_${System.currentTimeMillis() % 10000}_$name")
                val ok = FileSystemEngine.stripExifCopy(temp, cleanOut)
                refreshDirectories()
                showBanner(if (ok) "Salinan foto bersih tanpa GPS/EXIF disimpan ke ${cleanOut.name}" else "Gagal membersihkan EXIF")
            } else {
                showBanner(if (report != null) "Metadata EXIF terbaca" else "Tidak ada data EXIF pada foto ini")
            }
        }
    }

    fun splitLocalFile(path: String, chunkMb: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val parts = FileSystemEngine.splitFile(File(path), chunkMb)
            refreshDirectories()
            showBanner("Berkas dipecah menjadi ${parts.size} bagian")
        }
    }

    fun joinLocalSplit(firstPartPath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val f = File(firstPartPath)
            val baseName = f.name.replace(Regex("\\.\\d{3}$"), "")
            val out = File(f.parentFile, "gabungan_$baseName")
            val cnt = FileSystemEngine.joinSplitFiles(f, out)
            refreshDirectories()
            showBanner("Menggabungkan $cnt pecahan ke ${out.name}")
        }
    }

    fun compareTwoSelectedTextFiles() {
        val sel = _state.value.selectedPaths.map { File(it) }.filter { it.isFile }
        if (sel.size < 2) {
            showBanner("Pilih tepat 2 berkas teks di panel kiri untuk membandingkan perbedaan")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val l1 = runCatching { sel[0].readLines().take(150) }.getOrDefault(emptyList())
            val l2 = runCatching { sel[1].readLines().take(150) }.getOrDefault(emptyList())
            val diffs = FileSystemEngine.computeLineDiff(l1, l2)
            _state.update { it.copy(fileDiffLines = diffs) }
            showBanner("Perbandingan ${sel[0].name} vs ${sel[1].name} siap")
        }
    }

    fun runFolderSyncPreview() {
        val left = File(_state.value.leftPath)
        val right = File(_state.value.rightPath)
        viewModelScope.launch(Dispatchers.IO) {
            val diffs = FileSystemEngine.compareFoldersSync(left, right)
            _state.update { it.copy(syncDiffs = diffs) }
            showBanner("Pratinjau sinkronisasi: ${diffs.size} item dibandingkan")
        }
    }

    fun scanDuplicatesAndStorage() {
        val ctx = getApplication<Application>()
        val targetDir = File(_state.value.leftPath)
        viewModelScope.launch(Dispatchers.IO) {
            val breakdown = FileSystemEngine.measureStorageBreakdown(ctx)
            val dups = FileSystemEngine.findDuplicateFiles(targetDir)
            val tree = FileSystemEngine.exportDirectoryTreeAscii(targetDir, _state.value.settings.showHiddenFiles)
            _state.update {
                it.copy(storageBreakdown = breakdown, duplicateGroups = dups, treeAsciiPreview = tree)
            }
            showBanner("Diagnostik penyimpanan & ${dups.size} grup duplikat ditemukan")
        }
    }

    fun cleanEmptyAndOrphans() {
        val ctx = getApplication<Application>()
        val root = sandboxDirs["root"] ?: ctx.filesDir
        viewModelScope.launch(Dispatchers.IO) {
            val (cnt, freed) = FileSystemEngine.cleanEmptyAndOrphaned(root, ctx.cacheDir)
            refreshDirectories()
            scanDuplicatesAndStorage()
            showBanner("Membersihkan $cnt folder kosong/file sisa (${FileSystemEngine.formatBytes(freed)})")
        }
    }

    fun addLocalBookmark(label: String, path: String) {
        val clean = label.trim().ifBlank { File(path).name.ifBlank { "Folder" } }
        updateSettings { s ->
            if (s.localBookmarks.any { it.path == path }) s
            else s.copy(localBookmarks = s.localBookmarks + LocalBookmarkEntry("bm_${UUID.randomUUID()}", clean, path))
        }
        showBanner("Folder '$clean' disematkan ke bookmark lokal")
    }

    fun addDomainRule(domain: String, subfolder: String, regexPat: String) {
        if (domain.isBlank() || subfolder.isBlank()) return
        updateSettings { s ->
            s.copy(
                domainDownloadRules = s.domainDownloadRules + DomainDownloadRule(
                    "rule_${UUID.randomUUID()}", domain.trim(), subfolder.trim(), regexPat.trim(), "_"
                )
            )
        }
        showBanner("Aturan simpan unduhan untuk $domain ditambahkan")
    }

    fun removeDomainRule(id: String) {
        updateSettings { s -> s.copy(domainDownloadRules = s.domainDownloadRules.filterNot { it.id == id }) }
    }

    fun addCustomExternalApp(label: String, extCsv: String) {
        if (label.isBlank()) return
        updateSettings { s ->
            s.copy(customExternalApps = s.customExternalApps + CustomExternalAppRule("app_${UUID.randomUUID()}", label.trim(), "", extCsv.trim()))
        }
    }

    fun selectIconAndBadge(variant: AppIconVariant, badgeLabel: String) {
        updateSettings { it.copy(selectedIconVariant = variant, profileBadgeLabel = badgeLabel.trim().ifBlank { "Pribadi" }) }
        FileSystemEngine.updateOsJumpListShortcuts(getApplication())
        showBanner("Gaya ikon '${variant.label}' & lencana '${badgeLabel}' diterapkan")
    }

    fun refreshSystemStatus() {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val fonts = FileSystemEngine.scanSystemFonts()
            val (batSaver, proxyStr) = FileSystemEngine.queryOsPowerAndProxy(ctx)
            val diag = FileSystemEngine.buildSystemDiagnosticReport(ctx, _state.value.settings)
            _state.update {
                it.copy(
                    systemFonts = fonts,
                    batterySaverActive = batSaver,
                    systemProxySummary = proxyStr,
                    systemDiagnosticsReport = diag
                )
            }
        }
    }

    fun saveLatestClipboardImage(pngBytes: ByteArray): String? {
        val shotDir = sandboxDirs["screenshots"] ?: return null
        val out = File(shotDir, "clipboard_${System.currentTimeMillis()}.png")
        out.writeBytes(pngBytes)
        refreshDirectories()
        return out.name
    }

    fun getSandboxDir(key: String): File =
        sandboxDirs[key] ?: getApplication<Application>().filesDir

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
}
