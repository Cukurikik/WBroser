package com.example.gpupro.domain

object GpuJsInjector {

    fun buildShimJs(settings: GpuProSettings): String {
        val maskRenderer = settings.maskDebugRendererInfo
        val disableWebgl2 = settings.forceWebgl1Fallback
        val powerPref = if (settings.powerSaveOverride) "low-power" else settings.powerPreference.value
        val preserveBuf = settings.preserveDrawingBuffer
        val desync = settings.desynchronizedLowLatency
        val willRead = settings.willReadFrequentlyHint
        val colorSpace = settings.colorSpace.value
        val wireframe = settings.wireframeDiagnosticMode
        val overdraw = settings.overdrawHeatmapMode
        val callTrace = settings.callTraceCaptureEnabled

        return """
(function() {
  try {
    if (!window.__wbroserGpuPro) {
      window.__wbroserGpuPro = { calls: 0, frameMs: 16.6, trace: [] };
      var origGetContext = HTMLCanvasElement.prototype.getContext;
      HTMLCanvasElement.prototype.getContext = function(type, attrs) {
        var cfg = window.__wbroserGpuCfg || {};
        if (cfg.disableWebgl2 && type === 'webgl2') {
          return null;
        }
        var next = Object.assign({}, attrs || {});
        if (type === 'webgl' || type === 'webgl2' || type === 'experimental-webgl') {
          if (cfg.powerPref && cfg.powerPref !== 'default') next.powerPreference = cfg.powerPref;
          if (cfg.preserveBuf) next.preserveDrawingBuffer = true;
          if (cfg.desync) next.desynchronized = true;
        }
        if (type === '2d') {
          if (cfg.willRead) next.willReadFrequently = true;
          if (cfg.colorSpace) next.colorSpace = cfg.colorSpace;
        }
        var ctx = origGetContext.call(this, type, next);
        if (ctx && (type === 'webgl' || type === 'webgl2')) {
          if (cfg.maskRenderer && ctx.getParameter) {
            var origParam = ctx.getParameter.bind(ctx);
            ctx.getParameter = function(p) {
              if (p === 0x9245) return 'WBroser Graphics Vendor';
              if (p === 0x9246) return 'WBroser Masked Renderer';
              return origParam(p);
            };
          }
          if (cfg.callTrace && ctx.drawElements) {
            var origDraw = ctx.drawElements.bind(ctx);
            ctx.drawElements = function(mode, count, tp, off) {
              window.__wbroserGpuPro.calls++;
              if (window.__wbroserGpuPro.trace.length < 24) {
                window.__wbroserGpuPro.trace.push('drawElements(' + count + ')');
              }
              return origDraw(mode, count, tp, off);
            };
          }
        }
        return ctx;
      };
    }

    window.__wbroserGpuCfg = {
      maskRenderer: $maskRenderer,
      disableWebgl2: $disableWebgl2,
      powerPref: '$powerPref',
      preserveBuf: $preserveBuf,
      desync: $desync,
      willRead: $willRead,
      colorSpace: '$colorSpace',
      callTrace: $callTrace
    };

    var styleId = '__wbroser_gpu_diag_style';
    var existing = document.getElementById(styleId);
    if (existing) existing.remove();
    if ($wireframe || $overdraw) {
      var st = document.createElement('style');
      st.id = styleId;
      var css = '';
      if ($wireframe) {
        css += 'canvas, * { outline: 1px solid rgba(140, 168, 255, 0.35) !important; }';
      }
      if ($overdraw) {
        css += 'div, section, article, canvas { background-color: rgba(220, 38, 38, 0.06) !important; }';
      }
      st.textContent = css;
      (document.head || document.documentElement).appendChild(st);
    }

    var last = performance.now();
    requestAnimationFrame(function(now) {
      var dt = now - last;
      if (dt > 0 && dt < 200) window.__wbroserGpuPro.frameMs = dt;
    });

    return JSON.stringify({
      ok: true,
      calls: window.__wbroserGpuPro.calls,
      frameMs: window.__wbroserGpuPro.frameMs,
      traceCount: window.__wbroserGpuPro.trace.length
    });
  } catch (e) {
    return JSON.stringify({ ok: false, err: String(e) });
  }
})();
        """.trimIndent()
    }
}
