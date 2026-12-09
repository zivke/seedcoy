# TODO

What's left to do, roughly in order. When something here is done, delete it (the changelog and the git log keep
the record). Things to try on a phone are in [MANUAL-TESTS.md](MANUAL-TESTS.md).

## Now

- [ ] **Push `main`** (the maintainer, VS Code's Source Control). Everything since the last push is local.
- [ ] **Watch the next `test.yml` run.** `ScreensTest` failed in CI because the image lacked libGL and fontconfig
      (fixed in the Dockerfile, 9fbff76, never run in CI yet). If it still fails, the log now names every screen
      and the reason.
- [ ] **Rebuild the dev container** from `.devcontainer/Dockerfile`. This container got libgl1, libfontconfig1 and
      fonts-dejavu-core by hand; a fresh one shows that the Dockerfile alone is enough (`make test-shared`).
- [ ] **Run [MANUAL-TESTS.md](MANUAL-TESTS.md) on a phone** with `make build-test`, at least the parts marked
      *changed*.

## iOS (needs a Mac; nothing below has been built or run)

- [ ] `make ios-test` and `make ios-build`: the shared code compiles for iOS (`systemLanguage()` in
      `Platform.ios.kt` is new and never compiled), and `tools/check-ios.sh` passes on the built app. Tighten its
      lists if it flags something that's fine, never by loosening them blindly.
- [ ] `make deps-metadata-ios`: until it's run, iOS-only dependencies are verified leniently.
- [ ] The first `ios.yml` run on GitHub (macOS runners are sometimes short: re-run from the Actions tab).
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

## Distribution

- [ ] **F-Droid**, after the first signed release: a merge request to `fdroiddata` (RELEASING.md, *Other
      channels*). With `Binaries:` and `AllowedAPKSigningKeys:` it becomes an independent second builder.
- [ ] **Refresh the F-Droid screenshots** (`fastlane/.../phoneScreenshots/`, copied from `make screenshots`): `4.png`
      still shows the advice cards with the old empty ring, and none shows Basic's password step or the spinner.
- [ ] A `fastlane/.../changelogs/<versionCode>.txt` with each release (500 characters at most).

## Translations

- [ ] The first translation: a `Texts` subclass in `TRANSLATIONS` (README, *Translations*). Then test it with the
      phone set to that language, including the longest texts at 2× font size (`make screenshots` can't change the
      language yet: add a size or a scene for it).
- [ ] `SAFETY-LEVELS.md`, `HEIR-SHEET.md` and the store listing in that language too, or say they're English only.

## Small things

- [ ] `ScreensTest` uses `LocalSystemTheme`/`SystemTheme`, which Compose deprecates ("made public by mistake"):
      find another way to force the dark theme before it's removed.
- [ ] The changelog has no entry for the shorter in-task texts (6a1c392).
- [ ] *Off* (no advice) starts the password step like Basic, with your own password but without Basic's advice card.
      Confirm that's what's wanted.

## Later: format v2

Any change to the math, labels, parameters or normalisation is v2, with new labels (CLAUDE.md, *Rules*). Ideas
are in FORMAT.md, *Notes for a future version* (more Argon2id memory, other word lists). Nothing planned.
