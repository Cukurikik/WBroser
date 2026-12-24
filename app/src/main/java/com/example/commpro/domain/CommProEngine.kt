package com.example.commpro.domain

import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.net.ssl.SSLSocketFactory

object CommProEngine {

    private val SAFE_WEB_SCHEMES = setOf("http", "https")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val URL_REGEX = Regex("https?://[^\\s\"'<>()]+", RegexOption.IGNORE_CASE)
    private val IMG_TAG_REGEX = Regex("<img\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val MD_LINK_REGEX = Regex("\\[([^\\]]+)]\\((https?://[^\\s)]+)\\)")
    private val MEETING_HOST_HINTS = listOf(
        "meet.google.com", "zoom.us", "teams.microsoft.com", "jitsi", "webex.com", "whereby.com"
    )

    fun isSafeWebUrl(raw: String): Boolean {
        return try {
            val uri = URI(raw.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
            scheme in SAFE_WEB_SCHEMES && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun isValidEmail(raw: String): Boolean = EMAIL_REGEX.matches(raw.trim())

    fun sanitizeHeaderValue(raw: String): String =
        raw.replace("\r", " ").replace("\n", " ").trim()

    fun escapeXml(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }

    fun extractInitials(nameOrEmail: String): String {
        val cleaned = nameOrEmail.trim().substringBefore('@').replace(Regex("[._-]"), " ")
        val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.ROOT)
            else -> "?"
        }
    }

    fun isWithinQuietHours(settings: CommProSettings, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!settings.quietHoursEnabled) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val start = settings.quietHoursStartHour.coerceIn(0, 23)
        val end = settings.quietHoursEndHour.coerceIn(0, 23)
        return if (start <= end) hour in start until end else (hour >= start || hour < end)
    }

    fun inspectMailHeaders(message: MailMessage): MailHeaderInspection {
        val headersLower = message.rawHeaders.lowercase(Locale.ROOT)
        fun parseStatus(key: String): MailAuthStatus {
            val regex = Regex("$key\\s*=\\s*(pass|fail|softfail|none)", RegexOption.IGNORE_CASE)
            return when (regex.find(headersLower)?.groupValues?.getOrNull(1)?.lowercase(Locale.ROOT)) {
                "pass" -> MailAuthStatus.PASS
                "fail" -> MailAuthStatus.FAIL
                "softfail" -> MailAuthStatus.SOFTFAIL
                else -> MailAuthStatus.NONE
            }
        }

        val unsubLine = message.rawHeaders.lineSequence()
            .firstOrNull { it.trimStart().startsWith("List-Unsubscribe:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.trim()
            ?.removeSurrounding("<", ">")
            ?.substringBefore(",")
            ?.trim()
            .orEmpty()
            .ifBlank { message.unsubscribeUrl }

        val warnings = mutableListOf<String>()
        val fromDomain = message.fromAddress.substringAfter('@', "").lowercase(Locale.ROOT)
        val replyDomain = message.replyToAddress.substringAfter('@', "").lowercase(Locale.ROOT)
        if (replyDomain.isNotBlank() && fromDomain.isNotBlank() && replyDomain != fromDomain) {
            warnings.add("Alamat Reply-To ($replyDomain) berbeda dari pengirim ($fromDomain).")
        }
        val bodyLinks = URL_REGEX.findAll(message.plainTextBody + " " + message.htmlBody).map { it.value }.toList()
        if (bodyLinks.any { it.startsWith("http://", ignoreCase = true) }) {
            warnings.add("Ditemukan tautan HTTP tidak terenkripsi di dalam pesan.")
        }
        if (bodyLinks.any { link ->
                val host = runCatching { URI(link).host?.lowercase(Locale.ROOT).orEmpty() }.getOrDefault("")
                host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$"))
            }
        ) {
            warnings.add("Ditemukan tautan menuju alamat IP langsung (potensi phishing).")
        }
        if (message.plainTextBody.contains("verifikasi akun", ignoreCase = true) &&
            parseStatus("dmarc") == MailAuthStatus.FAIL
        ) {
            warnings.add("Pesan bernuansa mendesak dengan validasi DMARC gagal.")
        }
        if (fromDomain.isNotBlank() && fromDomain.contains("xn--")) {
            warnings.add("Domain pengirim menggunakan Punycode (periksa potensi spoofing).")
        }

        val imageCount = IMG_TAG_REGEX.findAll(message.htmlBody).count()
        return MailHeaderInspection(
            spf = parseStatus("spf"),
            dkim = parseStatus("dkim"),
            dmarc = parseStatus("dmarc"),
            listUnsubscribe = unsubLine,
            phishingWarnings = warnings,
            remoteImageCount = imageCount
        )
    }

    fun applyFilterRules(message: MailMessage, rules: List<MailFilterRule>): MailMessage {
        var result = message
        for (rule in rules) {
            if (!rule.enabled || rule.keyword.isBlank()) continue
            val kw = rule.keyword.trim()
            val target = when (rule.matchField) {
                "from" -> "${result.fromName} ${result.fromAddress}"
                "subject" -> result.subject
                else -> result.plainTextBody
            }
            if (target.contains(kw, ignoreCase = true)) {
                result = result.copy(
                    folder = rule.targetFolder,
                    isArchived = rule.targetFolder == MailFolder.ARCHIVE,
                    isRead = if (rule.markAsRead) true else result.isRead
                )
            }
        }
        return result
    }

    fun renderMarkdownToPlainPreview(markdown: String): String {
        var text = markdown
        text = text.replace(Regex("(?m)^#{1,3}\\s+(.+)$")) { it.groupValues[1].uppercase(Locale.ROOT) }
        text = text.replace(Regex("\\*\\*([^*]+)\\*\\*")) { it.groupValues[1] }
        text = text.replace(Regex("\\*([^*]+)\\*")) { it.groupValues[1] }
        text = text.replace(MD_LINK_REGEX) { "${it.groupValues[1]} (${it.groupValues[2]})" }
        return text
    }

    fun groupMessagesByThread(messages: List<MailMessage>): List<Pair<String, List<MailMessage>>> {
        return messages
            .groupBy { it.threadId.ifBlank { it.id } }
            .entries
            .map { (tid, list) -> tid to list.sortedByDescending { it.timestampMs } }
            .sortedByDescending { it.second.firstOrNull()?.timestampMs ?: 0L }
    }

    fun exportMessageToEml(message: MailMessage): String {
        val dateFmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US)
        return buildString {
            appendLine("From: ${sanitizeHeaderValue(message.fromName)} <${sanitizeHeaderValue(message.fromAddress)}>")
            appendLine("To: ${sanitizeHeaderValue(message.toAddresses)}")
            appendLine("Subject: ${sanitizeHeaderValue(message.subject)}")
            appendLine("Date: ${dateFmt.format(Date(message.timestampMs))}")
            appendLine("MIME-Version: 1.0")
            appendLine("Content-Type: text/plain; charset=UTF-8")
            appendLine("Message-ID: <${sanitizeHeaderValue(message.id)}@wbroser.local>")
            if (message.unsubscribeUrl.isNotBlank()) {
                appendLine("List-Unsubscribe: <${sanitizeHeaderValue(message.unsubscribeUrl)}>")
            }
            appendLine()
            appendLine(message.plainTextBody)
        }
    }

    fun exportMessagesToMbox(messages: List<MailMessage>): String {
        val fromDateFmt = SimpleDateFormat("EEE MMM dd HH:mm:ss yyyy", Locale.US)
        return buildString {
            for (msg in messages) {
                appendLine("From ${sanitizeHeaderValue(msg.fromAddress.ifBlank { "unknown@local" })} ${fromDateFmt.format(Date(msg.timestampMs))}")
                val eml = exportMessageToEml(msg).lineSequence().joinToString("\n") { line ->
                    if (line.startsWith("From ")) ">$line" else line
                }
                appendLine(eml)
                appendLine()
            }
        }
    }

    fun convertNewsletterMailToFeedArticle(message: MailMessage): FeedArticle {
        val link = URL_REGEX.find(message.plainTextBody)?.value.orEmpty()
        return FeedArticle(
            id = "nl_${message.id}",
            sourceId = "newsletter_local",
            sourceTitle = "Buletin: ${message.fromName.ifBlank { message.fromAddress }}",
            folder = "Buletin",
            title = message.subject.ifBlank { "(Tanpa Judul)" },
            link = link,
            summary = message.plainTextBody.take(260),
            content = message.plainTextBody,
            author = message.fromName,
            publishedAtMs = message.timestampMs,
            guidHash = sha256Short("nl:${message.id}:${message.subject}"),
            isRead = false
        )
    }

    fun parseNaturalCalendarInput(raw: String, calendarId: String): CalendarEvent? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        val dateRegex = Regex("(\\d{1,2})[/\\-.](\\d{1,2})(?:[/\\-.](\\d{2,4}))?")
        val timeRegex = Regex("(\\d{1,2})[:.](\\d{2})")

        val dateMatch = dateRegex.find(trimmed)
        val timeMatch = timeRegex.find(trimmed)

        val cal = Calendar.getInstance()
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        if (dateMatch != null) {
            val day = dateMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 31) ?: 1
            val month = (dateMatch.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: 1) - 1
            val yearRaw = dateMatch.groupValues[3].toIntOrNull()
            val year = when {
                yearRaw == null -> cal.get(Calendar.YEAR)
                yearRaw < 100 -> 2000 + yearRaw
                else -> yearRaw
            }
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month)
            cal.set(Calendar.DAY_OF_MONTH, day)
        } else {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }

        val isAllDay = timeMatch == null
        if (timeMatch != null) {
            val hour = timeMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: 9
            val minute = timeMatch.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
        } else {
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
        }

        val title = trimmed
            .replace(dateRegex, "")
            .replace(timeRegex, "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .ifBlank { "Acara Baru" }

        val startMs = cal.timeInMillis
        val endMs = if (isAllDay) startMs + 86_400_000L - 1 else startMs + 3_600_000L
        return CalendarEvent(
            id = "ev_${UUID.randomUUID().toString().take(8)}",
            calendarId = calendarId,
            title = title,
            startTimeMs = startMs,
            endTimeMs = endMs,
            isAllDay = isAllDay,
            pendingSync = false
        )
    }

    fun detectMeetingUrl(text: String): String {
        return URL_REGEX.findAll(text)
            .map { it.value }
            .firstOrNull { url -> MEETING_HOST_HINTS.any { host -> url.contains(host, ignoreCase = true) } }
            .orEmpty()
    }

    fun formatDualTimezone(timestampMs: Long, secondaryTzId: String): String {
        val localFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val secondaryTz = TimeZone.getTimeZone(secondaryTzId.ifBlank { "UTC" })
        val secFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = secondaryTz }
        val localShort = TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT)
        val secShort = secondaryTz.getDisplayName(false, TimeZone.SHORT)
        return "${localFmt.format(Date(timestampMs))} $localShort • ${secFmt.format(Date(timestampMs))} $secShort"
    }

    fun exportEventsToIcs(events: List<CalendarEvent>): String {
        val utcFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        fun esc(v: String): String = v
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//WBroser//Integrated Calendar//ID")
            for (ev in events) {
                appendLine("BEGIN:VEVENT")
                appendLine("UID:${sanitizeHeaderValue(ev.id)}@wbroser.local")
                appendLine("SUMMARY:${esc(ev.title)}")
                if (ev.isAllDay) {
                    appendLine("DTSTART;VALUE=DATE:${dayFmt.format(Date(ev.startTimeMs))}")
                    appendLine("DTEND;VALUE=DATE:${dayFmt.format(Date(ev.endTimeMs + 1000L))}")
                } else {
                    appendLine("DTSTART:${utcFmt.format(Date(ev.startTimeMs))}")
                    appendLine("DTEND:${utcFmt.format(Date(ev.endTimeMs))}")
                }
                if (ev.description.isNotBlank()) appendLine("DESCRIPTION:${esc(ev.description)}")
                if (ev.location.isNotBlank()) appendLine("LOCATION:${esc(ev.location)}")
                if (ev.recurrence.rruleValue.isNotBlank()) appendLine("RRULE:${ev.recurrence.rruleValue}")
                appendLine("END:VEVENT")
            }
            appendLine("END:VCALENDAR")
        }
    }

    fun importEventsFromIcs(raw: String, targetCalendarId: String): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()
        val utcFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val localFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US)
        val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.US)

        fun parseIcsDate(value: String): Pair<Long, Boolean> {
            val clean = value.trim()
            return try {
                when {
                    clean.length == 8 -> dayFmt.parse(clean)!!.time to true
                    clean.endsWith("Z") -> utcFmt.parse(clean)!!.time to false
                    else -> localFmt.parse(clean)!!.time to false
                }
            } catch (_: Exception) {
                System.currentTimeMillis() to false
            }
        }

        val blocks = raw.split(Regex("BEGIN:VEVENT", RegexOption.IGNORE_CASE)).drop(1)
        for (block in blocks) {
            val body = block.substringBefore("END:VEVENT")
            var summary = ""
            var desc = ""
            var loc = ""
            var startMs = System.currentTimeMillis()
            var endMs = startMs + 3_600_000L
            var allDay = false
            var rrule = RecurrenceRule.NONE

            for (line in body.lineSequence()) {
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("SUMMARY:", true) -> summary = trimmed.substringAfter(":").replace("\\n", "\n")
                    trimmed.startsWith("DESCRIPTION:", true) -> desc = trimmed.substringAfter(":").replace("\\n", "\n")
                    trimmed.startsWith("LOCATION:", true) -> loc = trimmed.substringAfter(":")
                    trimmed.startsWith("DTSTART", true) -> {
                        val (ms, ad) = parseIcsDate(trimmed.substringAfter(":"))
                        startMs = ms
                        allDay = ad
                    }
                    trimmed.startsWith("DTEND", true) -> {
                        val (ms, _) = parseIcsDate(trimmed.substringAfter(":"))
                        endMs = ms
                    }
                    trimmed.startsWith("RRULE:", true) -> {
                        val v = trimmed.substringAfter(":").uppercase(Locale.ROOT)
                        rrule = RecurrenceRule.entries.firstOrNull { it.rruleValue.isNotBlank() && v.contains(it.rruleValue) }
                            ?: RecurrenceRule.NONE
                    }
                }
            }
            if (summary.isNotBlank()) {
                events.add(
                    CalendarEvent(
                        id = "ics_${UUID.randomUUID().toString().take(8)}",
                        calendarId = targetCalendarId,
                        title = summary,
                        description = desc,
                        location = loc,
                        meetingUrl = detectMeetingUrl("$desc $loc"),
                        startTimeMs = startMs,
                        endTimeMs = if (endMs <= startMs) startMs + 3_600_000L else endMs,
                        isAllDay = allDay,
                        recurrence = rrule
                    )
                )
            }
        }
        return events
    }

    fun exportContactsToVcf(contacts: List<ContactRecord>): String {
        return buildString {
            for (c in contacts) {
                appendLine("BEGIN:VCARD")
                appendLine("VERSION:3.0")
                appendLine("FN:${sanitizeHeaderValue(c.fullName)}")
                if (c.email.isNotBlank()) appendLine("EMAIL:${sanitizeHeaderValue(c.email)}")
                if (c.phone.isNotBlank()) appendLine("TEL:${sanitizeHeaderValue(c.phone)}")
                if (c.organization.isNotBlank()) appendLine("ORG:${sanitizeHeaderValue(c.organization)}")
                if (c.birthdayMmDd.isNotBlank()) appendLine("BDAY:${sanitizeHeaderValue(c.birthdayMmDd)}")
                if (c.notes.isNotBlank()) appendLine("NOTE:${c.notes.replace("\n", "\\n")}")
                appendLine("END:VCARD")
            }
        }
    }

    fun importContactsFromVcf(raw: String, defaultGroupId: String = ""): List<ContactRecord> {
        val result = mutableListOf<ContactRecord>()
        val blocks = raw.split(Regex("BEGIN:VCARD", RegexOption.IGNORE_CASE)).drop(1)
        for (block in blocks) {
            val body = block.substringBefore("END:VCARD")
            var name = ""
            var email = ""
            var phone = ""
            var org = ""
            var bday = ""
            var notes = ""
            for (line in body.lineSequence()) {
                val t = line.trim()
                when {
                    t.startsWith("FN:", true) -> name = t.substringAfter(":").trim()
                    t.startsWith("EMAIL", true) -> email = t.substringAfter(":").trim()
                    t.startsWith("TEL", true) -> phone = t.substringAfter(":").trim()
                    t.startsWith("ORG:", true) -> org = t.substringAfter(":").trim()
                    t.startsWith("BDAY:", true) -> bday = t.substringAfter(":").trim()
                    t.startsWith("NOTE:", true) -> notes = t.substringAfter(":").replace("\\n", "\n").trim()
                }
            }
            if (name.isNotBlank() || email.isNotBlank()) {
                result.add(
                    ContactRecord(
                        id = "ct_${UUID.randomUUID().toString().take(8)}",
                        fullName = name.ifBlank { email.substringBefore('@') },
                        email = email,
                        phone = phone,
                        organization = org,
                        birthdayMmDd = bday,
                        notes = notes,
                        groupId = defaultGroupId
                    )
                )
            }
        }
        return result
    }

    fun mergeDuplicateContacts(contacts: List<ContactRecord>): Pair<List<ContactRecord>, Int> {
        val merged = linkedMapOf<String, ContactRecord>()
        var removedCount = 0
        for (c in contacts) {
            val key = when {
                c.email.isNotBlank() -> "e:${c.email.trim().lowercase(Locale.ROOT)}"
                c.phone.isNotBlank() -> "p:${c.phone.filter { it.isDigit() }}"
                else -> "n:${c.fullName.trim().lowercase(Locale.ROOT)}"
            }
            val existing = merged[key]
            if (existing == null) {
                merged[key] = c
            } else {
                removedCount++
                merged[key] = existing.copy(
                    fullName = if (existing.fullName.length >= c.fullName.length) existing.fullName else c.fullName,
                    email = existing.email.ifBlank { c.email },
                    phone = existing.phone.ifBlank { c.phone },
                    organization = existing.organization.ifBlank { c.organization },
                    birthdayMmDd = existing.birthdayMmDd.ifBlank { c.birthdayMmDd },
                    notes = listOf(existing.notes, c.notes).filter { it.isNotBlank() }.distinct().joinToString("\n"),
                    groupId = existing.groupId.ifBlank { c.groupId }
                )
            }
        }
        return merged.values.toList() to removedCount
    }

    fun parseFeedPayload(source: FeedSource, payload: String): Pair<FeedType, List<FeedArticle>> {
        val trimmed = payload.trim()
        if (trimmed.startsWith("{")) {
            return FeedType.JSON_FEED to parseJsonFeed(source, trimmed)
        }
        return parseXmlFeed(source, trimmed)
    }

    private fun parseJsonFeed(source: FeedSource, payload: String): List<FeedArticle> {
        return try {
            val root = JSONObject(payload)
            val items = root.optJSONArray("items") ?: JSONArray()
            val out = mutableListOf<FeedArticle>()
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { obj.optString("url") }
                val title = obj.optString("title").ifBlank { "(Tanpa Judul)" }
                val link = obj.optString("url").ifBlank { obj.optString("external_url") }
                val summary = obj.optString("summary").ifBlank { stripHtml(obj.optString("content_text")) }
                val content = obj.optString("content_text").ifBlank { stripHtml(obj.optString("content_html")) }
                val author = obj.optJSONObject("author")?.optString("name")
                    ?: obj.optJSONArray("authors")?.optJSONObject(0)?.optString("name").orEmpty()
                val pubStr = obj.optString("date_published")
                val pubMs = parseFlexibleDate(pubStr)
                val attachment = obj.optJSONArray("attachments")?.optJSONObject(0)
                val encUrl = attachment?.optString("url").orEmpty()
                val encType = attachment?.optString("mime_type").orEmpty()
                val imgUrl = obj.optString("image")
                out.add(
                    FeedArticle(
                        id = "fa_${sha256Short("${source.id}:$id:$link:$title")}",
                        sourceId = source.id,
                        sourceTitle = source.title.ifBlank { root.optString("title", "Feed JSON") },
                        folder = source.folder,
                        title = title,
                        link = link,
                        summary = summary.take(300),
                        content = content.ifBlank { summary },
                        author = author,
                        publishedAtMs = pubMs,
                        guidHash = sha256Short("$id|$link|$title"),
                        enclosureUrl = encUrl,
                        enclosureType = encType,
                        imageUrl = imgUrl
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseXmlFeed(source: FeedSource, payload: String): Pair<FeedType, List<FeedArticle>> {
        val articles = mutableListOf<FeedArticle>()
        var detectedType = FeedType.RSS2
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
            val parser = factory.newPullParser()
            parser.setInput(StringReader(payload))

            var inEntry = false
            var currentTag = ""
            var title = ""
            var link = ""
            var summary = ""
            var content = ""
            var guid = ""
            var author = ""
            var dateStr = ""
            var enclosureUrl = ""
            var enclosureType = ""
            var imageUrl = ""

            fun resetItem() {
                title = ""; link = ""; summary = ""; content = ""; guid = ""
                author = ""; dateStr = ""; enclosureUrl = ""; enclosureType = ""; imageUrl = ""
            }

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        currentTag = tag
                        if (tag == "feed") detectedType = FeedType.ATOM
                        if (tag == "item" || tag == "entry") {
                            inEntry = true
                            resetItem()
                        } else if (inEntry) {
                            when (tag) {
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    val rel = parser.getAttributeValue(null, "rel").orEmpty()
                                    val type = parser.getAttributeValue(null, "type").orEmpty()
                                    if (!href.isNullOrBlank()) {
                                        if (rel == "enclosure") {
                                            enclosureUrl = href
                                            enclosureType = type
                                        } else if (link.isBlank() || rel == "alternate") {
                                            link = href
                                        }
                                    }
                                }
                                "enclosure" -> {
                                    enclosureUrl = parser.getAttributeValue(null, "url").orEmpty()
                                    enclosureType = parser.getAttributeValue(null, "type").orEmpty()
                                }
                                "media:thumbnail", "media:content" -> {
                                    val u = parser.getAttributeValue(null, "url").orEmpty()
                                    if (imageUrl.isBlank() && u.isNotBlank()) imageUrl = u
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inEntry) {
                            val text = parser.text ?: ""
                            if (text.isNotBlank()) {
                                when (currentTag) {
                                    "title" -> title += text
                                    "link" -> if (link.isBlank()) link += text.trim()
                                    "description", "summary" -> summary += text
                                    "content", "content:encoded" -> content += text
                                    "guid", "id" -> guid += text.trim()
                                    "author", "dc:creator", "name" -> if (author.isBlank()) author = text.trim()
                                    "pubdate", "published", "updated", "dc:date" -> if (dateStr.isBlank()) dateStr = text.trim()
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        if ((tag == "item" || tag == "entry") && inEntry) {
                            val cleanTitle = stripHtml(title).trim().ifBlank { "(Tanpa Judul)" }
                            val cleanSummary = stripHtml(summary).trim()
                            val cleanContent = stripHtml(content).trim().ifBlank { cleanSummary }
                            val key = guid.ifBlank { "$link|$cleanTitle" }
                            articles.add(
                                FeedArticle(
                                    id = "fa_${sha256Short("${source.id}:$key")}",
                                    sourceId = source.id,
                                    sourceTitle = source.title,
                                    folder = source.folder,
                                    title = cleanTitle,
                                    link = link.trim(),
                                    summary = cleanSummary.take(300),
                                    content = cleanContent,
                                    author = author,
                                    publishedAtMs = parseFlexibleDate(dateStr),
                                    guidHash = sha256Short(key),
                                    enclosureUrl = enclosureUrl,
                                    enclosureType = enclosureType,
                                    imageUrl = imageUrl
                                )
                            )
                            inEntry = false
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            return detectedType to emptyList()
        }
        return detectedType to articles
    }

    fun stripHtml(html: String): String {
        return html
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun parseFlexibleDate(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd"
        )
        for (pattern in formats) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US)
                val parsed = fmt.parse(raw.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }

    fun exportOpml(sources: List<FeedSource>): String {
        return buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<opml version="2.0">""")
            appendLine("""  <head><title>Langganan Feed WBroser</title></head>""")
            appendLine("""  <body>""")
            val byFolder = sources.groupBy { it.folder.ifBlank { "Umum" } }
            for ((folder, list) in byFolder) {
                appendLine("""    <outline text="${escapeXml(folder)}" title="${escapeXml(folder)}">""")
                for (src in list) {
                    val typeAttr = if (src.feedType == FeedType.JSON_FEED) "json" else "rss"
                    appendLine(
                        """      <outline type="$typeAttr" text="${escapeXml(src.title)}" title="${escapeXml(src.title)}" xmlUrl="${escapeXml(src.url)}" />"""
                    )
                }
                appendLine("""    </outline>""")
            }
            appendLine("""  </body>""")
            appendLine("""</opml>""")
        }
    }

    fun importOpml(raw: String): List<FeedSource> {
        val result = mutableListOf<FeedSource>()
        try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(raw))
            var currentFolder = "Umum"
            var depth = 0
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name.equals("outline", ignoreCase = true)) {
                            depth++
                            val xmlUrl = parser.getAttributeValue(null, "xmlUrl")
                                ?: parser.getAttributeValue(null, "xmlurl")
                            val title = parser.getAttributeValue(null, "title")
                                ?: parser.getAttributeValue(null, "text").orEmpty()
                            if (xmlUrl.isNullOrBlank()) {
                                if (title.isNotBlank()) currentFolder = title
                            } else if (isSafeWebUrl(xmlUrl)) {
                                result.add(
                                    FeedSource(
                                        id = "src_${sha256Short(xmlUrl)}",
                                        title = title.ifBlank { xmlUrl },
                                        url = xmlUrl.trim(),
                                        folder = currentFolder,
                                        feedType = if (xmlUrl.endsWith(".json", true)) FeedType.JSON_FEED else FeedType.RSS2
                                    )
                                )
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("outline", ignoreCase = true)) {
                            depth = (depth - 1).coerceAtLeast(0)
                            if (depth == 0) currentFolder = "Umum"
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return result
    }

    fun testServerReachable(host: String, port: Int, useTls: Boolean, timeoutMs: Int = 4000): Pair<Boolean, String> {
        val cleanHost = host.trim()
        if (cleanHost.isBlank()) return false to "Nama host kosong"
        if (port !in 1..65535) return false to "Port tidak valid ($port)"
        return try {
            val start = System.currentTimeMillis()
            if (useTls) {
                val baseSocket = Socket()
                baseSocket.connect(InetSocketAddress(cleanHost, port), timeoutMs)
                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                factory.createSocket(baseSocket, cleanHost, port, true).use { ssl ->
                    ssl.soTimeout = timeoutMs
                    val ms = System.currentTimeMillis() - start
                    true to "Tersambung TLS ke $cleanHost:$port (${ms} ms)"
                }
            } else {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(cleanHost, port), timeoutMs)
                    val ms = System.currentTimeMillis() - start
                    true to "Tersambung TCP ke $cleanHost:$port (${ms} ms)"
                }
            }
        } catch (e: Exception) {
            false to "Gagal tersambung: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    fun feedAutoDiscoveryJs(): String = """
        (function() {
          var links = document.querySelectorAll('link[rel~="alternate"]');
          var found = [];
          for (var i = 0; i < links.length; i++) {
            var t = (links[i].getAttribute('type') || '').toLowerCase();
            if (t.indexOf('rss') >= 0 || t.indexOf('atom') >= 0 || t.indexOf('feed+json') >= 0) {
              found.push({
                title: links[i].getAttribute('title') || document.title || 'Feed',
                url: links[i].href || links[i].getAttribute('href') || '',
                type: t
              });
            }
          }
          return JSON.stringify(found);
        })();
    """.trimIndent()

    fun buildUnifiedSearch(state: CommProUiState, query: String): List<UnifiedSearchResult> {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return emptyList()
        val out = mutableListOf<UnifiedSearchResult>()
        state.messages.filter {
            it.subject.lowercase(Locale.ROOT).contains(q) ||
                it.fromName.lowercase(Locale.ROOT).contains(q) ||
                it.plainTextBody.lowercase(Locale.ROOT).contains(q)
        }.take(10).forEach {
            out.add(UnifiedSearchResult(it.id, "Email", it.subject, it.fromName, CommSectionTab.MAIL))
        }
        state.events.filter {
            it.title.lowercase(Locale.ROOT).contains(q) ||
                it.location.lowercase(Locale.ROOT).contains(q) ||
                it.description.lowercase(Locale.ROOT).contains(q)
        }.take(10).forEach {
            out.add(UnifiedSearchResult(it.id, "Kalender", it.title, it.location.ifBlank { "Jadwal" }, CommSectionTab.CALENDAR))
        }
        state.contacts.filter {
            it.fullName.lowercase(Locale.ROOT).contains(q) ||
                it.email.lowercase(Locale.ROOT).contains(q) ||
                it.phone.lowercase(Locale.ROOT).contains(q)
        }.take(10).forEach {
            out.add(UnifiedSearchResult(it.id, "Kontak", it.fullName, it.email.ifBlank { it.phone }, CommSectionTab.CALENDAR))
        }
        state.feedArticles.filter {
            it.title.lowercase(Locale.ROOT).contains(q) ||
                it.summary.lowercase(Locale.ROOT).contains(q) ||
                it.sourceTitle.lowercase(Locale.ROOT).contains(q)
        }.take(10).forEach {
            out.add(UnifiedSearchResult(it.id, "RSS", it.title, it.sourceTitle, CommSectionTab.FEEDS))
        }
        return out
    }
}
