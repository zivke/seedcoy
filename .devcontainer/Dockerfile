# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke
# From SeedTag's Dockerfile. Same devcontainers base family as the other projects.
# The vscode user, sudo, git, curl and jq come from the base image.
# Pinned by digest, so a changed tag can't slip in a different image. To update:
#   curl -fsSI -H "Accept: application/vnd.oci.image.index.v1+json" \
#     https://mcr.microsoft.com/v2/devcontainers/base/manifests/ubuntu-24.04 | grep -i docker-content-digest
FROM mcr.microsoft.com/devcontainers/base:ubuntu-24.04@sha256:d94c97dd9cacf183d0a6fd12a8e87b526e9e928307674ae9c94139139c0c6eae

ARG DEBIAN_FRONTEND=noninteractive

# JDK 21: Gradle, AGP, the Kotlin compiler and the SDK tools are all Java.
# Python + argon2: tools/seedcoy.py and its tests. Ubuntu's python3-cryptography (41)
# has no Argon2id, so seedcoy.py uses python3-argon2 (argon2-cffi): same algorithm,
# same bytes. python3-yaml: tools/check-workflows.py. (`make test-py` needs cryptography >= 44 for the Argon2 vectors with
# several lanes; the image installs it with pip below.) libgl1, libfontconfig1 and fonts-dejavu-core:
# ScreensTest (`make test-shared`, `make screenshots`) draws the screens with Skia, whose native library links
# libGL and fontconfig even when drawing off screen, and needs a font for the text.
# Not pinned: the digest above fixes only what's already in the base
# image; these come from Ubuntu's archive as it is on the day the image is built, so two builds can
# get a different JDK or Python update. apt checks Ubuntu's signatures, so they're genuine. To fix them
# to a date instead, use `apt-get update --snapshot <YYYYMMDDTHHMMSSZ>` (Ubuntu 24.04's snapshot archive).
RUN apt-get update && apt-get install -y --no-install-recommends \
      openjdk-21-jdk-headless python3 python3-pip python3-argon2 python3-yaml \
      make unzip zip \
      libgl1 libfontconfig1 fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*

# Android SDK. No login is needed, so it lives in the image rather than a
# volume: command-line tools first, then the packages AGP 9.5 builds with
# (compileSdk 37.1, which Compose Multiplatform 1.13 needs, and AGP's default build-tools).
# Build number and SHA-256 of the Linux command-line tools, both from the
# download table on https://developer.android.com/studio. Change them together.
ARG CMDLINE_TOOLS_BUILD=15859902
ARG CMDLINE_TOOLS_SHA256=4e4c464f145a7512b57d088ac6c278c03c9eea610886b35a5e0804e74eedf583
ARG ANDROID_PLATFORM=android-37.1
ARG ANDROID_BUILD_TOOLS=36.0.0
# SHA-256 of the SDK files that go into the APK's compilation: core-lambda-stubs.jar (D8's),
# and of the tools tools/check-apk.sh checks every APK with: aapt2 (reads the manifest) and
# apksigner (the script and its jar; verifies the signature).
# sdkmanager installs whatever revision Google's index currently lists, so a new revision
# fails the build here instead of slipping in. Change them with the ARGs above.
# android.jar of android-37.1 (r1): it shapes the APK (manifest attributes, R8's library), so a different one would
# build a different app. Read in the dev container on 2026-12-09 and 2026-12-10 (the board's SC seat, then again).
ARG ANDROID_JAR_SHA256=d827b4304f0144ad6332f7a236ccf0659f6bd845f5ba739db475d9e822272c85
ARG LAMBDA_STUBS_SHA256=2feb8df434cae3218ed9ffe9bae01ddec101d1dc5e12824c4209f61e283e0d3d
ARG AAPT2_SHA256=1a6a396b9cd071f7040071fdd108718cb98c3c9f4960044f373b288993d19eb7
ARG APKSIGNER_SHA256=b47549e373b895ce6ca620d0c7887e674d9615ffa837a86ac601dcfd04adb0f0
ARG APKSIGNER_JAR_SHA256=3716d9311e55d2b0918a2fd9d54ba9e406c5f6abeea700b287f11259bc163dec

ENV ANDROID_HOME=/opt/android-sdk
# check-apk.sh uses these build-tools, the hashed ones, even if a newer version shows up in the SDK.
ENV BUILD_TOOLS=${ANDROID_HOME}/build-tools/${ANDROID_BUILD_TOOLS}
ENV PATH=${ANDROID_HOME}/cmdline-tools/latest/bin:${ANDROID_HOME}/platform-tools:${ANDROID_HOME}/build-tools/${ANDROID_BUILD_TOOLS}:${PATH}

# `sdkmanager --licenses` accepts the Android SDK license agreements for you.
# curl retries a dropped connection (a CI run failed on one, curl exit 92); whatever it gets
# is still checked against the zip's published SHA-256; sdkmanager then checks every
# package it installs against the checksums in Google's repository index.
# The SDK is owned by vscode, but AGP can't fetch anything extra: gradle.properties has
# android.builder.sdkDownload=false, so a missing package fails the build instead.
RUN mkdir -p ${ANDROID_HOME}/cmdline-tools \
    && curl -fsSL --retry 3 --retry-all-errors --retry-delay 5 -o /tmp/cmdline-tools.zip \
         https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_BUILD}_latest.zip \
    && echo "${CMDLINE_TOOLS_SHA256}  /tmp/cmdline-tools.zip" | sha256sum -c - \
    && unzip -q /tmp/cmdline-tools.zip -d ${ANDROID_HOME}/cmdline-tools \
    && mv ${ANDROID_HOME}/cmdline-tools/cmdline-tools ${ANDROID_HOME}/cmdline-tools/latest \
    && rm /tmp/cmdline-tools.zip \
    && yes | sdkmanager --licenses >/dev/null \
    && sdkmanager "platform-tools" "platforms;${ANDROID_PLATFORM}" "build-tools;${ANDROID_BUILD_TOOLS}" \
    && echo "android.jar ${ANDROID_PLATFORM}: $(sha256sum ${ANDROID_HOME}/platforms/${ANDROID_PLATFORM}/android.jar)" \
    && if [ -n "${ANDROID_JAR_SHA256}" ]; then echo "${ANDROID_JAR_SHA256}  ${ANDROID_HOME}/platforms/${ANDROID_PLATFORM}/android.jar" | sha256sum -c -; fi \
    && printf '%s  %s\n' \
         "${LAMBDA_STUBS_SHA256}" "${ANDROID_HOME}/build-tools/${ANDROID_BUILD_TOOLS}/core-lambda-stubs.jar" \
         "${AAPT2_SHA256}" "${ANDROID_HOME}/build-tools/${ANDROID_BUILD_TOOLS}/aapt2" \
         "${APKSIGNER_SHA256}" "${ANDROID_HOME}/build-tools/${ANDROID_BUILD_TOOLS}/apksigner" \
         "${APKSIGNER_JAR_SHA256}" "${ANDROID_HOME}/build-tools/${ANDROID_BUILD_TOOLS}/lib/apksigner.jar" \
       | sha256sum -c - \
    && chown -R vscode:vscode ${ANDROID_HOME}

# cryptography >= 44 (Argon2id with several lanes, for the test vectors), from PyPI with its hash checked.
# Update both together: https://pypi.org/project/cryptography/#files
COPY requirements-dev.txt /tmp/requirements-dev.txt
RUN pip3 install --break-system-packages --require-hashes --only-binary :all: -r /tmp/requirements-dev.txt \
    && rm /tmp/requirements-dev.txt

USER vscode
