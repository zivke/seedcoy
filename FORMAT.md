<!--
SPDX-License-Identifier: 0BSD
Copyright (C) 2026 zivke
-->

# Seedcoy format, v2

This file describes how Seedcoy turns a BIP39 seed phrase into another BIP39 seed phrase, precisely enough to
write an independent implementation. With the vectors in `vectors/`, it's all you need to unmask a phrase without
Seedcoy. Like `tools/seedcoy.py` and the vector files, it's under the BSD Zero Clause license (`0BSD`): anyone can
implement it, in any program, under any license.

There is one version, **v2**. v1 was the beta builds' format (64 MiB, English only, no check code), withdrawn
before the first release; its labels (`seedcoy-v1-…`) are never reused.

## 1. In one sentence

The phrase's entropy goes through a 4-round Feistel network keyed by Argon2id of the password, and the result is
written out as a BIP39 phrase again, in the same word list, with its checksum recomputed. Same length in, same
length out. v2 also gives a 4-character check code, written with the password, that tells a wrong password or word
from the right one.

## 2. Definitions

```
words      = a BIP39 phrase, 12, 15, 18, 21 or 24 words, in one of the lists of section 7
E          = its entropy, n = 16, 20, 24, 28 or 32 bytes (the words' 11-bit indexes, without the
             checksum bits; the checksum must be valid on input)
h          = n / 2                       (8, 10, 12, 14 or 16 bytes)

N          = NFKD(password)
P          = UTF-8(lower(join(" ", words of N)))  if N is a word password (below)
             UTF-8(N)                           otherwise; at least 1 byte
K          = Argon2id(password = P, salt = ASCII "seedcoy-v2-salt" (15 bytes),
                      t = 3, m = 262144 KiB (256 MiB), p = 1, version 0x13, output 32 bytes,
                      no secret, no associated data)

F(i, X)    = first h bytes of HMAC-SHA256(key = K,
                                          message = ASCII "seedcoy-v2-round" ‖ byte(n) ‖ byte(i) ‖ X)
             for round i = 0, 1, 2, 3 and X of h bytes
```

`byte(v)` is one byte with the value v. The message is 16 + 1 + 1 + h bytes.

A **word password** is N made only of the letters `A`–`Z`, `a`–`z` and spaces (U+0020), with at least two words
(runs of letters). Its words are joined with single spaces, with none at either end, and put in lower case: "Angry  CRATER lizard "
and "angry crater lizard" give the same P. Writing a password down loses its capitals and
spacing more often than anything else, and a phrase of words has little to lose from them. Any other N (one word,
a digit, a symbol, an accent, any other space character) is P as it is: every character counts. The app says so when
it reads a password as a word password.

## 3. Mask

```
L, R = E[0 : h], E[h : n]
for i in 0, 1, 2, 3:
    L, R = R, L ⊕ F(i, R)
M = L ‖ R
masked words = BIP39 words of M, in the phrase's own list (checksum = first n/4 bits of SHA-256(M),
               as BIP39 always does)
C = the check code of M (section 5)
```

## 4. Unmask

```
M = the masked words' entropy
if the user has C: compute it (section 5); if it differs, stop: show nothing
L, R = M[0 : h], M[h : n]
for i in 3, 2, 1, 0:
    L, R = R ⊕ F(i, L), L
E = L ‖ R
words = BIP39 words of E, in the masked words' list
```

Each round is undone by the matching step of section 4, in reverse order, so unmask(mask(E)) = E for every E and
every password.

## 5. Check code (v2)

```
C = the first 20 bits of HMAC-SHA256(key = K, message = ASCII "seedcoy-v2-check" ‖ byte(n) ‖ M),
    as 4 characters, 5 bits each, most significant first, of "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
```

That alphabet is Crockford's base 32: no I, L, O or U. Reading a code, ignore case, spaces and dashes, and read
O as 0 and I or L as 1.

C belongs on the password's copies and on the heir sheet, **never next to the masked words**: there it would mark
them as masked, and the decoy would fool nobody. It doesn't help an attacker who has only the masked words, and
little more one who has both: a wallet's addresses already tell a right password from a wrong one, and deriving
them costs far less than Argon2id. The code still adds one thing: it confirms a guess even where the wallet
couldn't, if the wallet also has a BIP39 passphrase, uses an unusual derivation, or was emptied. That's one more
reason to keep it away from the masked words. A typo in the code looks like a wrong password.

C is optional: whoever has only the password and the masked words unmasks without it, and checks the wallet.

## 6. Parameters are fixed by the version

