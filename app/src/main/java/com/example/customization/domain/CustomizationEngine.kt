package com.example.customization.domain

import java.util.Calendar

/**
 * Pure domain engine implementing:
 * - Scheduled Sunrise/Sunset theme switching
 * - Layout Preset recipes (Classic, Modern, Minimalist, Power User)
 * - Built-in Theme Gallery catalog
 * - Live WebView CSS/JS injection for Force Dark Mode (+ per-site exclusion),
 *   userContent.css, thin overlay scrollbars, and reading progress bar
 */
object CustomizationEngine {

    val ACCENT_PALETTE: List<Pair<String, Long>> = listOf(
        "Cobalt" to 0xFF2563EBL,
        "Cyan" to 0xFF0891B2L,
        "Emerald" to 0xFF10B981L,
        "Violet" to 0xFF7C3AEDL,
        "Rose" to 0xFFE11D48L,
        "Amber" to 0xFFD97706L,
        "Indigo" to 0xFF4F46E5L,
        "Teal" to 0xFF0D9488L
    )

    val THEME_GALLERY: List<ThemeGalleryItem> = listOf(
        ThemeGalleryItem(
            id = "obsidian_cyan",
            name = "Obsidian Cyan",
            author = "WBroser Studio",
            themeMode = ThemeMode.DARK,
            accentColorHex = 0xFF06B6D4L,
            glassmorphismEnabled = true,
            tabShape = TabShapeStyle.ROUNDED,
            cornerRadiusDp = 16,
            gradientTitleBar = true,
            oledNote = "Gelap modern dengan aksen sian bercahaya"
        ),
        ThemeGalleryItem(
            id = "midnight_oled",
            name = "Midnight OLED",
            author = "WBroser Studio",
            themeMode = ThemeMode.OLED,
            accentColorHex = 0xFF60A5FAL,
            glassmorphismEnabled = false,
            tabShape = TabShapeStyle.PILL,
            cornerRadiusDp = 22,
            gradientTitleBar = false,
            oledNote = "Hitam pekat #000000 hemat baterai"
        ),
        ThemeGalleryItem(
            id = "aurora_violet",
            name = "Aurora Violet",
            author = "Komunitas",
            themeMode = ThemeMode.DARK,
            accentColorHex = 0xFF8B5CF6L,
            glassmorphismEnabled = true,
            tabShape = TabShapeStyle.PILL,
            cornerRadiusDp = 20,
            gradientTitleBar = true,
            oledNote = "Gradasi ungu neon dengan kaca buram"
        ),
        ThemeGalleryItem(
            id = "arctic_daylight",
            name = "Arctic Daylight",
            author = "Komunitas",
            themeMode = ThemeMode.LIGHT,
            accentColorHex = 0xFF2563EBL,
            glassmorphismEnabled = false,
            tabShape = TabShapeStyle.ROUNDED,
            cornerRadiusDp = 14,
            gradientTitleBar = false,
            oledNote = "Terang bersih dan kontras tinggi"
        ),
        ThemeGalleryItem(
            id = "emerald_focus",
            name = "Emerald Focus",
            author = "Komunitas",
            themeMode = ThemeMode.DARK,
            accentColorHex = 0xFF10B981L,
            glassmorphismEnabled = false,
            tabShape = TabShapeStyle.SHARP,
            cornerRadiusDp = 6,
            gradientTitleBar = false,
            oledNote = "Tegas dan nyaman untuk kerja panjang"
        ),
        ThemeGalleryItem(
            id = "sunset_amber",
            name = "Sunset Amber",
            author = "Komunitas",
            themeMode = ThemeMode.SCHEDULED,
            accentColorHex = 0xFFD97706L,
            glassmorphismEnabled = true,
            tabShape = TabShapeStyle.ROUNDED,
            cornerRadiusDp = 16,
            gradientTitleBar = true,
            oledNote = "Otomatis terang siang, hangat malam"
        )
    )

