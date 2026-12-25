# Signet Android SDK

Collect a device profile in your Android app and send the session id to your server, which calls `POST /v1/sessions/{sessionId}`. Show Signet's
hosted ID verification with `presentVerification`.

Requires Android API 24 or later. It never reads the advertising ID (AAID). [License](LICENSE)

## Install

Gradle, from Maven Central: `implementation("com.signetsentry:signet-android:1.1.1")`.

Or use the AAR from the SDK download (https://signetsentry.com/downloads/signet-mobile-sdks.zip, `android/signet-android-1.1.1.aar`):
copy it to your app's `libs/` folder and add it with the two libraries it needs.

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(files("libs/signet-android-1.1.1.aar"))
    implementation("androidx.browser:browser:1.8.0")
    implementation("com.google.android.gms:play-services-auth-blockstore:16.4.0")
}
```

`api/` lists the public API (declarations only). `sample/` is a small app that runs a test verification end to end
(`./gradlew :sample:assembleDebug`): it builds against the AAR beside it when there is one (the SDK download), otherwise against Maven
Central (the version is in `gradle.properties`).

## Collect a device profile

Add `app:com.your.package` to your public site key's allowed origins (or leave the list empty). Call `collect` off the main thread.

```kotlin
val signet = SignetClient(siteKey = "pk_live_...", appId = "com.your.package", timeoutMs = 3_000)
try {
    val sessionId = signet.collect(context)
    // Send sessionId to your server, which calls POST /v1/sessions/{sessionId}.
} catch (e: Exception) {
    // Carry on with your flow; a short timeout means it never waits long.
}
```

Options: `useDurableId` (default `true`) keeps a random device id in app storage. `resetDurableId(context)` forgets it, off the main
thread: collects then send a new id that Signet never carries over to the old device, until one is answered, also after a reinstall.
It returns `true` only when the reset is also kept in Block Store; with `restoreDurableId` off, or below Android 8,
it returns `false`: the reset is then in app storage alone, and a reinstall or cleared data before the next answered collect loses it.
`restoreDurableId` (default `true`, from Android 8) also keeps that id in Android's Block Store, not sent to Google's cloud backup, so a
reinstall on the same phone takes it back. A copy that reaches a new phone is not used there. Whether it outlasts an uninstall depends
on the phone's Backup setting. It needs Google Play services and adds `com.google.android.gms:play-services-auth-blockstore` to your app.
`useDrmId` (default `true`, off with `useDurableId`) sends a hash of the device's DRM id, made for your app alone.
`allowLocation` (default `true`): when your app already holds location permission, send the newest position the device already has
(no older than 15 minutes), so the answer's `proximity` can say which area it is in (an ID; Signet keeps no position). The SDK never
asks for the permission or requests location updates. Set `false` to read no location at all. (Before 1.1.1, `false` stopped the
position, but while your app held the permission the last known location was still read, to tell whether it was a mock one.) Because it is on by default,
declare it in Google Play's Data safety form (precise location, shared with a third party, for fraud prevention) and check that Play's
rules let you use the permission you already hold for that; otherwise set `allowLocation = false`.
`integrityToken` adds a Play Integrity token; turn attestation on for your account too, in the dashboard, Products → Devices → Mobile app attestation.

## Changes during a session

From a successful `collect` until the next one starts, the SDK watches that session. When something that can change its answer changes on
the phone, such as a VPN going on (seen only when your app already holds `ACCESS_NETWORK_STATE`), it posts an update for the session. It
asks for no permission.

```kotlin
SignetClient.onChangeKeys { changed ->
    // An update changed an answer of the session, named in `changed` (for example listOf("vpn")). Ask your server to assess it again.
}
SignetClient.stopWatching()   // for example when the person leaves the flow
```

The callback runs on the main thread, and only when an update changed an answer. `onChangeKeys` gives it the keys of the `smart_signals`
that changed: never their values and not the verdict. `SignetClient.onChange { ... }` (no argument) still works and runs at the same
moments. Your server reads the new answer with `POST /v1/sessions/{sessionId}`, and a webhook endpoint that names `session.changed` in its
events is told the same keys.

A Java caller of `onChangeKeys` returns `Unit.INSTANCE` from its lambda.

## Link the app and the browser on one phone

`webLink` makes a single-use value for the app's session and adds it to the URI you open in a browser, so Signet can tell that the
page and the app are one phone. The two visitors stay two; one is related to the other. Call it after `collect`.

```kotlin
val page = signet.webLink(Uri.parse("https://shop.example.com/checkout"))   // a suspend function
startActivity(Intent(Intent.ACTION_VIEW, page))   // open it straight away: the value works once and lives two minutes
```

The value goes in the URI's fragment (`#sg_h=...`), which never reaches your server or its logs. A page that routes by its fragment calls
`webLink(uri, query = true)`; `query = true` puts the value in your server's logs and in the Referer header, where anyone who reads them could use it once before your page redeems it; it is single use and expires quickly. When there is no session, the feature is off for your account, the limit is reached or anything fails, you
get `uri` back unchanged. It asks for no permission.

