package com.signetsentry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationReturnTest {
    @Test
    fun theIdComesFromAnAddressWithTheAppsScheme() {
        assertEquals("ver_NBdai3WMzDQcPCqh", VerificationReturn.verificationIdFrom("com.example.shop://verified?verification_id=ver_NBdai3WMzDQcPCqh", "com.example.shop"))
        assertEquals("ver_1", VerificationReturn.verificationIdFrom("COM.EXAMPLE.SHOP://verified?step=2&verification_id=ver_1", "com.example.shop"))
    }

    @Test
    fun anotherSchemeOrNoIdGivesNothing() {
        assertNull(VerificationReturn.verificationIdFrom("other.app://verified?verification_id=ver_1", "com.example.shop"))
        assertNull(VerificationReturn.verificationIdFrom("com.example.shop://verified", "com.example.shop"))
        assertNull(VerificationReturn.verificationIdFrom("com.example.shop://verified?verification_id=%3Cscript%3E", "com.example.shop"))
        assertNull(VerificationReturn.verificationIdFrom("https://shop.example/done?verification_id=ver_1", "com.example.shop"))
    }

    @Test
    fun onlyAnAppsOwnSchemeCanBeTheCallback() {
        assertTrue(VerificationReturn.isAppScheme("com.example.shop"))
        assertTrue(VerificationReturn.isAppScheme("shopapp"))
        listOf("http", "https", "javascript", "data", "file", "intent", "content", "tel", "x-safari-https", "microsoft-edge", "duckduckgo", "ab", "Com.Example", "1app", "my app", "my_app")
            .forEach { assertFalse(it, VerificationReturn.isAppScheme(it)) }
    }

    @Test
    fun onlyAHostedVerificationLinkIsOpened() {
        assertTrue(VerificationReturn.isVerificationLink("https://signetsentry.com/v/vt_abc"))
        assertTrue(VerificationReturn.isVerificationLink("http://10.0.2.2:5000/v/vt_abc"))
        assertFalse(VerificationReturn.isVerificationLink("http://signetsentry.com/v/vt_abc"))
        assertFalse(VerificationReturn.isVerificationLink("https://signetsentry.com/dashboard"))
        assertFalse(VerificationReturn.isVerificationLink("javascript:alert(1)"))
    }
}
