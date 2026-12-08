// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.material3.Switch
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import rs.zivke.seedcoy.core.Seedcoy
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.RowScope

/** The whole app, on Android and iOS alike. */
@Composable
fun App(controller: AppController) {
    val state = controller.state
    SeedcoyTheme {
        Surface(Modifier.fillMaxSize().countTouches(state), color = MaterialTheme.colorScheme.background) {
            IdleWatch(state)
            Veiled(state) {
                Box(Modifier.fillMaxSize()) {
                    // Under an open question, the screen is out of a screen reader's reach: only the question is read.
                    // Most questions also hide it: blurred, or covered where blur doesn't work (Confirm.hidesScreen).
                    val asking = state.confirm != null
                    val hiding = state.confirm?.hidesScreen == true
                    val banners: @Composable () -> Unit = {
                        Banners(state, state.openSettings?.let { { page: SettingsPage -> state.askSettings(page) } })
                    }
                    CompositionLocalProvider(LocalBanners provides banners) {
                    // A column as wide as a large phone at most, in the middle: on a tablet or an unfolded phone (where
                    // Android 16 ignores the portrait lock) lines of text, the word grid and the keyboards stay at a
                    // size that reads and types well instead of stretching across the screen.
                    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize()
                            .then(if (asking) Modifier.clearAndSetSemantics {} else Modifier)
                            .then(if (hiding && canBlur) Modifier.blur(20.dp) else Modifier),
                    ) {
                        when (state.screen) {
                            Screen.Home -> HomeScreen(state)
                            Screen.About -> AboutScreen(state)
                            Screen.Licenses -> LicensesScreen(state)
                            Screen.Mask, Screen.Unmask -> FlowScreen(state)
                        }
                    }
                    }
                    }
                    if (hiding && !canBlur) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    Confirmation(state)
                }
            }
        }
    }
}

/** The widest the app's column gets ([App]): a large phone's width, centred on tablets and unfolded phones. */
private val MAX_CONTENT_WIDTH = 600.dp

/** The top bar (← Back, the title, and on Android **✕** to close Seedcoy), then the banners about the phone. */
@Composable
private fun TopBar(state: AppState, title: String, onBack: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.Back, contentDescription = "Back") }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp).weight(1f).semantics { heading() },
        )
        if (state.closeAvailable) {
            // Asks, then ends Seedcoy: clears everything, takes it out of Recents and ends its process (MainActivity).
            IconButton(onClick = { state.askClose() }) { Icon(Icons.Close, contentDescription = "Close Seedcoy") }
        }
    }
}

/**
 * The banners about the phone, at the top of every screen's scrolling content (StepLayout): several at once would
 * otherwise push the task off the screen.
 */
private val LocalBanners = staticCompositionLocalOf<@Composable () -> Unit> { {} }

/** Scrolling content above, the keyboard and buttons pinned below. */
@Composable
private fun ColumnScope.StepLayout(
    content: @Composable ColumnScope.() -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LocalBanners.current()
            content()
        }
        ScrollHints(scroll, MaterialTheme.colorScheme.background)
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = bottom,
    )
}

@Composable
private fun ColumnScope.HomeScreen(state: AppState) {
    TopBar(state, "", onBack = null)
    StepLayout(
        content = {
            if (state.idleCleared) {
                Notice(
                    "Seedcoy cleared what you entered: nothing was touched for " +
                        "${(AppState.IDLE_WARN_MS + AppState.IDLE_GRACE_MS) / 60_000} minutes.",
                )
            }
            Hero()
            SectionLabel("What do you want to do?")
            TaskCard(
                Icons.Lock,
                "Mask a seed phrase",
                "Turn your real phrase into a decoy phrase that only your password turns back",
                prominent = true,
            ) { state.open(Screen.Mask) }
            TaskCard(
                Icons.Unlock,
                "Unmask a phrase",
                "Get the real phrase back from the masked words and the password",
            ) { state.open(Screen.Unmask) }
            SectionLabel("Good to know")
            MaskDiagram()
            InfoCard(
                listOf(
                    InfoRow(
                        Icons.Info, NoticeKind.Info, "Store the masked phrase, not the real one",
                        "Whoever finds it sees an ordinary wallet; without your password they can't get to the real one.",
                    ),
                    InfoRow(
                        Icons.Warning, NoticeKind.Warning, "The password is the only key",
                        "Nobody can recover a forgotten password, not even Seedcoy. Every password unmasks to some valid " +
                            "phrase, so a wrong one doesn't show an error.",
                    ),
                    InfoRow(Icons.Warning, NoticeKind.Warning, "Beta", BETA_NOTICE),
                ),
            )
            OfflineStatus(state.device.radios, state.closeAvailable)
            BeforeYouStart(state)
            SectionLabel("More")
            TaskCard(Icons.Info, "How it works", "The decoy wallet, the password, safety, about Seedcoy") {
                state.open(Screen.About)
            }
            Text(
                "Format ${Seedcoy.FORMAT} · beta · free and open source",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
            )
        },
        bottom = {},
    )
}

