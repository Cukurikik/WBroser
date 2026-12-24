package com.example.filesys.domain

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.ExifInterface
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.util.Base64
import android.webkit.MimeTypeMap
import android.webkit.WebView
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object FileSystemEngine {

    private val textExtensions = setOf(
        "txt", "md", "json", "yaml", "yml", "xml", "html", "htm", "css", "js", "ts",
        "kt", "java", "py", "rs", "go", "cpp", "c", "h", "sh", "ini", "cfg", "csv",
        "tsv", "log", "env", "gitignore", "url", "webloc", "ps", "svg", "sql"
    )
    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
    private val mediaExtensions = setOf("mp3", "mp4", "mkv", "wav", "flac", "ogg", "opus", "m4a", "webm")

    fun ensureSandboxStructure(context: Context): Map<String, File> {
        val root = File(context.filesDir, "wbroser_fs").apply { mkdirs() }
        val downloads = File(root, "Downloads").apply { mkdirs() }
        val projects = File(root, "Projects").apply { mkdirs() }
        val screenshots = File(root, "Screenshots").apply { mkdirs() }
        val watch = File(root, "WatchFolder").apply { mkdirs() }
        val tempRam = File(context.cacheDir, "ram_temp").apply { mkdirs() }
        return mapOf(
            "root" to root,
            "downloads" to downloads,
            "projects" to projects,
            "screenshots" to screenshots,
            "watch" to watch,
            "temp" to tempRam
        )
    }

    fun isSymlink(file: File): Boolean = runCatching {
        val parent = file.parentFile?.canonicalFile ?: return@runCatching false
        val fileInCanonical = File(parent, file.name)
        fileInCanonical.canonicalFile != fileInCanonical.absoluteFile
    }.getOrDefault(false)

    fun listDirectory(
        dirPath: String,
        showHidden: Boolean,
        followSymlinks: Boolean,
        query: String,
        extFilter: String,
        sortField: FileSortField,
        ascending: Boolean
    ): List<LocalFileItem> {
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val children = dir.listFiles()?.toList().orEmpty()
        val q = query.trim().lowercase(Locale.ROOT)
        val ext = extFilter.trim().trimStart('.').lowercase(Locale.ROOT)

        val mapped = children.mapNotNull { f ->
            val hidden = f.isHidden || f.name.startsWith(".")
            if (!showHidden && hidden) return@mapNotNull null
            val sym = isSymlink(f)
            if (sym && !followSymlinks) return@mapNotNull null
            val fileExt = if (f.isDirectory) "" else f.extension.lowercase(Locale.ROOT)
            if (q.isNotEmpty() && !f.name.lowercase(Locale.ROOT).contains(q)) return@mapNotNull null
            if (ext.isNotEmpty() && !f.isDirectory && fileExt != ext) return@mapNotNull null
            val mime = if (f.isDirectory) "inode/directory"
            else MimeTypeMap.getSingleton().getMimeTypeFromExtension(fileExt) ?: "application/octet-stream"
            LocalFileItem(
                name = f.name,
                path = f.absolutePath,
                isDirectory = f.isDirectory,
                sizeBytes = if (f.isDirectory) (f.listFiles()?.size?.toLong() ?: 0L) else f.length(),
                lastModifiedMs = f.lastModified(),
                extension = fileExt,
                isHidden = hidden,
                isSymlink = sym,
                mimeType = mime,
                canRead = f.canRead()
            )
        }

        val comparator = when (sortField) {
            FileSortField.NAME -> compareBy<LocalFileItem>({ !it.isDirectory }, { it.name.lowercase(Locale.ROOT) })
            FileSortField.SIZE -> compareBy<LocalFileItem>({ !it.isDirectory }, { it.sizeBytes })
            FileSortField.MODIFIED -> compareBy<LocalFileItem>({ !it.isDirectory }, { it.lastModifiedMs })
        }
        val sorted = mapped.sortedWith(comparator)
        return if (ascending) sorted else sorted.reversed()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun buildQuickPreview(file: File): QuickPreviewPayload {
        val ext = file.extension.lowercase(Locale.ROOT)
        val size = file.length()
        if (ext == "pdf") {
            return QuickPreviewPayload(
                title = file.name,
                path = file.absolutePath,
                kind = PreviewKind.PDF_INFO,
                textContent = "Dokumen PDF lokal (${formatBytes(size)}).\nGunakan tombol 'Buka di Tab' atau aplikasi eksternal untuk merender halaman.",
                sizeBytes = size
            )
        }
        if (ext in mediaExtensions) {
            return QuickPreviewPayload(
                title = file.name,
                path = file.absolutePath,
                kind = PreviewKind.AUDIO_VIDEO,
                textContent = "Berkas media ($ext) • ${formatBytes(size)}",
                sizeBytes = size
            )
        }
        if (ext in imageExtensions) {
            val exif = readExif(file)
            return QuickPreviewPayload(
                title = file.name,
                path = file.absolutePath,
                kind = PreviewKind.IMAGE,
                imagePath = file.absolutePath,
                exif = exif,
                sizeBytes = size
            )
        }
        val headBytes = runCatching {
            FileInputStream(file).use { inp ->
                val buf = ByteArray(minOf(size, 64_000L).toInt())
                val read = inp.read(buf)
                if (read > 0) buf.copyOf(read) else ByteArray(0)
            }
        }.getOrDefault(ByteArray(0))

        val looksText = ext in textExtensions || (!headBytes.contains(0.toByte()) && headBytes.isNotEmpty())
        return if (looksText) {
            val rawStr = String(headBytes, Charsets.UTF_8)
            val crlfCount = Regex("\r\n").findAll(rawStr).count()
            val lfCount = rawStr.count { it == '\n' } - crlfCount
            val eol = if (crlfCount > lfCount) "CRLF" else "LF"
            val numbered = rawStr.lines().take(250).mapIndexed { i, ln ->
                String.format(Locale.US, "%4d | %s", i + 1, ln)
            }.joinToString("\n")
            QuickPreviewPayload(
                title = file.name,
                path = file.absolutePath,
                kind = PreviewKind.TEXT_CODE,
                textContent = numbered,
                hexContent = formatHexDump(headBytes.copyOf(minOf(headBytes.size, 1024))),
                sizeBytes = size,
                encodingName = "UTF-8",
                lineEndingLabel = eol
            )
        } else {
            QuickPreviewPayload(
                title = file.name,
                path = file.absolutePath,
                kind = PreviewKind.HEX_BINARY,
                hexContent = formatHexDump(headBytes.copyOf(minOf(headBytes.size, 2048))),
                sizeBytes = size
            )
        }
    }

    fun formatHexDump(bytes: ByteArray): String {
        if (bytes.isEmpty()) return "(Berkas kosong 0 byte)"
        val sb = StringBuilder()
        var off = 0
        while (off < bytes.size) {
            val lineEnd = minOf(off + 16, bytes.size)
            sb.append(String.format(Locale.US, "%08X  ", off))
            for (i in 0 until 16) {
                if (off + i < lineEnd) {
                    sb.append(String.format(Locale.US, "%02X ", bytes[off + i].toInt() and 0xFF))
                } else {
                    sb.append("   ")
                }
                if (i == 7) sb.append(' ')
            }
            sb.append(" |")
            for (i in off until lineEnd) {
                val c = bytes[i].toInt() and 0xFF
                sb.append(if (c in 32..126) c.toChar() else '.')
            }
            sb.append("|\n")
            off += 16
        }
        return sb.toString()
    }

    fun batchRename(
        paths: List<String>,
        prefix: String,
        suffix: String,
        regexFind: String,
        regexReplace: String,
        startIndex: Int
    ): Int {
        var count = 0
        val compiledRegex = regexFind.takeIf { it.isNotBlank() }?.let { runCatching { Regex(it) }.getOrNull() }
        paths.forEachIndexed { idx, p ->
            val src = File(p)
            if (!src.exists() || src.isDirectory) return@forEachIndexed
            val base = src.nameWithoutExtension
            val ext = src.extension
            val replaced = compiledRegex?.replace(base, regexReplace) ?: base
            val seq = if (prefix.isBlank() && suffix.isBlank() && compiledRegex == null) {
                "_${startIndex + idx}"
            } else ""
            val newBase = "$prefix$replaced$suffix$seq"
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .ifBlank { "file_${startIndex + idx}" }
            val newName = if (ext.isNotBlank()) "$newBase.$ext" else newBase
            val target = File(src.parentFile, newName)
            if (!target.exists() && src.renameTo(target)) {
                count++
            }
        }
        return count
    }

    fun applyDownloadNamingRule(
        domain: String,
        rawName: String,
        rules: List<DomainDownloadRule>,
        rawFallback: Boolean
    ): Pair<String?, String> {
        val host = domain.lowercase(Locale.ROOT)
        val matched = rules.firstOrNull { host.endsWith(it.domain.lowercase(Locale.ROOT)) }
        var finalName = rawName
        if (matched != null && matched.filenameRegexPattern.isNotBlank()) {
            runCatching {
                finalName = Regex(matched.filenameRegexPattern).replace(finalName, matched.filenameReplacement)
            }
        }
        if (!rawFallback) {
            finalName = finalName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        }
        return (matched?.targetSubfolder?.takeIf { it.isNotBlank() }) to finalName
    }

    fun createZip(files: List<File>, outZip: File): Int {
        var written = 0
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outZip))).use { zos ->
            files.filter { it.exists() }.forEach { f ->
                if (f.isDirectory) {
                    f.walkTopDown().filter { it.isFile }.forEach { child ->
                        val rel = child.relativeTo(f.parentFile ?: f).path
                        zos.putNextEntry(ZipEntry(rel))
                        FileInputStream(child).use { it.copyTo(zos) }
                        zos.closeEntry()
                        written++
                    }
                } else {
                    zos.putNextEntry(ZipEntry(f.name))
                    FileInputStream(f).use { it.copyTo(zos) }
                    zos.closeEntry()
                    written++
                }
            }
        }
        return written
    }

    fun inspectArchiveStream(name: String, inputProvider: () -> InputStream): ArchiveInspectResult {
        val low = name.lowercase(Locale.ROOT)
        return when {
            low.endsWith(".zip") || low.endsWith(".apk") || low.endsWith(".jar") -> inspectZip(name, inputProvider)
            low.endsWith(".tar.gz") || low.endsWith(".tgz") -> inspectTarGzip(name, inputProvider, gzip = true)
            low.endsWith(".tar") -> inspectTarGzip(name, inputProvider, gzip = false)
            low.endsWith(".gz") -> inspectSingleGzip(name, inputProvider)
            low.endsWith(".tar.bz2") || low.endsWith(".bz2") -> inspectBzip2Header(name, inputProvider)
            low.endsWith(".iso") -> inspectIso9660(name, inputProvider)
            else -> ArchiveInspectResult(name, "Format Umum", false, emptyList(), "Format belum dikenali sebagai arsip standar.")
        }
    }

    private fun inspectZip(name: String, inputProvider: () -> InputStream): ArchiveInspectResult {
        val entries = mutableListOf<ArchiveEntryItem>()
        var hasEncrypted = false
        runCatching {
            ZipInputStream(BufferedInputStream(inputProvider())).use { zis ->
                while (true) {
                    val entry = runCatching { zis.nextEntry }.getOrElse { ex ->
                        if (ex.message?.contains("encrypted", ignoreCase = true) == true) {
                            hasEncrypted = true
                        }
                        break
                    } ?: break
                    entries.add(
                        ArchiveEntryItem(
                            path = entry.name,
                            sizeBytes = entry.size.coerceAtLeast(0L),
                            compressedBytes = entry.compressedSize.coerceAtLeast(0L),
                            isDirectory = entry.isDirectory,
                            crc32Hex = if (entry.crc >= 0) entry.crc.toString(16).uppercase(Locale.ROOT) else "",
                            isEncrypted = false
                        )
                    )
                    if (entries.size >= 200) break
                }
            }
        }
        return ArchiveInspectResult(
            sourceName = name,
            formatLabel = "Arsip ZIP",
            requiresPassword = hasEncrypted,
            entries = entries,
            note = if (hasEncrypted) "Arsip memiliki entri terenkripsi; masukkan kata sandi untuk ekstraksi." else "${entries.size} item terbaca"
        )
    }

    fun extractZipWithPasswordCheck(
        inputProvider: () -> InputStream,
        destDir: File,
        password: String
    ): Pair<Int, String> {
        destDir.mkdirs()
        val destCanonical = destDir.canonicalPath
        var extracted = 0
        var errorNote = ""
        runCatching {
            ZipInputStream(BufferedInputStream(inputProvider())).use { zis ->
                while (true) {
                    val entry = runCatching { zis.nextEntry }.getOrElse { ex ->
                        errorNote = ex.message.orEmpty()
                        break
                    } ?: break
                    val outFile = File(destDir, entry.name)
                    if (!outFile.canonicalPath.startsWith(destCanonical + File.separator) &&
                        outFile.canonicalPath != destCanonical
                    ) {
                        continue // Zip-Slip guard
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                        extracted++
                    }
                }
            }
        }.onFailure { errorNote = it.message.orEmpty() }

        val msg = when {
            extracted > 0 -> "Berhasil mengekstrak $extracted berkas ke ${destDir.name}"
            errorNote.contains("encrypted", ignoreCase = true) && password.isBlank() ->
                "Arsip terenkripsi memerlukan kata sandi yang valid"
            errorNote.contains("encrypted", ignoreCase = true) ->
                "Enkripsi ZipCrypto/AES terdeteksi pada stream arsip ($errorNote)"
            errorNote.isNotBlank() -> "Gagal mengekstrak: $errorNote"
            else -> "Tidak ada berkas yang diekstrak"
        }
        return extracted to msg
    }

    private fun inspectTarGzip(name: String, inputProvider: () -> InputStream, gzip: Boolean): ArchiveInspectResult {
        val entries = mutableListOf<ArchiveEntryItem>()
        runCatching {
            val raw = BufferedInputStream(inputProvider())
            val stream: InputStream = if (gzip) GZIPInputStream(raw) else raw
            stream.use { inp ->
                val header = ByteArray(512)
                while (entries.size < 200) {
                    val read = readFully(inp, header)
                    if (read < 512 || header.all { it == 0.toByte() }) break
                    val entryName = header.copyOfRange(0, 100).takeWhile { it != 0.toByte() }.toByteArray().toString(Charsets.UTF_8).trim()
                    if (entryName.isBlank()) break
                    val sizeOctal = header.copyOfRange(124, 136).takeWhile { it != 0.toByte() && it != ' '.code.toByte() }.toByteArray().toString(Charsets.US_ASCII).trim()
                    val size = sizeOctal.toLongOrNull(8) ?: 0L
                    val typeFlag = header[156].toInt().toChar()
                    val isDir = typeFlag == '5' || entryName.endsWith("/")
                    entries.add(ArchiveEntryItem(entryName, size, size, isDir))
                    val skipBytes = ((size + 511) / 512) * 512
                    var rem = skipBytes
                    while (rem > 0) {
                        val skipped = inp.skip(rem)
                        if (skipped <= 0) break
                        rem -= skipped
                    }
                }
            }
        }
        return ArchiveInspectResult(
            sourceName = name,
            formatLabel = if (gzip) "TAR.GZ / TGZ" else "TAR",
            requiresPassword = false,
            entries = entries,
            note = "${entries.size} entri TAR terdeteksi"
        )
    }

    private fun inspectSingleGzip(name: String, inputProvider: () -> InputStream): ArchiveInspectResult {
        var total = 0L
        runCatching {
            GZIPInputStream(BufferedInputStream(inputProvider())).use { gz ->
                val buf = ByteArray(8192)
                while (true) {
                    val r = gz.read(buf)
                    if (r <= 0) break
                    total += r
                }
            }
        }
        val innerName = name.removeSuffix(".gz").removeSuffix(".GZ")
        return ArchiveInspectResult(
            sourceName = name,
            formatLabel = "GZIP",
            requiresPassword = false,
            entries = listOf(ArchiveEntryItem(innerName, total, 0L, false)),
            note = "Ukuran terdekompresi: ${formatBytes(total)}"
        )
    }

    private fun inspectBzip2Header(name: String, inputProvider: () -> InputStream): ArchiveInspectResult {
        val hdr = ByteArray(10)
        val n = runCatching { inputProvider().use { it.read(hdr) } }.getOrDefault(0)
        val valid = n >= 3 && hdr[0] == 'B'.code.toByte() && hdr[1] == 'Z'.code.toByte() && hdr[2] == 'h'.code.toByte()
        val blockLvl = if (n >= 4) hdr[3].toInt().toChar() else '?'
        return ArchiveInspectResult(
            sourceName = name,
            formatLabel = "BZIP2",
            requiresPassword = false,
            entries = listOf(ArchiveEntryItem(name.removeSuffix(".bz2"), 0L, 0L, false)),
            note = if (valid) "Header BZh$blockLvl valid (blok ${blockLvl}00 KB)" else "Header BZIP2 tidak standar"
        )
    }

    private fun inspectIso9660(name: String, inputProvider: () -> InputStream): ArchiveInspectResult {
        val entries = mutableListOf<ArchiveEntryItem>()
        var volumeLabel = ""
        runCatching {
            BufferedInputStream(inputProvider()).use { inp ->
                // Skip system area (16 * 2048 = 32768 bytes)
                var toSkip = 32768L
                while (toSkip > 0) {
                    val s = inp.skip(toSkip)
                    if (s <= 0) break
                    toSkip -= s
                }
                val pvd = ByteArray(2048)
                if (readFully(inp, pvd) == 2048 && pvd[1] == 'C'.code.toByte() && pvd[2] == 'D'.code.toByte() && pvd[3] == '0'.code.toByte()) {
                    volumeLabel = pvd.copyOfRange(40, 72).toString(Charsets.US_ASCII).trim()
                    val rootRecOff = 156
                    val lba = (pvd[rootRecOff + 2].toInt() and 0xFF) or
                        ((pvd[rootRecOff + 3].toInt() and 0xFF) shl 8) or
                        ((pvd[rootRecOff + 4].toInt() and 0xFF) shl 16) or
                        ((pvd[rootRecOff + 5].toInt() and 0xFF) shl 24)
                    val rootSize = (pvd[rootRecOff + 10].toInt() and 0xFF) or
                        ((pvd[rootRecOff + 11].toInt() and 0xFF) shl 8)
                    val rootBytePos = lba.toLong() * 2048L
                    var rem = rootBytePos - (32768L + 2048L)
                    while (rem > 0) {
                        val s = inp.skip(rem)
                        if (s <= 0) break
                        rem -= s
                    }
                    if (rootSize in 34..32768) {
                        val dirBuf = ByteArray(rootSize)
                        val got = readFully(inp, dirBuf)
                        var idx = 0
                        while (idx < got) {
                            val recLen = dirBuf[idx].toInt() and 0xFF
                            if (recLen == 0) {
                                val nextSector = ((idx / 2048) + 1) * 2048
                                if (nextSector >= got) break
                                idx = nextSector
                                continue
                            }
                            if (idx + recLen > got || recLen < 34) break
                            val dataLen = ((dirBuf[idx + 10].toInt() and 0xFF).toLong()) or
                                ((dirBuf[idx + 11].toInt() and 0xFF).toLong() shl 8) or
                                ((dirBuf[idx + 12].toInt() and 0xFF).toLong() shl 16) or
                                ((dirBuf[idx + 13].toInt() and 0xFF).toLong() shl 24)
                            val flags = dirBuf[idx + 25].toInt() and 0xFF
                            val idLen = dirBuf[idx + 32].toInt() and 0xFF
                            if (idLen > 0 && idx + 33 + idLen <= idx + recLen) {
                                val rawId = dirBuf.copyOfRange(idx + 33, idx + 33 + idLen)
                                if (!(rawId.size == 1 && (rawId[0] == 0.toByte() || rawId[0] == 1.toByte()))) {
                                    val cleanName = rawId.toString(Charsets.UTF_8).substringBefore(";1")
                                    entries.add(ArchiveEntryItem(cleanName, dataLen, dataLen, (flags and 0x02) != 0))
                                }
                            }
                            idx += recLen
                        }
                    }
                }
            }
        }
        return ArchiveInspectResult(
            sourceName = name,
            formatLabel = "ISO-9660 Disk Image",
            requiresPassword = false,
            entries = entries,
            note = if (volumeLabel.isNotBlank()) "Volume: $volumeLabel • ${entries.size} item akar" else "${entries.size} item ISO terbaca"
        )
    }

    private fun readFully(inp: InputStream, buf: ByteArray): Int {
        var off = 0
        while (off < buf.size) {
            val r = inp.read(buf, off, buf.size - off)
            if (r <= 0) break
            off += r
        }
        return off
    }

    fun computeHashes(name: String, inputStream: InputStream): FileHashReport {
        val md5 = MessageDigest.getInstance("MD5")
        val sha1 = MessageDigest.getInstance("SHA-1")
        val sha256 = MessageDigest.getInstance("SHA-256")
        val sha512 = MessageDigest.getInstance("SHA-512")
        val crc = CRC32()
        var total = 0L
        val buf = ByteArray(16384)
        inputStream.use { inp ->
            while (true) {
                val r = inp.read(buf)
                if (r <= 0) break
                total += r
                md5.update(buf, 0, r)
                sha1.update(buf, 0, r)
                sha256.update(buf, 0, r)
                sha512.update(buf, 0, r)
                crc.update(buf, 0, r)
            }
        }
        fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
        return FileHashReport(
            fileName = name,
            sizeBytes = total,
            md5 = md5.digest().toHex(),
            sha1 = sha1.digest().toHex(),
            sha256 = sha256.digest().toHex(),
            sha512 = sha512.digest().toHex(),
            crc32 = crc.value.toString(16).padStart(8, '0').uppercase(Locale.ROOT)
        )
    }

    fun encodeBase64Text(input: String): String =
        Base64.encodeToString(input.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun decodeBase64Text(b64: String): String = runCatching {
        String(Base64.decode(b64.trim(), Base64.DEFAULT), Charsets.UTF_8)
    }.getOrElse { "Input Base64 tidak valid" }

    fun encodeFileBase64(file: File): String = runCatching {
        val bytes = file.readBytes().let { if (it.size > 1_000_000) it.copyOf(1_000_000) else it }
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    }.getOrDefault("")

    fun readExif(file: File): ExifMetadataReport? = runCatching {
        ExifInterface(file.absolutePath).let { exif ->
            val make = exif.getAttribute(ExifInterface.TAG_MAKE).orEmpty()
            val model = exif.getAttribute(ExifInterface.TAG_MODEL).orEmpty()
            val iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS).orEmpty()
            val aperture = exif.getAttribute(ExifInterface.TAG_F_NUMBER).orEmpty()
            val shutter = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME).orEmpty()
            val date = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME).orEmpty()
            val latLong = FloatArray(2)
            @Suppress("DEPRECATION")
            val hasGps = exif.getLatLong(latLong)
            val gpsStr = if (hasGps) String.format(Locale.US, "%.5f, %.5f", latLong[0], latLong[1]) else ""
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            ExifMetadataReport(
                fileName = file.name,
                width = opts.outWidth.coerceAtLeast(0),
                height = opts.outHeight.coerceAtLeast(0),
                cameraMake = make,
                cameraModel = model,
                iso = iso,
                aperture = aperture,
                shutterSpeed = shutter,
                dateTaken = date,
                gpsLatLon = gpsStr,
                hasSensitiveTags = hasGps || make.isNotBlank() || model.isNotBlank()
            )
        }
    }.getOrNull()

    fun stripExifCopy(sourceFile: File, outFile: File): Boolean = runCatching {
        val bmp = BitmapFactory.decodeFile(sourceFile.absolutePath) ?: return false
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 95, fos)
        }
        true
    }.getOrDefault(false)

    fun convertLineEndings(file: File, useCrlf: Boolean): Boolean = runCatching {
        val raw = file.readText(Charsets.UTF_8).replace("\r\n", "\n").replace("\r", "\n")
        val converted = if (useCrlf) raw.replace("\n", "\r\n") else raw
        file.writeText(converted, Charsets.UTF_8)
        true
    }.getOrDefault(false)

    fun convertCharsetToUtf8(file: File, sourceCharsetName: String): Boolean = runCatching {
        val bytes = file.readBytes()
        val decoded = String(bytes, Charset.forName(sourceCharsetName))
        file.writeText(decoded, Charsets.UTF_8)
        true
    }.getOrDefault(false)

    fun computeLineDiff(leftLines: List<String>, rightLines: List<String>): List<DiffLineEntry> {
        val n = leftLines.size
        val m = rightLines.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (leftLines[i] == rightLines[j]) {
                    1 + dp[i + 1][j + 1]
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }
        val res = mutableListOf<DiffLineEntry>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                leftLines[i] == rightLines[j] -> {
                    res.add(DiffLineEntry('=', leftLines[i])); i++; j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    res.add(DiffLineEntry('-', leftLines[i])); i++
                }
                else -> {
                    res.add(DiffLineEntry('+', rightLines[j])); j++
                }
            }
        }
        while (i < n) res.add(DiffLineEntry('-', leftLines[i++]))
        while (j < m) res.add(DiffLineEntry('+', rightLines[j++]))
        return res.take(300)
    }

    fun splitFile(src: File, chunkMb: Int): List<File> {
        val chunkBytes = chunkMb.coerceIn(1, 250) * 1024 * 1024
        val outFiles = mutableListOf<File>()
        val buf = ByteArray(65536)
        BufferedInputStream(FileInputStream(src)).use { inp ->
            var partIdx = 1
            while (true) {
                var remaining = chunkBytes
                var wroteAny = false
                val partFile = File(src.parentFile, "${src.name}.${partIdx.toString().padStart(3, '0')}")
                BufferedOutputStream(FileOutputStream(partFile)).use { out ->
                    while (remaining > 0) {
                        val toRead = minOf(buf.size, remaining)
                        val r = inp.read(buf, 0, toRead)
                        if (r <= 0) break
                        out.write(buf, 0, r)
                        remaining -= r
                        wroteAny = true
                    }
                }
                if (!wroteAny) {
                    partFile.delete()
                    break
                }
                outFiles.add(partFile)
                partIdx++
            }
        }
        return outFiles
    }

    fun joinSplitFiles(firstPart: File, destFile: File): Int {
        val base = firstPart.name.replace(Regex("\\.\\d{3}$"), "")
        val parent = firstPart.parentFile ?: return 0
        val parts = parent.listFiles()
            ?.filter { it.isFile && it.name.startsWith("$base.") && it.name.substringAfterLast('.').all(Char::isDigit) }
            ?.sortedBy { it.name }
            .orEmpty()
        if (parts.isEmpty()) return 0
        BufferedOutputStream(FileOutputStream(destFile)).use { out ->
            parts.forEach { part ->
                BufferedInputStream(FileInputStream(part)).use { it.copyTo(out) }
            }
        }
        return parts.size
    }

    fun exportDirectoryTreeAscii(dir: File, showHidden: Boolean): String {
        val sb = StringBuilder()
        sb.appendLine(dir.name.ifBlank { dir.absolutePath })
        fun walk(cur: File, prefix: String, depth: Int) {
            if (depth > 5) return
            val children = cur.listFiles()
                ?.filter { showHidden || (!it.isHidden && !it.name.startsWith(".")) }
                ?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase(Locale.ROOT) }))
                .orEmpty()
            children.forEachIndexed { idx, f ->
                val isLast = idx == children.lastIndex
                val conn = if (isLast) "└── " else "├── "
                val extra = if (f.isDirectory) "/" else " (${formatBytes(f.length())})"
                sb.appendLine("$prefix$conn${f.name}$extra")
                if (f.isDirectory) {
                    walk(f, prefix + if (isLast) "    " else "│   ", depth + 1)
                }
            }
        }
        walk(dir, "", 0)
        return sb.toString()
    }

    fun findDuplicateFiles(dir: File): List<DuplicateFileGroup> {
        val bySize = dir.walkTopDown()
            .filter { it.isFile && it.length() > 0 }
            .groupBy { it.length() }
            .filterValues { it.size > 1 }

        val byHash = mutableMapOf<String, MutableList<File>>()
        bySize.values.flatten().forEach { f ->
            val h = runCatching { computeHashes(f.name, FileInputStream(f)).sha256 }.getOrNull() ?: return@forEach
            byHash.getOrPut(h) { mutableListOf() }.add(f)
        }
        return byHash.filterValues { it.size > 1 }.map { (hash, files) ->
            DuplicateFileGroup(hash, files.first().length(), files.map { it.absolutePath })
        }
    }

    fun compareFoldersSync(leftDir: File, rightDir: File): List<FolderSyncDiffItem> {
        fun collect(root: File): Map<String, Long> =
            if (!root.exists()) emptyMap()
            else root.walkTopDown().filter { it.isFile }.associate {
                it.relativeTo(root).path to it.length()
            }
        val leftMap = collect(leftDir)
        val rightMap = collect(rightDir)
        val keys = (leftMap.keys + rightMap.keys).sorted()
        return keys.map { rel ->
            val l = leftMap[rel]
            val r = rightMap[rel]
            val st = when {
                l != null && r == null -> SyncDiffStatus.ONLY_LEFT
                l == null && r != null -> SyncDiffStatus.ONLY_RIGHT
                l != r -> SyncDiffStatus.MODIFIED
                else -> SyncDiffStatus.IDENTICAL
            }
            FolderSyncDiffItem(rel, st, l ?: 0L, r ?: 0L)
        }
    }

    fun cleanEmptyAndOrphaned(rootDir: File, cacheDir: File): Pair<Int, Long> {
        var removedCount = 0
        var freedBytes = 0L
        listOf(rootDir, cacheDir).forEach { dir ->
            dir.walkBottomUp().forEach { f ->
                if (f == rootDir || f == cacheDir) return@forEach
                if (f.isFile && (f.name.endsWith(".tmp") || f.name.endsWith(".part") || f.name.endsWith(".dmp"))) {
                    freedBytes += f.length()
                    if (f.delete()) removedCount++
                } else if (f.isDirectory && f.listFiles()?.isEmpty() == true && f.name != "Downloads") {
                    if (f.delete()) removedCount++
                }
            }
        }
        return removedCount to freedBytes
    }

    fun measureStorageBreakdown(context: Context): List<StorageBreakdownItem> {
        fun dirSize(d: File?): Long = d?.takeIf { it.exists() }?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        val appWebView = File(context.applicationInfo.dataDir, "app_webview")
        val databases = File(context.applicationInfo.dataDir, "databases")
        val sandbox = File(context.filesDir, "wbroser_fs")
        val items = listOf(
            StorageBreakdownItem("Cache Browser & RAM Temp", dirSize(context.cacheDir), context.cacheDir.absolutePath),
            StorageBreakdownItem("Cache Kode & Shader", dirSize(context.codeCacheDir), context.codeCacheDir.absolutePath),
            StorageBreakdownItem("Data Situs WebView (IndexedDB/Cookies)", dirSize(appWebView), appWebView.absolutePath),
            StorageBreakdownItem("Basis Data Internal (Room/SQLite)", dirSize(databases), databases.absolutePath),
            StorageBreakdownItem("Berkas Lokal & Unduhan Sandbox", dirSize(sandbox), sandbox.absolutePath)
        )
        return items.map { it.copy(isLargeWarning = it.bytes > 500L * 1024L * 1024L) }
    }

    fun generateDirectoryIndexHtml(dir: File, showHidden: Boolean): String {
        val items = listDirectory(dir.absolutePath, showHidden, true, "", "", FileSortField.NAME, true)
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val rows = buildString {
            dir.parentFile?.let { parent ->
                append("<tr><td><a href=\"file://${parent.absolutePath}\">../ (Induk)</a></td><td>Folder</td><td>-</td></tr>")
            }
            items.forEach { item ->
                val sizeLabel = if (item.isDirectory) "${item.sizeBytes} item" else formatBytes(item.sizeBytes)
                val dateLabel = df.format(Date(item.lastModifiedMs))
                val escName = item.name.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                val icon = if (item.isDirectory) "📁" else "📄"
                append("<tr><td>$icon <a href=\"file://${item.path}\">$escName</a></td><td>$sizeLabel</td><td>$dateLabel</td></tr>")
            }
        }
        return """
            <!DOCTYPE html>
            <html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>Indeks: ${dir.name}</title>
            <style>
            body{font-family:system-ui,sans-serif;margin:16px;background:#0f172a;color:#e2e8f0}
            h2{font-size:18px;margin-bottom:12px}
            table{width:100%;border-collapse:collapse;font-size:14px}
            th,td{padding:8px 6px;border-bottom:1px solid #334155;text-align:left}
            a{color:#60a5fa;text-decoration:none}
            </style></head>
            <body><h2>Direktori Lokal: ${dir.absolutePath}</h2>
            <table><thead><tr><th>Nama</th><th>Ukuran</th><th>Diubah</th></tr></thead><tbody>$rows</tbody></table>
            </body></html>
        """.trimIndent()
    }

    fun scanSystemFonts(): List<String> = runCatching {
        File("/system/fonts").listFiles()
            ?.filter { it.isFile && (it.extension.equals("ttf", true) || it.extension.equals("otf", true)) }
            ?.map { it.nameWithoutExtension.substringBefore('-') }
            ?.distinct()
            ?.sorted()
            .orEmpty()
    }.getOrDefault(emptyList())

    fun queryOsPowerAndProxy(context: Context): Pair<Boolean, String> {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batterySaver = pm?.isPowerSaveMode == true
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val proxyInfo = cm?.defaultProxy
        val proxyLabel = if (proxyInfo != null && !proxyInfo.host.isNullOrBlank()) {
            "${proxyInfo.host}:${proxyInfo.port}"
        } else {
            "Langsung (Tanpa Proxy OS)"
        }
        return batterySaver to proxyLabel
    }

    fun buildSystemDiagnosticReport(context: Context, settings: FileSystemSettings): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mem)
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
        val webViewPkg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WebView.getCurrentWebViewPackage()?.let { "${it.packageName} (${it.versionName})" } ?: "Standar"
        } else "Android System WebView"
        val (_, proxyStr) = queryOsPowerAndProxy(context)
        val wideColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.resources.configuration.isScreenWideColorGamut
        } else false
        return buildString {
            appendLine("=== Laporan Diagnostik Sistem WBroser ===")
            appendLine("Perangkat: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Sistem OS: Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Arsitektur ABI: ${Build.SUPPORTED_ABIS.joinToString()}")
            appendLine("WebView Engine: $webViewPkg")
            appendLine("RAM Tersedia / Total: ${formatBytes(mem.availMem)} / ${formatBytes(mem.totalMem)}")
            appendLine("Ruang Penyimpanan Bebas: ${String.format(Locale.US, "%.2f GB", freeGb)}")
            appendLine("Profil Warna Lebar (ICC/Wide Gamut): ${if (wideColor) "Didukung" else "Standar sRGB"}")
            appendLine("Proxy Sistem OS: $proxyStr")
            appendLine("Profil Aktif: ${settings.profileBadgeLabel} (${settings.selectedIconVariant.label})")
            appendLine("Argumen Peluncuran: ${settings.cliLaunchFlags}")
        }
    }

    fun updateOsJumpListShortcuts(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        runCatching {
            val sm = context.getSystemService(ShortcutManager::class.java) ?: return
            val newTabIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wbroser://newtab")).setPackage(context.packageName)
            val incognitoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wbroser://incognito")).setPackage(context.packageName)
            val filesIntent = Intent(Intent.ACTION_VIEW, Uri.parse("wbroser://files")).setPackage(context.packageName)
            sm.dynamicShortcuts = listOf(
                ShortcutInfo.Builder(context, "sc_new_tab")
                    .setShortLabel("Tab Baru")
                    .setIcon(Icon.createWithResource(context, com.example.R.mipmap.ic_launcher))
                    .setIntent(newTabIntent)
                    .build(),
                ShortcutInfo.Builder(context, "sc_incognito")
                    .setShortLabel("Penyamaran")
                    .setIcon(Icon.createWithResource(context, com.example.R.mipmap.ic_launcher))
                    .setIntent(incognitoIntent)
                    .build(),
                ShortcutInfo.Builder(context, "sc_files")
                    .setShortLabel("Penjelajah File")
                    .setIcon(Icon.createWithResource(context, com.example.R.mipmap.ic_launcher))
                    .setIntent(filesIntent)
                    .build()
            )
        }
    }

    fun pinWebsiteShortcut(context: Context, title: String, url: String, variant: AppIconVariant): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val sm = context.getSystemService(ShortcutManager::class.java) ?: return false
            if (!sm.isRequestPinShortcutSupported) return false
            val targetIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(context.packageName)
            val sc = ShortcutInfo.Builder(context, "site_${url.hashCode()}_${variant.name}")
                .setShortLabel(title.take(24).ifBlank { "Situs Web" })
                .setIcon(Icon.createWithResource(context, com.example.R.mipmap.ic_launcher))
                .setIntent(targetIntent)
                .build()
            sm.requestPinShortcut(sc, null)
        }.getOrDefault(false)
    }

    fun buildUrlShortcutFileContent(title: String, url: String): String =
        "[InternetShortcut]\r\nURL=$url\r\nIconIndex=0\r\n# $title\r\n"
}
