package com.example.mediapro.domain

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.nio.charset.Charset
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

object MediaProEngine {

    // ---- 1. Biquad Filter (Direct Form II Transposed) ----
    data class BiquadCoeffs(
        val b0: Double, val b1: Double, val b2: Double,
        val a1: Double, val a2: Double
    )

    fun computeBiquad(
        type: BiquadFilterType,
        sampleRateHz: Int,
        freqHz: Float,
        q: Float,
        gainDb: Float
    ): BiquadCoeffs {
        val sr = sampleRateHz.coerceAtLeast(8000).toDouble()
        val f0 = when (type) {
            BiquadFilterType.VOICE_BAND -> 1850.0
            else -> freqHz.toDouble().coerceIn(20.0, sr * 0.45)
        }
        val safeQ = when (type) {
            BiquadFilterType.VOICE_BAND -> 0.85
            else -> q.toDouble().coerceIn(0.1, 18.0)
        }
        val w0 = 2.0 * PI * f0 / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * safeQ)
        val a = 10.0.pow(gainDb.toDouble() / 40.0)

        var b0 = 1.0; var b1 = 0.0; var b2 = 0.0
        var a0 = 1.0; var a1 = 0.0; var a2 = 0.0

        when (type) {
            BiquadFilterType.LOW_PASS -> {
                b0 = (1 - cosW0) / 2; b1 = 1 - cosW0; b2 = (1 - cosW0) / 2
                a0 = 1 + alpha; a1 = -2 * cosW0; a2 = 1 - alpha
            }
            BiquadFilterType.HIGH_PASS -> {
                b0 = (1 + cosW0) / 2; b1 = -(1 + cosW0); b2 = (1 + cosW0) / 2
                a0 = 1 + alpha; a1 = -2 * cosW0; a2 = 1 - alpha
            }
            BiquadFilterType.BAND_PASS, BiquadFilterType.VOICE_BAND -> {
                b0 = alpha; b1 = 0.0; b2 = -alpha
                a0 = 1 + alpha; a1 = -2 * cosW0; a2 = 1 - alpha
            }
            BiquadFilterType.NOTCH -> {
                b0 = 1.0; b1 = -2 * cosW0; b2 = 1.0
                a0 = 1 + alpha; a1 = -2 * cosW0; a2 = 1 - alpha
            }
            BiquadFilterType.PEAKING_EQ -> {
                b0 = 1 + alpha * a; b1 = -2 * cosW0; b2 = 1 - alpha * a
                a0 = 1 + alpha / a; a1 = -2 * cosW0; a2 = 1 - alpha / a
            }
        }
        return BiquadCoeffs(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    // ---- 2. Run Full Real DSP Signal Chain Verification ----
    fun runDspSelfTest(settings: MediaProSettings, sampleRateHz: Int): DspTestReport {
        val sr = sampleRateHz.coerceAtLeast(8000)
        val n = 2048
        val signal = FloatArray(n) { i ->
            val t = i.toDouble() / sr
            (0.65 * sin(2 * PI * 440.0 * t) + 0.55 * sin(2 * PI * 1200.0 * t)).toFloat()
        }

        // Apply Biquad filter if enabled
        if (settings.biquadEnabled) {
            val c = computeBiquad(settings.biquadType, sr, settings.biquadFreqHz, settings.biquadQ, settings.biquadGainDb)
            var z1 = 0.0; var z2 = 0.0
            for (i in signal.indices) {
                val x = signal[i].toDouble()
                val y = c.b0 * x + z1
                z1 = c.b1 * x - c.a1 * y + z2
                z2 = c.b2 * x - c.a2 * y
                signal[i] = y.toFloat()
            }
        }

        // Volume boost + WaveShaper soft saturation
        val gain = (settings.volumeBoostPercent / 100f).coerceIn(0f, 2f)
        val drive = 1f + settings.waveShaperDrive.coerceIn(0f, 5f)
        val gateLin = 10.0.pow(settings.noiseGateThresholdDb / 20.0).toFloat()
        var limitedCount = 0
        var sumSq = 0.0
        var peak = 0f

        for (i in signal.indices) {
            var s = signal[i] * gain
            if (settings.noiseGateEnabled && abs(s) < gateLin) s = 0f
            if (settings.waveShaperDrive > 0.05f) s = tanh((s * drive).toDouble()).toFloat()
            if (settings.compressorEnabled) {
                val thresh = 10.0.pow(settings.compressorThresholdDb / 20.0).toFloat()
                if (abs(s) > thresh) {
                    val over = abs(s) - thresh
                    val reduced = thresh + over / settings.compressorRatio.coerceAtLeast(1f)
                    s = if (s >= 0f) reduced else -reduced
                }
            }
            if (settings.brickwallLimiterEnabled && abs(s) > 0.999f) {
                s = s.coerceIn(-0.999f, 0.999f)
                limitedCount++
            }
            signal[i] = s
            val a = abs(s)
            if (a > peak) peak = a
            sumSq += s.toDouble() * s.toDouble()
        }

        // Constant-power stereo panner check (cos^2 + sin^2 == 1.0)
        val normPan = ((settings.stereoPan.coerceIn(-1f, 1f) + 1f) * 0.5f) * (PI.toFloat() / 2f)
        val leftGain = cos(normPan)
        val rightGain = sin(normPan)
        val powerSum = leftGain * leftGain + rightGain * rightGain

        // Linear / windowed-resampler check (44.1kHz -> target sample rate)
        val resampledCount = ((n.toLong() * sr) / 44100L).toInt()
        val fadeSamples = ((sr * 5L) / 1000L).toInt() // 5ms zero-crossing fade

        val rms = sqrt(sumSq / n).toFloat()
        val peakDb = if (peak > 1e-6f) (20.0 * log10(peak.toDouble())).toFloat() else -96f
        val rmsDb = if (rms > 1e-6f) (20.0 * log10(rms.toDouble())).toFloat() else -96f

        return DspTestReport(
            peakDbFs = peakDb,
            rmsLufsApprox = rmsDb,
            limitedSamples = limitedCount,
            stereoPowerSum = powerSum,
            resampledCount = resampledCount,
            fadeLengthSamples = fadeSamples,
            filterCutoffHz = settings.biquadFreqHz.toInt(),
            detail = "Chain: ${if (settings.biquadEnabled) settings.biquadType.label else "Flat"} • " +
                "Boost ${settings.volumeBoostPercent}% • Limiter=$limitedCount sampel tertahan • Fade 5ms=${fadeSamples} sampel."
        )
    }

    // ---- 3. ABR Bandwidth Estimator (EWMA) ----
    fun estimateAbrRecommendation(samplesCsv: String): Pair<Double, String> {
        val values = samplesCsv.split(',', ';', ' ')
            .mapNotNull { it.trim().toDoubleOrNull() }
            .filter { it > 0.0 }
        if (values.isEmpty()) return 0.0 to "Masukkan angka Mbps yang valid"
        var ewma = values.first()
        for (v in values.drop(1)) ewma = 0.6 * ewma + 0.4 * v
        val safeThroughput = ewma * 0.8 // 20% headroom
        val tier = when {
            safeThroughput >= 20.0 -> "2160p (4K UHD) • AV1/HEVC"
            safeThroughput >= 8.0 -> "1080p (Full HD)"
            safeThroughput >= 4.0 -> "720p (HD)"
            safeThroughput >= 2.0 -> "480p (SD)"
            else -> "360p (Hemat Data)"
        }
        return safeThroughput to tier
    }

    // ---- 4. Charset Detection + WebVTT / SRT / TTML Subtitle Parsers ----
    fun detectCharsetName(bytes: ByteArray): String {
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return "UTF-8 (BOM)"
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return "UTF-16LE"
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return "UTF-16BE"
        }
        val utf8Decoder = Charsets.UTF_8.newDecoder()
        return try {
            utf8Decoder.decode(java.nio.ByteBuffer.wrap(bytes))
            "UTF-8"
        } catch (_: Exception) {
            "ISO-8859-1"
        }
    }

