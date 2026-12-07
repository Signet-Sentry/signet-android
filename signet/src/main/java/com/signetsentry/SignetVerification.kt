package com.signetsentry

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.browser.customtabs.CustomTabsIntent

/** Why a verification did not come back with an id. */
class SignetVerificationException(val code: String, message: String) : Exception(message)

/**
 * Shows Signet's hosted verification page in a Custom Tab and hands back the verification id when the page sends the person
 * to your app's scheme (`com.example.shop://verified?verification_id=ver_...`).
 *
 * Declare [SignetRedirectActivity] in your app's manifest with an intent filter for your scheme and the host `verified` (see README.md),
 * list the same scheme in your Verify settings (`app_schemes`), and create the verification with `return_url = "com.example.shop://verified"`.
 *
 * The id that comes back is only a hint: any app or page can open `com.example.shop://verified?verification_id=...`. Check that it is the
 * id your server created for this person, and read the outcome on your server (GET /v1/verifications/{id} or the webhook).
 */
object SignetVerification {
    internal const val EXTRA_URL = "com.signetsentry.verification.URL"
    internal const val EXTRA_SCHEME = "com.signetsentry.verification.SCHEME"

    private var pending: ((Result<String>) -> Unit)? = null
    private var scheme: String? = null

    /**
     * Opens [url] (the `url` from POST /v1/verifications). [callback] runs on the main thread once: with the verification id, or with a
     * [SignetVerificationException] whose code is `cancelled`, `no_verification_id`, `invalid_url`, `invalid_scheme`, `not_configured`,
     * `already_presenting` or `no_browser`. The scheme defaults to your package name in lower case; a package name with `_` is not a valid
     * scheme, so pass one then.
     */
    @JvmStatic
    @JvmOverloads
    fun present(activity: Activity, url: String, callbackScheme: String = activity.packageName.lowercase(), callback: (Result<String>) -> Unit) {
        val wanted = callbackScheme.lowercase()
        if (!VerificationReturn.isVerificationLink(url)) {
            callback(Result.failure(SignetVerificationException("invalid_url", "Pass the url your server got from POST /v1/verifications.")))
            return
        }
        if (!VerificationReturn.isAppScheme(wanted)) {
            callback(Result.failure(SignetVerificationException("invalid_scheme",
                "\"$wanted\" cannot be a URL scheme (a package name with \"_\" cannot). Pass callbackScheme: the scheme listed in your Verify settings.")))
            return
        }
        if (!redirectDeclared(activity)) {
            callback(Result.failure(SignetVerificationException("not_configured",
                "Declare com.signetsentry.SignetRedirectActivity in your AndroidManifest.xml with an intent filter for $wanted://verified (see the SDK README).")))
            return
        }
        if (pending != null) {
            callback(Result.failure(SignetVerificationException("already_presenting", "Another verification is already on screen.")))
            return
        }
        pending = callback
        scheme = wanted
        activity.startActivity(Intent(activity, SignetVerificationActivity::class.java).putExtra(EXTRA_URL, url).putExtra(EXTRA_SCHEME, wanted))
    }

    private fun redirectDeclared(activity: Activity): Boolean = try {
        activity.packageManager.getActivityInfo(android.content.ComponentName(activity, SignetRedirectActivity::class.java), 0)
        true
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        false
    }

    internal fun finish(result: Result<String>) {
        val done = pending ?: return
        pending = null
        scheme = null
        done(result)
    }

    internal fun finishWith(data: Uri?, expected: String?) {
        val id = if (data == null || expected == null) null else VerificationReturn.verificationIdFrom(data.toString(), expected)
        finish(
            if (id != null) Result.success(id)
            else if (data == null) Result.failure(SignetVerificationException("cancelled", "The page was closed before it sent the person back."))
            else Result.failure(SignetVerificationException("no_verification_id", "The page sent the person back without a verification id."))
        )
    }

    internal val expectedScheme: String? get() = scheme
}

/** `presentVerification(url)`, the name the guide and the other SDKs use. */
@JvmOverloads
fun presentVerification(activity: Activity, url: String, callbackScheme: String = activity.packageName.lowercase(), callback: (Result<String>) -> Unit) =
    SignetVerification.present(activity, url, callbackScheme, callback)

/**
 * Opens the Custom Tab and waits. When the tab is closed without coming back, this activity resumes with no answer: the person cancelled.
 * When the page opens the app's scheme, [SignetRedirectActivity] brings this one back to the front with the address.
 */
class SignetVerificationActivity : Activity() {
    private var opened = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        opened = savedInstanceState?.getBoolean("opened") ?: false
        if (intent?.data != null) { deliver(intent.data); return }
    }

    override fun onResume() {
        super.onResume()
        if (!opened) {
            opened = true
            val url = intent?.getStringExtra(SignetVerification.EXTRA_URL)
            if (url == null) { SignetVerification.finish(Result.failure(SignetVerificationException("invalid_url", "No url."))); finish(); return }
            try {
                CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(this, Uri.parse(url))
            } catch (_: ActivityNotFoundException) {
                SignetVerification.finish(Result.failure(SignetVerificationException("no_browser", "No browser can open the page.")))
                finish()
            }
        } else {
            // Back here without the redirect: the person closed the tab.
            deliver(null)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deliver(intent.data)
    }

    override fun onDestroy() {
        // Leaving for good without an answer (the task was removed, say): end the call, so the callback and what it holds are let go.
        if (isFinishing) SignetVerification.finishWith(null, SignetVerification.expectedScheme)
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("opened", opened)
    }

    private fun deliver(data: Uri?) {
        SignetVerification.finishWith(data, SignetVerification.expectedScheme)
        finish()
    }
}

/** Receives `<your scheme>://verified...` from the browser and hands it on. Declared in your app's manifest (see README.md). */
class SignetRedirectActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, SignetVerificationActivity::class.java).setData(intent?.data)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}
