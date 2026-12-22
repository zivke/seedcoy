// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import rs.zivke.seedcoy.core.WordList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The UI's state logic and the platform pieces. Runs on the iOS simulator and the Android host. */
class AppStateTest {
    // The letters, then a tap on the first suggestion if the word isn't in yet (as a user would).
    private fun PhraseInput.typeWord(w: String) {
        w.forEach { type(it) }
        if (typedLength > 0) accept(suggestions().first())
    }

    @Test
    fun nfkdMatchesTheVectors() {
        // As in vectors/seedcoy-v2-vectors.tsv: composed and decomposed umlauts, a ligature, a circled digit.
        fun hex(b: ByteArray) = b.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
        fun nfkd(s: String) = hex(nfkdUtf8(s.toCharArray(), s.length))
        val composed = "p\u00e4ssw\u00f6rd \u00fcber \u00df"
        val decomposed = "pa\u0308ssw\u00f6rd u\u0308ber \u00df"
        assertEquals("7061cc887373776fcc8872642075cc8862657220c39f", nfkd(composed))
        assertEquals(nfkd(composed), nfkd(decomposed))
        assertEquals("6669766520312041", nfkd("\ufb01ve \u2460 \uff21"))
        assertEquals("78", nfkd("x"))
        // The ASCII shortcut gives exactly what NFKD gives, and anything else still goes through NFKD.
        for (pw in listOf("angry crater lizard", "P@ss w0rd!~`|\\{}", "", composed, decomposed, "\ufb01ve \u2460 \uff21")) {
            assertEquals(nfkd(pw), hex(passwordUtf8(pw.toCharArray(), pw.length)), pw)
        }
    }

    /** The self-test's NFKD known answer, on this platform's NFKD (the Android host here; iOS in make ios-test). */
    @Test
    fun theSelfTestsNfkdPassesHere() {
        assertTrue(rs.zivke.seedcoy.core.Seedcoy.nfkdSelfTest(::nfkdUtf8))
    }

    @Test
    fun secureRandomStaysInRange() {
        repeat(1000) { assertTrue(secureRandomBelow(2048) in 0 until 2048) }
        assertEquals(0, secureRandomBelow(1))
    }

    /** As in SeedTag: a word goes in when its suggestion is tapped, or when all its letters are typed and it's the only one. */
    @Test
    fun phraseInputIsTypedAsInSeedTag() {
        val p = PhraseInput()
        p.chooseCount(12)
        "aban".forEach { assertTrue(p.type(it)) }
        assertEquals(emptyList(), p.words.toList()) // four letters, one candidate: still waits for the tap
        assertEquals(listOf("abandon"), p.suggestions())
        p.accept("abandon")
        assertEquals(0, p.typedLength)
        "zoo".forEach { p.type(it) } // every letter of the only word that starts so: in, without a tap
        assertEquals(listOf("abandon", "zoo"), p.words.toList())
        "act".forEach { p.type(it) } // a whole word, but "action" starts the same: it waits
        assertEquals(2, p.words.size)
        assertEquals(3, p.typedLength)
        assertTrue(p.needsTap) // so the screen says so
        assertFalse(p.type('q')) // "actq" starts no word: ignored, and the key doesn't buzz
        assertEquals(3, p.typedLength)
        // A held ⌫ deletes this word's letters and stops at its start: entered words go one tap at a time.
        while (p.backspaceLetter()) Unit
        assertEquals(0, p.typedLength)
        assertEquals(2, p.words.size)
        assertTrue(p.backspace())
        assertEquals(listOf("abandon"), p.words.toList())
        repeat(10) { p.typeWord("aban") }
        p.typeWord("abou")
        assertTrue(p.complete)
        assertNull(p.error())
        p.select(2) // tapping a word of a finished phrase opens it for retyping: the keypad comes back
        assertFalse(p.complete)
        assertTrue(p.retyping)
        assertFalse(p.backspace()) // nothing typed: ⌫ never touches another word meanwhile
        assertEquals(12, p.words.size)
        assertTrue(p.retyping)
        p.keep()
        assertTrue(p.complete)
        p.tap(2)
        p.type('z')
        p.tap(2) // the same word again: kept, as with Keep the word
        assertTrue(p.complete)
        assertEquals("abandon", p.words[2])
        // The last word suggests every word its letters start, valid or not: the checksum is checked after.
        p.select(11)
        "abl".forEach { p.type(it) }
        assertEquals(listOf("able"), p.suggestions())
        p.backspace(); p.backspace(); p.backspace()
        p.pick("able") // a second tap on a suggestion that's gone
        assertEquals("about", p.words[11])
        p.keep()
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

    /** As in SeedTag: the 49 English words that begin a longer one say they need a tap, in every list, and no others do. */
    @Test
    fun onlyAWordThatBeginsALongerOneNeedsATap() {
        for (list in WordList.entries) {
            val marked = list.words.count { w ->
                val p = PhraseInput()
                p.chooseList(list)
                w.filter { it in 'a'..'z' }.forEach { assertTrue(p.type(it)) }
                assertEquals(p.needsTap, p.words.isEmpty()) // either it went in by itself, or it asks for the tap
                p.needsTap
            }
            if (list == WordList.English) assertEquals(49, marked)
            if (list == WordList.Spanish) assertEquals(30, marked)
        }
    }

    @Test
    fun passwordFlow() {
        val s = AppState()
        s.safetyLevel = SafetyLevel.Careful // the level that starts with a suggestion
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        assertEquals(Step.Review, s.step)
        s.toPassword() // the words are still hidden: they can't have been compared
        assertEquals(Step.Review, s.step)
        s.phrase.hidden = false
        s.toPassword()
        assertEquals(Step.Password, s.step)
        assertTrue(s.password.confirming)
        // Careful starts with a suggested password, on screen until it's written down; the keys do nothing yet.
        assertTrue(s.password.generated)
        assertEquals(8, s.password.suggestedWords().size)
        assertEquals(88, s.password.bits())
        s.password.type('a')
        assertTrue(s.password.confirm.isEmpty())
        assertNotNull(s.passwordProblem())
        s.passwordWritten()
        assertEquals(PwField.Confirm, s.password.active)
        s.password.select(PwField.Main) // the suggestion itself can't be edited
        assertEquals(PwField.Confirm, s.password.active)
        s.password.main.use { chars, n -> for (i in 0 until n) s.password.type(chars[i]) }
        assertTrue(s.password.matches())
        assertNull(s.passwordProblem())
        s.showPasswordAgain() // clears what was typed again
        assertFalse(s.password.written)
        assertTrue(s.password.confirm.isEmpty())
        s.wipe()
        assertEquals(Screen.Home, s.screen)
        assertTrue(s.phrase.words.isEmpty() && s.password.main.isEmpty())
    }

    /** Board B4: a password of one's own is typed and written down on one screen, then typed again on the next. */
    @Test
    fun ownPasswordTakesTwoScreens() {
        val s = AppState()
        s.open(Screen.Mask)
        s.step = Step.Password
        s.password.confirming = true
        s.passwordWritten() // nothing typed: says so, and stays
        assertEquals(T.problemNoPassword, s.error)
        assertFalse(s.password.written)
        s.password.type('x')
        s.password.select(PwField.Confirm) // not before it's written down
        assertEquals(PwField.Main, s.password.active)
        s.password.type('7')
        s.submit(kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined))
        assertEquals(T.problemNotWritten, s.error)
        s.passwordWritten()
        assertNull(s.error)
        assertTrue(s.password.written)
        s.password.select(PwField.Main) // the first one can't be changed under the second
        assertEquals(PwField.Confirm, s.password.active)
        s.password.type('x')
        assertEquals(T.problemDiffers, s.passwordProblem())
        s.showPasswordAgain() // back to the first screen: the password stays, what was typed again goes
        assertFalse(s.password.written)
        assertEquals(PwField.Main, s.password.active)
        assertEquals(2, s.password.main.length)
        assertTrue(s.password.confirm.isEmpty())
        s.passwordWritten()
        "x7".forEach { s.password.type(it) }
        assertNull(s.passwordProblem())
    }

