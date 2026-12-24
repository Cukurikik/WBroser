package com.example.media.data

import android.content.Context
import android.content.SharedPreferences
import com.example.media.domain.AspectRatioMode
import com.example.media.domain.AudioSettings
import com.example.media.domain.AutoplayPolicy
import com.example.media.domain.ColorProfileMode
import com.example.media.domain.EqPreset
import com.example.media.domain.GamingSettings
import com.example.media.domain.LocalMediaEntry
import com.example.media.domain.MediaPlaylistItem
import com.example.media.domain.StreamingQualityLock
import com.example.media.domain.SubtitleSettings
import com.example.media.domain.VideoEnhanceSettings
import org.json.JSONArray
import org.json.JSONObject

class MediaRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wbroser_media_prefs", Context.MODE_PRIVATE)

    fun loadVideoSettings(): VideoEnhanceSettings {
        val raw = prefs.getString("video_settings", null) ?: return VideoEnhanceSettings()
        return runCatching {
            val o = JSONObject(raw)
            VideoEnhanceSettings(
                hardwareDecoding = o.optBoolean("hwDec", true),
                hdr10DolbyVision = o.optBoolean("hdr", true),
                aiSuperResolution = o.optBoolean("aiSr", false),
                frameInterpolation = o.optBoolean("interp", false),
                brightness = o.optInt("bright", 0),
                contrast = o.optInt("contrast", 100),
                saturation = o.optInt("sat", 100),
                sharpness = o.optInt("sharp", 0),
                playbackSpeed = o.optDouble("speed", 1.0).toFloat(),
                pitchPreservation = o.optBoolean("pitch", true),
                audioOnlyMode = o.optBoolean("audioOnly", false),
                gifHoverToPlay = o.optBoolean("gifHover", false),
                videoZoom = o.optDouble("zoom", 1.0).toFloat(),
                videoRotateDeg = o.optInt("rot", 0),
                videoFlipHorizontal = o.optBoolean("flip", false),
                aspectRatio = AspectRatioMode.entries.firstOrNull { it.name == o.optString("aspect") } ?: AspectRatioMode.AUTO,
                resumePositionEnabled = o.optBoolean("resume", true),
                skipSilence = o.optBoolean("skipSil", false),
                theaterGlow = o.optBoolean("glow", true),
                theaterLayoutForce = o.optBoolean("theater", false),
                histogramOverlay = o.optBoolean("hist", false),
                thumbnailScrubberPreview = o.optBoolean("thumb", true),
                adaptiveQualityLock = StreamingQualityLock.entries.firstOrNull { it.name == o.optString("qual") } ?: StreamingQualityLock.AUTO,
                disablePreloadOnMetered = o.optBoolean("meteredPre", true),
                colorProfile = ColorProfileMode.entries.firstOrNull { it.name == o.optString("color") } ?: ColorProfileMode.DEFAULT,
                widevineDrmEnabled = o.optBoolean("drm", true),
                hardwareProtectedPath = o.optBoolean("hwProt", true),
                heicRawLottieSupport = o.optBoolean("heic", true),
                webXrVrEnabled = o.optBoolean("webxr", true),
                viewer360Enabled = o.optBoolean("v360", true)
            )
        }.getOrDefault(VideoEnhanceSettings())
    }

    fun saveVideoSettings(v: VideoEnhanceSettings) {
        val o = JSONObject()
            .put("hwDec", v.hardwareDecoding)
            .put("hdr", v.hdr10DolbyVision)
            .put("aiSr", v.aiSuperResolution)
            .put("interp", v.frameInterpolation)
            .put("bright", v.brightness)
            .put("contrast", v.contrast)
            .put("sat", v.saturation)
            .put("sharp", v.sharpness)
            .put("speed", v.playbackSpeed.toDouble())
            .put("pitch", v.pitchPreservation)
            .put("audioOnly", v.audioOnlyMode)
            .put("gifHover", v.gifHoverToPlay)
            .put("zoom", v.videoZoom.toDouble())
            .put("rot", v.videoRotateDeg)
            .put("flip", v.videoFlipHorizontal)
            .put("aspect", v.aspectRatio.name)
            .put("resume", v.resumePositionEnabled)
            .put("skipSil", v.skipSilence)
            .put("glow", v.theaterGlow)
            .put("theater", v.theaterLayoutForce)
            .put("hist", v.histogramOverlay)
            .put("thumb", v.thumbnailScrubberPreview)
            .put("qual", v.adaptiveQualityLock.name)
            .put("meteredPre", v.disablePreloadOnMetered)
            .put("color", v.colorProfile.name)
            .put("drm", v.widevineDrmEnabled)
            .put("hwProt", v.hardwareProtectedPath)
            .put("heic", v.heicRawLottieSupport)
            .put("webxr", v.webXrVrEnabled)
            .put("v360", v.viewer360Enabled)
        prefs.edit().putString("video_settings", o.toString()).apply()
    }

    fun loadAudioSettings(): AudioSettings {
        val raw = prefs.getString("audio_settings", null) ?: return AudioSettings()
        return runCatching {
            val o = JSONObject(raw)
            val bandsArr = o.optJSONArray("bands")
            val bands = if (bandsArr != null && bandsArr.length() == 10) {
                (0 until 10).map { bandsArr.optInt(it, 0) }
            } else EqPreset.FLAT.bandsDb
            AudioSettings(
                globalBoostPercent = o.optInt("boost", 100),
                eqPreset = EqPreset.entries.firstOrNull { it.name == o.optString("preset") } ?: EqPreset.FLAT,
                eqBandsDb = bands,
                normalizationEnabled = o.optBoolean("norm", false),
                monoMix = o.optBoolean("mono", false),
                spatial3dSurround = o.optBoolean("spatial", false),
                hiResLossless = o.optBoolean("hires", true),
                backgroundPlayback = o.optBoolean("bg", true),
                autoPauseNewMedia = o.optBoolean("autopause", true),
                autoplayPolicy = AutoplayPolicy.entries.firstOrNull { it.name == o.optString("autoplay") } ?: AutoplayPolicy.SILENT_ONLY,
                avSyncOffsetMs = o.optInt("avSync", 0),
                mediaSessionOsControls = o.optBoolean("osCtrl", true),
                builtInMidiSynth = o.optBoolean("midi", true),
                webAudioLowLatency = o.optBoolean("lowLat", false),
                hardwareOffloadEq = o.optBoolean("hwEq", true),
                audioDucking = o.optBoolean("duck", true),
                preventVolumeKeyHijack = o.optBoolean("noHijack", true),
                spectrumVisualizer = o.optBoolean("spec", true)
            )
        }.getOrDefault(AudioSettings())
    }

    fun saveAudioSettings(a: AudioSettings) {
        val o = JSONObject()
            .put("boost", a.globalBoostPercent)
            .put("preset", a.eqPreset.name)
            .put("bands", JSONArray(a.eqBandsDb))
            .put("norm", a.normalizationEnabled)
            .put("mono", a.monoMix)
            .put("spatial", a.spatial3dSurround)
            .put("hires", a.hiResLossless)
            .put("bg", a.backgroundPlayback)
            .put("autopause", a.autoPauseNewMedia)
            .put("autoplay", a.autoplayPolicy.name)
            .put("avSync", a.avSyncOffsetMs)
            .put("osCtrl", a.mediaSessionOsControls)
            .put("midi", a.builtInMidiSynth)
            .put("lowLat", a.webAudioLowLatency)
            .put("hwEq", a.hardwareOffloadEq)
            .put("duck", a.audioDucking)
            .put("noHijack", a.preventVolumeKeyHijack)
            .put("spec", a.spectrumVisualizer)
        prefs.edit().putString("audio_settings", o.toString()).apply()
    }

    fun loadSubtitleSettings(): SubtitleSettings {
        val raw = prefs.getString("subtitle_settings", null) ?: return SubtitleSettings()
        return runCatching {
            val o = JSONObject(raw)
            SubtitleSettings(
                fontSizeSp = o.optInt("size", 16),
                textColorHex = o.optLong("color", 0xFFFFFFFFL),
                backgroundAlpha = o.optDouble("alpha", 0.72).toFloat(),
                boldText = o.optBoolean("bold", false),
                dualSubtitleEnabled = o.optBoolean("dual", false),
                dualSubtitleLang = o.optString("dualLang", "Indonesia + Inggris"),
                syncOffsetMs = o.optInt("sync", 0)
            )
        }.getOrDefault(SubtitleSettings())
    }

    fun saveSubtitleSettings(s: SubtitleSettings) {
        val o = JSONObject()
            .put("size", s.fontSizeSp)
            .put("color", s.textColorHex)
            .put("alpha", s.backgroundAlpha.toDouble())
            .put("bold", s.boldText)
            .put("dual", s.dualSubtitleEnabled)
            .put("dualLang", s.dualSubtitleLang)
            .put("sync", s.syncOffsetMs)
        prefs.edit().putString("subtitle_settings", o.toString()).apply()
    }

    fun loadGamingSettings(): GamingSettings {
        val raw = prefs.getString("gaming_settings", null) ?: return GamingSettings()
        return runCatching {
            val o = JSONObject(raw)
            GamingSettings(
                webGpuWebGl2Enabled = o.optBoolean("webgpu", true),
                gamepadApiEnabled = o.optBoolean("gamepad", true),
                gamepadVibrationEnabled = o.optBoolean("vib", true),
                gameModeBoost = o.optBoolean("boost", false),
                fpsFrameTimeOverlay = o.optBoolean("fps", false),
                pointerLockEnabled = o.optBoolean("plock", true),
                cloudGamingLowLatency = o.optBoolean("cloud", false),
                disableMouseAcceleration = o.optBoolean("rawMouse", true),
                fullscreenAutoMuteNotifications = o.optBoolean("muteNotif", true),
                wasmRetroEmulator = o.optBoolean("wasm", true),
                instantReplayBuffer = o.optBoolean("replay", false),
                webrtcScreenShareFps = o.optInt("rtcFps", 60),
                virtualCameraBlurBg = o.optBoolean("vcam", false),
                acousticEchoCancellation = o.optBoolean("aec", true),
                webcamResolution = o.optString("camRes", "1080p @ 30fps"),
                includeTabAudioInCapture = o.optBoolean("capAudio", true)
            )
        }.getOrDefault(GamingSettings())
    }

    fun saveGamingSettings(g: GamingSettings) {
        val o = JSONObject()
            .put("webgpu", g.webGpuWebGl2Enabled)
            .put("gamepad", g.gamepadApiEnabled)
            .put("vib", g.gamepadVibrationEnabled)
            .put("boost", g.gameModeBoost)
            .put("fps", g.fpsFrameTimeOverlay)
            .put("plock", g.pointerLockEnabled)
            .put("cloud", g.cloudGamingLowLatency)
            .put("rawMouse", g.disableMouseAcceleration)
            .put("muteNotif", g.fullscreenAutoMuteNotifications)
            .put("wasm", g.wasmRetroEmulator)
            .put("replay", g.instantReplayBuffer)
            .put("rtcFps", g.webrtcScreenShareFps)
            .put("vcam", g.virtualCameraBlurBg)
            .put("aec", g.acousticEchoCancellation)
            .put("camRes", g.webcamResolution)
            .put("capAudio", g.includeTabAudioInCapture)
        prefs.edit().putString("gaming_settings", o.toString()).apply()
    }

    fun loadPlaylist(): List<MediaPlaylistItem> {
        val raw = prefs.getString("media_playlist", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                MediaPlaylistItem(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    url = o.optString("url"),
                    sourceTabId = o.optString("tabId").takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePlaylist(items: List<MediaPlaylistItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("url", item.url)
                    .put("tabId", item.sourceTabId.orEmpty())
            )
        }
        prefs.edit().putString("media_playlist", arr.toString()).apply()
    }

    fun loadLocalLibrary(): List<LocalMediaEntry> {
        val raw = prefs.getString("local_library", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                LocalMediaEntry(
                    id = o.optString("id"),
                    uriString = o.optString("uri"),
                    title = o.optString("title"),
                    artist = o.optString("artist"),
                    album = o.optString("album"),
                    durationMs = o.optLong("dur"),
                    mimeType = o.optString("mime"),
                    isVideo = o.optBoolean("video"),
                    resumePositionMs = o.optLong("pos")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLocalLibrary(list: List<LocalMediaEntry>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("uri", item.uriString)
                    .put("title", item.title)
                    .put("artist", item.artist)
                    .put("album", item.album)
                    .put("dur", item.durationMs)
                    .put("mime", item.mimeType)
                    .put("video", item.isVideo)
                    .put("pos", item.resumePositionMs)
            )
        }
        prefs.edit().putString("local_library", arr.toString()).apply()
    }

    fun loadResumePositions(): Map<String, Double> {
        val raw = prefs.getString("resume_positions", null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val map = linkedMapOf<String, Double>()
            o.keys().forEach { k -> map[k] = o.optDouble(k, 0.0) }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveResumePosition(url: String, sec: Double) {
        val cur = loadResumePositions().toMutableMap()
        if (sec > 3.0) {
            cur[url] = sec
            val trimmed = cur.entries.toList().takeLast(60)
            val o = JSONObject()
            trimmed.forEach { (k, v) -> o.put(k, v) }
            prefs.edit().putString("resume_positions", o.toString()).apply()
        }
    }
}
