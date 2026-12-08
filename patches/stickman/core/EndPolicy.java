package com.gathin.tvhome.stickman.core;

import java.util.Set;

/**
 * Whether the Tasks page may end (force-stop) a package. Pure: callers pass fresh inputs.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher.
 */
public final class EndPolicy {
    private EndPolicy() {}

    public static final String SELF = "com.gathin.tvhome.stickman";

    /**
     * Null when {@code pkg} may be ended, else the reason: "never" (KillPolicy never-kill or Stickman itself; also
     * anything that is not a plain package name), "in front", "playing" (media session playing/paused/buffering),
     * "protected" (whitelist), "system" (not launchable; a null or empty launchable set fails closed).
     */
    public static String check(String pkg, String fgPkg, Set<String> protectedMedia, Set<String> whitelist,
                               Set<String> launchable) {
        String r = check(pkg, fgPkg, protectedMedia, whitelist, launchable, false);
        return GUARDED.equals(r) ? (KillPolicy.isNeverKill(pkg) ? "never" : "system") : r;
    }

    /** Stickman spares this app by itself, but the user may end it from the Tasks page after confirming. */
    public static final String GUARDED = "guarded";

    /**
     * As above for one app the user picked: an app on Stickman's own never-kill list (Appstore, launchers, Amazon
     * services) or without a launcher entry (background and system services) gives "guarded" until {@code force}
     * (the user confirmed "Are you sure?"). Confirmed, everything may be ended except Stickman, the system and
     * Bluetooth: playing, protected and in-front are reasons to ask, not to refuse. Stickman, the system and Bluetooth stay "never"; in front, playing and the
     * user's own protection still apply.
     */
    public static String check(String pkg, String fgPkg, Set<String> protectedMedia, Set<String> whitelist,
                               Set<String> launchable, boolean force) {
        if (pkg == null || SELF.equals(pkg) || KillPolicy.isHardNever(pkg)) return "never";
        if (force) return null;   // the user picked this app and confirmed: their call
        if (pkg.equals(fgPkg)) return "in front";
        if (protectedMedia != null && protectedMedia.contains(pkg)) return "playing";
        if (whitelist != null && whitelist.contains(pkg)) return "protected";
        // spared by Stickman itself, or a background/system service with no launcher entry
        if (KillPolicy.isNeverKill(pkg) || launchable == null || !launchable.contains(pkg)) return GUARDED;
        return null;
    }

    /**
     * The "Are you sure?" text for ending an app that {@link #check} would not end by itself, by its reason
     * ("playing", "protected", "in front", "guarded"). Only "never" cannot be confirmed away.
     */
    public static String confirmText(String reason, String label) {
        if ("playing".equals(reason))
            return label + " está tocando ou tem algo pausado. Encerrar para isso e perde onde você estava.\n\nEncerrar mesmo assim?";
        if ("protected".equals(reason))
            return "Você protegeu " + label + " (★), então o LabsWill nunca o encerra sozinho.\n\nEncerrar só desta vez?";
        if ("in front".equals(reason))
            return label + " é o app em primeiro plano.\n\nEncerrar mesmo assim?";
        return guardedWarning(label);
    }

    /** What ending a guarded app does, for the "Are you sure?" question. */
    public static String guardedWarning(String label) {
        return "O LabsWill normalmente deixa " + label + " em paz: é um serviço do sistema ou de segundo plano, e coisas que "
            + "dependem dele (downloads e atualizações, a tela inicial, notificações, som ou o controle) podem parar até "
            + "ele inicie de novo. A maioria reinicia sozinha; reiniciar o aparelho traz tudo de volta.\n\nEncerrar mesmo assim?";
    }
}
