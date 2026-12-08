package com.gathin.tvhome.stickman;

import com.gathin.tvhome.stickman.core.cmd.SetupCmds;
import com.gathin.tvhome.stickman.core.cmd.SettingsCmds;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.gathin.tvhome.stickman.core.Originals;
import com.gathin.tvhome.stickman.core.Ota;
import com.gathin.tvhome.stickman.core.ResultText;
import com.gathin.tvhome.stickman.core.Trouble;

import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Master switch, restore defaults / undo everything, fixes (clock, stuck proxy) and the last result.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Package renamed, the persisted-state class is now BridgeStore and the host activity is now ManagerActivity. Port adaptations: the Updates card (self-update belongs to the launcher's SelfUpdater) and the Remote timing card (remapping is Stage 3) were removed, together with everything only they used.
 */
public class SettingsPage extends Page {
    ManagerActivity a;
    Button master;
    TextView masterInfo, result, last;
    /** command -> how to describe its result */
    final Map<String, String> mine = new HashMap<>();
    String lastShown;

    @Override public String title() { return "Ajustes"; }

    @Override public String subtitle() { return "Desligar o gerenciador, desfazer o que ele mudou, correções."; }

    @Override public View build(ManagerActivity act) {
        a = act;
        LinearLayout l = Theme.column(a);
        l.addView(Theme.title(a, title()));
        l.addView(Theme.subtitle(a, subtitle()));
        // one place for every outcome on this page (plus a toast, so it's seen wherever the focus is)
        result = Theme.autoHide(Theme.text(a, "", 15, Theme.ACCENT));
        result.setPadding(0, 0, 0, Theme.dp(a, 8));
        l.addView(result);

        LinearLayout c1 = Theme.card(a);
        c1.addView(Theme.heading(a, "Gerenciador LabsWill"));
        masterInfo = Theme.text(a, "", 14, Theme.MUTED);
        c1.addView(masterInfo);
        master = Theme.button(a, "");
        master.setOnClickListener(v -> toggleMaster());
        c1.addView(master);
        l.addView(c1);

        LinearLayout c4 = Theme.card(a);
        c4.addView(Theme.heading(a, "Desfazer"));
        c4.addView(Theme.text(a, "Restaurar padrões devolve cada configuração que o gerenciador mudou no aparelho (DNS, animações, sono "
            + "e protetor de tela, controle da TV, limites de memória e de segundo plano, atualizações do Fire OS) e religa os apps que ele desativou ou "
            + "manteve dormindo. O gerenciador continua ligado e seus mapeamentos de botões são mantidos.\n"
            + "Desfazer tudo faz o mesmo e desliga o gerenciador: o aparelho volta a ficar como estava.", 14, Theme.MUTED));
        LinearLayout r4 = Theme.row(a);
        Button restore = Theme.button(a, "Restaurar padrões…");
        restore.setOnClickListener(v -> ThemedDialog.confirm(a, "Restaurar padrões?",
            "Devolver cada configuração que o gerenciador mudou no aparelho e religar os apps que ele desativou ou manteve dormindo?\n\n"
            + "O gerenciador continua ligado e seus mapeamentos de botões são mantidos.", "Restaurar", this::restoreDefaults));
        r4.addView(restore);
        Button undo = Theme.button(a, "Desfazer tudo…");
        undo.setOnClickListener(v -> ThemedDialog.confirm(a, "Desfazer tudo?",
            "O gerenciador desliga: seu controle volta ao normal, os apps que ele desativou ou manteve dormindo são religados"
            + ", e as configurações do aparelho" + " voltam aos valores da Amazon (atualizações do Fire OS incluídas).\n\n"
            + "Seus mapeamentos de botões ficam guardados para quando você ligar o gerenciador de novo.", "Desfazer tudo", this::undoEverything));
        r4.addView(undo);
        c4.addView(r4);
        l.addView(c4);

        LinearLayout c3 = Theme.card(a);
        c3.addView(Theme.heading(a, "Correções"));
        c3.addView(Theme.text(a, "Corrigir relógio: quando a data ou a hora do aparelho estão erradas (apps podem recusar login ou reprodução). "
            + "Limpar proxy travado: quando todo app diz que não há internet depois que um app de proxy como o Net Filter foi removido.", 14, Theme.MUTED));
        LinearLayout r3 = Theme.row(a);
        Button clock = Theme.button(a, "Corrigir relógio");
        clock.setOnClickListener(v -> fixClock());
        r3.addView(clock);
        Button proxy = Theme.button(a, "Limpar proxy travado");
        proxy.setOnClickListener(v -> send(SettingsCmds.clearDeadProxy(), "proxy", "Verificando o proxy…"));
        r3.addView(proxy);
        c3.addView(r3);
        l.addView(c3);

        LinearLayout c5 = Theme.card(a);
        c5.addView(Theme.heading(a, "Última alteração"));
        last = Theme.text(a, "", 14, Theme.TEXT);
        c5.addView(last);
        l.addView(c5);

        refresh();
        return Theme.scroll(a, l);
    }

    void refresh() {
        boolean on = BridgeStore.enabled(a);
        master.setText(on ? "Desligar o gerenciador" : "Ligar o gerenciador");
        masterInfo.setText(on
            ? "LIGADO: os botões do seu controle estão remapeados e a automação em segundo plano roda. DESLIGADO devolve o controle na hora e para os dois."
            : "DESLIGADO: o controle funciona normalmente e nada roda em segundo plano.");
    }

    void say(String s) {
        result.setText(s);
        Toast.makeText(a, s, Toast.LENGTH_SHORT).show();
    }

    void send(String cmd, String kind, String pending) {
        if (cmd == null) return;
        mine.put(cmd, kind);
        a.run(() -> result.setText(pending), cmd);
    }

    void toggleMaster() {
        if (BridgeStore.enabled(a)) {
            // OFF stops remapping and automation: ask first (Cancel focused)
            ThemedDialog.confirm(a, "Desligar o gerenciador?", "Seu controle volta ao normal e a automação em segundo plano "
                + "para até você ligar o gerenciador de novo.\n\nO que o gerenciador mudou no aparelho (apps desativados, DNS, …) "
                + "fica como está: Desfazer tudo devolve isso também.", "Desligar", () -> {
                mine.put(SetupCmds.stop(), "stop");
                a.run(() -> { BridgeStore.setEnabled(a, false); refresh(); }, SetupCmds.stop());
            });
        } else {
            a.run(() -> { BridgeStore.setEnabled(a, true); refresh(); }, Ensure.MARKER);
        }
    }

    /** The update-freeze undo: only the full edition can freeze, so only it thaws. */
    static String thaw() { return com.gathin.tvhome.stickman.core.Edition.STORE ? "" : Ota.thawScript() + "; "; }

    /** Replays the originals journal (and thaws OTA); Stickman stays on. */
    void restoreDefaults() {
        BridgeStore.setOtaFrozen(a, false);
        send(thaw() + Originals.restoreScript(), "restore", "Restoring…");
    }

    /** Master OFF followed by Restore defaults, in one go: exactly the two commands those buttons send. */
    void undoEverything() {
        final String stop = SetupCmds.stop();
        final String restore = thaw() + Originals.restoreScript();
        mine.put(stop, "undo-stop");
        mine.put(restore, "undo");
        a.run(() -> {
            BridgeStore.setOtaFrozen(a, false);
            BridgeStore.setEnabled(a, false);
            refresh();
            result.setText("Desligando o gerenciador e devolvendo o aparelho…");
        }, stop, restore);
    }

    void fixClock() {
        result.setText("Buscando a hora em google.com…");
        new Thread(() -> {
            final long t = fetchTime();
            a.runOnUiThread(() -> {
                if (t <= 0) { say("Não deu para alcançar o servidor de hora. O aparelho está online?"); return; }
                send(SettingsCmds.setTime(t), "clock", "Ajustando o relógio para "
                    + new SimpleDateFormat("d MMM yyyy HH:mm", new Locale("pt", "BR")).format(new Date(t)) + "…");
            });
        }, "fixclock").start();
    }

    /** Date header of an https HEAD request (https only: a plain-http Date could be spoofed). */
    static long fetchTime() {
        for (String u : new String[] { "https://www.google.com" }) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(u).openConnection();
                c.setRequestMethod("HEAD");
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(5000);
                c.setReadTimeout(5000);
                c.connect();
                long t0 = System.nanoTime();
                long d = c.getHeaderFieldDate("Date", 0);
                if (d > 0) return d + (System.nanoTime() - t0) / 1000000;
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return -1;
    }

    @Override public void onShow() { if (a != null) { refresh(); } }

    @Override public void onTick() {
        if (a == null) return;
        String s = Bridge.busy ? "Trabalhando…" : Bridge.lastResult.isEmpty() ? ResultText.human("")
            : ResultText.human(Bridge.lastResult) + "  ·  " + new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(Bridge.lastResultAt));
        if (!s.equals(lastShown)) { lastShown = s; last.setText(s); }
    }

    @Override public void onResult(String cmd, String output, boolean ok) {
        if (a == null) return;
        String kind = mine.remove(cmd);
        if (kind == null) return;
        if (!ok) { say(Trouble.shortText(output)); return; }
        switch (kind) {
            case "proxy":
                if (output.contains("PROXY cleared")) say("Stuck proxy cleared.");
                else if (output.contains("PROXY kept")) say("The proxy is in use (e.g. Net Filter), so it was left alone.");
                else if (output.contains("PROXY none")) say("No proxy is set.");
                else say(output);
                break;
            case "clock": say("Relógio ajustado. " + output); break;
            case "restore": say("Padrões restaurados: as configurações do aparelho" + " e os apps voltaram aos da Amazon. O gerenciador continua ligado."); break;
            case "stop": say("Parado. O controle funciona normalmente."); break;
            case "undo-stop": break;   // the "undo" result reports the whole thing
            case "undo": say("Tudo desfeito: o gerenciador está desligado e o aparelho voltou a ficar como estava."); break;
            default: say(output);
        }
    }
}
