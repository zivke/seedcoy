#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 zivke
# Checks a built iOS app (Seedcoy.app) on a Mac, as tools/check-apk.sh checks the APK: Android has a permission for
# the network, which the APK must not ask for; iOS has none, so this looks at what the binary itself links and calls.
# Fails if any binary in the app (the main one, with the Shared framework linked in statically, and any framework,
# library or extension bundled with it) links a networking or web framework, calls a networking API (URL sessions,
# sockets, DNS, Network.framework, web views), loads code with the old loaders (NSAddImage and the like), or holds
# the name of a networking function, class or framework as a string (what a lookup by name, dlsym or
# NSClassFromString, would need to get around the rest), or if its Info.plist has a key outside a short allow-list:
# anything an offline app doesn't need (network exceptions, background modes, the local network, Bluetooth, camera,
# photos...) is out.
#
# dlopen and dlsym themselves are allowed: Skia (in Compose's Skiko) imports them, to look up UIKit's and CoreText's
# named constants and functions (UIFontWeightBold, CTFontManagerCopyAvailableFontFamilyNames) in frameworks the app
# loads anyway, and in its OpenGL interface (dlopen of one fixed system path, then GL function names; Compose on iOS
# draws with Metal). Found in Skiko 0.156.1's iosSimulatorArm64 libraries: libskia.a (SkCTFont,
# SkTypeface_mac_ct, SkFontMgr_mac_ct) and libskia_ganesh_ext.a (GrGLMakeNativeInterface_iOS). A Debug build's
# executable is also Xcode's stub executor, which loads the app's code from Seedcoy.debug.dylib with them. The string
# check below is what keeps a lookup by name from reaching the network.
# For the simulator's Debug build (make ios-build) and the iPhone's Release one (make ios-build-release).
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

# Every Mach-O binary anywhere in the bundle, not only the executable: a Debug build (ENABLE_DEBUG_DYLIB, Xcode's
# default) puts the app's code, Shared included, in Seedcoy.debug.dylib at the bundle's top, and the executable is
# only a stub that loads it; Frameworks/ and PlugIns/ are checked the same way (nothing is expected there).
BINS="$BIN
$(find "$APP" -type f ! -path "$BIN" -exec sh -c 'file -b "$1" | grep -q Mach-O && echo "$1"' _ {} \;)"
NBINS="$(printf '%s\n' "$BINS" | grep -c .)"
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
        -e '^_(socket|connect|connectx|syscall|DNSService[A-Za-z]*|getaddrinfo|gethostbyname|gethostbyname2|getnameinfo|sendto|recvfrom|sendmsg|recvmsg|res_query|res_9_query)$' \
        -e '^_(nw_|CFSocket|CFHost|CFHTTP|CFNetService|CFStreamCreatePairWithSocket|SCNetworkReachability)' \
        -e '^_(CFReadStreamCreateForHTTPRequest|CFStreamCreatePairWithPeerSocketSignature|CFURLCreateDataAndPropertiesFromResource)$' \
        -e '^_OBJC_CLASS_\$_(AVPlayer|AVPlayerItem|AVURLAsset|AVQueuePlayer)$' \
        -e '^_(NSAddImage|NSCreateObjectFileImageFromFile|CFBundleLoadExecutable)$' \
        || true)"
    if [ -n "$bad_syms" ]; then
        echo "!! $name calls networking APIs or loads code by name:" >&2
        printf '%s\n' "$bad_syms" >&2
        fail=1
    fi
    # A lookup by name (dlsym, NSClassFromString, objc_getClass) needs the name in the binary: none may be a
    # networking function's, class's or framework's. Whole strings only, so a word inside a sentence doesn't count.
    # Protocol names (NSURLSessionDelegate, NSURLProtocolClient...) don't count either: a protocol is a list of
    # callbacks an object promises, and getting one by name reaches no network. Kotlin/Native's Objective-C interop
    # keeps Foundation's protocol names in the binary (twelve such, in the first Debug build checked).
    bad_names="$(strings -a -n 4 "$b" | grep -x -E \
        -e '_?(socket|connect|getaddrinfo|gethostbyname2?|getnameinfo|sendto|recvfrom|sendmsg|recvmsg|res_(9_)?query)' \
        -e '_?(nw_[a-z_]+|CFSocket[A-Za-z]*|CFHost[A-Za-z]*|CFHTTP[A-Za-z]*|CFNetService[A-Za-z]*|CFStreamCreatePairWithSocket[A-Za-z]*|SCNetworkReachability[A-Za-z]*)' \
        -e '(NSURLSession|NSURLConnection|NSURLDownload|NSNetService|NSURLProtocol|WKWebView|SFSafariViewController|ASWebAuthenticationSession|NWPathMonitor)[A-Za-z]*' \
        -e '.*/(Network|CFNetwork|WebKit|SafariServices|NetworkExtension|MultipeerConnectivity|CoreBluetooth)\.framework.*' \
        | grep -v -x -E '(NS|WK|SF|AS|NW)[A-Za-z]*(Delegate|Client)' | sort -u || true)"
    if [ -n "$bad_names" ]; then
        echo "!! $name holds the names of networking APIs (a lookup by name could reach them):" >&2
        printf '%s\n' "$bad_names" >&2
        fail=1
    fi
    # Foundation methods that fetch a URL given to them, http included, without any networking class in sight, and names
    # in UTF-16, as Kotlin/Native keeps its strings (the search above reads only one byte a character). Only said for
    # now: no build has been looked at with this yet, and Compose or Kotlin's interop may hold some of these without
    # calling them. Once a build's list is known to be harmless, allow exactly that and fail on the rest (TODO.md).
    maybe="$({
        strings -a -n 4 "$b" | grep -x -E '((init|data|string|array|dictionary)With)?[cC]ontentsOfURL:([a-zA-Z]+:)*|getStreamsToHost(WithName|Named)?:([a-zA-Z]+:)*' || true
        python3 -I -S -c '
import re, sys
bad = re.compile(rb"NSURLSession|NSURLConnection|NSURLProtocol|NWPathMonitor|WKWebView|CFSocket|CFHTTP|getaddrinfo|https?://")
for m in re.finditer(rb"(?:[\x20-\x7e]\0){4,}", open(sys.argv[1], "rb").read()):
    s = m.group().replace(b"\0", b"")
    if bad.search(s): print("UTF-16:", s.decode()[:120])' "$b"
    } | sort -u)"
    if [ -n "$maybe" ]; then
        echo ">> $name: look at these once (they could reach a network, or be unused):"
        printf '%s\n' "$maybe" | sed 's/^/>>   /'
    fi
done
IFS="$old_ifs"

# A check that read only a stub passes vacuously: the app's code (Compose, Skia, the Kotlin runtime) imports hundreds
# of UIKit, Foundation, Metal and CoreText symbols. Far fewer means the code wasn't among the binaries checked.
NSYMS="$(printf '%s\n' "$SYMBOLS" | grep -c .)"
if [ "$NSYMS" -lt 100 ]; then
    echo "!! only $NSYMS imported symbols in $NBINS binaries: the app's code isn't among them (a new bundle layout?)" >&2
    fail=1
fi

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
echo ">> $APP: no networking or web framework linked, no networking API, by import or by name ($NBINS binaries, $NSYMS imported symbols checked), Info.plist only allowed keys"
