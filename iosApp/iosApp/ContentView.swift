// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

import Shared
import SwiftUI
import UIKit

/// The shared Compose UI, with what iOS allows for privacy around it.
///
/// iOS has no FLAG_SECURE: an app can't officially block screenshots. So Seedcoy
/// - draws its screen inside the layer iOS uses for password fields, which screenshots and recordings leave blank
///   (`SecureHostController`; undocumented, so if it isn't found the screen is drawn as usual),
/// - covers its screen whenever it isn't active (the app switcher's snapshot shows the cover),
/// - covers it while the screen is recorded, mirrored or shared (`UIScreen.isCaptured`),
/// - wipes every phrase and password when it goes to the background,
/// - after a screenshot, says to delete it,
/// - and tells the shared UI when VoiceOver is on, which may read the words aloud (its *Accessibility is on* notice).
/// The idle timeout, the hidden words and the safety advice are in the shared UI.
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
                // Under the cover, VoiceOver could still read the words: hidden from it while the cover is up.
                .accessibilityHidden(scenePhase != .active || captured)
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
        .onAppear {
            controller.device.accessibilityChanged(on: UIAccessibility.isVoiceOverRunning)
        }
        .onReceive(NotificationCenter.default.publisher(for: UIAccessibility.voiceOverStatusDidChangeNotification)) { _ in
            controller.device.accessibilityChanged(on: UIAccessibility.isVoiceOverRunning)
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
        SecureHostController(content: MainViewControllerKt.MainViewController(controller: controller))
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// Off switch for the screenshot shield below, should an iOS version break it (touches or drawing).
private let shieldFromCapture = true

/// Holds the shared UI inside the canvas of a password field (`isSecureTextEntry`): iOS leaves that canvas out of
/// screenshots, screen recordings and mirroring, so they show a blank screen instead of a phrase or a password.
/// Apple doesn't document this; it's what banking apps use. If the canvas isn't found (another iOS version), or
/// `shieldFromCapture` is off, the UI is drawn in a plain view, and the cover and the screenshot warning in
/// `ContentView` are what's left, as before.
final class SecureHostController: UIViewController {
    private let content: UIViewController
    /// Kept alive: the canvas's protection belongs to this field.
    private let field = UITextField()

    init(content: UIViewController) {
        self.content = content
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("not used") }

    override func viewDidLoad() {
        super.viewDidLoad()
        let host = secureCanvas() ?? view!
        addChild(content)
        content.view.translatesAutoresizingMaskIntoConstraints = false
        host.addSubview(content.view)
        NSLayoutConstraint.activate([
            content.view.leadingAnchor.constraint(equalTo: host.leadingAnchor),
            content.view.trailingAnchor.constraint(equalTo: host.trailingAnchor),
            content.view.topAnchor.constraint(equalTo: host.topAnchor),
            content.view.bottomAnchor.constraint(equalTo: host.bottomAnchor),
        ])
        content.didMove(toParent: self)
    }

    /// The password field's canvas, emptied and filling this view, or nil.
    private func secureCanvas() -> UIView? {
        guard shieldFromCapture else { return nil }
        field.isSecureTextEntry = true
        field.isUserInteractionEnabled = false
        field.layoutIfNeeded()
        guard let canvas = field.subviews.first(where: { String(describing: type(of: $0)).contains("CanvasView") })
        else { return nil }
        canvas.subviews.forEach { $0.removeFromSuperview() }
        canvas.isUserInteractionEnabled = true
        canvas.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(canvas)
        NSLayoutConstraint.activate([
            canvas.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            canvas.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            canvas.topAnchor.constraint(equalTo: view.topAnchor),
            canvas.bottomAnchor.constraint(equalTo: view.bottomAnchor),
        ])
        return canvas
    }
}

private struct PrivacyCover: View {
    let captured: Bool

    var body: some View {
        ZStack {
            Color(red: 0.08, green: 0.09, blue: 0.11).ignoresSafeArea()
            VStack(spacing: 12) {
                Text("Seedcoy").font(.title2).foregroundColor(.white)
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
                Text("If the screenshot shows a phrase or a password, delete the screenshot from Photos now, and from Recently Deleted. "
                     + "Photos may sync to iCloud.")
                    .font(.body).foregroundColor(.white).multilineTextAlignment(.center)
                Button("OK", action: dismiss).buttonStyle(.borderedProminent)
            }
            .padding(24)
        }
    }
}
