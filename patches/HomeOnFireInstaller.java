package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

final class HomeOnFireInstaller {

    static final String PACKAGE_NAME = "io.github.toolicious.homeonfire";

    private HomeOnFireInstaller() { }

    static void maybeOfferFirstRun(Activity activity) {
        if (!FeaturePrefs.isAmazonFireTv(activity)
                || SelfUpdater.isHomeOnFireInstalled(activity)
                || (FeaturePrefs.isHomeRedirectEnabled(activity) && HomeKeyService.isServiceRunning())
                || FeaturePrefs.hasShownHomeOnFireOffer(activity)) {
            return;
        }
        activity.getWindow().getDecorView().postDelayed(() -> {
            if (activity.isFinishing() || activity.isDestroyed()
                    || !activity.hasWindowFocus()
                    || SelfUpdater.isHomeOnFireInstalled(activity)
                    || (FeaturePrefs.isHomeRedirectEnabled(activity) && HomeKeyService.isServiceRunning())
                    || FeaturePrefs.hasShownHomeOnFireOffer(activity)) {
                return;
            }
            FeaturePrefs.setHomeOnFireOfferShown(activity, true);
            showOffer(activity);
        }, 900L);
    }

    static void showOffer(Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        new AlertDialog.Builder(activity)
                .setTitle(R.string.fs_home_on_fire_title)
                .setMessage(R.string.fs_home_on_fire_message)
                .setPositiveButton(R.string.fs_home_on_fire_install, (dialog, which) -> install(activity))
                .setNegativeButton(R.string.fs_cancel, null)
                .show();
    }

    static void openInstalled(Activity activity) {
        Intent launch = activity.getPackageManager().getLaunchIntentForPackage(PACKAGE_NAME);
        if (launch == null) {
            Toast.makeText(activity, R.string.fs_home_on_fire_open_failed, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            activity.startActivity(launch);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, R.string.fs_home_on_fire_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    private static void install(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.fs_home_on_fire_allow_title)
                    .setMessage(R.string.fs_home_on_fire_allow_message)
                    .setPositiveButton(R.string.fs_home_on_fire_allow_button, (dialog, which) -> {
                        try {
                            Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + activity.getPackageName()));
                            activity.startActivity(settings);
                        } catch (ActivityNotFoundException e) {
                            Toast.makeText(activity, R.string.not_available, Toast.LENGTH_LONG).show();
                        }
                    })
                    .setNegativeButton(R.string.fs_cancel, null)
                    .show();
            return;
        }

        Toast.makeText(activity, R.string.fs_updates_downloading, Toast.LENGTH_SHORT).show();
        SelfUpdater.installHomeOnFire(activity, (launchedInstaller, error) -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (error != null) {
                Toast.makeText(activity,
                        activity.getString(R.string.fs_home_on_fire_install_failed, error),
                        Toast.LENGTH_LONG).show();
            } else if (launchedInstaller) {
                Toast.makeText(activity, R.string.fs_home_on_fire_install_started, Toast.LENGTH_LONG).show();
            }
        });
    }
}
