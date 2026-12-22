// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rs.zivke.seedcoy.core.Bip39
import rs.zivke.seedcoy.core.KeyboardLayout
import rs.zivke.seedcoy.core.Passphrase
import rs.zivke.seedcoy.core.SecretChars
import rs.zivke.seedcoy.core.Seedcoy
import rs.zivke.seedcoy.core.SeedcoyException
import rs.zivke.seedcoy.core.WordList
import rs.zivke.seedcoy.core.wipe

/**
 * What the platform entry points hold: Android's activity and iOS's ContentView create one, show [App]
 * with it, call [wipe] when the app leaves the screen and [back] for the system's Back, and keep [device] up to date.
 */
class AppController {
    internal val state = AppState()

    /** What the platform reports about the phone (overlays, accessibility, debugging, radios); the banners show it. */
    val device: DeviceState get() = state.device

    /**
     * Android only: **✕** ends Seedcoy (wipe, take it out of Recents, end the process, so the copies a wipe can't
     * reach go with it). Null on iOS, where an app doesn't quit itself.
     */
    var close: (() -> Unit)?
        get() = state.close
        set(value) { state.close = value }

    /** Android only: opens a Settings screen from a banner. Leaving the app clears what was entered. */
    var openSettings: ((SettingsPage) -> Unit)?
        get() = state.openSettings
        set(value) { state.openSettings = value }

    /**
     * The system's Back: true if the app handled it (went back, asked first, or closed the question being asked),
     * false if it's at the start page (leave the app).
     */
    fun back(): Boolean = state.back()

    /** Drops every phrase and password and returns to the start page. */
    fun wipe() = state.wipe()

    /** The app's version (versionName, CFBundleShortVersionString), for About; set by the platform. */
    var version: String?
        get() = state.version
        set(value) { state.version = value }

    /** Someone is there (a touch, or a screen reader's touch exploration): restarts the idle timeout. */
    fun touched() = state.touched()
}

enum class Screen { Home, Mask, Unmask, About, Licenses }

enum class Step { Phrase, Review, Password, Working, Result, Check }

/**
 * A question before leaving a screen or the app loses something (from SeedTag's confirmation dialogs). Drawn in the
 * app's own window ([Confirmation]), never as a dialog: on Android a dialog is a window of its own.
 */
internal sealed interface Confirm {
    /** Back from [step] would clear what was typed or shown there. */
    data class Back(val step: Step) : Confirm

    /** **✕**: clear everything and end Seedcoy. */
    data object Close : Confirm

    /** A banner's Settings link, while something would be cleared by leaving. */
    data class Settings(val page: SettingsPage) : Confirm

    /** A link to a web page: it leaves Seedcoy, and needs the internet. */
    data class Link(val url: String) : Confirm

    /** *Generate a different one*, or *Suggest a strong password* over a typed one: replaces the password. */
    data object NewPassword : Confirm

    /** *Type my own password instead*: drops the suggested one. */
    data object OwnPassword : Confirm

    /** *Try another password* after unmasking: clears the result, keeps the masked words. */
    data object RetryPassword : Confirm

    /** Mask with a password the user typed (always asked, as in SeedTag: Seedcoy can't tell how it was made). */
    data object UsePassword : Confirm

    /** Another word list, while words are typed: they're cleared, since a word of one list isn't one of another. */
    data class ChangeList(val list: WordList) : Confirm

    /** A smaller word count than the words already typed: those after it are cleared. */
    data class ChangeCount(val count: Int) : Confirm

    /**
     * What's behind the question is hidden (blurred, or covered where blur doesn't work), as in SeedTag: words or a
     * password may be on screen while nobody is looking at it. Not behind *Close Seedcoy?*, which says to write down
     * what's on screen first.
     */
    val hidesScreen: Boolean get() = this !is Close
}

