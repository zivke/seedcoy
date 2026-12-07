// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask.core

/**
 * BLAKE2b (RFC 7693), unkeyed, any output length from 1 to 64 bytes: the hash inside Argon2id.
 * One-shot over the concatenation of the given parts.
 */
@OptIn(ExperimentalUnsignedTypes::class)
internal object Blake2b {
    private val IV = ulongArrayOf(
        0x6a09e667f3bcc908uL, 0xbb67ae8584caa73buL, 0x3c6ef372fe94f82buL, 0xa54ff53a5f1d36f1uL,
        0x510e527fade682d1uL, 0x9b05688c2b3e6c1fuL, 0x1f83d9abfb41bd6buL, 0x5be0cd19137e2179uL,
    ).let { u -> LongArray(u.size) { u[it].toLong() } }

    private val SIGMA = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
        intArrayOf(14, 10, 4, 8, 9, 15, 13, 6, 1, 12, 0, 2, 11, 7, 5, 3),
        intArrayOf(11, 8, 12, 0, 5, 2, 15, 13, 10, 14, 3, 6, 7, 1, 9, 4),
        intArrayOf(7, 9, 3, 1, 13, 12, 11, 14, 2, 6, 5, 10, 4, 0, 15, 8),
        intArrayOf(9, 0, 5, 7, 2, 4, 10, 15, 14, 1, 11, 12, 6, 8, 3, 13),
        intArrayOf(2, 12, 6, 10, 0, 11, 8, 3, 4, 13, 7, 5, 15, 14, 1, 9),
        intArrayOf(12, 5, 1, 15, 14, 13, 4, 10, 0, 7, 6, 3, 9, 2, 8, 11),
        intArrayOf(13, 11, 7, 14, 12, 1, 3, 9, 5, 0, 15, 4, 8, 6, 2, 10),
        intArrayOf(6, 15, 14, 9, 11, 3, 0, 8, 12, 2, 13, 7, 1, 4, 10, 5),
        intArrayOf(10, 2, 8, 4, 7, 6, 1, 5, 15, 11, 9, 14, 3, 12, 13, 0),
    )

    fun digest(outLen: Int, vararg parts: ByteArray): ByteArray {
        require(outLen in 1..64)
        val total = parts.sumOf { it.size }
        val data = ByteArray(maxOf(128, ((total + 127) / 128) * 128))
        var at = 0
        for (p in parts) {
            p.copyInto(data, at)
            at += p.size
        }
        val h = LongArray(8) { IV[it] }
        h[0] = h[0] xor (0x01010000L or outLen.toLong())
        val m = LongArray(16)
        val v = LongArray(16)
        val blocks = data.size / 128
        for (b in 0 until blocks) {
            val last = b == blocks - 1
            for (i in 0 until 16) m[i] = getLongLe(data, b * 128 + i * 8)
            // Bytes hashed so far, this block included (never past 2^63 here).
            val counter = if (last) total.toLong() else (b + 1) * 128L
            compress(h, m, v, counter, last)
        }
        val full = ByteArray(64)
        for (i in 0 until 8) putLongLe(full, i * 8, h[i])
        val out = full.copyOf(outLen)
        data.fill(0); full.fill(0); m.fill(0); v.fill(0); h.fill(0)
        return out
    }

    private fun compress(h: LongArray, m: LongArray, v: LongArray, counter: Long, last: Boolean) {
        for (i in 0 until 8) {
            v[i] = h[i]
            v[i + 8] = IV[i]
        }
        v[12] = v[12] xor counter
        if (last) v[14] = v[14].inv()
        for (r in 0 until 12) {
            val s = SIGMA[r % 10]
            g(v, 0, 4, 8, 12, m[s[0]], m[s[1]])
            g(v, 1, 5, 9, 13, m[s[2]], m[s[3]])
            g(v, 2, 6, 10, 14, m[s[4]], m[s[5]])
            g(v, 3, 7, 11, 15, m[s[6]], m[s[7]])
            g(v, 0, 5, 10, 15, m[s[8]], m[s[9]])
            g(v, 1, 6, 11, 12, m[s[10]], m[s[11]])
            g(v, 2, 7, 8, 13, m[s[12]], m[s[13]])
            g(v, 3, 4, 9, 14, m[s[14]], m[s[15]])
        }
        for (i in 0 until 8) h[i] = h[i] xor v[i] xor v[i + 8]
    }

    private fun g(v: LongArray, a: Int, b: Int, c: Int, d: Int, x: Long, y: Long) {
        v[a] = v[a] + v[b] + x
        v[d] = (v[d] xor v[a]).rotateRight(32)
        v[c] = v[c] + v[d]
        v[b] = (v[b] xor v[c]).rotateRight(24)
        v[a] = v[a] + v[b] + y
        v[d] = (v[d] xor v[a]).rotateRight(16)
        v[c] = v[c] + v[d]
        v[b] = (v[b] xor v[c]).rotateRight(63)
    }
}
