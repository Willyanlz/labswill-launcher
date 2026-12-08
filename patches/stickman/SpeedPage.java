package com.gathin.tvhome.stickman;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gathin.tvhome.stickman.core.Actions;
import com.gathin.tvhome.stickman.core.BgTime;
import com.gathin.tvhome.stickman.core.BootStart;
import com.gathin.tvhome.stickman.core.Catalog;
import com.gathin.tvhome.stickman.core.Commands;
import com.gathin.tvhome.stickman.core.Lean;
import com.gathin.tvhome.stickman.core.LiveValues;
import com.gathin.tvhome.stickman.core.ResultText;
import com.gathin.tvhome.stickman.core.StickdConf;
import com.gathin.tvhome.stickman.core.Starve;
import com.gathin.tvhome.stickman.core.cmd.SpeedCmds;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Boost / Trim, the one-press recommended setup, lean memory, auto-close (stickd.conf), keep-asleep apps and
 * animation speed. Every result line says what actually happened ("Nothing to close", "closed 2 apps").
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Package renamed, the persisted-state class is now BridgeStore and the host activity is now ManagerActivity.
 */
public class SpeedPage extends ApplyPage {
    static final int[] INTERVALS = { 0, 5, 15, 30, 60 };
    static final float[] ANIM = { 1f, 0.5f, 0f };
    /** The chips for {@link #ANIM}: plain words instead of "0.5×". */
    static final String[] ANIM_LABELS = { "Normal", "Rápida", "Desligadas" };
    static final long BOOST_TIMEOUT_MS = 20000;
    static final String NO_ANSWER = "Sem resposta do aparelho em 20 s. Veja a página Status: a automação em segundo plano está rodando?";
    static final String READING = "Lendo as configurações atuais…";

    static final String BOOT_SEP = "---stickman-asleep---";
    static final int[] TRIM_MIN = { 0, 0, 15, 60 };
    static final String[] TRIM_LABELS = { "Desligado", "Quando a TV dorme", "A cada 15 min", "A cada hora" };
    static final String[] TRIM_SAID = { "Trim automático desligado.", "Apps ociosos recebem Trim sempre que a TV dorme.",
        "Apps ociosos recebem Trim a cada 15 minutos.", "Apps ociosos recebem Trim a cada hora." };

    Button[] onLeave, interval, anim, lean, doze, cpu, quiet, trimAuto;
    TextView boostInfo, lists, animNow, leanNow;
    /** When the live animation scale was last read (0 = not yet). */
    long readAt;
    /** When Boost / Trim was pressed (0 = not waiting for its STATUS line). */
    long boostAt, trimAt;
    /** Last LEAN read: the level and whether the CPU limit is on (both live in one Android setting). */
    int leanLevel;
    boolean cpuOn;
    /** What to say when the pending stickd.conf save completes (null = a plain "Saved"). */
    String savedMsg;
    /** Bridge commands of a running "Use recommended settings" still to answer (0 = none). */
    int recPending;

    @Override public String title() { return "Velocidade"; }

    @Override public String subtitle() { return "Boost agora, memória livre e nada de apps rodando nas suas costas."; }

