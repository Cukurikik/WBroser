package com.example.render.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.render.data.RenderRepository
import com.example.render.domain.LocalFontAccessRule
import com.example.render.domain.RenderEngine
import com.example.render.domain.RenderEngineSettings
import com.example.render.domain.RenderUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RenderViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = RenderRepository(application)
    private val _state = MutableStateFlow(RenderUiState(settings = repo.loadSettings()))
    val state: StateFlow<RenderUiState> = _state.asStateFlow()

    init {
        refreshDiagnostics()
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    fun updateSettings(transform: (RenderEngineSettings) -> RenderEngineSettings) {
        val updated = transform(_state.value.settings)
        repo.saveSettings(updated)
        _state.update { it.copy(settings = updated) }
        refreshDiagnostics()
    }

    fun setSpecimenText(txt: String) {
        _state.update { it.copy(specimenSampleText = txt) }
    }

    fun updateColorMix(a: String? = null, b: String? = null, ratio: Float? = null) {
        _state.update {
            it.copy(
                colorMixA = a ?: it.colorMixA,
                colorMixB = b ?: it.colorMixB,
                colorMixRatio = (ratio ?: it.colorMixRatio).coerceIn(0f, 1f)
            )
        }
    }

    fun setLocalFontPermission(host: String, allowed: Boolean) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        updateSettings { s ->
            val filtered = s.localFontAccessRules.filterNot { it.host.equals(clean, true) }
            s.copy(localFontAccessRules = filtered + LocalFontAccessRule(clean, allowed))
        }
        showBanner("Izin akses font lokal untuk $clean: ${if (allowed) "Diizinkan" else "Diblokir"}")
    }

    fun refreshDiagnostics() {
        val cur = _state.value
        viewModelScope.launch(Dispatchers.IO) {
            val diag = RenderEngine.collectDiagnostics(
                getApplication(),
                cur.settings,
                cur.diagnostics.activeDomNodes,
                cur.diagnostics.compositedLayers,
                cur.diagnostics.layoutTimeMs,
                cur.diagnostics.paintTimeMs
            )
            _state.update { it.copy(diagnostics = diag) }
        }
    }

    fun ingestPolledMetrics(rawJson: String) {
        val parsed = RenderEngine.parseMetricsJson(rawJson) ?: return
        val cur = _state.value
        val updated = RenderEngine.collectDiagnostics(
            getApplication(), cur.settings, parsed.a, parsed.b, parsed.c, parsed.d
        )
        _state.update { it.copy(diagnostics = updated) }
    }
}
