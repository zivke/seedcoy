// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import java.nio.CharBuffer
import java.security.SecureRandom
import java.text.Normalizer

internal actual fun nfkdUtf8(chars: CharArray, length: Int): ByteArray =
    Normalizer.normalize(CharBuffer.wrap(chars, 0, length), Normalizer.Form.NFKD).encodeToByteArray()

private val random = SecureRandom()

internal actual fun secureRandomBelow(bound: Int): Int = random.nextInt(bound)

@Composable
internal actual fun KeepScreenOn(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

internal actual val canBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

internal actual fun systemLanguage(): String = java.util.Locale.getDefault().language
