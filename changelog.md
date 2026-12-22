<!--
SPDX-License-Identifier: GPL-3.0-or-later
Copyright (C) 2026 zivke
-->

# Changelog

New changes go under `## [Unreleased]`. The release commit renames that heading to `## [X.Y.Z] - YYYY-MM-DD`, the
heading `tools/release-tag.sh` looks for (RELEASING.md).

## [Unreleased]

First version.

### The format

- Format v2 (FORMAT.md): BIP39 entropy through a 4-round HMAC-SHA256 Feistel network keyed by Argon2id of the
  password (t = 3, 256 MiB, fixed salt), so a phrase masks to another valid phrase of the same length and list.
  - A 4-character check code, written with the password, catches a mistyped password or word before anything is
    unmasked (optional: without the check code, unmasking works as before).
  - BIP39's English, Czech, French, Italian, Portuguese and Spanish lists, typed without accents.
  - The beta builds' format v1 (64 MiB, English, no check code) is withdrawn, and its labels are never reused. A
    phrase masked by a beta build unmasks with `seedcoy.py` from commit 2322231 (`git show
    2322231:tools/seedcoy.py`), which reads both.
- A password of two or more words of the letters a–z only is read in lower case with single spaces (FORMAT.md section
  2): the capitals and spacing can't lock anyone out. The password step says so when the rule applies; any other
  password counts every character.
- The fixed salt, and why a random salt can't be had, said plainly (FORMAT.md, README, About), and the advice for a
  password of your own says what the fixed salt means: made-up passwords are guessed against every masked phrase at
  once.
- FORMAT.md: §2 says the word-password rule applies after NFKD (a no-break space or a ligature counts), §7 gives the
  six lists' SHA-256s, their exact file form and every overlap. `seedcoy.py` checks its lists against the SHA-256s at
  every start. Vectors: the `nfkd-decomposed` row is stored decomposed, and two rows show NFKD before the word rule
  (`words-nbsp`, `words-ligature`).
- Vectors shared by the Kotlin and Python tests, including RFC 9106's Argon2id vector.

### Masking and unmasking

- One Compose Multiplatform app for Android and iOS: mask, unmask, check a written copy, suggested 8-word password,
  word entry with suggestions and a checksum check, the app's own keyboards.
