package com.example.commpro.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commpro.domain.CalendarEvent
import com.example.commpro.domain.CalendarViewMode
import com.example.commpro.domain.CommProEngine
import com.example.commpro.domain.CommProUiState
import com.example.commpro.domain.ContactRecord
import com.example.commpro.domain.RecurrenceRule
import com.example.ui.theme.WbSuccess
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CommCalendarContactsPanel(
    state: CommProUiState,
    vm: CommProViewModel,
    onImportIcs: () -> Unit,
    onExportIcs: () -> Unit,
    onImportVcf: () -> Unit,
    onExportVcf: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var subMode by remember { mutableStateOf(0) } // 0 = Kalender, 1 = Kontak

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = subMode == 0,
                onClick = { subMode = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                icon = { Icon(Icons.Filled.CalendarMonth, null, Modifier.size(18.dp)) }
            ) { Text("Kalender") }
            SegmentedButton(
                selected = subMode == 1,
                onClick = { subMode = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                icon = { Icon(Icons.Filled.Contacts, null, Modifier.size(18.dp)) }
            ) { Text("Kontak (${state.contacts.size})") }
        }

        if (subMode == 0) {
            CalendarSubPanel(
                state = state,
                vm = vm,
                onImportIcs = onImportIcs,
                onExportIcs = onExportIcs,
                onOpenUrl = onOpenUrl
            )
        } else {
            ContactsSubPanel(
                state = state,
                vm = vm,
                onImportVcf = onImportVcf,
                onExportVcf = onExportVcf
            )
        }
    }
}

