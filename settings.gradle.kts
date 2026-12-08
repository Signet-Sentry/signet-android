pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "signet-android"
// The library module, where its source is present; without it the sample builds against the published AAR.
if (file("signet/build.gradle.kts").exists()) include(":signet")
// A sample app that runs a test verification end to end.
include(":sample")
