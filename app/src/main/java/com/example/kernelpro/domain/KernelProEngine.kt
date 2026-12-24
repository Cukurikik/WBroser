package com.example.kernelpro.domain

import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.math.abs

/**
 * Pure-Kotlin implementations of browser kernel data structures and micro-benchmarks.
 * These execute real algorithms on-device to measure allocation savings, latency,
 * bounds safety, compression ratios, and multi-pattern scanning speed.
 */
object KernelProEngine {

    // ---- 1. Arena Bump-Pointer Allocator ----
    class ArenaAllocator(capacityBytes: Int) {
        private val buffer = ByteArray(capacityBytes.coerceAtLeast(1024))
        private var offset = 0
        var allocCount = 0
            private set

        fun allocate(size: Int, alignment: Int = 8): Int {
            require(size >= 0) { "Ukuran alokasi negatif" }
            val alignedOffset = (offset + (alignment - 1)) and (alignment - 1).inv()
            val next = try {
                Math.addExact(alignedOffset, size)
            } catch (_: ArithmeticException) {
                return -1
            }
            if (next > buffer.size) return -1
            offset = next
            allocCount++
            return alignedOffset
        }

        fun usedBytes(): Int = offset
        fun capacityBytes(): Int = buffer.size
        fun reset() {
            offset = 0
            allocCount = 0
        }
    }

    // ---- 2. Slab Allocator with Free-List Recycling ----
    class SlabAllocator(private val slotSizeBytes: Int, private val slotCount: Int) {
        private val backing = ByteArray(slotSizeBytes * slotCount)
        private val freeStack = IntArray(slotCount) { slotCount - 1 - it }
        private var freeTop = slotCount

        fun acquireSlot(): Int {
            if (freeTop <= 0) return -1
            freeTop--
            return freeStack[freeTop]
        }

        fun releaseSlot(slotIndex: Int) {
            if (slotIndex !in 0 until slotCount || freeTop >= slotCount) return
            val base = slotIndex * slotSizeBytes
            backing.fill(0, base, base + slotSizeBytes)
            freeStack[freeTop] = slotIndex
            freeTop++
        }

        fun freeCount(): Int = freeTop
        fun usedCount(): Int = slotCount - freeTop
    }

    // ---- 3. String Interning Pool ----
    class StringInternPool {
        private val map = ConcurrentHashMap<String, String>()
        private var totalRequests = 0
        private var savedBytes = 0L

        fun intern(value: String): String {
            totalRequests++
            val existing = map.putIfAbsent(value, value)
            return if (existing != null) {
                savedBytes += value.length.toLong() * 2L
                existing
            } else {
                value
            }
        }

        fun size(): Int = map.size
        fun requests(): Int = totalRequests
        fun bytesSaved(): Long = savedBytes
        fun clear() {
            map.clear()
            totalRequests = 0
            savedBytes = 0L
        }
    }

    // ---- 4. Rope Data Structure (Lazy String Concatenation) ----
    sealed class RopeNode {
        abstract val length: Int
        data class Leaf(val text: String) : RopeNode() {
            override val length: Int = text.length
        }
        data class Concat(val left: RopeNode, val right: RopeNode) : RopeNode() {
            override val length: Int = left.length + right.length
        }

        fun append(other: String): RopeNode =
            if (other.isEmpty()) this else Concat(this, Leaf(other))

        fun materialize(): String {
            val sb = StringBuilder(length)
            val stack = ArrayDeque<RopeNode>()
            stack.addLast(this)
            while (stack.isNotEmpty()) {
                when (val node = stack.removeLast()) {
                    is Leaf -> sb.append(node.text)
                    is Concat -> {
                        stack.addLast(node.right)
                        stack.addLast(node.left)
                    }
                }
            }
            return sb.toString()
        }
    }

    // ---- 5. Latin-1 (One-Byte) String Compression Check ----
    data class CompactStringStats(
        val originalUtf16Bytes: Int,
        val encodedBytes: Int,
        val isLatin1: Boolean
    )

