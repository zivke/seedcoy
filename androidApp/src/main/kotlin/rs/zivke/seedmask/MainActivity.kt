// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedmask

import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/** The whole Android app: one window, hardened, around the shared UI ([App]). */
class MainActivity : ComponentActivity() {
    private val controller = AppController()

    override fun onCreate(savedInstanceState: Bundle?) {
        // No screenshots, no screen recording, a blank thumbnail in Recents. Set before anything else runs,
        // so the window is never shown or captured without it.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(savedInstanceState)
        // There are no text fields: words and passwords are typed on the app's own keyboards. On top of
        // that, this window never takes input from a keyboard app, so none can open over it.
        window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
        // Android 12+: other apps' overlays are hidden while SeedMask is on screen, so none can pose as
        // its keypad or cover what a button does.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) window.setHideOverlayWindows(true)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!controller.back()) finish()
            }
        })
        setContent { App(controller) }
        val root = window.decorView
        // Touches that come through another app's (partly transparent) window are ignored.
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

    override fun onStop() {
        // Leaving the app (home, recents, screen off) drops every phrase and password and returns to the start.
        if (!isChangingConfigurations) controller.wipe()
        super.onStop()
    }
}
