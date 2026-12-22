# Testing on a phone

MANUAL-TESTS.md lists what the automated tests can't check: the real window, the phone's settings, other apps, the
hardware. `make test` covers the format, the state logic, every question and every screen's layout (`ScreensTest`, off
screen); the tests below are the rest. Run the tests below on a release candidate (`make build-test`, RELEASING.md
step 2): every test before a first release, then the parts touched since the last release. Items marked **changed**
are new since the last test APK that was tried on a phone.

Use only test phrases and passwords: the known ones in `vectors/seedcoy-v2-vectors.tsv`, or a phrase made for
testing. Never a real seed.

**Phones:** at least one Android 12 or later; if you have them, one Android 8–11 (overlays and touches are handled
differently there), a small one (360 dp wide or less), a tablet or a foldable, and an iPhone once iOS builds.

## Format v2 (changed)

- [ ] Mask a phrase from `seedcoy-v2-vectors.tsv` with its password: the masked words **and the check code** match
      the vector's.
- [ ] Unmask the masked words with the check code (try the code in lower case, with a space or a dash): *The check
      code matches*.
- [ ] Unmask with one character of the password wrong, then with one masked word swapped for another valid phrase's,
      then with a wrong code: each time *The check code doesn't match*, nothing shown, the password still there
      (and the message visible without scrolling, also on a small phone).
- [ ] Unmask with no check code: the result, with the *Check the phrase in the wallet* advice.
- [ ] Type a phrase quickly from the paper, every word in full (*changed*): no word goes in from its first letters
      alone; a whole word goes in by itself only if no other word starts the same way (`zoo`), otherwise tap the
      word's suggestion (`act`, `action`), and the line right above the keys says so (*Already a word*). A letter that
      starts no word isn't typed, and that letter's key doesn't buzz as the other keys do. Holding ⌫ deletes the
      letters of the word being typed and stops there; the words already in stay. The word being typed stays in view.
- [ ] Tap an entered word (*changed*): *Typing word 4 again* above the keys. ⌫ with no letters typed does nothing;
      **Keep the word**, or another tap on the word, leaves the word as before.
- [ ] Back while masking, then **Mask** again at once, a few times (*changed*), best on a phone with little memory:
      no *Couldn't finish*; the second run's progress starts only once the first has stopped.
- [ ] Your own password (*changed*): two screens, as for a suggestion. Type the password, write the password down,
      **I've written the password down**; then type the password from the paper, with the first entry no longer on
      screen. A mismatch says so at the top, in view above the keys; **Show again** goes back with the password kept.
      *Use your own password?* comes after the two screens.
- [ ] Leaving the app ends it (*changed*): with words typed, press Home, then open Seedcoy again: a cold start at
      the start page, and Seedcoy isn't in Recents. The same after the screen goes off, after a banner's Settings
      link (after its question) and after About's links. Rotating a tablet or folding a phone doesn't end it.
- [ ] A configuration change the app handles itself (*changed*): with words typed, `adb shell settings put secure
      font_weight_adjustment 300` (bold text) while Seedcoy is in front: the words stay, the text turns bold. Reset
      with `adb shell settings delete secure font_weight_adjustment`.
- [ ] **Done: clear everything** on a result, after masking and after unmasking, with TalkBack off and on (*changed*):
      back to the start page, the app still open. **Done** used to crash, which looked like closing.
- [ ] A password of words with capitals and double spaces (*changed*): the note *Read in lower case, one space apart*
      shows; the second field typed in lower case matches. Unmask with the password typed in lower case, single
      spaces: the same phrase, and the check code matches. With a digit added, the note goes and stray spaces are
      refused again.
- [ ] *Next steps* after masking include *Add the check code to the password's copies* (*changed*). **Check what I
      wrote**: the words, then the code from the password's copy; a wrong code says so (reject buzz), the right one
      in lower case too (confirm buzz). Back with a code typed asks first.
- [ ] The time it takes: Argon2id is 256 MiB, four times the beta builds'. The first mask of a run also runs the
      self-test (64 MiB). Note the time on the slowest phone you have; the spinner and the bar keep moving.
- [ ] **An old or low-memory phone** (2–3 GB, Android 8 if you have one): masking and unmasking finish, more than once
      in a row, with other apps open. If the work fails, *Couldn't finish* says to open Seedcoy again and retry, then
      to use another phone or `seedcoy.py`. Memory is the part most likely to fail: tell the maintainer the phone and
      the Android version.
