package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

data class QrMatrix(
    val version: Int,
    val size: Int,
    val modules: BooleanArray
) {
    fun isDark(row: Int, col: Int): Boolean {
        if (row !in 0 until size || col !in 0 until size) return false
        return modules[row * size + col]
    }

    fun toBitmap(modulePx: Int = 10, quietModules: Int = 4): Bitmap {
        val px = modulePx.coerceAtLeast(2)
        val quiet = quietModules.coerceAtLeast(2)
        val totalModules = size + quiet * 2
        val dim = totalModules * px
        val pixels = IntArray(dim * dim) { Color.WHITE }
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isDark(r, c)) {
                    val startY = (r + quiet) * px
                    val startX = (c + quiet) * px
                    for (dy in 0 until px) {
                        val rowOffset = (startY + dy) * dim + startX
                        for (dx in 0 until px) {
                            pixels[rowOffset + dx] = Color.BLACK
                        }
                    }
                }
            }
        }
        return Bitmap.createBitmap(pixels, dim, dim, Bitmap.Config.ARGB_8888)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrMatrix) return false
        return version == other.version && size == other.size && modules.contentEquals(other.modules)
    }

    override fun hashCode(): Int {
        var result = version
        result = 31 * result + size
        result = 31 * result + modules.contentHashCode()
        return result
    }
}

/**
 * Dependency-free ISO/IEC 18004 QR Code (Model 2, Byte Mode, Error Correction Level M, Versions 1..11)
 * used for rendering scannable tracking & receipt QR codes in Compose UI and Android PdfDocument.
 */