/** All of the UI's state. Secrets live in char arrays and lists that [wipe] clears, never in saved state. */
internal class AppState {
    val device = DeviceState()
    /** [AppController.close] and [AppController.openSettings]: set by the platform before the UI is shown. */
    var close: (() -> Unit)? = null
    var openSettings: ((SettingsPage) -> Unit)? = null
    var version: String? = null
    /** *Show technical details* (About): off each time Seedcoy opens, never stored; [wipe] leaves it. */
    var technical by mutableStateOf(false)
    val closeAvailable: Boolean get() = close != null
    var screen by mutableStateOf(Screen.Home)
    var step by mutableStateOf(Step.Phrase)
    val phrase = PhraseInput()
    val password = PasswordInput()
    /** The user's written copy of the result, typed back in to compare. */
    val check = PhraseInput()
    var result by mutableStateOf<List<String>>(emptyList())
        private set
    var resultHidden by mutableStateOf(false)
    /**
     * The check code: masking, the result's (to write on the password's copies); unmasking, the one typed, once it
     * matched (null: none was typed, so nothing was checked).
     */
    var resultCode by mutableStateOf<String?>(null)
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var progressLabel by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)

    /** The question being asked before leaving a screen or the app, if any. */
    var confirm by mutableStateOf<Confirm?>(null)

    /** Touches so far; [IdleWatch] restarts the idle timeout whenever it changes. */
    var touches by mutableIntStateOf(0)
        private set
    /** Nothing was touched for [IDLE_WARN_MS] while secrets are in memory: *Still there?* covers the screen. */
    var idleWarning by mutableStateOf(false)
        private set
    /** Said on the start page after the idle timeout cleared everything; gone with the next task. */
    var idleCleared by mutableStateOf(false)
        private set
    /** After how many minutes that was. */
    var idleClearedMinutes = 0L
        private set

    /** The safety advice level; [adviceOff] is the picker's *Off* (no advice). Not a secret: kept until Seedcoy closes, never stored. */
    var safetyLevel by mutableStateOf(SafetyLevel.DEFAULT)
    var adviceOff by mutableStateOf(false)
    val adviceLevel: SafetyLevel? get() = if (adviceOff) null else safetyLevel

    /** The running mask or unmask, if any. */
    var job: Job? = null
        private set

    /**
     * Every job [run] started that isn't finished, even after Back or a wipe dropped [job]: a cancelled Argon2id still
     * holds its 256 MiB until it reaches its next progress report, so the next run waits for all of them instead of
     * needing twice the memory.
     */
    private var unfinished: List<Job> = emptyList()
    private var selfTested = false

    val masking: Boolean get() = screen == Screen.Mask

    /** From Paranoid on, the user makes the password with coins or dice: BIP39 words are rated as random. */
    val diceWords: Boolean get() = adviceLevel?.has(SafetyStep.OwnPassword) == true

    /** The password step starts with a suggestion: Careful only (Basic and Off type their own, Paranoid on bring dice words). */
    val suggestsPassword: Boolean get() = adviceLevel?.has(SafetyStep.SuggestedPassword) == true

    private val inFlow: Boolean get() = screen == Screen.Mask || screen == Screen.Unmask

    /**
     * Words, a password or a result are in memory (or being worked out). While they are, the screen is kept on and
     * the app's own idle timeout runs instead. Reads [PasswordInput.version], so Compose sees password edits.
     */
    val holdsSecrets: Boolean
        get() {
            @Suppress("UNUSED_VARIABLE")
            val v = password.version
            return phrase.holdsAny || check.holdsAny || result.isNotEmpty() || step == Step.Working ||
                !password.main.isEmpty() || !password.confirm.isEmpty() || !password.code.isEmpty()
        }

    /** Words are typed or shown: the phrase, the result, or the copy being checked. */
    val wordsOnScreen: Boolean get() = inFlow && step in setOf(Step.Phrase, Step.Review, Step.Result, Step.Check)

    /** Words or a password are typed or shown here: where the offline and accessibility notices matter. */
    val secretsOnScreen: Boolean get() = wordsOnScreen || (inFlow && step == Step.Password)

    fun open(target: Screen) {
        // A phone with too little memory for Argon2id can't mask or unmask at all: the start page says so.
        if ((target == Screen.Mask || target == Screen.Unmask) && device.tooLittleMemory) return
        wipe()
        idleCleared = false
        screen = target
    }

    fun touched() {
        touches++
        idleWarning = false
    }

    fun idleWarn() {
        if (holdsSecrets) idleWarning = true
    }

    /**
     * How long without a touch before *Still there?*. Longer on the masked result, which is there to be copied by hand:
     * without the password it gives nothing. Every screen with the real phrase or the password keeps the short one.
     */
    val idleWarnMs: Long get() = if (masking && step == Step.Result) RESULT_WARN_MS else IDLE_WARN_MS

    /** Without a touch for this many minutes, everything is cleared (*Still there?* included). */
    val idleMinutes: Long get() = (idleWarnMs + IDLE_GRACE_MS) / 60_000

    /** The idle timeout ran out: everything is cleared, and the start page says why. */
    fun idleTimeout() {
        if (!holdsSecrets) return
        idleClearedMinutes = idleMinutes
        wipe()
        idleCleared = true
    }

    /** Back would clear something: the words, the password, the result or the copy being checked. */
    val backLoses: Boolean
        get() = inFlow && when (step) {
            Step.Phrase -> phrase.holdsAny
            Step.Review -> false // back to the words, which are kept
            // A suggested password counts as soon as it's shown: it may be written down already.
            Step.Password -> !password.main.isEmpty() || !password.confirm.isEmpty() || !password.code.isEmpty()
            Step.Result -> result.isNotEmpty()
            Step.Check -> check.holdsAny || !password.code.isEmpty()
            Step.Working -> false // Back cancels the work and returns to the password, which is kept
        }

    /** ‹ Back, or the system's: closes an open question, asks first if going back would clear something, else goes back. */
    fun back(): Boolean {
        when {
            confirm != null -> confirm = null
            screen == Screen.Home -> return false
            backLoses -> confirm = Confirm.Back(step)
            else -> goBack()
        }
        return true
    }

    /** *Clear and go back* (or *Clear and leave*). */
    fun confirmBack() {
        val asked = confirm as? Confirm.Back ?: return
        confirm = null
        if (asked.step == step) goBack()
    }

    /** **✕**: always asked, as in SeedTag; closing ends the app. */
    fun askClose() {
        if (close != null) confirm = Confirm.Close
    }

    fun confirmClose() {
        confirm = null
        close?.invoke()
    }

    /** A banner's Settings link: Settings is another app, so going there clears what was entered. Asks first if it would. */
    fun askSettings(page: SettingsPage) {
        if (holdsSecrets) confirm = Confirm.Settings(page) else openSettings?.invoke(page)
    }

    fun confirmSettings() {
        val page = (confirm as? Confirm.Settings)?.page ?: return
        confirm = null
        openSettings?.invoke(page)
    }

    /** A link to a web page: always asked, since the page needs the internet (and leaving clears what was entered). */
    fun askLink(url: String) {
        confirm = Confirm.Link(url)
    }

    private fun goBack() {
        when {
            screen == Screen.Home -> {}
            screen == Screen.About -> screen = Screen.Home
            screen == Screen.Licenses -> screen = Screen.About
            step == Step.Check -> {
                check.clear()
                password.clear()
                step = Step.Result
            }
            step == Step.Working -> {
                job?.cancel()
                step = Step.Password
            }
            step == Step.Password -> {
                password.clear()
                error = null
                step = Step.Review
            }
            step == Step.Review -> step = Step.Phrase
            else -> wipe() // the phrase step, or leaving a result
        }
    }

    fun wipe() {
        job?.cancel()
        job = null
        phrase.clear()
        password.clear()
        password.confirming = false
        check.clear()
        result = emptyList()
        resultHidden = false
        resultCode = null
        progress = 0f
        error = null
        confirm = null
        idleWarning = false
        screen = Screen.Home
        step = Step.Phrase
    }

    /** A word list from the phrase step's chooser: asked first if it would clear words. */
    fun askList(list: WordList) {
        if (list == phrase.list) return
        if (phrase.holdsAny) confirm = Confirm.ChangeList(list) else phrase.chooseList(list)
    }

    fun confirmList() {
        val list = (confirm as? Confirm.ChangeList)?.list ?: return
        confirm = null
        if (step == Step.Phrase) phrase.chooseList(list)
    }

    /** A word count from the phrase step: asked first if it would drop words already typed. */
    fun askCount(n: Int) {
        if (n == phrase.count) return
        if (phrase.words.size > n) confirm = Confirm.ChangeCount(n) else phrase.chooseCount(n)
    }

    fun confirmCount() {
        val n = (confirm as? Confirm.ChangeCount)?.count ?: return
        confirm = null
        if (step == Step.Phrase) phrase.chooseCount(n)
    }

    /** *Check the words*: the whole phrase, to compare with the written one before anything else. */
    fun toReview() {
        if (phrase.error() == null && phrase.complete) step = Step.Review
    }

    /** *Fix a word* (or a word tapped in the review): back to the words, at [position] if given. */
    fun fixWord(position: Int? = null) {
        if (step != Step.Review) return
        position?.let { phrase.select(it) }
        step = Step.Phrase
    }

    /** *The words match*: on to the password. Only once the words were shown: hidden dots can't be compared. */
    fun toPassword() {
        if (step == Step.Review && phrase.hidden) return
        if (phrase.error() == null && phrase.complete) {
            password.clear()
            password.confirming = masking
            error = null
            // What the level advises comes first: a suggestion at Careful, the user's own password elsewhere (any at
            // Basic, made with coins or dice from Paranoid on). Either way, the other is a tap away, after a question.
            if (masking && suggestsPassword) password.generate(phrase.words.toSet())
            step = Step.Password
        }
    }

    fun askRetryPassword() {
        if (!masking && step == Step.Result) confirm = Confirm.RetryPassword
    }

    fun confirmRetryPassword() {
        if (confirm != Confirm.RetryPassword) return
        confirm = null
        if (masking || step != Step.Result) return
        result = emptyList()
        resultCode = null
        password.clear()
        error = null
        step = Step.Password
    }

    /**
     * *I've written the password down*: the password, suggested or the user's own, is hidden, and typed again from the paper. The
     * copy that will be the only one once the real phrase is gone is the one that's checked.
     */
    fun passwordWritten() {
        error = when {
            password.main.isEmpty() -> T.problemNoPassword
            password.straySpaces() -> T.problemStraySpaces
            else -> null
        }
        if (error == null) password.markWritten()
    }

    /** *Show again*: back to the password's own screen; what was typed again is cleared. */
    fun showPasswordAgain() {
        error = null
        password.showAgain()
    }

    /** *Different words* / *Suggest a strong password instead*: always asked, since it changes what's written down. */
    fun askNewPassword() {
        confirm = Confirm.NewPassword
    }

    /** *Type my own password instead*. */
    fun askOwnPassword() {
        confirm = Confirm.OwnPassword
    }

    fun confirmPasswordChoice() {
        when (confirm) {
            Confirm.NewPassword -> newPassword()
            Confirm.OwnPassword -> {
                password.clear()
                error = null
            }
            else -> return
        }
        confirm = null
    }

    private fun newPassword() {
        if (step != Step.Password || !masking) return
        error = null
        password.generate(phrase.words.toSet())
    }

    /** The meter's reading for the password being set, or null if there's nothing to rate. */
    fun passwordStrength(): Strength? {
        if (password.main.isEmpty()) return null
        val bits = password.bits(diceWords)
        val listed = password.bip39Words() > 0
        return when {
            password.generated -> Strength(3, T.strong, T.bitsRandom(bits))
            bits >= STRONG_BITS && diceWords && listed -> Strength(3, T.strong, T.bitsDice(bits))
            // Typed and not made with dice: never more than fair. Its bits are a ceiling, and quotes, lyrics and
            // sayings, long as they are, are tried first.
            bits >= STRONG_BITS -> Strength(2, T.fair, T.bitsAtMost(bits))
            bits >= MIN_BITS -> Strength(2, T.fair, T.bitsFair(bits))
            else -> Strength(
                1, T.weak,
                T.bitsWeak(bits),
            )
        }
    }

    /** Why masking with this password is refused, or null. Positions only, never the password's words. */
    fun passwordProblem(): String? = when {
        password.main.isEmpty() -> T.problemNoPassword
        !masking && !password.code.isEmpty() && password.checkCode() == null -> T.problemBadCode
        !masking -> null
        password.straySpaces() -> T.problemStraySpaces
        !password.written -> T.problemNotWritten
        password.confirm.isEmpty() -> T.problemNoRepeat
        !password.matches() -> T.problemDiffers
        else -> null
    }

    /** The Mask or Unmask button. Masking checks the confirmation and the strength first. */
    fun submit(scope: CoroutineScope, ownConfirmed: Boolean = false) {
        if (step != Step.Password) return // a second quick tap: the work is already running
        error = passwordProblem()
        if (error != null) return
        // A password the user typed is always asked about: weak or not, Seedcoy can't tell how it was made.
        if (masking && !password.generated && !ownConfirmed) {
            confirm = Confirm.UsePassword
            return
        }
        confirm = null
        run(scope)
    }

    private fun run(scope: CoroutineScope) {
        val words = phrase.words.toList()
        val pw = password.main.copy()
        val masking = masking
        val list = phrase.list
        val code = if (masking) null else password.checkCode()
        val testFirst = !selfTested
        step = Step.Working
        progress = 0f
        val earlier = unfinished.filterNot { it.isCompleted }
        // Started only once [job] is set: from then on, this run may change the screen only while it's the current one
        // and the screen still waits for it, so a run left with Back can't bring its result or its error back later.
        val started = scope.launch(start = CoroutineStart.LAZY) {
            val self = coroutineContext[Job]
            fun current() = job === self && step == Step.Working
            fun fail(message: String?) {
                if (!current()) return
                error = message
                step = Step.Password
            }
            try {
                earlier.joinAll()
                val out = withContext(Dispatchers.Default) {
                    val work = coroutineContext
                    onRun?.invoke(testFirst)
                    Engine.run(words, pw, masking, testFirst, list, code) { p, label ->
                        // Back, a wipe or leaving the app cancels the job: Argon2id stops at its next progress report
                        // (about 1/700 of the work) instead of running on with 256 MiB, and zeroes its memory on the
                        // way out.
                        work.ensureActive()
                        progress = p
                        progressLabel = label
                    }
                }
                selfTested = true
                if (!current()) return@launch
                password.clear()
                result = out.words
                resultCode = out.code
                resultHidden = false
                step = Step.Result
            } catch (e: CancellationException) {
                throw e // see invokeOnCompletion below
            } catch (e: SelfTestFailed) {
                fail(e.message)
            } catch (e: CheckCodeMismatch) {
                // Nothing is shown: the password and the code stay, to be compared with the copy and corrected.
                fail(e.message)
            } catch (e: SeedcoyException) {
                fail(e.message)
            } catch (e: IllegalStateException) {
                // Engine's round-trip check: never expected, and nothing is shown if it happens.
                fail(T.errorRoundTrip)
            } catch (e: Throwable) {
                // Most likely out of memory: Argon2id needs 256 MiB at once.
                fail(T.errorCouldntFinish(e::class.simpleName.orEmpty()))
            }
        }
        // Not in the job's own finally: a job cancelled before it starts never gets there.
        started.invokeOnCompletion { cause ->
            pw.fill('\u0000')
            // Back and wipe() cancel it and move on themselves. Anything else that stops it (the scope it ran in ended)
            // mustn't leave "Masking…" up for good: back to the password, which is still there.
            if (cause is CancellationException && job === started && step == Step.Working) {
                job = null
                error = T.errorInterrupted
                step = Step.Password
            }
        }
        onPasswordCopy?.invoke(pw)
        job = started
        unfinished = earlier + started
        started.start()
    }

    /** Tests only: the copy of the password a run works on, to see that it's zeroed. */
    internal var onPasswordCopy: ((CharArray) -> Unit)? = null

    /** For tests: whether a run asks for the self-test first; throwing here is a run that fails. */
    internal var onRun: ((selfTest: Boolean) -> Unit)? = null

    /** *Back to the result* once the copy is checked: nothing is asked, the check has done its job. */
    fun finishCheck() {
        check.clear()
        password.clear()
        step = Step.Result
    }

    /**
     * *Check what I wrote*: the masked words from the paper, then the check code from the password's copy. The code
     * is typed into the password's code field, free once masking has cleared the password.
     */
    fun startCheck() {
        check.chooseList(phrase.list)
        check.chooseCount(result.size)
        password.clear()
        password.confirming = false // the code field, as when unmasking
        password.select(PwField.Code)
        step = Step.Check
    }

    /**
     * The check code typed from the password's copy: null until 4 code characters are typed (spaces and dashes, which
     * a written code may have, don't count: "4G-J" isn't finished), then whether it's the result's.
     */
    fun checkCodeMatches(): Boolean? {
        @Suppress("UNUSED_VARIABLE")
        val v = password.version
        val typed = password.checkCode()
        val characters = password.code.use { chars, length -> (0 until length).count { chars[it] != ' ' && chars[it] != '-' } }
        return when {
            typed != null -> typed == resultCode
            characters >= Seedcoy.CHECK_LENGTH -> false // 4 or more characters, but not a code
            else -> null
        }
    }

    /** Positions (1-based) where the typed copy differs from the result. */
    fun checkMismatches(): List<Int> =
        result.indices.filter { i -> check.words.getOrNull(i) != result[i] }.map { it + 1 }

    companion object {
        /** Below this estimate, masking asks before going on (8 random words are 88). */
        const val MIN_BITS = 60
        /** From here a password counts as strong: about 7 random list words. */
        const val STRONG_BITS = 77

        /** Untouched this long while secrets are in memory: *Still there?* */
        const val IDLE_WARN_MS = 3 * 60_000L

        /** The same on the masked result: copying 24 words by hand, or onto metal, takes longer without a touch. */
        const val RESULT_WARN_MS = 10 * 60_000L

        /** Then this long more: everything is cleared. */
        const val IDLE_GRACE_MS = 60_000L
    }
}