    @Test
    fun engineMasksAndUnmasks() {
        // The "words" row of vectors/seedcoy-v2-vectors.tsv, through the same path as the app's Mask button.
        val words = ("bright february beach plug citizen arctic snake toward raw staff early abuse unknown polar pledge " +
            "parade list during dice kingdom grow").split(" ")
        val masked = ("extra mask tunnel horn logic cover add wise ride robust play cousin fee situate brass staff " +
            "monster toss nerve occur voice").split(" ")
        val pw = "angry crater lizard sample orbit velvet donkey frame"
        var last = 0f
        val out = Engine.run(words, pw.toCharArray(), masking = true, selfTest = true) { p, _ -> last = p }
        assertEquals(masked, out.words)
        assertEquals("PJE2", out.code)
        assertEquals(1f, last)
        fun unmask(code: String?) = Engine.run(masked, pw.toCharArray(), false, false, code = code) { _, _ -> }
        assertEquals(words, unmask("PJE2").words)
        assertEquals("PJE2", unmask("PJE2").code)
        assertEquals(words, unmask(null).words)
        assertNull(unmask(null).code)
        assertFailsWith<CheckCodeMismatch> { unmask("PJE3") }
        assertFailsWith<CheckCodeMismatch> {
            Engine.run(masked, (pw + "!").toCharArray(), false, false, code = "PJE2") { _, _ -> }
        }
    }

    /** Board B13: a device that fails either half of the self-test masks and unmasks nothing. */
    @Test
    fun aFailingSelfTestStopsTheRunBeforeTheKey() {
        val words = List(11) { "abandon" } + "about"
        for (masking in listOf(true, false)) {
            val labels = HashSet<String>()
            assertFailsWith<SelfTestFailed> {
                Engine.run(words, "zoo".toCharArray(), masking, selfTest = true, knownAnswer = { false }) { _, l -> labels += l }
            }
            // A phone whose NFKD differs in one character of the check's text.
            assertFailsWith<SelfTestFailed> {
                Engine.run(words, "zoo".toCharArray(), masking, selfTest = true, knownAnswer = { true },
                    nfkd = { c, n -> nfkdUtf8(c, n).also { it[0]++ } }) { _, l -> labels += l }
            }
            assertEquals(setOf(T.progressSelfTest), labels) // never got to the user's own key
        }
    }

