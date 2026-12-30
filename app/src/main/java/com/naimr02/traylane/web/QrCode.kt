package com.naimr02.traylane.web

import kotlin.math.abs

const val QR_SIZE = 29
const val MAX_QR_BYTES = 42
private const val DATA_CODEWORDS = 44
private const val ERROR_CODEWORDS = 26
private const val ALIGNMENT_CENTER = 22
private val FALSE_FINDER = listOf(true, false, true, true, true, false, true, false, false, false, false)

/**
 * Encodes a short text as a QR code, indexed by row and column, where true is a dark module.
 * It is always version 3 in byte mode with medium error correction, which is enough for any
 * `http://<IPv4 address>:<port>`.
 */
fun qrModules(text: String): Array<BooleanArray> {
    val data = dataCodewords(text.toByteArray())
    val codewords = data + errorCodewords(data)
    return (0..7).map { mask -> drawModules(codewords, mask) }.minBy(::penalty)
}

private fun dataCodewords(bytes: ByteArray): IntArray {
    require(bytes.size <= MAX_QR_BYTES) { "Text is too long" }
    val bits = ArrayList<Int>()
    fun append(value: Int, count: Int) {
        for (shift in count - 1 downTo 0) bits += value shr shift and 1
    }
    append(0b0100, 4)
    append(bytes.size, 8)
    bytes.forEach { append(it.toInt() and 0xFF, 8) }
    append(0, 4)
    val used = bits.size / 8
    return IntArray(DATA_CODEWORDS) { index ->
        when {
            index < used -> (0..7).fold(0) { byte, bit -> byte shl 1 or bits[index * 8 + bit] }
            (index - used) % 2 == 0 -> 0xEC
            else -> 0x11
        }
    }
}

/** Multiplies in the field that QR codes use for Reed-Solomon error correction. */
private fun multiply(a: Int, b: Int): Int {
    var product = 0
    for (bit in 7 downTo 0) {
        product = product shl 1 xor (product ushr 7) * 0x11D
        if (b shr bit and 1 == 1) product = product xor a
    }
    return product
}

private fun errorCodewords(data: IntArray): IntArray {
    val divisor = IntArray(ERROR_CODEWORDS).also { it[ERROR_CODEWORDS - 1] = 1 }
    var root = 1
    repeat(ERROR_CODEWORDS) {
        for (i in divisor.indices) {
            divisor[i] = multiply(divisor[i], root) xor (divisor.getOrNull(i + 1) ?: 0)
        }
        root = multiply(root, 2)
    }
    return data.fold(IntArray(ERROR_CODEWORDS)) { remainder, codeword ->
        val factor = codeword xor remainder[0]
        IntArray(ERROR_CODEWORDS) { i ->
            (remainder.getOrNull(i + 1) ?: 0) xor multiply(divisor[i], factor)
        }
    }
}

private fun drawModules(codewords: IntArray, mask: Int): Array<BooleanArray> {
    val modules = Array(QR_SIZE) { BooleanArray(QR_SIZE) }
    val fixed = Array(QR_SIZE) { BooleanArray(QR_SIZE) }
    fun fix(row: Int, column: Int, dark: Boolean) {
        if (row !in 0 until QR_SIZE || column !in 0 until QR_SIZE) return
        modules[row][column] = dark
        fixed[row][column] = true
    }
    fun square(row: Int, column: Int, radius: Int, lightRings: Set<Int>) {
        for (y in -radius..radius) {
            for (x in -radius..radius) {
                fix(row + y, column + x, maxOf(abs(x), abs(y)) !in lightRings)
            }
        }
    }

    for (i in 0 until QR_SIZE) {
        fix(6, i, i % 2 == 0)
        fix(i, 6, i % 2 == 0)
    }
    square(3, 3, radius = 4, lightRings = setOf(2, 4))
    square(3, QR_SIZE - 4, radius = 4, lightRings = setOf(2, 4))
    square(QR_SIZE - 4, 3, radius = 4, lightRings = setOf(2, 4))
    square(ALIGNMENT_CENTER, ALIGNMENT_CENTER, radius = 2, lightRings = setOf(1))

    // Medium error correction is 00, so the format value is the mask followed by its check bits.
    val check = (0 until 10).fold(mask) { value, _ -> value shl 1 xor (value ushr 9) * 0x537 }
    val format = (mask shl 10 or check) xor 0x5412
    for (i in 0..14) {
        val dark = format shr i and 1 == 1
        when {
            i < 6 -> fix(i, 8, dark)
            i < 8 -> fix(i + 1, 8, dark)
            i == 8 -> fix(8, 7, dark)
            else -> fix(8, 14 - i, dark)
        }
        if (i < 8) fix(8, QR_SIZE - 1 - i, dark) else fix(QR_SIZE - 15 + i, 8, dark)
    }
    fix(QR_SIZE - 8, 8, true)

    var bit = 0
    var upward = true
    for (right in listOf(28, 26, 24, 22, 20, 18, 16, 14, 12, 10, 8, 5, 3, 1)) {
        for (step in 0 until QR_SIZE) {
            val row = if (upward) QR_SIZE - 1 - step else step
            for (column in intArrayOf(right, right - 1)) {
                if (fixed[row][column]) continue
                val value = (codewords.getOrNull(bit / 8) ?: 0) shr 7 - bit % 8 and 1 == 1
                modules[row][column] = value != isMasked(mask, row, column)
                bit++
            }
        }
        upward = !upward
    }
    return modules
}

private fun isMasked(mask: Int, row: Int, column: Int): Boolean = when (mask) {
    0 -> (row + column) % 2
    1 -> row % 2
    2 -> column % 3
    3 -> (row + column) % 3
    4 -> (row / 2 + column / 3) % 2
    5 -> row * column % 2 + row * column % 3
    6 -> (row * column % 2 + row * column % 3) % 2
    else -> ((row + column) % 2 + row * column % 3) % 2
} == 0

/** The standard's score for patterns that are hard to scan. Lower is better. */
private fun penalty(modules: Array<BooleanArray>): Int {
    val rows = modules.map { it.toList() }
    val columns = List(QR_SIZE) { column -> modules.map { it[column] } }
    var score = 0
    (rows + columns).forEach { line ->
        var run = 0
        line.forEachIndexed { i, dark ->
            run = if (i > 0 && line[i - 1] == dark) run + 1 else 1
            if (run == 5) score += 3 else if (run > 5) score++
        }
        score += 40 * line.windowed(FALSE_FINDER.size).count { it == FALSE_FINDER || it == FALSE_FINDER.asReversed() }
    }
    for (row in 1 until QR_SIZE) {
        for (column in 1 until QR_SIZE) {
            val dark = modules[row][column]
            if (modules[row - 1][column] == dark && modules[row][column - 1] == dark &&
                modules[row - 1][column - 1] == dark
            ) {
                score += 3
            }
        }
    }
    val darkPercent = rows.sumOf { row -> row.count { it } } * 100 / (QR_SIZE * QR_SIZE)
    return score + abs(darkPercent - 50) / 5 * 10
}
