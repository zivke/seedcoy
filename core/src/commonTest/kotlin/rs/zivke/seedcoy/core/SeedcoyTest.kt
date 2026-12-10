// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SeedcoyTest {
    @Test
    fun feistelV2Vectors() {
        assertEquals(31, Vectors.feistelV2.size) // 6 for each length, and the self-test's
        for (v in Vectors.feistelV2) {
            val key = v.key.hexToBytes()
            val m = Seedcoy.maskEntropy(v.entropy.hexToBytes(), key, FormatVersion.V2)
            assertEquals(v.masked, m.toHex(), v.name)
            assertEquals(v.entropy, Seedcoy.unmaskEntropy(m, key, FormatVersion.V2).toHex(), v.name)
            assertEquals(v.checkCode, Seedcoy.checkCode(m, key, FormatVersion.V2), v.name)
        }
    }

    /** End to end at v2's 256 MiB, in every list. Each password's key once: a second or more each. */
    @Test
    fun v2Vectors() {
        assertTrue(Vectors.v2.size >= 14)
        assertEquals(WordList.entries.map { it.name.lowercase() }.toSet(), Vectors.v2.map { it.language }.toSet())
        val keys = HashMap<String, ByteArray>()
        for (v in Vectors.v2) {
            val key = keys.getOrPut(v.passwordBytes) { Seedcoy.deriveKey(v.passwordBytes.hexToBytes(), FormatVersion.V2) }
            assertEquals(v.key, key.toHex(), v.name)
            // The password as typed, where it's its own NFKD (plain ASCII): the core reads a word password itself.
            if (v.password.all { it.code < 0x80 }) {
                assertEquals(v.key, keys.getOrPut("typed:" + v.password) {
                    Seedcoy.deriveKey(v.password.encodeToByteArray())
                }.toHex(), v.name)
            }
            val list = WordList.entries.first { it.name.lowercase() == v.language }
            val words = v.words.split(" ").map { w -> list.words.first { it == w } }
            val masked = Seedcoy.mask(words, key, FormatVersion.V2, list)
            assertEquals(v.maskedWords, masked.joinToString(" "), v.name)
            assertEquals(v.checkCode, Seedcoy.checkCode(masked, key, FormatVersion.V2, list), v.name)
            assertEquals(words, Seedcoy.unmask(masked, key, FormatVersion.V2, list), v.name)
        }
        assertEquals(Seedcoy.CURRENT, FormatVersion.V2)
    }

    @Test
    fun checkCodesAreReadAsTyped() {
        fun read(s: String) = Seedcoy.readCheckCode(s.toCharArray(), s.length)
        assertEquals("4GJ8", read("4GJ8"))
        assertEquals("4GJ8", read("4gj8"))
        assertEquals("4GJ8", read(" 4g-j8 "))
        assertEquals("01A1", read("oIaL"))
        assertEquals(null, read("4GJ"))
        assertEquals(null, read("4GJ80"))
        assertEquals(null, read("4GJU")) // U isn't in the alphabet
        assertEquals(null, read(""))
    }

    /** The self-test's known answer is the vector files' (seedcoy.py's test checks Seedcoy.kt's constants). */
    @Test
    fun selfTestMatchesTheVectors() {
        val a = Vectors.argon2.first { it.name == "selftest" }
        val f = Vectors.feistelV2.first { it.name == "selftest" }
        assertEquals(a.tag, f.key)
        assertEquals("seedcoy selftest", a.password.hexToBytes().decodeToString())
        assertEquals(f.checkCode, "WVE1")
        var last = 0f
        assertTrue(Seedcoy.selfTest { last = it })
        assertEquals(1f, last)
    }

    /** The NFKD known answer: the keyboard's characters and their hash are nfkd-vectors.tsv's (seedcoy.py's too). */
    @Test
    fun nfkdSelfTestMatchesTheVectors() {
        val v = Vectors.nfkd.first { it.name == "keyboard" }
        assertEquals(v.text, Seedcoy.NFKD_CHECK_TEXT)
        assertEquals(v.sha256, Seedcoy.NFKD_CHECK_SHA256)
        assertTrue(Seedcoy.nfkdSelfTest { _, _ -> v.nfkdUtf8.hexToBytes() })
        assertFalse(Seedcoy.nfkdSelfTest { c, n -> c.concatToString(0, n).encodeToByteArray() }) // no NFKD at all
    }

    @Test
    fun roundTripsEveryLength() {
        val rnd = Random(7)
        repeat(300) {
            val n = Bip39.validEntropyLengths.random(rnd)
            val key = rnd.nextBytes(32)
            val e = rnd.nextBytes(n)
            val m = Seedcoy.maskEntropy(e, key)
            assertEquals(n, m.size)
            assertContentEquals(e, Seedcoy.unmaskEntropy(m, key))
        }
    }

    @Test
    fun inputsAreNotChanged() {
        val key = ByteArray(32) { it.toByte() }
        val e = ByteArray(16) { 1 }
        Seedcoy.unmaskEntropy(Seedcoy.maskEntropy(e, key), key)
        assertContentEquals(ByteArray(16) { 1 }, e)
        assertContentEquals(ByteArray(32) { it.toByte() }, key)
    }

    @Test
    fun wrongKeyGivesAnotherValidPhrase() {
        val v = Vectors.v2.first { it.name == "words" }
        val other = Seedcoy.unmask(v.maskedWords.split(" "), ByteArray(32))
        assertNotEquals(v.words.split(" "), other)
        Bip39.wordsToEntropy(other) // checksum valid
    }

    @Test
    fun refusesEmptyPasswordAndBadLengths() {
        assertFailsWith<SeedcoyException.EmptyPassword> { Seedcoy.deriveKey(ByteArray(0)) }
        assertFailsWith<IllegalArgumentException> { Seedcoy.maskEntropy(ByteArray(15), ByteArray(32)) }
        assertFailsWith<IllegalArgumentException> { Seedcoy.unmaskEntropy(ByteArray(16), ByteArray(31)) }
    }
}
