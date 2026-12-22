// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import rs.zivke.seedcoy.core.SeedcoyException

/**
 * Every text the app shows, in one place, so it can be translated. English here. A translation is a subclass that
 * overrides what it translates (whatever it doesn't stays English), added to [TRANSLATIONS] under its language code;
 * [T] picks it by the phone's language. The texts with numbers or choices in them are functions: a translation
 * builds the whole sentence, with its own plurals and word order. Plain Kotlin, no resource files and no dependency,
 * like the rest of the app.
 *
 * Kept out of here on purpose: the BIP39 words, the format's labels, commands (`python3 -I seedcoy.py …`), licence
 * names, file names and the name Seedcoy.
 */
internal open class Texts {

    // Screens (App.kt)
    open val back = "Back"
    open val closeSeedcoy = "Close Seedcoy"
    open val homeWhatToDo = "What do you want to do?"
    open val maskTitle = "Mask a seed phrase"
    open val maskTaskText = "Turn your real phrase into a decoy phrase that only your password turns back"
    open val unmaskTitle = "Unmask a phrase"
    open val unmaskTaskText = "Get the real phrase back from the masked words and the password"
    open val homeGoodToKnow = "Good to know"
    open val homeStoreMaskedTitle = "Store the masked phrase, not the real one"
    open val homeStoreMaskedText = "Whoever finds it sees an ordinary wallet; without your password they can't get to the real one."
    open val homePasswordKeyTitle = "The password is the only key"
    open val homePasswordKeyText = "Nobody can recover a forgotten password, not even Seedcoy. Every password unmasks to some valid " +
        "phrase, so a wrong one doesn't show an error."
    open val beta = "Beta"
    open val homeMore = "More"
    open val howItWorks = "How it works"
    open val homeHowItWorksText = "The decoy wallet, the password, safety, about Seedcoy"
    open val tagline = "Turns your seed phrase into a different, valid seed phrase, using a password. Only that password turns it back."
    open val promiseNoInternet = "No internet"
    open val promiseNothingSaved = "Nothing saved"
    open val phraseIntroMask = "Type the seed phrase you want to hide: type on the keypad and tap the matching word, or type " +
        "it out in full. BIP39 phrases only: not Electrum, SLIP-39 (Shamir) or Monero seeds."
    open val phraseIntroUnmask = "Type the masked phrase, exactly as you wrote it down: type on the keypad and tap the " +
        "matching word, or type it out in full."
    open val checkTheWords = "Check the words"
    open val workingNote = "Argon2id makes every password guess slow on purpose; this takes a few seconds."
    open val techWhatRuns = "What runs"
    open val stepTypeSeed = "Type your seed phrase"
    open val stepTypeMasked = "Type the masked phrase"
    open val stepSetPassword = "Set a password"
    open val stepTypePassword = "Type the password"
    open val stepMasking = "Masking…"
    open val stepUnmasking = "Unmasking…"
    open val stepMaskedResult = "Your masked phrase"
    open val stepUnmaskedResult = "Your unmasked phrase"
    open val stepCheckCopy = "Check your written copy"
    open val reviewIntroMask = "Compare every word with your written seed phrase, in order. Tap a word to fix it."
    open val reviewIntroUnmask = "Compare every word with your written masked phrase, in order. Tap a word to fix it."
    open val tapFixWord = "fix this word"
    open val reviewWhyCheck = "Why check"
    open val reviewShowToCompare = "Show the words to compare them."
    open val fixAWord = "Fix a word"
    open val theyMatch = "They match"
    open val writeItDownNow = "Write it down now"
    open val differentWords = "Different words"
    open val typeMyOwnInstead = "Type my own instead"
    open val writtenItDown = "I've written it down"
    open val repeatIntro = "Now type the password again, from what you wrote: that's how you know your copy is right."
    open val showAgain = "Show again"
    open val typedFromCopy = "Typed from your copy"
    open val password = "Password"
    open val techHowRated = "How it's rated"
    open val techRatedTyped = "Typed text: about 2 bits a character, at most log2(alphabet), counting distinct characters only."
    open val techRatedDice = "Distinct BIP39 words, in any case and spacing: 11 bits a word (coins or dice)."
    open val techWordPassword = "A password of two or more words of the letters a–z only is read in lower case, one " +
        "space apart; any other password, every character as typed."
    open val techRatedWords = "BIP39 words: rated as typed text below Paranoid, since they may be chosen."
    open val techRatedChosenWords = "A password of words only: at most 7 bits a word, as chosen words are guessed whole."
    open val ownRepeatIntro = "Then type it below from what you wrote, not from memory: that's how you know your copy is right."
    open val straySpacesOwn = "It starts or ends with a space, or has two spaces in a row. On paper they can't be seen, and the " +
        "password must be typed exactly: remove them."
    open val suggestStrongInstead = "Suggest a strong password instead"
    open val unmaskPasswordIntro = "Type it exactly as written, capitals included. Only a password of two or more " +
        "separate words (letters a–z, spaces between them) ignores capitals and extra spaces; the note below says when."
    open val wordPasswordTitle = "Read in lower case, one space apart"
    open val wordPasswordText = "This password is words only, so Seedcoy reads it in lower case with one space between " +
        "the words: capitals and extra spaces won't matter when you unmask. A digit or a symbol would make every " +
        "character count again, and so would writing the words together without spaces."
    open val straySpacesUnmask = "It starts or ends with a space, or has two in a row. If your copy doesn't, remove them."
    open val unmaskWithCode = "With the check code, Seedcoy tells a mistyped password or word from the right one before " +
        "it shows anything. Without it, any password gives a valid phrase: a typo gives the wrong one, without an error."
    open val checkCodeField = "Check code (optional)"
    open val changeList = "Change"
    open val wordListNote = "The masked phrase is in the same list. Accents aren't typed: é is e."
    open val qListTitle = "Change the word list?"
    open val qListAction = "Change and clear"
    open val problemBadCode = "A check code is 4 letters and digits, such as 7K3Q (never U; O is read as 0, I and L as " +
        "1): check it against your copy, or leave it out."
    open val errorCodeMismatch = "The check code doesn't match, so nothing was unmasked. The password, one of the masked " +
        "words or the check code itself is mistyped: compare each with your copies. If all three match them, the code " +
        "itself may have been written down wrong: clear it, unmask without it, and check the result in the wallet."
    open val checkCodeTitle = "Check code"
    open val unsupportedTitle = "This phone isn't supported"
    open val checkCodeHidden = "check code, hidden"
    open val codeMatchedTitle = "The check code matches"
    open val codeMatchedText = "This is the phrase that was masked with this password. Restore it in your wallet to use it."
    open val techCheckCode = "Check code: 20 bits of HMAC-SHA256 of the masked entropy, as 4 characters."
    open val passwordsMatch = "The passwords match."
    open val passwordsDontMatch = "Doesn't match yet."
    open val mask = "Mask"
    open val unmask = "Unmask"
    open val checkWithoutApp = "Check it without this app"
    open val writeTheseWordsDown = "Write these words down"
    open val resultMaskedThen = "Then unmask it once from your written copies, and compare every word with your real " +
        "phrase. Only then destroy the copies of the real phrase you don't need. Optional: put a small amount in this " +
        "phrase's wallet as a decoy (see How it works)."
    open val resultUnmaskedCheck = "Every password gives a valid phrase, so a typo gives a wrong one, silently. Restore it in your " +
        "wallet and check it shows your addresses before you rely on it."
    open val staysTitle = "This screen doesn't wait"
    open val checkInWallet = "Check it in the wallet"
    open val checkingCopiesTitle = "Only checking your copies?"
    open val checkingCopiesText = "Compare every word with your real seed phrase. If they all match, your copies work, and only " +
        "now can you destroy the copies of the real phrase you don't need. There's nothing to restore in a wallet."
    open val walletLooksEmpty = "If the wallet looks empty"
    open val walletPassphraseTitle = "A wallet passphrase"
    open val walletPassphraseText = "If the wallet had a BIP39 passphrase (a \"25th word\"), add it in the wallet: Seedcoy never held " +
        "it, and without it the wallet opens empty."
    open val walletAccountTitle = "Another account or address type"
    open val walletAccountText = "Funds can sit under another account, or another address type (legacy, SegWit, Taproot), than the " +
        "wallet shows first. Pick the one the wallet used before, or look in its advanced settings."
    open val walletTypoTitle = "A typo in the password"
    open val walletTypoText = "Tap Try another password and type it again from your written copy, checking every " +
        "character, capitals included. Only a password of two or more separate words, letters a–z with spaces " +
        "between them, ignores capitals and extra spaces. The masked words stay."
    open val whenDone = "When you're done"
    open val checkWhatIWrote = "Check what I wrote"
    open val tryAnotherPassword = "Try another password"
    open val doneClearEverything = "Done: clear everything"
    open val checkIntro = "Type the masked phrase from your written copy, then the check code from the password's copy."
    open val checkCodeYourCopy = "Check code, as on the password's copy"
    open val codeCopyMatches = "✓ The check code matches too."
    open val codeCopyDiffers = "This differs from the result's check code. If your copy says what you typed, correct the " +
        "copy (Back to the result shows the code); if not, fix what you typed."
    open val copyMatches = "✓ Your copy matches."
    open val backToResult = "Back to the result"
    open val aboutFreeOpenSource = "Free and open source, GPL-3.0"
    open val aboutWhatTitle = "What Seedcoy does"
    open val aboutWhatText = "Your seed phrase's 128 to 256 bits go through a 4-round Feistel network keyed by Argon2id of your " +
        "password, and come out as another valid BIP39 phrase of the same length. The same password runs " +
        "it backwards. Nothing else is stored anywhere: no salt, no file, no account."
    open val aboutDecoyTitle = "The decoy wallet"
    open val aboutDecoyText = "The masked phrase is a real seed phrase. Read its first receiving address on a hardware " +
        "wallet or an offline device: a spare one, never one that holds a phrase you have no other copy of. Send that " +
        "address a small amount you can afford to lose, from somewhere not tied to you, never from your main wallet: " +
        "payments are public, and that one would lead whoever finds the decoy to your real funds. No spare device? " +
        "Leave the wallet empty: that's fine too. Never keep the masked phrase in a wallet app on an online phone or computer: malware there harvests seed " +
        "phrases. Whoever finds your masked phrase sees an ordinary wallet with a little in it, and has no sign " +
        "there's anything else. If that decoy is ever emptied, your masked phrase was found: move your real funds to " +
        "a new seed."
    open val aboutPasswordTitle = "Your password"
    open val aboutPasswordText = "It's the only thing protecting the masked phrase, and it can't be reset. Seedcoy's salt is the " +
        "same for everyone, since there's nowhere to keep a random one: a list of the passwords people make up, worked " +
        "out once, is tried against every masked phrase anyone finds. A made-up password is only as safe as it's unlike " +
        "anything on such a list. The suggested 8 random words (about 88 bits) are on none. Keep it apart from the " +
        "masked phrase, never on the same paper."
    open val aboutCheckingTitle = "Checking a result"
    open val aboutCheckingText = "Every password turns every phrase into some valid phrase: that's what makes the masked phrase " +
        "deniable. Masking also gives a check code, written with the password, never with the masked words: unmasking " +
        "with it, a mistyped password or word is caught before anything is shown. Without it, check an unmasked phrase " +
        "by its wallet: restored in your wallet app, it must show your addresses."
    open val aboutPassphraseText = "If your wallet also uses a BIP39 passphrase (a \"25th word\"), that's separate: you still need it " +
        "after unmasking. Seedcoy works with BIP39 phrases in English, Czech, French, Italian, Portuguese and Spanish: " +
        "not Electrum, SLIP-39 or Monero seeds."
    open val aboutWithoutAppTitle = "Without this app"
    open val aboutWithoutAppText = "FORMAT.md describes the method precisely, and seedcoy.py (one file of Python, free to use for any " +
        "purpose) masks and unmasks on any computer, offline. Both are in Seedcoy's repository."
    open val aboutSafety = "Safety"
    open val aboutProtectsTitle = "What it protects, and what it doesn't"
    open val aboutOtherAppsTitle = "Other apps on the phone"
    open val aboutCarefulTitle = "How careful to be"
    open val aboutCarefulText = "The start page's safety advice level (Basic to Maximum) picks the advice the start page, the password " +
        "and the masked result give. It changes nothing else, and the warnings about what's wrong right now " +
        "show at every level. SAFETY-LEVELS.md in Seedcoy's repository is the printable checklist, and " +
        "HEIR-SHEET.md what your heirs need to know."
    open val aboutClosingTitle = "Closing Seedcoy"
    open val aboutClosingAndroid = "Leaving Seedcoy, or ✕ at the top right, clears everything and ends it, so even the copies in " +
        "memory that clearing can't reach go with it. Then restart the phone before it goes back online."
    open val aboutClosingIos = "Leaving Seedcoy clears everything. To end it too, swipe it away in the app switcher, then restart " +
        "the phone before it goes back online."
    open val aboutPrivacy = "Privacy"
    open val aboutPrivacyTitle = "Nothing leaves the phone"
    open val aboutOpenSource = "Open source"
    open val aboutOpenSourceTitle = "Read it, build it, check it"
    open val aboutOpenSourceText = "Seedcoy's code, FORMAT.md, seedcoy.py and the test vectors are public: GPL-3.0-or-later, and 0BSD for " +
        "the format, seedcoy.py and the vectors, so anyone can recover a phrase without this app."
    open val sourceCode = "Source code"
    open val licences = "Licences"
    open val licencesText = "The full texts of the licences Seedcoy and its parts use"
    open val technicalDetails = "Technical details"
    open val showTechnical = "Show technical details"
    open val showTechnicalText = "The format's parameters, seedcoy.py commands and how passwords are rated, in the steps " +
        "where they apply. Off each time Seedcoy opens."
    open val techInMemory = "In memory"
    open val techMemoryWords = "Words: the wordlist's own String objects, never copies."
    open val techMemoryTyped = "Typed letters and passwords: char arrays, zeroed."
    open val techMemoryBytes = "Entropy, key, Feistel halves and Argon2id's 256 MiB: byte arrays, zeroed after use."
    open val techMemoryCleared = "Cleared on Done and after the idle timeout; on Android, leaving the app and ✕ also end the " +
        "process, and on iOS leaving clears it."
    open val useAtOwnRisk = "Use at your own risk"
    open val supportTitle = "Support Seedcoy"
    open val supportText = "Seedcoy is free and has no ads. If you've found it useful, you can support its development with a " +
        "donation. The page opens in your browser; leaving Seedcoy clears what you've typed in it."
    open val donate = "Donate"
    open val licenceUseSeedcoy = "Seedcoy itself"
    open val licenceUseFormat = "FORMAT.md, seedcoy.py and the test vectors"
    open val licenceUseWordlist = "The BIP39 word lists (BIP-0039's authors)"
    open val licenceUseLibraries = "Kotlin, kotlinx.coroutines, Compose Multiplatform and AndroidX"
    open val hideText = "Hide the text"
    open val showText = "Show the text"
    open val techChecksum = "The BIP39 checksum is computed again. FORMAT.md is the reference."
    open val betaNotice = "Seedcoy is beta software, still in development. Before relying on a masked phrase, unmask it once (with " +
        "seedcoy.py on a computer, if you can) and keep another copy of your seed phrase until you have."
    open val disclaimer = "Seedcoy comes without any warranty, and its developer is not responsible for any loss or damage from using it, " +
        "including a lost seed or lost funds. It's beta software, still in development. Make sure yourself that " +
        "there's no malware on the phone before you enter a seed phrase: Seedcoy defends against some attacks by " +
        "other apps, but it can't cover every possible one, and if the phone is compromised, so may be your seed."
    open val airplaneOnTitle = "Airplane mode is on"
    open val radiosStillOnText = "Airplane mode doesn't always switch them off. Another app could send out what you type or see here " +
        "through it: turn it off in the quick settings."
    open val airplaneOffTitle = "Airplane mode is off"
    open val airplaneOffText = "Seedcoy can't go online, but other apps on this phone can: malware could send out what you type. Turn on " +
        "airplane mode before you start, and check that Wi-Fi and Bluetooth go off too."

