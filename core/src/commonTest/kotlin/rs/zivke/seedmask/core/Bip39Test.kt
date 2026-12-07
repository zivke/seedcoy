// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class Bip39Test {
    @Test
    fun wordlistIsBip39English() {
        val text = Bip39.wordlist.joinToString("\n", postfix = "\n").encodeToByteArray()
        assertEquals("2f5eed53a4727b4bf8880d8f3f199efc90e58503646d9ff8eff3a2ed3b24dbda", Sha256.digest(text).toHex())
        assertEquals(Bip39.wordlist.sorted(), Bip39.wordlist)
    }

    @Test
    fun referenceVectors() {
        assertEquals(24, Vectors.bip39.size)
        for (v in Vectors.bip39) {
            assertEquals(v.words, Bip39.entropyToWords(v.entropy.hexToBytes()).joinToString(" "))
            assertEquals(v.entropy, Bip39.wordsToEntropy(v.words.split(" ")).toHex())
        }
    }

    @Test
    fun refusesBadPhrases() {
        val about = List(11) { "abandon" } + "about"
        assertEquals(16, Bip39.wordsToEntropy(about).size)
        assertFailsWith<SeedMaskException.BadWordCount> { Bip39.wordsToEntropy(about.drop(1)) }
        val unknown = assertFailsWith<SeedMaskException.UnknownWord> { Bip39.wordsToEntropy(about.dropLast(1) + "aboutt") }
        assertEquals(12, unknown.position)
        assertFailsWith<SeedMaskException.BadChecksum> { Bip39.wordsToEntropy(List(12) { "abandon" }) }
    }

    @Test
    fun validLastWords() {
        assertEquals(128, Bip39.validLastWords(List(11) { "abandon" }, 12).size)
        val last24 = Bip39.validLastWords(List(23) { "abandon" }, 24)
        assertEquals(8, last24.size)
        assertTrue("art" in last24)
    }

    @Test
    fun suggestions() {
        assertEquals(listOf("draft", "dragon", "drama", "drastic", "draw"), Bip39.suggest("dra"))
        assertEquals(listOf("zoo"), Bip39.suggest("zoo"))
        assertEquals(emptyList(), Bip39.suggest("zz"))
        assertEquals(emptyList(), Bip39.suggest(""))
        val typed = "xxdrax".toCharArray()
        assertEquals(Bip39.suggest("dra"), Bip39.suggest(typed, 2, 5))
        assertEquals("draw", Bip39.wordOf("draw".toCharArray(), 0, 4))
        assertEquals(null, Bip39.wordOf("dra".toCharArray(), 0, 3))
        assertTrue(Bip39.wordOf("zoo".toCharArray(), 0, 3) === Bip39.wordlist.last())
    }
}
