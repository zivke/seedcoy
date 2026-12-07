// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask.core

/** Zeroes [a]. Every secret array is wiped this way as soon as it's no longer needed. */
fun wipe(vararg a: ByteArray?) {
    for (x in a) x?.fill(0)
}

/** Same length and content, compared without an early exit. */
fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
    if (a.size != b.size) return false
    var diff = 0
    for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
    return diff == 0
}

internal fun ByteArray.toHex(): String {
    val digits = "0123456789abcdef"
    val sb = StringBuilder(size * 2)
    for (b in this) {
        val v = b.toInt() and 0xFF
        sb.append(digits[v ushr 4]).append(digits[v and 15])
    }
    return sb.toString()
}

internal fun String.hexToBytes(): ByteArray {
    require(length % 2 == 0) { "odd hex length" }
    return ByteArray(length / 2) { i -> ((digit(this[2 * i]) shl 4) or digit(this[2 * i + 1])).toByte() }
}

private fun digit(c: Char): Int = when (c) {
    in '0'..'9' -> c - '0'
    in 'a'..'f' -> c - 'a' + 10
    in 'A'..'F' -> c - 'A' + 10
    else -> throw IllegalArgumentException("not hex")
}

internal fun putIntLe(out: ByteArray, at: Int, v: Int) {
    out[at] = v.toByte()
    out[at + 1] = (v ushr 8).toByte()
    out[at + 2] = (v ushr 16).toByte()
    out[at + 3] = (v ushr 24).toByte()
}

internal fun getLongLe(b: ByteArray, at: Int): Long {
    var v = 0L
    for (k in 7 downTo 0) v = (v shl 8) or (b[at + k].toLong() and 0xFF)
    return v
}

internal fun putLongLe(out: ByteArray, at: Int, v: Long) {
    for (k in 0 until 8) out[at + k] = (v ushr (8 * k)).toByte()
}
