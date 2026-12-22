// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Process
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler

/**
 * True if this touch came through another app's window, or while one covers part of ours (from SeedTag).
 *
 * FLAG_WINDOW_IS_OBSCURED: the touch point itself is under another window (all versions).
 * FLAG_WINDOW_IS_PARTIALLY_OBSCURED (Android 10+): another window covers some of ours, e.g. an overlay that hides a
 * warning but leaves its button clear. That one only counts on Android 10–11: 8–9 don't report it, and 12+ hides other
 * apps' overlays, where it would only catch harmless windows.
 */
fun MotionEvent.isObscured(): Boolean {
    if (flags and MotionEvent.FLAG_WINDOW_IS_OBSCURED != 0) return true
    return Build.VERSION.SDK_INT in Build.VERSION_CODES.Q..Build.VERSION_CODES.R &&
        flags and MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED != 0
}

/** The whole Android app: one window, hardened, around the shared UI ([App]). */
class MainActivity : ComponentActivity() {
    private val controller = AppController()
    private val device get() = controller.device

    /** The current gesture is being dropped because an overlay covered it. */
    private var droppingGesture = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // No screenshots, no screen recording, a blank thumbnail in Recents. Set before anything else runs,
        // so the window is never shown or captured without it.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)
        // There are no text fields: words and passwords are typed on the app's own keyboards. On top of
        // that, this window never takes input from a keyboard app, so none can open over it.
        window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
        // Android 12+: other apps' overlays are hidden while Seedcoy is on screen, so none can pose as
        // its keypad or cover what a button does.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) window.setHideOverlayWindows(true)
        // Android 13+: no snapshot of the screen for Recents at all, not even a blank one (FLAG_SECURE already blanks it).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(false)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!controller.back()) finish()
            }
        })
        controller.close = ::closeSeedcoy
        controller.openSettings = ::openSettings
        controller.version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull()
        device.hidesFromNonTools = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        device.debuggingCanMirror = Build.VERSION.SDK_INT <= Build.VERSION_CODES.R
        // The heap limit this process actually has (largeHeap included): too small, and Seedcoy says it can't run here.
        device.memoryLimitMb = (Runtime.getRuntime().maxMemory() / (1024 * 1024)).toInt()
        // About's links, opened like the Settings screens: Compose's own handler adds no flag. Throws if there's no
        // browser, as Compose's does (Confirmation catches it).
        val links = object : UriHandler {
            override fun openUri(uri: String) = leaveFor(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        }
        setContent { CompositionLocalProvider(LocalUriHandler provides links) { App(controller) } }
        val root = window.decorView
        // Touches that come through another app's (partly transparent) window are ignored. dispatchTouchEvent below
        // sees them first, to say so and to cancel a gesture an overlay appeared in the middle of.
        root.filterTouchesWhenObscured = true
        // Android 14+: only accessibility tools (screen readers) see this window's content.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            root.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        }
        // Left out of autofill and content capture, whatever FLAG_SECURE already does.
        root.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            root.importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
    }

    /**
     * Tapjacking guard for every Android version: a touch that reaches Seedcoy through another app's window (or, on
     * Android 10–11, while one covers part of it: [isObscured]) never gets to the UI, and a banner says why. If an
     * overlay shows up in the middle of a gesture, what the UI saw so far is canceled, so a tap can't land.
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val obscured = ev.isObscured()
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            droppingGesture = false
            device.overlayDetected = obscured
        }
        if (obscured && !droppingGesture) {
            droppingGesture = true
            device.overlayDetected = true
            if (ev.actionMasked != MotionEvent.ACTION_DOWN) {
                val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                super.dispatchTouchEvent(cancel)
                cancel.recycle()
            }
        }
        return if (droppingGesture) true else super.dispatchTouchEvent(ev)
    }

    /**
     * A screen reader's touch exploration: a finger moving over the screen reaches the app as hover events, not
     * touches. Each exploring touch (its enter and exit) restarts the idle timeout, as a touch does. An action a
     * service performs on a button doesn't, and neither do keys: none of that is a finger on the screen.
     */
    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        val action = ev.actionMasked
        if ((action == MotionEvent.ACTION_HOVER_ENTER || action == MotionEvent.ACTION_HOVER_EXIT) && !ev.isObscured()) {
            controller.touched()
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun onResume() {
        super.onResume()
        device.paused = false
        refreshSettings()
        refreshAccessibility()
        watchAccessibility(true)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // The quick-settings shade doesn't pause the activity, but airplane mode may have been switched there.
        if (hasFocus) refreshSettings()
    }

    override fun onPause() {
        // Paused but maybe still visible (under another app's translucent window): the shared UI veils the screen.
        device.paused = true
        watchAccessibility(false)
        super.onPause()
    }

    override fun onStop() {
        // Leaving the app (home, Recents, screen off, a Settings page or a link) ends it, as ✕ does: everything is
        // cleared, and the copies a wipe can't zero (references to the words in their order, text already drawn)
        // go with the process. A configuration change isn't leaving.
        if (!isChangingConfigurations) closeSeedcoy()
        super.onStop()
    }

    /**
     * Airplane mode, Wi-Fi and Bluetooth, and USB / wireless debugging. Reading those settings needs no permission:
     * WIFI_ON and BLUETOOTH_ON are the values Android keeps to restore the radios, which follow them. (Asking the
     * radios themselves would need ACCESS_WIFI_STATE or BLUETOOTH_CONNECT.)
     */
    private fun refreshSettings() {
        device.radios = Radios(
            airplane = global(Settings.Global.AIRPLANE_MODE_ON) != 0,
            // AOSP WifiSettingsStore: 0 off, 1 on, 2 on although airplane mode is on, 3 off because airplane mode
            // switched it off.
            wifi = global(Settings.Global.WIFI_ON) in 1..2,
            // AOSP BluetoothManagerService: 0 off, 1 on (in airplane mode too), 2 off because airplane mode switched it off.
            bluetooth = global(Settings.Global.BLUETOOTH_ON) == 1,
        )
        // "adb_wifi_enabled" (Android 11+) has no public constant. A debugger attached to a release build (on a
        // rooted or engineering phone) can read every secret in memory: the same warning.
        device.debugging = global(Settings.Global.ADB_ENABLED) != 0 || global("adb_wifi_enabled") != 0 ||
            Debug.isDebuggerConnected()
    }

    private fun global(name: String): Int = runCatching { Settings.Global.getInt(contentResolver, name, 0) }.getOrDefault(0)

    /**
     * Enabled accessibility services other than preinstalled system ones: they can read the screen and see every tap
     * (on Android 14+ only if they declare themselves accessibility tools). Needs no permission.
     */
    private fun refreshAccessibility() {
        val am = getSystemService(AccessibilityManager::class.java)
        val enabled = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).orEmpty()
        device.accessibilityApps = enabled
            .mapNotNull { it.resolveInfo?.serviceInfo }
            .filter { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            .map { s ->
                AccessApp(runCatching { s.applicationInfo.loadLabel(packageManager).toString() }.getOrDefault(s.packageName), s.packageName)
            }
            .distinct()
            .sortedWith(compareBy({ it.name }, { it.pkg }))
        device.accessibilityChanged(am != null && (am.isTouchExplorationEnabled || enabled.isNotEmpty()))
    }

    private val accessibilityChanged = AccessibilityManager.AccessibilityStateChangeListener { refreshAccessibility() }
    private val touchExplorationChanged = AccessibilityManager.TouchExplorationStateChangeListener { refreshAccessibility() }
    private var servicesChanged: Any? = null // AccessibilityServicesStateChangeListener, API 33+

    /**
     * While Seedcoy is in front, a service switched on (over adb, say) shows in the banner right away, not only on the
     * next resume. On Android 13+ the services listener also catches a change to the list.
     */
    private fun watchAccessibility(on: Boolean) {
        val am = getSystemService(AccessibilityManager::class.java) ?: return
        if (on) {
            am.addAccessibilityStateChangeListener(accessibilityChanged)
            am.addTouchExplorationStateChangeListener(touchExplorationChanged)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val l = AccessibilityManager.AccessibilityServicesStateChangeListener { refreshAccessibility() }
                am.addAccessibilityServicesStateChangeListener(mainExecutor, l)
                servicesChanged = l
            }
        } else {
            am.removeAccessibilityStateChangeListener(accessibilityChanged)
            am.removeTouchExplorationStateChangeListener(touchExplorationChanged)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                (servicesChanged as? AccessibilityManager.AccessibilityServicesStateChangeListener)
                    ?.let(am::removeAccessibilityServicesStateChangeListener)
                servicesChanged = null
            }
        }
    }

    /**
     * Opens a Settings screen. Some phones lack one of them: then the main Settings screen, and if even that is
     * missing, nothing happens rather than a crash. Going there stops Seedcoy, which clears what was entered.
     */
    private fun openSettings(page: SettingsPage) {
        val action = when (page) {
            SettingsPage.Accessibility -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            SettingsPage.Developer -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
        }
        runCatching { leaveFor(Intent(action)) }
            .recoverCatching { leaveFor(Intent(Settings.ACTION_SETTINGS)) }
    }

    /**
     * Opens another app's screen in a task of its own. Without that it would open inside Seedcoy's task, which leaving
     * the app removes ([closeSeedcoy]), and the screen with it.
     */
    private fun leaveFor(intent: Intent) = startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    /** Close Seedcoy was tapped: [onDestroy] ends the process. */
    private var closing = false

    /**
     * **✕** Close Seedcoy, and leaving the app ([onStop]): clear everything, take the task out of Recents (so it doesn't
     * come back as an empty screen), then end the process in [onDestroy], once the activity is gone. The copies a wipe can't zero (a password shown
     * as text, text already drawn, the Argon2id memory) go with the process. Nothing is saved for a restart.
     */
    private fun closeSeedcoy() {
        // Every time, also when it's already closing: under screen pinning Android refuses to finish the activity, and
        // more may have been typed since.
        closing = true
        controller.wipe()
        finishAndRemoveTask()
    }

    override fun onDestroy() {
        // A configuration change the manifest doesn't handle recreates the activity with a new controller: this one's
        // secrets are zeroed before it's dropped (onStop skipped the wipe for the change).
        if (isChangingConfigurations) controller.wipe()
        super.onDestroy()
        if (closing) Process.killProcess(Process.myPid())
    }
}
