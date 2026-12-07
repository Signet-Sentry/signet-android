package com.signetsentry

import java.security.MessageDigest

object Signals {
    const val VERSION = "0.2.0"

    fun userAgent(osVersion: String, model: String): String =
        "Signet/$VERSION (Android $osVersion; $model)"

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { b -> "%02x".format(b) }
    }

    /**
     * The Play Integrity nonce for a Signet collect challenge. Pass it to IntegrityTokenRequest.builder().setNonce(...).
     */
    fun attestNonce(challenge: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("signet-attest:$challenge".toByteArray(Charsets.UTF_8))
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    /** Hash ANDROID_ID with the package name. Never the advertising ID. */
    fun androidIdHash(androidId: String, packageName: String): String =
        sha256Hex("$packageName\n$androidId")

    fun isEmulator(
        fingerprint: String,
        model: String,
        manufacturer: String,
        brand: String,
        device: String,
        product: String,
        hardware: String,
        board: String,
    ): Boolean {
        val blob = listOf(fingerprint, model, manufacturer, brand, device, product, hardware, board)
            .joinToString(" ").lowercase()
        val tokens = listOf(
            "generic", "goldfish", "ranchu", "emulator", "sdk_gphone", "google_sdk",
            "genymotion", "android sdk built", "vbox86", "ttvm",
        )
        if (tokens.any { blob.contains(it) }) return true
        if (fingerprint.startsWith("generic") || fingerprint.startsWith("unknown")) return true
        if (model.contains("Emulator") || model.contains("Android SDK built for")) return true
        if (manufacturer.contains("Genymotion", ignoreCase = true)) return true
        if (brand.startsWith("generic") && device.startsWith("generic")) return true
        return false
    }

    fun isRooted(existingPaths: List<String>, buildTags: String): Boolean {
        if (buildTags.contains("test-keys")) return true
        val suspicious = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/app/Superuser.apk",
            "/system/xbin/busybox", "/data/local/su", "/data/local/xbin/su",
        )
        return existingPaths.any { path -> suspicious.any { path.equals(it, ignoreCase = true) } }
    }

    fun appIntegrity(debuggable: Boolean, installer: String?): String {
        if (debuggable) return "failed"
        if (installer.isNullOrBlank()) return "unknown"
        val store = setOf(
            "com.android.vending",
            "com.google.android.feedback",
            "com.amazon.venezia",
        )
        return if (installer in store) "ok" else "unknown"
    }
}
