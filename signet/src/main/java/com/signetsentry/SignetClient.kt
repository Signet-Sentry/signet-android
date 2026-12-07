package com.signetsentry

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import org.json.JSONObject
import java.io.File
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.TimeZone
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Beta Android client for Signet. Posts a mobile device profile to `/v1/collect`.
 * Does not read the advertising ID (AAID).
 */
class SignetClient(
    private val siteKey: String,
    private val appId: String,
    private val baseUrl: String = "https://signetsentry.com",
    private val timeoutMs: Int = 3_000,
    /** Keep a durable device id (a random UUID in app-private, non-backed-up storage) and send it as the primary identifier. Default on. */
    private val useDurableId: Boolean = true,
    /**
     * Optional Play Integrity hook, called off the main thread with the nonce to request a token for. Return the token, or null to send
     * none. With Google's library (com.google.android.play:integrity):
     *   { nonce -> Tasks.await(IntegrityManagerFactory.create(context).requestIntegrityToken(
     *       IntegrityTokenRequest.builder().setNonce(nonce).setCloudProjectNumber(PROJECT_NUMBER).build())).token() }
     * Turn attestation on for your account too (PUT /v1/attestation with your Play Console response-encryption keys).
     */
    private val integrityToken: ((nonce: String) -> String?)? = null,
    /** Extra time allowed for the Play Integrity call when [integrityToken] is set. */
    private val attestationTimeoutMs: Int = 5_000,
) {
    /** Delete the durable id (for example when the person asks to be forgotten). A new one is created on the next [collect]. */
    fun resetDurableId(context: Context) {
        durableStore(context.applicationContext).delete()
    }

    private fun durableStore(ctx: Context): DurableIdStore = FileDurableIdStore(File(ctx.noBackupFilesDir, "signet_device_id"))

    fun collect(context: Context): String {
        val body = buildPayload(context.applicationContext)
        val url = URL(baseUrl.trimEnd('/') + "/v1/collect")
        val executor = Executors.newSingleThreadExecutor()
        val budget = timeoutMs.toLong() + 500L + (if (integrityToken != null) timeoutMs + attestationTimeoutMs.toLong() else 0L)
        try {
            return executor.submit(Callable { post(url, withAttestation(body)) })
                .get(budget, TimeUnit.MILLISECONDS)
        } finally {
            executor.shutdownNow()
        }
    }

    private fun withAttestation(body: String): String {
        val provider = integrityToken ?: return body
        val challenge = fetchChallenge() ?: return body
        val token = try { provider(Signals.attestNonce(challenge)) } catch (e: Exception) { null }
        val json = JSONObject(body).put("challenge", challenge)
        if (!token.isNullOrEmpty()) json.put("attestation", JSONObject().put("type", "android").put("token", token))
        return json.toString()
    }

    private fun fetchChallenge(): String? {
        val url = URL(baseUrl.trimEnd('/') + "/v1/challenge?k=" + java.net.URLEncoder.encode(siteKey, "UTF-8"))
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("X-Signet-App-Id", appId)
        }
        return try {
            if (conn.responseCode !in 200..299) null
            else JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).readText()).optString("challenge", "").ifEmpty { null }
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun post(url: URL, body: String): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Signet-Site-Key", siteKey)
            setRequestProperty("X-Signet-App-Id", appId)
            setRequestProperty("User-Agent", Signals.userAgent(Build.VERSION.RELEASE ?: "", Build.MODEL ?: ""))
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            if (code !in 200..299) throw SignetException("HTTP $code $text")
            val sid = JSONObject(text).optString("session_id", "")
            if (sid.isEmpty()) throw SignetException("invalid response")
            return sid
        } finally {
            conn.disconnect()
        }
    }

    @SuppressLint("HardwareIds")
    private fun buildPayload(ctx: Context): String {
        val androidId = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        val idHash = if (androidId.isNotEmpty()) Signals.androidIdHash(androidId, ctx.packageName) else null
        val dm = displayMetrics(ctx)
        val device = JSONObject()
            .put("model", Build.MODEL ?: "")
            .put("os", "android")
            .put("os_version", Build.VERSION.RELEASE ?: "")
            .put("locale", java.util.Locale.getDefault().toLanguageTag())
            .put("timezone", TimeZone.getDefault().id)
            .put("tz_offset", TimeZone.getDefault().getOffset(System.currentTimeMillis()) / -60000)
            // getOffset is ms to add to UTC to get local; invert to match JS getTimezoneOffset (minutes to UTC).
            .put("language", java.util.Locale.getDefault().toLanguageTag())
            .put("platform", "Android")
            .put("user_agent", Signals.userAgent(Build.VERSION.RELEASE ?: "", Build.MODEL ?: ""))
            .put("emulator", Signals.isEmulator(
                Build.FINGERPRINT ?: "", Build.MODEL ?: "", Build.MANUFACTURER ?: "",
                Build.BRAND ?: "", Build.DEVICE ?: "", Build.PRODUCT ?: "",
                Build.HARDWARE ?: "", Build.BOARD ?: "",
            ))
            .put("rooted", Signals.isRooted(existingSuPaths(), Build.TAGS ?: ""))
            .put("app_integrity", Signals.appIntegrity(
                (ctx.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
                ctx.packageManager.getInstallerPackageName(ctx.packageName),
            ))
            .put("screen", JSONObject()
                .put("w", dm.widthPixels)
                .put("h", dm.heightPixels)
                .put("depth", dm.densityDpi)
                .put("dpr", dm.density.toDouble()))
        if (idHash != null) device.put("android_id_hash", idHash)
        if (useDurableId) {
            val durable = DurableIds.resolve(durableStore(ctx))
            if (durable.id != null) {
                device.put("durable_id", durable.id)
                device.put("durable_id_source", durable.source)
            }
        }
        return JSONObject()
            .put("v", 1)
            .put("platform", "android")
            .put("app_id", appId)
            .put("device", device)
            .toString()
    }

    private fun displayMetrics(ctx: Context): DisplayMetrics {
        val dm = DisplayMetrics()
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(dm)
        return dm
    }

    private fun existingSuPaths(): List<String> {
        val candidates = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/app/Superuser.apk",
            "/system/xbin/busybox", "/data/local/su", "/data/local/xbin/su",
        )
        return candidates.filter { File(it).exists() }
    }
}

class SignetException(message: String) : Exception(message)
