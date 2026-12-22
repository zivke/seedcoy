# Board setup

- **Project:** Seedcoy, an Android and iOS app (Kotlin Multiplatform) and an independent Python script
  (`tools/seedcoy.py`) that mask a BIP39 seed phrase into another valid phrase with a password, and unmask it back.
  People rely on it to get their funds back years later, themselves or through an heir.
- **Trust question:** Would you trust a real seed phrase (and the funds behind it) to Seedcoy v2 now, masking on a
  phone and unmasking years later with the app or `seedcoy.py`, and could an heir with only the heir sheet, the
  masked words and the password's copy get the funds back? Under which conditions?
- **Reports:** `reports/`, named `<YYYY-MM-DD>-expert-board-review.md`
- **ID letters used:** A (2026-12-09, `reports/2026-12-09-expert-board-review.md`), B (2026-12-22,
  `reports/2026-12-22-expert-board-review.md`). Next board: C.
- **Commands the seats may run:** `make test`, `make check`, `python3 tools/test_seedcoy.py`, the Gradle test
  tasks (`./gradlew :core:jvmTest :shared:testAndroidHostTest :shared:jvmTest`; one seat and one task at a time, with
  `nice` and `--max-workers=1`: too much at once froze the owner's computer on 2026-12-22), read-only git (log, show, diff,
  grep, blame).
- **Commands the seats must not run:** `make build`, `build-test`, `debug`, `install-debug`, `run-debug`,
  `screenshots`, `clean`, `deps-metadata`, `deps-metadata-ios`, any `ios-*` target, `python3 tools/seedcoy.py
  vectors`, `tools/release-tag.sh`, `tools/sign-release.sh`, anything that changes the tree, git state or a remote.
- **Never read:** `~/.ssh`, `~/.gradle` credentials (`gradle.properties` in the home folder), keystores, `.env`
  files, `~/.claude`.
- **Network:** none.
- **Test data:** only the documented test vectors (`vectors/*.tsv`, the self-test's phrase) or phrases a seat
  generates itself for a test, kept in its scratch folder; never anything that looks like someone's real phrase.
- **What can't be tested here:** real phones (Android heap limits, TalkBack, overlays, FLAG_SECURE, speed of
  Argon2id), iOS (no Mac: only what `ios.yml` builds and tests in CI), the CI release runs (signing, reproducible builds):
  claims about them are marked R.
- **Manual / device test plan:** `MANUAL-TESTS.md`. Its uncommitted edits are the owner's results: read-only.
- **Owner's standing decisions:**
  - **O1** Format v2 is the only format (v1, the beta's, is withdrawn and its labels never reused); frozen once
    released, any change is v3.
  - **O2** The salt is fixed (`seedcoy-v2-salt`), documented in FORMAT.md section 8. It stays 15 bytes, with a
    warning in FORMAT.md that a library taking only 16 can't be used (2026-12-22).
  - **O3** The check code: 4 Crockford base32 characters (20 bits), optional, kept with the password and on the heir
    sheet, never with the masked words.
  - **O4** Word passwords: two or more words of only a–z/A–Z are read in lower case with single spaces; anything
    else counts every character (FORMAT.md section 2).
  - **O5** A phone that lets an app use less than 320 MB isn't supported: the start page says so, no fallback.
  - **O6** Six BIP39 lists (English, Czech, French, Italian, Portuguese, Spanish), typed without accents; the app's
    user picks the list, `seedcoy.py` detects it.
  - **O7** No text fields, dialogs, popups, clipboard or network; the only links are About's Source code and Donate.
  - **O8** Words are typed as in SeedTag: a tap on a suggestion, or a whole word typed when no other word starts the
    same way; letters that start no word are ignored, without a buzz, and a line above the keys says when a typed word
    needs a tap (SeedTag's develop branch, 2026-12-22, B8); a held ⌫ deletes only the current word's
    letters; tapping a word retypes it. No checksum-filtered last word, no wrong-list hint (2026-12-09, after A6,
    A16, A17).
  - **O9** At Basic and with no safety advice, the password step starts with typing one's own password.
  - **O10** TODO.md's *For later consideration* items (duress helper, self-checking 9th word, recovering a nearly
    right password with the check code) are not findings.
  - **O11** Leaving the app ends the process on Android, as ✕ does (2026-12-09, A27).
  - **O12** The masked result stays 10 minutes without a touch, then *Still there?* for one; every screen with the real
    phrase or the password keeps 3 and 1 (2026-12-22, B5).
  - **O13** A password of one's own takes two screens, as a suggested one: written down, then typed again from the
    paper with the first out of view (2026-12-22, B4).

## Seats

| Seat | Expertise (specialities) | Standing area (files, topics) |
|---|---|---|
| AR | Architecture, testing, licensing and governance (state machines, test design, concurrency, docs–code consistency, licence headers) | `shared/.../AppState.kt` and the core's structure, all tests and their gaps, consistency of README, FORMAT, HEIR-SHEET, SAFETY-LEVELS, changelog, TODO, MANUAL-TESTS and CLAUDE.md with the code, licences |
| RT | Adversary / red team (realistic attack paths with cost and preconditions; phishing, tampering, supply-chain substitution, social engineering) | end to end: a found masked phrase, a stolen password copy, a fake app or script, a hostile phone (overlays, accessibility apps), social engineering of an heir; hostile input to `seedcoy.py` |
| SC | Supply chain and release engineering (reproducible builds, signing, CI hardening, dependency pinning, key custody) | Gradle files, `gradle/verification-metadata.xml`, Dockerfile, `.github/workflows`, `tools/*.sh`, `tools/check-*.py`, RELEASING.md, `tools/release-cert.sha256` |
| HF | Human factors (usable security, error-proof flows, plain language, accessibility, the people who depend on the output) | `Texts.kt`, `App.kt`, `Inputs.kt`, `Keyboards.kt`, `Confirmation.kt`, safety levels and advice, README, HEIR-SHEET.md, SAFETY-LEVELS.md, accessibility (TalkBack, VoiceOver, font scale) |
| CR | Applied cryptography and format longevity (KDFs, AEAD, signatures, randomness, archival formats, independent reimplementation from the spec) | FORMAT.md, `core/` (Argon2id, BLAKE2b, SHA-256, HMAC, Feistel, check code, BIP39 lists, NFKD and the word-password rule), `tools/seedcoy.py`, `vectors/`; reimplements the format from FORMAT.md alone |
| AN | Android platform security (lifecycle, intents, permissions, multi-window, overlays, accessibility abuse, memory hygiene, R8) | `androidApp/` (MainActivity, manifest, R8 rules), `shared/src/androidMain`, `Device.kt`, `Guards.kt`, wiping and secrets in memory, the 256 MiB heap and the memory check, `tools/check-apk.sh` |
| IO | iOS platform security (entitlements, keychain, extensions, URL schemes, background modes, data protection classes) | `iosApp/` (ContentView.swift, project.yml, Info.plist), `shared/src/iosMain`, `tools/check-ios.sh`; memory limits on iPhones (jetsam) |
