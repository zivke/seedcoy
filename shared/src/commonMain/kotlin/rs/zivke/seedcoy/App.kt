// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import rs.zivke.seedcoy.core.Seedcoy

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF9DB6FF),
    onPrimary = Color(0xFF0B1A4A),
    primaryContainer = Color(0xFF233A86),
    onPrimaryContainer = Color(0xFFDCE4FF),
    background = Color(0xFF14161B),
    surface = Color(0xFF14161B),
)

private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF2D50D0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4FF),
    onPrimaryContainer = Color(0xFF0B1A4A),
)

/** The whole app, on Android and iOS alike. */
@Composable
fun App(controller: AppController) {
    val state = controller.state
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors) {
        Surface(Modifier.fillMaxSize().countTouches(state), color = MaterialTheme.colorScheme.background) {
            IdleWatch(state)
            Veiled(state) {
                Box(Modifier.fillMaxSize()) {
                    // Under an open question, the screen is out of a screen reader's reach: only the question is read.
                    // Most questions also hide it: blurred, or covered where blur doesn't work (Confirm.hidesScreen).
                    val asking = state.confirm != null
                    val hiding = state.confirm?.hidesScreen == true
                    Column(
                        Modifier.fillMaxSize().safeDrawingPadding()
                            .then(if (asking) Modifier.clearAndSetSemantics {} else Modifier)
                            .then(if (hiding && canBlur) Modifier.blur(20.dp) else Modifier),
                    ) {
                        when (state.screen) {
                            Screen.Home -> HomeScreen(state)
                            Screen.About -> AboutScreen(state)
                            Screen.Mask, Screen.Unmask -> FlowScreen(state)
                        }
                    }
                    if (hiding && !canBlur) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    Confirmation(state)
                }
            }
        }
    }
}

