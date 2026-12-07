// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rs.zivke.seedmask.core.Bip39
import rs.zivke.seedmask.core.KeyboardLayout
import rs.zivke.seedmask.core.Passphrase
import rs.zivke.seedmask.core.SecretChars
import rs.zivke.seedmask.core.SeedMask
import rs.zivke.seedmask.core.SeedMaskException
import rs.zivke.seedmask.core.wipe

/**
 * What the platform entry points hold: Android's activity and iOS's ContentView create one, show [App]
 * with it, and call [wipe] when the app leaves the screen and [back] for the system's Back.
 */
class AppController {
    internal val state = AppState()

    /** The system's Back: true if the app handled it, false if it's at the start page (leave the app). */
    fun back(): Boolean = state.back()

    /** Drops every phrase and password and returns to the start page. */
    fun wipe() = state.wipe()
}

enum class Screen { Home, Mask, Unmask, About }

enum class Step { Phrase, Password, Working, Result, Check }

/** All of the UI's state. Secrets live in char arrays and lists that [wipe] clears, never in saved state. */
internal class AppState {
    var screen by mutableStateOf(Screen.Home)
    var step by mutableStateOf(Step.Phrase)
    val phrase = PhraseInput()
    val password = PasswordInput()
    /** The user's written copy of the result, typed back in to compare. */
    val check = PhraseInput()
    var result by mutableStateOf<List<String>>(emptyList())
        private set
    var resultHidden by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
        private set
    var progressLabel by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
    /** The password is weak and the user is being asked whether to use it anyway. */
    var askWeak by mutableStateOf(false)

    private var job: Job? = null
    private var selfTested = false

    val masking: Boolean get() = screen == Screen.Mask

    fun open(target: Screen) {
        wipe()
        screen = target
    }

    fun back(): Boolean {
        when {
            screen == Screen.Home -> return false
            screen == Screen.About -> screen = Screen.Home
            step == Step.Check -> {
                check.clear()
                step = Step.Result
            }
            step == Step.Working -> {
                job?.cancel()
                step = Step.Password
            }
            step == Step.Password -> {
                password.clear()
                error = null
                askWeak = false
                step = Step.Phrase
            }
            else -> wipe() // the phrase step, or leaving a result
        }
        return true
    }

    fun wipe() {
        job?.cancel()
        job = null
        phrase.clear()
        password.clear()
        check.clear()
        result = emptyList()
        resultHidden = false
        progress = 0f
        error = null
        askWeak = false
        screen = Screen.Home
        step = Step.Phrase
    }

    fun toPassword() {
        if (phrase.error() == null && phrase.complete) {
            password.clear()
            password.confirming = masking
            step = Step.Password
        }
    }

    /** The Mask or Unmask button. Masking checks the confirmation and the strength first. */
    fun submit(scope: CoroutineScope, weakConfirmed: Boolean = false) {
        error = null
        if (password.main.isEmpty()) {
            error = "Type a password first."
            return
        }
        if (masking) {
            if (!password.matches()) {
                error = "The two passwords differ."
                return
            }
            if (!weakConfirmed && password.bits() < MIN_BITS) {
                askWeak = true
                return
            }
        }
        askWeak = false
        run(scope)
    }

    private fun run(scope: CoroutineScope) {
        val words = phrase.words.toList()
        val pw = password.main.copy()
        val masking = masking
        val testFirst = !selfTested
        step = Step.Working
        progress = 0f
        job = scope.launch {
            try {
                val out = withContext(Dispatchers.Default) {
                    Engine.run(words, pw, masking, testFirst) { p, label ->
                        progress = p
                        progressLabel = label
                    }
                }
                selfTested = true
                password.clear()
                result = out
                resultHidden = false
                step = Step.Result
            } catch (e: CancellationException) {
                throw e
            } catch (e: SelfTestFailed) {
                error = e.message
                step = Step.Password
            } catch (e: SeedMaskException) {
                error = e.message
                step = Step.Password
            } catch (e: IllegalStateException) {
                // Engine's round-trip check: never expected, and nothing is shown if it happens.
                error = "Self-check failed: the result didn't turn back into the phrase. Nothing is shown; " +
                    "don't use SeedMask on this device."
                step = Step.Password
            } catch (e: Throwable) {
                // Most likely out of memory: Argon2id needs 64 MiB at once.
                error = "Couldn't finish (${e::class.simpleName}). Close other apps to free memory and try again."
                step = Step.Password
            } finally {
                pw.fill('\u0000')
            }
        }
    }

