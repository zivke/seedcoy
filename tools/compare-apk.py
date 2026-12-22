#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke
"""
compare-apk.py - is a signed Seedcoy release the APK you built yourself?

    python3 -I -S tools/compare-apk.py seedcoy.apk seedcoy-unsigned.apk

Signing a release (tools/sign-release.sh, apksigner: APK Signature Scheme v2 and v3, no v1) adds the APK Signing
Block, and apksigner also pads stored entries' extra fields to align them, which moves every offset after them. What
the app is made of doesn't change: the same files, in the same order, with the same compression and the same
compressed bytes. This checks three things:

 1. The layout: both files are entries one after another from the first byte, the signing block (the release only),
    the central directory and the end record, with nothing in between, after or repeated. Anything else is refused,
    not guessed at: another reader, Android's included, could see another app in it.
 2. The entries: names, order, compression and stored bytes.
 3. The signature, with the Android SDK's `apksigner verify`: valid, v2 and v3, no v1, one signer.

IDENTICAL (exit 0) means the release is your build of the same source, signed. Without apksigner (ANDROID_HOME or
PATH) the best answer is SAME ENTRIES, exit 3. Whose signature it is, `seedcoy.py apk-cert` says. Not compared: the
entries' extra fields (the padding) and dates. Standard library only.
"""

import glob
import hashlib
import os
import shutil
import struct
import subprocess
import sys

MAGIC = b"APK Sig Block 42"
LOCAL, CENTRAL, END = b"PK\x03\x04", b"PK\x01\x02", b"PK\x05\x06"
# apksigner aligns native libraries to 16 KiB, so an extra field is never longer than that and its own header.
MAX_EXTRA = 16384 + 6


def layout(path: str) -> "tuple[bool, list[tuple]]":
    """
    Whether the APK has a signing block, and each entry (name, method, flags, CRC-32, size, SHA-256 of its stored
    bytes). ValueError for any layout but the one a build or apksigner writes.
    """
    with open(path, "rb") as f:
        data = f.read()

    def bad(what: str) -> ValueError:
        return ValueError(f"{path}: {what}: not laid out as a build or apksigner writes it")
    end = len(data) - 22
    if end < 0 or data[end:end + 4] != END:
        raise bad("no end record in the last 22 bytes (not a ZIP file, a comment, or data after it)")
    disk, cd_disk, here, total, cd_size, cd, comment = struct.unpack("<HHHHIIH", data[end + 4:])
    if disk or cd_disk or here != total or comment or cd + cd_size != end:
        raise bad("an end record that doesn't fit the file")

    out, spans, pos, names = [], [], cd, set()
    for _ in range(total):
        head = data[pos:pos + 46]
        if len(head) != 46 or head[:4] != CENTRAL or pos + 46 > end:
            raise bad("a damaged central directory")
        flags, method = struct.unpack("<HH", head[8:12])
        crc, packed, size, n, x, c = struct.unpack("<IIIHHH", head[16:34])
        offset = struct.unpack("<I", head[42:46])[0]
        name = data[pos + 46:pos + 46 + n]
        if x or c:
            raise bad("an extra field or a comment in the central directory")
        pos += 46 + n
        if name in names:
            raise bad(f"two entries named {name!r}")
        names.add(name)
        # Bit 11 says the name is UTF-8. No others: encrypted, or sizes given after the data.
        if flags & ~0x0800 or method not in (0, 8):
            raise bad(f"unexpected flags or compression for {name!r}")
        spans.append((offset, name, flags, method, crc, packed, size))
    if pos != end:
        raise bad("data after the central directory's entries")

    pos = 0
    for offset, name, flags, method, crc, packed, size in spans:
        head = data[offset:offset + 30]
        if offset != pos or len(head) != 30 or head[:4] != LOCAL:
            raise bad(f"{name!r} doesn't start where the entry before it ends")
        l_flags, l_method = struct.unpack("<HH", head[6:10])
        l_crc, l_packed, l_size, n, x = struct.unpack("<IIIHH", head[14:30])
        start = offset + 30 + n + x
        if data[offset + 30:offset + 30 + n] != name or x > MAX_EXTRA or \
                (l_flags, l_method, l_crc, l_packed, l_size) != (flags, method, crc, packed, size):
            raise bad(f"{name!r}'s own header disagrees with the central directory")
        pos = start + packed
        if pos > cd:
            raise bad(f"{name!r} runs into the central directory")
        out.append((name.decode("utf-8", "replace"), method, flags, crc, size,
                    hashlib.sha256(data[start:pos]).hexdigest()))
    if pos == cd:
        return False, out
    # Between the last entry and the central directory: one signing block, filling the space (its start may be aligned
    # to 4096 bytes with zeros).
    if data[cd - 16:cd] != MAGIC or cd - pos < 32:
        raise bad("data between the entries and the central directory that isn't a signing block")
    block = struct.unpack("<Q", data[cd - 24:cd - 16])[0] + 8
    first = cd - block
    if block < 32 or first < pos or first - pos >= 4096 or data[pos:first].strip(b"\0") or \
            struct.unpack("<Q", data[first:first + 8])[0] + 8 != block:
        raise bad("a signing block that doesn't fit")
    return True, out


