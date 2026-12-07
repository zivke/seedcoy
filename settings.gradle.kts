// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke
pluginManagement {
    repositories {
        google()
        mavenCentral()
        // The Compose Multiplatform plugin's marker. Everything downloaded is still checked against
        // gradle/verification-metadata.xml.
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SeedMask"
// core: the format, pure common Kotlin (JVM tests, Android, iOS). shared: the Compose Multiplatform UI.
// androidApp: the Android entry point (AGP 9 keeps it out of the multiplatform modules). iosApp: Xcode, not Gradle.
include(":core", ":shared", ":androidApp")
