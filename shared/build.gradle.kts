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
    // The desktop JVM, for tests only: every screen rendered at a phone's, a narrow phone's, a large font's and a
    // tablet's size (ScreensTest; `make screenshots` keeps the pictures). Nothing built for it ships.
    jvm()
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
        // Skia for Linux x64, to draw off screen: the dev container's and CI's machine.
        jvmTest.dependencies {
            implementation(libs.compose.desktop.linux)
        }
    }
}

// `make screenshots`: ScreensTest also writes the pictures, to the folder given.
// Masking runs the real v2 Argon2id (256 MiB in one array) in the tests: room for it (Gradle's default is 512 MiB).
tasks.withType<Test>().configureEach { maxHeapSize = "1g" }

// SafetyLevelTest reads the printable sheet: a change to it alone must run the test again. (The task is AGP's, and made
// late: matched by name.)
tasks.withType<Test>().matching { it.name == "testAndroidHostTest" }.configureEach {
    inputs.file(rootProject.file("SAFETY-LEVELS.md")).withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.named<Test>("jvmTest") {
    providers.gradleProperty("screenshots").orNull?.let { systemProperty("seedcoy.screenshots", it) }
    providers.gradleProperty("scenes").orNull?.let { systemProperty("seedcoy.scenes", it) }
    // ScreensTest lists every screen that failed, and why, in its message: show it in the build's log (CI's too).
    testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}

// The licence texts the app shows (About › Licences), generated from LICENSES/ at build time, so the two can't
// drift apart: one Kotlin object, LicenseTexts, with each text under its SPDX id.
val generateLicenseTexts by tasks.registering {
    val inDir = rootProject.layout.projectDirectory.dir("LICENSES").asFile
    val outDir = layout.buildDirectory.dir("generated/licenses/kotlin").get().asFile
    inputs.dir(inDir)
    outputs.dir(outDir)
    doLast {
        val files = inDir.listFiles { f -> f.name.endsWith(".txt") }!!.sortedBy { it.name }
        val body = files.joinToString("") { f ->
            val text = f.readText()
            require('$' !in text && "\"\"\"" !in text) { "${f.name}: can't go into a raw string" }
            "        \"${f.name.removeSuffix(".txt")}\" to \"\"\"$text\"\"\",\n"
        }
        val out = File(outDir, "rs/zivke/seedcoy/LicenseTexts.kt")
        out.parentFile.mkdirs()
        out.writeText(
            "// Generated from LICENSES/ by :shared:generateLicenseTexts. Don't edit.\n\n" +
                "package rs.zivke.seedcoy\n\n" +
                "internal object LicenseTexts {\n    val byId: Map<String, String> = linkedMapOf(\n$body    )\n}\n",
        )
    }
}
kotlin.sourceSets.commonMain { kotlin.srcDir(generateLicenseTexts) }
