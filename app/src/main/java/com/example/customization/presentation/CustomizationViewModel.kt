package com.example.customization.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.customization.data.CustomizationRepository
import com.example.customization.domain.CustomizationEngine
import com.example.customization.domain.CustomizationSettings
import com.example.customization.domain.LayoutPreset
import com.example.customization.domain.ThemeGalleryItem
import com.example.customization.domain.WebPanelItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CustomizationUiState(
    val settings: CustomizationSettings = CustomizationSettings(),
    val dynamicSiteColorHex: Long? = null,
    val scrollPercent: Int = 0,
    val activeWebPanel: WebPanelItem? = null,
    val isWebPanelOpen: Boolean = false,
    val notice: String? = null
)

class CustomizationViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = CustomizationRepository(application)
    private val _state = MutableStateFlow(CustomizationUiState(settings = repo.load()))
    val state: StateFlow<CustomizationUiState> = _state.asStateFlow()

    fun updateSettings(transform: (CustomizationSettings) -> CustomizationSettings) {
        _state.update { cur ->
            val next = transform(cur.settings)
            repo.save(next)
            cur.copy(settings = next)
        }
    }

    fun applyPreset(preset: LayoutPreset) {
        updateSettings { CustomizationEngine.applyPreset(it, preset) }
        showNotice("Preset tata letak \"${preset.label}\" diterapkan")
    }

    fun applyGalleryTheme(item: ThemeGalleryItem) {
        updateSettings { CustomizationEngine.applyGalleryTheme(it, item) }
        showNotice("Tema \"${item.name}\" diterapkan")
    }

    fun toggleDarkModeExclusion(host: String) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        updateSettings { s ->
            val next = if (clean in s.darkModeExcludedHosts) {
                s.darkModeExcludedHosts - clean
            } else {
                s.darkModeExcludedHosts + clean
            }
            s.copy(darkModeExcludedHosts = next)
        }
    }

    fun toggleZenFocusMode() {
        updateSettings { it.copy(zenFocusMode = !it.zenFocusMode) }
        showNotice(if (_state.value.settings.zenFocusMode) "Mode Zen aktif — layar penuh bersih" else "Mode Zen dimatikan")
    }

    fun setDynamicSiteColor(colorHex: Long?) {
        _state.update { it.copy(dynamicSiteColorHex = colorHex) }
    }

    fun setScrollPercent(percent: Int) {
        _state.update { it.copy(scrollPercent = percent.coerceIn(0, 100)) }
    }

    // ---- Web Panels Sidebar (317–319) ----

    fun toggleWebPanelSidebar(open: Boolean? = null) {
        _state.update { cur ->
            val next = open ?: !cur.isWebPanelOpen
            val panel = cur.activeWebPanel ?: cur.settings.webPanels.firstOrNull()
            cur.copy(isWebPanelOpen = next, activeWebPanel = panel)
        }
    }

    fun selectWebPanel(panel: WebPanelItem) {
        _state.update { it.copy(activeWebPanel = panel, isWebPanelOpen = true) }
    }

    fun addWebPanel(name: String, url: String) {
        val normalizedUrl = when {
            url.startsWith("http://") || url.startsWith("https://") -> url.trim()
            else -> "https://${url.trim()}"
        }
        val cleanName = name.trim().ifBlank { normalizedUrl.substringAfter("://").substringBefore("/") }
        val badge = cleanName.take(2).uppercase()
        val item = WebPanelItem(name = cleanName, url = normalizedUrl, badge = badge)
        updateSettings { s -> s.copy(webPanels = s.webPanels + item) }
        showNotice("Panel web \"$cleanName\" ditambahkan")
    }

    fun removeWebPanel(id: String) {
        updateSettings { s -> s.copy(webPanels = s.webPanels.filterNot { it.id == id }) }
    }

    fun exportConfigJson(): String = repo.exportJson(_state.value.settings)

    fun importConfigJson(raw: String): Boolean {
        val parsed = repo.importJson(raw) ?: return false
        _state.update { it.copy(settings = parsed) }
        showNotice("Konfigurasi tema berhasil diimpor")
        return true
    }

    fun resetToDefault() {
        val def = repo.reset()
        _state.update { it.copy(settings = def) }
        showNotice("Tampilan dikembalikan ke setelan awal")
    }

    fun showNotice(msg: String) {
        _state.update { it.copy(notice = msg) }
    }

    fun consumeNotice() {
        _state.update { it.copy(notice = null) }
    }
}
