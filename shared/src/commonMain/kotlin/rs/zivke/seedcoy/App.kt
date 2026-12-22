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
import androidx.compose.ui.semantics.isSensitiveData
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.CoroutineScope
import rs.zivke.seedcoy.core.Seedcoy
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.RowScope

/** The whole app, on Android and iOS alike. */
@Composable
fun App(controller: AppController) {
    val state = controller.state
    // Where masking and unmasking run: here, as long as the app is, not in the screen or question that started
    // them. A question's scope ends when it closes, and the veil takes the screens away, so the work started under
    // either was cancelled at once and "Masking…" stayed up for good.
    val work = rememberCoroutineScope()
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
                            Screen.Mask, Screen.Unmask -> FlowScreen(state, work)
                        }
                    }
                    }
                    }
                    if (hiding && !canBlur) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    Confirmation(state, work)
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
            IconButton(onClick = onBack) { Icon(Icons.Back, contentDescription = T.back) }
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
            IconButton(onClick = { state.askClose() }) { Icon(Icons.Close, contentDescription = T.closeSeedcoy) }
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
                    T.idleCleared(IDLE_MINUTES),
                )
            }
            Hero()
            SectionLabel(T.homeWhatToDo)
            val limit = state.device.memoryLimitMb
            if (state.device.tooLittleMemory && limit != null) {
                // Instead of the tasks: masking would fail every time here, so it isn't offered.
                Notice(T.unsupportedText(limit, MIN_MEMORY_MB), NoticeKind.Error, title = T.unsupportedTitle)
            } else {
                TaskCard(
                    Icons.Lock,
                    T.maskTitle,
                    T.maskTaskText,
                    prominent = true,
                ) { state.open(Screen.Mask) }
                TaskCard(
                    Icons.Unlock,
                    T.unmaskTitle,
                    T.unmaskTaskText,
                ) { state.open(Screen.Unmask) }
            }
            SectionLabel(T.homeGoodToKnow)
            MaskDiagram()
            InfoCard(
                listOf(
                    InfoRow(
                        Icons.Info, NoticeKind.Info, T.homeStoreMaskedTitle,
                        T.homeStoreMaskedText,
                    ),
                    InfoRow(
                        Icons.Warning, NoticeKind.Warning, T.homePasswordKeyTitle,
                        T.homePasswordKeyText,
                    ),
                    InfoRow(Icons.Warning, NoticeKind.Warning, T.beta, BETA_NOTICE),
                ),
            )
            OfflineStatus(state.device.radios, state.closeAvailable)
            BeforeYouStart(state)
            SectionLabel(T.homeMore)
            TaskCard(Icons.Info, T.howItWorks, T.homeHowItWorksText) {
                state.open(Screen.About)
            }
            Text(
                T.homeFooter(Seedcoy.FORMAT),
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
            T.tagline,
            style = MaterialTheme.typography.bodyLarge,
            color = c.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Promise(Icons.Offline, T.promiseNoInternet)
            Promise(Icons.Bin, T.promiseNothingSaved)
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
private fun ColumnScope.FlowScreen(state: AppState, scope: CoroutineScope) {
    val masking = state.masking
    val back: () -> Unit = { state.back() }
    TopBar(state, if (masking) T.maskTitle else T.unmaskTitle, onBack = if (state.step == Step.Working) null else back)
    when (state.step) {
        Step.Phrase -> StepLayout(
            content = {
                FlowHeader(state)
                Text(
                    if (masking) T.phraseIntroMask
                    else T.phraseIntroUnmask,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PhraseEditor(state.phrase, onCount = { state.askCount(it) }, onList = { state.askList(it) })
            },
            bottom = {
                if (state.phrase.complete && state.phrase.error() == null) {
                    Button(onClick = { state.toReview() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(T.checkTheWords) }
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
                // The bar moves only when a part of the work is done (Argon2id reports twelve times), so on a slow
                // phone it can sit still for seconds: it glides to each new value, and the spinner always turns, so
                // the screen never looks stuck while the work goes on.
                val shown by animateFloatAsState(state.progress, tween(durationMillis = 600), label = "progress")
                LinearProgressIndicator(progress = { shown }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
                    Text(state.progressLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
                Text(
                    T.workingNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.technical) TechNote(T.techWhatRuns, formatLines())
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

/** Without a touch for this long, everything is cleared (*Still there?* included). */
private const val IDLE_MINUTES = (AppState.IDLE_WARN_MS + AppState.IDLE_GRACE_MS) / 60_000

internal fun stepTitle(step: Step, masking: Boolean): String = when (step) {
    Step.Phrase -> if (masking) T.stepTypeSeed else T.stepTypeMasked
    Step.Review -> T.checkTheWords
    Step.Password -> if (masking) T.stepSetPassword else T.stepTypePassword
    Step.Working -> if (masking) T.stepMasking else T.stepUnmasking
    Step.Result -> if (masking) T.stepMaskedResult else T.stepUnmaskedResult
    Step.Check -> T.stepCheckCopy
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
                if (masking) T.reviewIntroMask
                else T.reviewIntroUnmask,
                style = MaterialTheme.typography.bodyLarge,
            )
            WordGrid(
                count = p.words.size,
                // getOrElse: a wipe empties the words before the screen goes, and the screen reader's text is read
                // again in between (DoneTest).
                word = { if (p.hidden) HIDDEN_WORD else p.words.getOrElse(it) { "" } },
                spoken = { T.wordSpoken(it + 1, if (p.hidden) null else p.words.getOrElse(it) { "" }) },
                onTap = { state.fixWord(it) },
                tapLabel = T.tapFixWord,
                letters = p.list.longest,
            )
            ShowWordsButton(p.hidden) { p.hidden = !p.hidden }
            Notice(
                T.reviewWhyCheckText(odds, p.count, masking),
                NoticeKind.Advice,
                title = T.reviewWhyCheck,
            )
        },
        bottom = {
            if (p.hidden) {
                Text(
                    T.reviewShowToCompare,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            ButtonPair(
                secondary = T.fixAWord, onSecondary = { state.fixWord() },
                primary = T.theyMatch, onPrimary = { state.toPassword() }, primaryEnabled = !p.hidden,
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
                T.suggestedIntro(words.size),
                style = MaterialTheme.typography.bodyLarge,
            )
            WordGrid(words.size, { words[it] }, { T.passwordWordSpoken(it + 1, words[it]) })
            state.passwordStrength()?.let { StrengthMeter(it) }
            Notice(
                T.writePasswordText(Seedcoy.FORMAT),
                NoticeKind.Warning,
                title = T.writeItDownNow,
            )
            if (state.diceWords) Notice(T.suggestedAtDiceLevel, NoticeKind.Advice)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { state.askNewPassword() }) { Text(T.differentWords) }
                TextButton(onClick = { state.askOwnPassword() }) { Text(T.typeMyOwnInstead) }
            }
        },
        bottom = {
            Button(onClick = { state.passwordWritten() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(T.writtenItDown)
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
                T.repeatIntro,
                style = MaterialTheme.typography.bodyLarge,
            )
            // The suggestion itself, hidden for good: not even its length is drawn.
            val c = MaterialTheme.colorScheme
            val label: @Composable RowScope.() -> Unit = {
                Icon(Icons.Lock, contentDescription = null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Text(
                    T.suggestedHidden(pw.suggestedWords().size),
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
                    TextButton(onClick = { state.showPasswordAgain() }) { Text(T.showAgain) }
                }
            } else {
                // A large font: beside the button, the text would get a few letters' width.
                Column(box.padding(top = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        label()
                    }
                    TextButton(onClick = { state.showPasswordAgain() }, Modifier.align(Alignment.End)) { Text(T.showAgain) }
                }
            }
            SecretField(T.typedFromCopy, pw, PwField.Confirm, revealDefault = false)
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
            SecretField(T.password, pw, PwField.Main, revealDefault = false)
            state.passwordStrength()?.let { StrengthMeter(it) }
            TextButton(onClick = { state.askNewPassword() }) { Text(T.suggestStrongInstead) }
            if (state.technical) {
                TechNote(
                    T.techHowRated,
                    listOf(
                        T.techRatedTyped,
                        T.techRatedChosenWords,
                        if (state.diceWords) T.techRatedDice
                        else T.techRatedWords,
                        T.techRatedScale(AppState.MIN_BITS, AppState.STRONG_BITS),
                    ),
                )
            }
            // As with a suggested password: written down first, then typed again from the paper, so the copy that
            // will be the only one once the real phrase is gone is the one that's checked.
            Notice(T.writePasswordText(Seedcoy.FORMAT), NoticeKind.Warning, title = T.writeItDownNow)
            Text(T.ownRepeatIntro, style = MaterialTheme.typography.bodyMedium)
            SecretField(T.typedFromCopy, pw, PwField.Confirm, revealDefault = false)
            MatchLine(state)
            if (pw.straySpaces()) {
                Notice(
                    T.straySpacesOwn,
                    NoticeKind.Error,
                )
            }
            if (pw.wordPassword() && !pw.generated) {
                Notice(T.wordPasswordText, NoticeKind.Info, title = T.wordPasswordTitle)
            }
            val shared = pw.sharedWith(state.phrase.words)
            if (shared.isNotEmpty()) {
                Notice(
                    T.sharedWords(shared),
                    NoticeKind.Advice,
                )
            }
            state.error?.let { Notice(it, NoticeKind.Error) }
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
                T.unmaskPasswordIntro,
                style = MaterialTheme.typography.bodyLarge,
            )
            // At the top: a check code that didn't match sends the user back here, and the keypad covers the bottom.
            state.error?.let { Notice(it, NoticeKind.Error) }
            SecretField(T.password, pw, PwField.Main, revealDefault = false)
            // On the password's copy, with the password.
            SecretField(T.checkCodeField, pw, PwField.Code, revealDefault = true)
            val off = pw.offListWords()
            if (off.isNotEmpty()) {
                Notice(
                    T.offListWords(off),
                    NoticeKind.Advice,
                )
            }
            if (pw.straySpaces()) {
                Notice(
                    T.straySpacesUnmask,
                    NoticeKind.Advice,
                )
            }
            if (pw.wordPassword()) {
                Notice(T.wordPasswordText, NoticeKind.Info, title = T.wordPasswordTitle)
            }
            Notice(T.unmaskWithCode, NoticeKind.Info)
        },
        bottom = {
            MaskButton(state, onSubmit)
            PasswordKeyboard(pw)
        },
    )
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
            if (ok) T.passwordsMatch else T.passwordsDontMatch,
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
        Text(if (state.masking) T.mask else T.unmask)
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
                    T.resultSummary(masking, n, Seedcoy.FORMAT),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            // getOrElse: Done empties the result before the screen goes, and the screen reader's text is read again in
            // between; result[it] crashed the app there (DoneTest).
            WordGrid(n, { state.result.getOrElse(it) { "" } }, hidden = state.resultHidden, letters = state.phrase.list.longest)
            ShowWordsButton(state.resultHidden) { state.resultHidden = !state.resultHidden }
            if (masking) state.resultCode?.let { CheckCodeCard(it, Seedcoy.FORMAT, state.resultHidden) }
            if (state.technical) {
                TechNote(
                    T.checkWithoutApp,
                    listOf(
                        if (masking) "python3 -I seedcoy.py unmask" else "python3 -I seedcoy.py mask",
                        T.checkWithoutAppText(masking),
                    ),
                )
            }
            if (masking) {
                Notice(
                    T.writeMaskedText(Seedcoy.FORMAT),
                    NoticeKind.Success,
                    title = T.writeTheseWordsDown,
                )
                Notice(T.staysText(true, IDLE_MINUTES), title = T.staysTitle)
                val steps = nextSteps(state.adviceLevel, state.closeAvailable)
                if (steps.isEmpty()) {
                    Notice(
                        T.resultMaskedThen,
                    )
                } else {
                    SectionLabel(T.nextSteps(state.adviceLevel?.title.orEmpty()))
                    steps.forEachIndexed { i, step -> AdviceItem(step, i + 1) }
                }
            } else {
                // Done cleared the next steps after masking, so what *Unmask it once* was for is said here.
                Notice(T.checkingCopiesText, NoticeKind.Advice, title = T.checkingCopiesTitle)
                if (state.resultCode != null) {
                    // The check code matched: this password and these words are the ones it was made with.
                    Notice(T.codeMatchedText, NoticeKind.Success, title = T.codeMatchedTitle)
                } else {
                    Notice(
                        T.resultUnmaskedCheck,
                        NoticeKind.Warning,
                        title = T.checkInWallet,
                    )
                }
                Notice(T.staysText(false, IDLE_MINUTES), title = T.staysTitle)
                // Even the right phrase opens an empty wallet without its passphrase or account.
                SectionLabel(T.walletLooksEmpty)
                AdviceItem(
                    Advice(
                        T.walletPassphraseTitle,
                        T.walletPassphraseText,
                    ),
                )
                AdviceItem(
                    Advice(
                        T.walletAccountTitle,
                        T.walletAccountText,
                    ),
                )
                // A typo is ruled out once the check code matched.
                if (state.resultCode == null) {
                    AdviceItem(
                        Advice(
                            T.walletTypoTitle,
                            T.walletTypoText,
                        ),
                    )
                }
            }
            SectionLabel(T.whenDone)
            Text(
                T.doneText(state.closeAvailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.closeAvailable) {
                OutlinedButton(onClick = { state.askClose() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(T.closeSeedcoy)
                }
            }
        },
        bottom = {
            if (masking) {
                OutlinedButton(onClick = { state.startCheck() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(T.checkWhatIWrote)
                }
            } else {
                OutlinedButton(onClick = { state.askRetryPassword() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(T.tryAnotherPassword)
                }
            }
            Button(onClick = { state.wipe() }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(T.doneClearEverything) }
        },
    )
}

@Composable
private fun ColumnScope.CheckStep(state: AppState) {
    val wordsChecked = state.check.complete && state.checkMismatches().isEmpty()
    val codeOk = state.checkCodeMatches()
    StepLayout(
        content = {
            FlowHeader(state)
            Text(T.checkIntro, style = MaterialTheme.typography.bodyMedium)
            PhraseEditor(state.check, countLocked = true)
            val haptic = LocalHapticFeedback.current
            if (state.check.complete) {
                val wrong = state.checkMismatches()
                LaunchedEffect(wrong) {
                    haptic.performHapticFeedback(if (wrong.isEmpty()) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                }
                if (wrong.isEmpty()) Notice(T.copyMatches, NoticeKind.Success, announce = true)
                else Notice(T.copyDiffers(wrong), NoticeKind.Error)
            }
            // Then the check code, as written on the password's copy: a miscopied code would read as a wrong password.
            if (wordsChecked && state.resultCode != null) {
                SecretField(T.checkCodeYourCopy, state.password, PwField.Code, revealDefault = true)
                codeOk?.let { ok ->
                    LaunchedEffect(ok) {
                        haptic.performHapticFeedback(if (ok) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                    }
                    if (ok) Notice(T.codeCopyMatches, NoticeKind.Success, announce = true) else Notice(T.codeCopyDiffers, NoticeKind.Error)
                }
            }
        },
        bottom = {
            when {
                !state.check.complete -> PhraseKeyboard(state.check)
                wordsChecked && state.resultCode != null && codeOk != true -> {
                    Button(onClick = { state.finishCheck() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(T.backToResult) }
                    PasswordKeyboard(state.password)
                }
                else ->
                    Button(onClick = { state.finishCheck() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(T.backToResult) }
            }
        },
    )
}

@Composable
private fun ColumnScope.AboutScreen(state: AppState) {
    val c = MaterialTheme.colorScheme
    TopBar(state, T.howItWorks, onBack = { state.back() })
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
                        T.aboutVersionLine(state.version, Seedcoy.FORMAT),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.onSurfaceVariant,
                    )
                    Text(T.aboutFreeOpenSource, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
            }

            SectionLabel(T.howItWorks)
            MaskDiagram()
            Section(
                T.aboutWhatTitle,
                T.aboutWhatText,
            )
            Section(
                T.aboutDecoyTitle,
                T.aboutDecoyText,
            )
            Section(
                T.aboutPasswordTitle,
                T.aboutPasswordText,
            )
            Section(
                T.aboutCheckingTitle,
                T.aboutCheckingText,
            )
            Section(
                T.aboutPassphraseTitle,
                T.aboutPassphraseText,
            )
            Section(
                T.aboutWithoutAppTitle,
                T.aboutWithoutAppText,
            )

            SectionLabel(T.aboutSafety)
            Section(
                T.aboutProtectsTitle,
                T.aboutProtectsText,
            )
            Section(
                T.aboutOtherAppsTitle,
                T.aboutOtherAppsText,
            )
            Section(
                T.aboutCarefulTitle,
                T.aboutCarefulText,
            )
            Section(
                T.aboutClosingTitle,
                if (state.closeAvailable) {
                    T.aboutClosingAndroid
                } else {
                    T.aboutClosingIos
                },
            )

            SectionLabel(T.aboutPrivacy)
            Section(
                T.aboutPrivacyTitle,
                T.aboutPrivacyText,
            )

            SectionLabel(T.aboutOpenSource)
            Section(
                T.aboutOpenSourceTitle,
                T.aboutOpenSourceText,
            )
            LinkRow(Icons.Eye, T.sourceCode, REPO_URL.removePrefix("https://")) { state.askLink(REPO_URL) }
            LinkRow(Icons.Info, T.licences, T.licencesText) {
                state.screen = Screen.Licenses
            }

            SectionLabel(T.technicalDetails)
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer)
                    .toggleable(value = state.technical, role = Role.Switch) { state.technical = it }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(T.showTechnical, style = MaterialTheme.typography.titleSmall)
                    Text(
                        T.showTechnicalText,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant,
                    )
                }
                Switch(checked = state.technical, onCheckedChange = null)
            }
            if (state.technical) {
                TechNote(T.formatTitle(Seedcoy.FORMAT), formatLines())
                TechNote(
                    T.techInMemory,
                    listOf(
                        T.techMemoryWords,
                        T.techMemoryTyped,
                        T.techMemoryBytes,
                        T.techMemoryCleared,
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

            SectionLabel(T.useAtOwnRisk)
            Text(DISCLAIMER, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)

            SectionLabel(T.supportTitle)
            Text(
                T.supportText,
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
            )
            // Opened in the browser, only when tapped and confirmed (Confirmation). Leaving Seedcoy clears what was
            // entered (MainActivity.onStop, ContentView on iOS).
            OutlinedButton(onClick = { state.askLink(DONATE_URL) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(T.donate) }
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
    "GPL-3.0-or-later" to T.licenceUseSeedcoy,
    "0BSD" to T.licenceUseFormat,
    "MIT" to T.licenceUseWordlist,
    "Apache-2.0" to T.licenceUseLibraries,
)

@Composable
private fun ColumnScope.LicensesScreen(state: AppState) {
    TopBar(state, T.licences, onBack = { state.back() })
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
                    NoticeAction(if (open) T.hideText else T.showText) { open = !open }
                }
            }
        },
        bottom = {},
    )
}

/** The format, in short, for the technical notes (FORMAT.md is the reference). */
private fun formatLines() = listOf(
    T.techKey(
        Seedcoy.FORMAT, Seedcoy.ARGON2_ITERATIONS, Seedcoy.CURRENT.memoryKib / 1024, Seedcoy.ARGON2_LANES,
        Seedcoy.KEY_LENGTH,
    ),
    T.techRounds(Seedcoy.ROUNDS),
    T.techChecksum,
    T.techCheckCode,
    T.techWordPassword,
)

/**
 * The masked phrase's check code, to write on the password's copies: large, in the monospace font, a character at a
 * time for a screen reader. Dots while the words are hidden.
 */
@Composable
private fun CheckCodeCard(code: String, format: String, hidden: Boolean) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(T.checkCodeTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(
                if (hidden) "••••" else code,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = 3.sp,
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = if (hidden) T.checkCodeHidden else T.checkCodeSpoken(code)
                    isSensitiveData = true // see WordGrid
                },
            )
        }
        Text(T.checkCodeText(format), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
    }
}

/** The app's two links, both in About: opened in the browser, only when tapped and confirmed (as in SeedTag). */
private const val REPO_URL = "https://github.com/zivke/seedcoy"
private const val DONATE_URL = "https://github.com/zivke/.github/blob/main/DONATE.md"

/** On the start page, at every safety level. */
private val BETA_NOTICE: String get() = T.betaNotice

private val DISCLAIMER: String get() = T.disclaimer

/**
 * On the start page, whether the phone is offline right now, where the platform can tell (Android). The banners say it
 * again where words or a password are typed or shown.
 */
@Composable
private fun OfflineStatus(radios: Radios?, canClose: Boolean) {
    if (radios == null) return
    when {
        radios.offline -> Banner(
            NoticeKind.Success,
            T.airplaneOnTitle,
            T.airplaneOnText(canClose),
        )
        radios.airplane -> Banner(
            NoticeKind.Error,
            T.airplaneOnBut(radios.wifi, radios.bluetooth),
            T.radiosStillOnText,
        )
        else -> Banner(
            NoticeKind.Error,
            T.airplaneOffTitle,
            T.airplaneOffText,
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
