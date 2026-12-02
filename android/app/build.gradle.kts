plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.yukcation.threadsbank"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.yukcation.threadsbank"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0-dev"
    }
    // Local debug-only key keeps test APK upgrades compatible. Never use for release.
    val debugKey = rootProject.file(".debug/debug.keystore")
    if (debugKey.isFile) {
        signingConfigs.getByName("debug") {
            storeFile = debugKey
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/dashboardAssets"))
}

// Package the existing dashboard as local assets; never copy the Android project itself.
val syncDashboard by tasks.registering(Copy::class) {
    from(rootProject.projectDir.parentFile) {
        include("index.html", "seed.json", "manifest.webmanifest", "fonts/**", "icons/**")
    }
    into(layout.buildDirectory.dir("generated/dashboardAssets"))
}
tasks.named("preBuild").configure { dependsOn(syncDashboard) }

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.documentfile:documentfile:1.0.1")
}
