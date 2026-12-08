#!/usr/bin/env python3
# SPDX-License-Identifier: 0BSD
# Copyright (C) 2026 zivke
#
# This file alone is under the BSD Zero Clause license, unlike the rest of Seedcoy
# (GPL-3.0-or-later), so anyone can always use it to unmask a phrase, for any purpose
# (the BIP39 wordlist embedded below is BIP-0039's, under the MIT License, also free
# for any purpose; its notice is next to it):
#
# Permission to use, copy, modify, and/or distribute this software for any
# purpose with or without fee is hereby granted.
#
# THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES WITH
# REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF MERCHANTABILITY
# AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR ANY SPECIAL, DIRECT,
# INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES WHATSOEVER RESULTING FROM
# LOSS OF USE, DATA OR PROFITS, WHETHER IN AN ACTION OF CONTRACT, NEGLIGENCE OR
# OTHER TORTIOUS ACTION, ARISING OUT OF OR IN CONNECTION WITH THE USE OR
# PERFORMANCE OF THIS SOFTWARE.
"""
seedcoy.py - desktop companion and recovery tool for the Seedcoy app.

Masks a BIP39 seed phrase with a password into another valid BIP39 phrase of
the same length, and unmasks it back (format v1, see FORMAT.md). Self-contained:
the BIP39 English wordlist and an Argon2id are embedded. Argon2id comes from
`cryptography` >= 44 if it has it, otherwise from `argon2-cffi`, otherwise from
the slow built-in code below (about a minute per run).

Usage:
  python3 -I seedcoy.py mask       asks for the real phrase and the password (twice)
  python3 -I seedcoy.py unmask     asks for the masked phrase and the password
  python3 -I seedcoy.py selftest   checks this computer's Argon2id and Feistel
                                    against a known answer
  python3 -I -S seedcoy.py apk-cert APK
                                   is this Seedcoy app file the genuine one?
  python3 -I seedcoy.py vectors    (development) rewrites vectors/ and the Kotlin
                                    test vectors; run from the repository root

  --builtin   use only the built-in Argon2id, no package

Words and the password are read without echo. The result is printed to the
terminal: run it on an offline computer you trust, and clear the terminal after.

Every password unmasks every phrase: a wrong one gives a different, valid
phrase, with no error. Check the result by its wallet (its first address).

apk-cert reads an app file (seedcoy.apk) before you install it: it prints the
file's SHA-256, to compare with seedcoy.apk.sha256 from the release, and the
certificate it's signed with, and says whether that is Seedcoy's release
certificate (exit 0) or not (exit 1: don't install it). Standard library
only, no password, nothing else read. Android checks the signature itself
when it installs the app; this tells you whose signature it is.

    E   = BIP39 entropy of the phrase (16..32 bytes), h = len(E) / 2
    K   = Argon2id(NFKD(password) as UTF-8, "seedcoy-v1-salt", t=3, m=65536 KiB, p=1, len=32)
    F_i = HMAC-SHA256(K, "seedcoy-v1-round" | len(E) | i | X)[:h]
    mask:   L, R = E[:h], E[h:];  4 times (i = 0..3): L, R = R, L ^ F_i(R)
    unmask: the same rounds backwards
"""

import getpass
import hashlib
import hmac
import os
import struct
import sys
import unicodedata

FORMAT = "v1"
ARGON_T, ARGON_M_KIB, ARGON_P, KEY_LEN = 3, 65536, 1, 32
SALT = b"seedcoy-v1-salt"
ROUND_LABEL = b"seedcoy-v1-round"
ROUNDS = 4
ENTROPY_LENGTHS = (16, 20, 24, 28, 32)
WORD_COUNTS = (12, 15, 18, 21, 24)

