package com.gathin.tvhome.stickman;

import android.graphics.Typeface;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gathin.tvhome.stickman.core.AmazonUninstall;
import com.gathin.tvhome.stickman.core.Catalog;
import com.gathin.tvhome.stickman.core.Commands;
import com.gathin.tvhome.stickman.core.Debloat;
import com.gathin.tvhome.stickman.core.Lean;
import com.gathin.tvhome.stickman.core.Ota;
import com.gathin.tvhome.stickman.core.Originals;
import com.gathin.tvhome.stickman.core.ResultText;
import com.gathin.tvhome.stickman.core.cmd.DebloatCmds;
import com.gathin.tvhome.stickman.core.cmd.OtaCmds;

import java.util.List;

/**
 * Recommended Amazon extras to disable (one-press Disable all), the "Disabled by LabsWill" undo list, storage
 * tools, the after-update check, the Fire OS update freeze and the advanced list.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Package renamed, the persisted-state class is now BridgeStore and the host activity is now ManagerActivity.
 */
public class DebloatPage extends ApplyPage {
    static final long AUTO_READ_MS = 30000;
    static final String ADVANCED_WARNING = "Estes são apps de sistema da própria Amazon. O LabsWill já esconde os que sabe "
        + "serem essenciais, mas desativar um desconhecido pode quebrar alguma função (Alexa, a loja, espelhamento…). "
        + "Tudo que você desativar aqui pode ser reativado em Desativados pelo LabsWill ou com Restaurar tudo.";

    LinearLayout recBox, advBox, oursBox;
    Button advToggle, restoreAll, disableAll;
    boolean advShown;
    Debloat model;
    long readAt;
    /** OTA freeze state; null until the first state read comes back. */
    Boolean otaFrozen;
    long otaReadAt;
    TextView otaStatus;
    Button otaBtn;

    @Override public String title() { return "Limpeza"; }

    @Override public String subtitle() { return "Desligue os extras da Amazon. Tudo pode ser desfeito."; }

