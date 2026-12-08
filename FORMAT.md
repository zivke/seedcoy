<!--
SPDX-License-Identifier: 0BSD
Copyright (C) 2026 zivke
-->

# Seedcoy format, v1

This file describes how Seedcoy turns a BIP39 seed phrase into another BIP39 seed phrase, precisely enough to
write an independent implementation. With the vectors in `vectors/`, it's all you need to unmask a phrase without
Seedcoy. Like `tools/seedcoy.py` and the vector files, it's under the BSD Zero Clause license (`0BSD`): anyone can
implement it, in any program, under any license.

## 1. In one sentence

The phrase's entropy goes through a 4-round Feistel network keyed by Argon2id of the password, and the result is
written out as a BIP39 phrase again, with its checksum recomputed. Same length in, same length out.

## 2. Definitions

```
words      = a BIP39 phrase in the English list, 12, 15, 18, 21 or 24 words
E          = its entropy, n = 16, 20, 24, 28 or 32 bytes (the words' 11-bit indexes, without the
             checksum bits; the checksum must be valid on input)
h          = n / 2                       (8, 10, 12, 14 or 16 bytes)

P          = UTF-8(NFKD(password)), at least 1 byte
K          = Argon2id(password = P, salt = ASCII "seedcoy-v1-salt" (15 bytes),
                      t = 3, m = 65536 KiB, p = 1, version 0x13, output 32 bytes,
                      no secret, no associated data)

F(i, X)    = first h bytes of HMAC-SHA256(key = K,
                                          message = ASCII "seedcoy-v1-round" ‖ byte(n) ‖ byte(i) ‖ X)
             for round i = 0, 1, 2, 3 and X of h bytes
```

`byte(v)` is one byte with the value v. The message is 16 + 1 + 1 + h bytes.

## 3. Mask

```
L, R = E[0 : h], E[h : n]
for i in 0, 1, 2, 3:
    L, R = R, L ⊕ F(i, R)
M = L ‖ R
masked words = BIP39 words of M (checksum = first n/4 bits of SHA-256(M), as BIP39 always does)
```

## 4. Unmask

```
L, R = M[0 : h], M[h : n]
for i in 3, 2, 1, 0:
    L, R = R ⊕ F(i, L), L
E = L ‖ R
words = BIP39 words of E
```

Each round is undone by the matching step of section 4, in reverse order, so unmask(mask(E)) = E for every E and
every password.

## 5. Properties a user must know

- **Every password unmasks every phrase.** There is no check value: a wrong password, or a phrase that was never
  masked, gives another valid BIP39 phrase. The only way to tell the right one is to recognise its wallet (its
  first address, or its balance). That's also what makes the masked phrase deniable: it is a normal seed phrase,
  and its wallet can hold a small decoy amount.
- **The length shows.** A 24-word phrase masks to 24 words.
- **The salt is fixed.** Nothing but the words is ever stored, so there's nowhere to keep a random salt. Someone
  can therefore precompute Argon2id for a list of passwords once and try it against every Seedcoy phrase. The
  password has to be strong on its own: the app suggests 8 random BIP39 words (88 bits).
- **One password for several phrases** is safe: the Feistel network is a keyed permutation, so masked phrases
  reveal only whether two real phrases are the same, not how they relate (unlike XOR with a keystream).
- **The BIP39 passphrase** (the "25th word") is independent of all this. If the real wallet uses one, it's still
  needed after unmasking.

## 6. Parameters are fixed by the version

`v1` fixes everything above; nothing is stored next to the words. A future version would use other labels
(`seedcoy-v2-…`), so a v1 phrase can never be unmasked by v2 code by mistake. Since the masked phrase carries no
version, the user has to know which version masked it; Seedcoy's apps and `seedcoy.py` say "v1" wherever they
show a masked phrase. They advise writing it on the password's copies and on the heir sheet, never next to the
masked words: a label there would tell whoever finds them that they're masked, and the decoy would fool nobody.

## 7. Vectors

- `vectors/bip39-vectors.tsv`: entropy and words, from the BIP39 reference vectors (Trezor's `vectors.json`).
- `vectors/argon2-vectors.tsv`: Argon2id at small and at v1 parameters, including RFC 9106 section 5.3, and 48
  rows of random parameters and inputs (lanes, passes, odd memory sizes, tag lengths, secrets, associated data),
  for implementations that bring their own Argon2id.
- `vectors/hash-vectors.tsv`: SHA-256, HMAC-SHA256 and BLAKE2b at lengths around every block boundary, for
  implementations that bring their own hashes.
- `vectors/feistel-vectors.tsv`: K, E and M for every length, no Argon2id (fast).
- `vectors/seedcoy-v1-vectors.tsv`: password (as typed, before NFKD), words, K and masked words.

All are made by `tools/seedcoy.py vectors`, and checked by the Kotlin tests and `tools/test_seedcoy.py`.

## 8. Notes for a future version

v1 doesn't change. If a v2 is ever made (new labels, `seedcoy-v2-…`, section 6), these are worth weighing:

- **More memory for Argon2id.** v1's 64 MiB, t = 3 runs once per mask or unmask, so the user waits a second. Each
  guess costs an attacker the same, and with the fixed salt (section 5) one computation serves against every
  Seedcoy phrase. 256 MiB would make every guess four times as dear for a second or two more on the phone; phones
  from about 2018 on have the memory. It matters for passwords people make up, not for the suggested 88-bit one.
- **Other BIP39 word lists.** v1 reads English only. Another list changes the words, not the entropy, so the
  Feistel network wouldn't change, but which list a phrase is in has to be known: a version, or a label per list.

Anything that changes what an existing v1 phrase unmasks to is a new version, never a change to v1.