The other way, from the browser to the app: the page calls `Signet.appLink()` for a value and adds it as `sg_h` to the app link that opens
your app. In the app, pass the link you were opened with to `openedLink`. It returns the link without `sg_h`, and when there was one it runs a
fresh `collect` carrying it (off the calling thread), so the app and the browser are related the same way.

```kotlin
val link = signet.openedLink(context, intent.data!!)   // a suspend function; route on `link`
```

## ID verification

1. On your server, create the verification with `return_url = "com.your.package://verified"` (your package name in lower case) and give the
   app the `url` it returns.
2. In the app:

```kotlin
import com.signetsentry.presentVerification

presentVerification(activity, url) { result ->
    result.onSuccess { id -> /* ask your server for the outcome: GET /v1/verifications/{verificationId} or the webhook */ }
    result.onFailure { e -> /* (e as SignetVerificationException).code: cancelled, not_configured, invalid_scheme, ... */ }
}
```

3. Before you use a live key, list the scheme in the dashboard: Identity, then Settings, "Your apps' URL schemes" (`app_schemes`). A test key
   takes any app scheme.

From 1.1.0 the SDK receives `com.your.package://verified` by itself, and `com.your.package.signet://verified` too. Use the second one, in
`return_url` and as `callbackScheme`, when your app already receives its package name (an OAuth library often does): Android would
otherwise ask the person which of the two to open.

For any other scheme, or when your package name has capital letters, also add this to your `AndroidManifest.xml`, the scheme
in lower case and the host `verified`:

```xml
<activity
    android:name="com.signetsentry.SignetRedirectActivity"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="com.your.package" android:host="verified" />
    </intent-filter>
</activity>
```

The returned id is only a hint, because any app can open your scheme. Check that it is the verification your server created for this
person. The callback runs once, on the main thread. Pass `callbackScheme` when your scheme is not your package name (a package name
with `_` is not a valid scheme).

## What is collected

- A random device id kept in app storage, out of backups, and in Block Store (see `useDurableId` and `restoreDurableId`); from Android
  8, a hash of `ANDROID_ID`; and a hash of the device's DRM id, made for your app alone, never the id itself (see `useDrmId`)
- Model, maker, OS version, the firmware's build description (which names no single device), screen size, locale and timezone
- App security: whether the app and the phone have been changed, where the app was installed from, and with `integrityToken` a Play
  Integrity token
- State of the phone: settings of the phone and the app that matter for security, whether certain accessibility services are on, whether
  the screen is shared, whether a call is in progress (never who or what), whether a VPN or proxy is in use, battery and screen lock
  state, the SIM and network country, the number of the user profile, and how long ago the app was installed and the phone was set up
- While a session is watched (see above), the same facts again when one of them changes
- Only with permissions your app already holds, and unless `allowLocation` is `false`: whether the last known location was a mock one,
  and that location with its accuracy and age, which Signet turns into an area ID and does not keep (location permission; declare it in
  Play's Data safety form as precise location shared with a third party, or turn it off); and
  network settings (`ACCESS_NETWORK_STATE`). The SDK asks for no permission
- Never: AAID, or anything the person types

Guide: https://signetsentry.com/sdks
