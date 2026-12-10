// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

/**
 * The suggested password: random BIP39 words, 11 bits each. With a fixed salt (FORMAT.md section 8) the
 * password is all that protects a masked phrase, so the app suggests 8 words (88 bits) and only calls a
 * password like that strong.
 */
object Passphrase {
    const val DEFAULT_WORDS = 8
    const val BITS_PER_WORD = 11

    /**
     * At most this much a word for words the user chose: sentences, quotes and lyrics are guessed word by word, from
     * lists, so their letters count for little.
     */
    const val CHOSEN_WORD_BITS = 7

    /**
     * [words] distinct words, none of them in [exclude] (the phrase being masked), separated by single
     * spaces. [randomBelow] must be a secure random generator: it returns an Int in 0 until its argument.
     */
    fun generate(randomBelow: (Int) -> Int, words: Int = DEFAULT_WORDS, exclude: Set<String> = emptySet()): CharArray {
        require(words in 4..24 && exclude.size <= 24)
        val picked = LinkedHashSet<String>()
        while (picked.size < words) {
            val w = Bip39.wordlist[randomBelow(2048)]
            if (w !in exclude) picked += w
        }
        val out = CharArray(picked.sumOf { it.length } + words - 1) { ' ' }
        var at = 0
        for (w in picked) {
            for (k in w.indices) out[at + k] = w[k]
            at += w.length + 1
        }
        return out
    }

    /**
     * A rough upper bound on the strength of a password the user typed, for the warning only. Random BIP39
     * words can't be told from chosen ones, so a password made of them gets [BITS_PER_WORD] only when the app
     * generated it ([generated]); otherwise every distinct character class counts, people being predictable. A word
     * password (its key form: lower case, one space apart) gets at most [CHOSEN_WORD_BITS] a word.
     */
    fun estimateBits(chars: CharArray, length: Int, generated: Boolean): Int {
        if (length == 0) return 0
        var words = 1
        for (i in 0 until length) if (chars[i] == ' ') words++
        if (generated) return words * BITS_PER_WORD
        val chosen = chosenBits(chars, length)
        val wordsOnly = words >= 2 && (0 until length).all { chars[it] == ' ' || chars[it] in 'a'..'z' }
        return if (wordsOnly) minOf(chosen, words * CHOSEN_WORD_BITS) else chosen
    }

    /**
     * As [estimateBits], for a user who says they picked the words with coins or dice (SAFETY-LEVELS.md, Paranoid
     * and up): a password of distinct BIP39 words, in lower case with single spaces, gets [BITS_PER_WORD] a word.
     * Anything else is rated as chosen text.
     */
    fun estimateBitsDiceWords(chars: CharArray, length: Int): Int {
        val words = bip39WordCount(chars, length)
        return if (words > 0) words * BITS_PER_WORD else estimateBits(chars, length, generated = false)
    }

    /** How many words [chars] holds if it's distinct BIP39 words in lower case, one space apart; 0 if it isn't. */
    fun bip39WordCount(chars: CharArray, length: Int): Int {
        if (length == 0) return 0
        val seen = HashSet<Int>()
        var start = 0
        for (i in 0..length) {
            if (i < length && chars[i] != ' ') continue
            if (i == start) return 0 // a leading, trailing or double space
            // wordOf gives the wordlist's own String (no copy of the password's letters), or null.
            val word = Bip39.wordOf(chars, start, i) ?: return 0
            if (!seen.add(Bip39.indexOf(word))) return 0
            start = i + 1
        }
        return seen.size
    }

    /**
     * True if [chars] starts or ends with a space or has two in a row: invisible on paper, and easy to get wrong
     * when it's typed again years later. Masking refuses it.
     */
    fun hasStraySpaces(chars: CharArray, length: Int): Boolean {
        if (length == 0) return false
        if (chars[0] == ' ' || chars[length - 1] == ' ') return true
        for (i in 1 until length) if (chars[i] == ' ' && chars[i - 1] == ' ') return true
        return false
    }

    /** The 1-based positions of the password's words that are also words of [phrase] (the phrase being masked). */
    fun sharedWordPositions(chars: CharArray, length: Int, phrase: Collection<String>): List<Int> {
        if (phrase.isEmpty()) return emptyList()
        val out = ArrayList<Int>()
        tokens(chars, length) { n, from, to ->
            val w = Bip39.wordOf(chars, from, to)
            if (w != null && w in phrase) out += n
        }
        return out
    }

