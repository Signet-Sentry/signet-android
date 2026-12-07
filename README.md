# Signet Android SDK (beta)

Collect a device profile in your Android app and send the session id to your server, which calls `POST /v1/assess`. Show Signet's
hosted ID verification with `presentVerification`.

Requires Android API 24 or later. MIT licence (`LICENSE`). It never reads the advertising ID (AAID).

## Install

Gradle: `implementation("com.signetsentry:signet-android:0.2.0")`.

Or include the `signet` module from the SDK download:

```kotlin
// settings.gradle.kts
include(":signet"); project(":signet").projectDir = file("path/to/android/signet")
// app/build.gradle.kts
dependencies { implementation(project(":signet")) }
```

## Collect a device profile

Add `app:com.your.package` to your public site key's allowed origins (or leave the list empty). Call `collect` off the main thread.

```kotlin
val signet = SignetClient(siteKey = "pk_live_...", appId = "com.your.package", timeoutMs = 3_000)
try {
    val sessionId = signet.collect(context)
    // Send sessionId to your server, which calls POST /v1/assess.
} catch (e: Exception) {
    // Carry on with your flow; a short timeout means it never waits long.
}
```

Options: `useDurableId` (default `true`) keeps a random device id in app storage, and `resetDurableId(context)` deletes it.
`integrityToken` adds a Play Integrity token; turn attestation on for your account too (`PUT /v1/attestation`).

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
- Model, OS version, screen size, locale and timezone
- Whether the app runs on an emulator or a rooted device
- Never: AAID, location, or anything the person types

Guide: https://signetsentry.com/sdks
