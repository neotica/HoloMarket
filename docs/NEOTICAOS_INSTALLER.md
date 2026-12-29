# NeoticaOS Silent Installer Integration

HoloMarket can install APKs silently on NeoticaOS when `NeoticaSetup` exposes a privileged installer service. This guide is for the `neotica-systems/NeoticaOS` repository.

Applies to **Android 1.6 (API 4)** and **Android 2.2 (API 8)**. Do not use `PackageInstaller` or package-installer sessions; those APIs require Android 5.0 (API 21) or newer.

## Contract

- **Authority / provider:** HoloMarket serves APKs from `content://id.neotica.holomarket.files/apk/<file>.apk`
- **Install request component:** `id.neotica.setup/.InstallerService`
  - package: `id.neotica.setup`
  - class: `id.neotica.setup.InstallerService`
- **Install request action:** `id.neotica.setup.action.INSTALL_APK`
- **Request extras:**
  - `apk_uri` (`String`): content URI of the APK
  - `package_name` (`String`): expected package name
  - `replace` (`boolean`): `true` to update an existing app
- **Request flag:** `FLAG_GRANT_READ_URI_PERMISSION`
- **Result broadcast action:** `id.neotica.setup.action.INSTALL_RESULT`
  - `package_name` (`String`)
  - `success` (`boolean`)
  - `message` (`String`, optional)

## 1. Permission

In `NeoticaSetup`'s `AndroidManifest.xml`:

```xml
<permission
    android:name="id.neotica.permission.INSTALL_APPS"
    android:protectionLevel="signatureOrSystem" />

<uses-permission android:name="android.permission.INSTALL_PACKAGES" />
```

`NeoticaSetup` must actually hold `android.permission.INSTALL_PACKAGES` (platform-signed or explicitly granted by NeoticaOS). Without that permission, silent installation is not possible.

HoloMarket is installed as a system app and declares:

```xml
<uses-permission android:name="id.neotica.permission.INSTALL_APPS" />
```

With `signatureOrSystem`, HoloMarket is granted the permission automatically; stock Android ignores the unknown permission.

## 2. Service declaration

```xml
<service
    android:name=".InstallerService"
    android:exported="true"
    android:permission="id.neotica.permission.INSTALL_APPS" />
```

## 3. InstallerService implementation

The service must:

1. Verify the caller has `id.neotica.permission.INSTALL_APPS`.
2. Validate the action is `id.neotica.setup.action.INSTALL_APK`.
3. Validate `package_name` and `apk_uri`.
4. Open the APK with `ContentResolver.openInputStream(uri)` (API 1-safe).
5. Copy it to a private temporary file under `NeoticaSetup` storage.
6. Verify the APK package name with `PackageManager.getPackageArchiveInfo(...)`; reject mismatches.
7. Install silently with `replace` semantics. Do **not** launch `Intent.ACTION_VIEW` or the system package installer.
8. Broadcast `id.neotica.setup.action.INSTALL_RESULT` with `package_name`, `success`, and optional `message`.
9. Delete the temporary file and call `stopSelf()`.

### Android 1.6 / 2.2 compatibility

- Implement **both** entry points and delegate to one handler:
  - `onStart(Intent intent, int startId)` — used by Android 1.6 (API 4)
  - `onStartCommand(Intent intent, int flags, int startId)` — used by Android 2.2 (API 8)
- Run the installation on a worker thread; do not block the service main thread.
- There is no `PackageInstaller` on API 4/8.
- With `INSTALL_PACKAGES` granted, invoke the privileged install path. On API 4/8 this can be `pm install -r <path>` via `Runtime.exec` (run as the NeoticaSetup process UID holding `INSTALL_PACKAGES`), or an equivalent NeoticaOS platform-internal install method. If the app UID cannot invoke `pm` on your build, expose a privileged NeoticaOS helper/daemon instead of showing the user installer.
- A signature mismatch on update must fail and be reported as failure.

## 4. HoloMarket behavior

- HoloMarket automatically attempts this service before the root/system installer.
- It sends the APK content URI from `ApkFileProvider` with `FLAG_GRANT_READ_URI_PERMISSION`.
- It stores a pending-install record before starting the service.
- On success, the existing package-added receiver/cleanup deletes the APK.
- On missing service, permission failure, or reported failure, HoloMarket falls back to root auto-install (if enabled) or the normal user-confirmed installer.
- Stock Android has no `NeoticaSetup` service and keeps existing behavior.

## 5. Testing checklist

Test on both Android 1.6 and Android 2.2 NeoticaOS builds:

- [ ] `NeoticaSetup` holds `INSTALL_PACKAGES` and the service is granted `id.neotica.permission.INSTALL_APPS` to HoloMarket.
- [ ] New app download installs with **no installer confirmation dialog**.
- [ ] Update of an installed app installs silently with replace semantics.
- [ ] Failure (bad APK / signature mismatch / missing permission) reports failure and falls back cleanly.
- [ ] HoloMarket deletes the downloaded APK after install.
- [ ] Stock Android without `NeoticaSetup` still uses the normal installer.
