package com.gathin.tvhome.stickman;

import com.gathin.tvhome.stickman.core.cmd.SleepCmds;
import com.gathin.tvhome.stickman.core.cmd.RemoteCmds;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gathin.tvhome.stickman.core.Actions;
import com.gathin.tvhome.stickman.core.LiveValues;
import com.gathin.tvhome.stickman.core.StickdConf;

/**
 * Screensaver, sleep / screen-off timeouts, stay-awake-for-media, the sleep timer and screen off.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Package renamed, the persisted-state class is now BridgeStore and the host activity is now ManagerActivity.
 */
public class SleepPage extends ApplyPage {
    static final String[] SLEEP_LABELS = { "Nunca", "15 min", "30 min", "60 min", "2 h" };
    /** secure sleep_timeout (ms); -1 = never. */
    static final long[] SLEEP_MS = { -1, 15 * 60000L, 30 * 60000L, 60 * 60000L, 120 * 60000L };
    static final String[] OFF_LABELS = { "5 min", "10 min", "15 min", "30 min", "Nunca" };
    /** system screen_off_timeout (ms); Integer.MAX_VALUE = never. */
    static final long[] OFF_MS = { 5 * 60000L, 10 * 60000L, 15 * 60000L, 30 * 60000L, Integer.MAX_VALUE };
    static final int[] TIMER_MIN = { 0, 15, 30, 60, 90 };

    Button[] saver, sleep, off, timer, media, cec;
    TextView timerInfo, saverNow, sleepNow, offNow, cecNow;
    long readAt;
    String timerShown;

    @Override public String title() { return "Sono"; }

    @Override public String subtitle() { return "Timer de sono, tela apagada e o que o aparelho faz quando você para de assistir."; }

    @Override public android.view.View build(ManagerActivity act) {
        LinearLayout l = start(act);

        LinearLayout t = card(l, "Timer de sono", "Pausa o que está tocando e coloca o aparelho para dormir, com um fade suave no último minuto.");
        timer = choices(t, new String[] { "Desligado", "15 min", "30 min", "60 min", "90 min" }, i -> {
            if (!stickdOn()) return;
            send(RemoteCmds.act(Actions.SLEEP_TIMER_SET, Integer.toString(TIMER_MIN[i])), "timer:" + i,
                i == 0 ? "Desligando o timer de sono…" : "Ajustando o timer de sono…");
        });
        timerInfo = Theme.autoHide(Theme.text(a, "", 14, Theme.TEXT));
        t.addView(timerInfo);

        LinearLayout so = card(l, "Desligar a tela", "Apaga a tela enquanto o áudio continua tocando. Qualquer botão traz ela de volta.");
        button(so, "Desligar a tela agora", v -> {
            if (stickdOn()) send(RemoteCmds.act(Actions.SCREEN_OFF, null), "screenoff", "Desligando a tela…");
        });

        LinearLayout m = card(l, "Ficar acordado enquanto a mídia" + " toca", "Impede o aparelho de dormir ou iniciar a proteção de tela no meio do filme.");
        media = choices(m, new String[] { "Ligado", "Desligado" }, i -> {
            StickdConf c = StickdConf.parse(BridgeStore.stickdText(a));
            if (c.stayAwakeMedia == (i == 0)) return;
            c.stayAwakeMedia = i == 0;
            applyStickdConf(c.serialize(), "conf");
            refresh();
        });

        LinearLayout ss = card(l, "Proteção de tela", "Mostra a proteção de tela quando nada é apertado por um tempo.");
        saver = choices(ss, new String[] { "Ligado", "Desligado" }, i ->
            send(SleepCmds.screensaver(i == 0), "saver:" + i, "Ajustando a proteção de tela…"));
        saverNow = now(ss);

        LinearLayout st = card(l, "Dormir depois de", "Quanto tempo o aparelho fica ocioso antes de dormir (a proteção de tela "
            + "pode vir antes). O Fire OS 8 pode ignorar isto.");
        sleep = choices(st, SLEEP_LABELS, i ->
            send(SleepCmds.sleepTimeout(SLEEP_MS[i]), "sleep:" + i, "Ajustando o tempo de sono…"));
        sleepNow = now(st);

        LinearLayout ot = card(l, "Desligar a tela depois de", "Quanto tempo sem apertar botão antes da proteção de tela ou de uma tela "
            + "escura começar. O Fire OS 8 pode ignorar isto.");
        off = choices(ot, OFF_LABELS, i ->
            send(SleepCmds.screenOffTimeout(OFF_MS[i]), "off:" + i, "Ajustando o tempo de tela apagada…"));
        offNow = now(ot);

        LinearLayout hc = card(l, "TV control (HDMI-CEC)", "Permite ao aparelho ligar sua TV e mudar para esta entrada, "
            + "e permite ao controle da TV controlar o aparelho. Desligue se a TV fica ligando sozinha ou trocando de entrada por conta própria.");
        cec = choices(hc, new String[] { "Ligado", "Desligado" }, i ->
            send(com.gathin.tvhome.stickman.core.Starve.hdmiCec(i == 0), "cec:" + i, "Setting TV control…"));
        cecNow = now(hc);

        refresh();
        return Theme.scroll(a, l);
    }