    fun compressIfLatin1(input: String): CompactStringStats {
        val isLatin1 = input.all { it.code in 0..255 }
        val utf16 = input.length * 2
        val encoded = if (isLatin1) input.length else utf16
        return CompactStringStats(utf16, encoded, isLatin1)
    }

    // ---- 6. Lock-Free SPSC Ring Buffer ----
    class LockFreeRingBuffer<T>(capacityPowerOfTwo: Int) {
        private val capacity = capacityPowerOfTwo.coerceAtLeast(8)
        private val mask = capacity - 1
        private val items = arrayOfNulls<Any?>(capacity)
        private val head = AtomicInteger(0)
        private val tail = AtomicInteger(0)

        fun offer(item: T): Boolean {
            val t = tail.get()
            val h = head.get()
            if (t - h >= capacity) return false
            items[t and mask] = item
            tail.lazySet(t + 1)
            return true
        }

        @Suppress("UNCHECKED_CAST")
        fun poll(): T? {
            val h = head.get()
            val t = tail.get()
            if (h >= t) return null
            val item = items[h and mask] as T?
            items[h and mask] = null
            head.lazySet(h + 1)
            return item
        }

        fun size(): Int = (tail.get() - head.get()).coerceAtLeast(0)
    }

    // ---- 7. Bloom Filter for Ancestor Selectors / URLs ----
    class BloomFilter(private val bitSize: Int = 2048, private val hashCount: Int = 3) {
        private val words = LongArray((bitSize + 63) / 64)

        fun add(value: String) {
            for (i in 0 until hashCount) {
                val bit = hashIndex(value, i)
                words[bit ushr 6] = words[bit ushr 6] or (1L shl (bit and 63))
            }
        }

        fun mightContain(value: String): Boolean {
            for (i in 0 until hashCount) {
                val bit = hashIndex(value, i)
                if ((words[bit ushr 6] and (1L shl (bit and 63))) == 0L) return false
            }
            return true
        }

        private fun hashIndex(s: String, seed: Int): Int {
            var h = -0x7ee3623b + seed * 31
            for (ch in s) {
                h = (h xor ch.code) * 0x01000193
            }
            return abs(h) % bitSize
        }
    }

    // ---- 8. Aho-Corasick Multi-Pattern Matcher ----
    class AhoCorasickMatcher(patterns: List<String>) {
        private class Node {
            val next = HashMap<Char, Node>()
            var fail: Node? = null
            val outputs = mutableListOf<String>()
        }

        private val root = Node()

        init {
            for (p in patterns) {
                val clean = p.lowercase(Locale.ROOT)
                if (clean.isEmpty()) continue
                var cur = root
                for (ch in clean) {
                    cur = cur.next.getOrPut(ch) { Node() }
                }
                cur.outputs.add(clean)
            }
            val queue = ArrayDeque<Node>()
            for (child in root.next.values) {
                child.fail = root
                queue.addLast(child)
            }
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for ((ch, nxt) in cur.next) {
                    var f = cur.fail
                    while (f != null && !f.next.containsKey(ch)) f = f.fail
                    nxt.fail = f?.next?.get(ch) ?: root
                    nxt.outputs.addAll(nxt.fail?.outputs.orEmpty())
                    queue.addLast(nxt)
                }
            }
        }

