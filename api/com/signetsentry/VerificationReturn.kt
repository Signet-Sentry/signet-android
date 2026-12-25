package com.signetsentry

/**
 * Reads the address Signet's verification page sends the person back to.
 *
 * This is an API stub published for IDE source navigation. The running code is the published AAR.
 */
object VerificationReturn {
    /** True when [scheme] can be a callback: an RFC 3986 scheme in lower case that no browser or the system owns. */
    @JvmStatic
    fun isAppScheme(scheme: String): Boolean = throw NotImplementedError()

    /** True when [url] looks like a hosted verification link (https, `/v/` path; http only for a local server). */
    @JvmStatic
    fun isVerificationLink(url: String): Boolean = throw NotImplementedError()

    /** The verification id in [callback] when its scheme is [scheme], or null. */
    @JvmStatic
    fun verificationIdFrom(callback: String, scheme: String): String? = throw NotImplementedError()
}
