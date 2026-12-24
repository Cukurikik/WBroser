package com.example.gpupro.domain

import java.security.MessageDigest
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object WgslShaderEngine {

    private val ENTRY_REGEX = Regex("""@(vertex|fragment|compute)\b[^;{]*?\bfn\s+([A-Za-z_][A-Za-z0-9_]*)""")
    private val GROUP_BINDING_REGEX = Regex("""@group\s*\(\s*(\d+)\s*\)\s*@binding\s*\(\s*(\d+)\s*\)""")
    private val WORKGROUP_REGEX = Regex("""@workgroup_size\s*\(([^)]+)\)""")
    private val STRUCT_REGEX = Regex("""struct\s+([A-Za-z_][A-Za-z0-9_]*)\s*\{([^}]*)\}""")
    private val FIELD_REGEX = Regex("""([A-Za-z_][A-Za-z0-9_]*)\s*:\s*([A-Za-z0-9_<>]+)""")
    private val UNIFORM_VAR_REGEX = Regex("""var<\s*uniform\s*>\s+[A-Za-z_][A-Za-z0-9_]*\s*:\s*([A-Za-z_][A-Za-z0-9_]*)""")
    private val STORAGE_VAR_REGEX = Regex("""var<\s*storage\b""")

    fun compileAndValidate(source: String, settings: GpuProSettings): WgslCompileResult {
        val startNs = System.nanoTime()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val alignIssues = mutableListOf<UniformAlignmentIssue>()

        val trimmed = source.trim()
        if (trimmed.isEmpty()) {
            return WgslCompileResult(
                valid = false,
                errors = listOf("Kode WGSL kosong."),
                compileDurationMs = (System.nanoTime() - startNs) / 1_000_000.0
            )
        }

        // Brace & paren balance check
        var braces = 0
        var parens = 0
        for (ch in source) {
            when (ch) {
                '{' -> braces++
                '}' -> braces--
                '(' -> parens++
                ')' -> parens--
            }
            if (braces < 0) {
                errors.add("Tanda kurung kurawal tutup '}' berlebih.")
                break
            }
            if (parens < 0) {
                errors.add("Tanda kurung tutup ')' berlebih.")
                break
            }
        }
        if (braces > 0) errors.add("Tanda kurung kurawal '{' belum ditutup ($braces).")
        if (parens > 0) errors.add("Tanda kurung '(' belum ditutup ($parens).")

        // Entry points
        val entryMatches = ENTRY_REGEX.findAll(source).toList()
        val entryPoints = entryMatches.map { "@${it.groupValues[1]} ${it.groupValues[2]}" }
        val stages = entryMatches.map { it.groupValues[1] }.distinct()
        if (entryPoints.isEmpty()) {
            warnings.add("Tidak ditemukan entry point @vertex, @fragment, atau @compute.")
        }

        // Resource bindings & storage/uniform buffers
        val bindings = GROUP_BINDING_REGEX.findAll(source).toList()
        val distinctGroups = bindings.map { it.groupValues[1] }.distinct().size
        val uniformVars = UNIFORM_VAR_REGEX.findAll(source).toList()
        val uniformStructNames = uniformVars.map { it.groupValues[1] }.toSet()
        val storageCount = STORAGE_VAR_REGEX.findAll(source).count()
        val usesStorageTex = source.contains("texture_storage_")

        val wgMatch = WORKGROUP_REGEX.find(source)
        val wgSize = wgMatch?.groupValues?.get(1)?.replace(" ", "") ?: "—"
        if ("compute" in stages && wgMatch == null) {
            errors.add("Shader @compute wajib mendeklarasikan @workgroup_size(...).")
        }

        // Feature gates
        val usesF16 = source.contains("enable f16") || Regex("""\bf16\b""").containsMatchIn(source)
        val usesSubgroups = source.contains("enable subgroups") || source.contains("subgroup")
        if (usesF16 && !settings.webGpuF16Enabled) {
            warnings.add("Ekstensi f16 dipakai di shader tetapi dinonaktifkan di kebijakan pipeline.")
        }
        if (usesSubgroups && !settings.webGpuSubgroupsEnabled) {
            warnings.add("Operasi subgroups dipakai tetapi dinonaktifkan di kebijakan pipeline.")
        }

        // Watchdog / unbounded loop guard
        if (Regex("""while\s*\(\s*true\s*\)""").containsMatchIn(source) && !source.contains("break")) {
            errors.add("Terdeteksi while(true) tanpa break — berisiko memicu GPU watchdog timeout.")
        }
        if (Regex("""loop\s*\{""").containsMatchIn(source) && !source.contains("break")) {
            errors.add("Terdeteksi loop {} tanpa break — melanggar batas eksekusi shader aman.")
        }

        // Robust buffer access check hint
        if (settings.robustBufferAccess && Regex("""\[\s*i\s*\]""").containsMatchIn(source) &&
            !source.contains("arrayLength")
        ) {
            warnings.add("Akses array terdeteksi tanpa pengecekan arrayLength(); pengaman batas aktif.")
        }

        // Uniform buffer 16-byte alignment guard
        val structs = STRUCT_REGEX.findAll(source).toList()
        for (st in structs) {
            val sName = st.groupValues[1]
            if (sName in uniformStructNames) {
                val body = st.groupValues[2]
                var offset = 0
                val fields = FIELD_REGEX.findAll(body).toList()
                for (f in fields) {
                    val fName = f.groupValues[1]
                    val fType = f.groupValues[2]
                    val (size, align) = wgslTypeLayout(fType)
                    val alignedOffset = ((offset + align - 1) / align) * align
                    if (alignedOffset != offset) {
                        alignIssues.add(
                            UniformAlignmentIssue(
                                structName = sName,
                                fieldName = fName,
                                declaredType = fType,
                                expectedAlignBytes = align,
                                message = "Padding implisit ${alignedOffset - offset} byte sebelum '$fName' ($fType butuh align $align-byte)."
                            )
                        )
                    }
                    offset = alignedOffset + size
                }
                if (offset % 16 != 0) {
                    alignIssues.add(
                        UniformAlignmentIssue(
                            structName = sName,
                            fieldName = "(akhir struct)",
                            declaredType = "$offset byte",
                            expectedAlignBytes = 16,
                            message = "Ukuran total struct uniform ($offset B) sebaiknya kelipatan 16 byte."
                        )
                    )
                }
            }
        }

        val hash = sha256Hex(source).take(12).uppercase()
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        val spirvPreview = buildSpirvIrPreview(hash, stages, bindings.size, storageCount, usesF16, wgSize)

        return WgslCompileResult(
            valid = errors.isEmpty(),
            cacheKey = "WGSL-$hash",
            stageSummary = if (stages.isEmpty()) "module" else stages.joinToString(" · "),
            entryPoints = entryPoints,
            bindGroupCount = distinctGroups,
            uniformBufferCount = uniformVars.size,
            storageBufferCount = storageCount,
            storageTextureCount = usesStorageTex,
            usesF16 = usesF16,
            usesSubgroups = usesSubgroups,
            workgroupSize = wgSize,
            uniformIssues = alignIssues,
            warnings = warnings,
            errors = errors,
            spirvIrPreview = spirvPreview,
            compileDurationMs = elapsedMs
        )
    }

    private fun wgslTypeLayout(type: String): Pair<Int, Int> = when {
        type.startsWith("mat4x4") -> 64 to 16
        type.startsWith("mat3x3") -> 48 to 16
        type.startsWith("mat2x2") -> 16 to 8
        type.startsWith("vec4") -> 16 to 16
        type.startsWith("vec3") -> 12 to 16
        type.startsWith("vec2") -> 8 to 8
        type == "f32" || type == "i32" || type == "u32" -> 4 to 4
        type == "f16" -> 2 to 2
        else -> 16 to 16
    }

    private fun buildSpirvIrPreview(
        hash: String,
        stages: List<String>,
        bindings: Int,
        storage: Int,
        f16: Boolean,
        wgSize: String
    ): String = buildString {
        appendLine("; SPIR-V Intermediate Summary [$hash]")
        appendLine("OpCapability Shader" + if (f16) " · Float16" else "")
        appendLine("OpMemoryModel Logical GLSL450")
        if (stages.isNotEmpty()) appendLine("; Stages: ${stages.joinToString(", ")}")
        appendLine("; Bindings: $bindings · Storage Buffers: $storage")
        if (wgSize != "—") appendLine("OpExecutionMode %main LocalSize $wgSize")
        appendLine("OpName %main \"main\"")
    }.trimEnd()

    fun runComputeBenchmark(
        itemCount: Int = 16_384,
        iterations: Int = 12,
        targetFps: Int = 60
    ): GpuComputeBenchResult {
        val posX = FloatArray(itemCount) { (it % 256) * 0.01f }
        val posY = FloatArray(itemCount) { (it / 256) * 0.01f }
        val startNs = System.nanoTime()

        for (step in 0 until iterations) {
            val t = step * 0.016f
            for (i in 0 until itemCount) {
                val x = posX[i]
                val y = posY[i]
                val r = sqrt(x * x + y * y + 0.001f)
                posX[i] = x + sin(r + t) * 0.005f
                posY[i] = y + cos(r - t) * 0.005f
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        var sum = 0.0
        for (i in 0 until itemCount step 16) sum += posX[i] + posY[i]
        val totalOps = itemCount.toDouble() * iterations.toDouble() * 8.0
        val mops = if (elapsedMs > 0.0) (totalOps / (elapsedMs / 1000.0)) / 1_000_000.0 else 0.0

        val budgetMs = 1000.0 / targetFps.coerceIn(30, 144)
        val recommendedScale = when {
            elapsedMs <= budgetMs * 0.65 -> 1.0f
            elapsedMs <= budgetMs -> 0.9f
            elapsedMs <= budgetMs * 1.6 -> 0.75f
            else -> 0.6f
        }
        val notes = if (recommendedScale >= 1.0f) {
            "Headroom aman untuk target $targetFps FPS pada skala resolusi 100%."
        } else {
            "Disarankan skala resolusi ${(recommendedScale * 100).toInt()}% agar frame tetap stabil di $targetFps FPS."
        }

        return GpuComputeBenchResult(
            ranAtMs = System.currentTimeMillis(),
            itemCount = itemCount,
            iterations = iterations,
            durationMs = elapsedMs,
            throughputMops = mops,
            checksum = "%.4f".format(sum),
            recommendedScale = recommendedScale,
            notes = notes
        )
    }

    private fun sha256Hex(text: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        return md.digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
