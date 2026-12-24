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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Unsubscribe
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.commpro.domain.CommProEngine
import com.example.commpro.domain.CommProUiState
import com.example.commpro.domain.MailAccount
import com.example.commpro.domain.MailAuthStatus
import com.example.commpro.domain.MailDraft
import com.example.commpro.domain.MailFolder
import com.example.commpro.domain.MailMessage
import com.example.commpro.domain.MailProtocol
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbSuccess
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun CommMailPanel(
    state: CommProUiState,
    vm: CommProViewModel,
    onExportEml: (String, String) -> Unit,
    onExportMbox: () -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showComposerDialog by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<MailMessage?>(null) }
    var inspectHeadersMessage by remember { mutableStateOf<MailMessage?>(null) }

    val timeFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    val filteredMessages = remember(
        state.messages,
        state.selectedAccountId,
        state.selectedFolder,
        state.mailSearchQuery,
        state.mailOnlyFlagged
    ) {
        val q = state.mailSearchQuery.trim().lowercase(Locale.ROOT)
        state.messages.filter { msg ->
            val matchAcc = state.selectedAccountId == null || msg.accountId == state.selectedAccountId
            val matchFolder = when (state.selectedFolder) {
                MailFolder.STARRED -> msg.isStarred
                else -> msg.folder == state.selectedFolder
            }
            val matchFlag = !state.mailOnlyFlagged || msg.isFlagged
            val matchQ = q.isBlank() ||
                msg.subject.lowercase(Locale.ROOT).contains(q) ||
                msg.fromName.lowercase(Locale.ROOT).contains(q) ||
                msg.fromAddress.lowercase(Locale.ROOT).contains(q) ||
                msg.plainTextBody.lowercase(Locale.ROOT).contains(q)
            matchAcc && matchFolder && matchFlag && matchQ
        }.sortedByDescending { it.timestampMs }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Pending Undo-Send countdown banner
        state.pendingSend?.let { pending ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mengirim ke ${pending.to} (${pending.secondsRemaining}d)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = pending.subject.ifBlank { "(Tanpa Subjek)" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    TextButton(
                        onClick = { vm.cancelPendingSend() },
                        modifier = Modifier.testTag("comm_undo_send_btn")
                    ) {
                        Text("Urungkan")
                    }
                }
            }
        }

        // Top Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { showComposerDialog = true },
                modifier = Modifier.weight(1f).testTag("comm_compose_mail_btn")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (state.activeDraft != null) "Lanjutkan Draf" else "Tulis Email")
            }
            OutlinedButton(
                onClick = { showAddAccountDialog = true },
                modifier = Modifier.testTag("comm_add_mail_account_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Akun")
            }
            IconButton(
                onClick = { showFiltersDialog = true },
                modifier = Modifier.testTag("comm_mail_filters_btn")
            ) {
                Icon(Icons.Filled.FilterList, contentDescription = "Aturan Filter & Tanda Tangan")
            }
        }

        // Account Selector Chips (Unified Inbox + per-account colors & quota)
        if (state.accounts.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedAccountId == null,
                    onClick = { vm.selectAccount(null) },
                    label = { Text("Semua Akun (${state.messages.count { !it.isRead }})") },
                    modifier = Modifier.testTag("comm_acc_unified")
                )
                state.accounts.forEach { acc ->
                    FilterChip(
                        selected = state.selectedAccountId == acc.id,
                        onClick = { vm.selectAccount(acc.id) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(acc.accentColorHex))
                            )
                        },
                        label = { Text(acc.displayName, maxLines = 1) }
                    )
                }
            }

            val activeAcc = state.accounts.firstOrNull { it.id == state.selectedAccountId }
            activeAcc?.let { acc ->
                AccountSummaryCard(
                    account = acc,
                    isTesting = state.isTestingConnection,
                    onTest = { vm.testAccountConnection(acc.id) },
                    onDelete = { vm.removeMailAccount(acc.id) }
                )
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Belum Ada Akun Email Terhubung",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Tambahkan konfigurasi IMAP, POP3, SMTP, atau OAuth2 untuk menguji konektivitas server dan mengelola kotak masuk terpadu secara lokal. Kata sandi tidak disimpan ke penyimpanan lokal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Folder Tree Chips
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MailFolder.entries.forEach { folder ->
                val count = if (folder == MailFolder.STARRED) {
                    state.messages.count { it.isStarred }
                } else {
                    state.messages.count { it.folder == folder }
                }
                FilterChip(
                    selected = state.selectedFolder == folder,
                    onClick = { vm.selectFolder(folder) },
                    label = { Text("${folder.label} ($count)") }
                )
            }
        }

        // Search & Quick Filter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.mailSearchQuery,
                onValueChange = { vm.setMailSearch(it) },
                placeholder = { Text("Cari pengirim, subjek, isi...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("comm_mail_search_input")
            )
            IconButton(
                onClick = { vm.toggleMailOnlyFlagged() },
                modifier = Modifier.testTag("comm_mail_flag_filter")
            ) {
                Icon(
                    Icons.Filled.Flag,
                    contentDescription = "Filter Pesan Ditandai",
                    tint = if (state.mailOnlyFlagged) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.messages.isNotEmpty()) {
                IconButton(
                    onClick = onExportMbox,
                    modifier = Modifier.testTag("comm_export_mbox_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = "Ekspor Semua ke MBOX")
                }
            }
        }

        // Thread Grouping toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (state.threadGroupingEnabled) "Percakapan dikelompokkan" else "Tampilan daftar datar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mode Thread", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = state.threadGroupingEnabled,
                    onCheckedChange = { vm.toggleThreadGrouping() }
                )
            }
        }

        // Message List
        if (filteredMessages.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.MarkEmailRead,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        "Tidak ada pesan di ${state.selectedFolder.label}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "Gunakan tombol Tulis Email untuk membuat pesan atau draf lokal baru.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val grouped = if (state.threadGroupingEnabled) {
                CommProEngine.groupMessagesByThread(filteredMessages)
            } else {
                filteredMessages.map { it.id to listOf(it) }
            }

            grouped.forEach { (_, threadMsgs) ->
                val latest = threadMsgs.first()
                val acc = state.accounts.firstOrNull { it.id == latest.accountId }
                val accentColor = Color(acc?.accentColorHex ?: 0xFF1976D2L)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (latest.isRead) MaterialTheme.colorScheme.surfaceContainerLow
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            vm.markMessageRead(latest.id)
                            selectedMessage = latest
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Initials Avatar with account color ring
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = CommProEngine.extractInitials(latest.fromName.ifBlank { latest.fromAddress }),
                                style = MaterialTheme.typography.labelLarge,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = latest.fromName.ifBlank { latest.fromAddress } +
                                        if (threadMsgs.size > 1) " (${threadMsgs.size})" else "",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (latest.isRead) FontWeight.Normal else FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = timeFmt.format(Date(latest.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = latest.subject,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (latest.isRead) FontWeight.Normal else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = latest.plainTextBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (latest.hasAttachments || latest.isEncryptedPgp || latest.isSignedSmime || latest.snoozedUntilMs > 0L) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (latest.hasAttachments) {
                                        Text("Lampiran", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (latest.isEncryptedPgp) {
                                        Text("PGP", style = MaterialTheme.typography.labelSmall, color = WbSuccess)
                                    }
                                    if (latest.isSignedSmime) {
                                        Text("S/MIME", style = MaterialTheme.typography.labelSmall, color = WbSuccess)
                                    }
                                    if (latest.snoozedUntilMs > 0L) {
                                        Text("Ditunda", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                            }
                        }
                        IconButton(onClick = { vm.toggleMessageStar(latest.id) }) {
                            Icon(
                                if (latest.isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Bintang",
                                tint = if (latest.isStarred) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Message Detail Dialog
    selectedMessage?.let { current ->
        val liveMsg = state.messages.firstOrNull { it.id == current.id } ?: current
        MailDetailDialog(
            message = liveMsg,
            plainTextOnlyDefault = state.settings.plainTextOnlyDefault,
            blockRemoteImagesDefault = state.settings.blockRemoteImages,
            newsletterConversionEnabled = state.settings.newsletterConversionEnabled,
            onDismiss = { selectedMessage = null },
            onInspectHeaders = { inspectHeadersMessage = liveMsg },
            onToggleFlag = { vm.toggleMessageFlag(liveMsg.id) },
            onArchive = {
                vm.archiveMessage(liveMsg.id)
                selectedMessage = null
            },
            onSnooze = { hours ->
                vm.snoozeMessage(liveMsg.id, hours)
                selectedMessage = null
            },
            onDelete = {
                vm.deleteMessagePermanently(liveMsg.id)
                selectedMessage = null
            },
            onQuickReply = { replyText ->
                vm.queueSendMail(
                    accountId = liveMsg.accountId,
                    to = liveMsg.replyToAddress.ifBlank { liveMsg.fromAddress },
                    subject = if (liveMsg.subject.startsWith("Re:", true)) liveMsg.subject else "Re: ${liveMsg.subject}",
                    body = replyText
                )
                selectedMessage = null
            },
            onExportEml = { onExportEml(liveMsg.id, liveMsg.subject) },
            onConvertToFeed = { vm.importLocalNewsletterToFeed(liveMsg.id) },
            onOpenExternalUrl = onOpenExternalUrl
        )
    }

    inspectHeadersMessage?.let { msg ->
        MailHeaderInspectorDialog(
            message = msg,
            onDismiss = { inspectHeadersMessage = null },
            onOpenUnsubscribe = onOpenExternalUrl
        )
    }

    if (showAddAccountDialog) {
        AddMailAccountDialog(
            onDismiss = { showAddAccountDialog = false },
            onSave = { name, email, proto, host, port, smtpHost, smtpPort, tls, oauth, provider, color ->
                vm.addMailAccount(name, email, proto, host, port, smtpHost, smtpPort, tls, oauth, provider, color)
                showAddAccountDialog = false
            }
        )
    }

    if (showComposerDialog) {
        MailComposerDialog(
            state = state,
            onDismiss = { showComposerDialog = false },
            onAutoSave = { vm.saveDraft(it) },
            onSend = { accId, to, subj, body ->
                vm.queueSendMail(accId, to, subj, body)
                showComposerDialog = false
            }
        )
    }

    if (showFiltersDialog) {
        MailFiltersAndSignaturesDialog(
            state = state,
            vm = vm,
            onDismiss = { showFiltersDialog = false }
        )
    }
}

@Composable
private fun AccountSummaryCard(
    account: MailAccount,
    isTesting: Boolean,
    onTest: () -> Unit,
    onDelete: () -> Unit
) {
    val ratio = if (account.quotaTotalMb > 0) (account.quotaUsedMb.toFloat() / account.quotaTotalMb).coerceIn(0f, 1f) else 0f
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(account.emailAddress, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${account.incomingProtocol.label} • ${account.incomingHost.ifBlank { "host belum diatur" }}:${account.incomingPort}" +
                            if (account.useOAuth2) " • OAuth2" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus Akun", tint = MaterialTheme.colorScheme.error)
                }
            }
            Text(
                "Kuota penyimpanan: ${account.quotaUsedMb} MB / ${account.quotaTotalMb} MB",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
            if (account.lastDiagnosticResult.isNotBlank()) {
                Text(
                    text = account.lastDiagnosticResult,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onTest,
                enabled = !isTesting,
                modifier = Modifier.testTag("comm_test_mail_conn_btn")
            ) {
                Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isTesting) "Menguji Koneksi..." else "Diagnostik Koneksi Server")
            }
        }
    }
}

@Composable
private fun MailDetailDialog(
    message: MailMessage,
    plainTextOnlyDefault: Boolean,
    blockRemoteImagesDefault: Boolean,
    newsletterConversionEnabled: Boolean,
    onDismiss: () -> Unit,
    onInspectHeaders: () -> Unit,
    onToggleFlag: () -> Unit,
    onArchive: () -> Unit,
    onSnooze: (Int) -> Unit,
    onDelete: () -> Unit,
    onQuickReply: (String) -> Unit,
    onExportEml: () -> Unit,
    onConvertToFeed: () -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    val inspection = remember(message) { CommProEngine.inspectMailHeaders(message) }
    var allowImages by remember { mutableStateOf(!blockRemoteImagesDefault) }
    var replyText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(message.subject, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${message.fromName} <${message.fromAddress}>",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (inspection.phishingWarnings.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Text("Peringatan Keamanan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                            inspection.phishingWarnings.forEach { w ->
                                Text("• $w", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                if (inspection.remoteImageCount > 0 && !allowImages) {
                    AssistChip(
                        onClick = { allowImages = true },
                        label = { Text("Tampilkan ${inspection.remoteImageCount} gambar terblokir") },
                        leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                if (inspection.listUnsubscribe.isNotBlank()) {
                    AssistChip(
                        onClick = { onOpenExternalUrl(inspection.listUnsubscribe) },
                        label = { Text("Berhenti Berlangganan (List-Unsubscribe)") },
                        leadingIcon = { Icon(Icons.Filled.Unsubscribe, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (plainTextOnlyDefault) message.plainTextBody else message.plainTextBody,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (plainTextOnlyDefault) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Mode teks biasa aktif • CSS eksternal dinonaktifkan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (message.hasAttachments && message.attachmentNames.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            "${message.attachmentNames.joinToString(", ")} (${message.attachmentTotalKb} KB)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = onInspectHeaders, label = { Text("Header/SPF") }, leadingIcon = { Icon(Icons.Filled.Security, null, Modifier.size(16.dp)) })
                    AssistChip(onClick = onToggleFlag, label = { Text(if (message.isFlagged) "Hapus Tanda" else "Tandai") }, leadingIcon = { Icon(Icons.Filled.Flag, null, Modifier.size(16.dp)) })
                    AssistChip(onClick = { onSnooze(4) }, label = { Text("Tunda 4j") }, leadingIcon = { Icon(Icons.Filled.Schedule, null, Modifier.size(16.dp)) })
                    AssistChip(onClick = onArchive, label = { Text("Arsip") }, leadingIcon = { Icon(Icons.Filled.Archive, null, Modifier.size(16.dp)) })
                    AssistChip(onClick = onExportEml, label = { Text("Ekspor .eml") }, leadingIcon = { Icon(Icons.Filled.Download, null, Modifier.size(16.dp)) })
                    if (newsletterConversionEnabled) {
                        AssistChip(onClick = onConvertToFeed, label = { Text("Ke RSS") }, leadingIcon = { Icon(Icons.Filled.RssFeed, null, Modifier.size(16.dp)) })
                    }
                }

                HorizontalDivider()
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = { Text("Balas cepat...") },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(
                            onClick = { if (replyText.isNotBlank()) onQuickReply(replyText) },
                            enabled = replyText.isNotBlank()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Kirim Balasan")
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        },
        dismissButton = {
            TextButton(onClick = onDelete) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
        }
    )
}

@Composable
private fun MailHeaderInspectorDialog(
    message: MailMessage,
    onDismiss: () -> Unit,
    onOpenUnsubscribe: (String) -> Unit
) {
    val inspection = remember(message) { CommProEngine.inspectMailHeaders(message) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Inspektor Header & Autentikasi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuthBadge("SPF", inspection.spf)
                    AuthBadge("DKIM", inspection.dkim)
                    AuthBadge("DMARC", inspection.dmarc)
                }
                if (inspection.listUnsubscribe.isNotBlank()) {
                    TextButton(onClick = { onOpenUnsubscribe(inspection.listUnsubscribe) }) {
                        Text("List-Unsubscribe: ${inspection.listUnsubscribe}")
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message.rawHeaders.ifBlank {
                            "From: ${message.fromAddress}\nTo: ${message.toAddresses}\nSubject: ${message.subject}\n(Header mentah tambahan tidak tersedia di cache lokal)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = MonoFontFamily,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )
}

@Composable
private fun AuthBadge(label: String, status: MailAuthStatus) {
    val color = when (status) {
        MailAuthStatus.PASS -> WbSuccess
        MailAuthStatus.FAIL -> MaterialTheme.colorScheme.error
        MailAuthStatus.SOFTFAIL -> Color(0xFFF59E0B)
        MailAuthStatus.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            "$label: ${status.label}",
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AddMailAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, MailProtocol, String, Int, String, Int, Boolean, Boolean, String, Long) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(MailProtocol.IMAP) }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("993") }
    var smtpHost by remember { mutableStateOf("") }
    var smtpPort by remember { mutableStateOf("465") }
    var useTls by remember { mutableStateOf(true) }
    var useOAuth2 by remember { mutableStateOf(false) }
    var oauthProvider by remember { mutableStateOf("Gmail") }
    val palette = listOf(0xFF1976D2L, 0xFF00796BL, 0xFFD32F2FL, 0xFF7B1FA2L, 0xFFF57C00L)
    var selectedColor by remember { mutableStateOf(palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Akun Email") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Nama Tampilan") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Alamat Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MailProtocol.entries.forEach { p ->
                        FilterChip(
                            selected = protocol == p,
                            onClick = {
                                protocol = p
                                port = p.defaultPort.toString()
                                useOAuth2 = (p == MailProtocol.OAUTH2_IMAP)
                            },
                            label = { Text(p.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host Masuk") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = port, onValueChange = { port = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(88.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = smtpHost, onValueChange = { smtpHost = it }, label = { Text("Host SMTP") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = smtpPort, onValueChange = { smtpPort = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.width(88.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Gunakan TLS/SSL", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = useTls, onCheckedChange = { useTls = it })
                }
                if (useOAuth2) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Gmail", "Outlook", "Yahoo", "Fastmail").forEach { prov ->
                            FilterChip(selected = oauthProvider == prov, onClick = { oauthProvider = prov }, label = { Text(prov) })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Warna:", style = MaterialTheme.typography.labelMedium)
                    palette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { selectedColor = hex }
                        ) {
                            if (selectedColor == hex) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Dipilih", tint = Color.White, modifier = Modifier.align(Alignment.Center).size(18.dp))
                            }
                        }
                    }
                }
                Text(
                    "Demi keamanan, kata sandi atau token tidak disimpan di perangkat.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    displayName, email, protocol, host, port.toIntOrNull() ?: 993,
                    smtpHost, smtpPort.toIntOrNull() ?: 465, useTls, useOAuth2, oauthProvider, selectedColor
                )
            }) { Text("Simpan Akun") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun MailComposerDialog(
    state: CommProUiState,
    onDismiss: () -> Unit,
    onAutoSave: (MailDraft) -> Unit,
    onSend: (String, String, String, String) -> Unit
) {
    val existing = state.activeDraft
    val defaultSig = state.signatures.firstOrNull { it.isDefault } ?: state.signatures.firstOrNull()
    var accountId by remember { mutableStateOf(existing?.accountId ?: state.accounts.firstOrNull()?.id ?: "local") }
    var to by remember { mutableStateOf(existing?.to.orEmpty()) }
    var subject by remember { mutableStateOf(existing?.subject.orEmpty()) }
    var body by remember { mutableStateOf(existing?.body.orEmpty()) }
    var useMarkdown by remember { mutableStateOf(existing?.useMarkdown ?: false) }
    var selectedSigId by remember { mutableStateOf(existing?.signatureId ?: defaultSig?.id) }
    var simulatedAttachmentMb by remember { mutableStateOf(0) }

    // Draft auto-save every N seconds (default 10s)
    LaunchedEffect(to, subject, body, useMarkdown, selectedSigId) {
        if (to.isNotBlank() || subject.isNotBlank() || body.isNotBlank()) {
            delay(state.settings.draftAutoSaveSeconds * 1000L)
            onAutoSave(
                MailDraft(
                    id = existing?.id ?: "dr_${UUID.randomUUID().toString().take(8)}",
                    accountId = accountId,
                    to = to,
                    subject = subject,
                    body = body,
                    useMarkdown = useMarkdown,
                    signatureId = selectedSigId
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tulis Email Baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text("Kepada (email)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subjek") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (useMarkdown) "Isi Pesan (Markdown)" else "Isi Pesan") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dukungan Markdown", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = useMarkdown, onCheckedChange = { useMarkdown = it })
                }
                if (useMarkdown && body.isNotBlank()) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = CommProEngine.renderMarkdownToPlainPreview(body),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                if (state.signatures.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.signatures.forEach { sig ->
                            FilterChip(
                                selected = selectedSigId == sig.id,
                                onClick = { selectedSigId = if (selectedSigId == sig.id) null else sig.id },
                                label = { Text("TTD: ${sig.name}") }
                            )
                        }
                    }
                }
                if (simulatedAttachmentMb >= state.settings.attachmentWarningMb) {
                    Text(
                        "Peringatan: Ukuran lampiran melebihi batas ${state.settings.attachmentWarningMb} MB.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    "Draf tersimpan otomatis tiap ${state.settings.draftAutoSaveSeconds} detik • Tunda kirim ${state.settings.undoSendDelaySeconds} detik.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val sigText = state.signatures.firstOrNull { it.id == selectedSigId }?.content.orEmpty()
                val rendered = if (useMarkdown) CommProEngine.renderMarkdownToPlainPreview(body) else body
                val fullBody = if (sigText.isNotBlank()) "$rendered\n\n--\n$sigText" else rendered
                onSend(accountId, to, subject, fullBody)
            }) {
                Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onAutoSave(
                    MailDraft(
                        id = existing?.id ?: "dr_${UUID.randomUUID().toString().take(8)}",
                        accountId = accountId,
                        to = to,
                        subject = subject,
                        body = body,
                        useMarkdown = useMarkdown,
                        signatureId = selectedSigId
                    )
                )
                onDismiss()
            }) { Text("Simpan Draf") }
        }
    )
}

@Composable
private fun MailFiltersAndSignaturesDialog(
    state: CommProUiState,
    vm: CommProViewModel,
    onDismiss: () -> Unit
) {
    var keyword by remember { mutableStateOf("") }
    var targetFolder by remember { mutableStateOf(MailFolder.ARCHIVE) }
    var sigName by remember { mutableStateOf("") }
    var sigContent by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Aturan Filter & Tanda Tangan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Filter Lokal Otomatis", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = keyword, onValueChange = { keyword = it }, placeholder = { Text("Kata kunci subjek/isi") }, singleLine = true, modifier = Modifier.weight(1f))
                    Button(onClick = {
                        vm.addFilterRule("Filter $keyword", "subject", keyword, targetFolder, true)
                        keyword = ""
                    }) { Text("Tambah") }
                }
                state.filterRules.forEach { rule ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${rule.keyword} → ${rule.targetFolder.label}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { vm.removeFilterRule(rule.id) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus Filter")
                        }
                    }
                }
                HorizontalDivider()
                Text("Tanda Tangan Email", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(value = sigName, onValueChange = { sigName = it }, placeholder = { Text("Nama tanda tangan (mis: Kerja)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sigContent, onValueChange = { sigContent = it }, placeholder = { Text("Isi tanda tangan...") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = {
                    vm.addSignature(sigName, sigContent, false)
                    sigName = ""
                    sigContent = ""
                }) { Text("Simpan Tanda Tangan") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )
}