    @Override public android.view.View build(ManagerActivity act) {
        LinearLayout l = start(act);

        LinearLayout b = card(l, "Boost", "Parece lento? O Boost fecha os apps que você deixou abertos em segundo plano e faz Trim "
            + "da memória. O app em uso, a tela inicial, o que está tocando e seus apps de nunca fechar ficam em paz.");
        LinearLayout br = Theme.row(a);
        button(br, "Boost agora", v -> boost());
        button(br, "Trim de memória", v -> trim());
        b.addView(br);
        b.addView(Theme.text(a, "O Trim não fecha nada: todo app que não está na frente devolve a memória que "
            + "não precisa (serviços da Amazon incluídos).", 13, Theme.MUTED));
        boostInfo = Theme.autoHide(Theme.text(a, "", 15, Theme.TEXT));
        b.addView(boostInfo);

        LinearLayout lm = card(l, "Memória enxuta", "Mantém o aparelho rápido entre Boosts: o Android guarda menos apps ociosos na "
            + "memória, e a RAM vai para o que você está assistindo. Equilibrado serve para a maioria dos aparelhos; Máximo libera mais, mas apps que você "
            + "deixou demoram mais para reabrir.");
        button(lm, "Usar configurações recomendadas…", v -> recommended());
        lm.addView(Theme.text(a, "Apps ociosos mantidos na memória", 14, Theme.MUTED));
        lean = choices(lm, new String[] { "Desligado", "Equilibrado", "Máximo" }, i ->
            send(SpeedCmds.memory(i, cpuOn), "lean:" + i, "Ajustando a memória enxuta…"));
        lm.addView(Theme.text(a, "Sono profundo com a TV desligada: apps em segundo plano descansam até você ligar de novo", 14, Theme.MUTED));
        doze = choices(lm, new String[] { "Ligado", "Desligado" }, i ->
            send(i == 0 ? SpeedCmds.dozeOn() : SpeedCmds.dozeOff(), "doze:" + i, "Ajustando o sono profundo…"));
        lm.addView(Theme.text(a, "Limite de CPU em segundo plano: um app que mantém o aparelho ocupado enquanto você não usa é fechado", 14, Theme.MUTED));
        cpu = choices(lm, new String[] { "Ligado", "Desligado" }, i ->
            send(SpeedCmds.cpuLimit(Math.max(leanLevel, 0), i == 0), "cpu:" + i, "Ajustando o limite de CPU…"));
        lm.addView(Theme.text(a, "Menos despertares: apps em segundo plano acordam o aparelho com menos frequência (algumas atualizações deles chegam um pouco depois)", 14, Theme.MUTED));
        quiet = choices(lm, new String[] { "Ligado", "Desligado" }, i ->
            send(SpeedCmds.quiet(i == 0), "quiet:" + i, "Ajustando os despertares…"));
        lm.addView(Theme.text(a, "Trim automático de apps ociosos (nada é fechado)", 14, Theme.MUTED));
        trimAuto = choices(lm, TRIM_LABELS, i -> {
            StickdConf c = conf();
            c.trimOnSleep = i == 1;
            c.trimIntervalMin = TRIM_MIN[i];
            save(c, TRIM_SAID[i]);
        });
        leanNow = Theme.autoHide(Theme.text(a, "", 14, Theme.MUTED));
        lm.addView(leanNow);

        LinearLayout k = card(l, "Fechar apps automaticamente", "Fecha os apps que você deixou para trás 10 s depois que você muda para outro, "
            + "para não ficarem na memória. A tela inicial, o que está tocando e seus apps de nunca fechar ficam em paz.");
        k.addView(Theme.text(a, "Fechar apps quando eu sair deles", 14, Theme.MUTED));
        onLeave = choices(k, new String[] { "Ligado", "Desligado" }, i -> {
            StickdConf c = conf();
            if (c.onLeave == (i == 0)) return;
            c.onLeave = i == 0;
            save(c, i == 0 ? "Fechamento automático ligado: os apps que você deixa são fechados após 10 s." : "Fechamento automático desligado: os apps ficam abertos até você fechar.");
        });
        k.addView(Theme.text(a, "Fechar também os apps em segundo plano a cada…", 14, Theme.MUTED));
        String[] il = new String[INTERVALS.length];
        for (int i = 0; i < il.length; i++) il[i] = INTERVALS[i] == 0 ? "Desligado" : INTERVALS[i] + " min";
        interval = choices(k, il, i -> {
            StickdConf c = conf();
            if (c.intervalMin == INTERVALS[i]) return;
            c.intervalMin = INTERVALS[i];
            save(c, INTERVALS[i] == 0 ? "Fechamento programado desligado." : "Os apps em segundo plano também são fechados a cada " + INTERVALS[i] + " minutos.");
        });
        LinearLayout r = Theme.row(a);
        button(r, "Nunca fechar…", v -> pickList(true));
        button(r, "Sempre matar…", v -> pickList(false));
        k.addView(r);
        lists = Theme.text(a, "", 14, Theme.MUTED);
        k.addView(lists);

        LinearLayout s = card(l, "Manter dormindo / Faminto", "Impede um app de rodar nas suas costas. Dormindo: ele não "
            + "inicia em segundo plano até você abrir. Faminto: ele também não mantém o aparelho acordado nem foge de "
            + "ser fechado, e é fechado agora se estiver em segundo plano.");
        s.addView(Theme.text(a, "Escolha um app de…", 14, Theme.MUTED));
        LinearLayout sr = Theme.row(a);
        button(sr, "Apps em segundo plano…", v -> send(SpeedCmds.BG_TIME_CMD, "bg", "Lendo as últimas " + BgTime.HOURS + " horas…"));
        button(sr, "Iniciam na inicialização…", v -> send(SpeedCmds.bootApps(BOOT_SEP), "boot", "Lendo os apps de inicialização…"));
        s.addView(sr);
        LinearLayout sr2 = Theme.row(a);
        button(sr2, "Seus apps…", v -> pickAsleep());
        if (!com.gathin.tvhome.stickman.core.Edition.STORE)
            button(sr2, "Serviços da Amazon…", v -> send(SpeedCmds.AMAZON_SERVICES_CMD, "svc", "Lendo os serviços da Amazon…"));
        s.addView(sr2);
        s.addView(Theme.text(a, "Apps em segundo plano: quem rodou nas suas costas nas últimas " + BgTime.HOURS + " horas, os mais "
            + "ocupados primeiro. Iniciam na inicialização: apps que se abrem sozinhos quando o aparelho liga.", 13, Theme.MUTED));
        button(s, "Acordar um app…", v -> send(SpeedCmds.ASLEEP_LIST_CMD, "list", "Lendo…"));
        s.addView(Theme.text(a, "Mudou de ideia? Acordar um app lista o que está dormindo ou faminto e volta tudo ao normal.", 13, Theme.MUTED));

        LinearLayout an = card(l, "Velocidade das animações", "Rápida deixa os menus mais ágeis; Desligadas pula as animações de vez.");
        anim = choices(an, ANIM_LABELS, i ->
            send(Commands.animation(ANIM[i]), "anim:" + i, "Ajustando as animações…"));
        animNow = Theme.autoHide(Theme.text(a, "", 14, Theme.MUTED));
        an.addView(animNow);

        refresh();
        return Theme.scroll(a, l);
    }