    // Checks and errors (AppState.kt)
    open val strong = "Strong"
    open val fair = "Fair"
    open val weak = "Weak"
    open val problemNoPassword = "Type a password first."
    open val problemNotWritten = "Write the password down first, then tap I've written it down."
    open val problemStraySpaces = "The password starts or ends with a space, or has two spaces in a row. Remove them: on paper they can't be " +
        "seen, and the password must be typed exactly."
    open val problemNoRepeat = "Type the password again, from what you wrote."
    open val problemDiffersSuggested = "What you typed differs from the suggested password. Check your written copy, or " +
        "tap Show it again."
    open val problemDiffer = "The two passwords differ."
    open val errorInterrupted = "The work was interrupted before it finished. Tap the button again."
    open val errorRoundTrip = "Self-check failed: the result didn't turn back into the phrase. Nothing is shown; " +
        "don't use Seedcoy on this device."
    open val errorSelfTest = "This device computed a wrong answer for Seedcoy's known test. Nothing was masked: don't use Seedcoy on it."
    open val progressSelfTest = "Checking this device against a known answer…"
    open val progressKey = "Deriving the key from the password…"

    // Questions (Confirmation.kt)
    open val stay = "Stay"
    open val qCloseTitle = "Close Seedcoy?"
    open val qLeaveTitle = "Leave Seedcoy?"
    open val qSettingsAction = "Clear and open Settings"
    open val qLinkActionClear = "Clear and open the page"
    open val qLinkAction = "Open the page"
    open val qNewWordsTitle = "Different words?"
    open val qNewWordsText = "The password on screen is replaced by new random words. If you've written it down, cross that copy out."
    open val qNewWordsAction = "New words"
    open val qReplaceTitle = "Replace your password?"
    open val qReplaceText = "What you typed is cleared, and Seedcoy suggests 8 random words instead."
    open val qReplaceAction = "Replace it"
    open val qRetryTitle = "Clear the unmasked phrase?"
    open val qRetryText = "Trying another password clears this result; it isn't kept anywhere. The masked words stay."
    open val qRetryAction = "Clear and retry"
    open val qOwnTitle = "Type your own password?"
    open val qOwnAction = "Type my own"
    open val qSuggestTitle = "Use a suggested password?"
    open val qSuggestText = "Seedcoy picks 8 random words, about 88 bits. Nobody can recover them if they're lost: write " +
        "them down twice before you go on."
    open val qSuggestAction = "Suggest words"
    open val suggestedAtDiceLevel = "At your safety level, use the 8 words you made with coins or dice: a suggestion is only " +
        "as trustworthy as this copy of Seedcoy. Type my own instead takes you back to them."
    open val adviceAnyPasswordTitle = "Pick a strong password"
    open val adviceAnyPasswordText = "Any password you like, as long as nobody could guess it: not a quote, a name or a date. " +
        "Seedcoy's salt is the same for everyone, so the passwords people make up are tried against every masked phrase " +
        "at once. 8 random words (about 88 bits) are safe from that: Suggest a strong password instead picks them for you."
    open val qWeakTitle = "Weak password"
    open val qWeakAction = "Use it anyway"
    open val qUseOwnTitle = "Use your own password?"
    open val qUseOwnText = "Seedcoy can't tell how you made it: only a random one (coins, dice) is as strong as the meter says. " +
        "Made-up passwords are guessed from lists that serve against every masked phrase at once. Keep both written " +
        "copies away from the masked phrase."
    open val qUseOwnAction = "Mask with it"
    open val qClearWordTitle = "Clear the word?"
    open val qClearWordsTitle = "Clear the words?"
    open val qClearAndLeave = "Clear and leave"
    open val qClearPasswordTitle = "Clear the password?"
    open val qClearAndGoBack = "Clear and go back"
    open val qClearMaskedTitle = "Clear the masked phrase?"
    open val qClearUnmaskedTitle = "Clear the unmasked phrase?"
    open val qClearMaskedText = "Going back to the start clears the masked phrase, your seed phrase and the password. Write the " +
        "masked words down and check them with Check what I wrote first."
    open val qClearUnmaskedText = "Going back to the start clears the unmasked phrase and the password. To see it again, you'll have " +
        "to unmask once more."
    open val qClearCopyTitle = "Clear your copy?"
    open val qGoBackTitle = "Go back?"
    open val qGoBackAction = "Go back"