internal class InfoRow(val icon: ImageVector, val kind: NoticeKind, val title: String, val text: String)

/** Several short notes in one quiet card, divided by hairlines: lighter than a stack of notices. */
@Composable
private fun InfoCard(rows: List<InfoRow>) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)) {
        rows.forEachIndexed { i, r ->
            if (i > 0) HorizontalDivider(Modifier.padding(start = 50.dp), color = c.outlineVariant)
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(
                    r.icon, contentDescription = null, modifier = Modifier.size(22.dp),
                    tint = if (r.kind == NoticeKind.Info) c.secondary else LocalExtra.current.advice,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(r.title, style = MaterialTheme.typography.titleSmall, color = c.onSurface)
                    Text(r.text, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                }
            }
        }
    }
}

/** The coin, the name, what it does and its two promises. */
@Composable
private fun ColumnScope.Hero() {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(112.dp).clip(CircleShape)
                .background(Brush.radialGradient(listOf(c.primary.copy(alpha = 0.22f), c.primary.copy(alpha = 0f)))),
            contentAlignment = Alignment.Center,
        ) {
            Image(MaskedCoin, contentDescription = null, modifier = Modifier.size(80.dp)) // the logo: nothing to read out
        }
        Text("Seedcoy", style = MaterialTheme.typography.headlineMedium, color = c.onSurface)
        Text(
            "Turns your seed phrase into a different, valid seed phrase, using a password. Only that password turns it back.",
            style = MaterialTheme.typography.bodyLarge,
            color = c.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Promise(Icons.Offline, "No internet")
            Promise(Icons.Bin, "Nothing saved")
        }
    }
}

