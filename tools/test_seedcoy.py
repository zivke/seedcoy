#!/usr/bin/env python3
# SPDX-License-Identifier: 0BSD
# Copyright (C) 2026 zivke
"""Tests of seedcoy.py against vectors/ (the same files the Kotlin tests use).

    python3 -W error tools/test_seedcoy.py            # about 20 s
    SEEDCOY_SLOW=1 python3 tools/test_seedcoy.py     # also the built-in Argon2id at full size (several minutes)
"""

import hashlib
import io
import os
import random
import sys
import unicodedata
import unittest
from contextlib import redirect_stderr, redirect_stdout
from unittest import mock

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)
import seedcoy as sm  # noqa: E402

SLOW = os.environ.get("SEEDCOY_SLOW") == "1"


def rows(name):
    return sm.read_tsv(ROOT, name)


class Bip39(unittest.TestCase):
    def test_wordlist_is_bip39_english(self):
        data = ("\n".join(sm.WORDLIST) + "\n").encode()
        self.assertEqual(hashlib.sha256(data).hexdigest(),
                         "2f5eed53a4727b4bf8880d8f3f199efc90e58503646d9ff8eff3a2ed3b24dbda")

    def test_the_other_lists_are_bip39s(self):
        """Each embedded list is the published file, word for word, and typable on an a-z keypad."""
        published = {
            "english": "2f5eed53a4727b4bf8880d8f3f199efc90e58503646d9ff8eff3a2ed3b24dbda",
            "czech": "7e80e161c3e93d9554c2efb78d4e3cebf8fc727e9c52e03b83b94406bdcc95fc",
            "french": "ebc3959ab7801a1df6bac4fa7d970652f1df76b683cd2f4003c941c63d517e59",
            "italian": "d392c49fdb700a24cd1fceb237c1f65dcc128f6b34a8aacb58b59384b5c648c2",
            "portuguese": "2685e9c194c82ae67e10ba59d9ea5345a23dc093e92276fc5361f6667d79cd3f",
            "spanish": "46846a5a0139d1e3cb77293e521c2865f7bcdb82c44e8d0a06a2cd0ecba48c0b",
        }
        self.assertEqual(set(published), set(sm.WORDLISTS))
        for name, sha in published.items():
            with self.subTest(name):
                data = ("\n".join(sm.WORDLISTS[name]) + "\n").encode()
                self.assertEqual(hashlib.sha256(data).hexdigest(), sha)
                keys = [sm._typed(w) for w in sm.WORDLISTS[name]]
                self.assertTrue(all(k.isascii() and k.isalpha() and k.islower() for k in keys))
                self.assertEqual(len({k[:4] for k in keys}), 2048)

    def test_every_list_both_ways(self):
        vs = rows("wordlist-vectors.tsv")
        self.assertEqual({r[1] for r in vs}, set(sm.LANGUAGES))
        for name, language, e, w in vs:
            with self.subTest(name):
                self.assertEqual(sm.entropy_to_words(bytes.fromhex(e), language), w.split())
                self.assertEqual(sm.words_to_entropy(w.split(), language).hex(), e)

    def test_accents_can_be_left_out(self):
        words = sm.entropy_to_words(bytes(range(16)), "spanish")
        plain = [sm._typed(w) for w in words]
        self.assertEqual(sm.words_to_entropy(plain, "spanish"), bytes(range(16)))
        self.assertEqual(sm.languages_of(plain), ["spanish"])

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

    def test_random_rows_with_argon2_cffi(self):
        """A second reference (libargon2, the C reference code) for the rows it can compute: no secret, no ad."""
        try:
            from argon2.low_level import Type, hash_secret_raw
        except ImportError:
            self.skipTest("argon2-cffi isn't installed")
        checked = 0
        for r in rows("argon2-vectors.tsv"):
            if r[3] or r[4] or len(r[2]) < 16:  # a secret or ad, or a salt shorter than libargon2's 8 bytes
                continue
            with self.subTest(r[0]):
                got = hash_secret_raw(bytes.fromhex(r[1]), bytes.fromhex(r[2]), time_cost=int(r[5]),
                                      memory_cost=int(r[6]), parallelism=int(r[7]), hash_len=int(r[8]), type=Type.ID)
                self.assertEqual(got.hex(), r[9])
                checked += 1
        self.assertGreater(checked, 20)

    @unittest.skipUnless(SLOW, "SEEDCOY_SLOW=1")
    def test_builtin_selftest(self):
        r = next(r for r in rows("argon2-vectors.tsv") if r[0] == "selftest")
        self.assertEqual(sm.argon2id_builtin(bytes.fromhex(r[1]), sm.V2.salt, 3, 65536, 32).hex(), r[9])

    @unittest.skipUnless(SLOW, "SEEDCOY_SLOW=1")
    def test_builtin_v2(self):
        r = next(r for r in rows("argon2-vectors.tsv") if r[0] == "v2")
        self.assertEqual(sm.argon2id_builtin(bytes.fromhex(r[1]), sm.V2.salt, 3, 262144, 32).hex(), r[9])

    def test_every_backend_agrees(self):
        pw = sm.password_bytes("backend check")
        keys = {}
        for name, kdf in sm.KDF_BACKENDS:
            if name == "built-in" and not SLOW:
                continue
            try:
                keys[name] = kdf(pw, sm.V2.salt, sm.V2.m_kib)
            except sm._Unavailable:
                pass
        self.assertIn("cryptography", keys)
        self.assertEqual(len(set(keys.values())), 1, keys.keys())


