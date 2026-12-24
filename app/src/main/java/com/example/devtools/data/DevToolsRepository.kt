package com.example.devtools.data

import android.content.Context
import android.content.SharedPreferences
import com.example.devtools.domain.BrowserFlagItem
import com.example.devtools.domain.CodeSnippetItem
import com.example.devtools.domain.DevToolsDockMode
import com.example.devtools.domain.DevToolsExtensionPlugin
import com.example.devtools.domain.DevToolsSettings
import com.example.devtools.domain.DevToolsThemeMode
import com.example.devtools.domain.DevicePreset
import com.example.devtools.domain.HttpHeaderOverrideRule
import com.example.devtools.domain.LocalOverrideRule
import com.example.devtools.domain.MockApiRule
import com.example.devtools.domain.UserAgentPreset
import org.json.JSONArray
import org.json.JSONObject

class DevToolsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wbroser_devtools_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): DevToolsSettings {
        val raw = prefs.getString("dev_settings", null) ?: return DevToolsSettings()
        return runCatching {
            val o = JSONObject(raw)
            DevToolsSettings(
                dockMode = DevToolsDockMode.entries.firstOrNull { it.name == o.optString("dock") } ?: DevToolsDockMode.BOTTOM,
                themeMode = DevToolsThemeMode.entries.firstOrNull { it.name == o.optString("theme") } ?: DevToolsThemeMode.MONOKAI_DARK,
                codeFontSizeSp = o.optInt("fontSp", 12),
                disableCacheWhileOpen = o.optBoolean("noCache", true),
                preserveLogOnNav = o.optBoolean("preserve", false),
                userAgentPreset = UserAgentPreset.entries.firstOrNull { it.name == o.optString("ua") } ?: UserAgentPreset.DEFAULT,
                customUserAgent = o.optString("customUa", ""),
                webVitalsConsoleLogging = o.optBoolean("vitalsLog", false),
                cdpRemoteBridgeEnabled = o.optBoolean("cdp", false),
                cdpPort = o.optInt("cdpPort", 9222)
            )
        }.getOrDefault(DevToolsSettings())
    }

    fun saveSettings(s: DevToolsSettings) {
        val o = JSONObject()
            .put("dock", s.dockMode.name)
            .put("theme", s.themeMode.name)
            .put("fontSp", s.codeFontSizeSp)
            .put("noCache", s.disableCacheWhileOpen)
            .put("preserve", s.preserveLogOnNav)
            .put("ua", s.userAgentPreset.name)
            .put("customUa", s.customUserAgent)
            .put("vitalsLog", s.webVitalsConsoleLogging)
            .put("cdp", s.cdpRemoteBridgeEnabled)
            .put("cdpPort", s.cdpPort)
        prefs.edit().putString("dev_settings", o.toString()).apply()
    }

    fun loadSnippets(): List<CodeSnippetItem> {
        val raw = prefs.getString("snippets", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                CodeSnippetItem(
                    id = "snp_links",
                    title = "Cek Semua Tautan Halaman",
                    code = "Array.from(document.querySelectorAll('a')).map(a => a.href).slice(0, 20)"
                ),
                CodeSnippetItem(
                    id = "snp_imgs",
                    title = "Daftar Gambar & Alt Text",
                    code = "Array.from(document.querySelectorAll('img')).map(i => ({src:i.src, alt:i.alt, w:i.naturalWidth}))"
                ),
                CodeSnippetItem(
                    id = "snp_perf",
                    title = "Ringkas Timing Navigasi",
                    code = "JSON.stringify(performance.getEntriesByType('navigation')[0], ['domContentLoadedEventEnd','loadEventEnd','transferSize'])"
                )
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CodeSnippetItem(o.optString("id"), o.optString("title"), o.optString("code"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveSnippets(list: List<CodeSnippetItem>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().put("id", s.id).put("title", s.title).put("code", s.code))
        }
        prefs.edit().putString("snippets", arr.toString()).apply()
    }

    fun loadDevicePresets(): List<DevicePreset> {
        val raw = prefs.getString("devices", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                DevicePreset("dev_phone_s", "Ponsel Ringkas", 360, 780, 3.0f),
                DevicePreset("dev_phone_l", "Flagship Pro", 412, 915, 3.5f),
                DevicePreset("dev_tablet", "Tablet 11\"", 800, 1180, 2.0f),
                DevicePreset("dev_desktop", "Desktop Full HD", 1280, 720, 1.0f, UserAgentPreset.CHROME_DESKTOP.uaString)
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                DevicePreset(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    widthDp = o.optInt("w", 390),
                    heightDp = o.optInt("h", 844),
                    dpr = o.optDouble("dpr", 2.0).toFloat(),
                    userAgent = o.optString("ua")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDevicePresets(list: List<DevicePreset>) {
        val arr = JSONArray()
        list.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("name", d.name)
                    .put("w", d.widthDp)
                    .put("h", d.heightDp)
                    .put("dpr", d.dpr.toDouble())
                    .put("ua", d.userAgent)
            )
        }
        prefs.edit().putString("devices", arr.toString()).apply()
    }

    fun loadBrowserFlags(): List<BrowserFlagItem> {
        val defaults = listOf(
            BrowserFlagItem("enable_webgpu", "WebGPU Hardware Compute", "Aktifkan pipeline komputasi GPU modern di tab", "Grafis", true),
            BrowserFlagItem("vulkan_skia", "Vulkan Canvas Acceleration", "Gunakan Vulkan untuk rasterisasi kanvas & SVG", "Render", true),
            BrowserFlagItem("bfcache", "Back-Forward Cache (BFCache)", "Simpan snapshot halaman untuk mundur instan", "Navigasi", true),
            BrowserFlagItem("http3_quic", "Preferensi Protokol HTTP/3 QUIC", "Prioritaskan koneksi QUIC latensi rendah", "Jaringan", true),
            BrowserFlagItem("view_transitions", "Experimental View Transitions API", "Transisi DOM antar-halaman halus tingkat browser", "CSS", false),
            BrowserFlagItem("css_subgrid_inspect", "CSS Subgrid Line Metrics", "Tampilkan garis subgrid bersarang pada overlay", "DevTools", false)
        )
        val raw = prefs.getString("flags", null) ?: return defaults
        return runCatching {
            val map = JSONObject(raw)
            defaults.map { f -> f.copy(enabled = map.optBoolean(f.key, f.enabled)) }
        }.getOrDefault(defaults)
    }

    fun saveBrowserFlags(flags: List<BrowserFlagItem>) {
        val o = JSONObject()
        flags.forEach { f -> o.put(f.key, f.enabled) }
        prefs.edit().putString("flags", o.toString()).apply()
    }

    fun loadMockRules(): List<MockApiRule> {
        val raw = prefs.getString("mocks", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                MockApiRule(o.optString("id"), o.optString("pat"), o.optInt("st", 200), o.optString("body"), o.optBoolean("en", true))
            }
        }.getOrDefault(emptyList())
    }

    fun saveMockRules(list: List<MockApiRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().put("id", r.id).put("pat", r.urlPattern).put("st", r.statusCode).put("body", r.mockBodyJson).put("en", r.enabled))
        }
        prefs.edit().putString("mocks", arr.toString()).apply()
    }

    fun loadLocalOverrides(): List<LocalOverrideRule> {
        val raw = prefs.getString("local_overrides", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                LocalOverrideRule(o.optString("id"), o.optString("url"), o.optString("code"), o.optBoolean("css", true), o.optBoolean("en", true))
            }
        }.getOrDefault(emptyList())
    }

    fun saveLocalOverrides(list: List<LocalOverrideRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().put("id", r.id).put("url", r.urlMatch).put("code", r.overrideCode).put("css", r.isCss).put("en", r.enabled))
        }
        prefs.edit().putString("local_overrides", arr.toString()).apply()
    }

    fun loadHeaderOverrides(): List<HttpHeaderOverrideRule> {
        val raw = prefs.getString("headers", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                HttpHeaderOverrideRule(o.optString("id"), o.optString("name"), o.optString("val"), o.optBoolean("en", true))
            }
        }.getOrDefault(emptyList())
    }

    fun saveHeaderOverrides(list: List<HttpHeaderOverrideRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().put("id", r.id).put("name", r.headerName).put("val", r.headerValue).put("en", r.enabled))
        }
        prefs.edit().putString("headers", arr.toString()).apply()
    }

    fun defaultDevToolsPlugins(): List<DevToolsExtensionPlugin> = listOf(
        DevToolsExtensionPlugin("dt_react", "React Component Tree Hook", "Inspeksi struktur komponen & props di DOM", true),
        DevToolsExtensionPlugin("dt_vue", "Vue State Inspector", "Deteksi instance reaktif Vue pada halaman", false),
        DevToolsExtensionPlugin("dt_redux", "Store Action Logger", "Pantau dispatch aksi state aplikasi di konsol", false)
    )
}
