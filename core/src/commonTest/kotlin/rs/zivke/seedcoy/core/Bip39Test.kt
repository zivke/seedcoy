// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class Bip39Test {
    @Test
    fun wordlistIsBip39English() {
        val text = Bip39.wordlist.joinToString("\n", postfix = "\n").encodeToByteArray()
        assertEquals("2f5eed53a4727b4bf8880d8f3f199efc90e58503646d9ff8eff3a2ed3b24dbda", Sha256.digest(text).toHex())
        assertEquals(Bip39.wordlist.sorted(), Bip39.wordlist)
    }

    /** Each list is BIP39's, word for word (the SHA-256 of the published file), and typable on an a-z keypad. */
    @Test
    fun theOtherListsAreBip39s() {
        val published = mapOf(
            WordList.English to "2f5eed53a4727b4bf8880d8f3f199efc90e58503646d9ff8eff3a2ed3b24dbda",
            WordList.Czech to "7e80e161c3e93d9554c2efb78d4e3cebf8fc727e9c52e03b83b94406bdcc95fc",
            WordList.French to "ebc3959ab7801a1df6bac4fa7d970652f1df76b683cd2f4003c941c63d517e59",
            WordList.Italian to "d392c49fdb700a24cd1fceb237c1f65dcc128f6b34a8aacb58b59384b5c648c2",
            WordList.Portuguese to "2685e9c194c82ae67e10ba59d9ea5345a23dc093e92276fc5361f6667d79cd3f",
            WordList.Spanish to "46846a5a0139d1e3cb77293e521c2865f7bcdb82c44e8d0a06a2cd0ecba48c0b",
        )
        assertEquals(WordList.entries.toSet(), published.keys)
        for ((list, sha) in published) {
            val text = list.words.joinToString("\n", postfix = "\n").encodeToByteArray()
            assertEquals(sha, Sha256.digest(text).toHex(), list.name)
            assertTrue(list.keys.all { k -> k.all { it in 'a'..'z' } }, list.name)
            assertEquals(2048, list.keys.toSet().size, list.name)
            assertEquals(2048, list.keys.map { it.take(4) }.toSet().size, list.name)
        }
        assertEquals(9, WordList.Italian.longest)
        assertEquals(8, WordList.English.longest)
    }

    @Test
    fun everyListBothWays() {
        assertEquals(WordList.entries.size * 7, Vectors.wordlists.size)
        for (v in Vectors.wordlists) {
            val list = WordList.entries.first { it.name.lowercase() == v.language }
            val words = Bip39.entropyToWords(v.entropy.hexToBytes(), list)
            assertEquals(v.words, words.joinToString(" "), v.name)
            assertEquals(v.entropy, Bip39.wordsToEntropy(words, list).toHex(), v.name)
        }
    }

    @Test
    fun aWordIsLookedUpInAnotherList() {
        val eleve = WordList.French.words[WordList.French.keys.indexOf("eleve")] // "élève"
        assertTrue(Bip39.typedAlsoIn(eleve, WordList.French, WordList.French))
        assertFalse(Bip39.typedAlsoIn(eleve, WordList.French, WordList.English))
        val elephant = WordList.French.words[WordList.French.keys.indexOf("elephant")] // "éléphant", typed as English's
        assertTrue(Bip39.typedAlsoIn(elephant, WordList.French, WordList.English))
        assertTrue(Bip39.typedAlsoIn("abandon", WordList.English, WordList.French))
        assertFalse(Bip39.typedAlsoIn("zoo", WordList.English, WordList.French))
        assertFalse(Bip39.typedAlsoIn("nope", WordList.English, WordList.French)) // not a word of the first list
    }

    /** Typed without accents, a French or Spanish word is found, and it's the list's own String, accents and all. */
    @Test
    fun accentsAreNotTyped() {
        val elephant = WordList.French.words[WordList.French.keys.indexOf("elephant")]
        assertEquals("e\u0301le\u0301phant", elephant)
        val typed = elephant.filterNot { it in '\u0300'..'\u036f' }.toCharArray()
        assertTrue(Bip39.wordOf(typed, 0, typed.size, WordList.French) === elephant)
        assertTrue(elephant in Bip39.suggest(typed, 0, 4, list = WordList.French))
        // Czech and Spanish aren't in typed order: the search still finds every word, from its first four letters
        // alone (the only suggestion), or typed in full if it's shorter.
        for (list in WordList.entries) {
            for ((i, k) in list.keys.withIndex()) {
                val chars = k.toCharArray()
                if (k.length >= 4) assertEquals(listOf(list.words[i]), Bip39.suggest(chars, 0, 4, list = list), k)
                assertTrue(Bip39.wordOf(chars, 0, chars.size, list) === list.words[i], k)
            }
        }
        assertFailsWith<SeedcoyException.UnknownWord> { Bip39.wordsToEntropy(List(12) { "abandon" }, WordList.Spanish) }
        assertEquals(8, Bip39.typedLength(elephant))
        assertTrue(Bip39.typedStartsWith(elephant, "elep".toCharArray(), 0, 4))
        assertTrue(Bip39.typedStartsWith(elephant, typed, 0, typed.size))
        assertFalse(Bip39.typedStartsWith(elephant, "elephants".toCharArray(), 0, 9))
        assertFalse(Bip39.typedStartsWith(elephant, "elap".toCharArray(), 0, 4))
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
        assertFailsWith<SeedcoyException.BadWordCount> { Bip39.wordsToEntropy(about.drop(1)) }
        val unknown = assertFailsWith<SeedcoyException.UnknownWord> { Bip39.wordsToEntropy(about.dropLast(1) + "aboutt") }
        assertEquals(12, unknown.position)
        assertFailsWith<SeedcoyException.BadChecksum> { Bip39.wordsToEntropy(List(12) { "abandon" }) }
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
