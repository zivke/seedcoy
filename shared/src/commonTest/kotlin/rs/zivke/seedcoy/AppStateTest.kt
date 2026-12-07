// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The UI's state logic and the platform pieces. Runs on the iOS simulator and the Android host. */
class AppStateTest {
    private fun PhraseInput.typeWord(w: String) = w.forEach { type(it) }

    @Test
    fun nfkdMatchesTheVectors() {
        // As in vectors/seedcoy-v1-vectors.tsv: composed and decomposed umlauts, a ligature, a circled digit.
        fun hex(b: ByteArray) = b.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
        fun nfkd(s: String) = hex(nfkdUtf8(s.toCharArray(), s.length))
        val composed = "p\u00e4ssw\u00f6rd \u00fcber \u00df"
        val decomposed = "pa\u0308ssw\u00f6rd u\u0308ber \u00df"
        assertEquals("7061cc887373776fcc8872642075cc8862657220c39f", nfkd(composed))
        assertEquals(nfkd(composed), nfkd(decomposed))
        assertEquals("6669766520312041", nfkd("\ufb01ve \u2460 \uff21"))
        assertEquals("78", nfkd("x"))
    }

    @Test
    fun secureRandomStaysInRange() {
        repeat(1000) { assertTrue(secureRandomBelow(2048) in 0 until 2048) }
        assertEquals(0, secureRandomBelow(1))
    }

    @Test
    fun phraseInputAutoCompletesAndChecks() {
        val p = PhraseInput()
        p.chooseCount(12)
        repeat(11) { p.typeWord("aban") } // four letters, one candidate: accepted
        assertEquals(List(11) { "abandon" }, p.words.toList())
        p.typeWord("abou")
        assertTrue(p.complete)
        assertNull(p.error())
        p.select(2) // tapping a word of a finished phrase opens it for retyping: the keypad comes back
        assertFalse(p.complete)
        p.backspace()
        assertTrue(p.complete)
        // The last word only offers checksum-valid words: "able" isn't one here.
        p.select(11)
        p.typeWord("abl")
        assertEquals(emptyList(), p.suggestions())
        p.backspace(); p.backspace(); p.backspace()
        p.backspace() // nothing typed: stop retyping, back to the end
        assertEquals(12, p.words.size)
        // Retype word 4 as one that breaks the checksum.
        p.select(3)
        p.typeWord("abil")
        assertEquals("ability", p.words[3])
        assertTrue(p.error() != null)
        p.backspace() // removes the last word
        assertEquals(11, p.words.size)
        assertFalse(p.complete)
    }

    @Test
    fun lastWordOffersOnlyChecksumWords() {
        val p = PhraseInput()
        p.chooseCount(24)
        repeat(23) { p.typeWord("aban") }
        assertEquals(8, p.suggestions().size) // 8 valid last words, shown before any letter
        p.typeWord("ar")
        assertEquals(listOf("art"), p.suggestions())
        p.type('t') // typed in full: accepted
        assertEquals(listOf("art"), p.words.drop(23))
        assertNull(p.error())
    }

    @Test
    fun passwordFlow() {
        val s = AppState()
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toPassword()
        assertEquals(Step.Password, s.step)
        assertTrue(s.password.confirming)
        s.password.generate(s.phrase.words.toSet())
        assertEquals(PwField.Confirm, s.password.active)
        assertEquals(88, s.password.bits())
        assertFalse(s.password.matches())
        s.password.main.use { chars, n -> for (i in 0 until n) s.password.type(chars[i]) }
        assertTrue(s.password.matches())
        s.wipe()
        assertEquals(Screen.Home, s.screen)
        assertTrue(s.phrase.words.isEmpty() && s.password.main.isEmpty())
    }

    @Test
    fun engineMasksAndUnmasks() {
        // The "words" row of vectors/seedcoy-v1-vectors.tsv, through the same path as the app's Mask button.
        val words = "cupboard demand result alter roast portion note brick book velvet popular retreat super hard absorb".split(" ")
        val masked = "better duck half spike catch invite swap web find ride hint inch drift book hole".split(" ")
        val pw = "angry crater lizard sample orbit velvet donkey frame"
        var last = 0f
        assertEquals(masked, Engine.run(words, pw.toCharArray(), masking = true, selfTest = true) { p, _ -> last = p })
        assertEquals(1f, last)
        assertEquals(words, Engine.run(masked, pw.toCharArray(), masking = false, selfTest = false) { _, _ -> })
    }
}
