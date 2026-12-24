package com.example.util

import org.json.JSONObject

object WebPageScripts {

    fun setAudioMutedScript(muted: Boolean): String = """
        (function() {
          window.__wbroserMuted = $muted;
          var apply = function() {
            document.querySelectorAll('audio, video').forEach(function(el) {
              el.muted = $muted;
            });
          };
          apply();
          if (!window.__wbroserMuteHook) {
            window.__wbroserMuteHook = true;
            setInterval(function() {
              if (window.__wbroserMuted !== undefined) {
                document.querySelectorAll('audio, video').forEach(function(el) {
                  if (el.muted !== window.__wbroserMuted) el.muted = window.__wbroserMuted;
                });
              }
            }, 1200);
          }
        })();
    """.trimIndent()

    val DETECT_AUDIO_PLAYING: String = """
        (function() {
          var playing = false;
          document.querySelectorAll('audio, video').forEach(function(el) {
            if (!el.paused && !el.ended && el.readyState > 2) playing = true;
          });
          return playing ? '1' : '0';
        })();
    """.trimIndent()

    val DETECT_READER_ARTICLE: String = """
        (function() {
          var article = document.querySelector('article, main, [role="main"]');
          var pCount = (article || document.body).querySelectorAll('p').length;
          var textLen = ((article || document.body).innerText || '').trim().length;
          return (pCount >= 4 && textLen >= 900) ? '1' : '0';
        })();
    """.trimIndent()

    val EXTRACT_READER_JSON: String = """
        (function() {
          try {
            var root = document.querySelector('article') || document.querySelector('main') || document.querySelector('[role="main"]') || document.body;
            var h1 = document.querySelector('h1');
            var title = (h1 ? h1.innerText : document.title || '').trim();
            var authorEl = document.querySelector('[rel="author"], .author, meta[name="author"]');
            var byline = authorEl ? (authorEl.content || authorEl.innerText || '').trim() : '';
            var blocks = [];
            var nodes = root.querySelectorAll('h2, h3, p, blockquote');
            for (var i = 0; i < nodes.length && blocks.length < 180; i++) {
              var el = nodes[i];
              var tag = el.tagName.toLowerCase();
              var txt = (el.innerText || '').replace(/\s+/g, ' ').trim();
              if (!txt || txt.length < 25) continue;
              if (el.closest('nav, footer, aside, header, .ad, .ads, .advertisement, .sidebar')) continue;
              if (tag === 'h2' || tag === 'h3') {
                blocks.push({ t: 'h', l: tag === 'h2' ? 2 : 3, x: txt });
              } else if (tag === 'blockquote') {
                blocks.push({ t: 'q', x: txt });
              } else {
                blocks.push({ t: 'p', x: txt });
              }
            }
            if (blocks.length === 0) {
              var fallbackText = (document.body.innerText || '').split('\n').map(function(s){return s.trim();}).filter(function(s){return s.length > 40;}).slice(0, 40);
              fallbackText.forEach(function(s) { blocks.push({ t: 'p', x: s }); });
            }
            return JSON.stringify({
              title: title || location.hostname,
              byline: byline,
              siteName: location.hostname.replace(/^www\./, ''),
              blocks: blocks
            });
          } catch (e) {
            return JSON.stringify({ title: document.title || '', byline: '', siteName: location.hostname, blocks: [] });
          }
        })();
    """.trimIndent()

    fun setCaretBrowsingScript(enabled: Boolean): String = """
        (function() {
          document.body.contentEditable = $enabled ? 'false' : 'inherit';
          document.designMode = 'off';
          if ($enabled) {
            var style = document.getElementById('__wb_caret');
            if (!style) {
              style = document.createElement('style');
              style.id = '__wb_caret';
              style.textContent = '*:focus { outline: 2px solid #22D3EE !important; outline-offset: 2px !important; }';
              document.head.appendChild(style);
            }
            document.querySelectorAll('p,h1,h2,h3,a,li,span').forEach(function(el) {
              if (!el.hasAttribute('tabindex')) el.setAttribute('tabindex', '0');
            });
          } else {
            var s = document.getElementById('__wb_caret');
            if (s) s.remove();
          }
        })();
    """.trimIndent()

    fun setSpatialNavigationScript(enabled: Boolean): String = """
        (function() {
          if (window.__wbSpatialHandler) {
            document.removeEventListener('keydown', window.__wbSpatialHandler);
            window.__wbSpatialHandler = null;
          }
          if (!$enabled) return;
          window.__wbSpatialHandler = function(e) {
            if (['ArrowDown','ArrowUp','ArrowLeft','ArrowRight'].indexOf(e.key) === -1) return;
            var tag = (document.activeElement && document.activeElement.tagName || '').toLowerCase();
            if (tag === 'input' || tag === 'textarea' || tag === 'select') return;
            var items = Array.prototype.slice.call(document.querySelectorAll('a[href], button, [role="button"], input, [tabindex="0"]'))
              .filter(function(el){ var r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; });
            if (!items.length) return;
            var idx = items.indexOf(document.activeElement);
            var next = (e.key === 'ArrowDown' || e.key === 'ArrowRight') ? (idx + 1) % items.length : (idx - 1 + items.length) % items.length;
            e.preventDefault();
            items[next].focus();
            items[next].scrollIntoView({ behavior: 'smooth', block: 'center' });
          };
          document.addEventListener('keydown', window.__wbSpatialHandler);
        })();
    """.trimIndent()

    fun setSmoothScrollScript(enabled: Boolean): String = """
        (function() {
          document.documentElement.style.scrollBehavior = $enabled ? 'smooth' : 'auto';
        })();
    """.trimIndent()

