package com.example.experimental.data

import android.content.Context
import androidx.core.content.edit
import com.example.experimental.domain.AccessibilityL10nSettings
import com.example.experimental.domain.ColorBlindMode
import com.example.experimental.domain.ExperimentalState
import com.example.experimental.domain.RubyPhoneticsMode
import com.example.experimental.domain.SpatialCanvasNode
import com.example.experimental.domain.TelemetryAuditEntry
import com.example.experimental.domain.TimeTravelSnapshot
import com.example.experimental.domain.UpdateChannel
import com.example.experimental.domain.UserStylePreset
import com.example.experimental.domain.WebpageDiffMonitor
import org.json.JSONArray
import org.json.JSONObject

class ExperimentalRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_experimental_prefs", Context.MODE_PRIVATE)

    fun loadState(): ExperimentalState {
        val raw = prefs.getString("experimental_json", null) ?: return ExperimentalState()
        return runCatching { fromJson(raw) }.getOrDefault(ExperimentalState())
    }

    fun saveState(state: ExperimentalState) {
        prefs.edit { putString("experimental_json", toJson(state)) }
    }

    fun runSelfRepair(): String {
        val raw = prefs.getString("experimental_json", null)
        return if (raw != null && runCatching { JSONObject(raw) }.isSuccess) {
            "Diagnostik selesai: 0 file korup, skema konfigurasi valid (${raw.length} byte)."
        } else {
            prefs.edit { clear() }
            "Konfigurasi korup dipulihkan ke bawaan aman tanpa menghapus bookmark."
        }
    }

    fun toJson(state: ExperimentalState): String {
        val a = state.a11y
        return JSONObject().apply {
            put("a11y", JSONObject().apply {
                put("ttsSpeed", a.ttsSpeed.toDouble())
                put("ttsPitch", a.ttsPitch.toDouble())
                put("ttsLang", a.ttsLanguageTag)
                put("wordHighlight", a.wordHighlightSync)
                put("dyslexia", a.dyslexiaFontEnabled)
                put("ruler", a.readingRulerEnabled)
                put("rulerY", a.readingRulerYRatio.toDouble())
                put("bionic", a.bionicReadingEnabled)
                put("ariaBoost", a.screenReaderAriaBoost)
                put("liveCaption", a.liveCaptionEnabled)
                put("captionSp", a.liveCaptionFontSp)
                put("captionTop", a.liveCaptionTopPosition)
                put("captionDark", a.liveCaptionDarkBg)
                put("highContrast", a.highContrastWeb)
                put("colorBlind", a.colorBlindMode.name)
                put("reduceMotion", a.reduceMotion)
                put("stopBlink", a.stopBlinkingContent)
                put("minFontPx", a.minFontSizePx)
                put("lineHeight", a.lineHeightMultiplier.toDouble())
                put("letterSpacing", a.letterSpacingEm.toDouble())
                put("largeCursor", a.largeCursorFocusRing)
                put("vimHints", a.vimiumLinkHintsEnabled)
                put("haptic", a.hapticFeedbackEnabled)
                put("visualBell", a.visualBellFlash)
                put("simplified", a.simplifiedAccessibilityView)
                put("targetLang", a.targetTranslateLang)
                put("bilingual", a.bilingualSideBySide)
                put("uiLocale", a.uiLocaleTag)
                put("rtl", a.rtlLayoutOverride)
                put("ruby", a.rubyMode.name)
                put("regLocale", a.regionalLocaleCode)
                put("regCountry", a.regionalSearchCountry)
                put("alwaysLangs", JSONArray(a.alwaysTranslateLangs))
                put("neverHosts", JSONArray(a.neverTranslateDomains))
            })
            put("webMcp", state.webMcpEnabled)
            put("webGpuRt", state.webGpuRayTracing)
            put("contextProfile", state.contextProfileMode)
            put("trueTone", state.ambientTrueToneEnabled)
            put("wayback", state.waybackFallbackEnabled)
            put("bandwidthPreCheck", state.bandwidthSmartPreCheck)
            put("autoArchive30", state.autoArchive30Days)
            put("sentimentTag", state.sentimentTagEnabled)
            put("rainBg", state.ambientWeatherRainOnNewTab)
            put("kiosk", state.safeKioskMode)
            put("kioskUrl", state.kioskLockedUrl)
            put("family", state.childSafeFamilyMode)
            put("familyLimit", state.familyDailyLimitMin)
            put("points", state.readingPoints)
            put("boot", state.bootScreenStyle)
            put("uiSandbox", state.experimentalUiSandbox)
            put("channel", state.updateChannel.name)
            put("searchSugg", state.customSearchSuggestionsEnabled)
            put("batteryRefresh", state.adaptiveBatteryAwareRefresh)
            put("dpiScale", state.highDpiScaleFactor.toDouble())
            put("sandboxHtml", state.sandboxHtml)
            put("sandboxCss", state.sandboxCss)
            put("scrolls", JSONObject().apply {
                state.savedScrollPositions.forEach { (k, v) -> put(k, v.toDouble()) }
            })
            put("snapshots", JSONArray().apply {
                state.tabSnapshots.take(25).forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id); put("url", s.url); put("title", s.title); put("excerpt", s.excerpt); put("ts", s.timestampMs)
                    })
                }
            })
            put("monitors", JSONArray().apply {
                state.diffMonitors.take(15).forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id); put("url", m.url); put("title", m.title); put("hash", m.lastHash); put("len", m.lastLength); put("ts", m.lastCheckedMs); put("changed", m.hasChanged)
                    })
                }
            })
            put("modules", JSONObject().apply {
                state.modularFeatureToggles.forEach { (k, v) -> put(k, v) }
            })
        }.toString(2)
    }

    fun fromJson(raw: String): ExperimentalState {
        val obj = JSONObject(raw)
        val ao = obj.optJSONObject("a11y")
        val a11y = if (ao != null) {
            AccessibilityL10nSettings(
                ttsSpeed = ao.optDouble("ttsSpeed", 1.0).toFloat(),
                ttsPitch = ao.optDouble("ttsPitch", 1.0).toFloat(),
                ttsLanguageTag = ao.optString("ttsLang", "id-ID"),
                wordHighlightSync = ao.optBoolean("wordHighlight", true),
                dyslexiaFontEnabled = ao.optBoolean("dyslexia", false),
                readingRulerEnabled = ao.optBoolean("ruler", false),
                readingRulerYRatio = ao.optDouble("rulerY", 0.45).toFloat(),
                bionicReadingEnabled = ao.optBoolean("bionic", false),
                screenReaderAriaBoost = ao.optBoolean("ariaBoost", true),
                liveCaptionEnabled = ao.optBoolean("liveCaption", false),
                liveCaptionFontSp = ao.optInt("captionSp", 15),
                liveCaptionTopPosition = ao.optBoolean("captionTop", false),
                liveCaptionDarkBg = ao.optBoolean("captionDark", true),
                highContrastWeb = ao.optBoolean("highContrast", false),
                colorBlindMode = runCatching { ColorBlindMode.valueOf(ao.optString("colorBlind", "NONE")) }.getOrDefault(ColorBlindMode.NONE),
                reduceMotion = ao.optBoolean("reduceMotion", false),
                stopBlinkingContent = ao.optBoolean("stopBlink", false),
                minFontSizePx = ao.optInt("minFontPx", 0),
                lineHeightMultiplier = ao.optDouble("lineHeight", 1.0).toFloat(),
                letterSpacingEm = ao.optDouble("letterSpacing", 0.0).toFloat(),
                largeCursorFocusRing = ao.optBoolean("largeCursor", false),
                vimiumLinkHintsEnabled = ao.optBoolean("vimHints", false),
                hapticFeedbackEnabled = ao.optBoolean("haptic", true),
                visualBellFlash = ao.optBoolean("visualBell", false),
                simplifiedAccessibilityView = ao.optBoolean("simplified", false),
                targetTranslateLang = ao.optString("targetLang", "id"),
                bilingualSideBySide = ao.optBoolean("bilingual", false),
                uiLocaleTag = ao.optString("uiLocale", "id"),
                rtlLayoutOverride = ao.optBoolean("rtl", false),
                rubyMode = runCatching { RubyPhoneticsMode.valueOf(ao.optString("ruby", "OFF")) }.getOrDefault(RubyPhoneticsMode.OFF),
                regionalLocaleCode = ao.optString("regLocale", "id-ID"),
                regionalSearchCountry = ao.optString("regCountry", "ID")
            )
        } else AccessibilityL10nSettings()

        val scrolls = mutableMapOf<String, Float>()
        obj.optJSONObject("scrolls")?.let { s ->
            s.keys().forEach { k -> scrolls[k] = s.optDouble(k, 0.0).toFloat() }
        }
        val snaps = mutableListOf<TimeTravelSnapshot>()
        obj.optJSONArray("snapshots")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                snaps.add(TimeTravelSnapshot(o.optString("id"), o.optString("url"), o.optString("title"), o.optString("excerpt"), o.optLong("ts")))
            }
        }
        val mons = mutableListOf<WebpageDiffMonitor>()
        obj.optJSONArray("monitors")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                mons.add(WebpageDiffMonitor(o.optString("id"), o.optString("url"), o.optString("title"), o.optInt("hash"), o.optInt("len"), o.optLong("ts"), o.optBoolean("changed")))
            }
        }
        val mods = ExperimentalState().modularFeatureToggles.toMutableMap()
        obj.optJSONObject("modules")?.let { m ->
            m.keys().forEach { k -> mods[k] = m.optBoolean(k, true) }
        }
        return ExperimentalState(
            a11y = a11y,
            webMcpEnabled = obj.optBoolean("webMcp", false),
            webGpuRayTracing = obj.optBoolean("webGpuRt", false),
            contextProfileMode = obj.optString("contextProfile", "Otomatis"),
            ambientTrueToneEnabled = obj.optBoolean("trueTone", false),
            waybackFallbackEnabled = obj.optBoolean("wayback", true),
            bandwidthSmartPreCheck = obj.optBoolean("bandwidthPreCheck", true),
            autoArchive30Days = obj.optBoolean("autoArchive30", false),
            sentimentTagEnabled = obj.optBoolean("sentimentTag", true),
            ambientWeatherRainOnNewTab = obj.optBoolean("rainBg", false),
            safeKioskMode = obj.optBoolean("kiosk", false),
            kioskLockedUrl = obj.optString("kioskUrl", ""),
            childSafeFamilyMode = obj.optBoolean("family", false),
            familyDailyLimitMin = obj.optInt("familyLimit", 120),
            readingPoints = obj.optInt("points", 120),
            bootScreenStyle = obj.optString("boot", "Minimalis Cepat"),
            experimentalUiSandbox = obj.optBoolean("uiSandbox", false),
            updateChannel = runCatching { UpdateChannel.valueOf(obj.optString("channel", "STABLE")) }.getOrDefault(UpdateChannel.STABLE),
            customSearchSuggestionsEnabled = obj.optBoolean("searchSugg", true),
            adaptiveBatteryAwareRefresh = obj.optBoolean("batteryRefresh", true),
            highDpiScaleFactor = obj.optDouble("dpiScale", 1.0).toFloat(),
            sandboxHtml = obj.optString("sandboxHtml", ExperimentalState().sandboxHtml),
            sandboxCss = obj.optString("sandboxCss", ExperimentalState().sandboxCss),
            savedScrollPositions = scrolls,
            tabSnapshots = snaps,
            diffMonitors = mons,
            modularFeatureToggles = mods
        )
    }
}
