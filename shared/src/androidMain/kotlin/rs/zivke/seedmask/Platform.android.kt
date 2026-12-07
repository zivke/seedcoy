// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask

import java.nio.CharBuffer
import java.security.SecureRandom
import java.text.Normalizer

internal actual fun nfkdUtf8(chars: CharArray, length: Int): ByteArray =
    Normalizer.normalize(CharBuffer.wrap(chars, 0, length), Normalizer.Form.NFKD).encodeToByteArray()

private val random = SecureRandom()

internal actual fun secureRandomBelow(bound: Int): Int = random.nextInt(bound)
