package com.example.performance.domain

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.example.data.HOME_URL
import com.example.data.TabItem
import com.example.util.SmartOmniboxEngine
import java.io.File

/**
 * Pure domain + Android telemetry helper reading real RAM, battery, thermal status,
 * cache directory size, and injecting performance optimization scripts into WebViews.
 */
object PerformanceEngine {

    fun captureSystemSnapshot(context: Context, coldStartMs: Long): SystemResourceSnapshot {
        val rt = Runtime.getRuntime()
        val heapUsedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt()
        val heapMaxMb = (rt.maxMemory() / (1024L * 1024L)).toInt()

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val availMb = (mi.availMem / (1024L * 1024L)).toInt()
        val totalMb = (mi.totalMem / (1024L * 1024L)).toInt()

        val bm = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bm?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bm?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = bm?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val thermalHot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (pm?.currentThermalStatus ?: 0) >= PowerManager.THERMAL_STATUS_MODERATE
        } else false

        val cacheBytes = calculateDirSize(context.cacheDir)
        val cacheMb = (cacheBytes / (1024L * 1024L)).toInt()

        return SystemResourceSnapshot(
            appHeapUsedMb = heapUsedMb,
            appHeapMaxMb = heapMaxMb.coerceAtLeast(1),
            deviceRamAvailableMb = availMb,
            deviceRamTotalMb = totalMb.coerceAtLeast(1),
            isLowMemory = mi.lowMemory,
            batteryPercent = batteryPct,
            isBatteryCharging = charging,
            isThermalThrottling = thermalHot,
            coldStartMs = coldStartMs,
            cacheUsedMb = cacheMb
        )
    }

    fun calculateTabUsages(tabs: List<TabItem>, activeTabId: String, liveTabIds: Set<String>): List<TabResourceUsage> {
        return tabs.map { tab ->
            val isLive = tab.id in liveTabIds
            val estRam = when {
                tab.url == HOME_URL -> 8
                tab.isHibernated || !isLive -> 4
                tab.isPlayingAudio -> 96
                tab.id == activeTabId -> 72
                else -> 44
            }
            val ageMin = (System.currentTimeMillis() - tab.createdAt) / 60_000L
            val suspect = isLive && !tab.isHibernated && tab.id != activeTabId && ageMin > 45 && estRam >= 64
            TabResourceUsage(
                tabId = tab.id,
                title = tab.displayTitle,
                host = SmartOmniboxEngine.extractHost(tab.url).ifBlank { "WBroser" },
                isActive = tab.id == activeTabId,
                isHibernated = tab.isHibernated,
                isPlayingAudio = tab.isPlayingAudio,
                estimatedRamMb = estRam,
                isMemoryLeakSuspect = suspect
            )
        }
    }

    fun computeHealthReport(
        settings: PerformanceSettings,
        snapshot: SystemResourceSnapshot,
        hibernatedCount: Int,
        totalTabCount: Int
    ): PerformanceHealthReport {
        val checks = listOf(
            settings.memorySaverEnabled to "Aktifkan Memory Saver Mode",
            settings.lazyTabLoadingOnStartup to "Aktifkan Lazy Tab Loading saat startup",
            settings.hardwareAccelerationEnabled to "Aktifkan akselerasi hardware GPU",
            settings.lazyImagesAndIframes to "Aktifkan Lazy Image & Iframe loading",
            settings.backgroundThreadThrottling to "Aktifkan throttling tab latar belakang",
            settings.bfcacheEnabled to "Aktifkan Back-Forward Cache (bfcache)",
            settings.preventLayoutShift to "Aktifkan pencegahan Layout Shift (CLS)",
            settings.safeFontFallback to "Aktifkan Safe Font Fallback (cegah FOIT)"
        )
        val active = checks.count { it.first }
        var score = ((active.toFloat() / checks.size.toFloat()) * 85f).toInt()
        if (!snapshot.isLowMemory) score += 10
        if (!snapshot.isThermalThrottling) score += 5
        if (snapshot.appHeapUsedMb > snapshot.appHeapMaxMb * 0.8f) score -= 12
        if (totalTabCount > 12 && hibernatedCount == 0) score -= 10
        score = score.coerceIn(0, 100)

        val recs = checks.filter { !it.first }.map { it.second }.toMutableList()
        if (snapshot.isLowMemory) recs.add("Memori perangkat kritis — aktifkan Reset Performa")
        if (snapshot.isThermalThrottling) recs.add("Perangkat hangat — aktifkan Energy Saver / 30 FPS")
        if (snapshot.cacheUsedMb > settings.diskCacheLimitMb) recs.add("Cache melebihi batas (${snapshot.cacheUsedMb} MB) — bersihkan cache")

        val grade = when {
            score >= 90 -> "A+"
            score >= 80 -> "A"
            score >= 68 -> "B"
            score >= 55 -> "C"
            else -> "D"
        }
        val summary = when {
            snapshot.isLowMemory -> "Memori terbatas"
            snapshot.isThermalThrottling -> "Suhu perangkat meningkat"
            score >= 85 -> "Sangat efisien & responsif"
            else -> "Dapat dioptimalkan"
        }
        return PerformanceHealthReport(score, grade, summary, active, recs)
    }

    fun clearDiskCacheSafe(context: Context): Int {
        val before = calculateDirSize(context.cacheDir)
        runCatching { deleteChildren(context.cacheDir) }
        val after = calculateDirSize(context.cacheDir)
        return ((before - after) / (1024L * 1024L)).toInt().coerceAtLeast(0)
    }

    fun buildOptimizationScript(settings: PerformanceSettings): String {
        val sb = StringBuilder("(function(){try{")
        if (settings.lazyImagesAndIframes) {
            sb.append(
                """
                document.querySelectorAll('img:not([loading])').forEach(function(i){i.setAttribute('loading','lazy');i.setAttribute('decoding','async');});
                document.querySelectorAll('iframe:not([loading])').forEach(function(f){f.setAttribute('loading','lazy');});
                """.trimIndent()
            )
        }
        if (settings.preventLayoutShift) {
            sb.append(
                """
                document.querySelectorAll('img').forEach(function(img){
                  if(!img.style.aspectRatio && img.naturalWidth>0 && img.naturalHeight>0){
                    img.style.aspectRatio=img.naturalWidth+'/'+img.naturalHeight;
                  }
                });
                """.trimIndent()
            )
        }
        if (settings.safeFontFallback) {
            sb.append(
                """
                if(!document.getElementById('__wb_font_swap')){
                  var fs=document.createElement('style');
                  fs.id='__wb_font_swap';
                  fs.textContent='body,p,span,a,li{font-display:swap!important;}';
                  (document.head||document.documentElement).appendChild(fs);
                }
                """.trimIndent()
            )
        }
        if (settings.reduceAnimationsLowSpec || settings.energySaverEnabled) {
            sb.append(
                """
                if(!document.getElementById('__wb_lowspec')){
                  var ls=document.createElement('style');
                  ls.id='__wb_lowspec';
                  ls.textContent='*,*::before,*::after{animation-duration:0.01ms!important;transition-duration:0.01ms!important;scroll-behavior:auto!important;}';
                  (document.head||document.documentElement).appendChild(ls);
                }
                """.trimIndent()
            )
        }
        if (settings.backgroundThreadThrottling) {
            sb.append(
                """
                if(!window.__wbTimerThrottle){
                  window.__wbTimerThrottle=true;
                  var origSetI=window.setInterval;
                  window.setInterval=function(fn,ms){
                    var eff=(document.hidden && ms<1000)?1000:ms;
                    return origSetI.call(window,fn,eff);
                  };
                }
                """.trimIndent()
            )
        }
        sb.append("}catch(e){}})();")
        return sb.toString()
    }

    private fun calculateDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { calculateDirSize(it) } ?: 0L
    }

    private fun deleteChildren(dir: File?) {
        if (dir == null || !dir.exists()) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) deleteChildren(child)
            child.delete()
        }
    }
}