    /** The first run asks for the self-test, and goes on asking until one has passed; then no run does. */
    @Test
    fun theFirstRunAsksForTheSelfTest() = kotlinx.coroutines.runBlocking {
        val s = AppState()
        val asked = ArrayList<Boolean>()
        var fails = true
        s.onRun = { selfTest -> asked += selfTest; if (fails) throw SelfTestFailed() }
        s.open(Screen.Unmask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        "zoo".forEach { s.password.type(it) }
        repeat(2) {
            s.submit(this)
            s.job?.join()
            assertEquals(T.errorSelfTest, s.error)
            assertEquals(Step.Password, s.step)
            assertTrue(s.result.isEmpty())
        }
        fails = false
        s.submit(this)
        s.job?.join()
        assertEquals(Step.Result, s.step)
        s.askRetryPassword()
        s.confirmRetryPassword()
        "zoo".forEach { s.password.type(it) }
        s.submit(this)
        s.job?.join()
        assertEquals(listOf(true, true, true, false), asked)
    }

    /** Check what I wrote in another list: the copy is typed without accents too, and compares as the same words. */
    @Test
    fun aFrenchCopyIsChecked() = kotlinx.coroutines.runBlocking {
        val s = AppState()
        s.open(Screen.Mask)
        s.phrase.chooseList(WordList.French)
        s.phrase.chooseCount(18)
        ("jaillir graine soldat biopsie ferveur bandage bondir angle unitaire ortie genou ponctuel lamelle panneau " +
            "terminer gendarme boussole desert").split(" ").forEach { s.phrase.typeWord(it) }
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        s.confirm = null
        "zoo wrong 7".forEach { s.password.type(it) }
        s.passwordWritten()
        "zoo wrong 7".forEach { s.password.type(it) }
        s.submit(this, ownConfirmed = true)
        s.job?.join()
        assertEquals(Step.Result, s.step)
        val masked = s.result.toList()
        assertTrue(masked.any { w -> w.any { it !in 'a'..'z' } }, "no accent in the result: this checks nothing")
        s.startCheck()
        for (w in masked) {
            w.filter { it in 'a'..'z' }.forEach { s.check.type(it) }
            if (s.check.typedLength > 0) s.check.pick(w)
        }
        assertEquals(masked, s.check.words.toList())
        assertEquals(emptyList(), s.checkMismatches())
        s.check.tap(4)
        s.check.accept(masked.first { it != masked[4] })
        assertEquals(listOf(5), s.checkMismatches())
    }

    /** A French phrase, typed without its accents: the words are the list's own, and mask as the vectors say. */
    @Test
    fun otherListsAreTypedWithoutAccents() {
        val input = PhraseInput()
        input.chooseList(WordList.French)
        input.chooseCount(18)
        val words = ("jaillir graine soldat biopsie ferveur bandage bondir angle unitaire ortie genou ponctuel lamelle " +
            "panneau terminer gendarme boussole de\u0301sert").split(" ")
        for (w in words) input.typeWord(w.filter { it in 'a'..'z' }.take(4))
        assertTrue(input.complete)
        assertNull(input.error())
        assertEquals(words, input.words.toList())
        assertTrue(input.words.all { w -> WordList.French.words.any { it === w } }) // the list's own Strings
        val out = Engine.run(input.words.toList(), "angry crater lizard sample orbit velvet donkey frame".toCharArray(),
            masking = true, selfTest = false, list = WordList.French) { _, _ -> }
        assertEquals("ZATA", out.code)
        assertEquals("sombre", out.words.first())
        assertEquals(WordList.French, input.list)
        input.clear()
        assertEquals(WordList.English, input.list)
    }

    /** FORMAT.md section 2: a password of words only is read in lower case with single spaces, and the app says so. */
    @Test
    fun wordPasswordsIgnoreCapitalsAndSpaces() {
        val s = AppState()
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        assertEquals(Step.Password, s.step)
        s.askOwnPassword()
        s.confirmPasswordChoice()
        " Angry  CRATER lizard sample orbit velvet donkey frame ".forEach { s.password.type(it) }
        assertTrue(s.password.wordPassword())
        assertFalse(s.password.straySpaces()) // its spaces don't count
        s.passwordWritten()
        "angry crater lizard sample orbit velvet donkey frame".forEach { s.password.type(it) }
        assertTrue(s.password.matches())
        assertEquals(null, s.passwordProblem())
        s.password.clear()
        " Angry crater 7".forEach { s.password.type(it) }
        assertFalse(s.password.wordPassword())
        assertTrue(s.password.straySpaces()) // with a digit, every character counts
    }

    /** A check code alone is something typed: Back asks, and the guards count it. */
    @Test
    fun aTypedCheckCodeIsKeptLikeThePassword() {
        val s = AppState()
        s.open(Screen.Unmask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        assertEquals(Step.Password, s.step)
        assertFalse(s.backLoses)
        s.password.select(PwField.Code)
        "4GJ".forEach { s.password.type(it) }
        assertTrue(s.backLoses)
        assertTrue(s.holdsSecrets)
    }

    @Test
    fun aPhoneWithTooLittleMemoryCantMaskOrUnmask() {
        val s = AppState()
        s.device.memoryLimitMb = 256
        assertTrue(s.device.tooLittleMemory)
        s.open(Screen.Mask)
        assertEquals(Screen.Home, s.screen)
        s.open(Screen.Unmask)
        assertEquals(Screen.Home, s.screen)
        s.open(Screen.About) // How it works still opens: it explains seedcoy.py
        assertEquals(Screen.About, s.screen)
        s.device.memoryLimitMb = 384
        s.open(Screen.Mask)
        assertEquals(Screen.Mask, s.screen)
        s.device.memoryLimitMb = null // iOS: not known, not refused
        s.open(Screen.Unmask)
        assertEquals(Screen.Unmask, s.screen)
    }

    /** Check what I wrote: the words, then the check code from the password's copy (masking only). */
    @Test
    fun theCheckedCopyIncludesTheCheckCode() = kotlinx.coroutines.runBlocking {
        val s = AppState()
        s.safetyLevel = SafetyLevel.Careful
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        s.passwordWritten()
        s.password.main.use { ch, n -> for (i in 0 until n) s.password.type(ch[i]) }
        s.submit(this)
        s.job?.join()
        assertEquals(Step.Result, s.step)
        val code = assertNotNull(s.resultCode)
        s.startCheck()
        assertEquals(PwField.Code, s.password.active)
        s.result.forEach { s.check.accept(it) }
        assertTrue(s.checkMismatches().isEmpty())
        assertNull(s.checkCodeMatches())
        code.take(3).forEach { s.password.type(it) }
        assertNull(s.checkCodeMatches()) // not finished
        s.password.type(if (code.last() == 'Z') 'Y' else 'Z')
        assertEquals(false, s.checkCodeMatches())
        assertTrue(s.backLoses)
        s.password.backspace()
        s.password.type(code.last().lowercaseChar()) // as typed: any case
        assertEquals(true, s.checkCodeMatches())
        // Written with a dash or a space: not judged until its 4th code character.
        repeat(4) { s.password.backspace() }
        code.take(2).forEach { s.password.type(it) }
        s.password.type('-')
        s.password.type(code[2])
        assertNull(s.checkCodeMatches()) // "4G-J": 3 code characters
        s.password.type(code[3])
        assertEquals(true, s.checkCodeMatches())
        s.finishCheck()
        assertEquals(Step.Result, s.step)
        assertTrue(s.password.code.isEmpty())
    }



    @Test
    fun changingTheListAsksOnlyWithWordsTyped() {
        val s = AppState()
        s.open(Screen.Mask)
        s.askList(WordList.Spanish)
        assertNull(s.confirm)
        assertEquals(WordList.Spanish, s.phrase.list)
        s.phrase.typeWord("abac")
        assertEquals(1, s.phrase.words.size)
        s.askList(WordList.Italian)
        assertEquals(Confirm.ChangeList(WordList.Italian), s.confirm)
        assertEquals(WordList.Spanish, s.phrase.list)
        s.confirmList()
        assertEquals(WordList.Italian, s.phrase.list)
        assertTrue(s.phrase.words.isEmpty())
        s.wipe()
        assertEquals(WordList.English, s.phrase.list)
    }

    /** Board B40: fewer words than are typed clears the rest, so it asks first. */
    @Test
    fun fewerWordsThanTypedAsksFirst() {
        val s = AppState()
        s.open(Screen.Mask)
        repeat(13) { s.phrase.typeWord("aban") }
        s.askCount(15) // room for all of them: no question
        assertNull(s.confirm)
        assertEquals(15, s.phrase.count)
        s.askCount(12)
        assertEquals(Confirm.ChangeCount(12), s.confirm)
        assertEquals(13, s.phrase.words.size)
        assertEquals("Words 1 to 12 stay. The word after word 12 is cleared.", question(s.confirm!!, s).text)
        s.confirmCount()
        assertNull(s.confirm)
        assertEquals(12, s.phrase.words.size)
        assertEquals(12, s.phrase.count)
    }

    @Test
    fun unmaskingReadsTheCheckCode() {
        val s = AppState()
        s.open(Screen.Unmask)
        s.phrase.chooseList(WordList.French)
        s.phrase.chooseCount(12)
        s.password.type('x')
        assertNull(s.passwordProblem())
        s.password.select(PwField.Code)
        "4g-j8".forEach { s.password.type(it) }
        assertEquals("4GJ8", s.password.checkCode())
        assertNull(s.passwordProblem())
        s.password.type('x')
        assertEquals(T.problemBadCode, s.passwordProblem())
        s.wipe()
        assertTrue(s.password.code.isEmpty())
    }
}

/** The guards from SeedTag: hidden words, what counts as holding secrets, the idle timeout, the veil. */
class GuardsTest {
    // The letters, then a tap on the first suggestion if the word isn't in yet (as a user would).
    private fun PhraseInput.typeWord(w: String) {
        w.forEach { type(it) }
        if (typedLength > 0) accept(suggestions().first())
    }

    @Test
    fun wordsAreHiddenByDefaultAndAfterClearing() {
        val s = AppState()
        assertTrue(s.phrase.hidden)
        assertTrue(s.check.hidden)
        s.phrase.hidden = false
        s.wipe()
        assertTrue(s.phrase.hidden)
    }

    @Test
    fun holdsSecretsWhileAnythingIsTyped() {
        val s = AppState()
        assertFalse(s.holdsSecrets)
        s.open(Screen.Mask)
        assertFalse(s.holdsSecrets)
        s.phrase.type('a') // a single letter of a word is enough
        assertTrue(s.holdsSecrets)
        s.phrase.backspace()
        assertFalse(s.holdsSecrets)
        s.password.type('x')
        assertTrue(s.holdsSecrets)
        s.wipe()
        assertFalse(s.holdsSecrets)
    }

    @Test
    fun idleWarnsThenClears() {
        val s = AppState()
        s.idleWarn()
        assertFalse(s.idleWarning) // nothing to protect: no warning
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        s.phrase.typeWord("aban")
        s.idleWarn()
        assertTrue(s.idleWarning)
        assertEquals(Veil.StillThere, s.veil())
        s.touched() // any touch: still there
        assertFalse(s.idleWarning)
        assertEquals(1, s.phrase.words.size)
        s.idleWarn()
        s.idleTimeout()
        assertFalse(s.holdsSecrets)
        assertEquals(Screen.Home, s.screen)
        assertTrue(s.idleCleared)
        assertEquals(null, s.veil())
        s.open(Screen.Unmask) // the notice goes with the next task
        assertFalse(s.idleCleared)
    }

    /** Owner's decision on B5: longer on the masked result only, where nothing real is on screen. */
    @Test
    fun onlyTheMaskedResultWaitsLonger() {
        val s = AppState()
        for (screen in listOf(Screen.Mask, Screen.Unmask)) for (step in Step.entries) {
            s.open(screen)
            s.step = step
            assertEquals(if (screen == Screen.Mask && step == Step.Result) 11L else 4L, s.idleMinutes, "$screen $step")
        }
        s.open(Screen.Mask)
        s.phrase.type('a')
        s.step = Step.Result
        s.idleWarn()
        s.idleTimeout()
        assertTrue(s.idleCleared)
        assertEquals(11L, s.idleClearedMinutes) // what the start page says
    }

    @Test
    fun pausedVeilsOnlyWithSecrets() {
        val s = AppState()
        s.device.paused = true
        assertEquals(null, s.veil())
        s.open(Screen.Unmask)
        s.password.type('x')
        assertEquals(Veil.Paused, s.veil())
    }

    @Test
    fun secretsOnScreenFollowTheStep() {
        val s = AppState()
        assertFalse(s.secretsOnScreen)
        s.open(Screen.Mask)
        assertTrue(s.wordsOnScreen)
        s.step = Step.Password
        assertFalse(s.wordsOnScreen)
        assertTrue(s.secretsOnScreen)
        s.step = Step.Working
        assertFalse(s.secretsOnScreen)
        s.open(Screen.About)
        assertFalse(s.secretsOnScreen)
    }

    @Test
    fun diceWordsCountFromParanoid() {
        val s = AppState()
        s.open(Screen.Mask)
        val pw = "zoo wrong abandon ability able about above absent"
        pw.forEach { s.password.type(it) }
        // Basic: rated as chosen text, like any other password.
        val chosen = rs.zivke.seedcoy.core.Passphrase.estimateBits(pw.toCharArray(), pw.length, generated = false)
        assertEquals(chosen, s.password.bits(s.diceWords))
        assertTrue(chosen != 88)
        s.safetyLevel = SafetyLevel.Paranoid
        assertEquals(88, s.password.bits(s.diceWords))
        s.adviceOff = true
        assertFalse(s.diceWords)
    }

    @Test
    fun accessibilityNoticeComesBackAfterItWasOff() {
        val d = DeviceState()
        d.accessibilityChanged(true)
        d.speakingHidden = true
        d.accessibilityChanged(true)
        assertTrue(d.speakingHidden)
        d.accessibilityChanged(false)
        assertFalse(d.speakingHidden)
    }

    @Test
    fun radiosSayWhatsStillOn() {
        assertTrue(Radios(airplane = true).offline)
        assertFalse(Radios(airplane = true, wifi = true).offline)
        assertEquals("Wi-Fi and Bluetooth are still on", T.radiosStillOnTitle(wifi = true, bluetooth = true))
        assertEquals("Airplane mode is on, but Bluetooth is on", T.airplaneOnBut(wifi = false, bluetooth = true))
    }
}

/** SeedTag's confirmations, asked in the app's own window: before Back, ✕, Settings or a link loses something. */
class ConfirmTest {
    // The letters, then a tap on the first suggestion if the word isn't in yet (as a user would).
    private fun PhraseInput.typeWord(w: String) {
        w.forEach { type(it) }
        if (typedLength > 0) accept(suggestions().first())
    }

    @Test
    fun backAsksOnlyWhenSomethingWouldBeCleared() {
        val s = AppState()
        assertFalse(s.back()) // the start page: the platform leaves the app
        s.open(Screen.Mask)
        assertTrue(s.back()) // nothing typed: straight back
        assertEquals(Screen.Home, s.screen)
        assertNull(s.confirm)

        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        s.phrase.typeWord("aban")
        assertTrue(s.back())
        assertEquals(Confirm.Back(Step.Phrase), s.confirm)
        assertEquals(Screen.Mask, s.screen) // nothing cleared yet
        assertEquals("Clear the word?", question(s.confirm!!, s).title)
        assertTrue(s.back()) // Back again is Stay
        assertNull(s.confirm)
        assertEquals(1, s.phrase.words.size)
        s.back()
        s.confirmBack()
        assertNull(s.confirm)
        assertEquals(Screen.Home, s.screen)
        assertFalse(s.holdsSecrets)
    }

    /**
     * The password step starts with what the level advises: any password of your own at Basic (and with no advice),
     * a suggestion at Careful, words made with coins or dice from Paranoid on. Switching is always possible, and
     * always asked; from Paranoid on the question says why a suggestion isn't the advice.
     */
    @Test
    fun thePasswordStepStartsWithWhatTheLevelAdvises() {
        fun at(level: SafetyLevel?): AppState = AppState().apply {
            if (level == null) adviceOff = true else safetyLevel = level
            open(Screen.Mask)
            phrase.chooseCount(12)
            repeat(11) { phrase.typeWord("aban") }
            phrase.typeWord("abou")
            toReview()
            phrase.hidden = false
            toPassword()
        }
        for (level in listOf(null, SafetyLevel.Basic, SafetyLevel.Paranoid, SafetyLevel.Maximum)) {
            val s = at(level)
            assertFalse(s.password.generated, "$level")
            s.askNewPassword()
            assertEquals(Confirm.NewPassword, s.confirm, "$level")
            val q = question(s.confirm!!, s)
            assertEquals(level != null && level >= SafetyLevel.Paranoid, q.danger, "$level")
            assertEquals(level != null && level >= SafetyLevel.Paranoid, "coins or dice" in q.text, "$level")
            s.confirmPasswordChoice()
            assertTrue(s.password.generated, "$level")
            s.askOwnPassword()
            s.confirmPasswordChoice()
            assertFalse(s.password.generated, "$level")
        }
        assertTrue(at(SafetyLevel.Careful).password.generated)
        assertEquals(T.adviceAnyPasswordTitle, passwordAdvice(SafetyLevel.Basic)?.title)
        assertEquals(T.adviceOwnWordsTitle, passwordAdvice(SafetyLevel.Paranoid)?.title)
    }

    @Test
    fun backFromThePasswordKeepsTheWords() {
        val s = AppState()
        s.safetyLevel = SafetyLevel.Careful
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        s.back() // the suggested password is on screen: it may be written down already
        assertEquals(Confirm.Back(Step.Password), s.confirm)
        assertEquals(Confirm.Back(Step.Password), s.confirm)
        assertTrue("cross that copy out" in question(s.confirm!!, s).text)
        s.confirmBack()
        assertEquals(Step.Review, s.step)
        assertTrue(s.password.main.isEmpty())
        assertEquals(12, s.phrase.words.size)
    }

    @Test
    fun aQuestionAskedOnOneStepDoesNothingOnAnother() {
        val s = AppState()
        s.open(Screen.Unmask)
        s.phrase.type('a')
        s.back()
        s.step = Step.Check // e.g. moved on meanwhile
        s.confirmBack()
        assertEquals(Step.Check, s.step)
        assertTrue(s.phrase.holdsAny)
    }

    @Test
    fun theCheckedCopyIsLeftWithoutAQuestion() {
        val s = AppState()
        s.open(Screen.Mask)
        s.step = Step.Check
        s.check.chooseCount(12)
        s.check.typeWord("aban")
        s.back()
        assertEquals(Confirm.Back(Step.Check), s.confirm)
        assertEquals("Clear your copy?", question(s.confirm!!, s).title)
        s.confirm = null
        s.finishCheck() // Back to the result, once the copy is complete
        assertEquals(Step.Result, s.step)
        assertNull(s.confirm)
        assertFalse(s.check.holdsAny)
    }

    @Test
    fun closeIsAlwaysAskedWhereItExists() {
        val s = AppState()
        s.askClose()
        assertNull(s.confirm) // iOS: no ✕
        var closed = 0
        s.close = { closed++ }
        s.askClose()
        assertEquals(Confirm.Close, s.confirm)
        assertEquals(0, closed)
        s.confirmClose()
        assertEquals(1, closed)
        assertNull(s.confirm)
    }

    @Test
    fun settingsAskOnlyWhenLeavingClearsSomething() {
        val s = AppState()
        val opened = mutableListOf<SettingsPage>()
        s.openSettings = { opened += it }
        s.askSettings(SettingsPage.Developer)
        assertEquals(listOf(SettingsPage.Developer), opened)
        assertNull(s.confirm)
        s.open(Screen.Unmask)
        s.password.type('x')
        s.askSettings(SettingsPage.Accessibility)
        assertEquals(Confirm.Settings(SettingsPage.Accessibility), s.confirm)
        assertEquals(1, opened.size)
        s.confirmSettings()
        assertEquals(SettingsPage.Accessibility, opened.last())
    }

    @Test
    fun linksAlwaysAskAndSayTheyNeedTheInternet() {
        val s = AppState()
        s.askLink("https://example.org/page")
        val q = question(s.confirm!!, s)
        assertEquals("Open the page", q.action)
        assertTrue("example.org/page on another device" in q.text)
        assertFalse("clears" in q.text)
    }

    @Test
    fun aTypedPasswordIsCheckedAndAlwaysAskedAbout() {
        val s = AppState()
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        s.askOwnPassword()
        assertEquals(Confirm.OwnPassword, s.confirm)
        s.confirmPasswordChoice()
        assertFalse(s.password.generated)
        assertTrue(s.password.main.isEmpty())
        assertEquals(PwField.Main, s.password.active)
        fun typeBoth(p: String) {
            s.password.clear()
            p.forEach { s.password.type(it) }
            s.passwordWritten()
            if (s.password.written) p.forEach { s.password.type(it) }
        }
        typeBoth("zoo  wrong 7") // a word password's spaces don't count; with a digit, they do
        assertFalse(s.password.written) // refused before it's written down, and the message says why
        assertEquals(T.problemStraySpaces, s.error)
        assertTrue(s.passwordProblem()!!.contains("two spaces"))
        typeBoth("zoo  wrong")
        assertEquals(null, s.passwordProblem())
        typeBoth("abandon zoo about")
        assertEquals(listOf(1, 3), s.password.sharedWith(s.phrase.words))
        assertEquals(1, s.passwordStrength()!!.bars)
        typeBoth("We hold these truths to be self-evident, that all men are created equal!")
        assertEquals(2, s.passwordStrength()!!.bars) // long, but typed: never more than fair
        typeBoth("abandon zoo about")
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        s.submit(scope)
        assertEquals(Confirm.UsePassword, s.confirm) // asked, weak or not
        assertEquals("Weak password", question(s.confirm!!, s).title)
        assertEquals(Step.Password, s.step)
        s.confirm = null
        s.askNewPassword() // over a typed password: asks
        assertEquals(Confirm.NewPassword, s.confirm)
        s.confirmPasswordChoice()
        assertTrue(s.password.generated)
        assertEquals(3, s.passwordStrength()!!.bars)
    }

    /** A check code that doesn't match: nothing shown, back to the password, which stays with the code to fix. */
    @Test
    fun aCodeThatDoesntMatchShowsNothingAndKeepsWhatWasTyped() = kotlinx.coroutines.runBlocking {
        val words = List(11) { "abandon" } + "about"
        val pw = "zoo wrong 7"
        val out = Engine.run(words, pw.toCharArray(), masking = true, selfTest = false) { _, _ -> }
        val wrong = (if (out.code!![0] == 'Z') 'Y' else 'Z') + out.code.drop(1)
        val s = AppState()
        s.open(Screen.Unmask)
        s.phrase.chooseCount(12)
        out.words.forEach { s.phrase.accept(it) }
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        pw.forEach { s.password.type(it) }
        s.password.select(PwField.Code)
        wrong.forEach { s.password.type(it) }
        s.submit(this)
        s.job?.join()
        assertEquals(Step.Password, s.step)
        assertEquals(T.errorCodeMismatch, s.error)
        assertTrue(s.result.isEmpty())
        assertNull(s.resultCode)
        assertEquals(pw.length, s.password.main.length)
        assertEquals(wrong, s.password.checkCode())
        // The right code, typed over the wrong one: the real words.
        repeat(4) { s.password.backspace() }
        out.code.forEach { s.password.type(it) }
        s.submit(this)
        s.job?.join()
        assertEquals(Step.Result, s.step)
        assertEquals(words, s.result)
    }

    @Test
    fun anotherPasswordKeepsTheMaskedWords() = kotlinx.coroutines.runBlocking {
        val s = AppState()
        s.open(Screen.Unmask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        "x".forEach { s.password.type(it) }
        s.submit(this)
        s.job?.join()
        assertEquals(Step.Result, s.step)
        s.askRetryPassword()
        assertEquals(Confirm.RetryPassword, s.confirm)
        assertTrue(Confirm.RetryPassword.hidesScreen)
        s.confirmRetryPassword()
        assertEquals(Step.Password, s.step)
        assertTrue(s.result.isEmpty() && s.password.main.isEmpty())
        assertEquals(12, s.phrase.words.size)
    }

    @Test
    fun backStopsTheKeyDerivationEarly() = kotlinx.coroutines.runBlocking {
        val s = AppState()
        s.open(Screen.Unmask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        "x".forEach { s.password.type(it) }
        s.submit(this)
        while (s.progress == 0f) kotlinx.coroutines.delay(1)
        assertTrue(s.back())
        assertEquals(Step.Password, s.step)
        s.job?.join()
        // Argon2id stopped at a segment's end instead of running to the end (12 segments, after the self-test's 12).
        assertTrue(s.progress < 0.5f, "progress ${s.progress}")
        assertTrue(s.result.isEmpty())
    }

    /** An unmask ready to be submitted, with [pw] typed. */
    private fun readyToUnmask(pw: String = "x") = AppState().apply {
        open(Screen.Unmask)
        phrase.chooseCount(12)
        repeat(11) { phrase.typeWord("aban") }
        phrase.typeWord("abou")
        toReview()
        phrase.hidden = false
        toPassword()
        pw.forEach { password.type(it) }
    }

    /** Board B12: the copy a run works on is zeroed however the run ends, also when Back comes before it starts. */
    @Test
    fun thePasswordCopyIsZeroedHoweverTheRunEnds() = kotlinx.coroutines.runBlocking {
        for (cancelFirst in listOf(true, false)) {
            val s = readyToUnmask("zoo wrong 7")
            var copy = CharArray(0)
            s.onPasswordCopy = { copy = it; assertEquals("zoo wrong 7", it.concatToString()) }
            s.submit(this)
            val job = assertNotNull(s.job)
            if (cancelFirst) s.back() // runBlocking hasn't run the job yet
            job.join()
            assertEquals(11, copy.size)
            assertTrue(copy.all { it == '\u0000' }, "cancelFirst $cancelFirst")
            assertEquals(if (cancelFirst) Step.Password else Step.Result, s.step)
        }
    }

    /** Board B20: a second tap starts no second run, and a run left with Back changes nothing afterwards. */
    @Test
    fun onlyTheCurrentRunChangesTheScreen() = kotlinx.coroutines.runBlocking {
        val s = readyToUnmask()
        var copies = 0
        s.onPasswordCopy = { copies++ }
        s.submit(this)
        val first = assertNotNull(s.job)
        s.submit(this) // a second quick tap
        assertEquals(1, copies)
        assertTrue(s.job === first)
        while (s.progress == 0f) kotlinx.coroutines.delay(1)
        s.back()
        s.submit(this)
        val second = assertNotNull(s.job)
        s.back() // before it starts
        s.submit(this)
        val third = assertNotNull(s.job)
        assertFalse(first.isCompleted) // Argon2id still has its memory...
        while (!first.isCompleted) {
            assertEquals(0f, s.progress) // ...so the third waits for it, though the second is already gone
            kotlinx.coroutines.delay(1)
        }
        third.join()
        assertTrue(second.isCancelled && first.isCancelled)
        assertEquals(Step.Result, s.step)
        assertNull(s.error)
        assertEquals(12, s.result.size)
    }

    /**
     * The scope the work ran in ending (the question it was started from closing, as with *Mask with my password*) mustn't
     * leave the screen on Working for good: back to the password, with the password still there, and it says why.
     */
    @Test
    fun workWhoseScopeEndsGoesBackToThePassword() = kotlinx.coroutines.runBlocking {
        val s = AppState()
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        s.confirm = Confirm.OwnPassword
        s.confirmPasswordChoice() // type my own
        "correct horse battery staple".forEach { s.password.type(it) }
        s.passwordWritten()
        "correct horse battery staple".forEach { s.password.type(it) }
        val question = kotlinx.coroutines.CoroutineScope(coroutineContext + kotlinx.coroutines.Job(coroutineContext[kotlinx.coroutines.Job]))
        s.submit(question, ownConfirmed = true)
        assertEquals(Step.Working, s.step)
        while (s.progress == 0f) kotlinx.coroutines.delay(1)
        question.coroutineContext[kotlinx.coroutines.Job]!!.cancel() // the question closes
        s.job?.join()
        assertEquals(Step.Password, s.step)
        assertEquals(T.errorInterrupted, s.error)
        assertTrue(!s.password.main.isEmpty())
        assertTrue(s.result.isEmpty())
    }

    @Test
    fun everyLicenceIsShownWithWhatItCovers() {
        // LicenseTexts is generated from LICENSES/: a licence file added there must be listed in the app too.
        assertEquals(LicenseTexts.byId.keys, LICENSE_USES.map { it.first }.toSet())
        assertTrue(LicenseTexts.byId.getValue("GPL-3.0-or-later").startsWith("GNU GENERAL PUBLIC LICENSE") ||
            "GNU GENERAL PUBLIC LICENSE" in LicenseTexts.byId.getValue("GPL-3.0-or-later"))
        val s = AppState()
        s.open(Screen.About)
        s.screen = Screen.Licenses
        assertTrue(s.back())
        assertEquals(Screen.About, s.screen)
    }

    @Test
    fun technicalDetailsStartOffAndOutliveAWipe() {
        val s = AppState()
        assertFalse(s.technical)
        s.technical = true
        s.open(Screen.Mask)
        s.wipe()
        assertTrue(s.technical) // a choice, not a secret: kept until Seedcoy closes, never stored
    }

    @Test
    fun unmaskingHintsAtWordsOffTheList() {
        val s = AppState()
        s.open(Screen.Unmask)
        "zoo wrong abandn ability".forEach { s.password.type(it) }
        assertEquals(listOf(3), s.password.offListWords())
        assertEquals("Word 3", T.positions(listOf(3)))
        assertEquals("Words 1, 3 and 4", T.positions(listOf(1, 3, 4)))
    }

    @Test
    fun reviewComesBeforeThePasswordAndFixesAWord() {
        val s = AppState()
        s.open(Screen.Unmask)
        s.phrase.chooseCount(12)
        s.toReview() // not complete: stays
        assertEquals(Step.Phrase, s.step)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        assertEquals(Step.Review, s.step)
        assertTrue(s.wordsOnScreen)
        assertTrue(s.back()) // back to the words, no question: they're kept
        assertNull(s.confirm)
        assertEquals(Step.Phrase, s.step)
        assertEquals(12, s.phrase.words.size)
        s.toReview()
        s.fixWord(4)
        assertEquals(Step.Phrase, s.step)
        assertEquals(4, s.phrase.cursor)
    }

    @Test
    fun theScreenIsHiddenBehindEveryQuestionButClose() {
        assertTrue(Confirm.Back(Step.Result).hidesScreen)
        assertTrue(Confirm.Settings(SettingsPage.Developer).hidesScreen)
        assertTrue(Confirm.Link("https://example.org").hidesScreen)
        assertFalse(Confirm.Close.hidesScreen) // it says to write down what's on screen first
    }

    @Test
    fun aWipeClosesTheQuestion() {
        val s = AppState()
        s.open(Screen.Mask)
        s.phrase.type('a')
        s.back()
        s.idleWarn()
        s.idleTimeout()
        assertNull(s.confirm)
    }
}
