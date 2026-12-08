// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.runtime.Composable

/** P of FORMAT.md: `chars[0 until length]`, NFKD-normalised, as UTF-8 (java.text.Normalizer, NSString). */
internal expect fun nfkdUtf8(chars: CharArray, length: Int): ByteArray

/** A uniformly random Int in 0 until [bound], from the platform's secure generator. */
internal expect fun secureRandomBelow(bound: Int): Int

/**
 * While [on], the screen doesn't turn off by itself: a screen timeout would stop the app and wipe what's being typed,
 * so the app's own idle timeout ([IdleWatch]) runs instead. View.keepScreenOn on Android, the idle timer on iOS.
 */
@Composable
internal expect fun KeepScreenOn(on: Boolean)

/**
 * Whether Modifier.blur works here: Android 12+ (RenderEffect) and iOS. Where it doesn't, what a question hides is
 * covered instead ([Confirmation]), as in SeedTag.
 */
internal expect val canBlur: Boolean
