package com.gathin.tvhome.stickman;

import com.gathin.tvhome.stickman.core.cmd.StatusCmds;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gathin.tvhome.stickman.core.DeviceInfo;
import com.gathin.tvhome.stickman.core.StatusText;
import com.gathin.tvhome.stickman.core.Trouble;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RAM, CPU temperature, storage, Wi-Fi, Fire OS, daemon health and stickd's live STATUS lines.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Package renamed, the persisted-state class is now BridgeStore and the host activity is now ManagerActivity.
 */
public class StatusPage extends Page {
    static final long AUTO_REFRESH_MS = 30000;

    ManagerActivity a;
    TextView daemons, info, live, ram, temp, storage, wifi, os;
    /** "Start here" card, shown until a button has been changed. */
    LinearLayout start;
    long refreshedAt, liveShownAt = -1;
    /** App names for the Live activity lines (looked up once per package). */
    final StatusText.Label label = pkg -> ButtonEditor.appLabel(a, pkg);

    @Override public String title() { return "Status"; }

    @Override public String subtitle() { return "Se o gerenciador está funcionando, e como o aparelho está."; }

    @Override public View build(ManagerActivity act) {
        a = act;
        LinearLayout l = Theme.column(a);
        l.addView(Theme.title(a, title()));
        l.addView(Theme.subtitle(a, subtitle()));

        LinearLayout top = Theme.row(a);
        Button refresh = Theme.button(a, "Atualizar");
        refresh.setOnClickListener(v -> refresh());
        top.addView(refresh);
        info = Theme.text(a, "", 14, Theme.MUTED);
        info.setPadding(Theme.dp(a, 12), 0, 0, 0);
        top.addView(info);
        top.setPadding(0, 0, 0, Theme.dp(a, 12));
        l.addView(top);

        start = Theme.card(a);
        start.addView(Theme.heading(a, "Comece aqui"));
        start.addView(Theme.text(a, "1.  Controle → Ouvir, depois aperte no controle o botão que você quer mudar.\n"
            + "2.  Velocidade → Boost quando o aparelho estiver lento, depois Usar configurações recomendadas" + " para manter assim.\n"
            + (com.gathin.tvhome.stickman.core.Edition.STORE ? "3.  Sono → um timer de sono, ou manter a TV acordada enquanto um vídeo toca.\n\n"
                : "3.  Limpeza → Desativar tudo desliga os extras da Amazon; desfaça em Desativados pelo LabsWill.\n\n")
            + "Você pode fechar o gerenciador depois: seus botões continuam funcionando.", 15, Theme.TEXT));
        l.addView(start);

        LinearLayout d = Theme.card(a);
        d.addView(Theme.heading(a, "Serviços em segundo plano"));
        daemons = Theme.text(a, "", 16, Theme.TEXT);
        d.addView(daemons);
        l.addView(d);

        LinearLayout row1 = Theme.row(a), row2 = Theme.row(a);
        ram = stat(row1, "RAM");
        temp = stat(row1, "Temperatura da CPU");
        storage = stat(row1, "Armazenamento");
        wifi = stat(row2, "Wi-Fi");
        os = stat(row2, "Fire OS");
        l.addView(row1, new LinearLayout.LayoutParams(-1, -2));
        l.addView(row2, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout lv = Theme.card(a);
        lv.addView(Theme.heading(a, "Atividade ao vivo"));
        live = Theme.text(a, "", 14, Theme.TEXT);
        live.setLineSpacing(Theme.dp(a, 2), 1f);
        lv.addView(live);
        l.addView(lv);

        LinearLayout w = Theme.card(a);
        w.addView(Theme.heading(a, "Algo errado?"));
        w.addView(Theme.text(a, "Segure Voltar por 10 segundos: o controle volta ao normal até o gerenciador reiniciar.\n"
            + "Para desligar tudo e deixar o aparelho como estava: Ajustes → Desfazer tudo.", 14, Theme.MUTED));
        Button settings = Theme.button(a, "Abrir Ajustes");
        settings.setOnClickListener(v -> a.goTo("Settings"));
        w.addView(settings);
        l.addView(w);
        return Theme.scroll(a, l);
    }

    private TextView stat(LinearLayout row, String heading) {
        LinearLayout c = Theme.card(a);
        // same outer edges as the full-width cards: a gap only between tiles
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1f);
        lp.setMargins(row.getChildCount() == 0 ? 0 : Theme.dp(a, 12), 0, 0, Theme.dp(a, 12));
        c.setLayoutParams(lp);
        c.addView(Theme.heading(a, heading));
        TextView v = Theme.text(a, "–", 18, Theme.TEXT);
        c.addView(v);
        row.addView(c);
        return v;
    }

    void refresh() {
        // "Reading…" only once it really goes (Cancel on the other-VPN question must not leave it hanging)
        a.run(() -> { info.setText("Lendo…"); refreshedAt = System.currentTimeMillis(); },
            BridgeStore.enabled(a) ? Ensure.MARKER : null, StatusCmds.deviceInfo());
    }

    @Override public void onShow() {
        if (a == null) return;
        start.setVisibility(BridgeStore.hasRemap(a) && !BridgeStore.remap(a).codes().isEmpty() ? View.GONE : View.VISIBLE);
        if (System.currentTimeMillis() - refreshedAt > AUTO_REFRESH_MS && !Bridge.otherVpnActive(a)) refresh();
        else if (refreshedAt == 0) info.setText("Selecione Atualizar para ler o estado do aparelho.");
        onTick();
    }

