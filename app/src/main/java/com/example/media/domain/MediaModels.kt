package com.example.media.domain

import android.graphics.Bitmap
import java.util.UUID

enum class AspectRatioMode(val label: String) {
    AUTO("Otomatis"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    RATIO_21_9("21:9 Ultrawide")
}

enum class AutoplayPolicy(val label: String) {
    ALLOW_ALL("Izinkan Semua"),
    SILENT_ONLY("Bisu Saja (Blokir Suara)"),
    BLOCK_ALL("Blokir Semua Autoplay")
}

enum class EqPreset(val label: String, val bandsDb: List<Int>) {
    FLAT("Datar", listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", listOf(7, 6, 4, 2, 0, 0, 0, 1, 2, 2)),
    VOCAL("Vokal Jernih", listOf(-2, -1, 0, 2, 4, 5, 4, 2, 0, -1)),
    ROCK("Rock", listOf(5, 4, 2, -1, -2, 0, 2, 4, 5, 5)),
    POP("Pop", listOf(-1, 1, 3, 4, 3, 1, -1, 1, 2, 3)),
    GAMING("Gaming 3D", listOf(4, 3, 0, -2, 1, 3, 5, 4, 3, 2))
}

enum class ColorProfileMode(val label: String) {
    DEFAULT("Bawaan Layar"),
    SRGB("sRGB Akurat"),
    DISPLAY_P3("Display P3 Lebar")
}

enum class StreamingQualityLock(val label: String) {
    AUTO("Adaptif"),
    Q_4K("Kunci 4K UHD"),
    Q_1080P("Kunci 1080p HD"),
    Q_720P("Kunci 720p"),
    Q_480P("Hemat 480p")
}

enum class AmbientChannel(val label: String, val baseDesc: String) {
    RAIN("Hujan Lembut", "Rintik hujan menenangkan"),
    OCEAN("Ombak Pantai", "Desiran ombak ritmis"),
    FOREST("Angin Hutan", "Desau daun dan angin"),
    WHITE_NOISE("White Noise", "Fokus kerja & studi"),
    CAFE("Kafe Hangat", "Suasana ruangan lembut")
}

data class TabMediaTrack(
    val tabId: String,
    val tabTitle: String,
    val url: String,
    val mediaTitle: String = "",
    val isPlaying: Boolean = false,
    val hasVideo: Boolean = false,
    val currentTimeSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val droppedFrames: Int = 0,
    val estimatedFps: Int = 60,
    val codecInfo: String = "Hardware Auto",
    val drmActive: Boolean = false,
    val chapters: List<VideoChapter> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class VideoChapter(
    val label: String,
    val startSec: Double
)

data class FloatingPipWindow(
    val id: String = UUID.randomUUID().toString(),
    val tabId: String,
    val title: String,
    val url: String,
    val isPlaying: Boolean = true,
    val isMuted: Boolean = false,
    val opacity: Float = 0.96f,
    val currentSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val subtitleLine: String = "",
    val offsetX: Float = 16f,
    val offsetY: Float = 120f,
    val dockedToSidebar: Boolean = false,
    val liveChatPopout: Boolean = false
)

data class VideoEnhanceSettings(
    val hardwareDecoding: Boolean = true,
    val hdr10DolbyVision: Boolean = true,
    val aiSuperResolution: Boolean = false,
    val frameInterpolation: Boolean = false,
    val brightness: Int = 0,
    val contrast: Int = 100,
    val saturation: Int = 100,
    val sharpness: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val pitchPreservation: Boolean = true,
    val abLoopEnabled: Boolean = false,
    val abLoopStartSec: Double = 0.0,
    val abLoopEndSec: Double = 30.0,
    val audioOnlyMode: Boolean = false,
    val gifHoverToPlay: Boolean = false,
    val videoZoom: Float = 1.0f,
    val videoRotateDeg: Int = 0,
    val videoFlipHorizontal: Boolean = false,
    val aspectRatio: AspectRatioMode = AspectRatioMode.AUTO,
    val resumePositionEnabled: Boolean = true,
    val skipSilence: Boolean = false,
    val theaterGlow: Boolean = true,
    val theaterLayoutForce: Boolean = false,
    val histogramOverlay: Boolean = false,
    val thumbnailScrubberPreview: Boolean = true,
    val adaptiveQualityLock: StreamingQualityLock = StreamingQualityLock.AUTO,
    val disablePreloadOnMetered: Boolean = true,
    val colorProfile: ColorProfileMode = ColorProfileMode.DEFAULT,
    val widevineDrmEnabled: Boolean = true,
    val hardwareProtectedPath: Boolean = true,
    val heicRawLottieSupport: Boolean = true,
    val webXrVrEnabled: Boolean = true,
    val viewer360Enabled: Boolean = true
)

data class AudioSettings(
    val perTabVolumePercent: Map<String, Int> = emptyMap(),
    val globalBoostPercent: Int = 100,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqBandsDb: List<Int> = EqPreset.FLAT.bandsDb,
    val selectedOutputDeviceId: Int = -1,
    val selectedOutputDeviceLabel: String = "Otomatis (Sistem)",
    val normalizationEnabled: Boolean = false,
    val monoMix: Boolean = false,
    val spatial3dSurround: Boolean = false,
    val hiResLossless: Boolean = true,
    val backgroundPlayback: Boolean = true,
    val autoPauseNewMedia: Boolean = true,
    val autoplayPolicy: AutoplayPolicy = AutoplayPolicy.SILENT_ONLY,
    val avSyncOffsetMs: Int = 0,
    val sleepTimerMinutes: Int = 0,
    val mediaSessionOsControls: Boolean = true,
    val builtInMidiSynth: Boolean = true,
    val webAudioLowLatency: Boolean = false,
    val hardwareOffloadEq: Boolean = true,
    val audioDucking: Boolean = true,
    val preventVolumeKeyHijack: Boolean = true,
    val spectrumVisualizer: Boolean = true
)

data class SubtitleCue(
    val startSec: Double,
    val endSec: Double,
    val text: String
)

data class SubtitleSettings(
    val fontSizeSp: Int = 16,
    val textColorHex: Long = 0xFFFFFFFFL,
    val backgroundAlpha: Float = 0.72f,
    val boldText: Boolean = false,
    val dualSubtitleEnabled: Boolean = false,
    val dualSubtitleLang: String = "Indonesia + Inggris",
    val syncOffsetMs: Int = 0,
    val liveCaptionEnabled: Boolean = false,
    val externalSubtitleName: String = "",
    val externalCues: List<SubtitleCue> = emptyList()
)

data class GamingSettings(
    val webGpuWebGl2Enabled: Boolean = true,
    val gamepadApiEnabled: Boolean = true,
    val gamepadButtonMap: Map<String, String> = mapOf(
        "A" to "Aksi / Lompat",
        "B" to "Kembali / Batal",
        "X" to "Serang",
        "Y" to "Menu"
    ),
    val gamepadVibrationEnabled: Boolean = true,
    val gameModeBoost: Boolean = false,
    val fpsFrameTimeOverlay: Boolean = false,
    val pointerLockEnabled: Boolean = true,
    val cloudGamingLowLatency: Boolean = false,
    val disableMouseAcceleration: Boolean = true,
    val fullscreenAutoMuteNotifications: Boolean = true,
    val wasmRetroEmulator: Boolean = true,
    val instantReplayBuffer: Boolean = false,
    val webrtcScreenShareFps: Int = 60,
    val virtualCameraBlurBg: Boolean = false,
    val pushToTalkEnabled: Boolean = false,
    val acousticEchoCancellation: Boolean = true,
    val webcamResolution: String = "1080p @ 30fps",
    val includeTabAudioInCapture: Boolean = true
)

data class LocalMediaEntry(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val title: String,
    val artist: String = "Artis Tidak Diketahui",
    val album: String = "Lokal",
    val durationMs: Long = 0L,
    val mimeType: String = "audio/*",
    val isVideo: Boolean = false,
    val resumePositionMs: Long = 0L
)

data class MediaPlaylistItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val url: String,
    val sourceTabId: String? = null,
    val isPlaying: Boolean = false
)

data class AudioOutputInfo(
    val id: Int,
    val label: String,
    val typeLabel: String
)

data class GamepadDeviceInfo(
    val id: Int,
    val name: String,
    val descriptor: String,
    val supportsRumble: Boolean
)

data class MediaDiagnosticsSnapshot(
    val activeVideoCodecs: List<String> = emptyList(),
    val activeAudioCodecs: List<String> = emptyList(),
    val hdrSupported: Boolean = false,
    val hdrTypesLabel: String = "SDR",
    val wideColorGamut: Boolean = false,
    val widevineStatus: String = "L1/L3 Siap",
    val meteredNetwork: Boolean = false,
    val audioOutputsCount: Int = 1,
    val connectedGamepads: Int = 0
)

data class GamingDealItem(
    val title: String,
    val platform: String,
    val discountBadge: String,
    val url: String
)

data class MediaUiState(
    val activeMediaTracks: Map<String, TabMediaTrack> = emptyMap(),
    val pipWindows: List<FloatingPipWindow> = emptyList(),
    val autoPipOnTabSwitch: Boolean = false,
    val videoSettings: VideoEnhanceSettings = VideoEnhanceSettings(),
    val audioSettings: AudioSettings = AudioSettings(),
    val subtitleSettings: SubtitleSettings = SubtitleSettings(),
    val gamingSettings: GamingSettings = GamingSettings(),
    val ambientVolumes: Map<AmbientChannel, Float> = emptyMap(),
    val playlist: List<MediaPlaylistItem> = emptyList(),
    val crossfadeSeconds: Int = 3,
    val localLibrary: List<LocalMediaEntry> = emptyList(),
    val activeLocalMediaId: String? = null,
    val localIsPlaying: Boolean = false,
    val localPositionMs: Long = 0L,
    val localDurationMs: Long = 0L,
    val audioOutputs: List<AudioOutputInfo> = emptyList(),
    val gamepads: List<GamepadDeviceInfo> = emptyList(),
    val diagnostics: MediaDiagnosticsSnapshot = MediaDiagnosticsSnapshot(),
    val sleepTimerRemainingSec: Int = 0,
    val liveCaptionText: String = "",
    val vadSpeakingActive: Boolean = false,
    val currentFps: Int = 60,
    val frameTimeMs: Float = 16.6f,
    val spectrumBars: List<Float> = List(16) { 0.15f },
    val isRecordingTabAudio: Boolean = false,
    val lastRecordedAudioPath: String? = null,
    val replayFramesCount: Int = 0,
    val capturedSnapshot: Bitmap? = null,
    val slideshowImages: List<String> = emptyList(),
    val slideshowIndex: Int = 0,
    val statusBanner: String? = null,
    val resumePositionsSec: Map<String, Double> = emptyMap(),
    val gamingDeals: List<GamingDealItem> = emptyList()
)