class Hashes(unittest.TestCase):
    def test_vectors(self):
        """hash-vectors.tsv is what Python's hashlib and hmac give (the Kotlin core is checked against the same file)."""
        import hmac
        for name, algo, key, data, length, digest in rows("hash-vectors.tsv"):
            key, data, length = bytes.fromhex(key), bytes.fromhex(data), int(length)
            with self.subTest(name):
                if algo == "sha256":
                    got = hashlib.sha256(data).digest()
                elif algo == "hmac-sha256":
                    got = hmac.new(key, data, hashlib.sha256).digest()
                else:
                    self.assertEqual(algo, "blake2b")
                    got = hashlib.blake2b(data, digest_size=length).digest()
                self.assertEqual(got.hex(), digest)


class Feistel(unittest.TestCase):
    def test_v2_vectors(self):
        vs = rows("feistel-v2-vectors.tsv")
        self.assertEqual(len(vs), 31)  # 6 for each length, and the self-test's
        for name, k, e, m, code in vs:
            with self.subTest(name):
                key, ent = bytes.fromhex(k), bytes.fromhex(e)
                self.assertEqual(sm.mask_entropy(ent, key, sm.V2).hex(), m)
                self.assertEqual(sm.unmask_entropy(bytes.fromhex(m), key, sm.V2), ent)
                self.assertEqual(sm.check_code(bytes.fromhex(m), key, sm.V2), code)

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
            f = hmac.new(key, b"seedcoy-v2-round" + bytes([n, i]) + right, "sha256").digest()[:h]
            left, right = right, bytes(a ^ b for a, b in zip(left, f))
        self.assertEqual(sm.mask_entropy(e, key), left + right)
        # v2's check code: 20 bits of HMAC-SHA256(K, "seedcoy-v2-check" | n | M), 5 bits a character.
        m = left + right
        v = int.from_bytes(hmac.new(key, b"seedcoy-v2-check" + bytes([n]) + m, "sha256").digest()[:3], "big") >> 4
        code = "".join("0123456789ABCDEFGHJKMNPQRSTVWXYZ"[(v >> s) & 31] for s in (15, 10, 5, 0))
        self.assertEqual(sm.check_code(m, key, sm.V2), code)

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
        self.assertNotEqual(sm._f(sm.V2, key, 16, 0, bytes(8)), sm._f(sm.V2, key, 32, 0, bytes(16))[:8])

    def test_rejects_bad_lengths(self):
        for bad_e, bad_k in ((bytes(15), bytes(32)), (bytes(16), bytes(31)), (bytes(33), bytes(32))):
            with self.assertRaises(ValueError):
                sm.mask_entropy(bad_e, bad_k)
            with self.assertRaises(ValueError):
                sm.unmask_entropy(bad_e, bad_k)