- A phone that lets an app use less than 320 MB of memory (Android's heap limit, `largeHeap` included) isn't
  supported: the start page says so, with the numbers, instead of offering tasks that would fail every time.
- The unsupported-phone notice explains the per-app memory limit without naming Android, and says what to do
  instead: another phone (3 GB or more usually works), or `seedcoy.py` with the heir sheet's steps.
- Words are typed as in SeedTag: a word goes in when its suggestion is tapped, or once the word is typed whole and no
  other word starts the same way, never from its first letters alone (fingers typing on from the paper would start the
  next word). A letter that starts no word is ignored, and the letter's key doesn't buzz; a held ⌫ deletes only the
  letters of the word being typed. The last word suggests every word, and the checksum is checked after the last word.
- As in SeedTag, a line right above the keys says where the typing is, and when what's typed is already a word that a
  longer word starts with (`act`), so `act` takes a tap. ⌫ never touches another word while a word is typed again, and
  *Keep the word* leaves the word as before. The word being typed stays in view.
- Choosing fewer words than are typed asks first, as changing the list does. A long press on ⌫ never deletes a whole
  word, even with no letters typed.
- Both tasks start by saying how a word goes in: the word's first letters, then a tap on the word above the keys.
- *Check the words* before the password, in both tasks (from SeedTag): the whole phrase, to compare word by word with
  the written phrase; **The words match** needs the words shown, and a tapped word is typed again. The checksum lets a
  wrong but valid word through about once in 16 times with 12 words.
- The password step, as in SeedTag: the suggested password shown word by word, then hidden once you've written the
  password down and typed again from the paper (*Show again* clears what you typed); *Different words* and *Type my
  own instead* ask first. A typed password gets a three-bar strength meter, is refused with stray spaces, gets a
  warning when it shares words with the seed (by position), and is always asked about before masking. From Paranoid on
  the step starts with your own password. Unmasking hints at password words off the BIP39 list, by position.
- The password step starts with what the safety level advises: a password of your own at Basic (and with no
  advice), the suggested 8 random words at Careful, your own coin or dice words from Paranoid on. Switching is
  always possible and always asks first; from Paranoid on, the question says why a suggestion isn't the advice.
  SAFETY-LEVELS.md has a row for each.
- Your own password takes two screens, as a suggested password does: typed and written down on the first screen, typed
  again from the paper on the second, with the first entry no longer in view. Errors on both show at the top, above
  the keys.
- The meter never rates a typed password *Strong*: only random words (the suggestion, or coins and dice from
  Paranoid on) are. A password of words gets at most 7 bits a word, so a famous sentence rates weak or fair, and
  the text says quotes, lyrics and sayings are tried first, at every *Fair*.
- *Suggest a strong password instead* is right under the meter, and the *Weak password* question names that button.
- The unmask step, *A typo in the password* and the heir sheet state the capitals rule exactly: only a password
  of two or more separate words of a–z ignores capitals and extra spaces.
- The app's self-test before the first mask: Argon2id at 64 MiB (the same code, a quarter of the wait), then v2's
  Feistel network and check code, against a known answer in the vector files.
- The self-test before the first mask also checks the phone's NFKD: every non-ASCII character the keyboard
  types must normalise to a known answer (`vectors/nfkd-vectors.tsv`, which `seedcoy.py selftest` checks too).
  A phone whose NFKD differed would mask and unmask fine on itself, and fail only in `seedcoy.py` or elsewhere.
- Masking and unmasking show a spinner that turns the whole time, and the progress bar glides between Argon2id's
  steps, so a slow phone never looks stuck.
- Back while masking, then Mask again at once, never runs two 256 MiB Argon2id at the same time (which could run out
  of memory on a small phone): the new run waits for the old run. The out-of-memory message says to reopen Seedcoy,
  then try another phone or `seedcoy.py`.
- Two quick taps on **Mask** or **Unmask** start one run, a run left with Back never brings a result or an error back
  later, and a new run waits for every earlier run. The copy of the password a run works on is zeroed even if the run
  is stopped before starting.
- Back, a wipe or leaving the app during *Working* stops Argon2id within about 1/700 of its work and zeroes Argon2id's
  memory, rather than letting Argon2id run to the end in the background.
- If masking or unmasking is ever stopped by anything but Back or a wipe, the screen goes back to the password and
  says so, rather than waiting for good.
- The masked words are written down with no label: a label saying "Seedcoy v2" would tell whoever finds the words that
  the words are masked, so the decoy would fool nobody. The version goes on the password's copies ("Seedcoy v2
  password") and the heir sheet instead.
- *Next steps* say to add the check code to the password's copies, and **Check what I wrote** checks the code as
  written there after the words: a miscopied code would later look like a wrong password.
- *Check what I wrote*: a code typed with a dash or a space (`4G-J8`) isn't judged before the 4th code character;
  *Next steps* ask to add the code to the password's copies before checking the copies; the texts on a difference say
  to fix what was typed, or the paper if the paper is wrong.
- Every level, *Off* included, says to unmask once from the written copies, and to destroy the real phrase only after
  unmasking once: at Basic nothing else checks the written copy of your own password.
- The decoy advice keeps the masked phrase out of online wallet apps: read the masked phrase's first address on a
  hardware wallet or an offline device, and send the decoy amount to that address. The device is a spare (restoring a
  phrase erases the phrase already in the device), and the amount never comes from the main wallet, which the payment
  would point to.
- Results, as in SeedTag: a screen reader announces the result (never the words); after unmasking, what to check
  if the wallet looks empty (a BIP39 passphrase, another account or address type, a typo) and *Try another
  password*, which keeps the masked words; *When you're done* with Close Seedcoy (Android) and the restart advice.
  The phrase step says BIP39 phrases only (not Electrum, SLIP-39 or Monero).
- The unmasked phrase first says what to do for someone only checking the written copies: compare the unmasked phrase
  with the real phrase, and only then destroy what isn't needed, with nothing to restore in a wallet.
- The results say beforehand that leaving Seedcoy (a call, the screen going off) or a few minutes without a touch
  clears the results, and how to get the same words again. The offline banner points to the quick settings, since
  opening the Settings app clears what was entered.
- *If the wallet looks empty* shows the wallet passphrase and account advice even after a matching check code: the
  right phrase opens an empty wallet without the passphrase or the account.
- A check code that doesn't match says what to do if everything matches the copies: the code may be miscopied, so
  unmask without the code and check the wallet. `seedcoy.py unmask` lets the code pick the list when the words are a
  phrase in several lists.

### Safety

- Safety features from SeedTag:
  - Idle timeout: while words or a password are in memory the screen stays on; after 3 minutes without a touch *Still
    there?* hides the screen, and a minute later everything is cleared. On the masked result, which is copied by hand,
    the limit is 10 minutes; every screen with the real phrase or the password keeps 3.
  - Seed words, and the letters of the word being typed, are hidden by default (**Show words** shows them); while the
    words are hidden, a screen reader reads only positions and lengths.
  - Android: a banner when a tap came through another app's overlay (ignored, on Android 10–11 also while an overlay
    covers part of the screen), a gesture an overlay appears in is canceled; banners naming installed apps with
    accessibility access, for the phone's own screen reader, for USB or wireless debugging (or an attached debugger),
    and for airplane mode, Wi-Fi or Bluetooth where words or a password are typed or shown; the start page says
    whether the phone is offline; the screen is hidden while another window is in front of Seedcoy; **✕** closes
    Seedcoy and ends its process; no Recents snapshot on Android 13+.
  - iOS: VoiceOver's *Accessibility is on* notice.
  - Safety advice levels (No advice, Basic, Careful, Paranoid, Maximum) on the start page, with their checklist, the
    password step's advice and the next steps after masking; [SAFETY-LEVELS.md](SAFETY-LEVELS.md) is the printable
    version, checked against the app by a test. From Paranoid on, a password of BIP39 words is rated as made with dice.
