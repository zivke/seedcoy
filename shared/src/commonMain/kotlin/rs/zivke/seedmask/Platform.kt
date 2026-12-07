// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask

/** P of FORMAT.md: `chars[0 until length]`, NFKD-normalised, as UTF-8 (java.text.Normalizer, NSString). */
internal expect fun nfkdUtf8(chars: CharArray, length: Int): ByteArray

/** A uniformly random Int in 0 until [bound], from the platform's secure generator. */
internal expect fun secureRandomBelow(bound: Int): Int
