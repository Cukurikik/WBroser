package com.example.webstd.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.webstd.data.WebStandardsRepository
import com.example.webstd.domain.CspViolationReport
import com.example.webstd.domain.WebStandardsEngine
import com.example.webstd.domain.WebStandardsSettings
import com.example.webstd.domain.WebStandardsUiState
import com.example.webstd.domain.WebStdCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray

class WebStandardsViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = WebStandardsRepository(application)
    private val _state = MutableStateFlow(WebStandardsUiState(settings = repo.loadSettings()))
    val state: StateFlow<WebStandardsUiState> = _state.asStateFlow()

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    fun updateSettings(transform: (WebStandardsSettings) -> WebStandardsSettings) {
        val updated = transform(_state.value.settings)
        repo.saveSettings(updated)
        _state.update { it.copy(settings = updated) }
    }

    fun selectCategoryFilter(cat: WebStdCategory?) {
        _state.update { it.copy(selectedCategoryFilter = cat) }
    }

    fun ingestProbeResults(rawJson: String) {
        val items = WebStandardsEngine.parseProbeJson(rawJson)
        val supportedCount = items.count { it.supported }
        val pct = if (items.isNotEmpty()) (supportedCount * 100) / items.size else 0
        _state.update {
            it.copy(
                probeResults = items,
                complianceScorePct = pct,
                lastProbeTimestampMs = System.currentTimeMillis()
            )
        }
        showBanner("Uji Standar Web selesai: $supportedCount/${items.size} API didukung ($pct%)")
    }

    fun ingestBenchmarkResult(raw: String) {
        val clean = WebStandardsEngine.parseMicroBenchmarkResult(raw)
        _state.update { it.copy(jsBenchmarkSummary = clean) }
        showBanner("Benchmark JavaScript selesai")
    }

    fun ingestCspViolations(rawJson: String, host: String) {
        runCatching {
            val clean = rawJson.trim().removeSurrounding("\"").replace("\\\"", "\"")
            val arr = JSONArray(clean)
            val parsed = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                CspViolationReport(
                    blockedUri = o.optString("blockedUri"),
                    violatedDirective = o.optString("directive"),
                    sourceHost = host,
                    timestampMs = o.optLong("ts", System.currentTimeMillis())
                )
            }
            _state.update { it.copy(cspViolations = parsed) }
        }
    }
}