    // Components (Design.kt)
    open val scrollDown = "Scroll down"
    open val diagramSpoken = "Your seed phrase and a password give the masked phrase: another valid seed " +
        "phrase, the one you store. The same password turns it back into your seed phrase."
    open val diagramSeed = "Your seed phrase"
    open val diagramMasked = "Masked phrase"
    open val diagramMaskedText = "Another valid seed phrase: the one you store"

    // Guards and banners (Guards.kt)
    open val stillThere = "Still there?"
    open val stillThereText = "Nothing was touched for a while, so the screen is hidden. Seedcoy clears what you entered in"
    open val keepGoing = "Keep going"
    open val clearNow = "Clear now"
    open val backgroundTitle = "Seedcoy is in the background"
    open val backgroundText = "Another window is in front of Seedcoy, so its screen is hidden. Go back to Seedcoy to " +
        "continue. If nothing is touched, what you entered is cleared after a few minutes."
    open val overlayTitle = "Another app is covering Seedcoy"
    open val overlayText = "Seedcoy ignores your taps while it's there. Close it, or turn off apps such as screen dimmers or chat " +
        "bubbles, then try again. If you don't know which app it is, don't enter your seed phrase."
    open val debuggingTitle = "USB or wireless debugging is on"
    open val openDeveloperOptions = "Open Developer options"
    open val hide = "Hide"
    open val openSettings = "Open settings"
    open val accessibilityTitle = "Accessibility is on"
    open val accessibilityText = "A screen reader or similar feature is on (TalkBack, Select to Speak, VoiceOver). It may read the " +
        "words aloud, even while they're hidden (each key and suggestion is spoken), and each key of a password. " +
        "If you don't need it now, turn it off before you enter a seed phrase."
    open val accessAppsTitle = "Apps that can read your screen"

