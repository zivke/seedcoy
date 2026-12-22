<!-- SPDX-License-Identifier: GPL-3.0-or-later -->
<!-- Copyright (C) 2026 zivke -->

# How careful to be: four levels

*Pick a level, print this page, and tick off your level's list. Seedcoy has the same levels: pick a level under **How
careful do you want to be?** in *Before you start* on the start page (the level is Basic each time Seedcoy opens). The
checklist there, the password step and the *Next steps* after masking follow the level.*

**The levels are advice, nothing more.** Seedcoy masks and unmasks exactly the same way at every level, and never
blocks anything: what keeps your seed safe is what you do from the list. In the app the choices run from a red **Off**
(no advice at all) through yellow (Basic) and green to blue (Maximum).

Each level includes everything from the levels below it, except the password, which each level starts with
differently: at **Basic** you type any password you like, at **Careful** Seedcoy suggests 8 random words, and from
**Paranoid** on you bring your own 8 words made with coins or dice. Whichever password the step starts with, the app
lets you switch to another, after a question that says what your level advises. The red warnings about live problems
(not offline, debugging on, another app's overlay, other apps with accessibility access) show at every level: a level
never hides the red warnings.

| Level | Following the level guards against | Assumes |
|---|---|---|
| **1. Basic** (the app's default) | A found masked phrase, a forgotten password, a mistake in what you wrote, a dead phone | Your phone and the Seedcoy app are trustworthy |
| **2. Careful** | Also: snooping apps on your phone, people around you | The app is genuine |
| **3. Paranoid** | Also: a fake or tampered Seedcoy build, a password the app could have rigged | Your computer can be kept offline |
| **4. Maximum** | Also: losing a whole place (fire, flood), Seedcoy disappearing, mistakes noticed only years later | You'll rehearse the recovery |

## At a glance

| | 1 | 2 | 3 | 4 |
|---|:-:|:-:|:-:|:-:|
| **Before you start** | | | | |
| Install the official release | ✓ | ✓ | ✓ | ✓ |
| Check the APK's signing certificate | | ✓ | ✓ | ✓ |
| Build Seedcoy yourself, or compare the APK's SHA-256 with the release's CI build | | | ✓ | ✓ |
| Airplane mode on, Wi-Fi and Bluetooth off | ✓ | ✓ | ✓ | ✓ |
| A private place: nobody watching, no cameras | | ✓ | ✓ | ✓ |
| Accessibility apps and screen overlays you don't need turned off | | ✓ | ✓ | ✓ |
| A factory-reset spare phone with nothing else installed | | | ✓ | ✓ |
| …which never goes online again | | | | ✓ |
| Close Seedcoy and restart the phone afterwards | | ✓ | ✓ | ✓ |
| **Password** | | | | |
| A password of your own that nobody could guess | ✓ | | | |
| The suggested 8-word password | | ✓ | | |
| Your own 8-word password, chosen with coins or dice | | | ✓ | ✓ |
| Two written copies, never kept with the masked phrase | ✓ | ✓ | ✓ | ✓ |
| The two copies in different places | | | ✓ | ✓ |
| **The masked phrase** | | | | |
| Your written copy checked with **Check what I wrote** | ✓ | ✓ | ✓ | ✓ |
| Unmasked once in the app and compared with your real phrase | ✓ | ✓ | ✓ | ✓ |
| A decoy amount in the masked phrase's wallet | | ✓ | ✓ | ✓ |
| Unmasked with `seedcoy.py` on an offline computer and compared | | | ✓ | ✓ |
| Two copies of the masked phrase, in two places | | | | ✓ |
| **Storing** | | | | |
| Copies of the real phrase you don't need destroyed | ✓ | ✓ | ✓ | ✓ |
| The heir sheet ([HEIR-SHEET.md](HEIR-SHEET.md)) filled in | | ✓ | ✓ | ✓ |
| `seedcoy.py` on two media, and the SHA-256 of `seedcoy.py` on the heir sheet | | | ✓ | ✓ |
| **Later** | | | | |
| Unmask every year and check the wallet shows your addresses | | | ✓ | ✓ |
| A full recovery drill on an offline computer | | | | ✓ |

## 1. Basic

- [ ] Seedcoy installed from the official release page, not from a link someone sent you.
- [ ] Airplane mode on; Wi-Fi and Bluetooth off (both can be on even in airplane mode).
- [ ] Mask with a **password of your own** that nobody could guess (not a quote, a name or a date; the app rates the
      password, and **Suggest a strong password instead** gives 8 random words). Write the password down twice,
      labelled "Seedcoy v2 password", with the check code the result shows, and keep both copies away from the masked
      phrase.
- [ ] The masked words written down with **no label** (nothing that says Seedcoy or hints at a password), and
      checked with **Check what I wrote**.
- [ ] **Unmask a phrase** once, from your written copies, and every word compared with your real seed phrase.
      Unmasking once is the only full test of your written copies together.
- [ ] Every copy of the real phrase you no longer need destroyed. Until you've unmasked the masked phrase once, keep
      one copy of the real phrase somewhere safe.

## 2. Careful

Everything in **Basic**, plus, and with one change:

- [ ] **Instead of a password of your own:** the **suggested 8-word password** (about 88 bits), written down twice.

- [ ] The APK's signing certificate checked on a computer: `python3 -I -S seedcoy.py apk-cert seedcoy.apk` (or
      `apksigner verify --print-certs seedcoy.apk`) shows the SHA-256 in the README, *Signing a release*.
- [ ] A private place: nobody, and no camera, can see the screen.
- [ ] Accessibility apps, screen dimmers, blue-light filters and chat bubbles you don't need turned off.
- [ ] The decoy: the masked phrase's first receiving address read on a spare hardware wallet or offline device (never
      a device that holds a phrase you have no other copy of, and never a wallet app on an online device), and a small
      amount you can afford to lose sent to that address, never from your main wallet: payments are public, and a
      payment from your main wallet leads to your real funds. No spare device: leave the decoy wallet empty. If the
      decoy wallet is ever emptied, your masked phrase was found: move your real funds to a new seed.