/** The top bar (‹ Back, the title, and on Android **✕** to close Seedcoy), then the banners about the phone. */
@Composable
private fun TopBar(state: AppState, title: String, onBack: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) TextButton(onClick = onBack) { Text("‹ Back") } else Spacer(Modifier.padding(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp).weight(1f))
        if (state.closeAvailable) {
            // Asks, then ends Seedcoy: clears everything, takes it out of Recents and ends its process (MainActivity).
            TextButton(onClick = { state.askClose() }, modifier = Modifier.semantics { contentDescription = "Close Seedcoy" }) {
                Text("✕", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
    Banners(state, state.openSettings?.let { { page: SettingsPage -> state.askSettings(page) } })
}

/** Scrolling content above, the keyboard and buttons pinned below. */
@Composable
private fun ColumnScope.StepLayout(
    content: @Composable ColumnScope.() -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = bottom,
    )
}

@Composable
private fun ColumnScope.HomeScreen(state: AppState) {
    TopBar(state, "Seedcoy", onBack = null)
    StepLayout(
        content = {
            if (state.idleCleared) {
                Notice(
                    "Seedcoy cleared what you entered: nothing was touched for " +
                        "${(AppState.IDLE_WARN_MS + AppState.IDLE_GRACE_MS) / 60_000} minutes.",
                )
            }
            Image(
                MaskedCoin,
                contentDescription = null, // the logo, beside the app's name: nothing to read out
                modifier = Modifier.size(88.dp).align(Alignment.CenterHorizontally),
            )
            Text(
                "Turns your seed phrase into a different, valid seed phrase, using a password. " +
                    "Only that password turns it back.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Notice(
                "Store the masked phrase, not the real one. Whoever finds it sees an ordinary wallet; " +
                    "without your password they can't get to the real one.",
            )
            Notice(
                "Nobody can recover a forgotten password, not even Seedcoy. Every password unmasks to " +
                    "some valid phrase, so a wrong one doesn't show an error.",
                NoticeKind.Warning,
            )
            Notice(BETA_NOTICE, NoticeKind.Warning)
            OfflineStatus(state.device.radios, state.closeAvailable)
            BeforeYouStart(state)
        },
        bottom = {
            Button(onClick = { state.open(Screen.Mask) }, Modifier.fillMaxWidth().height(52.dp)) {
                Text("Mask a seed phrase")
            }
            OutlinedButton(onClick = { state.open(Screen.Unmask) }, Modifier.fillMaxWidth().height(52.dp)) {
                Text("Unmask a phrase")
            }
            TextButton(onClick = { state.open(Screen.About) }, Modifier.fillMaxWidth()) {
                Text("How it works · decoy wallet · safety")
            }
            Text(
                "Offline: no network permission. Format ${Seedcoy.FORMAT} · beta.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        },
    )
}

@Composable
private fun ColumnScope.FlowScreen(state: AppState) {
    val masking = state.masking
    val scope = rememberCoroutineScope()
    val title = when (state.step) {
        Step.Phrase -> if (masking) "Your seed phrase" else "The masked phrase"
        Step.Password -> "Password"
        Step.Working -> if (masking) "Masking…" else "Unmasking…"
        Step.Result -> if (masking) "Masked phrase" else "Unmasked phrase"
        Step.Check -> "Check your copy"
    }
    val back: () -> Unit = { state.back() }
    TopBar(state, title, onBack = if (state.step == Step.Working) null else back)
    when (state.step) {
        Step.Phrase -> StepLayout(
            content = {
                Text(
                    if (masking) "Type the seed phrase you want to hide, word by word."
                    else "Type the masked phrase, exactly as you wrote it down.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                PhraseEditor(state.phrase)
            },
            bottom = {
                if (state.phrase.complete && state.phrase.error() == null) {
                    Button(onClick = { state.toPassword() }, Modifier.fillMaxWidth().height(48.dp)) { Text("Continue") }
                } else {
                    PhraseKeyboard(state.phrase)
                }
            },
        )
        Step.Password -> PasswordStep(state, onSubmit = { state.submit(scope, it) })
        Step.Working -> StepLayout(
            content = {
                Spacer(Modifier.height(24.dp))
                LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                Text(state.progressLabel, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Argon2id makes every password guess slow on purpose; this takes a few seconds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            bottom = {},
        )
        Step.Result -> ResultStep(state)
        Step.Check -> CheckStep(state)
    }
}

@Composable
private fun ColumnScope.PasswordStep(state: AppState, onSubmit: (weakConfirmed: Boolean) -> Unit) {
    val pw = state.password
    val masking = state.masking
    @Suppress("UNUSED_VARIABLE")
    val redraw = pw.version
    StepLayout(
        content = {
            SecretField("Password", pw, PwField.Main, revealDefault = pw.generated)
            if (masking) {
                SecretField("Password again", pw, PwField.Confirm, revealDefault = false)
                if (pw.generated) {
                    Notice(
                        "Write this password down now, apart from the masked phrase. Then type it again above, " +
                            "from what you wrote.",
                        NoticeKind.Warning,
                    )
                } else {
                    passwordAdvice(state.adviceLevel)?.let { AdviceItem(it) }
                    TextButton(onClick = { pw.generate(state.phrase.words.toSet()) }) {
                        Text("Suggest a strong password (8 random words)")
                    }
                }
                val bits = pw.bits(state.diceWords)
                if (!pw.main.isEmpty()) {
                    Text(
                        if (bits >= AppState.MIN_BITS) "Strength: about $bits bits."
                        else "Weak: about $bits bits. Anyone holding the masked phrase could try passwords like this.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (bits >= AppState.MIN_BITS) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                Text(
                    "Any password gives a valid phrase. A typo gives the wrong one, without an error.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.error?.let { Notice(it, NoticeKind.Error) }
            if (state.askWeak) {
                Notice(
                    "This password is weak. The masked phrase is only as safe as the password: someone who finds " +
                        "it can try millions of guesses. Use it anyway?",
                    NoticeKind.Warning,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { state.askWeak = false }) { Text("Change it") }
                    Button(onClick = { onSubmit(true) }) { Text("Use it anyway") }
                }
            }
        },
        bottom = {
            if (!state.askWeak) {
                Button(onClick = { onSubmit(false) }, Modifier.fillMaxWidth().height(48.dp)) {
                    Text(if (masking) "Mask" else "Unmask")
                }
            }
            PasswordKeyboard(pw)
        },
    )
}

@Composable
private fun ColumnScope.ResultStep(state: AppState) {
    val masking = state.masking
    StepLayout(
        content = {
            Text(
                "Seedcoy ${Seedcoy.FORMAT} · ${state.result.size} words",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WordGrid(state.result.size, { state.result[it] }, hidden = state.resultHidden)
            TextButton(onClick = { state.resultHidden = !state.resultHidden }) {
                Text(if (state.resultHidden) "Show words" else "Hide words")
            }
            if (masking) {
                Notice(
                    "Write these words down, with \"Seedcoy ${Seedcoy.FORMAT}\". They are a valid seed phrase of a " +
                        "different, empty wallet. Keep the password somewhere else.",
                    NoticeKind.Success,
                )
                val steps = nextSteps(state.adviceLevel, state.closeAvailable)
                if (steps.isEmpty()) {
                    Notice(
                        "Then destroy any copy of the real phrase you no longer need. Optional: put a small amount in " +
                            "this phrase's wallet as a decoy (see How it works).",
                    )
                } else {
                    Text(
                        "Next steps (${state.adviceLevel?.title} level)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    for (step in steps) AdviceItem(step)
                }
            } else {
                Notice(
                    "Every password gives a valid phrase. Before relying on this one, check that a wallet restored " +
                        "from it shows your addresses.",
                    NoticeKind.Warning,
                )
            }
        },
        bottom = {
            if (masking) {
                OutlinedButton(onClick = { state.startCheck() }, Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Check what I wrote")
                }
            }
            Button(onClick = { state.wipe() }, Modifier.fillMaxWidth().height(48.dp)) { Text("Done: clear everything") }
        },
    )
}

@Composable
private fun ColumnScope.CheckStep(state: AppState) {
    StepLayout(
        content = {
            Text("Type the masked phrase from your written copy.", style = MaterialTheme.typography.bodyMedium)
            PhraseEditor(state.check, countLocked = true)
            if (state.check.complete) {
                val wrong = state.checkMismatches()
                if (wrong.isEmpty()) Notice("✓ Your copy matches.", NoticeKind.Success)
                else Notice("Your copy differs at word ${wrong.joinToString(", ")}. Correct it.", NoticeKind.Error)
            }
        },
        bottom = {
            if (state.check.complete) {
                Button(onClick = { state.finishCheck() }, Modifier.fillMaxWidth().height(48.dp)) { Text("Back to the result") }
            } else {
                PhraseKeyboard(state.check)
            }
        },
    )
}

@Composable
private fun ColumnScope.AboutScreen(state: AppState) {
    TopBar(state, "How it works", onBack = { state.back() })
    StepLayout(
        content = {
            Section(
                "What Seedcoy does",
                "Your seed phrase's 128 to 256 bits go through a 4-round Feistel network keyed by Argon2id of your " +
                    "password, and come out as another valid BIP39 phrase of the same length. The same password runs " +
                    "it backwards. Nothing else is stored anywhere: no salt, no file, no account.",
            )
            Section(
                "The decoy wallet",
                "The masked phrase is a real seed phrase. Restore it once in a wallet app and send its wallet a " +
                    "small amount you can afford to lose. Whoever finds your masked phrase sees an ordinary wallet " +
                    "with a little in it, and has no sign there's anything else. If that decoy is ever emptied, your " +
                    "masked phrase was found: move your real funds to a new seed.",
            )
            Section(
                "Your password",
                "It's the only thing protecting the masked phrase, and it can't be reset. The salt is fixed (there " +
                    "is nowhere to store a random one), so use a password nobody could guess: the suggested 8 random " +
                    "words are about 88 bits. Keep it apart from the masked phrase, never on the same paper.",
            )
            Section(
                "Checking a result",
                "There is no check value: every password turns every phrase into some valid phrase. That's what " +
                    "makes the masked phrase deniable, and it means a typo gives a wrong phrase without an error. " +
                    "Check an unmasked phrase by its wallet: restored in your wallet app, it must show your addresses.",
            )
            Section(
                "Without this app",
                "FORMAT.md describes the method precisely, and seedcoy.py (one file of Python, free to use for any " +
                    "purpose) masks and unmasks on any computer, offline. Both are in Seedcoy's repository.",
            )
            Section(
                "What it protects, and what it doesn't",
                "No network permission, no text fields (its own keyboards), no clipboard, no backups; on Android, " +
                    "no screenshots or screen recording. iOS doesn't let apps block screenshots: Seedcoy hides its " +
                    "screen while it's being recorded or mirrored, and when you leave it. Leaving the app clears " +
                    "everything, and so do a few minutes without a touch. A phone with malware on it can still see " +
                    "what you type: use a phone you trust, offline.",
            )
            Section(
                "Other apps on the phone",
                "Seedcoy can only guard its own window. On Android 12 and later it hides other apps' overlays while it's " +
                    "on screen; on every version it ignores taps that come through another app's window, and says so. " +
                    "It names the installed apps that have accessibility access (they can read the screen and tap for " +
                    "you), warns when USB or wireless debugging is on (a paired computer can read the screen and replace " +
                    "the app), and covers its screen when another window is in front of it. Nothing inside an app can " +
                    "tell a fake Seedcoy from the real one: install it only from its official release page.",
            )
            Section(
                "How careful to be",
                "The start page's safety advice level (Basic to Maximum) picks the advice the start page, the password " +
                    "and the masked result give. It changes nothing else, and the warnings about what's wrong right now " +
                    "show at every level. SAFETY-LEVELS.md in Seedcoy's repository is the printable checklist, and " +
                    "HEIR-SHEET.md what your heirs need to know.",
            )
            Section(
                "BIP39 passphrase",
                "If your wallet also uses a BIP39 passphrase (a \"25th word\"), that's separate: you still need it " +
                    "after unmasking.",
            )
            Section("Use at your own risk", DISCLAIMER)
            Section(
                "Support Seedcoy",
                "Seedcoy is free and has no ads. If you've found it useful, you can support its development with a " +
                    "donation.",
            )
            // Opened in the browser, only when tapped and confirmed (Confirmation). Leaving Seedcoy clears what was
            // entered (MainActivity.onStop, ContentView on iOS).
            TextButton(onClick = { state.askLink(DONATE_URL) }) { Text("Donate") }
            Text(
                "The link opens in your browser. Leaving Seedcoy clears what you've typed in it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        bottom = {},
    )
}

/** Where to donate (as in SeedTag). The app's only link: opened in the browser, only when tapped. */
private const val DONATE_URL = "https://github.com/zivke/.github/blob/main/DONATE.md"

/** On the start page, at every safety level. */
private const val BETA_NOTICE =
    "Seedcoy is beta software, still in development. Before relying on a masked phrase, unmask it once (with " +
        "seedcoy.py on a computer, if you can) and keep another copy of your seed phrase until you have."

private const val DISCLAIMER =
    "Seedcoy comes without any warranty, and its developer is not responsible for any loss or damage from using it, " +
        "including a lost seed or lost funds. It's beta software, still in development. Make sure yourself that " +
        "there's no malware on the phone before you enter a seed phrase: Seedcoy defends against some attacks by " +
        "other apps, but it can't cover every possible one, and if the phone is compromised, so may be your seed."

/**
 * On the start page, whether the phone is offline right now, where the platform can tell (Android). The banners say it
 * again where words or a password are typed or shown.
 */
@Composable
private fun OfflineStatus(radios: Radios?, canClose: Boolean) {
    if (radios == null) return
    val restart = (if (canClose) " When you're done, close Seedcoy (✕) and restart" else " When you're done, restart") +
        " the phone before turning airplane mode off: some malware doesn't survive a restart."
    when {
        radios.offline -> Banner(
            NoticeKind.Success,
            "Airplane mode is on",
            "Wi-Fi and Bluetooth are off too, so other apps can't send out what you type or see here.$restart",
        )
        radios.airplane -> Banner(
            NoticeKind.Error,
            "Airplane mode is on, but ${radios.stillOn} on",
            "Airplane mode doesn't always switch them off. Another app could send out what you type or see here " +
                "through it: turn it off in the quick settings.",
        )
        else -> Banner(
            NoticeKind.Error,
            "Airplane mode is off",
            "Seedcoy itself can't go online, but other apps on this phone can. If one of them is malware, it could send " +
                "your seed phrase or password out the moment you type it. Turn on airplane mode before you start, and " +
                "check that Wi-Fi and Bluetooth go off with it.",
        )
    }
}

@Composable
private fun Section(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
