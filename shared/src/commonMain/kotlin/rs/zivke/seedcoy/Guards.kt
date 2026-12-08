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
 * works: *Still there?* after [AppState.IDLE_WARN_MS] without a touch, everything cleared [AppState.IDLE_GRACE_MS] later.
 */
@Composable
internal fun IdleWatch(state: AppState) {
    val holding by remember(state) { derivedStateOf { state.holdsSecrets } }
    KeepScreenOn(holding)
    val working = state.step == Step.Working
    LaunchedEffect(holding, state.touches, working) {
        if (!holding || working) return@LaunchedEffect
        delay(AppState.IDLE_WARN_MS)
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
                        "Still there?",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "Nothing was touched for a while, so the screen is hidden. Seedcoy clears what you entered in",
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
                            contentDescription = "${AppState.IDLE_GRACE_MS / 60_000} minutes"
                        },
                    )
                    Button(onClick = { state.touched() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Keep going") }
                    OutlinedButton(onClick = { state.wipe() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text("Clear now", color = c.error)
                    }
                }
                Veil.Paused -> {
                    Icon(Icons.EyeOff, contentDescription = null, tint = c.primary, modifier = Modifier.size(36.dp))
                    Text(
                        "Seedcoy is in the background",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "Another window is in front of Seedcoy, so its screen is hidden. Go back to Seedcoy to " +
                            "continue. If nothing is touched, what you entered is cleared after a few minutes.",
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
            NoticeAction(if (state.holdsSecrets) "$label (clears what you entered)" else label) { openSettings(page) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (d.overlayDetected) {
            Banner(
                NoticeKind.Error,
                "Another app is covering Seedcoy",
                "Seedcoy ignores your taps while it's there. Close it, or turn off apps such as screen dimmers or chat " +
                    "bubbles, then try again. If you don't know which app it is, don't enter your seed phrase.",
            )
        }
        if (d.debugging) {
            Banner(
                NoticeKind.Error,
                "USB or wireless debugging is on",
                "A computer this phone was ever allowed to debug can silently replace Seedcoy with a look-alike, read " +
                    "everything on the screen as text (the words included), tap for you, or turn on an accessibility " +
                    "service" + (if (d.debuggingCanMirror) ", and on this Android version it can also mirror the screen, " +
                        "Seedcoy's included" else "") + ". Don't use this phone for a real seed phrase while debugging is " +
                    "on. In Developer options, turn off USB debugging and Wireless debugging, and tap Revoke USB " +
                    "debugging authorizations.",
            ) { settingsLink("Open Developer options", SettingsPage.Developer) }
        }
        if (online != null) {
            Banner(
                NoticeKind.Error,
                if (!online.airplane) "Airplane mode is off" else "${online.stillOn} still on",
                "Another app on this phone could send out what you type or see here. " +
                    if (!online.airplane) "Turn airplane mode on before you go on." else "Turn it off before you go on.",
            ) { NoticeAction("Hide") { d.offlineHiddenFor = online } }
        }
        if (apps.isNotEmpty()) AccessibilityBanner(apps, d.hidesFromNonTools, { d.accessibilityHiddenFor = apps }) {
            settingsLink("Open settings", SettingsPage.Accessibility)
        }
        if (speaking) {
            Banner(
                NoticeKind.Info,
                "Accessibility is on",
                "A screen reader or another accessibility feature of this phone is on (TalkBack, Select to Speak or " +
                    "VoiceOver, say). It may read aloud the words, or each key of a password, and pass what it reads to " +
                    "a text-to-speech app. If you don't need it now, turn it off before you enter a seed phrase.",
            ) {
                settingsLink("Open settings", SettingsPage.Accessibility)
                NoticeAction("Hide") { d.speakingHidden = true }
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
    val one = apps.size == 1
    val names = apps.map { it.name }.distinct().joinToString(", ")
    Banner(
        NoticeKind.Error,
        "Apps that can read your screen",
        "$names ${if (one) "has" else "have"} accessibility access, which lets an app read the screen and see what you " +
            "tap. " + (if (one) "It isn't part of Android, whatever its name says: it was" else "None of them is part of " +
                "Android, whatever the names say: they were") + " installed on this phone, and malware often names " +
            "itself after TalkBack or Google. Turn " + (if (one) "it" else "every one") + " off in Settings › " +
            "Accessibility before you enter your seed phrase." +
            if (hidesFromNonTools) " Seedcoy hides its screen from apps that aren't accessibility tools, but a " +
                "malicious app can pretend to be one." else " On this Android version, Seedcoy can't hide its screen from them.",
    ) {
        settings()
        NoticeAction("Hide", hide)
    }
}

/** A banner: a notice with a title and, below the text, its actions. */
@Composable
internal fun Banner(kind: NoticeKind, title: String, text: String, actions: (@Composable () -> Unit)? = null) {
    NoticeCard(kind, title, text, actions)
}