    StickdConf conf() { return StickdConf.parse(BridgeStore.stickdText(a)); }

    /** Saves the edited stickd.conf; msg (plain words) is shown once the stick has it, instead of a bare "Saved". */
    void save(StickdConf c, String msg) {
        savedMsg = msg;
        applyStickdConf(c.serialize(), "conf");
        refresh();
    }

    void refresh() {
        StickdConf c = conf();
        select(onLeave, c.onLeave ? 0 : 1);
        int sel = 0;
        for (int i = 0; i < INTERVALS.length; i++) if (INTERVALS[i] == c.intervalMin) sel = i;
        select(interval, sel);
        select(trimAuto, c.trimIntervalMin >= 60 ? 3 : c.trimIntervalMin > 0 ? 2 : c.trimOnSleep ? 1 : 0);
        lists.setText("Nunca fechar ★: " + names(c.whitelist) + "\nSempre matar ⚡: " + names(c.blacklist));
        select(anim, pref("anim", -1));
        if (pref("anim", -1) < 0 && animNow.length() == 0) animNow.setText("Atual: desconhecido");
    }

    /** Live animation scale + lean state (read-only, once per page show); the stored choice stays the fallback. */
    void readLive() {
        if (Bridge.otherVpnActive(a) || Bridge.busy && readAt != 0) return;
        readAt = System.currentTimeMillis();
        if (leanNow.length() == 0 && !anySelected(lean)) leanNow.setText(READING);   // the chips show nothing until it answers
        String cmd = SpeedCmds.withLeanRead(LiveValues.ANIM_READ);
        mine.put(cmd, "live");
        Bridge.run(a, cmd, false);
    }

    static boolean anySelected(Button[] bs) {
        for (Button b : bs) if (b.isSelected()) return true;
        return false;
    }

    /** Selects the Lean memory / deep sleep chips from a LEAN line (no chip when the stick has other values). */
    void showLean(String out) {
        int[] v = Lean.parse(out);
        if (v == null) return;
        leanLevel = v[0];
        cpuOn = v.length > 2 && v[2] == 1;
        select(lean, v[0]);
        select(doze, v[1] == 1 ? 0 : 1);
        select(cpu, cpuOn ? 0 : 1);
        select(quiet, v.length > 3 && v[3] == 1 ? 0 : 1);
        leanNow.setText(v[0] < 0 ? "Atual: valores personalizados definidos fora do gerenciador" : "");
    }

