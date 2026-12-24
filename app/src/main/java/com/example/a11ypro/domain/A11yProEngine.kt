package com.example.a11ypro.domain

import org.json.JSONArray
import org.json.JSONObject

object A11yProEngine {

    fun buildAccessibilityInjectionJs(settings: A11yProSettings, siteFontScalePercent: Int = 100): String {
        val css = buildString {
            if (settings.customFocusRingEnabled) {
                append(":focus-visible{outline:${settings.focusRingWidthPx}px solid ${settings.focusRingColor.cssHex} !important;outline-offset:${settings.focusRingOffsetPx}px !important;}")
            }
            if (settings.largeHitboxExpansion) {
                append("a,button,[role='button'],input[type='checkbox'],input[type='radio']{min-width:44px !important;min-height:44px !important;padding:6px !important;}")
            }
            if (settings.disableDoubleClickSelect) {
                append("p,span,div{user-select:text;-webkit-user-select:text;}")
            }
            if (settings.scrollbarWidthPx > 14 || settings.persistentScrollbar) {
                append("::-webkit-scrollbar{width:${settings.scrollbarWidthPx}px !important;height:${settings.scrollbarWidthPx}px !important;}")
                append("::-webkit-scrollbar-thumb{background:#607d8b !important;border-radius:6px !important;}")
            }
            if (settings.disableParallax) {
                append("*{background-attachment:scroll !important;}")
            }
            if (settings.stopCssAnimations) {
                append("*,*::before,*::after{animation-duration:0.001ms !important;animation-iteration-count:1 !important;transition-duration:0.001ms !important;}")
            }
            if (settings.enforceMinContrast) {
                append("body,p,span,li,td,th{color:#111111 !important;}")
            }
            if (settings.linkColorPreset != LinkColorPreset.DEFAULT) {
                append("a:link{color:${settings.linkColorPreset.unvisitedHex} !important;text-decoration:underline !important;}")
                append("a:visited{color:${settings.linkColorPreset.visitedHex} !important;text-decoration:underline !important;}")
            }
            if (settings.disableBackgroundImages) {
                append("*{background-image:none !important;}")
            }
            if (settings.invertColorsPreserveMedia) {
                append("html{filter:invert(1) hue-rotate(180deg) !important;background:#111 !important;}")
                append("img,video,picture,canvas{filter:invert(1) hue-rotate(180deg) !important;}")
            }
            if (settings.forceLeftAlign) {
                append("p,div,li,article,section{text-align:left !important;}")
            }
            if (settings.extraParagraphSpacing) {
                append("p{margin-bottom:1.5em !important;line-height:1.8 !important;}")
            }
            if (settings.extraWordSpacing) {
                append("body,p,li{word-spacing:0.25em !important;letter-spacing:0.04em !important;}")
            }
            if (settings.disableAllCaps) {
                append("*{text-transform:none !important;}")
            }
            if (settings.disableItalics) {
                append("i,em,cite,dfn{font-style:normal !important;}")
            }
            if (settings.fontOverrideMode.cssFamily.isNotBlank()) {
                append("body,p,div,span,a,li,td,th,button,input{font-family:${settings.fontOverrideMode.cssFamily} !important;}")
            }
            if (settings.monospaceTableNumbers) {
                append("td,th{font-variant-numeric:tabular-nums !important;font-family:monospace !important;}")
            }
            if (siteFontScalePercent != 100) {
                append("html{font-size:${siteFontScalePercent.coerceIn(60, 250)}% !important;}")
            }
            if (settings.missingAltIndicator) {
                append("img:not([alt]),img[alt='']{outline:3px dashed #d32f2f !important;}")
            }
            if (settings.forcedColorsMode) {
                append("body{background:#000 !important;color:#fff !important;}a{color:#ffeb3b !important;}")
            }
            if (settings.caretBrowsingIndicator) {
                append("*{caret-color:#ff1744 !important;}")
            }
            if (settings.printHighContrastMode) {
                append("@media print{body{color:#000 !important;background:#fff !important;font-size:14pt !important;}}")
            }
        }
        val quotedCss = JSONObject.quote(css)
        return """
            (function(){
              var sid='wb-a11y-pro-style';
              var st=document.getElementById(sid);
              if(!st){st=document.createElement('style');st.id=sid;(document.head||document.documentElement).appendChild(st);}
              st.textContent=$quotedCss;

              if(${settings.skipToContentLink} && !document.getElementById('wb-skip-main')){
                var main=document.querySelector('main,[role="main"],article');
                if(main){
                  if(!main.id) main.id='wb-main-target';
                  var a=document.createElement('a');
                  a.id='wb-skip-main'; a.href='#'+main.id; a.textContent='Lewati ke konten utama';
                  a.style.cssText='position:fixed;top:-60px;left:8px;z-index:999999;background:#0066ff;color:#fff;padding:10px 14px;border-radius:6px;font-weight:bold;';
                  a.onfocus=function(){a.style.top='8px';};
                  a.onblur=function(){a.style.top='-60px';};
                  document.body && document.body.insertBefore(a,document.body.firstChild);
                }
              }
              if(${settings.consistentTabOrder}){
                document.querySelectorAll('[tabindex]').forEach(function(el){
                  var tv=parseInt(el.getAttribute('tabindex'),10);
                  if(tv>0) el.setAttribute('tabindex','0');
                });
              }
              if(${settings.stopSvgAnimations}){
                document.querySelectorAll('svg').forEach(function(s){try{s.pauseAnimations&&s.pauseAnimations();}catch(e){}});
              }
              if(${settings.muteAutoplayBeforeFirstFrame}){
                document.querySelectorAll('video').forEach(function(v){v.muted=true;v.autoplay=false;try{v.pause();}catch(e){}});
              }
              if(${settings.altTextTooltipEnabled}){
                document.querySelectorAll('img[alt]').forEach(function(img){
                  if(!img.title) img.title=img.getAttribute('alt');
                });
              }
              if(${settings.formLabelFixer}){
                document.querySelectorAll('input,select,textarea').forEach(function(inp){
                  if(!inp.getAttribute('aria-label') && !(inp.labels&&inp.labels.length)){
                    var ph=inp.getAttribute('placeholder')||inp.getAttribute('name')||'';
                    if(ph) inp.setAttribute('aria-label',ph);
                  }
                });
              }
              if(${settings.suppressTabTitleBlinking}){
                try{
                  if(!window.__wbOrigTitle){window.__wbOrigTitle=document.title;}
                }catch(e){}
              }
              return 'A11Y_OK';
            })();
        """.trimIndent()
    }

