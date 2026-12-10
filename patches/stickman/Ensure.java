package com.gathin.tvhome.stickman;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;

import com.gathin.tvhome.stickman.core.EnsureScript;
import com.gathin.tvhome.stickman.core.Ota;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The ensure marker and its run-time expansion (the worker expands MARKER right before
 * executing it). Ported from MohamedNofal/stickman (MIT); the expansion assembles the full
 * script — dirs, toybox, the remapd binary, remap.conf + stickd.conf, self-grants, both
 * daemons' install/start (see {@link EnsureScript}) — and re-applies the OTA freeze after
 * it, as the original does. Stage 3 restored the remapd pieces.
 */
public final class Ensure {
    private Ensure() {}

    /** Queued instead of a concrete command so the script always carries the latest confs. */
    public static final String MARKER = "@ensure";

    /** True when this build packaged the remapd binary (the CI native step ran): remapd is expected to run. */
    public static boolean hasBinary(Context c) {
        ApplicationInfo ai = c.getApplicationInfo();
        return hasBinary(new File(ai.nativeLibraryDir, "libremapd.so"),
                new File(ai.sourceDir), Build.SUPPORTED_ABIS);
    }

    /** The watchdog must not mistake an unextracted APK payload for a build without remapping. */
    static boolean hasBinary(File nativeLib, File apk, String[] abis) {
        if (nativeLib != null && nativeLib.isFile()) return true;
        if (apk == null || abis == null) return false;
        try (ZipFile zip = new ZipFile(apk)) {
            for (String abi : abis) {
                if (abi == null || abi.isEmpty()) continue;
                ZipEntry entry = zip.getEntry("lib/" + abi + "/libremapd.so");
                if (entry != null && !entry.isDirectory() && entry.getSize() > 0) return true;
            }
        } catch (IOException ignored) {}
        return false;
    }

    public static String cmd(Context c) {
        ApplicationInfo ai = c.getApplicationInfo();
        int version = 1;
        try {
            version = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception ignored) {}
        // libremapd.so is the CI-compiled remapd binary packaged as a native lib (the toybox
        // rides next to it as libtoybox.so; EnsureScript derives its path from this one's
        // directory). A build without the native packaging step has neither file: the script's
        // install steps no-op on the missing files and remapd simply never starts.
        String s = EnsureScript.build(ai.sourceDir, remapdLibPath(c, ai),
            c.getPackageName(), version, BridgeStore.remap(c).serialize(), BridgeStore.stickdText(c));
        // Fire OS resets suspensions on some updates; re-freeze OTA on every ensure (cheap and idempotent).
        return s + "; " + Ota.ensureLine(BridgeStore.otaFrozen(c));
    }

    /**
     * Where the ensure script copies remapd from. The release APKs store libremapd.so
     * uncompressed and load it straight from the APK (extractNativeLibs=false), so on those
     * builds nativeLibraryDir names a path with no real file behind it and the script's cp
     * failed in silence — remapd never reached the shell dir (the v1.3.27–1.3.29 bug). When
     * the nativeLibraryDir file is really there, use it; otherwise extract the binary from
     * the APK itself and pass that file. The extraction target matters: the script runs as
     * the shell user (uid 2000) over the ADB bridge, and the shell cannot read the app's
     * private files dir (DAC + SELinux app_data_file) — the v1.3.30 extraction landed there
     * and the cp still failed. The app-specific external files dir is readable by the shell
     * through the sdcard FUSE layer, so extract there first, fall back to the private dir,
     * and finally keep the original path: the install step then records the reason in
     * remapd.log.
     */
    private static String remapdLibPath(Context c, ApplicationInfo ai) {
        File nativeLib = new File(ai.nativeLibraryDir, "libremapd.so");
        if (nativeLib.isFile() && nativeLib.canRead()) return nativeLib.getAbsolutePath();
        File apk = new File(ai.sourceDir);
        File extDir = null;
        try {
            extDir = c.getExternalFilesDir("remapd-bin");
        } catch (Exception ignored) {}
        if (extDir != null) {
            File extracted = extractFromApk(apk, Build.SUPPORTED_ABIS, extDir);
            if (extracted != null) return extracted.getAbsolutePath();
        }
        File extracted = extractFromApk(apk, Build.SUPPORTED_ABIS,
                new File(c.getFilesDir(), "remapd-bin"));
        return extracted != null ? extracted.getAbsolutePath() : nativeLib.getAbsolutePath();
    }

    /**
     * Extracts {@code lib/<abi>/libremapd.so} from an APK (zip) into {@code outDir}, trying
     * the ABIs in order and using the first one the APK carries. An already-extracted file
     * whose size and CRC match the zip entry is reused; otherwise it is rewritten via a
     * temp file + rename. Returns the extracted file, or null when no ABI entry exists or
     * the write fails. Pure java.io/java.util.zip, so it is JVM-testable off-device.
     */
    static File extractFromApk(File apk, String[] abis, File outDir) {
        if (apk == null || abis == null || outDir == null) return null;
        try (ZipFile zip = new ZipFile(apk)) {
            for (String abi : abis) {
                if (abi == null || abi.isEmpty()) continue;
                ZipEntry e = zip.getEntry("lib/" + abi + "/libremapd.so");
                if (e == null || e.isDirectory()) continue;
                File out = new File(outDir, "libremapd.so");
                if (out.isFile() && out.length() == e.getSize() && crcOf(out) == e.getCrc()) return out;
                if (!outDir.isDirectory() && !outDir.mkdirs()) return null;
                File tmp = new File(outDir, "libremapd.so.tmp");
                try (InputStream in = zip.getInputStream(e); FileOutputStream fos = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                }
                if (tmp.length() != e.getSize() || crcOf(tmp) != e.getCrc()) {
                    tmp.delete();
                    return null;
                }
                try {
                    Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                return out;
            }
        } catch (IOException ignored) {}
        return null;
    }

    /** CRC32 of a file, or -1 when it cannot be read (never equal to a zip entry CRC). */
    private static long crcOf(File f) {
        CRC32 crc = new CRC32();
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) crc.update(buf, 0, n);
            return crc.getValue();
        } catch (IOException e) {
            return -1;
        }
    }
}
