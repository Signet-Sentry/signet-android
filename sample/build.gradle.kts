// A sample app that runs a test verification end to end with presentVerification.
plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "com.signetsentry.sample"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.signetsentry.sample"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        // The sample server (samples/mobile-verification/server.mjs in the SDK download). 10.0.2.2 is this computer, seen from the emulator.
        buildConfigField("String", "SAMPLE_SERVER", "\"http://10.0.2.2:8787\"")
    }

    buildFeatures { buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":signet"))
}
