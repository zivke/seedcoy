// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController

/** The iOS entry point, called from iosApp's ContentView.swift. */
fun MainViewController(controller: AppController): UIViewController {
    controller.version = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String
    return ComposeUIViewController { App(controller) }
}
