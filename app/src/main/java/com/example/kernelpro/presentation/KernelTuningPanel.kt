package com.example.kernelpro.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.kernelpro.domain.KernelProSettings
import com.example.kernelpro.domain.KernelProUiState

@Composable
fun KernelTuningPanel(
    state: KernelProUiState,
    onUpdateSettings: ((KernelProSettings) -> KernelProSettings) -> Unit
) {
    val s = state.settings
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TuningSection("Alokasi Memori & Garbage Collection") {
            TuningToggle("Kolam Arena & reset cepat objek sementara", s.arenaPoolingEnabled) { v -> onUpdateSettings { it.copy(arenaPoolingEnabled = v) } }
            TuningToggle("Daur ulang Slab untuk simpul DOM/CSS kecil", s.slabRecyclingEnabled) { v -> onUpdateSettings { it.copy(slabRecyclingEnabled = v) } }
            TuningToggle("Penandaan inkremental di sela frame render", s.incrementalFrameBudgetEnabled) { v -> onUpdateSettings { it.copy(incrementalFrameBudgetEnabled = v) } }
            TuningToggle("Pembersihan konkuren di utas latar belakang", s.concurrentSweepWorkerEnabled) { v -> onUpdateSettings { it.copy(concurrentSweepWorkerEnabled = v) } }
            TuningToggle("Pool Intern String & kompresi Latin-1", s.stringInterningEnabled) { v -> onUpdateSettings { it.copy(stringInterningEnabled = v) } }
            TuningToggle("Penggabungan malas string panjang (Rope)", s.ropeLazyStringsEnabled) { v -> onUpdateSettings { it.copy(ropeLazyStringsEnabled = v) } }
            TuningToggle("Trim otomatis saat sinyal tekanan memori OS", s.lowMemAutoTrimEnabled) { v -> onUpdateSettings { it.copy(lowMemAutoTrimEnabled = v) } }
            TuningToggle("Tidurkan tab pasif saat RAM kritis / swap", s.swapAwareTabDiscardEnabled) { v -> onUpdateSettings { it.copy(swapAwareTabDiscardEnabled = v) } }
            TuningToggle("Pemadatan diam saat perangkat menganggur", s.backgroundIdleCompactionEnabled) { v -> onUpdateSettings { it.copy(backgroundIdleCompactionEnabled = v) } }
            TuningToggle("Penyesuaian cache mode VM / kontainer", s.vmBallooningMode) { v -> onUpdateSettings { it.copy(vmBallooningMode = v) } }
        }

        TuningSection("Anggaran Cache & Sumber Daya Adaptif") {
            Column {
                Text("Batas Cache Adaptif dari RAM Fisik: ${s.adaptiveCacheRamPercent}% (${state.memory.adaptiveCacheBudgetMb} MB)", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = s.adaptiveCacheRamPercent.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(adaptiveCacheRamPercent = v.toInt()) } },
                    valueRange = 4f..30f
                )
            }
            Column {
                Text("Anggaran Memori GPU per Sesi: ${s.gpuBudgetMb} MB", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = s.gpuBudgetMb.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(gpuBudgetMb = v.toInt()) } },
                    valueRange = 64f..1024f
                )
            }
            Column {
                Text("Penyelarasan Bangun Latar Belakang: ${s.alignedWakeupSec} detik", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = s.alignedWakeupSec.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(alignedWakeupSec = v.toInt()) } },
                    valueRange = 5f..60f
                )
            }
        }

        TuningSection("Render, CSS & Penjadwal Tugas") {
            TuningToggle("Ring buffer bebas kunci untuk perintah grafis", s.lockFreeRingBufferEnabled) { v -> onUpdateSettings { it.copy(lockFreeRingBufferEnabled = v) } }
            TuningToggle("Indeks hash selektor CSS & style sharing", s.cssRuleIndexingEnabled) { v -> onUpdateSettings { it.copy(cssRuleIndexingEnabled = v) } }
            TuningToggle("Bloom filter selektor leluhur", s.bloomFilterEnabled) { v -> onUpdateSettings { it.copy(bloomFilterEnabled = v) } }
            TuningToggle("Cache Display List saat menggulir", s.displayListCacheEnabled) { v -> onUpdateSettings { it.copy(displayListCacheEnabled = v) } }
            TuningToggle("Adaptive VSync & jeda kooperatif tugas panjang", s.adaptiveVsyncHintEnabled) { v -> onUpdateSettings { it.copy(adaptiveVsyncHintEnabled = v) } }
            TuningToggle("Penggabungan timer latar belakang (hemat daya)", s.timerCoalescingEnabled) { v -> onUpdateSettings { it.copy(timerCoalescingEnabled = v) } }
            TuningToggle("Siagakan perender pra-panas untuk tab baru", s.preWarmedRendererHint) { v -> onUpdateSettings { it.copy(preWarmedRendererHint = v) } }
            TuningToggle("Pakai ulang potret frame saat pindah tab", s.fastTabSwitchReuseEnabled) { v -> onUpdateSettings { it.copy(fastTabSwitchReuseEnabled = v) } }
        }

        TuningSection("Pencocokan Pola, Storage & Diagnostik") {
            TuningToggle("Pemindai multi-pola Aho-Corasick", s.ahoCorasickTrackerEnabled) { v -> onUpdateSettings { it.copy(ahoCorasickTrackerEnabled = v) } }
            TuningToggle("Mesin Regex aman (cegah backtracking)", s.regexSafeEngineEnabled) { v -> onUpdateSettings { it.copy(regexSafeEngineEnabled = v) } }
            TuningToggle("Cache hasil kompilasi skrip & Wasm", s.jitCodeCacheHintEnabled) { v -> onUpdateSettings { it.copy(jitCodeCacheHintEnabled = v) } }
            TuningToggle("Mode jurnal SQLite WAL & cache prepared statement", s.sqliteWalPreferred) { v -> onUpdateSettings { it.copy(sqliteWalPreferred = v) } }
            TuningToggle("Batch transaksi tulis tertunda", s.deferredCommitBatchingEnabled) { v -> onUpdateSettings { it.copy(deferredCommitBatchingEnabled = v) } }
            TuningToggle("Perekaman jejak replay deterministik", s.deterministicTracingEnabled) { v -> onUpdateSettings { it.copy(deterministicTracingEnabled = v) } }
            TuningToggle("Cek kebocoran memori saat aplikasi ke latar belakang", s.leakCheckOnBackgroundEnabled) { v -> onUpdateSettings { it.copy(leakCheckOnBackgroundEnabled = v) } }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Transparansi teknis: Optimasi biner/perangkat keras tingkat OS (Zygote fork, CoW, NUMA, Hugepages, SIMD AVX/NEON, Guard Page, PGO, dan LTO) dijalankan oleh kernel Linux/Android, ART, dan mesin WebView. Pengaturan di atas mengatur kebijakan cache, pembersihan memori, dan diagnostik lapisan aplikasi WBroser.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun TuningSection(title: String, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun TuningToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
