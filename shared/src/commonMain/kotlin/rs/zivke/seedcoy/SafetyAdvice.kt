// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// The safety advice (SAFETY-LEVELS.md, from SeedTag): a level the user picks on the start page, and the advice for it
// there, at the password and after masking. Advice only: nothing is blocked at any level, and the live problems are
// the banners' (Guards.kt), shown at every level.

/**
 * The levels' colours: No advice red, then Basic yellow, Careful green, Paranoid teal, Maximum blue, so the default
 * doesn't look like a warning. Light: dark enough for white text on them (4.5:1); dark: light enough for ink.
 */
private val LEVEL_COLORS_LIGHT = listOf(
    Color(0xFFB3261E), Color(0xFF7A5C00), Color(0xFF2E7D32), Color(0xFF00695C), Color(0xFF1A5FB4),
)
private val LEVEL_COLORS_DARK = listOf(
    Color(0xFFFF8F86), Color(0xFFF2D06B), Color(0xFF9CD67F), Color(0xFF6FD3C1), Color(0xFF94B8FF),
)

@Composable
private fun levelColor(position: Int): Pair<Color, Color> =
    if (isSystemInDarkTheme()) LEVEL_COLORS_DARK[position] to Color(0xFF0E1220)
    else LEVEL_COLORS_LIGHT[position] to Color.White

/** *Before you start* on the start page: the level, then its advice. */
@Composable
internal fun BeforeYouStart(state: AppState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Before you start")
        LevelPicker(state)
        for (item in checklist(state.adviceLevel, canClose = state.closeAvailable)) AdviceItem(item)
    }
}

/**
 * The safety advice level: five segments, *Off* (no advice) then the four levels, each in its colour; the chosen
 * level's summary below. Read as a group of radio buttons.
 */
@Composable
private fun LevelPicker(state: AppState) {
    val level = state.adviceLevel
    val position = level?.let { it.ordinal + 1 } ?: 0
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "How careful do you want to be?",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Segmented(
            listOf("Off") + SafetyLevel.entries.map { it.title },
            selected = position,
            spoken = { if (it == 0) "No advice" else SafetyLevel.entries[it - 1].title },
            color = { levelColor(it) },
            weight = { if (it == 0) 0.7f else 1.1f },
            small = true,
        ) { p ->
            state.adviceOff = p == 0
            if (p > 0) state.safetyLevel = SafetyLevel.entries[p - 1]
        }
        val (color, _) = levelColor(position)
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.padding(top = 5.dp).size(10.dp).clip(CircleShape).background(color))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(level?.title ?: "No advice", style = MaterialTheme.typography.titleSmall, color = c.onSurface)
                Text(
                    (level?.summary?.plus(" Each level includes the advice of the ones before it.")
                        ?: "Only the warnings about what's wrong right now.") +
                        " The level only changes the advice: Seedcoy masks and unmasks the same way at every level and " +
                        "never blocks anything." +
                        (if (level?.has(SafetyStep.OwnPassword) == true) " At this level it treats a password of words " +
                            "from the list as made with coins or dice." else "") +
                        " SAFETY-LEVELS.md in Seedcoy's repository is the printable version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
            }
        }
    }
}

/** One piece of advice: a title, a line on what to do, and why, behind *Learn more*. */
internal class Advice(val title: String, val text: String, val details: String? = null)

