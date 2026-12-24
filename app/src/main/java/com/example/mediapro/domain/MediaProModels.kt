package com.example.mediapro.domain

enum class MediaSectionTab(val label: String) {
    DSP("Audio & DSP"),
    CODECS("Codec & Media"),
    PLAYER("Pemutar Web"),
    DIAGNOSTICS("Diagnostik")
}

enum class BiquadFilterType(val label: String) {
    LOW_PASS("Low-Pass"),
    HIGH_PASS("High-Pass"),
    BAND_PASS("Band-Pass"),
    NOTCH("Notch"),
    PEAKING_EQ("Peaking EQ"),
    VOICE_BAND("Vokal 300Hz–3.4kHz")
}

data class AudioDeviceSummary(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val isWireless: Boolean,
    val maxSampleRateHz: Int,
    val maxChannels: Int
)

data class MediaCodecSummary(
    val name: String,
    val mimeType: String,
    val isEncoder: Boolean,
    val isHardwareAccelerated: Boolean,
    val isVideo: Boolean
)

data class LocalMediaMetadata(
    val displayName: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val bitrateBps: Int,
    val sampleRateHz: Int,
    val hasVideo: Boolean,
    val width: Int,
    val height: Int,
    val hasAlbumArt: Boolean
)

data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val positionHint: String = ""
)

data class DspTestReport(
    val peakDbFs: Float,
    val rmsLufsApprox: Float,
    val limitedSamples: Int,
    val stereoPowerSum: Float,
    val resampledCount: Int,
    val fadeLengthSamples: Int,
    val filterCutoffHz: Int,
    val detail: String
)

data class MediaProSettings(
    // DSP & Audio Processing
    val biquadEnabled: Boolean = false,
    val biquadType: BiquadFilterType = BiquadFilterType.PEAKING_EQ,
    val biquadFreqHz: Float = 1000f,
    val biquadGainDb: Float = 0f,
    val biquadQ: Float = 1.0f,
    val compressorEnabled: Boolean = true,
    val compressorThresholdDb: Float = -18f,
    val compressorRatio: Float = 4f,
    val brickwallLimiterEnabled: Boolean = true,
    val noiseGateEnabled: Boolean = false,
    val noiseGateThresholdDb: Float = -48f,
    val waveShaperDrive: Float = 0f,
    val stereoPan: Float = 0f, // -1f..1f
    val aecEnabled: Boolean = true,
    val agcEnabled: Boolean = true,
    val spatialDownmixStereoFallback: Boolean = true,
    val zeroCrossingMuteFadeEnabled: Boolean = true,
    val audioDuckingOnOsAlerts: Boolean = true,
    val autoReconnectAudioDevice: Boolean = true,
    val hardwareOffloadBgBuffer: Boolean = true,
    val audioDriftCompensation: Boolean = true,
    val gaplessPlaybackHint: Boolean = true,
    val corsAudioTaintProtection: Boolean = true,
    val volumeBoostPercent: Int = 100, // 100..200%

    // Web Video / Player Controls
    val enforcePreloadNone: Boolean = false,
    val pauseOffscreenVideo: Boolean = true,
    val disableAutoplayBgVideo: Boolean = false,
    val doubleClickFullscreen: Boolean = true,
    val shiftRightClickUnlock: Boolean = true,
    val keyboardSeekShortcuts: Boolean = true,
    val autoHideControls3s: Boolean = true,
    val scrollWheelVolume: Boolean = true,
    val stalledStreamRecovery15s: Boolean = true,
    val liveStreamCatchUp105x: Boolean = true,
    val audioOnlyBackgroundSwitch: Boolean = false,
    val pipAspectRatioLock: Boolean = true,
    val pipSnapToCorners: Boolean = true,
    val independentPipMute: Boolean = true,
    val mediaMemoryCapMb: Int = 256,

    // Advanced Policy / Standards
    val webMidiAllowed: Boolean = false,
    val drmHardwareCdmHint: Boolean = true,
    val hdcpCheckEnabled: Boolean = true,
    val bluetoothAvrcpSync: Boolean = true,
    val mediaKeyDebounceMs: Int = 180
)

data class MediaProUiState(
    val settings: MediaProSettings = MediaProSettings(),
    val selectedTab: MediaSectionTab = MediaSectionTab.DSP,
    val outputSampleRateHz: Int = 48000,
    val framesPerBuffer: Int = 256,
    val musicVolume: Int = 0,
    val musicMaxVolume: Int = 15,
    val isMusicMuted: Boolean = false,
    val outputDevices: List<AudioDeviceSummary> = emptyList(),
    val codecs: List<MediaCodecSummary> = emptyList(),
    val showHardwareCodecsOnly: Boolean = false,
    val codecFilterQuery: String = "",
    val lastDspReport: DspTestReport? = null,
    val localMetadata: LocalMediaMetadata? = null,
    val parsedSubtitles: List<SubtitleCue> = emptyList(),
    val detectedSubtitleCharset: String = "",
    val abrSamplesMbps: String = "12.5, 18.2, 15.0, 21.4",
    val abrRecommendedTier: String = "",
    val hotPlugLog: List<String> = emptyList(),
    val statusMessage: String? = null
)
