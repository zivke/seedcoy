// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The format (FORMAT.md) in plain common Kotlin, no dependencies: the same code on Android and iOS.
// `./gradlew :core:jvmTest` runs the tests on any machine; `:core:iosSimulatorArm64Test` on a Mac.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    androidLibrary {
        namespace = "rs.zivke.seedcoy.core"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// v2's Argon2id takes 256 MiB in one array: room for it and the test JVM (Gradle's default is 512 MiB).
tasks.withType<Test>().configureEach { maxHeapSize = "1g" }