- [ ] **A phone that lets an app use less than 320 MB** (*changed*; `adb shell getprop dalvik.vm.heapsize` says 256m
      or less, often an Android Go phone): the start page says *This phone isn't supported*, with the number, and
      offers no Mask or Unmask. On a phone that says 384m or more, Mask and Unmask are both there.
- [ ] **Word lists**: **Word list: Change** → French (or Spanish): type a vector's words without accents, tapping each
      word's suggestion; the words show with their accents; mask: the vector's masked words and code. The French
      result's words fit their boxes; an Italian 9-letter word too, at 2× font size.
- [ ] Changing the list with words typed asks first (*Change the word list?*) and clears the words; with no words
      typed, the list just changes. The unmasked phrase is in the same list.
- [ ] TalkBack reads an accented word sensibly, and the check code a character at a time.

## The heir sheet (changed)

- [ ] An heir drill with someone who isn't a developer, once on Windows and once on a Mac: a filled-in heir sheet, a
      USB stick with `seedcoy.py` (and `seedcoy.apk`), a vector's masked words, the password's copy with the check
      code. Don't help. The tester should have the real words within 30 minutes; note where the tester stops.

## Masking and unmasking

- [ ] Mask a phrase from the vectors with its password: the masked words match the vector's.
- [ ] Unmask the masked words back with the same password: the original phrase.
- [ ] The same masked words and password through `python3 -I seedcoy.py unmask` on a computer: the same phrase.
- [ ] Every word count (12, 15, 18, 21, 24) at least once.
- [ ] A wrong password when unmasking, without the check code: a different, valid phrase, with no error (by design).
- [ ] A wrong word that's on the list: the message right above the keys says the checksum doesn't match, and names no
      word. The checksum can't tell which word is wrong.
- [ ] **Check what I wrote** with one word wrong (names the word's position, a reject buzz) and then all right (a
      confirm buzz).

## Long work (changed)

- [ ] While masking or unmasking, the spinner turns all the time and the bar moves smoothly; nothing looks frozen,
      even on the slowest phone you have. Note how long the work takes.
- [ ] Your own password, **Mask** → **Use your own password?** → **Mask with my password**: the work gets past
      "Checking this device against a known answer…" and shows the result (the app hung here before).
- [ ] The same with a weak password → **Weak password** → **Use the weak password**.
- [ ] **←** while Seedcoy works: back to the password at once, the password still there.
- [ ] Home or screen off while Seedcoy works: everything cleared; back in the app, the start page.
- [ ] The screen doesn't dim or lock while Seedcoy works, or while words are on screen.
- [ ] An old or low-memory phone: no crash (Argon2id needs 256 MiB); if the work fails, the message says to close
      Seedcoy, open Seedcoy again and retry.

## The password step and the safety levels (changed)

- [ ] **Basic:** the step starts with an empty field and the *Pick a strong password* card.
- [ ] **Off:** an empty field, no card.
- [ ] **Careful:** the 8 suggested words; **I've written the password down**, then type the 8 words again.
- [ ] **Paranoid** and **Maximum:** an empty field and *Type your own 8 words* (with *Learn more* on coins and dice).
- [ ] At each level, switching asks first: **Suggest a strong password instead**, **Type my own instead**,
      **Different words**. At Paranoid and Maximum the question to take suggested words is red and says why; if
      taken, the suggested screen repeats the advice.
- [ ] At Paranoid, 8 distinct list words rate about 88 bits; at Basic the same words rate much lower.
- [ ] A space at the start or end, or two in a row: refused, with the reason. Words shared with the seed: a
      warning.
- [ ] The start page's checklist and the result's *Next steps* are numbered; the wallet checks have no marker.
- [ ] Changing the level updates the checklist; the level resets when the app opens again.

## Questions and leaving

- [ ] **←** on every step asks before clearing anything (the phrase, the password, the result, your copy).
- [ ] **✕** asks, then closes Seedcoy, and Seedcoy is gone from Recents.
- [ ] Tapping outside a question closes the question, and nothing happens.
- [ ] Behind a question the screen is blurred (Android 12+) or covered, and TalkBack reads only the question.
- [ ] About → **Source code** and **Donate**: a question first; only then the browser. Back in Seedcoy, the start
      page, everything cleared.
- [ ] The banners' **Open settings** / **Open Developer options** (*changed*): a question first (opening the page
      clears what you typed); the right Settings page opens **and stays open** for 10 seconds and more. The same for
      About's **Source code** and **Donate** pages.