# SPDX-SnippetBegin
# SPDX-SnippetCopyrightText: BIP-0039 authors: Marek Palatinus, Pavol Rusnak, Aaron Voisine, Sean Bowe
# SPDX-License-Identifier: MIT
#
# The BIP39 English wordlist, word for word bitcoin/bips bip-0039/english.txt (the test
# suite checks its SHA-256, 2f5eed53...dbda). BIP-0039 falls under
# the MIT License:
#
# Permission is hereby granted, free of charge, to any person obtaining a copy
# of this software and associated documentation files (the "Software"), to deal
# in the Software without restriction, including without limitation the rights
# to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
# copies of the Software, and to permit persons to whom the Software is
# furnished to do so, subject to the following conditions:
#
# The above copyright notice and this permission notice shall be included in all
# copies or substantial portions of the Software.
#
# THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
# IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
# FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
# AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
# LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
# OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
# SOFTWARE.
WORDLIST = """
abandon ability able about above absent absorb abstract absurd abuse access
accident account accuse achieve acid acoustic acquire across act action actor
actress actual adapt add addict address adjust admit adult advance advice
aerobic affair afford afraid again age agent agree ahead aim air airport aisle
alarm album alcohol alert alien all alley allow almost alone alpha already also
alter always amateur amazing among amount amused analyst anchor ancient anger
angle angry animal ankle announce annual another answer antenna antique anxiety
any apart apology appear apple approve april arch arctic area arena argue arm
armed armor army around arrange arrest arrive arrow art artefact artist artwork
ask aspect assault asset assist assume asthma athlete atom attack attend
attitude attract auction audit august aunt author auto autumn average avocado
avoid awake aware away awesome awful awkward axis baby bachelor bacon badge bag
balance balcony ball bamboo banana banner bar barely bargain barrel base basic
basket battle beach bean beauty because become beef before begin behave behind
believe below belt bench benefit best betray better between beyond bicycle bid
bike bind biology bird birth bitter black blade blame blanket blast bleak bless
blind blood blossom blouse blue blur blush board boat body boil bomb bone bonus
book boost border boring borrow boss bottom bounce box boy bracket brain brand
brass brave bread breeze brick bridge brief bright bring brisk broccoli broken
bronze broom brother brown brush bubble buddy budget buffalo build bulb bulk
bullet bundle bunker burden burger burst bus business busy butter buyer buzz
cabbage cabin cable cactus cage cake call calm camera camp can canal cancel
candy cannon canoe canvas canyon capable capital captain car carbon card cargo
carpet carry cart case cash casino castle casual cat catalog catch category
cattle caught cause caution cave ceiling celery cement census century cereal
certain chair chalk champion change chaos chapter charge chase chat cheap check
cheese chef cherry chest chicken chief child chimney choice choose chronic
chuckle chunk churn cigar cinnamon circle citizen city civil claim clap clarify
claw clay clean clerk clever click client cliff climb clinic clip clock clog
close cloth cloud clown club clump cluster clutch coach coast coconut code
coffee coil coin collect color column combine come comfort comic common company
concert conduct confirm congress connect consider control convince cook cool
copper copy coral core corn correct cost cotton couch country couple course
cousin cover coyote crack cradle craft cram crane crash crater crawl crazy
cream credit creek crew cricket crime crisp critic crop cross crouch crowd
crucial cruel cruise crumble crunch crush cry crystal cube culture cup cupboard
curious current curtain curve cushion custom cute cycle dad damage damp dance
danger daring dash daughter dawn day deal debate debris decade december decide
decline decorate decrease deer defense define defy degree delay deliver demand
demise denial dentist deny depart depend deposit depth deputy derive describe
desert design desk despair destroy detail detect develop device devote diagram
dial diamond diary dice diesel diet differ digital dignity dilemma dinner
dinosaur direct dirt disagree discover disease dish dismiss disorder display
distance divert divide divorce dizzy doctor document dog doll dolphin domain
donate donkey donor door dose double dove draft dragon drama drastic draw dream
dress drift drill drink drip drive drop drum dry duck dumb dune during dust
dutch duty dwarf dynamic eager eagle early earn earth easily east easy echo
ecology economy edge edit educate effort egg eight either elbow elder electric
elegant element elephant elevator elite else embark embody embrace emerge
emotion employ empower empty enable enact end endless endorse enemy energy
enforce engage engine enhance enjoy enlist enough enrich enroll ensure enter
entire entry envelope episode equal equip era erase erode erosion error erupt
escape essay essence estate eternal ethics evidence evil evoke evolve exact
example excess exchange excite exclude excuse execute exercise exhaust exhibit
exile exist exit exotic expand expect expire explain expose express extend
extra eye eyebrow fabric face faculty fade faint faith fall false fame family
famous fan fancy fantasy farm fashion fat fatal father fatigue fault favorite
feature february federal fee feed feel female fence festival fetch fever few
fiber fiction field figure file film filter final find fine finger finish fire
firm first fiscal fish fit fitness fix flag flame flash flat flavor flee flight
flip float flock floor flower fluid flush fly foam focus fog foil fold follow
food foot force forest forget fork fortune forum forward fossil foster found
fox fragile frame frequent fresh friend fringe frog front frost frown frozen
fruit fuel fun funny furnace fury future gadget gain galaxy gallery game gap
garage garbage garden garlic garment gas gasp gate gather gauge gaze general
genius genre gentle genuine gesture ghost giant gift giggle ginger giraffe girl
give glad glance glare glass glide glimpse globe gloom glory glove glow glue
goat goddess gold good goose gorilla gospel gossip govern gown grab grace grain
grant grape grass gravity great green grid grief grit grocery group grow grunt
guard guess guide guilt guitar gun gym habit hair half hammer hamster hand
happy harbor hard harsh harvest hat have hawk hazard head health heart heavy
hedgehog height hello helmet help hen hero hidden high hill hint hip hire
history hobby hockey hold hole holiday hollow home honey hood hope horn horror
horse hospital host hotel hour hover hub huge human humble humor hundred hungry
hunt hurdle hurry hurt husband hybrid ice icon idea identify idle ignore ill
illegal illness image imitate immense immune impact impose improve impulse inch
include income increase index indicate indoor industry infant inflict inform
inhale inherit initial inject injury inmate inner innocent input inquiry insane
insect inside inspire install intact interest into invest invite involve iron
island isolate issue item ivory jacket jaguar jar jazz jealous jeans jelly
jewel job join joke journey joy judge juice jump jungle junior junk just
kangaroo keen keep ketchup key kick kid kidney kind kingdom kiss kit kitchen
kite kitten kiwi knee knife knock know lab label labor ladder lady lake lamp
language laptop large later latin laugh laundry lava law lawn lawsuit layer
lazy leader leaf learn leave lecture left leg legal legend leisure lemon lend
length lens leopard lesson letter level liar liberty library license life lift
light like limb limit link lion liquid list little live lizard load loan
lobster local lock logic lonely long loop lottery loud lounge love loyal lucky
luggage lumber lunar lunch luxury lyrics machine mad magic magnet maid mail
main major make mammal man manage mandate mango mansion manual maple marble
march margin marine market marriage mask mass master match material math matrix
matter maximum maze meadow mean measure meat mechanic medal media melody melt
member memory mention menu mercy merge merit merry mesh message metal method
middle midnight milk million mimic mind minimum minor minute miracle mirror
misery miss mistake mix mixed mixture mobile model modify mom moment monitor
monkey monster month moon moral more morning mosquito mother motion motor
mountain mouse move movie much muffin mule multiply muscle museum mushroom
music must mutual myself mystery myth naive name napkin narrow nasty nation
nature near neck need negative neglect neither nephew nerve nest net network
neutral never news next nice night noble noise nominee noodle normal north nose
notable note nothing notice novel now nuclear number nurse nut oak obey object
oblige obscure observe obtain obvious occur ocean october odor off offer office
often oil okay old olive olympic omit once one onion online only open opera
opinion oppose option orange orbit orchard order ordinary organ orient original
orphan ostrich other outdoor outer output outside oval oven over own owner
oxygen oyster ozone pact paddle page pair palace palm panda panel panic panther
paper parade parent park parrot party pass patch path patient patrol pattern
pause pave payment peace peanut pear peasant pelican pen penalty pencil people
pepper perfect permit person pet phone photo phrase physical piano picnic
picture piece pig pigeon pill pilot pink pioneer pipe pistol pitch pizza place
planet plastic plate play please pledge pluck plug plunge poem poet point polar
pole police pond pony pool popular portion position possible post potato
pottery poverty powder power practice praise predict prefer prepare present
pretty prevent price pride primary print priority prison private prize problem
process produce profit program project promote proof property prosper protect
proud provide public pudding pull pulp pulse pumpkin punch pupil puppy purchase
purity purpose purse push put puzzle pyramid quality quantum quarter question
quick quit quiz quote rabbit raccoon race rack radar radio rail rain raise
rally ramp ranch random range rapid rare rate rather raven raw razor ready real
reason rebel rebuild recall receive recipe record recycle reduce reflect reform
refuse region regret regular reject relax release relief rely remain remember
remind remove render renew rent reopen repair repeat replace report require
rescue resemble resist resource response result retire retreat return reunion
reveal review reward rhythm rib ribbon rice rich ride ridge rifle right rigid
ring riot ripple risk ritual rival river road roast robot robust rocket romance
roof rookie room rose rotate rough round route royal rubber rude rug rule run
runway rural sad saddle sadness safe sail salad salmon salon salt salute same
sample sand satisfy satoshi sauce sausage save say scale scan scare scatter
scene scheme school science scissors scorpion scout scrap screen script scrub
sea search season seat second secret section security seed seek segment select
sell seminar senior sense sentence series service session settle setup seven
shadow shaft shallow share shed shell sheriff shield shift shine ship shiver
shock shoe shoot shop short shoulder shove shrimp shrug shuffle shy sibling
sick side siege sight sign silent silk silly silver similar simple since sing
siren sister situate six size skate sketch ski skill skin skirt skull slab slam
sleep slender slice slide slight slim slogan slot slow slush small smart smile
smoke smooth snack snake snap sniff snow soap soccer social sock soda soft
solar soldier solid solution solve someone song soon sorry sort soul sound soup
source south space spare spatial spawn speak special speed spell spend sphere
spice spider spike spin spirit split spoil sponsor spoon sport spot spray
spread spring spy square squeeze squirrel stable stadium staff stage stairs
stamp stand start state stay steak steel stem step stereo stick still sting
stock stomach stone stool story stove strategy street strike strong struggle
student stuff stumble style subject submit subway success such sudden suffer
sugar suggest suit summer sun sunny sunset super supply supreme sure surface
surge surprise surround survey suspect sustain swallow swamp swap swarm swear
sweet swift swim swing switch sword symbol symptom syrup system table tackle
tag tail talent talk tank tape target task taste tattoo taxi teach team tell
ten tenant tennis tent term test text thank that theme then theory there they
thing this thought three thrive throw thumb thunder ticket tide tiger tilt
timber time tiny tip tired tissue title toast tobacco today toddler toe
together toilet token tomato tomorrow tone tongue tonight tool tooth top topic
topple torch tornado tortoise toss total tourist toward tower town toy track
trade traffic tragic train transfer trap trash travel tray treat tree trend
trial tribe trick trigger trim trip trophy trouble truck true truly trumpet
trust truth try tube tuition tumble tuna tunnel turkey turn turtle twelve
twenty twice twin twist two type typical ugly umbrella unable unaware uncle
uncover under undo unfair unfold unhappy uniform unique unit universe unknown
unlock until unusual unveil update upgrade uphold upon upper upset urban urge
usage use used useful useless usual utility vacant vacuum vague valid valley
valve van vanish vapor various vast vault vehicle velvet vendor venture venue
verb verify version very vessel veteran viable vibrant vicious victory video
view village vintage violin virtual virus visa visit visual vital vivid vocal
voice void volcano volume vote voyage wage wagon wait walk wall walnut want
warfare warm warrior wash wasp waste water wave way wealth weapon wear weasel
weather web wedding weekend weird welcome west wet whale what wheat wheel when
where whip whisper wide width wife wild will win window wine wing wink winner
winter wire wisdom wise wish witness wolf woman wonder wood wool word work
world worry worth wrap wreck wrestle wrist write wrong yard year yellow you
young youth zebra zero zone zoo
""".split()
# SPDX-SnippetEnd