class V2(unittest.TestCase):
    def test_vectors(self):
        vs = rows("seedcoy-v2-vectors.tsv")
        self.assertGreaterEqual(len(vs), 14)
        self.assertEqual({r[1] for r in vs}, set(sm.LANGUAGES))
        keys = {}
        for name, language, password, nfkd, words, key, masked, code in vs:
            with self.subTest(name):
                self.assertEqual(sm.password_bytes(password).hex(), nfkd)
                if password not in keys:
                    keys[password] = sm.derive_key(password)
                k = keys[password]
                self.assertEqual(k.hex(), key)
                m = sm.mask_entropy(sm.words_to_entropy(words.split(), language), k)
                self.assertEqual(sm.entropy_to_words(m, language), masked.split())
                self.assertEqual(sm.check_code(m, k), code)
                self.assertEqual(sm.entropy_to_words(sm.unmask_entropy(m, k), language), words.split())

    def test_word_passwords(self):
        """FORMAT.md section 2: two or more a-z words, any case and spacing, are read lower case, single-spaced."""
        self.assertEqual(sm.password_bytes("  Angry CRATER   lizard "), b"angry crater lizard")
        for other in ("Angry", "  Angry  ", "Angry crater 7", "angry-crater", "Angry cr\u00e9ter"):
            with self.subTest(other):
                self.assertEqual(sm.password_bytes(other), unicodedata.normalize("NFKD", other).encode())
        self.assertEqual(sm.password_bytes("\uff21ngry Crater"), b"angry crater")  # NFKD first
        vs = {r[0]: r for r in rows("seedcoy-v2-vectors.tsv")}
        self.assertEqual(vs["words-capitals"][5], vs["words"][5])

    def test_format_md_lists_the_word_lists_hashes(self):
        with open(os.path.join(ROOT, "FORMAT.md"), encoding="utf-8") as f:
            text = f.read()
        for name, digest in sm.WORDLIST_SHA256.items():
            self.assertIn(f"| {name.capitalize()} | `{digest}` |", text)

    def test_nfkd_variants_share_a_key(self):
        vs = {r[0]: r for r in rows("seedcoy-v2-vectors.tsv")}
        self.assertEqual(vs["nfkd-composed"][5], vs["nfkd-decomposed"][5])
        self.assertNotEqual(vs["nfkd-composed"][2], vs["nfkd-decomposed"][2])  # really decomposed
        self.assertIn("\u0308", vs["nfkd-decomposed"][2])
        self.assertEqual(vs["words-nbsp"][3], b"angry crater lizard".hex())
        self.assertEqual(vs["words-ligature"][3], b"fine flag".hex())
        self.assertEqual(vs["nfkd-compat"][3], "five 1 A".encode().hex())

    def test_every_length_covered(self):
        counts = {len(r[4].split()) for r in rows("seedcoy-v2-vectors.tsv")}
        counts |= {len(sm.entropy_to_words(bytes.fromhex(r[2]))) for r in rows("feistel-v2-vectors.tsv")}
        self.assertEqual(counts, set(sm.WORD_COUNTS))

    def test_wrong_password_gives_a_valid_other_phrase_and_another_code(self):
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        key = sm.derive_key(r[2] + "!")
        m = sm.words_to_entropy(r[6].split())
        other = sm.entropy_to_words(sm.unmask_entropy(m, key))
        self.assertNotEqual(other, r[4].split())
        sm.words_to_entropy(other)  # valid checksum
        self.assertNotEqual(sm.check_code(m, key), r[7])

    def test_empty_password_refused(self):
        with self.assertRaises(ValueError):
            sm.derive_key("")

    def test_self_test(self):
        self.assertTrue(sm.self_test())


class KotlinVectors(unittest.TestCase):
    def test_kotlin_file_matches_tsv(self):
        with open(os.path.join(ROOT, sm.KOTLIN_VECTORS), encoding="ascii") as f:
            self.assertEqual(f.read(), sm.kotlin_vectors(ROOT),
                             "Vectors.kt is out of date: python3 tools/seedcoy.py vectors")

    def test_app_self_test_constants(self):
        """The app's known answer (Seedcoy.kt) is the vector files' "selftest" rows, like seedcoy.py's."""
        a = next(r for r in rows("argon2-vectors.tsv") if r[0] == "selftest")
        f = next(r for r in rows("feistel-v2-vectors.tsv") if r[0] == "selftest")
        self.assertEqual(a[9], f[1])  # the Feistel row's key is the Argon2id row's tag
        self.assertEqual((bytes.fromhex(a[1]).decode(), int(a[6]), bytes.fromhex(a[2])),
                         (sm.SELFTEST_PASSWORD, sm.SELFTEST_M_KIB, sm.V2.salt))
        words = sm.entropy_to_words(bytes.fromhex(f[2]))
        masked = sm.entropy_to_words(bytes.fromhex(f[3]))
        self.assertEqual((words, masked, f[4]), (sm.SELFTEST_WORDS, sm.SELFTEST_MASKED, sm.SELFTEST_CHECK))
        with open(os.path.join(ROOT, "core/src/commonMain/kotlin/rs/zivke/seedcoy/core/Seedcoy.kt")) as fh:
            kt = fh.read().replace('"\n        "', "")
        for value in (sm.SELFTEST_PASSWORD, " ".join(words), " ".join(masked), f[4]):
            self.assertIn(f'"{value}"', kt)
        self.assertIn(f"SELFTEST_MEMORY_KIB = {sm.SELFTEST_M_KIB}", kt)

    def test_nfkd_known_answer(self):
        """The NFKD check's text and hash are nfkd-vectors.tsv's, and Seedcoy.kt has the same hash."""
        r = next(r for r in rows("nfkd-vectors.tsv") if r[0] == "keyboard")
        self.assertEqual((r[1], r[3]), (sm.NFKD_CHECK_TEXT, sm.NFKD_CHECK_SHA256))
        self.assertTrue(sm.nfkd_self_test())
        with open(os.path.join(ROOT, "core/src/commonMain/kotlin/rs/zivke/seedcoy/core/Seedcoy.kt"), encoding="utf-8") as f:
            self.assertIn(f'NFKD_CHECK_SHA256 = "{sm.NFKD_CHECK_SHA256}"', f.read())

    def test_kotlin_strings(self):
        self.assertEqual(sm._kt('a"$\\é\U0001F600'), '"a\\"\\$\\\\\\u00e9\\ud83d\\ude00"')


