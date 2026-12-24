package com.example.mediapro.data

import android.content.Context
import android.content.SharedPreferences
import com.example.mediapro.domain.BiquadFilterType
import com.example.mediapro.domain.MediaProSettings
import org.json.JSONObject

class MediaProRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wbroser_mediapro_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): MediaProSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return MediaProSettings()
        return try {
            val o = JSONObject(raw)
            val bqType = runCatching {
                BiquadFilterType.valueOf(o.optString("biquadType", BiquadFilterType.PEAKING_EQ.name))
            }.getOrDefault(BiquadFilterType.PEAKING_EQ)
            MediaProSettings(
                biquadEnabled = o.optBoolean("biquadEnabled", false),
                biquadType = bqType,
                biquadFreqHz = o.optDouble("biquadFreqHz", 1000.0).toFloat(),
                biquadGainDb = o.optDouble("biquadGainDb", 0.0).toFloat(),
                biquadQ = o.optDouble("biquadQ", 1.0).toFloat(),
                compressorEnabled = o.optBoolean("compressorEnabled", true),
                compressorThresholdDb = o.optDouble("compressorThresholdDb", -18.0).toFloat(),
                compressorRatio = o.optDouble("compressorRatio", 4.0).toFloat(),
                brickwallLimiterEnabled = o.optBoolean("brickwallLimiterEnabled", true),
                noiseGateEnabled = o.optBoolean("noiseGateEnabled", false),
                noiseGateThresholdDb = o.optDouble("noiseGateThresholdDb", -48.0).toFloat(),
                waveShaperDrive = o.optDouble("waveShaperDrive", 0.0).toFloat(),
                stereoPan = o.optDouble("stereoPan", 0.0).toFloat(),
                aecEnabled = o.optBoolean("aecEnabled", true),
                agcEnabled = o.optBoolean("agcEnabled", true),
                spatialDownmixStereoFallback = o.optBoolean("spatialDownmixStereoFallback", true),
                zeroCrossingMuteFadeEnabled = o.optBoolean("zeroCrossingMuteFadeEnabled", true),
                audioDuckingOnOsAlerts = o.optBoolean("audioDuckingOnOsAlerts", true),
                autoReconnectAudioDevice = o.optBoolean("autoReconnectAudioDevice", true),
                hardwareOffloadBgBuffer = o.optBoolean("hardwareOffloadBgBuffer", true),
                audioDriftCompensation = o.optBoolean("audioDriftCompensation", true),
                gaplessPlaybackHint = o.optBoolean("gaplessPlaybackHint", true),
                corsAudioTaintProtection = o.optBoolean("corsAudioTaintProtection", true),
                volumeBoostPercent = o.optInt("volumeBoostPercent", 100).coerceIn(100, 200),
                enforcePreloadNone = o.optBoolean("enforcePreloadNone", false),
                pauseOffscreenVideo = o.optBoolean("pauseOffscreenVideo", true),
                disableAutoplayBgVideo = o.optBoolean("disableAutoplayBgVideo", false),
                doubleClickFullscreen = o.optBoolean("doubleClickFullscreen", true),
                shiftRightClickUnlock = o.optBoolean("shiftRightClickUnlock", true),
                keyboardSeekShortcuts = o.optBoolean("keyboardSeekShortcuts", true),
                autoHideControls3s = o.optBoolean("autoHideControls3s", true),
                scrollWheelVolume = o.optBoolean("scrollWheelVolume", true),
                stalledStreamRecovery15s = o.optBoolean("stalledStreamRecovery15s", true),
                liveStreamCatchUp105x = o.optBoolean("liveStreamCatchUp105x", true),
                audioOnlyBackgroundSwitch = o.optBoolean("audioOnlyBackgroundSwitch", false),
                pipAspectRatioLock = o.optBoolean("pipAspectRatioLock", true),
                pipSnapToCorners = o.optBoolean("pipSnapToCorners", true),
                independentPipMute = o.optBoolean("independentPipMute", true),
                mediaMemoryCapMb = o.optInt("mediaMemoryCapMb", 256).coerceIn(64, 1024),
                webMidiAllowed = o.optBoolean("webMidiAllowed", false),
                drmHardwareCdmHint = o.optBoolean("drmHardwareCdmHint", true),
                hdcpCheckEnabled = o.optBoolean("hdcpCheckEnabled", true),
                bluetoothAvrcpSync = o.optBoolean("bluetoothAvrcpSync", true),
                mediaKeyDebounceMs = o.optInt("mediaKeyDebounceMs", 180).coerceIn(50, 500)
            )
        } catch (_: Exception) {
            MediaProSettings()
        }
    }

    fun saveSettings(s: MediaProSettings) {
        val o = JSONObject().apply {
            put("biquadEnabled", s.biquadEnabled)
            put("biquadType", s.biquadType.name)
            put("biquadFreqHz", s.biquadFreqHz.toDouble())
            put("biquadGainDb", s.biquadGainDb.toDouble())
            put("biquadQ", s.biquadQ.toDouble())
            put("compressorEnabled", s.compressorEnabled)
            put("compressorThresholdDb", s.compressorThresholdDb.toDouble())
            put("compressorRatio", s.compressorRatio.toDouble())
            put("brickwallLimiterEnabled", s.brickwallLimiterEnabled)
            put("noiseGateEnabled", s.noiseGateEnabled)
            put("noiseGateThresholdDb", s.noiseGateThresholdDb.toDouble())
            put("waveShaperDrive", s.waveShaperDrive.toDouble())
            put("stereoPan", s.stereoPan.toDouble())
            put("aecEnabled", s.aecEnabled)
            put("agcEnabled", s.agcEnabled)
            put("spatialDownmixStereoFallback", s.spatialDownmixStereoFallback)
            put("zeroCrossingMuteFadeEnabled", s.zeroCrossingMuteFadeEnabled)
            put("audioDuckingOnOsAlerts", s.audioDuckingOnOsAlerts)
            put("autoReconnectAudioDevice", s.autoReconnectAudioDevice)
            put("hardwareOffloadBgBuffer", s.hardwareOffloadBgBuffer)
            put("audioDriftCompensation", s.audioDriftCompensation)
            put("gaplessPlaybackHint", s.gaplessPlaybackHint)
            put("corsAudioTaintProtection", s.corsAudioTaintProtection)
            put("volumeBoostPercent", s.volumeBoostPercent)
            put("enforcePreloadNone", s.enforcePreloadNone)
            put("pauseOffscreenVideo", s.pauseOffscreenVideo)
            put("disableAutoplayBgVideo", s.disableAutoplayBgVideo)
            put("doubleClickFullscreen", s.doubleClickFullscreen)
            put("shiftRightClickUnlock", s.shiftRightClickUnlock)
            put("keyboardSeekShortcuts", s.keyboardSeekShortcuts)
            put("autoHideControls3s", s.autoHideControls3s)
            put("scrollWheelVolume", s.scrollWheelVolume)
            put("stalledStreamRecovery15s", s.stalledStreamRecovery15s)
            put("liveStreamCatchUp105x", s.liveStreamCatchUp105x)
            put("audioOnlyBackgroundSwitch", s.audioOnlyBackgroundSwitch)
            put("pipAspectRatioLock", s.pipAspectRatioLock)
            put("pipSnapToCorners", s.pipSnapToCorners)
            put("independentPipMute", s.independentPipMute)
            put("mediaMemoryCapMb", s.mediaMemoryCapMb)
            put("webMidiAllowed", s.webMidiAllowed)
            put("drmHardwareCdmHint", s.drmHardwareCdmHint)
            put("hdcpCheckEnabled", s.hdcpCheckEnabled)
            put("bluetoothAvrcpSync", s.bluetoothAvrcpSync)
            put("mediaKeyDebounceMs", s.mediaKeyDebounceMs)
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    companion object {
        private const val KEY_SETTINGS = "media_pro_settings"
    }
}
