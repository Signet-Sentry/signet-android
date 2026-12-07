package com.signetsentry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalsTest {
    @Test
    fun attestNonceMatchesTheServer() {
        // Same value the server computes (AttestationTests.Nonce_matches_the_sdks in the .NET tests).
        assertEquals("0uYX2H70CZ5ur4qi7oAzfIIKvu4N1VWk0RtVdoYekCY", Signals.attestNonce("c1.abc.def"))
    }

    @Test
    fun androidIdIsHashedAndSaltedWithPackage() {
        val a = Signals.androidIdHash("9774d56d682e549c", "com.acme.store")
        val b = Signals.androidIdHash("9774d56d682e549c", "com.other.app")
        assertEquals(64, a.length)
        assertFalse(a.contains("9774"))
        assertTrue(a != b)
    }

    @Test
    fun emulatorHeuristicsCatchGoldfishAndSdkPhones() {
        assertTrue(
            Signals.isEmulator(
                fingerprint = "google/sdk_gphone64_x86_64/emulator:13/goldfish",
                model = "sdk_gphone64_x86_64",
                manufacturer = "Google",
                brand = "google",
                device = "emu64x",
                product = "sdk_gphone64_x86_64",
                hardware = "ranchu",
                board = "goldfish",
            )
        )
        assertFalse(
            Signals.isEmulator(
                fingerprint = "google/shiba/shiba:14/UD1A.230803.041/123:user/release-keys",
                model = "Pixel 8",
                manufacturer = "Google",
                brand = "google",
                device = "shiba",
                product = "shiba",
                hardware = "shiba",
                board = "shiba",
            )
        )
    }

    @Test
    fun rootedWhenSuExistsOrTestKeys() {
        assertTrue(Signals.isRooted(listOf("/system/bin/su"), "release-keys"))
        assertTrue(Signals.isRooted(emptyList(), "test-keys"))
        assertFalse(Signals.isRooted(emptyList(), "release-keys"))
    }

    @Test
    fun integrityFailsWhenDebuggable() {
        assertEquals("failed", Signals.appIntegrity(debuggable = true, installer = "com.android.vending"))
        assertEquals("ok", Signals.appIntegrity(debuggable = false, installer = "com.android.vending"))
        assertEquals("unknown", Signals.appIntegrity(debuggable = false, installer = null))
    }

    @Test
    fun userAgentDoesNotLookLikeOkHttp() {
        val ua = Signals.userAgent("14", "Pixel 8")
        assertTrue(ua.startsWith("Signet/"))
        assertFalse(ua.contains("okhttp", ignoreCase = true))
        assertFalse(ua.contains("java/", ignoreCase = true))
    }
}
