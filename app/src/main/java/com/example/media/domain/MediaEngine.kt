package com.example.media.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.display.DisplayManager
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.Display
import android.view.InputDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

object MediaEngine {

    val EQ_FREQUENCIES_HZ = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    fun isMeteredNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        return cm.isActiveNetworkMetered
    }

    fun scanAudioOutputs(context: Context): List<AudioOutputInfo> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return emptyList()
        val list = mutableListOf(AudioOutputInfo(-1, "Otomatis (Sistem)", "Default"))
        am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).forEach { dev ->
            val typeLabel = when (dev.type) {
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker"
                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Headset Kabel"
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth"
                AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
                AudioDeviceInfo.TYPE_HDMI -> "HDMI / TV"
                else -> "Audio Out"
            }
            val name = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: typeLabel
            list.add(AudioOutputInfo(dev.id, "$name ($typeLabel)", typeLabel))
        }
        return list.distinctBy { it.id }
    }

    fun scanConnectedGamepads(): List<GamepadDeviceInfo> {
        val devices = mutableListOf<GamepadDeviceInfo>()
        InputDevice.getDeviceIds().forEach { id ->
            val dev = InputDevice.getDevice(id) ?: return@forEach
            val src = dev.sources
            val isPad = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (isPad) {
                val hasVib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dev.vibratorManager.vibratorIds.isNotEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    dev.vibrator.hasVibrator()
                }
                devices.add(
                    GamepadDeviceInfo(
                        id = dev.id,
                        name = dev.name ?: "Pengontrol Game #$id",
                        descriptor = dev.descriptor.orEmpty().take(12),
                        supportsRumble = hasVib
                    )
                )
            }
        }
        return devices
    }

    fun triggerGamepadHapticTest(context: Context) {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(140L)
        }
    }

    fun scanMediaDiagnostics(context: Context): MediaDiagnosticsSnapshot {
        val videoCodecs = linkedSetOf<String>()
        val audioCodecs = linkedSetOf<String>()
        var hasHwSecureDecoder = false
        var hasSwSecureDecoder = false
        runCatching {
            val all = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
            all.filter { !it.isEncoder }.forEach { info ->
                val isHw = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && info.isHardwareAccelerated
                val hwTag = if (isHw) "HW" else "SW"
                val nameSecure = info.name.contains(".secure", ignoreCase = true)
                info.supportedTypes.forEach { mime ->
                    if (mime.startsWith("video/", ignoreCase = true)) {
                        val secureCap = runCatching {
                            info.getCapabilitiesForType(mime)
                                .isFeatureSupported(MediaCodecInfo.CodecCapabilities.FEATURE_SecurePlayback)
                        }.getOrDefault(false)
                        if (secureCap || nameSecure) {
                            if (isHw) hasHwSecureDecoder = true else hasSwSecureDecoder = true
                        }
                    }
                    when {
                        mime.equals("video/av01", true) -> videoCodecs.add("AV1 ($hwTag)")
                        mime.equals("video/x-vnd.on2.vp9", true) -> videoCodecs.add("VP9 ($hwTag)")
                        mime.equals("video/hevc", true) -> videoCodecs.add("H.265/HEVC ($hwTag)")
                        mime.equals("video/avc", true) -> videoCodecs.add("H.264/AVC ($hwTag)")
                        mime.equals("audio/flac", true) -> audioCodecs.add("FLAC Lossless")
                        mime.equals("audio/opus", true) -> audioCodecs.add("Opus Hi-Res")
                        mime.equals("audio/ac3", true) || mime.equals("audio/eac3", true) -> audioCodecs.add("AC3/Dolby")
                        mime.equals("audio/mp4a-latm", true) -> audioCodecs.add("AAC-LC")
                    }
                }
            }
        }

        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val hdrTypes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            display?.hdrCapabilities?.supportedHdrTypes?.map {
                when (it) {
                    Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                    Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                    Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                    Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                    else -> "HDR"
                }
            }.orEmpty()
        } else emptyList()

        val wideColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            display?.isWideColorGamut == true
        } else false

        val drmLabel = when {
            hasHwSecureDecoder -> "Widevine L1 / Jalur Aman HW (Aktif)"
            hasSwSecureDecoder -> "Widevine L3 / Dekoder Aman Standar"
            else -> "Widevine L3 / Fallback"
        }

        return MediaDiagnosticsSnapshot(
            activeVideoCodecs = videoCodecs.toList().ifEmpty { listOf("H.264 (Default)") },
            activeAudioCodecs = audioCodecs.toList().ifEmpty { listOf("AAC / PCM") },
            hdrSupported = hdrTypes.isNotEmpty(),
            hdrTypesLabel = if (hdrTypes.isEmpty()) "SDR Standar" else hdrTypes.distinct().joinToString(" • "),
            wideColorGamut = wideColor,
            widevineStatus = drmLabel,
            meteredNetwork = isMeteredNetwork(context),
            audioOutputsCount = scanAudioOutputs(context).size,
            connectedGamepads = scanConnectedGamepads().size
        )
    }

    fun extractLocalMetadata(context: Context, uri: Uri, fallbackName: String): LocalMediaEntry {
        val mmr = MediaMetadataRetriever()
        var title = fallbackName.substringBeforeLast('.')
        var artist = "Artis Tidak Diketahui"
        var album = "File Lokal"
        var duration = 0L
        val mime = context.contentResolver.getType(uri).orEmpty().ifBlank { "audio/*" }
        val isVideo = mime.startsWith("video") || fallbackName.endsWith(".mp4", true) ||
            fallbackName.endsWith(".mkv", true) || fallbackName.endsWith(".webm", true)
        runCatching {
            mmr.setDataSource(context, uri)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { duration = it }
        }
        runCatching { mmr.release() }
        return LocalMediaEntry(
            uriString = uri.toString(),
            title = title,
            artist = artist,
            album = album,
            durationMs = duration,
            mimeType = mime,
            isVideo = isVideo
        )
    }

    fun parseSrtOrVttSubtitles(raw: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val clean = raw.replace("\r\n", "\n").replace('\r', '\n')
        val blocks = clean.split(Regex("\n\\s*\n"))
        val tsRegex = Regex("(\\d{1,2}:)?(\\d{2}):(\\d{2})[,.](\\d{3})\\s*-->\\s*(\\d{1,2}:)?(\\d{2}):(\\d{2})[,.](\\d{3})")
        blocks.forEach { block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val tsIdx = lines.indexOfFirst { tsRegex.containsMatchIn(it) }
            if (tsIdx >= 0 && tsIdx + 1 < lines.size) {
                val match = tsRegex.find(lines[tsIdx]) ?: return@forEach
                val start = parseTimestampSec(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4])
                val end = parseTimestampSec(match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8])
                val text = lines.drop(tsIdx + 1).joinToString("\n").replace(Regex("<[^>]+>"), "")
                if (text.isNotBlank()) {
                    cues.add(SubtitleCue(start, end, text))
                }
            }
        }
        return cues
    }

    private fun parseTimestampSec(hRaw: String, mRaw: String, sRaw: String, msRaw: String): Double {
        val h = hRaw.trim(':').toIntOrNull() ?: 0
        val m = mRaw.toIntOrNull() ?: 0
        val s = sRaw.toIntOrNull() ?: 0
        val ms = msRaw.toIntOrNull() ?: 0
        return h * 3600.0 + m * 60.0 + s + ms / 1000.0
    }

    fun decodeBase64DataUrlBitmap(rawJsResult: String): Bitmap? {
        val clean = runCatching { JSONObject("{\"v\":$rawJsResult}").getString("v") }
            .getOrDefault(rawJsResult.trim('"'))
        if (!clean.contains("base64,")) return null
        val b64 = clean.substringAfter("base64,")
        return runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    fun buildMediaInjectionScript(
        tabId: String,
        tabVolumePercent: Int,
        video: VideoEnhanceSettings,
        audio: AudioSettings,
        subtitle: SubtitleSettings,
        gaming: GamingSettings,
        isMetered: Boolean,
        resumeSec: Double?
    ): String {
        val effectiveGain = (tabVolumePercent / 100f) * (audio.globalBoostPercent / 100f)
        val brightnessCss = (100 + video.brightness).coerceIn(30, 200) / 100f
        val contrastCss = (video.contrast + if (video.aiSuperResolution) 18 else 0).coerceIn(50, 240) / 100f
        val saturateCss = (video.saturation + if (video.colorProfile == ColorProfileMode.DISPLAY_P3) 14 else 0).coerceIn(0, 250) / 100f
        val objectFit = when (video.aspectRatio) {
            AspectRatioMode.AUTO -> "contain"
            AspectRatioMode.RATIO_16_9 -> "cover"
            AspectRatioMode.RATIO_4_3 -> "fill"
            AspectRatioMode.RATIO_21_9 -> "cover"
        }
        val flipSign = if (video.videoFlipHorizontal) -1f else 1f
        val eqJson = JSONArray(audio.eqBandsDb).toString()
        val cuesJson = JSONArray(
            subtitle.externalCues.take(400).map { c ->
                JSONObject().put("s", c.startSec).put("e", c.endSec).put("t", c.text)
            }
        ).toString()
        val subColor = String.format("#%06X", (0xFFFFFF and subtitle.textColorHex.toInt()))
        val resumeTarget = resumeSec ?: -1.0

        return """
        (function(){
          try {
            window.__wbroserMediaCfg = {
              tabId: ${JSONObject.quote(tabId)},
              gain: $effectiveGain,
              eqDb: $eqJson,
              norm: ${audio.normalizationEnabled},
              mono: ${audio.monoMix},
              spatial: ${audio.spatial3dSurround},
              skipSilence: ${video.skipSilence},
              speed: ${video.playbackSpeed},
              pitch: ${video.pitchPreservation},
              audioOnly: ${video.audioOnlyMode},
              abEnabled: ${video.abLoopEnabled},
              abStart: ${video.abLoopStartSec},
              abEnd: ${video.abLoopEndSec},
              autoplay: ${JSONObject.quote(audio.autoplayPolicy.name)},
              disablePreload: ${isMetered && video.disablePreloadOnMetered},
              subSyncSec: ${subtitle.syncOffsetMs / 1000.0},
              dualSub: ${subtitle.dualSubtitleEnabled},
              preventVolHijack: ${audio.preventVolumeKeyHijack},
              resumeSec: $resumeTarget
            };

            // CSS Injection for Video EQ, Subtitles, Theater, Audio-Only & Orientation
            var st = document.getElementById('__wbroser_media_css');
            if(!st){ st = document.createElement('style'); st.id='__wbroser_media_css'; document.head.appendChild(st); }
            var glow = ${video.theaterGlow} ? 'box-shadow: 0 0 36px rgba(96,165,250,0.45) !important;' : '';
            var audioOnlyCss = ${video.audioOnlyMode} ? 'opacity: 0.04 !important;' : '';
            var theaterCss = ${video.theaterLayoutForce} ? 'video { width: 100vw !important; max-width: 100% !important; height: auto !important; }' : '';
            st.textContent =
              'video { filter: brightness($brightnessCss) contrast($contrastCss) saturate($saturateCss) !important; ' +
              'transform: scale(${video.videoZoom * flipSign}, ${video.videoZoom}) rotate(${video.videoRotateDeg}deg) !important; ' +
              'object-fit: $objectFit !important; ' + glow + audioOnlyCss + ' } ' +
              theaterCss +
              'video::cue { font-size: ${subtitle.fontSizeSp}px !important; color: $subColor !important; background: rgba(0,0,0,${subtitle.backgroundAlpha}) !important; font-weight: ${if (subtitle.boldText) "bold" else "normal"} !important; }';

            // Autoplay blocker hook once
            if(!window.__wbroserAutoplayHooked){
              window.__wbroserAutoplayHooked = true;
              var origPlay = HTMLMediaElement.prototype.play;
              HTMLMediaElement.prototype.play = function(){
                var pol = (window.__wbroserMediaCfg && window.__wbroserMediaCfg.autoplay) || 'SILENT_ONLY';
                var hasGesture = navigator.userActivation ? navigator.userActivation.hasBeenActive : true;
                if(!hasGesture && (pol === 'BLOCK_ALL' || (pol === 'SILENT_ONLY' && !this.muted && this.volume > 0))){
                  this.autoplay = false;
                  return Promise.reject(new DOMException('Blocked by WBroser Autoplay Guard', 'NotAllowedError'));
                }
                return origPlay.apply(this, arguments);
              };
            }

            // Prevent volume/media key hijacking
            if(${audio.preventVolumeKeyHijack} && !window.__wbroserKeyGuard){
              window.__wbroserKeyGuard = true;
              window.addEventListener('keydown', function(e){
                if(['AudioVolumeUp','AudioVolumeDown','AudioVolumeMute','MediaPlayPause','MediaTrackNext','MediaTrackPrevious'].includes(e.key)){
                  e.stopImmediatePropagation();
                }
              }, true);
            }

            // GIF hover-only controller
            if(${video.gifHoverToPlay}){
              document.querySelectorAll('img').forEach(function(img){
                if((img.src||'').toLowerCase().includes('.gif') && !img.dataset.wbGifPause){
                  img.dataset.wbGifPause = '1';
                  img.style.filter = 'grayscale(35%)';
                  img.title = 'Sentuh/hover untuk memutar GIF';
                }
              });
            }

            // MIDI built-in minimal WebAudio synthesizer helper
            if(${audio.builtInMidiSynth} && !window.__wbroserMidiPlay){
              window.__wbroserMidiPlay = function(freq, durMs){
                var Ctx = window.AudioContext || window.webkitAudioContext;
                if(!Ctx) return;
                var ctx = window.__wbAudioCtx || (window.__wbAudioCtx = new Ctx());
                var osc = ctx.createOscillator();
                var g = ctx.createGain();
                osc.type = 'triangle';
                osc.frequency.value = freq || 440;
                g.gain.setValueAtTime(0.18, ctx.currentTime);
                g.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + (durMs||300)/1000);
                osc.connect(g); g.connect(ctx.destination);
                osc.start(); osc.stop(ctx.currentTime + (durMs||300)/1000);
              };
            }

            // Attach WebAudio EQ + Gain + Compressor + SkipSilence + A-B Loop to media elements
            var mediaEls = document.querySelectorAll('video, audio');
            mediaEls.forEach(function(el){
              if(window.__wbroserMediaCfg.disablePreload) el.preload = 'none';
              try {
                el.playbackRate = window.__wbroserMediaCfg.speed;
                if('preservesPitch' in el) el.preservesPitch = window.__wbroserMediaCfg.pitch;
              } catch(_){}
              if(window.__wbroserMediaCfg.resumeSec > 3 && !el.dataset.wbResumed && el.duration > 10){
                el.dataset.wbResumed = '1';
                try { el.currentTime = Math.min(window.__wbroserMediaCfg.resumeSec, el.duration - 2); } catch(_){}
              }
              if(!el.dataset.wbGraphAttached){
                el.dataset.wbGraphAttached = '1';
                el.addEventListener('play', function(){
                  try {
                    var Ctx = window.AudioContext || window.webkitAudioContext;
                    if(!Ctx) return;
                    var ctx = window.__wbAudioCtx || (window.__wbAudioCtx = new Ctx({latencyHint: ${if (audio.webAudioLowLatency) "'interactive'" else "'playback'"}}));
                    if(ctx.state === 'suspended') ctx.resume();
                    var src = ctx.createMediaElementSource(el);
                    var gainNode = ctx.createGain();
                    gainNode.gain.value = window.__wbroserMediaCfg.gain;
                    var comp = ctx.createDynamicsCompressor();
                    if(!window.__wbroserMediaCfg.norm){ comp.threshold.value = 0; comp.ratio.value = 1; }
                    else { comp.threshold.value = -22; comp.ratio.value = 6; }
                    var freqs = [31,62,125,250,500,1000,2000,4000,8000,16000];
                    var last = src;
                    var filters = freqs.map(function(f, idx){
                      var b = ctx.createBiquadFilter();
                      b.type = (idx===0?'lowshelf':(idx===9?'highshelf':'peaking'));
                      b.frequency.value = f;
                      b.gain.value = (window.__wbroserMediaCfg.eqDb[idx] || 0);
                      last.connect(b);
                      last = b;
                      return b;
                    });
                    el.__wbGain = gainNode;
                    el.__wbFilters = filters;
                    last.connect(comp);
                    comp.connect(gainNode);
                    if(window.__wbroserMediaCfg.mono){ ctx.destination.channelCount = 1; }
                    gainNode.connect(ctx.destination);
                  } catch(_){}
                }, {once:true});
              } else if(el.__wbGain) {
                el.__wbGain.gain.value = window.__wbroserMediaCfg.gain;
                if(el.__wbFilters){
                  el.__wbFilters.forEach(function(b, idx){ b.gain.value = window.__wbroserMediaCfg.eqDb[idx] || 0; });
                }
              }
            });

            // A-B Loop & External Subtitle Overlay loop
            window.__wbExtCues = $cuesJson;
            if(!window.__wbLoopTimer){
              window.__wbLoopTimer = setInterval(function(){
                var cfg = window.__wbroserMediaCfg; if(!cfg) return;
                var v = document.querySelector('video, audio'); if(!v) return;
                if(cfg.abEnabled && cfg.abEnd > cfg.abStart && v.currentTime >= cfg.abEnd){
                  v.currentTime = cfg.abStart;
                }
                var subEl = document.getElementById('__wb_ext_sub_box');
                var cues = window.__wbExtCues || [];
                if(cues.length > 0){
                  var t = v.currentTime + (cfg.subSyncSec || 0);
                  var hit = cues.find(function(c){ return t >= c.s && t <= c.e; });
                  if(!subEl){
                    subEl = document.createElement('div');
                    subEl.id = '__wb_ext_sub_box';
                    subEl.style.cssText = 'position:fixed;bottom:76px;left:50%;transform:translateX(-50%);z-index:2147483647;padding:6px 12px;border-radius:8px;background:rgba(0,0,0,0.75);color:#fff;font-size:15px;text-align:center;max-width:88vw;pointer-events:none;';
                    document.body.appendChild(subEl);
                  }
                  subEl.style.display = hit ? 'block' : 'none';
                  if(hit){ subEl.textContent = cfg.dualSub ? (hit.t + ' [' + ${JSONObject.quote(subtitle.dualSubtitleLang)} + ']') : hit.t; }
                } else if(subEl) { subEl.style.display = 'none'; }
              }, 250);
            }
          } catch(_){}
        })();
        """.trimIndent()
    }

    const val PLAY_PAUSE_MEDIA_JS = """
        (function(){
          var m = document.querySelector('video, audio');
          if(!m) return '0';
          if(m.paused) { m.play(); return '1'; } else { m.pause(); return '2'; }
        })();
    """

    const val NEXT_TRACK_JS = """
        (function(){
          var nextBtn = document.querySelector('.ytp-next-button, [aria-label*="Next"], [title*="Next"], button[class*="next"]');
          if(nextBtn){ nextBtn.click(); return '1'; }
          var m = document.querySelector('video, audio');
          if(m && m.duration){ m.currentTime = Math.min(m.duration - 1, m.currentTime + 15); return '1'; }
          return '0';
        })();
    """

    fun seekToSecJs(sec: Double): String =
        "(function(){ var m = document.querySelector('video, audio'); if(m){ m.currentTime = ${sec.coerceAtLeast(0.0)}; } })();"

    fun stepFrameJs(forward: Boolean): String = """
        (function(){
          var v = document.querySelector('video');
          if(!v) return '0';
          v.pause();
          v.currentTime = Math.max(0, v.currentTime + (${if (forward) 0.0333 else -0.0333}));
          return '1';
        })();
    """.trimIndent()

    const val CAPTURE_VIDEO_FRAME_JS = """
        (function(){
          try {
            var v = document.querySelector('video');
            if(!v || !v.videoWidth) return '';
            var c = document.createElement('canvas');
            c.width = Math.min(v.videoWidth, 960);
            c.height = Math.round(c.width * (v.videoHeight / v.videoWidth));
            var ctx = c.getContext('2d');
            ctx.drawImage(v, 0, 0, c.width, c.height);
            return c.toDataURL('image/png');
          } catch(e){ return ''; }
        })();
    """

    const val INSPECT_MEDIA_STATE_JS = """
        (function(){
          try {
            var list = Array.from(document.querySelectorAll('video, audio'));
            var primary = list.find(function(x){ return !x.paused; }) || list[0];
            if(!primary) return JSON.stringify({hasMedia:false});
            var qual = primary.getVideoPlaybackQuality ? primary.getVideoPlaybackQuality() : null;
            var chapters = [];
            if(primary.textTracks){
              for(var i=0; i<primary.textTracks.length; i++){
                var tr = primary.textTracks[i];
                if(tr.kind === 'chapters' && tr.cues){
                  for(var j=0; j<tr.cues.length && j<15; j++){
                    chapters.push({label: tr.cues[j].text || ('Bab '+(j+1)), start: tr.cues[j].startTime});
                  }
                }
              }
            }
            return JSON.stringify({
              hasMedia: true,
              hasVideo: primary.tagName === 'VIDEO',
              isPlaying: !primary.paused && !primary.ended,
              currentTime: primary.currentTime || 0,
              duration: isFinite(primary.duration) ? primary.duration : 0,
              videoWidth: primary.videoWidth || 0,
              videoHeight: primary.videoHeight || 0,
              droppedFrames: qual ? (qual.droppedVideoFrames || 0) : 0,
              drmActive: !!(primary.mediaKeys),
              title: document.title || '',
              chapters: chapters
            });
          } catch(e){ return JSON.stringify({hasMedia:false}); }
        })();
    """

    const val EXTRACT_GALLERY_IMAGES_JS = """
        (function(){
          var imgs = Array.from(document.querySelectorAll('img'))
            .filter(function(i){ return i.naturalWidth >= 140 && i.src && i.src.startsWith('http'); })
            .map(function(i){ return i.src; });
          return JSON.stringify(Array.from(new Set(imgs)).slice(0, 40));
        })();
    """
}

