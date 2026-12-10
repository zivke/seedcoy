// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CryptoTest {
    private fun ascii(s: String) = s.encodeToByteArray()

    @Test
    fun sha256KnownAnswers() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Sha256.digest().toHex())
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Sha256.digest(ascii("abc")).toHex())
        // 56 bytes: the padding spills into a second block.
        assertEquals(
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
            Sha256.digest(ascii("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq")).toHex(),
        )
        // Parts are hashed as one message.
        assertEquals(Sha256.digest(ascii("abc")).toHex(), Sha256.digest(ascii("a"), ascii(""), ascii("bc")).toHex())
    }

    @Test
    fun hmacRfc4231() {
        // Test cases 1, 2 and 6 (a key longer than the block).
        assertEquals(
            "b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7",
            Sha256.hmac(ByteArray(20) { 0x0b }, ascii("Hi There")).toHex(),
        )
        assertEquals(
            "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843",
            Sha256.hmac(ascii("Jefe"), ascii("what do ya want "), ascii("for nothing?")).toHex(),
        )
        assertEquals(
            "60e431591ee0b67f0d8a26aacbf5b77f8e0bc6213728c5140546040f0ee37f54",
            Sha256.hmac(ByteArray(131) { 0xaa.toByte() }, ascii("Test Using Larger Than Block-Size Key - Hash Key First")).toHex(),
        )
    }

    @Test
    fun blake2bKnownAnswers() {
        assertEquals(
            "ba80a53f981c4d0d6a2797b69f12f6e94c212f14685ac4b74b12bb6fdbffa2d1" +
                "7d87c5392aab792dc252d5de4533cc9518d38aa8dbf1925ab92386edd4009923",
            Blake2b.digest(64, ascii("abc")).toHex(),
        )
        assertEquals(
            "786a02f742015903c6c6fd852552d272912f4740e15847618a86e217f71f5419" +
                "d25e1031afee585313896444934eb04b903a685b1448b755d56f701afe9be2ce",
            Blake2b.digest(64).toHex(),
        )
    }

    @Test
    fun hashVectors() {
        // Python's hashlib and hmac made these (vectors/hash-vectors.tsv): lengths around every block boundary.
        for (algorithm in listOf("sha256", "hmac-sha256", "blake2b")) {
            assertTrue(Vectors.hashes.count { it.algorithm == algorithm } >= 30, algorithm)
        }
        for (v in Vectors.hashes) {
            val data = v.data.hexToBytes()
            val got = when (v.algorithm) {
                "sha256" -> Sha256.digest(data)
                "hmac-sha256" -> Sha256.hmac(v.key.hexToBytes(), data)
                "blake2b" -> Blake2b.digest(v.length, data)
                else -> error("unknown algorithm ${v.algorithm}")
            }
            assertEquals(v.digest, got.toHex(), v.name)
        }
    }

    @Test
    fun argon2idVectors() {
        // RFC 9106, the self-test's and v2's parameters, and parameters and inputs at random, all from a reference
        // library.
        assertTrue(listOf("rfc9106", "selftest", "v2").all { n -> Vectors.argon2.any { it.name == n } })
        assertTrue(Vectors.argon2.count { it.name.startsWith("random-") } >= 40)
        for (v in Vectors.argon2) {
            val tag = Argon2id.hash(
                v.password.hexToBytes(), v.salt.hexToBytes(), v.t, v.mKib, v.p, v.length,
                v.secret.hexToBytes(), v.ad.hexToBytes(),
            )
            assertEquals(v.tag, tag.toHex(), v.name)
        }
    }

    @Test
    fun argon2idProgressEndsAtOne() {
        val seen = ArrayList<Float>()
        Argon2id.hash(ByteArray(4), ByteArray(8), 2, 32, 2, 32, onProgress = { seen += it })
        assertEquals(2 * 4 * 2, seen.size)
        assertEquals(1f, seen.last())
    }

    /** Inside a segment too, every PROGRESS_BLOCKS blocks: a cancel (a throw from it) stops Argon2id soon. */
    @Test
    fun argon2idReportsWithinSegmentsAndStopsWhenItThrows() {
        val seen = ArrayList<Float>()
        // 16 MiB, one lane: segments of 4,096 blocks, so 4 reports inside each and one after it.
        val tag = Argon2id.hash(ByteArray(4), ByteArray(8), 1, 16384, 1, 32, onProgress = { seen += it })
        assertEquals(4 * 5, seen.size)
        assertEquals(seen.sorted(), seen)
        assertEquals(1f, seen.last())
        assertContentEquals(tag, Argon2id.hash(ByteArray(4), ByteArray(8), 1, 16384, 1, 32)) // the same tag
        var calls = 0
        assertFailsWith<IllegalStateException> {
            Argon2id.hash(ByteArray(4), ByteArray(8), 1, 16384, 1, 32, onProgress = { if (++calls == 2) error("cancel") })
        }
        assertEquals(2, calls)
    }
}
