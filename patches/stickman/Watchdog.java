package com.gathin.tvhome.stickman;

import android.content.Context;
import android.util.Log;

import com.gathin.tvhome.stickman.core.Liveness;

import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Restarts the daemons when they are gone (see core/Liveness for why they can vanish). Asks stickd on its loopback
 * port, off the main thread; no answer re-runs the ensure script through the bridge as a background
 * run (so another connected VPN is never displaced). Cheap enough for every periodic job and Bluetooth reconnect.
 *
 * Ported from MohamedNofal/stickman (MIT). Stage 1 ported it unwired; Stage 2 wires it into
 * BootJob's quick job and BootReceiver's Bluetooth ACL_CONNECTED branch, as the original does.
 * The extra setupComplete gate (not in the original) keeps a never-configured bridge from
 * ever taking the VPN on a timer. Stage 3 restored the remapd half of Liveness.needsEnsure;
 * the matching failure-reset gate lives in BridgeWorker (a build without the remapd binary
 * never counts remapd=down against the backoff).
 */
final class Watchdog {
    private Watchdog() {}

    private static volatile long lastAt;

    /** done (may be null) always runs, when the check is over: callers hold their receiver / job alive until then. */
    static void check(Context ctx, final String why, final Runnable done) {
        final Context c = ctx.getApplicationContext();
        long now = System.currentTimeMillis();
        if (!BridgeStore.enabled(c) || !BridgeStore.setupComplete(c) || Bridge.busy || now - lastAt < 20_000L || now - BridgeStore.lastEnsureAt(c) < 30_000L) {
            if (done != null) done.run();   // off, not set up, busy, just checked or just ensured
            return;
        }
        lastAt = now;
        Thread t = new Thread(() -> {
            try {
                String reply = ask();
                if (!Liveness.needsEnsure(reply)) return;
                // the user may have switched the bridge off, or opened it, while we were asking
                if (!BridgeStore.enabled(c) || Bridge.busy) return;
                long t2 = System.currentTimeMillis();
                long last = BridgeStore.watchdogAt(c);   // persisted: the limit must survive this process being reclaimed
                int failed = BridgeStore.watchdogFails(c);   // restarts since the last one that worked (BridgeWorker resets it)
                if (last != 0 && t2 >= last && t2 - last < Liveness.retryGapMs(failed)) { Log.i("LabsWill", "watchdog (" + why + "): still no answer, waiting before another try"); return; }
                BridgeStore.setWatchdogAt(c, t2);
                BridgeStore.setWatchdogFails(c, failed + 1);   // counted as failed until the setup reports the bridge up
                Log.i("LabsWill", "watchdog (" + why + "): daemons not running (" + reply + ") -> ensuring");
                Bridge.run(c, Ensure.MARKER, true);
            } finally {
                if (done != null) done.run();
            }
        }, "labswill-watchdog");
        t.setDaemon(true);
        t.start();
    }

    /** stickd's answer line, or null. Two tries: right after a wake-up the first connect can be slow. */
    static String ask() {
        for (int i = 0; i < 2; i++) {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress("127.0.0.1", Liveness.PORT), 1500);
                s.setSoTimeout(1500);
                byte[] b = new byte[64];   // one short line; never read without a bound
                int n = s.getInputStream().read(b);
                if (n > 0) return new String(b, 0, n, "US-ASCII").split("\n")[0].trim();
            } catch (Exception ignored) { }
            try { Thread.sleep(400); } catch (InterruptedException e) { return null; }
        }
        return null;
    }
}