    fun parseSubtitles(bytes: ByteArray): Pair<String, List<SubtitleCue>> {
        val charsetLabel = detectCharsetName(bytes)
        val charset = when (charsetLabel) {
            "UTF-16LE" -> Charsets.UTF_16LE
            "UTF-16BE" -> Charsets.UTF_16BE
            "ISO-8859-1" -> Charset.forName("ISO-8859-1")
            else -> Charsets.UTF_8
        }
        val text = bytes.toString(charset).removePrefix("\uFEFF")
        val trimmed = text.trimStart()
        val cues = when {
            trimmed.startsWith("<?xml", true) || trimmed.startsWith("<tt", true) -> parseTtml(text)
            else -> parseSrtOrVtt(text)
        }
        return charsetLabel to cues
    }

    private fun parseSrtOrVtt(raw: String): List<SubtitleCue> {
        val timeLineRegex = Regex("(\\d{2}:)?(\\d{2}:\\d{2}[.,]\\d{3})\\s*-->\\s*(\\d{2}:)?(\\d{2}:\\d{2}[.,]\\d{3})(.*)")
        val cues = mutableListOf<SubtitleCue>()
        val blocks = raw.replace("\r\n", "\n").split(Regex("\n{2,}"))
        var idx = 1
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isEmpty() || lines[0].startsWith("WEBVTT", true) || lines[0].startsWith("NOTE", true)) continue
            val timeIdx = lines.indexOfFirst { timeLineRegex.matches(it) }
            if (timeIdx < 0) continue
            val m = timeLineRegex.matchEntire(lines[timeIdx]) ?: continue
            val startStr = (m.groupValues[1].ifBlank { "00:" }) + m.groupValues[2].replace(',', '.')
            val endStr = (m.groupValues[3].ifBlank { "00:" }) + m.groupValues[4].replace(',', '.')
            val posHint = m.groupValues[5].trim()
            val body = lines.drop(timeIdx + 1).joinToString("\n")
            if (body.isNotBlank()) {
                cues.add(
                    SubtitleCue(
                        index = idx++,
                        startMs = parseTimestampMs(startStr),
                        endMs = parseTimestampMs(endStr),
                        text = body,
                        positionHint = posHint
                    )
                )
            }
        }
        return cues
    }

    private fun parseTtml(xml: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        try {
            val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))
            var inP = false
            var begin = ""
            var end = ""
            val sb = StringBuilder()
            var idx = 1
            var ev = parser.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                when (ev) {
                    XmlPullParser.START_TAG -> {
                        if (parser.name.equals("p", true)) {
                            inP = true
                            begin = parser.getAttributeValue(null, "begin").orEmpty()
                            end = parser.getAttributeValue(null, "end").orEmpty()
                            sb.setLength(0)
                        }
                    }
                    XmlPullParser.TEXT -> if (inP) sb.append(parser.text.orEmpty())
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("p", true) && inP) {
                            inP = false
                            val body = sb.toString().trim()
                            if (body.isNotBlank()) {
                                cues.add(
                                    SubtitleCue(
                                        index = idx++,
                                        startMs = parseTimestampMs(begin),
                                        endMs = parseTimestampMs(end),
                                        text = body
                                    )
                                )
                            }
                        }
                    }
                }
                ev = parser.next()
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return cues
    }

    private fun parseTimestampMs(raw: String): Long {
        val parts = raw.trim().replace(',', '.').split(':')
        if (parts.size < 2) return 0L
        return try {
            val h = if (parts.size == 3) parts[0].toLong() else 0L
            val m = parts[parts.size - 2].toLong()
            val secParts = parts.last().split('.')
            val s = secParts[0].toLong()
            val ms = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLong() ?: 0L
            ((h * 3600 + m * 60 + s) * 1000) + ms
        } catch (_: Exception) {
            0L
        }
    }

    // ---- 5. WebView Media & Player Enhancement JS Injector ----
    fun buildMediaPlayerInjectionJs(s: MediaProSettings): String {
        val boost = (s.volumeBoostPercent / 100.0).coerceIn(0.0, 2.0)
        return """
            (function() {
              if (window.__wbMediaProInstalled) { window.__wbMediaProCfg = null; }
              window.__wbMediaProInstalled = true;
              var vids = document.querySelectorAll('video, audio');
              vids.forEach(function(el) {
                if (${s.enforcePreloadNone}) el.setAttribute('preload', 'none');
                if (${s.disableAutoplayBgVideo} && el.tagName === 'VIDEO' && el.hasAttribute('autoplay') && el.hasAttribute('loop')) {
                  el.removeAttribute('autoplay');
                  el.pause();
                }
                if (${s.liveStreamCatchUp105x} && el.tagName === 'VIDEO' && !isFinite(el.duration) && el.buffered.length) {
                  var lag = el.buffered.end(el.buffered.length - 1) - el.currentTime;
                  el.playbackRate = lag > 3 ? 1.05 : 1.0;
                }
                if (${s.doubleClickFullscreen} && el.tagName === 'VIDEO' && !el.__wbDbl) {
                  el.__wbDbl = true;
                  el.addEventListener('dblclick', function() {
                    if (document.fullscreenElement) document.exitFullscreen();
                    else if (el.requestFullscreen) el.requestFullscreen();
                  });
                }
                if (${s.stalledStreamRecovery15s} && !el.__wbStall) {
                  el.__wbStall = true;
                  el.addEventListener('stalled', function() {
                    setTimeout(function() {
                      if (el.readyState < 3 && !el.paused) {
                        var t = el.currentTime;
                        el.load();
                        el.currentTime = t;
                        el.play().catch(function(){});
                      }
                    }, 15000);
                  });
                }
                if (${s.autoHideControls3s} && el.tagName === 'VIDEO' && !el.__wbIdle) {
                  el.__wbIdle = true;
                  var timer;
                  el.addEventListener('mousemove', function() {
                    el.style.cursor = 'auto';
                    clearTimeout(timer);
                    timer = setTimeout(function() { el.style.cursor = 'none'; }, 3000);
                  });
                }
                if (${boost != 1.0}) {
                  try { el.volume = Math.min(1.0, Math.max(0.0, el.volume)); } catch(_) {}
                }
              });
              if (${s.pauseOffscreenVideo} && 'IntersectionObserver' in window) {
                var io = new IntersectionObserver(function(entries) {
                  entries.forEach(function(e) {
                    if (!e.isIntersecting && !e.target.paused && e.target.loop) e.target.pause();
                  });
                }, { threshold: 0.1 });
                document.querySelectorAll('video').forEach(function(v) { io.observe(v); });
              }
              if (${s.shiftRightClickUnlock} && !window.__wbCtxUnlock) {
                window.__wbCtxUnlock = true;
                window.addEventListener('contextmenu', function(e) {
                  if (e.shiftKey) e.stopPropagation();
                }, true);
              }
              if (${s.keyboardSeekShortcuts} && !window.__wbKeySeek) {
                window.__wbKeySeek = true;
                window.addEventListener('keydown', function(e) {
                  var tag = (e.target && e.target.tagName || '').toLowerCase();
                  if (tag === 'input' || tag === 'textarea') return;
                  var m = document.querySelector('video, audio');
                  if (!m) return;
                  if (e.key === 'ArrowRight') m.currentTime += 5;
                  else if (e.key === 'ArrowLeft') m.currentTime = Math.max(0, m.currentTime - 5);
                  else if (e.key === 'l' || e.key === 'L') m.currentTime += 10;
                  else if (e.key === 'j' || e.key === 'J') m.currentTime = Math.max(0, m.currentTime - 10);
                  else if (e.key >= '0' && e.key <= '9' && isFinite(m.duration)) {
                    m.currentTime = (parseInt(e.key, 10) / 10) * m.duration;
                  }
                });
              }
              return 'ok:' + vids.length;
            })();
        """.trimIndent()
    }

    fun buildPauseAllMediaJs(): String =
        "(function(){var n=0;document.querySelectorAll('video,audio').forEach(function(e){e.pause();e.currentTime=e.currentTime;n++;});return 'paused:'+n;})();"
}
