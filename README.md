# Signet Android SDK

Collect a device profile in your Android app and send the session id to your server, which calls `POST /v1/sessions/{sessionId}`. Show Signet's
hosted ID verification with `presentVerification`.

Requires Android API 24 or later. MIT licence (`LICENSE`). It never reads the advertising ID (AAID).

## Install

Gradle, from Maven Central: `implementation("com.signetsentry:signet-android:1.0.1")`.

The next version, 1.1.0, is in the SDK download (https://signetsentry.com/downloads/signet-mobile-sdks.zip) as an AAR, with a README of
its own.

`api/` lists the public API (declarations only). `sample/` is a small app that runs a test verification end to end
(`./gradlew :sample:assembleDebug`): it builds against Maven Central (the version is in `gradle.properties`).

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

Options: `useDurableId` (default `true`) keeps a random device id in app storage, and `resetDurableId(context)` deletes it.
`allowLocation` (default `true`): when your app already holds location permission, send the newest position the device already has
(no older than 15 minutes), so the answer's `proximity` can say which area it is in (an ID; Signet keeps no position). The SDK never
asks for the permission or requests location updates. Set `false` to send none. Because it is on by default,
declare it in Google Play's Data safety form (precise location, shared with a third party, for fraud prevention) and check that Play's
rules let you use the permission you already hold for that; otherwise set `allowLocation = false`.
`integrityToken` adds a Play Integrity token; turn attestation on for your account too, in the dashboard, Products → Devices → Mobile app attestation.

## Changes during a session

From a successful `collect` until the next one starts, the SDK watches that session. When something that can change its answer changes on
the phone, such as a VPN going on (seen only when your app already holds `ACCESS_NETWORK_STATE`), it posts an update for the session. It
asks for no permission.

```kotlin
SignetClient.onChange {
    // Signet took an update for the session. Ask your server to assess it again.
}
SignetClient.stopWatching()   // for example when the person leaves the flow
```

The callback runs on the main thread and is given nothing: not the verdict and not what changed. Your server reads the new answer with
`POST /v1/sessions/{sessionId}`, and a webhook endpoint that names `session.changed` in its events is told which `smart_signals` changed.

## ID verification

1. List your app's scheme (for example your package name in lower case) in your Verify settings (`app_schemes`).
2. On your server, create the verification with `return_url = "com.your.package://verified"` and give the app the `url` it returns.
3. Declare the activity that receives the return in your `AndroidManifest.xml`:

```xml
<activity
    android:name="com.signetsentry.SignetRedirectActivity"
    android:exported="true"
    android:theme="@android:style/Theme.Translucent.NoTitleBar">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="com.your.package" android:host="verified" />
    </intent-filter>
</activity>
```

4. In the app:

```kotlin
presentVerification(activity, url) { result ->
    result.onSuccess { id -> /* ask your server for the outcome: GET /v1/verifications/{id} or the webhook */ }
    result.onFailure { e -> /* (e as SignetVerificationException).code: cancelled, not_configured, invalid_scheme, ... */ }
}
```

The returned id is only a hint, because any app can open your scheme. Check that it is the verification your server created for this
person. The callback runs once, on the main thread. Pass `callbackScheme` when your scheme is not your package name (a package name
with `_` is not a valid scheme).

## What is collected

- A random device id kept in app storage, out of backups (see `useDurableId`), and a hash of `ANDROID_ID`
- Model, maker, OS version, the firmware's build description (which names no single device), screen size, locale and timezone
- App security: whether the app and the phone have been changed, where the app was installed from, and with `integrityToken` a Play
  Integrity token
- State of the phone: settings of the phone and the app that matter for security, whether certain accessibility services are on, whether
  the screen is shared, whether a call is in progress (never who or what), whether a VPN or proxy is in use, battery and screen lock
  state, the SIM and network country, and how long ago the app was installed
- While a session is watched (see above), the same facts again when one of them changes
- Only with permissions your app already holds: whether the last known location was a mock one and, unless `allowLocation` is
  `false`, that location with its accuracy and age, which Signet turns into an area ID and does not keep (location permission; declare it in
  Play's Data safety form as precise location shared with a third party, or turn it off); and
  network settings (`ACCESS_NETWORK_STATE`). The SDK asks for no permission
- Never: AAID, or anything the person types

Guide: https://signetsentry.com/sdks
