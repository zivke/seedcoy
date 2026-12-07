// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask.core

/**
 * SeedMask v1 (FORMAT.md): a BIP39 phrase ⇄ another BIP39 phrase of the same length, keyed by a password.
 *
 * The password comes in as [ByteArray] P = UTF-8(NFKD(password)): normalising is the platform's job
 * (java.text.Normalizer, NSString), and the core stays plain common Kotlin.
 */
object SeedMask {
    const val FORMAT = "v1"
    const val ARGON2_ITERATIONS = 3
    const val ARGON2_MEMORY_KIB = 65536
    const val ARGON2_LANES = 1
    const val KEY_LENGTH = 32
    const val ROUNDS = 4

    private val SALT = "seedmask-v1-salt".encodeToByteArray()
    private val ROUND_LABEL = "seedmask-v1-round".encodeToByteArray()

    /** K = Argon2id(P, "seedmask-v1-salt", t = 3, m = 64 MiB, p = 1), 32 bytes. Slow on purpose: about a second. */
    fun deriveKey(password: ByteArray, onProgress: ((Float) -> Unit)? = null): ByteArray {
        if (password.isEmpty()) throw SeedMaskException.EmptyPassword()
        return Argon2id.hash(
            password, SALT, ARGON2_ITERATIONS, ARGON2_MEMORY_KIB, ARGON2_LANES, KEY_LENGTH, onProgress = onProgress,
        )
    }

    /**
     * Known answer (seedmask-v1-vectors.tsv, row "selftest"): before the first mask of a run, the app checks that
     * this device's Argon2id and Feistel give exactly these words, and refuses to mask if they don't.
     */
    private const val SELFTEST_PASSWORD = "seedmask selftest"
    private const val SELFTEST_WORDS =
        "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
    private const val SELFTEST_MASKED =
        "foam cattle script member arrest olympic shift profit melody promote find sort"

    /** True if masking the known phrase gives the known answer, and unmasking gives the phrase back. One Argon2id. */
    fun selfTest(onProgress: ((Float) -> Unit)? = null): Boolean {
        val key = deriveKey(SELFTEST_PASSWORD.encodeToByteArray(), onProgress)
        try {
            val words = SELFTEST_WORDS.split(" ")
            val masked = mask(words, key)
            return masked.joinToString(" ") == SELFTEST_MASKED && unmask(masked, key) == words
        } finally {
            wipe(key)
        }
    }

    /** M = Feistel(K, E), section 3. */
    fun maskEntropy(entropy: ByteArray, key: ByteArray): ByteArray {
        checkLengths(entropy, key)
        val n = entropy.size
        val h = n / 2
        var left = entropy.copyOfRange(0, h)
        var right = entropy.copyOfRange(h, n)
        for (i in 0 until ROUNDS) {
            val f = round(key, n, i, right)
            for (k in 0 until h) left[k] = (left[k].toInt() xor f[k].toInt()).toByte()
            wipe(f)
            val t = left; left = right; right = t
        }
        return join(left, right)
    }

    /** E = Feistel⁻¹(K, M), section 4. */
    fun unmaskEntropy(masked: ByteArray, key: ByteArray): ByteArray {
        checkLengths(masked, key)
        val n = masked.size
        val h = n / 2
        var left = masked.copyOfRange(0, h)
        var right = masked.copyOfRange(h, n)
        for (i in ROUNDS - 1 downTo 0) {
            val f = round(key, n, i, left)
            for (k in 0 until h) right[k] = (right[k].toInt() xor f[k].toInt()).toByte()
            wipe(f)
            val t = left; left = right; right = t
        }
        return join(left, right)
    }

    /** Words in, words out. Throws [SeedMaskException] for a phrase that isn't valid BIP39. */
    fun mask(words: List<String>, key: ByteArray): List<String> = transform(words, key, ::maskEntropy)

    fun unmask(words: List<String>, key: ByteArray): List<String> = transform(words, key, ::unmaskEntropy)

    private fun transform(words: List<String>, key: ByteArray, f: (ByteArray, ByteArray) -> ByteArray): List<String> {
        val e = Bip39.wordsToEntropy(words)
        val m = f(e, key)
        try {
            return Bip39.entropyToWords(m)
        } finally {
            wipe(e, m)
        }
    }

    /** F(i, X): the first n/2 bytes of HMAC-SHA256(K, "seedmask-v1-round" ‖ n ‖ i ‖ X). */
    private fun round(key: ByteArray, n: Int, i: Int, x: ByteArray): ByteArray {
        val mac = Sha256.hmac(key, ROUND_LABEL, byteArrayOf(n.toByte(), i.toByte()), x)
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