    // Inputs (Inputs.kt)
    open val howManyWords = "How many words?"
    open val wrongWordTapIt = "A wrong word? Tap it to type it again."
    open val alreadyAWord = "That's already a word. If it's yours, tap it below; if not, go on typing."
    open val keepIt = "Keep it"
    open val tapTypeWord = "type this word"
    open val typingHere = "typing here"
    open val typeHere = "type here"
    open val show = "Show"
    open val showWords = "Show words"
    open val hideWords = "Hide words"

    // Keyboards (Keyboards.kt)
    open val keyDelete = "Delete"
    open val keyShift = "Shift"
    open val keyShiftOnce = "on, for the next letter"
    open val keyCapsLock = "caps lock"
    open val keyLetters = "Letters"
    open val keyDigits = "Digits and symbols"
    open val keyMoreSymbols = "More symbols"
    open val keyAccents = "Accented letters"
    open val keySpace = "Space"
    open val keySpaceLabel = "space"
    open val keyShiftOff = "off"

    // Safety advice (SafetyAdvice.kt)
    open val beforeYouStart = "Before you start"
    open val howCareful = "How careful do you want to be?"
    open val levelOff = "Off"
    open val noAdvice = "No advice"
    open val noAdviceText = "Only the warnings about what's wrong right now."
    open val less = "Less"
    open val learnMore = "Learn more"
    open val adviceSparePhoneMore = "Every other app on a phone is a way in: one that's malware can read what you type, or send it out later. A " +
        "factory-reset phone with nothing else installed has none of them. Copy Seedcoy over by USB or SD card and check " +
        "it first, never connect the phone to Wi-Fi or mobile data, and factory-reset it again before you give it away."
    open val adviceDiceMore = "For each of the 8 words: toss a coin 11 times (or roll a die: even counts as heads). Add up the heads' values: the " +
        "1st toss is worth 1024, then 512, 256, 128, 64, 32, 16, 8, 4, 2 and 1. Add 1, and look up that line of the BIP39 " +
        "English word list (print it beforehand). If a word comes up twice, toss again for it. Write the words in lower " +
        "case with one space between them: about 88 bits, and no app had a hand in it."
    open val adviceRestartMore = "Some malware doesn't survive a restart, so whatever it caught never gets out. Closing Seedcoy ends it, so even the " +
        "copies in memory that clearing can't reach are gone."
    open val adviceGenuineTitleHigh = "Make sure your Seedcoy is genuine"
    open val adviceGenuineTitle = "Install Seedcoy from its official page"
    open val adviceGenuineBuild = "Build it yourself from the release tag, or compare the app file's SHA-256 with the one from the " +
        "release's official build, and check its signing certificate."
    open val adviceGenuineCert = "Install it only from its official release page, and check its signing certificate."
    open val adviceGenuineOfficial = "Install it only from its official release page, never from a link someone sent you."
    open val adviceGenuineMore = "A fake Seedcoy can look exactly like this one and send your seed phrase to someone, and nothing inside an " +
        "app can tell you which one you have. The README says how to check the certificate (seedcoy.py " +
        "apk-cert, or apksigner) and how to rebuild the app or compare it with the official build."
    open val adviceOfflineTitle = "Go offline first"
    open val adviceOfflineText = "Turn on airplane mode, and check that Wi-Fi and Bluetooth go off with it: they can stay on in airplane mode."
    open val adviceOfflineMore = "Seedcoy itself can't go online, but other apps on this phone can. If one of them is malware, it could send " +
        "your seed phrase or password out the moment you type it. Offline, nothing on the phone can send " +
        "anything while you work."
    open val adviceSparePhoneTitle = "Use a spare phone"
    open val adviceSparePhoneTitleLow = "Safest on a spare phone"
    open val adviceSparePhoneLow = "If you have one, a factory-reset spare phone is safest."
    open val adviceDiceTitle = "Make your password first"
    open val adviceDiceText = "Before you mask, make an 8-word password with coins or dice and write it down twice. Seedcoy asks for " +
        "it only after the phrase, and clears everything if left untouched for a few minutes."
    open val advicePrivateTitle = "Only do this in private"
    open val adviceRestartTitle = "Restart the phone afterwards"
    open val adviceRiskText = "There's no warranty, and it's up to you to make sure this phone is free of malware."
    open val adviceRiskMore = "Seedcoy is free software under the GPL, provided as is. It can only guard its own window: an app with " +
        "control of the phone (malware with accessibility or root access, or a computer with USB debugging) can " +
        "still see what you type. Keep another copy of your seed phrase until you've unmasked the masked one once."
    open val adviceOwnWordsTitle = "Type your own 8 words"
    open val adviceOwnWordsText = "At your safety level, use the 8 words you made with coins or dice, not a suggested password: a suggestion is " +
        "only as trustworthy as the app that made it."
    open val adviceCheckTitle = "Check what you wrote"
    open val adviceCheckText = "Tap Check what I wrote and type your written copy back in: it's compared word by word, " +
        "and then the check code."
    open val adviceCodeTitle = "Add the check code to the password's copies"
    open val adviceApartTitle = "Keep the password apart"
    open val adviceUnmaskOnceTitle = "Unmask it once"
    open val adviceUnmaskOnceText = "Clear everything, then Unmask a phrase from your written copies, and compare every word with your real " +
        "seed phrase: the result says what to do then. Compare the second copy of the words and of the password with " +
        "the first."
    open val adviceComputerTitle = "Unmask it on a computer too"
    open val adviceComputerText = "On an offline computer, python3 -I seedcoy.py unmask must give your real seed phrase. That rules out a " +
        "tampered app that masked with something only it could undo."
    open val adviceDecoyTitle = "Set up the decoy"
    open val adviceDecoyText = "Read the masked phrase's first receiving address on a spare hardware wallet or offline device, " +
        "and send it a small amount you can afford to lose, never from your main wallet: payments are public, and it would " +
        "lead to your real funds. No spare device? An empty wallet is fine too. Never keep the masked phrase in a wallet " +
        "app on an online device. If the decoy is ever emptied, your masked phrase was found."
    open val adviceTwoCopiesTitle = "Two copies of the masked phrase"
    open val adviceTwoCopiesText = "Keep them in two different places, on metal if you can."
    open val adviceDestroyTitle = "Destroy what you don't need"
    open val adviceHeirTitle = "Fill in the heir sheet"
    open val adviceThenRestartTitle = "Then restart the phone"

