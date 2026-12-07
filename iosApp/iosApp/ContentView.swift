// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

import Shared
import SwiftUI
import UIKit

/// The shared Compose UI, with what iOS allows for privacy around it.
///
/// iOS has no FLAG_SECURE: an app can't block screenshots. So SeedMask
/// - covers its screen whenever it isn't active (the app switcher's snapshot shows the cover),
/// - covers it while the screen is recorded, mirrored or shared (`UIScreen.isCaptured`),
/// - wipes every phrase and password when it goes to the background,
/// - and after a screenshot, says to delete it.
struct ContentView: View {
    @Environment(\.scenePhase) private var scenePhase
    @State private var captured = UIScreen.main.isCaptured
    @State private var screenshotTaken = false
    // @State: SwiftUI may create this struct more than once; the controller must stay the same object.
    @State private var controller = AppController()

    var body: some View {
        ZStack {
            ComposeView(controller: controller)
                .ignoresSafeArea(.all)
            if scenePhase != .active || captured {
                PrivacyCover(captured: captured)
            }
            if screenshotTaken {
                ScreenshotWarning { screenshotTaken = false }
            }
        }
        .onChange(of: scenePhase) { phase in
            if phase == .background { controller.wipe() }
        }
        .onReceive(NotificationCenter.default.publisher(for: UIScreen.capturedDidChangeNotification)) { _ in
            captured = UIScreen.main.isCaptured
        }
        .onReceive(NotificationCenter.default.publisher(for: UIApplication.userDidTakeScreenshotNotification)) { _ in
            screenshotTaken = true
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    let controller: AppController

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(controller: controller)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

private struct PrivacyCover: View {
    let captured: Bool

    var body: some View {
        ZStack {
            Color(red: 0.08, green: 0.09, blue: 0.11).ignoresSafeArea()
            VStack(spacing: 12) {
                Text("SeedMask").font(.title2).foregroundColor(.white)
                if captured {
                    Text("Hidden while the screen is recorded or shared.")
                        .font(.footnote).foregroundColor(.gray).multilineTextAlignment(.center)
                }
            }
            .padding()
        }
    }
}

private struct ScreenshotWarning: View {
    let dismiss: () -> Void

    var body: some View {
        ZStack {
            Color.black.opacity(0.85).ignoresSafeArea()
            VStack(spacing: 16) {
                Text("Screenshot taken").font(.headline).foregroundColor(.white)
                Text("If it shows a phrase or a password, delete it from Photos now, and from Recently Deleted. "
                     + "Photos may sync to iCloud.")
                    .font(.body).foregroundColor(.white).multilineTextAlignment(.center)
                Button("OK", action: dismiss).buttonStyle(.borderedProminent)
            }
            .padding(24)
        }
    }
}
