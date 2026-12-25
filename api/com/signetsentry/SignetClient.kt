package com.signetsentry

import android.content.Context

/**
 * Android client for Signet. Posts a mobile device profile to `/v1/collect` and returns a `session_id`
 * that your server sends to `POST /v1/sessions/{sessionId}`. Does not read the advertising ID (AAID).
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
 * @param allowLocation send the newest position the device already has when your app holds location permission, so the answer can say
 *   which area the device is in (as an ID that holds no position). Default on. Never asks for the permission; set false to send none.
 */
class SignetClient(
    siteKey: String,
    appId: String,
    baseUrl: String = "https://signetsentry.com",
    timeoutMs: Int = 3_000,
    useDurableId: Boolean = true,
    integrityToken: ((nonce: String) -> String?)? = null,
    attestationTimeoutMs: Int = 5_000,
    allowLocation: Boolean = true,
) {
    /**
     * Collect a device profile and return a `session_id`. Throws [SignetException] on a timeout or HTTP error.
     *
     * From a successful collect until the next one starts (or [stopWatching]), the SDK watches the session and posts an update when
     * something that can change its answer changes on the phone. No permission is asked for.
     */
    fun collect(context: Context): String = throw NotImplementedError()

    /** Delete the durable id (for example when the person asks to be forgotten). A new one is created on the next [collect]. */
    fun resetDurableId(context: Context) = throw NotImplementedError()

    companion object {
        /**
         * Runs [callback] on the main thread each time Signet took an update for the session being watched (see [collect]). It is given
         * nothing: not the verdict, not what changed. Use it to ask your server to assess the session again; your server reads the answer.
         */
        @JvmStatic
        fun onChange(callback: () -> Unit): Unit = throw NotImplementedError()

        /** Stops watching the session the last [collect] started. The next [collect] watches its own. */
        @JvmStatic
        fun stopWatching(): Unit = throw NotImplementedError()
    }
}

/** Thrown by [SignetClient.collect] on a timeout or HTTP error. */
class SignetException(message: String) : Exception(message)
