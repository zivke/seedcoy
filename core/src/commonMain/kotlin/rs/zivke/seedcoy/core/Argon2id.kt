// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

/**
 * Argon2id, version 0x13 (RFC 9106), in plain Kotlin: the same code on Android and iOS, so both compute
 * the same key by construction, and it's checked against RFC 9106's own vector and against Python's.
 *
 * Lanes are filled one after another (the result doesn't depend on that: within a slice, a block only
 * references blocks of finished slices in other lanes). Not constant-time in its data-dependent half,
 * which is what Argon2id is: the first half pass is data-independent.
 */
object Argon2id {
    private const val BLOCK_WORDS = 128 // 1024 bytes
    private const val SYNC_POINTS = 4

    /** Blocks between progress reports inside a segment: 64 of v2's 65,536 a segment, about 1/700 of the work. */
    const val PROGRESS_BLOCKS = 1024
    private const val VERSION = 0x13
    private const val TYPE_ID = 2

    /**
     * The tag for [password] and [salt], [tagLength] bytes, [iterations] passes over [memoryKib] KiB
     * in [lanes] lanes, with an optional [secret] and associated data [ad].
     *
     * [onProgress] gets the fraction done (0..1) every [PROGRESS_BLOCKS] blocks and after each segment: often enough
     * that a caller who throws from it (to cancel) stops within a fraction of a second, not a twelfth of the work.
     */
    fun hash(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        memoryKib: Int,
        lanes: Int,
        tagLength: Int,
        secret: ByteArray = ByteArray(0),
        ad: ByteArray = ByteArray(0),
        onProgress: ((Float) -> Unit)? = null,
    ): ByteArray {
        require(lanes in 1..0xFFFFFF && iterations >= 1 && tagLength >= 4)
        require(memoryKib >= 8 * lanes)
        val h0 = Blake2b.digest(
            64,
            le(lanes), le(tagLength), le(memoryKib), le(iterations), le(VERSION), le(TYPE_ID),
            le(password.size), password, le(salt.size), salt, le(secret.size), secret, le(ad.size), ad,
        )
        val segment = memoryKib / (SYNC_POINTS * lanes)
        val laneLength = segment * SYNC_POINTS
        val blocks = laneLength * lanes
        val mem = LongArray(blocks * BLOCK_WORDS)
        val r = LongArray(BLOCK_WORDS)
        val q = LongArray(BLOCK_WORDS)
        val bytes = ByteArray(1024)
        try {
            for (l in 0 until lanes) for (c in 0..1) {
                val b = hPrime(1024, h0, le(c), le(l))
                for (i in 0 until BLOCK_WORDS) mem[(l * laneLength + c) * BLOCK_WORDS + i] = getLongLe(b, i * 8)
                b.fill(0)
            }
            val zero = LongArray(BLOCK_WORDS)
            val input = LongArray(BLOCK_WORDS)
            val addresses = LongArray(BLOCK_WORDS)
            val steps = iterations * SYNC_POINTS * lanes
            var step = 0
            for (pass in 0 until iterations) {
                for (slice in 0 until SYNC_POINTS) {
                    for (lane in 0 until lanes) {
                        val independent = pass == 0 && slice < 2
                        if (independent) {
                            input.fill(0)
                            input[0] = pass.toLong(); input[1] = lane.toLong(); input[2] = slice.toLong()
                            input[3] = blocks.toLong(); input[4] = iterations.toLong(); input[5] = TYPE_ID.toLong()
                        }
                        val start = if (pass == 0 && slice == 0) 2 else 0
                        if (independent && start != 0) nextAddresses(zero, input, addresses, r, q)
                        for (index in start until segment) {
                            val col = slice * segment + index
                            val prevCol = if (col == 0) laneLength - 1 else col - 1
                            val prevOff = (lane * laneLength + prevCol) * BLOCK_WORDS
                            val pseudo = if (independent) {
                                if (index % BLOCK_WORDS == 0) nextAddresses(zero, input, addresses, r, q)
                                addresses[index % BLOCK_WORDS]
                            } else {
                                mem[prevOff]
                            }
                            val j1 = pseudo and 0xFFFFFFFFL
                            val j2 = pseudo ushr 32
                            val refLane = if (pass == 0 && slice == 0) lane else (j2 % lanes).toInt()
                            val sameLane = refLane == lane
                            val area = if (pass == 0) {
                                if (slice == 0) index - 1
                                else if (sameLane) slice * segment + index - 1
                                else slice * segment + if (index == 0) -1 else 0
                            } else {
                                if (sameLane) laneLength - segment + index - 1
                                else laneLength - segment + if (index == 0) -1 else 0
                            }
                            val x = (j1 * j1) ushr 32
                            val relative = area - 1 - ((area.toLong() * x) ushr 32).toInt()
                            val startPos = if (pass == 0 || slice == SYNC_POINTS - 1) 0 else (slice + 1) * segment
                            val refCol = (startPos + relative) % laneLength
                            val refOff = (refLane * laneLength + refCol) * BLOCK_WORDS
                            val outOff = (lane * laneLength + col) * BLOCK_WORDS
                            fill(mem, prevOff, refOff, outOff, xorInto = pass > 0, r, q)
                            if (onProgress != null && index % PROGRESS_BLOCKS == PROGRESS_BLOCKS - 1) {
                                onProgress((step + (index + 1).toFloat() / segment) / steps)
                            }
                        }
                        step++
                        onProgress?.invoke(step.toFloat() / steps)
                    }
                }
            }
            val last = LongArray(BLOCK_WORDS)
            for (l in 0 until lanes) {
                val off = (l * laneLength + laneLength - 1) * BLOCK_WORDS
                for (i in 0 until BLOCK_WORDS) last[i] = last[i] xor mem[off + i]
            }
            for (i in 0 until BLOCK_WORDS) putLongLe(bytes, i * 8, last[i])
            last.fill(0); input.fill(0); addresses.fill(0)
            return hPrime(tagLength, bytes)
        } finally {
            mem.fill(0); r.fill(0); q.fill(0); bytes.fill(0); h0.fill(0)
        }
    }

