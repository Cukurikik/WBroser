package com.example.a11ypro.presentation

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.accessibility.AccessibilityManager
import androidx.lifecycle.AndroidViewModel
import com.example.a11ypro.data.A11yProRepository
import com.example.a11ypro.domain.A11yProEngine
import com.example.a11ypro.domain.A11yProSettings
import com.example.a11ypro.domain.A11yProUiState
import com.example.a11ypro.domain.A11yTranscriptCue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class A11yProViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repo = A11yProRepository(appContext)
    private var toneGen: ToneGenerator? = null

    private val _state = MutableStateFlow(
        A11yProUiState(
            settings = repo.loadSettings(),
            siteFontMultipliers = repo.loadSiteMultipliers(),
            transcriptCues = emptyList()
        )
    )
    val state: StateFlow<A11yProUiState> = _state.asStateFlow()

    fun updateSettings(transform: (A11yProSettings) -> A11yProSettings) {
        _state.update { cur ->
            val next = transform(cur.settings)
            repo.saveSettings(next)
            cur.copy(settings = next)
        }
    }

    fun setSiteFontMultiplier(host: String, percent: Int) {
        val clean = host.trim().lowercase()
        if (clean.isBlank()) return
        _state.update { cur ->
            val next = cur.siteFontMultipliers.toMutableMap()
            if (percent == 100) next.remove(clean) else next[clean] = percent.coerceIn(60, 250)
            repo.saveSiteMultipliers(next)
            cur.copy(siteFontMultipliers = next, statusBanner = "Ukuran huruf $clean diatur ke ${percent}%")
        }
    }

    fun getSiteFontScale(host: String): Int =
        _state.value.siteFontMultipliers[host.trim().lowercase()] ?: 100

    fun ingestHeadings(rawJson: String) {
        val list = A11yProEngine.parseHeadings(rawJson)
        _state.update { it.copy(headings = list, statusBanner = "Ditemukan ${list.size} tajuk halaman.") }
    }

    fun ingestLandmarks(rawJson: String) {
        val list = A11yProEngine.parseLandmarks(rawJson)
        _state.update { it.copy(landmarks = list, statusBanner = "Ditemukan ${list.size} landmark halaman.") }
    }

    fun ingestAudit(rawJson: String) {
        val report = A11yProEngine.parseAuditReport(rawJson)
        _state.update { it.copy(auditReport = report, statusBanner = "Audit aksesibilitas selesai (${report.issues.size} temuan).") }
    }

    fun setReadingGuideFraction(y: Float) {
        _state.update { it.copy(readingGuideFractionY = y.coerceIn(0.08f, 0.92f)) }
    }

    fun setTranscriptSearch(q: String) {
        _state.update { it.copy(transcriptSearch = q) }
    }

    fun addTranscriptCue(timeSec: Int, text: String) {
        if (text.isBlank()) return
        _state.update { cur ->
            cur.copy(transcriptCues = (cur.transcriptCues + A11yTranscriptCue(timeSec.coerceAtLeast(0), text.trim())).sortedBy { it.timeSec })
        }
    }

    fun clearTranscript() = _state.update { it.copy(transcriptCues = emptyList()) }

    fun exportTranscriptTxt(): String = A11yProEngine.exportTranscriptTxt(_state.value.transcriptCues)

    fun exportProfileJson(): String = A11yProEngine.settingsToJson(_state.value.settings)

    fun importProfileJson(raw: String) {
        val updated = A11yProEngine.settingsFromJson(raw, _state.value.settings)
        repo.saveSettings(updated)
        _state.update { it.copy(settings = updated, statusBanner = "Profil aksesibilitas berhasil diimpor.") }
    }

    fun runDiagnostics() {
        val am = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val talkBack = am?.isEnabled == true
        val res = A11yProEngine.runDiagnostics(_state.value.settings, talkBack)
        _state.update { it.copy(diagnosticsSummary = res, statusBanner = "Diagnostik aksesibilitas diperbarui.") }
    }

    fun playAudioCue(type: String) {
        val s = _state.value.settings
        val allowed = when (type) {
            "load" -> s.audioCuePageLoad
            "nav" -> s.audioCueNavigation
            "tab" -> s.audioCueTabSwitch
            "wrap" -> s.audioCueFindWrap
            else -> false
        }
        if (!allowed) return
        runCatching {
            val tg = toneGen ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 35).also { toneGen = it }
            val tone = when (type) {
                "load" -> ToneGenerator.TONE_PROP_ACK
                "nav" -> ToneGenerator.TONE_PROP_BEEP
                "tab" -> ToneGenerator.TONE_PROP_BEEP2
                else -> ToneGenerator.TONE_SUP_PIP
            }
            tg.startTone(tone, 90)
        }
    }

    fun showBanner(msg: String?) = _state.update { it.copy(statusBanner = msg) }

    override fun onCleared() {
        runCatching { toneGen?.release() }
        toneGen = null
        super.onCleared()
    }
}
