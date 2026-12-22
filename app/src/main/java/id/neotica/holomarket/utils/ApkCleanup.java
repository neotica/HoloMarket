package id.neotica.holomarket.utils;

import android.content.Context;
import android.content.pm.PackageInfo;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import id.neotica.holomarket.feature.downloads.service.DownloadService;

public final class ApkCleanup {

    private ApkCleanup() {
    }

    public static void cleanup(Context context) {
        if (context == null) {
            return;
        }
        try {
            long now = System.currentTimeMillis();
            List<PendingApkStore.Entry> pending = PendingApkStore.getAll(context);
            Set<String> keep = new HashSet<String>();
            for (int i = 0; i < pending.size(); i++) {
                PendingApkStore.Entry entry = pending.get(i);
                File file = resolveEntryFile(context, entry);
                if (file == null || !file.exists()) {
                    PendingApkStore.remove(context, entry);
                    DownloadService.cancelCompleteNotification(context, entry.packageName);
                    continue;
                }
                String path = file.getAbsolutePath();
                if (DownloadService.isFileActive(path)) {
                    keep.add(path);
                    continue;
                }
                boolean installed = isInstalled(context, entry.packageName, entry.versionCode);
                boolean expired = now - entry.timestamp >= PendingApkStore.TTL_MS;
                if (installed || expired) {
                    ApkStorage.deleteQuietly(file);
                    PendingApkStore.remove(context, entry);
                    DownloadService.cancelCompleteNotification(context, entry.packageName);
                } else {
                    keep.add(path);
                }
            }

            File[] roots = ApkStorage.getReadRoots(context);
            Set<String> seen = new HashSet<String>();
            for (int i = 0; i < roots.length; i++) {
                File root = roots[i];
                if (root == null || !root.isDirectory()) {
                    continue;
                }
                File[] files = root.listFiles();
                if (files == null) {
                    continue;
                }
                for (int j = 0; j < files.length; j++) {
                    File file = files[j];
                    if (file == null || !file.isFile()) {
                        continue;
                    }
                    String path = file.getAbsolutePath();
                    if (!seen.add(path)) {
                        continue;
                    }
                    if (keep.contains(path) || DownloadService.isFileActive(path)) {
                        continue;
                    }
                    if (now - file.lastModified() >= PendingApkStore.TTL_MS) {
                        ApkStorage.deleteQuietly(file);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void clearDownloads(Context context) {
        if (context == null) {
            return;
        }
        try {
            List<PendingApkStore.Entry> pending = PendingApkStore.getAll(context);
            for (int i = 0; i < pending.size(); i++) {
                DownloadService.cancelCompleteNotification(context, pending.get(i).packageName);
            }
            File[] roots = ApkStorage.getReadRoots(context);
            Set<String> seen = new HashSet<String>();
            for (int i = 0; i < roots.length; i++) {
                File root = roots[i];
                if (root == null || !root.isDirectory()) {
                    continue;
                }
                File[] files = root.listFiles();
                if (files == null) {
                    continue;
                }
                for (int j = 0; j < files.length; j++) {
                    File file = files[j];
                    if (file == null || !file.isFile()) {
                        continue;
                    }
                    String path = file.getAbsolutePath();
                    if (!seen.add(path) || DownloadService.isFileActive(path)) {
                        continue;
                    }
                    ApkStorage.deleteQuietly(file);
                }
            }
            PendingApkStore.clear(context);
        } catch (Throwable ignored) {
        }
    }

    public static long downloadSize(Context context) {
        if (context == null) {
            return 0L;
        }
        long total = 0L;
        try {
            File[] roots = ApkStorage.getReadRoots(context);
            Set<String> seen = new HashSet<String>();
            for (int i = 0; i < roots.length; i++) {
                File root = roots[i];
                if (root == null || !root.isDirectory()) {
                    continue;
                }
                File[] files = root.listFiles();
                if (files == null) {
                    continue;
                }
                for (int j = 0; j < files.length; j++) {
                    File file = files[j];
                    if (file == null || !file.isFile()) {
                        continue;
                    }
                    if (seen.add(file.getAbsolutePath())) {
                        total += file.length();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return total;
    }

    private static File resolveEntryFile(Context context, PendingApkStore.Entry entry) {
        if (entry.filePath != null && entry.filePath.length() > 0) {
            File file = new File(entry.filePath);
            if (file.exists() && file.isFile()) {
                return file;
            }
        }
        if (entry.fileName != null && entry.fileName.length() > 0) {
            return ApkStorage.findApkFile(context, entry.fileName);
        }
        return null;
    }

    private static boolean isInstalled(Context context, String packageName, int expectedVersion) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(packageName, 0);
            if (info == null) {
                return false;
            }
            if (expectedVersion <= 0) {
                return true;
            }
            return info.versionCode >= expectedVersion;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
