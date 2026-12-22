<!--
SPDX-License-Identifier: GPL-3.0-or-later
Copyright (C) 2026 zivke
-->

# Seedcoy

Free, open-source, offline app for **Android and iOS** that turns a BIP39 seed phrase into **another valid BIP39
seed phrase** of the same length, using a password. The same password turns it back. Plus a single-file Python
tool to do the same on any computer.

> **iOS isn't released yet.** There's no App Store or TestFlight build: on iOS, for now, you build it yourself on a
> Mac ([iOS](#ios-a-mac-with-xcode-16-and-jdk-17)). Android releases are on this project's GitHub releases page.

- You store the masked phrase instead of the real one. Whoever finds it sees an ordinary seed phrase, and its
  wallet can hold a small decoy amount.
- Argon2id (256 MiB, t = 3) of the password keys a 4-round HMAC-SHA256 Feistel network over the phrase's entropy.
  Documented, versioned format: [FORMAT.md](FORMAT.md) (v2).
- Nothing is stored anywhere: no salt, no file, no account. The words are all there is. A 4-character check code,
  written with the password, catches a mistyped password or word when unmasking.
- BIP39 phrases in English, Czech, French, Italian, Portuguese or Spanish, typed without accents.
- Needs a phone that lets an app use 320 MB of memory (Argon2id takes 256 MiB): most with 3 GB of RAM or more. On
  one that doesn't, Android's Seedcoy says so on its start page and offers neither task.
- **No network permission.** No text fields (the app's own keyboards), no clipboard, no backups; on Android, no
  screenshots or screen recording, other apps' overlays hidden. iOS has no network permission to leave out, so the
  build checks the app itself instead (`tools/check-ios.sh`): it fails if the app links a networking or web
  framework or calls a networking API.
- Before the first mask of a run, the app checks its Argon2id and Feistel against a known answer (the one
  `seedcoy.py` gives), and every masked phrase is unmasked once and compared before it's shown.

> **Beta.** Seedcoy is still in development, and the apps haven't been tried on many phones yet. The format is tested
> against shared vectors in Kotlin and Python (RFC 9106's Argon2id vector included). Before relying on a masked
> phrase, unmask it once with `seedcoy.py` on a computer, and keep another copy of your seed until you have. See the
> [disclaimer](#disclaimer).

## How to use it

1. **Mask a seed phrase**: type your phrase on the app's keypad, as in SeedTag: type a word's first letters and tap
   it among the suggestions, or type it whole (it goes in by itself when no other word starts the same way: `zoo`,
   but not `act`, which also starts `action`: then a line above the keys says to tap it). A letter that starts no word
   is ignored, and its key doesn't buzz; holding ⌫ deletes the letters of the word being typed, never the words already
   in. A word tapped is typed again (**Keep it** leaves it as it was). **Check the words** then shows the whole phrase: compare every word with your written seed, in order,
   and tap **They match** (it needs the words shown) or a word to fix it. The checksum catches most typos, but a
   wrong word that's another BIP39 word gets through about once in 16 times with 12 words (once in 256 with 24), and
   nothing after this step would notice. Unmasking has the same check of the masked words.
2. **The password.** The step starts with what your safety level advises: at Basic (and with no advice) a password of
   your own, at Careful a suggestion, from Paranoid on your own 8 words made with coins or dice. Switching to the
   other is a tap away, always after a question; from Paranoid on, that question says why a suggestion isn't the
   advice. A suggestion is 8 random BIP39 words (88 bits), shown word by word. Write them down twice,
   labelled "Seedcoy v2 password" (they look like a seed phrase, and the label says which version unmasks), tap
   **I've written it down**, and type them again from the paper: the password is hidden from then on (**Show
   again** brings it back and clears what you typed). A password of your own goes the same way, on the same two
   screens. **Different words** and **Type my own instead** ask first. A
   password you type yourself gets a strength meter, is refused with a space at either end or two in a row
   (invisible on paper) unless it's words only: two or more words of the letters a–z are read in lower case with
   single spaces, and the step says so. It gets a warning if it shares words with the seed, and is always asked about before masking:
   Seedcoy can't tell a random password from a chosen one. When unmasking, a password that looks like list words but has
   one off the list gets a hint with its position.
3. Write the masked words down **with no label**: nothing on that paper may say Seedcoy, or that a password exists,
   or the decoy fools nobody. The version (v2) and the **check code** the result shows go on the password's copies
   and the [heir sheet](HEIR-SHEET.md), never with the masked words. **Check what I wrote** compares your copy word
   by word, then the check code as you wrote it on the password's copy.
4. Keep the password somewhere else, never with the masked phrase. **Unmask it once from your written copies** (step 6)
   and compare every word with your real phrase. Only then destroy the copies of the real phrase you don't need.
5. Optional: the decoy (below).
6. To get the real phrase back: **Unmask a phrase**, the masked words, then the password and the check code from
   the password's copy. With the check code, a mistyped password or word is caught before anything is shown. The result says what to check if the wallet looks
   empty (a wallet passphrase, another account or address type, a typo), and **Try another password** keeps the
   masked words.

**Word lists.** BIP39's English, Czech, French, Italian, Portuguese and Spanish lists (**Word list: Change** on the
words' step; English unless you pick another). The masked phrase is in the same list. Accents aren't typed (`é` is
`e`): the suggestions show the words with their accents. Not Chinese, Japanese or Korean phrases, nor Electrum, SLIP-39 or Monero
seeds.

Before anything clears what you typed or what's on screen, Seedcoy asks: Back from the words, the password, a result
or the copy being checked; **✕** (Close Seedcoy, Android); a banner's link to Settings; the Source code and Donate links. The question
says what would be lost, and *Stay* (or Back, or a tap beside it) keeps everything. Behind every question but
*Close Seedcoy?* (which says to write down what's on screen first), the screen is blurred, or covered on Android
8–11, where blur doesn't work: words or a password may be on it. It's drawn in Seedcoy's own window, not as a
dialog, so it gets the same protection as the rest of the screen.

**Every password unmasks every phrase**: a typo gives a different, valid phrase. That's what makes the masked phrase
deniable. The check code, kept with the password and never with the masked words, tells the right password from a
wrong one before anything is shown; without it, check an unmasked phrase by its wallet:
restored in your wallet app, it must show your addresses.

### The decoy wallet

The masked phrase is a real seed phrase. Read its first receiving address on a **spare** hardware wallet or offline
device (restore it there, note the address, then wipe that device). Never use one that holds a phrase you have no other
copy of: restoring or wiping erases it. Send that address a small amount you can afford to lose, from somewhere not
tied to you, **never from your main wallet**: payments are public, and that one would lead whoever finds the decoy to
your real funds. No spare device? Skip this: an empty wallet is fine too. Never keep the masked phrase in a wallet app on an online phone or computer: malware there
harvests seed phrases in bulk, cloud backups copy them, and a harvested masked phrase leaves only the password
between an attacker and your real funds. Whoever finds your masked phrase sees an ordinary wallet with a little in it, and nothing points to
anything else. If the decoy is ever emptied, your masked phrase was found: move your real funds to a new seed.

A phrase in another list than English masks to a phrase in that list, and many wallet apps take only English
phrases: for the decoy, use a wallet that takes yours, or the decoy shows that something's unusual.

The decoy only buys time if the password can't be guessed: someone holding the masked phrase can try passwords
offline, as fast as Argon2id allows.

### What it protects, and what it doesn't

- **The password is everything, and the salt can't help.** A random salt would have to be stored: next to the
  words it would mark them as masked, on the password's copy it would make a remembered password useless. So the
  salt is the same for everyone, and Argon2id slows each guess but protects nothing beyond the password itself: an
  attacker computes it once for a list of the passwords people make up and tries the whole list against every
  Seedcoy phrase they find. A chosen password like `Summer2024!` falls to that, whatever the memory cost; 8 random
  words (88 bits) are on no list. 256 MiB makes such a list dear to compute, and changes nothing
  else. The app rates a typed password weak below 60 bits and always asks before masking with one.
- **The length shows**: 24 words mask to 24 words.
- **One password for several phrases** is fine: the Feistel network is a keyed permutation, so masked phrases don't
  reveal how the real ones relate (unlike XOR with a keystream).
- **A BIP39 passphrase** (the "25th word") is separate; you still need it after unmasking.
- **The phone**: malware with access to the screen or the app's memory sees what you type. Use a phone you trust:
  [Using it safely](#using-it-safely) and [Warnings: other apps on the phone](#warnings-other-apps-on-the-phone).
  iOS doesn't let apps block screenshots officially. Seedcoy draws its screen inside the layer iOS uses for password
  fields, which screenshots and recordings leave blank (what banking apps do; Apple doesn't document it, so on an
  iOS version where it isn't found the screen is drawn as usual). On top of that it covers its screen while it's
  recorded or mirrored and in the app switcher, and tells you to delete a screenshot if you take one. Leaving the app clears everything, on both.
- **What's wiped from memory.** Passwords are kept in one char array that's edited in place and zeroed after use,
  never as text. Entropy, password bytes, the derived key, the Feistel halves and Seedcoy's own Argon2id's 256 MiB
  are zeroed too. Seed words point at the app's built-in word list instead of being copied, and the letters of the
  word being typed are kept in a zeroed char array. Some copies can't be wiped:
  - the password as text while **Show** is on, the suggested password while it's on screen, and a password with
    characters beyond ASCII (accents, €) for a moment while it's normalised (NFKD); an all-ASCII one skips that;
  - the letters of the word being typed, as text, while **Show words** is on (while the words are hidden, as they
    are by default, those letters are dots too);
  - text the UI has already drawn on screen.

  On Android, leaving the app (home, Recents, screen off, a Settings page or a link) and **✕** (Close Seedcoy, top
  right) both clear everything and end the app's process, so the copies above go with it; the next start is a cold
  one, at the start page. On iOS, leaving clears everything, but iOS keeps the process in memory for a while (apps
  can't end themselves), and the copies above stay in it until they're overwritten; only root access, a debugger or
  a forensic memory dump can read them. After 3 minutes without a touch (10 on the masked result, to copy it by hand)
  *Still there?* covers the screen (with a buzz) and counts down a minute to clearing it; *Clear now* doesn't wait. What no app can clear is outside its process, such as the screen's graphics
  memory: restart the phone when you're done (the offline advice below asks for that anyway).

## Using it safely

Seedcoy can't go online: it has no internet permission. Other apps on the phone can, and malware could send out what
you type or see in Seedcoy: the real phrase you mask, the result of an unmask, and the password. From safest down:

1. **A spare phone that's never online**, used only for this: factory-reset it and never connect it to Wi-Fi or
   mobile data. Copy the APK over by USB or SD card and check it first (`seedcoy.py apk-cert`, below). An old
   phone is fine, though Android 12+ hides other apps' overlays and Android 14+ shuts out accessibility services
   ([Warnings](#warnings-other-apps-on-the-phone)). Factory-reset it again before you give it away.
2. **Your everyday phone, offline**, if you don't have a spare one. That carries a risk the following reduces, but
   can't remove:
   - restart it before you start;
   - turn on airplane mode, and check that Wi-Fi and Bluetooth are off too: they can be switched back on in
     airplane mode;
   - when you're done, tap **✕** (Close Seedcoy) and **restart the phone before it goes back online**. Some malware
     doesn't survive a restart, so it loses whatever it caught before it could send it.

   This stops anything that sends data live, such as remote-control malware, and malware that doesn't survive a
   restart. It doesn't stop malware that survives the restart and uploads later: only a phone that's never online
   does.
3. **Always:** a private room with no cameras, and a phone you have no reason to distrust.
4. **No debugging on that phone.** Turn off USB debugging and wireless debugging (*Settings › System › Developer
   options*, the path varies by phone), and tap *Revoke USB debugging authorizations*. A computer the phone was
   ever paired with can silently swap Seedcoy for a look-alike (Seedcoy keeps no data, so you wouldn't notice), read
   everything on the screen as text (the words included: blocking screenshots doesn't stop that), tap for you, or
   turn on an accessibility service. On Android 11 and older it can also mirror the screen, Seedcoy's included.
   Don't enter a real seed on a phone you develop or test apps with.
5. **Check the masked phrase on another computer.** A poisoned build of the app could mask with something only its
   maker can undo, or suggest a password its maker can work out. Unmasking with `seedcoy.py`'s own code on an
   offline computer rules out the first; a password you made yourself with coins or dice
   ([SAFETY-LEVELS.md](SAFETY-LEVELS.md)) rules out the second.

On Android the start page says whether airplane mode is on and whether Wi-Fi or Bluetooth is still on (the phone
lets an app read those settings without any permission; mobile data it can't see, but airplane mode switches it
off). A red banner warns about a phone that isn't offline wherever words or a password are typed or shown, and about
debugging everywhere, at every level.

### How careful to be: four levels

Not everyone needs everything above. [SAFETY-LEVELS.md](SAFETY-LEVELS.md) splits it into four levels, each with a
printable tick-list, and each including everything from the levels below it. They're advice only: Seedcoy masks and
unmasks the same way at every level and blocks nothing, so what protects you is doing what the list says.

| Level | Following it guards against | Assumes |
|---|---|---|
| **1. Basic** (the app's default) | A found masked phrase, a forgotten password, a mistake in what you wrote, a dead phone | Your phone and the Seedcoy app are trustworthy |
| **2. Careful** | Also: snooping apps on your phone, people around you | The app is genuine |
| **3. Paranoid** | Also: a fake or tampered Seedcoy build, a password the app could have rigged | Your computer can be kept offline |
| **4. Maximum** | Also: losing a whole place (fire, flood), Seedcoy disappearing, mistakes noticed only years later | You'll rehearse the recovery |

**In the app**, pick the level under **How careful do you want to be?** in *Before you start* on the start page. It
starts at Basic each time Seedcoy opens, and runs from a red **Off** (no advice) through yellow (Basic) and green to
blue (Maximum). The
level changes only what Seedcoy advises, and how it rates a password of BIP39 words:

- **The checklist** in *Before you start* gives that level's advice (*Learn more* explains each item).
- **The password step** starts with a password of your own at Basic, a suggested one at Careful, and from Paranoid
  on recommends your own password made with coins or dice, and rates a
  password of 8 distinct BIP39 words as made that way, about 11 bits a word, since Seedcoy can't tell how the words
  were chosen. At Basic and Careful such words count as picked by hand, which is far weaker.
- **Next steps**, after masking, lists that level's steps: checking what you wrote, unmasking once and comparing, the
  decoy, `seedcoy.py` on a computer and the [heir sheet](HEIR-SHEET.md). What comes later, the yearly check and the
  recovery drill, is in SAFETY-LEVELS.md only.

No advice turns all of that off. The red warnings about what's wrong right now don't depend on the level. A test
(`SafetyLevelTest`) checks that SAFETY-LEVELS.md's table and the app's levels agree.

## Warnings: other apps on the phone

Seedcoy can only protect you from what happens inside its own window. Other apps on the same phone can still get at
your seed and password:

- **Fake-screen overlays.** An app allowed to *Display over other apps* can draw a copy of Seedcoy's keypad on top of
  it and record what you type. On **Android 12 and later**, Seedcoy hides every such overlay while it's on screen.
  On **Android 8–11 it can't.** There, open *Settings › Apps › Special app access › Display over other apps* (the
  path varies by phone) and turn it off for every app you don't fully trust, or use a phone with Android 12+.
- **Tapjacking.** An overlay can let your taps through while hiding what's underneath. Seedcoy ignores every tap that
  comes through another app's window, on every Android version, cancels a gesture an overlay appears in the middle
  of, and shows a red banner saying so. On **Android 10 and 11**, where overlays can't be hidden, it also ignores
  taps while another app's window covers any part of Seedcoy's, so an overlay can't hide a warning while leaving its
  button clear. Screen dimmers, blue-light filters and chat bubbles trigger it too: turn them off while using
  Seedcoy. If you can't tell which app it is, don't enter your seed.
- **Accessibility services.** A service with accessibility access can read everything on screen, including the words
  and every key you tap, and can tap for you. Neither overlay hiding nor screenshot blocking stops it. On **Android
  14 and later**, Seedcoy hides its screen from every accessibility service that isn't an *accessibility tool*
  (screen readers such as TalkBack keep working), but a malicious app can claim to be one. On **Android 8–13 it can't
  hide anything.** On every version, Seedcoy shows a red banner naming the installed apps that have accessibility
  access (preinstalled system services aren't listed), and it updates while Seedcoy is open. None of them is part of
  Android, whatever its name says, and malware often names itself after TalkBack or Google: open *Settings ›
  Accessibility* and turn off every one before entering your seed.
- **The phone's own screen reader.** TalkBack, Select to Speak or VoiceOver, when on, can read the words aloud and
  hand what it reads to a text-to-speech app, which may be another company's. Where words or a password are typed
  or shown, Seedcoy says so in a neutral notice (**Hide** puts it away until accessibility is turned off or Seedcoy
  closes). Hiding the words doesn't hide them from it: the grid then speaks only positions and the number of letters
  typed, but each key is spoken as it's tapped, and so are the suggestions, which show the words being typed. With
  a screen reader on, anyone who can hear it hears the phrase.
- **Other windows in front.** While another window is in front of Seedcoy (a translucent app or a permission prompt,
  say), Seedcoy covers its own screen until you come back to it. In Recents its card is blank (on Android 13+
  there's no snapshot at all), and no keyboard app can open over it: it has no text fields.
- **Fake Seedcoy apps.** Nothing inside Seedcoy can protect you from a different app that looks like it. Install only
  an APK you built yourself or got from this project's GitHub releases (Seedcoy isn't in any app store), and check
  it on a computer with `python3 -I -S seedcoy.py apk-cert seedcoy.apk`. The file's SHA-256 it prints is the stronger
  check: all 64 characters must be the ones on the release page. The certificate must be the one in
  [Signing a release](#signing-a-release); `apk-cert` only reads it, and Android checks the signature when it installs
  the app (`apksigner verify --print-certs seedcoy.apk` checks both, if you have the Android SDK).

On iOS, apps can't see other apps at all, and none can draw over Seedcoy; what's left there is the screen reader
notice, the cover while the screen is recorded, mirrored or in the app switcher, and the warning after a screenshot.

The safest setup is a spare phone that was factory-reset, has nothing else installed and stays offline.

## Unmasking without the app

`tools/seedcoy.py` is one file of Python 3 (3.9 or newer), free to use for any purpose (0BSD), with the six BIP39 word lists and an
Argon2id built in. On an offline computer:

```bash
python3 -I seedcoy.py unmask     # asks for the masked phrase and the password, without echo
python3 -I seedcoy.py mask       # the other way
python3 -I seedcoy.py selftest   # checks this computer's Argon2id against a known answer
python3 -I -S seedcoy.py apk-cert seedcoy.apk   # is this the genuine Seedcoy app? (standard library only)
```

It uses `cryptography` (≥ 44) or `argon2-cffi` for Argon2id if one is installed system-wide
(`-I` ignores packages installed with `pip install --user`), and otherwise its own, slower one (about four minutes at v2). FORMAT.md describes everything needed to write another
implementation.

## Project layout

```
core/          the format in plain common Kotlin (SHA-256, HMAC, BLAKE2b, Argon2id, BIP39, Feistel):
               the same code on Android and iOS, no dependencies, tests in commonTest
shared/        the app's UI in Compose Multiplatform, for both platforms; Platform.*.kt per platform;
               Texts.kt, every text it shows (English; translations are welcome, see below)
fastlane/      the store listing F-Droid reads
androidApp/    the Android entry point (one hardened activity)
iosApp/        the iOS app: SwiftUI around the shared UI; the Xcode project is generated (XcodeGen)
tools/         seedcoy.py and its tests; check-apk.sh, check-deps.py, check-workflows.py; the release
               scripts release-tag.sh and sign-release.sh (run on the host, RELEASING.md)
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

Release APKs are unsigned; they're signed outside the container, so no signing key is ever where build scripts and
dependencies run ([Signing a release](#signing-a-release)). `make check` runs the tests plus the workflow and shell
checks; `make screenshots` draws every screen at a phone's, a narrow phone's, a 2x font's and a tablet's size, light
and dark, into `build/screenshots` (the same drawing runs in `make test-shared`, which fails if a screen breaks); `make build-test` signs the release build with the debug key, to try R8's output on a phone.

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

`make ios-build` builds the app for the simulator (Apple silicon only: the Kotlin side has no Intel simulator
target) and runs `tools/check-ios.sh` on it, the iOS side of
`check-apk.sh`: Android has a network permission the APK must not ask for, iOS has none, so the check reads the
binary (the Shared framework is linked in statically). It fails if the app links a networking or web framework
(Network, CFNetwork, WebKit, SafariServices...), uses a networking API (URL sessions, sockets, DNS lookups,
Network.framework, web views), holds the name of one as a string (a lookup by name, `dlsym` or `NSClassFromString`,
could reach it without importing it; Skia imports `dlopen` and `dlsym` for fonts and OpenGL, so the names are what
the check looks at), or its Info.plist has a key outside a short allow-list (network exceptions, background modes,
the local network, Bluetooth, camera, photos, location, file sharing and URL schemes are all outside it). Opening a link
in the browser, which Seedcoy does only for Source code and Donate after asking, needs none of that.

### Dependencies

Kotlin 2.4, AGP 9.5, Compose Multiplatform 1.13 (needs compileSdk 37.1). The core has no dependencies at all; the
apps add only Compose, kotlinx-coroutines and androidx.activity. Every download is checked against a pinned
checksum: [Build integrity](#build-integrity).

### Translations

Every text the app shows is in `shared/.../Texts.kt`, one class, so nothing else needs to change for a translation:
a subclass of `Texts` that overrides what it translates (anything it leaves out stays English), added to
`TRANSLATIONS` under its language code; the app picks it by the phone's language. Texts with numbers or choices
in them are functions, so a translation writes whole sentences with its own plurals and word order. `TextsTest`
fails if a sentence is written anywhere else. The BIP39 word lists are BIP39's own, whatever the app's language.

### Vectors

`python3 tools/seedcoy.py vectors` (from the repository root) rewrites `vectors/*.tsv` and
`core/src/commonTest/.../Vectors.kt`; it needs `cryptography` ≥ 44 and checks its Argon2id against RFC 9106 first.
The core's hand-written SHA-256, HMAC, BLAKE2b and Argon2id are checked against reference code on many random inputs
this way (Python's `hashlib`, OpenSSL's Argon2id through `cryptography`, and libargon2 through `argon2-cffi`), not
only against a few published answers.
The tests check that the Kotlin file matches the TSVs, so the two implementations can't drift apart.

## Build integrity

Everything the build downloads is checked against a pinned checksum, so a tampered download fails the build:

- **Gradle:** `make` checks the wrapper jar against `gradle/wrapper/gradle-wrapper.jar.sha256` before every Gradle
  run; the wrapper downloads the Gradle set in `gradle-wrapper.properties` (9.9.1) and checks it against
  `distributionSha256Sum`.
- **Dependencies:** Gradle checks every library and plugin file against `gradle/verification-metadata.xml`, strictly
  (`--dependency-verification=strict` in every `make` target, and `tools/check-deps.py --config` refuses a changed
  verification setting first). After adding or updating a dependency, run `make deps-metadata`: it downloads
  everything again into an empty, temporary Gradle home (so it records every file a fresh machine like CI fetches),
  records the checksums, then cross-checks every one against what Maven Central, Google's Maven repository and the
  Gradle Plugin Portal publish (`tools/check-deps.py`, also `make check-deps`), so a bad download isn't simply
  trusted. Review the XML diff before committing it. Source and javadoc jars, which only the IDE downloads, aren't
  checked: they're never compiled into the app.
- **iOS:** the libraries for iOS are recorded, but the Kotlin/Native compiler for the Mac can only be downloaded and
  recorded on one (`make deps-metadata-ios`). Until it is, iOS builds verify leniently: what's recorded is checked, what isn't is
  allowed, and `make ios-build` says so.
- **Dev container:** the base image is pinned by digest, and the Android command-line tools zip the SDK files the
  build reads (`android.jar`, `core-lambda-stubs.jar`) and the tools `check-apk.sh` uses (the SDK's aapt2 and
  apksigner) are checked against SHA-256s in the Dockerfile; `sdkmanager` checks the SDK packages itself. The aapt2
  the build itself runs is AGP's own, from Google's Maven repository, verified like every dependency.
- **Workflows:** every action is pinned by commit SHA, with read-only permissions, on GitHub's own runners;
  `make check-workflows` (part of `make check`) enforces it. `test.yml` runs the tests when started by hand (Actions ›
  test › **Run workflow**, on any branch) and weekly on `main`, so a pinned download that stops matching shows up
  before a release needs it; not on every push, which made too many runs (a release runs the same tests in
  `build.yml`). It also runs `seedcoy.py`'s tests on the newest Python. `ios.yml` does the iOS side on macOS (the
  simulator tests, the app's build and `check-ios.sh`), started by hand or weekly in the same way; it's a workflow of its own because GitHub's macOS runners are sometimes short, and a job no runner
  picked up shouldn't make the Android result look red. Re-run it from the Actions tab.
- **Independent build:** the release build is reproducible, and `build.yml` checks it on every tag: two runner
  images (Ubuntu 24.04 and 26.04) build the APK, and the run fails unless they're byte-identical. Two clones of the same commit build byte-identical
  unsigned APKs in the dev container's image (its JDK, Android SDK and AGP's aapt2 are part of what makes the
  bytes; `.gitattributes` keeps line endings LF). `.github/workflows/build.yml` runs `make test`, then `make build` in a fresh container (the
  rebuild's recipe), for every pushed `v*` tag, or when started by hand, in an image built from the same Dockerfile, and shows the APK's SHA-256
  in the run's summary. The APK records the commit it was built from (`META-INF/version-control-info.textproto`), so
  build from a real clone, not a worktree or an archive. If two hashes differ, unzip both APKs and `diff -r` them
  before signing anything. The second build runs on purpose elsewhere: another checkout path, time zone, umask
  and CPU count.
- **Comparing with a release:** build the release's tag in the dev container (`make build`), then
  `python3 -I -S tools/compare-apk.py seedcoy.apk seedcoy-unsigned.apk`. Signing adds the signature block and pads
  stored entries for alignment; the script compares what the app is made of, entry by entry (names, order,
  compression and the stored bytes), refuses a file laid out in any other way, and has `apksigner` check the
  signature. It says IDENTICAL only if all of that holds. Whose signature it is, `seedcoy.py apk-cert` says.

Not pinned: Claude Code's installer in `post-create.sh` and Ubuntu's packages (signed by Ubuntu's apt keys). Neither
is part of the app, and the release key isn't in the container.

## Signing a release

The release key is kept out of the dev container, so nothing that runs there (build scripts, dependencies, an AI
agent) can read it and sign a fake update. Releases are tagged and signed in a **separate clone on the host**, one
the container never sees: the container can write to everything in the mounted project folder, `.git/` included,
and git on the host runs hooks and some settings from there. Never run git in the mounted folder from a host
terminal, and never tag or sign there. **The steps, with every command, are in [RELEASING.md](RELEASING.md).** What
the scripts check, and why:

- **`tools/release-tag.sh`** (release clone) reviews everything since the last release tag signed with your key, then
  makes an SSH-signed tag `vX.Y.Z` and pushes it. It runs only from a checkout of the last signed release (so the
  copy that runs is one you reviewed; `--first` for the very first release), refuses in a container, with the
  signing key loaded in an SSH agent (VS Code forwards it into the container), with an allowed-signers file that
  lists any other key, and for a commit that isn't on `origin/main`, isn't a newer version, has no changelog section
  or contains a submodule or a git filter. It fetches only `main`, never tags, and shows commits and diffs with
  control, bidirectional and invisible characters marked, so they can't hide code. A changed Gradle wrapper jar or
  distribution needs the checksum from gradle.org pasted in.
- **The CI run of the tag** builds the unsigned APK and shows its SHA-256. The run page's header (commit, event) is
  the only link between your tag and the APK: check it.
- **`tools/sign-release.sh`** (release clone) refuses to sign unless the release certificate is pinned
  (`tools/release-cert.sha256`), the APK has the SHA-256 given with `--expect`, the clone is clean and at the tag
  `v<versionName>`, the tag is signed with your key and unchanged on GitHub, the APK says it was built from that
  commit, and `check-apk.sh` passes. Then it signs (v2 and v3, one signer) and deletes the result unless it carries
  the pinned certificate.

What each step protects against:

- **Signing outside protects the key, not the build.** A compromised container could tamper with its APK, so the APK
  you sign is CI's, and `--expect` makes sure it's the exact file that run built.
- **The build proves nothing about the source.** The container can push to GitHub as you, so the review in the
  release clone is the only defence for the source itself.
- **The signed tag** says which commit you reviewed. The container can't make one: a `v*` tag it pushed would be
  built by CI, but `release-tag.sh` ignores it and `sign-release.sh` refuses it.

**The release certificate** isn't pinned yet: there has been no signed release. When it is, its SHA-256 goes here, in
`tools/release-cert.sha256` and in `seedcoy.py` (`RELEASE_CERT_SHA256`, which `apk-cert` compares with; the tests
check that they agree). Each release publishes `seedcoy.apk.sha256` and the certificate digest with the APK.

**The tag-signing key's fingerprint** goes here too, at the first release, and in every release's notes. With it, a
tag (and the `seedcoy.py` in it: `git show vX.Y.Z:tools/seedcoy.py`) can be checked years later: put the public key
in an allowed-signers file, `git config gpg.ssh.allowedSignersFile` at it, then `git verify-tag vX.Y.Z`. Releases
will be immutable on GitHub (a setting to turn on before the first one: RELEASING.md), so that a release's
`seedcoy.py` can't be swapped after it's published.

## Disclaimer

Seedcoy comes **without any warranty**, and its developer is not responsible for any loss or damage from using it,
including a lost seed or lost funds. You use it at your own risk (see also the [license](#license)).

Seedcoy is **beta** software, still in development. Test it before relying on it: mask, write the words down, unmask
them (in the app and with `seedcoy.py`), and always keep another copy of your seed phrase until you have.

**Make sure yourself that there's no malware on the phone before you enter a seed.** Seedcoy defends against some
attacks by other apps (see the [warnings](#warnings-other-apps-on-the-phone)), but it can't cover every possible one:
if the phone is compromised, so may be your seed. The app says so on its start page and its About page.

## Support

Seedcoy is free and has no ads. If you've found it useful, you can support its development with a
[donation](https://github.com/zivke/.github/blob/main/DONATE.md). The About page (*How it works*) has the same link;
it and **Source code** are the app's only links, and open in the browser only when tapped (and confirmed).

## License

GPL-3.0-or-later, except `FORMAT.md`, `tools/seedcoy.py` and the vector files, which are 0BSD, so anyone can
implement the format or recover a phrase, under any license. The BIP39 word lists are MIT (BIP-0039's authors).