    // Safety levels (SafetyLevel.kt)
    open val levelBasic = "Basic"
    open val levelBasicText = "Its advice guards against a found masked phrase, a forgotten password, a mistake in what you wrote and a dead " +
        "phone. Assumes this phone and Seedcoy are trustworthy."
    open val levelCareful = "Careful"
    open val levelCarefulText = "Its advice also guards against snooping apps on this phone and people around you. Assumes Seedcoy is genuine."
    open val levelParanoid = "Paranoid"
    open val levelParanoidText = "Its advice also guards against a fake or tampered Seedcoy and a password the app could have rigged. Assumes " +
        "your computer can be kept offline."
    open val levelMaximum = "Maximum"
    open val levelMaximumText = "Its advice also guards against losing a whole place (fire, flood), Seedcoy disappearing, and mistakes noticed " +
        "only years later. Assumes you'll rehearse the recovery."
    open val aboutPassphraseTitle = "BIP39 passphrase"
    open val aboutProtectsText = "No network permission, no text fields (its own keyboards), no clipboard, no backups; " +
        "on Android, no screenshots or screen recording. iOS doesn't let apps block screenshots: Seedcoy hides its " +
        "screen while it's being recorded or mirrored, and when you leave it. Leaving the app clears everything, and so " +
        "do a few minutes without a touch. A phone with malware on it can still see what you type: use a phone you " +
        "trust, offline."
    open val aboutOtherAppsText = "Seedcoy can only guard its own window. On Android 12 and later it hides other apps' " +
        "overlays while it's on screen; on every version it ignores taps that come through another app's window, and " +
        "says so. It names the installed apps that have accessibility access (they can read the screen and tap for " +
        "you), warns when USB or wireless debugging is on (a paired computer can read the screen and replace the app), " +
        "and covers its screen when another window is in front of it. Nothing inside an app can tell a fake Seedcoy " +
        "from the real one: install it only from its official release page."
    open val aboutPrivacyText = "Seedcoy has no network permission, no analytics, no crash reports, no account and no " +
        "ads. It saves nothing: not your phrases, not your password, not your settings. The safety level resets each " +
        "time it opens. The two links below open in your browser, only when you tap them."

