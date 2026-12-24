package com.example.render.data

import android.content.Context
import com.example.render.domain.ColorGamutMode
import com.example.render.domain.ImageScalingQuality
import com.example.render.domain.LocalFontAccessRule
import com.example.render.domain.PrintOrientation
import com.example.render.domain.PrintPaperSize
import com.example.render.domain.RenderEngineSettings
import com.example.render.domain.SubpixelAaMode
import com.example.render.domain.WritingModeOverride
import org.json.JSONArray
import org.json.JSONObject

class RenderRepository(context: Context) {

    private val prefs = context.getSharedPreferences("wbroser_render_v1", Context.MODE_PRIVATE)

    fun loadSettings(): RenderEngineSettings {
        val raw = prefs.getString("settings_json", null) ?: return RenderEngineSettings()
        return runCatching {
            val o = JSONObject(raw)
            val def = RenderEngineSettings()
            val rules = mutableListOf<LocalFontAccessRule>()
            o.optJSONArray("fontRules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val r = arr.getJSONObject(i)
                    rules.add(LocalFontAccessRule(r.optString("host"), r.optBoolean("allow", false)))
                }
            }
            def.copy(
                subpixelPositioning = o.optBoolean("subpx", def.subpixelPositioning),
                harfBuzzShaping = o.optBoolean("harf", def.harfBuzzShaping),
                fontKerning = o.optBoolean("kern", def.fontKerning),
                variableFontWght = o.optInt("wght", def.variableFontWght).coerceIn(100, 900),
                variableFontWdth = o.optInt("wdth", def.variableFontWdth).coerceIn(75, 125),
                variableFontSlnt = o.optInt("slnt", def.variableFontSlnt).coerceIn(-15, 15),
                opticalSizing = o.optBoolean("opsz", def.opticalSizing),
                openTypeTabularNums = o.optBoolean("tnum", def.openTypeTabularNums),
                openTypeSmallCaps = o.optBoolean("smcp", def.openTypeSmallCaps),
                openTypeLigatures = o.optBoolean("lig", def.openTypeLigatures),
                subpixelAaMode = runCatching { SubpixelAaMode.valueOf(o.optString("aa")) }.getOrDefault(def.subpixelAaMode),
                gammaCorrectBlending = o.optBoolean("gamma", def.gammaCorrectBlending),
                autoHyphenation = o.optBoolean("hyph", def.autoHyphenation),
                proportionalJustify = o.optBoolean("just", def.proportionalJustify),
                bidiStrictIsolation = o.optBoolean("bidi", def.bidiStrictIsolation),
                writingModeOverride = runCatching { WritingModeOverride.valueOf(o.optString("wm")) }.getOrDefault(def.writingModeOverride),
                hangingPunctuation = o.optBoolean("hang", def.hangingPunctuation),
                dropCapInitialLetter = o.optBoolean("dropcap", def.dropCapInitialLetter),
                colrV1EmojiSupport = o.optBoolean("colr", def.colrV1EmojiSupport),
                textDecorationSkipInk = o.optBoolean("skipInk", def.textDecorationSkipInk),
                cjkLineBreakStrict = o.optBoolean("cjk", def.cjkLineBreakStrict),
                orphanWidowControl = o.optBoolean("orphan", def.orphanWidowControl),
                localFontAccessRules = rules,
                subgridDebugOverlay = o.optBoolean("subgrid", def.subgridDebugOverlay),
                containerQueryHighlight = o.optBoolean("cq", def.containerQueryHighlight),
                scrollSnapPhysics = o.optBoolean("snap", def.scrollSnapPhysics),
                backdropFilterGpu = o.optBoolean("backdrop", def.backdropFilterGpu),
                contentVisibilityOpt = o.optBoolean("cvis", def.contentVisibilityOpt),
                scrollbarGutterStable = o.optBoolean("gutter", def.scrollbarGutterStable),
                overscrollRubberBand = o.optBoolean("overscroll", def.overscrollRubberBand),
                colorGamutMode = runCatching { ColorGamutMode.valueOf(o.optString("gamut")) }.getOrDefault(def.colorGamutMode),
                imageScalingQuality = runCatching { ImageScalingQuality.valueOf(o.optString("imgScale")) }.getOrDefault(def.imageScalingQuality),
                backfaceVisibilityCulling = o.optBoolean("backface", def.backfaceVisibilityCulling),
                webglMsaaSamples = o.optInt("msaa", def.webglMsaaSamples),
                adaptiveRefreshRate = o.optBoolean("hzAuto", def.adaptiveRefreshRate),
                hdrToneMappingNits = o.optInt("hdrNits", def.hdrToneMappingNits).coerceIn(200, 1000),
                compositeLayerLimit = o.optInt("layerLim", def.compositeLayerLimit).coerceIn(32, 256),
                printPaperSize = runCatching { PrintPaperSize.valueOf(o.optString("paper")) }.getOrDefault(def.printPaperSize),
                printOrientation = runCatching { PrintOrientation.valueOf(o.optString("orient")) }.getOrDefault(def.printOrientation),
                printBackgroundGraphics = o.optBoolean("printBg", def.printBackgroundGraphics),
                vectorPdfExportPreferred = o.optBoolean("vecPdf", def.vectorPdfExportPreferred),
                diagnosticsOverlayEnabled = o.optBoolean("diagHud", def.diagnosticsOverlayEnabled)
            )
        }.getOrDefault(RenderEngineSettings())
    }

    fun saveSettings(s: RenderEngineSettings) {
        val o = JSONObject().apply {
            put("subpx", s.subpixelPositioning)
            put("harf", s.harfBuzzShaping)
            put("kern", s.fontKerning)
            put("wght", s.variableFontWght)
            put("wdth", s.variableFontWdth)
            put("slnt", s.variableFontSlnt)
            put("opsz", s.opticalSizing)
            put("tnum", s.openTypeTabularNums)
            put("smcp", s.openTypeSmallCaps)
            put("lig", s.openTypeLigatures)
            put("aa", s.subpixelAaMode.name)
            put("gamma", s.gammaCorrectBlending)
            put("hyph", s.autoHyphenation)
            put("just", s.proportionalJustify)
            put("bidi", s.bidiStrictIsolation)
            put("wm", s.writingModeOverride.name)
            put("hang", s.hangingPunctuation)
            put("dropcap", s.dropCapInitialLetter)
            put("colr", s.colrV1EmojiSupport)
            put("skipInk", s.textDecorationSkipInk)
            put("cjk", s.cjkLineBreakStrict)
            put("orphan", s.orphanWidowControl)
            put("fontRules", JSONArray().apply {
                s.localFontAccessRules.forEach { r ->
                    put(JSONObject().apply { put("host", r.host); put("allow", r.allowed) })
                }
            })
            put("subgrid", s.subgridDebugOverlay)
            put("cq", s.containerQueryHighlight)
            put("snap", s.scrollSnapPhysics)
            put("backdrop", s.backdropFilterGpu)
            put("cvis", s.contentVisibilityOpt)
            put("gutter", s.scrollbarGutterStable)
            put("overscroll", s.overscrollRubberBand)
            put("gamut", s.colorGamutMode.name)
            put("imgScale", s.imageScalingQuality.name)
            put("backface", s.backfaceVisibilityCulling)
            put("msaa", s.webglMsaaSamples)
            put("hzAuto", s.adaptiveRefreshRate)
            put("hdrNits", s.hdrToneMappingNits)
            put("layerLim", s.compositeLayerLimit)
            put("paper", s.printPaperSize.name)
            put("orient", s.printOrientation.name)
            put("printBg", s.printBackgroundGraphics)
            put("vecPdf", s.vectorPdfExportPreferred)
            put("diagHud", s.diagnosticsOverlayEnabled)
        }
        prefs.edit().putString("settings_json", o.toString()).apply()
    }
}
