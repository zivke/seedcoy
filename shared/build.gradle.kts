// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The app's screens, in Compose Multiplatform: one UI for Android (through :androidApp) and iOS (the Shared
// framework, linked by iosApp's Xcode project).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    androidLibrary {
        namespace = "rs.zivke.seedcoy.shared"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 26
        // commonTest on the JVM too (make test), not only on the iOS simulator.
        withHostTest {}
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.coroutines.android)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
