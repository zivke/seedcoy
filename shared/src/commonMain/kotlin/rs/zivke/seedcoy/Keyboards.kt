// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isSensitiveData
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import rs.zivke.seedcoy.core.KeyboardLayout

// The app's own keyboards (from SeedTag). There are no text fields anywhere, so the system keyboard never
// opens, and no keyboard app, clipboard or autofill service ever sees a word or a password.

/**
 * The keyboards' labels grow with the font size up to 1.3 times, no more: the keys have a fixed size (a row of ten
 * has to fit across the phone), and the system's own keyboards don't follow the font size either.
 */
@Composable
private fun KeyboardFontScale(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    if (d.fontScale <= MAX_KEYBOARD_FONT_SCALE) content()
    else CompositionLocalProvider(LocalDensity provides Density(d.density, MAX_KEYBOARD_FONT_SCALE), content = content)
}

private const val MAX_KEYBOARD_FONT_SCALE = 1.3f

/** Lower-case letters and ⌫: enough for BIP39 words. */
@Composable
internal fun Keypad(
    onLetter: (Char) -> Boolean,
    onBackspace: () -> Boolean,
    onBackspaceHeld: () -> Boolean = onBackspace,
) = KeyboardFontScale {
    val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEachIndexed { i, r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (i == 1) Spacer(Modifier.weight(0.5f))
                if (i == 2) Spacer(Modifier.weight(1.5f))
                r.forEach { c -> Key(c.toString(), Modifier.weight(1f), accepts = { onLetter(c) }) {} }
                if (i == 1) Spacer(Modifier.weight(0.5f))
                if (i == 2) {
                    Key("⌫", Modifier.weight(1.5f), kind = KeyKind.Function, spoken = T.keyDelete, onHold = onBackspaceHeld) {
                        onBackspace()
                    }
                }
            }
        }
    }
}

/** A row of word suggestions; tapping one completes the word. */
@Composable
internal fun Suggestions(words: List<String>, onPick: (String) -> Unit) = KeyboardFontScale {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (w in words) {
            Box(
                Modifier.clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(role = Role.Button) { onPick(w) }
                    .semantics { isSensitiveData = true } // a word: see WordGrid
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    w,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 16.sp,
                    modifier = Modifier.semantics { isSensitiveData = true },
                )
            }
        }
    }
}

private enum class KeyKind { Char, Function, Active }

/** A held key waits this long, then repeats [Key]'s `onHold` every [KEY_REPEAT_MS]. */
private const val KEY_HOLD_MS = 400L
private const val KEY_REPEAT_MS = 60L

/**
 * One key. A tap runs [onClick] on release. With [onHold], holding the key runs it after [KEY_HOLD_MS] and
 * then every [KEY_REPEAT_MS] for as long as it returns true; a release after that isn't also a tap.
 * With [accepts], that runs on a tap too, and the key buzzes only if it returns true (as in SeedTag): a letter that
 * leads to no word is ignored, and mustn't feel typed.
 * A screen reader calls it a button and reads [spoken] (a function key's name) or the character.
 */
@Composable
private fun Key(
    label: String,
    modifier: Modifier,
    kind: KeyKind = KeyKind.Char,
    spoken: String? = null,
    state: String? = null,
    onHold: (() -> Boolean)? = null,
    accepts: (() -> Boolean)? = null,
    onClick: () -> Unit,
) {
    val c = MaterialTheme.colorScheme
    val bg = when (kind) {
        KeyKind.Char -> c.surfaceContainerHighest
        KeyKind.Function -> c.surfaceContainerHigh
        KeyKind.Active -> c.primary
    }
    val fg = if (kind == KeyKind.Active) c.onPrimary else c.onSurface
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    var repeated by remember { mutableStateOf(false) }
    if (onHold != null) {
        val hold by rememberUpdatedState(onHold)
        val pressed by interaction.collectIsPressedAsState()
        LaunchedEffect(pressed) {
            repeated = false
            if (!pressed) return@LaunchedEffect
            delay(KEY_HOLD_MS)
            // Held, even if there's nothing to repeat: letting go must not be a tap, which would delete a whole word.
            repeated = true
            while (hold()) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                delay(KEY_REPEAT_MS)
            }
        }
    }
    Box(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .semantics {
                spoken?.let { contentDescription = it }
                state?.let { stateDescription = it }
                isSensitiveData = true // the keys typed spell a secret: see WordGrid
            }
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button) {
                if (repeated) {
                    repeated = false
                    return@clickable
                }
                if (accepts?.invoke() != false) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            modifier = if (spoken != null) Modifier.clearAndSetSemantics {} else Modifier.semantics { isSensitiveData = true },
            fontSize = if (label.length > 1 && kind != KeyKind.Char) 14.sp else 18.sp,
            color = fg,
            maxLines = 1,
        )
    }
}