    @Override public android.view.View build(ManagerActivity act) {
        LinearLayout l = start(act);
        LinearLayout top = Theme.row(a);
        button(top, "Atualizar lista", v -> read());
        l.addView(top);

        LinearLayout rc = card(l, "Recomendados", "Extras da Amazon que é seguro desligar: anúncios, promoções, relatórios de uso "
            + "e sobras. Início, Configurações, atualizações, controles e o Filtro de rede nunca podem ser desativados aqui.");
        disableAll = button(rc, "Desativar todos…", v -> confirmDisableAll());
        recBox = Theme.column(a);
        rc.addView(recBox);

        LinearLayout ours = card(l, "Desativados pelo LabsWill", "Sua lista de desfazer. Se alguma função parar de funcionar, reative o app dela "
            + "aqui: é instantâneo e nada mais muda.");
        oursBox = Theme.column(a);
        ours.addView(oursBox);
        // the text is split after "settings": the command-registry lint reads that word plus a lowercase one as a command
        restoreAll = button(ours, "Restaurar tudo…", v -> ThemedDialog.confirm(a, "Restaurar tudo?",
            "Reativar todos os apps que o LabsWill desativou? As outras configurações" + " ficam como estão.", "Restaurar",
            () -> send(DebloatCmds.thenRead(DebloatCmds.restoreAll(Originals.FILE)), "restore", "Restaurando apps…")));

        LinearLayout st = card(l, "Armazenamento", "Recupera espaço sem mudar o que está instalado ou configurado.");
        LinearLayout str = Theme.row(a);
        button(str, "Liberar espaço…", v -> ThemedDialog.confirm(a, "Liberar espaço?",
            "A Amazon continua baixando atualizações para apps mesmo depois de desativados. Isto remove essas atualizações dos "
            + "apps que o LabsWill desativou, voltando à versão pequena embutida (eles continuam desativados).\n\nSe você reativar um "
            + "depois, a Appstore atualiza ele de novo.", "Liberar espaço",
            () -> { freeAt = System.currentTimeMillis(); send(DebloatCmds.freeSpaceDetached(), "freeing", "Liberando espaço…"); }));
        button(str, "Limpar caches dos apps…", v -> ThemedDialog.confirm(a, "Limpar os caches dos apps?",
            "Apaga os arquivos de cache de todos os apps (miniaturas, páginas baixadas) e otimiza o armazenamento. Os apps recriam os "
            + "caches conforme você usa; nada do que você configurou se perde.", "Limpar caches",
            () -> { clearAt = System.currentTimeMillis(); send(DebloatCmds.clearCachesDetached(), "clearing", "Limpando caches…"); }));
        st.addView(str);

        LinearLayout un = card(l, "Desinstalar apps da Amazon", "A Amazon permite remover alguns dos apps dela de verdade. O LabsWill "
            + "abre a página da própria Amazon para o app: aperte Desinstalar lá. Só fica um marcador minúsculo embutido, e você "
            + "pode pegar o app de volta na Appstore.");
        LinearLayout unr = Theme.row(a);
        button(unr, "Mostrar apps…", v -> send(DebloatCmds.AMAZON_LIST_CMD, "amzlist", "Lendo a lista da Amazon…"));
        button(unr, "Atualizações baixadas…", v -> send(DebloatCmds.UPDATES_LIST_CMD, "updlist", "Lendo as atualizações de apps da Amazon…"));
        un.addView(unr);
        un.addView(Theme.text(a, "Atualizações baixadas: outros apps da Amazon mantêm uma cópia completa baixada por cima da versão pequena "
            + "embutida. Para apps desligados, o LabsWill pode remover essa cópia.", 13, Theme.MUTED));

        LinearLayout ck = card(l, "Verificar depois de uma atualização", "Atualizações do Fire OS podem reativar apps desativados sem avisar e "
            + "desfazer Manter dormindo / Faminto. Isto encontra o que voltou e oferece desligar de novo.");
        button(ck, "Verificar agora", v -> send(com.gathin.tvhome.stickman.core.Starve.checkScript(), "check", "Verificando…"));

        LinearLayout oc = card(l, "Atualizações de sistema do Fire OS", "Congelar para as atualizações de sistema do Fire OS até você descongelar. "
            + "O Fire OS protege o atualizador dele, então o LabsWill suspende ele em vez de desativar, e reaplica o congelamento "
            + "na inicialização. As atualizações de apps da Appstore não são afetadas.");
        otaStatus = Theme.text(a, "Verificando…", 15, Theme.MUTED);
        oc.addView(otaStatus);
        otaBtn = button(oc, "Congelar atualizações…", v -> confirmOta());

        LinearLayout ad = card(l, "Avançado", "Todos os outros apps da Amazon. Para quem sabe o que está desligando.");
        advToggle = button(ad, "Mostrar lista avançada…", v -> {
            if (advShown) { advShown = false; render(); return; }
            ThemedDialog.confirm(a, "Cuidado", ADVANCED_WARNING, "Mostrar", () -> { advShown = true; render(); });
        });
        advBox = Theme.column(a);
        ad.addView(advBox);

        render();
        return Theme.scroll(a, l);
    }

    void read() {
        readAt = System.currentTimeMillis();
        send(DebloatCmds.READ_CMD, "read", "Lendo a lista de apps…");
    }

    /** The app whose Amazon page Stickman opened; on return the page says whether it was removed. */
    String amzOpened, amzOpenedLabel;
    long amzOpenedKb;

    @Override public void onShow() {
        appLabels.clear();   // apps may have been installed/updated since the last show
        if (a == null || Bridge.otherVpnActive(a)) return;
        if (amzOpened != null) send(DebloatCmds.AMAZON_LIST_CMD, "amzcheck", "Verificando " + amzOpenedLabel + "…");
        if (System.currentTimeMillis() - readAt > AUTO_READ_MS) read();
        if (otaFrozen == null || System.currentTimeMillis() - otaReadAt > AUTO_READ_MS)
            send(OtaCmds.state(), "otastate", "Verificando o estado das atualizações…");
    }

