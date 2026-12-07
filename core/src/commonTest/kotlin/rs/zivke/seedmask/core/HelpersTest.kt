// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HelpersTest {
    @Test
    fun passphraseIsDistinctWordsOutsideTheSeed() {
        val rnd = Random(3)
        val seed = Bip39.wordlist.take(24).toSet()
        repeat(50) {
            val p = Passphrase.generate({ rnd.nextInt(it) }, exclude = seed).concatToString()
            val words = p.split(" ")
            assertEquals(Passphrase.DEFAULT_WORDS, words.size)
            assertEquals(words.size, words.toSet().size)
            assertTrue(words.all { Bip39.isWord(it) && it !in seed })
        }
    }

    @Test
    fun strengthEstimate() {
        val gen = "a b c d e f g h".toCharArray()
        assertEquals(88, Passphrase.estimateBits(gen, gen.size, generated = true))
        val weak = "password".toCharArray()
        assertTrue(Passphrase.estimateBits(weak, weak.size, generated = false) < 20)
        assertEquals(0, Passphrase.estimateBits(CharArray(0), 0, generated = false))
    }

    @Test
    fun secretCharsEditsInPlace() {
        val s = SecretChars(8)
        "abc".forEach { s.type(it) }
        s.removeLast()
        assertEquals("ab", s.reveal())
        assertTrue(s.completeWord("able"))
        s.type('x')
        assertEquals("able x", s.reveal())
        s.clear()
        assertTrue(s.isEmpty())
        repeat(9) { s.append('z') }
        assertEquals(8, s.length)
    }

    @Test
    fun constantTimeEquality() {
        assertTrue(constantTimeEquals(byteArrayOf(1, 2), byteArrayOf(1, 2)))
        assertFalse(constantTimeEquals(byteArrayOf(1, 2), byteArrayOf(1, 3)))
        assertFalse(constantTimeEquals(byteArrayOf(1), byteArrayOf(1, 2)))
    }

    @Test
    fun keyboardTypesWhatTheVectorsNeed() {
        assertTrue("Tr0ub4dor&3 is not enough!".all { it in KeyboardLayout.typeable })
        assertTrue("pässwörd über ß".all { it in KeyboardLayout.typeable })
    }
}