class Cli(unittest.TestCase):
    def run_cli(self, argv, inputs):
        """[inputs] answers every prompt in order: the hidden ones (getpass) and the plain ones (input). Then nobody does."""
        out, err = io.StringIO(), io.StringIO()
        it = iter(inputs)

        def answer(prompt=""):
            for a in it:
                return a
            raise EOFError
        with mock.patch("getpass.getpass", answer), mock.patch("builtins.input", answer), \
                redirect_stdout(out), redirect_stderr(err):
            try:
                code = sm.main(argv)
            except SystemExit as e:
                code = e.code
        return code, out.getvalue(), err.getvalue()

    def test_a_slip_is_asked_again_on_its_own(self):
        """Board B26: a typo in one answer doesn't cost the others, nor another key derivation."""
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        real, keys = sm.derive_key, []
        with mock.patch.object(sm, "derive_key", lambda pw, fmt: keys.append(pw) or real(pw, fmt)):
            code, out, err = self.run_cli(["unmask"], [r[6].replace(" ", " zzz ", 1), r[6], "4GJU", r[7], r[2]])
            self.assertEqual((code, len(keys)), (0, 1), err)
            self.assertEqual(self.printed_words(out), r[4])
            # A mismatch: the wrong code first, then a wrong password; what was right isn't asked again.
            keys.clear()
            other = ("Z" if r[7][0] != "Z" else "Y") + r[7][1:]
            code, out, err = self.run_cli(["unmask"], [r[6], other, r[2], "c", r[7]])
            self.assertEqual((code, len(keys)), (0, 1), err)
            self.assertEqual(self.printed_words(out), r[4])
            keys.clear()
            code, out, err = self.run_cli(["unmask"], [r[6], r[7], r[2] + "!", "?", "p", r[2]])
            self.assertEqual((code, len(keys)), (0, 2), err)
            self.assertEqual(self.printed_words(out), r[4])
            # The wrong (but valid) words, then the right ones. And a code given up on: the words, with no promise.
            keys.clear()
            code, out, err = self.run_cli(["unmask"], ["abandon " * 11 + "about", r[7], r[2], "w", r[6]])
            self.assertEqual((code, len(keys)), (0, 1), err)
            code, out, err = self.run_cli(["unmask"], [r[6], other, r[2], "c", ""])
            self.assertEqual(code, 0, err)
            self.assertIn("Every password gives a valid phrase", err)
            self.assertEqual(self.run_cli(["unmask"], [r[6], other, r[2], ""])[:2], (1, ""))
        self.assertNotIn(r[2], err)

    @staticmethod
    def printed_words(out):
        return " ".join(w.split(". ")[1].strip() for line in out.splitlines()[1:]
                        for w in line.split("  ") if ". " in w)

    def test_mask_and_unmask_v2(self):
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        code, out, err = self.run_cli(["mask"], [r[4], r[2], r[2]])
        self.assertEqual(code, 0, err)
        self.assertEqual(self.printed_words(out.split("Check code")[0]), r[6])
        self.assertIn(f"Check code: {r[7]}", out)
        self.assertNotIn(r[2], out + err)
        code, out, err = self.run_cli(["unmask"], [r[6], r[7].lower(), r[2]])
        self.assertEqual(code, 0, err)
        self.assertEqual(self.printed_words(out), r[4])
        self.assertIn("matches", err)

    def test_a_wrong_password_is_caught_by_the_check_code(self):
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        code, out, err = self.run_cli(["unmask"], [r[6], r[7], r[2] + "!"])
        self.assertEqual((code, out), (1, ""))
        self.assertIn("doesn't match", err)
        self.assertIn("press Enter at the check code", err)
        # Without the code it unmasks to some other phrase, with no error.
        code, out, err = self.run_cli(["unmask"], [r[6], "", r[2] + "!"])
        self.assertEqual(code, 0, err)
        self.assertNotEqual(self.printed_words(out), r[4])

    def test_other_lists_without_accents(self):
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "spanish")
        plain = " ".join(sm._typed(w) for w in r[4].split())
        code, out, err = self.run_cli(["mask"], [plain, r[2], r[2]])
        self.assertEqual(code, 0, err)
        self.assertIn("Spanish", out)
        self.assertEqual(self.printed_words(out.split("Check code")[0]), r[6])

    def test_asks_which_list_when_two_fit(self):
        """English and French share 123 words: rarely, a phrase of them is valid in both, and only then it asks."""
        both = "fragile puzzle ocean nation museum client public minute mobile general bonus rival"
        self.assertEqual(sm.languages_of(both.split()), ["english", "french"])
        code, out, err = self.run_cli(["unmask"], [both, "", "french", "pw"])
        self.assertEqual(code, 0, err)
        self.assertIn("French", out)
        self.assertEqual(self.run_cli(["unmask"], [both, "", "klingon"])[:2], (1, ""))
        # With the check code, the code picks the list: no question.
        key = sm.derive_key("pw", sm.CURRENT)
        fr = sm.check_code(sm.words_to_entropy(both.split(), "french"), key, sm.CURRENT)
        code, out, err = self.run_cli(["unmask"], [both, fr, "pw"])
        self.assertEqual(code, 0, err)
        self.assertIn("French", out)

    def test_bad_check_code(self):
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        self.assertEqual(self.run_cli(["unmask"], [r[6], "4GJU"])[:2], (1, ""))

    def test_mask_follows_the_apps_password_rules(self):
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        for pw in (" Tr0ub4dor", "Tr0ub4dor ", "Tr0  ub4dor"):  # stray spaces, not a word password: refused
            code, out, err = self.run_cli(["mask"], [r[4], pw, pw])
            self.assertEqual((code, out), (1, ""), pw)
            self.assertIn("remove them", err)
        # A word password: entered twice with other capitals and spacing, it's the same key, and the note says so.
        code, out, err = self.run_cli(["mask"], [r[4], r[2].upper(), "  " + r[2].replace(" ", "   ")])
        self.assertEqual(code, 0, err)
        self.assertIn(f"Check code: {r[7]}", out)
        self.assertIn("lower case", err)
        self.assertIn("tried first", err)

    def test_mask_refuses_what_paper_cant_show(self):
        """Board B17: pasted twice, these would mask with a key nobody could type from the paper."""
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        for pw in ("Tr0ub\u200b4dor", "Tr0ub\t4dor", "angry crater lizard\n", "Tr0ub\ufeff4dor", "Tr0ub\u00ad4dor",
                   "Tr0ub\u16804dor", "Tr0ub\u31644dor", "Tr0ub4dor\ufe0f"):
            with self.subTest(ascii(pw)):
                code, out, err = self.run_cli(["mask"], [r[4], pw, pw])
                self.assertEqual((code, out), (1, ""))
                self.assertIn("can't be seen", err)
        for pw in ("Tr0ub4dor\u00a0", "\u2003Tr0ub4dor", "Tr0\u00a0 ub4dor"):  # ordinary spaces after NFKD
            with self.subTest(ascii(pw)):
                code, out, err = self.run_cli(["mask"], [r[4], pw, pw])
                self.assertEqual((code, out), (1, ""))
                self.assertIn("remove them", err)
        self.assertFalse(sm.invisible_in("p\u00e4ssw\u00f6rd \u00fcber\u00a0\u00df \u20ac"))

    def test_mask_says_when_the_app_cant_type_the_password(self):
        with open(os.path.join(ROOT, "core/src/commonMain/kotlin/rs/zivke/seedcoy/core/KeyboardLayout.kt")) as f:
            self.assertIn(f"const val MAX_LENGTH = {sm.APP_MAX_PASSWORD}\n", f.read())
        for pw in ("Tr0ub4dor&3", sm.NFKD_CHECK_TEXT, "p\u00e4ss", "pa\u0308ss", "x" * 128, "a\u00a0b", "\uff21b1"):
            self.assertTrue(sm.app_can_type(pw), ascii(pw))
        for pw in ("it\u2019s", "\u4e2d1", "x" * 129, "\u03b11"):
            self.assertFalse(sm.app_can_type(pw), ascii(pw))
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        code, _, err = self.run_cli(["mask"], [r[4], "it\u2019s 1", "it\u2019s 1"])
        self.assertEqual(code, 0, err)
        self.assertIn("app can't type this password", err)
        code, _, err = self.run_cli(["mask"], [r[4], r[2], r[2]])
        self.assertNotIn("app can't type", err)

    def test_mask_runs_the_self_test(self):
        """Board B24: a backend that's wrong the same way every time passes the round trip, not the known answer."""
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")
        wrong = (("wrong", lambda pw, salt, m: hashlib.sha256(pw + salt).digest()),)
        with mock.patch.object(sm, "KDF_BACKENDS", wrong):
            code, out, err = self.run_cli(["mask"], [r[4], r[2], r[2]])
        self.assertEqual((code, out), (2, ""))
        self.assertIn("Self-test failed", err)

    def test_an_encoding_error_shows_nothing_typed(self):
        """Board B25: UnicodeError's own message holds a byte of the password and its position."""
        r = next(r for r in rows("seedcoy-v2-vectors.tsv") if r[0] == "words")

        def undecodable():
            yield r[6]
            yield ""
            yield b"secret\xe9".decode("utf-8")
        for command, inputs in (("unmask", undecodable()), ("unmask", [r[6], "", "secret\udce9"]),
                                ("mask", [r[4], "secret\udce9", "secret\udce9"])):
            code, out, err = self.run_cli([command], inputs)
            self.assertEqual((code, out), (1, ""))
            for leak in ("e9", "position", "codec", "secret"):
                self.assertNotIn(leak, err)

    def test_mask_refuses_differing_passwords(self):
        r = rows("seedcoy-v2-vectors.tsv")[0]
        code, out, err = self.run_cli(["mask"], [r[4], "one", "two"])
        self.assertEqual((code, out), (1, ""))

    def test_bad_phrase_fails_before_password(self):
        code, out, err = self.run_cli(["unmask"], ["abandon " * 12])
        self.assertEqual((code, out), (1, ""))
        self.assertIn("checksum", err)

    def test_usage(self):
        code, out, err = self.run_cli(["nope"], [])
        self.assertEqual(code, 64)