    void showLive(String out) {
        showLean(out);
        String v = LiveValues.value(out, "ANIM");
        int i = LiveValues.indexOfScale(ANIM, v);
        // the live value wins over the stored choice: no chip matches -> none selected, say what it is
        if (i >= 0) { putPref("anim", i); select(anim, i); animNow.setText(""); }
        else { select(anim, -1); animNow.setText("Atual: " + LiveValues.describeScale(v)); }
    }

    String names(Set<String> pkgs) {
        if (pkgs.isEmpty()) return "none";
        StringBuilder sb = new StringBuilder();
        for (String p : pkgs) sb.append(sb.length() > 0 ? ", " : "").append(ButtonEditor.appLabel(a, p));
        return sb.toString();
    }

    /** Installed launchable apps, minus Stickman; minus every protected package (Net Filter, home, ...) when asked. */
    List<String[]> apps(boolean dropProtected) {
        List<String[]> out = new ArrayList<>();
        for (String[] app : ButtonEditor.launchables(a)) {
            if (app[1].equals(a.getPackageName())) continue;
            if (dropProtected && Catalog.isProtected(app[1])) continue;
            out.add(app);
        }
        return out;
    }

    /** Keep-asleep / Starve picker: protected packages (Net Filter's proxy, home, Stickman, updates, ...) are never offered. */
    void pickAsleep() { pickFrom(apps(true), "Manter qual app dormindo?"); }

    void pickFrom(final List<String[]> apps, String title) { pickFrom(apps, null, title); }

    /** rows: what each entry shows (null = its name); apps[i] = {name, pkg}. */
    void pickFrom(final List<String[]> apps, String[] rows, String title) {
        if (apps.isEmpty()) { say("Não deu para listar os apps instalados."); return; }
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = rows != null ? rows[i] : apps.get(i)[0];
        new ThemedDialog(a).title(title).items(names, w -> chooseLevel(apps.get(w))).cancel("Cancelar").show();
    }

    /** Boot-start apps with their asleep/starved state; choosing one offers Keep asleep / Starve. */
    void pickBoot(String out) {
        int s = out.indexOf(BOOT_SEP);
        List<String> pkgs = BootStart.parse(s < 0 ? out : out.substring(0, s));
        Map<String, Boolean> st = Starve.parseList(s < 0 ? "" : out.substring(s + BOOT_SEP.length()));
        result.setText("");
        if (pkgs.isEmpty()) { say("Nenhum app se inicia sozinho na inicialização."); return; }
        List<String[]> apps = new ArrayList<>();
        String[] rows = new String[pkgs.size()];
        for (int i = 0; i < rows.length; i++) {
            String p = pkgs.get(i), n = ButtonEditor.appLabel(a, p);
            apps.add(new String[] { n, p });
            Boolean b = st.get(p);
            rows[i] = n + (b == null ? "" : b ? "  · faminto" : "  · dormindo");
        }
        pickFrom(apps, rows, ResultText.apps(pkgs.size()) + " iniciam na inicialização: manter um dormindo?");
    }

    /** Who ran in the background over the last hours, busiest first; choosing one offers Keep asleep / Starve. */
    void pickBackground(String out) {
        List<BgTime.Entry> es = BgTime.parse(out);
        result.setText("");
        if (es.isEmpty()) { say("Nada rodou em segundo plano que valha mencionar nas últimas " + BgTime.HOURS + " horas."); return; }
        List<String[]> apps = new ArrayList<>();
        String[] rows = new String[es.size()];
        for (int i = 0; i < rows.length; i++) {
            BgTime.Entry e = es.get(i);
            String n = ButtonEditor.appLabel(a, e.pkg);
            apps.add(new String[] { n, e.pkg });
            rows[i] = n + "  · " + e.pct + "% do tempo" + (e.avgMb > 0 ? "  · ~" + e.avgMb + " MB" : "");
        }
        pickFrom(apps, rows, "Mais ocupados em segundo plano, últimas " + BgTime.HOURS + " horas");
    }

