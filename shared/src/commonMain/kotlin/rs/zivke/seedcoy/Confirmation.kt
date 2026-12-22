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
import kotlinx.coroutines.CoroutineScope

// The questions SeedTag asks in dialogs before leaving a screen or the app loses something. Seedcoy has no dialogs (on
// Android a dialog is a window of its own), so they're drawn here, in the app's own window: a scrim over the screen
// and a card on it. Tapping the scrim, or Back, is *Stay*. While one is open, the screen under it is out of a screen
// reader's reach (App), so only the question is read.

/** The open question ([AppState.confirm]), over the screen. [scope]: the app's, for *Mask with my password* (not this one's). */
@Composable
internal fun Confirmation(state: AppState, scope: CoroutineScope) {
    val c = state.confirm ?: return
    val uri = LocalUriHandler.current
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
                        is Confirm.ChangeList -> state.confirmList()
                        is Confirm.ChangeCount -> state.confirmCount()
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
        TextButton(onClick = stay) { Text(T.stay) }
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
        Question(
            T.qCloseTitle,
            T.qCloseText(shown, state.masking),
            T.closeSeedcoy,
            danger = shown,
        )
    }
    is Confirm.Settings -> Question(
        T.qLeaveTitle,
        T.qSettingsText(state.result.isNotEmpty()),
        T.qSettingsAction,
    )
    is Confirm.Link -> Question(
        T.qLeaveTitle,
        T.qLinkText(state.holdsSecrets, c.url.removePrefix("https://")),
        if (state.holdsSecrets) T.qLinkActionClear else T.qLinkAction,
        danger = state.holdsSecrets,
    )
    Confirm.NewPassword -> {
        val typed = !state.password.main.isEmpty() || !state.password.confirm.isEmpty()
        when {
            state.password.generated -> Question(T.qNewWordsTitle, T.qNewWordsText, T.qNewWordsAction)
            // Paranoid on: the level advises against it, so the question says why, and it stands out.
            state.diceWords -> Question(T.qSuggestTitle, T.qSuggestDiceText(typed), T.qSuggestAction)
            typed -> Question(T.qReplaceTitle, T.qReplaceText, T.qReplaceAction)
            else -> Question(T.qSuggestTitle, T.qSuggestText, T.qSuggestAction, danger = false)
        }
    }
    is Confirm.ChangeList -> Question(
        T.qListTitle,
        T.qListText(state.phrase.words.size + if (state.phrase.typedLength > 0) 1 else 0, c.list.title),
        T.qListAction,
    )
    is Confirm.ChangeCount -> Question(
        T.qCountTitle(c.count),
        T.qCountText(c.count, state.phrase.words.size - c.count),
        T.qListAction,
    )
    Confirm.RetryPassword -> Question(
        T.qRetryTitle,
        T.qRetryText,
        T.qRetryAction,
    )
    Confirm.OwnPassword -> Question(
        T.qOwnTitle,
        T.qOwnText(state.diceWords),
        T.qOwnAction,
    )
    Confirm.UsePassword -> {
        val s = state.passwordStrength()
        if (s == null || s.bars == 1) {
            Question(
                T.qWeakTitle,
                T.qWeakText(s?.detail),
                T.qWeakAction,
            )
        } else {
            Question(
                T.qUseOwnTitle,
                T.qUseOwnText,
                T.qUseOwnAction,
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
            Question(
                if (n == 1) T.qClearWordTitle else T.qClearWordsTitle,
                T.qClearWordsText(n, masking),
                T.qClearAndLeave,
            )
        }
        Step.Password -> Question(
            T.qClearPasswordTitle,
            T.qClearPasswordText(masking && state.password.generated),
            T.qClearAndGoBack,
        )
        Step.Result -> Question(
            if (masking) T.qClearMaskedTitle else T.qClearUnmaskedTitle,
            if (masking) {
                T.qClearMaskedText
            } else {
                T.qClearUnmaskedText
            },
            T.qClearAndLeave,
        )
        Step.Check -> Question(
            T.qClearCopyTitle,
            T.qClearCopyText(masking),
            T.qClearAndGoBack,
        )
        // Never asked: Back there needs no question.
        Step.Review, Step.Working -> Question(T.qGoBackTitle, "", T.qGoBackAction, danger = false)
    }
}
