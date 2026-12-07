plugins {
    id("com.android.library")
    kotlin("android")
    `maven-publish`
}

group = "com.signetsentry"
version = providers.gradleProperty("signetVersion").getOrElse("0.2.0")

android {
    namespace = "com.signetsentry"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar() // Maven Central requires a javadoc jar; AGP builds it with Dokka
        }
    }

    testOptions {
        // The unit tests (src/test) exercise the plain-Kotlin parts only; Android calls return defaults instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation("androidx.browser:browser:1.8.0")
    testImplementation("junit:junit:4.13.2")
}

// Publishing settings, when present (not part of the SDK download).
if (file("publish.gradle.kts").exists()) apply(from = "publish.gradle.kts")