- *Still there?*, as in SeedTag: a countdown to the clearing, *Keep going* and *Clear now*, and a buzz when *Still
  there?* comes up (the phone may be face down). A buzz too on a result, and on a checked copy (a different one for a
  mismatch). Haptics need no permission.
- Confirmations as in SeedTag: Back from the words, the password, a result or the copy being checked asks before
  clearing anything; **✕** asks before closing Seedcoy; a Settings link asks if leaving would clear something; a web
  link always asks, and says the page needs the internet. The confirmations are drawn in the app's own window, not as
  dialogs. Behind all but *Close Seedcoy?* the screen is blurred (covered on Android 8–11, where blur doesn't work).
- Android: leaving the app ends its process, as ✕ does, so the copies a wipe can't zero go with the process. The
  Settings screens and web pages Seedcoy opens get a task of their own, so the pages stay open. Under screen pinning,
  where Android won't end the app, every leave still clears everything.
- Android: the activity handles every configuration change itself (a SIM change, a display or DeX, bold text); if a
  change still recreates the activity, the old activity's secrets are zeroed first.
- Android 14+: every node that shows or speaks a word, a letter or the password is marked sensitive, so accessibility
  services that aren't tools get neither the node nor the node's events (Compose flags events by the node, not the
  window). The check code too. A test walks the drawn screens' semantics.
- A screen reader announces errors, and what *Check what I wrote* found, as they appear.
- README and the screen-reader notice say that hidden words aren't hidden from a screen reader: keys and suggestions
  are spoken when tapped.
- An all-ASCII password (the suggested one, and most typed ones) goes to Argon2id straight from its char array: NFKD
  leaves ASCII unchanged, so no String copy of the password is made, which nothing could zero.

### Look, texts and About

- The look: one palette from the icon (navy ink, the coin's orange as the only accent; red, amber and green only for
  what's wrong, advice and a good result), notices with icons, big task cards and two promises (*No internet*,
  *Nothing saved*) on the start page, a step bar in each task, segmented pickers for the word count and the safety
  level, faded edges and a ↓ button where a screen goes on, and the warnings about the phone scrolling with the screen
  instead of pushing the screen's content away.
- The idea in one picture, on the start page and in About: your seed phrase + a password ⇄ the masked phrase, another
  valid seed phrase, which is the phrase you store. Words are drawn as bars; a screen reader hears one sentence.
- Tablets and unfolded phones, where Android 16 ignores the portrait lock: the app is a centred column at most
  600 dp wide, so text, the word grid and the keyboards keep a phone's proportions in either orientation.
- Words are never cut short: the word grid shows three to a row only where the longest BIP39 word fits whole,
  else two or one (three to a row on a 360 dp phone would cut 8-letter words to 6 letters, "elepha", which could
  be written down that way). With a large font, buttons grow with their text, the review's two buttons stack when
  their labels don't fit side by side, rows of links and the start page's badges wrap, and the keyboards' labels
  stop growing at 1.3 times (their keys have a fixed size; system keyboards don't follow the font size either).
- Advice cards: the start page's checklist and the next steps are numbered, in the order to do them.
- Short questions and notices where people are mid-task: the password's own-password and use-password questions,
  going back from the result, the notices on the password and result steps, and the debugging, accessibility and
  airplane mode banners.
- Every text the app shows is in one catalogue, `Texts.kt`, ready for translations: a translation overrides the texts
  translated, and the app picks the translation by the phone's language. Texts with numbers or choices are whole
  sentences, so plurals and word order are the translation's own. A test keeps new sentences from being written
  anywhere else.
- *Show technical details* in About, as in SeedTag: off each time Seedcoy opens; when on, the format's parameters,
  what's kept in memory and how, seedcoy.py commands, and how a password is rated, each where useful.
- About, as in SeedTag: the version, grouped sections (How it works, Safety, Privacy, Open source), Closing
  Seedcoy, a Source code link (asked first, like Donate) and a Licences page with the full texts, generated from
  `LICENSES/` at build time.
- Seedcoy says it's beta software: on the start page, in the footer, on the About page (with the disclaimer, as in
  SeedTag) and in the README. The About page and the README link to the donation page (opened in the browser, only
  when tapped).

### iOS

- iOS: the screen is drawn inside a password field's canvas, which iOS leaves blank in screenshots, recordings and
  mirroring (undocumented, as banking apps use it; if the canvas isn't found the screen is drawn as usual, and one
  constant in `ContentView.swift` turns the shield off). The cover and the screenshot warning stay. Not yet tried on a
  device.
- iOS: under the privacy cover the screen is hidden from VoiceOver too.
- iOS: `tools/check-ios.sh`, run by `make ios-build` (and so in CI), the iOS side of `check-apk.sh`. iOS has no
  network permission to leave out, so `check-ios.sh` reads the built app: no networking or web framework linked, no
  networking API used (URL sessions, sockets, DNS, Network.framework, web views) in any binary of the bundle, no
  networking name a lookup by name (`dlsym`, `NSClassFromString`) could use, and only listed keys in Info.plist. The
  README says up front that iOS isn't released yet.

### `seedcoy.py` and the heir sheet

- `tools/seedcoy.py`: the same in one file of Python, for any computer, under 0BSD.
- `seedcoy.py mask` follows the app: stray spaces refused unless the password is a word password, the two entries
  compared as the key reads them, the word-password note, and a warning that only random words are safe from guessing.
- `seedcoy.py mask` refuses a password with a character paper can't show (a tab, a zero-width space), looks for stray
  spaces after NFKD, as the key does (a no-break space counts), and says when the app's keyboard couldn't type the
  password.
- `seedcoy.py mask` runs the self-test first, as the app does: a broken Argon2id package can't mask a phrase that only
  the broken package could unmask.
- `seedcoy.py` on a terminal with another text encoding: a plain message, without the byte Python's own shows.
- `seedcoy.py` asks again only for what was mistyped: a word off the list doesn't cost the rest, and after a check
  code that doesn't match `seedcoy.py` asks what to type again, without the long wait if the code was mistyped.
- `seedcoy.py` runs on Python 3.9 or newer, and an older Python gets a plain message at once, not after the password
  and Argon2id. CI tests `seedcoy.py` on 3.9 itself; the heir sheet and README name 3.9.
- `seedcoy.py apk-cert` refuses an APK that can be read in two ways (a signature scheme twice, anything after the
  ZIP's end record): such an APK could show Seedcoy's certificate to `apk-cert` and install with someone else's.
  `apk-cert` says that the signature itself isn't checked, and that the file's SHA-256 is the stronger check.
- Heir sheet: the recovery is written for someone who has never used a terminal: how to open one in the right folder
  on Windows, a Mac and Linux, what each answer means, and to sit down with someone already trusted. A row for
  `seedcoy.apk`'s SHA-256. Two USB sticks rather than a printout of `seedcoy.py`.
- Heir sheet: `seedcoy.py`'s SHA-256 is checked by a command that compares all 64 characters and prints OK, so nobody
  has to compare the SHA-256 by eye. The command takes capitals and groups of four, and *DIFFERENT* says to look for a
  typing slip first.
- Heir sheet: an empty wallet after a matching check code points to the wallet passphrase and the account, not to
  the password, which the code has shown to be right.
- Heir sheet §1: Seedcoy isn't in any app store, and iPhone users go to a computer (iOS isn't released).
- Heir sheet: a row for the version of the `seedcoy.py` kept with the sheet, and where to download that version if the
  copies are lost. RELEASING.md: immutable releases, and the tag key's fingerprint in README and the notes.
- Heir sheet: the check code and the word list in the recovery steps, typing without accents, and how long
  `seedcoy.py` takes (several minutes, about 300 MB); a wrong password is refused when the code is typed.

### Build, CI and releases

- Build integrity from SeedTag: every dependency's SHA-256 recorded in `gradle/verification-metadata.xml` and
  verified strictly on every build (cross-checked against the repositories by `tools/check-deps.py`, which also
  guards the verification settings before every Gradle run); `tools/check-workflows.py` (actions pinned by commit
  SHA, read-only permissions, GitHub's own runners); `make check`; a weekly CI run and `seedcoy.py` on the newest
  Python. iOS-only downloads are verified leniently until `make deps-metadata-ios` records them on a Mac.
- Build integrity: `android.jar` pinned in the Dockerfile; the second CI build runs elsewhere on purpose (path,
  time zone, umask, CPU count); `tools/compare-apk.py` tells whether a signed release is your own build.
- Every tag's APK is built twice in CI, on two runner images, and the run fails unless both are byte-identical.
  F-Droid's metadata is ready (`fastlane/`), so F-Droid can become a second, independent builder after the first
  signed release (RELEASING.md).
- Release CI: the build job builds the APK in a fresh container after the tests, as the rebuild does.
- Release CI: the build runs on Ubuntu 24.04 and the rebuild on 26.04; `build.yml` also runs monthly; RELEASING.md
  and the summary say to sign only when all three jobs are green.
- Release chain from SeedTag ([RELEASING.md](RELEASING.md)): `tools/release-tag.sh` reviews everything since the last
  signed release and creates an SSH-signed tag on the host (`--first` for the first release); `tools/sign-release.sh`
  signs only the CI-built APK with the SHA-256 given, of a tag signed with your key, with the pinned release
  certificate; `python3 -I -S seedcoy.py apk-cert seedcoy.apk` checks an APK's certificate with the standard library
  alone. The CI build's summary gives the `sign-release.sh --expect` line.
- CI: the iOS job is a workflow of its own (`ios.yml`), so GitHub running short of macOS runners doesn't turn
  the Android result red.
- GitHub Actions: `test.yml` and `ios.yml` run when started by hand and weekly on `main`, not on every push; a
  release runs the tests in `build.yml` anyway.

### Tests

- `ScreensTest` (in `make test-shared`, so in CI): every screen drawn off screen at a phone's, a 360 dp phone's, a 2x
  font's and a tablet's size; the test fails if a screen throws or draws nothing. `make screenshots` keeps the
  pictures, light and dark, in `build/screenshots`. A test-only desktop target in `shared` (nothing of that target
  ships), with Compose Hot Reload turned off so its development server stays out of the build.
- The core's own SHA-256, HMAC-SHA256, BLAKE2b and Argon2id are checked against reference code on random inputs:
  48 Argon2id rows of random parameters (from OpenSSL through `cryptography`, and libargon2 through `argon2-cffi`)
  and 90 hash rows at lengths around every block boundary (`vectors/hash-vectors.tsv`, from Python's `hashlib`).