    fun resolveEffectiveDarkTheme(
        settings: CustomizationSettings,
        systemDark: Boolean
    ): Boolean {
        return when (settings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.OLED -> true
            ThemeMode.SCHEDULED -> {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                hour >= settings.scheduleDarkHour || hour < settings.scheduleLightHour
            }
        }
    }

    fun applyPreset(current: CustomizationSettings, preset: LayoutPreset): CustomizationSettings {
        return when (preset) {
            LayoutPreset.CLASSIC -> current.copy(
                activePreset = preset,
                uiDensity = UiDensity.NORMAL,
                addressBarPosition = AddressBarPosition.TOP,
                tabShape = TabShapeStyle.ROUNDED,
                glassmorphismEnabled = false,
                showStatusBar = false,
                showFab = false,
                minimalistNewTabMode = false,
                hideAddressBarOnNewTab = false
            )
            LayoutPreset.MODERN -> current.copy(
                activePreset = preset,
                uiDensity = UiDensity.NORMAL,
                addressBarPosition = AddressBarPosition.BOTTOM,
                tabShape = TabShapeStyle.PILL,
                glassmorphismEnabled = true,
                showStatusBar = false,
                showFab = true,
                cornerRadiusDp = 20,
                gradientTitleBar = true
            )
            LayoutPreset.MINIMALIST -> current.copy(
                activePreset = preset,
                uiDensity = UiDensity.NORMAL,
                addressBarPosition = AddressBarPosition.TOP,
                tabShape = TabShapeStyle.ROUNDED,
                glassmorphismEnabled = false,
                showStatusBar = false,
                showFab = false,
                minimalistNewTabMode = true,
                showNewTabWidgets = false,
                hideFaviconOnInactiveTabs = true,
                showTabSeparators = false,
                hideAddressBarOnNewTab = true
            )
            LayoutPreset.POWER_USER -> current.copy(
                activePreset = preset,
                uiDensity = UiDensity.COMPACT,
                addressBarPosition = AddressBarPosition.TOP,
                tabShape = TabShapeStyle.SHARP,
                cornerRadiusDp = 6,
                showStatusBar = true,
                showScrollPercentIndicator = true,
                showReadingProgressBar = true,
                showFab = false,
                minimalistNewTabMode = false,
                customTabHeightDp = 32
            )
        }
    }

    fun applyGalleryTheme(
        current: CustomizationSettings,
        item: ThemeGalleryItem
    ): CustomizationSettings = current.copy(
        themeMode = item.themeMode,
        accentColorHex = item.accentColorHex,
        glassmorphismEnabled = item.glassmorphismEnabled,
        tabShape = item.tabShape,
        cornerRadiusDp = item.cornerRadiusDp,
        gradientTitleBar = item.gradientTitleBar
    )

