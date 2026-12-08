package com.gathin.tvhome.stickman;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import com.gathin.tvhome.stickman.core.EnsureScript;
import com.gathin.tvhome.stickman.core.Ota;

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
        return new java.io.File(c.getApplicationInfo().nativeLibraryDir, "libremapd.so").exists();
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
        String s = EnsureScript.build(ai.sourceDir, ai.nativeLibraryDir + "/libremapd.so",
            c.getPackageName(), version, BridgeStore.remap(c).serialize(), BridgeStore.stickdText(c));
        // Fire OS resets suspensions on some updates; re-freeze OTA on every ensure (cheap and idempotent).
        return s + "; " + Ota.ensureLine(BridgeStore.otaFrozen(c));
    }
}
