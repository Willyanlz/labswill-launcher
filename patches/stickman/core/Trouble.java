package com.gathin.tvhome.stickman.core;

/**
 * Plain words for a failed bridge run. The bridge reports failures as "FAIL &lt;reason&gt;" (or just the reason,
 * for a per-command callback); the reasons are the raw exception messages of the VPN / TCP / adb layers
 * ("no SYN-ACK from 10.99.0.1:5555", "adb auth rejected", ...). This maps them to what happened and what the
 * user can do about it. Pure Java, host-tested.
 */
public final class Trouble {
    private Trouble() {}

    public static final int OTHER = 0;
    /** Our own VPN permission is missing (declined, or taken over by another VPN app). */
    public static final int VPN = 1;
    /** adbd isn't listening: ADB debugging is off (the main first-run mistake). */
    public static final int ADB_OFF = 2;
    /** adbd refused our key: "Allow USB debugging?" was declined. */
    public static final int NOT_ALLOWED = 3;
    /** No answer in time (typically the "Allow USB debugging?" prompt left unanswered). */
    public static final int TIMEOUT = 4;
    /** The connection dropped mid-way. */
    public static final int DROPPED = 5;
    /** Another VPN app is connected: nothing was applied (Bridge.VPN_BUSY). */
    public static final int OTHER_VPN = 6;
    /**
     * Our VPN was taken away while connecting: another VPN app reconnected straight away (always-on / auto-connect, or a
     * VPN "monitor"). Without this the failure looked like "ADB debugging is off", and Try again looped through the
     * "another VPN is on" question forever (issue #4).
     */
    public static final int VPN_TAKEN = 7;
    /** Reason the bridge reports when Android revoked our VPN during the run. */
    public static final String TAKEN_REASON = "vpn_taken";

    /** The reason without the "FAIL" prefix, trimmed; "" for null. */
    public static String reason(String r) {
        if (r == null) return "";
        String s = r.trim();
        if (s.startsWith("FAIL")) s = s.substring(4).trim();
        return s;
    }

    public static int kind(String r) {
        String s = reason(r).toLowerCase(java.util.Locale.ROOT);
        if (s.isEmpty()) return OTHER;
        if (s.equals("vpn_busy")) return OTHER_VPN;
        if (s.equals(TAKEN_REASON)) return VPN_TAKEN;
        if (s.contains("vpn permission missing") || s.contains("vpn not allowed")) return VPN;
        if (s.contains("no syn-ack") || s.contains("rst during connect") || s.contains("adbd refused")) return ADB_OFF;
        if (s.contains("auth rejected")) return NOT_ALLOWED;
        if (s.contains("timeout") || s.contains("timed out")) return TIMEOUT;
        if (s.contains("connection reset") || s.equals("eof") || s.contains("write not acked")) return DROPPED;
        return OTHER;
    }

    /** One short line for the sidebar (about 30 characters). */
    public static String shortText(String r) {
        switch (kind(r)) {
            case VPN: return "Precisa da permissão de VPN";
            case ADB_OFF: return "Não alcanço o aparelho: a depuração ADB está ligada?";
            case NOT_ALLOWED: return "Ainda não permitido: veja o Status";
            case TIMEOUT: return "O aparelho não respondeu";
            case DROPPED: return "A conexão com o aparelho caiu";
            case OTHER_VPN: return "Outra VPN está ligada: não aplicado";
            case VPN_TAKEN: return "Outro app de VPN assumiu";
            default: {
                String s = reason(r);
                return "Problema: " + (s.isEmpty() ? "erro desconhecido" : s);
            }
        }
    }

    /** Dialog / card title. */
    public static String title(String r) {
        switch (kind(r)) {
            case VPN: return "O LabsWill precisa da permissão de VPN";
            case ADB_OFF: return "Ligue a depuração ADB";
            case NOT_ALLOWED: return "Permita o LabsWill no aparelho";
            case TIMEOUT: return "O aparelho não respondeu";
            case DROPPED: return "A conexão caiu";
            case OTHER_VPN: return "Outra VPN está ligada";
            case VPN_TAKEN: return "Outro app de VPN fica assumindo";
            default: return "Algo deu errado";
        }
    }