internal class SelfTestFailed : Exception(
    T.errorSelfTest,
)

internal class CheckCodeMismatch : Exception(T.errorCodeMismatch)

/** What [Engine.run] gives: the words, and the check code (masking: the result's; unmasking: the typed one, matched). */
internal class Outcome(val words: List<String>, val code: String?)

/** The slow part, off the main thread. */
internal object Engine {
    /**
     * [code]: unmasking, the check code typed (normalised), checked before anything is unmasked; else null.
     * [nfkd] and [knownAnswer] are what the self-test checks; tests make them fail.
     */
    fun run(
        words: List<String>,
        password: CharArray,
        masking: Boolean,
        selfTest: Boolean,
        list: WordList = WordList.English,
        code: String? = null,
        nfkd: (CharArray, Int) -> ByteArray = ::nfkdUtf8,
        knownAnswer: ((Float) -> Unit) -> Boolean = { Seedcoy.selfTest(it) },
        progress: (Float, String) -> Unit,
    ): Outcome {
        var base = 0f
        if (selfTest) {
            progress(0f, T.progressSelfTest)
            // The phone's NFKD too: it makes the key's input, and a wrong one fails only later, elsewhere.
            if (!Seedcoy.nfkdSelfTest(nfkd) || !knownAnswer { progress(it / 2, T.progressSelfTest) }) {
                throw SelfTestFailed()
            }
            base = 0.5f
        }
        val p = passwordUtf8(password, password.size)
        val key = try {
            Seedcoy.deriveKey(p) { progress(base + it * (1 - base), T.progressKey) }
        } finally {
            wipe(p)
        }
        try {
            if (masking) {
                val out = Seedcoy.mask(words, key, list = list)
                // Never expected to fail: a masked phrase that doesn't unmask must not be shown.
                check(Seedcoy.unmask(out, key, list = list) == words) // caught: errorRoundTrip
                return Outcome(out, Seedcoy.checkCode(out, key, list = list))
            }
            if (code != null && Seedcoy.checkCode(words, key, list = list) != code) throw CheckCodeMismatch()
            return Outcome(Seedcoy.unmask(words, key, list = list), code)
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
    /** The BIP39 list the words are from; [words] are its own Strings. English until another is chosen. */
    var list by mutableStateOf(WordList.English)
        private set
    val words = mutableStateListOf<String>()
    private val typed = CharArray(MAX_WORD)
    var typedLength by mutableIntStateOf(0)
        private set
    /** The position being typed: words.size to add a word, lower to retype one. */
    var cursor by mutableIntStateOf(0)
        private set
    /**
     * The words, and the letters of the word being typed, show as dots. On by default: **Show words** shows them, to
     * check them while nobody can see the screen.
     */
    var hidden by mutableStateOf(true)

    /** Any word or letter is in. */
    val holdsAny: Boolean get() = words.isNotEmpty() || typedLength > 0

    /** All words in, and none being retyped. */
    val complete: Boolean get() = words.size == count && cursor >= count

    /** An entered word is being typed again: the old one stays until another replaces it, or [keep]. */
    val retyping: Boolean get() = cursor < words.size

    /**
     * The letters are a word already, and the start of a longer one ("act", "action"), so it takes a tap. Someone who
     * types in full and goes on with the next word would get the longer one instead, so the screen says so.
     */
    val needsTap: Boolean get() = typedLength > 0 && Bip39.wordOf(typed, 0, typedLength, list) != null

    fun chooseCount(n: Int) {
        require(n in Bip39.validWordCounts)
        count = n
        while (words.size > n) words.removeAt(words.lastIndex)
        cursor = words.size
        clearTyped()
    }

    /** Another list: the words typed so far are cleared (AppState asks first). */
    fun chooseList(l: WordList) {
        clear()
        list = l
    }

    fun typedText(): String = typed.concatToString(0, typedLength)

    /**
     * A letter of the word being typed, as in SeedTag: a letter that starts no word of the list is ignored (false: the
     * key doesn't buzz, so it doesn't feel typed). A word goes in when its suggestion is tapped ([accept]), or once all its letters are typed and
     * no other word starts with them ("zoo", not "act", which also starts "action"); never from part of a word.
     */
    fun type(c: Char): Boolean {
        if (typedLength >= MAX_WORD || (cursor >= count)) return false
        typed[typedLength++] = c
        val s = suggestions()
        if (s.isEmpty()) {
            typed[--typedLength] = '\u0000'
            return false
        }
        if (s.size == 1 && Bip39.typedLength(s[0]) == typedLength) accept(s[0])
        return true
    }

    /**
     * One repeat of a held ⌫, as in SeedTag: deletes a letter of the word being typed, and stops (false) at the start
     * of the word. Entered words go only one tap at a time, so holding the key can't wipe the phrase.
     */
    fun backspaceLetter(): Boolean {
        if (typedLength == 0) return false
        typed[--typedLength] = '\u0000'
        return true
    }

    /**
     * ⌫, as in SeedTag: a letter; with none typed, the last word, but nothing while a word is typed again (the next ⌫
     * would then remove the phrase's last word instead): [keep] ends that.
     */
    fun backspace(): Boolean {
        when {
            typedLength > 0 -> typed[--typedLength] = '\u0000'
            retyping -> return false
            words.isNotEmpty() -> {
                words.removeAt(words.lastIndex)
                cursor = words.size
            }
            else -> return false
        }
        return true
    }

    /** The word list's suggestions for the letters typed: the words they start, in the list's typed order. */
    fun suggestions(): List<String> = Bip39.suggest(typed, 0, typedLength, MAX_SUGGESTIONS, list)

    /** A tap on a suggestion. Only one the letters still give: a second quick tap on one that's gone does nothing. */
    fun pick(word: String) {
        if (word in suggestions()) accept(word)
    }

    fun accept(word: String) {
        if (cursor < words.size) words[cursor] = word else if (words.size < count) words.add(word)
        cursor = words.size
        clearTyped()
    }

    /** Position [position]: an entered word is typed again. */
    fun select(position: Int) {
        if (position <= words.size && position < count) {
            cursor = position
            clearTyped()
        }
    }

    /** A tap on a word of the grid, as in SeedTag: type it again; another tap on the same one keeps it. */
    fun tap(position: Int) {
        if (retyping && position == cursor) keep() else select(position)
    }

    /** *Keep the word*: the word being typed again stays as it was. */
    fun keep() {
        if (!retyping) return
        cursor = words.size
        clearTyped()
    }

    /** Null if the phrase is fine or not finished; otherwise why not, never naming a word. */
    fun error(): String? {
        if (words.size != count) return null
        return try {
            wipe(Bip39.wordsToEntropy(words, list))
            null
        } catch (e: SeedcoyException) {
            T.phraseError(e)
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
        hidden = true
        list = WordList.English
    }

    companion object {
        /** The longest word as typed, in any list (Italian has 9 letters; English, 8). */
        val MAX_WORD = WordList.entries.maxOf { it.longest }

        /** As many as fit above the keys, more or less; a further letter narrows them. */
        private const val MAX_SUGGESTIONS = 6
    }
}

internal enum class PwField { Main, Confirm, Code }

/** The password, and in masking its confirmation, in fixed char arrays edited in place. */
internal class PasswordInput {
    val main = SecretChars(KeyboardLayout.MAX_LENGTH)
    val confirm = SecretChars(KeyboardLayout.MAX_LENGTH)
    /** Unmasking: the check code on the password's copy, if it has one (4 characters, spaces and a dash allowed). */
    val code = SecretChars(CODE_MAX)
    /** Bumped on every edit, so the fields redraw (the arrays themselves aren't observable). */
    var version by mutableIntStateOf(0)
        private set
    var active by mutableStateOf(PwField.Main)
    var confirming by mutableStateOf(false)
    /** The password in [main] is the app's suggestion: it can't be edited, only replaced or dropped. */
    var generated by mutableStateOf(false)
        private set
    /** The password was written down: it's hidden from then on, and typed again in [confirm]. */
    var written by mutableStateOf(false)
        private set

    fun field(f: PwField): SecretChars = when (f) {
        PwField.Main -> main
        PwField.Confirm -> confirm
        PwField.Code -> code
    }

    /** Whether the keys type into the active field: not into a suggested password, nor before it's written down. */
    val typing: Boolean get() = !generated || (written && active == PwField.Confirm)

    fun type(c: Char) {
        if (typing && field(active).type(c)) edited()
    }

    fun backspace(): Boolean {
        val f = field(active)
        if (!typing || f.isEmpty()) return false
        f.removeLast()
        edited()
        return true
    }

    fun complete(word: String) {
        if (typing && field(active).completeWord(word)) edited()
    }

    /**
     * Tapping a field. Setting a password, [main] and [confirm] are on two screens: a suggestion can't be edited, nor a
     * password that's written down, and the second field is typed only once the first is written down.
     */
    fun select(f: PwField) {
        val possible = when (f) {
            PwField.Main -> !generated && !written
            PwField.Confirm -> written
            PwField.Code -> !confirming
        }
        if (possible) active = f
    }

    private fun edited() {
        version++
    }

    /** BIP39 words for the token being typed, lower case only (a suggested password is all BIP39 words). */
    fun suggestions(): List<String> = if (active == PwField.Code) emptyList() else field(active).use { chars, length ->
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
        written = false
        active = PwField.Confirm
        version++
    }

    fun markWritten() {
        if (!confirming || main.isEmpty()) return
        written = true
        confirm.clear()
        active = PwField.Confirm
        version++
    }

    fun showAgain() {
        if (!written) return
        written = false
        confirm.clear()
        if (!generated) active = PwField.Main
        version++
    }

    /** The suggested password's words, the wordlist's own Strings, to show it in a numbered grid. */
    fun suggestedWords(): List<String> = if (!generated) emptyList() else main.use { chars, length ->
        Passphrase.listWords(chars, length) ?: emptyList()
    }

    /**
     * Calls [block] with [field] as the key reads it (FORMAT.md section 2): a word password in lower case with single
     * spaces (a copy, zeroed after), anything else as typed.
     */
    private fun <T> keyForm(field: SecretChars, block: (CharArray, Int) -> T): T = field.use { chars, length ->
        val form = Passphrase.wordForm(chars, length)
        if (form == null) {
            block(chars, length)
        } else {
            try {
                block(form, form.size)
            } finally {
                form.fill('\u0000')
            }
        }
    }

    /** Two or more words of letters only: the key reads it in lower case with single spaces, and the app says so. */
    fun wordPassword(): Boolean = main.use { chars, length -> Passphrase.isWordPassword(chars, length) }

    /** Stray spaces that count: a word password's don't. */
    fun straySpaces(): Boolean = !wordPassword() && main.use { chars, length -> Passphrase.hasStraySpaces(chars, length) }

    /** Distinct BIP39 words, as the key reads them (for the dice rating); 0 if it isn't such words. */
    fun bip39Words(): Int = keyForm(main) { chars, length -> Passphrase.bip39WordCount(chars, length) }

    /** Positions of the password's words that are also in [phrase]. */
    fun sharedWith(phrase: Collection<String>): List<Int> =
        keyForm(main) { chars, length -> Passphrase.sharedWordPositions(chars, length, phrase) }

    /** For unmasking: positions of words off the list, if the password looks like one of list words. */
    fun offListWords(): List<Int> = keyForm(main) { chars, length ->
        if (Passphrase.isWordPassphrase(chars, length)) Passphrase.nonWordPositions(chars, length) else emptyList()
    }

    /** Both fields give the same key: a word password's capitals and spacing don't count. */
    fun matches(): Boolean = keyForm(main) { a, al ->
        keyForm(confirm) { b, bl -> al == bl && (0 until al).all { a[it] == b[it] } }
    }

    /** The check code typed, normalised (Crockford's rules), or null if none is, or it isn't one. */
    fun checkCode(): String? = code.use { chars, length -> Seedcoy.readCheckCode(chars, length) }

    /** The strength estimate; [diceWords]: BIP39 words count as made with coins or dice (Paranoid and up). */
    fun bits(diceWords: Boolean = false): Int = keyForm(main) { chars, length ->
        if (diceWords && !generated) Passphrase.estimateBitsDiceWords(chars, length)
        else Passphrase.estimateBits(chars, length, generated)
    }

    fun clear() {
        main.clear()
        confirm.clear()
        code.clear()
        generated = false
        written = false
        active = PwField.Main
        version++
    }

    companion object {
        /** Room for a check code typed with spaces or a dash ("4G-J8"). */
        const val CODE_MAX = 9
    }
}