    const val EXTRACT_HEADINGS_JS = """
        (function(){
          var out=[];
          document.querySelectorAll('h1,h2,h3,h4,h5,h6').forEach(function(el,idx){
            var t=(el.innerText||'').trim().slice(0,90);
            if(t) out.push({level:parseInt(el.tagName.substring(1),10),text:t,index:idx});
          });
          return JSON.stringify(out.slice(0,80));
        })();
    """

    const val EXTRACT_LANDMARKS_JS = """
        (function(){
          var sels='header,nav,main,aside,footer,[role="banner"],[role="navigation"],[role="main"],[role="complementary"],[role="contentinfo"]';
          var out=[];
          document.querySelectorAll(sels).forEach(function(el,idx){
            var r=el.getAttribute('role')||el.tagName.toLowerCase();
            var lbl=(el.getAttribute('aria-label')||el.innerText||r).trim().slice(0,60);
            out.push({role:r,label:lbl,index:idx});
          });
          return JSON.stringify(out.slice(0,40));
        })();
    """

    const val AUDIT_A11Y_JS = """
        (function(){
          var imgs=document.querySelectorAll('img');
          var missAlt=0;
          imgs.forEach(function(i){if(!i.hasAttribute('alt')||i.getAttribute('alt').trim()==='') missAlt++;});
          var inps=document.querySelectorAll('input:not([type="hidden"]),select,textarea');
          var unlab=0;
          inps.forEach(function(el){if(!el.getAttribute('aria-label')&&!(el.labels&&el.labels.length)) unlab++;});
          var posTab=0;
          document.querySelectorAll('[tabindex]').forEach(function(el){if(parseInt(el.getAttribute('tabindex'),10)>0) posTab++;});
          var h=document.querySelectorAll('h1,h2,h3,h4,h5,h6').length;
          var lm=document.querySelectorAll('header,nav,main,aside,footer,[role="main"]').length;
          return JSON.stringify({
            totalImages:imgs.length,
            missingAltImages:missAlt,
            unlabeledInputs:unlab,
            headingCount:h,
            landmarkCount:lm,
            positiveTabIndexCount:posTab
          });
        })();
    """

    fun buildJumpToHeadingJs(index: Int): String = """
        (function(){
          var list=document.querySelectorAll('h1,h2,h3,h4,h5,h6');
          var el=list[$index];
          if(el){el.scrollIntoView({behavior:'smooth',block:'start'});el.focus&&el.focus();}
        })();
    """.trimIndent()

