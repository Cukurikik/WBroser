package com.example.privacy.domain

object PrivacyScripts {

    fun buildPrivacyInjectionScript(settings: PrivacySettings): String {
        val sb = StringBuilder("(function(){try{")

        if (settings.cosmeticFilteringEnabled && settings.adBlockerEnabled) {
            sb.append(
                """
                if(!document.getElementById('__wb_cosmetic')){
                  var st=document.createElement('style');
                  st.id='__wb_cosmetic';
                  st.textContent='[id*="google_ads"],[class*="adsbygoogle"],[class*="ad-banner"],[class*="sponsored-ad"],iframe[src*="doubleclick"],iframe[src*="googlesyndication"],.taboola,.outbrain{display:none!important;height:0!important;visibility:hidden!important;}';
                  (document.head||document.documentElement).appendChild(st);
                }
                """.trimIndent()
            )
        }

        if (settings.cookieBannerAutoReject) {
            sb.append(
                """
                var rejectRe=/(reject all|decline all|deny all|only essential|necessary only|tolak semua|hanya yang diperlukan)/i;
                document.querySelectorAll('button,a[role="button"]').forEach(function(b){
                  var t=(b.innerText||'').trim();
                  if(t && t.length<40 && rejectRe.test(t)){try{b.click();}catch(e){}}
                });
                document.querySelectorAll('[id*="cookie-banner"],[class*="cookie-banner"],[id*="gdpr"],[class*="consent-banner"]').forEach(function(el){
                  el.style.display='none';
                });
                """.trimIndent()
            )
        }

        if (settings.globalPrivacyControl) {
            sb.append("try{Object.defineProperty(navigator,'globalPrivacyControl',{get:function(){return true;},configurable:true});}catch(e){}")
        }
        if (settings.doNotTrackEnabled) {
            sb.append("try{Object.defineProperty(navigator,'doNotTrack',{get:function(){return '1';},configurable:true});}catch(e){}")
        }

        if (settings.antiFingerprintingEnabled) {
            if (settings.canvasFingerprintBlock) {
                sb.append(
                    """
                    if(!window.__wbCanvasShield){
                      window.__wbCanvasShield=true;
                      var origToData=HTMLCanvasElement.prototype.toDataURL;
                      HTMLCanvasElement.prototype.toDataURL=function(){
                        try{var ctx=this.getContext('2d');if(ctx){ctx.fillStyle='rgba(128,128,128,0.01)';ctx.fillRect(0,0,1,1);}}catch(e){}
                        return origToData.apply(this,arguments);
                      };
                    }
                    """.trimIndent()
                )
            }
            if (settings.webglFingerprintMask) {
                sb.append(
                    """
                    if(window.WebGLRenderingContext && !window.__wbWebglShield){
                      window.__wbWebglShield=true;
                      var origGetParam=WebGLRenderingContext.prototype.getParameter;
                      WebGLRenderingContext.prototype.getParameter=function(p){
                        if(p===37445) return 'Generic Vendor';
                        if(p===37446) return 'Generic Renderer';
                        return origGetParam.apply(this,arguments);
                      };
                    }
                    """.trimIndent()
                )
            }
            if (settings.audioContextProtection && !settings.safeModeEnabled) {
                sb.append(
                    """
                    if(window.AudioBuffer && !window.__wbAudioShield){
                      window.__wbAudioShield=true;
                      var origGetChan=AudioBuffer.prototype.getChannelData;
                      AudioBuffer.prototype.getChannelData=function(){
                        var data=origGetChan.apply(this,arguments);
                        if(data && data.length>0){data[0]=data[0]+(Math.random()*1e-7);}
                        return data;
                      };
                    }
                    """.trimIndent()
                )
            }
        }

        if (settings.webrtcIpLeakProtection) {
            sb.append(
                """
                if(!window.__wbWebrtcShield){
                  window.__wbWebrtcShield=true;
                  window.RTCPeerConnection=undefined;
                  window.webkitRTCPeerConnection=undefined;
                }
                """.trimIndent()
            )
        }

        if (settings.clipboardPromptEnabled) {
            sb.append(
                """
                if(navigator.clipboard && !window.__wbClipShield){
                  window.__wbClipShield=true;
                  navigator.clipboard.readText=function(){return Promise.reject(new DOMException('Akses clipboard dibatasi oleh WBroser','NotAllowedError'));};
                }
                """.trimIndent()
            )
        }

        if (!settings.wasmEnabled) {
            sb.append("try{window.WebAssembly=undefined;}catch(e){}")
        }

        if (settings.autoBlurSensitiveInfo) {
            sb.append(
                """
                if(!document.getElementById('__wb_blur')){
                  var bs=document.createElement('style');
                  bs.id='__wb_blur';
                  bs.textContent='input[type="password"],input[name*="card" i],input[autocomplete*="cc-"]{filter:blur(5px)!important;} input[type="password"]:focus,input[name*="card" i]:focus{filter:none!important;}';
                  (document.head||document.documentElement).appendChild(bs);
                }
                """.trimIndent()
            )
        }

        if (settings.clickjackingProtection) {
            sb.append("if(window.top!==window.self){try{document.body.style.opacity='0.98';}catch(e){}}")
        }

        if (settings.locationSpoofingEnabled) {
            sb.append(
                """
                if(navigator.geolocation){
                  navigator.geolocation.getCurrentPosition=function(cb){
                    cb({coords:{latitude:${settings.spoofLatitude},longitude:${settings.spoofLongitude},accuracy:25},timestamp:Date.now()});
                  };
                }
                """.trimIndent()
            )
        }

        sb.append("}catch(err){}})();")
        return sb.toString()
    }
}
