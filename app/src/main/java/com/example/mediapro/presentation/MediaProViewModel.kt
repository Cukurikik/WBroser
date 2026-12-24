package com.example.mediapro.presentation

import android.app.Application
import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaCodecList
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediapro.data.MediaProRepository
import com.example.mediapro.domain.AudioDeviceSummary
import com.example.mediapro.domain.LocalMediaMetadata
import com.example.mediapro.domain.MediaCodecSummary
import com.example.mediapro.domain.MediaProEngine
import com.example.mediapro.domain.MediaProSettings
import com.example.mediapro.domain.MediaProUiState
import com.example.mediapro.domain.MediaSectionTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediaProViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repo = MediaProRepository(appContext)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _state = MutableStateFlow(MediaProUiState(settings = repo.loadSettings()))
    val state: StateFlow<MediaProUiState> = _state.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            val count = addedDevices?.size ?: 0
            if (count > 0) {
                val label = addedDevices?.firstOrNull()?.let { mapDeviceType(it.type) } ?: "Perangkat"
                pushHotPlugEvent("Tersambung: $label (${timeFmt.format(Date())})")
                refreshAudioHardware()
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            val count = removedDevices?.size ?: 0
            if (count > 0) {
                val label = removedDevices?.firstOrNull()?.let { mapDeviceType(it.type) } ?: "Perangkat"
                val suffix = if (_state.value.settings.autoReconnectAudioDevice) " → kembali ke speaker" else ""
                pushHotPlugEvent("Terputus: $label$suffix (${timeFmt.format(Date())})")
                refreshAudioHardware()
            }
        }
    }

    init {
        audioManager?.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
        refreshAudioHardware()
        refreshCodecInventory()
        updateAbrSamples(_state.value.abrSamplesMbps)
        runDspTest()
    }

    override fun onCleared() {
        super.onCleared()
        audioManager?.unregisterAudioDeviceCallback(deviceCallback)
    }

    private fun pushHotPlugEvent(entry: String) {
        _state.update { st -> st.copy(hotPlugLog = (listOf(entry) + st.hotPlugLog).take(10)) }
    }

    fun selectTab(tab: MediaSectionTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun showStatus(msg: String?) {
        _state.update { it.copy(statusMessage = msg) }
    }

    fun updateSettings(transform: (MediaProSettings) -> MediaProSettings) {
        val next = transform(_state.value.settings)
        repo.saveSettings(next)
        _state.update { it.copy(settings = next) }
    }

    fun toggleHardwareCodecsOnly() {
        _state.update { it.copy(showHardwareCodecsOnly = !it.showHardwareCodecsOnly) }
    }

    fun setCodecFilter(q: String) {
        _state.update { it.copy(codecFilterQuery = q) }
    }

    fun refreshAudioHardware() {
        val am = audioManager ?: return
        val sr = am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 48000
        val frames = am.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 256
        val vol = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val muted = am.isStreamMute(AudioManager.STREAM_MUSIC)
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { info ->
            val typeName = mapDeviceType(info.type)
            val wireless = info.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                info.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                info.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                info.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
            AudioDeviceSummary(
                id = info.id,
                name = info.productName?.toString().orEmpty().ifBlank { typeName },
                typeLabel = typeName,
                isWireless = wireless,
                maxSampleRateHz = info.sampleRates.maxOrNull() ?: sr,
                maxChannels = info.channelCounts.maxOrNull() ?: 2
            )
        }
        _state.update {
            it.copy(
                outputSampleRateHz = sr,
                framesPerBuffer = frames,
                musicVolume = vol,
                musicMaxVolume = maxVol,
                isMusicMuted = muted,
                outputDevices = devices
            )
        }
    }

    fun refreshCodecInventory() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.Default) {
                runCatching {
                    val codecInfos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                    val rows = mutableListOf<MediaCodecSummary>()
                    for (info in codecInfos) {
                        val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            info.isHardwareAccelerated
                        } else {
                            val n = info.name.lowercase(Locale.ROOT)
                            !n.startsWith("omx.google.") && !n.startsWith("c2.android.")
                        }
                        for (mime in info.supportedTypes) {
                            val isVideo = mime.startsWith("video/", true)
                            val isAudio = mime.startsWith("audio/", true)
                            if (isVideo || isAudio) {
                                rows.add(
                                    MediaCodecSummary(
                                        name = info.name,
                                        mimeType = mime,
                                        isEncoder = info.isEncoder,
                                        isHardwareAccelerated = isHw,
                                        isVideo = isVideo
                                    )
                                )
                            }
                        }
                    }
                    rows.sortedWith(compareByDescending<MediaCodecSummary> { it.isHardwareAccelerated }.thenBy { it.mimeType })
                }.getOrDefault(emptyList())
            }
            _state.update { it.copy(codecs = list) }
        }
    }

    fun runDspTest() {
        val report = MediaProEngine.runDspSelfTest(_state.value.settings, _state.value.outputSampleRateHz)
        _state.update { it.copy(lastDspReport = report) }
    }

    fun updateAbrSamples(raw: String) {
        val (safeMbps, tier) = MediaProEngine.estimateAbrRecommendation(raw)
        val label = if (safeMbps > 0) "${String.format("%.1f", safeMbps)} Mbps aman → $tier" else tier
        _state.update { it.copy(abrSamplesMbps = raw, abrRecommendedTier = label) }
    }

    fun inspectLocalMediaUri(uri: Uri) {
        viewModelScope.launch {
            val meta = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, uri)
                    val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty()
                    val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
                    val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()
                    val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    val br = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
                    val sr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
                    val hasVideo = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
                    val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    val art = retriever.embeddedPicture != null
                    LocalMediaMetadata(
                        displayName = uri.lastPathSegment ?: "media",
                        title = title.ifBlank { "(Tanpa Judul)" },
                        artist = artist.ifBlank { "-" },
                        album = album.ifBlank { "-" },
                        durationMs = dur,
                        bitrateBps = br,
                        sampleRateHz = sr,
                        hasVideo = hasVideo,
                        width = w,
                        height = h,
                        hasAlbumArt = art
                    )
                } catch (_: Exception) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            _state.update {
                it.copy(
                    localMetadata = meta,
                    statusMessage = if (meta != null) "Metadata media berhasil dibaca." else "Gagal membaca metadata berkas media."
                )
            }
        }
    }

    fun importSubtitlesBytes(bytes: ByteArray) {
        val (charset, cues) = MediaProEngine.parseSubtitles(bytes)
        _state.update {
            it.copy(
                detectedSubtitleCharset = charset,
                parsedSubtitles = cues.take(120),
                statusMessage = if (cues.isNotEmpty()) "${cues.size} cue subtitle dimuat ($charset)." else "Tidak ditemukan cue SRT/VTT/TTML valid."
            )
        }
    }

    fun exportMediaDiagnosticsJson(): String {
        val st = _state.value
        return JSONObject().apply {
            put("generatedAtMs", System.currentTimeMillis())
            put("outputSampleRateHz", st.outputSampleRateHz)
            put("framesPerBuffer", st.framesPerBuffer)
            put("devices", JSONArray().apply {
                st.outputDevices.forEach { d ->
                    put(JSONObject().apply {
                        put("name", d.name)
                        put("type", d.typeLabel)
                        put("wireless", d.isWireless)
                        put("maxSampleRateHz", d.maxSampleRateHz)
                        put("maxChannels", d.maxChannels)
                    })
                }
            })
            put("hwCodecCount", st.codecs.count { it.isHardwareAccelerated })
            put("swCodecCount", st.codecs.count { !it.isHardwareAccelerated })
            st.lastDspReport?.let { r ->
                put("dspReport", JSONObject().apply {
                    put("peakDbFs", r.peakDbFs.toDouble())
                    put("rmsLufsApprox", r.rmsLufsApprox.toDouble())
                    put("limitedSamples", r.limitedSamples)
                    put("stereoPowerSum", r.stereoPowerSum.toDouble())
                })
            }
        }.toString(2)
    }

    private fun mapDeviceType(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Speaker Internal"
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Headset Kabel"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "Audio USB"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth SCO"
        AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI"
        AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER -> "LE Audio"
        else -> "Output Audio"
    }
}