    /** What happened and what to do, in full sentences (Status page, dialogs). */
    public static String advice(String r) {
        switch (kind(r)) {
            case VPN:
                return "O LabsWill fala com o aparelho por sua própria VPN, bem pequena, que só carrega os comandos do LabsWill. "
                    + "Permita a VPN quando for pedido; seu tráfego de internet não passa por ela.";
            case ADB_OFF:
                return "O LabsWill não alcança o serviço de depuração do aparelho, o que geralmente significa que a depuração ADB está desligada.\n\n"
                    + "Configurações → Meu Fire TV → Opções do desenvolvedor → Depuração ADB: Ligada. "
                    + "(Se Opções do desenvolvedor não aparecer: em Sobre, aperte OK no nome do aparelho 7 vezes.)\n\n"
                    + "Já está ligada? Então algo bloqueia a conexão dentro do aparelho: desligue qualquer firewall ou "
                    + "app de bloqueio de anúncios, reinicie o aparelho e tente de novo.";
            case NOT_ALLOWED:
                return "O aparelho não permitiu que o LabsWill usasse o serviço de depuração dele.\n\n"
                    + "Tente de novo e, quando o aparelho perguntar “Permitir depuração USB?”, marque Permitir sempre e escolha OK.";
            case TIMEOUT:
                return "O aparelho não respondeu a tempo. Se ele estiver mostrando “Permitir depuração USB?”, marque Permitir sempre "
                    + "e escolha OK (acorde a TV primeiro, se o protetor de tela estiver ativo). Senão, é só tentar de novo.";
            case DROPPED:
                return "A conexão com o aparelho caiu. Isso também acontece quando “Permitir depuração USB?” é recusado. "
                    + "Tente de novo e permita, se o aparelho perguntar.";
            case OTHER_VPN:
                return "Outro app de VPN está conectado, então isto não foi enviado ao aparelho. O LabsWill só precisa da VPN por "
                    + "alguns segundos, para iniciar depois que o aparelho liga ou para enviar uma alteração; depois que está rodando, seus "
                    + "botões remapeados continuam funcionando com a outra VPN ligada. Selecione Atualizar e escolha Continuar, depois "
                    + "reconecte sua VPN.";
            case VPN_TAKEN:
                return "O LabsWill iniciou a conexão, mas outro app de VPN retomou a VPN na hora, então nada "
                    + "foi aplicado. A depuração ADB está normal.\n\n"
                    + "Isso acontece com apps de VPN configurados para conectar automaticamente ou ficar sempre ligados, e com apps que vigiam "
                    + "VPNs. Desligue essa opção, ou desconecte ou desinstale o app, e tente de novo. Depois que o LabsWill "
                    + "estiver rodando, a outra VPN pode ser usada de novo: o LabsWill só precisa da VPN por alguns segundos quando "
                    + "inicia ou aplica uma alteração.";
            default: {
                String s = reason(r);
                return "Algo deu errado" + (s.isEmpty() ? "." : ": " + s + ".")
                    + " Tente de novo; se continuar acontecendo, desligue e ligue o gerenciador de novo nos Ajustes.";
            }
        }
    }

    /**
     * Whether a failure deserves a dialog with the fix, not just the status line: always for a missing
     * permission (ADB off, not allowed, VPN); for an unanswered or dropped connection only while LabsWill has never
     * connected (first run: the user is probably looking at the "Allow USB debugging?" prompt, or dismissed it).
     */
    public static boolean askUser(String r, boolean neverConnected) {
        int k = kind(r);
        if (k == VPN || k == ADB_OFF || k == NOT_ALLOWED || k == VPN_TAKEN) return true;
        return neverConnected && (k == TIMEOUT || k == DROPPED);
    }
}
