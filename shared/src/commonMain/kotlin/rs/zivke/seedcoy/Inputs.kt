// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.zivke.seedcoy.core.Bip39

/** The word count, then the words in a numbered grid; the word being typed is highlighted. */
@Composable
internal fun PhraseEditor(input: PhraseInput, countLocked: Boolean = false) {
    if (!countLocked) {
        Text("How many words?", style = MaterialTheme.typography.titleSmall)
        Segmented(
            Bip39.validWordCounts.map { "$it" },
            selected = Bip39.validWordCounts.indexOf(input.count),
            spoken = { "${Bip39.validWordCounts[it]} words" },
        ) { input.chooseCount(Bip39.validWordCounts[it]) }
    }
    // While the words are hidden, so are the letters being typed: a dot each. The suggestions below still show the
    // candidates for them, which is what makes four letters enough.
    WordGrid(
        count = input.count,
        word = { i ->
            when {
                i == input.cursor -> (if (input.hidden) "•".repeat(input.typedLength) else input.typedText()) + "▏"
                i < input.words.size -> if (input.hidden) HIDDEN_WORD else input.words[i]
                else -> ""
            }
        },
        spoken = { i ->
            when {
                i == input.cursor && input.hidden -> "word ${i + 1}, typing, " + letters(input.typedLength) + ", hidden"
                i == input.cursor -> "word ${i + 1}, typing, " + input.typedText().ifEmpty { "empty" }
                i < input.words.size -> if (input.hidden) "word ${i + 1}, hidden" else "word ${i + 1}, ${input.words[i]}"
                else -> "word ${i + 1}, empty"
            }
        },
        highlighted = input.cursor,
        onTap = { input.select(it) },
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${input.words.size} of ${input.count}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        ShowWordsButton(input.hidden) { input.hidden = !input.hidden }
    }
    input.error()?.let { Notice("$it Tap a word to retype it.", NoticeKind.Error) }
}

/** The letter keypad with its suggestions, for [PhraseEditor]. */
@Composable
internal fun PhraseKeyboard(input: PhraseInput) {
    Suggestions(input.suggestions()) { input.accept(it) }
    Keypad(onLetter = { input.type(it) }, onBackspace = { input.backspace() })
}

/** What a hidden word shows: always the same length, so the dots don't tell how long the word is. */
internal const val HIDDEN_WORD = "•••••"

/** "3 letters", for a screen reader: a hidden word being typed is read by its length only. */
internal fun letters(n: Int): String = if (n == 1) "1 letter" else "$n letters"

/** A finished list of words (the result) as [WordGrid] shows it: dots for all of them while [hidden]. */
@Composable
internal fun WordGrid(count: Int, word: (Int) -> String, hidden: Boolean) {
    WordGrid(
        count = count,
        word = { if (hidden) HIDDEN_WORD else word(it) },
        spoken = { if (hidden) "word ${it + 1}, hidden" else "word ${it + 1}, ${word(it)}" },
    )
}

/**
 * Words in a numbered grid, each cell exactly [word] and, for a screen reader, exactly [spoken] (a hidden word is
 * never spelled out). [onTap], if given, selects a position.
 *
 * Three to a row, or fewer when the longest BIP39 word wouldn't fit whole in a cell (a large font): a word cut short
 * on screen could be written down cut short.
 */
@Composable
internal fun WordGrid(
    count: Int,
    word: (Int) -> String,
    spoken: (Int) -> String,
    highlighted: Int = -1,
    onTap: ((Int) -> Unit)? = null,
    /** What a tap does, for a screen reader ("Double-tap to …"). */
    tapLabel: String = "type this word",
) {
    val c = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The widest cell: the number of the last position and 8 letters (the longest BIP39 word) in the monospace font,
    // at the current font size. A word being typed is shorter: 4 letters always pick a word, which then shows whole.
    val numberWidth = with(density) {
        maxOf(22.dp, measurer.measure("$count", TextStyle(fontSize = 12.sp)).size.width.toDp() + 8.dp)
    }
    val cellWidth = with(density) {
        measurer.measure("mmmmmmmm", WORD_STYLE, softWrap = false).size.width.toDp()
    } + numberWidth + 16.dp
    BoxWithConstraints {
    val columns = (3 downTo 1).first { n -> n == 1 || cellWidth * n + 6.dp * (n - 1) <= maxWidth }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in 0 until (count + columns - 1) / columns) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0 until columns) {
                    val i = row * columns + col
                    if (i >= count) {
                        Spacer(Modifier.weight(1f))
                        continue
                    }
                    val w = word(i)
                    val active = i == highlighted
                    Row(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) c.primaryContainer else c.surfaceContainer)
                            .border(1.dp, if (active) c.primary else Color.Transparent, RoundedCornerShape(8.dp))
                            .then(if (onTap != null) Modifier.clickable(role = Role.Button, onClickLabel = tapLabel) { onTap(i) } else Modifier)
                            .clearAndSetSemantics { contentDescription = spoken(i) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${i + 1}",
                            fontSize = 12.sp,
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.width(numberWidth),
                        )
                        Text(
                            w,
                            style = WORD_STYLE,
                            color = if (active) c.onPrimaryContainer else c.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
    }
}

/** A word in [WordGrid]: monospace, so the letters line up with the written copy's. */
private val WORD_STYLE = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 15.sp)

/**
 * Shows a password; it's never an editable text field, so the system keyboard can't open and there's nothing
 * to copy, paste or autofill. Masked by default; [revealDefault] for a suggested password the user must read.
 */
@Composable
internal fun SecretField(
    label: String,
    password: PasswordInput,
    field: PwField,
    revealDefault: Boolean,
) {
    var reveal by remember(revealDefault) { mutableStateOf(revealDefault) }
    val active = password.active == field
    val c = MaterialTheme.colorScheme
    @Suppress("UNUSED_VARIABLE")
    val redraw = password.version // read, so an edit redraws the field
    val chars = password.field(field)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) c.primary else c.onSurfaceVariant)
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(c.surfaceContainer)
                .border(if (active) 1.5.dp else 1.dp, if (active) c.primary else c.outlineVariant, RoundedCornerShape(8.dp))
                .semantics { if (active) stateDescription = "typing here" }
                .clickable(onClickLabel = "type here") { password.select(field) }
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shown = if (reveal) chars.reveal() else "•".repeat(chars.length)
            Text(
                shown + if (active) "▏" else "",
                fontFamily = FontFamily.Monospace,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp)
                    .then(if (reveal) Modifier else Modifier.clearAndSetSemantics { contentDescription = "${chars.length} characters, hidden" }),
            )
            TextButton(onClick = { reveal = !reveal }) { Text(if (reveal) "Hide" else "Show") }
        }
    }
}

/** The password keyboard with BIP39 completions (a suggested password is BIP39 words). */
@Composable
internal fun PasswordKeyboard(password: PasswordInput) {
    @Suppress("UNUSED_VARIABLE")
    val redraw = password.version
    Suggestions(password.suggestions()) { password.complete(it) }
    TextKeyboard(onChar = { password.type(it) }, onBackspace = { password.backspace() })
}

/** A notice without a title: [NoticeCard] with its kind's icon. */
@Composable
internal fun Notice(text: String, kind: NoticeKind = NoticeKind.Info, title: String? = null) {
    NoticeCard(kind, title, text)
}

/** *Show words* / *Hide words*, with an eye. */
@Composable
internal fun ShowWordsButton(hidden: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(if (hidden) Icons.Eye else Icons.EyeOff, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (hidden) "Show words" else "Hide words")
    }
}
