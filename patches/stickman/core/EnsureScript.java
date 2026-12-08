package com.gathin.tvhome.stickman.core;

import com.gathin.tvhome.stickman.core.cmd.JournalCmds;
import com.gathin.tvhome.stickman.core.cmd.SetupCmds;

/**
 * The idempotent "ensure" shell script (run as shell via the bridge).
 *
 * Ported from MohamedNofal/stickman (MIT). The original installs remapd + stickd, writes their
 * confs, self-grants, migrates away from KeyShift and (re)starts both daemons, printing
 * {@code REMAPD <pid|-> STICKD <pid|->}. The port keeps that shape with these adaptations:
 * the KeyShift/HomeSwitch migrations are out (they retire other apps' daemons; not this
 * launcher's business), the self-grants take the launcher's package name as a parameter, and
 * the script additionally prints {@code BRIDGE_OK <version>}, which {@link #bridgeReady}
 * checks. Stage 3 restored the remapd pieces (binary install, remap.conf, start and the
 * remote report):
 *
 *   1. the state dir ({@link #DIR}), the tools dir and the action spool ({@link Spool#DIR}) exist;
 *   2. the remapd binary is copied from the APK's native lib dir when it differs (a build
 *      without the native packaging step has no libremapd.so: the copy is a no-op and remapd
 *      simply never starts — everything else in this script is unaffected);
 *   3. remap.conf and stickd.conf are written from the app's stored texts (atomically, only
 *      when changed);
 *   4. the launcher self-grants READ_LOGS (the Tasks/Status pages read logcat) and the overlay
 *      appop (the sleep fade);
 *   5. the Lean-memory doze opt-out is re-applied (every reboot resets it);
 *   6. a new version / new APK restarts both daemons, a new remapd binary restarts remapd;
 *      the version, APK path and the launcher's own package name are recorded (stickd's
 *      uninstall watchdog reads the {@code pkg} file — the daemon cannot know the build-time
 *      applicationId any other way);
 *   7. remapd and stickd are started when not alive (a running stickd re-reads a changed
 *      conf instead);
 *   8. the script prints {@code REMAPD <pid|-> STICKD <pid|->}, the REMOTE line (what remapd
 *      made of the remote, for the Status/Remote pages) and {@code BRIDGE_OK <version>}.
 */
public final class EnsureScript {
    private EnsureScript() {}

    /** Shell-side state dir (journal, spool, daemon files). Was /data/local/tmp/stickman. */
    public static final String DIR = JournalCmds.DIR;
    public static final String OLD_DIR = "/data/local/tmp/remap";
    public static final String OLD_PKG = "com.clean.keyshift";
    /** Marker file in DIR: stickd turned "svc power stayon" on (media stay-awake) and owns giving it back. */
    public static final String STAYON_MARKER = "stayon.owned";

    /** Delegates to {@link SetupCmds#releaseStayOnFade} (Originals, daemon/Stickd, daemon/Sleep). */
    public static final String RELEASE_STAYON_FADE = SetupCmds.releaseStayOnFade();

    /** Stickman's own tools (toybox and links to it), installed where the system lacks them. */
    public static final String BIN = DIR + "/bin";

    /**
     * Put in front of every command the bridge runs: where the tools were installed, they come
     * first in PATH. A no-op until the tools are installed (the [ -d ] test just fails).
     */
    public static String pathPrefix() {
        return SetupCmds.pathPrefix();
    }

    /** Assembles the ensure script from the pieces in {@link SetupCmds}, in this order. */
    public static String build(String apkPath, String libPath, String pkg, int version, String remapConf, String stickdConf) {
        StringBuilder s = new StringBuilder();
        // 0. tools first: everything below uses base64, setsid, cmp...
        s.append(SetupCmds.makeDir());
        s.append(SetupCmds.toybox(libPath.substring(0, libPath.lastIndexOf('/') + 1) + "libtoybox.so", version));
        // 1. dirs (act/ is the action spool) and the daemons-may-run marker reset
        s.append(SetupCmds.enterDir(Spool.DIR));
        s.append(SetupCmds.aliveFn());
        s.append(SetupCmds.clearStopped());
        // 2. remapd binary (libPath names libremapd.so in the APK's native lib dir; absent in
        // builds without the native packaging step, where the copy below no-ops)
        s.append(SetupCmds.installRemapd(libPath));
        // 3. confs
        s.append(SetupCmds.writeConf("remap.conf", remapConf));
        s.append(SetupCmds.writeConf("stickd.conf", stickdConf));
        // 4. self-grants: logcat for the UI, overlay for the sleep fade. The original hardcodes
        // its own package id here; the port's applicationId is a build-time choice, so the app
        // side passes the runtime package name in.
        s.append(SetupCmds.grantReadLogs(pkg));
        s.append(SetupCmds.grantOverlay(pkg));
        // 5. Doze is reset by every reboot: re-apply it when the owner turned it on
        s.append(Lean.ENSURE_LINE);
        // 6. new version / new APK / new remapd binary -> restart the daemons
        s.append(SetupCmds.restartIfNew(apkPath, version));
        // 7. record version, APK and package before starting, so stickd reports them
        s.append(SetupCmds.recordVersion(version));
        s.append("echo ").append(pkg).append(" > pkg; ");
        // 8. start what is not alive; a running stickd re-reads changed confs
        s.append(SetupCmds.startRemapd());
        s.append(SetupCmds.startStickd(apkPath));
        // 9. report + what remapd made of the remote + the bridge's own readiness marker
        s.append(SetupCmds.report());
        s.append("; ").append(SetupCmds.remoteReport());
        s.append("; echo BRIDGE_OK ").append(version);
        return s.toString();
    }

    /** Delegates to {@link SetupCmds#stop} (daemon/Sleep). */
    public static String stop() {
        return SetupCmds.stop();
    }

    /** True when an ensure result reports remapd alive. */
    public static boolean remapdRunning(String result) {
        return result != null && result.matches("(?s).*REMAPD \\d+.*");
    }

    /**
     * True when an ensure result reports the bridge set up AND stickd alive. Only then is the
     * boot marked ensured. remapd is deliberately NOT required here (unlike the original's
     * bothRunning): a build without libremapd.so can never start it, and requiring it would
     * keep the boot un-ensured forever. remapd's own health is watched through
     * {@link Liveness} and shown on the Remote/Status pages; where the binary IS packaged,
     * {@link #remapdRunning} additionally gates the watchdog's failure reset (see BridgeWorker),
     * so a remapd that cannot start backs off instead of re-taking the VPN on every check.
     */
    public static boolean bridgeReady(String result) {
        return result != null && result.contains("BRIDGE_OK")
            && result.matches("(?s).*STICKD \\d+.*");
    }
}
