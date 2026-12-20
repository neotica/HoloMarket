# HoloMarket External Intent API

HoloMarket exposes a public intent API that lets other Android apps open **My Apps** and optionally jump directly to an app's detail page. A typical use case is an in-app **"Check for update"** button that opens the calling app's own page in HoloMarket.

This document is the contract for consuming apps. It describes only the supported public API; do not rely on HoloMarket's internal activity names or extras.

## Availability

- **Provider app:** HoloMarket (`id.neotica.holomarket`)
- **Introduced in:** HoloMarket `1.6.0`
- **Caller requirement:** No permissions are required in the calling app.
- **Result:** One-way API. HoloMarket does not return a result; use `startActivity()`, not `startActivityForResult()`.

## API surface

| Mechanism | Value |
|---|---|
| Deep link | `holomarket://my-apps?package=<packageName>` |
| Action | `id.neotica.holomarket.action.OPEN_MY_APPS` |
| Action extra | `package` (`String`, optional) |
| Deep link query parameter | `package` (optional, URL-encoded) |

The `package` value should be the calling app's package name, usually obtained from `getPackageName()`.

## Parameters

| Name | Type | Required | Description |
|---|---|---|---|
| `package` | `String` | No | Package name of the app to show. When provided, HoloMarket opens My Apps and then that app's detail page on top. When omitted, HoloMarket opens My Apps only. |

For deep links, URL-encode the package value with `Uri.encode(packageName)`. HoloMarket decodes it automatically.

## Behavior contract

| User state | `package` supplied | Result |
|---|---|---|
| Logged in | Yes | My Apps → App Detail for that package |
| Logged in | No | My Apps |
| Logged out | Yes | Login → My Apps → App Detail after successful login |
| Logged out | No | Login → My Apps after successful login |
| Login canceled | Any | Returns to the calling app |
| HoloMarket not installed | Any | Caller receives `ActivityNotFoundException` |
| Package not in HoloMarket catalog | Yes | App Detail shows its normal not-found/error state; My Apps remains underneath |

### Back stack

When a package is supplied and the user is logged in:

```
Caller app  ->  My Apps  ->  App Detail
```

Pressing Back from App Detail returns to My Apps; pressing Back again returns to the calling app.

If the user must log in first, the login screen is removed after success, leaving the same My Apps → App Detail stack.

### No package

Omitting `package` opens My Apps only. This works with either the deep link (`holomarket://my-apps`) or the action with no extra.

## Authentication

My Apps requires a logged-in HoloMarket account.

- HoloMarket handles authentication itself; the calling app does not pass tokens or credentials.
- Logged-out users are sent to HoloMarket's login screen first, then continue to the requested destination.
- If the user cancels login, they return to the calling app.

## Calling from another app

Choose either the deep link or the action. Both are supported; the deep link is convenient for links and `adb`, while the action is convenient for direct app-to-app integration.

### Java — deep link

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

### Java — action

```java
import android.content.ActivityNotFoundException;
import android.content.Intent;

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

### Kotlin — deep link

```kotlin
val targetPackage = packageName // inside an Activity; use context.packageName elsewhere
val uri = Uri.parse("holomarket://my-apps?package=" + Uri.encode(targetPackage))
val intent = Intent(Intent.ACTION_VIEW, uri).apply {
    // Optional on API 4+: setPackage("id.neotica.holomarket")
}

try {
    startActivity(intent)
} catch (e: ActivityNotFoundException) {
    // HoloMarket is not installed; show your own fallback.
}
```

### Kotlin — action

```kotlin
val targetPackage = packageName // inside an Activity; use context.packageName elsewhere
val intent = Intent("id.neotica.holomarket.action.OPEN_MY_APPS").apply {
    putExtra("package", targetPackage)
    // Optional on API 4+: setPackage("id.neotica.holomarket")
}

try {
    startActivity(intent)
} catch (e: ActivityNotFoundException) {
    // HoloMarket is not installed; show your own fallback.
}
```

### Launching from a non-Activity context

If you start the intent from a `Service`, `BroadcastReceiver`, or other non-Activity context, add `FLAG_ACTIVITY_NEW_TASK` (available from API 1):

```java
intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
```

From an `Activity`, omit that flag so Back returns to the calling app.

### Old Android versions

- `Intent.setPackage(String)` was added in **API 4**. If the calling app must run on API 3 (Android 1.5), omit it; the custom scheme or action resolves implicitly.
- `Uri.encode(String)` and `FLAG_ACTIVITY_NEW_TASK` are available from **API 1**.
- HoloMarket supports receiving these intents on Android 1.5 (API 3) and newer.

## Error handling

- Always wrap `startActivity()` in `try/catch (ActivityNotFoundException)` and provide your own fallback when HoloMarket is not installed.
- HoloMarket does not validate that the supplied package is your own app; it simply looks up that package in its catalog.
- There is no callback or return value from the intent. Do not rely on HoloMarket returning data to the caller.
- If the user cancels login, your app resumes normally; no error is delivered.

## Compatibility and versioning

- The documented deep link and action are the supported public API. Do not launch HoloMarket's internal activities by class name.
- `holomarket://my-apps` and `id.neotica.holomarket.action.OPEN_MY_APPS` are stable entry points introduced in `1.6.0`.
- Future changes will be additive; existing parameters and behavior are intended to remain compatible.
- The `package` parameter is optional; sending it with no value is treated as no package.

## Integration testing

Use these commands to verify the integration against an installed HoloMarket:

Deep link with a package:

```sh
adb shell am start -a android.intent.action.VIEW \
  -d "holomarket://my-apps?package=com.example.app"
```

Action with a package:

```sh
adb shell am start -a id.neotica.holomarket.action.OPEN_MY_APPS \
  --es package com.example.app
```

My Apps only:

```sh
adb shell am start -a android.intent.action.VIEW \
  -d "holomarket://my-apps"
```

Test at least these cases:

- Logged in, with package → App Detail opens; Back → My Apps; Back → caller.
- Logged out, with package → Login → App Detail; Back → My Apps; Back → caller.
- Logged in/out without package → My Apps (after login if needed).
- HoloMarket not installed → your `ActivityNotFoundException` fallback runs.
