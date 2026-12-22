# Second expert board review of Seedcoy

- **Date:** 2026-12-22
- **Reviewed:** branch `main` at `e8b3d26`, 45 commits after the first board's `ea4f2ff` (findings A1–A30).
- **Board:** seven seats, each a separate agent working from one shared brief: AR (architecture, testing,
  governance), RT (red team), SC (supply chain and release), HF (human factors), CR (cryptography and format
  longevity), AN (Android platform security), IO (iOS platform security). The coordinator merged the reports and
  checked every finding rated Medium or High against the code.
- **Focus:** the fixes for A1–A30, above all the new word entry, ending the app on leaving, the rewritten heir sheet,
  `seedcoy.py`'s changes, the release tooling, and iOS now that it builds.
- **Run:** `make check` (passes at HEAD). In scratch folders outside the repository:
  - CR wrote the format again from FORMAT.md alone. It matched every vector row, with real 256 MiB Argon2id. The
    Kotlin core, `seedcoy.py` and CR's version agreed on 795,885 fuzzed passwords.
  - AR typed all 2,048 words of all six lists through the app's own input code, and removed safety behaviours one by
    one to see which tests notice. The coordinator reran the larger batch.
  - RT made an APK with throwaway keys that `apk-cert` misreads. The coordinator read it with both `seedcoy.py`'s
    parser and Android's `apksigner`.
  - SC signed the unsigned APK with a throwaway key and ran `compare-apk.py` on it (IDENTICAL, as it should be).
  - HF drew extra screens and followed the heir sheet's commands literally. The coordinator reran the commands.
- **Not done:** the attack on `tools/compare-apk.py` with crafted files. A safety filter stopped SC's attempt and it
  wasn't retried. Nothing here says the script withstands a hostile file (B15).
- **Not testable here:** real phones and iPhones, Macs, Windows, the CI runs and the signing flow. Claims about them
  are marked R. MANUAL-TESTS.md has no recorded results.
- **Not accessed:** credentials, keystores, `~/.ssh`, `~/.gradle` credentials, `~/.claude`, the git-ignored `other/`
  folder, the network.

## Verdict

**Nothing is Critical, and the format is sound to freeze.** Most of the first board's fixes hold. The answers to the
trust question:

| Who | Answer |
|---|---|
| The phrase's owner, on Android or with `seedcoy.py` | **Yes, under conditions:** the *Format v2* manual tests pass on a real phone, and the masked phrase is unmasked once from the written copies before the real one is destroyed. |
| An heir with only the sheet, the masked words and the password's copy | **Not yet** if they aren't technical (B2). With a technical helper they trust, yes. |
| Anyone on an iPhone | **No, not yet.** Nothing has run on an iPhone, and no Release build has been compiled. |

Three things stand in the way of a release:

1. **B1: `seedcoy.py apk-cert` can call a fake app genuine.** Copies of `seedcoy.py` stay on USB sticks for years, so
   this has to be right in the first release.
2. **B2: the heir sheet's steps stop a non-technical heir at the start,** and its hash check can reject a good file.
3. **The release path still hasn't been walked.** `release-tag.sh --first` would refuse this repository (B14),
   `build.yml` has never run, and none of the *changed* manual tests is recorded as done.

## Where the seats disagree

