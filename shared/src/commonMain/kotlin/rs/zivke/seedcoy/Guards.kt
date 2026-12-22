// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.heightIn

// The guards around every screen, from SeedTag: the idle timeout, the veil over the screen when nobody may be
// watching it, and the banners about what other apps on the phone could do. There are no dialogs (on Android a dialog
// is a window of its own, without FLAG_SECURE): Still there? and the paused notice are drawn in the app's own window.

/**
 * Every touch that reaches the app restarts the idle timeout. On Android, a touch through another app's overlay never
 * gets here (MainActivity drops it); a screen reader's touch exploration is counted there.
 */
internal fun Modifier.countTouches(state: AppState): Modifier = pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press) state.touched()
        }
    }
}

/**
 * While secrets are in memory: the screen stays on, and the app's own idle timeout runs instead, paused while Argon2id
 * works: *Still there?* after [AppState.idleWarnMs] without a touch, everything cleared [AppState.IDLE_GRACE_MS] later.
 */
@Composable
internal fun IdleWatch(state: AppState) {
    val holding by remember(state) { derivedStateOf { state.holdsSecrets } }
    KeepScreenOn(holding)
    val working = state.step == Step.Working
    val warnAfter = state.idleWarnMs
    LaunchedEffect(holding, state.touches, working, warnAfter) {
        if (!holding || working) return@LaunchedEffect
        delay(warnAfter)
        state.idleWarn()
        delay(AppState.IDLE_GRACE_MS)
        state.idleTimeout()
    }
}

/** What covers the screen: nothing, *Still there?*, or the paused notice. */
internal enum class Veil { StillThere, Paused }

internal fun AppState.veil(): Veil? = when {
    idleWarning -> Veil.StillThere
    device.paused && holdsSecrets -> Veil.Paused
    else -> null
}

/**
 * The app, and over it, when [veil] says so, an opaque cover with a short notice: whatever is on screen (words, a
 * password) is hidden, and out of a screen reader's reach too, so only the notice is read. Touches on the cover go no
 * further; any touch counts as being there.
 */
@Composable
internal fun Veiled(state: AppState, content: @Composable () -> Unit) {
    val veil = state.veil()
    Box(Modifier.fillMaxSize()) {
        Box(if (veil != null) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()) { content() }
        if (veil != null) VeilCover(veil, state)
    }
}

@Composable
private fun BoxScope.VeilCover(veil: Veil, state: AppState) {
    val c = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    // A buzz when Still there? comes up: the phone may be lying face down. Needs no permission.
    LaunchedEffect(veil) { if (veil == Veil.StillThere) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    Box(
        Modifier.matchParentSize()
            .background(c.background)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.safeDrawingPadding().padding(24.dp).widthIn(max = 480.dp).fillMaxWidth()
                .clip(RoundedCornerShape(24.dp)).background(c.surfaceContainerHigh).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (veil) {
                Veil.StillThere -> {
                    var left by remember { mutableStateOf(AppState.IDLE_GRACE_MS / 1000) }
                    LaunchedEffect(Unit) {
                        while (left > 0) {
                            delay(1000)
                            left--
                        }
                    }
                    Icon(Icons.Lock, contentDescription = null, tint = c.primary, modifier = Modifier.size(36.dp))
                    Text(
                        T.stillThere,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        T.stillThereText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    // Read once, not every second: a screen reader would otherwise talk over everything.
                    Text(
                        "${left / 60}:${(left % 60).toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                        color = c.onSurface,
                        modifier = Modifier.clearAndSetSemantics {
                            contentDescription = T.minutes((AppState.IDLE_GRACE_MS / 60_000).toInt())
                        },
                    )
                    Button(onClick = { state.touched() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(T.keepGoing) }
                    OutlinedButton(onClick = { state.wipe() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(T.clearNow, color = c.error)
                    }
                }
                Veil.Paused -> {
                    Icon(Icons.EyeOff, contentDescription = null, tint = c.primary, modifier = Modifier.size(36.dp))
                    Text(
                        T.backgroundTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        T.backgroundText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Live problems with the phone, above whatever is on screen, at every safety level (a level never hides them). Red
 * ([NoticeKind.Error]) means something is wrong right now; the neutral one is the phone's own screen reader.
 */
@Composable
internal fun Banners(state: AppState, openSettings: ((SettingsPage) -> Unit)?) {
    val d = state.device
    val secrets = state.secretsOnScreen
    val radios = d.radios
    val online = radios.takeIf { it != null && secrets && !it.offline && d.offlineHiddenFor != it }
    val apps = d.accessibilityApps.takeIf { it.isNotEmpty() && it != d.accessibilityHiddenFor }.orEmpty()
    // The phone's own screen reader, where words or a password are typed or shown (a screen reader speaks every key).
    val speaking = d.accessibilityOn && d.accessibilityApps.isEmpty() && !d.speakingHidden && secrets
    if (!d.overlayDetected && !d.debugging && online == null && apps.isEmpty() && !speaking) return
    // Settings is another app: going there stops Seedcoy, which clears what was entered. The link says so.
    val settingsLink: @Composable (String, SettingsPage) -> Unit = { label, page ->
        if (openSettings != null) {
            NoticeAction(if (state.holdsSecrets) T.clearsWhatYouEntered(label) else label) { openSettings(page) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (d.overlayDetected) {
            Banner(
                NoticeKind.Error,
                T.overlayTitle,
                T.overlayText,
            )
        }
        if (d.debugging) {
            Banner(
                NoticeKind.Error,
                T.debuggingTitle,
                T.debuggingText(d.debuggingCanMirror),
            ) { settingsLink(T.openDeveloperOptions, SettingsPage.Developer) }
        }
        if (online != null) {
            Banner(
                NoticeKind.Error,
                if (!online.airplane) T.airplaneOffTitle else T.radiosStillOnTitle(online.wifi, online.bluetooth),
                T.onlineText(online.airplane),
            ) { NoticeAction(T.hide) { d.offlineHiddenFor = online } }
        }
        if (apps.isNotEmpty()) AccessibilityBanner(apps, d.hidesFromNonTools, { d.accessibilityHiddenFor = apps }) {
            settingsLink(T.openSettings, SettingsPage.Accessibility)
        }
        if (speaking) {
            Banner(
                NoticeKind.Info,
                T.accessibilityTitle,
                T.accessibilityText,
            ) {
                settingsLink(T.openSettings, SettingsPage.Accessibility)
                NoticeAction(T.hide) { d.speakingHidden = true }
            }
        }
    }
}

/**
 * Apps with accessibility access can read the screen and see every tap. Their names are their own choice, so the
 * banner doesn't ask the user to judge them: none of them is part of the phone's system.
 */
@Composable
private fun AccessibilityBanner(
    apps: List<AccessApp>,
    hidesFromNonTools: Boolean,
    hide: () -> Unit,
    settings: @Composable () -> Unit,
) {
    val names = apps.map { it.name }.distinct()
    Banner(
        NoticeKind.Error,
        T.accessAppsTitle,
        T.accessAppsText(names, apps.size == 1, hidesFromNonTools),
    ) {
        settings()
        NoticeAction(T.hide, hide)
    }
}

/** A banner: a notice with a title and, below the text, its actions. */
@Composable
internal fun Banner(kind: NoticeKind, title: String, text: String, actions: (@Composable () -> Unit)? = null) {
    NoticeCard(kind, title, text, actions)
}
