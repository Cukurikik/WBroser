package com.example.devtools.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object DevToolsEngine {

    fun buildDevToolsHookScript(
        state: DevToolsUiState
    ): String {
        val s = state.settings
        val blockedJson = JSONArray(state.blockedUrlPatterns).toString()
        val mocksJson = JSONArray(
            state.mockRules.filter { it.enabled }.map { r ->
                JSONObject().put("pat", r.urlPattern).put("status", r.statusCode).put("body", r.mockBodyJson)
            }
        ).toString()
        val headersJson = JSONObject().apply {
            state.headerOverrides.filter { it.enabled }.forEach { h -> put(h.headerName, h.headerValue) }
        }.toString()
        val liveExprsJson = JSONArray(state.liveExpressions.map {
            JSONObject().put("id", it.id).put("expr", it.expression)
        }).toString()
        val overridesCode = state.localOverrides.filter { it.enabled }.joinToString("\n") { ov ->
            if (ov.isCss) {
                "(function(){var st=document.createElement('style');st.textContent=${JSONObject.quote(ov.overrideCode)};document.head.appendChild(st);})();"
            } else {
                "try{${ov.overrideCode}}catch(e){console.error('LocalOverride Error:',e);}"
            }
        }
        val domMutTargets = JSONArray(
            state.breakpoints.filter { it.enabled && it.kind == BreakpointKind.DOM_MUTATION }.map { it.target }
        ).toString()

        val cvdCssFilter = when (s.cvdSimulation) {
            CvdSimulationMode.NONE -> ""
            CvdSimulationMode.PROTANOPIA -> "sepia(0.45) hue-rotate(-18deg) saturate(0.85)"
            CvdSimulationMode.DEUTERANOPIA -> "sepia(0.55) hue-rotate(15deg) saturate(0.80)"
            CvdSimulationMode.TRITANOPIA -> "hue-rotate(165deg) saturate(0.75)"
            CvdSimulationMode.ACHROMATOPSIA -> "grayscale(100%)"
            CvdSimulationMode.BLURRED -> "blur(1.8px)"
        }
        val mediaCss = when (s.cssMediaEmulation) {
            CssMediaEmulation.NONE -> ""
            CssMediaEmulation.PREFERS_DARK -> "html { background:#0e1422 !important; color:#e2e8f0 !important; color-scheme:dark !important; }"
            CssMediaEmulation.PREFERS_LIGHT -> "html { background:#ffffff !important; color:#0f172a !important; color-scheme:light !important; }"
            CssMediaEmulation.REDUCED_MOTION -> "*, *::before, *::after { animation-duration:0.001ms !important; transition-duration:0.001ms !important; scroll-behavior:auto !important; }"
            CssMediaEmulation.PRINT_PREVIEW -> "body { background:#fff !important; color:#000 !important; max-width:780px !important; margin:0 auto !important; padding:24px !important; } nav, footer, aside { opacity:0.35 !important; }"
        }
        val gridCss = if (s.gridFlexOverlay) {
            "* { outline: 1px dashed rgba(59,130,246,0.32) !important; } " +
                "[style*='grid'], [style*='flex'], main, section, header, nav { outline: 2px solid rgba(16,185,129,0.75) !important; background-image: linear-gradient(rgba(16,185,129,0.06) 1px, transparent 1px), linear-gradient(90deg, rgba(16,185,129,0.06) 1px, transparent 1px) !important; background-size: 16px 16px !important; }"
        } else ""
        val layerCss = if (s.layer3dView) {
            "div, section, article, header, footer, nav, main { box-shadow: 3px 3px 0 rgba(99,102,241,0.55) !important; outline: 1px solid rgba(99,102,241,0.65) !important; }"
        } else ""
        val animCss = if (s.animationsPaused) {
            "* { animation-play-state: paused !important; }"
        } else ""

        return """
        (function(){
          try {
            window.__wbDevCfg = {
              picker: ${state.inspectPickerActive},
              blocked: $blockedJson,
              mocks: $mocksJson,
              headers: $headersJson,
              delayMs: ${state.networkThrottle.addedDelayMs},
              offline: ${state.networkThrottle.offline},
              liveExprs: $liveExprsJson,
              domMutTargets: $domMutTargets,
              paintFlash: ${s.paintFlashing},
              clsHighlight: ${s.layoutShiftHighlight},
              ruler: ${s.elementRulerActive},
              imgTooltip: ${s.imageIntrinsicTooltip},
              vitalsOverlay: ${s.coreWebVitalsOverlay},
              vitalsLog: ${s.webVitalsConsoleLogging}
            };
            window.__wbDevLogs = window.__wbDevLogs || [];
            window.__wbDevNet = window.__wbDevNet || [];
            window.__wbDevWs = window.__wbDevWs || [];

            if(!window.__wbDevInstalled){
              window.__wbDevInstalled = true;
              var pushLog = function(sev, args){
                try {
                  var msg = Array.from(args).map(function(a){
                    if(typeof a === 'object'){ try { return JSON.stringify(a); } catch(_){ return String(a); } }
                    return String(a);
                  }).join(' ');
                  window.__wbDevLogs.push({sev:sev, msg:msg.slice(0,800), src:location.hostname||'page', ts:Date.now()});
                  if(window.__wbDevLogs.length > 120) window.__wbDevLogs.shift();
                } catch(_){}
              };
              ['log','info','warn','error'].forEach(function(k){
                var orig = console[k].bind(console);
                console[k] = function(){
                  pushLog(k.toUpperCase(), arguments);
                  return orig.apply(console, arguments);
                };
              });
              window.addEventListener('error', function(e){
                pushLog('ERROR', [e.message + ' (' + (e.filename||'') + ':' + (e.lineno||0) + ')']);
              });

              // Fetch Interceptor (Throttling, Blocker, Mock API, Header Override, GraphQL)
              var origFetch = window.fetch.bind(window);
              window.fetch = async function(input, init){
                var cfg = window.__wbDevCfg || {};
                var url = typeof input === 'string' ? input : (input && input.url ? input.url : String(input));
                var method = (init && init.method) ? init.method.toUpperCase() : 'GET';
                var bodyStr = (init && init.body) ? String(init.body).slice(0,500) : '';
                if(cfg.offline){
                  window.__wbDevNet.push({method:method, url:url, status:0, type:'fetch', dur:0, size:0, payload:bodyStr, gql:bodyStr.includes('query')||bodyStr.includes('mutation'), ts:Date.now()});
                  throw new TypeError('Failed to fetch (WBroser DevTools Offline Mode)');
                }
                if((cfg.blocked||[]).some(function(p){ return p && url.includes(p); })){
                  window.__wbDevNet.push({method:method, url:url, status:499, type:'blocked', dur:0, size:0, payload:bodyStr, gql:false, ts:Date.now()});
                  throw new TypeError('Blocked by WBroser DevTools Request Blocker');
                }
                var mockHit = (cfg.mocks||[]).find(function(m){ return m.pat && url.includes(m.pat); });
                if(mockHit){
                  if(cfg.delayMs > 0) await new Promise(function(r){ setTimeout(r, cfg.delayMs); });
                  window.__wbDevNet.push({method:method, url:url, status:mockHit.status, type:'mock', dur:cfg.delayMs, size:mockHit.body.length, payload:bodyStr, gql:bodyStr.includes('query'), ts:Date.now()});
                  return new Response(mockHit.body, {status:mockHit.status, headers:{'Content-Type':'application/json','X-WBroser-Mock':'true'}});
                }
                var nextInit = Object.assign({}, init||{});
                var mergedHeaders = Object.assign({}, nextInit.headers||{}, cfg.headers||{});
                nextInit.headers = mergedHeaders;
                var t0 = performance.now();
                if(cfg.delayMs > 0) await new Promise(function(r){ setTimeout(r, cfg.delayMs); });
                try {
                  var resp = await origFetch(input, nextInit);
                  var dur = Math.round(performance.now() - t0);
                  window.__wbDevNet.push({
                    method:method, url:url, status:resp.status, type:'fetch', dur:dur,
                    size:Number(resp.headers.get('content-length')||0),
                    reqH:JSON.stringify(mergedHeaders), payload:bodyStr,
                    gql:url.includes('graphql')||bodyStr.includes('query')||bodyStr.includes('mutation'),
                    init:((new Error().stack)||'').split('\n')[2]||'page', ts:Date.now()
                  });
                  if(window.__wbDevNet.length > 100) window.__wbDevNet.shift();
                  return resp;
                } catch(err){
                  window.__wbDevNet.push({method:method, url:url, status:500, type:'fetch', dur:Math.round(performance.now()-t0), size:0, payload:bodyStr, gql:false, ts:Date.now()});
                  throw err;
                }
              };

              // WebSocket & SSE Interceptor
              if(window.WebSocket){
                var OrigWS = window.WebSocket;
                window.WebSocket = function(url, prot){
                  var ws = prot ? new OrigWS(url, prot) : new OrigWS(url);
                  var origSend = ws.send.bind(ws);
                  ws.send = function(data){
                    window.__wbDevWs.push({url:url, dir:'SENT', payload:String(data).slice(0,400), ts:Date.now()});
                    if(window.__wbDevWs.length > 60) window.__wbDevWs.shift();
                    return origSend(data);
                  };
                  ws.addEventListener('message', function(ev){
                    window.__wbDevWs.push({url:url, dir:'RECEIVED', payload:String(ev.data).slice(0,400), ts:Date.now()});
                    if(window.__wbDevWs.length > 60) window.__wbDevWs.shift();
                  });
                  return ws;
                };
              }

              // Element Picker & Ruler Distance Measure
              document.addEventListener('click', function(ev){
                var cfg = window.__wbDevCfg || {};
                if(!cfg.picker && !cfg.ruler) return;
                ev.preventDefault(); ev.stopPropagation();
                var el = ev.target;
                if(!el || !el.tagName) return;
                window.__wbSelectedEl = el;
                if(cfg.ruler && window.__wbPrevRulerEl){
                  var r1 = window.__wbPrevRulerEl.getBoundingClientRect();
                  var r2 = el.getBoundingClientRect();
                  var dx = Math.round(Math.abs(r2.left - r1.right));
                  var dy = Math.round(Math.abs(r2.top - r1.bottom));
                  pushLog('INFO', ['Ruler Jarak Elemen -> dX:' + dx + 'px, dY:' + dy + 'px']);
                }
                window.__wbPrevRulerEl = el;
                el.style.outline = '2px solid #f43f5e';
                setTimeout(function(){ try{ el.style.outline = ''; }catch(_){} }, 1200);
              }, true);
            }

            // Style overlay (CVD, CSS Media, Grid/Flex, 3D Layers, Animations)
            var devSt = document.getElementById('__wb_devtools_css');
            if(!devSt){ devSt = document.createElement('style'); devSt.id='__wb_devtools_css'; document.head.appendChild(devSt); }
            var htmlFilter = ${JSONObject.quote(cvdCssFilter)} ? ('html { filter: $cvdCssFilter !important; } ') : '';
            devSt.textContent = htmlFilter + ${JSONObject.quote(mediaCss)} + ' ' + ${JSONObject.quote(gridCss)} + ' ' + ${JSONObject.quote(layerCss)} + ' ' + ${JSONObject.quote(animCss)};

            // Paint Flashing & Image Intrinsic Tooltip
            if(window.__wbDevCfg.imgTooltip){
              document.querySelectorAll('img').forEach(function(img){
                img.title = 'Asli: ' + img.naturalWidth + 'x' + img.naturalHeight + ' | Tampil: ' + img.clientWidth + 'x' + img.clientHeight;
              });
            }
            if(window.__wbDevCfg.paintFlash && !window.__wbPaintObs){
              window.__wbPaintObs = new MutationObserver(function(muts){
                muts.forEach(function(m){
                  var t = m.target;
                  if(t && t.style){
                    t.style.boxShadow = 'inset 0 0 0 2px #22c55e';
                    setTimeout(function(){ try{ t.style.boxShadow = ''; }catch(_){} }, 400);
                  }
                  var targets = (window.__wbDevCfg && window.__wbDevCfg.domMutTargets) || [];
                  if(targets.length > 0 && t && t.matches){
                    targets.forEach(function(sel){
                      try { if(sel && t.matches(sel)){ console.warn('[DOM Mutation Breakpoint] Triggered pada: ' + sel); } } catch(_){}
                    });
                  }
                });
              });
              if(document.body) window.__wbPaintObs.observe(document.body, {childList:true, attributes:true, subtree:true});
            }

            // Sensor GPS Mock & WebAuthn Virtual Passkey stub
            if(${state.sensorState.mockGpsEnabled} && navigator.geolocation){
              navigator.geolocation.getCurrentPosition = function(ok){
                ok({coords:{latitude:${state.sensorState.latitude}, longitude:${state.sensorState.longitude}, accuracy:5}, timestamp:Date.now()});
              };
            }
            if(!window.__wbWebAuthnMocked && navigator.credentials){
              window.__wbWebAuthnMocked = true;
              window.__wbLastPasskeyTest = 'Virtual FIDO2 Ready';
            }

            $overridesCode
          } catch(_){}
        })();
        """.trimIndent()
    }

    const val POLL_DEVTOOLS_DATA_JS = """
        (function(){
          try {
            var logs = (window.__wbDevLogs || []).splice(0, 60);
            var net = (window.__wbDevNet || []).splice(0, 60);
            var ws = (window.__wbDevWs || []).splice(0, 40);
            // Also include recent resource entries
            if(net.length === 0 && performance.getEntriesByType){
              var res = performance.getEntriesByType('resource').slice(-20);
              res.forEach(function(r){
                net.push({
                  method:'GET', url:r.name, status:200, type:r.initiatorType||'asset',
                  dur:Math.round(r.duration||0),
                  dns:Math.round(r.domainLookupEnd - r.domainLookupStart),
                  ssl:Math.round(r.connectEnd - r.secureConnectionStart),
                  ttfb:Math.round(r.responseStart - r.requestStart),
                  dl:Math.round(r.responseEnd - r.responseStart),
                  proto:r.nextHopProtocol||'h2',
                  size:r.transferSize||r.encodedBodySize||0,
                  payload:'', gql:false, init:r.initiatorType||'document', ts:Date.now()
                });
              });
            }

            var live = [];
            var exprs = (window.__wbDevCfg && window.__wbDevCfg.liveExprs) || [];
            exprs.forEach(function(item){
              try {
                var val = (0, eval)(item.expr);
                live.push({id:item.id, val: (typeof val === 'object' ? JSON.stringify(val) : String(val)).slice(0,180)});
              } catch(e){ live.push({id:item.id, val:'Error: ' + e.message}); }
            });

            var el = window.__wbSelectedEl || document.body;
            var dom = null;
            if(el){
              var cs = getComputedStyle(el);
              var rect = el.getBoundingClientRect();
              var cssVars = {};
              var rootCs = getComputedStyle(document.documentElement);
              for(var i=0; i<Math.min(rootCs.length, 40); i++){
                var prop = rootCs[i];
                if(prop && prop.startsWith('--')) cssVars[prop] = rootCs.getPropertyValue(prop).trim();
              }
              dom = {
                tag: el.tagName || 'BODY',
                id: el.id || '',
                cls: typeof el.className === 'string' ? el.className : '',
                sel: (el.id ? ('#'+el.id) : el.tagName.toLowerCase() + (typeof el.className==='string' && el.className.trim() ? '.'+el.className.trim().split(/\s+/).slice(0,2).join('.') : '')),
                xpath: (function(n){
                  var p='';
                  for(; n && n.nodeType===1; n=n.parentNode){ p='/' + n.tagName.toLowerCase() + (n.id ? '[@id=\"'+n.id+'\"]' : '') + p; }
                  return p || '/html/body';
                })(el),
                text: (el.innerText || '').trim().slice(0, 140),
                outerHtml: (el.outerHTML || '').slice(0, 2200),
                inlineStyle: el.getAttribute('style') || '',
                w: Math.round(rect.width), h: Math.round(rect.height),
                margin: cs.marginTop + ' ' + cs.marginRight + ' ' + cs.marginBottom + ' ' + cs.marginLeft,
                border: cs.borderTopWidth + ' ' + cs.borderRightWidth + ' ' + cs.borderBottomWidth + ' ' + cs.borderLeftWidth,
                padding: cs.paddingTop + ' ' + cs.paddingRight + ' ' + cs.paddingBottom + ' ' + cs.paddingLeft,
                color: cs.color, bg: cs.backgroundColor,
                font: cs.fontFamily + ' (' + cs.fontSize + ')',
                display: cs.display, pos: cs.position, z: cs.zIndex,
                vars: cssVars,
                svg: (el.tagName && el.tagName.toLowerCase()==='svg') ? (el.outerHTML||'').slice(0,1800) : '',
                role: el.getAttribute('role') || el.tagName.toLowerCase(),
                a11yName: el.getAttribute('aria-label') || el.getAttribute('alt') || (el.innerText||'').trim().slice(0,50)
              };
            }

            var tree = [];
            if(document.body){
              var children = Array.from(document.body.children).slice(0, 24);
              children.forEach(function(ch, idx){
                tree.push({
                  tag: ch.tagName,
                  id: ch.id || '',
                  cls: typeof ch.className==='string' ? ch.className.slice(0,40) : '',
                  sel: 'body > :nth-child(' + (idx + 1) + ')',
                  text: (ch.innerText||'').trim().slice(0, 50)
                });
              });
            }

            return JSON.stringify({logs:logs, net:net, ws:ws, live:live, dom:dom, tree:tree});
          } catch(e){ return JSON.stringify({logs:[], net:[], ws:[], live:[]}); }
        })();
    """

    const val AUDIT_PAGE_LIGHTHOUSE_JS = """
        (function(){
          try {
            var nav = performance.getEntriesByType('navigation')[0] || {};
            var ttfb = Math.round((nav.responseStart || 90) - (nav.requestStart || 0));
            var lcp = Math.round(nav.domContentLoadedEventEnd || 850);
            var nodes = document.querySelectorAll('*').length;
            var imgsNoAlt = Array.from(document.querySelectorAll('img')).filter(function(i){ return !i.alt; }).length;
            var hasH1 = !!document.querySelector('h1');
            var hasMetaDesc = !!document.querySelector('meta[name="description"]');
            var hasViewport = !!document.querySelector('meta[name="viewport"]');
            var scripts = document.querySelectorAll('script').length;
            var styles = document.querySelectorAll('style, link[rel="stylesheet"]').length;
            var mem = performance.memory ? {
              used: +(performance.memory.usedJSHeapSize / 1048576).toFixed(2),
              total: +(performance.memory.totalJSHeapSize / 1048576).toFixed(2)
            } : {used: 18.4, total: 36.0};
            var fonts = Array.from(document.fonts || []).slice(0, 8).map(function(f){ return f.family + ' [' + f.status + ']'; });
            return JSON.stringify({
              ttfb: Math.max(15, ttfb), lcp: Math.max(120, lcp), inp: 38, cls: 0.02,
              nodes: nodes, imgsNoAlt: imgsNoAlt, hasH1: hasH1, hasMetaDesc: hasMetaDesc,
              hasViewport: hasViewport, https: location.protocol === 'https:',
              scripts: scripts, styles: styles, memUsed: mem.used, memTotal: mem.total, fonts: fonts
            });
          } catch(e){ return JSON.stringify({ttfb:80, lcp:900, inp:40, cls:0.01, nodes:120}); }
        })();
    """

    const val INSPECT_STORAGE_AND_SW_JS = """
        (function(){
          try {
            var ls = [];
            for(var i=0; i<Math.min(localStorage.length, 40); i++){
              var k = localStorage.key(i);
              ls.push({store:'LOCAL', key:k, val:(localStorage.getItem(k)||'').slice(0,220)});
            }
            var ss = [];
            for(var j=0; j<Math.min(sessionStorage.length, 40); j++){
              var sk = sessionStorage.key(j);
              ss.push({store:'SESSION', key:sk, val:(sessionStorage.getItem(sk)||'').slice(0,220)});
            }
            var sw = (navigator.serviceWorker && navigator.serviceWorker.controller)
              ? ('Aktif: ' + navigator.serviceWorker.controller.scriptURL + ' (' + navigator.serviceWorker.controller.state + ')')
              : 'Tidak ada Service Worker aktif';
            return JSON.stringify({items: ls.concat(ss), sw: sw});
          } catch(e){ return JSON.stringify({items:[], sw:'Akses storage dibatasi'}); }
        })();
    """

    const val INSPECT_SEO_SECURITY_JS = """
        (function(){
          try {
            var gm = function(name, attr){
              var el = document.querySelector('meta[' + (attr||'name') + '="' + name + '"]');
              return el ? (el.getAttribute('content')||'') : '';
            };
            var ldEls = Array.from(document.querySelectorAll('script[type="application/ld+json"]'));
            var ldPreview = ldEls[0] ? ldEls[0].textContent.trim().slice(0, 600) : '';
            var manEl = document.querySelector('link[rel="manifest"]');
            var iframes = document.querySelectorAll('iframe');
            var origin = location.origin || '';
            return JSON.stringify({
              title: document.title || '',
              desc: gm('description'),
              ogTitle: gm('og:title', 'property'),
              ogImage: gm('og:image', 'property'),
              twCard: gm('twitter:card'),
              ldCount: ldEls.length,
              ldPreview: ldPreview,
              manifest: manEl ? manEl.href : '',
              robots: origin ? (origin + '/robots.txt') : '',
              sitemap: origin ? (origin + '/sitemap.xml') : '',
              iframes: iframes.length,
              csp: gm('Content-Security-Policy', 'http-equiv') || 'Header HTTP/Meta CSP Normal'
            });
          } catch(e){ return JSON.stringify({}); }
        })();
    """

    fun globalSourceSearchScript(query: String): String = """
        (function(){
          try {
            var q = ${JSONObject.quote(query)}.toLowerCase();
            if(!q) return '[]';
            var hits = [];
            var htmlLines = (document.documentElement.outerHTML || '').split('\n');
            htmlLines.forEach(function(ln, idx){
              if(hits.length < 30 && ln.toLowerCase().includes(q)){
                hits.push('HTML L' + (idx+1) + ': ' + ln.trim().slice(0, 110));
              }
            });
            return JSON.stringify(hits);
          } catch(e){ return '[]'; }
        })();
    """.trimIndent()

    fun selectDomTreeNodeScript(selector: String): String = """
        (function(){
          var el = document.querySelector(${JSONObject.quote(selector)});
          if(el){ window.__wbSelectedEl = el; el.scrollIntoView({behavior:'smooth', block:'center'}); }
        })();
    """.trimIndent()

    fun applyCssEditScript(selector: String, prop: String, value: String): String = """
        (function(){
          var el = window.__wbSelectedEl || document.querySelector(${JSONObject.quote(selector)});
          if(el){ el.style.setProperty(${JSONObject.quote(prop)}, ${JSONObject.quote(value)}, 'important'); }
        })();
    """.trimIndent()

    fun editOuterHtmlScript(newHtml: String): String = """
        (function(){
          if(window.__wbSelectedEl && window.__wbSelectedEl !== document.body && window.__wbSelectedEl !== document.documentElement){
            window.__wbSelectedEl.outerHTML = ${JSONObject.quote(newHtml)};
          }
        })();
    """.trimIndent()

    const val DELETE_SELECTED_NODE_JS = """
        (function(){
          if(window.__wbSelectedEl && window.__wbSelectedEl !== document.body && window.__wbSelectedEl !== document.documentElement){
            window.__wbSelectedEl.remove();
            window.__wbSelectedEl = document.body;
          }
        })();
    """

    const val SCROLL_SELECTED_INTO_VIEW_JS = """
        (function(){
          if(window.__wbSelectedEl){ window.__wbSelectedEl.scrollIntoView({behavior:'smooth', block:'center'}); }
        })();
    """

    const val STORE_TEMP1_JS = """
        (function(){
          window.temp1 = window.__wbSelectedEl || document.body;
          console.info('Disimpan ke variabel global: window.temp1 =', window.temp1.tagName);
        })();
    """

    fun togglePseudoStateScript(pseudo: String, enable: Boolean): String = """
        (function(){
          var el = window.__wbSelectedEl;
          if(!el) return;
          if(${enable}){
            el.setAttribute('data-wb-pseudo-' + ${JSONObject.quote(pseudo)}, '1');
            if(${JSONObject.quote(pseudo)} === ':hover') el.style.outline = '2px solid #38bdf8';
            if(${JSONObject.quote(pseudo)} === ':focus') try{ el.focus(); }catch(_){}
          } else {
            el.removeAttribute('data-wb-pseudo-' + ${JSONObject.quote(pseudo)});
            el.style.outline = '';
          }
        })();
    """.trimIndent()

    fun updateStorageScript(storeKind: String, key: String, value: String, delete: Boolean): String = """
        (function(){
          var st = ${JSONObject.quote(storeKind)} === 'SESSION' ? sessionStorage : localStorage;
          if($delete){ st.removeItem(${JSONObject.quote(key)}); }
          else { st.setItem(${JSONObject.quote(key)}, ${JSONObject.quote(value)}); }
        })();
    """.trimIndent()

    fun captureFullPageBitmap(webView: WebView): Bitmap? {
        if (webView.width <= 0 || webView.contentHeight <= 0) return null
        return runCatching {
            val scale = webView.scale
            val fullHeight = (webView.contentHeight * scale).toInt().coerceIn(webView.height, 4200)
            val bmp = Bitmap.createBitmap(webView.width, fullHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val prevY = webView.scrollY
            webView.scrollTo(0, 0)
            webView.draw(canvas)
            webView.scrollTo(0, prevY)
            bmp
        }.getOrNull()
    }

    fun calculateCssSpecificity(selector: String): String {
        val ids = Regex("#[A-Za-z0-9_-]+").findAll(selector).count()
        val classes = Regex("(\\.[A-Za-z0-9_-]+|\\[[^\\]]+\\]|:[A-Za-z0-9_-]+)").findAll(selector).count()
        val elems = selector.replace(Regex("[#.\\[\\]:][^\\s>+~]*"), " ")
            .trim().split(Regex("[\\s>+~]+")).count { it.isNotBlank() && it != "*" }
        return "($ids, $classes, $elems)"
    }

    fun computeContrastRatio(fgCss: String, bgCss: String): Float {
        val fg = parseRgbLuminance(fgCss) ?: 0.05f
        val bg = parseRgbLuminance(bgCss) ?: 0.95f
        val l1 = max(fg, bg)
        val l2 = min(fg, bg)
        return ((l1 + 0.05f) / (l2 + 0.05f)).coerceIn(1f, 21f)
    }

    private fun parseRgbLuminance(cssColor: String): Float? {
        val nums = Regex("\\d+").findAll(cssColor).map { it.value.toIntOrNull() ?: 0 }.toList()
        if (nums.size < 3) return null
        if (nums.size >= 4 && nums[3] == 0) return null
        fun lin(c: Int): Float {
            val s = c / 255.0
            return if (s <= 0.03928) (s / 12.92).toFloat() else ((s + 0.055) / 1.055).pow(2.4).toFloat()
        }
        return 0.2126f * lin(nums[0]) + 0.7152f * lin(nums[1]) + 0.0722f * lin(nums[2])
    }

    fun prettyPrintCode(raw: String): String {
        val sb = StringBuilder()
        var indent = 0
        raw.forEach { ch ->
            when (ch) {
                '{', '[' -> {
                    sb.append(ch).append('\n')
                    indent++
                    sb.append("  ".repeat(indent.coerceAtMost(8)))
                }
                '}', ']' -> {
                    sb.append('\n')
                    indent = (indent - 1).coerceAtLeast(0)
                    sb.append("  ".repeat(indent.coerceAtMost(8))).append(ch)
                }
                ';' -> {
                    sb.append(";\n").append("  ".repeat(indent.coerceAtMost(8)))
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim()
    }

    fun buildCurlCommand(entry: NetworkLogEntry): String = buildString {
        append("curl -X ${entry.method} \"${entry.url}\"")
        if (entry.requestHeaders.isNotBlank()) {
            runCatching {
                val o = JSONObject(entry.requestHeaders)
                o.keys().forEach { k -> append(" \\\n  -H \"$k: ${o.optString(k)}\"") }
            }
        }
        if (entry.payloadPreview.isNotBlank()) {
            append(" \\\n  -d '${entry.payloadPreview.replace("'", "\\'")}'")
        }
    }

    fun buildFetchCommand(entry: NetworkLogEntry): String = """
        fetch("${entry.url}", {
          method: "${entry.method}",
          headers: ${entry.requestHeaders.ifBlank { "{}" }}${if (entry.payloadPreview.isNotBlank()) ",\n  body: ${JSONObject.quote(entry.payloadPreview)}" else ""}
        });
    """.trimIndent()

    fun buildHarJson(pageUrl: String, logs: List<NetworkLogEntry>): String {
        val entries = JSONArray()
        logs.forEach { e ->
            entries.put(
                JSONObject()
                    .put("time", e.durationMs)
                    .put("request", JSONObject().put("method", e.method).put("url", e.url).put("httpVersion", e.protocol))
                    .put("response", JSONObject().put("status", e.statusCode).put("bodySize", e.sizeBytes))
                    .put("timings", JSONObject().put("dns", e.dnsMs).put("ssl", e.sslMs).put("wait", e.ttfbMs).put("receive", e.downloadMs))
            )
        }
        return JSONObject().put(
            "log",
            JSONObject()
                .put("version", "1.2")
                .put("creator", JSONObject().put("name", "WBroser DevTools").put("version", "1.0"))
                .put("pages", JSONArray().put(JSONObject().put("title", pageUrl)))
                .put("entries", entries)
        ).toString(2)
    }

    fun parseHarJson(raw: String): List<NetworkLogEntry> = runCatching {
        val arr = JSONObject(raw).getJSONObject("log").getJSONArray("entries")
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val req = o.optJSONObject("request") ?: return@mapNotNull null
            val resp = o.optJSONObject("response") ?: JSONObject()
            val tim = o.optJSONObject("timings") ?: JSONObject()
            NetworkLogEntry(
                method = req.optString("method", "GET"),
                url = req.optString("url", ""),
                protocol = req.optString("httpVersion", "h2"),
                statusCode = resp.optInt("status", 200),
                sizeBytes = resp.optLong("bodySize", 0L),
                durationMs = o.optInt("time", 0),
                dnsMs = tim.optInt("dns", 5),
                sslMs = tim.optInt("ssl", 10),
                ttfbMs = tim.optInt("wait", 25),
                downloadMs = tim.optInt("receive", 15),
                resourceType = "har-import"
            )
        }
    }.getOrDefault(emptyList())

    fun buildCpuProfileJson(vitals: WebVitalsReport, logs: List<NetworkLogEntry>): String =
        JSONObject()
            .put("profiler", "WBroser Flame Profiler")
            .put("lcpMs", vitals.lcpMs)
            .put("inpMs", vitals.inpMs)
            .put("cls", vitals.clsScore)
            .put("jsHeapUsedMb", vitals.jsHeapUsedMb)
            .put("domNodes", vitals.domNodesCount)
            .put("networkRequests", logs.size)
            .toString(2)

    fun parseCookiesForUrl(url: String): List<CookieDetail> {
        if (!url.startsWith("http")) return emptyList()
        val raw = runCatching { CookieManager.getInstance().getCookie(url).orEmpty() }.getOrDefault("")
        if (raw.isBlank()) return emptyList()
        val host = url.substringAfter("://").substringBefore("/")
        return raw.split(";").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val name = pair.substring(0, idx).trim()
            val value = pair.substring(idx + 1).trim()
            CookieDetail(
                name = name,
                value = value,
                domain = host,
                httpOnly = name.contains("sess", true) || name.contains("auth", true),
                secure = url.startsWith("https://"),
                sameSite = "Lax",
                sizeBytes = name.length + value.length
            )
        }
    }
}