object QrCodeEncoder {

    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCodewords: Int,
        val group2Blocks: Int = 0,
        val group2DataCodewords: Int = 0,
        val alignmentCenters: IntArray = intArrayOf()
    ) {
        val totalDataCodewords: Int
            get() = group1Blocks * group1DataCodewords + group2Blocks * group2DataCodewords
    }

    // Level M specs (ECC indicator = 00) from ISO/IEC 18004 Table 9
    private val VERSION_SPECS_M = listOf(
        VersionSpec(1, 26, 10, 1, 16, alignmentCenters = intArrayOf()),
        VersionSpec(2, 44, 16, 1, 28, alignmentCenters = intArrayOf(6, 18)),
        VersionSpec(3, 70, 26, 1, 44, alignmentCenters = intArrayOf(6, 22)),
        VersionSpec(4, 100, 18, 2, 32, alignmentCenters = intArrayOf(6, 26)),
        VersionSpec(5, 134, 24, 2, 43, alignmentCenters = intArrayOf(6, 30)),
        VersionSpec(6, 172, 16, 4, 27, alignmentCenters = intArrayOf(6, 34)),
        VersionSpec(7, 196, 18, 4, 31, alignmentCenters = intArrayOf(6, 22, 38)),
        VersionSpec(8, 242, 22, 2, 38, 2, 39, alignmentCenters = intArrayOf(6, 24, 42)),
        VersionSpec(9, 292, 22, 3, 36, 2, 37, alignmentCenters = intArrayOf(6, 26, 46)),
        VersionSpec(10, 346, 26, 4, 43, 1, 44, alignmentCenters = intArrayOf(6, 28, 50)),
        VersionSpec(11, 404, 30, 1, 50, 4, 51, alignmentCenters = intArrayOf(6, 30, 54))
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(content: String): QrMatrix {
        val rawBytes = content.ifBlank { CustomerPortalLinks.HOSTING_BASE_URL }.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS_M.firstOrNull { candidate ->
            val countBits = if (candidate.version <= 9) 8 else 16
            val maxBytes = (candidate.totalDataCodewords * 8 - 4 - countBits) / 8
            rawBytes.size <= maxBytes
        } ?: throw IllegalArgumentException("QR content exceeds supported byte limit (${rawBytes.size} bytes).")

        val payloadBytes = rawBytes
        val countBits = if (spec.version <= 9) 8 else 16
        val dataCodewords = encodeByteSegment(payloadBytes, countBits, spec.totalDataCodewords)
        val finalCodewords = interleaveWithEcc(dataCodewords, spec)

        val size = 17 + 4 * spec.version
        val functionMask = BooleanArray(size * size)
        val baseModules = BooleanArray(size * size)

        placeFinderPattern(baseModules, functionMask, size, 0, 0)
        placeFinderPattern(baseModules, functionMask, size, 0, size - 7)
        placeFinderPattern(baseModules, functionMask, size, size - 7, 0)
        placeTimingPatterns(baseModules, functionMask, size)
        placeAlignmentPatterns(baseModules, functionMask, size, spec.alignmentCenters)

        // Dark module
        setFunctionModule(baseModules, functionMask, size, 8, 4 * spec.version + 9, true)

        // Reserve format info zones
        reserveFormatInfo(functionMask, size)
        if (spec.version >= 7) {
            placeVersionInfo(baseModules, functionMask, size, spec.version)
        }

        placeCodewords(baseModules, functionMask, size, finalCodewords)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestModules = baseModules
        for (mask in 0 until 8) {
            val candidate = baseModules.copyOf()
            applyMask(candidate, functionMask, size, mask)
            placeFormatInfo(candidate, size, mask)
            val penalty = computePenaltyScore(candidate, size)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        // Ensure format info matches best mask
        placeFormatInfo(bestModules, size, bestMask)
        return QrMatrix(version = spec.version, size = size, modules = bestModules)
    }

    fun saveQrPngToCacheForShare(context: Context, content: String, fileName: String): File {
        val matrix = encode(content)
        val bitmap = matrix.toBitmap(modulePx = 14, quietModules = 4)
        val outBytes = ByteArrayOutputStream().use { baos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }
        bitmap.recycle()
        val dir = File(context.cacheDir, "invoices").apply { if (!exists()) mkdirs() }
        val cleanName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").let {
            if (it.endsWith(".png", ignoreCase = true)) it else "$it.png"
        }
        val outFile = File(dir, cleanName)
        FileOutputStream(outFile).use { it.write(outBytes) }
        return outFile
    }

    private fun encodeByteSegment(bytes: ByteArray, countBits: Int, targetDataCodewords: Int): IntArray {
        val bits = ArrayList<Int>(targetDataCodewords * 8)
        fun appendBits(value: Int, length: Int) {
            for (i in (length - 1) downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        appendBits(0b0100, 4) // Byte mode indicator
        appendBits(bytes.size, countBits)
        for (b in bytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val capacityBits = targetDataCodewords * 8
        val terminatorBits = minOf(4, capacityBits - bits.size)
        repeat(terminatorBits) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val codewords = IntArray(targetDataCodewords)
        var byteIdx = 0
        var bitIdx = 0
        while (bitIdx < bits.size && byteIdx < targetDataCodewords) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bits[bitIdx + k]
            }
            codewords[byteIdx++] = v
            bitIdx += 8
        }
        var padToggle = true
        while (byteIdx < targetDataCodewords) {
            codewords[byteIdx++] = if (padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }
        return codewords
    }

    private fun interleaveWithEcc(dataCodewords: IntArray, spec: VersionSpec): IntArray {
        val blocksData = mutableListOf<IntArray>()
        val blocksEcc = mutableListOf<IntArray>()
        val generator = buildRsGenerator(spec.ecPerBlock)

        var offset = 0
        repeat(spec.group1Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.group1DataCodewords)
            offset += spec.group1DataCodewords
            blocksData.add(block)
            blocksEcc.add(computeRsRemainder(block, generator, spec.ecPerBlock))
        }
        repeat(spec.group2Blocks) {
            val block = dataCodewords.copyOfRange(offset, offset + spec.group2DataCodewords)
            offset += spec.group2DataCodewords
            blocksData.add(block)
            blocksEcc.add(computeRsRemainder(block, generator, spec.ecPerBlock))
        }

        val result = IntArray(spec.totalCodewords)
        var outIdx = 0
        val maxDataLen = blocksData.maxOf { it.size }
        for (i in 0 until maxDataLen) {
            for (block in blocksData) {
                if (i < block.size) result[outIdx++] = block[i]
            }
        }
        for (i in 0 until spec.ecPerBlock) {
            for (ecc in blocksEcc) {
                result[outIdx++] = ecc[i]
            }
        }
        return result
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun buildRsGenerator(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val root = GF_EXP[i]
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun computeRsRemainder(data: IntArray, generator: IntArray, ecCount: Int): IntArray {
        val rem = IntArray(ecCount)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecCount - 1)
            rem[ecCount - 1] = 0
            if (factor != 0) {
                for (j in 0 until ecCount) {
                    rem[j] = rem[j] xor gfMul(generator[j + 1], factor)
                }
            }
        }
        return rem
    }

    private fun setFunctionModule(
        modules: BooleanArray,
        functionMask: BooleanArray,
        size: Int,
        x: Int,
        y: Int,
        dark: Boolean
    ) {
        if (x !in 0 until size || y !in 0 until size) return
        val idx = y * size + x
        modules[idx] = dark
        functionMask[idx] = true
    }

    private fun placeFinderPattern(
        modules: BooleanArray,
        functionMask: BooleanArray,
        size: Int,
        startX: Int,
        startY: Int
    ) {
        for (dy in -1..7) {
            for (dx in -1..7) {
                val x = startX + dx
                val y = startY + dy
                if (x !in 0 until size || y !in 0 until size) continue
                val dark = dx in 0..6 && dy in 0..6 && (
                    dx == 0 || dx == 6 || dy == 0 || dy == 6 ||
                        (dx in 2..4 && dy in 2..4)
                    )
                setFunctionModule(modules, functionMask, size, x, y, dark)
            }
        }
    }

    private fun placeTimingPatterns(modules: BooleanArray, functionMask: BooleanArray, size: Int) {
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            setFunctionModule(modules, functionMask, size, i, 6, dark)
            setFunctionModule(modules, functionMask, size, 6, i, dark)
        }
    }

    private fun placeAlignmentPatterns(
        modules: BooleanArray,
        functionMask: BooleanArray,
        size: Int,
        centers: IntArray
    ) {
        if (centers.isEmpty()) return
        for (cy in centers) {
            for (cx in centers) {
                val overlapsFinder =
                    (cx <= 8 && cy <= 8) ||
                        (cx >= size - 9 && cy <= 8) ||
                        (cx <= 8 && cy >= size - 9)
                if (overlapsFinder) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(abs(dx), abs(dy))
                        val dark = dist == 0 || dist == 2
                        setFunctionModule(modules, functionMask, size, cx + dx, cy + dy, dark)
                    }
                }
            }
        }
    }

    private fun reserveFormatInfo(functionMask: BooleanArray, size: Int) {
        for (i in 0..8) {
            if (i != 6) {
                functionMask[8 * size + i] = true
                functionMask[i * size + 8] = true
            }
        }
        for (i in 0 until 7) {
            functionMask[(size - 1 - i) * size + 8] = true
        }
        for (i in 0 until 8) {
            functionMask[8 * size + (size - 8 + i)] = true
        }
    }

    private fun placeVersionInfo(
        modules: BooleanArray,
        functionMask: BooleanArray,
        size: Int,
        version: Int
    ) {
        var rem = version shl 12
        val gen = 0x1F25
        for (shift in 5 downTo 0) {
            if ((rem and (1 shl (shift + 12))) != 0) {
                rem = rem xor (gen shl shift)
            }
        }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = ((bits ushr i) and 1) != 0
            val a = size - 11 + (i % 3)
            val b = i / 3
            setFunctionModule(modules, functionMask, size, a, b, dark)
            setFunctionModule(modules, functionMask, size, b, a, dark)
        }
    }

    private fun placeCodewords(
        modules: BooleanArray,
        functionMask: BooleanArray,
        size: Int,
        codewords: IntArray
    ) {
        val totalBits = codewords.size * 8
        var bitIndex = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) size - 1 - vert else vert
                    val idx = y * size + x
                    if (!functionMask[idx] && bitIndex < totalBits) {
                        val cw = codewords[bitIndex ushr 3]
                        val shift = 7 - (bitIndex and 7)
                        modules[idx] = ((cw ushr shift) and 1) != 0
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(modules: BooleanArray, functionMask: BooleanArray, size: Int, mask: Int) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                val idx = y * size + x
                if (functionMask[idx]) continue
                val invert = when (mask) {
                    0 -> (y + x) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (y + x) % 3 == 0
                    4 -> ((y / 2) + (x / 3)) % 2 == 0
                    5 -> (y * x) % 2 + (y * x) % 3 == 0
                    6 -> (((y * x) % 2) + ((y * x) % 3)) % 2 == 0
                    7 -> (((y + x) % 2) + ((y * x) % 3)) % 2 == 0
                    else -> false
                }
                if (invert) modules[idx] = !modules[idx]
            }
        }
    }

    private fun placeFormatInfo(modules: BooleanArray, size: Int, mask: Int) {
        // Level M = 00
        val data = mask and 0x7
        var rem = data shl 10
        val gen = 0x537
        for (shift in 4 downTo 0) {
            if ((rem and (1 shl (shift + 10))) != 0) {
                rem = rem xor (gen shl shift)
            }
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy: top-left around finder (LSB bit 0 at (col=8, row=0) -> MSB bit 14 at (col=0, row=8))
        for (i in 0..5) {
            modules[i * size + 8] = ((bits ushr i) and 1) != 0
        }
        modules[7 * size + 8] = ((bits ushr 6) and 1) != 0
        modules[8 * size + 8] = ((bits ushr 7) and 1) != 0
        modules[8 * size + 7] = ((bits ushr 8) and 1) != 0
        for (i in 9 until 15) {
            modules[8 * size + (14 - i)] = ((bits ushr i) and 1) != 0
        }

        // Second copy: top-right row 8 (bits 0..7) & bottom-left col 8 (bits 8..14)
        for (i in 0..7) {
            modules[8 * size + (size - 1 - i)] = ((bits ushr i) and 1) != 0
        }
        for (i in 8 until 15) {
            modules[(size - 15 + i) * size + 8] = ((bits ushr i) and 1) != 0
        }
    }

    private fun computePenaltyScore(modules: BooleanArray, size: Int): Int {
        var score = 0

        // Rule 1: 5+ consecutive same-color modules in row or column
        for (r in 0 until size) {
            var runColor = modules[r * size]
            var runLen = 1
            for (c in 1 until size) {
                val cur = modules[r * size + c]
                if (cur == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) score += 3 + (runLen - 5)
                    runColor = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) score += 3 + (runLen - 5)
        }
        for (c in 0 until size) {
            var runColor = modules[c]
            var runLen = 1
            for (r in 1 until size) {
                val cur = modules[r * size + c]
                if (cur == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) score += 3 + (runLen - 5)
                    runColor = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) score += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks of same color
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val v = modules[r * size + c]
                if (v == modules[r * size + c + 1] &&
                    v == modules[(r + 1) * size + c] &&
                    v == modules[(r + 1) * size + c + 1]
                ) {
                    score += 3
                }
            }
        }

        // Rule 3: 1:1:3:1:1 finder-like patterns with 4 light modules on either side
        val patternA = booleanArrayOf(true, false, true, true, true, false, true, false, false, false, false)
        val patternB = booleanArrayOf(false, false, false, false, true, false, true, true, true, false, true)
        for (r in 0 until size) {
            for (c in 0..size - 11) {
                var matchA = true
                var matchB = true
                for (k in 0 until 11) {
                    val m = modules[r * size + c + k]
                    if (m != patternA[k]) matchA = false
                    if (m != patternB[k]) matchB = false
                }
                if (matchA || matchB) score += 40
            }
        }
        for (c in 0 until size) {
            for (r in 0..size - 11) {
                var matchA = true
                var matchB = true
                for (k in 0 until 11) {
                    val m = modules[(r + k) * size + c]
                    if (m != patternA[k]) matchA = false
                    if (m != patternB[k]) matchB = false
                }
                if (matchA || matchB) score += 40
            }
        }

        // Rule 4: dark module ratio
        var darkCount = 0
        for (m in modules) if (m) darkCount++
        val percent = (darkCount * 100) / modules.size
        val deviation = abs(percent - 50) / 5
        score += deviation * 10

        return score
    }
}