@Composable
internal fun AdviceItem(item: Advice) {
    var open by remember(item.title) { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (item.details != null) 4.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // A ring, as on a printed checklist: the advice is for ticking off, not a status.
        Box(Modifier.padding(top = 2.dp).size(18.dp).border(2.dp, c.primary, CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, color = c.onSurface)
            Text(item.text, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            if (item.details != null) {
                if (open) {
                    Text(
                        item.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                TextButton(
                    onClick = { open = !open },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                ) { Text(if (open) "Less" else "Learn more") }
            }
        }
    }
}

internal const val SPARE_PHONE_DETAILS =
    "Every other app on a phone is a way in: one that's malware can read what you type, or send it out later. A " +
        "factory-reset phone with nothing else installed has none of them. Copy Seedcoy over by USB or SD card and check " +
        "it first, never connect the phone to Wi-Fi or mobile data, and factory-reset it again before you give it away."

internal const val DICE_PASSWORD =
    "For each of the 8 words: toss a coin 11 times (or roll a die: even counts as heads). Add up the heads' values: the " +
        "1st toss is worth 1024, then 512, 256, 128, 64, 32, 16, 8, 4, 2 and 1. Add 1, and look up that line of the BIP39 " +
        "English word list (print it beforehand). If a word comes up twice, toss again for it. Write the words in lower " +
        "case with one space between them: about 88 bits, and no app had a hand in it."

internal const val RESTART_DETAILS =
    "Some malware doesn't survive a restart, so whatever it caught never gets out. Closing Seedcoy ends it, so even the " +
        "copies in memory that clearing can't reach are gone."

/** The start page's advice for [level] (null: No advice, so none). [canClose]: the platform has **✕** (Android). */
internal fun checklist(level: SafetyLevel?, canClose: Boolean): List<Advice> {
    if (level == null) return emptyList()
    return buildList {
        add(
            Advice(
                if (level.has(SafetyStep.CheckCertificate)) "Make sure your Seedcoy is genuine" else "Install Seedcoy from its official page",
                when {
                    level.has(SafetyStep.ReproduceBuild) ->
                        "Build it yourself from the release tag, or compare the app file's SHA-256 with the one from the " +
                            "release's official build, and check its signing certificate."
                    level.has(SafetyStep.CheckCertificate) ->
                        "Install it only from its official release page, and check its signing certificate."
                    else -> "Install it only from its official release page, never from a link someone sent you."
                },
                "A fake Seedcoy can look exactly like this one and send your seed phrase to someone, and nothing inside an " +
                    "app can tell you which one you have. The README says how to check the certificate (seedcoy.py " +
                    "apk-cert, or apksigner) and how to rebuild the app or compare it with the official build.",
            ),
        )
        add(
            Advice(
                "Go offline first",
                "Turn on airplane mode, and check that Wi-Fi and Bluetooth go off with it: they can stay on in airplane mode.",
                "Seedcoy itself can't go online, but other apps on this phone can. If one of them is malware, it could send " +
                    "your seed phrase or password out the moment you type it. Offline, nothing on the phone can send " +
                    "anything while you work.",
            ),
        )
        when {
            level.has(SafetyStep.SparePhone) -> add(
                Advice(
                    "Use a spare phone",
                    "A factory-reset phone with nothing else installed, used only for this" +
                        if (level.has(SafetyStep.NeverOnline)) ", that never goes online again." else ".",
                    SPARE_PHONE_DETAILS,
                ),
            )
            level.has(SafetyStep.FewerApps) -> add(
                Advice("Safest on a spare phone", "If you have one, a factory-reset spare phone is safest.", SPARE_PHONE_DETAILS),
            )
        }
        if (level.has(SafetyStep.OwnPassword)) {
            add(
                Advice(
                    "Make your password first",
                    "Before you mask, make an 8-word password with coins or dice and write it down twice. Seedcoy asks for " +
                        "it only after the phrase, and clears everything if left untouched for a few minutes.",
                    DICE_PASSWORD,
                ),
            )
        }
        if (level.has(SafetyStep.Private)) {
            add(
                Advice(
                    "Only do this in private",
                    "When you type or show a seed phrase, make sure nobody, and no camera, can see the screen" +
                        if (level.has(SafetyStep.FewerApps)) ", and turn off accessibility apps, screen dimmers, blue-light " +
                            "filters and chat bubbles you don't need: they can see or cover Seedcoy's screen." else ".",
                ),
            )
        }
        if (level.has(SafetyStep.RestartAfter)) {
            add(
                Advice(
                    "Restart the phone afterwards",
                    (if (canClose) "When you're done, close Seedcoy (✕), then restart" else "When you're done, restart") +
                        " the phone before it goes back online.",
                    RESTART_DETAILS,
                ),
            )
        }
        add(
            Advice(
                "Use at your own risk",
                "There's no warranty, and it's up to you to make sure this phone is free of malware.",
                "Seedcoy is free software under the GPL, provided as is. It can only guard its own window: an app with " +
                    "control of the phone (malware with accessibility or root access, or a computer with USB debugging) can " +
                    "still see what you type. Keep another copy of your seed phrase until you've unmasked the masked one once.",
            ),
        )
    }
}

/** At the password step, from Paranoid on: the user's own dice password instead of the suggestion. */
internal fun passwordAdvice(level: SafetyLevel?): Advice? =
    if (level?.has(SafetyStep.OwnPassword) == true) {
        Advice(
            "Type your own 8 words",
            "At your safety level, use the 8 words you made with coins or dice, not a suggested password: a suggestion is " +
                "only as trustworthy as the app that made it.",
            DICE_PASSWORD,
        )
    } else null

/** After masking: what's left to do at [level] (null: No advice, so nothing beyond the result's own notices). */
internal fun nextSteps(level: SafetyLevel?, canClose: Boolean): List<Advice> {
    if (level == null) return emptyList()
    return buildList {
        add(
            Advice(
                "Check what you wrote",
                "Tap Check what I wrote and type your written copy back in: it's compared word by word.",
            ),
        )
        add(
            Advice(
                "Keep the password apart",
                "Write the password down twice and keep both copies away from the masked phrase" +
                    if (level.has(SafetyStep.CopiesApart)) ", in two different places." else ".",
            ),
        )
        if (level.has(SafetyStep.UnmaskAndCompare)) {
            add(
                Advice(
                    "Unmask it once",
                    "Clear everything, then Unmask a phrase from your written copies, and compare every word with your real " +
                        "seed phrase.",
                ),
            )
        }
        if (level.has(SafetyStep.SeedcoyPyUnmask)) {
            add(
                Advice(
                    "Unmask it on a computer too",
                    "On an offline computer, python3 -I seedcoy.py unmask must give your real seed phrase. That rules out a " +
                        "tampered app that masked with something only it could undo.",
                ),
            )
        }
        if (level.has(SafetyStep.Decoy)) {
            add(
                Advice(
                    "Set up the decoy",
                    "Restore the masked phrase once in a wallet app (on another device) and send its wallet a small amount " +
                        "you can afford to lose. If it's ever emptied, your masked phrase was found.",
                ),
            )
        }
        if (level.has(SafetyStep.TwoMaskedCopies)) {
            add(Advice("Two copies of the masked phrase", "Keep them in two different places, on metal if you can."))
        }
        add(
            Advice(
                "Destroy what you don't need",
                "Destroy every copy of the real seed phrase you no longer need" +
                    if (level.has(SafetyStep.UnmaskAndCompare)) ", but only after you've unmasked the masked one." else ".",
            ),
        )
        if (level.has(SafetyStep.HeirSheet)) {
            add(
                Advice(
                    "Fill in the heir sheet",
                    "HEIR-SHEET.md in Seedcoy's repository: what your heirs need to know to unmask the phrase, with no " +
                        "secret on it" + if (level.has(SafetyStep.ToolOnTwoMedia)) ". Keep seedcoy.py with it, on two media." else ".",
                ),
            )
        }
        if (level.has(SafetyStep.RestartAfter)) {
            add(
                Advice(
                    "Then restart the phone",
                    (if (canClose) "Close Seedcoy (✕) and restart" else "Restart") + " the phone before it goes back online.",
                    RESTART_DETAILS,
                ),
            )
        }
    }
}
