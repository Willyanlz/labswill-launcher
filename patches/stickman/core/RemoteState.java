package com.gathin.tvhome.stickman.core;

/**
 * remapd's view of the remote, from the "REMOTE <state>" line of the ensure report (remapd writes the state to
 * remote.state): {@code ok <name>}, {@code inject <name>} (keys replayed by the injector), {@code starting <name>}
 * (the injector is still starting), {@code passthrough <name>: <why>}, {@code notfound <name|name|...>}.
 * Fire OS 8 always gives "ok Amazon Fire TV Remote"; the other states are what older Fire OS versions and
 * unknown remotes run into, and the Status page has to say so in plain words.
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher.
 */
public final class RemoteState {
    private RemoteState() {}

    /** The state after "REMOTE ", or null when the report has none. */
    public static String of(String ensureOut) {
        if (ensureOut == null) return null;
        for (String l : ensureOut.split("\n")) {
            l = l.trim();
            if (l.startsWith("REMOTE ")) return l.substring(7).trim();
        }
        return null;
    }

    /** Lines for the Status page, or null when there is nothing to say. */
    public static String describe(String ensureOut) {
        String s = of(ensureOut);
        if (s == null || s.isEmpty()) return null;
        if (s.startsWith("ok ")) return "Controle:  " + s.substring(3) + " ✓";
        if (s.startsWith("inject "))
            return "Controle:  " + s.substring(7) + " ✓ (modo de compatibilidade)\n"
                + "Esta versão do Fire OS não tem controle virtual para apps, então o gerenciador reproduz os botões ele mesmo.";
        if (s.startsWith("starting "))
            return "Controle:  " + s.substring(9) + " (iniciando o modo de compatibilidade…)\n"
                + "O gerenciador está iniciando a parte que reproduz seus botões. Selecione Atualizar em alguns segundos.";
        if (s.startsWith("passthrough ")) {
            String rest = s.substring(12);
            int c = rest.lastIndexOf(": ");
            String name = c < 0 ? rest : rest.substring(0, c), why = c < 0 ? "" : rest.substring(c + 2);
            return "Controle:  " + name + " (limitado)\n"
                + "Esta versão do Fire OS não deixa o gerenciador substituir os botões do controle"
                + (why.isEmpty() ? "" : " (" + why + ")")
                + ". Botões remapeados executam a ação do gerenciador e ainda fazem o trabalho normal deles também.";
        }
        if (s.startsWith("notfound")) {
            String seen = s.length() > 9 ? s.substring(9).trim() : "";
            String list = seen.isEmpty() || seen.equals("-") ? "" : "\nDispositivos de entrada vistos: " + seen.replace("|", ", ");
            return "Controle:  ainda não encontrado\nAperte qualquer botão do controle e selecione Atualizar." + list;
        }
        return null;
    }
}
