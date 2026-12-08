// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import rs.zivke.seedcoy.core.Seedcoy

// The questions SeedTag asks in dialogs before leaving a screen or the app loses something. Seedcoy has no dialogs (on
// Android a dialog is a window of its own), so they're drawn here, in the app's own window: a scrim over the screen
// and a card on it. Tapping the scrim, or Back, is *Stay*. While one is open, the screen under it is out of a screen
// reader's reach (App), so only the question is read.

/** The open question ([AppState.confirm]), over the screen. */
@Composable
internal fun Confirmation(state: AppState) {
    val c = state.confirm ?: return
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val q = question(c, state)
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .pointerInput(c) { detectTapGestures { state.confirm = null } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.safeDrawingPadding().padding(24.dp).widthIn(max = 480.dp).fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                // Taps on the card stay on the card.
                .pointerInput(Unit) { detectTapGestures { } }
                .semantics { paneTitle = q.title }
                .padding(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                q.title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(end = 8.dp).semantics { heading() },
            )
            Text(
                q.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(end = 8.dp),
            )
            Buttons(
                stay = { state.confirm = null },
                action = q.action,
                danger = q.danger,
                onAction = {
                    when (c) {
                        is Confirm.Back -> state.confirmBack()
                        Confirm.Close -> state.confirmClose()
                        is Confirm.Settings -> state.confirmSettings()
                        is Confirm.Link -> {
                            state.confirm = null
                            runCatching { uri.openUri(c.url) } // no browser installed: nothing happens
                        }
                        Confirm.NewPassword, Confirm.OwnPassword -> state.confirmPasswordChoice()
                        Confirm.UsePassword -> state.submit(scope, ownConfirmed = true)
                        Confirm.RetryPassword -> state.confirmRetryPassword()
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Buttons(stay: () -> Unit, action: String, danger: Boolean, onAction: () -> Unit) {
    // Side by side, the action on the right as in a dialog; one under the other if they don't fit (a large font).
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
    ) {
        TextButton(onClick = stay) { Text("Stay") }
        TextButton(onClick = onAction) {
            Text(action, color = if (danger) MaterialTheme.colorScheme.error else Color.Unspecified)
        }
    }
}

/** What a question says: its title, its text, and its action's label (red if it clears something). */
internal data class Question(val title: String, val text: String, val action: String, val danger: Boolean = true)

/** The words of each question, for what is held right now. Plain logic: tested without Compose. */
internal fun question(c: Confirm, state: AppState): Question = when (c) {
    is Confirm.Back -> backQuestion(c.step, state)
    Confirm.Close -> {
        val shown = state.result.isNotEmpty() && state.screen != Screen.Home
        val what = if (state.masking) "masked" else "unmasked"
        Question(
            "Close Seedcoy?",
            "Everything you typed or saw is cleared, and Seedcoy ends." +
                (if (shown) " The $what phrase goes too: if you need it, write it down first." else "") +
                "\n\nThen restart the phone before it goes back online: some malware doesn't survive a restart.",
            "Close Seedcoy",
            danger = shown,
        )
    }
    is Confirm.Settings -> Question(
        "Leave Seedcoy?",
        "Opening Settings leaves Seedcoy, which clears everything you entered" +
            (if (state.result.isNotEmpty()) " and the result on screen" else "") + ". None of it is kept anywhere.",
        "Clear and open Settings",
    )
    is Confirm.Link -> Question(
        "Leave Seedcoy?",
        "The page opens in your browser. Opening it leaves Seedcoy" +
            (if (state.holdsSecrets) ", which clears everything you entered" else "") +
            ". The page needs the internet: on a phone you keep offline, open ${c.url.removePrefix("https://")} on " +
            "another device instead.",
        if (state.holdsSecrets) "Clear and open the page" else "Open the page",
        danger = state.holdsSecrets,
    )
    Confirm.NewPassword -> if (state.password.generated) {
        Question(
            "Different words?",
            "The password on screen is replaced by new random words. If you've written it down, cross that copy out.",
            "New words",
        )
    } else {
        Question(
            "Replace your password?",
            "What you typed is cleared, and Seedcoy suggests 8 random words instead.",
            "Replace it",
        )
    }
    Confirm.RetryPassword -> Question(
        "Clear the unmasked phrase?",
        "Trying another password clears this result; it isn't kept anywhere. The masked words stay.",
        "Clear and retry",
    )
    Confirm.OwnPassword -> Question(
        "Type your own password?",
        "The suggested password is cleared; if you've written it down, cross that copy out. A password you make up is " +
            "usually far weaker than random words: someone who finds the masked phrase can try billions of guesses. " +
            "If you make your own, make it 8 words with coins or dice (Before you start, Paranoid level).",
        "Type my own",
    )
    Confirm.UsePassword -> {
        val s = state.passwordStrength()
        if (s == null || s.bars == 1) {
            Question(
                "Weak password",
                "This password has ${s?.detail ?: "no strength at all."} The masked phrase is only as safe as the " +
                    "password. A suggested one has 88 bits. Mask with it anyway?",
                "Use it anyway",
            )
        } else {
            Question(
                "Use your own password?",
                "Seedcoy can't tell how you made it: words you picked yourself are far easier to guess than they look. " +
                    "Only if it's random (coins, dice) is it as strong as the meter says. Write it down twice, apart from " +
                    "the masked phrase, before you go on.",
                "Mask with it",
                danger = false,
            )
        }
    }
}

private fun backQuestion(step: Step, state: AppState): Question {
    val masking = state.masking
    return when (step) {
        Step.Phrase -> {
            val n = state.phrase.words.size
            val what = when (n) {
                0 -> "the letters you typed"
                1 -> "the word you typed"
                else -> "the $n words you typed"
            }
            Question(
                if (n == 1) "Clear the word?" else "Clear the words?",
                "Going back to the start clears $what. " +
                    (if (n == 1) "It isn't" else "They aren't") + " kept anywhere: to " +
                    (if (masking) "mask your seed phrase" else "unmask the phrase") + ", you'll have to type " +
                    (if (n == 1) "it" else "them") + " again.",
                "Clear and leave",
            )
        }
        Step.Password -> Question(
            "Clear the password?",
            "Going back to the words clears the password. It isn't kept anywhere: you'll have to type it again." +
                if (masking && state.password.generated) {
                    " If you've written the suggested password down, cross that copy out: the next one will be different."
                } else {
                    ""
                },
            "Clear and go back",
        )
        Step.Result -> Question(
            if (masking) "Clear the masked phrase?" else "Clear the unmasked phrase?",
            if (masking) {
                "Going back to the start clears the masked phrase, your seed phrase and the password: none of it is " +
                    "kept anywhere. Make sure you've written the masked words down, labelled \"Seedcoy ${Seedcoy.FORMAT}\", " +
                    "and checked them with Check what I wrote."
            } else {
                "Going back to the start clears the unmasked phrase and the password: neither is kept anywhere. To see " +
                    "it again, you'll have to unmask once more."
            },
            "Clear and leave",
        )
        Step.Check -> Question(
            "Clear your copy?",
            "Going back to the result clears the words of your copy typed so far. The ${if (masking) "masked" else "unmasked"} " +
                "phrase stays.",
            "Clear and go back",
        )
        // Never asked: Back there needs no question.
        Step.Review, Step.Working -> Question("Go back?", "", "Go back", danger = false)
    }
}
