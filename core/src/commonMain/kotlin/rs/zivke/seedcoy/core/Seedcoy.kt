// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy.core

/**
 * What a version of the format fixes (FORMAT.md section 6): its labels and Argon2id's memory. There is one, v2: v1
 * was the beta builds' and is withdrawn, and its labels are never reused. A v3 would be another entry here.
 */
enum class FormatVersion(val label: String, val memoryKib: Int) {
    V2("v2", 262144);

    internal val salt = "seedcoy-$label-salt".encodeToByteArray()
    internal val roundLabel = "seedcoy-$label-round".encodeToByteArray()
    internal val checkLabel = "seedcoy-$label-check".encodeToByteArray()
}

/**
 * Seedcoy (FORMAT.md): a BIP39 phrase ⇄ another BIP39 phrase of the same length and list, keyed by a password.
 *
 * The password comes in as [ByteArray] P = UTF-8(NFKD(password)): normalising is the platform's job
 * (java.text.Normalizer, NSString), and the core stays plain common Kotlin.
 */
object Seedcoy {
    /** What masking writes. */
    val CURRENT = FormatVersion.V2
    val FORMAT: String get() = CURRENT.label
    const val ARGON2_ITERATIONS = 3
    const val ARGON2_LANES = 1
    const val KEY_LENGTH = 32
    const val ROUNDS = 4

    /** The check code's characters: Crockford's base 32, without I, L, O and U, which read as other characters. */
    const val CHECK_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    const val CHECK_LENGTH = 4

    /**
     * K = Argon2id(P, "seedcoy-v2-salt", t = 3, m = 256 MiB, p = 1), 32 bytes. Slow on purpose: a few seconds.
     * [password] is UTF-8(NFKD(password)); a word password is read in lower case with single spaces first
     * ([Passphrase.keyForm], FORMAT.md section 2).
     */
    fun deriveKey(
        password: ByteArray,
        format: FormatVersion = CURRENT,
        onProgress: ((Float) -> Unit)? = null,
    ): ByteArray {
        if (password.isEmpty()) throw SeedcoyException.EmptyPassword()
        val p = Passphrase.keyForm(password)
        try {
            return Argon2id.hash(
                p, format.salt, ARGON2_ITERATIONS, format.memoryKib, ARGON2_LANES, KEY_LENGTH, onProgress = onProgress,
            )
        } finally {
            if (p !== password) wipe(p)
        }
    }

    /**
     * Known answer (rows "selftest" of argon2-vectors.tsv and feistel-v2-vectors.tsv; seedcoy.py's self-test too):
     * before the first mask of a run, the app checks that this device's Argon2id, Feistel network and check code give
     * exactly these, and refuses to mask if they don't. Argon2id at a quarter of v2's memory: the same code, a
     * quarter of the wait; the tests cover v2's own numbers.
     */
    private const val SELFTEST_PASSWORD = "seedcoy selftest"
    private const val SELFTEST_MEMORY_KIB = 65536
    private const val SELFTEST_WORDS =
        "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
    private const val SELFTEST_MASKED =
        "hood east gym pioneer zero leader cool benefit diary primary promote mushroom"
    private const val SELFTEST_CHECK = "WVE1"

    /**
     * The NFKD known answer (row "keyboard" of nfkd-vectors.tsv; seedcoy.py's NFKD_CHECK_SHA256): SHA-256 of
     * UTF-8(NFKD(...)) of every non-ASCII character the keyboard types, in code point order ([NFKD_CHECK_TEXT]).
     */
    const val NFKD_CHECK_SHA256 = "a640a28bb0ecb1110d09da1d0e5e6e71074aeaabc2c33ff73f6245cf1d76319b"

    /** The characters [nfkdSelfTest] normalises: [KeyboardLayout.typeable]'s non-ASCII ones, in code point order. */
    val NFKD_CHECK_TEXT: String get() = KeyboardLayout.typeable.filter { it.code >= 0x80 }.sorted().joinToString("")

    /**
     * True if [nfkdUtf8] (the platform's NFKD, which makes P of FORMAT.md section 2) gives the known answer for every
     * non-ASCII character the keyboard types. Nothing else on the device checks it: a phone whose NFKD differed would
     * mask and unmask fine on itself, and fail only later in seedcoy.py or on another phone.
     */
    fun nfkdSelfTest(nfkdUtf8: (CharArray, Int) -> ByteArray): Boolean {
        val chars = NFKD_CHECK_TEXT.toCharArray()
        val digest = Sha256.digest(nfkdUtf8(chars, chars.size))
        return digest.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') } == NFKD_CHECK_SHA256
    }

    /** True if masking the known phrase gives the known answer and code, and unmasking gives it back. One Argon2id. */
    fun selfTest(onProgress: ((Float) -> Unit)? = null): Boolean {
        val format = CURRENT
        val key = Argon2id.hash(
            SELFTEST_PASSWORD.encodeToByteArray(), format.salt, ARGON2_ITERATIONS, SELFTEST_MEMORY_KIB, ARGON2_LANES,
            KEY_LENGTH, onProgress = onProgress,
        )
        try {
            val words = SELFTEST_WORDS.split(" ")
            val masked = mask(words, key, format)
            return masked.joinToString(" ") == SELFTEST_MASKED && unmask(masked, key, format) == words &&
                checkCode(masked, key, format) == SELFTEST_CHECK
        } finally {
            wipe(key)
        }
    }

