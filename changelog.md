<!--
SPDX-License-Identifier: GPL-3.0-or-later
Copyright (C) 2026 zivke
-->

# Changelog

## 0.1.0 (unreleased)

First version.

- Format v1 (FORMAT.md): BIP39 entropy through a 4-round HMAC-SHA256 Feistel network keyed by Argon2id of the
  password (t = 3, 64 MiB, fixed salt), so a phrase masks to another valid phrase of the same length.
- One Compose Multiplatform app for Android and iOS: mask, unmask, check a written copy, suggested 8-word password,
  checksum-aware word entry, the app's own keyboards.
- `tools/seedmask.py`: the same in one file of Python, for any computer, under 0BSD.
- Vectors shared by the Kotlin and Python tests, including RFC 9106's Argon2id vector.
