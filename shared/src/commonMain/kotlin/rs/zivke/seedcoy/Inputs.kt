// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.zivke.seedcoy.core.Bip39

/** The word count, then the words in a numbered grid; the word being typed is highlighted. */
@Composable
internal fun PhraseEditor(input: PhraseInput, countLocked: Boolean = false) {
    if (!countLocked) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Words:", style = MaterialTheme.typography.labelLarge)
            for (n in Bip39.validWordCounts) {
                FilterChip(
                    selected = input.count == n,
                    onClick = { input.chooseCount(n) },
                    label = { Text("$n") },
                )
            }
        }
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
        TextButton(onClick = { input.hidden = !input.hidden }) { Text(if (input.hidden) "Show words" else "Hide words") }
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
 * Words in a numbered grid, three to a row, each cell exactly [word] and, for a screen reader, exactly [spoken] (a
 * hidden word is never spelled out). [onTap], if given, selects a position.
 */
@Composable
internal fun WordGrid(
    count: Int,
    word: (Int) -> String,
    spoken: (Int) -> String,
    highlighted: Int = -1,
    onTap: ((Int) -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in 0 until (count + 2) / 3) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0 until 3) {
                    val i = row * 3 + col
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
                            .then(if (onTap != null) Modifier.clickable(role = Role.Button) { onTap(i) } else Modifier)
                            .clearAndSetSemantics { contentDescription = spoken(i) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${i + 1}",
                            fontSize = 12.sp,
                            color = c.onSurfaceVariant,
                            modifier = Modifier.width(22.dp),
                        )
                        Text(
                            w,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = if (active) c.onPrimaryContainer else c.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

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
                .clickable(onClickLabel = "type here") { password.active = field }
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

internal enum class NoticeKind { Info, Warning, Error, Success }

/** Background and text colour of a notice of [kind]. */
@Composable
internal fun noticeColors(kind: NoticeKind): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    return when (kind) {
        NoticeKind.Info -> c.surfaceContainerHigh to c.onSurface
        NoticeKind.Warning -> c.tertiaryContainer to c.onTertiaryContainer
        NoticeKind.Error -> c.errorContainer to c.onErrorContainer
        NoticeKind.Success -> c.primaryContainer to c.onPrimaryContainer
    }
}

@Composable
internal fun Notice(text: String, kind: NoticeKind = NoticeKind.Info) {
    val (bg, fg) = noticeColors(kind)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(bg).padding(12.dp)) {
        Text(text, color = fg, style = MaterialTheme.typography.bodyMedium)
    }
}
