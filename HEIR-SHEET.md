<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
<!-- Copyright (C) 2026 zivke -->

# Seedcoy: for whoever has to recover this

*Print this page and fill it in by hand. It holds no secret: **never write the password or any seed words on it.**
It does say where the pieces are, so keep it where your heirs will find it and strangers won't (with your will, or
with someone you trust).*

## 1. What this is

A list of 12 to 24 words, kept where section 2 says and labelled nothing (on purpose), looks like the **seed phrase
of a cryptocurrency wallet**, and it is one: but that wallet holds only a small decoy amount, if anything. The real
wallet's seed phrase was **masked** with a password: the same password turns these words back into the real ones.
The masked words alone, or the password alone, give nothing. **With the masked words and the password together,
anyone can take the real wallet's funds**, so keep both safe and never give them to anyone who offers to "help".

The words were masked with Seedcoy, a free app for Android (github.com/zivke/seedcoy). It **isn't in any app
store**: an app of that name in a store isn't it. They can be unmasked with that app, or with `seedcoy.py`, a small
program for any computer with Python 3.9 or newer. With an iPhone, use a computer (section 5): Seedcoy for iOS
isn't released.

**Every password unmasks every phrase:** a wrong password gives other, valid-looking words. Only the **check code**
(section 3) tells a wrong password apart: typed in with it, a wrong one is refused. Without the code, the only test
is the wallet: restored from the right words, it shows the funds.

## 2. Where the pieces are

| Piece | Where |
|---|---|
| The masked words (copy 1) | |
| The masked words (copy 2) | |
| The password, written down (copy 1) | |
| The password, written down (copy 2) | |
| The real seed's words on paper or metal, if kept | |
| `seedcoy.py` (on a USB stick; two sticks are better than one) | |
| The app, `seedcoy.apk`, with `seedcoy.apk.sha256` (on the same USB stick) | |

## 3. How to check you have the right things (none of this is secret)

