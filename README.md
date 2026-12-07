<!--
SPDX-License-Identifier: GPL-3.0-or-later
Copyright (C) 2026 zivke
-->

# Seedcoy

Free, open-source, offline app for **Android and iOS** that turns a BIP39 seed phrase into **another valid BIP39
seed phrase** of the same length, using a password. The same password turns it back. Plus a single-file Python
tool to do the same on any computer.

- You store the masked phrase instead of the real one. Whoever finds it sees an ordinary seed phrase, and its
  wallet can hold a small decoy amount.
- Argon2id (64 MiB, t = 3) of the password keys a 4-round HMAC-SHA256 Feistel network over the phrase's entropy.
  Documented, versioned format: [FORMAT.md](FORMAT.md).
- Nothing is stored anywhere: no salt, no file, no account. The words are all there is.
- **No network permission.** No text fields (the app's own keyboards), no clipboard, no backups; on Android, no
  screenshots or screen recording, other apps' overlays hidden.
- Before the first mask of a run, the app checks its Argon2id and Feistel against a known answer (the one
  `seedcoy.py` gives), and every masked phrase is unmasked once and compared before it's shown.

> **Beta, not yet tried on a device.** The format is tested against shared vectors in Kotlin and Python (RFC 9106's
> Argon2id vector included), but the apps are new. Before relying on a masked phrase, unmask it once with
> `seedcoy.py` on a computer, and keep another copy of your seed until you have.

## How to use it

1. **Mask a seed phrase**: type your phrase on the app's keypad (the last word only offers the checksum-valid
   choices), then a password. Take the suggested one (8 random BIP39 words, 88 bits) unless you have a better one.
2. Write the masked words down, labelled "Seedcoy v1". **Check what I wrote** compares your copy word by word.
3. Keep the password somewhere else, never with the masked phrase. Destroy copies of the real phrase you don't
   need.
4. Optional: the decoy (below).
5. To get the real phrase back: **Unmask a phrase**, the masked words, the password.

**Every password unmasks every phrase**: there's no check value, so a typo gives a different, valid phrase without
an error. That's what makes the masked phrase deniable. Check an unmasked phrase by its wallet: restored in your
wallet app, it must show your addresses.

### The decoy wallet

The masked phrase is a real seed phrase. Restore it once in a wallet app and send its wallet a small amount you can
afford to lose. Whoever finds your masked phrase sees an ordinary wallet with a little in it, and nothing points to
anything else. If the decoy is ever emptied, your masked phrase was found: move your real funds to a new seed.

The decoy only buys time if the password can't be guessed: someone holding the masked phrase can try passwords
offline, as fast as Argon2id allows.

### What it protects, and what it doesn't

- **The password is everything.** The salt is fixed (there's nowhere to store a random one), so an attacker can
  precompute Argon2id for a list of common passwords once and try it against every Seedcoy phrase. A chosen
  password like `Summer2024!` falls to that; 8 random words don't. The app warns below 60 bits.
- **The length shows**: 24 words mask to 24 words.
- **One password for several phrases** is fine: the Feistel network is a keyed permutation, so masked phrases don't
  reveal how the real ones relate (unlike XOR with a keystream).
- **A BIP39 passphrase** (the "25th word") is separate; you still need it after unmasking.
- **The phone**: malware with access to the screen or the app's memory sees what you type. Use a phone you trust.
  iOS doesn't let apps block screenshots: Seedcoy covers its screen while it's recorded or mirrored and in the app
  switcher, and tells you to delete a screenshot if you take one. Leaving the app clears everything, on both.

## Unmasking without the app

`tools/seedcoy.py` is one file of Python 3, free to use for any purpose (0BSD), with the BIP39 wordlist and an
Argon2id built in. On an offline computer:

```bash
python3 -I seedcoy.py unmask     # asks for the masked phrase and the password, without echo
python3 -I seedcoy.py mask       # the other way
python3 -I seedcoy.py selftest   # checks this computer's Argon2id against a known answer
```

It uses `cryptography` (≥ 44) or `argon2-cffi` for Argon2id if one is installed system-wide
(`-I` ignores packages installed with `pip install --user`), and otherwise its own, slower one (about a minute). FORMAT.md describes everything needed to write another
implementation.

## Project layout

```
core/          the format in plain common Kotlin (SHA-256, HMAC, BLAKE2b, Argon2id, BIP39, Feistel):
               the same code on Android and iOS, no dependencies, tests in commonTest
shared/        the app's UI in Compose Multiplatform, for both platforms; Platform.*.kt per platform
androidApp/    the Android entry point (one hardened activity)
iosApp/        the iOS app: SwiftUI around the shared UI; the Xcode project is generated (XcodeGen)
tools/         seedcoy.py, its tests, check-apk.sh
art/           the icon: icon-master.svg (iOS and store), icon-monochrome.svg (themed), play-store-512.png
vectors/       test vectors shared by the Kotlin and Python tests
.devcontainer/ JDK, Android SDK, adb, Python and Claude Code in a container (from SeedTag)
```

## Build and test

### Android and tests (the dev container, or any Linux/macOS with JDK 17+ and the Android SDK)

```bash
make test          # the core on the JVM + seedcoy.py, against vectors/ (no device)
make debug         # seedcoy-debug.apk
make build         # seedcoy-unsigned.apk: release (R8), checked by tools/check-apk.sh
make run-debug     # install the debug APK on a connected phone and open it
make help          # all targets
```

Every APK goes through `tools/check-apk.sh` (from SeedTag): it fails the build if the APK asks for any permission
but `HIDE_OVERLAY_WINDOWS`, is debuggable (release) or allows backups, declares any component but the activity, or
has a component factory, an Application class, an intent filter beyond the launcher's, cleartext traffic or unknown
native code.

Release APKs are unsigned; sign them outside the container (`apksigner sign`), so no signing key is ever where
build scripts and dependencies run.

### iOS (a Mac with Xcode 16+ and JDK 17+)

```bash
brew install xcodegen
make ios-test      # the core and the UI state on the iOS simulator
make ios-project   # iosApp/iosApp.xcodeproj from iosApp/project.yml
open iosApp/iosApp.xcodeproj
```

In Xcode, set your team under Signing & Capabilities to run on a device. Building runs Gradle
(`:shared:embedAndSignAppleFrameworkForXcode`) for the Shared framework. The app asks for no permission and
declares no capability.

### Dependencies

Kotlin 2.4, AGP 9.5, Compose Multiplatform 1.13 (needs compileSdk 37.1). The core has no dependencies at all; the
apps add only Compose, kotlinx-coroutines and androidx.activity. After the first successful build, run
`make deps-metadata` to record every dependency's SHA-256 in `gradle/verification-metadata.xml` and review it:
from then on, every build checks every download against it (strict).

### Vectors

`python3 tools/seedcoy.py vectors` (from the repository root) rewrites `vectors/*.tsv` and
`core/src/commonTest/.../Vectors.kt`; it needs `cryptography` ≥ 44 and checks its Argon2id against RFC 9106 first.
The tests check that the Kotlin file matches the TSVs, so the two implementations can't drift apart.

## License

GPL-3.0-or-later, except `FORMAT.md`, `tools/seedcoy.py` and the vector files, which are 0BSD, so anyone can
implement the format or recover a phrase, under any license. The BIP39 wordlist is MIT (BIP-0039's authors).
