package com.example.kernelpro.domain

enum class MemoryPressureLevel(val label: String) {
    NORMAL("Normal"),
    MODERATE("Moderat"),
    CRITICAL("Kritis")
}

enum class KernelSectionTab(val label: String) {
    INTERNALS("Dasbor"),
    STRUCTURES("Struktur & Uji"),
    TUNING("Mesin & Cache"),
    DIAGNOSTICS("Trace & Log")
}

enum class ProcessRole(val label: String, val flag: String) {
    BROWSER("Browser UI", "--type=browser"),
    RENDERER("Perender Tab", "--type=renderer"),
    GPU("Compositor GPU", "--type=gpu-process"),
    UTILITY("Utilitas I/O & Jaringan", "--type=utility")
}

data class MemorySnapshot(
    val timestampMs: Long = System.currentTimeMillis(),
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val lowMemoryThresholdBytes: Long = 0L,
    val isLowMemory: Boolean = false,
    val jvmMaxBytes: Long = 0L,
    val jvmTotalBytes: Long = 0L,
    val jvmUsedBytes: Long = 0L,
    val nativeHeapSizeBytes: Long = 0L,
    val nativeHeapAllocatedBytes: Long = 0L,
    val nativeHeapFreeBytes: Long = 0L,
    val totalPssKb: Int = 0,
    val javaHeapPssKb: Int = 0,
    val nativeHeapPssKb: Int = 0,
    val graphicsPssKb: Int = 0,
    val stackPssKb: Int = 0,
    val privateDirtyKb: Int = 0,
    val adaptiveCacheBudgetMb: Int = 64
)

data class CpuCapabilityInfo(
    val cores: Int = 1,
    val primaryAbi: String = "",
    val supportedAbis: List<String> = emptyList(),
    val is64Bit: Boolean = false,
    val vmName: String = "",
    val vmVersion: String = "",
    val monotonicTickNs: Long = 0L,
    val pageHintLabel: String = "4 KB (Standar OS)"
)

data class ThreadEntryInfo(
    val id: Long,
    val name: String,
    val state: String,
    val priority: Int,
    val isDaemon: Boolean
)

data class LogicalProcessInfo(
    val role: ProcessRole,
    val pidLabel: String,
    val qosLabel: String,
    val activeCount: Int,
    val estMemoryMb: Int
)

data class BenchmarkResult(
    val id: String,
    val name: String,
    val summary: String,
    val durationUs: Long,
    val detail: String,
    val passed: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis()
)

data class HeapSamplePoint(
    val timestampMs: Long,
    val jvmUsedMb: Float,
    val nativeUsedMb: Float,
    val pssMb: Float,
    val label: String
)

data class TraceEventEntry(
    val seq: Long,
    val timestampNs: Long,
    val wallTimeMs: Long,
    val category: String,
    val eventName: String,
    val detail: String
)

data class CrashLogRecord(
    val id: String,
    val timestampMs: Long,
    val threadName: String,
    val exceptionType: String,
    val message: String,
    val stackPreview: String
)

data class KernelProSettings(
    val arenaPoolingEnabled: Boolean = true,
    val slabRecyclingEnabled: Boolean = true,
    val incrementalFrameBudgetEnabled: Boolean = true,
    val concurrentSweepWorkerEnabled: Boolean = true,
    val stringInterningEnabled: Boolean = true,
    val ropeLazyStringsEnabled: Boolean = true,
    val latin1CompressionEnabled: Boolean = true,
    val lockFreeRingBufferEnabled: Boolean = true,
    val bloomFilterEnabled: Boolean = true,
    val cssRuleIndexingEnabled: Boolean = true,
    val styleSharingCacheEnabled: Boolean = true,
    val displayListCacheEnabled: Boolean = true,
    val adaptiveVsyncHintEnabled: Boolean = true,
    val cooperativePreemptionEnabled: Boolean = true,
    val timerCoalescingEnabled: Boolean = true,
    val alignedWakeupEnabled: Boolean = true,
    val jitCodeCacheHintEnabled: Boolean = true,
    val wasmCacheHintEnabled: Boolean = true,
    val regexSafeEngineEnabled: Boolean = true,
    val ahoCorasickTrackerEnabled: Boolean = true,
    val sqliteWalPreferred: Boolean = true,
    val preparedStatementCacheEnabled: Boolean = true,
    val deferredCommitBatchingEnabled: Boolean = true,
    val backgroundIdleCompactionEnabled: Boolean = true,
    val preWarmedRendererHint: Boolean = true,
    val fastTabSwitchReuseEnabled: Boolean = true,
    val swapAwareTabDiscardEnabled: Boolean = true,
    val lowMemAutoTrimEnabled: Boolean = true,
    val deterministicTracingEnabled: Boolean = true,
    val heapSamplingEnabled: Boolean = false,
    val leakCheckOnBackgroundEnabled: Boolean = true,
    val adaptiveCacheRamPercent: Int = 12,
    val idleCompactionDelaySec: Int = 20,
    val gpuBudgetMb: Int = 192,
    val alignedWakeupSec: Int = 15,
    val vmBallooningMode: Boolean = false
)

data class KernelProUiState(
    val settings: KernelProSettings = KernelProSettings(),
    val selectedTab: KernelSectionTab = KernelSectionTab.INTERNALS,
    val pressureLevel: MemoryPressureLevel = MemoryPressureLevel.NORMAL,
    val memory: MemorySnapshot = MemorySnapshot(),
    val cpuInfo: CpuCapabilityInfo = CpuCapabilityInfo(),
    val threads: List<ThreadEntryInfo> = emptyList(),
    val logicalProcesses: List<LogicalProcessInfo> = emptyList(),
    val benchmarks: List<BenchmarkResult> = emptyList(),
    val heapSamples: List<HeapSamplePoint> = emptyList(),
    val traceEvents: List<TraceEventEntry> = emptyList(),
    val crashLogs: List<CrashLogRecord> = emptyList(),
    val internPoolCount: Int = 0,
    val internPoolSavedBytes: Long = 0L,
    val lastLeakDeltaMb: Float? = null,
    val isRunningBenchmark: Boolean = false,
    val urlParserInput: String = "https://developer.android.com:443/topic/performance?tab=memory#gc",
    val parsedUrlReport: String = "",
    val statusMessage: String? = null
)
