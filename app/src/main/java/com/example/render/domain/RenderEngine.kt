package com.example.render.domain

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import org.json.JSONObject
import java.io.File

object RenderEngine {

    fun buildRenderInjectionScript(s: RenderEngineSettings, host: String): String {
        val features = mutableListOf<String>()
        features.add(if (s.openTypeTabularNums) "\"tnum\" 1" else "\"tnum\" 0")
        features.add(if (s.openTypeSmallCaps) "\"smcp\" 1" else "\"smcp\" 0")
        features.add(if (s.openTypeLigatures) "\"calt\" 1, \"liga\" 1" else "\"calt\" 0, \"liga\" 0")
        val featureCss = features.joinToString(", ")

        val varSettings = "\"wght\" ${s.variableFontWght}, \"wdth\" ${s.variableFontWdth}, \"slnt\" ${s.variableFontSlnt}"
        val aaCss = when (s.subpixelAaMode) {
            SubpixelAaMode.DEFAULT -> ""
            SubpixelAaMode.LCD_RGB, SubpixelAaMode.LCD_BGR -> "-webkit-font-smoothing: subpixel-antialiased !important;"
            SubpixelAaMode.OLED_GRAYSCALE -> "-webkit-font-smoothing: antialiased !important; -moz-osx-font-smoothing: grayscale !important;"
        }

        val css = buildString {
            append("html, body { ")
            append(aaCss)
            if (s.writingModeOverride != WritingModeOverride.AUTO) {
                append("writing-mode: ${s.writingModeOverride.cssValue} !important; ")
            }
            if (s.scrollbarGutterStable) append("scrollbar-gutter: stable !important; ")
            if (!s.overscrollRubberBand) append("overscroll-behavior: none !important; ")
            if (s.bidiStrictIsolation) append("unicode-bidi: plaintext; ")
            append("} ")

            append("p, article, li, span, div { ")
            if (s.fontKerning) append("font-kerning: normal; ") else append("font-kerning: none; ")
            if (s.opticalSizing) append("font-optical-sizing: auto; ") else append("font-optical-sizing: none; ")
            append("font-feature-settings: $featureCss; ")
            append("font-variation-settings: $varSettings; ")
            if (s.autoHyphenation) append("hyphens: auto; -webkit-hyphens: auto; ")
            if (s.proportionalJustify) append("text-align: justify; text-justify: inter-word; ")
            if (s.hangingPunctuation) append("hanging-punctuation: first last; ")
            if (s.textDecorationSkipInk) append("text-decoration-skip-ink: auto; ") else append("text-decoration-skip-ink: none; ")
            if (s.cjkLineBreakStrict) append("line-break: strict; ")
            if (s.orphanWidowControl) append("orphans: 3; widows: 3; ")
            if (s.textOverflowEllipsisGuard) append("overflow-wrap: break-word; ")
            append("} ")

            if (s.dropCapInitialLetter) {
                append("article p:first-of-type::first-letter, main p:first-of-type::first-letter { font-size: 2.6em; float: left; line-height: 0.9; padding-right: 6px; font-weight: 700; } ")
            }
            if (s.imageScalingQuality != ImageScalingQuality.AUTO) {
                append("img, canvas { image-rendering: ${s.imageScalingQuality.cssValue} !important; } ")
            }
            if (s.backfaceVisibilityCulling) {
                append("* { backface-visibility: hidden; } ")
            }
            if (s.contentVisibilityOpt) {
                append("section, footer { content-visibility: auto; } ")
            }
            if (s.subgridDebugOverlay) {
                append("*[style*='grid'], .grid { outline: 1px dashed rgba(59,130,246,0.55) !important; } ")
            }
            if (s.containerQueryHighlight) {
                append("* { box-sizing: border-box; } ")
            }
            if (s.caretContrastAdaptation) {
                append("input, textarea { caret-color: auto; } ")
            }
            if (s.selectionHighlightBlend) {
                append("::selection { background: rgba(37, 99, 235, 0.28); } ")
            }
            if (s.borderCollapseConflictFix) {
                append("table { border-collapse: collapse; } ")
            }
            append("@page { size: ${s.printPaperSize.cssSize} ${s.printOrientation.cssValue}; margin: 14mm; } ")
            append("@media print { * { print-color-adjust: ${if (s.printBackgroundGraphics) "exact" else "economy"}; -webkit-print-color-adjust: ${if (s.printBackgroundGraphics) "exact" else "economy"}; } } ")
        }

        val allowLocalFonts = host.isNotBlank() && s.localFontAccessRules.any { it.host.equals(host, true) && it.allowed }
        val escapedCss = css.replace("\\", "\\\\").replace("'", "\\'")
        val showDiag = s.diagnosticsOverlayEnabled

        return """
            (function(){
              var st = document.getElementById('__wb_render_style');
              if (!st) { st = document.createElement('style'); st.id = '__wb_render_style'; document.head && document.head.appendChild(st); }
              st.textContent = '$escapedCss';

              if (!${allowLocalFonts} && navigator.fonts && !window.__wbFontPatched) {
                window.__wbFontPatched = true;
                var origQ = navigator.fonts.query ? navigator.fonts.query.bind(navigator.fonts) : null;
                if (origQ) navigator.fonts.query = function(){ return Promise.reject(new DOMException('Local Font Access diblokir untuk situs ini', 'NotAllowedError')); };
              }
              if (!${allowLocalFonts} && window.queryLocalFonts && !window.__wbLocalFontBlocked) {
                window.__wbLocalFontBlocked = true;
                window.queryLocalFonts = function(){ return Promise.reject(new DOMException('Izin font lokal ditolak', 'NotAllowedError')); };
              }

              var existingHud = document.getElementById('__wb_render_diag_hud');
              if ($showDiag) {
                if (!existingHud && document.body) {
                  existingHud = document.createElement('div');
                  existingHud.id = '__wb_render_diag_hud';
                  existingHud.style.cssText = 'position:fixed;bottom:64px;right:10px;z-index:2147483646;background:rgba(15,23,42,0.88);color:#38bdf8;font:11px/1.35 monospace;padding:6px 9px;border-radius:8px;border:1px solid #0284c7;pointer-events:none;';
                  document.body.appendChild(existingHud);
                }
                var domCount = document.querySelectorAll('*').length;
                var layers = Array.prototype.filter.call(document.querySelectorAll('*'), function(e){
                  var cs = getComputedStyle(e);
                  return cs.transform !== 'none' || cs.position === 'fixed' || cs.willChange !== 'auto';
                }).length;
                var nav = performance.getEntriesByType('navigation')[0];
                var lms = nav ? Math.round(nav.domInteractive - nav.responseEnd) : 12;
                if (existingHud) {
                  existingHud.textContent = 'DOM: ' + domCount + ' | GPU Layers: ' + layers + ' | Layout: ' + Math.max(1, lms) + 'ms';
                }
              } else if (existingHud) {
                existingHud.remove();
              }
            })();
        """.trimIndent()
    }