    val CLEAR_FIND_HIGHLIGHTS: String = """
        (function() {
          document.querySelectorAll('mark.__wb_find').forEach(function(m) {
            var p = m.parentNode;
            if (p) {
              p.replaceChild(document.createTextNode(m.textContent), m);
              p.normalize();
            }
          });
          window.__wbMatches = [];
          window.__wbMatchIdx = 0;
        })();
    """.trimIndent()

    fun findInPageAdvancedScript(query: String, caseSensitive: Boolean, useRegex: Boolean): String {
        val escaped = JSONObject.quote(query)
        return """
        (function() {
          document.querySelectorAll('mark.__wb_find').forEach(function(m) {
            var p = m.parentNode;
            if (p) { p.replaceChild(document.createTextNode(m.textContent), m); p.normalize(); }
          });
          window.__wbMatches = [];
          window.__wbMatchIdx = 0;
          var q = $escaped;
          if (!q) return JSON.stringify({ count: 0, idx: 0, markers: [] });
          var flags = $caseSensitive ? 'g' : 'gi';
          var re;
          try {
            var pattern = $useRegex ? q : q.replace(/[.*+?^${'$'}{}()|[\]\\]/g, '\\${'$'}&');
            re = new RegExp(pattern, flags);
          } catch (err) {
            return JSON.stringify({ count: 0, idx: 0, markers: [], error: String(err.message || 'Regex tidak valid') });
          }
          var walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, null);
          var nodes = [];
          var n;
          while ((n = walker.nextNode())) {
            var pt = n.parentNode && n.parentNode.tagName ? n.parentNode.tagName.toLowerCase() : '';
            if (pt === 'script' || pt === 'style' || pt === 'noscript') continue;
            if (n.nodeValue && n.nodeValue.trim().length > 0) nodes.push(n);
          }
          var docH = Math.max(document.documentElement.scrollHeight, document.body.scrollHeight, 1);
          var marks = [];
          nodes.forEach(function(node) {
            var txt = node.nodeValue;
            re.lastIndex = 0;
            if (!re.test(txt)) return;
            re.lastIndex = 0;
            var frag = document.createDocumentFragment();
            var last = 0, match;
            var guard = 0;
            while ((match = re.exec(txt)) !== null && guard < 120) {
              guard++;
              if (match[0].length === 0) { re.lastIndex++; continue; }
              if (match.index > last) frag.appendChild(document.createTextNode(txt.slice(last, match.index)));
              var mk = document.createElement('mark');
              mk.className = '__wb_find';
              mk.style.background = '#FDE047';
              mk.style.color = '#0F172A';
              mk.style.borderRadius = '3px';
              mk.style.padding = '0 1px';
              mk.textContent = match[0];
              frag.appendChild(mk);
              marks.push(mk);
              last = match.index + match[0].length;
            }
            if (last < txt.length) frag.appendChild(document.createTextNode(txt.slice(last)));
            if (node.parentNode) node.parentNode.replaceChild(frag, node);
          });
          window.__wbMatches = marks.slice(0, 200);
          var markers = window.__wbMatches.map(function(m) {
            var r = m.getBoundingClientRect();
            return Math.min(1, Math.max(0, (r.top + window.scrollY) / docH));
          });
          if (window.__wbMatches.length > 0) {
            var first = window.__wbMatches[0];
            first.style.background = '#22D3EE';
            first.scrollIntoView({ behavior: 'smooth', block: 'center' });
          }
          return JSON.stringify({ count: window.__wbMatches.length, idx: window.__wbMatches.length > 0 ? 1 : 0, markers: markers });
        })();
        """.trimIndent()
    }

    fun stepFindMatchScript(forward: Boolean): String = """
        (function() {
          var arr = window.__wbMatches || [];
          if (!arr.length) return JSON.stringify({ count: 0, idx: 0 });
          var cur = window.__wbMatchIdx || 0;
          arr[cur].style.background = '#FDE047';
          cur = $forward ? (cur + 1) % arr.length : (cur - 1 + arr.length) % arr.length;
          window.__wbMatchIdx = cur;
          arr[cur].style.background = '#22D3EE';
          arr[cur].scrollIntoView({ behavior: 'smooth', block: 'center' });
          return JSON.stringify({ count: arr.length, idx: cur + 1 });
        })();
    """.trimIndent()

    val EXTRACT_HTML: String = "document.documentElement.outerHTML;"

    val EXTRACT_PLAIN_TEXT_JS: String = """
        (function(){
          try{
            return (document.body.innerText || '').replace(/\s+/g,' ').trim().slice(0,12000);
          }catch(e){return '';}
        })();
    """.trimIndent()

    val EXTRACT_MEDIA_LINKS_JS: String = """
        (function(){
          try{
            var out=[];
            var seen={};
            var add=function(u,kind){
              if(!u || !/^https?:/i.test(u) || seen[u]) return;
              seen[u]=true;
              var name=(u.split('?')[0].split('/').pop()||'file').slice(0,64);
              var ext=(name.indexOf('.')>-1?name.split('.').pop().toLowerCase():'');
              out.push({url:u,filename:name,ext:ext,kind:kind});
            };
            document.querySelectorAll('a[href]').forEach(function(a){
              var h=a.href||'';
              if(/\.(pdf|zip|rar|7z|doc|docx|mp3|mp4|csv|epub|apk)(\?|$)/i.test(h)) add(h,'Dokumen/Arsip');
            });
            document.querySelectorAll('img[src]').forEach(function(img){
              if((img.naturalWidth||0)>=120) add(img.src,'Gambar');
            });
            document.querySelectorAll('video source[src], video[src], audio source[src], audio[src]').forEach(function(m){
              add(m.src,'Video/Audio');
            });
            return JSON.stringify(out.slice(0,50));
          }catch(e){return '[]';}
        })();
    """.trimIndent()
}
