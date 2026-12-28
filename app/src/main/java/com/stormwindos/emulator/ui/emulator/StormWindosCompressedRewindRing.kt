package com.stormwindos.emulator.ui.emulator

import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Bounded XOR-delta + Zlib-compressed rewind ring buffer for STORM WINDOS (DOS, PC-98, Win3.x, Win9x).
 * Keeps RAM footprint low (<= 24 MB budget, <= 32 snapshots) compared to raw 96 MB uncompressed rings,
 * using periodic full Zlib keyframes and XOR deltas against the immediately preceding snapshot.
 */
internal class StormWindosCompressedRewindRing(
    private val maxEntries: Int = 32,
    private val maxTotalCompressedBytes: Int = 24 * 1024 * 1024,
    private val keyframeInterval: Int = 8,
) {
    private data class CompressedEntry(
        val isKeyframe: Boolean,
        val rawSize: Int,
        val payload: ByteArray,
    )

    private val entries = ArrayDeque<CompressedEntry>()
    private var lastRawSnapshot: ByteArray? = null
    private var framesSinceKeyframe = 0
    private var totalCompressedBytes = 0

    fun isEmpty(): Boolean = entries.isEmpty()

    fun size(): Int = entries.size

    fun totalCompressedBytes(): Int = totalCompressedBytes

    fun clear() {
        entries.clear()
        lastRawSnapshot = null
        framesSinceKeyframe = 0
        totalCompressedBytes = 0
    }

    fun push(rawSnapshot: ByteArray): Boolean {
        if (rawSnapshot.isEmpty() || rawSnapshot.size > 16 * 1024 * 1024) return false
        val prev = lastRawSnapshot
        val canDelta = prev != null &&
            prev.size == rawSnapshot.size &&
            entries.isNotEmpty() &&
            framesSinceKeyframe < keyframeInterval

        val payloadBytes = if (canDelta) {
            val xor = ByteArray(rawSnapshot.size)
            val prevArr = prev!!
            for (i in rawSnapshot.indices) {
                xor[i] = (rawSnapshot[i].toInt() xor prevArr[i].toInt()).toByte()
            }
            compressZlib(xor)
        } else {
            compressZlib(rawSnapshot)
        }

        val entry = CompressedEntry(
            isKeyframe = !canDelta,
            rawSize = rawSnapshot.size,
            payload = payloadBytes,
        )
        entries.addLast(entry)
        totalCompressedBytes += entry.payload.size
        lastRawSnapshot = rawSnapshot.copyOf()
        framesSinceKeyframe = if (canDelta) framesSinceKeyframe + 1 else 1

        while (entries.size > maxEntries || (totalCompressedBytes > maxTotalCompressedBytes && entries.size > 1)) {
            val dropped = entries.removeFirst()
            totalCompressedBytes = (totalCompressedBytes - dropped.payload.size).coerceAtLeast(0)
            // Ensure the oldest remaining entry is self-contained if we ever popped its keyframe.
            if (entries.isNotEmpty() && !entries.first().isKeyframe) {
                // Re-encode delta chain only if needed when popping from head - since we pop from tail on rewind,
                // keep the ring valid by clearing orphaned delta head entries before restoring tail.
                while (entries.isNotEmpty() && !entries.first().isKeyframe) {
                    val orphan = entries.removeFirst()
                    totalCompressedBytes = (totalCompressedBytes - orphan.payload.size).coerceAtLeast(0)
                }
            }
        }
        return true
    }

    fun pop(): ByteArray? {
        val last = entries.removeLastOrNull() ?: run {
            lastRawSnapshot = null
            framesSinceKeyframe = 0
            totalCompressedBytes = 0
            return null
        }
        totalCompressedBytes = (totalCompressedBytes - last.payload.size).coerceAtLeast(0)
        val restored: ByteArray
        val prevSnapshot: ByteArray?
        if (last.isKeyframe) {
            restored = decompressZlib(last.payload, last.rawSize) ?: return null
            prevSnapshot = null
        } else {
            val xor = decompressZlib(last.payload, last.rawSize) ?: return null
            val ref = lastRawSnapshot
            restored = if (ref != null && ref.size == last.rawSize) {
                ref.copyOf()
            } else {
                reconstructFromNearestKeyframe(last) ?: return null
            }
            prevSnapshot = if (entries.isEmpty()) {
                null
            } else {
                ByteArray(last.rawSize) { idx -> (restored[idx].toInt() xor xor[idx].toInt()).toByte() }
            }
        }

        lastRawSnapshot = if (entries.isEmpty()) null else prevSnapshot
        framesSinceKeyframe = entries.asReversed().takeWhile { !it.isKeyframe }.count()
        return restored
    }

    private fun reconstructFromNearestKeyframe(tailEntry: CompressedEntry): ByteArray? {
        // Not normally hit because lastRawSnapshot always tracks tail, but keeps ring 100% recoverable.
        val snapshotChain = entries.toList() + tailEntry
        val kfIndex = snapshotChain.indexOfLast { it.isKeyframe }
        if (kfIndex < 0) return null
        var cur = decompressZlib(snapshotChain[kfIndex].payload, snapshotChain[kfIndex].rawSize) ?: return null
        for (i in (kfIndex + 1) until snapshotChain.size) {
            val e = snapshotChain[i]
            if (e.rawSize != cur.size) return null
            val xor = decompressZlib(e.payload, e.rawSize) ?: return null
            for (j in cur.indices) {
                cur[j] = (cur[j].toInt() xor xor[j].toInt()).toByte()
            }
        }
        return cur
    }

    private fun compressZlib(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_SPEED)
        return try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream((input.size / 4).coerceAtLeast(256))
            val buf = ByteArray(8192)
            while (!deflater.finished()) {
                val count = deflater.deflate(buf)
                if (count > 0) out.write(buf, 0, count) else break
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun decompressZlib(compressed: ByteArray, expectedSize: Int): ByteArray? {
        val inflater = Inflater()
        return try {
            inflater.setInput(compressed)
            val out = ByteArray(expectedSize)
            var offset = 0
            while (!inflater.finished() && offset < expectedSize) {
                val count = inflater.inflate(out, offset, expectedSize - offset)
                if (count <= 0) break
                offset += count
            }
            if (offset == expectedSize) out else null
        } catch (_: Throwable) {
            null
        } finally {
            inflater.end()
        }
    }
}
