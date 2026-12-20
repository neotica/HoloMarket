# HoloMarket App Intents

HoloMarket exposes a public entry point for other Android apps to open **My Apps** and optionally jump directly to an app's detail page. This is intended for use cases such as an in-app **"Check for update"** button that opens the calling app's own page in HoloMarket.

Introduced in HoloMarket **v1.6.0** (`id.neotica.holomarket`).

## Entry points

| Mechanism | Value |
|---|---|
| Deep link | `holomarket://my-apps?package=<packageName>` |
| Action | `id.neotica.holomarket.action.OPEN_MY_APPS` |
| Action extra | `package` (`String`, optional) |

### With `package`

HoloMarket opens the **My Apps** screen and immediately opens the **App Detail** page for that package on top of it.

Back stack:

```
Caller app  ->  My Apps  ->  App Detail
```

Pressing Back from App Detail returns to My Apps; pressing Back again returns to the caller app.

### Without `package`

HoloMarket opens **My Apps** only.

## Authentication

My Apps requires a logged-in HoloMarket account.

- If the user is logged in, HoloMarket opens the requested screen directly.
- If the user is logged out, HoloMarket opens the login screen first. After a successful login, it continues to My Apps (and then App Detail when a package was provided).
- If the user cancels login, they return to the calling app.
- The calling app does not need to pass a token or know anything about HoloMarket's session.

## Calling from another app

### Deep link

```java
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;

String packageName = getPackageName();

Intent intent = new Intent(
        Intent.ACTION_VIEW,
        Uri.parse("holomarket://my-apps?package=" + Uri.encode(packageName))
);

// Optional on API 4+: target HoloMarket explicitly.
// intent.setPackage("id.neotica.holomarket");

try {
    startActivity(intent);
} catch (ActivityNotFoundException e) {
    // HoloMarket is not installed; show your own fallback.
}
```

### Action

```java
Intent intent = new Intent("id.neotica.holomarket.action.OPEN_MY_APPS");
intent.putExtra("package", getPackageName());

// Optional on API 4+: target HoloMarket explicitly.
// intent.setPackage("id.neotica.holomarket");

try {
    startActivity(intent);
} catch (ActivityNotFoundException e) {
    // HoloMarket is not installed; show your own fallback.
}
```

### Notes for old Android versions

- `Intent.setPackage(String)` was added in **API 4**. If the calling app must run on API 3 (Android 1.5), omit it; the custom scheme/action resolves implicitly.
- `Uri.encode(String)` and `FLAG_ACTIVITY_NEW_TASK` are available from **API 1**.
- If you start the intent from a non-Activity context (for example a `Service`), add:

```java
intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
```

## Behavior details

- The package name is URL-encoded in the deep link and decoded by HoloMarket.
- If the package is not present in the HoloMarket catalog, App Detail will show its normal not-found/error state; My Apps remains underneath.
- A deep link/action without `package` always opens My Apps.
- HoloMarket's own download notifications use the same My Apps → App Detail stack and also require login.
- Only My Apps is exported as the public entry point; App Detail is not exported directly.

## Testing with adb

Deep link:

```sh
adb shell am start -a android.intent.action.VIEW \
  -d "holomarket://my-apps?package=com.example.app"
```

Action:

```sh
adb shell am start -a id.neotica.holomarket.action.OPEN_MY_APPS \
  --es package com.example.app
```

My Apps only:

```sh
adb shell am start -a android.intent.action.VIEW \
  -d "holomarket://my-apps"
```
