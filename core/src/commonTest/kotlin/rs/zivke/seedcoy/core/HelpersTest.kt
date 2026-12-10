// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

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

    /** FORMAT.md section 2: two or more a–z words, any case and spacing, are read lower case, single-spaced. */
    @Test
    fun wordPasswordsAreReadLowerCaseSingleSpaced() {
        fun form(s: String) = Passphrase.wordForm(s.toCharArray(), s.length)?.concatToString()
        assertEquals("angry crater lizard", form("  Angry CRATER   lizard "))
        assertEquals("angry crater", form("angry crater"))
        for (other in listOf("Angry", "  Angry  ", "Angry crater 7", "angry-crater", "Angry cr\u00e9ter", "", "   ")) {
            assertEquals(null, form(other), other)
        }
        fun key(s: String) = Passphrase.keyForm(s.encodeToByteArray()).decodeToString()
        assertEquals("angry crater", key(" Angry  Crater"))
        assertEquals("Angry crater 7", key("Angry crater 7"))
        assertEquals("Angry cre\u0301ter", key("Angry cre\u0301ter")) // NFKD of an accent: not ASCII, as typed
        val p = "Angry crater 7".encodeToByteArray()
        assertTrue(Passphrase.keyForm(p) === p) // not a word password: the same array, nothing to wipe
    }

    @Test
    fun strengthEstimate() {
        val gen = "a b c d e f g h".toCharArray()
        assertEquals(88, Passphrase.estimateBits(gen, gen.size, generated = true))
        val weak = "password".toCharArray()
        assertTrue(Passphrase.estimateBits(weak, weak.size, generated = false) < 20)
        assertEquals(0, Passphrase.estimateBits(CharArray(0), 0, generated = false))
        // A sentence of chosen words: at most 7 bits a word, however many letters (it was 86).
        val fox = "the quick brown fox jumps over the lazy dog".toCharArray()
        assertEquals(63, Passphrase.estimateBits(fox, fox.size, generated = false))
    }

    @Test
    fun diceWordsAreRatedOnlyWhenTheyAreDistinctBip39Words() {
        fun bits(s: String) = Passphrase.estimateBitsDiceWords(s.toCharArray(), s.length)
        fun count(s: String) = Passphrase.bip39WordCount(s.toCharArray(), s.length)
        assertEquals(8, count("zoo wrong abandon ability able about above absent"))
        assertEquals(88, bits("zoo wrong abandon ability able about above absent"))
        // Not BIP39 words, a repeat, a capital, a double, leading or trailing space: chosen text, as without dice.
        for (s in listOf("zoo wrong zoo", "Zoo wrong", "zoo  wrong", " zoo wrong", "zoo wrong ", "zoo wrongly", "")) {
            assertEquals(0, count(s), s)
            assertEquals(Passphrase.estimateBits(s.toCharArray(), s.length, generated = false), bits(s), s)
        }
        assertEquals(1, count("zoo"))
    }

    @Test
    fun passwordChecksNamePositionsOnly() {
        fun c(s: String) = s.toCharArray()
        fun stray(s: String) = Passphrase.hasStraySpaces(c(s), s.length)
        assertTrue(stray(" zoo"))
        assertTrue(stray("zoo "))
        assertTrue(stray("zoo  wrong"))
        assertFalse(stray("zoo wrong"))
        assertFalse(stray(""))
        fun shared(s: String) = Passphrase.sharedWordPositions(c(s), s.length, listOf("abandon", "about"))
        assertEquals(listOf(2, 4), shared("zoo abandon wrong about"))
        assertEquals(emptyList(), shared("zoo wrong"))
        assertEquals(emptyList(), shared("abandonx"))
        fun wordy(s: String) = Passphrase.isWordPassphrase(c(s), s.length)
        assertTrue(wordy("zoo wrong abandn ability"))
        assertTrue(wordy("zoo wrongg"))
        assertFalse(wordy("zoo")) // one word
        assertFalse(wordy("Zoo wrong")) // a capital: not a word password
        assertFalse(wordy("xyz qqq zoo")) // mostly not on the list
        assertFalse(wordy("correct horse battery st4ple"))
        fun off(s: String) = Passphrase.nonWordPositions(c(s), s.length)
        assertEquals(listOf(3), off("zoo wrong abandn ability"))
        assertEquals(listOf(2), off("  zoo  wrongg ")) // stray spaces don't shift the count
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
