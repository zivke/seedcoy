// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package rs.zivke.seedcoy

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize

// ============================================================== theme ===
//
// One fixed palette, from the icon: navy ink (the mask) and one warm orange accent (the coin). Red only for what is
// wrong or can't be undone, green only for a good result, amber for advice that's always worth knowing. No dynamic
// (wallpaper) colours, so Seedcoy looks the same on every phone and its warnings always look like warnings.

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB25E),
    onPrimary = Color(0xFF2E1800),
    primaryContainer = Color(0xFF4A2E0B),
    onPrimaryContainer = Color(0xFFFFDDB8),
    secondary = Color(0xFFB4C3F2),
    onSecondary = Color(0xFF14204A),
    secondaryContainer = Color(0xFF26335E),
    onSecondaryContainer = Color(0xFFDCE3FF),
    tertiary = Color(0xFFB4C3F2),
    onTertiary = Color(0xFF14204A),
    background = Color(0xFF0E1220),
    onBackground = Color(0xFFE5E7EF),
    surface = Color(0xFF0E1220),
    onSurface = Color(0xFFE5E7EF),
    surfaceVariant = Color(0xFF22283A),
    onSurfaceVariant = Color(0xFFA2A9BC),
    surfaceContainerLowest = Color(0xFF0A0D18),
    surfaceContainerLow = Color(0xFF131829),
    surfaceContainer = Color(0xFF181D30),
    surfaceContainerHigh = Color(0xFF1F2538),
    surfaceContainerHighest = Color(0xFF282F44),
    outline = Color(0xFF454D66),
    outlineVariant = Color(0xFF2C3349),
    error = Color(0xFFFF8F86),
    onError = Color(0xFF3D0905),
    errorContainer = Color(0xFF41191A),
    onErrorContainer = Color(0xFFFFD6D1),
    inverseSurface = Color(0xFFE5E7EF),
    inverseOnSurface = Color(0xFF181D30),
    scrim = Color.Black,
)

private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFFA85400),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE4C7),
    onPrimaryContainer = Color(0xFF331A00),
    secondary = Color(0xFF1B2A5C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDE3FA),
    onSecondaryContainer = Color(0xFF0F1A40),
    tertiary = Color(0xFF1B2A5C),
    onTertiary = Color.White,
    background = Color(0xFFF7F6F2),
    onBackground = Color(0xFF151A2C),
    surface = Color(0xFFF7F6F2),
    onSurface = Color(0xFF151A2C),
    surfaceVariant = Color(0xFFE9E8E3),
    onSurfaceVariant = Color(0xFF575E70),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F0EB),
    surfaceContainer = Color(0xFFEBEAE5),
    surfaceContainerHigh = Color(0xFFE5E4DE),
    surfaceContainerHighest = Color(0xFFDEDDD6),
    outline = Color(0xFFBDBCB4),
    outlineVariant = Color(0xFFDCDBD3),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFCE7E4),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF151A2C),
    inverseOnSurface = Color(0xFFF1F0EB),
    scrim = Color.Black,
)

/** Colours Material has no slot for: a good result, advice (amber), and the strength meter's "fair". */
internal class ExtraColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val advice: Color,
    val adviceContainer: Color,
    val onAdviceContainer: Color,
    val fair: Color,
)

private val DarkExtra = ExtraColors(
    success = Color(0xFF7FD6A2),
    successContainer = Color(0xFF15302A),
    onSuccessContainer = Color(0xFFC8F0D7),
    advice = Color(0xFFF2C46B),
    adviceContainer = Color(0xFF332914),
    onAdviceContainer = Color(0xFFF7E3BA),
    fair = Color(0xFFF2C46B),
)

private val LightExtra = ExtraColors(
    success = Color(0xFF1C7A46),
    successContainer = Color(0xFFE0F2E7),
    onSuccessContainer = Color(0xFF0A2E18),
    advice = Color(0xFF8A5A00),
    adviceContainer = Color(0xFFFCEFD5),
    onAdviceContainer = Color(0xFF2E1D00),
    fair = Color(0xFF8A5A00),
)

internal val LocalExtra = staticCompositionLocalOf { DarkExtra }

