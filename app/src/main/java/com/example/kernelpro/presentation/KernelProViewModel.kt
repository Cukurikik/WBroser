package com.example.kernelpro.presentation

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.Process
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.kernelpro.data.KernelProRepository
import com.example.kernelpro.domain.CpuCapabilityInfo
import com.example.kernelpro.domain.CrashLogRecord
import com.example.kernelpro.domain.HeapSamplePoint
import com.example.kernelpro.domain.KernelProEngine
import com.example.kernelpro.domain.KernelProSettings
import com.example.kernelpro.domain.KernelProUiState
import com.example.kernelpro.domain.KernelSectionTab
import com.example.kernelpro.domain.LogicalProcessInfo
import com.example.kernelpro.domain.MemoryPressureLevel
import com.example.kernelpro.domain.MemorySnapshot
import com.example.kernelpro.domain.ProcessRole
import com.example.kernelpro.domain.ThreadEntryInfo
import com.example.kernelpro.domain.TraceEventEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class KernelProViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repo = KernelProRepository(appContext)
    private val internPool = KernelProEngine.StringInternPool()
    private val traceSeq = AtomicLong(0L)

    // Named background workers matching OS thread registration semantics
    private val bgWorkerPool = Executors.newFixedThreadPool(2) { r ->
        Thread(r, "WBroser-BgKernel").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
        }
    }

    private val _state = MutableStateFlow(
        KernelProUiState(
            settings = repo.loadSettings(),
            crashLogs = repo.loadCrashLogs()
        )
    )
    val state: StateFlow<KernelProUiState> = _state.asStateFlow()

    init {
        installCrashHandlerOnce()
        val initialUrl = _state.value.urlParserInput
        _state.update {
            it.copy(
                parsedUrlReport = KernelProEngine.parseUrlZeroAlloc(initialUrl).describe(initialUrl)
            )
        }
        seedInitialInternTokens()
        refreshTelemetry(openTabCount = 1, reason = "startup")
    }

    override fun onCleared() {
        super.onCleared()
        bgWorkerPool.shutdownNow()
    }

    private fun installCrashHandlerOnce() {
        if (!crashHandlerInstalled.compareAndSet(false, true)) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                repo.appendCrashLog(
                    CrashLogRecord(
                        id = "cr_${UUID.randomUUID().toString().take(8)}",
                        timestampMs = System.currentTimeMillis(),
                        threadName = thread.name,
                        exceptionType = throwable.javaClass.simpleName,
                        message = throwable.message.orEmpty().take(240),
                        stackPreview = throwable.stackTrace.take(8).joinToString("\n") { "  at $it" }
                    )
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun seedInitialInternTokens() {
        listOf(
            "html", "head", "body", "div", "span", "script", "style", "link",
            "Accept", "Content-Type", "User-Agent", "Host", "Cookie", "Cache-Control",
            "display", "flex", "color", "background-color", "padding", "margin"
        ).forEach { token ->
            internPool.intern(token)
            internPool.intern(token)
        }
    }

    fun selectTab(tab: KernelSectionTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun showStatus(msg: String?) {
        _state.update { it.copy(statusMessage = msg) }
    }

    fun updateSettings(transform: (KernelProSettings) -> KernelProSettings) {
        val next = transform(_state.value.settings)
        repo.saveSettings(next)
        _state.update { it.copy(settings = next) }
        recordTrace("settings", "update", "ramCache%=${next.adaptiveCacheRamPercent}, gpuBudget=${next.gpuBudgetMb}MB")
        refreshTelemetry(openTabCount = _state.value.logicalProcesses.firstOrNull { it.role == ProcessRole.RENDERER }?.activeCount ?: 1, reason = "config")
    }

    fun refreshTelemetry(openTabCount: Int = 1, reason: String = "manual") {
        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.Default) {
                readMemorySnapshot(_state.value.settings)
            }
            val cpu = readCpuInfo()
            val threads = readActiveThreads()
            val safeTabs = openTabCount.coerceAtLeast(1)
            val pssMb = snapshot.totalPssKb / 1024
            val processes = listOf(
                LogicalProcessInfo(ProcessRole.BROWSER, "PID ${Process.myPid()}", "Foreground", 1, (pssMb * 0.30f).toInt().coerceAtLeast(8)),
                LogicalProcessInfo(ProcessRole.RENDERER, "Sandboxed Pool", if (safeTabs > 4) "EcoQoS (pasif)" else "Active", safeTabs, (pssMb * 0.45f).toInt().coerceAtLeast(12)),
                LogicalProcessInfo(ProcessRole.GPU, "Compositor", "High Priority", 1, (snapshot.graphicsPssKb / 1024).coerceAtLeast(4)),
                LogicalProcessInfo(ProcessRole.UTILITY, "Network & DiskIO", "Background", 2, (pssMb * 0.10f).toInt().coerceAtLeast(4))
            )
            val pressure = when {
                snapshot.isLowMemory || snapshot.availableRamBytes < snapshot.lowMemoryThresholdBytes -> MemoryPressureLevel.CRITICAL
                snapshot.totalRamBytes > 0L && (snapshot.availableRamBytes.toFloat() / snapshot.totalRamBytes) < 0.22f -> MemoryPressureLevel.MODERATE
                else -> MemoryPressureLevel.NORMAL
            }
            val newSample = HeapSamplePoint(
                timestampMs = snapshot.timestampMs,
                jvmUsedMb = snapshot.jvmUsedBytes / (1024f * 1024f),
                nativeUsedMb = snapshot.nativeHeapAllocatedBytes / (1024f * 1024f),
                pssMb = snapshot.totalPssKb / 1024f,
                label = reason
            )
            _state.update { st ->
                st.copy(
                    memory = snapshot,
                    cpuInfo = cpu,
                    threads = threads,
                    logicalProcesses = processes,
                    pressureLevel = pressure,
                    internPoolCount = internPool.size(),
                    internPoolSavedBytes = internPool.bytesSaved(),
                    heapSamples = (st.heapSamples + newSample).takeLast(24)
                )
            }
            recordTrace("telemetry", "refresh:$reason", "PSS=${pssMb}MB, avail=${snapshot.availableRamBytes / (1024 * 1024)}MB, pressure=${pressure.label}")
        }
    }

    @Suppress("DEPRECATION")
    fun onSystemMemoryPressure(trimLevel: Int) {
        val level = when {
            trimLevel >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE ||
                trimLevel == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> MemoryPressureLevel.CRITICAL
            trimLevel >= ComponentCallbacks2.TRIM_MEMORY_MODERATE ||
                trimLevel == ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE ||
                trimLevel == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> MemoryPressureLevel.MODERATE
            else -> MemoryPressureLevel.NORMAL
        }
        _state.update { it.copy(pressureLevel = level) }
        recordTrace("memory_bus", "onTrimMemory", "level=$trimLevel -> ${level.label}")
        if (level != MemoryPressureLevel.NORMAL && _state.value.settings.lowMemAutoTrimEnabled) {
            triggerMemoryTrimAndGc(level, openTabCount = 1, notifyUser = false)
        }
    }

    fun triggerMemoryTrimAndGc(
        simulatedLevel: MemoryPressureLevel = MemoryPressureLevel.MODERATE,
        openTabCount: Int = 1,
        notifyUser: Boolean = true
    ) {
        viewModelScope.launch {
            val beforeMb = _state.value.memory.jvmUsedBytes / (1024f * 1024f)
            withContext(Dispatchers.Default) {
                if (simulatedLevel == MemoryPressureLevel.CRITICAL) {
                    internPool.clear()
                    seedInitialInternTokens()
                }
                Runtime.getRuntime().gc()
            }
            val afterSnap = readMemorySnapshot(_state.value.settings)
            val afterMb = afterSnap.jvmUsedBytes / (1024f * 1024f)
            val delta = afterMb - beforeMb
            _state.update {
                it.copy(
                    pressureLevel = simulatedLevel,
                    memory = afterSnap,
                    lastLeakDeltaMb = delta,
                    internPoolCount = internPool.size(),
                    internPoolSavedBytes = internPool.bytesSaved(),
                    statusMessage = if (notifyUser) {
                        "Trim ${simulatedLevel.label} & GC selesai (${String.format("%.1f", beforeMb)} MB → ${String.format("%.1f", afterMb)} MB)."
                    } else it.statusMessage
                )
            }
            recordTrace("gc", "trim_${simulatedLevel.name.lowercase()}", "before=${beforeMb}MB, after=${afterMb}MB, delta=${delta}MB")
            refreshTelemetry(openTabCount = openTabCount, reason = "post_gc")
        }
    }

    fun runMicroBenchmarks() {
        _state.update { it.copy(isRunningBenchmark = true) }
        bgWorkerPool.execute {
            val results = KernelProEngine.runAllBenchmarks()
            val totalUs = results.sumOf { it.durationUs }
            _state.update {
                it.copy(
                    benchmarks = results,
                    isRunningBenchmark = false,
                    statusMessage = "${results.size} uji kernel selesai dalam ${totalUs / 1000.0} ms."
                )
            }
            recordTrace("benchmark", "suite_complete", "count=${results.size}, totalUs=$totalUs")
        }
    }

    fun updateUrlParserInput(raw: String) {
        val parsed = KernelProEngine.parseUrlZeroAlloc(raw).describe(raw)
        _state.update { it.copy(urlParserInput = raw, parsedUrlReport = parsed) }
    }

    fun runLeakDeltaCheck() {
        val samples = _state.value.heapSamples
        if (samples.size < 2) {
            refreshTelemetry(reason = "leak_baseline")
            showStatus("Baseline heap diambil. Tekan lagi setelah aktivitas tab untuk melihat selisih.")
            return
        }
        val first = samples.first().jvmUsedMb
        val last = samples.last().jvmUsedMb
        val delta = last - first
        _state.update {
            it.copy(
                lastLeakDeltaMb = delta,
                statusMessage = "Selisih heap sampel awal→akhir: ${String.format("%+.2f", delta)} MB."
            )
        }
        recordTrace("heap_profiler", "leak_delta", "first=${first}MB, last=${last}MB, delta=${delta}MB")
    }

    fun clearTraceLog() {
        _state.update { it.copy(traceEvents = emptyList(), statusMessage = "Log trace dibersihkan.") }
    }

    fun clearCrashLogs() {
        repo.clearCrashLogs()
        _state.update { it.copy(crashLogs = emptyList(), statusMessage = "Catatan crash dibersihkan.") }
    }

    fun recordTrace(category: String, eventName: String, detail: String) {
        if (!_state.value.settings.deterministicTracingEnabled) return
        val entry = TraceEventEntry(
            seq = traceSeq.incrementAndGet(),
            timestampNs = System.nanoTime(),
            wallTimeMs = System.currentTimeMillis(),
            category = category,
            eventName = eventName,
            detail = detail
        )
        _state.update { st -> st.copy(traceEvents = (listOf(entry) + st.traceEvents).take(120)) }
    }

    fun exportDiagnosticsJson(): String {
        val st = _state.value
        return JSONObject().apply {
            put("generatedAtMs", System.currentTimeMillis())
            put("pressureLevel", st.pressureLevel.name)
            put("memory", JSONObject().apply {
                put("totalRamBytes", st.memory.totalRamBytes)
                put("availableRamBytes", st.memory.availableRamBytes)
                put("jvmUsedBytes", st.memory.jvmUsedBytes)
                put("jvmMaxBytes", st.memory.jvmMaxBytes)
                put("nativeHeapAllocatedBytes", st.memory.nativeHeapAllocatedBytes)
                put("totalPssKb", st.memory.totalPssKb)
                put("graphicsPssKb", st.memory.graphicsPssKb)
                put("stackPssKb", st.memory.stackPssKb)
                put("adaptiveCacheBudgetMb", st.memory.adaptiveCacheBudgetMb)
            })
            put("cpu", JSONObject().apply {
                put("cores", st.cpuInfo.cores)
                put("primaryAbi", st.cpuInfo.primaryAbi)
                put("is64Bit", st.cpuInfo.is64Bit)
                put("vmName", st.cpuInfo.vmName)
                put("vmVersion", st.cpuInfo.vmVersion)
            })
            put("benchmarks", JSONArray().apply {
                st.benchmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("name", b.name)
                        put("durationUs", b.durationUs)
                        put("summary", b.summary)
                        put("passed", b.passed)
                    })
                }
            })
            put("traceEvents", JSONArray().apply {
                st.traceEvents.forEach { t ->
                    put(JSONObject().apply {
                        put("seq", t.seq)
                        put("tsNs", t.timestampNs)
                        put("cat", t.category)
                        put("name", t.eventName)
                        put("detail", t.detail)
                    })
                }
            })
            put("crashLogs", JSONArray().apply {
                st.crashLogs.forEach { c ->
                    put(JSONObject().apply {
                        put("ts", c.timestampMs)
                        put("thread", c.threadName)
                        put("type", c.exceptionType)
                        put("msg", c.message)
                    })
                }
            })
        }.toString(2)
    }

    private fun readMemorySnapshot(settings: KernelProSettings): MemorySnapshot {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)

        val rt = Runtime.getRuntime()
        val jvmMax = rt.maxMemory()
        val jvmTotal = rt.totalMemory()
        val jvmUsed = (jvmTotal - rt.freeMemory()).coerceAtLeast(0L)

        val dmi = Debug.MemoryInfo()
        Debug.getMemoryInfo(dmi)

        val totalRamMb = (mi.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(256)
        val rawBudget = (totalRamMb * settings.adaptiveCacheRamPercent) / 100
        val vmAdjusted = if (settings.vmBallooningMode) (rawBudget * 2) / 3 else rawBudget
        val adaptiveBudgetMb = vmAdjusted.coerceIn(32, 1024)

        return MemorySnapshot(
            timestampMs = System.currentTimeMillis(),
            totalRamBytes = mi.totalMem,
            availableRamBytes = mi.availMem,
            lowMemoryThresholdBytes = mi.threshold,
            isLowMemory = mi.lowMemory,
            jvmMaxBytes = jvmMax,
            jvmTotalBytes = jvmTotal,
            jvmUsedBytes = jvmUsed,
            nativeHeapSizeBytes = Debug.getNativeHeapSize(),
            nativeHeapAllocatedBytes = Debug.getNativeHeapAllocatedSize(),
            nativeHeapFreeBytes = Debug.getNativeHeapFreeSize(),
            totalPssKb = dmi.totalPss,
            javaHeapPssKb = dmi.getMemoryStat("summary.java-heap")?.toIntOrNull() ?: 0,
            nativeHeapPssKb = dmi.getMemoryStat("summary.native-heap")?.toIntOrNull() ?: 0,
            graphicsPssKb = dmi.getMemoryStat("summary.graphics")?.toIntOrNull() ?: 0,
            stackPssKb = dmi.getMemoryStat("summary.stack")?.toIntOrNull() ?: 0,
            privateDirtyKb = dmi.totalPrivateDirty,
            adaptiveCacheBudgetMb = adaptiveBudgetMb
        )
    }

    private fun readCpuInfo(): CpuCapabilityInfo {
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val primary = abis.firstOrNull().orEmpty()
        val is64 = Build.SUPPORTED_64_BIT_ABIS?.isNotEmpty() == true
        return CpuCapabilityInfo(
            cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            primaryAbi = primary,
            supportedAbis = abis,
            is64Bit = is64,
            vmName = System.getProperty("java.vm.name").orEmpty(),
            vmVersion = System.getProperty("java.vm.version").orEmpty(),
            monotonicTickNs = System.nanoTime(),
            pageHintLabel = if (is64) "OS ARM64 / 4 KB–16 KB" else "32-bit / 4 KB"
        )
    }

    private fun readActiveThreads(): List<ThreadEntryInfo> {
        return runCatching {
            Thread.getAllStackTraces().keys
                .sortedWith(compareByDescending<Thread> { it.name.contains("WBroser") || it.name == "main" }.thenBy { it.name })
                .take(28)
                .map { t ->
                    ThreadEntryInfo(
                        id = t.id,
                        name = t.name,
                        state = t.state.name,
                        priority = t.priority,
                        isDaemon = t.isDaemon
                    )
                }
        }.getOrDefault(emptyList())
    }

    companion object {
        private val crashHandlerInstalled = AtomicBoolean(false)
    }
}
