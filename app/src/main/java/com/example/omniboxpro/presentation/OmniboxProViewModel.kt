package com.example.omniboxpro.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.omniboxpro.data.OmniboxProRepository
import com.example.omniboxpro.domain.DiscoveredOpenSearch
import com.example.omniboxpro.domain.KeybindingEntry
import com.example.omniboxpro.domain.MouseGestureRule
import com.example.omniboxpro.domain.OmniboxEngineProfile
import com.example.omniboxpro.domain.OmniboxProEngine
import com.example.omniboxpro.domain.OmniboxProSettings
import com.example.omniboxpro.domain.OmniboxProUiState
import com.example.omniboxpro.domain.PinnedDomainRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.util.UUID

class OmniboxProViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = OmniboxProRepository(application.applicationContext)

    private val initialEngines = repo.loadEngines()
    private val initialKeybindings = repo.loadKeybindings()
    private val initialDefaultEngineId = initialEngines.firstOrNull { it.isDefault }?.id
        ?: initialEngines.firstOrNull()?.id.orEmpty()

    private val _state = MutableStateFlow(
        OmniboxProUiState(
            settings = repo.loadSettings(),
            engines = initialEngines,
            selectedEngineId = initialDefaultEngineId,
            searchHistory = repo.loadSearchHistory(),
            recentCommandIds = repo.loadRecentCommandIds(),
            pinnedDomains = repo.loadPinnedDomains(),
            mouseGestures = repo.loadGestures(),
            keybindings = initialKeybindings,
            keybindingConflicts = OmniboxProEngine.checkKeybindingConflicts(initialKeybindings)
        )
    )
    val state: StateFlow<OmniboxProUiState> = _state.asStateFlow()

    private val dismissedOpenSearchHosts = mutableSetOf<String>()

    fun updateSettings(transform: (OmniboxProSettings) -> OmniboxProSettings) {
        _state.update { cur ->
            val updated = transform(cur.settings).copy(
                maxSuggestionsLimit = transform(cur.settings).maxSuggestionsLimit.coerceIn(3, 15)
            )
            repo.saveSettings(updated)
            cur.copy(settings = updated)
        }
    }

    fun selectActiveEngine(engineId: String) {
        _state.update { cur ->
            if (cur.engines.any { it.id == engineId }) {
                cur.copy(selectedEngineId = engineId)
            } else cur
        }
    }

    fun setDefaultEngine(engineId: String) {
        _state.update { cur ->
            val updated = cur.engines.map { it.copy(isDefault = it.id == engineId) }
            repo.saveEngines(updated)
            cur.copy(
                engines = updated,
                selectedEngineId = engineId,
                statusBanner = "Mesin pencari default diperbarui."
            )
        }
    }

    fun addOrUpdateEngine(profile: OmniboxEngineProfile) {
        _state.update { cur ->
            val normalizedBang = if (profile.bangKeyword.startsWith("!")) {
                profile.bangKeyword.trim()
            } else if (profile.bangKeyword.isNotBlank()) {
                "!${profile.bangKeyword.trim()}"
            } else {
                "!k"
            }
            val cleaned = profile.copy(
                id = profile.id.ifBlank { UUID.randomUUID().toString() },
                name = profile.name.trim().ifBlank { "Mesin Kustom" },
                bangKeyword = normalizedBang,
                urlTemplate = profile.urlTemplate.trim(),
                iconBadge = profile.iconBadge.trim().take(2).uppercase().ifBlank { "K" }
            )
            val exists = cur.engines.any { it.id == cleaned.id }
            val nextRaw = if (exists) {
                cur.engines.map { if (it.id == cleaned.id) cleaned else it }
            } else {
                cur.engines + cleaned
            }
            val next = if (cleaned.isDefault) {
                nextRaw.map { it.copy(isDefault = it.id == cleaned.id) }
            } else {
                nextRaw
            }
            repo.saveEngines(next)
            cur.copy(
                engines = next,
                selectedEngineId = if (cleaned.isDefault || cur.selectedEngineId.isBlank()) cleaned.id else cur.selectedEngineId,
                statusBanner = "Mesin pencari '${cleaned.name}' disimpan."
            )
        }
    }

    fun deleteEngine(engineId: String) {
        _state.update { cur ->
            if (cur.engines.size <= 1) {
                return@update cur.copy(statusBanner = "Minimal satu mesin pencari harus aktif.")
            }
            val remaining = cur.engines.filterNot { it.id == engineId }
            val fixed = if (remaining.none { it.isDefault }) {
                remaining.mapIndexed { idx, e -> e.copy(isDefault = idx == 0) }
            } else {
                remaining
            }
            val nextSelected = if (cur.selectedEngineId == engineId) {
                fixed.firstOrNull { it.isDefault }?.id ?: fixed.first().id
            } else {
                cur.selectedEngineId
            }
            repo.saveEngines(fixed)
            cur.copy(
                engines = fixed,
                selectedEngineId = nextSelected,
                statusBanner = "Mesin pencari dihapus."
            )
        }
    }

    fun onOpenSearchProbeResult(rawJson: String) {
        val cleaned = rawJson.trim().removeSurrounding("\"").replace("\\\"", "\"")
        if (cleaned.isBlank() || cleaned == "null") return
        val parsed = runCatching {
            val o = JSONObject(cleaned)
            val host = o.optString("host").trim()
            val title = o.optString("title").trim().ifBlank { host }
            val urlTemplate = o.optString("urlTemplate").trim()
            if (host.isBlank() || !urlTemplate.contains("%s")) return@runCatching null
            DiscoveredOpenSearch(host = host, title = title, urlTemplate = urlTemplate)
        }.getOrNull() ?: return

        if (dismissedOpenSearchHosts.contains(parsed.host.lowercase())) return
        val alreadyExists = _state.value.engines.any {
            it.urlTemplate.contains(parsed.host, ignoreCase = true)
        }
        if (alreadyExists) return
        _state.update { it.copy(discoveredOpenSearch = parsed) }
    }

    fun acceptDiscoveredOpenSearch() {
        val disc = _state.value.discoveredOpenSearch ?: return
        val slug = disc.host.removePrefix("www.").substringBefore('.').take(3).lowercase().ifBlank { "web" }
        val badge = slug.take(2).uppercase()
        addOrUpdateEngine(
            OmniboxEngineProfile(
                name = disc.title,
                bangKeyword = "!$slug",
                urlTemplate = disc.urlTemplate,
                iconBadge = badge,
                discoveredFromOpenSearch = true
            )
        )
        dismissedOpenSearchHosts.add(disc.host.lowercase())
        _state.update { it.copy(discoveredOpenSearch = null, statusBanner = "Mesin pencari '${disc.title}' ditambahkan.") }
    }

    fun dismissDiscoveredOpenSearch() {
        _state.value.discoveredOpenSearch?.let { dismissedOpenSearchHosts.add(it.host.lowercase()) }
        _state.update { it.copy(discoveredOpenSearch = null) }
    }

    fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) return
        if (trimmed.startsWith(">") || trimmed.startsWith("%") || trimmed.startsWith("*")) return
        _state.update { cur ->
            val updated = (listOf(trimmed) + cur.searchHistory.filterNot { it.equals(trimmed, true) }).take(40)
            repo.saveSearchHistory(updated)
            cur.copy(searchHistory = updated)
        }
    }

    fun removeSearchHistoryItem(query: String) {
        _state.update { cur ->
            val updated = cur.searchHistory.filterNot { it.equals(query, true) }
            repo.saveSearchHistory(updated)
            cur.copy(searchHistory = updated)
        }
    }

    fun clearSearchHistory() {
        repo.saveSearchHistory(emptyList())
        _state.update { it.copy(searchHistory = emptyList(), statusBanner = "Riwayat pencarian dibersihkan.") }
    }

    fun recordRecentCommand(commandId: String) {
        if (commandId.isBlank()) return
        _state.update { cur ->
            val updated = (listOf(commandId) + cur.recentCommandIds.filterNot { it == commandId }).take(5)
            repo.saveRecentCommandIds(updated)
            cur.copy(recentCommandIds = updated)
        }
    }

    fun addPinnedDomain(triggerPrefix: String, title: String, url: String) {
        val pfx = triggerPrefix.trim().take(2).lowercase()
        val cleanUrl = url.trim().let {
            if (it.startsWith("http://", true) || it.startsWith("https://", true)) it else "https://$it"
        }
        if (pfx.isBlank() || cleanUrl.isBlank()) return
        val rule = PinnedDomainRule(
            triggerPrefix = pfx,
            title = title.trim().ifBlank { OmniboxProEngine.extractDomainOnly(cleanUrl) },
            url = cleanUrl
        )
        _state.update { cur ->
            val updated = cur.pinnedDomains.filterNot { it.triggerPrefix.equals(pfx, true) } + rule
            repo.savePinnedDomains(updated)
            cur.copy(pinnedDomains = updated, statusBanner = "Pintasan domain '$pfx' disematkan.")
        }
    }

    fun removePinnedDomain(id: String) {
        _state.update { cur ->
            val updated = cur.pinnedDomains.filterNot { it.id == id }
            repo.savePinnedDomains(updated)
            cur.copy(pinnedDomains = updated)
        }
    }

    fun addOrUpdateGesture(pattern: String, label: String, actionId: String) {
        val cleanPat = pattern.trim().uppercase().filter { it in "LRUD" }
        if (cleanPat.isBlank()) return
        val entry = MouseGestureRule(
            id = "g_${cleanPat}_${UUID.randomUUID().toString().take(4)}",
            pattern = cleanPat,
            label = label.trim().ifBlank { actionId },
            actionId = actionId
        )
        _state.update { cur ->
            val updated = cur.mouseGestures.filterNot { it.pattern.equals(cleanPat, true) } + entry
            repo.saveKeybindingsAndGestures(cur.keybindings, updated)
            cur.copy(mouseGestures = updated, statusBanner = "Gestur '$cleanPat' disimpan.")
        }
    }

    fun deleteGesture(id: String) {
        _state.update { cur ->
            val updated = cur.mouseGestures.filterNot { it.id == id }
            repo.saveKeybindingsAndGestures(cur.keybindings, updated)
            cur.copy(mouseGestures = updated)
        }
    }

    fun updateKeybinding(id: String, newShortcut: String) {
        _state.update { cur ->
            val updated = cur.keybindings.map {
                if (it.id == id) it.copy(shortcut = newShortcut.trim()) else it
            }
            val conflicts = OmniboxProEngine.checkKeybindingConflicts(updated)
            repo.saveKeybindingsAndGestures(updated, cur.mouseGestures)
            cur.copy(
                keybindings = updated,
                keybindingConflicts = conflicts,
                statusBanner = if (conflicts.isEmpty()) "Pintasan diperbarui." else "Ditemukan konflik pintasan."
            )
        }
    }

    fun resetKeybindingsAndGestures() {
        val kbs = OmniboxProEngine.DEFAULT_KEYBINDINGS
        val gs = OmniboxProEngine.DEFAULT_GESTURES
        repo.saveKeybindingsAndGestures(kbs, gs)
        _state.update {
            it.copy(
                keybindings = kbs,
                mouseGestures = gs,
                keybindingConflicts = OmniboxProEngine.checkKeybindingConflicts(kbs),
                statusBanner = "Pintasan dan gestur dikembalikan ke bawaan."
            )
        }
    }

    fun toggleQuickBookmarkFloat(open: Boolean) {
        _state.update { it.copy(quickBookmarkFloatOpen = open) }
    }

    fun setSeparateSearchQuery(q: String) {
        _state.update { it.copy(separateSearchQuery = q) }
    }

    fun updatePageIndicators(
        blockedPopups: Int = _state.value.blockedPopupCountOnPage,
        cameraMicActive: Boolean = _state.value.activeCameraMicIndicator,
        pwaInstallable: Boolean = _state.value.pwaInstallableOnPage,
        mixedContentBlocked: Boolean = _state.value.mixedContentBlockedOnPage
    ) {
        _state.update {
            it.copy(
                blockedPopupCountOnPage = blockedPopups,
                activeCameraMicIndicator = cameraMicActive,
                pwaInstallableOnPage = pwaInstallable,
                mixedContentBlockedOnPage = mixedContentBlocked
            )
        }
    }

    fun exportEnginesJson(): String = OmniboxProEngine.exportEnginesToJson(_state.value.engines)

    fun importEnginesJson(raw: String) {
        val imported = OmniboxProEngine.importEnginesFromJson(raw)
        if (imported.isEmpty()) {
            showBanner("Format berkas mesin pencari tidak valid.")
            return
        }
        val fixed = if (imported.none { it.isDefault }) {
            imported.mapIndexed { idx, e -> e.copy(isDefault = idx == 0) }
        } else imported
        repo.saveEngines(fixed)
        _state.update {
            it.copy(
                engines = fixed,
                selectedEngineId = fixed.firstOrNull { e -> e.isDefault }?.id ?: fixed.first().id,
                statusBanner = "${fixed.size} mesin pencari berhasil diimpor."
            )
        }
    }

    fun exportKeybindingsJson(): String = OmniboxProEngine.exportKeybindingsAndGesturesJson(
        _state.value.keybindings,
        _state.value.mouseGestures
    )

    fun importKeybindingsJson(raw: String) {
        val parsed = OmniboxProEngine.importKeybindingsAndGesturesJson(raw)
        if (parsed == null) {
            showBanner("Format berkas pintasan dan gestur tidak valid.")
            return
        }
        val (kbs, gs) = parsed
        val finalKbs = kbs.ifEmpty { OmniboxProEngine.DEFAULT_KEYBINDINGS }
        val finalGs = gs.ifEmpty { OmniboxProEngine.DEFAULT_GESTURES }
        repo.saveKeybindingsAndGestures(finalKbs, finalGs)
        _state.update {
            it.copy(
                keybindings = finalKbs,
                mouseGestures = finalGs,
                keybindingConflicts = OmniboxProEngine.checkKeybindingConflicts(finalKbs),
                statusBanner = "Pintasan dan gestur berhasil diimpor."
            )
        }
    }

    fun showBanner(message: String?) {
        _state.update { it.copy(statusBanner = message) }
    }
}
