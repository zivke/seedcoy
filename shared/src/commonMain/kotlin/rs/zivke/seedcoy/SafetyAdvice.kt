// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import rs.zivke.seedcoy.core.Seedcoy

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
    if (isDarkTheme()) LEVEL_COLORS_DARK[position] to Color(0xFF0E1220)
    else LEVEL_COLORS_LIGHT[position] to Color.White

/** *Before you start* on the start page: the level, then its advice. */
@Composable
internal fun BeforeYouStart(state: AppState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(T.beforeYouStart)
        LevelPicker(state)
        checklist(state.adviceLevel, canClose = state.closeAvailable).forEachIndexed { i, item -> AdviceItem(item, i + 1) }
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
            T.howCareful,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Segmented(
            listOf(T.levelOff) + SafetyLevel.entries.map { it.title },
            selected = position,
            spoken = { if (it == 0) T.noAdvice else SafetyLevel.entries[it - 1].title },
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
                Text(level?.title ?: T.noAdvice, style = MaterialTheme.typography.titleSmall, color = c.onSurface)
                Text(
                    T.levelExplained(level?.summary, level?.has(SafetyStep.OwnPassword) == true),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.onSurfaceVariant,
                )
            }
        }
    }
}

/** One piece of advice: a title, a line on what to do, and why, behind *Learn more*. */
internal class Advice(val title: String, val text: String, val details: String? = null)

/**
 * [number]: its place in an ordered list (the checklist, the next steps), drawn as a numbered badge. Null for advice
 * that isn't a step in a sequence (the password step's, the wallet checks): no marker, since an empty ring would look
 * like a radio button or a checkbox, and nothing here can be ticked.
 */
@Composable
internal fun AdviceItem(item: Advice, number: Int? = null) {
    var open by remember(item.title) { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (item.details != null) 4.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (number != null) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(c.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$number",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.onPrimaryContainer,
                    maxLines = 1,
                )
            }
        }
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
                ) { Text(if (open) T.less else T.learnMore) }
            }
        }
    }
}

internal val SPARE_PHONE_DETAILS: String get() = T.adviceSparePhoneMore

internal val DICE_PASSWORD: String get() = T.adviceDiceMore

internal val RESTART_DETAILS: String get() = T.adviceRestartMore

/** The start page's advice for [level] (null: No advice, so none). [canClose]: the platform has **✕** (Android). */
internal fun checklist(level: SafetyLevel?, canClose: Boolean): List<Advice> {
    if (level == null) return emptyList()
    return buildList {
        add(
            Advice(
                if (level.has(SafetyStep.CheckCertificate)) T.adviceGenuineTitleHigh else T.adviceGenuineTitle,
                when {
                    level.has(SafetyStep.ReproduceBuild) ->
                        T.adviceGenuineBuild
                    level.has(SafetyStep.CheckCertificate) ->
                        T.adviceGenuineCert
                    else -> T.adviceGenuineOfficial
                },
                T.adviceGenuineMore,
            ),
        )
        add(
            Advice(
                T.adviceOfflineTitle,
                T.adviceOfflineText,
                T.adviceOfflineMore,
            ),
        )
        when {
            level.has(SafetyStep.SparePhone) -> add(
                Advice(
                    T.adviceSparePhoneTitle,
                    T.adviceSparePhoneText(level.has(SafetyStep.NeverOnline)),
                    SPARE_PHONE_DETAILS,
                ),
            )
            level.has(SafetyStep.FewerApps) -> add(
                Advice(T.adviceSparePhoneTitleLow, T.adviceSparePhoneLow, SPARE_PHONE_DETAILS),
            )
        }
        if (level.has(SafetyStep.OwnPassword)) {
            add(
                Advice(
                    T.adviceDiceTitle,
                    T.adviceDiceText,
                    DICE_PASSWORD,
                ),
            )
        }
        if (level.has(SafetyStep.Private)) {
            add(
                Advice(
                    T.advicePrivateTitle,
                    T.advicePrivateText(level.has(SafetyStep.FewerApps)),
                ),
            )
        }
        if (level.has(SafetyStep.RestartAfter)) {
            add(
                Advice(
                    T.adviceRestartTitle,
                    T.adviceRestartText(canClose),
                    RESTART_DETAILS,
                ),
            )
        }
        add(
            Advice(
                T.useAtOwnRisk,
                T.adviceRiskText,
                T.adviceRiskMore,
            ),
        )
    }
}

/** At the password step, from Paranoid on: the user's own dice password instead of the suggestion. */
internal fun passwordAdvice(level: SafetyLevel?): Advice? = when {
    level?.has(SafetyStep.OwnPassword) == true -> Advice(T.adviceOwnWordsTitle, T.adviceOwnWordsText, DICE_PASSWORD)
    level?.has(SafetyStep.AnyPassword) == true -> Advice(T.adviceAnyPasswordTitle, T.adviceAnyPasswordText)
    else -> null
}

/** After masking: what's left to do at [level] (null: No advice, so nothing beyond the result's own notices). */
internal fun nextSteps(level: SafetyLevel?, canClose: Boolean): List<Advice> {
    if (level == null) return emptyList()
    return buildList {
        // The code first: Check what I wrote asks for it from the password's copy.
        add(Advice(T.adviceCodeTitle, T.adviceCodeText(Seedcoy.FORMAT)))
        add(
            Advice(
                T.adviceCheckTitle,
                T.adviceCheckText,
            ),
        )
        add(
            Advice(
                T.adviceApartTitle,
                T.adviceApartText(level.has(SafetyStep.CopiesApart)),
            ),
        )
        if (level.has(SafetyStep.UnmaskAndCompare)) {
            add(
                Advice(
                    T.adviceUnmaskOnceTitle,
                    T.adviceUnmaskOnceText,
                ),
            )
        }
        if (level.has(SafetyStep.SeedcoyPyUnmask)) {
            add(
                Advice(
                    T.adviceComputerTitle,
                    T.adviceComputerText,
                ),
            )
        }
        if (level.has(SafetyStep.Decoy)) {
            add(
                Advice(
                    T.adviceDecoyTitle,
                    T.adviceDecoyText,
                ),
            )
        }
        if (level.has(SafetyStep.TwoMaskedCopies)) {
            add(Advice(T.adviceTwoCopiesTitle, T.adviceTwoCopiesText))
        }
        add(
            Advice(
                T.adviceDestroyTitle,
                T.adviceDestroyText(level.has(SafetyStep.UnmaskAndCompare)),
            ),
        )
        if (level.has(SafetyStep.HeirSheet)) {
            add(
                Advice(
                    T.adviceHeirTitle,
                    T.adviceHeirText(level.has(SafetyStep.ToolOnTwoMedia)),
                ),
            )
        }
        if (level.has(SafetyStep.RestartAfter)) {
            add(
                Advice(
                    T.adviceThenRestartTitle,
                    T.adviceThenRestartText(canClose),
                    RESTART_DETAILS,
                ),
            )
        }
    }
}