private val AppTypography: Typography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 23.sp, lineHeight = 29.sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = t.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
        bodyLarge = t.bodyLarge.copy(lineHeight = 24.sp),
        bodyMedium = t.bodyMedium.copy(lineHeight = 21.sp),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
        labelMedium = t.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Light or dark regardless of the phone's setting, where it's set: only ScreensTest, to draw both themes. */
internal val LocalDarkTheme = staticCompositionLocalOf<Boolean?> { null }

/** Whether Seedcoy is drawn dark: as the phone is set, unless [LocalDarkTheme] says otherwise. */
@Composable
internal fun isDarkTheme(): Boolean = LocalDarkTheme.current ?: isSystemInDarkTheme()

/** Seedcoy's look, light or dark as the phone is set. */
@Composable
internal fun SeedcoyTheme(content: @Composable () -> Unit) {
    val dark = isDarkTheme()
    CompositionLocalProvider(LocalExtra provides if (dark) DarkExtra else LightExtra) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

// ============================================================== icons ===
//
// A handful of line icons, drawn here on a 24-unit grid (2-unit strokes, round ends), so no icon library is needed.
// Icon() tints them.

private fun icon(name: String, build: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = build,
        )
    }.build()

private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
    moveTo(cx - r, cy)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx + r, y1 = cy)
    arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = cx - r, y1 = cy)
    close()
}

/** A dot: a line too short to see, with round ends. */
private fun PathBuilder.dot(x: Float, y: Float) {
    moveTo(x, y)
    lineTo(x + 0.01f, y)
}

internal object Icons {
    val Info by lazy { icon("info") { circle(12f, 12f, 9.5f); moveTo(12f, 11f); lineTo(12f, 16.5f); dot(12f, 7.75f) } }
    val Warning by lazy {
        icon("warning") {
            moveTo(10.3f, 4f); lineTo(2.6f, 17.5f)
            arcTo(2f, 2f, 0f, false, false, 4.3f, 20.5f); lineTo(19.7f, 20.5f)
            arcTo(2f, 2f, 0f, false, false, 21.4f, 17.5f); lineTo(13.7f, 4f)
            arcTo(2f, 2f, 0f, false, false, 10.3f, 4f); close()
            moveTo(12f, 9.5f); lineTo(12f, 13.5f); dot(12f, 17f)
        }
    }
    val Error by lazy { icon("error") { circle(12f, 12f, 9.5f); moveTo(12f, 7.5f); lineTo(12f, 13f); dot(12f, 16.5f) } }
    val Check by lazy { icon("check") { circle(12f, 12f, 9.5f); moveTo(8f, 12.5f); lineTo(11f, 15.5f); lineTo(16.5f, 9.5f) } }
    val Close by lazy { icon("close") { moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f) } }
    val Back by lazy { icon("back") { moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) } }
    val Down by lazy { icon("down") { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(6f, 13f); lineTo(12f, 19f); lineTo(18f, 13f) } }
    val Forward by lazy { icon("forward") { moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f) } }

    /** No internet: a globe, struck through. */
    val Offline by lazy {
        icon("offline") {
            circle(12f, 12f, 9f)
            moveTo(3f, 12f); lineTo(21f, 12f)
            moveTo(12f, 3f); arcTo(14f, 14f, 0f, false, false, 12f, 21f)
            moveTo(12f, 3f); arcTo(14f, 14f, 0f, false, true, 12f, 21f)
            moveTo(3.5f, 3.5f); lineTo(20.5f, 20.5f)
        }
    }

    /** Nothing saved: a bin. */
    val Bin by lazy {
        icon("bin") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(6.5f, 7f); lineTo(7.5f, 20f); lineTo(16.5f, 20f); lineTo(17.5f, 7f)
            moveTo(9.5f, 7f); lineTo(9.5f, 4f); lineTo(14.5f, 4f); lineTo(14.5f, 7f)
            moveTo(10.5f, 11f); lineTo(10.5f, 16f); moveTo(13.5f, 11f); lineTo(13.5f, 16f)
        }
    }

    /** Mask: a padlock closing. */
    val Lock by lazy {
        icon("lock") {
            moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 20f); lineTo(6f, 20f); close()
            moveTo(8.5f, 11f); lineTo(8.5f, 8f); arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 8f); lineTo(15.5f, 11f)
            dot(12f, 15.5f)
        }
    }

    /** Unmask: the padlock open. */
    val Unlock by lazy {
        icon("unlock") {
            moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 20f); lineTo(6f, 20f); close()
            moveTo(8.5f, 11f); lineTo(8.5f, 8f); arcTo(3.5f, 3.5f, 0f, false, true, 15.3f, 6.8f)
            dot(12f, 15.5f)
        }
    }

    val Eye by lazy {
        icon("eye") {
            moveTo(2.5f, 12f); curveTo(5f, 6.5f, 19f, 6.5f, 21.5f, 12f); curveTo(19f, 17.5f, 5f, 17.5f, 2.5f, 12f); close()
            circle(12f, 12f, 3f)
        }
    }
    val EyeOff by lazy {
        icon("eye-off") {
            moveTo(2.5f, 12f); curveTo(5f, 6.5f, 19f, 6.5f, 21.5f, 12f); curveTo(19f, 17.5f, 5f, 17.5f, 2.5f, 12f); close()
            moveTo(4f, 4f); lineTo(20f, 20f)
        }
    }
}

