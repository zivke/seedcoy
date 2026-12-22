// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

package rs.zivke.seedcoy

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import rs.zivke.seedcoy.core.Bip39
import rs.zivke.seedcoy.core.WordList
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Every screen, drawn off screen on the desktop JVM at the sizes that broke layouts before: a phone, a narrow phone
 * (360 dp, where 8-letter words were cut), twice the font size, and a tablet (where Android 16 ignores the portrait
 * lock). It fails if a screen throws while it's laid out or drawn, or draws nothing. With the Gradle property
 * `screenshots` (`make screenshots`) it also writes the pictures, light and dark, to look at.
 *
 * Every frame drawn is closed (here and in the other tests that draw): it's up to 16 MB outside the Java heap, which
 * the garbage collector doesn't see filling up, and a few hundred of them take all of the computer's memory.
 */
class ScreensTest {
    private class Size(val name: String, val width: Int, val height: Int, val fontScale: Float = 1f)

    private val sizes = listOf(
        Size("phone", 412, 892),
        Size("narrow", 360, 780),
        Size("font2x", 412, 892, 2f),
        Size("tablet", 1280, 800),
    )

    /** With `-Pscenes=<regex>`, only the scenes whose name it matches somewhere: to look at a few pictures. */
    private val only: Regex? = System.getProperty("seedcoy.scenes")?.let { Regex(it) }

    private val out: File? = System.getProperty("seedcoy.screenshots")?.let { File(it).apply { mkdirs() } }

    @Test
    fun everyScreenDrawsAtEverySize() {
        val failures = ArrayList<String>()
        for ((name, setup) in SCENES) {
            if (only?.containsMatchIn(name) == false) continue
            // One set-up for every size: some scenes run the real Argon2id, 256 MiB each time.
            val controller = AppController()
            try {
                setup(controller)
                for (size in sizes) for (dark in listOf(false, true)) {
                    // Both themes only where the pictures are kept: the layout is the same.
                    if (dark && out == null) continue
                    try {
                        render(size, dark, controller).use { img ->
                            if (distinctColors(img) < 8) failures += "$name/${size.name}: drew nothing"
                            out?.let {
                                val file = File(it, "$name-${size.name}-${if (dark) "dark" else "light"}.png")
                                img.encodeToData(EncodedImageFormat.PNG)!!.use { png -> file.writeBytes(png.bytes) }
                            }
                        }
                    } catch (e: Throwable) {
                        failures += "$name/${size.name}: ${e::class.simpleName}: ${e.message}"
                    }
                }
            } catch (e: Throwable) {
                failures += "$name: ${e::class.simpleName}: ${e.message}"
            } finally {
                controller.wipe()
            }
        }
        if (failures.isNotEmpty()) fail(failures.joinToString("\n"))
        out?.let { println("Screens written to $it") }
    }

    @Test
    fun theScenesCoverEveryStepAndScreen() {
        val names = SCENES.map { it.first }.joinToString(" ")
        for (w in listOf("home", "phrase", "review", "password", "working", "result", "check", "about", "licences", "question")) {
            assertTrue(w in names, w)
        }
    }

    private fun render(size: Size, dark: Boolean, controller: AppController): Image {
        val d = 2f
        val scene = ImageComposeScene(
            width = (size.width * d).toInt(), height = (size.height * d).toInt(), density = Density(d, size.fontScale),
        ) {
            CompositionLocalProvider(LocalDarkTheme provides dark) {
                App(controller)
            }
        }
        try {
            scene.render(0).close()
            scene.render(500_000_000).close()
            // Frame by frame, so that what scrolls into view as a step opens has arrived.
            for (ms in 600..1400 step 100) scene.render(ms * 1_000_000L).close()
            return scene.render(1_500_000_000)
        } finally {
            scene.close()
        }
    }

    private fun distinctColors(img: Image): Int {
        org.jetbrains.skia.Bitmap.makeFromImage(img).use { bitmap ->
            val seen = HashSet<Int>()
            for (y in 0 until bitmap.height step 7) for (x in 0 until bitmap.width step 7) {
                seen += bitmap.getColor(x, y)
                if (seen.size >= 8) return seen.size
            }
            return seen.size
        }
    }
}