    // With numbers or choices: whole sentences, so a translation can order and inflect them its own way.

    open fun idleCleared(minutes: Long) = "Seedcoy cleared what you entered: nothing was touched for $minutes minutes. " +
        "The same phrase and password give the same words again."
    open fun staysText(masking: Boolean, minutes: Long) =
        "Leaving Seedcoy clears it, even for a call or when the screen goes off, and so do $minutes minutes without a " +
            "touch. " + if (masking) {
                "If that happens, mask again with the password you wrote down (Type my own instead, not a new " +
                    "suggestion): you get the same words and the same check code."
            } else {
                "If that happens, unmask again: you get the same words."
            }
    open fun homeFooter(format: String) = "Format $format · beta · free and open source"
    open fun formatTitle(format: String) = "Format $format"
    open fun aboutVersionLine(version: String?, format: String) =
        listOfNotNull(version?.let { "Version $it" }, "beta", "format $format").joinToString(" · ")
    open fun stepLabel(step: Int, steps: Int) = "STEP $step OF $steps"
    open fun stepSpoken(step: Int, steps: Int, title: String) = "Step $step of $steps: $title"
    open fun minutes(n: Int) = if (n == 1) "1 minute" else "$n minutes"

    /** For a screen reader: word [n], and the word itself unless it's hidden ([word] null). */
    open fun wordSpoken(n: Int, word: String?) = if (word == null) "word $n, hidden" else "word $n, $word"
    open fun wordTyping(n: Int, typed: String) = "word $n, typing, " + typed.ifEmpty { "empty" }
    open fun wordTypingHidden(n: Int, letters: Int) = "word $n, typing, " + (if (letters == 1) "1 letter" else "$letters letters") + ", hidden"
    open fun wordEmpty(n: Int) = "word $n, empty"
    open fun passwordWordSpoken(n: Int, word: String) = "password word $n, $word"
    open fun wordCount(n: Int) = "$n words"
    open fun wordsOf(done: Int, count: Int) = "$done of $count"
    open fun typingAgain(n: Int) = "Typing word $n again"
    open fun charactersHidden(n: Int) = if (n == 1) "1 character, hidden" else "$n characters, hidden"

    /** "Word 3", "Words 2 and 5", "Words 1, 4 and 6": positions only, never the words. */
    open fun positions(at: List<Int>): String = when (at.size) {
        1 -> "Word ${at[0]}"
        else -> "Words ${at.dropLast(1).joinToString(", ")} and ${at.last()}"
    }

    /** Why the typed phrase isn't valid; positions only, never a word. */
    open fun phraseError(e: SeedcoyException) = when (e) {
        is SeedcoyException.BadWordCount -> "A phrase has 12, 15, 18, 21 or 24 words, not ${e.count}."
        is SeedcoyException.UnknownWord -> "Word ${e.position} isn't in the BIP39 ${e.list.name} list."
        is SeedcoyException.BadChecksum ->
            "The words are all BIP39 words, but the phrase's checksum doesn't match: one of them is wrong."
        is SeedcoyException.EmptyPassword -> "The password is empty."
    }
    open fun phraseErrorRetype(error: String) = "$error Tap a word to retype it."

    open fun reviewWhyCheckText(odds: Int, count: Int, masking: Boolean) =
        "The checksum catches most typos, but a wrong word that's another valid word gets through about once in " +
            "$odds times with $count words, and nothing after this step would notice: " +
            (if (masking) "the masked phrase would hide the wrong seed." else "you'd get a wrong phrase, with no error.")
    open fun suggestedIntro(n: Int) = "Seedcoy picked $n words at random. They're the password: the only way back to your seed."
    open fun writePasswordText(format: String) =
        "On paper, twice, labelled \"Seedcoy $format password\", away from the masked phrase; masking adds a check code " +
            "to it. The label stops anyone, you included, from taking it for a seed phrase. Nobody can recover it, not " +
            "even Seedcoy."
    open fun suggestedHidden(n: Int) = "Suggested password · $n words, hidden"
    open fun techRatedScale(min: Int, strong: Int) = "Weak < $min bits ≤ fair; strong from $strong bits, for random words only."
    open fun sharedWords(at: List<Int>) =
        "${positions(at)} of the password ${if (at.size == 1) "is" else "are"} also in your seed phrase. Whoever " +
            "guesses the password is helped by every word they can see: pick other words."
    open fun offListWords(at: List<Int>) =
        "${positions(at)} ${if (at.size == 1) "isn't a word" else "aren't words"} from the BIP39 list. A suggested " +
            "password is made only of list words: check against your copy."
    open fun bitsRandom(bits: Int) = "about $bits bits, made at random"
    open fun bitsDice(bits: Int) = "about $bits bits, if you made the words with coins or dice"
    open fun bitsAtMost(bits: Int) = "about $bits bits at most, and less if it's a quote, a lyric, a saying or a name: " +
        "those are tried first. Only random words (coins, dice or the suggestion) are rated strong."
    open fun bitsFair(bits: Int) = "about $bits bits at most, and less if it's a quote, a lyric, a saying or a name: " +
        "those are tried first. 8 words made with coins or dice give 88."
    open fun bitsWeak(bits: Int) =
        "about $bits bits at most. Someone who finds the masked phrase can try passwords like this by the billion."
    open fun errorCouldntFinish(error: String) = "Couldn't finish ($error), most likely for lack of memory. Close Seedcoy, " +
        "open it again and retry; if it fails again, use another phone or seedcoy.py on a computer."

