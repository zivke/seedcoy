// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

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
    Box(
        Modifier.matchParentSize()
            .background(c.background)
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(24.dp).clip(RoundedCornerShape(16.dp)).background(c.surfaceContainerHigh).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (veil) {
                Veil.StillThere -> {
                    val minutes = AppState.IDLE_GRACE_MS / 60_000
                    Text("Still there?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Text(
                        "Nothing was touched for a while, so the screen is hidden. If nothing is touched in the next " +
                            "$minutes minute${if (minutes == 1L) "" else "s"}, Seedcoy clears what you entered.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = { state.touched() }, Modifier.fillMaxWidth()) { Text("I'm still here") }
                }
                Veil.Paused -> {
                    Text("Seedcoy is in the background", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Text(
                        "Another window is in front of Seedcoy, so its screen is hidden. Go back to Seedcoy to " +
                            "continue. If nothing is touched, what you entered is cleared after a few minutes.",
                        style = MaterialTheme.typography.bodyMedium,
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
            TextButton(onClick = { openSettings(page) }) {
                Text(if (state.holdsSecrets) "$label (clears what you entered)" else label)
            }
        }
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            ) { TextButton(onClick = { d.offlineHiddenFor = online }) { Text("Hide") } }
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
                Row {
                    settingsLink("Open settings", SettingsPage.Accessibility)
                    TextButton(onClick = { d.speakingHidden = true }) { Text("Hide") }
                }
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
        Row {
            settings()
            TextButton(onClick = hide) { Text("Hide") }
        }
    }
}

/** A notice with a title and, below the text, its actions. */
@Composable
internal fun Banner(kind: NoticeKind, title: String, text: String, actions: (@Composable () -> Unit)? = null) {
    val (bg, fg) = noticeColors(kind)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(bg).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = if (actions == null) 12.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, color = fg, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(text, color = fg, style = MaterialTheme.typography.bodyMedium)
        actions?.invoke()
    }
}
