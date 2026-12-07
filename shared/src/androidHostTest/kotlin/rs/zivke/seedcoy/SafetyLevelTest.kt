// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The safety levels (from SeedTag): consistent, and the same as SAFETY-LEVELS.md's table. JVM only: it reads the file. */
class SafetyLevelTest {
    /** Each level has everything the one below has, except the steps it does differently. */
    @Test
    fun eachLevelIncludesTheOneBelow() {
        for ((lower, higher) in SafetyLevel.entries.zipWithNext()) {
            val dropped = lower.steps - higher.steps.toSet()
            for (step in dropped) {
                assertTrue(step in SafetyStep.REPLACED, "$higher drops $step")
                assertTrue(higher.has(SafetyStep.REPLACED.getValue(step)), "$higher replaces $step")
            }
            assertTrue((higher.steps - lower.steps.toSet()).isNotEmpty(), "$higher adds something")
        }
        // Every step is on some level, and the replaced ones and their replacements never meet.
        assertEquals(SafetyStep.entries.toSet(), SafetyLevel.entries.flatMap { it.steps }.toSet())
        for (level in SafetyLevel.entries) {
            for ((old, new) in SafetyStep.REPLACED) assertTrue(!(level.has(old) && level.has(new)))
        }
        assertEquals(SafetyLevel.Basic, SafetyLevel.DEFAULT)
    }

    /** SAFETY-LEVELS.md's table says the same, row for row: the app and the printed sheet never disagree. */
    @Test
    fun theSheetsTableMatches() {
        val sheet = File("../SAFETY-LEVELS.md").readLines()
        val table = sheet.dropWhile { it != "## At a glance" }.drop(1).dropWhile { !it.startsWith("|") }
            .takeWhile { it.startsWith("|") }
            .drop(2) // header and separator
            .map { row -> row.trim('|').split("|").map { it.trim() } }
            .filter { cells -> cells.drop(1).any { it.isNotEmpty() } } // not a section heading
        assertEquals(SafetyStep.entries.size, table.size)
        for ((step, cells) in SafetyStep.entries.zip(table)) {
            val ticks = cells.drop(1).map { it == "✓" }
            assertEquals(SafetyLevel.entries.map { it.has(step) }, ticks, "${cells[0]} ($step)")
        }
    }

    /** The advice follows the level: none with No advice, more with each level, the dice password only from Paranoid. */
    @Test
    fun adviceFollowsTheLevel() {
        assertTrue(checklist(null, canClose = true).isEmpty())
        assertTrue(nextSteps(null, canClose = true).isEmpty())
        for ((lower, higher) in SafetyLevel.entries.zipWithNext()) {
            assertTrue(checklist(higher, true).size >= checklist(lower, true).size, "$higher")
            assertTrue(nextSteps(higher, true).size >= nextSteps(lower, true).size, "$higher")
        }
        assertEquals(null, passwordAdvice(SafetyLevel.Careful))
        assertTrue(passwordAdvice(SafetyLevel.Paranoid) != null)
        // No ✕ on iOS: the advice doesn't mention it there.
        for (level in SafetyLevel.entries) {
            assertTrue((checklist(level, false) + nextSteps(level, false)).none { "✕" in it.text }, "$level")
        }
    }
}
