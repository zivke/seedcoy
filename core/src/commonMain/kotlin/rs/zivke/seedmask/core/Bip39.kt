// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask.core

/** Why a phrase was refused. Never carries a word or a password: only positions and counts. */
sealed class SeedMaskException(message: String) : Exception(message) {
    class BadWordCount(val count: Int) : SeedMaskException("A phrase has 12, 15, 18, 21 or 24 words, not $count.")
    class UnknownWord(val position: Int) : SeedMaskException("Word $position isn't in the BIP39 English list.")
    class BadChecksum : SeedMaskException(
        "The words are all BIP39 words, but the phrase's checksum doesn't match: one of them is wrong.",
    )
    class EmptyPassword : SeedMaskException("The password is empty.")
}

/** Minimal BIP39 (English): words ⇄ entropy. No seed derivation: SeedMask only needs the entropy. */
object Bip39 {
    val wordlist: List<String> by lazy {
        BIP39_ENGLISH.split(' ').filter { it.isNotEmpty() }.also { check(it.size == 2048) }
    }

    private val index: Map<String, Int> by lazy { wordlist.withIndex().associate { (i, w) -> w to i } }

    val validWordCounts = listOf(12, 15, 18, 21, 24)
    val validEntropyLengths = listOf(16, 20, 24, 28, 32)

    fun isWord(word: String): Boolean = word in index

    fun indexOf(word: String): Int = index[word] ?: -1

    /** Up to [limit] words starting with [prefix] (lower case), in list order. */
    fun suggest(prefix: String, limit: Int = 8): List<String> {
        if (prefix.isEmpty()) return emptyList()
        var lo = 0
        var hi = wordlist.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (wordlist[mid] < prefix) lo = mid + 1 else hi = mid
        }
        val out = ArrayList<String>(limit)
        var i = lo
        while (i < wordlist.size && out.size < limit && wordlist[i].startsWith(prefix)) out += wordlist[i++]
        return out
    }

    /**
     * Up to [limit] words starting with the lower-case prefix `chars[from until to]`, in list order. Works on
     * the char array directly, so the letters typed for a seed word never become a String.
     */
    fun suggest(chars: CharArray, from: Int, to: Int, limit: Int = 8): List<String> {
        if (from >= to) return emptyList()
        var lo = 0
        var hi = wordlist.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (compare(wordlist[mid], chars, from, to) < 0) lo = mid + 1 else hi = mid
        }
        val n = to - from
        val out = ArrayList<String>(limit)
        var i = lo
        while (i < wordlist.size && out.size < limit) {
            val w = wordlist[i]
            if (w.length < n || (0 until n).any { k -> w[k] != chars[from + k] }) break
            out += w
            i++
        }
        return out
    }

    /** The word spelled by `chars[from until to]` (the list's own String), or null. */
    fun wordOf(chars: CharArray, from: Int, to: Int): String? {
        var lo = 0
        var hi = wordlist.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val c = compare(wordlist[mid], chars, from, to)
            when {
                c == 0 -> return wordlist[mid]
                c < 0 -> lo = mid + 1
                else -> hi = mid - 1
            }
        }
        return null
    }

    /** String order of [word] against the char slice, as String.compareTo would give. */
    private fun compare(word: String, chars: CharArray, from: Int, to: Int): Int {
        val n = to - from
        for (k in 0 until minOf(word.length, n)) {
            if (word[k] != chars[from + k]) return word[k] - chars[from + k]
        }
        return word.length - n
    }

    fun entropyToWords(entropy: ByteArray): List<String> {
        require(entropy.size in validEntropyLengths) { "bad entropy length" }
        val csBits = entropy.size / 4
        val hash = Sha256.digest(entropy)
        val buf = entropy.copyOf(entropy.size + 1)
        buf[entropy.size] = hash[0]
        try {
            val n = (entropy.size * 8 + csBits) / 11
            return List(n) { i -> wordlist[readBits(buf, i * 11, 11)] }
        } finally {
            wipe(buf, hash)
        }
    }

    /** @throws SeedMaskException on a bad count, an unknown word or a checksum failure. */
    fun wordsToEntropy(words: List<String>): ByteArray {
        if (words.size !in validWordCounts) throw SeedMaskException.BadWordCount(words.size)
        val totalBits = words.size * 11
        val csBits = totalBits / 33
        val entLen = (totalBits - csBits) / 8
        val buf = ByteArray((totalBits + 7) / 8)
        try {
            words.forEachIndexed { i, w ->
                writeBits(buf, i * 11, 11, index[w] ?: throw SeedMaskException.UnknownWord(i + 1))
            }
            val entropy = buf.copyOf(entLen)
            val hash = Sha256.digest(entropy)
            val expected = (hash[0].toInt() and 0xFF) ushr (8 - csBits)
            val actual = readBits(buf, entLen * 8, csBits)
            wipe(hash)
            if (expected != actual) {
                wipe(entropy)
                throw SeedMaskException.BadChecksum()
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
    fun validLastWords(first: List<String>, count: Int): List<String> {
        require(count in validWordCounts && first.size == count - 1)
        return wordlist.filter { w ->
            try {
                wipe(wordsToEntropy(first + w))
                true
            } catch (_: SeedMaskException) {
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