@Composable
private fun CalendarSubPanel(
    state: CommProUiState,
    vm: CommProViewModel,
    onImportIcs: () -> Unit,
    onExportIcs: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var quickAdd by remember { mutableStateOf("") }
    var showAddCalDialog by remember { mutableStateOf(false) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()) }

    val visibleCalIds = remember(state.calendars) { state.calendars.filter { it.isVisible }.map { it.id }.toSet() }
    val events = remember(state.events, visibleCalIds, state.calendarSearchQuery) {
        val q = state.calendarSearchQuery.trim().lowercase(Locale.ROOT)
        state.events.filter { ev ->
            ev.calendarId in visibleCalIds && (
                q.isBlank() || ev.title.lowercase(Locale.ROOT).contains(q) ||
                    ev.location.lowercase(Locale.ROOT).contains(q)
                )
        }.sortedBy { it.startTimeMs }
    }

    val birthdays = remember(state.contacts) { state.contacts.filter { it.birthdayMmDd.isNotBlank() } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Natural-syntax quick add
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickAdd,
                onValueChange = { quickAdd = it },
                placeholder = { Text("Cepat: Rapat Proyek 25/12 10:00") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("comm_cal_quick_add_input")
            )
            Button(
                onClick = {
                    vm.quickAddNaturalEvent(quickAdd)
                    quickAdd = ""
                },
                modifier = Modifier.testTag("comm_cal_quick_add_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Cepat")
            }
        }

        // View modes (Month / Week / Day / Agenda)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalendarViewMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.settings.calendarViewMode == mode,
                    onClick = { vm.updateSettings { it.copy(calendarViewMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }

        // Multi-calendar overlay chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.calendars.forEach { cal ->
                FilterChip(
                    selected = cal.isVisible,
                    onClick = { vm.toggleCalendarVisibility(cal.id) },
                    leadingIcon = {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Color(cal.colorHex)))
                    },
                    label = { Text(cal.name) }
                )
            }
            AssistChip(
                onClick = { showAddCalDialog = true },
                label = { Text("+ CalDAV") }
            )
        }

        // Action buttons: Full Event, Import/Export .ics
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showAddEventDialog = true }) { Text("Acara Lengkap") }
            AssistChip(onClick = onImportIcs, label = { Text("Impor .ics") }, leadingIcon = { Icon(Icons.Filled.Upload, null, Modifier.size(16.dp)) })
            AssistChip(onClick = onExportIcs, label = { Text("Ekspor .ics") }, leadingIcon = { Icon(Icons.Filled.Download, null, Modifier.size(16.dp)) })
        }

        // Dual timezone clock summary & week number
        val weekNo = remember {
            Calendar.getInstance().apply {
                firstDayOfWeek = state.settings.firstDayOfWeek.calendarDayConstant
            }.get(Calendar.WEEK_OF_YEAR)
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Zona waktu: ${CommProEngine.formatDualTimezone(System.currentTimeMillis(), state.settings.secondaryTimezoneId)}" +
                    if (state.settings.showWeekNumbers) " • Minggu #$weekNo" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(10.dp)
            )
        }

        // Birthday Integration banner
        if (birthdays.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Cake, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
                    Text(
                        "Ulang tahun tercatat: ${birthdays.take(3).joinToString(", ") { "${it.fullName} (${it.birthdayMmDd})" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        if (events.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Belum ada acara terjadwal. Ketik sintaks cepat di atas atau impor berkas .ics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            events.forEach { ev ->
                val cal = state.calendars.firstOrNull { it.id == ev.calendarId }
                val barColor = Color(cal?.colorHex ?: 0xFF00796BL)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .size(width = 4.dp, height = 56.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (ev.isAllDay) {
                                    Surface(color = barColor.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                        Text("Seharian", style = MaterialTheme.typography.labelSmall, color = barColor, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                "${dateFmt.format(Date(ev.startTimeMs))} • " +
                                    if (ev.isAllDay) "Sepanjang hari" else CommProEngine.formatDualTimezone(ev.startTimeMs, state.settings.secondaryTimezoneId),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    if (ev.isBusy) "Sibuk" else "Tersedia",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ev.isBusy) MaterialTheme.colorScheme.error else WbSuccess
                                )
                                if (ev.recurrence != RecurrenceRule.NONE) {
                                    Text(ev.recurrence.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (ev.pendingSync) {
                                    Text("Antrean Offline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                            if (ev.location.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(ev.location, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (ev.meetingUrl.isNotBlank()) {
                                AssistChip(
                                    onClick = { onOpenUrl(ev.meetingUrl) },
                                    label = { Text("Buka Tautan Rapat") },
                                    leadingIcon = { Icon(Icons.Filled.VideoCall, null, Modifier.size(16.dp)) }
                                )
                            }
                        }
                        Column {
                            IconButton(onClick = { vm.duplicateEvent(ev.id) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Duplikasi Acara")
                            }
                            IconButton(onClick = { vm.deleteEvent(ev.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus Acara", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCalDialog) {
        var name by remember { mutableStateOf("") }
        var calDav by remember { mutableStateOf("") }
        var cardDav by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCalDialog = false },
            title = { Text("Tambah Akun CalDAV / CardDAV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Kalender") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = calDav, onValueChange = { calDav = it }, label = { Text("URL Server CalDAV (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cardDav, onValueChange = { cardDav = it }, label = { Text("URL Server CardDAV (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addCalendarAccount(name, calDav, cardDav, 0xFF1976D2L)
                    showAddCalDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddCalDialog = false }) { Text("Batal") } }
        )
    }

    if (showAddEventDialog) {
        var title by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var recurrence by remember { mutableStateOf(RecurrenceRule.NONE) }
        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            title = { Text("Tambah Acara Kalender") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul Acara") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Lokasi / URL Rapat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Catatan") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecurrenceRule.entries.forEach { r ->
                            FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(r.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val calId = state.calendars.firstOrNull()?.id ?: "cal_local"
                        val now = System.currentTimeMillis() + 3_600_000L
                        vm.addCalendarEvent(
                            CalendarEvent(
                                id = "ev_${UUID.randomUUID().toString().take(8)}",
                                calendarId = calId,
                                title = title.trim(),
                                location = location.trim(),
                                description = desc.trim(),
                                startTimeMs = now,
                                endTimeMs = now + 3_600_000L,
                                recurrence = recurrence
                            )
                        )
                    }
                    showAddEventDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddEventDialog = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ContactsSubPanel(
    state: CommProUiState,
    vm: CommProViewModel,
    onImportVcf: () -> Unit,
    onExportVcf: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showAddContact by remember { mutableStateOf(false) }

    val filtered = remember(state.contacts, state.selectedContactGroupId, search) {
        val q = search.trim().lowercase(Locale.ROOT)
        state.contacts.filter { c ->
            val grpOk = state.selectedContactGroupId == null || c.groupId == state.selectedContactGroupId
            val qOk = q.isBlank() || c.fullName.lowercase(Locale.ROOT).contains(q) ||
                c.email.lowercase(Locale.ROOT).contains(q) || c.phone.contains(q)
            grpOk && qOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Cari nama, email, telepon...") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { showAddContact = true }, modifier = Modifier.testTag("comm_add_contact_btn")) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah Kontak")
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = state.selectedContactGroupId == null, onClick = { vm.selectContactGroup(null) }, label = { Text("Semua") })
            state.contactGroups.forEach { g ->
                FilterChip(selected = state.selectedContactGroupId == g.id, onClick = { vm.selectContactGroup(g.id) }, label = { Text(g.name) })
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = { vm.mergeDuplicateContacts() }, label = { Text("Gabung Ganda") }, leadingIcon = { Icon(Icons.Filled.MergeType, null, Modifier.size(16.dp)) })
            AssistChip(onClick = onImportVcf, label = { Text("Impor .vcf") }, leadingIcon = { Icon(Icons.Filled.Upload, null, Modifier.size(16.dp)) })
            AssistChip(onClick = onExportVcf, label = { Text("Ekspor .vcf") }, leadingIcon = { Icon(Icons.Filled.Download, null, Modifier.size(16.dp)) })
        }

        if (filtered.isEmpty()) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Belum ada kontak tersimpan. Tambahkan secara manual atau impor berkas vCard (.vcf).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            filtered.forEach { c ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(CommProEngine.extractInitials(c.fullName), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (c.email.isNotBlank()) Text(c.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (c.phone.isNotBlank()) Text(c.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (c.birthdayMmDd.isNotBlank()) Text("Lahir: ${c.birthdayMmDd}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            if (c.notes.isNotBlank()) Text(c.notes, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { vm.deleteContact(c.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus Kontak", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAddContact) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var bday by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddContact = false },
            title = { Text("Tambah Kontak Baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Lengkap") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telepon") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bday, onValueChange = { bday = it }, label = { Text("Ulang Tahun (MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.addContact(
                        ContactRecord(
                            id = "ct_${UUID.randomUUID().toString().take(8)}",
                            fullName = name.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            birthdayMmDd = bday.trim(),
                            notes = notes.trim(),
                            groupId = state.selectedContactGroupId.orEmpty()
                        )
                    )
                    showAddContact = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showAddContact = false }) { Text("Batal") } }
        )
    }
}