// ============================================================ notices ===

internal enum class NoticeKind { Info, Advice, Warning, Error, Success }

/** Container, content and icon colour of a notice of [kind]. */
@Composable
internal fun noticeColors(kind: NoticeKind): Pair<Color, Color> {
    val c = MaterialTheme.colorScheme
    val x = LocalExtra.current
    return when (kind) {
        NoticeKind.Info -> c.surfaceContainerHigh to c.onSurface
        NoticeKind.Advice, NoticeKind.Warning -> x.adviceContainer to x.onAdviceContainer
        NoticeKind.Error -> c.errorContainer to c.onErrorContainer
        NoticeKind.Success -> x.successContainer to x.onSuccessContainer
    }
}

@Composable
private fun noticeAccent(kind: NoticeKind): Color = when (kind) {
    NoticeKind.Info -> MaterialTheme.colorScheme.secondary
    NoticeKind.Advice, NoticeKind.Warning -> LocalExtra.current.advice
    NoticeKind.Error -> MaterialTheme.colorScheme.error
    NoticeKind.Success -> LocalExtra.current.success
}

private fun noticeIcon(kind: NoticeKind): ImageVector = when (kind) {
    NoticeKind.Info -> Icons.Info
    NoticeKind.Advice, NoticeKind.Warning -> Icons.Warning
    NoticeKind.Error -> Icons.Error
    NoticeKind.Success -> Icons.Check
}

/**
 * Every notice and banner: a tinted card with its kind's icon, an optional [title], the [text] and, below, its
 * [actions]. The icon is decoration: the title and text say it all.
 */
@Composable
internal fun NoticeCard(
    kind: NoticeKind,
    title: String?,
    text: String,
    actions: (@Composable () -> Unit)? = null,
) {
    val (bg, fg) = noticeColors(kind)
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(bg)
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (actions == null) 14.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(noticeIcon(kind), contentDescription = null, tint = noticeAccent(kind), modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (title != null) Text(title, color = fg, style = MaterialTheme.typography.titleSmall)
            Text(text, color = fg, style = MaterialTheme.typography.bodyMedium)
            if (actions != null) {
                CompositionLocalProvider(LocalNoticeAccent provides noticeAccent(kind)) {
                    FlowRow(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) { actions() }
                }
            }
        }
    }
}

private val LocalNoticeAccent = staticCompositionLocalOf { Color.Unspecified }

/** A link-like button in a notice: flush with its text, in the notice's accent colour. */
@Composable
internal fun NoticeAction(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        // A min width above zero turns off the button's own 58 dp minimum, which would centre a short label.
        modifier = Modifier.widthIn(min = 1.dp),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = LocalNoticeAccent.current.takeOrElse { MaterialTheme.colorScheme.primary }),
    ) { Text(label, style = MaterialTheme.typography.labelLarge) }
}

// ============================================================ layout ===

/** A small caps label above a group: "WHAT DO YOU WANT TO DO?". */
@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 8.dp).semantics { heading() },
    )
}