| Topic | Positions | Decision |
|---|---|---|
| Invisible characters accepted by `seedcoy.py mask` | RT: Medium. CR: Low. | **Low (B17).** The password must be typed twice, and the second entry has to contain the same character, so a one-off slip is refused (checked). What remains is a pasted password or a repeated habit. |
| The meter and famous quotes | RT: Medium, "no quote warning". HF: honest, no wrong claim. | **Low (B18).** The card above the field says "not a quote, a name or a date", and every typed password gets a question before masking. |
| The heir sheet's hash command | RT: sound, it never approves a bad file. HF: High, it rejects good ones. | Both are right. It's safe but not usable: part of **B2**. |
| Buzz for a refused letter below Android 11 | HF: nothing is felt. AN: it falls back to the long-press buzz. | **AN is right** (Compose's bytecode calls `ViewCompat`). B8 stands for its other reasons. |
| Leaving under screen pinning skips the wipe | AN: Low. | **Raised to Medium (B11).** It breaks CLAUDE.md's "leaving the app wipes", as A11 did. |
| A password copy that isn't zeroed | AR: Low. | **Raised to Medium (B12)** for the same reason only. The window is a few milliseconds. |
| No iPhone Release build | IO: Medium. | **Lowered to Low (B19).** iOS isn't released and TODO.md lists most of it. It still blocks any iOS release. |

## Earlier items

| ID | Status | Note |
|---|---|---|
| A1 | **Partial** | Right at Basic and above. Advice *Off* and README step 4 still say "destroy" with no condition (B3); the second field is off screen (B4). |
| A2 | Fixed | |
| A3 | **Partial** | The facts are there; the steps assume someone who uses a terminal (B2). |
| A4 | Fixed | Also under every list that fits. |
| A5 | Fixed in the app | The heir sheet has the same fault (B7). |
| A6 | Fixed | The pause is gone. The new word entry has its own silent case (B8). |
| A7 | Fixed, with a gap | Never "Strong" for a typed password, except listed words at the dice levels, by design. B18. |
| A8 | Fixed, with a gap | No text puts the masked words online. B9. |
| A9 | Fixed | Not run on Python 3.9 itself (B33). |
| A10 | Fixed | Passed on the iOS simulator; not yet run on an Android phone. |
| A11 | Fixed | |
| A12 | **Partial** | README already calls releases immutable; the setting isn't on (B30). |
| A13 | **Partial** | android.jar is pinned. The apt snapshot is open in TODO.md; `compare-apk.py` claims too much (B15). |
| A14 | **Partial** | The workflow is right on paper. It has never run. |
| A15 | Fixed for the case reported | Rare overlaps remain (B20). |
| A16, A17, A18 | Fixed | |
| A19 | **Partial** | The crash class is covered; most safety wiring isn't (B13). |
| A20 | **Partial** | Words, letters, keys and passwords are marked. The check code isn't (B21). |
| A21, A22, A23 | Fixed | A23's command has a usability problem (B2). |
| A24 | **Partial** | B17. |
| A25, A26 | Fixed | |
| A27 | **Partial** | The ordinary case is right. It probably breaks the Settings links (B10) and has a hole under screen pinning (B11). |
| A28, A29 | Fixed | |
| A30 | **Partial** | It builds and its simulator tests pass. Strict verification would never switch on (B16). |

## Findings

V = the coordinator or a seat opened or ran it. R = reasoned about behaviour that can't be checked here.

### High

| ID | Finding | Evidence | Basis | Seats |
|---|---|---|---|---|
| B1 | **`seedcoy.py apk-cert` can say "OK" for an app signed by someone else.** The parser stores one result per signature scheme (`found[scheme] = digests`), so a second block with the same scheme ID silently replaces the first. A fake APK can carry the attacker's working signature and, after it, a copy of the genuine certificate. RT built one with throwaway keys: `apk-cert`'s parser reads the copied certificate, while `apksigner` verifies the APK under the other key. The heir sheet makes this command the check before installing. Scenario: a swapped stick or a fake download page gives an heir a look-alike app, `apk-cert` says OK, and the app sends the phrase away. No release exists yet, so nobody is exposed today. Comparing the file's SHA-256 with a trusted copy does catch the fake. **Fix:** refuse an APK in which a scheme ID appears twice, with a test. Then say in the output, README and sheet that the file's SHA-256 is the stronger check, and add a row for it to the heir sheet. | seedcoy.py:1989-2023, 2028-2052; HEIR-SHEET.md:86-89 | V (parser and `apksigner`), R (installing on a phone) | RT |
| B2 | **A non-technical heir can't follow the heir sheet, and its hash check rejects good files.** (1) Nothing says how to open a terminal, or to go to the folder with `seedcoy.py`; from another folder the command ends in a Python error. (2) The hash is 64 handwritten characters. Typed in groups of four, a good file gives "DIFFERENT: do not use it", because only the first group is read. A typing slip, or the `HASH` placeholder left in, gives the same, and the sheet doesn't say what to do next. (3) The hash row is only advised from Paranoid, but the sheet from Careful, so it's often empty. (4) The phone route comes second and also needs a terminal. No funds are lost, but a stuck heir is who "recovery services" look for. **Fix (text, and one word of the command):** say how to open a terminal and `cd` to the file. Read the hash with `''.join(sys.argv[1:]).lower()`. Add "DIFFERENT usually means a typing slip: check the 64 characters and try again; if the row is empty, skip this." Start the section with "sit down with someone you already trust; you type the words yourself". | HEIR-SHEET.md:48, 66-92 | V (commands), R (Windows, Mac) | HF |

### Medium

| ID | Finding | Evidence | Basis | Seats |
|---|---|---|---|---|
| B3 | **"Destroy the real phrase" still has no condition in two places:** the result with safety advice *Off*, and README step 4. A miscopied password then loses the funds, as in A1. **Fix:** "Unmask it once from your written copies. Only then destroy the copies of the real phrase you don't need", in both. | Texts.kt:113; App.kt:748; README.md:61 | V | AR, HF (independently) |
| B4 | **Own password: tapping Mask after the first field seems to do nothing.** The error, the *Typed from your copy* field and most of *Write it down now* are below the fold, above the keypad. This is the default path at Basic. Someone who gets past it by trial may type the second field from memory, which A1's fix was meant to prevent. **Fix:** show the error at the top, as unmasking does, and scroll to the field. Better: two screens, as for a suggested password. | App.kt `OwnPassword`; HF's drawing at 412 dp | V | HF |
| B5 | **A result can vanish while it's being copied.** After 3 minutes without a touch *Still there?* covers it, and a minute later it's cleared; stamping 24 words on metal takes longer. The power button, a call or another app ends Seedcoy at once. No step of a task says so, or that the same phrase and password give the same words again. At Careful, masking again suggests a **new** password, so half-made copies stop belonging together. **Fix:** say both things on the result and in `idleCleared`; in `onlineText`, say to use the quick settings, since opening Settings clears everything. Consider a longer limit on the masked result. | AppState.kt:566-569; MainActivity.kt `onStop`; Texts.kt:443, 511, 551 | V (code), R (how long people take) | HF |
| B6 | **"Unmask it once" ends without its conclusion.** Tapping **Done** removes the list of next steps, including "destroy only after you've unmasked". The unmasked result then says "Restore it in your wallet", which someone only checking copies shouldn't do: it can put a hardware wallet's phrase on an online device. **Fix:** on the unmasked result, first: "Checking your copies? Compare every word with your real phrase. If they all match, your copies work, and only now can you destroy the ones you don't need." | Texts.kt:105, 115, 398; App.kt `ResultStep`, 813 | V | HF |
| B7 | **The heir sheet blames the password for an empty wallet even when the check code matched.** The heir retypes a correct password, minutes each time, and may give up, when the cause is a wallet passphrase or another account. The app gets this right since A5. **Fix:** split the bullet: "If the check code matched, the words and the password are right: look at the wallet passphrase and the account type (section 4). If you had no code, check the password first." | HEIR-SHEET.md:101-104 | V | HF |
| B8 | **Word entry gives no visible sign when a letter is refused, or when a whole word is waiting for a tap.** 49 English words begin another word (`act`, `action`), and 30 Spanish ones. A random 24-word English phrase holds at least one 44% of the time, a 12-word one 25%. Typing `act` then `bonus` leaves `acto` in the box, shown as four dots; `act` then `order` enters `actor`. The app never says to tap the word above the keys. The only sign is a buzz, which many phones have switched off. With the wrong list chosen, the keyboard seems broken. *Check the words* and the checksum catch wrong words later, so the cost is confusion. **Fix, within O8:** add "type a word's first letters, then tap it in the row above the keys" to both intros, and show a line for a refused letter: "No word in the English list goes on with that letter." | AppState.kt:674; Inputs.kt:141; Texts.kt:41-43 | V (recomputed, drawn), R (buzz) | HF |
| B9 | **The decoy advice can undo the decoy.** "From another wallet" will usually mean the user's own main wallet. That payment is public and leads whoever finds the decoy to the real funds. README also says to restore the phrase on a hardware wallet "then wipe it", which can erase a phrase that is in use there. **Fix:** "Fund it from somewhere not tied to you, never from your main wallet", and "use a spare device, never one that holds a phrase you have no other copy of". Add "No spare device? Skip this: an empty wallet is fine too." | Texts.kt:146-151, 404-406; README.md:86-94; SAFETY-LEVELS.md:86-87 | V (text), R (threat) | RT, HF |
| B10 | **The Settings links probably close themselves.** Settings opens inside Seedcoy's own task, because the intent has no `FLAG_ACTIVITY_NEW_TASK`. Seedcoy then stops, and `finishAndRemoveTask()` removes the whole task, Settings included. So the banner's route to switching off a hostile accessibility app doesn't work. It comes from c1b07db. About's links have the same defect, but most browsers use a task of their own. **Fix:** add the flag to both Settings intents, and open links with it too. | MainActivity.kt:225-231, 242-247; Compose's `AndroidUriHandler` adds no flag | V (code), R (phone) | AN |
| B11 | **With screen pinning, leaving a second time wipes nothing.** Android won't finish a pinned task. The first leave wipes and sets `closing`; the next one returns before `controller.wipe()`, so the words typed since are still there after the unlock, and ✕ does nothing either. Before c1b07db every leave wiped. The idle timeout still clears them after 4 minutes. **Fix:** remove `if (closing) return`, or move the wipe above it. | MainActivity.kt:242-247 | V (code), R (pinning) | AN |
| B12 | **A copy of the password isn't zeroed if the work is cancelled before it starts.** `run()` copies the password, then launches the job; the zeroing sits in the job's `finally`, which never runs if Back or a wipe comes first. On Android, leaving ends the process anyway; on iOS the copy stays until garbage collection. Medium only because CLAUDE.md says passwords are zeroed: the window is milliseconds. **Fix:** zero it in `job.invokeOnCompletion`. | AppState.kt:456-515 | V (AR's harness) | AR |
| B13 | **Most of the first board's safety fixes can be removed without a test failing.** Among them: the self-test before the first mask, the NFKD check, the check that a masked phrase unmasks, *Unmask it once* and the destroy condition at Basic, *Write it down now*, `previous?.join()`, zeroing the password copy, marking keys and passwords sensitive, and the refused letter's buzz. Nothing runs on push any more, so a later edit could undo one unnoticed. **Fix, in this order:** a test that a failing self-test refuses to mask and that the first run asks for it; `nextSteps` checked by title and order at each level; one French **Check what I wrote** test; an overlap test for A15; `SensitiveTest` on the password step. | shared's tests: two batches of edits, all green | V (the larger batch rerun by the coordinator, the other from AR's log) | AR |
| B14 | **`release-tag.sh --first` would refuse this repository.** Its filter for binary files doesn't know the five store images under `fastlane/…/images/`, so the first release stops before the tag, and so does the dry run. Later releases stop whenever a screenshot changes. **Fix:** allow `fastlane/metadata/android/[^/]+/images/(icon\|phoneScreenshots/[^/]+)\.png` in the filter, then try `--first --dry-run` early. | tools/release-tag.sh:424 | V (the filter, not the script) | SC |
| B15 | **`compare-apk.py` claims more than it checks.** It says "the release is this build, signed", but looks only for a marker. It verifies no signature, ignores data it doesn't recognise without saying so, and has no tests. Honest releases do come out IDENTICAL. It hasn't been tried against a hostile file. **Fix:** have README and the output require `apksigner verify` first (v2 and v3, no v1, one signer), make the script refuse any layout it can't account for, and add tests. Same theme as B1: a tool shouldn't say "signed" without a verified signature. | tools/compare-apk.py:13, 25-33, 69; README.md:386-389 | V (code), R (consequence) | SC |
| B16 | **iOS dependencies would stay leniently verified for good.** The Makefile looks for `iossimulatorarm64….klib`; Gradle records `…iosSimulatorArm64Main….klib`. The file already holds 42 of them, and the pattern matches none. After `make deps-metadata-ios` a tampered iOS library would still only give a warning. **Fix:** test for what's really missing, the Mac compiler (`kotlin-native-prebuilt-…macos-aarch64`), and correct README and TODO.md: the libraries are recorded, the compiler isn't. | Makefile:25-26 | V | IO |

### Low

| ID | Finding | Fix | Basis | Seats |
|---|---|---|---|---|
| B17 | `seedcoy.py mask` accepts characters the app can't type: a tab, a zero-width space, a curly quote, a no-break space at the end, or more than 128 characters. If they're pasted twice, the paper copy won't unmask, and nothing said so. | Check stray spaces after NFKD, refuse control and invisible characters, and note when the app couldn't type the password. | V | RT, CR |
| B18 | Quotes that score 60 to 76 bits show "fair" without the meter's quote warning, such as "Never gonna give you up, never gonna let you down" (72). | Use the quote warning in `bitsFair` too. | V | RT |
| B19 | No iPhone or Release build of iOS has ever been compiled, and checking one needs no signing. | A make target and a CI step for an unsigned Release build, then `check-ios.sh` on it. | V, R | IO |
| B20 | Rare races in `run()`: two quick taps start two runs, and the old result can come back later; a failed run can set its error after Back; quick Back and Mask taps can overlap two Argon2id runs. | Submit only from the password step; change state only if the job is still current; join inside `NonCancellable`. Shares a fix with B12. | V | AR, AN |
| B21 | The check code on the result isn't marked sensitive, so on Android 14+ a non-tool accessibility app can read it. | `isSensitiveData = true` in `CheckCodeCard`, and test it. | V, R | AN |
| B22 | `check-apk.sh` lists bad manifest elements instead of allowing known ones: a library's `<uses-sdk-library>` or `<instrumentation>` would pass, and A11's `configChanges` could be lost. | An allow-list of elements; require `configChanges`. | V | AN |
| B23 | `make test` skips the SAFETY-LEVELS.md check when only that file changed. | Declare the file as a test input. | V | AR |
| B24 | `seedcoy.py mask` doesn't run the self-test; a broken Argon2id package would mask a phrase only it can unmask. | Call `self_test()` first. | V | CR |
| B25 | On a terminal with the wrong encoding, `seedcoy.py` prints one byte of the password and its position in the error. | Catch `UnicodeError` with a plain message. | V | RT |
| B26 | `seedcoy.py unmask` exits on any slip: 24 hidden words again, and the long wait. | Ask again only for what failed. | V | HF |
| B27 | Errors aren't announced to a screen reader. | A polite live region on error and success notices. | V, R | HF |
| B28 | At *Weak password*, **Suggest a strong password instead** is below the fold and isn't in the question. | Put it under the meter and in the question. | V | HF |
| B29 | "Type it from the printout" means about 37 pages, and one wrong space fails the hash. | Recommend two USB sticks; keep the printout as a last resort. | V | HF |
| B30 | README says releases are immutable; the setting isn't on yet. | "Will be" until then; a step in RELEASING.md before publishing. | V, R | SC |
| B31 | `release-tag.sh` doesn't check that the release certificate is pinned. If it's forgotten, `sign-release.sh` refuses after the tag is pushed, and that version is lost. | Check both copies before tagging. | V | SC |
| B32 | `make check-shell` passes without checking anything when git reports "dubious ownership", as it may in CI. | Fail when no script is listed. | V, R (CI) | SC |
| B33 | Python 3.9 is probably tested nowhere: CI only warns when the runner has a newer one. | Run the tests in a pinned `python:3.9` image. | V, R | SC, CR |
| B34 | `check-ios.sh` misses some ways online, such as `dataWithContentsOfURL:` and `NSStream`, and names Kotlin or Swift hold in other encodings. The Delegate and Client exclusion is safe. | An allow-list of frameworks; add those selectors; search UTF-16 names too. | V, R | SC, IO |
| B35 | GitHub switches off scheduled runs in a quiet public repository, so the weekly and monthly checks can stop unnoticed. | In RELEASING.md: run `test.yml` on the release commit, and check that the schedules are on. | R | SC, AR |
| B36 | An App Store upload needs a privacy manifest, an answer on encryption (today's `false` may be wrong) and a current SDK. iPhone apps are also offered on Macs by default, where other programs can read the screen. | Settle these before TestFlight. The encryption answer is the owner's. | V, R | IO |
| B37 | iOS memory: there's room, but the join doesn't free the first run's memory at once, a failure looks like a crash, and TODO.md wrongly says no limit can be read. | Collect garbage after the join; read `os_proc_available_memory()`; correct TODO.md. | V, R | IO |
| B38 | iOS: hiding the words from VoiceOver may not reach Compose's view, and a screenshot shield that stops working tells nobody. | Hide in UIKit; a CI test that the shield's layer is found. | R | IO |
| B39 | Stale documents: the store text says "format v1"; RELEASING.md:15 says tests run on every push; TODO.md still says to push `main`; MANUAL-TESTS.md expects old messages; README promises steps the app doesn't show; `.devcontainer/README.md` says android.jar isn't pinned. | One pass over them; the full list is under *Info*. | V | AR, SC, AN, HF |
| B40 | Going from 24 to 12 words drops the rest without asking, unlike changing the list. Holding ⌫ with no letters typed deletes a whole word on release, against README and O8. | Ask first; treat a long press as a hold, or correct the text. | V | AR, HF |

### Info

- **The salt is 15 bytes, and libsodium accepts only 16 (CR; the length V, libsodium R).** Its MODERATE preset
  otherwise matches v2. The app, `seedcoy.py`, OpenSSL and argon2-cffi aren't affected. See *Decisions* below.
- B39 in detail:
  - `fastlane/…/changelogs/1.txt` says "format v1".
  - MANUAL-TESTS.md: "close other apps" (twice), "the checksum message names the position", and "←" while it works.
  - README.md:199 lists the yearly check and a recovery drill under *Next steps*; the app shows neither.
  - changelog.md: "English BIP39 only", "144 pictures", and "hears only positions and lengths".
  - RELEASING.md:103 calls the next format "v2". No command there creates the release keystore.
  - TODO.md says the rebuild jobs run on tags only.
- Code leftovers: `private set` moved from `job` to `lastRun`; `Bip39.validLastWords` is used only by tests; comments
  still say Argon2id stops at a twelfth of the work.
- FORMAT.md: NFKD stable "since Unicode 4.0" is safer than 3.1 (no keyboard character is affected); say that a check
  code is tried under every fitting list; describe the vector files' conventions (CR).
- The app's self-test skips `passwordUtf8` and `keyForm`. Typing its password as `Seedcoy  SELFTEST` would cover them
  with no change to any vector (CR). Its error, "Nothing was masked", also shows when unmasking.
- `assetsPaths` isn't in `configChanges`: a new wallpaper colour may restart the app mid-phrase, wiped (AN).
- Only one of the "two written copies" is ever tested. Add "then compare the second with the first" (HF).
- Two reads of android.jar in one container are one observation. The first green `build.yml` is the independent check
  (SC). Its likeliest failure is the `ubuntu-26.04` label; its likeliest false alarm is a JDK update between the two
  image builds (R).
- Checked and found sound: the word-password rule is identical in Kotlin and Python; Argon2id's memory is wiped when a
  run is cancelled; every word of every list can be typed; the check code gives no new way to test passwords; nothing
  typed leaks when `seedcoy.py` is interrupted; the iOS cover goes up before the snapshot (R); licence headers are
  right everywhere.

## Decisions for the owner

1. **The salt's length.** After the first release a change means v3. The board's recommendation is one sentence in
   FORMAT.md ("15 bytes: a library that takes only 16 can't be used, don't pad it"). A 16-byte salt is the
   alternative, only if nobody holds a phrase masked with v2.
2. **The idle limit on the masked result (B5):** keep 4 minutes and explain it, or allow longer there.
3. **Own password (B4):** the small fix, or two screens as for a suggested password.
4. **A visible line for a refused letter (B8):** it fits O8 as written, but SeedTag may not have it.
5. **iOS (B36):** the encryption declaration, and whether to offer the app on Macs.

## Recommended order

1. **Before any copy of `seedcoy.py` or the sheet is handed out:** B1, B2, B7, B17, B24, B25.
2. **Text in the app and README:** B3, B5, B6, B9, B18.
3. **Small Android fixes:** B10, B11, B12 with B20, B21.
4. **The two screens:** B4, B8, B28.
5. **Tests that hold all of this in place:** B13, B23.
6. **Release path:** B14, B31, B15, B30, B32, then one `build.yml` run by hand.
7. **The phone tests below,** then the other Lows. **B16, B19 and B34, B36–B38** before any iOS release.

## Manual / device tests

Use the test vectors, never a real phrase. The first four settle findings that are only reasoned.

| # | Serves | Steps | Expected now | Expected after the fix |
|---|---|---|---|---|
| 1 | B10 | Turn on a non-system accessibility app, open Seedcoy, tap the banner's **Open settings**, wait 10 s. Repeat for the developer options, **Source code** and **Donate**. | Settings closes by itself | The page stays open |
| 2 | B11 | Pin Seedcoy. Type 3 words, screen off, unlock. Type 3 words again, screen off, unlock. | The second time, the words are still there | The start page both times |
| 3 | A15, release | On a phone with `dalvik.vm.heapsize` 384m: mask, Back during the bar, Mask again at once, five times, then let it finish. | A result (never tried) | A result, never *Couldn't finish* |
| 4 | B14 | On the host, in a fresh clone, once the changelog has a version section: `tools/release-tag.sh --first --dry-run --commit <sha>`. | It refuses the store images | "--dry-run: stopping here" |
| 5 | A14 | GitHub: Actions › build › Run workflow on `main`. | Never run | Three green jobs, *Reproducible*, the same SHA-256 as `make build` |
| 6 | A10 | Android: mask the `nfkd-composed` row's words with `pässwörd über ß` from the accent layer, then unmask with `seedcoy.py`. | The row's words, code `GSR7` | The same |
| 7 | B2 | An heir drill with someone who isn't a developer, once on Windows and once on a Mac: a filled-in sheet, a stick, made-up masked words, a password copy with the code. Don't help. | They stop at the terminal | The real words within 30 minutes |
| 8 | B1 | Run `apk-cert` on an APK with two blocks of the same scheme (as the new test builds it). | Reads the second certificate | Refused |
| 9 | B4 | Basic, a phone about 360 dp wide: type a password, tap **Mask**. | Nothing visible happens | The message or the second field is in view |
| 10 | B8 | Touch vibration off: type `act`, then `bonus`. | Four dots, no explanation | A line says the letter was refused and to tap the word |
| 11 | B5 | Mask 24 words and copy them by hand without touching the phone. | *Still there?* after 3 minutes, cleared at 4 | As decided, and explained beforehand |
| 12 | B20 | Unmask with no code, tapping **Unmask** twice as fast as you can. Then **Try another password**, type a few letters, wait 15 s. | The old result may come back | The letters stay |
| 13 | B21 | Android 14+, a non-tool accessibility event logger on: on a masked result, **Hide words**, then **Show words**. | The code is in an event | Neither words nor code |
| 14 | B37 | The oldest iPhone at hand, a Release build: mask, then unmask with the code, three times. Note the time and Xcode's memory peak. | Never tried | All finish, the words match the vector |
| 15 | B38 | iPhone with VoiceOver on and words shown: start a screen recording, swipe through everything. Take a screenshot too. | Never tried | Only the cover is read; the screenshot is blank |
