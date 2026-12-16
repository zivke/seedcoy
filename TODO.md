# TODO

What's left to do, roughly in order. When something here is done, delete it (the changelog and the git log keep
the record). Things to try on a phone are in [MANUAL-TESTS.md](MANUAL-TESTS.md).

## Now

- [ ] **Push `main`** (the maintainer, VS Code's Source Control). Everything since the last push is local.
- [ ] **Run `build.yml` by hand on `main`** (Actions › build › Run workflow): it has never run, and the release
      path (R8, `check-apk.sh`, upload-artifact, the 26.04 rebuild elsewhere) runs nowhere else. All three jobs
      should be green; from now on it also runs monthly.
- [ ] **Run `test.yml` by hand** (Actions › test › Run workflow; it no longer runs on push). `ScreensTest` failed in CI because the image lacked libGL and fontconfig
      (fixed in the Dockerfile, 9fbff76, never run in CI yet). If it still fails, the log now names every screen
      and the reason.
- [ ] **Rebuild the dev container** from `.devcontainer/Dockerfile`. This container got libgl1, libfontconfig1 and
      fonts-dejavu-core by hand; a fresh one shows that the Dockerfile alone is enough (`make test-shared`).
- [ ] **Ubuntu's packages to a snapshot date** (board A13): `apt-get update --snapshot <YYYYMMDDTHHMMSSZ>` in the
      Dockerfile, so two image builds get the same JDK and Python. Not done in the container: it can't build the
      image to check that the snapshot works. Then the README's *Not pinned* line changes.
- [ ] **Run [MANUAL-TESTS.md](MANUAL-TESTS.md) on a phone** with `make build-test`, at least the parts marked
      *changed*.

## iOS (needs a Mac; nothing below has been built or run)

- [ ] `make ios-test` and `make ios-build`: the shared code compiles for iOS (`systemLanguage()` in
      `Platform.ios.kt` is new and never compiled), and `tools/check-ios.sh` passes on the built app. Tighten its
      lists if it flags something that's fine, never by loosening them blindly.
- [ ] `make deps-metadata-ios`: until it's run, iOS-only dependencies are verified leniently.
- [ ] `tools/check-ios.sh` on the **Release** build too (an archive for a device), not only the simulator's Debug
      build `make ios-build` checks; add a Makefile target for it. A Release build strips symbols, so the string
      check (no networking name a lookup by name could use) may see less there, and the imports check the same.
- [ ] Debug builds make Argon2id much slower: time a Release build on the oldest iPhone, and the memory check iOS
      lacks (Android refuses below `MIN_MEMORY_MB`; an iPhone with 2 GB has about a 2x margin): decide on one, e.g.
      `os_proc_available_memory()` before the first run.
- [ ] Accessibility tools other than VoiceOver (Switch Control, Voice Control, Full Keyboard Access) aren't
      detected: only VoiceOver turns the notice on.
- [ ] **Run `ios.yml` by hand** (Actions › ios › Run workflow): at b7c2eee `check-ios.sh` read the app's code
      (`Seedcoy.debug.dylib`) for the first time and flagged only Foundation's protocol names (`NSURLSessionDelegate`
      and eleven more), which reach no network and now don't count. The next run should be green: check that its
      summary names the binaries and well over 100 imported symbols. If anything else is flagged, look at what holds
      it before allowing it. (macOS runners are sometimes short: re-run from the Actions tab.)
- [ ] The screenshot shield (`SecureHostController` in `ContentView.swift`): it relies on the private layer iOS uses
      for password fields ("CanvasView"). Check on a real device that screenshots and recordings come out blank,
      and that taps, scrolling and VoiceOver still work through it. If a future iOS breaks it, the cover for
      recording and the warning after a screenshot remain.
- [ ] An iOS release: signing, an App Store or TestFlight route, and the README's "iOS isn't released" note.

## The first release (the maintainer, on the host: RELEASING.md)

- [ ] The release key and certificate; `tools/release-cert.sha256` and `RELEASE_CERT_SHA256` in `seedcoy.py`,
      together (a test checks).
- [ ] The release commit, the signed tag (`tools/release-tag.sh --first`), `tools/sign-release.sh`.
- [ ] The tag's `build.yml` run: its new `rebuild` and `reproducible` jobs build the APK on two runner images and
      fail unless both are byte-identical. They've never run (tags only).
- [ ] The README's *Signing a release* SHA-256.
- [ ] New store screenshots (`fastlane/.../phoneScreenshots`): the current ones predate v2 (no check code, no word
      list line). From a phone, with a made-up phrase.

## Distribution

- [ ] **F-Droid**, after the first signed release: a merge request to `fdroiddata` (RELEASING.md, *Other
      channels*). With `Binaries:` and `AllowedAPKSigningKeys:` it becomes an independent second builder.
- [ ] A `fastlane/.../changelogs/<versionCode>.txt` with each release (500 characters at most), and fresh
      `phoneScreenshots/` from `make screenshots` when the screens change.

## Translations

- [ ] The first translation: a `Texts` subclass in `TRANSLATIONS` (README, *Translations*). Then test it with the
      phone set to that language, including the longest texts at 2× font size (`make screenshots` can't change the
      language yet: add a size or a scene for it).
- [ ] `SAFETY-LEVELS.md`, `HEIR-SHEET.md` and the store listing in that language too, or say they're English only.

## Format v2 (done in code; needs phones)

- [ ] **256 MiB on real phones**: the part of v2 most likely to fail. MANUAL-TESTS.md, *Format v2*, on the oldest
      Android phone available and on an iPhone. If a phone that should work can't, the choice is between asking for
      less memory there (no: it would be another version) and saying which phones Seedcoy needs.
- [ ] iOS has no memory check like Android's (`DeviceState.memoryLimitMb` stays null): iOS ends an app that takes
      too much, with no limit an app can read before it starts. Every iPhone iOS 16 runs on has 2 GB or more, which
      should be enough; MANUAL-TESTS.md's iPhone section checks it.
- [ ] `SEEDCOY_SLOW=1 make test-py` once: the built-in Python Argon2id at v2's 256 MiB against the vectors (minutes,
      and about 300 MB of memory).

- [ ] `ScreensTest` runs v2's real Argon2id (256 MiB) in three scenes at every size, about 100 s in all: give those
      scenes a known key instead, so `make test` gets faster.

## For later consideration

Weighed, not planned. FORMAT.md, *Notes for a future version*, has the details.

- [ ] **A duress password helper** (no format change): mask a second, small phrase with another password, so a
      second wallet can be given up under pressure; advice and a guided flow in the app.
- [ ] **A self-checking suggested password** (no format change): a 9th word that's a checksum of the 8 suggested
      ones, so a typo in the password is caught before Argon2id runs.
- [ ] **Finding a nearly right password with the check code** (no format change): a `seedcoy.py recover` that tries
      small corrections of a password that doesn't match (one word of a word password swapped for another list
      word, or one character changed, added or dropped) and keeps those whose check code matches; the wallet
      confirms. Each try is a full Argon2id: one wrong word of 8 is about 16,000 tries, an hour or two on a computer
      (too slow for a phone), and a 20-bit code leaves about a 1 in 60 chance of a second, false match. Only helps
      someone who already has the password almost right.