    @Override public void onTick() {
        if (a == null) return;
        daemons.setText(daemonText());
        // a connect/auth failure produces no per-command callback
        if (!Bridge.busy && Bridge.lastResult.startsWith("FAIL") && Bridge.lastResultAt >= refreshedAt
                && "Lendo…".contentEquals(info.getText()))
            info.setText("Não deu para ler: " + Trouble.shortText(Bridge.lastResult));
        if (LogTail.statusAt != liveShownAt) {
            liveShownAt = LogTail.statusAt;
            live.setText(liveText(LogTail.statusLines()));
        }
    }

    /** Newest first, "HH:mm:ss  what happened" in plain words; housekeeping lines are left out. */
    String liveText(List<String> lines) {
        StringBuilder sb = new StringBuilder();
        for (int i = lines.size() - 1; i >= 0; i--) {
            String l = lines.get(i);
            int st = l.indexOf("STATUS ");
            String time = st < 0 ? "" : l.substring(0, st).trim();
            String text = StatusText.human(st < 0 ? l : l.substring(st), label);
            if (text == null) continue;
            if (sb.length() > 0) sb.append('\n');
            if (!time.isEmpty()) sb.append(time).append("  ");
            sb.append(text);
        }
        return sb.length() == 0 ? "Nada ainda. Boosts, timers de sono e apps encerrados automaticamente aparecem aqui." : sb.toString();
    }

    String daemonText() {
        String r = Bridge.lastResult;
        StringBuilder sb = new StringBuilder();
        String le = BridgeStore.lastEnsure(a);
        boolean down = false;
        if (!BridgeStore.enabled(a)) {
            // the last check predates the OFF: its "running" lines would be stale
            sb.append("O gerenciador está desligado: o controle funciona normalmente e nada roda em segundo plano.\n"
                + "Ligue-o de novo nos Ajustes.");
        } else if (le.isEmpty()) {
            sb.append("Ainda não verificado.");
        } else {
            String remap = BridgeStore.pid(le, "REMAPD"), stick = BridgeStore.pid(le, "STICKD");
            down = remap == null || stick == null;
            sb.append(line("Remapeamento de botões", remap)).append('\n');
            sb.append(line("Automação em segundo plano", stick)).append('\n');
            String remapLog = remapdLog(le);
            if (remapLog != null) sb.append("Erro do remapeador: ").append(remapLog).append('\n');
            String remote = com.gathin.tvhome.stickman.core.RemoteState.describe(le);
            if (remote != null && remap != null) sb.append(remote).append('\n');
            sb.append("Verificado às ").append(new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date(BridgeStore.lastEnsureAt(a))));
        }
        if (Bridge.busy) sb.append("\nFalando com o aparelho…");
        else if (r.startsWith("FAIL")) sb.append("\n\n").append(Trouble.advice(r));
        else if (down && BridgeStore.enabled(a)) sb.append("\nSelecione Atualizar para iniciar de novo.");
        return sb.toString();
    }

    static String line(String name, String pid) {
        return name + ":  " + (pid == null ? "não está rodando" : "rodando ✓");
    }

    /**
     * The flattened remapd.log tail the ensure report appends as {@code REMAPDLOG <tail>} when
     * remapd is down (SetupCmds.report), or null when the segment is absent or empty. The shell
     * joins the log's lines with " · " and leaves a trailing separator, which is dropped here.
     */
    static String remapdLog(String ensureOut) {
        if (ensureOut == null) return null;
        int i = ensureOut.indexOf("REMAPDLOG ");
        if (i < 0) return null;
        int start = i + "REMAPDLOG ".length();
        int end = ensureOut.indexOf('\n', start);
        String s = (end < 0 ? ensureOut.substring(start) : ensureOut.substring(start, end)).trim();
        while (s.endsWith("·")) s = s.substring(0, s.length() - 1).trim();
        return s.isEmpty() ? null : s;
    }

    @Override public void onResult(String cmd, String output, boolean ok) {
        if (a == null) return;
        // a later successful start (e.g. Try again in the trouble dialog) must not leave an old failure next to Refresh;
        // reading again would take the VPN once more, so just offer it
        if (ok && Ensure.MARKER.equals(cmd) && info.getText().toString().startsWith("Couldn't read"))
            info.setText(BridgeStore.pid(output, "REMAPD") != null
                ? "O gerenciador está rodando. Selecione Atualizar para ler o estado do aparelho."
                : "Selecione Atualizar para ler o estado do aparelho.");
        if (!StatusCmds.deviceInfo().equals(cmd)) return;
        if (!ok) { info.setText("Não deu para ler: " + Trouble.shortText(output)); return; }
        DeviceInfo d = DeviceInfo.parse(output);
        info.setText("Atualizado às " + new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date()));
        ram.setText(d.memTotalMb == 0 ? "–" : d.memAvailMb + " MB livres\nde " + d.memTotalMb + " MB");
        String t = d.cpuTemp();
        temp.setText(t == null ? "–" : t);
        storage.setText(d.storage == null ? "Indisponível" : d.storage.replace(" livres de ", " livres\nde "));
        StringBuilder w = new StringBuilder();
        if (d.rssi != 0) w.append(DeviceInfo.signal(d.rssi)).append(" (").append(d.rssi).append(" dBm)");
        if (d.ssid != null && !d.ssid.isEmpty()) w.append(w.length() > 0 ? "\n" : "").append(d.ssid);
        if (d.ip != null) w.append(w.length() > 0 ? "\n" : "").append(d.ip);
        wifi.setText(w.length() == 0 ? "–" : w.toString());
        os.setText(d.fireOs == null ? "–" : d.fireOs);
    }
}