- [ ] The [heir sheet](HEIR-SHEET.md) filled in, with `seedcoy.py` on a USB stick and the SHA-256 of `seedcoy.py` on
      the sheet (shown in the release's notes): your heirs check the file against that SHA-256.
- [ ] Afterwards: **Close Seedcoy** (✕, Android) and restart the phone before going back online.

## 3. Paranoid

Everything in **Careful**, plus, and with one change:

- [ ] Seedcoy built yourself from the release tag, or the APK's SHA-256 compared with the SHA-256 from the release's
      CI build (README, *Build integrity*).
- [ ] A factory-reset spare phone, with nothing else installed, used only for Seedcoy.
- [ ] **Instead of the suggested password:** your own 8 words, chosen with coins or dice (below). A password the app
      suggests is only as trustworthy as the app. Make the 8 words **before** you start, with the word list printed
      beforehand: the app asks for the password only after the phrase, and clears everything after a few idle minutes.
- [ ] The two written copies of the password in two different places.
- [ ] `python3 -I seedcoy.py unmask` on an offline computer gives your real phrase from the masked phrase. A right
      answer rules out a tampered app that masked with something only that app could undo.
- [ ] `seedcoy.py` kept on two media (two USB sticks; a printout is a last resort: about 37 pages to type back in, and
      one wrong space changes the SHA-256), with the SHA-256 of `seedcoy.py` on the heir sheet.
- [ ] Every year: unmask, and check that a wallet restored from the result shows your addresses.

## 4. Maximum

Everything in **Paranoid**, plus:

- [ ] The spare phone never goes online again: the phone stays in a drawer, offline, for the yearly check.
- [ ] Two copies of the masked phrase, in two different places, on metal if you can.
- [ ] A full recovery drill: on an offline computer, `python3 -I -S seedcoy.py unmask` with your written masked
      phrase and password gives the words of your real seed phrase. Then close the terminal window.

## Making your own password with coins or dice

For each of the 8 words:

1. Toss a coin 11 times (or roll a die 11 times: even counts as heads). Write down H or T each time.
2. Add up the values of the heads: the 1st toss is worth 1024, then 512, 256, 128, 64, 32, 16, 8, 4, 2 and the 11th
   is worth 1. You get a number from 0 to 2047.
3. Add 1 and look up that line of the BIP39 English word list, `english.txt` in the bitcoin/bips repository (one word
   a line; any text editor shows line numbers). Print the list beforehand.

If a word comes up twice, toss again for the second one. The password is the 8 words in lower case, with one space
between words. A coin or dice password has about 88 bits, as much as the suggested password, and no app had a hand in
the choice. Paranoid and Maximum rate a password of BIP39 words as made with coins or dice; Basic and Careful assume
that you picked the words yourself, and picked words are far weaker.