| | |
|---|---|
| Number of words | ☐ 12 ☐ 15 ☐ 18 ☐ 21 ☐ 24 |
| Format (also on the password's copies, never next to the masked words) | ☐ Seedcoy v2 ☐ ____________ |
| Check code (v2; also on the password's copies, never next to the masked words) | ____ |
| Word list of the masked words | ☐ English ☐ Czech ☐ French ☐ Italian ☐ Portuguese ☐ Spanish |
| The real wallet's first receiving address (public: it only lets you see the balance) | ________________________________ |
| SHA-256 of the `seedcoy.py` kept with this (the release's notes show it) | ________________________________________________________________ |
| Version of that `seedcoy.py` (the release it came from) | v______ |
| SHA-256 of the `seedcoy.apk` kept with this (the release's notes show it) | ________________________________________________________________ |
| Seedcoy's release certificate (what `seedcoy.py apk-cert` must show; from the README, *Signing a release*) | ________________________________________________________________ |

If a wallet restored from the unmasked words shows that first address, you have the right words and the right
password.

## 4. The wallet

| | |
|---|---|
| Wallet app or device | |
| Coins or networks held | |
| Account type or derivation path, if not the wallet's default | |
| Wallet passphrase (a "25th word", set in the wallet, not Seedcoy's password) | ☐ none ☐ yes, kept at: __________ |

Without that wallet passphrase, if there is one, the wallet opens **empty**. Seedcoy doesn't hold it.

## 5. How to recover

**You don't have to do this alone, and there's no hurry.** If you don't use computers much, sit down with someone you
already trust, not someone who offered. They can help with every step, but type the masked words and the password
yourself. Do it somewhere private, with no cameras.

**With a computer:**

1. **Python.** Install Python 3.9 or newer from python.org.
2. **The file.** Copy `seedcoy.py` from the USB stick into a new, empty folder. If the stick is lost, download it from
   the release of the version in section 3 (github.com/zivke/seedcoy/releases).
3. **A terminal in that folder.** The next steps are commands: you type a line in a terminal window and press Enter.
   - **Windows:** open the folder in File Explorer, click the empty part of the address bar at the top, type
     `powershell` and press Enter. In the commands below, write `py` instead of `python3`.
   - **Mac:** open the Terminal app (in Applications › Utilities). Type `cd` and a space, drag the folder onto the
     window, and press Enter.
   - **Linux:** right-click in the folder and choose *Open in Terminal*.

   Type `python3 --version` and press Enter: it should answer with 3.9 or a higher number. If a command says that
   `seedcoy.py` can't be found (*No such file*), the terminal is in another folder: do this step again.
4. **Check the file**, so a swapped one can't steal the words. Type this line, with the SHA-256 of `seedcoy.py` from
   section 3 in place of `HASH` (capitals and spaces between its characters don't matter), and press Enter:

   `python3 -I -c "import hashlib,sys; print('OK' if hashlib.sha256(open('seedcoy.py','rb').read()).hexdigest() == ''.join(sys.argv[1:]).lower() else 'DIFFERENT')" HASH`

   - **OK:** go on.
   - **DIFFERENT** usually means a typing slip: compare the 64 characters you typed with section 3 and try again. If
     it still says so, don't use this file: try the other stick, or download it again.
   - **That row in section 3 is empty:** skip this step, and use only the stick named in section 2 or the release page
     above.
5. **Go offline:** turn off Wi-Fi or pull out the network cable.
6. **Unmask:** type `python3 -I seedcoy.py unmask` and press Enter. Type the masked words with a space between them
   and press Enter, then the check code from section 3, then the password. **Nothing appears while you type the words
   and the password:** that's on purpose. Then wait: it can take several minutes. If it says something is wrong, check
   it against the paper and try again; a mistake here harms nothing.
7. **It prints the real words.** Write them down, then close the terminal window: until then anyone at the computer
   can scroll back to them.

**With an Android phone:** use the `seedcoy.apk` kept with `seedcoy.py`, or the one from
github.com/zivke/seedcoy/releases, never one from an app store (Seedcoy isn't in any) or from a link someone sends
you. Check it before you install it: with both files in the folder, do steps 1 to 4 above, then type
`python3 -I -S seedcoy.py apk-cert seedcoy.apk`. The *file SHA-256* it shows must be the one of `seedcoy.apk` in
section 3 (all 64 characters: this is the stronger check), and it must say *OK* and show the certificate in section 3.
Copy the file to the phone and open it there; the phone asks whether to allow installing it. Turn on airplane mode,
open Seedcoy and tap **Unmask a phrase**. Choose the number of words and, under *Word list*, **Change** to the list in
section 3. Type the masked words without accents (é is e), then the password and, under *Check code*, the
code from section 3.

**Then:** type the real words into the wallet named in section 4 (a fresh install), add the wallet passphrase if
there is one, check the first address against section 3, and move the funds to a wallet of your own. Write nothing of
this into a website or a chat.

## 6. Watch out

- No support person, exchange, lawyer or "recovery service" ever needs the words or the password. Anyone who asks
  for them wants the funds.
- If the wallet is empty or shows another address, what to do depends on the check code:
  - **You typed the check code and it matched:** the words and the password are right, so don't type them again. Look
    at section 4: the wallet passphrase, if there is one, or another account or address type.
  - **You had no check code:** the password was probably typed with a mistake. Check every character against the
    written copy, capitals included, and try the other copy; then look at section 4. Only a password of two or more
    separate words, letters a–z with spaces between them, ignores capitals and extra spaces.
- Nothing can unmask the words without the password.
- If the check code doesn't match although the password, the words and the code all match their copies, the code
  itself may have been written down wrong: unmask without it, and check the result in the wallet.
- Restoring the **masked** words in a wallet shows only the decoy. That's expected: unmask them first.
- If several copies of the masked words are listed, they're the same words: one is enough.

Filled in on (date): ____________ by: ____________________
