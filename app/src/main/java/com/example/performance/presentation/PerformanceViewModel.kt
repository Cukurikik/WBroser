package com.example.performance.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.TabItem
import com.example.performance.data.PerformanceRepository
import com.example.performance.domain.PerformanceEngine
import com.example.performance.domain.PerformanceHealthReport
import com.example.performance.domain.PerformanceSettings
import com.example.performance.domain.SystemResourceSnapshot
import com.example.performance.domain.TabResourceUsage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PerformanceUiState(
    val settings: PerformanceSettings = PerformanceSettings(),
    val snapshot: SystemResourceSnapshot = SystemResourceSnapshot(),
    val tabUsages: List<TabResourceUsage> = emptyList(),
    val healthReport: PerformanceHealthReport = PerformanceHealthReport(100, "A+", "Siap", 8, emptyList())
)

class PerformanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = PerformanceRepository(application)
    private val coldStartTimestampMs = System.currentTimeMillis()
    private var measuredColdStartMs: Long = 0L

    private val _state = MutableStateFlow(PerformanceUiState(settings = repo.loadSettings()))
    val state: StateFlow<PerformanceUiState> = _state.asStateFlow()

    fun markFirstFrameRendered() {
        if (measuredColdStartMs == 0L) {
            measuredColdStartMs = (System.currentTimeMillis() - coldStartTimestampMs).coerceAtLeast(1L)
            refreshMetrics(emptyList(), "", emptySet())
        }
    }

    fun updateSettings(transform: (PerformanceSettings) -> PerformanceSettings) {
        _state.update { cur ->
            val next = transform(cur.settings)
            repo.saveSettings(next)
            cur.copy(
                settings = next,
                healthReport = PerformanceEngine.computeHealthReport(
                    next,
                    cur.snapshot,
                    cur.tabUsages.count { it.isHibernated },
                    cur.tabUsages.size
                )
            )
        }
    }

    fun applyLowSpecPreset() {
        updateSettings { PerformanceSettings.lowSpecPreset() }
    }

    fun refreshMetrics(tabs: List<TabItem>, activeTabId: String, liveTabIds: Set<String>) {
        val snap = PerformanceEngine.captureSystemSnapshot(getApplication(), measuredColdStartMs)
        val usages = PerformanceEngine.calculateTabUsages(tabs, activeTabId, liveTabIds)
        val settings = _state.value.settings
        val report = PerformanceEngine.computeHealthReport(
            settings = settings,
            snapshot = snap,
            hibernatedCount = usages.count { it.isHibernated },
            totalTabCount = usages.size
        )
        _state.update {
            it.copy(snapshot = snap, tabUsages = usages, healthReport = report)
        }
    }

    fun clearDiskCache(): Int {
        return PerformanceEngine.clearDiskCacheSafe(getApplication())
    }
}