    void render() {
        boolean had = a.focusInPage();
        renderRows();
        renderOta();
        a.keepFocusInPage(had);   // removing the focused row must not throw focus to the sidebar
    }

    /** Update-freeze card: status line + the Freeze/Unfreeze button label. */
    void renderOta() {
        if (otaStatus == null || otaBtn == null) return;
        if (otaFrozen == null) {
            otaStatus.setText("Verificando…");
            otaStatus.setTextColor(Theme.MUTED);
            otaBtn.setText("Congelar atualizações…");
        } else if (otaFrozen) {
            otaStatus.setText("Congelado: as atualizações de sistema do Fire OS estão bloqueadas até você descongelar.");
            otaStatus.setTextColor(Theme.ACCENT);
            otaBtn.setText("Descongelar atualizações…");
        } else {
            otaStatus.setText("Liberado: o Fire OS pode baixar e instalar atualizações de sistema.");
            otaStatus.setTextColor(Theme.MUTED);
            otaBtn.setText("Congelar atualizações…");
        }
    }

    void confirmOta() {
        if (Boolean.TRUE.equals(otaFrozen)) {
            ThemedDialog.confirm(a, "Permitir atualizações do Fire OS de novo?",
                "O Fire OS poderá baixar e instalar atualizações de sistema de novo. As atualizações de apps não são afetadas.",
                "Descongelar", () -> {
                    BridgeStore.setOtaFrozen(a, false);
                    send(OtaCmds.thawThenState(), "otathaw", "Descongelando…");
                });
        } else {
            ThemedDialog.confirm(a, "Congelar as atualizações de sistema?",
                "Impede o Fire OS de baixar ou instalar atualizações de sistema até você descongelar. Os apps continuam "
                + "atualizando pela Appstore.\n\nO Fire OS protege o atualizador dele, então o LabsWill suspende ele em vez de desativar. "
                + "O congelamento é reaplicado na inicialização.", "Congelar", () -> {
                    BridgeStore.setOtaFrozen(a, true);
                    send(OtaCmds.freezeThenState(), "otafreeze", "Congelando atualizações…");
                });
        }
    }