private enum class KeyLayer { Letters, Symbols, More, Accents }
private enum class Shift { Off, Once, Locked }

/**
 * Full keyboard for passwords: letters with Shift, digits and printable ASCII symbols, and common Latin accented
 * letters ([KeyboardLayout]). Characters outside it can't be typed in the app.
 */
@Composable
internal fun TextKeyboard(onChar: (Char) -> Unit, onBackspace: () -> Boolean) = KeyboardFontScale {
    var layer by remember { mutableStateOf(KeyLayer.Letters) }
    var shift by remember { mutableStateOf(Shift.Off) }
    val shiftable = layer == KeyLayer.Letters || layer == KeyLayer.Accents

    fun type(c: Char) {
        if (shiftable && shift != Shift.Off && c.isLetter()) {
            onChar(c.uppercaseChar())
            if (shift == Shift.Once) shift = Shift.Off
        } else {
            onChar(c)
        }
    }

    @Composable
    fun CharKey(c: Char, modifier: Modifier) {
        val label = if (shiftable && shift != Shift.Off && c.isLetter()) c.uppercaseChar() else c
        Key(label.toString(), modifier) { type(c) }
    }

    @Composable
    fun ShiftKey(modifier: Modifier) {
        Key(
            if (shift == Shift.Locked) "⇪" else "⇧",
            modifier,
            kind = if (shift != Shift.Off) KeyKind.Active else KeyKind.Function,
            spoken = T.keyShift,
            state = when (shift) {
                Shift.Off -> T.keyShiftOff
                Shift.Once -> T.keyShiftOnce
                Shift.Locked -> T.keyCapsLock
            },
        ) {
            shift = when (shift) {
                Shift.Off -> Shift.Once
                Shift.Once -> Shift.Locked
                Shift.Locked -> Shift.Off
            }
        }
    }

    @Composable
    fun LayerKey(label: String, target: KeyLayer, modifier: Modifier) {
        val spoken = when (target) {
            KeyLayer.Letters -> T.keyLetters
            KeyLayer.Symbols -> T.keyDigits
            KeyLayer.More -> T.keyMoreSymbols
            KeyLayer.Accents -> T.keyAccents
        }
        Key(label, modifier, kind = KeyKind.Function, spoken = spoken) { layer = target }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val rows = when (layer) {
            KeyLayer.Letters -> KeyboardLayout.LETTER_ROWS
            KeyLayer.Symbols -> KeyboardLayout.SYMBOL_ROWS
            KeyLayer.More -> KeyboardLayout.MORE_ROWS
            KeyLayer.Accents -> KeyboardLayout.ACCENT_ROWS
        }
        rows.forEachIndexed { i, r ->
            val lastRow = i == rows.lastIndex
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (lastRow) {
                    when (layer) {
                        KeyLayer.Letters, KeyLayer.Accents -> ShiftKey(Modifier.weight(1.5f))
                        KeyLayer.Symbols -> LayerKey("=\\<", KeyLayer.More, Modifier.weight(1.5f))
                        KeyLayer.More -> LayerKey("?123", KeyLayer.Symbols, Modifier.weight(1.5f))
                    }
                }
                if (r.length < 10 && !lastRow) Spacer(Modifier.weight((10 - r.length) / 2f))
                r.forEach { c -> CharKey(c, Modifier.weight(1f)) }
                if (r.length < 10 && !lastRow) Spacer(Modifier.weight((10 - r.length) / 2f))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (layer == KeyLayer.Letters) LayerKey("?123", KeyLayer.Symbols, Modifier.weight(1.5f))
            else LayerKey("ABC", KeyLayer.Letters, Modifier.weight(1.5f))
            if (layer == KeyLayer.Accents) LayerKey("?123", KeyLayer.Symbols, Modifier.weight(1.5f))
            else LayerKey("àé", KeyLayer.Accents, Modifier.weight(1.5f))
            Key(T.keySpaceLabel, Modifier.weight(5f), kind = KeyKind.Function, spoken = T.keySpace) { onChar(' ') }
            Key("⌫", Modifier.weight(1.5f), kind = KeyKind.Function, spoken = T.keyDelete, onHold = onBackspace) {
                onBackspace()
            }
        }
    }
}
