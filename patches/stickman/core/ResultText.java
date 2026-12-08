package com.gathin.tvhome.stickman.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plain-language text for the UI, never raw output: the bridge's last result line ("OK ..." / "FAIL ..."), the
 * Boost / Trim / End status lines stickd logs, and the Tasks page's state words.
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher.
 */
public final class ResultText {
    private ResultText() {}

    private static final Pattern DNS = Pattern.compile("DNS (\\S+) (\\S+) ADS (\\S+)");
    private static final Pattern RESTORED = Pattern.compile("RESTORED (\\d+)");
    private static final Pattern BOOST = Pattern.compile("freed_mb=(-?\\d+)\\s+killed=(\\d+)");

    public static String human(String r) {
        if (r == null || r.isEmpty()) return "Nada rodou ainda.";
        if (r.startsWith("FAIL")) {
            String why = r.substring(4).trim();
            if (why.equals("vpn_busy")) return "Outra VPN estava ligada, então nada foi aplicado.";
            return "Problema: " + (why.isEmpty() ? "erro desconhecido" : why);
        }
        String b = r.startsWith("OK") ? r.substring(2).trim() : r.trim();
        Matcher m = DNS.matcher(b);
        String dns = null;
        while (m.find()) {
            boolean on = "hostname".equals(m.group(1)) && !"null".equals(m.group(2));
            dns = "DNS privado " + (on ? m.group(2) : "desligado") + ", limitar anúncios e rastreamento " + ("1".equals(m.group(3)) ? "ligado" : "desligado");
        }
        if (dns != null) return dns;
        if ((m = RESTORED.matcher(b)).find()) return "Reativou " + m.group(1) + " app(s).";
        if (b.contains("PROXY cleared")) return "Proxy travado foi limpo.";
        if (b.contains("PROXY kept")) return "Proxy em uso, deixado como está.";
        if (b.contains("PROXY none")) return "Nenhum proxy estava definido.";
        if (b.contains(Debloat.SEP)) return "Leu a lista de apps.";
        if (b.contains("MemTotal")) return "Leu o estado do aparelho.";
        if (b.contains("REMAPD") || b.contains("STICKD")) {
            boolean remap = b.matches("(?s).*REMAPD \\d+.*"), stick = b.matches("(?s).*STICKD \\d+.*");
            if (remap && stick) return "Verificado: o remapeamento de botões e a automação em segundo plano estão rodando.";
            if (!remap && !stick) return "Verificado: o remapeamento de botões e a automação em segundo plano não estão rodando.";
            return remap ? "Verificado: a automação em segundo plano não está rodando." : "Verificado: o remapeamento de botões não está rodando.";
        }
        return "Pronto.";
    }

    /** "N app" / "N apps". */
    public static String apps(long n) { return n == 1 ? "1 app" : n + " apps"; }

    /**
     * Honest outcome of a Boost from its "STATUS boost freed_mb=N killed=M" line: says when there was nothing to do,
     * and never claims memory that wasn't measured. null when the line isn't a boost status.
     */
    public static String boost(String st) {
        Matcher m = BOOST.matcher(st == null ? "" : st);
        if (!m.find()) return null;
        long mb = Long.parseLong(m.group(1));
        int killed = Integer.parseInt(m.group(2));
        if (killed == 0 && mb <= 0) return "Nada para encerrar: nenhum app em segundo plano estava rodando.";
        if (killed == 0) return "Boost pronto: liberou " + mb + " MB. Nenhum app em segundo plano precisou ser encerrado.";
        if (mb <= 0) return "Boost pronto: encerrou " + apps(killed) + ".";
        return "Boost pronto: encerrou " + apps(killed) + " e liberou " + mb + " MB.";
    }

    /** Honest outcome of a Trim from its "STATUS trim freed_mb=N trimmed=M ..." line; null when it isn't one. */
    public static String trim(String st) {
        long[] t = Trim.parseStatus(st);
        if (t == null) return null;
        if (t[1] == 0) return "Nada para aparar: nenhum app estava ocioso em segundo plano.";
        if (t[0] <= 0) return "Trim pronto: " + apps(t[1]) + " não tinha nada para devolver agora. Nada foi encerrado.";
        return "Trim pronto: " + apps(t[1]) + " devolveu " + t[0] + " MB. Nada foi encerrado.";
    }

    /** Why an app can't be ended (EndPolicy reasons), as a sentence fragment after "Can't end:". */
    public static String reason(String why) {
        if (why == null) return "?";
        switch (why) {
            case "never": return "ele é sempre protegido";
            case "in front": return "é o app em primeiro plano";
            case "playing": return "está tocando";
            case "protected": return "está protegido ★ (desproteja primeiro)";
            case "system": return "é um app do sistema";
            default: return why;
        }
    }

    /** A task's state word (fg / play / bg / cached / sys) in plain words. */
    public static String state(String st) {
        if (st == null || st.isEmpty()) return "?";
        switch (st) {
            case "fg": return "em primeiro plano";
            case "play": return "tocando";
            case "bg": return "em segundo plano";
            case "cached": return "ocioso na memória";
            case "sys": return "sistema";
            default: return st;
        }
    }

    /** 40 -> "40 s", 2520 -> "42 min", 11100 -> "3 h 5 min". */
    public static String duration(long sec) {
        if (sec < 60) return Math.max(0, sec) + " s";
        long m = sec / 60;
        if (m < 60) return m + " min";
        long h = m / 60;
        m %= 60;
        return m == 0 ? h + " h" : h + " h " + m + " min";
    }
}