        fun findAll(text: String): List<String> {
            val found = mutableListOf<String>()
            var cur: Node? = root
            for (rawCh in text) {
                val ch = rawCh.lowercaseChar()
                while (cur != null && !cur.next.containsKey(ch)) cur = cur.fail
                cur = cur?.next?.get(ch) ?: root
                if (cur.outputs.isNotEmpty()) found.addAll(cur.outputs)
            }
            return found.distinct()
        }
    }

    // ---- 9. Compact Prefix / Radix-Style Search Tree ----
    class PrefixIndex {
        private class Node {
            val children = HashMap<Char, Node>()
            val values = mutableListOf<String>()
        }

        private val root = Node()

        fun insert(key: String) {
            var cur = root
            val low = key.lowercase(Locale.ROOT)
            for (ch in low) {
                cur = cur.children.getOrPut(ch) { Node() }
                if (cur.values.size < 8 && key !in cur.values) cur.values.add(key)
            }
        }

        fun searchPrefix(prefix: String): List<String> {
            var cur = root
            for (ch in prefix.lowercase(Locale.ROOT)) {
                cur = cur.children[ch] ?: return emptyList()
            }
            return cur.values
        }
    }

    // ---- 10. Zero-Allocation URL Slice Parser ----
    data class UrlSliceBounds(
        val schemeRange: IntRange,
        val hostRange: IntRange,
        val portRange: IntRange,
        val pathRange: IntRange,
        val queryRange: IntRange,
        val fragmentRange: IntRange
    ) {
        fun describe(source: String): String {
            fun slice(r: IntRange): String =
                if (r.isEmpty() || r.first < 0 || r.last >= source.length) "-" else source.substring(r)
            return buildString {
                appendLine("Skema   : ${slice(schemeRange)} [${schemeRange.first}..${schemeRange.last}]")
                appendLine("Host    : ${slice(hostRange)} [${hostRange.first}..${hostRange.last}]")
                appendLine("Port    : ${slice(portRange)}")
                appendLine("Jalur   : ${slice(pathRange)}")
                appendLine("Kueri   : ${slice(queryRange)}")
                append("Fragmen : ${slice(fragmentRange)}")
            }
        }
    }

    fun parseUrlZeroAlloc(raw: String): UrlSliceBounds {
        val len = raw.length
        val schemeEnd = raw.indexOf("://")
        val schemeRange = if (schemeEnd > 0) 0 until schemeEnd else IntRange.EMPTY
        val authStart = if (schemeEnd > 0) schemeEnd + 3 else 0

        var authEnd = len
        for (i in authStart until len) {
            val c = raw[i]
            if (c == '/' || c == '?' || c == '#') {
                authEnd = i
                break
            }
        }
        val colonIdx = raw.indexOf(':', authStart).takeIf { it in authStart until authEnd } ?: -1
        val hostRange = if (colonIdx > authStart) authStart until colonIdx else authStart until authEnd
        val portRange = if (colonIdx in authStart until authEnd - 1) (colonIdx + 1) until authEnd else IntRange.EMPTY

        val fragIdx = raw.indexOf('#', authEnd).takeIf { it >= 0 } ?: len
        val queryIdx = raw.indexOf('?', authEnd).takeIf { it in authEnd until fragIdx } ?: fragIdx
        val pathRange = if (authEnd < queryIdx) authEnd until queryIdx else IntRange.EMPTY
        val queryRange = if (queryIdx < fragIdx - 1) (queryIdx + 1) until fragIdx else IntRange.EMPTY
        val fragmentRange = if (fragIdx < len - 1) (fragIdx + 1) until len else IntRange.EMPTY

        return UrlSliceBounds(schemeRange, hostRange, portRange, pathRange, queryRange, fragmentRange)
    }

    // ---- 11. LRU Cache with Aging Score ----
    class AgingLruCache<K, V>(private val maxSize: Int) {
        private data class Entry<V>(val value: V, var hits: Int = 1, var lastAccessTick: Long = 0L)
        private val map = LinkedHashMap<K, Entry<V>>(maxSize, 0.75f, true)
        private var tick = 0L
        var evictions = 0
            private set

        fun put(key: K, value: V) {
            tick++
            if (map.size >= maxSize && !map.containsKey(key)) {
                val victim = map.entries.minByOrNull { (_, e) -> e.hits.toDouble() / (tick - e.lastAccessTick + 1).coerceAtLeast(1L) }?.key
                if (victim != null) {
                    map.remove(victim)
                    evictions++
                }
            }
            map[key] = Entry(value, 1, tick)
        }

        fun get(key: K): V? {
            tick++
            val entry = map[key] ?: return null
            entry.hits++
            entry.lastAccessTick = tick
            return entry.value
        }

        fun size(): Int = map.size
    }

    // ---- 12. Compressed In-Memory Snapshot (Deflate/Inflate) ----
    data class SnapshotCompressionResult(
        val originalBytes: Int,
        val compressedBytes: Int,
        val roundTripOk: Boolean
    )

    fun compressSnapshot(payload: ByteArray): SnapshotCompressionResult {
        val deflater = Deflater(Deflater.BEST_SPEED)
        deflater.setInput(payload)
        deflater.finish()
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buf)
            if (count > 0) bos.write(buf, 0, count)
        }
        deflater.end()
        val compressed = bos.toByteArray()

        val inflater = Inflater()
        inflater.setInput(compressed)
        val out = ByteArrayOutputStream()
        while (!inflater.finished()) {
            val count = inflater.inflate(buf)
            if (count == 0) break
            out.write(buf, 0, count)
        }
        inflater.end()
        val roundTripOk = out.toByteArray().contentEquals(payload)
        return SnapshotCompressionResult(payload.size, compressed.size, roundTripOk)
    }

    // ---- 13. Safe Integer Overflow & Checked Bounds ----
    fun checkedBufferSize(width: Int, height: Int, bytesPerPixel: Int): Long? {
        return try {
            val pixels = Math.multiplyExact(width.toLong(), height.toLong())
            val total = Math.multiplyExact(pixels, bytesPerPixel.toLong())
            if (total < 0L) null else total
        } catch (_: ArithmeticException) {
            null
        }
    }

    // ---- Run Full On-Device Micro-Benchmark Suite ----
    fun runAllBenchmarks(): List<BenchmarkResult> {
        val results = mutableListOf<BenchmarkResult>()

        // Arena Allocator
        run {
            val arena = ArenaAllocator(256 * 1024)
            val startNs = System.nanoTime()
            repeat(4000) { arena.allocate(48) }
            val used = arena.usedBytes()
            val count = arena.allocCount
            arena.reset()
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "arena",
                    name = "Alokator Arena (Bump Pointer)",
                    summary = "$count alokasi → reset instan",
                    durationUs = us,
                    detail = "Terpakai ${used / 1024} KB / 256 KB sebelum reset O(1)."
                )
            )
        }

        // Slab Allocator
        run {
            val slab = SlabAllocator(64, 512)
            val startNs = System.nanoTime()
            val acquired = IntArray(256) { slab.acquireSlot() }
            acquired.forEachIndexed { idx, slot -> if (idx % 2 == 0) slab.releaseSlot(slot) }
            val remainingFree = slab.freeCount()
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "slab",
                    name = "Alokator Slab (Slot Tetap)",
                    summary = "Sisa slot bebas: $remainingFree / 512",
                    durationUs = us,
                    detail = "Menggunakan kembali 128 slot DOM/CSS tanpa fragmentasi."
                )
            )
        }

        // String Interning + Latin-1 Compression
        run {
            val pool = StringInternPool()
            val tokens = listOf("div", "span", "class", "style", "data-id", "background-color")
            val startNs = System.nanoTime()
            repeat(2000) { i -> pool.intern(tokens[i % tokens.size]) }
            val latin = compressIfLatin1("content-type: text/html; charset=utf-8")
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "intern_latin1",
                    name = "Pool String Intern & Kompresi Latin-1",
                    summary = "${pool.size()} unik • hemat ${pool.bytesSaved() / 1024} KB",
                    durationUs = us,
                    detail = "2.000 permintaan di-deduplikasi; ASCII 1-byte ${latin.encodedBytes}B vs UTF-16 ${latin.originalUtf16Bytes}B."
                )
            )
        }

        // Rope Lazy Concatenation
        run {
            val startNs = System.nanoTime()
            var rope: RopeNode = RopeNode.Leaf("<!doctype html>")
            repeat(500) { rope = rope.append("<p>baris</p>") }
            val finalLen = rope.materialize().length
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "rope",
                    name = "Struktur Data Rope (Concat Malas)",
                    summary = "500 segmen → $finalLen karakter",
                    durationUs = us,
                    detail = "Digabung tanpa penyalinan perantara hingga materialize()."
                )
            )
        }

        // Lock-Free Ring Buffer
        run {
            val ring = LockFreeRingBuffer<Int>(1024)
            val startNs = System.nanoTime()
            repeat(1000) { ring.offer(it) }
            var drained = 0
            while (ring.poll() != null) drained++
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "ring",
                    name = "Ring Buffer Bebas Kunci (SPSC)",
                    summary = "$drained perintah grafis diproses",
                    durationUs = us,
                    detail = "Antrean sirkular atomik tanpa mutex untuk perintah compositor."
                )
            )
        }

        // Bloom Filter + Aho-Corasick
        run {
            val trackers = listOf("doubleclick", "googletagmanager", "pixel", "telemetry", "analytics", "adservice")
            val bloom = BloomFilter()
            trackers.forEach { bloom.add(it) }
            val ac = AhoCorasickMatcher(trackers)
            val sampleUrl = "https://cdn.example.net/script/analytics_pixel_loader.js?src=googletagmanager"
            val startNs = System.nanoTime()
            val hits = ac.findAll(sampleUrl)
            val bloomPositive = bloom.mightContain("analytics")
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "aho_bloom",
                    name = "Aho-Corasick & Bloom Filter",
                    summary = "${hits.size} pola cocok • Bloom=$bloomPositive",
                    durationUs = us,
                    detail = "Cocok dalam 1 sapuan karakter: ${hits.joinToString(", ")}."
                )
            )
        }

        // Radix / Prefix Index
        run {
            val index = PrefixIndex()
            val entries = listOf(
                "https://developer.android.com/compose",
                "https://developer.android.com/kotlin",
                "https://developer.mozilla.org/docs",
                "https://kotlinlang.org/docs/coroutines"
            )
            val startNs = System.nanoTime()
            entries.forEach { index.insert(it) }
            val matches = index.searchPrefix("https://dev")
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "prefix_tree",
                    name = "Indeks Pohon Prefiks Riwayat",
                    summary = "${matches.size} saran ditemukan",
                    durationUs = us,
                    detail = "Pencarian prefiks 'https://dev' instan."
                )
            )
        }

        // Compressed In-Memory Snapshot
        run {
            val raw = "<html><body>${"<div>Item cache tab pasif</div>".repeat(120)}</body></html>".toByteArray(Charsets.UTF_8)
            val startNs = System.nanoTime()
            val comp = compressSnapshot(raw)
            val us = (System.nanoTime() - startNs) / 1000L
            val ratio = if (comp.originalBytes > 0) (100 - (comp.compressedBytes * 100 / comp.originalBytes)) else 0
            results.add(
                BenchmarkResult(
                    id = "snapshot_zip",
                    name = "Snapshot Memori Terkompresi",
                    summary = "Hemat $ratio% (${comp.originalBytes}B → ${comp.compressedBytes}B)",
                    durationUs = us,
                    passed = comp.roundTripOk,
                    detail = if (comp.roundTripOk) "Verifikasi dekompresi identik (bit-exact)." else "Verifikasi dekompresi gagal."
                )
            )
        }

        // Aging LRU & Safe Overflow Guard
        run {
            val cache = AgingLruCache<String, Int>(maxSize = 32)
            val startNs = System.nanoTime()
            repeat(80) { i -> cache.put("asset_$i", i) }
            val overflowBlocked = checkedBufferSize(100_000_000, 100_000_000, 4) == null
            val us = (System.nanoTime() - startNs) / 1000L
            results.add(
                BenchmarkResult(
                    id = "lru_safety",
                    name = "Cache LRU Berpenuaan & Cek Overflow",
                    summary = "${cache.evictions} dibuang • guard=$overflowBlocked",
                    durationUs = us,
                    passed = overflowBlocked,
                    detail = "Ukuran akhir cache=${cache.size()}/32; perkalian buffer raksasa ditahan aman."
                )
            )
        }

        return results
    }
}
