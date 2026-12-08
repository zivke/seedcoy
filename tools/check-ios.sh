#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke
# Checks a built iOS app (Seedcoy.app) on a Mac, as tools/check-apk.sh checks the APK: Android has a permission for
# the network, which the APK must not ask for; iOS has none, so this looks at what the binary itself links and calls.
# Fails if the app (with the Shared framework, linked in statically) links a networking or web framework, calls a
# networking API (URL sessions, sockets, DNS, Network.framework, web views), or its Info.plist asks for anything an
# offline app doesn't need (network exceptions, background modes, the local network, Bluetooth, camera, photos...).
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

# Frameworks that exist to reach a network or show web content.
LINKED="$(otool -L "$BIN" | tail -n +2)"
bad_libs="$(printf '%s\n' "$LINKED" | grep -E '/(Network|CFNetwork|WebKit|SafariServices|NetworkExtension|MultipeerConnectivity|CoreBluetooth|AuthenticationServices|GameKit|CloudKit)\.framework/' || true)"
if [ -n "$bad_libs" ]; then
    echo "!! $EXE links a networking or web framework:" >&2
    printf '%s\n' "$bad_libs" >&2
    fail=1
fi

# Networking calls the binary makes: Objective-C classes it uses, and C functions it imports.
SYMBOLS="$(nm -u -j "$BIN")"
bad_syms="$(printf '%s\n' "$SYMBOLS" | grep -E \
    -e '^_OBJC_CLASS_\$_(NSURLSession|NSURLConnection|NSURLDownload|NSNetService|NSURLProtocol|WKWebView|SFSafariViewController|ASWebAuthenticationSession|NWPathMonitor)' \
    -e '^_(socket|connect|getaddrinfo|gethostbyname|gethostbyname2|getnameinfo|sendto|recvfrom|sendmsg|recvmsg|res_query|res_9_query)$' \
    -e '^_(nw_|CFSocket|CFHost|CFHTTP|CFNetService|CFStreamCreatePairWithSocket|SCNetworkReachability)' \
    || true)"
if [ -n "$bad_syms" ]; then
    echo "!! $EXE calls networking APIs:" >&2
    printf '%s\n' "$bad_syms" >&2
    fail=1
fi

# Info.plist keys an offline app with no camera, photos, location or background work never needs.
for key in NSAppTransportSecurity UIBackgroundModes NSLocalNetworkUsageDescription NSBonjourServices \
    NSBluetoothAlwaysUsageDescription NSBluetoothPeripheralUsageDescription NSCameraUsageDescription \
    NSMicrophoneUsageDescription NSPhotoLibraryUsageDescription NSPhotoLibraryAddUsageDescription \
    NSLocationWhenInUseUsageDescription NSLocationAlwaysAndWhenInUseUsageDescription NSContactsUsageDescription \
    NSUserTrackingUsageDescription NSNearbyInteractionUsageDescription NFCReaderUsageDescription \
    UIFileSharingEnabled LSSupportsOpeningDocumentsInPlace CFBundleURLTypes CFBundleDocumentTypes \
    NSUserActivityTypes; do
    if plutil -extract "$key" raw -o - "$PLIST" >/dev/null 2>&1 || plutil -extract "$key" xml1 -o - "$PLIST" >/dev/null 2>&1; then
        echo "!! Info.plist has $key" >&2
        fail=1
    fi
done

if [ "$fail" != 0 ]; then
    echo "!! $APP: see above. If a dependency update added it, find out why before accepting it." >&2
    exit 1
fi
echo ">> $APP: no networking or web framework linked, no networking API called ($(printf '%s\n' "$SYMBOLS" | wc -l | tr -d ' ') imported symbols checked), Info.plist asks for nothing"