    fun startCheck() {
        check.clear()
        check.chooseCount(result.size)
        step = Step.Check
    }

    /** Positions (1-based) where the typed copy differs from the result. */
    fun checkMismatches(): List<Int> =
        result.indices.filter { i -> check.words.getOrNull(i) != result[i] }.map { it + 1 }

    companion object {
        /** Below this estimate, masking asks before going on (8 random words are 88). */
        const val MIN_BITS = 60
    }
}

internal class SelfTestFailed : Exception(
    "This device computed a wrong answer for SeedMask's known test. Nothing was masked: don't use SeedMask on it.",
)

/** The slow part, off the main thread. */
internal object Engine {
    fun run(
        words: List<String>,
        password: CharArray,
        masking: Boolean,
        selfTest: Boolean,
        progress: (Float, String) -> Unit,
    ): List<String> {
        var base = 0f
        if (selfTest) {
            progress(0f, "Checking this device against a known answer…")
            if (!SeedMask.selfTest { progress(it / 2, "Checking this device against a known answer…") }) {
                throw SelfTestFailed()
            }
            base = 0.5f
        }
        val p = nfkdUtf8(password, password.size)
        val key = try {
            SeedMask.deriveKey(p) { progress(base + it * (1 - base), "Deriving the key from the password…") }
        } finally {
            wipe(p)
        }
        try {
            val out = if (masking) SeedMask.mask(words, key) else SeedMask.unmask(words, key)
            // Never expected to fail: a masked phrase that doesn't unmask must not be shown.
            if (masking) check(SeedMask.unmask(out, key) == words) { "round trip failed" }
            return out
        } finally {
            wipe(key)
        }
    }
}

/**
 * A seed phrase being typed: the finished words (the wordlist's own String objects, no copies) and the letters
 * of the word at [cursor], in a char array that's zeroed as soon as the word is done.
 */
internal class PhraseInput {
    var count by mutableIntStateOf(24)
        private set
    val words = mutableStateListOf<String>()
    private val typed = CharArray(MAX_WORD)
    var typedLength by mutableIntStateOf(0)
        private set
    /** The position being typed: words.size to add a word, lower to retype one. */
    var cursor by mutableIntStateOf(0)
        private set
    var hidden by mutableStateOf(false)

    private var lastWordKey: List<String>? = null
    private var lastWordChoices: List<String> = emptyList()

    /** All words in, and none being retyped. */
    val complete: Boolean get() = words.size == count && cursor >= count

    fun chooseCount(n: Int) {
        require(n in Bip39.validWordCounts)
        count = n
        while (words.size > n) words.removeAt(words.lastIndex)
        cursor = words.size
        clearTyped()
    }

    fun typedText(): String = typed.concatToString(0, typedLength)

    fun type(c: Char) {
        if (typedLength >= MAX_WORD || (cursor >= count)) return
        typed[typedLength++] = c
        val s = suggestions()
        if (s.size == 1 && (s[0].length == typedLength || typedLength >= 4)) accept(s[0])
    }

    fun backspace(): Boolean {
        when {
            typedLength > 0 -> typed[--typedLength] = '\u0000'
            cursor < words.size -> cursor = words.size
            words.isNotEmpty() -> {
                words.removeAt(words.lastIndex)
                cursor = words.size
            }
            else -> return false
        }
        return true
    }