    void refresh() {
        boolean on = StickdConf.parse(BridgeStore.stickdText(a)).stayAwakeMedia;
        select(media, on ? 0 : 1);
        stored(saver, saverNow, "saver");
        stored(sleep, sleepNow, "sleep");
        stored(off, offNow, "off");
        stored(cec, cecNow, "cec");
    }

    /** Fallback until the live read answers: the last choice made here, else "unknown". */
    void stored(Button[] bs, TextView now, String key) {
        int i = pref(key, -1);
        select(bs, i);
        if (i < 0 && now.length() == 0) now.setText("Configuração atual: ainda não lida");
    }

    TextView now(LinearLayout card) {
        TextView t = Theme.autoHide(Theme.text(a, "", 14, Theme.MUTED));
        card.addView(t);
        return t;
    }

    /** Live values (read-only, once per page show); the stored choices stay the fallback. */
    void readLive() {
        if (Bridge.otherVpnActive(a) || Bridge.busy && readAt != 0) return;
        readAt = System.currentTimeMillis();
        String cmd = SleepCmds.read() + "; " + com.gathin.tvhome.stickman.core.Starve.HDMI_READ;
        mine.put(cmd, "live");
        Bridge.run(a, cmd, false);
    }

    void showLive(String out) {
        String sv = LiveValues.value(out, "SAVER"), sl = LiveValues.value(out, "SLEEP"), of = LiveValues.value(out, "OFF");
        live(saver, saverNow, "saver", LiveValues.saver(sv), sv == null ? "unknown" : sv);
        live(sleep, sleepNow, "sleep", LiveValues.indexOfMs(SLEEP_MS, sl), LiveValues.describeMs(sl));
        live(off, offNow, "off", LiveValues.indexOfMs(OFF_MS, of), LiveValues.describeMs(of));
        Boolean c = com.gathin.tvhome.stickman.core.Starve.parseCec(out);
        if (c != null) live(cec, cecNow, "cec", c ? 0 : 1, "");
    }

    /** Select the chip matching the live value; when none matches say what it is instead. */
    void live(Button[] bs, TextView now, String key, int i, String desc) {
        if (i >= 0) { putPref(key, i); select(bs, i); now.setText(""); return; }
        select(bs, -1);
        now.setText("Atual: " + desc);
    }

    @Override public void onShow() {
        if (a == null) return;
        refresh();
        readLive();
    }

    @Override public void onTick() {
        if (a == null) return;
        String s = LogTail.status("sleep_timer");
        String v = s == null ? null : s.trim();
        // no STATUS line seen yet: the state is unknown, so no chip is selected
        String show = v == null ? "Timer de sono: sem notícias do ajudante em segundo plano do LabsWill ainda."
            : "off".equals(v) ? "O timer de sono está desligado." : "Timer de sono: " + v + " min.";
        if (!show.equals(timerShown)) {
            timerShown = show;
            timerInfo.setText(show);
            int sel = -1;
            if ("off".equals(v)) sel = 0;
            else if (v != null) for (int i = 1; i < TIMER_MIN.length; i++) if (v.equals(Integer.toString(TIMER_MIN[i]))) sel = i;
            select(timer, sel);
        }
    }

    @Override String describe(String kind, String out) {
        if (kind.equals("live")) { showLive(out); return null; }
        if (kind.equals("conf")) return BridgeStore.pid(out, "STICKD") != null ? "Salvo ✓" : "Salvo, mas a automação em segundo plano não está rodando: veja o Status.";
        if (kind.equals("screenoff")) return null;  // the black screen is the answer; a message would only show after it
        int c = kind.indexOf(':');
        String k = kind.substring(0, c);
        int i = Integer.parseInt(kind.substring(c + 1));
        switch (k) {
            case "timer":
                select(timer, i);
                return i == 0 ? "Timer de sono desligado." : "Timer de sono ajustado para " + TIMER_MIN[i] + " min.";
            case "saver": putPref("saver", i); select(saver, i); saverNow.setText(""); return "Proteção de tela " + (i == 0 ? "ligada." : "desligada.");
            case "sleep": putPref("sleep", i); select(sleep, i); sleepNow.setText(""); return "Dormir depois de: " + SLEEP_LABELS[i] + ".";
            case "cec": putPref("cec", i); select(cec, i); cecNow.setText("");
                return "TV control (HDMI-CEC) " + (i == 0 ? "ligado." : "desligado.");
            case "off": putPref("off", i); select(off, i); offNow.setText(""); return "Desligar a tela depois de: " + OFF_LABELS[i] + ".";
            default: return out;
        }
    }
}