    void renderRows() {
        recBox.removeAllViews();
        oursBox.removeAllViews();
        advBox.removeAllViews();
        advToggle.setText(advShown ? "Ocultar lista avançada" : "Mostrar lista avançada…");
        // nothing to restore: no focusable, active-looking button
        restoreAll.setVisibility(model != null && !model.disabledByUs.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
        boolean anyRec = model != null && !model.recommended().isEmpty();
        disableAll.setVisibility(anyRec ? android.view.View.VISIBLE : android.view.View.GONE);
        if (anyRec) disableAll.setText("Desativar todos os " + model.recommended().size() + "…");
        if (model == null) {
            oursBox.addView(Theme.text(a, "Ainda não lido.", 14, Theme.MUTED));
            recBox.addView(Theme.text(a, "Selecione Atualizar lista para ler os apps.", 14, Theme.MUTED));
            return;
        }
        List<String[]> rec = model.recommended();
        if (rec.isEmpty()) recBox.addView(Theme.text(a, "Nada mais para desativar ✓", 15, Theme.TEXT));
        for (String[] r : rec) {
            final String pkg = r[0], label = r[1];
            LinearLayout row = Theme.row(a);
            LinearLayout txt = Theme.column(a);
            TextView name = Theme.text(a, label, 16, Theme.TEXT);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            txt.addView(name);
            txt.addView(Theme.text(a, r[2], 13, Theme.MUTED));
            row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
            button(row, "Desativar", v -> confirmDisable(pkg, label));
            recBox.addView(row);
        }

        if (model.disabledByUs.isEmpty()) oursBox.addView(Theme.text(a, "Nenhum: nada foi desativado.", 14, Theme.MUTED));
        for (final String pkg : model.disabledByUs) {
            LinearLayout row = Theme.row(a);
            final String lb = label(pkg);
            row.addView(Theme.text(a, lb, 15, Theme.TEXT), new LinearLayout.LayoutParams(0, -2, 1f));
            button(row, "Reativar", v -> confirmEnable(pkg, lb));
            oursBox.addView(row);
        }

        if (advShown) {
            List<String> adv = model.advanced();
            if (adv.isEmpty()) advBox.addView(Theme.text(a, "Nenhum outro app da Amazon.", 14, Theme.MUTED));
            else advBox.addView(Theme.text(a, adv.size() + " apps, de A a Z. Desativar pede confirmação antes; você pode reativar qualquer um "
                + "em Desativados pelo LabsWill.", 14, Theme.MUTED));
            java.util.List<String[]> rows = new java.util.ArrayList<>();
            for (String pkg : adv) rows.add(new String[] { appLabel(pkg), pkg });
            java.util.Collections.sort(rows, (x, y) -> x[0].compareToIgnoreCase(y[0]));
            for (String[] r : rows) {
                final String pkg = r[1], label = r[0];
                LinearLayout row = Theme.row(a);
                LinearLayout txt = Theme.column(a);
                TextView name = Theme.text(a, label, 16, Theme.TEXT);
                name.setTypeface(Typeface.DEFAULT_BOLD);
                txt.addView(name);
                if (!label.equals(pkg)) txt.addView(Theme.text(a, pkg, 13, Theme.MUTED));
                row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
                button(row, "Desativar", v -> confirmDisable(pkg, label));
                advBox.addView(row);
            }
        }
    }

    /** Name for a disabled package: the catalogue's, else the installed app's label, else the package itself. */
    String label(String pkg) {
        String l = Catalog.label(pkg);
        if (l != null) return l;
        l = appLabel(pkg);
        return l == null || l.trim().isEmpty() ? pkg : l;
    }

    /** App labels for the advanced list, looked up once per page show (not on every render). */
    final java.util.Map<String, String> appLabels = new java.util.HashMap<>();

    String appLabel(String pkg) {
        String l = appLabels.get(pkg);
        if (l == null) { l = ButtonEditor.appLabel(a, pkg); appLabels.put(pkg, l); }
        return l;
    }

    /** Re-enabling changes a package too: ask first, Cancel focused. */
    void confirmEnable(final String pkg, final String label) {
        final String cmd = cmdAndRead(DebloatCmds.enableOne(pkg, Originals.FILE));
        if (cmd == null) return;
        ThemedDialog.confirm(a, "Reativar " + label + "?",
            "Ele volta ao jeito que a Amazon entregou. Você pode desativar de novo em Recomendados ou Avançado.\n\n" + pkg,
            "Reativar", () -> send(cmd, "enabled:" + label, "Reativando " + label + "…"));
    }

    static String cmdAndRead(String cmd) { return DebloatCmds.thenRead(cmd); }

    /** Says what the app does (when the catalogue knows) and how to undo; the package name comes last. */
    void confirmDisable(final String pkg, String label) {
        final String cmd = cmdAndRead(Commands.debloat(pkg, true));
        if (cmd == null) { say(label + " é protegido e não pode ser desativado."); return; }
        String why = Catalog.why(pkg);
        ThemedDialog.confirm(a, "Desativar " + label + "?",
            (why == null ? "" : why + ".\n\n") + "Você pode reativar quando quiser em \"Desativados pelo LabsWill\" ou com "
            + "Restaurar tudo.\n\n" + pkg, "Desativar",
            () -> send(cmd, "disabled:" + label, "Desativando " + label + "…"));
    }

    void confirmDisableAll() {
        if (model == null) return;
        List<String[]> rec = model.recommended();
        String script = Debloat.disableAllScript(rec);
        if (script == null) return;
        final String cmd = cmdAndRead(script);
        StringBuilder keep = new StringBuilder();
        for (String[] r : rec) if (r[2].contains("keep if")) keep.append(keep.length() == 0 ? "" : ", ").append(r[1]);
        ThemedDialog.confirm(a, "Desativar todos os " + rec.size() + "?",
            "Desliga todos os apps em Recomendados."
            + (keep.length() > 0 ? "\n\nInclui " + keep + ": pule isto se você usa eles." : "")
            + "\n\nVocê pode reativar qualquer um em \"Desativados pelo LabsWill\" ou com Restaurar tudo.",
            "Desativar todos", () -> send(cmd, "disabledall", "Desativando " + ResultText.apps(rec.size()) + "…"));
    }

    /** When Free up space / Clear caches was started (0 = not waiting for its STATUS line). */
    long freeAt, clearAt;

    @Override public void onTick() {
        if (a == null) return;
        if (freeAt != 0) {
            String st = LogTail.status("freed");
            if (st != null && LogTail.statusAt("freed") >= freeAt - 1000) {
                freeAt = 0;
                long[] f = Lean.parseFreed(st);
                say(f == null ? "Liberar espaço: " + st : f[1] == 0 ? "Nada para liberar: nenhum dos apps desativados tem atualizações guardadas."
                    : "Liberados " + Math.max(0, f[0] / 1024) + " MB de " + ResultText.apps(f[1]) + ".");
            } else if (System.currentTimeMillis() - freeAt > 5 * 60000) {
                freeAt = 0;
                say("Liberar espaço não respondeu em 5 minutos.");
            }
        }
        if (clearAt != 0) {
            String st = LogTail.status("cleared");
            if (st != null && LogTail.statusAt("cleared") >= clearAt - 1000) {
                clearAt = 0;
                Long kb = Lean.parseCleared(st);
                say(kb == null ? "Limpar caches: " + st : kb <= 0 ? "Os caches já estavam limpos: nada para limpar."
                    : "Limpados " + (kb < 1024 ? "menos de 1" : Long.toString(kb / 1024)) + " MB de caches de apps e o armazenamento foi otimizado.");
            } else if (System.currentTimeMillis() - clearAt > 5 * 60000) {
                clearAt = 0;
                say("Limpar caches não respondeu em 5 minutos.");
            }
        }
    }

    /** Shows the check result; when something came back on, offers to switch it off again. */
    String checked(String out) {
        int n = com.gathin.tvhome.stickman.core.Starve.checkedCount(out);
        if (n < 0) return "A verificação falhou: " + firstLine(out);
        if (n == 0) return "Nada para verificar ainda: o LabsWill não desligou nada.";
        final java.util.List<String[]> dr = com.gathin.tvhome.stickman.core.Starve.parseDrift(out);
        if (dr.isEmpty()) return "Todos os " + n + " continuam desligados ✓";
        final String fix = com.gathin.tvhome.stickman.core.Starve.fixScript(dr);
        StringBuilder sb = new StringBuilder();
        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
        for (String[] d : dr) if (seen.add(d[1])) {
            String what = "pkg".equals(d[0]) ? "turned back on" : "can run in the background again";
            sb.append("• ").append(label(d[1])).append(": ").append(what).append('\n');
        }
        if (fix == null) return dr.size() + " item(ns) voltaram, mas agora estão protegidos, então ficaram como estavam.";
        ThemedDialog.confirm(a, dr.size() + " voltaram", sb.toString().trim() + "\n\nDesligar eles de novo?", "Desligar",
            () -> send(DebloatCmds.thenRead(fix), "fixed", "Desligando eles de novo…"));
        return dr.size() + " de " + n + " voltaram.";
    }

    /** Amazon's uninstallable apps: removed ones are listed too, so the user sees the whole picture. */
    void showAmazonApps(String out) {
        final List<AmazonUninstall.App> apps = AmazonUninstall.parse(out);
        if (apps.isEmpty()) {
            say(AmazonUninstall.complete(out) ? "A Amazon não lista nenhum app removível neste aparelho." : "Não deu para ler a lista da Amazon.");
            return;
        }
        result.setText("");
        String[] rows = new String[apps.size()];
        for (int i = 0; i < rows.length; i++) {
            AmazonUninstall.App ap = apps.get(i);
            rows[i] = label(ap.pkg) + "  ·  " + (ap.installed() ? (ap.kb / 1024) + " MB" : "removido ✓");
        }
        new ThemedDialog(a).title("Apps da Amazon que você pode desinstalar").items(rows, w -> {
            AmazonUninstall.App ap = apps.get(w);
            String lb = label(ap.pkg);
            if (!ap.installed()) { say(lb + " já foi removido: só ficou o marcador minúsculo embutido dele."); return; }
            ThemedDialog.confirm(a, "Desinstalar " + lb + "?", "O LabsWill abre a página da Amazon para " + lb + ". Aperte Desinstalar "
                + "lá, confirme e depois aperte Voltar para voltar aqui.\n\nIsto libera cerca de " + (ap.kb / 1024) + " MB.",
                "Abrir a página", () -> {
                    amzOpened = ap.pkg; amzOpenedLabel = lb; amzOpenedKb = ap.kb;
                    send(AmazonUninstall.open(ap.pkg), "amzopen", "Opening Amazon's page for " + lb + "…");
                });
        }).cancel("Fechar").show();
    }

    /** Amazon apps with a downloaded update: off ones can drop it; on ones would re-download it, so offer to switch off first. */
    void showUpdates(String out) {
        final List<AmazonUninstall.Update> ups = AmazonUninstall.parseUpdates(out);
        if (ups.isEmpty()) { say("Nenhum app da Amazon tem uma atualização baixada para remover."); return; }
        result.setText("");
        String[] rows = new String[ups.size()];
        for (int i = 0; i < rows.length; i++) {
            AmazonUninstall.Update u = ups.get(i);
            rows[i] = label(u.pkg) + "  ·  " + (u.kb / 1024) + " MB  ·  "
                + (Catalog.isProtected(u.pkg) ? "parte do Fire OS" : u.disabled ? "desligado: pode remover" : "ligado");
        }
        new ThemedDialog(a).title("Atualizações de apps baixadas").items(rows, w -> {
            final AmazonUninstall.Update u = ups.get(w);
            final String lb = label(u.pkg);
            final String mb = (u.kb / 1024) + " MB";
            if (Catalog.isProtected(u.pkg)) { say(lb + " faz parte do Fire OS: o LabsWill deixa ele em paz."); return; }
            if (u.disabled) {
                ThemedDialog.confirm(a, "Remover a atualização de " + lb + "?", "Libera cerca de " + mb + ". " + lb + " volta à versão pequena "
                    + "embutida e continua desligado. Se você ligar ele de novo, a Appstore baixa a atualização outra vez.",
                    "Remover", () -> send(AmazonUninstall.removeUpdate(u.pkg), "updremoved:" + lb + ":" + mb, "Removendo a atualização de " + lb + "…"));
                return;
            }
            String why = Catalog.why(u.pkg);
            ThemedDialog.confirm(a, "Desligar " + lb + " e remover a atualização dele?", lb + " está ligado, então a Amazon baixaria a "
                + "atualização de novo. O LabsWill pode desligar ele primeiro e depois remover a atualização (cerca de " + mb + ")."
                + (why != null ? "\n\nO que ele faz: " + why + "." : "") + "\n\nVocê pode ligar ele de novo em Desativados pelo LabsWill.",
                "Desligar e remover", () -> send(AmazonUninstall.switchOffAndRemove(u.pkg),
                    "updremoved:" + lb + ":" + mb, "Desligando " + lb + "…"));
        }).cancel("Fechar").show();
    }

    /** Back from Amazon's page: was the app removed? */
    String amazonChecked(String out) {
        String pkg = amzOpened, lb = amzOpenedLabel;
        long kb = amzOpenedKb;
        amzOpened = null;
        if (pkg == null) return null;
        for (AmazonUninstall.App ap : AmazonUninstall.parse(out)) {
            if (!ap.pkg.equals(pkg)) continue;
            return ap.installed() ? lb + " ainda está instalado. Use Mostrar apps… de novo para tentar outra vez."
                : lb + " foi removido ✓  Cerca de " + (kb / 1024) + " MB liberados.";
        }
        return null;
    }

    @Override String describe(String kind, String out) {
        if (kind.equals("amzlist")) { showAmazonApps(out); return null; }
        if (kind.equals("updlist")) { showUpdates(out); return null; }
        if (kind.startsWith("updremoved:")) {
            String[] k = kind.split(":", 3);
            if (out != null && out.contains(Debloat.SEP)) { model = Debloat.parse(out); render(); }   // the undo list gains the app
            return out != null && out.contains("UPDATE_REMOVED") ? k[1] + ": atualização removida ✓  Cerca de " + k[2] + " liberados."
                : "Não deu para remover a atualização de " + k[1] + ": " + firstLine(out);
        }
        if (kind.equals("amzcheck")) return amazonChecked(out);
        if (kind.equals("amzopen")) return "Aperte Desinstalar na página da Amazon e depois Voltar.";
        if (kind.equals("otastate") || kind.equals("otafreeze") || kind.equals("otathaw")) {
            otaFrozen = Ota.parseFrozen(out);
            otaReadAt = System.currentTimeMillis();
            renderOta();
            if (kind.equals("otastate")) return null;
            BridgeStore.setOtaFrozen(a, otaFrozen);   // the device is the truth, not what we asked for
            if (kind.equals("otafreeze")) return otaFrozen ? "As atualizações de sistema do Fire OS estão congeladas." : "Não deu para congelar as atualizações: " + firstLine(out);
            return otaFrozen ? "O descongelamento não pegou: " + firstLine(out) : "As atualizações de sistema do Fire OS estão liberadas de novo.";
        }
        if (kind.equals("check")) return checked(out);
        if (out.contains(Debloat.SEP)) { model = Debloat.parse(out); render(); }
        if (kind.equals("read")) { result.setText(""); return null; }
        if (kind.equals("restore")) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("RESTORED (\\d+)").matcher(out);
            return m.find() ? "Reativou " + ResultText.apps(Long.parseLong(m.group(1))) + "." : "Restaurado.";
        }
        if (kind.equals("freeing")) {
            if (!out.contains("FREEING")) { freeAt = 0; return "Não deu para começar: " + firstLine(out); }
            return "Liberando espaço… isso pode levar um ou dois minutos.";
        }
        if (kind.equals("clearing")) {
            if (!out.contains("CLEARING")) { clearAt = 0; return "Não deu para começar: " + firstLine(out); }
            return "Limpando caches…";
        }
        if (kind.equals("fixed")) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("FIXED (\\d+)").matcher(out);
            return m.find() ? "Desligou " + m.group(1) + " de novo." : "Pronto.";
        }
        if (kind.equals("disabledall")) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("DISABLED_ALL (\\d+)").matcher(out);
            return m.find() ? "Desligou " + ResultText.apps(Long.parseLong(m.group(1))) + ". Qualquer um pode ser reativado em Desativados pelo LabsWill."
                : "Pronto.";
        }
        if (kind.startsWith("disabled:")) {
            String p = kind.substring(9);
            return out.contains("disabled-user") ? p + " está desligado. Reative em Desativados pelo LabsWill se sentir falta." : p + ": " + firstLine(out);
        }
        if (kind.startsWith("enabled:")) return kind.substring(8) + " voltou a ficar ligado.";
        return out;
    }

    static String firstLine(String s) {
        int n = s.indexOf('\n');
        return n < 0 ? s : s.substring(0, n);
    }
}