- [ ] Screen pinning on (*changed*): type 3 words, screen off, unlock; type 3 words again, screen off, unlock: the start
      page both times. **✕** clears everything too, although Android keeps the app open.

## Guards and banners

- [ ] Airplane mode off: the red banner, with **Hide**. Airplane on but Wi-Fi or Bluetooth on: a banner of its own.
      Airplane on and both off: the green *Airplane mode is on* on the start page.
- [ ] Switching airplane mode from the quick-settings shade updates the banner without leaving the app.
- [ ] USB debugging on, then wireless debugging on: the debugging banner each time.
- [ ] An accessibility app installed and on (not TalkBack): a banner naming the app. TalkBack on: the *Accessibility
      is on* notice while typing or showing words.
- [ ] An app drawing over others (a screen dimmer, chat bubbles): on Android 12+ the overlay disappears while Seedcoy
      is in front; on 8–11 taps through it are ignored and the banner says so.
- [ ] No touch for 3 minutes with words typed: *Still there?* with a 1:00 countdown; **Keep going** continues; letting
      the countdown run out clears everything and the start page says so.
- [ ] On the masked result (*changed*), *Still there?* comes after 10 minutes, not 3, and the screen stays on until then;
      on the unmasked result still after 3.
- [ ] With words typed, anything that pauses Seedcoy while Seedcoy stays visible (another app's see-through window or
      pop-up on top): Seedcoy's screen is veiled until you come back. Also try split screen and note what happens:
      Android 10+ keeps both apps running there, so Seedcoy isn't paused and isn't veiled.

## Screen capture and privacy

- [ ] A screenshot: blocked or black. A screen recording and casting: black.
- [ ] Recents: no picture of the app.
- [ ] Home, Recents, screen off, another app opened: back in Seedcoy, everything cleared.
- [ ] Notification shade pulled down: nothing cleared.
- [ ] No system keyboard ever appears; long-pressing anything offers no copy, paste or autofill.

## Typing

- [ ] A few letters narrow the suggestions to the word; tapping a suggestion enters it.
- [ ] Words show as dots until **Show words**; dots don't give away a word's length.
- [ ] The password keyboard: shift (once, then caps lock), digits and symbols, more symbols, accented letters,
      space; holding ⌫ deletes repeatedly.
- [ ] Tapping a typed word lets you retype the word.

## Layout

- [ ] The smallest phone you have: every word whole, nothing cut off, buttons reachable.
- [ ] Settings → font size and display size at maximum: the screens still work (keyboards cap their font size).
- [ ] Dark theme.
- [ ] Gesture navigation and three-button navigation, and a phone with a notch or punch hole: nothing under the bars.
- [ ] A tablet or an unfolded foldable, both orientations: a centred column, nothing stretched.

## TalkBack

- [ ] Hidden words are read as "word 3, hidden"; shown words by their word; the step header as "Step 2 of 4: …".
- [ ] Exploring by touch counts as activity (no *Still there?* while you explore).
- [ ] Every button and key has a name.

## The release APK itself

- [ ] Every screen of the R8-shrunk release build works (R8 can strip something the debug build keeps).
- [ ] The signed release installs as an update over the previous release (RELEASING.md step 6), and masks a vector
      right.
- [ ] Installed size and start-up time are reasonable.

## iPhone (once it builds: TODO.md)

- [ ] Mask and unmask a v2 vector, with its check code; Python agrees. 256 MiB on the oldest iPhone you have (iOS ends
      an app that takes too much memory: Seedcoy must not be ended mid-way).
- [ ] A screenshot: the app's area comes out blank, and Seedcoy then says to delete the screenshot.
- [ ] A screen recording or AirPlay mirroring: the app covers its screen.
- [ ] The app switcher and Control Centre: covered; going to the background clears everything.
- [ ] Taps, scrolling and the keyboards all work through the screenshot shield.
- [ ] VoiceOver on: the *Accessibility is on* notice; VoiceOver can read and operate every screen.
- [ ] VoiceOver on, words shown, then the app switcher or Control Centre (*changed*): under the cover VoiceOver
      reads nothing of the screen beneath.
- [ ] A Release build (not only Debug): masking takes about as long as on Android; `tools/check-ios.sh` passes on the
      Release build.
- [ ] No **✕** (iOS apps don't close themselves); the advice doesn't mention **✕**.
- [ ] The Dynamic Island, notch and home indicator don't cover anything; larger Dynamic Type sizes still work.
