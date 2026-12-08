package com.signetsentry

import android.content.Context

/**
 * Beta Android client for Signet. Posts a mobile device profile to `/v1/collect` and returns a `session_id`
 * that your server sends to `/v1/assess`. Does not read the advertising ID (AAID).
 *
 * This is an API stub published for IDE source navigation. The running code is the published AAR.
 *
 * @param siteKey your publishable site key (`pk_...`).
 * @param appId your mobile application id (for example `com.example.shop`), listed in your Verify settings.
 * @param baseUrl the Signet base URL. Defaults to `https://signetsentry.com`.
 * @param timeoutMs network timeout in milliseconds, so checkout never waits on Signet. Default 3000.
 * @param useDurableId keep a durable device id in app-private, non-backed-up storage and send it as the primary identifier. Default on.
 * @param integrityToken optional Play Integrity hook, called off the main thread with a nonce; return the token or null.
 * @param attestationTimeoutMs extra time allowed for the Play Integrity call when [integrityToken] is set.
 */
class SignetClient(
    siteKey: String,
    appId: String,
    baseUrl: String = "https://signetsentry.com",
    timeoutMs: Int = 3_000,
    useDurableId: Boolean = true,
    integrityToken: ((nonce: String) -> String?)? = null,
    attestationTimeoutMs: Int = 5_000,
) {
    /** Collect a device profile and return a `session_id`. Throws [SignetException] on a timeout or HTTP error. */
    fun collect(context: Context): String = throw NotImplementedError()

    /** Delete the durable id (for example when the person asks to be forgotten). A new one is created on the next [collect]. */
    fun resetDurableId(context: Context) = throw NotImplementedError()
}

/** Thrown by [SignetClient.collect] on a timeout or HTTP error. */
class SignetException(message: String) : Exception(message)
