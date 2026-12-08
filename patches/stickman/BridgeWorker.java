package com.gathin.tvhome.stickman;

import android.os.ParcelFileDescriptor;
import android.util.Log;

import com.gathin.tvhome.stickman.core.EnsureScript;
import com.gathin.tvhome.stickman.core.Trouble;

import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * VPN up -> userspace TCP to adbd -> adb auth -> run queued shell commands -> VPN down.
 *
 * Ported from MohamedNofal/stickman (MIT). Port changes: state lives in {@link BridgeStore};
 * the toybox PATH prefix comes from {@link EnsureScript}; a fully drained queue marks the
 * bridge as proven ({@code BridgeStore.setupComplete}), which is what the silent operations
 * gate on. Stage 3 restored the first-connect remap import (below).
 */
public class BridgeWorker implements Runnable {
    static final String TAG = "LabsWill";
    final BridgeService svc;

    public BridgeWorker(BridgeService svc) { this.svc = svc; }

    public void run() {
        Bridge.busy = true;
        ParcelFileDescriptor tun = null;
        TunReader reader = null;
        Thread rt = null;
        MiniTcp tcp = null;
        String result = "";
        try {
            boolean wide = BridgeStore.wideVpn(svc), wideUsed = false;
            boolean first = true;
            for (;;) {
                // the wide retry never prepares again: another VPN that took over meanwhile keeps the VPN
                if (!first && BridgeService.revoked) throw new java.io.IOException("vpn taken before the retry");
                tun = svc.establishTun(wide, first);
                first = false;
                if (tun == null) throw new Exception(BridgeService.revoked ? "vpn taken"
                    : "VPN não permitida: abra o LabsWill Launcher e aceite o pedido de VPN dele");
                tcp = new MiniTcp(new FileInputStream(tun.getFileDescriptor()), new FileOutputStream(tun.getFileDescriptor()), 5555);
                BridgeService.activeTcp = tcp;
                if (BridgeService.revoked) tcp.abort();   // revoked between establish and here
                reader = new TunReader(tcp, tun.getFileDescriptor());
                rt = new Thread(reader, "tunreader"); rt.setDaemon(true); rt.start();
                try {
                    tcp.connect();
                    wideUsed = wide;
                    break;
                } catch (java.io.IOException e) {
                    // Silence (not a refusal) means something listens on 5555 but its answer never came back through
                    // our VPN: adbd runs as another uid than shell (see establishTun). Try once more for every uid.
                    if (wide || BridgeService.revoked || !String.valueOf(e.getMessage()).startsWith("no SYN-ACK")) throw e;
                    Log.i(TAG, "bridge: no answer from adbd, retrying with the wide VPN");
                    reader.stop = true;
                    try { rt.join(1000); } catch (InterruptedException ignored) {}
                    try { tun.close(); } catch (Exception ignored) {}
                    tun = null; tcp = null; reader = null; rt = null;
                    BridgeService.activeTcp = null;
                    wide = true;
                }
            }
            AdbClient adb = new AdbClient(tcp);
            adb.connect(AdbKey.loadOrCreate(svc.getFilesDir()), 90000);
            // remembered only once adb really answered through it (a firewall could also explain the silence)
            if (wideUsed && !BridgeStore.wideVpn(svc)) { BridgeStore.setWideVpn(svc, true); Log.i(TAG, "bridge: this stick needs the wide VPN; using it from now on"); }
            // First connect: adopt the rules an earlier remapd already uses on this stick, if any
            // (SetupCmds.importRemap reads the legacy conf files; BridgeStore.importRemap parses
            // and stores them). Runs before the queue, as in the original, so the first ensure
            // already carries the adopted rules.
            if (!BridgeStore.hasRemap(svc))
                BridgeStore.importRemap(svc, adb.exec(EnsureScript.pathPrefix() + com.gathin.tvhome.stickman.core.cmd.SetupCmds.importRemap(), 10000));
            String cmd;
            while ((cmd = Bridge.take()) != null) {
                String orig = cmd;
                if (cmd.equals(Ensure.MARKER)) cmd = Ensure.cmd(svc);
                else cmd = EnsureScript.pathPrefix() + cmd;   // our own tools on Fire OS 5 (Stage 2 installs them)
                try {
                    // the ensure script runs several pm calls: right after boot 20 s is not enough
                    result = adb.exec(cmd, orig.equals(Ensure.MARKER) ? 60000 : 20000).trim();
                } catch (Throwable e) {
                    Bridge.notifyResult(orig, String.valueOf(e.getMessage()), false);
                    throw e;
                }
                Log.i(TAG, "shell result: " + result);
                if (orig.equals(Ensure.MARKER)) {
                    BridgeStore.setLastEnsure(svc, result);
                    // The boot only counts as ensured when the bridge is up AND stickd is alive
                    // (EnsureScript.bridgeReady). The watchdog's failure count — its retry
                    // backoff — resets only on a FULLY working setup: where the remapd binary is
                    // packaged, that includes remapd (the original's bothRunning gate), so a
                    // remapd that cannot start backs off instead of re-taking the VPN on every
                    // watchdog check; without the binary, stickd alone is the full setup.
                    if (EnsureScript.bridgeReady(result)) {
                        BridgeStore.markEnsured(svc);
                        if (EnsureScript.remapdRunning(result) || !Ensure.hasBinary(svc)) BridgeStore.setWatchdogFails(svc, 0);
                    }
                }
                Bridge.notifyResult(orig, result, true);
            }
            BridgeStore.setBridgeWorks(svc);
            result = "OK " + result;
        } catch (Throwable e) {
            result = "FAIL " + (BridgeService.revoked ? Trouble.TAKEN_REASON : e.getMessage());
            synchronized (Bridge.lock) { Bridge.queue.clear(); }   // don't retry forever
            Log.e(TAG, "bridge failed", e);
        } finally {
            BridgeService.activeTcp = null;
            if (tcp != null) tcp.close();
            if (reader != null) reader.stop = true;
            // the reader polls with a timeout: let it leave read() first, or the tun interface outlives the close
            // (once our VPN is revoked nothing ever arrives, and every failed run left one more tunN behind)
            if (rt != null) try { rt.join(1000); } catch (InterruptedException ignored) {}
            try { if (tun != null) tun.close(); } catch (Exception ignored) {}
        }
        Bridge.lastResult = result;
        Bridge.lastResultAt = System.currentTimeMillis();
        Bridge.busy = false;
        Log.i(TAG, "done: " + result);
        BootJob.retrySoon(svc);   // no-op once the bridge was ensured this boot
        svc.finished();
        if (Bridge.hasPending() && Bridge.otherVpnActive(svc)) {
            // another VPN (re)connected meanwhile: queued work must not displace it without the user's Continue
            synchronized (Bridge.lock) { Bridge.queue.clear(); }
            Bridge.lastResult = Bridge.VPN_BUSY;
            Bridge.lastResultAt = System.currentTimeMillis();
        } else if (Bridge.hasPending()) {
            android.content.Intent i = new android.content.Intent(svc, BridgeService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) svc.startForegroundService(i); else svc.startService(i);
        }
    }
}