// The letters, then a tap on the first suggestion if the word isn't in yet (as a user would).
private fun PhraseInput.typeWord(w: String) {
    w.forEach { type(it) }
    if (typedLength > 0) accept(suggestions().first())
}

/** A 12-word phrase typed, checked, and on to the password; at Careful unless [level] says otherwise, so masking starts with a suggestion. */
private fun AppState.toPassword(mask: Boolean, level: SafetyLevel = SafetyLevel.Careful) {
    safetyLevel = level
    open(if (mask) Screen.Mask else Screen.Unmask)
    phrase.chooseCount(12)
    repeat(11) { phrase.typeWord("aban") }
    phrase.typeWord("abou")
    toReview()
    phrase.hidden = false
    toPassword()
}

/** [n] words of 8 letters, the longest there are, on the review step: they must show whole. */
private fun AppState.longWords(n: Int) {
    open(Screen.Mask)
    phrase.chooseCount(n)
    val long = Bip39.wordlist.filter { it.length == 8 }
    for (i in 0 until n - 1) phrase.accept(long[i * 7 % long.size])
    phrase.accept(Bip39.validLastWords(phrase.words.toList(), n).first())
    toReview()
    phrase.hidden = false
}

/** What's on screen for each picture, by name. Masking runs the real Argon2id (a second or so each). */
private val SCENES: List<Pair<String, (AppController) -> Unit>> = listOf(
    "01-home" to { c -> c.close = {}; c.device.radios = Radios(airplane = true) },
    "02-home-online" to { c -> c.close = {}; c.device.radios = Radios(airplane = false) },
    "03-phrase" to { c ->
        c.close = {}
        c.device.radios = Radios(airplane = true)
        c.state.open(Screen.Mask)
        c.state.phrase.chooseCount(24)
        listOf("aban", "abil", "able", "abou", "abov").forEach { c.state.phrase.typeWord(it) }
        c.state.phrase.type('z')
    },
    "04-review" to { c -> c.close = {}; c.state.longWords(24) },
    "05-password-suggested" to { c -> c.close = {}; c.state.toPassword(true) },
    "06-password-repeat" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(true)
        s.passwordWritten()
        (s.password.suggestedWords().take(5).joinToString(" ") + " ").forEach { s.password.type(it) }
    },
    "07-password-own" to { c ->
        c.close = {}
        val s = c.state
        s.technical = true
        s.toPassword(true)
        s.askOwnPassword()
        s.confirmPasswordChoice()
        "abandon Fish42 lamp".forEach { s.password.type(it) }
    },
    "32-password-own-repeat" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(true, SafetyLevel.Basic)
        "fish lamp 42".forEach { s.password.type(it) }
        s.passwordWritten()
        "fish".forEach { s.password.type(it) }
        s.error = s.passwordProblem()
    },
    "33-password-own-empty" to { c -> c.close = {}; c.state.toPassword(true, SafetyLevel.Basic); c.state.passwordWritten() },
    "08-password-unmask" to { c -> c.close = {}; c.state.toPassword(false); "zoo wrong abandn".forEach { c.state.password.type(it) } },
    "09-question-use-password" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(true)
        s.askOwnPassword()
        s.confirmPasswordChoice()
        "fish lamp".forEach { s.password.type(it) }
        s.passwordWritten()
        "fish lamp".forEach { s.password.type(it) }
        s.confirm = Confirm.UsePassword
    },
    "10-question-back" to { c ->
        c.close = {}
        c.state.open(Screen.Mask)
        c.state.phrase.chooseCount(12)
        c.state.phrase.typeWord("aban")
        c.state.back()
    },
    "11-banners" to { c ->
        c.close = {}
        c.openSettings = {}
        c.device.debugging = true
        c.device.overlayDetected = true
        c.device.accessibilityApps = listOf(AccessApp("Helper", "com.example.helper"))
        c.device.radios = Radios(airplane = true, wifi = true)
        c.state.open(Screen.Unmask)
        c.state.phrase.type('a')
    },
    "12-still-there" to { c -> c.close = {}; c.state.open(Screen.Unmask); c.state.phrase.type('a'); c.state.idleWarn() },
    "13-result-masked" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(true)
        s.passwordWritten()
        s.password.main.use { ch, n -> for (i in 0 until n) s.password.type(ch[i]) }
        runBlocking { s.submit(this) }
    },
    "14-result-unmasked" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(false)
        "zoo wrong".forEach { s.password.type(it) }
        runBlocking { s.submit(this) }
    },
    "15-check" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(false)
        "zoo".forEach { s.password.type(it) }
        runBlocking { s.submit(this) }
        s.startCheck()
        s.result.take(3).forEach { s.check.accept(it) }
    },
    "16-about" to { c -> c.close = {}; c.version = "0.1.0"; c.state.open(Screen.About) },
    "17-about-technical" to { c -> c.close = {}; c.version = "0.1.0"; c.state.open(Screen.About); c.state.technical = true },
    "18-licences" to { c -> c.close = {}; c.state.open(Screen.About); c.state.screen = Screen.Licenses },
    "19-working" to { c -> c.close = {}; c.state.toPassword(true); c.state.step = Step.Working },
    "20-password-basic" to { c -> c.close = {}; c.state.toPassword(true, SafetyLevel.Basic) },
    "21-question-suggest-paranoid" to { c ->
        c.close = {}
        c.state.toPassword(true, SafetyLevel.Paranoid)
        c.state.askNewPassword()
    },
    "22-phrase-french" to { c ->
        c.close = {}
        c.device.radios = Radios(airplane = true)
        c.state.open(Screen.Mask)
        c.state.askList(WordList.French)
        c.state.phrase.chooseCount(12)
        listOf("elev", "deso", "ecar", "abus", "allu").forEach { c.state.phrase.typeWord(it) }
        c.state.phrase.hidden = false
        c.state.phrase.type('e')
    },
    "30-phrase-needs-tap" to { c ->
        c.close = {}
        c.device.radios = Radios(airplane = true)
        c.state.open(Screen.Mask)
        listOf("aban", "abil").forEach { c.state.phrase.typeWord(it) }
        "act".forEach { c.state.phrase.type(it) }
    },
    "31-phrase-again" to { c ->
        c.close = {}
        c.device.radios = Radios(airplane = true)
        c.state.open(Screen.Mask)
        repeat(20) { c.state.phrase.typeWord("aban") }
        c.state.phrase.tap(3)
    },
    "23-question-list" to { c ->
        c.close = {}
        c.state.open(Screen.Mask)
        listOf("aban", "abil").forEach { c.state.phrase.typeWord(it) }
        c.state.askList(WordList.Spanish)
    },
    "24-password-unmask-code" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(false)
        "seedcoy selftest".forEach { s.password.type(it) }
        s.password.select(PwField.Code)
        "4gj8".forEach { s.password.type(it) }
    },
    "25-result-code-matched" to { c ->
        c.close = {}
        c.state.unmaskSelfTestRow("4GJ8")
    },
    "26-code-mismatch" to { c ->
        c.close = {}
        c.state.unmaskSelfTestRow("4GJ9")
    },
    "27-unsupported" to { c -> c.close = {}; c.device.memoryLimitMb = 256 },


    "29-password-words" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(true)
        s.askOwnPassword()
        s.confirmPasswordChoice()
        "Velvet  Orbit donkey".forEach { s.password.type(it) }
    },
    "28-check-code" to { c ->
        c.close = {}
        val s = c.state
        s.toPassword(true)
        s.passwordWritten()
        s.password.main.use { ch, n -> for (i in 0 until n) s.password.type(ch[i]) }
        runBlocking { s.submit(this) }
        s.startCheck()
        s.result.forEach { s.check.accept(it) }
        s.resultCode!!.take(3).forEach { s.password.type(it) }
    },
)

/** Unmasks the "zero-12" row of vectors/seedcoy-v2-vectors.tsv with check code [code]: right, or not. */
private fun AppState.unmaskSelfTestRow(code: String) {
    safetyLevel = SafetyLevel.Careful
    open(Screen.Unmask)
    phrase.chooseCount(12)
    "capital fan rail curtain divorce worth crystal uncle message deposit turn debate".split(" ")
        .forEach { w -> phrase.accept(Bip39.wordlist.first { it == w }) }
    toReview()
    phrase.hidden = false
    toPassword()
    "seedcoy selftest".forEach { password.type(it) }
    password.select(PwField.Code)
    code.forEach { password.type(it) }
    runBlocking { submit(this) }
}
