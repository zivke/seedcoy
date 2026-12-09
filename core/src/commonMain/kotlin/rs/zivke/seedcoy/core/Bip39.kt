// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

/** Why a phrase was refused. Never carries a word or a password: only positions and counts. */
sealed class SeedcoyException(message: String) : Exception(message) {
    class BadWordCount(val count: Int) : SeedcoyException("A phrase has 12, 15, 18, 21 or 24 words, not $count.")
    class UnknownWord(val position: Int, val list: WordList = WordList.English) :
        SeedcoyException("Word $position isn't in the BIP39 ${list.name} list.")
    class BadChecksum : SeedcoyException(
        "The words are all BIP39 words, but the phrase's checksum doesn't match: one of them is wrong.",
    )
    class EmptyPassword : SeedcoyException("The password is empty.")
}

/** Minimal BIP39 (English): words ⇄ entropy. No seed derivation: Seedcoy only needs the entropy. */
/**
 * The BIP39 word lists Seedcoy reads: those its a-z keypad can type (accents are dropped when typing: each list's
 * words stay unique that way, and so do their first four letters; FORMAT.md section 7).
 */
enum class WordList(
    /** The language's own name, as the list chooser shows it. */
    val title: String,
    private val text: String,
) {
    English("English", BIP39_ENGLISH),
    Czech("\u010ce\u0161tina", BIP39_CZECH),
    French("Fran\u00e7ais", BIP39_FRENCH),
    Italian("Italiano", BIP39_ITALIAN),
    Portuguese("Portugu\u00eas", BIP39_PORTUGUESE),
    Spanish("Espa\u00f1ol", BIP39_SPANISH);

    /** The 2048 words in list order, NFKD as BIP39 publishes them (an accent is a letter and a combining mark). */
    val words: List<String> by lazy { text.split(' ').filter { it.isNotEmpty() }.also { check(it.size == 2048) } }

    /** Each word as it's typed on the a-z keypad: the combining marks dropped. Only French and Spanish have any. */
    internal val keys: List<String> by lazy { words.map { w -> w.filterNot { it in '\u0300'..'\u036f' } } }

    /** Positions in list order, sorted by [keys]: the prefix search's order (Czech and Spanish lists differ). */
    internal val byKey: IntArray by lazy { keys.indices.sortedBy { keys[it] }.toIntArray() }

    internal val index: Map<String, Int> by lazy { words.withIndex().associate { (i, w) -> w to i } }

    /** The longest word, in letters as typed (8, or 9 in Italian): how wide a word's box must be. */
    val longest: Int by lazy { keys.maxOf { it.length } }
}

object Bip39 {
    /** The English list, which the suggested passwords' words come from. */
    val wordlist: List<String> get() = WordList.English.words

    val validWordCounts = listOf(12, 15, 18, 21, 24)
    val validEntropyLengths = listOf(16, 20, 24, 28, 32)

    fun isWord(word: String, list: WordList = WordList.English): Boolean = word in list.index

    fun indexOf(word: String, list: WordList = WordList.English): Int = list.index[word] ?: -1

    /** Up to [limit] words whose typed form starts with [prefix] (lower case, no accents), in typed order. */
    fun suggest(prefix: String, limit: Int = 8, list: WordList = WordList.English): List<String> =
        suggest(prefix.toCharArray(), 0, prefix.length, limit, list)