@Composable
private fun Promise(icon: ImageVector, text: String) {
    Row(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** A task to start: a big card with an icon, its name and a line on what it does. [prominent]: the main one. */
@Composable
private fun TaskCard(icon: ImageVector, title: String, subtitle: String, prominent: Boolean = false, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val bg = if (prominent) c.primary else c.surfaceContainerHigh
    val fg = if (prominent) c.onPrimary else c.onSurface
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = bg,
        contentColor = fg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (prominent) c.onPrimary.copy(alpha = 0.14f) else c.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = if (prominent) fg else c.primary, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.78f))
            }
            Icon(Icons.Forward, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ColumnScope.FlowScreen(state: AppState) {
    val masking = state.masking
    val scope = rememberCoroutineScope()
    val back: () -> Unit = { state.back() }
    TopBar(state, if (masking) "Mask a seed phrase" else "Unmask a phrase", onBack = if (state.step == Step.Working) null else back)
    when (state.step) {
        Step.Phrase -> StepLayout(
            content = {
                FlowHeader(state)
                Text(
                    if (masking) "Type the seed phrase you want to hide, word by word. English BIP39 phrases only: " +
                        "not Electrum, SLIP-39 (Shamir) or Monero seeds."
                    else "Type the masked phrase, exactly as you wrote it down.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PhraseEditor(state.phrase)
            },
            bottom = {
                if (state.phrase.complete && state.phrase.error() == null) {
                    Button(onClick = { state.toReview() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Check the words") }
                } else {
                    PhraseKeyboard(state.phrase)
                }
            },
        )
        Step.Review -> ReviewStep(state)
        Step.Password -> PasswordStep(state, onSubmit = { state.submit(scope) })
        Step.Working -> StepLayout(
            content = {
                FlowHeader(state)
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                Text(state.progressLabel, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Argon2id makes every password guess slow on purpose; this takes a few seconds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.technical) TechNote("What runs", FORMAT_LINES)
            },
            bottom = {},
        )
        Step.Result -> ResultStep(state)
        Step.Check -> CheckStep(state)
    }
}

/** The steps of a task, in order; Working is part of the password step, Check part of the result. */
internal fun stepNumber(step: Step): Int = when (step) {
    Step.Phrase -> 1
    Step.Review -> 2
    Step.Password, Step.Working -> 3
    Step.Result, Step.Check -> 4
}

internal const val FLOW_STEPS = 4

internal fun stepTitle(step: Step, masking: Boolean): String = when (step) {
    Step.Phrase -> if (masking) "Type your seed phrase" else "Type the masked phrase"
    Step.Review -> "Check the words"
    Step.Password -> if (masking) "Set a password" else "Type the password"
    Step.Working -> if (masking) "Masking…" else "Unmasking…"
    Step.Result -> if (masking) "Your masked phrase" else "Your unmasked phrase"
    Step.Check -> "Check your written copy"
}

/** Where the task is: the step bar and the step's title. */
@Composable
private fun FlowHeader(state: AppState) {
    StepHeader(stepNumber(state.step), FLOW_STEPS, stepTitle(state.step, state.masking))
}

/**
 * The whole phrase, to compare with the written one, word by word, before the password (from SeedTag): the checksum
 * lets a wrong word that's another BIP39 word through about once in 2^(words / 3) times, and nothing later notices.
 * *They match* needs the words shown. A word tapped goes back to fix it.
 */
@Composable
private fun ColumnScope.ReviewStep(state: AppState) {
    val masking = state.masking
    val p = state.phrase
    val odds = 1 shl (p.count / 3)
    StepLayout(
        content = {
            FlowHeader(state)
            Text(
                if (masking) "Compare every word with your written seed phrase, in order. Tap a word to fix it."
                else "Compare every word with your written masked phrase, in order. Tap a word to fix it.",
                style = MaterialTheme.typography.bodyLarge,
            )
            WordGrid(
                count = p.words.size,
                word = { if (p.hidden) HIDDEN_WORD else p.words[it] },
                spoken = { if (p.hidden) "word ${it + 1}, hidden" else "word ${it + 1}, ${p.words[it]}" },
                onTap = { state.fixWord(it) },
                tapLabel = "fix this word",
            )
            ShowWordsButton(p.hidden) { p.hidden = !p.hidden }
            Notice(
                "The checksum catches most typos, but a wrong word that's another valid word gets through about once in " +
                    "$odds times with ${p.count} words, and nothing after this step would notice: " +
                    (if (masking) "the masked phrase would hide the wrong seed." else "you'd get a wrong phrase, with no error."),
                NoticeKind.Advice,
                title = "Why check",
            )
        },
        bottom = {
            if (p.hidden) {
                Text(
                    "Show the words to compare them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            ButtonPair(
                secondary = "Fix a word", onSecondary = { state.fixWord() },
                primary = "They match", onPrimary = { state.toPassword() }, primaryEnabled = !p.hidden,
            )
        },
    )
}

@Composable
private fun ColumnScope.PasswordStep(state: AppState, onSubmit: () -> Unit) {
    val pw = state.password
    @Suppress("UNUSED_VARIABLE")
    val redraw = pw.version
    when {
        !state.masking -> UnmaskPassword(state, onSubmit)
        pw.generated && !pw.written -> SuggestedPassword(state)
        pw.generated -> RepeatSuggested(state, onSubmit)
        else -> OwnPassword(state, onSubmit)
    }
}

/**
 * The suggested password on screen, word by word, to write down (from SeedTag). No keys: nothing to type yet. Once
 * written down it's hidden for good and typed again from the paper.
 */
@Composable
private fun ColumnScope.SuggestedPassword(state: AppState) {
    val pw = state.password
    val words = pw.suggestedWords()
    StepLayout(
        content = {
            FlowHeader(state)
            Text(
                "Seedcoy picked ${words.size} words at random. They're the password: the only way back to your seed.",
                style = MaterialTheme.typography.bodyLarge,
            )
            WordGrid(words.size, { words[it] }, { "password word ${it + 1}, ${words[it]}" })
            state.passwordStrength()?.let { StrengthMeter(it) }
            Notice(
                "On paper, twice, labelled \"Seedcoy ${Seedcoy.FORMAT} password\", away from the masked phrase. " +
                    "The label stops anyone, you included, from taking it for a seed phrase. Nobody can recover it, " +
                    "not even Seedcoy.",
                NoticeKind.Warning,
                title = "Write it down now",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { state.askNewPassword() }) { Text("Different words") }
                TextButton(onClick = { state.askOwnPassword() }) { Text("Type my own instead") }
            }
        },
        bottom = {
            Button(onClick = { state.passwordWritten() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("I've written it down")
            }
        },
    )
}

@Composable
private fun ColumnScope.RepeatSuggested(state: AppState, onSubmit: () -> Unit) {
    val pw = state.password
    StepLayout(
        content = {
            FlowHeader(state)
            Text(
                "Now type the password again, from what you wrote: that's how you know your copy is right.",
                style = MaterialTheme.typography.bodyLarge,
            )
            // The suggestion itself, hidden for good: not even its length is drawn.
            val c = MaterialTheme.colorScheme
            val label: @Composable RowScope.() -> Unit = {
                Icon(Icons.Lock, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Text(
                    "Suggested password · ${pw.suggestedWords().size} words, hidden",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
            val box = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
                .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            if (LocalDensity.current.fontScale <= 1.3f) {
                Row(box, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    label()
                    TextButton(onClick = { state.showPasswordAgain() }) { Text("Show again") }
                }
            } else {
                // A large font: beside the button, the text would get a few letters' width.
                Column(box.padding(top = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        label()
                    }
                    TextButton(onClick = { state.showPasswordAgain() }, Modifier.align(Alignment.End)) { Text("Show again") }
                }
            }
            SecretField("Typed from your copy", pw, PwField.Confirm, revealDefault = false)
            MatchLine(state)
            state.error?.let { Notice(it, NoticeKind.Error) }
        },
        bottom = {
            MaskButton(state, onSubmit)
            PasswordKeyboard(pw)
        },
    )
}

@Composable
private fun ColumnScope.OwnPassword(state: AppState, onSubmit: () -> Unit) {
    val pw = state.password
    StepLayout(
        content = {
            FlowHeader(state)
            passwordAdvice(state.adviceLevel)?.let { AdviceItem(it) }
            SecretField("Password", pw, PwField.Main, revealDefault = false)
            state.passwordStrength()?.let { StrengthMeter(it) }
            if (state.technical) {
                TechNote(
                    "How it's rated",
                    listOf(
                        "Typed text: about 2 bits a character, at most log2(alphabet), counting distinct characters only.",
                        if (state.diceWords) "Distinct BIP39 words in lower case, one space apart: 11 bits a word (coins or dice)."
                        else "BIP39 words: rated as typed text below Paranoid, since they may be chosen.",
                        "Weak < ${AppState.MIN_BITS} bits ≤ fair < ${AppState.STRONG_BITS} ≤ strong.",
                    ),
                )
            }
            SecretField("Password again", pw, PwField.Confirm, revealDefault = false)
            MatchLine(state)
            if (pw.straySpaces()) {
                Notice(
                    "It starts or ends with a space, or has two spaces in a row. On paper they can't be seen, and the " +
                        "password must be typed exactly: remove them.",
                    NoticeKind.Error,
                )
            }
            val shared = pw.sharedWith(state.phrase.words)
            if (shared.isNotEmpty()) {
                Notice(
                    "${positions("Word", shared)} of the password ${if (shared.size == 1) "is" else "are"} also in your " +
                        "seed phrase. Whoever guesses the password is helped by every word they can see: pick other words.",
                    NoticeKind.Advice,
                )
            }
            state.error?.let { Notice(it, NoticeKind.Error) }
            TextButton(onClick = { state.askNewPassword() }) { Text("Suggest a strong password instead") }
        },
        bottom = {
            MaskButton(state, onSubmit)
            PasswordKeyboard(pw)
        },
    )
}

@Composable
private fun ColumnScope.UnmaskPassword(state: AppState, onSubmit: () -> Unit) {
    val pw = state.password
    StepLayout(
        content = {
            FlowHeader(state)
            Text(
                "Type it exactly as written: capitals and spaces count.",
                style = MaterialTheme.typography.bodyLarge,
            )
            SecretField("Password", pw, PwField.Main, revealDefault = false)
            val off = pw.offListWords()
            if (off.isNotEmpty()) {
                Notice(
                    "${positions("Word", off)} ${if (off.size == 1) "isn't a word" else "aren't words"} from the BIP39 " +
                        "list. A suggested password is made only of list words: check against your copy.",
                    NoticeKind.Advice,
                )
            }
            if (pw.straySpaces()) {
                Notice(
                    "It starts or ends with a space, or has two in a row. If your copy doesn't, remove them.",
                    NoticeKind.Advice,
                )
            }
            Notice(
                "Any password gives a valid phrase: a typo gives the wrong one, without an error.",
                NoticeKind.Info,
            )
            state.error?.let { Notice(it, NoticeKind.Error) }
        },
        bottom = {
            MaskButton(state, onSubmit)
            PasswordKeyboard(pw)
        },
    )
}

/** "Word 3", "Words 2 and 5", "Words 1, 4 and 6": positions only, never the words. */
internal fun positions(noun: String, at: List<Int>): String = when (at.size) {
    1 -> "$noun ${at[0]}"
    else -> "${noun}s ${at.dropLast(1).joinToString(", ")} and ${at.last()}"
}

/** Under the repeated password: whether it matches so far. */
@Composable
private fun MatchLine(state: AppState) {
    val pw = state.password
    if (pw.confirm.isEmpty()) return
    val ok = pw.matches()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (ok) Icons.Check else Icons.Info,
            contentDescription = null,
            tint = if (ok) LocalExtra.current.success else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            if (ok) "The passwords match." else "Doesn't match yet.",
            style = MaterialTheme.typography.bodySmall,
            color = if (ok) LocalExtra.current.success else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MaskButton(state: AppState, onSubmit: () -> Unit) {
    Button(onClick = onSubmit, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Icon(if (state.masking) Icons.Lock else Icons.Unlock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(if (state.masking) "Mask" else "Unmask")
    }
}

@Composable
private fun ColumnScope.ResultStep(state: AppState) {
    val masking = state.masking
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(Unit) { haptic.performHapticFeedback(HapticFeedbackType.Confirm) }
    val n = state.result.size
    StepLayout(
        content = {
            FlowHeader(state)
            // Announced by a screen reader as it appears: what happened, never the words.
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(LocalExtra.current.successContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Check, contentDescription = null, tint = LocalExtra.current.success, modifier = Modifier.size(18.dp))
                }
                Text(
                    if (masking) "Masked: $n words, Seedcoy ${Seedcoy.FORMAT}" else "Unmasked: $n words",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            WordGrid(n, { state.result[it] }, hidden = state.resultHidden)
            ShowWordsButton(state.resultHidden) { state.resultHidden = !state.resultHidden }
            if (state.technical) {
                TechNote(
                    "Check it without this app",
                    listOf(
                        if (masking) "python3 -I seedcoy.py unmask" else "python3 -I seedcoy.py mask",
                        "On an offline computer, with the same password, it gives back " +
                            (if (masking) "your seed phrase." else "the masked phrase.") +
                            " It asks for the words and the password without echo.",
                    ),
                )
            }
            if (masking) {
                Notice(
                    "On paper or metal, away from the password, with no label: nothing that says Seedcoy or hints " +
                        "at a password. To anyone else it's an ordinary wallet's seed phrase. The version " +
                        "(${Seedcoy.FORMAT}) goes on the password's copies and the heir sheet instead.",
                    NoticeKind.Success,
                    title = "Write these words down",
                )
                val steps = nextSteps(state.adviceLevel, state.closeAvailable)
                if (steps.isEmpty()) {
                    Notice(
                        "Then destroy any copy of the real phrase you no longer need. Optional: put a small amount in " +
                            "this phrase's wallet as a decoy (see How it works).",
                    )
                } else {
                    SectionLabel("Next steps · ${state.adviceLevel?.title} level")
                    for (step in steps) AdviceItem(step)
                }
            } else {
                Notice(
                    "Every password gives a valid phrase, so a typo gives a wrong one, silently. Restore it in your " +
                        "wallet and check it shows your addresses before you rely on it.",
                    NoticeKind.Warning,
                    title = "Check it in the wallet",
                )
                SectionLabel("If the wallet looks empty")
                AdviceItem(
                    Advice(
                        "A wallet passphrase",
                        "If the wallet had a BIP39 passphrase (a \"25th word\"), add it in the wallet: Seedcoy never held " +
                            "it, and without it the wallet opens empty.",
                    ),
                )
                AdviceItem(
                    Advice(
                        "Another account or address type",
                        "Funds can sit under another account, or another address type (legacy, SegWit, Taproot), than the " +
                            "wallet shows first. Pick the one the wallet used before, or look in its advanced settings.",
                    ),
                )
                AdviceItem(
                    Advice(
                        "A typo in the password",
                        "Tap Try another password and type it again from your written copy: capitals and spaces count. " +
                            "The masked words stay.",
                    ),
                )
            }
            SectionLabel("When you're done")
            Text(
                "Done clears everything here. " + if (state.closeAvailable) {
                    "Close Seedcoy (✕) also ends the app, then restart the phone before it goes back online: some " +
                        "malware doesn't survive a restart."
                } else {
                    "Then restart the phone before it goes back online: some malware doesn't survive a restart."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.closeAvailable) {
                OutlinedButton(onClick = { state.askClose() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Close Seedcoy")
                }
            }
        },
        bottom = {
            if (masking) {
                OutlinedButton(onClick = { state.startCheck() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("Check what I wrote")
                }
            } else {
                OutlinedButton(onClick = { state.askRetryPassword() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text("Try another password")
                }
            }
            Button(onClick = { state.wipe() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Done: clear everything") }
        },
    )
}

@Composable
private fun ColumnScope.CheckStep(state: AppState) {
    StepLayout(
        content = {
            FlowHeader(state)
            Text("Type the masked phrase from your written copy.", style = MaterialTheme.typography.bodyMedium)
            PhraseEditor(state.check, countLocked = true)
            if (state.check.complete) {
                val wrong = state.checkMismatches()
                val haptic = LocalHapticFeedback.current
                LaunchedEffect(wrong) {
                    haptic.performHapticFeedback(if (wrong.isEmpty()) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                }
                if (wrong.isEmpty()) Notice("✓ Your copy matches.", NoticeKind.Success)
                else Notice("Your copy differs at word ${wrong.joinToString(", ")}. Correct it.", NoticeKind.Error)
            }
        },
        bottom = {
            if (state.check.complete) {
                Button(onClick = { state.finishCheck() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Back to the result") }
            } else {
                PhraseKeyboard(state.check)
            }
        },
    )
}

@Composable
private fun ColumnScope.AboutScreen(state: AppState) {
    val c = MaterialTheme.colorScheme
    TopBar(state, "How it works", onBack = { state.back() })
    StepLayout(
        content = {
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(c.surfaceContainer).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(MaskedCoin, contentDescription = null, modifier = Modifier.size(56.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Seedcoy", style = MaterialTheme.typography.titleLarge)
                    Text(
                        listOfNotNull(state.version?.let { "Version $it" }, "beta", "format ${Seedcoy.FORMAT}")
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                    )
                    Text("Free and open source, GPL-3.0", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
            }

            SectionLabel("How it works")
            MaskDiagram()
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
                "BIP39 passphrase",
                "If your wallet also uses a BIP39 passphrase (a \"25th word\"), that's separate: you still need it " +
                    "after unmasking. Seedcoy works with English BIP39 phrases only: not Electrum, SLIP-39 or Monero seeds.",
            )
            Section(
                "Without this app",
                "FORMAT.md describes the method precisely, and seedcoy.py (one file of Python, free to use for any " +
                    "purpose) masks and unmasks on any computer, offline. Both are in Seedcoy's repository.",
            )

            SectionLabel("Safety")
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
                "Closing Seedcoy",
                if (state.closeAvailable) {
                    "✕ at the top right clears everything and ends Seedcoy, so even the copies in memory that clearing " +
                        "can't reach go with it. Then restart the phone before it goes back online."
                } else {
                    "Leaving Seedcoy clears everything. To end it too, swipe it away in the app switcher, then restart " +
                        "the phone before it goes back online."
                },
            )

            SectionLabel("Privacy")
            Section(
                "Nothing leaves the phone",
                "Seedcoy has no network permission, no analytics, no crash reports, no account and no ads. It saves " +
                    "nothing: not your phrases, not your password, not your settings. The safety level resets each time " +
                    "it opens. The two links below open in your browser, only when you tap them.",
            )

            SectionLabel("Open source")
            Section(
                "Read it, build it, check it",
                "Seedcoy's code, FORMAT.md, seedcoy.py and the test vectors are public: GPL-3.0-or-later, and 0BSD for " +
                    "the format, seedcoy.py and the vectors, so anyone can recover a phrase without this app.",
            )
            LinkRow(Icons.Eye, "Source code", REPO_URL.removePrefix("https://")) { state.askLink(REPO_URL) }
            LinkRow(Icons.Info, "Licences", "The full texts of the licences Seedcoy and its parts use") {
                state.screen = Screen.Licenses
            }

            SectionLabel("Technical details")
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
                    .toggleable(value = state.technical, role = Role.Switch) { state.technical = it }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Show technical details", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "The format's parameters, seedcoy.py commands and how passwords are rated, in the steps " +
                            "where they apply. Off each time Seedcoy opens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                }
                Switch(checked = state.technical, onCheckedChange = null)
            }
            if (state.technical) {
                TechNote("Format ${Seedcoy.FORMAT}", FORMAT_LINES)
                TechNote(
                    "In memory",
                    listOf(
                        "Words: the wordlist's own String objects, never copies.",
                        "Typed letters and passwords: char arrays, zeroed.",
                        "Entropy, key, Feistel halves and Argon2id's 64 MiB: byte arrays, zeroed after use.",
                        "Cleared on leaving the app, on Done and after the idle timeout; ✕ (Android) ends the process.",
                    ),
                )
                TechNote(
                    "seedcoy.py",
                    listOf(
                        "python3 -I seedcoy.py mask",
                        "python3 -I seedcoy.py unmask",
                        "python3 -I seedcoy.py selftest",
                        "python3 -I -S seedcoy.py apk-cert seedcoy.apk",
                    ),
                )
            }

            SectionLabel("Use at your own risk")
            Text(DISCLAIMER, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)

            SectionLabel("Support Seedcoy")
            Text(
                "Seedcoy is free and has no ads. If you've found it useful, you can support its development with a " +
                    "donation. The page opens in your browser; leaving Seedcoy clears what you've typed in it.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
            )
            // Opened in the browser, only when tapped and confirmed (Confirmation). Leaving Seedcoy clears what was
            // entered (MainActivity.onStop, ContentView on iOS).
            OutlinedButton(onClick = { state.askLink(DONATE_URL) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Donate") }
        },
        bottom = {},
    )
}

/** A tappable row: an icon, a title and a line, and a chevron. */
@Composable
private fun LinkRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        Icon(Icons.Forward, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

/** What each licence covers, in the order shown; the texts come from LICENSES/ (LicenseTexts, generated). */
internal val LICENSE_USES = listOf(
    "GPL-3.0-or-later" to "Seedcoy itself",
    "0BSD" to "FORMAT.md, seedcoy.py and the test vectors",
    "MIT" to "The BIP39 English word list (BIP-0039's authors)",
    "Apache-2.0" to "Kotlin, kotlinx.coroutines, Compose Multiplatform and AndroidX",
)

@Composable
private fun ColumnScope.LicensesScreen(state: AppState) {
    TopBar(state, "Licences", onBack = { state.back() })
    StepLayout(
        content = {
            for ((id, uses) in LICENSE_USES) {
                var open by remember(id) { mutableStateOf(false) }
                val c = MaterialTheme.colorScheme
                Column(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
                        .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(id, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                    Text(uses, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                    if (open) {
                        Text(
                            LicenseTexts.byId.getValue(id),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    NoticeAction(if (open) "Hide the text" else "Show the text") { open = !open }
                }
            }
        },
        bottom = {},
    )
}

/** The format, in short, for the technical notes (FORMAT.md is the reference). */
private val FORMAT_LINES = listOf(
    "Key: Argon2id of the NFKD password, salt \"seedcoy-v1-salt\", t ${Seedcoy.ARGON2_ITERATIONS}, " +
        "${Seedcoy.ARGON2_MEMORY_KIB / 1024} MiB, p ${Seedcoy.ARGON2_LANES}, ${Seedcoy.KEY_LENGTH} bytes.",
    "Then ${Seedcoy.ROUNDS} rounds of an HMAC-SHA256 Feistel network over the entropy (128 to 256 bits).",
    "The BIP39 checksum is computed again. FORMAT.md is the reference.",
)

/** The app's two links, both in About: opened in the browser, only when tapped and confirmed (as in SeedTag). */
private const val REPO_URL = "https://github.com/zivke/seedcoy"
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
            "Seedcoy can't go online, but other apps on this phone can: malware could send out what you type. Turn on " +
                "airplane mode before you start, and check that Wi-Fi and Bluetooth go off too.",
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