/**
 * Where a task is: [step] of [steps] as a segmented bar (done and current filled), then the step's [title]. Read as
 * "Step 2 of 4: Check your words".
 */
@Composable
internal fun StepHeader(step: Int, steps: Int, title: String) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = T.stepSpoken(step, steps, title); heading() },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(steps) { i ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(CircleShape)
                        .background(if (i < step) c.primary else c.surfaceContainerHighest),
                )
            }
        }
        Text(
            T.stepLabel(step, steps),
            style = MaterialTheme.typography.labelMedium,
            color = c.onSurfaceVariant,
        )
        Text(title, style = MaterialTheme.typography.headlineSmall, color = c.onSurface)
    }
}

/**
 * Over a scrolling column ([state]): its edges fade where there's more to see, and a small round ↓ scrolls on while
 * there's more below (above the word keypad, say, it's easy to miss).
 */
@Composable
internal fun BoxScope.ScrollHints(state: ScrollState, background: Color) {
    val scope = rememberCoroutineScope()
    if (state.canScrollBackward) {
        Box(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().height(20.dp)
                .background(Brush.verticalGradient(listOf(background, background.copy(alpha = 0f)))),
        )
    }
    if (state.canScrollForward) {
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp)
                .background(Brush.verticalGradient(listOf(background.copy(alpha = 0f), background))),
        )
        SmallFloatingActionButton(
            onClick = { scope.launch { state.animateScrollTo((state.value + state.viewportSize * 3 / 4).coerceAtMost(state.maxValue)) } },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 6.dp)
                .semantics { contentDescription = T.scrollDown },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) { Icon(Icons.Down, contentDescription = null, modifier = Modifier.size(18.dp)) }
    }
}

/**
 * A row of mutually exclusive options in one pill, the chosen one filled ([color], or the accent): the word count,
 * say. Read as radio buttons; [spoken] names an option if its label alone isn't clear.
 */
@Composable
internal fun Segmented(
    options: List<String>,
    selected: Int,
    spoken: ((Int) -> String)? = null,
    color: @Composable (Int) -> Pair<Color, Color> = { MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary },
    weight: (Int) -> Float = { 1f },
    small: Boolean = false,
    onSelect: (Int) -> Unit,
) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(c.surfaceContainerHigh).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            val (bg, fg) = color(i)
            Box(
                Modifier.weight(weight(i)).heightIn(min = 40.dp).clip(CircleShape)
                    .background(if (on) bg else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(i) }
                    .then(if (spoken != null) Modifier.semantics { contentDescription = spoken(i) } else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = if (small) MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp) else MaterialTheme.typography.labelLarge,
                    color = if (on) fg else c.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** How a password rates: [bars] of three, and what to say. */
internal class Strength(val bars: Int, val label: String, val detail: String)

/**
 * The password's strength: three bars (red weak, amber fair, green strong) and a line. Rough on purpose: a typed
 * password gets an upper bound, never a promise.
 */
@Composable
internal fun StrengthMeter(s: Strength) {
    val c = MaterialTheme.colorScheme
    val x = LocalExtra.current
    val color = when (s.bars) {
        1 -> c.error
        2 -> x.fair
        else -> x.success
    }
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (i in 1..3) {
                Box(
                    Modifier.weight(1f).height(6.dp).clip(CircleShape)
                        .background(if (i <= s.bars) color else c.surfaceContainerHighest),
                )
            }
        }
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold)) { append(s.label) }
                append(" · ")
                append(s.detail)
            },
            style = MaterialTheme.typography.bodySmall,
            color = c.onSurfaceVariant,
        )
    }
}

/**
 * A technical note, shown only with *Show technical details* on (About): monospace lines in a quiet card, for
 * people who want to check what Seedcoy does against FORMAT.md or seedcoy.py.
 */
@Composable
internal fun TechNote(title: String, lines: List<String>) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(c.surfaceContainerLow)
            .border(1.dp, c.outlineVariant, MaterialTheme.shapes.small).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = c.onSurfaceVariant)
        for (l in lines) {
            Text(l, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = c.onSurface)
        }
    }
}

/**
 * Two buttons, [secondary] (outlined) and [primary]: side by side when both labels fit in half the width, else one
 * above the other, primary below (a large font, a narrow phone). A label is never cut short.
 */
