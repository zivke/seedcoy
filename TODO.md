# TODO

What's left to do, roughly in order. When an item is done, delete the item (the changelog and the git log keep the
record). Things to try on a phone are in [MANUAL-TESTS.md](MANUAL-TESTS.md).

## Now

- [ ] **Push `main`** (the maintainer, VS Code's Source Control). Everything since the last push is local.
- [ ] **Run `build.yml` by hand on `main`** (Actions › build › Run workflow): `build.yml` has never run, and the
      release path (R8, `check-apk.sh`, upload-artifact, the 26.04 rebuild elsewhere) runs nowhere else. All three
      jobs should be green; from now on `build.yml` also runs monthly.
- [ ] **Run `test.yml` by hand** (Actions › test › Run workflow; `test.yml` no longer runs on push). `ScreensTest`
      failed in CI because the image lacked libGL and fontconfig (fixed in the Dockerfile, 9fbff76, never run in CI
      yet). If `ScreensTest` still fails, the log now names every screen and the reason.
- [ ] **Rebuild the dev container** from `.devcontainer/Dockerfile`. This container got libgl1, libfontconfig1 and
      fonts-dejavu-core by hand; a fresh one shows that the Dockerfile alone is enough (`make test-shared`).
- [ ] **Ubuntu's packages to a snapshot date** (board A13): `apt-get update --snapshot <YYYYMMDDTHHMMSSZ>` in the
      Dockerfile, so two image builds get the same JDK and Python. Not done in the container: the container can't
      build the image to check that the snapshot works. Then the README's *Not pinned* line changes.
- [ ] **Run [MANUAL-TESTS.md](MANUAL-TESTS.md) on a phone** with `make build-test`, at least the parts marked
      *changed*.

## iOS (needs a Mac or a device)

`ios.yml` is green since a41e168 (2026-12-16): the simulator tests, the Debug build for the simulator, and
`check-ios.sh` on it (3 binaries, 1092 imported symbols). Nothing has run on a device yet.

- [ ] `make deps-metadata-ios`: until the target is run, iOS builds verify leniently. The iOS libraries are recorded;
      the Mac's Kotlin/Native compiler (`kotlin-native-prebuilt-…-macos-aarch64`) isn't.
- [ ] Run `ios.yml` by hand: its new step (`make ios-build-release`, an iPhone's Release build, unsigned) has never
      run, nor have `check-ios.sh`'s new checks. `check-ios.sh` lists the URL-reading methods and UTF-16 names found
      ("look at these once"): once the listed names are known to be harmless, allow exactly those names in the script
      and fail on any other.
- [ ] `ITSAppUsesNonExemptEncryption` in `project.yml` says *false*: an answer to Apple about export rules that nobody
      has looked into (board B36). Decide before the first TestFlight upload, and opt out of Macs with Apple silicon in
      App Store Connect before the first release.
- [ ] VoiceOver while the cover is up (board B38): `.accessibilityHidden` is SwiftUI's, and may not reach Compose's
      own view. Try VoiceOver on a device (MANUAL-TESTS.md); if words are read, set `accessibilityElementsHidden` on
      Compose's UIView. And a test in `ios.yml` that finds the shield's layer ("CanvasView"), so that an iOS version
      that drops the layer is noticed.
- [ ] Debug builds make Argon2id much slower: time a Release build on the oldest iPhone, and the memory check iOS
      lacks (Android refuses below `MIN_MEMORY_MB`; an iPhone with 2 GB has about a 2x margin): decide on one, with
      `os_proc_available_memory()` before the first run.
- [ ] Accessibility tools other than VoiceOver (Switch Control, Voice Control, Full Keyboard Access) aren't
      detected: only VoiceOver turns the notice on.
- [ ] The screenshot shield (`SecureHostController` in `ContentView.swift`): the shield relies on the private layer
      iOS uses for password fields ("CanvasView"). Check on a real device that screenshots and recordings come out
      blank, and that taps, scrolling and VoiceOver still work through the shield. If a future iOS breaks the shield,
      the cover for recording and the warning after a screenshot remain.
- [ ] An iOS release: signing, an App Store or TestFlight route, and the README's "iOS isn't released" note.

## The first release (the maintainer, on the host: RELEASING.md)

- [ ] The release key and certificate; `tools/release-cert.sha256` and `RELEASE_CERT_SHA256` in `seedcoy.py`,
      together (a test checks).
- [ ] The release commit, the signed tag (`tools/release-tag.sh --first`), `tools/sign-release.sh`.
- [ ] The tag's `build.yml` run: its `rebuild` and `reproducible` jobs build the APK on two runner images and fail
      unless both are byte-identical. Neither job has ever run (first by hand: *Now*, above).
- [ ] The README's *Signing a release* SHA-256.
- [ ] New store screenshots (`fastlane/.../phoneScreenshots`): the current ones predate v2 (no check code, no word
      list line). From a phone, with a made-up phrase.

## Distribution

- [ ] **F-Droid**, after the first signed release: a merge request to `fdroiddata` (RELEASING.md, *Other channels*).
      With `Binaries:` and `AllowedAPKSigningKeys:` F-Droid becomes an independent second builder.
- [ ] A `fastlane/.../changelogs/<versionCode>.txt` with each release (500 characters at most), and fresh
      `phoneScreenshots/` from `make screenshots` when the screens change.

## Translations

- [ ] The first translation: a `Texts` subclass in `TRANSLATIONS` (README, *Translations*). Then test the translation
      with the phone set to that language, including the longest texts at 2× font size (`make screenshots` can't
      change the language yet: add a size or a scene for languages).
- [ ] `SAFETY-LEVELS.md`, `HEIR-SHEET.md` and the store listing in that language too, or say that the three are
      English only.

## Format v2 (done in code; needs phones)

- [ ] **256 MiB on real phones**: the part of v2 most likely to fail. MANUAL-TESTS.md, *Format v2*, on the oldest
      Android phone available and on an iPhone. If a phone that should work can't, the choice is between asking for
      less memory there (no: less memory would be another version) and saying which phones Seedcoy needs.
- [ ] iOS has no memory check like Android's (`DeviceState.memoryLimitMb` stays null): iOS ends an app that takes
      too much, which looks like a crash. `os_proc_available_memory()` says how much is left. Every iPhone iOS 16 runs
      on has 2 GB or more, which should be enough. A run started right after another one was cancelled may need both
      runs' memory until Kotlin/Native collects the first (board B37): MANUAL-TESTS.md's iPhone section checks it.
- [ ] `SEEDCOY_SLOW=1 make test-py` once: the built-in Python Argon2id at v2's 256 MiB against the vectors (minutes,
      and about 300 MB of memory).

## For later consideration

Weighed, not planned. FORMAT.md, *Notes for a future version*, has the details.

- [ ] **A duress password helper** (no format change): mask a second, small phrase with another password, so a
      second wallet can be given up under pressure; advice and a guided flow in the app.
- [ ] **A self-checking suggested password** (no format change): a 9th word that's a checksum of the 8 suggested
      words, so a typo in the password is caught before Argon2id runs.
- [ ] **Finding a nearly right password with the check code** (no format change): a `seedcoy.py recover` that tries
      small corrections of a password that doesn't match (one word of a word password swapped for another list
      word, or one character changed, added or dropped) and keeps those whose check code matches; the wallet
      confirms. Each try is a full Argon2id: one wrong word of 8 is about 16,000 tries, an hour or two on a computer
      (too slow for a phone), and a 20-bit code leaves about a 1 in 60 chance of a second, false match. Only helps
      someone who already has the password almost right.
