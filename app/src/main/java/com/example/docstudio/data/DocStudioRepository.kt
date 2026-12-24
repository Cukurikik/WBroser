package com.example.docstudio.data

import android.content.Context
import com.example.docstudio.domain.NormalizedPoint
import com.example.docstudio.domain.PlainTextMonoFont
import com.example.docstudio.domain.PlainTextViewerSettings
import com.example.docstudio.domain.PrintDpiPreset
import com.example.docstudio.domain.PrintDuplexMode
import com.example.docstudio.domain.PrintProPaperSize
import com.example.docstudio.domain.PrintProSettings
import org.json.JSONArray
import org.json.JSONObject

class DocStudioRepository(context: Context) {
    private val prefs = context.getSharedPreferences("wbroser_doc_studio", Context.MODE_PRIVATE)

    fun loadLastPages(): Map<String, Int> {
        val raw = prefs.getString("pdf_last_pages", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            obj.keys().asSequence().associateWith { obj.optInt(it, 0) }
        }.getOrDefault(emptyMap())
    }

    fun saveLastPages(map: Map<String, Int>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("pdf_last_pages", obj.toString()).apply()
    }

    fun loadPrintSettings(): PrintProSettings {
        val raw = prefs.getString("print_pro_settings", null) ?: return PrintProSettings()
        return runCatching {
            val o = JSONObject(raw)
            PrintProSettings(
                paperSize = PrintProPaperSize.entries.firstOrNull { it.name == o.optString("paper") } ?: PrintProPaperSize.A4,
                landscape = o.optBoolean("landscape", false),
                pageRangeExpr = o.optString("range", "semua"),
                pagesPerSheetNup = o.optInt("nup", 1),
                duplexMode = PrintDuplexMode.entries.firstOrNull { it.name == o.optString("duplex") } ?: PrintDuplexMode.OFF,
                collate = o.optBoolean("collate", true),
                scalePercent = o.optInt("scale", 100),
                marginTopDp = o.optInt("mTop", 16),
                marginBottomDp = o.optInt("mBottom", 16),
                marginLeftDp = o.optInt("mLeft", 16),
                marginRightDp = o.optInt("mRight", 16),
                showBrowserHeaderFooter = o.optBoolean("hf", true),
                selectionOnly = o.optBoolean("selOnly", false),
                grayscale = o.optBoolean("gray", false),
                dpiPreset = PrintDpiPreset.entries.firstOrNull { it.name == o.optString("dpi") } ?: PrintDpiPreset.NORMAL,
                cleanArticleMode = o.optBoolean("cleanArt", false),
                singleLongPdfMode = o.optBoolean("singleLong", false)
            )
        }.getOrDefault(PrintProSettings())
    }

    fun savePrintSettings(s: PrintProSettings) {
        val o = JSONObject().apply {
            put("paper", s.paperSize.name)
            put("landscape", s.landscape)
            put("range", s.pageRangeExpr)
            put("nup", s.pagesPerSheetNup)
            put("duplex", s.duplexMode.name)
            put("collate", s.collate)
            put("scale", s.scalePercent)
            put("mTop", s.marginTopDp)
            put("mBottom", s.marginBottomDp)
            put("mLeft", s.marginLeftDp)
            put("mRight", s.marginRightDp)
            put("hf", s.showBrowserHeaderFooter)
            put("selOnly", s.selectionOnly)
            put("gray", s.grayscale)
            put("dpi", s.dpiPreset.name)
            put("cleanArt", s.cleanArticleMode)
            put("singleLong", s.singleLongPdfMode)
        }
        prefs.edit().putString("print_pro_settings", o.toString()).apply()
    }

    fun loadPlainTextSettings(): PlainTextViewerSettings {
        val raw = prefs.getString("plain_text_settings", null) ?: return PlainTextViewerSettings()
        return runCatching {
            val o = JSONObject(raw)
            PlainTextViewerSettings(
                wordWrap = o.optBoolean("wrap", true),
                tabWidth = o.optInt("tab", 4),
                fontChoice = PlainTextMonoFont.entries.firstOrNull { it.name == o.optString("font") } ?: PlainTextMonoFont.JETBRAINS_STYLE,
                showLineNumbers = o.optBoolean("lines", true),
                showWhitespaceSymbols = o.optBoolean("ws", false)
            )
        }.getOrDefault(PlainTextViewerSettings())
    }

    fun savePlainTextSettings(s: PlainTextViewerSettings) {
        val o = JSONObject().apply {
            put("wrap", s.wordWrap)
            put("tab", s.tabWidth)
            put("font", s.fontChoice.name)
            put("lines", s.showLineNumbers)
            put("ws", s.showWhitespaceSymbols)
        }
        prefs.edit().putString("plain_text_settings", o.toString()).apply()
    }

    fun loadSavedSignature(): List<List<NormalizedPoint>> {
        val raw = prefs.getString("saved_signature", null) ?: return emptyList()
        return runCatching {
            val strokes = JSONArray(raw)
            (0 until strokes.length()).map { i ->
                val pts = strokes.getJSONArray(i)
                (0 until pts.length()).map { j ->
                    val p = pts.getJSONObject(j)
                    NormalizedPoint(p.getDouble("x").toFloat(), p.getDouble("y").toFloat())
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSignature(strokes: List<List<NormalizedPoint>>) {
        val arr = JSONArray()
        strokes.forEach { stroke ->
            val sa = JSONArray()
            stroke.forEach { pt ->
                sa.put(JSONObject().apply { put("x", pt.x.toDouble()); put("y", pt.y.toDouble()) })
            }
            arr.put(sa)
        }
        prefs.edit().putString("saved_signature", arr.toString()).apply()
    }

    fun loadScratchpad(): String? = prefs.getString("scratchpad_text", null)
    fun saveScratchpad(text: String) {
        prefs.edit().putString("scratchpad_text", text).apply()
    }
}