    /** The word list's suggestions for the letters typed. The last word only offers checksum-valid words. */
    fun suggestions(): List<String> {
        val last = cursor == count - 1 && words.size >= count - 1
        if (!last) return Bip39.suggest(typed, 0, typedLength)
        val choices = lastWordChoices()
        if (typedLength == 0) return if (choices.size <= 8) choices else emptyList()
        return choices.filter { w -> w.length >= typedLength && (0 until typedLength).all { w[it] == typed[it] } }.take(8)
    }

    private fun lastWordChoices(): List<String> {
        val first = words.take(count - 1)
        if (first != lastWordKey) {
            lastWordKey = first
            lastWordChoices = Bip39.validLastWords(first, count)
        }
        return lastWordChoices
    }

    fun accept(word: String) {
        if (cursor < words.size) words[cursor] = word else if (words.size < count) words.add(word)
        cursor = words.size
        clearTyped()
    }

    fun select(position: Int) {
        if (position <= words.size && position < count) {
            cursor = position
            clearTyped()
        }
    }

    /** Null if the phrase is fine or not finished; otherwise why not, never naming a word. */
    fun error(): String? {
        if (words.size != count) return null
        return try {
            wipe(Bip39.wordsToEntropy(words))
            null
        } catch (e: SeedMaskException) {
            e.message
        }
    }

    private fun clearTyped() {
        typed.fill('\u0000')
        typedLength = 0
    }

    fun clear() {
        words.clear()
        clearTyped()
        cursor = 0
        hidden = false
        lastWordKey = null
        lastWordChoices = emptyList()
    }

    companion object {
        const val MAX_WORD = 8 // the longest BIP39 English word
    }
}

internal enum class PwField { Main, Confirm }

/** The password, and in masking its confirmation, in fixed char arrays edited in place. */
internal class PasswordInput {
    val main = SecretChars(KeyboardLayout.MAX_LENGTH)
    val confirm = SecretChars(KeyboardLayout.MAX_LENGTH)
    /** Bumped on every edit, so the fields redraw (the arrays themselves aren't observable). */
    var version by mutableIntStateOf(0)
        private set
    var active by mutableStateOf(PwField.Main)
    var confirming by mutableStateOf(false)
    /** The password in [main] is the app's suggestion, unchanged. */
    var generated by mutableStateOf(false)
        private set

    fun field(f: PwField): SecretChars = if (f == PwField.Main) main else confirm

    fun type(c: Char) {
        if (field(active).type(c)) edited()
    }

    fun backspace(): Boolean {
        val f = field(active)
        if (f.isEmpty()) return false
        f.removeLast()
        edited()
        return true
    }

    fun complete(word: String) {
        if (field(active).completeWord(word)) edited()
    }

    private fun edited() {
        if (active == PwField.Main) generated = false
        version++
    }

    /** BIP39 words for the token being typed, lower case only (a suggested password is all BIP39 words). */
    fun suggestions(): List<String> = field(active).use { chars, length ->
        var start = length
        while (start > 0 && chars[start - 1] != ' ') start--
        if (start == length || (start until length).any { chars[it] !in 'a'..'z' }) emptyList()
        else Bip39.suggest(chars, start, length, 6)
    }

    fun generate(exclude: Set<String>) {
        val g = Passphrase.generate(::secureRandomBelow, exclude = exclude)
        main.set(g)
        g.fill('\u0000')
        confirm.clear()
        generated = true
        active = PwField.Confirm
        version++
    }

    fun matches(): Boolean = main.contentEquals(confirm)

    fun bits(): Int = main.use { chars, length -> Passphrase.estimateBits(chars, length, generated) }

    fun clear() {
        main.clear()
        confirm.clear()
        generated = false
        active = PwField.Main
        version++
    }
}
