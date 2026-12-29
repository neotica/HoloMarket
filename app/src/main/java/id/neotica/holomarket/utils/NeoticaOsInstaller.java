package id.neotica.holomarket.utils;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;

public final class NeoticaOsInstaller {

    public static final String NEOTICA_SETUP_PACKAGE = "id.neotica.setup";
    public static final String INSTALLER_SERVICE = "id.neotica.setup.InstallerService";
    public static final String ACTION_INSTALL_APK = "id.neotica.setup.action.INSTALL_APK";
    public static final String ACTION_INSTALL_RESULT = "id.neotica.setup.action.INSTALL_RESULT";
    public static final String EXTRA_APK_URI = "apk_uri";
    public static final String EXTRA_PACKAGE_NAME = "package_name";
    public static final String EXTRA_REPLACE = "replace";
    public static final String EXTRA_SUCCESS = "success";
    public static final String EXTRA_MESSAGE = "message";

    private NeoticaOsInstaller() {
    }

    public static boolean tryInstall(Context context, String packageName, String filePath) {
        if (context == null || packageName == null || packageName.length() == 0
                || filePath == null || filePath.length() == 0) {
            return false;
        }
        File file = new File(filePath);
        if (!file.exists()) {
            return false;
        }
        try {
            Uri uri = ApkFileProvider.uriForFileName(file.getName());
            Intent intent = new Intent(ACTION_INSTALL_APK);
            intent.setComponent(new ComponentName(NEOTICA_SETUP_PACKAGE, INSTALLER_SERVICE));
            intent.putExtra(EXTRA_APK_URI, uri.toString());
            intent.putExtra(EXTRA_PACKAGE_NAME, packageName);
            intent.putExtra(EXTRA_REPLACE, true);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                context.grantUriPermission(NEOTICA_SETUP_PACKAGE, uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Throwable ignored) {
            }
            ComponentName started = context.startService(intent);
            return started != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void handleResult(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        String packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME);
        if (packageName == null || packageName.length() == 0) {
            return;
        }
        boolean success = intent.getBooleanExtra(EXTRA_SUCCESS, false);
        if (success) {
            ApkCleanup.cleanup(context);
            return;
        }
        try {
            PendingApkStore.Entry entry = PendingApkStore.findByPackage(context, packageName);
            if (entry == null || entry.filePath == null || entry.filePath.length() == 0) {
                return;
            }
            File file = new File(entry.filePath);
            if (!file.exists()) {
                return;
            }
            Intent open = ApkIntentCompat.installerIntent(context, entry.filePath);
            context.startActivity(open);
        } catch (Throwable ignored) {
        }
    }
}
