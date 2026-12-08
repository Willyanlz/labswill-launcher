package com.gathin.tvhome;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.VpnService;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.Nullable;

import com.gathin.tvhome.stickman.BridgeExec;
import com.gathin.tvhome.stickman.BridgeStore;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * The launcher's six shell maintenance operations, reimplemented on the ported Stickman
 * self-ADB bridge (VPN + userspace TCP + in-app ADB client, shell uid 2000) in
 * {@code com.gathin.tvhome.stickman}.
 *
 * This replaces the old {@code LocalAdbClient}, whose plain socket to 127.0.0.1:5555 never
 * worked on Fire OS (Amazon's adbd silently refuses connections that originate on the device
 * itself; the bridge's fake-source VPN route is what gets past that check). The public API —
 * method signatures, the {@link DefaultHomeResult} outcomes and the pure parsing helpers the
 * unit tests exercise — is unchanged, so every caller works as before; only the transport and
 * the first-run approval (a one-time system VPN consent, then the usual "Allow USB debugging?"
 * prompt) are new.
 */
final class AdbBridge {

    private static final String TAG = "AdbBridge";
    private static final Pattern SAFE_PACKAGE = Pattern.compile("^[a-zA-Z0-9._]{2,120}$");

    private static final String STOCK_LAUNCHER_PKG = "com.google.android.apps.tv.launcherx";
    private static final String STOCK_LAUNCHER_ACT = "com.google.android.apps.tv.launcherx/.MainActivity";
    private static final String SETUPWRAITH_PKG = "com.google.android.tungsten.setupwraith";
    private static final String HOME_QUERY =
            "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME";

    /** First command of an interactive operation: the bridge's first connect can wait up to
     *  90 s for the TV's "Allow USB debugging?" prompt, so allow for that plus the command. */
    private static final long FIRST_TIMEOUT_MS = 120_000;
    private static final long NEXT_TIMEOUT_MS = 45_000;
    private static final long SILENT_TIMEOUT_MS = 30_000;

    static final String[] KNOWN_STOCK_LAUNCHERS = {
            "com.google.android.apps.tv.launcherx",
            "com.google.android.tvlauncher",
            "com.google.android.leanbacklauncher",
            "com.mitv.tvhome",
            "com.droidlogic.mboxlauncher",
    };

    enum DefaultHomeResult {
        SUCCESS,
        ALREADY_DEFAULT,
        WIFI_OWNED_BY_SETUPWRAITH,
        BLOCKED_USE_ACCESSIBILITY
    }

    interface ApprovalListener {
        void onWaitingForApproval();
    }

    /** Sequential command script over one bridge session (first command gets the long timeout). */
    private static final class Script implements AutoCloseable {
        private final BridgeExec.Session session;
        private final long firstTimeoutMs, nextTimeoutMs;
        private boolean first = true;

        Script(BridgeExec.Session session) { this(session, FIRST_TIMEOUT_MS, NEXT_TIMEOUT_MS); }

        /** Silent operations: the bridge is already set up, so no long first-connect wait. */
        Script(BridgeExec.Session session, long timeoutMs) { this(session, timeoutMs, timeoutMs); }

        private Script(BridgeExec.Session session, long firstTimeoutMs, long nextTimeoutMs) {
            this.session = session;
            this.firstTimeoutMs = firstTimeoutMs;
            this.nextTimeoutMs = nextTimeoutMs;
        }

        String exec(String cmd) throws IOException {
            long timeout = first ? firstTimeoutMs : nextTimeoutMs;
            first = false;
            return session.exec(cmd, timeout);
        }

        @Override public void close() { session.close(); }
    }

    // ---- First-run approval ----------------------------------------------------------------------

    /**
     * Makes sure the bridge may run at all before an interactive operation: when the system VPN
     * consent was never granted, shows the consent dialog (the caller's approval listener fires
     * first, so the UI can say "accept the prompt on the TV") and waits up to 45 s for it, like
     * the old client waited for the ADB key approval. When consent exists but the bridge never
     * completed a run, the listener still fires: adbd is about to show "Allow USB debugging?".
     */
    private static void prepareVpn(Context ctx, @Nullable ApprovalListener approval) throws IOException {
        Intent consent = VpnService.prepare(ctx);
        if (consent == null) {
            if (!BridgeStore.setupComplete(ctx) && approval != null) approval.onWaitingForApproval();
            return;
        }
        if (approval != null) approval.onWaitingForApproval();
        try {
            if (!(ctx instanceof Activity)) consent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(consent);
        } catch (Exception e) {
            throw new IOException("VPN permission missing: open LabsWill Launcher and accept its VPN request");
        }
        long end = SystemClock.elapsedRealtime() + 45_000;
        while (SystemClock.elapsedRealtime() < end) {
            if (VpnService.prepare(ctx) == null) return;
            SystemClock.sleep(500);
        }
        throw new IOException("O pedido de VPN não foi aceito na TV");
    }

    // ---- Whitelisted safe high-level actions ----------------------------------------------------

    /** Grants READ_TV_LISTINGS + GET_USAGE_STATS to this launcher via the bridge. */
    static String grantTvPermissions(Context ctx, @Nullable ApprovalListener approval) throws IOException {
        prepareVpn(ctx, approval);
        String pkg = ctx.getPackageName();
        try (Script sh = new Script(BridgeExec.open(ctx, false))) {
            StringBuilder out = new StringBuilder();
            out.append(sh.exec("pm grant " + pkg + " android.permission.READ_TV_LISTINGS"));
            out.append(sh.exec("appops set " + pkg + " GET_USAGE_STATS allow"));
            sh.exec("sync");
            return out.toString().trim();
        }
    }

    static void enableHomeRedirectAccessibility(Context ctx, @Nullable ApprovalListener approval) throws IOException {
        prepareVpn(ctx, approval);
        String pkg = ctx.getPackageName();
        if (!SAFE_PACKAGE.matcher(pkg).matches()) throw new IOException("Invalid launcher package name");
        String component = new ComponentName(ctx, HomeKeyService.class).flattenToString();
        try (Script sh = new Script(BridgeExec.open(ctx, false))) {
            String enabledServices = sh.exec("settings get secure enabled_accessibility_services").trim();
            sh.exec("pm grant " + pkg + " " + Manifest.permission.WRITE_SECURE_SETTINGS);
            if (ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                    != PackageManager.PERMISSION_GRANTED) {
                throw new IOException("Fire OS did not grant WRITE_SECURE_SETTINGS to LabsWill Launcher");
            }

            String merged = mergeAccessibilityService(enabledServices, component);
            sh.exec("settings put secure enabled_accessibility_services " + shellQuote(merged)
                    + " && settings put secure accessibility_enabled 1 && sync");
            String actualServices = sh.exec("settings get secure enabled_accessibility_services").trim();
            if (!containsAccessibilityService(actualServices, component)) {
                throw new IOException("O Fire OS não ativou o serviço de acessibilidade do Início LabsWill");
            }
            if (!"1".equals(sh.exec("settings get secure accessibility_enabled").trim())) {
                throw new IOException("Fire OS did not enable Accessibility");
            }
        }
    }

    /**
     * Silently force-stops a single non-protected user package over the bridge, but only when
     * the bridge was already set up interactively (never pops a VPN consent or ADB approval
     * prompt mid-Recents). Returns true on success.
     */
    static boolean forceStopSilent(Context ctx, String pkg) {
        if (!isSafeForceStopPackage(ctx, pkg)) return false;
        if (!BridgeStore.setupComplete(ctx)) return false;
        BridgeExec.Session session = BridgeExec.tryOpen(ctx, true, 2_000);
        if (session == null) return false;
        try (BridgeExec.Session s = session) {
            s.exec("am force-stop " + pkg, SILENT_TIMEOUT_MS);
            return true;
        } catch (IOException e) {
            Log.w(TAG, "Silent force-stop failed for " + pkg + ": " + e.getMessage());
            return false;
        }
    }

    /**
     * Safely sets Matcher as the TV's default Home launcher via the bridge:
     * enforces the Android 14 SetupWraith Wi-Fi ownership guard, disables SetupWraith BEFORE
     * the stock launcher, verifies the handover (rolling back automatically if blocked by firmware),
     * grants key runtime permissions, binds {@link HomeKeyService}, and syncs disk.
     */
    static DefaultHomeResult setAsDefaultLauncher(Context ctx, @Nullable ApprovalListener approval) throws IOException {
        prepareVpn(ctx, approval);
        String myPkg = ctx.getPackageName();
        String myHome = myPkg + "/.MainActivity";
        String myService = myPkg + "/.HomeKeyService";
        try (Script sh = new Script(BridgeExec.open(ctx, false))) {
            String currentHome = parseResolvedHomePackage(sh.exec(HOME_QUERY));
            if (myPkg.equals(currentHome)) {
                grantMatcherCorePermissionsAndService(sh, myPkg, myService);
                return DefaultHomeResult.ALREADY_DEFAULT;
            }

            String stockPkg = "";
            if (isKnownStockLauncher(currentHome)) {
                stockPkg = currentHome;
            } else if ("android".equals(currentHome)) {
                String claimants = sh.exec(
                        "cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME");
                for (String known : KNOWN_STOCK_LAUNCHERS) {
                    if (claimants.contains(known + "/")) {
                        stockPkg = known;
                        break;
                    }
                }
            }

            boolean disabledSetupWraith = false;
            String swEnabled = sh.exec("pm list packages -e " + SETUPWRAITH_PKG);
            boolean setupWraithActive = swEnabled.contains("package:" + SETUPWRAITH_PKG);
            if (setupWraithActive && (STOCK_LAUNCHER_PKG.equals(stockPkg) || stockPkg.isEmpty())) {
                String wifiOut = sh.exec("dumpsys wifi | grep -E 'cname=|creatorName' 2>/dev/null");
                if (wifiOwnedBySetupWraith(wifiOut)) {
                    return DefaultHomeResult.WIFI_OWNED_BY_SETUPWRAITH;
                }
                sh.exec("pm disable-user --user 0 " + SETUPWRAITH_PKG);
                disabledSetupWraith = true;
            }

            if (!stockPkg.isEmpty()) {
                FeaturePrefs.setLastStockLauncher(ctx, stockPkg);
                sh.exec("pm disable-user --user 0 " + stockPkg);
            }

            String setHomeOut = sh.exec("cmd package set-home-activity --user 0 " + myHome);
            String nowHome = parseResolvedHomePackage(sh.exec(HOME_QUERY));
            boolean handedOver = myPkg.equals(nowHome)
                    || ("android".equals(nowHome) && setHomeOut.contains("Success"));

            if (!handedOver) {
                // Safe rollback in exact reverse order: stock launcher FIRST, SetupWraith SECOND.
                if (!stockPkg.isEmpty()) {
                    sh.exec("pm enable --user 0 " + stockPkg);
                    sh.exec("cmd package set-home-activity --user 0 $(cmd package resolve-activity --brief "
                            + "-a android.intent.action.MAIN -c android.intent.category.HOME " + stockPkg
                            + " | tail -n 1)");
                }
                if (disabledSetupWraith) {
                    sh.exec("pm enable --user 0 " + SETUPWRAITH_PKG);
                }
                sh.exec("sync");
                return DefaultHomeResult.BLOCKED_USE_ACCESSIBILITY;
            }

            grantMatcherCorePermissionsAndService(sh, myPkg, myService);
            return DefaultHomeResult.SUCCESS;
        }
    }

    private static void grantMatcherCorePermissionsAndService(Script sh, String myPkg, String myService)
            throws IOException {
        sh.exec("pm grant " + myPkg + " android.permission.WRITE_SECURE_SETTINGS 2>/dev/null; "
                + "pm grant " + myPkg + " android.permission.ACCESS_FINE_LOCATION 2>/dev/null; "
                + "pm grant " + myPkg + " android.permission.READ_TV_LISTINGS 2>/dev/null; "
                + "cmd appops set " + myPkg + " GET_USAGE_STATS allow 2>/dev/null; "
                + "cmd appops set " + myPkg + " AUTO_START allow 2>/dev/null; "
                + "cmd appops set " + myPkg + " APP_AUTO_START allow 2>/dev/null; "
                + "appops write-settings 2>/dev/null; "
                + "cmd notification allow_listener " + myPkg + "/.GuardRevival 2>/dev/null; true");
        String prev = sh.exec("settings get secure enabled_accessibility_services").trim();
        String merged = mergeAccessibilityService(prev, myService);
        sh.exec("settings put secure enabled_accessibility_services ''");
        SystemClock.sleep(800);
        sh.exec("settings put secure enabled_accessibility_services '" + merged
                + "'; settings put secure accessibility_enabled 1; sync");
    }

    /**
     * Restores the stock TV launcher safely, strictly obeying the Android 14 re-enable order:
     * stock launcher FIRST, set HOME, THEN {@code setupwraith}, then {@code sync}.
     */
    static void restoreStockLauncher(Context ctx, @Nullable ApprovalListener approval) throws IOException {
        prepareVpn(ctx, approval);
        try (Script sh = new Script(BridgeExec.open(ctx, false))) {
            runStockRestoreCommands(ctx, sh);
        }
    }

    /** Silent variant used by {@link CrashWatchdog} when no UI approval can be shown. Only runs
     *  when the bridge was already set up interactively; otherwise returns false at once. */
    static boolean restoreStockLauncherSilent(Context ctx) {
        if (!BridgeStore.setupComplete(ctx)) return false;
        BridgeExec.Session session = BridgeExec.tryOpen(ctx, true, 2_000);
        if (session == null) return false;
        try (Script sh = new Script(session, SILENT_TIMEOUT_MS)) {
            runStockRestoreCommands(ctx, sh);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Watchdog silent restore failed", e);
            return false;
        }
    }

    private static void runStockRestoreCommands(Context ctx, Script sh) throws IOException {
        // Order matters on Android 14 Google TV: enable stock launcher BEFORE setupwraith!
        String saved = FeaturePrefs.lastStockLauncher(ctx);
        String stockPkg = (!saved.isEmpty() && SAFE_PACKAGE.matcher(saved).matches()) ? saved : STOCK_LAUNCHER_PKG;
        sh.exec("pm enable --user 0 " + stockPkg);
        String resolved = sh.exec(
                "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME "
                        + stockPkg).trim();
        String component = parseResolvedComponent(resolved);
        if (component.isEmpty() && STOCK_LAUNCHER_PKG.equals(stockPkg)) {
            component = STOCK_LAUNCHER_ACT;
        }
        if (!component.isEmpty()) {
            sh.exec("cmd package set-home-activity --user 0 " + component);
        }
        sh.exec("pm enable --user 0 " + SETUPWRAITH_PKG);
        sh.exec("sync");
    }

    static boolean isKnownStockLauncher(@Nullable String pkg) {
        if (pkg == null || pkg.isEmpty()) return false;
        for (String known : KNOWN_STOCK_LAUNCHERS) {
            if (known.equals(pkg)) return true;
        }
        return false;
    }

    static boolean wifiOwnedBySetupWraith(@Nullable String dumpsysWifi) {
        if (dumpsysWifi == null || dumpsysWifi.isEmpty()) return false;
        for (String line : dumpsysWifi.split("\n")) {
            if ((line.contains("cname=") || line.contains("creatorName"))
                    && line.toLowerCase(java.util.Locale.ROOT).contains("setupwraith")) {
                return true;
            }
        }
        return false;
    }

    static String parseResolvedComponent(@Nullable String resolveOutput) {
        if (resolveOutput == null) return "";
        String last = "";
        for (String raw : resolveOutput.split("\n")) {
            String line = raw.trim();
            if (!line.isEmpty()) last = line;
        }
        return last.contains("/") ? last : "";
    }

    static String parseResolvedHomePackage(@Nullable String resolveOutput) {
        if (resolveOutput == null) return "";
        String last = "";
        for (String raw : resolveOutput.split("\n")) {
            String line = raw.trim();
            if (!line.isEmpty()) last = line;
        }
        if (last.isEmpty()) return "";
        int slash = last.indexOf('/');
        return slash > 0 ? last.substring(0, slash) : last;
    }

    static String mergeAccessibilityService(@Nullable String existing, String component) {
        String raw = existing == null ? "" : existing.trim();
        if (raw.isEmpty() || "null".equals(raw)) return component;
        if (containsAccessibilityService(raw, component)) return raw;
        return raw + ":" + component;
    }

    static boolean containsAccessibilityService(@Nullable String services, String component) {
        if (services == null || services.trim().isEmpty() || component == null || component.isEmpty()) return false;
        int targetSlash = component.indexOf('/');
        if (targetSlash <= 0) return false;
        String targetPackage = component.substring(0, targetSlash);
        String targetClass = component.substring(targetSlash + 1);
        int targetClassDot = targetClass.lastIndexOf('.');
        String shortClass = targetClassDot < 0 ? targetClass : targetClass.substring(targetClassDot + 1);
        for (String raw : services.split(":")) {
            String entry = raw.trim();
            int slash = entry.indexOf('/');
            if (slash <= 0 || !targetPackage.equals(entry.substring(0, slash))) continue;
            String serviceClass = entry.substring(slash + 1);
            if (targetClass.equals(serviceClass) || ("." + shortClass).equals(serviceClass)) return true;
        }
        return false;
    }

    private static String shellQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    static boolean isSafeForceStopPackage(Context ctx, @Nullable String pkg) {
        if (pkg == null || !SAFE_PACKAGE.matcher(pkg).matches()) return false;
        if (pkg.equals(ctx.getPackageName())) return false;
        if (pkg.startsWith("com.android.systemui") || pkg.equals("android")) return false;
        return !AppForceStopper.isProtectedAccessibilityPackage(ctx, pkg);
    }
}
