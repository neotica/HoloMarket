package id.neotica.holomarket.utils;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

final class ApkIntentClipData {

    private ApkIntentClipData() {
    }

    static void attach(Context context, Intent intent, Uri uri) {
        ClipData clipData = ClipData.newUri(context.getContentResolver(), "apk", uri);
        intent.setClipData(clipData);
    }
}
