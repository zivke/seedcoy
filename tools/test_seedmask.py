#!/usr/bin/env python3
# SPDX-License-Identifier: 0BSD
# Copyright (C) 2026 zivke
"""Tests of seedmask.py against vectors/ (the same files the Kotlin tests use).

    python3 -W error tools/test_seedmask.py            # about 10 s
    SEEDMASK_SLOW=1 python3 tools/test_seedmask.py     # also the built-in Argon2id at v1 (a minute or two)
"""

import hashlib
import io
import os
import random
import sys
import unittest
from contextlib import redirect_stderr, redirect_stdout
from unittest import mock

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)
import seedmask as sm  # noqa: E402

SLOW = os.environ.get("SEEDMASK_SLOW") == "1"


def rows(name):
    return sm.read_tsv(ROOT, name)


class Bip39(unittest.TestCase):
    def test_wordlist_is_bip39_english(self):
        data = ("\n".join(sm.WORDLIST) + "\n").encode()
        self.assertEqual(hashlib.sha256(data).hexdigest(),
                         "2f5eed53a4727b4bf8880d8f3f199efc90e58503646d9ff8eff3a2ed3b24dbda")

    def test_reference_vectors(self):
        vs = rows("bip39-vectors.tsv")
        self.assertEqual(len(vs), 24)
        for e, w in vs:
            self.assertEqual(sm.entropy_to_words(bytes.fromhex(e)), w.split())
            self.assertEqual(sm.words_to_entropy(w.split()).hex(), e)

    def test_bad_phrases(self):
        good = "abandon " * 11 + "about"
        for bad in ("abandon " * 11 + "abandon", "abandon " * 10 + "about", "abandon " * 11 + "aboutt"):
            with self.assertRaises(ValueError):
                sm.words_to_entropy(bad.split())
        self.assertEqual(sm.words_to_entropy(good.split()), bytes(16))

    def test_error_names_position_not_word(self):
        with self.assertRaises(ValueError) as cm:
            sm.words_to_entropy(("abandon " * 11 + "secretword").split())
        self.assertIn("#12", str(cm.exception))
        self.assertNotIn("secretword", str(cm.exception))


class Argon2(unittest.TestCase):
    def test_vectors_with_package(self):
        for r in rows("argon2-vectors.tsv"):
            name, pw, salt, secret, ad = r[0], *(bytes.fromhex(x) for x in r[1:5])
            t, m, p, length, tag = int(r[5]), int(r[6]), int(r[7]), int(r[8]), r[9]
            with self.subTest(name):
                self.assertEqual(sm._argon2_general(pw, salt, t, m, p, length, secret, ad).hex(), tag)

    def test_rfc9106(self):
        self.assertEqual(rows("argon2-vectors.tsv")[0][9], sm.RFC9106_TAG)

    def test_builtin_small(self):
        for r in rows("argon2-vectors.tsv"):
            if r[7] != "1" or r[3] or r[4] or int(r[6]) > 1024:
                continue
            with self.subTest(r[0]):
                got = sm.argon2id_builtin(bytes.fromhex(r[1]), bytes.fromhex(r[2]), int(r[5]), int(r[6]), int(r[8]))
                self.assertEqual(got.hex(), r[9])

    @unittest.skipUnless(SLOW, "SEEDMASK_SLOW=1")
    def test_builtin_v1(self):
        r = next(r for r in rows("argon2-vectors.tsv") if r[0] == "v1")
        self.assertEqual(sm.argon2id_builtin(bytes.fromhex(r[1]), sm.SALT, 3, 65536, 32).hex(), r[9])

    def test_every_backend_agrees(self):
        pw = sm.password_bytes("backend check")
        keys = {}
        for name, kdf in sm.KDF_BACKENDS:
            if name == "built-in" and not SLOW:
                continue
            try:
                keys[name] = kdf(pw, sm.SALT)
            except sm._Unavailable:
                pass
        self.assertIn("cryptography", keys)
        self.assertEqual(len(set(keys.values())), 1, keys.keys())


class Feistel(unittest.TestCase):
    def test_vectors(self):
        vs = rows("feistel-vectors.tsv")
        self.assertEqual(len(vs), 30)
        for name, k, e, m in vs:
            with self.subTest(name):
                key, ent = bytes.fromhex(k), bytes.fromhex(e)
                self.assertEqual(sm.mask_entropy(ent, key).hex(), m)
                self.assertEqual(sm.unmask_entropy(bytes.fromhex(m), key), ent)

    def test_round_trip_random(self):
        rnd = random.Random(1)
        for _ in range(500):
            n = rnd.choice(sm.ENTROPY_LENGTHS)
            key, e = rnd.randbytes(32), rnd.randbytes(n)
            m = sm.mask_entropy(e, key)
            self.assertEqual(len(m), n)
            self.assertEqual(sm.unmask_entropy(m, key), e)

    def test_by_hand(self):
        """FORMAT.md sections 2 and 3 written out once more, without the module's helpers."""
        import hmac
        key, e = bytes(range(32)), bytes(range(100, 120))  # 15 words
        n, h = 20, 10
        left, right = e[:h], e[h:]
        for i in range(4):
            f = hmac.new(key, b"seedmask-v1-round" + bytes([n, i]) + right, "sha256").digest()[:h]
            left, right = right, bytes(a ^ b for a, b in zip(left, f))
        self.assertEqual(sm.mask_entropy(e, key), left + right)

    def test_one_bit_changes_everything(self):
        key, e = bytes(32), bytes(32)
        a = sm.mask_entropy(e, key)
        b = sm.mask_entropy(e[:31] + b"\x01", key)
        diff = sum(bin(x ^ y).count("1") for x, y in zip(a, b))
        self.assertGreater(diff, 80)  # about 128 of 256 expected

    def test_key_reuse_hides_xor(self):
        """Unlike XOR with a keystream, mask(a) ^ mask(b) isn't a ^ b."""
        key, a, b = bytes(32), bytes(16), b"\x01" + bytes(15)
        xa, xb = sm.mask_entropy(a, key), sm.mask_entropy(b, key)
        self.assertNotEqual(bytes(x ^ y for x, y in zip(xa, xb)), b)

    def test_lengths_are_domain_separated(self):
        """The same key on two lengths uses different round functions."""
        key = bytes(32)
        self.assertNotEqual(sm._f(key, 16, 0, bytes(8)), sm._f(key, 32, 0, bytes(16))[:8])

    def test_rejects_bad_lengths(self):
        for bad_e, bad_k in ((bytes(15), bytes(32)), (bytes(16), bytes(31)), (bytes(33), bytes(32))):
            with self.assertRaises(ValueError):
                sm.mask_entropy(bad_e, bad_k)
            with self.assertRaises(ValueError):
                sm.unmask_entropy(bad_e, bad_k)


