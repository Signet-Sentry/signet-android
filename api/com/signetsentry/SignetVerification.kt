package com.signetsentry

import android.app.Activity

/** Why a verification did not come back with an id. */
class SignetVerificationException(val code: String, message: String) : Exception(message)

/**
 * Shows Signet's hosted verification page in a Custom Tab and hands back the verification id when the page returns to your app's scheme.
 *
 * This is an API stub published for IDE source navigation. The running code is the published AAR.
 */
object SignetVerification {
    /**
     * Opens [url] (the `url` from POST /v1/verifications). [callback] runs on the main thread once: with the verification id, or with a
     * [SignetVerificationException] whose code is `cancelled`, `no_verification_id`, `invalid_url`, `invalid_scheme`, `not_configured`,
     * `already_presenting` or `no_browser`. The scheme is your application id in lower case unless you pass [callbackScheme]; `not_configured`
     * says that nothing in the app receives it.
     */
    @JvmStatic
    @JvmOverloads
    fun present(activity: Activity, url: String, callbackScheme: String = activity.packageName.lowercase(), callback: (Result<String>) -> Unit): Unit =
        throw NotImplementedError()
}

/** `presentVerification(url)`, the name the guide and the other SDKs use. */
@JvmOverloads
fun presentVerification(activity: Activity, url: String, callbackScheme: String = activity.packageName.lowercase(), callback: (Result<String>) -> Unit): Unit =
    throw NotImplementedError()

/** Opens the Custom Tab and waits. Declared in the SDK's own manifest; integrators do not reference it directly. */
class SignetVerificationActivity : Activity()

/** Receives `<your scheme>://verified...` from the browser and hands it on. The SDK's manifest declares it for your application id. */
class SignetRedirectActivity : Activity()