class AmbientAudioSynthEngine {
    private var playJob: Job? = null
    private var activeTrack: AudioTrack? = null
    @Volatile
    private var channelVolumes: Map<AmbientChannel, Float> = emptyMap()

    fun updateChannels(scope: CoroutineScope, volumes: Map<AmbientChannel, Float>) {
        channelVolumes = volumes.filterValues { it > 0.02f }
        if (channelVolumes.isEmpty()) {
            stop()
            return
        }
        if (playJob?.isActive == true) return
        playJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val bufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch
            activeTrack = track
            track.play()
            val samples = ShortArray(1024)
            var brown = 0f
            var pink = 0f
            var phase = 0.0
            while (isActive && channelVolumes.isNotEmpty()) {
                val vols = channelVolumes
                for (i in samples.indices) {
                    val white = Random.nextFloat() * 2f - 1f
                    brown = (brown + 0.04f * white).coerceIn(-1f, 1f)
                    pink = 0.85f * pink + 0.15f * white
                    phase += 0.00018
                    if (phase > 2 * PI) phase -= 2 * PI
                    var mix = 0f
                    vols[AmbientChannel.RAIN]?.let { mix += pink * it * 0.45f }
                    vols[AmbientChannel.OCEAN]?.let {
                        val swell = (0.5f + 0.5f * sin(phase).toFloat())
                        mix += brown * swell * it * 0.65f
                    }
                    vols[AmbientChannel.FOREST]?.let { mix += brown * it * 0.35f + 0.08f * sin(phase * 14).toFloat() * it }
                    vols[AmbientChannel.WHITE_NOISE]?.let { mix += white * it * 0.25f }
                    vols[AmbientChannel.CAFE]?.let { mix += (brown * 0.5f + pink * 0.3f) * it * 0.4f }
                    samples[i] = (mix.coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(samples, 0, samples.size)
            }
            runCatching { track.stop(); track.release() }
            activeTrack = null
        }
    }

    fun stop() {
        channelVolumes = emptyMap()
        playJob?.cancel()
        playJob = null
        runCatching { activeTrack?.stop(); activeTrack?.release() }
        activeTrack = null
    }
}

class TabAudioRecorderEngine {
    private var recorder: MediaRecorder? = null
    private var currentPath: String? = null

    fun startRecording(context: Context): String? {
        stopRecording()
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "WBroserRecordings")
        dir.mkdirs()
        val outFile = File(dir, "rekaman_tab_${System.currentTimeMillis()}.m4a")
        return runCatching {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(128000)
            rec.setAudioSamplingRate(44100)
            rec.setOutputFile(outFile.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            currentPath = outFile.absolutePath
            currentPath
        }.getOrNull()
    }

    fun stopRecording(): String? {
        val path = currentPath
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        currentPath = null
        return path
    }
}
