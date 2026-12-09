# First expert board review of Seedcoy

- **Date:** 2026-12-09
- **Reviewed:** branch `main` at `ea4f2ff` (format v2 and everything after it, from `2322231`). This is the first
  board with a report. Two earlier single-reviewer passes left no report or IDs; their items were worked on before
  this review.
- **Board:** seven seats, each a separate agent working from one shared brief: AR (architecture, testing,
  governance), RT (red team), SC (supply chain and release), HF (human factors), CR (cryptography and format
  longevity), AN (Android platform security), IO (iOS platform security). The coordinator merged the reports and
  checked every finding rated Medium or High against the code.
- **Focus:** format v2 (256 MiB, six lists, the check code, word passwords), the memory check, the check code in
  **Check what I wrote**, the other-list hint, the Done crash fix and the one-second pause after a filled-in word.
- **Run:** `make test` and `make check` (passing at HEAD). The seats' own scripts ran in their scratch folders:
  - CR wrote the format from FORMAT.md alone and checked it against every vector. It also ran the built-in Python
    Argon2id at 256 MiB for the first time: it matched, in 226 s, using 302 MB.
  - RT timed a v2 guess, ported the strength meter, fed hostile input to `seedcoy.py` and simulated Python 3.9.
  - HF and AR simulated the pause and the list hint on the real lists.
  - AN disassembled Compose 1.13's accessibility delegate.
  - IO compared the NFKD of all 195 typeable characters between Python and Java.
- **Not testable here:** real phones (heap limits, TalkBack, overlays, Argon2id's speed), iOS (nothing has been
  built or run), the tag-only CI jobs, and the signing flow. Claims about these are marked R.
- **Not accessed:** credentials, keystores, `~/.ssh`, `~/.gradle` credentials, `~/.claude`, the network.

## Verdict

**Nothing is Critical.** Every seat answers the trust question with **yes, under conditions**, for Android and
`seedcoy.py`. Nobody would trust iOS yet, because it has never been built. The format itself is sound:
- an independent implementation written from FORMAT.md alone reproduced every vector;
- the Kotlin and Python implementations read word passwords and check codes identically;
- Argon2id behaves the same at 64 and 256 MiB.

The conditions come from the flows and texts around the format, not from the cryptography. Three things stand in the
way of a release:

1. **A1: at Basic, the default level, the user's own password copy is never checked.** Yet the app's next steps say
   to destroy the real seed's copies. A miscopied password then loses the funds.
2. **A2 and A3: the heir's texts are wrong or incomplete.**
   - They say capitals count only in a password with a digit or a symbol, which is wrong for a one-word or CamelCase
     password.
   - They leave out the check code and the word list.
   - They say `seedcoy.py` takes "a minute"; it's about 4 minutes.
3. **Nothing in the release path has run yet:**
   - the release CI jobs (A14);
   - 256 MiB on a real phone;
   - the phone's own accent normalisation (NFKD), which nothing on the device checks (A10).

## Where the seats disagree

| Topic | Positions | Decision |
|---|---|---|
| The capitals rule in the recovery texts | HF: High. AR: Low, inside its heir-sheet finding. | **High (A2).** It is the heir's only document, and it steers them away from the one thing that decides whether the key is right. The fix is text only. |
| Check code doesn't match: no next step | HF: Medium. RT: Low. | **Medium (A4).** A stuck heir is who "recovery services" target. |
| A configuration change skips the wipe | AN: Low. | **Raised to Medium (A11).** It breaks CLAUDE.md's rule that secrets are zeroed. The fix is one line. |
| Which password to trust | RT trusts only the suggested or dice password. | Owner's decision **O9**: Basic starts with your own password. A1 and A7 make that path safer without changing O9. |
| The one-second pause | HF: it silently drops the next word's first letters after a word filled in on its own last letter. | The pause is **O8**. Its side effect is finding A6; choosing the fix is the owner's call. |
| The green bar spells the word while words are hidden | RT: a leak to the room and to cameras. | The owner asked for the word to be shown. Part of **A21**; the owner's call. |
| iOS | All seats: not for a real phrase until it has been built and the iPhone tests pass. | Agreed: iOS stays unreleased (A30). |

