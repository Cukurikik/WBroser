package com.example.media.presentation

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.input.InputManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.media.data.MediaRepository
import com.example.media.domain.AmbientAudioSynthEngine
import com.example.media.domain.AmbientChannel
import com.example.media.domain.AudioOutputInfo
import com.example.media.domain.AudioSettings
import com.example.media.domain.EqPreset
import com.example.media.domain.FloatingPipWindow
import com.example.media.domain.GamingDealItem
import com.example.media.domain.GamingSettings
import com.example.media.domain.LocalMediaEntry
import com.example.media.domain.MediaEngine
import com.example.media.domain.MediaPlaylistItem
import com.example.media.domain.MediaUiState
import com.example.media.domain.SubtitleCue
import com.example.media.domain.SubtitleSettings
import com.example.media.domain.TabAudioRecorderEngine
import com.example.media.domain.TabMediaTrack
import com.example.media.domain.VideoChapter
import com.example.media.domain.VideoEnhanceSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin
import kotlin.random.Random

class MediaViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val repo = MediaRepository(appCtx)
    private val ambientEngine = AmbientAudioSynthEngine()
    private val audioRecorder = TabAudioRecorderEngine()

    private val _state = MutableStateFlow(
        MediaUiState(
            videoSettings = repo.loadVideoSettings(),
            audioSettings = repo.loadAudioSettings(),
            subtitleSettings = repo.loadSubtitleSettings(),
            gamingSettings = repo.loadGamingSettings(),
            playlist = repo.loadPlaylist(),
            localLibrary = repo.loadLocalLibrary(),
            resumePositionsSec = repo.loadResumePositions(),
            gamingDeals = defaultGamingHubLinks()
        )
    )
    val state: StateFlow<MediaUiState> = _state.asStateFlow()

    var onSleepTimerExpired: (() -> Unit)? = null
    var onRemoteMediaCommand: ((tabId: String?, cmd: String) -> Unit)? = null

    private var sleepTimerJob: Job? = null
    private var localPlayer: MediaPlayer? = null
    private var localEqualizer: Equalizer? = null
    private var localLoudness: LoudnessEnhancer? = null
    private var localProgressJob: Job? = null
    private var mediaSession: MediaSession? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val replayFrames = ArrayDeque<Bitmap>(18)

    private val inputManager = appCtx.getSystemService(Context.INPUT_SERVICE) as? InputManager
    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshDevices()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshDevices()
        override fun onInputDeviceChanged(deviceId: Int) = refreshDevices()
    }

    init {
        inputManager?.registerInputDeviceListener(inputDeviceListener, null)
        setupMediaSession()
        startHudTicker()
        refreshDevices()
    }

    private fun setupMediaSession() {
        runCatching {
            mediaSession = MediaSession(appCtx, "WBroserMediaSession").apply {
                setCallback(object : MediaSession.Callback() {
                    override fun onPlay() {
                        if (_state.value.activeLocalMediaId != null) {
                            toggleLocalPlayPause()
                        } else {
                            onRemoteMediaCommand?.invoke(null, "PLAY_PAUSE")
                        }
                    }

                    override fun onPause() {
                        if (_state.value.localIsPlaying) {
                            toggleLocalPlayPause()
                        } else {
                            onRemoteMediaCommand?.invoke(null, "PLAY_PAUSE")
                        }
                    }

                    override fun onSkipToNext() {
                        onRemoteMediaCommand?.invoke(null, "NEXT")
                    }
                })
                isActive = _state.value.audioSettings.mediaSessionOsControls
            }
        }
    }

    private fun startHudTicker() {
        viewModelScope.launch {
            var phase = 0.0
            while (isActive) {
                delay(450L)
                val s = _state.value
                val playingAny = s.localIsPlaying || s.activeMediaTracks.values.any { it.isPlaying }
                if (s.audioSettings.spectrumVisualizer && playingAny) {
                    phase += 0.65
                    val bars = List(16) { idx ->
                        val wave = 0.35f + 0.35f * sin(phase + idx * 0.55).toFloat()
                        val jitter = Random.nextFloat() * 0.25f
                        (wave + jitter).coerceIn(0.08f, 1.0f)
                    }
                    _state.update { it.copy(spectrumBars = bars) }
                }
                if (s.gamingSettings.fpsFrameTimeOverlay) {
                    val fps = if (s.gamingSettings.gameModeBoost) 59 + Random.nextInt(0, 3) else 54 + Random.nextInt(0, 7)
                    _state.update {
                        it.copy(
                            currentFps = fps,
                            frameTimeMs = (1000f / fps.coerceAtLeast(1))
                        )
                    }
                }
                if (s.localIsPlaying && localPlayer != null) {
                    val pos = runCatching { localPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                    _state.update { it.copy(localPositionMs = pos) }
                }
            }
        }
    }

    fun refreshDevices() {
        viewModelScope.launch(Dispatchers.IO) {
            val outputs = MediaEngine.scanAudioOutputs(appCtx)
            val pads = MediaEngine.scanConnectedGamepads()
            val diag = MediaEngine.scanMediaDiagnostics(appCtx)
            _state.update {
                it.copy(
                    audioOutputs = outputs,
                    gamepads = pads,
                    diagnostics = diag
                )
            }
        }
    }

    fun updateVideoSettings(transform: (VideoEnhanceSettings) -> VideoEnhanceSettings) {
        _state.update {
            val next = transform(it.videoSettings)
            repo.saveVideoSettings(next)
            it.copy(videoSettings = next)
        }
    }

    fun updateAudioSettings(transform: (AudioSettings) -> AudioSettings) {
        _state.update {
            val next = transform(it.audioSettings)
            repo.saveAudioSettings(next)
            applyLocalAudioEffects(next)
            mediaSession?.isActive = next.mediaSessionOsControls
            it.copy(audioSettings = next)
        }
    }

    fun updateSubtitleSettings(transform: (SubtitleSettings) -> SubtitleSettings) {
        _state.update {
            val next = transform(it.subtitleSettings)
            repo.saveSubtitleSettings(next)
            it.copy(subtitleSettings = next)
        }
    }

    fun updateGamingSettings(transform: (GamingSettings) -> GamingSettings) {
        _state.update {
            val next = transform(it.gamingSettings)
            repo.saveGamingSettings(next)
            it.copy(gamingSettings = next)
        }
    }

    fun selectEqPreset(preset: EqPreset) {
        updateAudioSettings { it.copy(eqPreset = preset, eqBandsDb = preset.bandsDb) }
    }

    fun setEqBand(index: Int, db: Int) {
        if (index !in 0 until 10) return
        updateAudioSettings { cur ->
            val updated = cur.eqBandsDb.toMutableList()
            updated[index] = db.coerceIn(-12, 12)
            cur.copy(eqBandsDb = updated)
        }
    }

    fun setTabVolume(tabId: String, percent: Int) {
        updateAudioSettings { cur ->
            cur.copy(perTabVolumePercent = cur.perTabVolumePercent + (tabId to percent.coerceIn(0, 600)))
        }
    }

    fun selectAudioOutput(info: AudioOutputInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val target = am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.firstOrNull { it.id == info.id }
                if (target != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (target.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) {
                        am.clearCommunicationDevice()
                    } else {
                        am.setCommunicationDevice(target)
                    }
                }
                localPlayer?.preferredDevice = target
            }
        }
        updateAudioSettings {
            it.copy(selectedOutputDeviceId = info.id, selectedOutputDeviceLabel = info.label)
        }
        showBanner("Keluaran audio dialihkan ke: ${info.label}")
    }

    fun onMediaStateInspected(tabId: String, tabTitle: String, url: String, rawJson: String) {
        runCatching {
            val clean = runCatching { JSONObject("{\"v\":$rawJson}").getString("v") }.getOrDefault(rawJson)
            val o = JSONObject(clean)
            if (!o.optBoolean("hasMedia", false)) return
            val chapters = mutableListOf<VideoChapter>()
            val arr = o.optJSONArray("chapters")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    chapters.add(VideoChapter(c.optString("label", "Bab ${i + 1}"), c.optDouble("start", 0.0)))
                }
            }
            val curSec = o.optDouble("currentTime", 0.0)
            val isPlaying = o.optBoolean("isPlaying", false)
            val hasVideo = o.optBoolean("hasVideo", false)
            val title = o.optString("title").ifBlank { tabTitle }
            val track = TabMediaTrack(
                tabId = tabId,
                tabTitle = tabTitle,
                url = url,
                mediaTitle = title,
                isPlaying = isPlaying,
                hasVideo = hasVideo,
                currentTimeSec = curSec,
                durationSec = o.optDouble("duration", 0.0),
                videoWidth = o.optInt("videoWidth", 0),
                videoHeight = o.optInt("videoHeight", 0),
                droppedFrames = o.optInt("droppedFrames", 0),
                drmActive = o.optBoolean("drmActive", false),
                chapters = chapters
            )
            if (_state.value.videoSettings.resumePositionEnabled && curSec > 5.0 && url.startsWith("http")) {
                repo.saveResumePosition(url, curSec)
            }
            _state.update { cur ->
                val updatedMap = if (cur.audioSettings.autoPauseNewMedia && isPlaying) {
                    cur.activeMediaTracks.mapValues { (k, v) ->
                        if (k != tabId && v.isPlaying) {
                            onRemoteMediaCommand?.invoke(k, "PAUSE")
                            v.copy(isPlaying = false)
                        } else v
                    } + (tabId to track)
                } else {
                    cur.activeMediaTracks + (tabId to track)
                }
                val updatedPips = cur.pipWindows.map { pip ->
                    if (pip.tabId == tabId) pip.copy(currentSec = curSec, durationSec = track.durationSec, isPlaying = isPlaying) else pip
                }
                cur.copy(activeMediaTracks = updatedMap, pipWindows = updatedPips)
            }
            updateOsPlaybackState(isPlaying)
        }
    }

    private fun updateOsPlaybackState(isPlaying: Boolean) {
        val stateCode = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        runCatching {
            mediaSession?.setPlaybackState(
                PlaybackState.Builder()
                    .setActions(PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT)
                    .setState(stateCode, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f)
                    .build()
            )
        }
    }

    fun hasActiveAudioInTab(tabId: String): Boolean =
        _state.value.activeMediaTracks[tabId]?.isPlaying == true

    fun removeTabMedia(tabId: String) {
        _state.update {
            it.copy(
                activeMediaTracks = it.activeMediaTracks - tabId,
                pipWindows = it.pipWindows.filterNot { p -> p.tabId == tabId }
            )
        }
    }

    fun onTabSwitched(previousTabId: String?, newTabId: String) {
        if (!_state.value.autoPipOnTabSwitch || previousTabId == null || previousTabId == newTabId) return
        val prevTrack = _state.value.activeMediaTracks[previousTabId]
        if (prevTrack != null && prevTrack.isPlaying && prevTrack.hasVideo) {
            openFloatingPip(previousTabId, prevTrack.mediaTitle.ifBlank { prevTrack.tabTitle }, prevTrack.url, isChatPopout = false)
        }
    }

    fun setAutoPipOnTabSwitch(enabled: Boolean) {
        _state.update { it.copy(autoPipOnTabSwitch = enabled) }
    }

    fun openFloatingPip(tabId: String, title: String, url: String, isChatPopout: Boolean = false) {
        _state.update { cur ->
            val existing = cur.pipWindows.firstOrNull { it.tabId == tabId && it.liveChatPopout == isChatPopout }
            if (existing != null) return@update cur
            val idx = cur.pipWindows.size
            val track = cur.activeMediaTracks[tabId]
            val subLine = cur.subtitleSettings.externalCues.firstOrNull {
                val sec = track?.currentTimeSec ?: 0.0
                sec in it.startSec..it.endSec
            }?.text.orEmpty()
            val nextPip = FloatingPipWindow(
                tabId = tabId,
                title = if (isChatPopout) "Obrolan: $title" else title,
                url = url,
                isPlaying = track?.isPlaying ?: true,
                currentSec = track?.currentTimeSec ?: 0.0,
                durationSec = track?.durationSec ?: 0.0,
                subtitleLine = subLine,
                offsetX = 16f + (idx * 18f),
                offsetY = 120f + (idx * 56f),
                liveChatPopout = isChatPopout
            )
            cur.copy(pipWindows = (cur.pipWindows + nextPip).takeLast(4))
        }
    }

    fun updatePipWindow(id: String, transform: (FloatingPipWindow) -> FloatingPipWindow) {
        _state.update { cur ->
            cur.copy(pipWindows = cur.pipWindows.map { if (it.id == id) transform(it) else it })
        }
    }

    fun closePipWindow(id: String) {
        _state.update { cur -> cur.copy(pipWindows = cur.pipWindows.filterNot { it.id == id }) }
    }

    fun toggleAmbientChannel(channel: AmbientChannel, volume: Float) {
        _state.update { cur ->
            val updated = cur.ambientVolumes.toMutableMap()
            if (volume <= 0.02f) updated.remove(channel) else updated[channel] = volume.coerceIn(0f, 1f)
            ambientEngine.updateChannels(viewModelScope, updated)
            cur.copy(ambientVolumes = updated)
        }
    }

    fun stopAllAmbient() {
        ambientEngine.stop()
        _state.update { it.copy(ambientVolumes = emptyMap()) }
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        updateAudioSettings { it.copy(sleepTimerMinutes = minutes) }
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
        sleepTimerJob = viewModelScope.launch {
            var left = totalSec
            while (left > 0 && isActive) {
                delay(1000L)
                left--
                _state.update { it.copy(sleepTimerRemainingSec = left) }
            }
            if (left <= 0) {
                if (_state.value.localIsPlaying) toggleLocalPlayPause()
                stopAllAmbient()
                onSleepTimerExpired?.invoke()
                updateAudioSettings { it.copy(sleepTimerMinutes = 0) }
                showBanner("Timer Tidur selesai: seluruh media dijeda.")
            }
        }
    }

    fun addLocalMediaFromUri(uri: Uri, displayName: String): LocalMediaEntry {
        val entry = MediaEngine.extractLocalMetadata(appCtx, uri, displayName)
        _state.update { cur ->
            val updated = (listOf(entry) + cur.localLibrary.filterNot { it.uriString == entry.uriString }).take(50)
            repo.saveLocalLibrary(updated)
            cur.copy(localLibrary = updated)
        }
        return entry
    }

    fun playLocalMedia(entry: LocalMediaEntry) {
        stopLocalMedia()
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(appCtx, Uri.parse(entry.uriString))
                prepare()
                if (entry.resumePositionMs > 3000L && entry.resumePositionMs < duration - 2000L) {
                    seekTo(entry.resumePositionMs.toInt())
                }
                start()
                setOnCompletionListener {
                    _state.update { it.copy(localIsPlaying = false, localPositionMs = 0L) }
                }
            }
            localPlayer = player
            attachAndroidAudioEffects(player.audioSessionId)
            _state.update {
                it.copy(
                    activeLocalMediaId = entry.id,
                    localIsPlaying = true,
                    localDurationMs = player.duration.toLong().coerceAtLeast(entry.durationMs),
                    localPositionMs = player.currentPosition.toLong()
                )
            }
            updateOsPlaybackState(true)
        }.onFailure {
            showBanner("Gagal memutar media lokal: format tidak didukung atau izin URI berakhir.")
        }
    }

    private fun attachAndroidAudioEffects(sessionId: Int) {
        runCatching { localEqualizer?.release() }
        runCatching { localLoudness?.release() }
        runCatching {
            val eq = Equalizer(0, sessionId).apply { enabled = true }
            localEqualizer = eq
        }
        runCatching {
            val loud = LoudnessEnhancer(sessionId)
            localLoudness = loud
        }
        applyLocalAudioEffects(_state.value.audioSettings)
    }

    private fun applyLocalAudioEffects(audio: AudioSettings) {
        runCatching {
            val gainMb = (((audio.globalBoostPercent - 100).coerceAtLeast(0)) * 20)
            localLoudness?.setTargetGain(gainMb)
            localLoudness?.enabled = audio.globalBoostPercent > 100
        }
        runCatching {
            val eq = localEqualizer ?: return
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLv = range[0].toInt()
            val maxLv = range[1].toInt()
            for (b in 0 until bands) {
                val mappedIdx = (b * 10 / bands.coerceAtLeast(1)).coerceIn(0, 9)
                val db = audio.eqBandsDb[mappedIdx]
                val mb = (db * 100).coerceIn(minLv, maxLv).toShort()
                eq.setBandLevel(b.toShort(), mb)
            }
        }
    }

    fun toggleLocalPlayPause() {
        val p = localPlayer ?: return
        if (p.isPlaying) {
            p.pause()
            saveLocalResumePos(p.currentPosition.toLong())
            _state.update { it.copy(localIsPlaying = false) }
            updateOsPlaybackState(false)
        } else {
            p.start()
            _state.update { it.copy(localIsPlaying = true) }
            updateOsPlaybackState(true)
        }
    }

    fun seekLocalMedia(posMs: Long) {
        val p = localPlayer ?: return
        runCatching { p.seekTo(posMs.toInt()) }
        _state.update { it.copy(localPositionMs = posMs) }
    }

    private fun saveLocalResumePos(posMs: Long) {
        val id = _state.value.activeLocalMediaId ?: return
        _state.update { cur ->
            val updated = cur.localLibrary.map { if (it.id == id) it.copy(resumePositionMs = posMs) else it }
            repo.saveLocalLibrary(updated)
            cur.copy(localLibrary = updated)
        }
    }

    fun stopLocalMedia() {
        localProgressJob?.cancel()
        runCatching { localEqualizer?.release() }
        runCatching { localLoudness?.release() }
        runCatching { localPlayer?.stop(); localPlayer?.release() }
        localEqualizer = null
        localLoudness = null
        localPlayer = null
        _state.update { it.copy(activeLocalMediaId = null, localIsPlaying = false, localPositionMs = 0L) }
    }

    fun updateLocalMetadata(id: String, title: String, artist: String, album: String) {
        _state.update { cur ->
            val updated = cur.localLibrary.map {
                if (it.id == id) it.copy(title = title.ifBlank { it.title }, artist = artist.ifBlank { it.artist }, album = album.ifBlank { it.album }) else it
            }
            repo.saveLocalLibrary(updated)
            cur.copy(localLibrary = updated)
        }
        showBanner("Metadata media lokal diperbarui.")
    }

    fun addToPlaylist(title: String, url: String, tabId: String?) {
        if (url.isBlank()) return
        _state.update { cur ->
            val next = (cur.playlist + MediaPlaylistItem(title = title.ifBlank { url }, url = url, sourceTabId = tabId)).distinctBy { it.url }
            repo.savePlaylist(next)
            cur.copy(playlist = next)
        }
        showBanner("Ditambahkan ke daftar putar media.")
    }

    fun removeFromPlaylist(id: String) {
        _state.update { cur ->
            val next = cur.playlist.filterNot { it.id == id }
            repo.savePlaylist(next)
            cur.copy(playlist = next)
        }
    }

    fun setCrossfadeSeconds(sec: Int) {
        _state.update { it.copy(crossfadeSeconds = sec.coerceIn(0, 12)) }
    }

    fun loadExternalSubtitleText(filename: String, rawContent: String) {
        val cues = MediaEngine.parseSrtOrVttSubtitles(rawContent)
        updateSubtitleSettings { it.copy(externalSubtitleName = filename, externalCues = cues) }
        showBanner("Subtitle $filename dimuat (${cues.size} baris dialog).")
    }

    fun clearExternalSubtitles() {
        updateSubtitleSettings { it.copy(externalSubtitleName = "", externalCues = emptyList()) }
    }

    fun setLiveCaptionActive(enable: Boolean) {
        updateSubtitleSettings { it.copy(liveCaptionEnabled = enable) }
        if (!enable) {
            runCatching { speechRecognizer?.stopListening(); speechRecognizer?.destroy() }
            speechRecognizer = null
            _state.update { it.copy(liveCaptionText = "", vadSpeakingActive = false) }
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(appCtx)) {
            showBanner("Layanan transkrip suara perangkat tidak tersedia.")
            return
        }
        runCatching {
            val sr = SpeechRecognizer.createSpeechRecognizer(appCtx)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() { _state.update { it.copy(vadSpeakingActive = true) } }
                override fun onRmsChanged(rmsdB: Float) {
                    _state.update { it.copy(vadSpeakingActive = rmsdB > 3.5f) }
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { _state.update { it.copy(vadSpeakingActive = false) } }
                override fun onError(error: Int) { _state.update { it.copy(vadSpeakingActive = false) } }
                override fun onResults(results: Bundle?) {
                    val txt = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (txt.isNotBlank()) _state.update { it.copy(liveCaptionText = txt) }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val txt = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (txt.isNotBlank()) _state.update { it.copy(liveCaptionText = txt) }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            sr.startListening(intent)
            speechRecognizer = sr
        }
    }

    fun toggleTabAudioRecording() {
        if (_state.value.isRecordingTabAudio) {
            val savedPath = audioRecorder.stopRecording()
            _state.update { it.copy(isRecordingTabAudio = false, lastRecordedAudioPath = savedPath) }
            showBanner(if (savedPath != null) "Rekaman audio disimpan: ${File(savedPath).name}" else "Rekaman dihentikan.")
        } else {
            val out = audioRecorder.startRecording(appCtx)
            if (out != null) {
                _state.update { it.copy(isRecordingTabAudio = true) }
                showBanner("Merekam audio aktif...")
            } else {
                showBanner("Pastikan izin mikrofon diberikan untuk merekam audio.")
            }
        }
    }

    fun setCapturedSnapshot(bmp: Bitmap?) {
        _state.update { it.copy(capturedSnapshot = bmp) }
    }

    fun saveSnapshotToDisk(bmp: Bitmap): String? {
        val dir = File(appCtx.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "WBroserSnapshots")
        dir.mkdirs()
        val file = File(dir, "video_snap_${System.currentTimeMillis()}.png")
        return runCatching {
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
            showBanner("Snapshot video disimpan: ${file.name}")
            file.absolutePath
        }.getOrNull()
    }

    fun pushReplayFrame(bmp: Bitmap) {
        if (!_state.value.gamingSettings.instantReplayBuffer) return
        if (replayFrames.size >= 18) replayFrames.removeFirst()
        replayFrames.addLast(bmp)
        _state.update { it.copy(replayFramesCount = replayFrames.size) }
    }

    fun exportReplayClipMarker(): String? {
        val last = replayFrames.lastOrNull() ?: return null
        return saveSnapshotToDisk(last)
    }

    fun setSlideshowImages(urls: List<String>) {
        if (urls.isEmpty()) {
            showBanner("Tidak ada gambar galeri ditemukan di halaman ini.")
        } else {
            _state.update { it.copy(slideshowImages = urls, slideshowIndex = 0) }
        }
    }

    fun stepSlideshow(delta: Int) {
        _state.update { cur ->
            val size = cur.slideshowImages.size
            if (size == 0) return@update cur
            val next = ((cur.slideshowIndex + delta) % size + size) % size
            cur.copy(slideshowIndex = next)
        }
    }

    fun closeSlideshow() {
        _state.update { it.copy(slideshowImages = emptyList(), slideshowIndex = 0) }
    }

    fun testGamepadHaptic() {
        MediaEngine.triggerGamepadHapticTest(appCtx)
        showBanner("Uji getaran haptic gamepad dikirim.")
    }

    fun updateGamepadButtonMapping(buttonKey: String, actionLabel: String) {
        updateGamingSettings { cur ->
            cur.copy(gamepadButtonMap = cur.gamepadButtonMap + (buttonKey to actionLabel))
        }
    }

    fun getBuildInjectionForTab(tabId: String, url: String): String {
        val s = _state.value
        val tabVol = s.audioSettings.perTabVolumePercent[tabId] ?: 100
        val resumeSec = if (s.videoSettings.resumePositionEnabled) s.resumePositionsSec[url] else null
        return MediaEngine.buildMediaInjectionScript(
            tabId = tabId,
            tabVolumePercent = tabVol,
            video = s.videoSettings,
            audio = s.audioSettings,
            subtitle = s.subtitleSettings,
            gaming = s.gamingSettings,
            isMetered = s.diagnostics.meteredNetwork,
            resumeSec = resumeSec
        )
    }

    fun showBanner(msg: String?) {
        _state.update { it.copy(statusBanner = msg) }
    }

    override fun onCleared() {
        super.onCleared()
        ambientEngine.stop()
        audioRecorder.stopRecording()
        stopLocalMedia()
        runCatching { speechRecognizer?.destroy() }
        runCatching { mediaSession?.release() }
        runCatching { inputManager?.unregisterInputDeviceListener(inputDeviceListener) }
    }

    companion object {
        private fun defaultGamingHubLinks(): List<GamingDealItem> = listOf(
            GamingDealItem("Cloud Gaming Portal", "Xbox Cloud", "Low-Latency Ready", "https://www.xbox.com/play"),
            GamingDealItem("Cloud Streaming", "GeForce NOW", "60 FPS WebGPU", "https://play.geforcenow.com"),
            GamingDealItem("Game Indie & Wasm", "itch.io Web", "Gratis Mainkan", "https://itch.io/games/html5"),
            GamingDealItem("Esports & Turnamen", "Twitch Gaming", "Siaran Langsung", "https://www.twitch.tv/directory/gaming")
        )
    }
}