class CompareApk(unittest.TestCase):
    """tools/compare-apk.py: only a file laid out as a build or apksigner writes it is compared at all."""

    @classmethod
    def setUpClass(cls):
        import importlib.util
        spec = importlib.util.spec_from_file_location("compare_apk", os.path.join(HERE, "compare-apk.py"))
        cls.tool = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(cls.tool)

    FILES = (("AndroidManifest.xml", b"manifest"), ("classes.dex", b"code" * 50))

    @staticmethod
    def zip(files, comment=b""):
        import zipfile
        buf = io.BytesIO()
        with zipfile.ZipFile(buf, "w") as z:
            for name, content in files:
                z.writestr(zipfile.ZipInfo(name), content)
            z.comment = comment
        return buf.getvalue()

    @staticmethod
    def insert(data, what):
        """[what] between the entries and the central directory, whose offset moves with it."""
        cd = int.from_bytes(data[-6:-2], "little")
        return data[:cd] + what + data[cd:-6] + (cd + len(what)).to_bytes(4, "little") + data[-2:]

    @staticmethod
    def block(content=b"\0" * 40):
        size = (len(content) + 24).to_bytes(8, "little")
        return size + content + size + b"APK Sig Block 42"

    def compare(self, release, mine, signature=None, apksigner="apksigner"):
        import tempfile
        with tempfile.TemporaryDirectory() as d:
            paths = [os.path.join(d, n) for n in ("seedcoy.apk", "seedcoy-unsigned.apk")]
            for p, data in zip(paths, (release, mine)):
                with open(p, "wb") as fh:
                    fh.write(data)
            out, err = io.StringIO(), io.StringIO()
            with redirect_stdout(out), redirect_stderr(err), \
                    mock.patch.object(self.tool, "find_apksigner", lambda: apksigner), \
                    mock.patch.object(self.tool, "signature_problem", lambda tool, path: signature):
                code = self.tool.main(paths)
            return code, out.getvalue() + err.getvalue()

    def test_same_build_signed(self):
        mine = self.zip(self.FILES)
        release = self.insert(mine, self.block())
        code, text = self.compare(release, mine)
        self.assertEqual(code, 0, text)
        self.assertIn("IDENTICAL", text)
        self.assertEqual(self.compare(self.insert(mine, b"\0" * 100 + self.block()), mine)[0], 0)  # aligned block

    def test_never_identical_without_a_checked_signature(self):
        mine = self.zip(self.FILES)
        release = self.insert(mine, self.block())
        code, text = self.compare(release, mine, apksigner=None)
        self.assertEqual(code, 3)
        self.assertNotIn("IDENTICAL", text)
        code, text = self.compare(release, mine, signature="it's broken")
        self.assertEqual(code, 1)
        self.assertNotIn("IDENTICAL", text)

    def test_other_content_is_different(self):
        mine = self.zip(self.FILES)
        for files in ((self.FILES[0], ("classes.dex", b"evil" * 50)), self.FILES + (("extra", b"x"),),
                      self.FILES[::-1], self.FILES[:1]):
            code, text = self.compare(self.insert(self.zip(files), self.block()), mine)
            self.assertEqual(code, 1, files)
            self.assertIn("DIFFERENT", text)

    def test_wrong_way_round(self):
        mine = self.zip(self.FILES)
        self.assertEqual(self.compare(mine, mine)[0], 64)
        self.assertEqual(self.compare(self.insert(mine, self.block()), self.insert(mine, self.block()))[0], 64)

    def test_any_other_layout_is_refused(self):
        mine = self.zip(self.FILES)
        signed = self.insert(mine, self.block())
        import warnings
        with warnings.catch_warnings():
            warnings.simplefilter("ignore")  # zipfile's, about the repeated name
            twice = self.zip(self.FILES + (("classes.dex", b"other"),))
        for what, data in {
            "after the end": signed + b"x",
            "a comment": self.zip(self.FILES, b"hello"),
            "before the first entry": b"x" + signed,
            "not a signing block": self.insert(mine, b"x" * 64),
            "junk before the block": self.insert(mine, b"x" * 8 + self.block()),
            "sizes that disagree": self.insert(mine, b"\1" + self.block()[1:]),
            "a name twice": self.insert(twice, self.block()),
            "a local name of its own": signed.replace(b"classes.dex", b"Classes.dex", 1),
            "cut short": signed[:-30],
            "empty": b"",
        }.items():
            code, text = self.compare(data, mine)
            self.assertEqual(code, 1, what)
            self.assertIn("error:", text, what)


