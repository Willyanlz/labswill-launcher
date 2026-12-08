package com.gathin.tvhome;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.os.UserManager;

/**
 * Application entry point for installing the crash-loop watchdog and priming lightweight
 * background services (synthesized UI click sounds, periodic Immich sync, weekly update check).
 */
public final class TvHomeApp extends Application {
    private BroadcastReceiver unlockReceiver;
    private boolean initialized;

    @Override
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(new FontHook());
        // The Home accessibility service can start this process during Direct Boot.
        UserManager users = getSystemService(UserManager.class);
        if (users == null || users.isUserUnlocked()) {
            initializeAfterUnlock();
            return;
        }
        unlockReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                initializeAfterUnlock();
            }
        };
        IntentFilter unlock = new IntentFilter(Intent.ACTION_USER_UNLOCKED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(unlockReceiver, unlock, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(unlockReceiver, unlock);
        }
        if (users.isUserUnlocked()) initializeAfterUnlock();
    }

    void initializeAfterUnlock() {
        if (initialized) return;
        initialized = true;
        if (unlockReceiver != null) {
            unregisterReceiver(unlockReceiver);
            unlockReceiver = null;
        }
        FeaturePrefs.migrateLabsWill(this);
        // Restore critical toggles if Fire TV wiped app data after update/reboot.
        FeaturePrefs.restoreCriticalPrefsIfMissing(this);
        // Back up current explicit user choices so they survive future wipes.
        FeaturePrefs.backupCriticalPrefsIfVersionChanged(this);
        CrashWatchdog.install(this);
        // Stickman bridge: arm the persisted boot job so the bridge ensure re-runs once per
        // boot (Fire OS restores persisted jobs even when it skips BOOT_COMPLETED). The job
        // itself stays inert until the bridge was set up interactively once.
        try {
            com.gathin.tvhome.stickman.BootJob.schedule(this);
        } catch (Throwable ignored) {
        }
        UiClickSound.init(this);
        ExpressiveGlass.setHomeLiquidOpticsEnabled(FeaturePrefs.isHomeLiquidOpticsEnabled(this));
        ImmichSyncManager.scheduleIfEnabled(this);
        SelfUpdater.scheduleWeeklyIfEnabled(this);
    }

    /**
     * Gives every activity's LayoutInflater the theme's font (UiFont.install) before its onCreate inflates
     * anything. onActivityPreCreated runs on Android 10+; UiFont installs nothing under the default font.
     */
    private static final class FontHook implements ActivityLifecycleCallbacks {
        @Override
        public void onActivityPreCreated(Activity activity, Bundle savedInstanceState) {
            UiFont.install(activity.getLayoutInflater(), activity);
        }

        @Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
        @Override public void onActivityStarted(Activity activity) {}
        @Override public void onActivityResumed(Activity activity) {}
        @Override public void onActivityPaused(Activity activity) {}
        @Override public void onActivityStopped(Activity activity) {}
        @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
        @Override public void onActivityDestroyed(Activity activity) {}
    }
}
