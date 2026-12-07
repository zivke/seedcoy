# CLAUDE.md

Guidance for Claude Code in this repository.

## What this is

**SeedMask** (`rs.zivke.seedmask`): an Android and iOS app (Kotlin Multiplatform, Compose Multiplatform) that masks a
BIP39 seed phrase into another valid BIP39 phrase with a password, and unmasks it back. Format v1 is in
`FORMAT.md`: Argon2id(NFKD password, fixed salt "seedmask-v1-salt", t 3, 64 MiB, p 1) keys a 4-round
HMAC-SHA256 Feistel network over the entropy; the checksum is recomputed. `tools/seedmask.py` is the
independent Python implementation and must always give the same words.

Sister project of SeedTag (same owner), whose tooling, keyboards and APK checks this one reuses.

## Layout

- `core/`: the format, plain common Kotlin, **no dependencies** (own SHA-256, HMAC, BLAKE2b, Argon2id). Targets
  jvm (tests), Android, iOS. Keep it dependency-free.
- `shared/`: Compose Multiplatform UI. `AppState.kt` holds all state and logic (testable without Compose),
  `App.kt` the screens, `Inputs.kt` and `Keyboards.kt` the components. `Platform.kt` expects NFKD and secure
  random; actuals in `androidMain` and `iosMain`.
- `androidApp/`: `MainActivity` (FLAG_SECURE, overlays hidden, obscured touches filtered, accessibility data
  sensitive, autofill and content capture off, wipe on stop).
- `iosApp/`: SwiftUI wrapper (`ContentView.swift`: cover when inactive or captured, wipe in background, warning
  after a screenshot). The Xcode project is generated from `project.yml` with XcodeGen; don't commit it.

## Rules

- **The format is frozen for v1.** Any change to the math, labels, parameters or normalisation is v2, with new
  labels. Change `FORMAT.md`, `seedmask.py`, the core and the vectors together, never one alone.
- Vectors: `python3 tools/seedmask.py vectors` rewrites `vectors/*.tsv` and the Kotlin `Vectors.kt`; never edit
  either by hand. `make test` checks both implementations against them.
- Secrets: words are the wordlist's own String objects; typed letters and passwords stay in char arrays
  (`SecretChars`, `PhraseInput.typed`) and are zeroed. Error messages name positions, never words.
- No text fields, no dialogs or popups (a new window on Android lacks FLAG_SECURE), no clipboard, no network.
  `tools/check-apk.sh` enforces the manifest side; keep its allowlists tight.
- No signing keys in the container. Release APKs are built unsigned.

## Build

`make help` lists everything. `make test` (core on the JVM + seedmask.py), `make debug`, `make build`. iOS only on
a Mac: `make ios-test`, `make ios-build`. After any dependency change: `make deps-metadata`, then review the XML diff.
