// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What the phone around Seedcoy is doing, as the platform sees it (from SeedTag's MainActivity): the Android activity
 * and iOS's ContentView set it, the banners show it. Nothing here is a secret, and none of it is stored. A value a
 * platform can't see stays at its default, which shows no banner.
 */
class DeviceState {
    /** The last touch came through another app's window (or, on Android 10–11, while one covered part of ours) and was dropped. */
    var overlayDetected by mutableStateOf(false)

    /** Enabled accessibility services that aren't part of the system: they can read the screen and see every tap. */
    var accessibilityApps by mutableStateOf<List<AccessApp>>(emptyList())

    /**
     * Any accessibility service, a preinstalled one too (TalkBack, Select to Speak, VoiceOver), or touch exploration:
     * it may speak what's on screen through a text-to-speech app.
     */
    var accessibilityOn by mutableStateOf(false)

    /** Android 14+: the window is accessibility-data-sensitive, so only accessibility tools see it. */
    var hidesFromNonTools by mutableStateOf(false)

    /** USB or wireless debugging is on, or a debugger is attached: whatever the phone was paired with can read the screen. */
    var debugging by mutableStateOf(false)

    /** Android 11 and older: with debugging on, a computer can also mirror the screen, FLAG_SECURE or not. */
    var debuggingCanMirror by mutableStateOf(false)

    /** Airplane mode, Wi-Fi and Bluetooth, if the platform can read them (Android); null if it can't (iOS). */
    var radios by mutableStateOf<Radios?>(null)

    /**
     * The most memory the platform lets Seedcoy's heap use, in MB (Android: `Runtime.maxMemory()`, `largeHeap`
     * included); null where the platform doesn't say (iOS).
     */
    var memoryLimitMb by mutableStateOf<Int?>(null)

    /** Too little for Argon2id's 256 MiB and the app around it: Seedcoy can't mask or unmask on this phone. */
    val tooLittleMemory: Boolean get() = memoryLimitMb?.let { it < MIN_MEMORY_MB } == true

    /** Paused but maybe still visible, under another app's translucent window, say: the screen is veiled. */
    var paused by mutableStateOf(false)

    /** Hide was tapped on the offline banner for these settings; another change shows it again. */
    internal var offlineHiddenFor by mutableStateOf<Radios?>(null)

    /** The accessibility-apps list Hide was tapped on; the banner comes back if it changes. */
    internal var accessibilityHiddenFor by mutableStateOf<List<AccessApp>?>(null)

    /** Hide was tapped on *Accessibility is on*; it comes back after accessibility has been off, or in the next run. */
    internal var speakingHidden by mutableStateOf(false)

    /** Called by the platform whenever it reads [accessibilityOn] again. */
    fun accessibilityChanged(on: Boolean) {
        accessibilityOn = on
        if (!on) speakingHidden = false
    }
}

/** Argon2id's 256 MiB, plus room for the app itself. Android's common limits are 256, 384 and 512 MB. */
internal const val MIN_MEMORY_MB = 320

/** An app with an accessibility service switched on: its own name (chosen by whoever made it) and package. */
data class AccessApp(val name: String, val pkg: String)

/** Airplane mode, Wi-Fi and Bluetooth as the phone's settings have them. Mobile data can't be read, but airplane mode switches it off. */
data class Radios(val airplane: Boolean = false, val wifi: Boolean = false, val bluetooth: Boolean = false) {
    /** No connection Seedcoy can see. */
    val offline: Boolean get() = airplane && !wifi && !bluetooth
}

/** A Settings screen the banners can open (Android only). */
enum class SettingsPage { Accessibility, Developer }
