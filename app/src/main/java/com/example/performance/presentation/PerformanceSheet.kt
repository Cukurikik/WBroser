package com.example.performance.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.performance.domain.CacheStrategy
import com.example.performance.domain.FrameRateCap
import com.example.performance.domain.PerformanceSettings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WbDanger
import com.example.ui.theme.WbSuccess
import com.example.ui.theme.WbWarning

@Composable
fun PerformanceSheetContent(
    state: PerformanceUiState,
    onUpdateSettings: ((PerformanceSettings) -> PerformanceSettings) -> Unit,
    onApplyLowSpecPreset: () -> Unit,
    onOneClickReset: () -> Unit,
    onHibernateTab: (String) -> Unit,
    onKillTabScript: (String) -> Unit,
    onCloseTab: (String) -> Unit
) {
    var tabIdx by remember { mutableIntStateOf(0) }
    val tabs = listOf("Ringkasan", "Task Manager", "Mesin & Batas")

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        TabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = tabIdx == idx, onClick = { tabIdx = idx }, text = { Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1) })
            }
        }
        Spacer(Modifier.height(10.dp))

        when (tabIdx) {
            0 -> OverviewTab(state, onApplyLowSpecPreset, onOneClickReset, onUpdateSettings)
            1 -> TaskManagerTab(state, onHibernateTab, onKillTabScript, onCloseTab)
            else -> EngineControlsTab(state.settings, onUpdateSettings)
        }
    }
}