assert len(WORDLIST) == 2048
_INDEX = {w: i for i, w in enumerate(WORDLIST)}


# ---------------------------------------------------------------- BIP39 ----

def entropy_to_words(entropy: bytes) -> "list[str]":
    if len(entropy) not in ENTROPY_LENGTHS:
        raise ValueError("entropy must be 16/20/24/28/32 bytes")
    cs_bits = len(entropy) * 8 // 32
    h = hashlib.sha256(entropy).digest()
    bits = int.from_bytes(entropy, "big") << cs_bits | (h[0] >> (8 - cs_bits))
    n = (len(entropy) * 8 + cs_bits) // 11
    return [WORDLIST[(bits >> (11 * (n - 1 - i))) & 0x7FF] for i in range(n)]


def words_to_entropy(words: "list[str]") -> bytes:
    if len(words) not in WORD_COUNTS:
        raise ValueError(f"expected 12/15/18/21/24 words, got {len(words)}")
    bits = 0
    for i, w in enumerate(words, 1):
        if w not in _INDEX:
            # position only: the word itself may be (part of) the seed
            raise ValueError(f"word #{i} is not in the BIP39 English list")
        bits = bits << 11 | _INDEX[w]
    total = len(words) * 11
    cs_bits = total // 33
    ent_bits = total - cs_bits
    entropy = (bits >> cs_bits).to_bytes(ent_bits // 8, "big")
    checksum = bits & ((1 << cs_bits) - 1)
    if hashlib.sha256(entropy).digest()[0] >> (8 - cs_bits) != checksum:
        raise ValueError("checksum mismatch - check the words. If every word is right, this isn't "
                         "a BIP39 phrase (an Electrum phrase, for example).")
    return entropy


def normalize_words(s: str) -> "list[str]":
    return unicodedata.normalize("NFKD", s).lower().split()


# ------------------------------------------------------------- Argon2id ----

class NoArgon2(ValueError):
    pass


class _Unavailable(Exception):
    pass


def _argon2_cryptography(pw: bytes, salt: bytes) -> bytes:
    try:
        from cryptography.exceptions import UnsupportedAlgorithm
        from cryptography.hazmat.primitives.kdf.argon2 import Argon2id
    except ImportError:
        raise _Unavailable("cryptography >= 44 isn't installed") from None
    except Exception as e:  # installed, but broken
        raise _Unavailable(f"cryptography doesn't load ({type(e).__name__})") from None
    try:
        return Argon2id(salt=salt, length=KEY_LEN, iterations=ARGON_T,
                        lanes=ARGON_P, memory_cost=ARGON_M_KIB).derive(pw)
    except UnsupportedAlgorithm:
        raise _Unavailable("this cryptography build has no Argon2id") from None


def _argon2_cffi(pw: bytes, salt: bytes) -> bytes:
    try:
        from argon2.low_level import Type, hash_secret_raw
    except ImportError:
        raise _Unavailable("argon2-cffi isn't installed") from None
    except Exception as e:  # installed, but broken
        raise _Unavailable(f"argon2-cffi doesn't load ({type(e).__name__})") from None
    return hash_secret_raw(pw, salt, time_cost=ARGON_T, memory_cost=ARGON_M_KIB,
                           parallelism=ARGON_P, hash_len=KEY_LEN, type=Type.ID)


def _argon2_builtin(pw: bytes, salt: bytes) -> bytes:
    _note("using the slow built-in Argon2id: about a minute")
    return argon2id_builtin(pw, salt, ARGON_T, ARGON_M_KIB, KEY_LEN)


def _note(msg: str) -> None:
    print(f"({msg})", file=sys.stderr, flush=True)


# Tried in this order; all give the same bytes.
KDF_BACKENDS = (("cryptography", _argon2_cryptography), ("argon2-cffi", _argon2_cffi),
                ("built-in", _argon2_builtin))
kdf_used = None  # name of the backend the last derive_key() used
builtin_only = False  # --builtin


def _argon2(pw: bytes, salt: bytes) -> bytes:
    """Argon2id at the v1 parameters (32 bytes), from the first backend that works."""
    global kdf_used
    why = []
    for name, kdf in KDF_BACKENDS:
        if builtin_only and name != "built-in":
            continue
        try:
            key = kdf(pw, salt)
        except _Unavailable as e:
            why.append(f"{name}: {e}")
            continue
        except Exception as e:
            # A package that changed or broke must not stop a recovery the built-in code can do.
            # Only the type: the message could echo input.
            if name == "built-in":
                raise
            _note(f"{name}'s Argon2id failed ({type(e).__name__}): trying the next one")
            why.append(f"{name}: failed ({type(e).__name__})")
            continue
        kdf_used = name
        return key
    raise NoArgon2("no Argon2id available (" + "; ".join(why) + ")")


def password_bytes(password: str) -> bytes:
    """P of FORMAT.md: the password, NFKD-normalized, as UTF-8."""
    p = unicodedata.normalize("NFKD", password).encode("utf-8")
    if not p:
        raise ValueError("the password is empty")
    return p


def derive_key(password: str) -> bytes:
    """K of FORMAT.md."""
    return _argon2(password_bytes(password), SALT)


# -------------------------------------------------------------- Feistel ----

def _f(key: bytes, n: int, i: int, x: bytes) -> bytes:
    """F(i, X): the round function, h = n / 2 bytes of HMAC-SHA256."""
    return hmac.new(key, ROUND_LABEL + bytes((n, i)) + x, hashlib.sha256).digest()[: n // 2]


def _xor(a: bytes, b: bytes) -> bytes:
    return bytes(x ^ y for x, y in zip(a, b, strict=True))


def mask_entropy(entropy: bytes, key: bytes) -> bytes:
    n = len(entropy)
    if n not in ENTROPY_LENGTHS or len(key) != KEY_LEN:
        raise ValueError("bad entropy or key length")
    h = n // 2
    left, right = entropy[:h], entropy[h:]
    for i in range(ROUNDS):
        left, right = right, _xor(left, _f(key, n, i, right))
    return left + right


def unmask_entropy(masked: bytes, key: bytes) -> bytes:
    n = len(masked)
    if n not in ENTROPY_LENGTHS or len(key) != KEY_LEN:
        raise ValueError("bad entropy or key length")
    h = n // 2
    left, right = masked[:h], masked[h:]
    for i in reversed(range(ROUNDS)):
        left, right = _xor(right, _f(key, n, i, left)), left
    return left + right


def mask(words: "list[str]", password: str) -> "list[str]":
    return entropy_to_words(mask_entropy(words_to_entropy(words), derive_key(password)))


def unmask(words: "list[str]", password: str) -> "list[str]":
    return entropy_to_words(unmask_entropy(words_to_entropy(words), derive_key(password)))


def fingerprint(entropy: bytes) -> str:
    """Not used by the format. Only for tests: tells two phrases apart without showing them."""
    return hashlib.sha256(b"seedcoy-fp" + entropy).hexdigest()[:8]


# ------------------------------------------------------------ self-test ----

# A known answer, from seedcoy-v1-vectors.tsv (row "selftest"): masking these words with this password must
# give exactly SELFTEST_MASKED. A backend that computes something else (other parameters, a bug) fails here.
SELFTEST_PASSWORD = "seedcoy selftest"
SELFTEST_WORDS = ("abandon abandon abandon abandon abandon abandon "
                  "abandon abandon abandon abandon abandon about").split()
SELFTEST_MASKED = "hobby beyond post glass skull snake symptom world quantum divide diet cash".split()


def self_test() -> bool:
    key = derive_key(SELFTEST_PASSWORD)
    e = words_to_entropy(SELFTEST_WORDS)
    m = mask_entropy(e, key)
    return entropy_to_words(m) == SELFTEST_MASKED and unmask_entropy(m, key) == e


# -------------------------------------------------------------- vectors ----

def _stream(label: str):
    """Deterministic bytes for vectors: SHA-256 of a label and a counter."""
    i = 0
    while True:
        yield from hashlib.sha256(f"seedcoy-vectors/{label}/{i}".encode()).digest()
        i += 1


def _take(gen, n: int) -> bytes:
    return bytes(next(gen) for _ in range(n))


def _argon2_general(pw, salt, t, m_kib, p, length, secret=b"", ad=b""):
    """Argon2id with every parameter, for the vector file only (needs cryptography >= 44)."""
    from cryptography.hazmat.primitives.kdf.argon2 import Argon2id
    kw = {}
    if secret:
        kw["secret"] = secret
    if ad:
        kw["ad"] = ad
    return Argon2id(salt=salt, length=length, iterations=t, lanes=p, memory_cost=m_kib, **kw).derive(pw)


# RFC 9106 section 5.3, Argon2id.
RFC9106_TAG = "0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659"

V1_PASSWORDS = (
    ("selftest", SELFTEST_PASSWORD, " ".join(SELFTEST_WORDS)),
    ("words", "angry crater lizard sample orbit velvet donkey frame", None),
    ("ascii", "Tr0ub4dor&3 is not enough!", None),
    ("nfkd-composed", "pässwörd über ß", None),
    ("nfkd-decomposed", "pässwörd über ß", None),
    ("nfkd-compat", "ﬁve ① Ａ", None),
    ("one-char", "x", None),
    ("long", "correct horse battery staple " * 4 + "!", None),
    ("zero-24", "zero", "abandon " * 23 + "art"),
    ("ones-24", "ones", "zoo " * 23 + "vote"),
)


def write_vectors(root: str) -> None:
    """Rewrites vectors/*.tsv (except bip39-vectors.tsv) and the Kotlin test vectors."""
    vec = os.path.join(root, "vectors")
    rows_a, rows_f, rows_v = [], [], []

    # Argon2id: RFC 9106, small parameters (fast tests of every code path), and the v1 parameters.
    one, two, three, four = b"\x01" * 32, b"\x02" * 16, b"\x03" * 8, b"\x04" * 12
    tag = _argon2_general(one, two, 3, 32, 4, 32, three, four)
    assert tag.hex() == RFC9106_TAG, "this cryptography's Argon2id doesn't give RFC 9106's answer"
    rows_a.append(("rfc9106", one, two, three, four, 3, 32, 4, 32, tag))
    g = _stream("argon2")
    for name, t, m, p, length in (("p1-m8", 1, 8, 1, 32), ("p1-m64-t2", 2, 64, 1, 32), ("p1-m256-t3", 3, 256, 1, 64),
                                  ("p1-m100-len100", 2, 100, 1, 100), ("p2-m64", 2, 64, 2, 32),
                                  ("p3-m96-len16", 1, 96, 3, 16), ("p1-m1024-t1", 1, 1024, 1, 32)):
        pw, salt = _take(g, 1 + next(g) % 40), _take(g, 16)
        rows_a.append((name, pw, salt, b"", b"", t, m, p, length, _argon2_general(pw, salt, t, m, p, length)))
    # Random parameters and inputs, compared with the reference library: lanes, passes, memory that isn't a multiple
    # of 4 lanes, tag lengths around H''s 64-byte step, empty and long passwords, secrets and associated data.
    g = _stream("argon2-random")
    for i in range(48):
        p = 1 + next(g) % 4
        t = 1 + next(g) % 4
        m = 8 * p + next(g) % 120
        length = (4, 16, 31, 32, 33, 63, 64, 65, 100, 127, 128, 129)[next(g) % 12]
        pw, salt = _take(g, next(g) % 90), _take(g, 8 + next(g) % 40)
        secret = _take(g, 1 + next(g) % 40) if next(g) % 3 == 0 else b""
        ad = _take(g, 1 + next(g) % 40) if next(g) % 3 == 0 else b""
        rows_a.append((f"random-{i:02}", pw, salt, secret, ad, t, m, p, length,
                       _argon2_general(pw, salt, t, m, p, length, secret, ad)))
    pw = password_bytes("angry crater lizard sample orbit velvet donkey frame")
    k = _argon2_general(pw, SALT, ARGON_T, ARGON_M_KIB, ARGON_P, KEY_LEN)
    assert k == argon2id_builtin(pw, SALT, ARGON_T, ARGON_M_KIB, KEY_LEN), "built-in Argon2id disagrees"
    rows_a.append(("v1", pw, SALT, b"", b"", ARGON_T, ARGON_M_KIB, ARGON_P, KEY_LEN, k))
    for r in rows_a[1:4]:
        assert r[7] != 1 or r[9] == argon2id_builtin(r[1], r[2], r[5], r[6], r[8]), "built-in Argon2id disagrees"

    # The core's own SHA-256, HMAC-SHA256 and BLAKE2b, against Python's: random lengths, and those around the block
    # sizes (SHA-256's padding spills over at 56 bytes; HMAC hashes a key longer than 64; BLAKE2b's block is 128).
    rows_h = []
    g = _stream("hash")
    edges = (0, 1, 55, 56, 63, 64, 65, 119, 120, 127, 128, 129, 255, 256, 257)
    for algo in ("sha256", "hmac-sha256", "blake2b"):
        for j in range(len(edges) + 15):
            n = edges[j] if j < len(edges) else next(g) + next(g) % 64
            data = _take(g, n)
            key = b""
            if algo == "hmac-sha256":
                key = _take(g, (0, 1, 32, 63, 64, 65, 131)[j % 7] if j < 14 else next(g) % 140)
            length = 1 + next(g) % 64 if algo == "blake2b" and j % 3 else (64 if algo == "blake2b" else 32)
            if algo == "sha256":
                out = hashlib.sha256(data).digest()
            elif algo == "hmac-sha256":
                out = hmac.new(key, data, hashlib.sha256).digest()
            else:
                out = hashlib.blake2b(data, digest_size=length).digest()
            rows_h.append((f"{algo}-{j:02}", algo, key, data, length, out))

    # Feistel alone, every length, with edge entropies.
    g = _stream("feistel")
    for n in ENTROPY_LENGTHS:
        for j, e in enumerate((bytes(n), b"\xff" * n, *(_take(g, n) for _ in range(4)))):
            key = _take(g, KEY_LEN)
            m = mask_entropy(e, key)
            assert unmask_entropy(m, key) == e and m != e
            rows_f.append((f"n{n}-{j}", key, e, m))

    # End to end, with the v1 Argon2id.
    g = _stream("v1")
    for name, password, words in V1_PASSWORDS:
        if words is None:
            n = ENTROPY_LENGTHS[next(g) % len(ENTROPY_LENGTHS)]
            words = " ".join(entropy_to_words(_take(g, n)))
        key = derive_key(password)
        masked = entropy_to_words(mask_entropy(words_to_entropy(words.split()), key))
        assert unmask(masked, password) == words.split()
        rows_v.append((name, password, password_bytes(password), words, key, " ".join(masked)))
    assert rows_v[3][4] == rows_v[4][4], "NFKD: composed and decomposed must give the same key"

    def tsv(path, header, rows):
        with open(os.path.join(vec, path), "w", encoding="utf-8", newline="\n") as f:
            f.write("# " + "\t".join(header) + "\n")
            for r in rows:
                f.write("\t".join(x.hex() if isinstance(x, bytes) else str(x) for x in r) + "\n")

    os.makedirs(vec, exist_ok=True)
    tsv("argon2-vectors.tsv", ("name", "password", "salt", "secret", "ad", "t", "m_kib", "p", "length", "tag"), rows_a)
    tsv("feistel-vectors.tsv", ("name", "key", "entropy", "masked"), rows_f)
    tsv("hash-vectors.tsv", ("name", "algorithm", "key", "data", "length", "digest"), rows_h)
    tsv("seedcoy-v1-vectors.tsv", ("name", "password", "password_nfkd_utf8", "words", "key", "masked_words"), rows_v)
    with open(os.path.join(root, KOTLIN_VECTORS), "w", encoding="ascii", newline="\n") as f:
        f.write(kotlin_vectors(root))


def read_tsv(root: str, name: str) -> "list[list[str]]":
    with open(os.path.join(root, "vectors", name), encoding="utf-8") as f:
        return [line.rstrip("\n").split("\t") for line in f if line.strip() and not line.startswith("#")]


KOTLIN_VECTORS = "core/src/commonTest/kotlin/rs/zivke/seedcoy/core/Vectors.kt"


def _kt(s: str) -> str:
    """A Kotlin string literal. Non-ASCII as \\u escapes, so the file is plain ASCII."""
    out = []
    for ch in s:
        if ch in '"\\$':
            out.append("\\" + ch)
        elif 32 <= ord(ch) < 127:
            out.append(ch)
        else:
            out.extend(f"\\u{u:04x}" for u in struct.unpack(f"<{len(ch.encode('utf-16-le')) // 2}H",
                                                            ch.encode("utf-16-le")))
    return '"' + "".join(out) + '"'


def kotlin_vectors(root: str) -> str:
    """The Kotlin test vectors, made from vectors/*.tsv (the tests check that the file is up to date)."""
    lines = [
        "// SPDX-License-Identifier: 0BSD",
        "// Copyright (C) 2026 zivke",
        "// Generated by `python3 tools/seedcoy.py vectors` from vectors/*.tsv. Do not edit.",
        "",
        "package rs.zivke.seedcoy.core",
        "",
        "internal class Argon2Vector(val name: String, val password: String, val salt: String, val secret: String,",
        "    val ad: String, val t: Int, val mKib: Int, val p: Int, val length: Int, val tag: String)",
        "internal class FeistelVector(val name: String, val key: String, val entropy: String, val masked: String)",
        "internal class V1Vector(val name: String, val password: String, val passwordNfkdUtf8: String,",
        "    val words: String, val key: String, val maskedWords: String)",
        "internal class Bip39Vector(val entropy: String, val words: String)",
        "internal class HashVector(val name: String, val algorithm: String, val key: String, val data: String,",
        "    val length: Int, val digest: String)",
        "",
        "internal object Vectors {",
        "    val argon2 = listOf(",
    ]
    for r in read_tsv(root, "argon2-vectors.tsv"):
        lines.append(f"        Argon2Vector({', '.join(_kt(x) for x in r[:5])}, {r[5]}, {int(r[6])}, {int(r[7])}, "
                     f"{int(r[8])}, {_kt(r[9])}),")
    lines += ["    )", "    val feistel = listOf("]
    for r in read_tsv(root, "feistel-vectors.tsv"):
        lines.append(f"        FeistelVector({', '.join(_kt(x) for x in r)}),")
    lines += ["    )", "    val v1 = listOf("]
    for r in read_tsv(root, "seedcoy-v1-vectors.tsv"):
        lines.append(f"        V1Vector(\n            " + ",\n            ".join(_kt(x) for x in r) + ",\n        ),")
    lines += ["    )", "    val hashes = listOf("]
    for r in read_tsv(root, "hash-vectors.tsv"):
        lines.append(f"        HashVector({', '.join(_kt(x) for x in r[:4])}, {int(r[4])}, {_kt(r[5])}),")
    lines += ["    )", "    val bip39 = listOf("]
    for e, w in read_tsv(root, "bip39-vectors.tsv"):
        lines.append(f"        Bip39Vector({_kt(e)}, {_kt(w)}),")
    lines += ["    )", "}", ""]
    return "\n".join(lines)


# ------------------------------------------------------ built-in Argon2id ---
#
# Last resort, for a machine where neither package can be installed: Argon2id (RFC 9106, one lane,
# no secret or associated data) in plain Python, from SeedTag's seedtag.py. Slow (about a minute per
# password tried, and 90 MB of memory) and not constant-time, which is no concern for your own
# phrase on an offline machine. Checked against the same vectors as the packages.

_M32, _M64 = 0xFFFFFFFF, 0xFFFFFFFFFFFFFFFF
_BLOCK = struct.Struct("<128Q")  # an Argon2 block: 1024 bytes, 128 little-endian 64-bit words


def _blake2b_long(data: bytes, length: int) -> bytes:
    """H' (RFC 9106 section 3.3): a hash of any length, built from BLAKE2b."""
    data = struct.pack("<I", length) + data
    if length <= 64:
        return hashlib.blake2b(data, digest_size=length).digest()
    r = (length + 31) // 32 - 2
    v = hashlib.blake2b(data, digest_size=64).digest()
    out = [v[:32]]
    for _ in range(r - 1):
        v = hashlib.blake2b(v, digest_size=64).digest()
        out.append(v[:32])
    out.append(hashlib.blake2b(v, digest_size=length - 32 * r).digest())
    return b"".join(out)


def _gb_indexes():
    """The (a, b, c, d) word indexes of GB, in order, for the 8 row and then 8 column permutations
    of the compression function G (RFC 9106 section 3.5), over a block as 128 words."""
    rows = [[16 * i + k for k in range(16)] for i in range(8)]
    cols = [[2 * i + 16 * k + h for k in range(8) for h in (0, 1)] for i in range(8)]
    out = []
    for v in rows + cols:
        out += [(v[0], v[4], v[8], v[12]), (v[1], v[5], v[9], v[13]),
                (v[2], v[6], v[10], v[14]), (v[3], v[7], v[11], v[15]),
                (v[0], v[5], v[10], v[15]), (v[1], v[6], v[11], v[12]),
                (v[2], v[7], v[8], v[13]), (v[3], v[4], v[9], v[14])]
    return out


_GB = _gb_indexes()


def _compress(x: int, y: int) -> int:
    """G(X, Y) on two blocks, each held as one 8192-bit little-endian int."""
    r = x ^ y
    v = list(_BLOCK.unpack(r.to_bytes(1024, "little")))
    for a, b, c, d in _GB:
        va, vb, vc, vd = v[a], v[b], v[c], v[d]
        va = (va + vb + 2 * (va & _M32) * (vb & _M32)) & _M64
        vd ^= va
        vd = (vd >> 32) | ((vd << 32) & _M64)
        vc = (vc + vd + 2 * (vc & _M32) * (vd & _M32)) & _M64
        vb ^= vc
        vb = (vb >> 24) | ((vb << 40) & _M64)
        va = (va + vb + 2 * (va & _M32) * (vb & _M32)) & _M64
        vd ^= va
        vd = (vd >> 16) | ((vd << 48) & _M64)
        vc = (vc + vd + 2 * (vc & _M32) * (vd & _M32)) & _M64
        vb ^= vc
        vb = (vb >> 63) | ((vb << 1) & _M64)
        v[a], v[b], v[c], v[d] = va, vb, vc, vd
    return int.from_bytes(_BLOCK.pack(*v), "little") ^ r


def argon2id_builtin(pw: bytes, salt: bytes, t: int, m_kib: int, length: int) -> bytes:
    """Argon2id v1.3 with parallelism 1, t passes over m_kib KiB, a length-byte tag."""
    p, kind, version = 1, 2, 0x13
    h0 = hashlib.blake2b(
        struct.pack("<6I", p, length, m_kib, t, version, kind)
        + struct.pack("<I", len(pw)) + pw + struct.pack("<I", len(salt)) + salt
        + struct.pack("<II", 0, 0),  # no secret, no associated data
        digest_size=64).digest()
    q = 4 * (m_kib // 4)  # blocks in the one lane
    if q < 8:
        raise ValueError("Argon2id needs at least 8 KiB")
    seg = q // 4
    mem = [0] * q
    for i in (0, 1):
        mem[i] = int.from_bytes(_blake2b_long(h0 + struct.pack("<II", i, 0), 1024), "little")
    for r in range(t):
        for s in range(4):
            independent = r == 0 and s < 2  # Argon2id: data-independent addressing here (3.4.1.2)
            counter = 0
            addresses = ()
            for k in range(2 if r == 0 and s == 0 else 0, seg):
                j = s * seg + k
                prev = mem[j - 1]  # j - 1 is -1 only for j == 0: the last block, as it should be
                if independent:
                    if k % 128 == 0 or not addresses:
                        counter += 1
                        z = int.from_bytes(struct.pack("<7Q", r, 0, s, q, t, kind, counter), "little")
                        addresses = _BLOCK.unpack(_compress(0, _compress(0, z)).to_bytes(1024, "little"))
                    j1 = addresses[k % 128] & _M32
                else:
                    j1 = prev & _M32
                # Which earlier block to mix in (3.4.2), the lane always being this one.
                if r == 0:
                    area, origin = j - 1, 0
                else:
                    area, origin = q - seg + k - 1, (s + 1) * seg % q
                x = (j1 * j1) >> 32
                ref = mem[(origin + area - 1 - ((area * x) >> 32)) % q]
                new = _compress(prev, ref)
                mem[j] = new if r == 0 else mem[j] ^ new
    return _blake2b_long(mem[q - 1].to_bytes(1024, "little"), length)


# ------------------------------------------------------------- apk-cert ----

# The app's certificate, checked with the standard library alone (from SeedTag), so that an heir needs neither the
# Android SDK nor a JDK. The same digest as tools/release-cert.sha256, which tools/sign-release.sh signs with
# (test_seedcoy checks they agree). Empty until the first signed release: apk-cert then can't say "genuine".
RELEASE_CERT_SHA256 = ""

# APK Signature Scheme blocks (source.android.com, "APK Signature Scheme v2" and "v3"). Android 9 and later use the
# newest scheme the APK has, Android 8 uses v2; Seedcoy needs Android 8, so the old JAR signature (v1) never counts.
_APK_SCHEMES = {0x7109871A: "v2", 0xF05368C0: "v3", 0x1B93AD61: "v3.1"}


class ApkError(ValueError):
    pass


def _lp(buf: bytes, pos: int) -> "tuple[bytes, int]":
    """A length-prefixed (uint32, little-endian) field at [pos], and the position after it."""
    if pos + 4 > len(buf):
        raise ApkError("the APK's signature block is damaged")
    end = pos + 4 + int.from_bytes(buf[pos:pos + 4], "little")
    if end > len(buf):
        raise ApkError("the APK's signature block is damaged")
    return buf[pos + 4:end], end


def _lp_items(buf: bytes) -> "list[bytes]":
    items, pos = [], 0
    while pos < len(buf):
        item, pos = _lp(buf, pos)
        items.append(item)
    return items


def apk_signers(data: bytes) -> "dict[str, list[str]]":
    """For each signature scheme block in an APK, the SHA-256 of each signer's certificate (hex). Reads only:
    the signatures themselves are Android's to check, at install."""
    eocd = data.rfind(b"PK\x05\x06", max(0, len(data) - 65557))
    if eocd < 0 or eocd + 22 > len(data):
        raise ApkError("this isn't an APK (not a ZIP file)")
    cd = int.from_bytes(data[eocd + 16:eocd + 20], "little")
    if cd < 32 or cd > eocd or data[cd - 16:cd] != b"APK Sig Block 42":
        raise ApkError("this APK has no signature of scheme v2 or later, which every Seedcoy release has")
    size = int.from_bytes(data[cd - 24:cd - 16], "little")
    start = cd - size - 8
    if size < 24 or start < 0 or int.from_bytes(data[start:start + 8], "little") != size:
        raise ApkError("the APK's signature block is damaged")
    pairs, pos, found = data[start + 8:cd - 24], 0, {}
    while pos < len(pairs):
        if pos + 12 > len(pairs):
            raise ApkError("the APK's signature block is damaged")
        n = int.from_bytes(pairs[pos:pos + 8], "little")
        if n < 4 or pos + 8 + n > len(pairs):
            raise ApkError("the APK's signature block is damaged")
        scheme = _APK_SCHEMES.get(int.from_bytes(pairs[pos + 8:pos + 12], "little"))
        if scheme:
            signers, _ = _lp(pairs[pos + 12:pos + 8 + n], 0)
            digests = []
            for signer in _lp_items(signers):
                signed_data, _ = _lp(signer, 0)
                _, p = _lp(signed_data, 0)  # the digests
                certs, _ = _lp(signed_data, p)
                first = _lp_items(certs)[:1]
                if not first:
                    raise ApkError("the APK's signature block is damaged")
                digests.append(hashlib.sha256(first[0]).hexdigest())
            found[scheme] = digests
        pos += 8 + n
    if not found:
        raise ApkError("this APK has no signature of scheme v2 or later, which every Seedcoy release has")
    return found


def _apk_cert(argv: "list[str]") -> int:
    if len(argv) != 1 or not os.path.isfile(argv[0]):
        print("apk-cert needs the app file: python3 -I -S seedcoy.py apk-cert seedcoy.apk", file=sys.stderr)
        return 2
    with open(argv[0], "rb") as fh:
        data = fh.read()
    print(f"file SHA-256:        {hashlib.sha256(data).hexdigest()}  (compare with seedcoy.apk.sha256 from the release)")
    try:
        found = apk_signers(data)
    except ApkError as e:
        print(f"FAIL: {e}. Don't install it.", file=sys.stderr)
        return 1
    certs = sorted({d for digests in found.values() for d in digests})
    for d in certs:
        print(f"certificate SHA-256: {d}  ({', '.join(s for s in found if d in found[s])})")
    if any(len(digests) != 1 for digests in found.values()):
        print("NOT GENUINE: signed by more than one key; Seedcoy releases have one. Don't install it.")
        return 1
    if not RELEASE_CERT_SHA256:
        print("UNKNOWN: this copy of seedcoy.py has no release certificate to compare with (it's from before the first "
              "signed release). Compare the certificate above with the one the release page and README publish.")
        return 3
    if certs != [RELEASE_CERT_SHA256]:
        print("NOT GENUINE: this isn't Seedcoy's release certificate. Don't install it.")
        return 1
    print("OK: signed with Seedcoy's release certificate (Android checks the signature itself when installing it).")
    return 0


# ------------------------------------------------------------------ CLI ----

def _read_words(prompt: str) -> "list[str]":
    words = normalize_words(getpass.getpass(prompt))
    words_to_entropy(words)  # fails early, before the slow key derivation
    return words


def _print_words(title: str, words: "list[str]") -> None:
    print(title)
    for i in range(0, len(words), 4):
        print("  " + "  ".join(f"{i + k + 1:>2}. {w:<9}" for k, w in enumerate(words[i:i + 4])).rstrip())


def main(argv: "list[str]") -> int:
    global builtin_only
    args = [a for a in argv if a != "--builtin"]
    builtin_only = len(args) != len(argv)
    cmd = args[0] if args else ""
    if cmd == "apk-cert":
        if builtin_only:
            print("apk-cert needs no Argon2id: leave out --builtin.", file=sys.stderr)
            return 64
        return _apk_cert(args[1:])
    try:
        if cmd == "mask" and len(args) == 1:
            words = _read_words("Real seed phrase (hidden): ")
            password = getpass.getpass("Password (hidden): ")
            if password != getpass.getpass("Password again: "):
                print("The passwords differ. Nothing was masked.", file=sys.stderr)
                return 1
            masked = mask(words, password)
            if unmask(masked, password) != words:  # never expected: a broken backend
                print("Self-check failed: the masked phrase doesn't unmask. Don't use it.", file=sys.stderr)
                return 2
            _print_words(f"Masked phrase (Seedcoy {FORMAT}, {len(masked)} words):", masked)
            print("Write it down with no label: it's a valid seed phrase of a different, empty wallet. The version "
                  f"({FORMAT}) goes on the password's copies, never next to these words.", file=sys.stderr)
            return 0
        if cmd == "unmask" and len(args) == 1:
            words = _read_words("Masked seed phrase (hidden): ")
            password = getpass.getpass("Password (hidden): ")
            _print_words(f"Unmasked phrase (Seedcoy {FORMAT}, {len(words)} words):", unmask(words, password))
            print("Every password gives a valid phrase: check that this is your wallet before relying on it.",
                  file=sys.stderr)
            return 0
        if cmd == "selftest" and len(args) == 1:
            ok = self_test()
            print(f"Argon2id from {kdf_used}: " + ("known answer OK" if ok else "WRONG ANSWER, don't use it"))
            return 0 if ok else 2
        if cmd == "vectors" and len(args) == 1:
            write_vectors(os.getcwd())
            print("wrote vectors/*.tsv and " + KOTLIN_VECTORS)
            return 0
    except (ValueError, NoArgon2) as e:
        print(f"error: {e}", file=sys.stderr)
        return 1
    except (KeyboardInterrupt, EOFError):
        print(file=sys.stderr)
        return 130
    print(__doc__.split("\n\n")[1], file=sys.stderr)
    print("usage: seedcoy.py [--builtin] mask | unmask | selftest | vectors   or   seedcoy.py apk-cert APK",
          file=sys.stderr)
    return 64


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
