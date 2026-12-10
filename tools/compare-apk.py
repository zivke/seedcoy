#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke
"""
compare-apk.py - is a signed Seedcoy release the APK you built yourself?

    python3 -I -S tools/compare-apk.py seedcoy.apk seedcoy-unsigned.apk

Signing a release (tools/sign-release.sh, apksigner: APK Signature Scheme v2 and v3, no v1) adds the APK Signing
Block, and apksigner also pads stored entries' extra fields to align them, which moves every offset after them. What
the app is made of doesn't change: the same files, in the same order, with the same compression and the same
compressed bytes. This compares exactly that, entry by entry, ignoring the signing block, extra-field padding and
offsets. IDENTICAL means the release is your build of the same source, signed. The signature itself is Android's to
check, and `seedcoy.py apk-cert` says whose it is. Standard library only.
"""

import hashlib
import struct
import sys
import zipfile

MAGIC = b"APK Sig Block 42"


def is_signed(path: str) -> bool:
    """Whether the APK has an APK Signing Block before its central directory."""
    with open(path, "rb") as f:
        data = f.read()
    eocd = data.rfind(b"PK\x05\x06", max(0, len(data) - 65557))
    if eocd < 0 or eocd + 22 > len(data):
        raise ValueError(f"{path} isn't a ZIP file")
    cd = int.from_bytes(data[eocd + 16:eocd + 20], "little")
    return cd >= 16 and data[cd - 16:cd] == MAGIC


def entries(path: str) -> "list[tuple[str, int, int, int, str]]":
    """Each entry: name, compression method, CRC-32, uncompressed size and the SHA-256 of its stored bytes."""
    out = []
    with zipfile.ZipFile(path) as z, open(path, "rb") as f:
        for i in z.infolist():
            f.seek(i.header_offset)
            head = f.read(30)
            if head[:4] != b"PK\x03\x04":
                raise ValueError(f"{path}: damaged entry {i.filename!r}")
            name_len, extra_len = struct.unpack("<HH", head[26:30])
            f.seek(i.header_offset + 30 + name_len + extra_len)
            raw = f.read(i.compress_size)
            out.append((i.filename, i.compress_type, i.CRC, i.file_size, hashlib.sha256(raw).hexdigest()))
    return out


def main(argv: "list[str]") -> int:
    if len(argv) != 2:
        print(__doc__.strip(), file=sys.stderr)
        return 64
    release, mine = argv
    try:
        if is_signed(mine):
            print(f"{mine} is signed: give your own unsigned build second.", file=sys.stderr)
            return 64
        if not is_signed(release):
            print(f"{release} isn't signed: give the release first.", file=sys.stderr)
            return 64
        a, b = entries(release), entries(mine)
    except (OSError, ValueError, zipfile.BadZipFile) as e:
        print(f"error: {e}", file=sys.stderr)
        return 1
    if a == b:
        print(f"IDENTICAL: the same {len(a)} entries, in the same order, with the same bytes. The release is this "
              "build, signed.")
        return 0
    names_a, names_b = [e[0] for e in a], [e[0] for e in b]
    if names_a != names_b:
        print(f"DIFFERENT: the entries differ (only in the release: {sorted(set(names_a) - set(names_b))[:10]}; "
              f"only in yours: {sorted(set(names_b) - set(names_a))[:10]}; or their order).")
    else:
        changed = [x[0] for x, y in zip(a, b) if x != y]
        print(f"DIFFERENT: {len(changed)} entries differ, such as {changed[:10]}.")
    print("Check that you built the release's tag in the dev container (README, Build integrity).")
    return 1


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