`v2` fixes everything above: the memory, the three labels (`seedcoy-v2-salt`, `-round`, `-check`), the lists, NFKD,
the word-password rule.
Nothing is stored next to the words, and the masked phrase carries no version, so the user has to know which
version masked it: Seedcoy's apps and `seedcoy.py` show it wherever they show a masked phrase, and advise writing
it on the password's copies and the heir sheet, with the check code, never next to the masked words. A future
version would use other labels (`seedcoy-v3-…`), so a v2 phrase can never be unmasked by its code by mistake: it
would give another valid phrase, and a check code that doesn't match.

## 7. Word lists

v2 reads and writes BIP39's English, Czech, French, Italian, Portuguese and Spanish lists, word for word as
published in `bitcoin/bips` (`bip-0039/<language>.txt`, NFKD). A masked phrase is in the same list as the real
one; which list doesn't enter the math, only the words.

Seedcoy types words on an a–z keypad, without accents: a word is found by its letters with every combining mark
removed (NFKD, then drop U+0300–U+036F; "éléphant" is typed `elephant`). This is unique within each of the six
lists, and so are the first four letters, as BIP39 intends. The words Seedcoy shows are the list's own, with their
accents. The other BIP39 lists (Chinese, Japanese, Korean) aren't typed with letters, and aren't read.

The list isn't stored either. An implementation finds it from the words: the lists that have every word and
in which the checksum is valid. English and French share 123 words, so a phrase can rarely fit both (about one in
sixteen of the phrases made only of those words, for 12 words); then it asks.

## 8. Properties a user must know

- **Every password unmasks every phrase.** A wrong password, or a phrase that was never masked, gives another
  valid BIP39 phrase. With the check code, Seedcoy tells it apart before showing anything; without it, the only way
  to tell the right one is to recognise its wallet (its first address, or its balance). That's also what makes the
  masked phrase deniable: it is a normal seed phrase, and its wallet can hold a small decoy amount.
- **The length shows.** A 24-word phrase masks to 24 words, in the same list.
- **The salt is fixed, and that can't be fixed.** A random salt has to be stored somewhere. Next to the words it
  would mark them as masked; on the password's copy it would make the password useless without that copy, and a
  password that's only remembered couldn't unmask. So every Seedcoy user shares one salt per version, and Argon2id
  slows each guess but gives no protection beyond the password's own: someone can compute it once for a list of
  passwords, a billion common ones say, and try them all against every Seedcoy phrase they ever find, at the cost
  of a wallet lookup each. A made-up password is as weak as the most likely guess it resembles, for every user at
  once. Only a password nobody can guess is safe: Seedcoy suggests 8 random BIP39 words (88 bits), which no list
  will hold. 256 MiB makes such a list dear to compute; it doesn't change this.
- **One password for several phrases** is safe: the Feistel network is a keyed permutation, so masked phrases
  reveal only whether two real phrases are the same, not how they relate (unlike XOR with a keystream).
- **The BIP39 passphrase** (the "25th word") is independent of all this. If the real wallet uses one, it's still
  needed after unmasking.

## 9. Vectors

- `vectors/bip39-vectors.tsv`: entropy and words, from the BIP39 reference vectors (Trezor's `vectors.json`).
- `vectors/wordlist-vectors.tsv`: entropy and words in each of the six lists, edge entropies included.
- `vectors/argon2-vectors.tsv`: Argon2id at small parameters, at 64 MiB (the apps' self-test) and at v2's, including
  RFC 9106 section 5.3,
  and 48 rows of random parameters and inputs (lanes, passes, odd memory sizes, tag lengths, secrets, associated
  data), for implementations that bring their own Argon2id.
- `vectors/hash-vectors.tsv`: SHA-256, HMAC-SHA256 and BLAKE2b at lengths around every block boundary, for
  implementations that bring their own hashes.
- `vectors/feistel-v2-vectors.tsv`: K, E, M and C for every length, no Argon2id (fast), and the apps' self-test
  (its K is the 64 MiB Argon2id row's).
- `vectors/seedcoy-v2-vectors.tsv`: list, password (as typed) and P, words, K, masked words and C.
- `vectors/nfkd-vectors.tsv`: every non-ASCII character the app's keyboard types, its NFKD in UTF-8 and that's
  SHA-256: the apps' self-test checks the platform's NFKD against it.

All are made by `tools/seedcoy.py vectors`, and checked by the Kotlin tests and `tools/test_seedcoy.py`.

## 10. Notes for a future version

v2 doesn't change. Anything that changes what an existing phrase unmasks to is a new version (new labels,
`seedcoy-v3-…`), never a change to one.

Ideas that need no new version, since the format already allows them:

- **A duress password.** Mask a second, small phrase with another password, so a second wallet can be given up
  under pressure. Only advice and a helper in the apps.
- **A self-checking suggested password.** A 9th word whose bits are a checksum of the 8 suggested ones, so a typo
  in the password itself is caught before Argon2id runs. Only how the apps suggest and read passwords.