    private fun le(v: Int): ByteArray = ByteArray(4).also { putIntLe(it, 0, v) }

    /** H' (RFC 9106 section 3.3): BLAKE2b stretched to any length. */
    private fun hPrime(length: Int, vararg parts: ByteArray): ByteArray {
        if (length <= 64) return Blake2b.digest(length, le(length), *parts)
        val out = ByteArray(length)
        val rCount = (length + 31) / 32 - 2
        var v = Blake2b.digest(64, le(length), *parts)
        v.copyInto(out, 0, 0, 32)
        for (i in 1 until rCount) {
            val next = Blake2b.digest(64, v)
            v.fill(0)
            v = next
            v.copyInto(out, i * 32, 0, 32)
        }
        val tail = Blake2b.digest(length - 32 * rCount, v)
        tail.copyInto(out, 32 * rCount)
        v.fill(0); tail.fill(0)
        return out
    }

    /** The next block of pseudo-random addresses: G(0, G(0, input)) after counting up input[6]. */
    private fun nextAddresses(zero: LongArray, input: LongArray, addresses: LongArray, r: LongArray, q: LongArray) {
        input[6]++
        compress(zero, 0, input, 0, addresses, 0, false, r, q)
        compress(zero, 0, addresses, 0, addresses, 0, false, r, q)
    }

    private fun fill(mem: LongArray, prevOff: Int, refOff: Int, outOff: Int, xorInto: Boolean, r: LongArray, q: LongArray) =
        compress(mem, prevOff, mem, refOff, mem, outOff, xorInto, r, q)

    /**
     * G (RFC 9106 section 3.5): R = X ⊕ Y, Q = P applied to R's rows then columns, result Q ⊕ R;
     * with [xorInto] the result is XORed into the output block instead (passes after the first).
     * [r] and [q] are scratch blocks. The output may be one of the inputs.
     */
    private fun compress(
        x: LongArray, xOff: Int, y: LongArray, yOff: Int, out: LongArray, outOff: Int,
        xorInto: Boolean, r: LongArray, q: LongArray,
    ) {
        for (i in 0 until BLOCK_WORDS) {
            r[i] = x[xOff + i] xor y[yOff + i]
            q[i] = r[i]
        }
        for (row in 0 until 8) {
            val b = 16 * row
            permute(q, b, b + 1, b + 2, b + 3, b + 4, b + 5, b + 6, b + 7,
                b + 8, b + 9, b + 10, b + 11, b + 12, b + 13, b + 14, b + 15)
        }
        for (col in 0 until 8) {
            val b = 2 * col
            permute(q, b, b + 1, b + 16, b + 17, b + 32, b + 33, b + 48, b + 49,
                b + 64, b + 65, b + 80, b + 81, b + 96, b + 97, b + 112, b + 113)
        }
        for (i in 0 until BLOCK_WORDS) {
            val v = q[i] xor r[i]
            out[outOff + i] = if (xorInto) out[outOff + i] xor v else v
        }
    }

    /** P on 16 words: BLAKE2b's round, without message words, with GB's multiplications. */
    private fun permute(
        v: LongArray, v0: Int, v1: Int, v2: Int, v3: Int, v4: Int, v5: Int, v6: Int, v7: Int,
        v8: Int, v9: Int, v10: Int, v11: Int, v12: Int, v13: Int, v14: Int, v15: Int,
    ) {
        gb(v, v0, v4, v8, v12); gb(v, v1, v5, v9, v13); gb(v, v2, v6, v10, v14); gb(v, v3, v7, v11, v15)
        gb(v, v0, v5, v10, v15); gb(v, v1, v6, v11, v12); gb(v, v2, v7, v8, v13); gb(v, v3, v4, v9, v14)
    }

    private fun gb(v: LongArray, a: Int, b: Int, c: Int, d: Int) {
        v[a] = fBlaMka(v[a], v[b])
        v[d] = (v[d] xor v[a]).rotateRight(32)
        v[c] = fBlaMka(v[c], v[d])
        v[b] = (v[b] xor v[c]).rotateRight(24)
        v[a] = fBlaMka(v[a], v[b])
        v[d] = (v[d] xor v[a]).rotateRight(16)
        v[c] = fBlaMka(v[c], v[d])
        v[b] = (v[b] xor v[c]).rotateRight(63)
    }

    /** x + y + 2 · lo32(x) · lo32(y), mod 2^64. */
    private fun fBlaMka(x: Long, y: Long): Long = x + y + 2 * (x and 0xFFFFFFFFL) * (y and 0xFFFFFFFFL)
}
