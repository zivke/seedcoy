# CLAUDE.md

Guidance for Claude Code in this repository.

## What this is

**Seedcoy** (`rs.zivke.seedcoy`): an Android and iOS app (Kotlin Multiplatform, Compose Multiplatform) that masks a
BIP39 seed phrase into another valid BIP39 phrase with a password, and unmasks it back. Format v2 is in
`FORMAT.md`: Argon2id(NFKD password, fixed salt "seedcoy-v2-salt", t 3, 256 MiB, p 1) keys a 4-round
HMAC-SHA256 Feistel network over the entropy; the checksum is recomputed; a 4-character check code (HMAC of the
masked entropy) goes with the password. Six BIP39 lists, typed without accents. v1 was the beta builds' (64 MiB,
English, no check code), withdrawn: its labels are never reused. `FormatVersion` in the core and `Format` in
`seedcoy.py` hold a version's labels and memory. `tools/seedcoy.py` is the
independent Python implementation and must always give the same words.

Sister project of SeedTag (same owner), whose tooling, keyboards and APK checks this one reuses.

## Layout

- `core/`: the format, plain common Kotlin, **no dependencies** (own SHA-256, HMAC, BLAKE2b, Argon2id). Targets
  jvm (tests), Android, iOS. Keep it dependency-free.
- `shared/`: Compose Multiplatform UI. `AppState.kt` holds all state and logic (testable without Compose),
  `App.kt` the screens, `Inputs.kt` and `Keyboards.kt` the components. `Platform.kt` expects NFKD, secure
  random and KeepScreenOn; actuals in `androidMain` and `iosMain`. From SeedTag: `Device.kt` (what the platform
  reports: overlays, accessibility apps, debugging, radios, paused), `Guards.kt` (idle timeout, the veil, the
  banners), `SafetyLevel.kt` and `SafetyAdvice.kt` (the advice levels), `Confirmation.kt` (SeedTag's confirmation
  dialogs, drawn in the window: `AppState.confirm`). `Texts.kt`: every text the app shows (`T.…`), for
  translations; texts with numbers or choices are functions there. A new text goes there too (`TextsTest` checks). Tests in `androidHostTest`
  (`make test-shared`, on the JVM); `jvmTest`'s `ScreensTest` draws every screen at four sizes on a test-only
  desktop target (`make screenshots` keeps the pictures: look at them after a UI change).
- `androidApp/`: `MainActivity` (FLAG_SECURE, overlays hidden, obscured touches dropped and reported,
  accessibility data sensitive, autofill and content capture off, no Recents snapshot, settings and accessibility
  read into `DeviceState`; leaving the app and ✕ both wipe and end the process).
- `iosApp/`: SwiftUI wrapper (`ContentView.swift`: cover when inactive or captured, wipe in background, warning
  after a screenshot, VoiceOver state). The Xcode project is generated from `project.yml` with XcodeGen; don't
  commit it.
- Docs: `README.md`, `FORMAT.md`, `SAFETY-LEVELS.md` (its table must match `SafetyStep`: `SafetyLevelTest` reads
  it), `HEIR-SHEET.md`, `RELEASING.md`, `changelog.md`, `TODO.md` (what's left: delete an item when it's done),
  `MANUAL-TESTS.md` (what to try on a phone: add to it when a change can't be tested off the phone, and mark it
  *changed*).

## Rules

- **The format is frozen for v2.** Any change to the math, labels, parameters, lists or normalisation is
  v3, with new labels. Change `FORMAT.md`, `seedcoy.py`, the core and the vectors together, never one alone.
- Vectors: `python3 tools/seedcoy.py vectors` rewrites `vectors/*.tsv` and the Kotlin `Vectors.kt`; never edit
  either by hand. `make test` checks both implementations against them.
- Secrets: words are the wordlist's own String objects; typed letters and passwords stay in char arrays
  (`SecretChars`, `PhraseInput.typed`) and are zeroed. Error messages name positions, never words.
- No text fields, no dialogs or popups (a new window on Android lacks FLAG_SECURE), no clipboard, no network.
  Two exceptions, both in `iosApp/ContentView.swift`: a `UITextField` that is never focused and never shows a
  keyboard, used only as the screenshot shield; and the privacy cover's and screenshot warning's few English texts,
  drawn by SwiftUI over Compose, outside `Texts.kt`.
  The only links are About's **Source code** and **Donate** (LocalUriHandler, the browser, only when tapped and
  confirmed through `AppState.confirm`); leaving the app wipes. Licence texts are generated from `LICENSES/` at
  build time (`:shared:generateLicenseTexts`); a licence added there must be listed in `LICENSE_USES` (a test checks).
  `tools/check-apk.sh` enforces the manifest side, `tools/check-ios.sh` the iOS binary (no networking framework or
  API, nothing extra in Info.plist; run by `make ios-build`); keep their lists tight.
- No signing keys in the container. Release APKs are built unsigned. Never create, move or push a tag from the
  container, and never run `tools/release-tag.sh` or `tools/sign-release.sh` here: they run on the host, in the
  release clone (RELEASING.md). `tools/release-cert.sha256` and `RELEASE_CERT_SHA256` in `seedcoy.py` change
  together (a test checks), and only with the maintainer's certificate.
- No dialogs, so overlays on the app (*Still there?*, the paused cover, the confirmations) are drawn in the window
  itself. Anything that leaves a screen or the app and clears what was typed or shown asks first, through
  `AppState.confirm`. Every
  secret-holding screen needs the guards: idle timeout, the veil, the banners. Banners about live problems show at
  every safety level; a level only changes advice.
- Dependencies are verified strictly (`gradle/verification-metadata.xml`). Never hand-edit checksums: `make
  deps-metadata`, then review the XML diff. `tools/check-deps.py --config` refuses changed verification settings.
- Actions in workflows are pinned by commit SHA (`make check-workflows`).
- **Name things instead of using pronouns** in explanations and docs (the app's texts in `Texts.kt`, the `.md` files,
  answers to the maintainer): repeat the name of the level, option, screen or file rather than "it", "it's", "this",
  "that" or "they". For example, when describing the advice levels: "Paranoid adds…", not "It adds…" or "It's for…".
  A pronoun is fine only where the name in the same sentence leaves no doubt and repeating the name would read badly.
- `changelog.md`: new entries under `## [Unreleased]`; the release commit renames it `## [X.Y.Z] - YYYY-MM-DD`.

## Build

`make help` lists everything. `make test` (core and shared on the JVM + seedcoy.py), `make check` (also workflows and
shell scripts), `make debug`, `make build`, `make build-test` (release build signed with the debug key). iOS only on
a Mac: `make ios-test`, `make ios-build`, `make deps-metadata-ios` (records the iOS-only dependencies; until then iOS
verifies leniently). After any dependency change: `make deps-metadata`, then review the XML diff.