class ApkCert(unittest.TestCase):
    """seedcoy.py apk-cert (from SeedTag) reads an APK's signature scheme blocks with the standard library alone."""

    @staticmethod
    def apk(blocks):
        """A small ZIP with an APK Signing Block of [blocks] (scheme id, [signer certificate lists]) in front of
        its central directory, laid out as source.android.com describes it."""
        import struct
        import zipfile
        buf = io.BytesIO()
        with zipfile.ZipFile(buf, "w") as z:
            z.writestr("AndroidManifest.xml", b"manifest")
        data = buf.getvalue()
        eocd = data.rfind(b"PK\x05\x06")
        cd = int.from_bytes(data[eocd + 16:eocd + 20], "little")

        def lp(b):
            return struct.pack("<I", len(b)) + b
        pairs = b""
        for scheme, signers in blocks:
            body = b""
            for certs in signers:
                signed = lp(b"") + lp(b"".join(lp(c) for c in certs)) + lp(b"")
                body += lp(lp(signed) + (struct.pack("<II", 26, 0x7FFFFFFF) if scheme != 0x7109871A else b"")
                           + lp(b"") + lp(b"pubkey"))
            value = struct.pack("<I", scheme) + lp(body)
            pairs += struct.pack("<Q", len(value)) + value
        size = len(pairs) + 24
        block = struct.pack("<Q", size) + pairs + struct.pack("<Q", size) + b"APK Sig Block 42"
        new_cd = cd + len(block)
        tail = data[cd:eocd + 16] + struct.pack("<I", new_cd) + data[eocd + 20:]
        return data[:cd] + block + tail

    def run_cert(self, data):
        import tempfile
        with tempfile.TemporaryDirectory() as d:
            path = os.path.join(d, "seedcoy.apk")
            with open(path, "wb") as fh:
                fh.write(data)
            out, err = io.StringIO(), io.StringIO()
            with redirect_stdout(out), redirect_stderr(err):
                code = sm.main(["apk-cert", path])
            return code, out.getvalue() + err.getvalue()

    def test_release_cert_matches_the_file_sign_release_uses(self):
        """Both empty (no signed release yet), or both the same digest."""
        path = os.path.join(HERE, "release-cert.sha256")
        pinned = open(path).read().strip() if os.path.exists(path) else ""
        self.assertEqual(pinned, sm.RELEASE_CERT_SHA256)

    def test_genuine_and_not(self):
        cert, other = b"release certificate DER", b"someone else's certificate"
        good = hashlib.sha256(cert).hexdigest()
        v2, v3 = 0x7109871A, 0xF05368C0
        self.assertEqual({"v2": [good], "v3": [good]}, sm.apk_signers(self.apk([(v2, [[cert]]), (v3, [[cert]])])))
        with mock.patch.object(sm, "RELEASE_CERT_SHA256", good):
            code, out = self.run_cert(self.apk([(v2, [[cert]]), (v3, [[cert]]), (0x42726577, [])]))
            self.assertEqual(0, code, out)
            self.assertIn("OK: it carries Seedcoy's release certificate", out)
            self.assertIn("SHA-256 above is the stronger check", out)
            self.assertIn(f"certificate SHA-256: {good}  (v2, v3)", out)
            # Android 9+ goes by v3: a genuine v2 next to another key's v3 isn't genuine.
            code, out = self.run_cert(self.apk([(v2, [[cert]]), (v3, [[other]])]))
            self.assertEqual(1, code)
            self.assertIn("NOT GENUINE", out)
            # Two signers.
            code, out = self.run_cert(self.apk([(v2, [[cert], [other]])]))
            self.assertEqual(1, code)
            self.assertIn("more than one key", out)
            code, out = self.run_cert(self.apk([(v3, [[other]])]))
            self.assertEqual(1, code)
            self.assertIn("isn't Seedcoy's release certificate", out)
        # No certificate pinned: never "genuine", but the digest to compare by hand.
        with mock.patch.object(sm, "RELEASE_CERT_SHA256", ""):
            code, out = self.run_cert(self.apk([(v3, [[cert]])]))
            self.assertEqual(3, code)
            self.assertIn("UNKNOWN", out)
            self.assertIn(good, out)

    def test_a_file_that_reads_two_ways_is_refused(self):
        """Board B1: a second block of a scheme, or a second end record in a ZIP comment, could show the genuine
        certificate here while Android goes by the attacker's."""
        cert, other = b"release certificate DER", b"someone else's certificate"
        v2, v3 = 0x7109871A, 0xF05368C0
        with mock.patch.object(sm, "RELEASE_CERT_SHA256", hashlib.sha256(cert).hexdigest()):
            for blocks in ([(v2, [[other]]), (v2, [[cert]])], [(v2, [[cert]]), (v2, [[other]])],
                           [(v2, [[cert]]), (v3, [[other]]), (v3, [[cert]])], [(v2, [[cert]]), (v2, [[cert]])]):
                code, out = self.run_cert(self.apk(blocks))
                self.assertEqual(1, code, out)
                self.assertIn("two v", out)
                self.assertNotIn("OK", out)
            # The attacker's APK, then in its ZIP comment the genuine signing block and an end record that points to
            # it. The end record's own comment length is wrong, so Android passes over it.
            fake, genuine = self.apk([(v2, [[other]])]), self.apk([(v2, [[cert]])])
            eocd = genuine.rfind(b"PK\x05\x06")
            cd = int.from_bytes(genuine[eocd + 16:eocd + 20], "little")
            block = genuine[cd - int.from_bytes(genuine[cd - 24:cd - 16], "little") - 8:cd]
            comment = block + b"PK\x05\x06" + bytes(12) + (len(fake) + len(block)).to_bytes(4, "little") + b"\x05\0"
            code, out = self.run_cert(fake[:-2] + len(comment).to_bytes(2, "little") + comment)
            self.assertEqual(1, code, out)
            self.assertNotIn("OK", out)
            code, out = self.run_cert(genuine[:-2] + b"\x01\0!")  # any comment at all
            self.assertEqual(1, code, out)
            self.assertIn("after its end", out)

    def test_unsigned_or_not_an_apk(self):
        import zipfile
        buf = io.BytesIO()
        with zipfile.ZipFile(buf, "w") as z:
            z.writestr("a", b"a")
        code, out = self.run_cert(buf.getvalue())
        self.assertEqual(1, code)
        self.assertIn("no signature of scheme v2 or later", out)
        code, out = self.run_cert(b"not a zip at all")
        self.assertEqual(1, code)
        self.assertIn("isn't an APK", out)
        damaged = bytearray(self.apk([(0x7109871A, [[b"c"]])]))
        damaged[damaged.find(b"APK Sig Block 42") - 8] ^= 0x40  # the size at the end no longer matches
        code, out = self.run_cert(bytes(damaged))
        self.assertEqual(1, code)
        self.assertIn("damaged", out)
        code, out = self.run_cert(b"")
        self.assertEqual(1, code)
        self.assertEqual(2, sm.main(["apk-cert"]))


if __name__ == "__main__":
    unittest.main(verbosity=1)
