package id.neotica.holomarket.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class PendingApkStore {

    public static final long TTL_MS = 24L * 60L * 60L * 1000L;

    private static final String PREF_NAME = "NeostorePendingApks";
    private static final String KEY_ENTRIES = "entries";

    public static final class Entry {
        public final String packageName;
        public final int versionCode;
        public final String fileName;
        public final String filePath;
        public final long timestamp;

        public Entry(String packageName, int versionCode, String fileName,
                     String filePath, long timestamp) {
            this.packageName = packageName;
            this.versionCode = versionCode;
            this.fileName = fileName;
            this.filePath = filePath;
            this.timestamp = timestamp;
        }
    }

    private PendingApkStore() {
    }

    public static void add(Context context, String packageName, int versionCode, String filePath) {
        if (context == null || packageName == null || packageName.length() == 0
                || filePath == null || filePath.length() == 0) {
            return;
        }
        String fileName = new File(filePath).getName();
        List<Entry> entries = getAll(context);
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (filePath.equals(entry.filePath) || fileName.equals(entry.fileName)) {
                entries.remove(i);
            }
        }
        entries.add(new Entry(packageName, versionCode, fileName, filePath,
                System.currentTimeMillis()));
        save(context, entries);
    }

    public static List<Entry> getAll(Context context) {
        List<Entry> entries = new ArrayList<Entry>();
        if (context == null) {
            return entries;
        }
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
            String json = prefs.getString(KEY_ENTRIES, "[]");
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) {
                    continue;
                }
                String pkg = object.optString("package", "");
                String fileName = object.optString("file_name", "");
                String filePath = object.optString("file_path", "");
                if (pkg.length() == 0 || filePath.length() == 0) {
                    continue;
                }
                entries.add(new Entry(pkg, object.optInt("version_code", 0), fileName,
                        filePath, object.optLong("timestamp", 0L)));
            }
        } catch (Throwable ignored) {
        }
        return entries;
    }

    public static void remove(Context context, Entry target) {
        if (context == null || target == null) {
            return;
        }
        List<Entry> entries = getAll(context);
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry entry = entries.get(i);
            if (target.filePath.equals(entry.filePath) && target.fileName.equals(entry.fileName)) {
                entries.remove(i);
            }
        }
        save(context, entries);
    }

    public static void removeByFilePath(Context context, String filePath) {
        if (context == null || filePath == null) {
            return;
        }
        List<Entry> entries = getAll(context);
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (filePath.equals(entries.get(i).filePath)) {
                entries.remove(i);
            }
        }
        save(context, entries);
    }

    public static Entry findByPackage(Context context, String packageName) {
        if (context == null || packageName == null) {
            return null;
        }
        List<Entry> entries = getAll(context);
        for (int i = 0; i < entries.size(); i++) {
            if (packageName.equals(entries.get(i).packageName)) {
                return entries.get(i);
            }
        }
        return null;
    }

    public static void clear(Context context) {
        if (context == null) {
            return;
        }
        try {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit().remove(KEY_ENTRIES).commit();
        } catch (Throwable ignored) {
        }
    }

    private static void save(Context context, List<Entry> entries) {
        try {
            JSONArray array = new JSONArray();
            for (int i = 0; i < entries.size(); i++) {
                Entry entry = entries.get(i);
                JSONObject object = new JSONObject();
                object.put("package", entry.packageName);
                object.put("version_code", entry.versionCode);
                object.put("file_name", entry.fileName);
                object.put("file_path", entry.filePath);
                object.put("timestamp", entry.timestamp);
                array.put(object);
            }
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    .edit().putString(KEY_ENTRIES, array.toString()).commit();
        } catch (Throwable ignored) {
        }
    }
}
