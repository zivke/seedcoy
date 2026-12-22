# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke

# Seedcoy build helpers (Android and tests in the dev container; iOS on a Mac).
# Override any variable on the command line, e.g. `make run-debug DEVICE=192.168.1.50:5555`.

PACKAGE      ?= rs.zivke.seedcoy
ACTIVITY     ?= .MainActivity
UNSIGNED_APK ?= seedcoy-unsigned.apk
TEST_APK     ?= seedcoy-release-test.apk
DEBUG_APK    ?= seedcoy-debug.apk
DEBUG_KS     ?= $(HOME)/.android/debug.keystore
ADB_PORT     ?= 5555
DEVICE_IP    ?=
DEVICE       ?=

ADB        := adb $(if $(DEVICE),-s $(DEVICE))
GRADLE_RUN := ./gradlew --console=plain
# Dependency verification strict on every run (from SeedTag): no property or flag elsewhere can make it lenient or
# switch it off. deps-metadata, which writes the checksums, runs without it.
GRADLE     := $(GRADLE_RUN) --dependency-verification=strict
# The iOS builds (Mac) download what Linux never does: above all Kotlin/Native for macOS, the compiler. Until
# `make deps-metadata-ios` has recorded them on a Mac, they're verified leniently (a wrong checksum still shows, as a
# warning); once recorded, strictly, like everything else.
# The iOS libraries are recorded already; the Mac's Kotlin/Native compiler is what's missing, so that's what's looked for.
IOS_PINNED := $(shell grep -q '"kotlin-native-prebuilt-[^"]*macos-aarch64[^"]*"' gradle/verification-metadata.xml 2>/dev/null && echo yes)
GRADLE_IOS := $(GRADLE_RUN) --dependency-verification=$(if $(IOS_PINNED),strict,lenient)
OUT        := androidApp/build/outputs/apk

.DEFAULT_GOAL := help
.PHONY: help test test-core test-shared test-py test-slow build build-test debug install-debug run-debug connect \
        screenshots ios-test ios-project ios-build ios-build-release ios-check ios-pinned deps-metadata deps-metadata-ios check-deps wrapper-check check \
        check-shell check-workflows clean

## help: list the targets
help:
	@sed -n 's/^## //p' $(MAKEFILE_LIST) | awk -F': ' '{ printf "  %-15s %s\n", $$1, $$2 }'

# Every Gradle run first checks the wrapper jar against its pinned SHA-256, and the verification settings (the
# metadata's <configuration> block and gradle.properties) against what tools/check-deps.py allows; the wrapper then
# checks the Gradle download (distributionSha256Sum), and Gradle every dependency (gradle/verification-metadata.xml).
wrapper-check:
	@sha256sum --quiet -c gradle/wrapper/gradle-wrapper.jar.sha256 2>/dev/null \
		|| shasum -a 256 -c gradle/wrapper/gradle-wrapper.jar.sha256 >/dev/null
	@python3 tools/check-deps.py --config >/dev/null

## test: the core and the UI state on the JVM, and seedcoy.py, against the same vectors (no device, no Mac)
test: test-core test-shared test-py

## test-core: the format (core) on the JVM
test-core: wrapper-check
	$(GRADLE) :core:jvmTest

## test-shared: the UI state, the guards, the safety levels (against SAFETY-LEVELS.md), and every screen drawn at four sizes
test-shared: wrapper-check
	$(GRADLE) :shared:testAndroidHostTest :shared:jvmTest

## screenshots: every screen at a phone's, a narrow phone's, a 2x font's and a tablet's size, light and dark, in build/screenshots
screenshots: wrapper-check
	rm -rf build/screenshots
	$(GRADLE) :shared:jvmTest --rerun -Pscreenshots=$(CURDIR)/build/screenshots
	@echo ">> build/screenshots: $$(ls build/screenshots | wc -l) pictures"

## test-py: seedcoy.py against vectors/, and the Kotlin vectors in sync with them
test-py:
	python3 -W error tools/test_seedcoy.py

## test-slow: test-py, plus the built-in Python Argon2id at full size, 64 and 256 MiB (several minutes)
test-slow:
	SEEDCOY_SLOW=1 python3 -W error tools/test_seedcoy.py

## build: unsigned release APK (R8 on), checked by tools/check-apk.sh; sign it outside the container
# Always from scratch, as in CI: an incremental build on top of output from another Gradle home can produce a
# different classes.dex, which would fail sign-release.sh --expect.
build: wrapper-check
	@# The APK records HEAD; built from a changed tree, it holds what HEAD doesn't.
	@# Claude Code's .claude/settings.local.json is in .gitignore, so it never counts; its tracked skills do.
	@if [ -n "$$(git status --porcelain 2>/dev/null)" ]; then \
		echo "!! ================================================================================"; \
		echo "!! Uncommitted changes: this APK records commit $$(git rev-parse --short HEAD) but holds them too."; \
		echo "!! Fine for trying it on a phone; never sign or publish it. Commit first for a release."; \
		echo "!! ================================================================================"; \
	fi
	$(GRADLE) clean :androidApp:assembleRelease
	cp $(OUT)/release/androidApp-release-unsigned.apk $(UNSIGNED_APK)
	tools/check-apk.sh --unsigned $(UNSIGNED_APK)

## build-test: the release build signed with the debug key, to try the R8 output on a phone
build-test: build
	@test -f $(DEBUG_KS) || $(MAKE) debug
	apksigner sign --ks $(DEBUG_KS) --ks-pass pass:android --ks-key-alias androiddebugkey \
		--out $(TEST_APK) $(UNSIGNED_APK)
	rm -f $(TEST_APK).idsig
	tools/check-apk.sh $(TEST_APK)

