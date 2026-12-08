package com.gathin.tvhome.stickman;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.gathin.tvhome.stickman.core.BootActions;

/**
 * Re-runs the bridge ensure right after boot, and always after an app update.
 * (Only delivered if the app isn't in the force-stopped state.) The receiver is exported for
 * the system boot broadcasts; explicit broadcasts with any other action are ignored.
 *
 * Ported from MohamedNofal/stickman (MIT). Stage 1 difference, kept in Stage 2: the ensure
 * only runs once the bridge was set up interactively at least once
 * ({@link BridgeStore#setupComplete}) — a fresh install must never take the VPN or trigger an
 * ADB prompt from a boot broadcast. Stage 2 restores the Bluetooth-reconnect watchdog check
 * (Watchdog.check gates on setupComplete itself, so it is safe on a fresh install too).
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i == null ? null : i.getAction();
        Log.i("LabsWill", "boot broadcast: " + a);
        // the remote (or any Bluetooth device) reconnected, typically after standby: a cheap moment to check the daemons
        if ("android.bluetooth.device.action.ACL_CONNECTED".equals(a)) {
            final PendingResult pr = goAsync();   // keep the process until the check (2-4 s at most) is done
            Watchdog.check(c, "bluetooth", pr::finish);
            return;
        }
        if (!BootActions.accepted(a)) return;
        BootJob.schedule(c);
        // an update replaced the APK: a failed re-ensure must be retried like a failed boot start
        if (BootActions.MY_PACKAGE_REPLACED.equals(a)) BridgeStore.clearEnsured(c);
        if (BridgeStore.enabled(c) && BridgeStore.setupComplete(c)
                && BootActions.shouldEnsure(a, BridgeStore.ensuredThisBoot(c)))
            Bridge.run(c.getApplicationContext(), Ensure.MARKER, true);
    }
}
