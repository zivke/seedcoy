// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every text the app shows comes from [Texts], so a translation covers all of it. JVM only: it reads the sources. */
class TextsTest {
    /** No sentence is left in the code: a string literal of two or more words belongs in Texts.kt. */
    @Test
    fun noSentenceOutsideTheCatalogue() {
        val literal = Regex(""""(?:[^"\\$]|\\.|\$(?!\{)|\$\{[^}]*})*"""")
        val sentence = Regex("""[A-Za-z]{2,}[,.:;?!]?\s+[A-Za-z]{2,}""")
        val allowed = listOf("python3 ") // commands, typed as they are in any language
        val found = File("src/commonMain/kotlin/rs/zivke/seedcoy").listFiles()!!
            .filter { it.name.endsWith(".kt") && it.name != "Texts.kt" }
            .flatMap { file ->
                file.readLines().withIndex()
                    .filterNot { (_, line) -> line.trimStart().let { it.startsWith("*") || it.startsWith("/") } }
                    .flatMap { (i, line) ->
                        literal.findAll(line.substringBefore(" // ")).map { it.value.trim('"') }
                            .filter { sentence.containsMatchIn(it) && allowed.none(it::startsWith) }
                            .map { "${file.name}:${i + 1}: $it" }
                    }
            }
        assertEquals(emptyList(), found)
    }

    /** A translation needs to override only what it translates; the rest stays English. */
    @Test
    fun aTranslationOverridesWhatItTranslates() {
        val german = object : Texts() {
            override val back = "Zurück"
            override fun wordCount(n: Int) = "$n Wörter"
        }
        assertEquals("Zurück", german.back)
        assertEquals("12 Wörter", german.wordCount(12))
        assertEquals(Texts().closeSeedcoy, german.closeSeedcoy)
        assertTrue(T.back.isNotEmpty())
    }
}