    fun buildJumpToLandmarkJs(index: Int): String = """
        (function(){
          var sels='header,nav,main,aside,footer,[role="banner"],[role="navigation"],[role="main"],[role="complementary"],[role="contentinfo"]';
          var el=document.querySelectorAll(sels)[$index];
          if(el){el.scrollIntoView({behavior:'smooth',block:'start'});el.setAttribute('tabindex','-1');el.focus&&el.focus();}
        })();
    """.trimIndent()

    fun buildOverlapScrollJs(down: Boolean, overlapPercent: Int): String {
        val factor = (100 - overlapPercent.coerceIn(0, 50)) / 100.0
        val sign = if (down) "" else "-"
        return "window.scrollBy({top: ${sign}Math.round(window.innerHeight*$factor), behavior:'smooth'});"
    }

    fun parseHeadings(rawJson: String): List<A11yHeadingItem> = runCatching {
        val clean = rawJson.trim().removeSurrounding("\"").replace("\\\"", "\"")
        val arr = JSONArray(clean)
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                A11yHeadingItem(o.optInt("level", 1), o.optString("text"), o.optInt("index", i))
            }
        }
    }.getOrDefault(emptyList())

    fun parseLandmarks(rawJson: String): List<A11yLandmarkItem> = runCatching {
        val clean = rawJson.trim().removeSurrounding("\"").replace("\\\"", "\"")
        val arr = JSONArray(clean)
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                A11yLandmarkItem(o.optString("role"), o.optString("label"), o.optInt("index", i))
            }
        }
    }.getOrDefault(emptyList())

    fun parseAuditReport(rawJson: String): A11yAuditReport = runCatching {
        val clean = rawJson.trim().removeSurrounding("\"").replace("\\\"", "\"")
        val o = JSONObject(clean)
        val missAlt = o.optInt("missingAltImages", 0)
        val unlab = o.optInt("unlabeledInputs", 0)
        val posTab = o.optInt("positiveTabIndexCount", 0)
        val issues = buildList {
            if (missAlt > 0) add("$missAlt gambar tidak memiliki atribut teks alternatif (alt).")
            if (unlab > 0) add("$unlab kolom formulir belum memiliki label aksesibilitas.")
            if (posTab > 0) add("$posTab elemen memakai tabindex positif yang dapat mengacaukan urutan fokus.")
            if (o.optInt("landmarkCount", 0) == 0) add("Belum terdeteksi landmark navigasi utama (main/nav/header).")
        }
        A11yAuditReport(
            totalImages = o.optInt("totalImages", 0),
            missingAltImages = missAlt,
            unlabeledInputs = unlab,
            headingCount = o.optInt("headingCount", 0),
            landmarkCount = o.optInt("landmarkCount", 0),
            positiveTabIndexCount = posTab,
            issues = issues
        )
    }.getOrDefault(A11yAuditReport())

    fun exportTranscriptTxt(cues: List<A11yTranscriptCue>): String =
        cues.joinToString("\n") { "[${it.timeSec / 60}:${(it.timeSec % 60).toString().padStart(2, '0')}] ${it.text}" }

    fun settingsToJson(s: A11yProSettings): String = JSONObject().apply {
        put("focusRingColor", s.focusRingColor.name)
        put("focusRingWidthPx", s.focusRingWidthPx)
        put("skipToContentLink", s.skipToContentLink)
        put("oneHandedSide", s.oneHandedSide.name)
        put("scrollbarWidthPx", s.scrollbarWidthPx)
        put("scrollCurveMode", s.scrollCurveMode.name)
        put("fontOverrideMode", s.fontOverrideMode.name)
        put("linkColorPreset", s.linkColorPreset.name)
        put("readerPreset", s.readerPreset.name)
        put("readerColumnWidthCh", s.readerColumnWidthCh)
        put("invertColorsPreserveMedia", s.invertColorsPreserveMedia)
        put("brightnessDimmerPercent", s.brightnessDimmerPercent)
        put("readingLineGuideEnabled", s.readingLineGuideEnabled)
        put("readingMaskEnabled", s.readingMaskEnabled)
        put("stopCssAnimations", s.stopCssAnimations)
        put("stopSvgAnimations", s.stopSvgAnimations)
        put("disableParallax", s.disableParallax)
        put("enforceMinContrast", s.enforceMinContrast)
        put("colorblindSafePalette", s.colorblindSafePalette)
        put("grayscaleToolbarMode", s.grayscaleToolbarMode)
        put("reducedTransparencyMode", s.reducedTransparencyMode)
        put("audioBalance", s.audioBalance.toDouble())
        put("forceMonoAudio", s.forceMonoAudio)
        put("zoomStepPercent", s.zoomStepPercent)
        put("uiScalePercent", s.uiScalePercent)
        put("pageScrollOverlapPercent", s.pageScrollOverlapPercent)
        put("dwellClickEnabled", s.dwellClickEnabled)
        put("dwellClickDurationMs", s.dwellClickDurationMs)
    }.toString(2)

    fun settingsFromJson(json: String, current: A11yProSettings): A11yProSettings = runCatching {
        val o = JSONObject(json)
        current.copy(
            focusRingColor = runCatching { FocusRingColor.valueOf(o.optString("focusRingColor")) }.getOrDefault(current.focusRingColor),
            focusRingWidthPx = o.optInt("focusRingWidthPx", current.focusRingWidthPx).coerceIn(1, 8),
            skipToContentLink = o.optBoolean("skipToContentLink", current.skipToContentLink),
            oneHandedSide = runCatching { OneHandedSide.valueOf(o.optString("oneHandedSide")) }.getOrDefault(current.oneHandedSide),
            scrollbarWidthPx = o.optInt("scrollbarWidthPx", current.scrollbarWidthPx).coerceIn(8, 32),
            scrollCurveMode = runCatching { ScrollCurveMode.valueOf(o.optString("scrollCurveMode")) }.getOrDefault(current.scrollCurveMode),
            fontOverrideMode = runCatching { FontOverrideMode.valueOf(o.optString("fontOverrideMode")) }.getOrDefault(current.fontOverrideMode),
            linkColorPreset = runCatching { LinkColorPreset.valueOf(o.optString("linkColorPreset")) }.getOrDefault(current.linkColorPreset),
            readerPreset = runCatching { ReaderColorPreset.valueOf(o.optString("readerPreset")) }.getOrDefault(current.readerPreset),
            readerColumnWidthCh = o.optInt("readerColumnWidthCh", current.readerColumnWidthCh).coerceIn(45, 95),
            invertColorsPreserveMedia = o.optBoolean("invertColorsPreserveMedia", current.invertColorsPreserveMedia),
            brightnessDimmerPercent = o.optInt("brightnessDimmerPercent", current.brightnessDimmerPercent).coerceIn(0, 75),
            readingLineGuideEnabled = o.optBoolean("readingLineGuideEnabled", current.readingLineGuideEnabled),
            readingMaskEnabled = o.optBoolean("readingMaskEnabled", current.readingMaskEnabled),
            stopCssAnimations = o.optBoolean("stopCssAnimations", current.stopCssAnimations),
            stopSvgAnimations = o.optBoolean("stopSvgAnimations", current.stopSvgAnimations),
            disableParallax = o.optBoolean("disableParallax", current.disableParallax),
            enforceMinContrast = o.optBoolean("enforceMinContrast", current.enforceMinContrast),
            colorblindSafePalette = o.optBoolean("colorblindSafePalette", current.colorblindSafePalette),
            grayscaleToolbarMode = o.optBoolean("grayscaleToolbarMode", current.grayscaleToolbarMode),
            reducedTransparencyMode = o.optBoolean("reducedTransparencyMode", current.reducedTransparencyMode),
            audioBalance = o.optDouble("audioBalance", current.audioBalance.toDouble()).toFloat().coerceIn(-1f, 1f),
            forceMonoAudio = o.optBoolean("forceMonoAudio", current.forceMonoAudio),
            zoomStepPercent = o.optInt("zoomStepPercent", current.zoomStepPercent).coerceIn(5, 25),
            uiScalePercent = o.optInt("uiScalePercent", current.uiScalePercent).coerceIn(85, 140),
            pageScrollOverlapPercent = o.optInt("pageScrollOverlapPercent", current.pageScrollOverlapPercent).coerceIn(0, 50),
            dwellClickEnabled = o.optBoolean("dwellClickEnabled", current.dwellClickEnabled),
            dwellClickDurationMs = o.optInt("dwellClickDurationMs", current.dwellClickDurationMs).coerceIn(300, 3000)
        )
    }.getOrDefault(current)

    fun runDiagnostics(settings: A11yProSettings, systemTalkBackActive: Boolean): List<Pair<String, Boolean>> = listOf(
        "Layanan Pembaca Layar Sistem (TalkBack)" to systemTalkBackActive,
        "Indikator Fokus Terlihat Aktif" to settings.customFocusRingEnabled,
        "Tautan Lewati ke Konten Aktif" to settings.skipToContentLink,
        "Urutan Tab Konsisten" to settings.consistentTabOrder,
        "Pengaman Perangkap Fokus Modal" to settings.focusTrapGuard,
        "Pengurangan Transparansi / Kontras" to (settings.reducedTransparencyMode || settings.enforceMinContrast)
    )
}