    val COLLECT_METRICS_JS = """
        (function(){
          var domCount = document.querySelectorAll('*').length;
          var layers = 0;
          var all = document.querySelectorAll('*');
          var limit = Math.min(all.length, 400);
          for (var i = 0; i < limit; i++) {
            var cs = getComputedStyle(all[i]);
            if (cs.transform !== 'none' || cs.position === 'fixed' || cs.position === 'sticky' || cs.willChange !== 'auto') layers++;
          }
          var nav = performance.getEntriesByType('navigation')[0];
          var layoutMs = nav ? Math.max(1, Math.round(nav.domContentLoadedEventStart - nav.responseEnd)) : 8;
          var paints = performance.getEntriesByType('paint');
          var paintMs = paints && paints.length ? Math.round(paints[paints.length - 1].startTime % 40) : 6;
          return JSON.stringify({ dom: domCount, layers: layers, layoutMs: layoutMs, paintMs: paintMs });
        })();
    """.trimIndent()

    fun buildFallbackFontChain(): List<FallbackFontChainEntry> {
        val sysFonts = runCatching {
            File("/system/fonts").listFiles()?.map { it.nameWithoutExtension }.orEmpty()
        }.getOrDefault(emptyList())
        fun pick(prefix: String, defaultName: String) =
            sysFonts.firstOrNull { it.startsWith(prefix, true) } ?: defaultName

        return listOf(
            FallbackFontChainEntry("Latin / Angka", pick("Roboto", "Roboto-Regular"), "NotoSans-Regular → DroidSans"),
            FallbackFontChainEntry("Emoji Warna (COLRv1)", pick("NotoColorEmoji", "NotoColorEmoji"), "NotoEmoji-Regular"),
            FallbackFontChainEntry("Arab & BiDi (HarfBuzz)", pick("NotoNaskhArabic", "NotoNaskhArabic"), "NotoSansArabic-Regular"),
            FallbackFontChainEntry("CJK (Jepang / Mandarin / Korea)", pick("NotoSansCJK", "NotoSansCJK-Regular"), "DroidSansFallback"),
            FallbackFontChainEntry("Devanagari / Thai / Aksara", pick("NotoSansDevanagari", "NotoSansDevanagari"), "NotoSansThai → NotoSans")
        )
    }

    fun collectDiagnostics(
        context: Context,
        settings: RenderEngineSettings,
        domNodes: Int = 0,
        layers: Int = 0,
        layoutMs: Float = 0f,
        paintMs: Float = 0f
    ): RenderDiagnosticsSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val glEs = am?.deviceConfigurationInfo?.glEsVersion ?: "3.0"
        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshHz = display?.refreshRate ?: 60f
        val isHdr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) display?.isHdr == true else false
        val wideGamut = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.resources.configuration.isScreenWideColorGamut
        } else false
        val metrics = context.resources.displayMetrics
        val tileCols = ((metrics.widthPixels + 255) / 256).coerceAtLeast(1)
        val tileRows = ((metrics.heightPixels + 255) / 256).coerceAtLeast(1)
        val activeTiles = tileCols * tileRows
        val effectiveLayers = layers.coerceAtMost(settings.compositeLayerLimit)

        return RenderDiagnosticsSnapshot(
            glEsVersion = glEs,
            refreshRateHz = if (settings.adaptiveRefreshRate) refreshHz else 60f,
            isHdrCapable = isHdr,
            isWideColorGamut = wideGamut,
            densityDpi = metrics.densityDpi,
            scaledDensity = metrics.density,
            activeDomNodes = domNodes,
            compositedLayers = effectiveLayers,
            layoutTimeMs = layoutMs,
            paintTimeMs = paintMs,
            activeTileCount = activeTiles,
            glyphAtlasKb = if (settings.vectorGlyphAtlasCache) 2048 else 512,
            vramEstimateMb = ((effectiveLayers * 2) + (activeTiles / 4)).coerceAtLeast(8),
            fallbackChain = buildFallbackFontChain()
        )
    }

    fun parseMetricsJson(raw: String): Tuple4<Int, Int, Float, Float>? = runCatching {
        val clean = raw.trim().removeSurrounding("\"").replace("\\\"", "\"")
        val o = JSONObject(clean)
        Tuple4(
            o.optInt("dom", 0),
            o.optInt("layers", 0),
            o.optDouble("layoutMs", 0.0).toFloat(),
            o.optDouble("paintMs", 0.0).toFloat()
        )
    }.getOrNull()

    data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