    fun buildWebCustomizationScript(
        settings: CustomizationSettings,
        host: String
    ): String {
        val cleanHost = host.lowercase()
        val isExcluded = cleanHost.isNotBlank() && settings.darkModeExcludedHosts.any {
            cleanHost == it || cleanHost.endsWith(".$it")
        }
        val sb = StringBuilder("(function(){try{")

        // Force Dark Mode for web content (with per-site exclusion)
        sb.append("var oldFd=document.getElementById('__wb_force_dark');if(oldFd)oldFd.remove();")
        if (settings.forceDarkWebContent && !isExcluded) {
            sb.append(
                """
                var fd=document.createElement('style');
                fd.id='__wb_force_dark';
                fd.textContent='html{filter:invert(0.92) hue-rotate(180deg)!important;background:#0a0a0a!important;}img,video,picture,canvas,svg,iframe{filter:invert(1) hue-rotate(180deg)!important;}';
                (document.head||document.documentElement).appendChild(fd);
                """.trimIndent()
            )
        }

        // Thin custom overlay scrollbar styling
        sb.append("var oldSb=document.getElementById('__wb_scrollbar');if(oldSb)oldSb.remove();")
        if (settings.customOverlayScrollbar) {
            val accentHex = String.format("#%06X", 0xFFFFFF and settings.accentColorHex.toInt())
            sb.append(
                """
                var sbs=document.createElement('style');
                sbs.id='__wb_scrollbar';
                sbs.textContent='::-webkit-scrollbar{width:5px;height:5px;}::-webkit-scrollbar-thumb{background:${accentHex}99;border-radius:99px;}::-webkit-scrollbar-track{background:transparent;}';
                (document.head||document.documentElement).appendChild(sbs);
                """.trimIndent()
            )
        }

        // Custom Reading Progress Bar
        sb.append("var oldRp=document.getElementById('__wb_read_prog');if(oldRp)oldRp.remove();")
        if (settings.showReadingProgressBar) {
            val barColor = String.format("#%06X", 0xFFFFFF and settings.loadingBarColorHex.toInt())
            sb.append(
                """
                var rp=document.createElement('div');
                rp.id='__wb_read_prog';
                rp.style.cssText='position:fixed;top:0;left:0;height:3px;width:0%;background:${barColor};z-index:2147483647;transition:width 0.1s linear;pointer-events:none;';
                document.documentElement.appendChild(rp);
                if(!window.__wbReadProgBound){
                  window.__wbReadProgBound=true;
                  window.addEventListener('scroll',function(){
                    var el=document.getElementById('__wb_read_prog');
                    if(!el)return;
                    var h=document.documentElement.scrollHeight-window.innerHeight;
                    var p=h>0?Math.min(100,Math.max(0,(window.scrollY/h)*100)):0;
                    el.style.width=p+'%';
                  },{passive:true});
                }
                """.trimIndent()
            )
        }

        // Custom userContent.css injection
        sb.append("var oldUc=document.getElementById('__wb_user_css');if(oldUc)oldUc.remove();")
        val css = settings.userContentCss.trim()
        if (css.isNotEmpty()) {
            val escaped = css.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ").replace("\r", "")
            sb.append(
                """
                var uc=document.createElement('style');
                uc.id='__wb_user_css';
                uc.textContent='$escaped';
                (document.head||document.documentElement).appendChild(uc);
                """.trimIndent()
            )
        }

        // Wide screen comfortable reading margins
        sb.append("var oldWm=document.getElementById('__wb_wide_margin');if(oldWm)oldWm.remove();")
        if (settings.wideScreenMarginDp > 0) {
            val m = settings.wideScreenMarginDp
            sb.append(
                """
                var wm=document.createElement('style');
                wm.id='__wb_wide_margin';
                wm.textContent='@media(min-width:900px){body{padding-left:${m}px!important;padding-right:${m}px!important;box-sizing:border-box!important;}}';
                (document.head||document.documentElement).appendChild(wm);
                """.trimIndent()
            )
        }

        sb.append("}catch(e){}})();")
        return sb.toString()
    }

    const val EXTRACT_THEME_COLOR_JS = """
        (function(){
          try{
            var m=document.querySelector('meta[name="theme-color"]');
            if(m && m.content) return m.content.trim();
            return '';
          }catch(e){return '';}
        })();
    """

    const val GET_SCROLL_PERCENT_JS = """
        (function(){
          try{
            var h=document.documentElement.scrollHeight-window.innerHeight;
            if(h<=0) return 0;
            return Math.min(100,Math.max(0,Math.round((window.scrollY/h)*100)));
          }catch(e){return 0;}
        })();
    """

    fun parseHexColor(raw: String?): Long? {
        val s = raw?.trim()?.trim('"').orEmpty()
        if (!s.startsWith("#")) return null
        val hex = s.removePrefix("#")
        return runCatching {
            when (hex.length) {
                3 -> {
                    val r = "${hex[0]}${hex[0]}"
                    val g = "${hex[1]}${hex[1]}"
                    val b = "${hex[2]}${hex[2]}"
                    "FF$r$g$b".toLong(16)
                }
                6 -> "FF$hex".toLong(16)
                8 -> hex.toLong(16)
                else -> null
            }
        }.getOrNull()
    }
}