    /** Keep asleep (gentle, enough for most apps) first; Starve is the stronger option; Cancel keeps the focus. */
    void chooseLevel(final String[] app) {
        new ThemedDialog(a).title(app[0])
            .message("Manter dormindo: " + app[0] + " não inicia em segundo plano até você abrir. Basta para a maioria dos apps.\n\n"
                + "Faminto: ele também não mantém o aparelho acordado nem roda serviço em segundo plano para fugir de ser fechado, e é "
                + "fechado agora se estiver em segundo plano. As notificações, downloads ou funções de Alexa dele podem parar de funcionar.\n\n"
                + "Serviços centrais da Amazon que o Fire OS mantém vivos ignoram isto. Desfaça com Acordar um app.")
            .button("Manter dormindo", () -> send(Starve.apply(app[1], false), "asleep:" + app[0], "Colocando " + app[0] + " para dormir…"))
            .button("Faminto", () -> send(Starve.apply(app[1], true), "starved:" + app[0], "Deixando " + app[0] + " faminto…"))
            .cancel("Cancelar").focusButton(2).show();
    }

    /** Enabled Amazon packages minus protected ones, labelled by app name (falls back to the package). */
    void pickService(String out) {
        List<String[]> apps = new ArrayList<>();
        for (String line : out.split("\n")) {
            String p = line.trim();
            if (!p.startsWith("package:")) continue;
            p = p.substring(8);
            if (!ButtonEditor.validPkg(p) || Catalog.isProtected(p)) continue;
            String n = ButtonEditor.appLabel(a, p);
            if (n.equals(p) && Catalog.label(p) != null) n = Catalog.label(p);
            apps.add(new String[] { n.equals(p) ? p : n + "  (" + p + ")", p });
        }
        java.util.Collections.sort(apps, (x, y) -> x[0].compareToIgnoreCase(y[0]));
        result.setText("");
        pickFrom(apps, "Qual serviço da Amazon?");
    }

    /** Multi-choice picker for the whitelist (any app) or the always-kill blacklist (protected apps excluded). */
    void pickList(final boolean white) {
        final List<String[]> apps = apps(!white);
        if (apps.isEmpty()) { say("Não deu para listar os apps instalados."); return; }
        final StickdConf c = conf();
        final Set<String> set = white ? c.whitelist : c.blacklist;
        String[] names = new String[apps.size()];
        final boolean[] on = new boolean[apps.size()];
        for (int i = 0; i < names.length; i++) { names[i] = apps.get(i)[0]; on[i] = set.contains(apps.get(i)[1]); }
        new ThemedDialog(a).title(white ? "Nunca fechar estes apps ★" : "Sempre matar estes apps ⚡")
            .message(white ? "Boost, fechamento automático e Encerrar tudo deixam eles em paz."
                : "Fechados toda vez que você sai deles, mesmo com o fechamento automático desligado.")
            .multi(names, on)
            .button("Salvar", () -> {
                set.clear();
                for (int i = 0; i < on.length; i++) if (on[i]) set.add(apps.get(i)[1]);
                if (!white) for (java.util.Iterator<String> it = set.iterator(); it.hasNext(); ) if (Catalog.isProtected(it.next())) it.remove();   // removeIf is API 24
                if (white) c.blacklist.removeAll(set); else c.whitelist.removeAll(set);
                save(c, (white ? "Nunca fechar ★: " : "Sempre matar ⚡: ") + names(set));
            })
            .cancel("Cancelar").show();
    }

    /** One press for the sensible defaults, listed in plain words; Apply is focused: nothing is closed or disabled. */
    void recommended() {
        StringBuilder sb = new StringBuilder();
        for (String s : Lean.RECOMMENDED_STEPS) sb.append("•  ").append(s).append('\n');
        new ThemedDialog(a).title("Usar as configurações recomendadas?")
            .message(sb + "\nNada é fechado ou desativado, e toda configuração pode ser desfeita abaixo.")
            .button("Aplicar", this::applyRecommended).cancel("Cancelar").focusButton(0).show();
    }

