// How the AAR is published (docs/modules/mobile-sdk-publishing.md). Nothing is published by building.
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.plugins.signing.SigningExtension

apply(plugin = "signing")

val sourceRepo = "github.com/Signet-Sentry/signet-android"

configure<PublishingExtension> {
    publications {
        register("release", MavenPublication::class.java) {
            groupId = "com.signetsentry"
            artifactId = "signet-android"
            afterEvaluate { from(components.getByName("release")) }
            pom {
                name.set("Signet Android SDK")
                description.set("Device signals for Signet's fraud checks, and presentVerification for its hosted ID verification.")
                url.set("https://signetsentry.com/sdks")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("signet")
                        name.set("Signet")
                        url.set("https://signetsentry.com")
                    }
                }
                scm {
                    connection.set("scm:git:https://$sourceRepo.git")
                    developerConnection.set("scm:git:ssh://git@$sourceRepo.git")
                    url.set("https://$sourceRepo")
                }
            }
        }
    }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/Signet-Sentry/signet")
            credentials {
                username = System.getenv("GITHUB_ACTOR") ?: providers.gradleProperty("gpr.user").orNull
                password = System.getenv("GITHUB_TOKEN") ?: providers.gradleProperty("gpr.key").orNull
            }
        }
        // ./gradlew publishReleasePublicationToLocalRepository writes build/repo, to look at what would be published.
        maven {
            name = "Local"
            url = uri(layout.buildDirectory.dir("repo"))
        }
    }
}

// Signing (Maven Central needs a .asc for every file). Only when a key is supplied, so ordinary builds and GitHub Packages stay unsigned:
//   SIGNING_KEY (ascii-armored secret key), SIGNING_PASSWORD, and optionally SIGNING_KEY_ID (for a subkey), in the environment; or
//   Gradle properties signing.keyId, signing.password, signing.secretKeyRingFile; or signing.gnupg.keyName (signs with the gpg command).
val envKey = System.getenv("SIGNING_KEY")?.takeIf { it.isNotBlank() }
val gpgKeyName = providers.gradleProperty("signing.gnupg.keyName").isPresent
if (envKey != null || gpgKeyName || providers.gradleProperty("signing.keyId").isPresent) {
    configure<SigningExtension> {
        if (envKey != null) {
            val envPassword = System.getenv("SIGNING_PASSWORD") ?: ""
            val envKeyId = System.getenv("SIGNING_KEY_ID")?.takeIf { it.isNotBlank() }
            if (envKeyId != null) useInMemoryPgpKeys(envKeyId, envKey, envPassword) else useInMemoryPgpKeys(envKey, envPassword)
        } else if (gpgKeyName) {
            useGpgCmd()
        }
        sign(the<PublishingExtension>().publications.getByName("release"))
    }
}

// ./gradlew :signet:centralBundle writes build/central-bundle.zip, the file uploaded at central.sonatype.com: the version's folder of
// build/repo (aar, pom, module, sources and javadoc jars, their .md5/.sha1 checksums, and .asc signatures when signed).
val localRepo = layout.buildDirectory.dir("repo")
val versionPath = "com/signetsentry/signet-android/${project.version}"

tasks.withType<PublishToMavenRepository>().configureEach {
    // Start the version's folder afresh, so no file from an earlier run (an old signature, say) ends up in the bundle.
    if (name == "publishReleasePublicationToLocalRepository") doFirst { localRepo.get().dir(versionPath).asFile.deleteRecursively() }
}

tasks.register<Zip>("centralBundle") {
    group = "publishing"
    description = "Zips the release publication, as Maven Central's Portal takes it, into build/central-bundle.zip."
    dependsOn("publishReleasePublicationToLocalRepository")
    from(localRepo) {
        include("$versionPath/**")
        exclude("**/*.asc.md5", "**/*.asc.sha1", "**/*.asc.sha256", "**/*.asc.sha512") // signatures need no checksums
    }
    archiveFileName.set("central-bundle.zip")
    destinationDirectory.set(layout.buildDirectory)
}