@Composable
private fun OverviewTab(
    state: PerformanceUiState,
    onApplyLowSpecPreset: () -> Unit,
    onOneClickReset: () -> Unit,
    onUpdateSettings: ((PerformanceSettings) -> PerformanceSettings) -> Unit
) {
    val snap = state.snapshot
    val report = state.healthReport
    val ramProgress = (snap.appHeapUsedMb.toFloat() / snap.appHeapMaxMb.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        // Health Score Hero
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (report.score >= 80) WbSuccess.copy(alpha = 0.2f) else WbWarning.copy(alpha = 0.2f))
                ) {
                    Text(report.grade, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = if (report.score >= 80) WbSuccess else WbWarning)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Skor Performa ${report.score}/100", style = MaterialTheme.typography.titleMedium)
                    Text(report.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Cold start: ${snap.coldStartMs} ms • Cache: ${snap.cacheUsedMb} MB",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                    )
                }
            }
        }

        // Live Heap & System RAM gauge
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Memory, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Heap WBroser: ${snap.appHeapUsedMb} / ${snap.appHeapMaxMb} MB", style = MaterialTheme.typography.labelLarge)
                }
                LinearProgressIndicator(progress = { ramProgress }, modifier = Modifier.fillMaxWidth().height(6.dp))
                Text(
                    "RAM Perangkat Tersedia: ${snap.deviceRamAvailableMb} MB dari ${snap.deviceRamTotalMb} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Battery & Thermal chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Icon(Icons.Filled.BatteryChargingFull, null, tint = WbSuccess, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${snap.batteryPercent}%${if (snap.isBatteryCharging) " ⚡" else ""}", style = MaterialTheme.typography.labelLarge)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Icon(
                        Icons.Filled.Thermostat,
                        null,
                        tint = if (snap.isThermalThrottling) WbDanger else WbSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (snap.isThermalThrottling) "Suhu Tinggi" else "Suhu Normal", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // One-Click Actions
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onOneClickReset, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.CleaningServices, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Performa")
            }
            OutlinedButton(onClick = onApplyLowSpecPreset, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Bolt, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mode Hemat")
            }
        }

        PerfToggle("Memory Saver Mode", state.settings.memorySaverEnabled) { c -> onUpdateSettings { it.copy(memorySaverEnabled = c) } }
        PerfToggle("Energy Saver / Efficiency Mode", state.settings.energySaverEnabled) { c -> onUpdateSettings { it.copy(energySaverEnabled = c) } }
        PerfToggle("Low-Data / Lite Mode", state.settings.lowDataLiteMode) { c -> onUpdateSettings { it.copy(lowDataLiteMode = c) } }
        PerfToggle("Mode Tanpa Gambar (Teks Instan)", state.settings.noImageBrowsing) { c -> onUpdateSettings { it.copy(noImageBrowsing = c) } }

        if (report.recommendations.isNotEmpty()) {
            HorizontalDivider()
            report.recommendations.forEach { rec ->
                Text("• $rec", style = MaterialTheme.typography.bodySmall, color = WbWarning)
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun TaskManagerTab(
    state: PerformanceUiState,
    onHibernateTab: (String) -> Unit,
    onKillTabScript: (String) -> Unit,
    onCloseTab: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Task Manager Tab (${state.tabUsages.size})", style = MaterialTheme.typography.titleSmall)
        state.tabUsages.forEach { u ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${u.host} • ~${u.estimatedRamMb} MB" +
                                (if (u.isHibernated) " • Tidur" else "") +
                                (if (u.isMemoryLeakSuspect) " • RAM Tinggi!" else ""),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = if (u.isMemoryLeakSuspect) WbDanger else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!u.isActive && !u.isHibernated) {
                        IconButton(onClick = { onHibernateTab(u.tabId) }) {
                            Icon(Icons.Filled.Snooze, contentDescription = "Tidurkan tab", modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { onKillTabScript(u.tabId) }) {
                        Icon(Icons.Filled.StopCircle, contentDescription = "Hentikan skrip tab", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun EngineControlsTab(
    settings: PerformanceSettings,
    onUpdateSettings: ((PerformanceSettings) -> PerformanceSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Batas RAM: ${settings.ramLimitMb} MB", style = MaterialTheme.typography.labelLarge)
        Slider(value = settings.ramLimitMb.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(ramLimitMb = v.toInt()) } }, valueRange = 256f..4096f)

        Text("Batas CPU: ${settings.cpuLimitPercent}%", style = MaterialTheme.typography.labelLarge)
        Slider(value = settings.cpuLimitPercent.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(cpuLimitPercent = v.toInt()) } }, valueRange = 25f..100f)

        Text(
            "Batas Bandwidth: ${if (settings.bandwidthLimitMbps == 0) "Tanpa batas" else "${settings.bandwidthLimitMbps} Mbps"}",
            style = MaterialTheme.typography.labelLarge
        )
        Slider(value = settings.bandwidthLimitMbps.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(bandwidthLimitMbps = v.toInt()) } }, valueRange = 0f..100f)

        Text("Batas Disk Cache: ${settings.diskCacheLimitMb} MB", style = MaterialTheme.typography.labelLarge)
        Slider(value = settings.diskCacheLimitMb.toFloat(), onValueChange = { v -> onUpdateSettings { it.copy(diskCacheLimitMb = v.toInt()) } }, valueRange = 50f..1000f)

        Text("Batas Frame Rate (FPS / VRR)", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FrameRateCap.entries.forEach { cap ->
                val sel = settings.frameRateCap == cap
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clickable { onUpdateSettings { it.copy(frameRateCap = cap) } }
                ) {
                    Text(if (cap.fps == 0) "Auto" else "${cap.fps}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(10.dp))
                }
            }
        }

        Text("Strategi Cache", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CacheStrategy.entries.forEach { cs ->
                val sel = settings.cacheStrategy == cs
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clickable { onUpdateSettings { it.copy(cacheStrategy = cs) } }
                ) {
                    Text(cs.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(10.dp))
                }
            }
        }

        HorizontalDivider()
        PerfToggle("Akselerasi Hardware (GPU)", settings.hardwareAccelerationEnabled) { c -> onUpdateSettings { it.copy(hardwareAccelerationEnabled = c) } }
        PerfToggle("Lazy Tab Loading saat Startup", settings.lazyTabLoadingOnStartup) { c -> onUpdateSettings { it.copy(lazyTabLoadingOnStartup = c) } }
        PerfToggle("Back-Forward Cache (bfcache)", settings.bfcacheEnabled) { c -> onUpdateSettings { it.copy(bfcacheEnabled = c) } }
        PerfToggle("Background Thread Throttling", settings.backgroundThreadThrottling) { c -> onUpdateSettings { it.copy(backgroundThreadThrottling = c) } }
        PerfToggle("Lazy Images & Iframes", settings.lazyImagesAndIframes) { c -> onUpdateSettings { it.copy(lazyImagesAndIframes = c) } }
        PerfToggle("Cegah Layout Shift (CLS)", settings.preventLayoutShift) { c -> onUpdateSettings { it.copy(preventLayoutShift = c) } }
        PerfToggle("Safe Font Fallback (Cegah FOIT)", settings.safeFontFallback) { c -> onUpdateSettings { it.copy(safeFontFallback = c) } }
        PerfToggle("Offline Fallback Cache", settings.offlineFallbackCache) { c -> onUpdateSettings { it.copy(offlineFallbackCache = c) } }
        PerfToggle("Aggressive Tab Discarding", settings.aggressiveTabDiscarding) { c -> onUpdateSettings { it.copy(aggressiveTabDiscarding = c) } }
        PerfToggle("Kurangi Animasi (Low-Spec)", settings.reduceAnimationsLowSpec) { c -> onUpdateSettings { it.copy(reduceAnimationsLowSpec = c) } }
        PerfToggle("Sadar Suhu (Thermal Awareness)", settings.thermalAwarenessEnabled) { c -> onUpdateSettings { it.copy(thermalAwarenessEnabled = c) } }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PerfToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