    /** The chips' own commands, queued as one apply (so another VPN is asked about once); the last answer reports. */
    void applyRecommended() {
        final String[] cmds = SpeedCmds.recommended();
        final StickdConf c = conf();
        if (c.trimIntervalMin == 0) c.trimOnSleep = true;   // a timed trim already covers sleep: keep it
        final List<String> all = new ArrayList<>();
        for (int i = 0; i < cmds.length; i++) { mine.put(cmds[i], "rec:" + i); all.add(cmds[i]); }
        if (BridgeStore.enabled(a)) { mine.put(Ensure.MARKER, "rec:conf"); all.add(Ensure.MARKER); }
        recPending = all.size();
        a.run(() -> {
            BridgeStore.saveStickdText(a, c.serialize());
            refresh();
            result.setText("Aplicando as configurações recomendadas…");
            pendingSince = System.currentTimeMillis();
            h.removeCallbacks(timeout);
            h.postDelayed(timeout, PENDING_TIMEOUT_MS);
        }, all.toArray(new String[0]));
    }

    /** Boost closes apps: ask first (focus on Cancel). */
    void boost() {
        if (!stickdOn()) return;
        ThemedDialog.confirm(a, "Boost agora?", "Fechar os apps que você deixou abertos em segundo plano e fazer Trim da memória? O app "
            + "em uso, a tela inicial, o que está tocando e seus apps de nunca fechar ficam em paz.", "Boost", this::boostNow);
    }

    void boostNow() {
        boostAt = System.currentTimeMillis();
        boostInfo.setText("Fazendo Boost…");
        send(Commands.act(Actions.BOOST, null), "boost", "Fazendo Boost…");
    }

    /** Trim closes nothing: no confirmation needed. */
    void trim() {
        if (!stickdOn()) return;
        trimAt = System.currentTimeMillis();
        boostInfo.setText("Fazendo Trim…");
        send(Commands.act(Actions.TRIM, null), "trim", "Fazendo Trim…");
    }

    @Override public void onShow() {
        if (a == null) return;
        refresh();
        readLive();
    }

    @Override public void onTick() {
        if (a == null) return;
        long now = System.currentTimeMillis();
        if (boostAt != 0) {
            String st = LogTail.status("boost");
            if (st != null && LogTail.statusAt("boost") >= boostAt - 1000) {
                boostAt = 0;
                String s = ResultText.boost(st);
                say(s != null ? s : "Boost concluído: " + st);
                boostInfo.setText(result.getText());
            } else if (now - boostAt > BOOST_TIMEOUT_MS && !Bridge.busy) {
                boostAt = 0;
                boostInfo.setText(NO_ANSWER);
                result.setText(NO_ANSWER);
            }
        }
        if (trimAt != 0) {
            String st = LogTail.status("trim");
            if (st != null && LogTail.statusAt("trim") >= trimAt - 1000) {
                trimAt = 0;
                String s = ResultText.trim(st);
                say(s != null ? s : "Trim concluído: " + st);
                boostInfo.setText(result.getText());
            } else if (now - trimAt > BOOST_TIMEOUT_MS && !Bridge.busy) {
                trimAt = 0;
                boostInfo.setText(NO_ANSWER);
                result.setText(NO_ANSWER);
            }
        }
        // a connect failure gives no per-command answer: don't say "Reading…" forever
        if (readAt != 0 && now - readAt > PENDING_TIMEOUT_MS && !Bridge.busy && READING.contentEquals(leanNow.getText()))
            leanNow.setText("Não deu para ler as configurações atuais. Escolher uma opção aplica mesmo assim.");
    }

    @Override public void onResult(String cmd, String output, boolean ok) {
        boolean live = "live".equals(mine.get(cmd));
        super.onResult(cmd, output, ok);
        if (live && !ok && READING.contentEquals(leanNow.getText()))
            leanNow.setText("Não deu para ler as configurações atuais. Escolher uma opção aplica mesmo assim.");
    }

