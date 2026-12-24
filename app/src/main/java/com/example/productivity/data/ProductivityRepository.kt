package com.example.productivity.data

import android.content.Context
import com.example.productivity.domain.AutofillFormProfile
import com.example.productivity.domain.CalendarAgendaItem
import com.example.productivity.domain.EnterprisePolicyState
import com.example.productivity.domain.FocusWellbeingState
import com.example.productivity.domain.KanbanColumn
import com.example.productivity.domain.OfflineSyncQueueItem
import com.example.productivity.domain.PresentationOverlayState
import com.example.productivity.domain.ProductivityState
import com.example.productivity.domain.ProductivityTask
import com.example.productivity.domain.ScheduledPageEntry
import com.example.productivity.domain.SelectiveSyncConfig
import com.example.productivity.domain.SidebarNote
import com.example.productivity.domain.SnoozedTabEntry
import com.example.productivity.domain.SyncMode
import com.example.productivity.domain.TextExpanderRule
import com.example.productivity.domain.TotpEntry
import com.example.productivity.domain.UserProfileEntry
import com.example.productivity.domain.VoiceMemoItem
import com.example.productivity.domain.WebAnnotationItem
import org.json.JSONArray
import org.json.JSONObject

class ProductivityRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_productivity_prefs", Context.MODE_PRIVATE)

    fun loadState(): ProductivityState {
        val raw = prefs.getString("state_json", null) ?: return defaultSeededState()
        return runCatching {
            val o = JSONObject(raw)
            val selObj = o.optJSONObject("selectiveSync") ?: JSONObject()
            val selective = SelectiveSyncConfig(
                bookmarks = selObj.optBoolean("bookmarks", true),
                history = selObj.optBoolean("history", false),
                passwords = selObj.optBoolean("passwords", true),
                extensions = selObj.optBoolean("extensions", true),
                openTabs = selObj.optBoolean("openTabs", true),
                settings = selObj.optBoolean("settings", true),
                notesAndTasks = selObj.optBoolean("notesAndTasks", true)
            )
            val focusObj = o.optJSONObject("focus") ?: JSONObject()
            val limitsMap = mutableMapOf<String, Int>()
            focusObj.optJSONObject("siteTimeLimitsMin")?.let { lm ->
                lm.keys().forEach { k -> limitsMap[k] = lm.optInt(k, 30) }
            }
            val allowlist = mutableListOf<String>()
            focusObj.optJSONArray("allowlist")?.let { arr ->
                for (i in 0 until arr.length()) allowlist.add(arr.optString(i))
            }
            val focus = FocusWellbeingState(
                pomodoroFocusMinutes = focusObj.optInt("focusMin", 25),
                pomodoroBreakMinutes = focusObj.optInt("breakMin", 5),
                pomodoroRemainingSec = focusObj.optInt("focusMin", 25) * 60,
                completedPomodoros = focusObj.optInt("completedPomodoros", 0),
                syncAmbientAudioWithFocus = focusObj.optBoolean("syncAmbient", true),
                dndEnabled = focusObj.optBoolean("dnd", false),
                eyeStrain2020Enabled = focusObj.optBoolean("eye2020", false),
                focusAllowlistDomains = allowlist.ifEmpty { FocusWellbeingState().focusAllowlistDomains },
                enforceAllowlistInFocus = focusObj.optBoolean("enforceAllow", false),
                siteTimeLimitsMin = limitsMap.ifEmpty { FocusWellbeingState().siteTimeLimitsMin },
                billableMinutesToday = focusObj.optInt("billableMin", 0),
                activeBillingClient = focusObj.optString("billingClient", "Proyek Internal"),
                streakDays = focusObj.optInt("streakDays", 3)
            )

            val notes = parseNotes(o.optJSONArray("notes"))
            val tasks = parseTasks(o.optJSONArray("tasks"))
            val annotations = parseAnnotations(o.optJSONArray("annotations"))
            val memos = parseMemos(o.optJSONArray("memos"))
            val expanders = parseExpanders(o.optJSONArray("expanders"))
            val autofills = parseAutofills(o.optJSONArray("autofills"))
            val totps = parseTotps(o.optJSONArray("totps"))
            val snoozed = parseSnoozed(o.optJSONArray("snoozed"))
            val scheduled = parseScheduled(o.optJSONArray("scheduled"))
            val queue = parseQueue(o.optJSONArray("offlineQueue"))
            val agenda = parseAgenda(o.optJSONArray("agenda"))

            val profiles = mutableListOf<UserProfileEntry>()
            o.optJSONArray("profiles")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    val domains = mutableListOf<String>()
                    p.optJSONArray("domains")?.let { da ->
                        for (j in 0 until da.length()) domains.add(da.optString(j))
                    }
                    profiles.add(
                        UserProfileEntry(
                            id = p.optString("id"),
                            name = p.optString("name"),
                            colorHex = p.optLong("colorHex", 0xFF3B82F6L),
                            routeDomains = domains,
                            isEnterpriseManaged = p.optBoolean("enterprise", false),
                            isTemporarySession = p.optBoolean("temp", false)
                        )
                    )
                }
            }

            val entObj = o.optJSONObject("enterprise") ?: JSONObject()
            val enterprise = EnterprisePolicyState(
                enforceHttpsOnly = entObj.optBoolean("enforceHttps", false),
                disableIncognito = entObj.optBoolean("disableIncognito", false),
                blockDeveloperTools = entObj.optBoolean("blockDevTools", false),
                organizationName = entObj.optString("org", "WBroser Teams")
            )

            val presObj = o.optJSONObject("presentation") ?: JSONObject()
            val pres = PresentationOverlayState(
                splitScrollSyncEnabled = presObj.optBoolean("splitScrollSync", false),
                autoPrefixEmojiTitle = presObj.optBoolean("emojiPrefix", false),
                showWorldClockStrip = presObj.optBoolean("worldClock", false)
            )

            ProductivityState(
                syncMode = SyncMode.entries.firstOrNull { it.name == o.optString("syncMode") } ?: SyncMode.CLOUD_ACCOUNT,
                selectiveSync = selective,
                lastSyncTimestamp = o.optLong("lastSync", 0L),
                lanPeerAddress = o.optString("lanPeer", ""),
                selfHostedEndpoint = o.optString("selfEndpoint", ""),
                selfHostedToken = o.optString("selfToken", ""),
                offlineQueue = queue,
                notes = notes,
                tasks = tasks,
                webAnnotations = annotations,
                voiceMemos = memos,
                profiles = profiles.ifEmpty { ProductivityState().profiles },
                activeProfileId = o.optString("activeProfileId", "prof_default"),
                focus = focus,
                presentation = pres,
                agenda = agenda,
                textExpanders = expanders.ifEmpty { ProductivityState().textExpanders },
                autofillProfiles = autofills.ifEmpty { ProductivityState().autofillProfiles },
                snoozedTabs = snoozed,
                scheduledPages = scheduled,
                totpEntries = totps.ifEmpty { ProductivityState().totpEntries },
                enterprisePolicy = enterprise
            )
        }.getOrElse { defaultSeededState() }
    }

    fun saveState(state: ProductivityState) {
        val o = JSONObject().apply {
            put("syncMode", state.syncMode.name)
            put("lastSync", state.lastSyncTimestamp)
            put("lanPeer", state.lanPeerAddress)
            put("selfEndpoint", state.selfHostedEndpoint)
            put("selfToken", state.selfHostedToken)
            put("activeProfileId", state.activeProfileId)
            put("selectiveSync", JSONObject().apply {
                put("bookmarks", state.selectiveSync.bookmarks)
                put("history", state.selectiveSync.history)
                put("passwords", state.selectiveSync.passwords)
                put("extensions", state.selectiveSync.extensions)
                put("openTabs", state.selectiveSync.openTabs)
                put("settings", state.selectiveSync.settings)
                put("notesAndTasks", state.selectiveSync.notesAndTasks)
            })
            put("focus", JSONObject().apply {
                put("focusMin", state.focus.pomodoroFocusMinutes)
                put("breakMin", state.focus.pomodoroBreakMinutes)
                put("completedPomodoros", state.focus.completedPomodoros)
                put("syncAmbient", state.focus.syncAmbientAudioWithFocus)
                put("dnd", state.focus.dndEnabled)
                put("eye2020", state.focus.eyeStrain2020Enabled)
                put("enforceAllow", state.focus.enforceAllowlistInFocus)
                put("billableMin", state.focus.billableMinutesToday)
                put("billingClient", state.focus.activeBillingClient)
                put("streakDays", state.focus.streakDays)
                put("allowlist", JSONArray(state.focus.focusAllowlistDomains))
                put("siteTimeLimitsMin", JSONObject().apply {
                    state.focus.siteTimeLimitsMin.forEach { (k, v) -> put(k, v) }
                })
            })
            put("presentation", JSONObject().apply {
                put("splitScrollSync", state.presentation.splitScrollSyncEnabled)
                put("emojiPrefix", state.presentation.autoPrefixEmojiTitle)
                put("worldClock", state.presentation.showWorldClockStrip)
            })
            put("enterprise", JSONObject().apply {
                put("enforceHttps", state.enterprisePolicy.enforceHttpsOnly)
                put("disableIncognito", state.enterprisePolicy.disableIncognito)
                put("blockDevTools", state.enterprisePolicy.blockDeveloperTools)
                put("org", state.enterprisePolicy.organizationName)
            })
            put("notes", JSONArray().apply {
                state.notes.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id); put("title", n.title); put("body", n.bodyMarkdown)
                        put("linkedUrl", n.linkedUrl.orEmpty()); put("clipQuote", n.clipQuote.orEmpty())
                        put("pinned", n.pinned); put("createdAt", n.createdAt); put("updatedAt", n.updatedAt)
                    })
                }
            })
            put("tasks", JSONArray().apply {
                state.tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("title", t.title); put("details", t.details)
                        put("col", t.column.code); put("completed", t.completed); put("priority", t.priority)
                        put("dueDateMs", t.dueDateMs); put("linkedUrl", t.linkedUrl.orEmpty())
                        put("billableMin", t.billableMinutes); put("createdAt", t.createdAt); put("updatedAt", t.updatedAt)
                    })
                }
            })
            put("annotations", JSONArray().apply {
                state.webAnnotations.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("url", a.url); put("hl", a.highlightText)
                        put("note", a.stickyNoteText); put("color", a.colorHex); put("createdAt", a.createdAt)
                    })
                }
            })
            put("memos", JSONArray().apply {
                state.voiceMemos.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id); put("title", m.title); put("filePath", m.filePath)
                        put("durationSec", m.durationSec); put("linkedUrl", m.linkedUrl.orEmpty()); put("createdAt", m.createdAt)
                    })
                }
            })
            put("expanders", JSONArray().apply {
                state.textExpanders.forEach { r ->
                    put(JSONObject().apply { put("id", r.id); put("s", r.shortcut); put("e", r.expansion) })
                }
            })
            put("autofills", JSONArray().apply {
                state.autofillProfiles.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("label", a.label); put("name", a.fullName)
                        put("email", a.email); put("phone", a.phone); put("address", a.address); put("company", a.company)
                    })
                }
            })
            put("totps", JSONArray().apply {
                state.totpEntries.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id); put("issuer", t.issuer); put("account", t.account)
                        put("secret", t.secretBase32); put("period", t.periodSec)
                    })
                }
            })
            put("snoozed", JSONArray().apply {
                state.snoozedTabs.forEach { s ->
                    put(JSONObject().apply { put("id", s.id); put("title", s.title); put("url", s.url); put("wake", s.wakeAtMs) })
                }
            })
            put("scheduled", JSONArray().apply {
                state.scheduledPages.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("title", s.title); put("url", s.url)
                        put("hour", s.hourOfDay); put("min", s.minute); put("enabled", s.enabled)
                    })
                }
            })
            put("offlineQueue", JSONArray().apply {
                state.offlineQueue.take(40).forEach { q ->
                    put(JSONObject().apply {
                        put("id", q.id); put("entity", q.entityType); put("label", q.actionLabel)
                        put("payload", q.payloadJson); put("at", q.queuedAt)
                    })
                }
            })
            put("agenda", JSONArray().apply {
                state.agenda.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id); put("title", a.title); put("time", a.timeLabel)
                        put("meet", a.meetingUrl.orEmpty()); put("src", a.sourceUrl.orEmpty())
                    })
                }
            })
            put("profiles", JSONArray().apply {
                state.profiles.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id); put("name", p.name); put("colorHex", p.colorHex)
                        put("domains", JSONArray(p.routeDomains)); put("enterprise", p.isEnterpriseManaged)
                        put("temp", p.isTemporarySession)
                    })
                }
            })
        }
        prefs.edit().putString("state_json", o.toString()).apply()
    }

    private fun defaultSeededState(): ProductivityState {
        return ProductivityState(
            notes = listOf(
                SidebarNote(
                    id = "note_welcome",
                    title = "Catatan Riset & Produktivitas",
                    bodyMarkdown = "# Daftar Fokus Hari Ini\n- [x] Aktifkan sinkronisasi antar perangkat\n- [ ] Klip referensi artikel dengan Web Clipping",
                    pinned = true,
                    tags = listOf("produktivitas", "markdown")
                )
            ),
            tasks = listOf(
                ProductivityTask(
                    id = "task_1",
                    title = "Tinjau referensi artikel & PDF proyek",
                    details = "Gunakan PDF Toolkit untuk menggabungkan lampiran laporan.",
                    column = KanbanColumn.TODO,
                    priority = 3
                ),
                ProductivityTask(
                    id = "task_2",
                    title = "Sinkronkan bookmark tim",
                    details = "Bagikan tab aktif ke Workspace kolaboratif.",
                    column = KanbanColumn.DOING,
                    priority = 2
                )
            ),
            agenda = listOf(
                CalendarAgendaItem(
                    id = "ag_1",
                    title = "Standup Tim & Review Sprint",
                    timeLabel = "09:30 WIB",
                    meetingUrl = "https://meet.google.com"
                )
            )
        )
    }

    private fun parseNotes(arr: JSONArray?): List<SidebarNote> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                SidebarNote(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    bodyMarkdown = o.optString("body"),
                    linkedUrl = o.optString("linkedUrl").takeIf { it.isNotBlank() },
                    clipQuote = o.optString("clipQuote").takeIf { it.isNotBlank() },
                    pinned = o.optBoolean("pinned"),
                    createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt")
                )
            )
        }
    }

    private fun parseTasks(arr: JSONArray?): List<ProductivityTask> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                ProductivityTask(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    details = o.optString("details"),
                    column = KanbanColumn.fromCode(o.optString("col")),
                    completed = o.optBoolean("completed"),
                    priority = o.optInt("priority", 2),
                    dueDateMs = o.optLong("dueDateMs"),
                    linkedUrl = o.optString("linkedUrl").takeIf { it.isNotBlank() },
                    billableMinutes = o.optInt("billableMin"),
                    createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt")
                )
            )
        }
    }

    private fun parseAnnotations(arr: JSONArray?): List<WebAnnotationItem> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                WebAnnotationItem(
                    id = o.optString("id"),
                    url = o.optString("url"),
                    highlightText = o.optString("hl"),
                    stickyNoteText = o.optString("note"),
                    colorHex = o.optString("color", "#FDE047"),
                    createdAt = o.optLong("createdAt")
                )
            )
        }
    }

    private fun parseMemos(arr: JSONArray?): List<VoiceMemoItem> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                VoiceMemoItem(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    filePath = o.optString("filePath"),
                    durationSec = o.optInt("durationSec"),
                    linkedUrl = o.optString("linkedUrl").takeIf { it.isNotBlank() },
                    createdAt = o.optLong("createdAt")
                )
            )
        }
    }

    private fun parseExpanders(arr: JSONArray?): List<TextExpanderRule> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(TextExpanderRule(o.optString("id"), o.optString("s"), o.optString("e")))
        }
    }

    private fun parseAutofills(arr: JSONArray?): List<AutofillFormProfile> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                AutofillFormProfile(
                    id = o.optString("id"),
                    label = o.optString("label"),
                    fullName = o.optString("name"),
                    email = o.optString("email"),
                    phone = o.optString("phone"),
                    address = o.optString("address"),
                    company = o.optString("company")
                )
            )
        }
    }

    private fun parseTotps(arr: JSONArray?): List<TotpEntry> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                TotpEntry(
                    id = o.optString("id"),
                    issuer = o.optString("issuer"),
                    account = o.optString("account"),
                    secretBase32 = o.optString("secret"),
                    periodSec = o.optInt("period", 30)
                )
            )
        }
    }

    private fun parseSnoozed(arr: JSONArray?): List<SnoozedTabEntry> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(SnoozedTabEntry(o.optString("id"), o.optString("title"), o.optString("url"), o.optLong("wake")))
        }
    }

    private fun parseScheduled(arr: JSONArray?): List<ScheduledPageEntry> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                ScheduledPageEntry(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    hourOfDay = o.optInt("hour", 8),
                    minute = o.optInt("min", 0),
                    enabled = o.optBoolean("enabled", true)
                )
            )
        }
    }

    private fun parseQueue(arr: JSONArray?): List<OfflineSyncQueueItem> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                OfflineSyncQueueItem(
                    id = o.optString("id"),
                    entityType = o.optString("entity"),
                    actionLabel = o.optString("label"),
                    payloadJson = o.optString("payload"),
                    queuedAt = o.optLong("at")
                )
            )
        }
    }

    private fun parseAgenda(arr: JSONArray?): List<CalendarAgendaItem> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                CalendarAgendaItem(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    timeLabel = o.optString("time"),
                    meetingUrl = o.optString("meet").takeIf { it.isNotBlank() },
                    sourceUrl = o.optString("src").takeIf { it.isNotBlank() }
                )
            )
        }
    }
}
