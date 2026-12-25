package com.signetsentry.sample

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.signetsentry.SignetVerificationException
import com.signetsentry.presentVerification
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * One button: the sample server starts a test verification, presentVerification shows it in a Custom Tab, and the id that comes back is
 * read on the server. The app never holds a Signet key and never decides anything from what the page says.
 */
class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply { text = "Ready."; textSize = 16f; gravity = Gravity.CENTER }
        val button = Button(this).apply { text = "Verify my ID"; setOnClickListener { start() } }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(48, 48, 48, 48)
            addView(button); addView(status)
        })
    }

    private fun start() {
        status.text = "Starting…"
        thread {
            try {
                val started = call("POST", "/verification")
                val mine = started.getString("id")
                val ticket = started.getString("ticket")
                runOnUiThread {
                    presentVerification(this, started.getString("url"), started.getString("scheme")) { result ->
                        result.fold(
                            // The id that comes back is a hint anyone could send: it must be the one this app started.
                            onSuccess = { id ->
                                if (id != mine) status.text = "Came back with a verification this app did not start."
                                else { status.text = "Back with $id. Asking the server…"; outcome(id, ticket) }
                            },
                            onFailure = { e -> status.text = "Not finished: " + ((e as? SignetVerificationException)?.code ?: e.message) },
                        )
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Could not start: ${e.message}" }
            }
        }
    }

    private fun outcome(id: String, ticket: String) = thread {
        val text = try {
            val v = call("GET", "/verification/$id", ticket)
            "$id: ${v.getString("status")}, decision ${v.optString("decision", "none yet")}"
        } catch (e: Exception) { "Could not read $id: ${e.message}" }
        runOnUiThread { status.text = text }
    }

    private fun call(method: String, path: String, ticket: String? = null): JSONObject {
        val c = URL(BuildConfig.SAMPLE_SERVER + path).openConnection() as HttpURLConnection
        c.requestMethod = method
        if (ticket != null) c.setRequestProperty("X-Sample-Ticket", ticket)
        c.connectTimeout = 10_000; c.readTimeout = 20_000
        if (method == "POST") { c.doOutput = true; c.outputStream.use { it.write(ByteArray(0)) } }
        val body = (if (c.responseCode < 400) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
        if (c.responseCode >= 400) throw IllegalStateException(body)
        return JSONObject(body)
    }
}
