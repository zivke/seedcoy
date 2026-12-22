// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

package rs.zivke.seedcoy

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * *Done: clear everything* on the result, and a wipe on the review step (Back, the idle timeout, leaving the app):
 * the screen must go to the start page without a crash. The word grid's screen-reader text is read again after the
 * words are gone and before the screen changes; an index into the emptied list crashed the app, which looked like
 * Done closing it.
 */
class DoneTest {
    private fun result(mask: Boolean): AppController {
        val c = AppController()
        c.close = {}
        val s = c.state
        s.safetyLevel = SafetyLevel.Careful
        s.open(if (mask) Screen.Mask else Screen.Unmask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        if (mask) {
            s.passwordWritten()
            s.password.main.use { ch, n -> for (i in 0 until n) s.password.type(ch[i]) }
        } else {
            "zoo wrong".forEach { s.password.type(it) }
        }
        runBlocking { s.submit(this); s.job?.join() }
        assertEquals(Step.Result, s.step)
        return c
    }

    private fun wipeWhileDrawn(c: AppController) {
        val scene = ImageComposeScene(824, 1784, Density(2f)) { App(c) }
        try {
            scene.render(0).close()
            scene.render(500_000_000).close()
            c.state.wipe() // what Done does, and leaving the app
            scene.render(600_000_000).close()
            scene.render(1_200_000_000).close()
            assertEquals(Screen.Home, c.state.screen)
        } finally {
            scene.close()
        }
    }

    @Test
    fun aWipeOnTheReviewStepGoesHome() {
        val c = AppController()
        c.close = {}
        val s = c.state
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { s.phrase.typeWord("aban") }
        s.phrase.typeWord("abou")
        s.toReview()
        s.phrase.hidden = false
        assertEquals(Step.Review, s.step)
        wipeWhileDrawn(c)
    }

    @Test
    fun doneGoesHome() {
        for (mask in listOf(true, false)) {
            wipeWhileDrawn(result(mask))
        }
    }
}

private fun PhraseInput.typeWord(w: String) {
    w.forEach { type(it) }
    if (typedLength > 0) accept(suggestions().first())
}
