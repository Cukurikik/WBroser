package com.example.commpro.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.commpro.domain.CommProEngine
import com.example.commpro.domain.CommProUiState
import com.example.commpro.domain.CommSectionTab

@Composable
fun CommProHubSheetContent(
    state: CommProUiState,
    initialTab: Int,
    vm: CommProViewModel,
    onAutoDiscoverFromPage: () -> Unit,
    onExportEml: (String, String) -> Unit,
    onExportMbox: () -> Unit,
    onImportIcs: () -> Unit,
    onExportIcs: () -> Unit,
    onImportVcf: () -> Unit,
    onExportVcf: () -> Unit,
    onImportOpml: () -> Unit,
    onExportOpml: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onClose: () -> Unit
) {
    LaunchedEffect(initialTab) {
        val target = CommSectionTab.entries.getOrNull(initialTab) ?: CommSectionTab.MAIL
        vm.selectTab(target)
    }

    val unifiedResults = remember(state.unifiedSearchQuery, state.messages, state.events, state.contacts, state.feedArticles) {
        CommProEngine.buildUnifiedSearch(state, state.unifiedSearchQuery)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 760.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Email, Kalender & Pembaca RSS",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Pusat komunikasi lokal • IMAP/POP3/SMTP, CalDAV/CardDAV, RSS/Atom/JSON",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("comm_hub_close_btn")) {
                Icon(Icons.Filled.Close, contentDescription = "Tutup")
            }
        }

        // Status banner
        state.lastStatusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { vm.showStatus(null) }) { Text("OK") }
                }
            }
        }

        if (!state.settings.moduleEnabled) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Modul Komunikasi Dinonaktifkan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Email, Kalender, Kontak, dan RSS saat ini dimatikan agar penggunaan memori tetap ringan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { vm.updateSettings { it.copy(moduleEnabled = true) } },
                        modifier = Modifier.testTag("comm_enable_module_btn")
                    ) {
                        Text("Aktifkan Modul Komunikasi")
                    }
                }
            }
            return@Column
        }

        // Unified Search Bar across Mail, Calendar, Contacts & Feeds
        OutlinedTextField(
            value = state.unifiedSearchQuery,
            onValueChange = { vm.setUnifiedSearchQuery(it) },
            placeholder = { Text("Cari lintas Email, Kalender, Kontak & RSS...") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            trailingIcon = {
                if (state.unifiedSearchQuery.isNotBlank()) {
                    IconButton(onClick = { vm.setUnifiedSearchQuery("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Bersihkan Pencarian")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("comm_unified_search_input")
        )

        if (state.unifiedSearchQuery.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(8.dp)) {
                    if (unifiedResults.isEmpty()) {
                        Text(
                            "Tidak ada hasil untuk \"${state.unifiedSearchQuery}\".",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        unifiedResults.forEach { res ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.selectTab(res.targetTab)
                                        vm.setUnifiedSearchQuery("")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        res.kind,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(res.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tabs
        ScrollableTabRow(
            selectedTabIndex = state.selectedTab.ordinal,
            edgePadding = 0.dp
        ) {
            CommSectionTab.entries.forEach { tab ->
                val icon = when (tab) {
                    CommSectionTab.MAIL -> Icons.Filled.Email
                    CommSectionTab.CALENDAR -> Icons.Filled.CalendarMonth
                    CommSectionTab.FEEDS -> Icons.Filled.RssFeed
                    CommSectionTab.SETTINGS -> Icons.Filled.Settings
                }
                Tab(
                    selected = state.selectedTab == tab,
                    onClick = { vm.selectTab(tab) },
                    text = { Text(tab.label) },
                    icon = { Icon(icon, contentDescription = null) },
                    modifier = Modifier.testTag("comm_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Content Scroll
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
        ) {
            when (state.selectedTab) {
                CommSectionTab.MAIL -> CommMailPanel(
                    state = state,
                    vm = vm,
                    onExportEml = onExportEml,
                    onExportMbox = onExportMbox,
                    onOpenExternalUrl = onOpenUrl
                )
                CommSectionTab.CALENDAR -> CommCalendarContactsPanel(
                    state = state,
                    vm = vm,
                    onImportIcs = onImportIcs,
                    onExportIcs = onExportIcs,
                    onImportVcf = onImportVcf,
                    onExportVcf = onExportVcf,
                    onOpenUrl = onOpenUrl
                )
                CommSectionTab.FEEDS -> CommFeedsPanel(
                    state = state,
                    vm = vm,
                    onAutoDiscoverFromPage = onAutoDiscoverFromPage,
                    onImportOpml = onImportOpml,
                    onExportOpml = onExportOpml,
                    onOpenUrl = onOpenUrl
                )
                CommSectionTab.SETTINGS -> CommSettingsPanel(
                    state = state,
                    vm = vm
                )
            }
        }
    }
}
