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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isSensitiveData
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.zivke.seedcoy.core.Bip39
import rs.zivke.seedcoy.core.WordList

/**
 * The word count and the word list, then the words in a numbered grid; the word being typed is highlighted. A check
 * of a copy ([countLocked]) has both fixed. [onList] picks another list (asked first if it clears words).
 */
@Composable
internal fun PhraseEditor(
    input: PhraseInput,
    countLocked: Boolean = false,
    onCount: (Int) -> Unit = { input.chooseCount(it) },
    onList: ((WordList) -> Unit)? = null,
) {
    if (!countLocked) {
        Text(T.howManyWords, style = MaterialTheme.typography.titleSmall)
        Segmented(
            Bip39.validWordCounts.map { "$it" },
            selected = Bip39.validWordCounts.indexOf(input.count),
            spoken = { T.wordCount(Bip39.validWordCounts[it]) },
        ) { onCount(Bip39.validWordCounts[it]) }
        if (onList != null) WordListChooser(input.list, onList)
    }
    // While the words are hidden, so are the letters being typed: a dot each. The suggestions below still show the
    // candidates for them, to tap.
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
                i == input.cursor && input.hidden -> T.wordTypingHidden(i + 1, input.typedLength)
                i == input.cursor -> T.wordTyping(i + 1, input.typedText())
                i < input.words.size -> T.wordSpoken(i + 1, if (input.hidden) null else input.words[i])
                else -> T.wordEmpty(i + 1)
            }
        },
        highlighted = input.cursor,
        onTap = { input.tap(it) },
        letters = input.list.longest,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (input.words.isNotEmpty() && !input.retyping) T.wrongWordTapIt else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        ShowWordsButton(input.hidden) { input.hidden = !input.hidden }
    }
    // Checking a copy, the keypad (and [WordStatus] with it) goes once all the words are in.
    if (countLocked) input.error()?.let { Notice(T.phraseErrorRetype(it), NoticeKind.Error) }
}

/**
 * Where the typing is, right above the keypad, so it's in view whatever the words above are scrolled to (from SeedTag).
 * Announced as it changes, and never naming a word: one is given by its number.
 */
@Composable
private fun WordStatus(input: PhraseInput) {
    val c = MaterialTheme.colorScheme
    val error = input.error()
    val (text, color) = when {
        input.needsTap -> T.alreadyAWord to c.primary
        input.retyping -> T.typingAgain(input.cursor + 1) to c.primary
        error != null -> T.phraseErrorRetype(error) to c.error
        else -> T.wordsOf(input.words.size, input.count) to c.onSurfaceVariant
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            modifier = Modifier.weight(1f).padding(vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (input.retyping) TextButton(onClick = { input.keep() }) { Text(T.keepIt) }
    }
}

/**
 * The phrase's BIP39 list: one line ("Word list: English", *Change*), and the six lists when opened. Most phrases are
 * English, so it stays out of the way until asked for.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordListChooser(list: WordList, onList: (WordList) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            T.wordListLine(list.title),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = { open = !open }) { Text(if (open) T.hide else T.changeList) }
    }
    if (open) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (l in WordList.entries) {
                FilterChip(selected = l == list, onClick = { onList(l) }, label = { Text(l.title) })
            }
        }
        Text(
            T.wordListNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The letter keypad with its status line and suggestions, for [PhraseEditor], as in SeedTag: tap a suggestion to enter
 * the word. A letter that starts no word is ignored, without a buzz; a held ⌫ deletes letters of this word only.
 */
@Composable
internal fun PhraseKeyboard(input: PhraseInput) {
    WordStatus(input)
    Suggestions(input.suggestions()) { input.pick(it) }
    Keypad(
        onLetter = { input.type(it) },
        onBackspace = { input.backspace() },
        onBackspaceHeld = { input.backspaceLetter() },
    )
}

/** What a hidden word shows: always the same length, so the dots don't tell how long the word is. */
internal const val HIDDEN_WORD = "•••••"

/** A finished list of words (the result) as [WordGrid] shows it: dots for all of them while [hidden]. */
@Composable
internal fun WordGrid(count: Int, word: (Int) -> String, hidden: Boolean, letters: Int = WordList.English.longest) {
    WordGrid(
        count = count,
        word = { if (hidden) HIDDEN_WORD else word(it) },
        spoken = { T.wordSpoken(it + 1, if (hidden) null else word(it)) },
        letters = letters,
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
    tapLabel: String = T.tapTypeWord,
    /** The longest word that can show, in letters: the list's (9 in Italian, 8 in the others). */
    letters: Int = WordList.English.longest,
) {
    val c = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The widest cell: the number of the last position and the list's longest word in the monospace font, at the
    // current font size (an accent takes no room of its own). A word being typed is never longer: letters that start
    // no word of the list are refused.
    val numberWidth = with(density) {
        maxOf(22.dp, measurer.measure("$count", TextStyle(fontSize = 12.sp)).size.width.toDp() + 8.dp)
    }
    val cellWidth = with(density) {
        measurer.measure("m".repeat(letters), WORD_STYLE, softWrap = false).size.width.toDp()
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
                    // The word being typed stays in view as the phrase grows (not the first: that would scroll the
                    // intro away as the step opens).
                    val view = remember { BringIntoViewRequester() }
                    var height by remember { mutableIntStateOf(0) }
                    if (active && i > 0) LaunchedEffect(Unit) {
                        withFrameNanos {} // once it's laid out: before that there's nothing to scroll to
                        // The space of a row above and below too: the edges fade.
                        view.bringIntoView(Rect(0f, -height.toFloat(), 1f, 2f * height))
                    }
                    Row(
                        Modifier.weight(1f)
                            .bringIntoViewRequester(view)
                            .onSizeChanged { height = it.height }
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) c.primaryContainer else c.surfaceContainer)
                            .border(1.dp, if (active) c.primary else Color.Transparent, RoundedCornerShape(8.dp))
                            .then(if (onTap != null) Modifier.clickable(role = Role.Button, onClickLabel = tapLabel) { onTap(i) } else Modifier)
                            // Sensitive: on Android 14+, Compose marks a node's events and info for accessibility
                            // services that aren't tools by the node's own flag, not the window's.
                            .clearAndSetSemantics { contentDescription = spoken(i); isSensitiveData = true }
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
                .semantics { if (active) stateDescription = T.typingHere; isSensitiveData = true }
                .clickable(onClickLabel = T.typeHere) { password.select(field) }
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shown = if (reveal) chars.reveal() else "•".repeat(chars.length)
            Text(
                shown + if (active) "▏" else "",
                fontFamily = FontFamily.Monospace,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f).padding(vertical = 12.dp)
                    .then(
                        if (reveal) Modifier.semantics { isSensitiveData = true }
                        else Modifier.clearAndSetSemantics { contentDescription = T.charactersHidden(chars.length); isSensitiveData = true },
                    ),
            )
            TextButton(onClick = { reveal = !reveal }) { Text(if (reveal) T.hide else T.show) }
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

/** A notice: [NoticeCard] with its kind's icon. [announce]: a screen reader says it as it appears, as errors always are. */
@Composable
internal fun Notice(
    text: String,
    kind: NoticeKind = NoticeKind.Info,
    title: String? = null,
    announce: Boolean = kind == NoticeKind.Error,
) {
    Box(if (announce) Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite } else Modifier) {
        NoticeCard(kind, title, text)
    }
}

/** *Show words* / *Hide words*, with an eye. */
@Composable
internal fun ShowWordsButton(hidden: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(if (hidden) Icons.Eye else Icons.EyeOff, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (hidden) T.showWords else T.hideWords)
    }
}
