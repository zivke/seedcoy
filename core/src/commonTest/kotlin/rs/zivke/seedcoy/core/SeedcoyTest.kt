// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SeedcoyTest {
    @Test
    fun feistelVectors() {
        assertEquals(30, Vectors.feistel.size)
        for (v in Vectors.feistel) {
            val key = v.key.hexToBytes()
            assertEquals(v.masked, Seedcoy.maskEntropy(v.entropy.hexToBytes(), key).toHex(), v.name)
            assertEquals(v.entropy, Seedcoy.unmaskEntropy(v.masked.hexToBytes(), key).toHex(), v.name)
        }
    }

    @Test
    fun v1Vectors() {
        assertTrue(Vectors.v1.size >= 10)
        for (v in Vectors.v1) {
            val key = Seedcoy.deriveKey(v.passwordNfkdUtf8.hexToBytes())
            assertEquals(v.key, key.toHex(), v.name)
            val words = v.words.split(" ")
            val masked = Seedcoy.mask(words, key)
            assertEquals(v.maskedWords, masked.joinToString(" "), v.name)
            assertEquals(words, Seedcoy.unmask(masked, key), v.name)
        }
    }

    @Test
    fun selfTestMatchesTheVector() {
        val v = Vectors.v1.first { it.name == "selftest" }
        assertEquals("seedcoy selftest", v.password)
        assertTrue(Seedcoy.selfTest())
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
        val v = Vectors.v1.first { it.name == "words" }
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
