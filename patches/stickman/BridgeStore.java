package com.gathin.tvhome.stickman;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.util.Log;

import com.gathin.tvhome.stickman.core.RemapModel;
import com.gathin.tvhome.stickman.core.RemoteLayout;
import com.gathin.tvhome.stickman.core.RemotePresets;
import com.gathin.tvhome.stickman.core.RemoteState;
import com.gathin.tvhome.stickman.core.Rule;
import com.gathin.tvhome.stickman.core.StickdConf;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * App-side persisted state for the ported Stickman bridge: the original {@code Store}, absorbed
 * in full. Stage 1 took the bridge subset (master switch, wide-VPN memory, watchdog/ensure
 * bookkeeping, the "the bridge really worked once" flag the silent operations gate on); Stage 2
 * adds the conf files (remap.conf + stickd.conf in files/), the OTA-freeze flag, the permission
 * check and the ensure-output parsing the manager pages read. One store, one prefs file
 * ("labswill_bridge"), so the Etapa 1 bridge classes and the Stage 2 pages can never disagree
 * about the master switch or the last ensure.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher.
 */
public final class BridgeStore {
    private BridgeStore() {}

    static final String TAG = "LabsWill";
    static final String REMAP = "remap.conf";
    static final String STICKD = "stickd.conf";
    static final String WOLF_PKG = "com.wolf.firelauncher";
    static final String WOLF = WOLF_PKG + "/.screens.launcher.LauncherActivity";
    public static final String DEFAULT_STICKD = StickdConf.DEFAULT_TEXT;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("labswill_bridge", 0); }

    // ---- files ----
    private static synchronized String read(Context c, String name) {
        File f = new File(c.getFilesDir(), name);
        if (!f.exists()) return null;
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()];
            int n = 0, r;
            while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            return new String(b, 0, n, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Log.w(TAG, "read " + name + ": " + e);
            return null;
        }
    }

    private static synchronized void write(Context c, String name, String text) {
        File f = new File(c.getFilesDir(), name), tmp = new File(c.getFilesDir(), name + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (Exception e) {
            Log.w(TAG, "write " + name + ": " + e);
            return;
        }
        if (!tmp.renameTo(f)) Log.w(TAG, "rename " + name + " failed");
    }

    // ---- remap ----
    public static boolean hasRemap(Context c) { return new File(c.getFilesDir(), REMAP).exists(); }

    public static RemapModel remap(Context c) { return RemapModel.parse(read(c, REMAP)); }

    public static void saveRemap(Context c, RemapModel m) { write(c, REMAP, m.serialize()); }

    /** True when the model holds no rules at all (only header/set/profile lines). */
    static boolean isEmpty(RemapModel m) {
        for (String l : m.serialize().split("\n")) {
            if (l.isEmpty() || l.startsWith("#") || l.startsWith("set ") || l.startsWith("profile ")) continue;
            return false;
        }
        return true;
    }

    /**
     * First run: adopt the rules remapd already uses (KeyShift's v1 /data/local/tmp/remap/remap.conf and/or an
     * earlier Stickman v2 conf, concatenated). If nothing is found, seed Home -> Wolf when Wolf is installed.
     */
    static void importRemap(Context c, String existing) {
        RemapModel m = RemapModel.parse(existing);
        if (isEmpty(m)) {
            try {
                c.getPackageManager().getPackageInfo(WOLF_PKG, 0);
                m.set(RemapModel.DEFAULT, 172, Rule.Layer.TAP, "start " + WOLF);
            } catch (Exception ignored) {}
            Log.i(TAG, "no existing rules; seeded defaults");
        } else {
            Log.i(TAG, "imported existing rules");
        }
        saveRemap(c, m);
    }

    // ---- stickd.conf ----
    public static String stickdText(Context c) {
        String s = read(c, STICKD);
        return s == null ? DEFAULT_STICKD : s;
    }

    public static void saveStickdText(Context c, String text) { write(c, STICKD, text == null ? "" : text); }

    /** The stored stickd.conf text with pkg added to list (StickdConf.addTo: the lists are exclusive); not saved. */
    public static String addToList(Context c, String list, String pkg) {
        return StickdConf.parse(stickdText(c)).addTo(list, pkg).serialize();
    }

    /** The stored stickd.conf text with pkg removed from list (StickdConf.removeFrom); not saved. */
    public static String removeFromList(Context c, String list, String pkg) {
        return StickdConf.parse(stickdText(c)).removeFrom(list, pkg).serialize();
    }

    // ---- remote model (preset), learned key codes and app-button names, per preset ----
    public static String remoteModel(Context c) {
        return RemotePresets.get(prefs(c).getString("remoteModel", null)).id;
    }

    public static void setRemoteModel(Context c, String id) { prefs(c).edit().putString("remoteModel", id).apply(); }

    /** slot -> code from learned.<preset>.<slot>. */
    public static java.util.Map<String, Integer> learned(Context c, String preset) {
        java.util.Map<String, Integer> out = new java.util.HashMap<>();
        String pre = "learned." + preset + ".";
        for (java.util.Map.Entry<String, ?> e : prefs(c).getAll().entrySet())
            if (e.getKey().startsWith(pre) && e.getValue() instanceof Integer) out.put(e.getKey().substring(pre.length()), (Integer) e.getValue());
        return out;
    }

    /** code <= 0 forgets the slot's learned code. */
    public static void setLearned(Context c, String preset, String slot, int code) {
        String k = "learned." + preset + "." + slot;
        if (code <= 0) prefs(c).edit().remove(k).apply();
        else prefs(c).edit().putInt(k, code).apply();
    }

    /** slot -> label from label.<preset>.<slot>. */
    public static java.util.Map<String, String> labels(Context c, String preset) {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        String pre = "label." + preset + ".";
        for (java.util.Map.Entry<String, ?> e : prefs(c).getAll().entrySet())
            if (e.getKey().startsWith(pre) && e.getValue() instanceof String) out.put(e.getKey().substring(pre.length()), (String) e.getValue());
        return out;
    }

    /** null label restores the preset's default name. */
    public static void setLabel(Context c, String preset, String slot, String label) {
        String k = "label." + preset + "." + slot;
        if (label == null) prefs(c).edit().remove(k).apply();
        else prefs(c).edit().putString(k, label).apply();
    }

    /** The chosen preset's buttons with learned codes and renames applied. */
    public static RemoteLayout.Btn[] remoteButtons(Context c) {
        String id = remoteModel(c);
        return RemotePresets.resolve(RemotePresets.get(id), learned(c, id), labels(c, id));
    }

    // ---- OTA freeze (re-applied by the boot ensure script) ----
    public static boolean otaFrozen(Context c) { return prefs(c).getBoolean("ota.frozen", false); }

    public static void setOtaFrozen(Context c, boolean on) { prefs(c).edit().putBoolean("ota.frozen", on).apply(); }

    /** Context.checkSelfPermission is API 23; this works from API 1 (Fire OS 5 is API 22). */
    static boolean granted(Context c, String perm) {
        return c.checkPermission(perm, android.os.Process.myPid(), android.os.Process.myUid())
            == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    /**
     * The remapper was started since the stick last turned on, so remapped buttons work right now (they need no VPN).
     * Looser than {@link #ensuredThisBoot}, which also waits for stickd.
     */
    static boolean remapRunning(Context c) {
        if (LogTail.remoteReleased()) return false;   // Back held 10 s: remapd let go of the remote and quit
        String le = lastEnsure(c);
        String remote = RemoteState.of(le);
        // remapd alive but without a remote (notfound) or listen-only (passthrough) is not "buttons work"
        boolean remoteOk = remote != null && (remote.startsWith("ok ") || remote.startsWith("inject ") || remote.startsWith("starting "));
        return remoteOk && (ensuredThisBoot(c)
            || bootId().equals(prefs(c).getString("lastEnsureBoot", "")) && pid(le, "REMAPD") != null);
    }

    /** pid of name ("REMAPD"/"STICKD") in the last ensure output, or null. */
    static String pid(String ensureOut, String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(name + " (\\d+)").matcher(ensureOut == null ? "" : ensureOut);
        return m.find() ? m.group(1) : null;
    }

    // ---- master switch ----

    public static boolean enabled(Context c) { return prefs(c).getBoolean("enabled", true); }

    public static void setEnabled(Context c, boolean on) { prefs(c).edit().putBoolean("enabled", on).apply(); }

    // ---- setup state ----

    /** The ADB key file the bridge uses, or null when it was never created. */
    static File keyFile(Context c) { return new File(c.getFilesDir(), AdbKey.FILE_NAME); }

    /**
     * True once the bridge can plausibly run without any first-run prompt: either a bridge run
     * already succeeded end to end, or an ADB key exists that adbd may already trust (ours, or
     * the legacy LocalAdbClient keypair that {@link AdbKey} adopts on first connect). Silent
     * callers (CrashWatchdog, Recents) must check this before touching the VPN, so they never
     * pop a VPN-consent or "Allow USB debugging?" prompt uninvited.
     */
    public static boolean setupComplete(Context c) {
        if (prefs(c).getBoolean("bridge.works", false)) return true;
        if (keyFile(c).exists()) return true;
        File dir = c.getFilesDir();
        return new File(dir, "adbkey").exists() && new File(dir, "adbkey.pub").exists();
    }

    static void setBridgeWorks(Context c) { prefs(c).edit().putBoolean("bridge.works", true).apply(); }

    // ---- wide VPN (adbd is not the shell user on this stick: only the wide VPN gets an answer) ----

    static boolean wideVpn(Context c) { return prefs(c).getBoolean("wideVpn", false); }

    static void setWideVpn(Context c, boolean on) { prefs(c).edit().putBoolean("wideVpn", on).apply(); }

    // ---- watchdog bookkeeping (Watchdog is wired up with stickd in Stage 2) ----

    static long watchdogAt(Context c) {
        SharedPreferences p = prefs(c);
        return bootId().equals(p.getString("watchdogBoot", "")) ? p.getLong("watchdogAt", 0) : 0;
    }

    static void setWatchdogAt(Context c, long t) {
        prefs(c).edit().putString("watchdogBoot", bootId()).putLong("watchdogAt", t).apply();
    }

    static int watchdogFails(Context c) { return prefs(c).getInt("watchdogFails", 0); }

    static void setWatchdogFails(Context c, int n) { prefs(c).edit().putInt("watchdogFails", n).apply(); }

    // ---- last ensure ----

    static void setLastEnsure(Context c, String out) {
        prefs(c).edit().putString("lastEnsure", out).putLong("lastEnsureAt", System.currentTimeMillis())
            .putString("lastEnsureBoot", bootId()).apply();
    }

    static String lastEnsure(Context c) { return prefs(c).getString("lastEnsure", ""); }

    static long lastEnsureAt(Context c) { return prefs(c).getLong("lastEnsureAt", 0); }

    // ---- once per boot ----

    /** Kernel boot id: unique per boot, immune to the stick's clock jumping after boot. */
    static String bootId() {
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader("/proc/sys/kernel/random/boot_id"))) {
            String s = r.readLine();
            return s == null ? "" : s.trim();
        } catch (Exception e) {
            return "" + (System.currentTimeMillis() - SystemClock.elapsedRealtime()) / 600000;
        }
    }

    static void markEnsured(Context c) { prefs(c).edit().putString("ensuredBootId", bootId()).apply(); }

    static boolean ensuredThisBoot(Context c) { return bootId().equals(prefs(c).getString("ensuredBootId", "")); }

    /** After an app update the bridge state must be re-checked: this boot counts as not ensured again. */
    static void clearEnsured(Context c) { prefs(c).edit().remove("ensuredBootId").remove("bootRetryId").apply(); }

    /** Quick start-at-boot retries already scheduled this boot; the count starts over on a new boot. */
    static int bootRetries(Context c) {
        SharedPreferences p = prefs(c);
        return bootId().equals(p.getString("bootRetryId", "")) ? p.getInt("bootRetryN", 0) : 0;
    }

    static void setBootRetries(Context c, int n) {
        prefs(c).edit().putString("bootRetryId", bootId()).putInt("bootRetryN", n).apply();
    }
}
