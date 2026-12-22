<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
<!-- Copyright (C) 2026 zivke -->

# Seedcoy: for whoever has to recover the wallet

*Print this page and fill in the page by hand. The page holds no secret: **never write the password or any seed words
on this page.** The page does say where the pieces are, so keep the page where your heirs will find it and strangers
won't (with your will, or with someone you trust).*

## 1. What the words are

A list of 12 to 24 words, kept where section 2 says and labelled nothing (on purpose), is the **seed phrase of a
cryptocurrency wallet**, but that wallet holds only a small decoy amount, if anything. The real wallet's seed phrase
was **masked** with a password: the same password turns the masked words back into the real words. The masked words
alone, or the password alone, give nothing. **With the masked words and the password together, anyone can take the
real wallet's funds**, so keep both safe and never give the words or the password to anyone who offers to "help".

The words were masked with Seedcoy, a free app for Android (github.com/zivke/seedcoy). Seedcoy **isn't in any app
store**: an app of that name in a store is a fake. The masked words can be unmasked with the Seedcoy app, or with
`seedcoy.py`, a small program for any computer with Python 3.9 or newer. With an iPhone, use a computer (section 5):
Seedcoy for iOS isn't released.

**Every password unmasks every phrase:** a wrong password gives other, valid-looking words. Only the **check code**
(section 3) tells a wrong password apart: with the check code typed in, a wrong password is refused. Without the check
code, the only test is the wallet: restored from the right words, the wallet shows the funds.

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

## 3. How to check you have the right things (nothing in this table is secret)

| | |
|---|---|
| Number of words | ☐ 12 ☐ 15 ☐ 18 ☐ 21 ☐ 24 |
| Format (also on the password's copies, never next to the masked words) | ☐ Seedcoy v2 ☐ ____________ |
| Check code (v2; also on the password's copies, never next to the masked words) | ____ |
| Word list of the masked words | ☐ English ☐ Czech ☐ French ☐ Italian ☐ Portuguese ☐ Spanish |
| The real wallet's first receiving address (public: the address only lets anyone see the balance) | ________________________________ |
| SHA-256 of the `seedcoy.py` kept with this page (shown in the release's notes) | ________________________________________________________________ |
| Version of that `seedcoy.py` (the release the file came from) | v______ |
| SHA-256 of the `seedcoy.apk` kept with this page (shown in the release's notes) | ________________________________________________________________ |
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

If the wallet has a passphrase, the wallet opens **empty** without the passphrase. Seedcoy doesn't hold the wallet
passphrase.

## 5. How to recover

**You don't have to do the recovery alone, and there's no hurry.** If you don't use computers much, sit down with
someone you already trust, not someone who offered. The person you trust can help with every step, but type the masked
words and the password yourself. Do the recovery somewhere private, with no cameras.

**With a computer:**

1. **Python.** Install Python 3.9 or newer from python.org.
2. **The file.** Copy `seedcoy.py` from the USB stick into a new, empty folder. If the stick is lost, download
   `seedcoy.py` from the release of the version in section 3 (github.com/zivke/seedcoy/releases).
3. **A terminal in that folder.** The next steps are commands: you type a line in a terminal window and press Enter.
   - **Windows:** open the folder in File Explorer, click the empty part of the address bar at the top, type
     `powershell` and press Enter. In the commands below, write `py` instead of `python3`.
   - **Mac:** open the Terminal app (in Applications › Utilities). Type `cd` and a space, drag the folder onto the
     window, and press Enter.
   - **Linux:** right-click in the folder and choose *Open in Terminal*.

   Type `python3 --version` and press Enter: the answer should be 3.9 or a higher number. If a command says that
   `seedcoy.py` can't be found (*No such file*), the terminal is in another folder: do step 3 again.
4. **Check the file**, so a swapped file can't steal the words. Type the line below, with the SHA-256 of `seedcoy.py`
   from section 3 in place of `HASH` (capitals and spaces between the characters don't matter), and press Enter:

   `python3 -I -c "import hashlib,sys; print('OK' if hashlib.sha256(open('seedcoy.py','rb').read()).hexdigest() == ''.join(sys.argv[1:]).lower() else 'DIFFERENT')" HASH`

   - **OK:** go on.
   - **DIFFERENT** usually means a typing slip: compare the 64 characters you typed with section 3 and try again. If
     the answer is still **DIFFERENT**, don't use the file: try the other stick, or download `seedcoy.py` again.
   - **The `seedcoy.py` row in section 3 is empty:** skip step 4, and use only the stick named in section 2 or the
     release page above.
5. **Go offline:** turn off Wi-Fi or pull out the network cable.
6. **Unmask:** type `python3 -I seedcoy.py unmask` and press Enter. Type the masked words with a space between the
   words and press Enter, then the check code from section 3, then the password. **Nothing appears while you type the
   words and the password:** the hiding is on purpose. Then wait: unmasking can take several minutes. If `seedcoy.py`
   says something is wrong, compare what you typed with the paper and try again; a mistake here harms nothing.
7. **`seedcoy.py` prints the real words.** Write the real words down, then close the terminal window: until the window
   is closed, anyone at the computer can scroll back to the words.

**With an Android phone:** use the `seedcoy.apk` kept with `seedcoy.py`, or the `seedcoy.apk` from
github.com/zivke/seedcoy/releases, never an app from an app store (Seedcoy isn't in any app store) or from a link
someone sends you. Check `seedcoy.apk` before you install the app: with both files in the folder, do steps 1 to 4
above, then type `python3 -I -S seedcoy.py apk-cert seedcoy.apk`. The *file SHA-256* shown must be the SHA-256 of
`seedcoy.apk` in section 3 (all 64 characters: the SHA-256 is the stronger check), and the answer must say *OK* and
show the certificate in section 3. Copy `seedcoy.apk` to the phone and open the file there; the phone asks whether to
allow the installation. Turn on airplane mode, open Seedcoy and tap **Unmask a phrase**. Choose the number of words
and, under *Word list*, **Change** to the list in section 3. Type the masked words without accents (é is e), then the
password and, under *Check code*, the code from section 3.

**Then:** type the real words into the wallet named in section 4 (a fresh install), add the wallet passphrase if there
is one, check the first address against section 3, and move the funds to a wallet of your own. Never type the words,
the password or anything else from this page into a website or a chat.

## 6. Watch out

- No support person, exchange, lawyer or "recovery service" ever needs the words or the password. Anyone who asks for
  the words or the password wants the funds.
- If the wallet is empty or shows another address, what to do depends on the check code:
  - **You typed the check code and the code matched:** the words and the password are right, so there's no need to
    type either again. Look at section 4: the wallet passphrase, if there is one, or another account or address type.
  - **You had no check code:** the password was probably typed with a mistake. Check every character against the
    written copy, capitals included, and try the other copy; then look at section 4. Only a password of two or more
    separate words, letters a–z with spaces between them, ignores capitals and extra spaces.
- Nothing can unmask the words without the password.
- If the check code doesn't match although the password, the words and the code all match the written copies, the code
  itself may have been written down wrong: unmask without the check code, and check the result in the wallet.
- Restoring the **masked** words in a wallet shows only the decoy, as intended: unmask the masked words first.
- If section 2 lists several copies of the masked words, every copy has the same words: one copy is enough.

Filled in on (date): ____________ by: ____________________