## debug: debug APK, signed with Android's debug key
debug: wrapper-check
	$(GRADLE) :androidApp:assembleDebug
	cp $(OUT)/debug/androidApp-debug.apk $(DEBUG_APK)
	tools/check-apk.sh --debug $(DEBUG_APK)

## connect: adb over the network (make connect DEVICE_IP=192.168.1.50)
connect:
	@test -n "$(DEVICE_IP)" || { echo ">> usage: make connect DEVICE_IP=<address>"; exit 1; }
	adb connect $(DEVICE_IP):$(ADB_PORT)
	adb devices

## install-debug: build and install the debug APK
install-debug: debug
	$(ADB) install -r $(DEBUG_APK)

## run-debug: install the debug APK and open it
run-debug: install-debug
	$(ADB) shell am start -n $(PACKAGE)/$(ACTIVITY)

## ios-test: (Mac) the core and the UI state on the iOS simulator
ios-test: wrapper-check ios-pinned
	$(GRADLE_IOS) :core:iosSimulatorArm64Test :shared:iosSimulatorArm64Test

ios-pinned:
	@if [ -z "$(IOS_PINNED)" ]; then \
		echo "!! iOS dependencies aren't in gradle/verification-metadata.xml yet: verified leniently."; \
		echo "!! On a Mac: make deps-metadata-ios, review the diff, commit."; \
	fi

## ios-project: (Mac) generate iosApp/iosApp.xcodeproj from iosApp/project.yml (brew install xcodegen)
ios-project:
	cd iosApp && xcodegen generate

## ios-build: (Mac) build the iOS app for the simulator, unsigned, and check it (ios-check)
# Xcode runs Gradle itself (iosApp/project.yml); it gets the same verification mode as a build setting.
ios-build: ios-project ios-pinned
	xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
		-destination 'generic/platform=iOS Simulator' -derivedDataPath build/ios CODE_SIGNING_ALLOWED=NO \
		GRADLE_VERIFICATION=$(if $(IOS_PINNED),strict,lenient) build
	tools/check-ios.sh build/ios/Build/Products/Debug-iphonesimulator/Seedcoy.app

## ios-build-release: (Mac) build the iOS app for an iPhone as a release would, unsigned, and check it
ios-build-release: ios-project ios-pinned
	xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release \
		-destination 'generic/platform=iOS' -derivedDataPath build/ios CODE_SIGNING_ALLOWED=NO \
		GRADLE_VERIFICATION=$(if $(IOS_PINNED),strict,lenient) build
	tools/check-ios.sh build/ios/Build/Products/Release-iphoneos/Seedcoy.app

## ios-check: (Mac) the built app links and calls nothing for the network, and its Info.plist asks for nothing
ios-check:
	tools/check-ios.sh build/ios/Build/Products/Debug-iphonesimulator/Seedcoy.app

## deps-metadata: after adding or updating a dependency, record every file's SHA-256, then cross-check it (review the diff!)
# In an empty Gradle home, so it records every file a fresh machine (CI) fetches, not just what's missing here: with a
# cached .pom, Gradle never fetches the .module that CI then fetches. Gradle drops the XML's comment: put it back.
deps-metadata: wrapper-check
	@home="$$(mktemp -d)"; trap 'rm -rf "$$home"' EXIT; \
	GRADLE_USER_HOME="$$home" $(GRADLE_RUN) --no-daemon --write-verification-metadata sha256 \
		help :core:jvmTest :shared:testAndroidHostTest :shared:jvmTest :androidApp:assembleDebug :androidApp:assembleRelease && \
	GRADLE_USER_HOME="$$home" python3 tools/check-deps.py

## deps-metadata-ios: (Mac) add the iOS builds' files (klibs, Kotlin/Native for macOS) to the same file, then cross-check
deps-metadata-ios: wrapper-check
	@home="$$(mktemp -d)"; trap 'rm -rf "$$home"' EXIT; \
	GRADLE_USER_HOME="$$home" $(GRADLE_RUN) --no-daemon --write-verification-metadata sha256 \
		help :core:iosSimulatorArm64Test :shared:iosSimulatorArm64Test \
		:shared:linkDebugFrameworkIosSimulatorArm64 :shared:linkReleaseFrameworkIosArm64 && \
	GRADLE_USER_HOME="$$home" python3 tools/check-deps.py

## check-deps: cross-check gradle/verification-metadata.xml against the repositories (needs network)
check-deps:
	python3 tools/check-deps.py

## check: the tests, plus the workflow, shell and verification-settings checks (what CI runs)
check: test check-workflows check-shell
	python3 tools/check-deps.py --config

## check-workflows: the GitHub Actions files parse, read only, and pin every action by commit SHA
check-workflows:
	python3 tools/check-workflows.py

## check-shell: shell scripts parse as POSIX sh
check-shell:
	@files="$$(git ls-files)" || { echo "!! git can't list the files (another owner? see safe.directory)"; exit 1; }; \
	n=0; for f in $$(printf '%s\n' "$$files" | xargs grep -l '^#!/bin/sh' 2>/dev/null); do \
		dash -n "$$f" && bash --posix -n "$$f" || { echo "!! $$f isn't POSIX sh"; exit 1; }; n=$$((n + 1)); \
	done; [ "$$n" -gt 0 ] || { echo "!! no shell script found to check"; exit 1; }; \
	echo ">> $$n shell scripts parse as POSIX sh"

## clean: remove build output
clean:
	$(GRADLE_RUN) clean
	rm -f $(UNSIGNED_APK) $(TEST_APK) $(DEBUG_APK)
