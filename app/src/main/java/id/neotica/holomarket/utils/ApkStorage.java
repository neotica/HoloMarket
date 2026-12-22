package id.neotica.holomarket.utils;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class ApkStorage {

    private static final String APK_DIR = "NeoStore";
    private static final String ANDROID_DIR = "Android";
    private static final String DATA_DIR = "data";
    private static final String FILES_DIR = "files";

    private ApkStorage() {
    }

    public static int sdkLevel() {
        try {
            return Integer.parseInt(android.os.Build.VERSION.SDK);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static File getDownloadDir(Context context) {
        if (context == null) {
            return null;
        }
        File dir;
        if (sdkLevel() < 23) {
            dir = legacyDir();
            if (!ensureWritableDir(dir)) {
                dir = internalFallbackDir(context);
                ensureWritableDir(dir);
            }
            return dir;
        }
        dir = appSpecificExternalDir(context);
        if (!ensureWritableDir(dir)) {
            dir = internalFallbackDir(context);
            ensureWritableDir(dir);
        }
        return dir;
    }

    public static File[] getReadRoots(Context context) {
        List<File> roots = new ArrayList<File>();
        if (context == null) {
            return roots.toArray(new File[0]);
        }
        addRoot(roots, appSpecificExternalDir(context));
        addRoot(roots, legacyDir());
        addRoot(roots, internalFallbackDir(context));
        return roots.toArray(new File[roots.size()]);
    }

    public static File findApkFile(Context context, String fileName) {
        if (context == null || !isSafeFileName(fileName)) {
            return null;
        }
        File[] roots = getReadRoots(context);
        for (int i = 0; i < roots.length; i++) {
            File root = roots[i];
            if (root == null || !root.isDirectory()) {
                continue;
            }
            File candidate = new File(root, fileName);
            if (!candidate.exists() || !candidate.isFile()) {
                continue;
            }
            if (isInsideRoot(root, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    static boolean isSafeFileName(String fileName) {
        if (fileName == null || fileName.length() == 0) {
            return false;
        }
        if (fileName.equals(".") || fileName.equals("..")) {
            return false;
        }
        if (fileName.indexOf('/') >= 0 || fileName.indexOf('\\') >= 0 || fileName.indexOf("..") >= 0) {
            return false;
        }
        return true;
    }

    public static boolean deleteQuietly(File file) {
        if (file == null) {
            return false;
        }
        try {
            return file.delete();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static File appSpecificExternalDir(Context context) {
        if (!isExternalMounted()) {
            return null;
        }
        try {
            File data = new File(new File(Environment.getExternalStorageDirectory(), ANDROID_DIR), DATA_DIR);
            File pkg = new File(data, context.getPackageName());
            return new File(new File(pkg, FILES_DIR), APK_DIR);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static File legacyDir() {
        if (!isExternalMounted()) {
            return null;
        }
        try {
            return new File(Environment.getExternalStorageDirectory(), APK_DIR);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static File internalFallbackDir(Context context) {
        try {
            return new File(context.getFilesDir(), APK_DIR);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isExternalMounted() {
        try {
            return Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean ensureWritableDir(File dir) {
        if (dir == null) {
            return false;
        }
        try {
            if (!dir.exists()) {
                dir.mkdirs();
            }
            return dir.isDirectory() && dir.canWrite();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void addRoot(List<File> roots, File root) {
        if (root == null) {
            return;
        }
        String path;
        try {
            path = root.getCanonicalPath();
        } catch (IOException ignored) {
            path = root.getAbsolutePath();
        }
        for (int i = 0; i < roots.size(); i++) {
            File existing = roots.get(i);
            String existingPath;
            try {
                existingPath = existing.getCanonicalPath();
            } catch (IOException ignored) {
                existingPath = existing.getAbsolutePath();
            }
            if (path.equals(existingPath)) {
                return;
            }
        }
        roots.add(root);
    }

    private static boolean isInsideRoot(File root, File candidate) {
        try {
            String rootPath = root.getCanonicalPath();
            String candidatePath = candidate.getCanonicalPath();
            return candidatePath.startsWith(rootPath + File.separator);
        } catch (Throwable ignored) {
            return false;
        }
    }
}
