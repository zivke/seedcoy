<!--
SPDX-License-Identifier: GPL-3.0-or-later
Copyright (C) 2026 zivke
-->

# Dev container

VS Code dev container for SeedMask's Android build and tests: JDK 21, Android SDK (platform android-37.1),
Gradle cache, adb, Python with `argon2-cffi` and `cryptography` for `tools/seedmask.py`, and Claude Code. Nothing
is installed on the host. Adapted from SeedTag's.

Open the folder in VS Code and run **Reopen in Container**. Then:

```bash
make test          # the format on the JVM + seedmask.py, against vectors/
make debug         # seedmask-debug.apk
make build         # seedmask-unsigned.apk (release, R8), checked by tools/check-apk.sh
```

**iOS can't be built here**: Kotlin/Native's iOS targets and Xcode need macOS. On a Mac, run `make ios-test` and
`make ios-build` (see the main README).

## Connecting a phone

Over the network (Android 11+ wireless debugging, or `adb tcpip 5555` once over USB on the host):

```bash
make connect DEVICE_IP=192.168.1.50
make run-debug
```

Export `SEEDMASK_DEVICE_IP` on the host to preset it. For adb over USB instead, uncomment `runArgs` in
`devcontainer.json`, stop the host's adb server (`adb kill-server`) and rebuild the container.

Use a test phone for development: a phone with adb access can have its apps replaced without notice. Never type a
real seed on it.

## Signing

No signing key is in the container, on purpose: nothing that runs here (build scripts, dependencies, an AI agent)
can sign a fake update. `make build` makes an unsigned APK; sign it on another machine with `apksigner`, and check
it there with `tools/check-apk.sh`. SeedTag's release scripts (`release-tag.sh`, `sign-release.sh`) can be ported
when SeedMask has releases.

## Pinned downloads

The base image is pinned by digest; the Android command-line tools, `core-lambda-stubs.jar`, `aapt2` and
`apksigner` by SHA-256 (the same as SeedTag's). `android.jar` of android-37.1 isn't pinned yet: the image build
prints its SHA-256; check it and put it in the Dockerfile's `ANDROID_JAR_SHA256`.