    /** M = Feistel(K, E), section 3. */
    fun maskEntropy(entropy: ByteArray, key: ByteArray, format: FormatVersion = CURRENT): ByteArray {
        checkLengths(entropy, key)
        val n = entropy.size
        val h = n / 2
        var left = entropy.copyOfRange(0, h)
        var right = entropy.copyOfRange(h, n)
        for (i in 0 until ROUNDS) {
            val f = round(format, key, n, i, right)
            for (k in 0 until h) left[k] = (left[k].toInt() xor f[k].toInt()).toByte()
            wipe(f)
            val t = left; left = right; right = t
        }
        return join(left, right)
    }

    /** E = Feistel⁻¹(K, M), section 4. */
    fun unmaskEntropy(masked: ByteArray, key: ByteArray, format: FormatVersion = CURRENT): ByteArray {
        checkLengths(masked, key)
        val n = masked.size
        val h = n / 2
        var left = masked.copyOfRange(0, h)
        var right = masked.copyOfRange(h, n)
        for (i in ROUNDS - 1 downTo 0) {
            val f = round(format, key, n, i, left)
            for (k in 0 until h) right[k] = (right[k].toInt() xor f[k].toInt()).toByte()
            wipe(f)
            val t = left; left = right; right = t
        }
        return join(left, right)
    }

    /** Words in, words out, in the same [list]. Throws [SeedcoyException] for a phrase that isn't valid BIP39. */
    fun mask(
        words: List<String>,
        key: ByteArray,
        format: FormatVersion = CURRENT,
        list: WordList = WordList.English,
    ): List<String> = transform(words, list) { maskEntropy(it, key, format) }

    fun unmask(
        words: List<String>,
        key: ByteArray,
        format: FormatVersion = CURRENT,
        list: WordList = WordList.English,
    ): List<String> = transform(words, list) { unmaskEntropy(it, key, format) }

    private fun transform(words: List<String>, list: WordList, f: (ByteArray) -> ByteArray): List<String> {
        val e = Bip39.wordsToEntropy(words, list)
        val m = f(e)
        try {
            return Bip39.entropyToWords(m, list)
        } finally {
            wipe(e, m)
        }
    }

    /**
     * C, section 5: the first 20 bits of HMAC-SHA256(K, "seedcoy-v2-check" ‖ n ‖ M), as 4 characters of
     * [CHECK_ALPHABET]. Of the masked entropy M, so unmasking checks it before the Feistel network.
     */
    fun checkCode(masked: ByteArray, key: ByteArray, format: FormatVersion = CURRENT): String {
        checkLengths(masked, key)
        val mac = Sha256.hmac(key, format.checkLabel, byteArrayOf(masked.size.toByte()), masked)
        val v = ((mac[0].toInt() and 0xFF) shl 12) or ((mac[1].toInt() and 0xFF) shl 4) or ((mac[2].toInt() and 0xFF) ushr 4)
        wipe(mac)
        return CharArray(CHECK_LENGTH) { i -> CHECK_ALPHABET[(v ushr (5 * (CHECK_LENGTH - 1 - i))) and 31] }.concatToString()
    }

    /** [checkCode] of masked words. */
    fun checkCode(
        maskedWords: List<String>,
        key: ByteArray,
        format: FormatVersion = CURRENT,
        list: WordList = WordList.English,
    ): String {
        val m = Bip39.wordsToEntropy(maskedWords, list)
        try {
            return checkCode(m, key, format)
        } finally {
            wipe(m)
        }
    }

    /**
     * A check code as typed, `chars[0 until length]`: any case, spaces and dashes ignored, O read as 0, I and L
     * as 1 (Crockford's rules). Null if that isn't 4 characters of [CHECK_ALPHABET].
     */
    fun readCheckCode(chars: CharArray, length: Int): String? {
        val out = StringBuilder(CHECK_LENGTH)
        for (k in 0 until length) {
            val c = when (val u = chars[k].uppercaseChar()) {
                ' ', '-' -> continue
                'O' -> '0'
                'I', 'L' -> '1'
                else -> u
            }
            if (c !in CHECK_ALPHABET || out.length == CHECK_LENGTH) return null
            out.append(c)
        }
        return out.toString().takeIf { it.length == CHECK_LENGTH }
    }

    /** F(i, X): the first n/2 bytes of HMAC-SHA256(K, "seedcoy-<version>-round" ‖ n ‖ i ‖ X). */
    private fun round(format: FormatVersion, key: ByteArray, n: Int, i: Int, x: ByteArray): ByteArray {
        val mac = Sha256.hmac(key, format.roundLabel, byteArrayOf(n.toByte(), i.toByte()), x)
        val out = mac.copyOf(n / 2)
        wipe(mac)
        return out
    }

    private fun join(left: ByteArray, right: ByteArray): ByteArray {
        val out = left + right
        wipe(left, right)
        return out
    }

    private fun checkLengths(entropy: ByteArray, key: ByteArray) {
        require(entropy.size in Bip39.validEntropyLengths && key.size == KEY_LENGTH) { "bad entropy or key length" }
    }
}
