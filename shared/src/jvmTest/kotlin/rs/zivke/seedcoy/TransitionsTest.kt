// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

package rs.zivke.seedcoy

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.runBlocking
import rs.zivke.seedcoy.core.WordList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every transition that shrinks what a screen shows, on every screen it can happen on: drawn, the transition, every
 * semantics node read (a screen reader would), drawn again. Done crashed this way once, when the word grid's
 * screen-reader text indexed a list a wipe had just emptied (DoneTest); this makes "safe because of a guard"
 * something a test enforces for every such transition.
 */
class TransitionsTest {
    private fun controller(): AppController = AppController().also { it.close = {} }

    private fun AppState.typePhrase(n: Int) {
        phrase.chooseCount(n)
        repeat(n - 1) { "aban".forEach { c -> phrase.type(c) }; phrase.accept("abandon") }
        // 12 words end in "about", 24 in "art": both valid.
        val last = if (n == 12) "about" else "art"
        last.take(3).forEach { phrase.type(it) }
        if (phrase.typedLength > 0) phrase.accept(last)
    }

    private fun AppState.toResult(mask: Boolean) {
        open(if (mask) Screen.Mask else Screen.Unmask)
        typePhrase(12)
        toReview()
        phrase.hidden = false
        toPassword()
        "zoo wrong 7".forEach { password.type(it) }
        if (mask) {
            passwordWritten()
            "zoo wrong 7".forEach { password.type(it) }
        }
        runBlocking {
            submit(this, ownConfirmed = true)
            job?.join()
        }
        assertEquals(Step.Result, step)
        resultHidden = false
    }

    /** The scenes, each a name and how to reach it. */
    private val scenes: Map<String, (AppState) -> Unit> = mapOf(
        "phrase-24" to { s -> s.open(Screen.Mask); s.phrase.hidden = false; s.typePhrase(24) },
        "phrase-typing" to { s -> s.open(Screen.Unmask); s.phrase.hidden = false; s.typePhrase(12); s.phrase.select(3); "ab".forEach { s.phrase.type(it) } },
        "review" to { s -> s.open(Screen.Mask); s.typePhrase(12); s.toReview(); s.phrase.hidden = false },
        "password" to { s -> s.open(Screen.Unmask); s.typePhrase(12); s.toReview(); s.phrase.hidden = false; s.toPassword(); "zoo".forEach { s.password.type(it) } },
        "result-masked" to { s -> s.toResult(mask = true) },
        "result-unmasked" to { s -> s.toResult(mask = false) },
        "check" to { s ->
            s.toResult(mask = true)
            s.startCheck()
            s.check.hidden = false
            s.result.take(5).forEach { s.check.accept(it) }
        },
    )

    /** The transitions, each a name and what it does; one that doesn't apply to a scene does nothing there. */
    private val transitions: Map<String, (AppState) -> Unit> = mapOf(
        "wipe" to { s -> s.wipe() },
        "idle timeout" to { s -> s.idleTimeout() },
        "back, confirmed" to { s -> if (s.back()) s.confirmBack() },
        "retry password" to { s -> s.askRetryPassword(); s.confirmRetryPassword() },
        "finish check" to { s -> s.finishCheck() },
        "24 to 12 words" to { s -> if (s.step == Step.Phrase) s.phrase.chooseCount(12) },
        "another list" to { s -> s.askList(WordList.French); s.confirmList() },
        "backspace" to { s -> s.phrase.backspace(); s.check.backspace() },
    )

    private fun readEverything(scene: ImageComposeScene): Int {
        var n = 0
        fun walk(node: SemanticsNode) {
            node.config.forEach { (_, value) -> value.toString() } // what a screen reader reads, every property
            n++
            node.children.forEach(::walk)
        }
        scene.semanticsOwners.forEach { walk(it.unmergedRootSemanticsNode); walk(it.rootSemanticsNode) }
        return n
    }

    @Test
    fun everyShrinkingTransitionDrawsAndReadsWithoutACrash() {
        var runs = 0
        for ((sceneName, reach) in scenes) {
            for ((transitionName, apply) in transitions) {
                val c = controller()
                reach(c.state)
                val scene = ImageComposeScene(824, 1784, Density(2f)) { App(c) }
                try {
                    scene.render(0).close()
                    scene.render(500_000_000).close()
                    assertTrue(readEverything(scene) > 0)
                    apply(c.state)
                    // Read before the next frame too: the crash came from semantics read between a change and a draw.
                    readEverything(scene)
                    scene.render(600_000_000).close()
                    readEverything(scene)
                    scene.render(1_200_000_000).close()
                    readEverything(scene)
                    runs++
                } catch (e: Throwable) {
                    throw AssertionError("$sceneName, then $transitionName: ${e::class.simpleName}: ${e.message}", e)
                } finally {
                    scene.close()
                }
            }
        }
        assertEquals(scenes.size * transitions.size, runs)
    }

    /** The memory check on screen: no Mask or Unmask to tap, and the notice says why. */
    @Test
    fun aPhoneWithTooLittleMemoryShowsNoMaskOrUnmask() {
        val c = controller()
        c.state.device.memoryLimitMb = 256
        val scene = ImageComposeScene(824, 1784, Density(2f)) { App(c) }
        try {
            scene.render(0).close()
            val said = ArrayList<String>()
            fun walk(node: SemanticsNode) {
                node.config.forEach { (_, value) -> said += value.toString() }
                node.children.forEach(::walk)
            }
            scene.semanticsOwners.forEach { walk(it.unmergedRootSemanticsNode) }
            val all = said.joinToString("\n")
            assertTrue(T.unsupportedTitle in all)
            assertTrue(T.maskTitle !in all && T.unmaskTitle !in all, "Mask or Unmask is on screen")
        } finally {
            scene.close()
        }
    }
}