    /**
     * Up to [limit] words whose typed form starts with the lower-case prefix `chars[from until to]`, in typed
     * order. Works on the char array directly, so the letters typed for a seed word never become a String.
     */
    fun suggest(chars: CharArray, from: Int, to: Int, limit: Int = 8, list: WordList = WordList.English): List<String> {
        if (from >= to) return emptyList()
        val keys = list.keys
        val order = list.byKey
        var lo = 0
        var hi = order.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (compare(keys[order[mid]], chars, from, to) < 0) lo = mid + 1 else hi = mid
        }
        val n = to - from
        val out = ArrayList<String>(limit)
        var i = lo
        while (i < order.size && out.size < limit) {
            val k = keys[order[i]]
            if (k.length < n || (0 until n).any { j -> k[j] != chars[from + j] }) break
            out += list.words[order[i]]
            i++
        }
        return out
    }

    /** The word typed as `chars[from until to]` (the list's own String, accents and all), or null. */
    fun wordOf(chars: CharArray, from: Int, to: Int, list: WordList = WordList.English): String? {
        val keys = list.keys
        val order = list.byKey
        var lo = 0
        var hi = order.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val c = compare(keys[order[mid]], chars, from, to)
            when {
                c == 0 -> return list.words[order[mid]]
                c < 0 -> lo = mid + 1
                else -> hi = mid - 1
            }
        }
        return null
    }

    /**
     * Whether [word] of [from] is typed like a word of [to] (accents dropped): for the hint that a phrase may be in
     * another list. Compares the lists' own Strings: no copy of the word is made.
     */
    fun typedAlsoIn(word: String, from: WordList, to: WordList): Boolean {
        val key = from.keys[from.index[word] ?: return false]
        val keys = to.keys
        val order = to.byKey
        var lo = 0
        var hi = order.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val c = keys[order[mid]].compareTo(key)
            when {
                c == 0 -> return true
                c < 0 -> lo = mid + 1
                else -> hi = mid - 1
            }
        }
        return false
    }

    /** How many letters [word] takes to type: its length without combining marks. */
    fun typedLength(word: String): Int = word.count { it !in COMBINING }

    /**
     * Whether [word], typed (accents dropped), starts with the lower-case `chars[from until to]`. Reads the word in
     * place: no copy of a seed word is made.
     */
    fun typedStartsWith(word: String, chars: CharArray, from: Int, to: Int): Boolean {
        var k = from
        for (c in word) {
            if (k == to) return true
            if (c in COMBINING) continue
            if (c != chars[k++]) return false
        }
        return k == to
    }

    private val COMBINING = '\u0300'..'\u036f'

    /** String order of [word] against the char slice, as String.compareTo would give. */
    private fun compare(word: String, chars: CharArray, from: Int, to: Int): Int {
        val n = to - from
        for (k in 0 until minOf(word.length, n)) {
            if (word[k] != chars[from + k]) return word[k] - chars[from + k]
        }
        return word.length - n
    }

    fun entropyToWords(entropy: ByteArray, list: WordList = WordList.English): List<String> {
        require(entropy.size in validEntropyLengths) { "bad entropy length" }
        val csBits = entropy.size / 4
        val hash = Sha256.digest(entropy)
        val buf = entropy.copyOf(entropy.size + 1)
        buf[entropy.size] = hash[0]
        try {
            val n = (entropy.size * 8 + csBits) / 11
            return List(n) { i -> list.words[readBits(buf, i * 11, 11)] }
        } finally {
            wipe(buf, hash)
        }
    }

    /**
     * The entropy of [words], which must be [list]'s own Strings (as [wordOf] and [suggest] give them).
     * @throws SeedcoyException on a bad count, an unknown word or a checksum failure.
     */
    fun wordsToEntropy(words: List<String>, list: WordList = WordList.English): ByteArray {
        if (words.size !in validWordCounts) throw SeedcoyException.BadWordCount(words.size)
        val totalBits = words.size * 11
        val csBits = totalBits / 33
        val entLen = (totalBits - csBits) / 8
        val buf = ByteArray((totalBits + 7) / 8)
        try {
            words.forEachIndexed { i, w ->
                writeBits(buf, i * 11, 11, list.index[w] ?: throw SeedcoyException.UnknownWord(i + 1, list))
            }
            val entropy = buf.copyOf(entLen)
            val hash = Sha256.digest(entropy)
            val expected = (hash[0].toInt() and 0xFF) ushr (8 - csBits)
            val actual = readBits(buf, entLen * 8, csBits)
            wipe(hash)
            if (expected != actual) {
                wipe(entropy)
                throw SeedcoyException.BadChecksum()
            }
            return entropy
        } finally {
            wipe(buf)
        }
    }

    /**
     * The checksum-valid choices for the last word, given the words before it ([count] words in all): a
     * phrase's last word is partly checksum, so only some of the 2048 fit (128 of them for 12 words, 8 for 24).
     */
    fun validLastWords(first: List<String>, count: Int, list: WordList = WordList.English): List<String> {
        require(count in validWordCounts && first.size == count - 1)
        return list.words.filter { w ->
            try {
                wipe(wordsToEntropy(first + w, list))
                true
            } catch (_: SeedcoyException) {
                false
            }
        }
    }

    private fun readBits(buf: ByteArray, bitOffset: Int, count: Int): Int {
        var v = 0
        for (k in 0 until count) {
            val bit = bitOffset + k
            v = (v shl 1) or ((buf[bit ushr 3].toInt() ushr (7 - (bit and 7))) and 1)
        }
        return v
    }

    private fun writeBits(buf: ByteArray, bitOffset: Int, count: Int, value: Int) {
        for (k in 0 until count) {
            val bit = bitOffset + k
            if ((value ushr (count - 1 - k)) and 1 == 1) {
                val i = bit ushr 3
                buf[i] = (buf[i].toInt() or (0x80 ushr (bit and 7))).toByte()
            }
        }
    }
}