## Earlier items

First board with IDs. Nothing to track.

## Findings

### High

| ID | Finding | Evidence | Basis | Seats |
|---|---|---|---|---|
| A1 | **At Basic, the default, the user's own password copy is never checked before the real seed is destroyed.** The own-password flow types the password twice, from memory. Only then does the question say "Write it down twice before you go on". **Check what I wrote** checks the masked words and the code, never the password. At Basic, *Next steps* has no "Unmask it once", and the destroy advice says "Destroy every copy of the real seed phrase you no longer need" without "only after you've unmasked". SAFETY-LEVELS.md does say to keep one until you've unmasked, so the app and the document disagree. Scenario: a capital, `l` for `1` or a symbol is miscopied, the real seed is destroyed as advised, and the funds are gone. A suggested password doesn't have this problem, because it is typed again from the paper. **Fix:** (1) "only after you've unmasked" at every level, and *Unmask it once* at Basic too. (2) The own password gets the suggested password's flow: write it down first, then type the second field from the copy. | Texts.kt:270-272, 620-622; SafetyLevel.kt:38, 67; SafetyAdvice.kt `nextSteps`; App.kt `OwnPassword` | V | HF |
| A2 | **The recovery texts get the capitals rule wrong.** HEIR-SHEET §6 and *A typo in the password* say capitals count only "in a password with digits or symbols". The unmask intro says that "in a password of words only" capitals don't count. In fact, capitals and spacing are ignored only for two or more words of a–z separated by spaces. `Bitcoin`, `CorrectHorseBatteryStaple`, `Jean-Pierre` and `café crème` all keep every character (checked with `seedcoy.py`). Scenario: an heir types a one-word or CamelCase password in lower case, as the texts allow, gets a valid but wrong phrase, then reads that capitals don't matter for it and never tries them. **Fix (text only):** "Type it exactly as written, capitals included. Only a password of two or more separate words, letters a–z with spaces between them, ignores capitals and extra spaces; the note below says when." Change the sheet and the typo advice the same way. | HEIR-SHEET.md:89; Texts.kt:81-82, 124-126; FORMAT.md §2 | V | HF, AR |

### Medium

