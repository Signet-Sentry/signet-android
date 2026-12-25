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

    buildTypes {
        // A minified release so the SDK's consumer ProGuard rules are exercised end to end.
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

// The SDK: the library module when this project has one; else the AAR beside this folder (the SDK download has it); else Maven Central.
// The version is signetVersion in gradle.properties.
val signetVersion = providers.gradleProperty("signetVersion").get()
val downloadedAar = rootProject.file("signet-android-$signetVersion.aar")

dependencies {
    when {
        findProject(":signet") != null -> implementation(project(":signet"))
        downloadedAar.exists() -> {
            implementation(files(downloadedAar))
            // The SDK's dependencies: the AAR file does not carry its POM.
            implementation("androidx.browser:browser:1.8.0")
            implementation("com.google.android.gms:play-services-auth-blockstore:16.4.0")
        }
        else -> implementation("com.signetsentry:signet-android:$signetVersion")
    }
}
