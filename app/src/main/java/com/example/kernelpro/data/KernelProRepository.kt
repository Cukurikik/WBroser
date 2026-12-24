package com.example.kernelpro.data

import android.content.Context
import android.content.SharedPreferences
import com.example.kernelpro.domain.CrashLogRecord
import com.example.kernelpro.domain.KernelProSettings
import org.json.JSONArray
import org.json.JSONObject

class KernelProRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("wbroser_kernelpro_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): KernelProSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return KernelProSettings()
        return try {
            val o = JSONObject(raw)
            KernelProSettings(
                arenaPoolingEnabled = o.optBoolean("arenaPoolingEnabled", true),
                slabRecyclingEnabled = o.optBoolean("slabRecyclingEnabled", true),
                incrementalFrameBudgetEnabled = o.optBoolean("incrementalFrameBudgetEnabled", true),
                concurrentSweepWorkerEnabled = o.optBoolean("concurrentSweepWorkerEnabled", true),
                stringInterningEnabled = o.optBoolean("stringInterningEnabled", true),
                ropeLazyStringsEnabled = o.optBoolean("ropeLazyStringsEnabled", true),
                latin1CompressionEnabled = o.optBoolean("latin1CompressionEnabled", true),
                lockFreeRingBufferEnabled = o.optBoolean("lockFreeRingBufferEnabled", true),
                bloomFilterEnabled = o.optBoolean("bloomFilterEnabled", true),
                cssRuleIndexingEnabled = o.optBoolean("cssRuleIndexingEnabled", true),
                styleSharingCacheEnabled = o.optBoolean("styleSharingCacheEnabled", true),
                displayListCacheEnabled = o.optBoolean("displayListCacheEnabled", true),
                adaptiveVsyncHintEnabled = o.optBoolean("adaptiveVsyncHintEnabled", true),
                cooperativePreemptionEnabled = o.optBoolean("cooperativePreemptionEnabled", true),
                timerCoalescingEnabled = o.optBoolean("timerCoalescingEnabled", true),
                alignedWakeupEnabled = o.optBoolean("alignedWakeupEnabled", true),
                jitCodeCacheHintEnabled = o.optBoolean("jitCodeCacheHintEnabled", true),
                wasmCacheHintEnabled = o.optBoolean("wasmCacheHintEnabled", true),
                regexSafeEngineEnabled = o.optBoolean("regexSafeEngineEnabled", true),
                ahoCorasickTrackerEnabled = o.optBoolean("ahoCorasickTrackerEnabled", true),
                sqliteWalPreferred = o.optBoolean("sqliteWalPreferred", true),
                preparedStatementCacheEnabled = o.optBoolean("preparedStatementCacheEnabled", true),
                deferredCommitBatchingEnabled = o.optBoolean("deferredCommitBatchingEnabled", true),
                backgroundIdleCompactionEnabled = o.optBoolean("backgroundIdleCompactionEnabled", true),
                preWarmedRendererHint = o.optBoolean("preWarmedRendererHint", true),
                fastTabSwitchReuseEnabled = o.optBoolean("fastTabSwitchReuseEnabled", true),
                swapAwareTabDiscardEnabled = o.optBoolean("swapAwareTabDiscardEnabled", true),
                lowMemAutoTrimEnabled = o.optBoolean("lowMemAutoTrimEnabled", true),
                deterministicTracingEnabled = o.optBoolean("deterministicTracingEnabled", true),
                heapSamplingEnabled = o.optBoolean("heapSamplingEnabled", false),
                leakCheckOnBackgroundEnabled = o.optBoolean("leakCheckOnBackgroundEnabled", true),
                adaptiveCacheRamPercent = o.optInt("adaptiveCacheRamPercent", 12).coerceIn(4, 30),
                idleCompactionDelaySec = o.optInt("idleCompactionDelaySec", 20).coerceIn(5, 120),
                gpuBudgetMb = o.optInt("gpuBudgetMb", 192).coerceIn(64, 1024),
                alignedWakeupSec = o.optInt("alignedWakeupSec", 15).coerceIn(5, 60),
                vmBallooningMode = o.optBoolean("vmBallooningMode", false)
            )
        } catch (_: Exception) {
            KernelProSettings()
        }
    }

    fun saveSettings(s: KernelProSettings) {
        val o = JSONObject().apply {
            put("arenaPoolingEnabled", s.arenaPoolingEnabled)
            put("slabRecyclingEnabled", s.slabRecyclingEnabled)
            put("incrementalFrameBudgetEnabled", s.incrementalFrameBudgetEnabled)
            put("concurrentSweepWorkerEnabled", s.concurrentSweepWorkerEnabled)
            put("stringInterningEnabled", s.stringInterningEnabled)
            put("ropeLazyStringsEnabled", s.ropeLazyStringsEnabled)
            put("latin1CompressionEnabled", s.latin1CompressionEnabled)
            put("lockFreeRingBufferEnabled", s.lockFreeRingBufferEnabled)
            put("bloomFilterEnabled", s.bloomFilterEnabled)
            put("cssRuleIndexingEnabled", s.cssRuleIndexingEnabled)
            put("styleSharingCacheEnabled", s.styleSharingCacheEnabled)
            put("displayListCacheEnabled", s.displayListCacheEnabled)
            put("adaptiveVsyncHintEnabled", s.adaptiveVsyncHintEnabled)
            put("cooperativePreemptionEnabled", s.cooperativePreemptionEnabled)
            put("timerCoalescingEnabled", s.timerCoalescingEnabled)
            put("alignedWakeupEnabled", s.alignedWakeupEnabled)
            put("jitCodeCacheHintEnabled", s.jitCodeCacheHintEnabled)
            put("wasmCacheHintEnabled", s.wasmCacheHintEnabled)
            put("regexSafeEngineEnabled", s.regexSafeEngineEnabled)
            put("ahoCorasickTrackerEnabled", s.ahoCorasickTrackerEnabled)
            put("sqliteWalPreferred", s.sqliteWalPreferred)
            put("preparedStatementCacheEnabled", s.preparedStatementCacheEnabled)
            put("deferredCommitBatchingEnabled", s.deferredCommitBatchingEnabled)
            put("backgroundIdleCompactionEnabled", s.backgroundIdleCompactionEnabled)
            put("preWarmedRendererHint", s.preWarmedRendererHint)
            put("fastTabSwitchReuseEnabled", s.fastTabSwitchReuseEnabled)
            put("swapAwareTabDiscardEnabled", s.swapAwareTabDiscardEnabled)
            put("lowMemAutoTrimEnabled", s.lowMemAutoTrimEnabled)
            put("deterministicTracingEnabled", s.deterministicTracingEnabled)
            put("heapSamplingEnabled", s.heapSamplingEnabled)
            put("leakCheckOnBackgroundEnabled", s.leakCheckOnBackgroundEnabled)
            put("adaptiveCacheRamPercent", s.adaptiveCacheRamPercent)
            put("idleCompactionDelaySec", s.idleCompactionDelaySec)
            put("gpuBudgetMb", s.gpuBudgetMb)
            put("alignedWakeupSec", s.alignedWakeupSec)
            put("vmBallooningMode", s.vmBallooningMode)
        }
        prefs.edit().putString(KEY_SETTINGS, o.toString()).apply()
    }

    fun loadCrashLogs(): List<CrashLogRecord> {
        val raw = prefs.getString(KEY_CRASH_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CrashLogRecord(
                    id = o.optString("id"),
                    timestampMs = o.optLong("timestampMs", 0L),
                    threadName = o.optString("threadName"),
                    exceptionType = o.optString("exceptionType"),
                    message = o.optString("message"),
                    stackPreview = o.optString("stackPreview")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun appendCrashLog(record: CrashLogRecord) {
        val next = (listOf(record) + loadCrashLogs()).take(20)
        val arr = JSONArray()
        next.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("timestampMs", r.timestampMs)
                    put("threadName", r.threadName)
                    put("exceptionType", r.exceptionType)
                    put("message", r.message)
                    put("stackPreview", r.stackPreview)
                }
            )
        }
        prefs.edit().putString(KEY_CRASH_LOGS, arr.toString()).apply()
    }

    fun clearCrashLogs() {
        prefs.edit().remove(KEY_CRASH_LOGS).apply()
    }

    companion object {
        private const val KEY_SETTINGS = "kernel_settings"
        private const val KEY_CRASH_LOGS = "crash_logs"
    }
}