    /**
     * Whether the password looks like one of words from the list (a suggested one, or one made with dice): at least
     * two words of lower-case letters only, at least half of them BIP39 words. Then [nonWordPositions] is worth a
     * hint when unmasking: a word off the list is likely a typo.
     */
    fun isWordPassphrase(chars: CharArray, length: Int): Boolean {
        var words = 0
        var listed = 0
        var letters = true
        tokens(chars, length) { _, from, to ->
            words++
            for (i in from until to) if (chars[i] !in 'a'..'z') letters = false
            if (Bip39.wordOf(chars, from, to) != null) listed++
        }
        return letters && words >= 2 && listed * 2 >= words
    }

    /** The 1-based positions of the password's words that aren't BIP39 words. */
    fun nonWordPositions(chars: CharArray, length: Int): List<Int> {
        val out = ArrayList<Int>()
        tokens(chars, length) { n, from, to -> if (Bip39.wordOf(chars, from, to) == null) out += n }
        return out
    }

    /** The password's words as the wordlist's own Strings (no copy of its letters), or null if one isn't listed. */
    fun listWords(chars: CharArray, length: Int): List<String>? {
        val out = ArrayList<String>()
        tokens(chars, length) { _, from, to -> out += Bip39.wordOf(chars, from, to) ?: return null }
        return out
    }

    /**
     * FORMAT.md section 2: a password of two or more words made only of the letters a–z and A–Z, separated by spaces
     * (any number of them, at either end too). The key reads it in lower case with single spaces, so capitals and
     * spacing can't lock anyone out of it. Anything else (a digit, a symbol, an accent, one word) is read as typed.
     */
    fun isWordPassword(chars: CharArray, length: Int): Boolean {
        var words = 0
        for (i in 0 until length) {
            val c = chars[i]
            if (c != ' ' && c !in 'a'..'z' && c !in 'A'..'Z') return false
            if (c != ' ' && (i == 0 || chars[i - 1] == ' ')) words++
        }
        return words >= 2
    }

    /** A word password ([isWordPassword]) as the key reads it, in a new array the caller zeroes; null if it isn't one. */
    fun wordForm(chars: CharArray, length: Int): CharArray? {
        if (!isWordPassword(chars, length)) return null
        val out = CharArray(length)
        var n = 0
        tokens(chars, length) { _, from, to ->
            if (n > 0) out[n++] = ' '
            for (i in from until to) out[n++] = chars[i].lowercaseChar()
        }
        val form = out.copyOf(n)
        out.fill('\u0000')
        return form
    }

    /**
     * P as the key reads it (FORMAT.md section 2), from UTF-8(NFKD(password)): the word form of a word password, in a
     * new array the caller zeroes; [p] itself if it isn't one. On bytes, as [Seedcoy.deriveKey] gets the password.
     */
    fun keyForm(p: ByteArray): ByteArray {
        val chars = CharArray(p.size)
        try {
            for (i in p.indices) {
                val b = p[i].toInt() and 0xFF
                if (b >= 0x80) return p // not ASCII: not a word password
                chars[i] = b.toChar()
            }
            val form = wordForm(chars, chars.size) ?: return p
            try {
                return ByteArray(form.size) { form[it].code.toByte() }
            } finally {
                form.fill('\u0000')
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    /** Calls [each] with the number (from 1), start and end of every run of non-spaces; no Strings made. */
    private inline fun tokens(chars: CharArray, length: Int, each: (Int, Int, Int) -> Unit) {
        var n = 0
        var i = 0
        while (i < length) {
            while (i < length && chars[i] == ' ') i++
            if (i == length) break
            val from = i
            while (i < length && chars[i] != ' ') i++
            each(++n, from, i)
        }
    }

    private fun chosenBits(chars: CharArray, length: Int): Int {
        if (length == 0) return 0
        var lower = false; var upper = false; var digit = false; var other = false
        val distinct = HashSet<Char>()
        for (i in 0 until length) {
            val c = chars[i]
            distinct += c
            when {
                c in 'a'..'z' -> lower = true
                c in 'A'..'Z' -> upper = true
                c in '0'..'9' -> digit = true
                else -> other = true
            }
        }
        val alphabet = (if (lower) 26 else 0) + (if (upper) 26 else 0) + (if (digit) 10 else 0) + (if (other) 33 else 0)
        // About 2 bits a character for chosen text (words, names, dates), never more than the alphabet allows.
        val perChar = minOf(2.0, log2(alphabet.toDouble()))
        return (minOf(length, distinct.size * 2) * perChar).toInt()
    }

    private fun log2(x: Double): Double = kotlin.math.ln(x) / kotlin.math.ln(2.0)
}
