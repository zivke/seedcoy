// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSLocale
import platform.Foundation.NSString
import platform.Foundation.decomposedStringWithCompatibilityMapping
import platform.Foundation.preferredLanguages
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.UIKit.UIApplication

internal actual fun nfkdUtf8(chars: CharArray, length: Int): ByteArray {
    @Suppress("CAST_NEVER_SUCCEEDS")
    val ns = chars.concatToString(0, length) as NSString
    return ns.decomposedStringWithCompatibilityMapping.encodeToByteArray()
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun secureRandomBelow(bound: Int): Int {
    require(bound > 0)
    // Rejection sampling: only values below a multiple of bound, so every result is equally likely.
    val limit = (0x1_0000_0000L / bound) * bound
    val buf = ByteArray(4)
    while (true) {
        val rc = buf.usePinned { SecRandomCopyBytes(kSecRandomDefault, buf.size.convert(), it.addressOf(0)) }
        check(rc == errSecSuccess) { "SecRandomCopyBytes failed" }
        var v = 0L
        for (k in 0 until 4) v = v or ((buf[k].toLong() and 0xFF) shl (8 * k))
        buf.fill(0)
        if (v < limit) return (v % bound).toInt()
    }
}

@Composable
internal actual fun KeepScreenOn(on: Boolean) {
    DisposableEffect(on) {
        UIApplication.sharedApplication.idleTimerDisabled = on
        onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}

internal actual val canBlur: Boolean = true

// preferredLanguages is declared in a category (NSLocaleGeneralInfo): Kotlin sees it as an extension on NSLocale's
// companion, which needs its own import, like decomposedStringWithCompatibilityMapping above.
internal actual fun systemLanguage(): String =
    (NSLocale.preferredLanguages.firstOrNull() as? String)?.substringBefore('-').orEmpty()
