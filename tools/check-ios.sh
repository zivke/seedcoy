#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke
# Checks a built iOS app (Seedcoy.app) on a Mac, as tools/check-apk.sh checks the APK: Android has a permission for
# the network, which the APK must not ask for; iOS has none, so this looks at what the binary itself links and calls.
# Fails if any binary in the app (the main one, with the Shared framework linked in statically, and any framework,
# library or extension bundled with it) links a networking or web framework, calls a networking API (URL sessions,
# sockets, DNS, Network.framework, web views) or loads code by name at run time (dlopen, dlsym, NSBundle loading,
# which would get around the rest), or if its Info.plist has a key outside a short allow-list: anything an offline
# app doesn't need (network exceptions, background modes, the local network, Bluetooth, camera, photos...) is out.
# Meant for the Release build as well as the simulator's Debug one (TODO.md).
#
#   tools/check-ios.sh build/ios/Build/Products/Debug-iphonesimulator/Seedcoy.app
#
# Opening a link in the browser (About's Source code and Donate, asked first) is UIApplication.open: the browser goes
# online, not Seedcoy. That needs no networking API, so it passes.
set -eu

APP="${1:?usage: tools/check-ios.sh <Seedcoy.app>}"
PLIST="$APP/Info.plist"
[ -f "$PLIST" ] || { echo "!! $PLIST not found: is $APP an app bundle?" >&2; exit 1; }
EXE="$(plutil -extract CFBundleExecutable raw -o - "$PLIST")"
BIN="$APP/$EXE"
[ -f "$BIN" ] || { echo "!! $BIN not found" >&2; exit 1; }
fail=0

# Every Mach-O binary in the bundle: the executable, and anything in Frameworks/ or PlugIns/ (none is expected:
# Shared is linked in statically; one appearing is checked like the rest).
BINS="$BIN
$(find "$APP" -type f \( -path '*/Frameworks/*' -o -path '*/PlugIns/*' \) -exec sh -c 'file -b "$1" | grep -q Mach-O && echo "$1"' _ {} \;)"
SYMBOLS=""
# One binary a line, so a path with a space stays whole.
old_ifs="$IFS"
IFS='
'
for b in $BINS; do
    [ -n "$b" ] || continue
    name="${b#"$APP"/}"
    # Frameworks that exist to reach a network or show web content.
    bad_libs="$(otool -L "$b" | tail -n +2 | grep -E '/(Network|CFNetwork|WebKit|SafariServices|NetworkExtension|MultipeerConnectivity|CoreBluetooth|AuthenticationServices|GameKit|CloudKit)\.framework/' || true)"
    if [ -n "$bad_libs" ]; then
        echo "!! $name links a networking or web framework:" >&2
        printf '%s\n' "$bad_libs" >&2
        fail=1
    fi
    # Networking calls it makes (Objective-C classes it uses, C functions it imports), and code loaded by name.
    syms="$(nm -u -j "$b")"
    SYMBOLS="$SYMBOLS
$syms"
    bad_syms="$(printf '%s\n' "$syms" | grep -E \
        -e '^_OBJC_CLASS_\$_(NSURLSession|NSURLConnection|NSURLDownload|NSNetService|NSURLProtocol|WKWebView|SFSafariViewController|ASWebAuthenticationSession|NWPathMonitor)' \
        -e '^_(socket|connect|getaddrinfo|gethostbyname|gethostbyname2|getnameinfo|sendto|recvfrom|sendmsg|recvmsg|res_query|res_9_query)$' \
        -e '^_(nw_|CFSocket|CFHost|CFHTTP|CFNetService|CFStreamCreatePairWithSocket|SCNetworkReachability)' \
        -e '^_(dlopen|dlsym|NSAddImage|NSCreateObjectFileImageFromFile|CFBundleLoadExecutable)$' \
        || true)"
    if [ -n "$bad_syms" ]; then
        echo "!! $name calls networking APIs or loads code by name:" >&2
        printf '%s\n' "$bad_syms" >&2
        fail=1
    fi
done
IFS="$old_ifs"

# Info.plist: only these keys. The build's own (CFBundle*, DT*, the SDK and OS), and what project.yml sets. Anything
# else fails, so a key nobody reviewed (a URL scheme, a background mode, a usage description) can't slip in.
ALLOWED='^(CFBundleDevelopmentRegion|CFBundleDisplayName|CFBundleExecutable|CFBundleIdentifier|CFBundleInfoDictionaryVersion|CFBundleName|CFBundlePackageType|CFBundleShortVersionString|CFBundleSignature|CFBundleSupportedPlatforms|CFBundleVersion|CFBundleIcons|CFBundleIcons~ipad|CFBundleIconName|DT[A-Za-z]*|BuildMachineOSBuild|MinimumOSVersion|LSRequiresIPhoneOS|UIDeviceFamily|UIRequiredDeviceCapabilities|UILaunchScreen|UIRequiresFullScreen|UISupportedInterfaceOrientations|UIApplicationSceneManifest|ITSAppUsesNonExemptEncryption|CADisableMinimumFrameDurationOnPhone)$'
keys="$(plutil -p "$PLIST" | sed -n 's/^  "\([^"]*\)" =>.*/\1/p')"
[ -n "$keys" ] || { echo "!! couldn't read Info.plist's keys" >&2; exit 1; }
extra="$(printf '%s\n' "$keys" | grep -vE "$ALLOWED" || true)"
if [ -n "$extra" ]; then
    echo "!! Info.plist has keys outside the allow-list:" >&2
    printf '%s\n' "$extra" | sed 's/^/!!   /' >&2
    fail=1
fi

if [ "$fail" != 0 ]; then
    echo "!! $APP: see above. If a dependency update added it, find out why before accepting it." >&2
    exit 1
fi
echo ">> $APP: no networking or web framework linked, no networking API or code loaded by name ($(printf '%s\n' "$SYMBOLS" | grep -c . | tr -d ' ') imported symbols checked), Info.plist only allowed keys"