    open fun resultSummary(masking: Boolean, n: Int, format: String) =
        if (masking) "Masked: $n words, Seedcoy $format" else "Unmasked: $n words"
    open fun checkWithoutAppText(masking: Boolean) =
        "On an offline computer, with the same password, it gives back " +
            (if (masking) "your seed phrase." else "the masked phrase.") +
            " It asks for the words and the password without echo."
    open fun writeMaskedText(format: String) =
        "On paper or metal, away from the password, with no label: nothing that says Seedcoy or hints at a password. " +
            "To anyone else it's an ordinary wallet's seed phrase. The version ($format) and the check code go on the " +
            "password's copies and the heir sheet instead."
    open fun checkCodeText(format: String) = "Write it on the password's copies and the heir sheet, after \"Seedcoy " +
        "$format\", never with the masked words: there it would show they're masked. Unmasking, it catches a " +
        "mistyped password or word."
    open fun checkCodeSpoken(code: String) = "check code, " + code.toList().joinToString(" ")
    open fun wordListLine(list: String) = "Word list: $list"
    open fun unsupportedText(limitMb: Int, needMb: Int) = "Masking and unmasking need $needMb MB of memory at once, " +
        "and this phone gives each app at most $limitMb MB, however much memory it has in all. Use another phone (one " +
        "with 3 GB of memory or more usually works), or seedcoy.py on an offline computer: the heir sheet " +
        "(HEIR-SHEET.md, section 5) gives the steps."
    open fun qListText(typed: Int, list: String) = "Changing to $list clears the " +
        (if (typed == 1) "word" else "$typed words") + " typed so far: a word of one list isn't a word of another."
    open fun qCountTitle(count: Int) = "Change to $count words?"
    open fun qCountText(count: Int, dropped: Int) = "Words 1 to $count stay. " +
        (if (dropped == 1) "The word after them is" else "The $dropped words after them are") + " cleared."
    open fun nextSteps(level: String) = "Next steps · $level level"
    open fun doneText(canClose: Boolean) = "Done clears everything here. " + if (canClose) {
        "Close Seedcoy (✕) also ends the app, then restart the phone before it goes back online: some malware " +
            "doesn't survive a restart."
    } else {
        "Then restart the phone before it goes back online: some malware doesn't survive a restart."
    }
    open fun copyDiffers(at: List<Int>) = "Your copy differs at word ${at.joinToString(", ")}. Tap the word to retype " +
        "it, or correct your paper if it's wrong there."
    open fun techKey(format: String, t: Int, mib: Int, p: Int, bytes: Int) =
        "Key: Argon2id of the NFKD password, salt \"seedcoy-$format-salt\", t $t, $mib MiB, p $p, $bytes bytes."
    open fun techRounds(rounds: Int) = "Then $rounds rounds of an HMAC-SHA256 Feistel network over the entropy (128 to 256 bits)."

    /** "Wi-Fi", "Bluetooth", "Wi-Fi and Bluetooth": what's on although airplane mode is. */
    open fun radios(wifi: Boolean, bluetooth: Boolean) =
        listOfNotNull("Wi-Fi".takeIf { wifi }, "Bluetooth".takeIf { bluetooth }).joinToString(" and ")
    private fun isAre(wifi: Boolean, bluetooth: Boolean) = if (wifi && bluetooth) "are" else "is"
    open fun airplaneOnText(canClose: Boolean) =
        "Wi-Fi and Bluetooth are off too, so other apps can't send out what you type or see here." +
            (if (canClose) " When you're done, close Seedcoy (✕) and restart" else " When you're done, restart") +
            " the phone before turning airplane mode off: some malware doesn't survive a restart."
    open fun airplaneOnBut(wifi: Boolean, bluetooth: Boolean) =
        "Airplane mode is on, but ${radios(wifi, bluetooth)} ${isAre(wifi, bluetooth)} on"
    open fun radiosStillOnTitle(wifi: Boolean, bluetooth: Boolean) =
        "${radios(wifi, bluetooth)} ${isAre(wifi, bluetooth)} still on"
    open fun onlineText(airplane: Boolean) = "Another app on this phone could send out what you type or see here. " +
        (if (!airplane) "Turn airplane mode on before you go on" else "Turn it off before you go on") +
        ", in the quick settings (swipe down from the top): opening the Settings app clears what you entered."
    open fun clearsWhatYouEntered(action: String) = "$action (clears what you entered)"
    open fun debuggingText(canMirror: Boolean) =
        "A computer this phone was ever allowed to debug can swap Seedcoy for a look-alike, read the screen as text, " +
            "words included, and tap for you" +
            (if (canMirror) "; on this Android version it can mirror the screen too" else "") +
            ". Don't enter a real seed phrase while it's on: in Developer options, turn off USB and Wireless " +
            "debugging, and tap Revoke USB debugging authorizations."
    open fun accessAppsText(names: List<String>, one: Boolean, hidesFromNonTools: Boolean) =
        "${names.joinToString(", ")} ${if (one) "has" else "have"} accessibility access, which lets an app read the " +
            "screen and see what you tap. " +
            (if (one) "It isn't part of Android, whatever its name says: it was"
            else "None of them is part of Android, whatever the names say: they were") +
            " installed on this phone, and malware often names itself after TalkBack or Google. Turn " +
            (if (one) "it" else "every one") + " off in Settings › Accessibility before you enter your seed phrase." +
            if (hidesFromNonTools) " Seedcoy hides its screen from apps that aren't accessibility tools, but a " +
                "malicious app can pretend to be one." else " On this Android version, Seedcoy can't hide its screen from them."