    @Override String describe(String kind, String out) {
        if (kind.equals("live")) { showLive(out); return null; }
        if (kind.equals("boost") || kind.equals("trim")) return null;   // the STATUS line reports the outcome
        if (kind.startsWith("rec:")) {
            if (!kind.equals("rec:conf")) showLean(out);
            if (--recPending > 0) return null;
            recPending = 0;
            // split after "settings": the command-registry lint reads that word plus a lowercase one as a command
            return "Configurações recomendadas" + " aplicadas ✓";
        }
        if (kind.startsWith("cpu:")) {
            showLean(out);
            return kind.endsWith("0") ? "Limite de CPU em segundo plano ligado: um app abusando da CPU em segundo plano é fechado em até um minuto."
                : "Limite de CPU em segundo plano desligado: os padrões do Android voltaram.";
        }
        if (kind.startsWith("quiet:")) {
            showLean(out);
            return kind.endsWith("0") ? "Menos despertares ligado: apps em segundo plano podem acordar o aparelho no máximo a cada 15 minutos."
                : "Despertares de volta aos padrões do Android.";
        }
        if (kind.equals("boot")) { pickBoot(out); return null; }
        if (kind.equals("bg")) { pickBackground(out); return null; }
        if (kind.equals("conf")) {
            String m = savedMsg != null ? savedMsg : "Salvo ✓";
            savedMsg = null;
            return BridgeStore.pid(out, "STICKD") != null ? m : "Salvo, mas a automação em segundo plano não está rodando (veja a página Status).";
        }
        if (kind.startsWith("anim:")) {
            int i = Integer.parseInt(kind.substring(5));
            putPref("anim", i);
            select(anim, i);
            animNow.setText("");
            return "Animações: " + ANIM_LABELS[i] + ".";
        }
        if (kind.startsWith("lean:")) {
            showLean(out);
            int i = Integer.parseInt(kind.substring(5));
            return i == 0 ? "Memória enxuta desligada: os padrões do Android voltaram."
                : "Memória enxuta: " + (i == 1 ? "Equilibrado" : "Máximo") + ". O Android mantém até " + Lean.CAP[i] + " apps ociosos e fecha o resto.";
        }
        if (kind.startsWith("doze:")) {
            showLean(out);
            return kind.endsWith("0") ? "Sono profundo ligado: apps em segundo plano descansam com a TV desligada (o Filtro de rede e o gerenciador continuam funcionando)."
                : "Sono profundo desligado.";
        }
        if (kind.equals("svc")) { pickService(out); return null; }
        if (kind.startsWith("asleep:")) return kind.substring(7) + " is kept asleep: it won't start in the background until you open it.";
        if (kind.startsWith("starved:")) return kind.substring(8) + " is starved: it can't run in the background until you open it.";
        if (kind.startsWith("awake:")) return kind.substring(6) + " runs normally again.";
        if (kind.equals("list")) { showAsleep(out); return null; }
        return out;
    }

    /** Asleep & starved apps (from the originals journal); choosing one lets it run normally again. */
    void showAsleep(String out) {
        Map<String, Boolean> m = Starve.parseList(out);
        // Amazon's reporting apps are quieted from the Privacy page: not "apps" the user put to sleep here
        int reporting = 0;
        for (String p : com.gathin.tvhome.stickman.core.Telemetry.packages()) if (m.remove(p) != null) reporting++;
        if (m.isEmpty()) {
            say(reporting > 0 && !com.gathin.tvhome.stickman.core.Edition.STORE ? "Nenhum app está dormindo ou faminto (os apps de relatório da Amazon estão silenciados: veja Privacidade)."
                : "Nenhum app está dormindo ou faminto.");
            return;
        }
        result.setText("");
        final List<String> pkgs = new ArrayList<>(m.keySet());
        final String[] names = new String[pkgs.size()];
        for (int i = 0; i < names.length; i++) names[i] = ButtonEditor.appLabel(a, pkgs.get(i));
        String[] rows = new String[names.length];
        for (int i = 0; i < rows.length; i++) rows[i] = names[i] + (m.get(pkgs.get(i)) ? "  · faminto" : "  · dormindo");
        new ThemedDialog(a).title("Dormindo e faminto: escolha um para acordar").items(rows, w -> {
            final String n = names[w];
            final String pkg = pkgs.get(w);
            ThemedDialog.confirm(a, "Acordar " + n + "?", n + " poderá rodar em segundo plano de novo.", "Acordar",
                () -> send(SpeedCmds.wake(pkg), "awake:" + n, "Deixando " + n + " rodar normalmente…"));
        }).cancel("Fechar").show();
    }
}
