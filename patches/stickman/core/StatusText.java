package com.gathin.tvhome.stickman.core;

/**
 * Plain words for stickd's "STATUS &lt;kind&gt; ..." log lines, for the Status page's Live activity card
 * (the raw lines are for the daemon's log, not for people). Pure Java, host-tested.
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher.
 */
public final class StatusText {
    private StatusText() {}

    /** App name for a package (the page asks the package manager); returning the package itself is fine. */
    public interface Label { String of(String pkg); }

    /**
     * line = "STATUS &lt;kind&gt; [rest]" (the "STATUS " prefix is optional). null means the line is housekeeping
     * (the Tasks feed, task sampling) and shouldn't be shown; an unknown kind is shown as it is.
     */
    public static String human(String line, Label label) {
        if (line == null) return null;
        String body = line.trim();
        if (body.startsWith("STATUS ")) body = body.substring(7).trim();
        if (body.isEmpty()) return null;
        int sp = body.indexOf(' ');
        String kind = sp < 0 ? body : body.substring(0, sp);
        String rest = sp < 0 ? "" : body.substring(sp + 1).trim();
        if (kind.startsWith("app:") || kind.equals("apps")) {   // the app installer (core/Apps): outcomes only
            if (Apps.housekeeping(body)) return null;
            java.util.Map<String, String> st = Apps.parseStatus(rest);
            String pkg = st.get("pkg") != null ? st.get("pkg") : kind.substring(4);
            if (Apps.INSTALLED.equals(st.get("state"))) return "Instalou " + name(pkg, label) + ".";
            if (Apps.REMOVED.equals(st.get("state"))) return "Desinstalou " + name(pkg, label) + ".";
            String what = Apps.LINK_KEY.equals(pkg) ? "Adicionar um app" : name(pkg, label);
            return what + ": " + (st.get("msg") == null ? "algo deu errado." : st.get("msg"));
        }
        switch (kind) {
            case "started":
                return "O ajudante em segundo plano do LabsWill iniciou.";
            case "fg": {
                String prof = field(rest, "profile");
                boolean own = prof != null && !prof.equals(RemapModel.DEFAULT);
                return "Em primeiro plano: " + name(word(rest), label) + (own ? " (botões próprios)" : "") + ".";
            }
            case "boost":
                return "Boost: liberou " + num(field(rest, "freed_mb")) + " MB, encerrou " + apps(field(rest, "killed")) + ".";
            case "trim": {
                String why = field(rest, "why");
                String what = apps(field(rest, "trimmed")) + " devolveu " + num(field(rest, "freed_mb")) + " MB, nada encerrado.";
                if ("sleep".equals(why)) return "Trim quando a TV foi dormir: " + what;
                if ("interval".equals(why)) return "Trim programado: " + what;
                return "Trim: " + what;
            }
            case "autokill": {
                String k = field(rest, "killed");
                return k == null || k.isEmpty() ? "Encerramento automático: nada para encerrar." : "Encerrou automaticamente: " + names(k, label) + ".";
            }
            case "sleep_timer":
                return "off".equals(rest) ? "Timer de sono desligado." : "Timer de sono: " + rest + " min.";
            case "dns":
                if ("ok".equals(rest)) return "Verificação do DNS privado: a internet funciona ✓";
                if ("reverted".equals(rest)) return "DNS privado desligado: a internet parou de funcionar.";
                return "Verificação do DNS privado: " + rest;
            case "end": {
                String why = field(rest, "refused");
                String n = name(word(rest), label);
                if (why == null) return "Encerrou " + n + ".";
                return "Não deu para encerrar " + n + ": " + ("never".equals(why) ? "sempre protegido" : why) + ".";
            }
            case "end_all":
                return "Encerrar tudo: encerrou " + apps(field(rest, "killed")) + ".";
            case "freed": {
                long[] f = Lean.parseFreed(rest);
                if (f == null) return "Liberar espaço: " + rest;
                if (f[1] == 0) return "Liberar espaço: nada para liberar.";
                return "Liberou " + Math.max(0, f[0] / 1024) + " MB de " + apps(Long.toString(f[1])) + ".";
            }
            case "cleared": {
                Long kb = Lean.parseCleared(rest);
                return kb == null ? "Limpar caches: " + rest : "Limpou " + Math.max(0, kb / 1024) + " MB de caches de apps.";
            }
            case "tasks": case "task": case "tasks_end":
                return null;
            default:
                return body;
        }
    }

    /** First word of rest ("" when empty). */
    static String word(String rest) {
        int sp = rest.indexOf(' ');
        return sp < 0 ? rest : rest.substring(0, sp);
    }

    /** Value of "key=value" in rest, or null. */
    static String field(String rest, String key) {
        for (String t : rest.split("\\s+")) {
            if (t.startsWith(key + "=")) return t.substring(key.length() + 1);
        }
        return null;
    }

    static String num(String v) { return v == null || v.isEmpty() ? "?" : v; }

    static String apps(String n) {
        if ("1".equals(n)) return "1 app";
        return num(n) + " apps";
    }

    static String name(String pkg, Label label) {
        if (pkg == null || pkg.isEmpty()) return "?";
        String n = label == null ? null : label.of(pkg);
        return n == null || n.trim().isEmpty() ? pkg : n.trim();
    }

    /** "a,b,c" -> "A, B, C". */
    static String names(String csv, Label label) {
        StringBuilder sb = new StringBuilder();
        for (String p : csv.split(",")) {
            if (p.trim().isEmpty()) continue;
            sb.append(sb.length() > 0 ? ", " : "").append(name(p.trim(), label));
        }
        return sb.length() == 0 ? "nada" : sb.toString();
    }
}
