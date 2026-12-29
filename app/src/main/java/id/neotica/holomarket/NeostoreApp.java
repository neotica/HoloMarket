package id.neotica.holomarket;

import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import com.nostra13.universalimageloader.core.DisplayImageOptions;
import com.nostra13.universalimageloader.core.ImageLoader;
import com.nostra13.universalimageloader.core.ImageLoaderConfiguration;

import id.neotica.holomarket.utils.ApkCleanup;
import id.neotica.holomarket.utils.CrashCatcher;
import id.neotica.holomarket.utils.NeoticaOsAccountSync;
import id.neotica.holomarket.utils.NeoticaOsInstaller;

/**
 * Created by ryomartin on 08/04/26.
 */

public class NeostoreApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        CrashCatcher.init(this);
        NeoticaOsAccountSync.bootstrapIfNeeded(this);
        ApkCleanup.cleanup(this);

        IntentFilter packageFilter = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        packageFilter.addAction("android.intent.action.PACKAGE_REPLACED");
        packageFilter.addDataScheme("package");
        registerReceiver(new ApkInstallReceiver(), packageFilter);

        IntentFilter installResultFilter = new IntentFilter(NeoticaOsInstaller.ACTION_INSTALL_RESULT);
        registerReceiver(new NeoticaInstallResultReceiver(), installResultFilter);

        DisplayImageOptions defaultOptions = new DisplayImageOptions.Builder()
                .cacheInMemory()
                .cacheOnDisc()
                .showStubImage(android.R.drawable.ic_menu_gallery)
                .showImageForEmptyUri(android.R.drawable.sym_def_app_icon)
                .showImageOnFail(android.R.drawable.ic_delete)
                .build();

        ImageLoaderConfiguration config = new ImageLoaderConfiguration.Builder(getApplicationContext())
                .defaultDisplayImageOptions(defaultOptions)
                .threadPoolSize(3)
                .build();

        ImageLoader.getInstance().init(config);
    }

    private static class ApkInstallReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            ApkCleanup.cleanup(context);
        }
    }

    private static class NeoticaInstallResultReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            NeoticaOsInstaller.handleResult(context, intent);
        }
    }
}