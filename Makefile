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
# Dependency verification is strict once gradle/verification-metadata.xml exists (make deps-metadata writes it).
GRADLE     := $(GRADLE_RUN) $(if $(wildcard gradle/verification-metadata.xml),--dependency-verification=strict)
OUT        := androidApp/build/outputs/apk

.DEFAULT_GOAL := help
.PHONY: help test test-core test-shared test-py test-slow build build-test debug install-debug run-debug connect \
        ios-test ios-project ios-build deps-metadata wrapper-check check-shell clean

## help: list the targets
help:
	@sed -n 's/^## //p' $(MAKEFILE_LIST) | awk -F': ' '{ printf "  %-15s %s\n", $$1, $$2 }'

wrapper-check:
	@sha256sum --quiet -c gradle/wrapper/gradle-wrapper.jar.sha256 2>/dev/null \
		|| shasum -a 256 -c gradle/wrapper/gradle-wrapper.jar.sha256 >/dev/null

## test: the core and the UI state on the JVM, and seedcoy.py, against the same vectors (no device, no Mac)
test: test-core test-shared test-py

## test-core: the format (core) on the JVM
test-core: wrapper-check
	$(GRADLE) :core:jvmTest

## test-shared: the UI state, the guards and the safety levels (against SAFETY-LEVELS.md) on the JVM
test-shared: wrapper-check
	$(GRADLE) :shared:testAndroidHostTest

## test-py: seedcoy.py against vectors/, and the Kotlin vectors in sync with them
test-py:
	python3 -W error tools/test_seedcoy.py

## test-slow: test-py, plus the built-in Python Argon2id at full size (a minute or two)
test-slow:
	SEEDCOY_SLOW=1 python3 -W error tools/test_seedcoy.py

## build: unsigned release APK (R8 on), checked by tools/check-apk.sh; sign it outside the container
build: wrapper-check
	@if [ -n "$$(git status --porcelain 2>/dev/null)" ]; then \
		echo "!! Uncommitted changes: fine for a test, never sign or publish this APK."; fi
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
ios-test: wrapper-check
	$(GRADLE) :core:iosSimulatorArm64Test :shared:iosSimulatorArm64Test

## ios-project: (Mac) generate iosApp/iosApp.xcodeproj from iosApp/project.yml (brew install xcodegen)
ios-project:
	cd iosApp && xcodegen generate

## ios-build: (Mac) build the iOS app for the simulator, unsigned
ios-build: ios-project
	xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
		-destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build

## deps-metadata: after adding or updating a dependency, record every file's SHA-256 (review the diff!)
# In an empty Gradle home, so it records every file a fresh machine (CI) fetches, not just what's missing here.
deps-metadata: wrapper-check
	@home="$$(mktemp -d)"; trap 'rm -rf "$$home"' EXIT; \
	GRADLE_USER_HOME="$$home" $(GRADLE_RUN) --no-daemon --write-verification-metadata sha256 \
		help :core:jvmTest :androidApp:assembleDebug :androidApp:assembleRelease

## check-shell: shell scripts parse as POSIX sh
check-shell:
	@for f in $$(git ls-files | xargs grep -l '^#!/bin/sh' 2>/dev/null); do \
		dash -n "$$f" && bash --posix -n "$$f" || { echo "!! $$f isn't POSIX sh"; exit 1; }; \
	done; echo ">> shell scripts parse as POSIX sh"

## clean: remove build output
clean:
	$(GRADLE_RUN) clean
	rm -f $(UNSIGNED_APK) $(TEST_APK) $(DEBUG_APK)