| ID | Finding | Evidence | Basis | Seats |
|---|---|---|---|---|
| A3 | **The heir sheet's recovery steps predate v2.** Section 1 says a wrong password gives other words "with no error message; the only test is the wallet", which isn't true when the check code is used. Section 5 never mentions the check-code prompt (`seedcoy.py` asks for it before the password), choosing the word list in the app, or typing without accents. "It can take a minute", but the built-in Argon2id takes about 4 minutes and 300 MB (CR measured 226 s and 302 MB), so an heir may kill it as hung. **Fix:** rewrite §1 and §5 as the seats propose. Shares a fix with A2, A12 and A22: one pass over HEIR-SHEET.md. | HEIR-SHEET.md:18-22, 66-76; seedcoy.py:2082-2084 | V | HF, AR |
| A4 | **A check code that doesn't match leads nowhere.** In the app and in `seedcoy.py`, the message says to compare the password, the words and the code with the copies. If all three match the paper, as with a code miscopied or misread (S/5, Z/2, B/8), nothing says the code can be left out. An heir concludes the password is wrong. `seedcoy.py` also doesn't try the code against each list when several lists fit. **Fix:** add "If all three match your copies, the code itself may be wrong: unmask without it and check the wallet." Try the code under each list that fits. | Texts.kt:97-98; seedcoy.py:2096-2099, 2034-2038 | V | HF, RT |
| A5 | **A matching check code hides the *If the wallet looks empty* advice.** That branch shows only "This is the phrase that was masked". An heir whose wallet has a 25th word or uses another account sees an empty wallet and no hint why. The `if (resultCode == null)` at App.kt:774 is always true. **Fix:** show the wallet-passphrase and account advice in both branches, and drop only *A typo in the password* when the code matched. | App.kt:751-786 | V | HF, AR |
| A6 | **The pause drops the next word's first letters after a word filled in on its own last letter.** 496 of the 2,048 English words, such as `able`, `acid` and `army`, are filled in on their last letter. A fluent typist's next letters, about 0.2–0.3 s later, are then ignored without any sign. In 205 of 2,048 cases, a different word then fills in from the remaining letters. The flash, the checksum and *Check the words* catch most of these, but not all. **Fix, within O8 (the owner's choice):** a reject buzz and a pulse of the bar for each ignored letter. Or no pause, or a short one, when the word was filled in on its last letter, since there is no rest of the word to absorb. Or ignore only letters that continue the filled-in word. | AppState.kt `PhraseInput.type`; Inputs.kt `PhraseKeyboard` | V (simulated on the list); typing speed R | HF |
| A7 | **The meter calls famous sentences "Strong", on the path Basic starts with (O9).** The estimate is 2 bits a character, capped at twice the number of distinct characters. "the quick brown fox jumps over the lazy dog" scores 86 and "we hold these truths to be self evident…" 80, against a threshold of 77 (recomputed). Quote and lyric lists hold about 10^9 lines. Because the salt is fixed (O2), one table of about $10^3 serves against every Seedcoy phrase (R). **Fix:** never show "Strong" for a typed password that wasn't generated or made with dice. Rate a word password by its words, at most 6–8 bits for a chosen word. Add "quotes, lyrics and sayings are tried first" to the text. | Passphrase.kt `chosenBits`; AppState.kt:403-418, 546-548 | V (meter), R (cost) | RT |
| A8 | **The decoy advice puts the masked words in an online wallet app.** "Restore the masked phrase once in a wallet app (on another device)" puts the masked words on an online device, within reach of infostealers, bulk harvesting of seed phrases and cloud backups. Harvested phrases with little in them can then be run against the shared table (A7). **Fix:** read the decoy's first receiving address on a hardware wallet or the offline device, fund that address from elsewhere, and never keep the masked phrase in an online wallet. A larger option: Seedcoy shows the masked phrase's first address itself. | Texts.kt:143-146, 398-399; README.md decoy section | V (text), R (threat) | RT |
| A9 | **`seedcoy.py` crashes on Python 3.9 and older.** `zip(..., strict=True)` raises TypeError after the words and password have been typed and Argon2id has run. A Mac's `python3`, from the Command Line Tools, is 3.9.6; Debian 11 and Ubuntu 20.04 ship 3.9 or 3.8. CI tests only the newest Python. The heir sheet says "Python 3". **Fix:** a length check and a plain `zip`; a version check with a plain message; CI also on the oldest supported Python; state the minimum version in the sheet and the README. | seedcoy.py:1475; .github/workflows/test.yml | V | RT |
| A10 | **The phone's own NFKD is the one part of the key nothing on the device checks.** The self-test passes ASCII bytes straight to Argon2id, skipping `nfkdUtf8` and `keyForm`. The round trip uses one key both ways. So a phone whose NFKD differed would mask and unmask on that phone fine, and fail only years later in `seedcoy.py` or on another phone. Unlikely, since the 195 typeable characters' decompositions are frozen and Python and Java agree on them, but the impact is total. iOS has never run it. **Fix:** add an NFKD known-answer test to the self-test: one string of every non-ASCII typeable character, hashed and compared with a constant that `seedcoy.py vectors` also writes. Better, put the self-test's password through the real path. | Seedcoy.kt:69-84; Platform.ios.kt:19-23; Platform.android.kt | V (code), R (platforms) | CR, IO |
| A11 | **A configuration change the manifest doesn't list skips the wipe and drops the secrets unzeroed.** `onStop` wipes only `if (!isChangingConfigurations)`. The controller is a plain field, so the recreated activity starts a new one and the old char and byte arrays are never zeroed. Possible triggers: a SIM change (mcc/mnc), DeX or an external display (touchscreen, colorMode), bold text (fontWeightAdjustment). Breaks CLAUDE.md's "zeroed". **Fix:** wipe on stop unconditionally, since nothing is retained, or wipe in `onDestroy` when changing configurations. | MainActivity.kt:39, 144-147; AndroidManifest.xml:45 | V (code), R (triggers) | AN (raised from Low) |
| A12 | **A `seedcoy.py` downloaded years later can't be tied to the sheet.** The sheet records the script's SHA-256 but not its version. Releases, and their notes, can be changed with the owner's GitHub credentials, and the key that signs the tags isn't published outside GitHub. **Fix:** a "Version: v____" row on the sheet; GitHub's immutable releases; the tag key's fingerprint in README and the release notes; optionally a signed `seedcoy.py`. | HEIR-SHEET.md:45; RELEASING.md §7 | V (docs), R (GitHub) | SC |
| A13 | **The reproducibility check proves the build is deterministic, not that others can reproduce it.** `ANDROID_JAR_SHA256` is empty, and the platform jar shapes the APK (manifest attributes, R8's library). The two CI jobs share one Dockerfile on one day. Nothing tells a third party how to compare their unsigned build with the signed release. **Fix:** pin the android.jar hash (`d827b430…2c85`, r1, read in this container; confirm from a second machine); vary the rebuild on purpose (path, timezone, CPU count, umask); add a standard-library script that compares an APK without its signing block; pin apt to a snapshot. | .devcontainer/Dockerfile:45, 72; .github/workflows/build.yml; README build integrity | V | SC |
| A14 | **The release CI has never run, and signing isn't tied to the reproducibility check.** `build`, `rebuild` and `reproducible` run only on tags or by hand, and have never run. `rebuild` uses `ubuntu-22.04`, the oldest image GitHub still offers (R). RELEASING §4 and `sign-release.sh --expect` check only the build job's hash. A red `reproducible` beside a green `build` gives exactly what the steps ask for. **Fix:** run *build* by hand on `main` now. In RELEASING §2 and §4, require all three jobs green with "Reproducible" in the summary. Move off 22.04, and schedule a monthly run. Run the same recipe in `build` and `rebuild` (SC-3). | build.yml:14-17, 37-39, 68, 81-83; RELEASING.md §2, §4 | V (files), R (runners) | SC |

### Low

| ID | Finding | Fix | Basis | Seats |
|---|---|---|---|---|
| A15 | Back while working, then Mask or Unmask again at once, overlaps two 256 MiB Argon2id runs, because the old one stops only at its next segment. Then: OutOfMemoryError on 384–512 MB phones, a silent kill on iPhones. The error then says "close other apps", which can't raise a per-app limit. | In `run()`, join the previous job before `Engine.run`; check cancellation more often. Change the OOM text to "close Seedcoy and try again; if it fails again, another phone or `seedcoy.py`". Optionally probe the 256 MiB allocation when the task opens. | V (code), R (phones) | AR, AN, IO (found independently by three seats) |
| A16 | The other-list hint names the first list that fits, so for Spanish, Portuguese and Italian phrases it often names the wrong one (805 of 1,522 Spanish words at 4 letters). Its sentence is awkward, it mixes the lists' own names with English names in errors, it has no live region, and "above" may be scrolled away. | Name every list that fits, or none until only one does. Reword it; one naming scheme; `liveRegion`. One test per list. | V | AR, HF |
| A17 | Backspace during the pause after retyping a middle word deletes the **last** word, not the one just filled in. | In `backspace()`, if `autoAccepted < words.lastIndex`, select that position instead. Add a test. | V | AR |
| A18 | **Check what I wrote:** a code typed as `4G-J8` shows "differs" with a reject buzz before it's finished. The next steps ask for the code before telling the user to write it on the copies. "Correct it on the password's copies" may send a user to "fix" a correct paper. | Judge the code only after 4 code characters; swap the two next steps; clearer texts. | V | AR, HF |
| A19 | Important behaviour has no test: the Done-crash class across every transition that shrinks state; a code mismatch through `AppState`; the pause ending by itself; the memory check's screen; the list hint for each list; A15, A17 and A18. | The seats' table-driven semantics test, plus targeted tests. | V | AR |
| A20 | Android 14+: Compose sends accessibility events marked not sensitive unless the node has `isSensitiveData`, so words shown with **Show words** reach non-tool accessibility services. Meanwhile the banner says Seedcoy hides its screen from them. | Set `isSensitiveData = true` on every node that can hold a word, letters or the password; until then, drop the sentence. A test that walks the semantics tree. | V (Compose bytecode), R (platform) | AN |
| A21 | "Hidden" still shows or speaks words: the green bar and the suggestions show them, and TalkBack reads each key and suggestion. README says a screen reader hears only positions and lengths. | Correct README and the notice. Owner's call: while hidden, show "✓ word 5" without the word. | V | RT |
| A22 | HEIR-SHEET §1 says "an app for Android and iOS", but iOS isn't released, which invites App Store squatters. Only §5 says Seedcoy isn't in any store. | Say so in §1, and send iPhone heirs to a computer. | V | RT |
| A23 | The heir compares `seedcoy.py`'s SHA-256 by eye, and a prefix and suffix match can be ground cheaply. | Give a command that compares all 64 characters (`sha256sum -c`), or say to compare every group of 4. | R | RT |
| A24 | `seedcoy.py mask` accepts stray spaces in a password that isn't a word password, and gives no strength warning, while the app refuses the first. It compares the two entries as raw strings. | The app's stray-space rule and word-password note in `mask`; a short strength warning. | V | CR, RT, AR |
| A25 | FORMAT.md, for a reimplementer:<br>- §2's prose ("any other space character", "a symbol") contradicts its own definition, which applies after NFKD (NBSP and U+3000 become spaces, ligatures become letters);<br>- §7 gives no hashes or exact file form for the lists, and only one list overlap;<br>- the `nfkd-decomposed` vector isn't decomposed;<br>- `seedcoy.py` doesn't check its lists at start-up. | Reword §2; a table of the six SHA-256s and their form, and every overlap; a truly decomposed row, plus NBSP and `ﬁ` rows; a hash check per list at start-up. | V | CR, RT |
| A26 | The unsupported-phone notice speaks of "Android lets Seedcoy use 256 MB", which puzzles someone with 6 GB of RAM. It points to How it works, which says only where `seedcoy.py` is. On iOS it would wrongly say "Android". | Reword it with a way forward (another phone with 3 GB or more, or `seedcoy.py` offline: HEIR-SHEET §5); platform-neutral wording. | V | HF, IO |
| A27 | Leaving the app wipes it but keeps the process. The phrase's word order survives as references in lists the app can't zero, and in description strings. | End the process on stop after secrets were held, as ✕ does, or say so in README. | V (code), R (ART) | AN |
| A28 | `check-apk.sh` doesn't refuse `<profileable android:shell="true">` and doesn't require `largeHeap`. | Two checks. | V | SC, AN |
| A29 | `build` runs `make test build` warm; `rebuild` runs `make build` cold, so a spurious mismatch is possible. | The same commands in both. | V | SC |
| A30 | **iOS before any release:**<br>- dependency verification is lenient in CI;<br>- `check-ios.sh` checks Info.plist against a denylist, scans only the main binary and runs only on the simulator Debug build;<br>- VoiceOver can read the words under the privacy cover;<br>- only VoiceOver is detected;<br>- the NFKD test hasn't run on iOS;<br>- Debug-only builds make Argon2id slow;<br>- there's no memory check (about a 2x margin on a 2 GB iPhone, R). | `make deps-metadata-ios`; an allow-list check on the Release archive; `accessibilityHidden` under the cover; the iPhone section of MANUAL-TESTS on the oldest device. | V (files), R (runtime) | IO, SC |

### Info

- The check code's reader in the app and in `seedcoy.py` differ only on ligatures such as `ﬀ12`, which can only
  refuse a code (CR). `problemBadCode` says "no I, L, O or U", though O, I and L are read as 0, 1 and 1 (HF).
- FORMAT.md doesn't name a Unicode version for NFKD, doesn't warn about smart quotes and dashes, and doesn't state
  the code's false-match rate of 2^-20 (CR).
- ContentView.swift has its own English texts, outside `Texts.kt`, and a non-interactive `UITextField` used as a
  screenshot shield. CLAUDE.md should name both exceptions (AR).
- "The BIP39 wordlist" is still singular in README and `seedcoy.py`'s header. There's an orphaned KDoc in
  AppState.kt:143, and a dead condition at App.kt:774 (AR).
- The release flow (SC):
  - `build.yml`'s "tag-only" jobs also run by hand;
  - the baseline profiles ship, inert;
  - README credits the SDK's aapt2 where AGP's is used;
  - F-Droid's `Binaries:` name differs from the published file name;
  - the untracked `.claude/` triggers the "Uncommitted changes" banner on every container build.
- Checked and found sound:
  - AN found no secret in crash residue: exception messages name positions only, and `SecretChars` hides its
    content.
  - Wiping, FLAG_SECURE, Recents and multi-window behave as intended.
  - AR found the auto-fill pause can't get stuck.
  - AR found no other lambda that a wipe can overrun.
  - RT found the check code isn't a usable oracle beyond what the wallet's addresses already give.
- No funds are at risk from a jetsam kill on iOS: nothing is written or shown before the round trip agrees (IO).

## Recommended order

1. **The heir's texts and the Basic path (A1, A2, A3, A4, A5, A22, A12's version row).** Mostly text, plus one flow
   change for the own password.
2. **`seedcoy.py` (A9, A4's list retry, A24, the A25 start-up hash check).** It is the heir's main path.
3. **A11 and A15.** Two small code fixes in the lifecycle and the work's start.
4. **A10.** An NFKD known answer in the self-test, before anyone masks with accents on a phone.
5. **A7 and A8.** The meter and the decoy advice.
6. **A6.** The owner's choice of fix for the pause.
7. **Release path (A14, A13, A29, A28).** A dry run of *build* now, then the pins.
8. **The Lows**, as convenient. **A30** before any iOS release.

## Manual / device tests

| # | Serves | Steps | Expected now | Expected after the fix |
|---|---|---|---|---|
| 1 | Release; A15 | On a phone whose `adb shell getprop dalvik.vm.heapsize` is 384m, and one with 512m: mask the `zero-12` row's phrase (password `seedcoy selftest`), then unmask it with the code `4GJ8`. Three times in a row. | All finish (never tried) | — |
| 2 | A10 | On Android, and on iOS once built: mask the `nfkd-composed` row's 15 words with `pässwörd über ß` typed on the accent layer. | Masked words `force river hub shop craft inquiry isolate icon absorb adjust utility charge shift tennis gravity`, code `GSR7` | The same, and the self-test checks NFKD itself |
| 3 | A9 | On a Mac with only the Command Line Tools: `python3 --version`, then `python3 -I seedcoy.py selftest`. | 3.9.6, then a TypeError traceback | "known answer OK", or a clear minimum-version message |
| 4 | A14 | In GitHub Actions, run *build* by hand on `main`. | Never run | All three jobs green, "Reproducible", and the artifact's SHA-256 equals `make build` here |
| 5 | A6 | Words hidden: type `able` and go straight on to the next word quickly, from paper; repeat with `army` and `baby`. | The next word's first letters may be lost without a sign | A buzz and pulse, or no loss |
| 6 | A15 | Unmask; during the bar, tap ←, then Unmask again within a second (a 512m phone). | Possibly "Couldn't finish (OutOfMemoryError)" | It finishes |
| 7 | A11 | With words typed: `adb shell settings put secure font_weight_adjustment 300` while Seedcoy is in front. Then reset it with `adb shell settings delete secure font_weight_adjustment`. | The app restarts at the start page, and the old secrets aren't zeroed (not visible) | The same screen, with the wipe done |
| 8 | A20 | Android 14+: a non-tool accessibility event logger on, TalkBack off; **Show words** on a result. | The logger records the words | No word in any event |
| 9 | A2, A4 | Mask with `CorrectHorseBatteryStaple` and keep the code. Unmask with it typed in lower case, then with a miscopied code and the right password. | *Doesn't match* both times; nothing suggests capitals or leaving the code out | The texts point to capitals, then to unmasking without the code |
| 10 | A3 | An heir drill: someone new gets a filled-in sheet, French masked words and a password copy with the code, on a computer with Python from python.org. | — | They pick the list, type the code, wait the ~4 minutes, and get the phrase |
