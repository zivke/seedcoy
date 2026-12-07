// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The Android entry point: one activity around :shared's UI. AGP 9 compiles Kotlin itself.
// The release APK is built unsigned and signed outside the dev container (README, "Signing").
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "rs.zivke.seedcoy"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "rs.zivke.seedcoy"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            // No signingConfig on purpose.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    // AGP's Compose Preview task (created on IDE sync) refuses to configure without this; no unit tests here.
    testOptions { unitTests.isIncludeAndroidResources = true }

    packaging {
        resources { excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF") }
        // Ship the libraries' .so files exactly as they come, so a rebuild elsewhere gives the same APK.
        jniLibs { keepDebugSymbols += "**/*.so" }
    }

    // No Google dependency-metadata blob in the APK (reproducible builds, F-Droid friendly).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

// Libraries that only exist to start themselves at launch: kept off the classpath (as in SeedTag).
configurations.configureEach {
    exclude(group = "androidx.profileinstaller", module = "profileinstaller")
    exclude(group = "androidx.startup", module = "startup-runtime")
    exclude(group = "androidx.lifecycle", module = "lifecycle-process")
    exclude(group = "androidx.concurrent", module = "concurrent-futures")
    exclude(group = "com.google.guava", module = "listenablefuture")
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.activity.compose)
}
