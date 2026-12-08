package com.gathin.tvhome.stickman.core;

/**
 * What Stickman tells the user about another VPN app. The point users miss: remapping never needs the VPN. The
 * helpers (remapd, stickd) run on the stick by themselves; Stickman borrows the VPN for a few seconds only to start
 * them after the stick turns on, or to send a change. Pure Java, host-tested.
 *
 * {@code running}: the helpers were started since the stick last turned on (so the buttons work right now).
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher.
 */
public final class VpnText {
    private VpnText() {}

    /** Sidebar status line: one short line, so the menu above it keeps its room. */
    public static String statusLine(boolean running) {
        return running ? "VPN ligada · botões funcionando ✓" : "VPN ligada · ainda não iniciou";
    }

    public static String confirmTitle(boolean running) {
        return running ? "Desconectar sua VPN para aplicar?" : "Desconectar sua VPN para iniciar o gerenciador?";
    }

    /** Asked before a user-initiated change while another VPN app is connected. */
    public static String confirmMessage(boolean running) {
        String why = "O Android só permite uma VPN por vez, então seu app de VPN será desconectado enquanto o gerenciador "
            + "envia isto para o aparelho. Leva alguns segundos. Reconecte depois (muitos apps de VPN fazem isso "
            + "sozinhos).";
        if (running)
            return "Seus botões remapeados continuam funcionando com sua VPN ligada: o gerenciador só precisa da VPN para enviar alterações.\n\n"
                + why;
        return "O gerenciador ainda não iniciou desde que o aparelho foi ligado, então seus botões remapeados ainda não estão funcionando. "
            + "Para iniciar, ele precisa da VPN uma vez.\n\n" + why + "\n\nDepois disso, seus botões continuam funcionando com sua VPN ligada.";
    }

    /** Pages that read live values from the stick (Tasks, Status, Speed) can't while another VPN is on. */
    public static String cantRead(boolean running) {
        return "Outra VPN está ligada, então o gerenciador não consegue ler o aparelho agora."
            + (running ? " Seus botões continuam funcionando." : "");
    }
}
