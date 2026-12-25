package com.signetsentry

import android.content.Context
import android.net.Uri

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
 * @param restoreDurableId keep a copy of the durable id in Android's Block Store (not sent to Google's cloud backup), so a reinstall of
 *   the app on this phone takes the same id back. A copy that reaches another phone is not used there, and below Android 8 there is none.
 *   Whether it outlasts an uninstall depends on the phone's Backup setting. Default on.
 * @param useDrmId send a hash of the phone's DRM id, made for your app alone. Off when [useDurableId] is off. Default on.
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
    restoreDurableId: Boolean = true,
    useDrmId: Boolean = true,
    allowLocation: Boolean = true,
) {
    /**
     * Collect a device profile and return a `session_id`. Throws [SignetException] on a timeout or HTTP error.
     *
     * From a successful collect until the next one starts (or [stopWatching]), the SDK watches the session and posts an update when
     * something that can change its answer changes on the phone. No permission is asked for.
     */
    fun collect(context: Context): String = throw NotImplementedError()

    /**
     * App to web. Asks Signet for a single-use value for this app's session (the last [collect]'s) and returns [url] with `sg_h=<value>`
     * added to its fragment, so the Signet tag on that page links the app and the browser on one phone: two visitors, one related to the
     * other, never merged. Open the returned link straight away: the value lives two minutes (by default) and works once. A page that
     * routes by its fragment passes `query = true` to have the pair added to the query. Returns [url] unchanged when there is no session,
     * the option is off for your account, the limit is reached, or anything fails. Asks for no permission.
     */
    suspend fun webLink(url: Uri, query: Boolean = false): Uri = throw NotImplementedError()

    /**
     * Web to app. Call it with the app link your app was opened with (the one the page's `Signet.appLink()` value went into). It takes
     * `sg_h` out of the link and returns the link without it; when there was one, it runs a fresh [collect] carrying the value, which
     * links this app and the page's browser on one phone: two visitors, one related to the other, never merged.
     * A link without a value is returned as it is and nothing is collected. A failed collect is ignored. Asks for no permission.
     */
    suspend fun openedLink(context: Context, url: Uri): Uri = throw NotImplementedError()

    /**
     * Forget the durable id (for example when the person asks to be forgotten). Collects then send a new id, which Signet never carries
     * over to the old device. It waits for Block Store (up to a second), so call it off the main thread, as [collect]. True only when the
     * reset is also kept in Block Store, so that it holds through a reinstall or cleared app data. False with restoreDurableId off or
     * below Android 8: the reset is then kept in the app's storage alone, and a reinstall or cleared data before the next answered collect
     * loses it.
     */
    fun resetDurableId(context: Context): Boolean = throw NotImplementedError()

    companion object {
        /**
         * Runs [callback] on the main thread when an update Signet took for the session being watched (see [collect]) changed an answer.
         * It is given nothing: use it to ask your server to assess the session again; your server reads the answer. An update that
         * changed no answer does not call it.
         */
        @JvmStatic
        fun onChange(callback: () -> Unit): Unit = throw NotImplementedError()

        /**
         * As [onChange], and [callback] is given the answers that changed: the keys of `smart_signals` (for example
         * `"vpn"` or `"active_call"`), never their values.
         */
        @JvmStatic
        fun onChangeKeys(callback: (changed: List<String>) -> Unit): Unit = throw NotImplementedError()

        /** Stops watching the session the last [collect] started. The next [collect] watches its own. */
        @JvmStatic
        fun stopWatching(): Unit = throw NotImplementedError()
    }
}

/** Thrown by [SignetClient.collect] on a timeout or HTTP error. */
class SignetException(message: String) : Exception(message)
