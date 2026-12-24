package com.example.mobilepro.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.mobilepro.data.MobileProRepository
import com.example.mobilepro.domain.BottomToolbarItem
import com.example.mobilepro.domain.MobileProEngine
import com.example.mobilepro.domain.MobileProSettings
import com.example.mobilepro.domain.MobileProUiState
import com.example.mobilepro.domain.MobileProfileMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MobileProViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repo = MobileProRepository(appContext)

    private val _state = MutableStateFlow(
        MobileProUiState(
            settings = repo.loadSettings(),
            siteDesktopOverrides = repo.loadSiteDesktopOverrides(),
            diagnostics = MobileProEngine.readDiagnostics(appContext)
        )
    )
    val state: StateFlow<MobileProUiState> = _state.asStateFlow()

    fun updateSettings(transform: (MobileProSettings) -> MobileProSettings) {
        _state.update { cur ->
            val next = transform(cur.settings)
            repo.saveSettings(next)
            cur.copy(settings = next)
        }
    }

    fun toggleBottomToolbarItem(item: BottomToolbarItem) {
        updateSettings { s ->
            val next = if (item in s.enabledBottomItems) s.enabledBottomItems - item else s.enabledBottomItems + item
            s.copy(enabledBottomItems = next.ifEmpty { setOf(BottomToolbarItem.BACK, BottomToolbarItem.MENU) })
        }
    }

    fun setSiteDesktopMode(host: String, desktop: Boolean) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        _state.update { cur ->
            val next = cur.siteDesktopOverrides.toMutableMap()
            next[clean] = desktop
            repo.saveSiteDesktopOverrides(next)
            cur.copy(
                siteDesktopOverrides = next,
                statusBanner = "$clean diatur ke mode ${if (desktop) "Desktop" else "Seluler"}."
            )
        }
    }

    fun resetSiteDesktopMode(host: String) {
        val clean = host.trim().lowercase()
        _state.update { cur ->
            val next = cur.siteDesktopOverrides.toMutableMap()
            next.remove(clean)
            repo.saveSiteDesktopOverrides(next)
            cur.copy(siteDesktopOverrides = next, statusBanner = "Mode tampilan $clean direset ke bawaan.")
        }
    }

    fun isDesktopForHost(host: String): Boolean =
        _state.value.siteDesktopOverrides[host.trim().lowercase()] ?: _state.value.settings.globalDesktopDefault

    fun switchProfile(profile: MobileProfileMode) {
        updateSettings { it.copy(activeProfile = profile) }
        showBanner("Beralih ke profil ${profile.label}.")
    }

    fun toggleReachabilityShift() {
        _state.update { it.copy(reachabilityShifted = !it.reachabilityShifted) }
    }

    fun refreshDiagnostics() {
        val diag = MobileProEngine.readDiagnostics(appContext, _state.value.diagnostics.dataSavedBytes)
        _state.update { it.copy(diagnostics = diag, statusBanner = "Diagnostik jaringan & baterai diperbarui.") }
    }

    fun buildPortableZip(bookmarkCount: Int, historyCount: Int, bookmarksJson: String): ByteArray =
        MobileProEngine.buildPortableBackupZip(
            settings = _state.value.settings,
            bookmarkCount = bookmarkCount,
            historyCount = historyCount,
            siteOverrides = _state.value.siteDesktopOverrides,
            bookmarksJson = bookmarksJson
        )

    fun showBanner(msg: String?) = _state.update { it.copy(statusBanner = msg) }
}