class V1(unittest.TestCase):
    def test_vectors(self):
        vs = rows("seedmask-v1-vectors.tsv")
        self.assertGreaterEqual(len(vs), 10)
        for name, password, nfkd, words, key, masked in vs:
            with self.subTest(name):
                self.assertEqual(sm.password_bytes(password).hex(), nfkd)
                self.assertEqual(sm.derive_key(password).hex(), key)
                self.assertEqual(sm.mask(words.split(), password), masked.split())
                self.assertEqual(sm.unmask(masked.split(), password), words.split())
                self.assertEqual(len(masked.split()), len(words.split()))

    def test_nfkd_variants_share_a_key(self):
        vs = {r[0]: r for r in rows("seedmask-v1-vectors.tsv")}
        self.assertEqual(vs["nfkd-composed"][4], vs["nfkd-decomposed"][4])
        self.assertEqual(vs["nfkd-compat"][2], "five 1 A".encode().hex())

    def test_every_length_covered(self):
        counts = {len(r[3].split()) for r in rows("seedmask-v1-vectors.tsv")}
        counts |= {len(sm.entropy_to_words(bytes.fromhex(r[2]))) for r in rows("feistel-vectors.tsv")}
        self.assertEqual(counts, set(sm.WORD_COUNTS))

    def test_wrong_password_gives_a_valid_other_phrase(self):
        r = rows("seedmask-v1-vectors.tsv")[1]
        other = sm.unmask(r[5].split(), r[1] + "!")
        self.assertNotEqual(other, r[3].split())
        sm.words_to_entropy(other)  # valid checksum

    def test_empty_password_refused(self):
        with self.assertRaises(ValueError):
            sm.derive_key("")

    def test_self_test(self):
        self.assertTrue(sm.self_test())


class KotlinVectors(unittest.TestCase):
    def test_kotlin_file_matches_tsv(self):
        with open(os.path.join(ROOT, sm.KOTLIN_VECTORS), encoding="ascii") as f:
            self.assertEqual(f.read(), sm.kotlin_vectors(ROOT),
                             "Vectors.kt is out of date: python3 tools/seedmask.py vectors")

    def test_app_self_test_constants(self):
        """The app's known answer (SeedMask.kt) is the vector file's "selftest" row, like seedmask.py's."""
        r = next(r for r in rows("seedmask-v1-vectors.tsv") if r[0] == "selftest")
        with open(os.path.join(ROOT, "core/src/commonMain/kotlin/rs/zivke/seedmask/core/SeedMask.kt")) as f:
            kt = f.read()
        for value in (r[1], r[3], r[5]):
            self.assertIn(f'"{value}"', kt.replace('"\n        "', ""))
        self.assertEqual((sm.SELFTEST_PASSWORD, " ".join(sm.SELFTEST_WORDS), " ".join(sm.SELFTEST_MASKED)),
                         (r[1], r[3], r[5]))

    def test_kotlin_strings(self):
        self.assertEqual(sm._kt('a"$\\é\U0001F600'), '"a\\"\\$\\\\\\u00e9\\ud83d\\ude00"')


class Cli(unittest.TestCase):
    def run_cli(self, argv, inputs):
        out, err = io.StringIO(), io.StringIO()
        it = iter(inputs)
        with mock.patch("getpass.getpass", lambda prompt="": next(it)), redirect_stdout(out), redirect_stderr(err):
            code = sm.main(argv)
        return code, out.getvalue(), err.getvalue()

    def test_mask_and_unmask(self):
        r = rows("seedmask-v1-vectors.tsv")[0]
        code, out, err = self.run_cli(["mask"], [r[3], r[1], r[1]])
        self.assertEqual(code, 0, err)
        self.assertEqual(" ".join(w.split(". ")[1].strip() for line in out.splitlines()[1:]
                                  for w in line.split("  ") if ". " in w), r[5])
        self.assertNotIn(r[1], out + err)
        code, out, err = self.run_cli(["unmask"], [r[5], r[1]])
        self.assertEqual(code, 0, err)
        self.assertIn("about", out)

    def test_mask_refuses_differing_passwords(self):
        r = rows("seedmask-v1-vectors.tsv")[0]
        code, out, err = self.run_cli(["mask"], [r[3], "one", "two"])
        self.assertEqual((code, out), (1, ""))

    def test_bad_phrase_fails_before_password(self):
        code, out, err = self.run_cli(["unmask"], ["abandon " * 12])
        self.assertEqual((code, out), (1, ""))
        self.assertIn("checksum", err)

    def test_usage(self):
        code, out, err = self.run_cli(["nope"], [])
        self.assertEqual(code, 64)


if __name__ == "__main__":
    unittest.main(verbosity=1)