@Composable
internal fun ButtonPair(
    secondary: String,
    onSecondary: () -> Unit,
    primary: String,
    onPrimary: () -> Unit,
    primaryEnabled: Boolean = true,
) {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 10.dp
        val widest = with(LocalDensity.current) {
            maxOf(measurer.measure(secondary, style).size.width, measurer.measure(primary, style).size.width).toDp()
        }
        // A button's own padding is 24 dp a side.
        val sideBySide = widest + 48.dp <= (maxWidth - gap) / 2
        val second: @Composable (Modifier) -> Unit = { m ->
            OutlinedButton(onClick = onSecondary, m.heightIn(min = 52.dp)) { Text(secondary, textAlign = TextAlign.Center) }
        }
        val first: @Composable (Modifier) -> Unit = { m ->
            Button(onClick = onPrimary, m.heightIn(min = 52.dp), enabled = primaryEnabled) {
                Text(primary, textAlign = TextAlign.Center)
            }
        }
        if (sideBySide) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                second(Modifier.weight(1f))
                first(Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                second(Modifier.fillMaxWidth())
                first(Modifier.fillMaxWidth())
            }
        }
    }
}

/**
 * The idea in one picture, for the start page and About: your seed phrase and a password give the masked phrase,
 * another valid seed phrase, which is what you store; the same password turns it back. Words are drawn as bars, never
 * as words. A screen reader hears it as one sentence.
 */
@Composable
internal fun MaskDiagram() {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(c.surfaceContainer).padding(14.dp)
            .clearAndSetSemantics {
                contentDescription = T.diagramSpoken
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (LocalDensity.current.fontScale <= 1.3f) {
            Row(
                Modifier.height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PhraseTile(T.diagramSeed, null, c.secondary, Modifier.weight(1.25f).fillMaxHeight())
                Text("+", style = MaterialTheme.typography.titleLarge, color = c.onSurfaceVariant)
                PasswordTile(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            // A large font: side by side, "Password" would break in the middle.
            PhraseTile(T.diagramSeed, null, c.secondary, Modifier.fillMaxWidth())
            Text(
                "+", style = MaterialTheme.typography.titleLarge, color = c.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            PasswordTile(Modifier.fillMaxWidth())
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DiagramStep(Icons.Down, T.mask, c.primary)
            DiagramStep(Icons.Down, T.unmask, c.secondary, up = true)
        }
        PhraseTile(T.diagramMasked, T.diagramMaskedText, c.primary, Modifier.fillMaxWidth())
    }
}

/** An arrow and a word between the tiles of [MaskDiagram]. */
@Composable
private fun DiagramStep(icon: ImageVector, label: String, color: Color, up: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp).rotate(if (up) 180f else 0f))
        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** A phrase as rows of word-shaped bars, in [tone], with its [label]. */
@Composable
private fun PhraseTile(label: String, sub: String?, tone: Color, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.clip(shape).background(tone.copy(alpha = 0.08f)).border(1.dp, tone.copy(alpha = 0.35f), shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Bars of word-like lengths, the same pattern every time.
        val rows = listOf(listOf(1f, 0.7f, 0.9f, 0.6f), listOf(0.6f, 1f, 0.75f, 0.85f), listOf(0.85f, 0.6f, 1f, 0.7f))
        for (r in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (w in r) {
                    Box(Modifier.weight(1f)) {
                        Box(Modifier.fillMaxWidth(w).height(6.dp).clip(CircleShape).background(tone.copy(alpha = 0.65f)))
                    }
                }
            }
        }
        Spacer(Modifier.height(1.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The password: a lock and dots. */
@Composable
private fun PasswordTile(modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val tone = c.onSurfaceVariant
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.clip(shape).background(tone.copy(alpha = 0.06f)).border(1.dp, tone.copy(alpha = 0.3f), shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Lock, contentDescription = null, tint = tone, modifier = Modifier.size(18.dp))
            Text("••••••", color = tone, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        }
        Spacer(Modifier.weight(1f))
        Text(T.password, style = MaterialTheme.typography.labelLarge, color = c.onSurface)
    }
}
