package com.signetsentry

import java.net.URI
import java.net.URLDecoder

/** Reads the address Signet's verification page sends the person back to. */
object VerificationReturn {
    private val never = setOf(
        "http", "https", "javascript", "vbscript", "data", "file", "blob", "about", "ftp", "ws", "wss", "mailto", "tel", "sms",
        "intent", "content", "android-app", "market", "chrome", "itms-apps", "itms-services", "maps", "geo", "signet",
        "x-safari-https", "x-safari-http", "microsoft-edge", "microsoft-edge-https", "firefox-focus", "firefox-klar", "opera-http", "opera-https",
        "brave", "duckduckgo", "ddgquicklink", "samsunginternet", "vivaldi", "googlechrome", "googlechromes", "firefox", "opera", "edge",
    )
    private val schemeRx = Regex("^[a-z][a-z0-9+.-]{2,63}$")
    private val idRx = Regex("^[A-Za-z0-9_-]{1,80}$")   // ids look like ver_NBdai3WMzDQcPCqh

    /** True when [scheme] can be a callback: an RFC 3986 scheme in lower case that no browser or the system owns. */
    @JvmStatic
    fun isAppScheme(scheme: String): Boolean = schemeRx.matches(scheme) && scheme !in never && !scheme.startsWith("x-apple-")

    /** True when [url] looks like a hosted verification link: https (http for a server on this machine or the emulator's host) and a `/v/` path. */
    @JvmStatic
    fun isVerificationLink(url: String): Boolean {
        val u = try { URI(url) } catch (_: Exception) { return false }
        val scheme = u.scheme?.lowercase() ?: return false
        val host = u.host?.lowercase() ?: return false
        val local = host == "localhost" || host == "127.0.0.1" || host == "10.0.2.2" || host == "[::1]"
        return (scheme == "https" || (scheme == "http" && local)) && (u.rawPath ?: "").startsWith("/v/")
    }

    /** The verification id in [callback] when its scheme is [scheme], or null. */
    @JvmStatic
    fun verificationIdFrom(callback: String, scheme: String): String? {
        val u = try { URI(callback) } catch (_: Exception) { return null }
        if (!scheme.equals(u.scheme, ignoreCase = true)) return null
        val query = u.rawQuery ?: return null
        val id = query.split('&').firstNotNullOfOrNull { part ->
            val eq = part.indexOf('=')
            if (eq > 0 && part.substring(0, eq) == "verification_id") URLDecoder.decode(part.substring(eq + 1), "UTF-8") else null
        } ?: return null
        return if (idRx.matches(id)) id else null
    }
}