def find_apksigner() -> "str | None":
    """apksigner from the newest build-tools of ANDROID_HOME (or ANDROID_SDK_ROOT), or from PATH."""
    sdk = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if sdk:
        found = [p for p in glob.glob(os.path.join(glob.escape(sdk), "build-tools", "*", "apksigner")) if os.access(p, os.X_OK)]
        if found:
            return max(found, key=lambda p: [int(s) if s.isdigit() else -1
                                             for s in os.path.basename(os.path.dirname(p)).split(".")])
    return shutil.which("apksigner")


def signature_problem(tool: str, path: str) -> "str | None":
    """What's wrong with the signature, as tools/sign-release.sh checks it; None if nothing."""
    r = subprocess.run([tool, "verify", "-v", "--min-sdk-version", "26", os.path.abspath(path)],
                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT, universal_newlines=True)
    if r.returncode != 0:
        return "apksigner says it isn't valid: " + (r.stdout.strip().splitlines() or ["(no reason given)"])[0]
    for want in ("Verified using v1 scheme (JAR signing): false",
                 "Verified using v2 scheme (APK Signature Scheme v2): true",
                 "Verified using v3 scheme (APK Signature Scheme v3): true",
                 "Number of signers: 1"):
        if want not in r.stdout.splitlines():
            return f'apksigner doesn\'t say "{want}", as it does for every release'
    return None


def main(argv: "list[str]") -> int:
    if len(argv) != 2:
        print(__doc__.strip(), file=sys.stderr)
        return 64
    release, mine = argv
    try:
        signed, a = layout(release)
        mine_signed, b = layout(mine)
    except (OSError, ValueError) as e:
        print(f"error: {e}", file=sys.stderr)
        return 1
    if mine_signed:
        print(f"{mine} is signed: give your own unsigned build second.", file=sys.stderr)
        return 64
    if not signed:
        print(f"{release} isn't signed: give the release first.", file=sys.stderr)
        return 64
    if a != b:
        names_a, names_b = [e[0] for e in a], [e[0] for e in b]
        if names_a != names_b:
            print(f"DIFFERENT: the entries differ (only in the release: {sorted(set(names_a) - set(names_b))[:10]}; "
                  f"only in yours: {sorted(set(names_b) - set(names_a))[:10]}; or their order).")
        else:
            changed = [x[0] for x, y in zip(a, b) if x != y]
            print(f"DIFFERENT: {len(changed)} entries differ, such as {changed[:10]}.")
        print("Check that you built the release's tag in the dev container (README, Build integrity).")
        return 1
    tool = find_apksigner()
    if tool is None:
        print(f"SAME ENTRIES: the same {len(a)}, in the same order, with the same bytes. The signature wasn't checked: "
              "there's no apksigner here (set ANDROID_HOME, or run this in the dev container).")
        return 3
    problem = signature_problem(tool, release)
    if problem:
        print(f"BAD SIGNATURE: the entries are the same, but {problem}.")
        return 1
    print(f"IDENTICAL: the same {len(a)} entries, in the same order, with the same bytes, validly signed (v2 and v3, one "
          "signer). The release is this build, signed. Whose signature it is: seedcoy.py apk-cert.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
