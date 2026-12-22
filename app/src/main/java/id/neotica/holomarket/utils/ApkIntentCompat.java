package id.neotica.holomarket.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;
import java.lang.reflect.Method;

public final class ApkIntentCompat {

    private static final String APK_MIME = "application/vnd.android.package-archive";

    private ApkIntentCompat() {
    }

    public static Intent installerIntent(Context context, String filePath) {
        Intent open = new Intent(Intent.ACTION_VIEW);
        File file = filePath == null ? null : new File(filePath);
        if (file != null) {
            if (ApkStorage.sdkLevel() >= 24) {
                Uri uri = ApkFileProvider.uriForFileName(file.getName());
                open.setDataAndType(uri, APK_MIME);
                open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    Class<?> helper = Class.forName("id.neotica.holomarket.utils.ApkIntentClipData");
                    Method attach = helper.getDeclaredMethod("attach", Context.class, Intent.class, Uri.class);
                    attach.invoke(null, context, open, uri);
                } catch (Throwable ignored) {
                }
            } else {
                open.setDataAndType(Uri.fromFile(file), APK_MIME);
            }
        }
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return open;
    }
}