    open fun qCloseText(shown: Boolean, masking: Boolean) =
        "Everything you typed or saw is cleared, and Seedcoy ends." +
            (if (shown) " The ${if (masking) "masked" else "unmasked"} phrase goes too: if you need it, write it down first." else "") +
            "\n\nThen restart the phone before it goes back online: some malware doesn't survive a restart."
    open fun qSettingsText(result: Boolean) =
        "Opening Settings leaves Seedcoy, which clears everything you entered" +
            (if (result) " and the result on screen" else "") + ". None of it is kept anywhere."
    open fun qLinkText(clears: Boolean, address: String) =
        "The page opens in your browser. Opening it leaves Seedcoy" +
            (if (clears) ", which clears everything you entered" else "") +
            ". The page needs the internet: on a phone you keep offline, open $address on another device instead."
    open fun qWeakText(detail: String?) =
        "This password has ${detail ?: "no strength at all."} The masked phrase is only as safe as the password. A " +
            "suggested one has 88 bits: for that, tap Stay, then Suggest a strong password instead under the meter. " +
            "Mask with this one anyway?"
    open fun qClearWordsText(n: Int, masking: Boolean): String {
        val what = when (n) {
            0 -> "the letters you typed"
            1 -> "the word you typed"
            else -> "the $n words you typed"
        }
        return "Going back to the start clears $what. " + (if (n == 1) "It isn't" else "They aren't") +
            " kept anywhere: to " + (if (masking) "mask your seed phrase" else "unmask the phrase") +
            ", you'll have to type " + (if (n == 1) "it" else "them") + " again."
    }
    open fun qOwnText(diceWords: Boolean) = "The suggested password is cleared: cross out any copy you wrote. " +
        if (diceWords) "Type the 8 words you made with coins or dice."
        else "Passwords people make up are easy to guess: pick one nobody could, or 8 words with coins or dice " +
            "(the Paranoid level explains how)."
    open fun qSuggestDiceText(typed: Boolean) = "At your safety level, use 8 words you made with coins or dice: a " +
        "suggestion is only as trustworthy as this copy of Seedcoy, and a tampered one could suggest words its author " +
        "knows." + if (typed) " What you typed is cleared." else ""
    open fun qClearPasswordText(suggested: Boolean) =
        "Going back to the words clears the password. It isn't kept anywhere: you'll have to type it again." +
            if (suggested) " If you've written the suggested password down, cross that copy out: the next one will be different." else ""
    open fun qClearCopyText(masking: Boolean) =
        "Going back to the result clears the words of your copy typed so far. The " +
            "${if (masking) "masked" else "unmasked"} phrase stays."

    open fun levelExplained(summary: String?, diceWords: Boolean) =
        (summary?.plus(" Each level includes the advice of the ones before it.") ?: noAdviceText) +
            " The level only changes the advice: Seedcoy masks and unmasks the same way at every level and never " +
            "blocks anything." +
            (if (diceWords) " At this level it treats a password of words from the list as made with coins or dice." else "") +
            " SAFETY-LEVELS.md in Seedcoy's repository is the printable version."
    open fun adviceSparePhoneText(neverOnline: Boolean) = "A factory-reset phone with nothing else installed, used " +
        "only for this" + if (neverOnline) ", that never goes online again." else "."
    open fun advicePrivateText(fewerApps: Boolean) =
        "When you type or show a seed phrase, make sure nobody, and no camera, can see the screen" +
            if (fewerApps) ", and turn off accessibility apps, screen dimmers, blue-light filters and chat bubbles " +
                "you don't need: they can see or cover Seedcoy's screen." else "."
    open fun adviceRestartText(canClose: Boolean) =
        (if (canClose) "When you're done, close Seedcoy (✕), then restart" else "When you're done, restart") +
            " the phone before it goes back online."
    open fun adviceCodeText(format: String) = "On every copy of the password, after \"Seedcoy $format\", and on " +
        "the heir sheet: never with the masked words. Unmasking with it catches a mistyped password or word."
    open fun adviceApartText(apart: Boolean) =
        "Write the password down twice and keep both copies away from the masked phrase" +
            if (apart) ", in two different places." else "."
    open fun adviceDestroyText(afterUnmasking: Boolean) =
        "Destroy every copy of the real seed phrase you no longer need" +
            if (afterUnmasking) ", but only after you've unmasked the masked one." else "."
    open fun adviceHeirText(twoMedia: Boolean) =
        "HEIR-SHEET.md in Seedcoy's repository: what your heirs need to know to unmask the phrase, with no secret " +
            "on it" + if (twoMedia) ". Keep seedcoy.py with it, on two media." else "."
    open fun adviceThenRestartText(canClose: Boolean) =
        (if (canClose) "Close Seedcoy (✕) and restart" else "Restart") + " the phone before it goes back online."
}

/** Translations by language code ("de", "sr"…): none yet. Each is a [Texts] subclass. */
internal val TRANSLATIONS: Map<String, () -> Texts> = emptyMap()

/** The texts in the phone's language, or English. Read once: the app follows the language it started in. */
internal val T: Texts by lazy { TRANSLATIONS[systemLanguage()]?.invoke() ?: Texts() }
