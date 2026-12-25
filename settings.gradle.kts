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
if (file("signet/build.gradle.kts").exists()) include(":signet")
include(":sample")
