// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.runtime.Composable
import java.nio.CharBuffer
import java.security.SecureRandom
import java.text.Normalizer

// The desktop JVM target exists only to test the screens (ScreensTest): nothing built for it ships.

internal actual fun nfkdUtf8(chars: CharArray, length: Int): ByteArray =
    Normalizer.normalize(CharBuffer.wrap(chars, 0, length), Normalizer.Form.NFKD).encodeToByteArray()

private val random = SecureRandom()

internal actual fun secureRandomBelow(bound: Int): Int = random.nextInt(bound)

@Composable
internal actual fun KeepScreenOn(on: Boolean) {}

internal actual val canBlur: Boolean = true

internal actual fun systemLanguage(): String = java.util.Locale.getDefault().language
