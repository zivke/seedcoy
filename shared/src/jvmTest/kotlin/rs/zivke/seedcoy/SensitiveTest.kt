// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

package rs.zivke.seedcoy

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Every node that shows or speaks a word of the phrase is marked sensitive. On Android 14+ Compose flags a node's
 * accessibility events and info by the node's own isSensitiveData, not the window's, so a node without it would hand
 * the words to accessibility services that aren't tools.
 */
class SensitiveTest {
    private fun nodes(scene: ImageComposeScene): List<SemanticsNode> {
        val out = ArrayList<SemanticsNode>()
        // As Android's accessibility layer: below a node that clears its descendants' semantics, nothing is exposed.
        fun walk(n: SemanticsNode) {
            out += n
            if (!n.config.isClearingSemantics) n.children.forEach(::walk)
        }
        scene.semanticsOwners.forEach { walk(it.unmergedRootSemanticsNode) }
        return out
    }

    private fun SemanticsNode.said(): List<String> =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

    /** The nodes that say any of [words], as a whole word, and aren't sensitive. */
    private fun leaks(c: AppController, words: Set<String>): List<String> {
        val scene = ImageComposeScene(824, 1784, Density(2f)) { App(c) }
        try {
            scene.render(0).close()
            scene.render(500_000_000).close()
            val all = nodes(scene)
            // A word on its own (a suggestion, a cell's text) or as a cell speaks it ("word 3, zoo"); not a word that
            // happens to be in advice text.
            val saying = all.filter { n ->
                n.said().any { s -> s.trim() in words || words.any { w -> s.endsWith(", $w") } }
            }
            assertTrue(saying.isNotEmpty(), "nothing on screen says a word: the test checks nothing")
            return saying.filter { it.config.getOrNull(SemanticsProperties.IsSensitiveData) != true }
                .map { it.said().joinToString(" | ") }
        } finally {
            scene.close()
        }
    }

    @Test
    fun theWordsBeingTypedAndSuggestedAreSensitive() {
        val c = AppController()
        c.close = {}
        val s = c.state
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        s.phrase.hidden = false
        "zoo".forEach { s.phrase.type(it) } // in by itself
        "wron".forEach { s.phrase.type(it) }
        s.phrase.accept("wrong")
        "ab".forEach { s.phrase.type(it) } // suggestions: "abandon", "ability", ...
        assertEquals(emptyList(), leaks(c, setOf("zoo", "wrong", "abandon", "ability", "ab")))
    }

    @Test
    fun theResultsWordsAreSensitive() {
        val c = AppController()
        c.close = {}
        val s = c.state
        s.open(Screen.Mask)
        s.phrase.chooseCount(12)
        repeat(11) { "aban".forEach { s.phrase.type(it) }; s.phrase.accept("abandon") }
        "abou".forEach { s.phrase.type(it) }; s.phrase.accept("about")
        s.toReview()
        s.phrase.hidden = false
        s.toPassword()
        "zoo wrong 7".forEach { s.password.type(it) }
        s.passwordWritten()
        "zoo wrong 7".forEach { s.password.type(it) }
        runBlocking {
            s.submit(this, ownConfirmed = true) // past *Use your own password?*
            s.job?.join()
        }
        assertEquals(Step.Result, s.step)
        s.resultHidden = false
        assertEquals(emptyList(), leaks(c, s.result.toSet()))
        // The check code, spoken a character at a time ("check code, 7 K 3 Q").
        val spoken = T.checkCodeSpoken(assertNotNull(s.resultCode))
        assertEquals(emptyList(), leaks(c, setOf(spoken)))
    }

    /** The password step: what's typed, shown or suggested, and every key of the password keyboard. */
    @Test
    fun thePasswordStepIsSensitive() {
        val c = AppController()
        c.close = {}
        val s = c.state
        s.open(Screen.Unmask)
        s.step = Step.Password
        "zoo wron".forEach { s.password.type(it) }
        assertEquals(emptyList(), leaks(c, setOf("wrong", T.charactersHidden(8)) + ('a'..'z').map { "$it" } + T.keySpace))
        // A suggested password on screen, word by word.
        s.open(Screen.Mask)
        s.step = Step.Password
        s.password.confirming = true
        s.password.generate(emptySet())
        assertEquals(emptyList(), leaks(c, s.password.suggestedWords().toSet()))
    }
}
