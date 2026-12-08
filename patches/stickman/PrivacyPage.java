package com.gathin.tvhome.stickman;

import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gathin.tvhome.stickman.core.Catalog;
import com.gathin.tvhome.stickman.core.Commands;
import com.gathin.tvhome.stickman.core.Telemetry;
import com.gathin.tvhome.stickman.core.cmd.PrivacyCmds;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Private-DNS ad blocking presets, a status card, the "limit ads & tracking" switch, Quiet telemetry (appops on
 * Amazon's reporting apps that Fire OS won't let anyone disable) and the location switch.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Package renamed, the persisted-state class is now BridgeStore and the host activity is now ManagerActivity.
 */
public class PrivacyPage extends ApplyPage {
    static final long AUTO_READ_MS = 30000;
    /** Prints one line "DNS <mode> <specifier> ADS <limit_ad_tracking> QUIET <n> LOC <location_mode>". */
    static final Pattern STATE = Pattern.compile("DNS (\\S+) (\\S+) ADS (\\S+)(?: QUIET (\\d+))?(?: LOC (\\S+))?");

    Button[] presets, ads, quiet, loc;
    TextView dnsNow, dnsCheck;
    long readAt, checkShownAt = -1;

    @Override public String title() { return "Privacidade"; }

    @Override public String subtitle() { return "Bloqueie anúncios e rastreadores em todos os apps e mantenha os relatórios da Amazon silenciados."; }

    @Override public android.view.View build(ManagerActivity act) {
        LinearLayout l = start(act);

        LinearLayout s = card(l, "Agora", null);
        dnsNow = Theme.text(a, "Ainda não lido: aperte Atualizar.", 16, Theme.TEXT);
        s.addView(dnsNow);
        dnsCheck = Theme.text(a, "", 14, Theme.MUTED);
        s.addView(dnsCheck);
        button(s, "Atualizar", v -> read());

        LinearLayout d = card(l, "DNS com bloqueio de anúncios", "Bloqueia anúncios e rastreadores em todos os apps por meio de um serviço de DNS "
            + "com bloqueio de anúncios. Se a internet parar de funcionar depois de uma mudança, o LabsWill desliga ele sozinho.");
        String[] names = new String[Catalog.DNS_PRESETS.length];
        for (int i = 0; i < names.length; i++) names[i] = Catalog.DNS_PRESETS[i][0];
        LinearLayout r1 = Theme.row(a), r2 = Theme.row(a);
        r1.setTag(Theme.CHIPS);
        r2.setTag(Theme.CHIPS);
        presets = new Button[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            presets[i] = button(i < 3 ? r1 : r2, names[i], v -> choose(idx));
        }
        d.addView(r1);
        d.addView(r2);
        d.addView(Theme.text(a, "Funciona junto com o Filtro de rede. O AdGuard bloqueia os hosts de métricas da Amazon; o NextDNS com a "
            + "lista da Amazon também bloqueia os hosts de eventos e impressões que os serviços de relatório embutidos da Amazon usam.", 14, Theme.MUTED));

        LinearLayout p = card(l, "Limitar anúncios e rastreamento", "Desliga o ID de publicidade, anúncios por interesse, dados de uso do aparelho e "
            + "dos apps, métricas de marketing e vídeos em destaque com reprodução automática.");
        ads = choices(p, new String[] { "Ligado", "Desligado" }, i ->
            send(PrivacyCmds.thenRead(Commands.privacy(i == 0)), "ads:" + i, "Aplicando…"));

        LinearLayout q = card(l, "Apps de relatório da Amazon", "O Fire OS não deixa desativar estes oito: "
            + Telemetry.summary() + ". Silenciar impede todos de rodar em segundo plano e tira o acesso ao uso de apps "
            + "do app de estatísticas. Nada que você usa depende deles; Restaurar padrões coloca eles de volta. Os serviços "
            + "Minerva embutidos da Amazon não podem ser parados assim: só um DNS com bloqueio de anúncios alcança eles.");
        quiet = choices(q, new String[] { "Silenciar", "Deixar rodando" }, i ->
            send(PrivacyCmds.thenRead(Telemetry.quiet(i == 0)), "quiet:" + i,
                i == 0 ? "Silenciando os apps de relatório da Amazon…" : "Deixando eles rodarem de novo…"));

        LinearLayout lc = card(l, "Localização", "O aparelho consulta uma localização baseada em Wi-Fi para clima, anúncios e "
            + "conteúdo regional. Desligada interrompe essas consultas; o resto continua funcionando.");
        loc = choices(lc, new String[] { "Ligado", "Desligado" }, i ->
            send(PrivacyCmds.thenRead(Commands.location(i == 0)), "loc:" + i, i == 0 ? "Ligando a localização…" : "Desligando a localização…"));

        return Theme.scroll(a, l);
    }

    void read() {
        readAt = System.currentTimeMillis();
        send(PrivacyCmds.READ_CMD, "read", "Lendo…");
    }

    void choose(int i) {
        String[] pr = Catalog.DNS_PRESETS[i];
        if (pr[1] == null) { apply(null, pr[0]); return; }
        if (!"nextdns".equals(pr[1])) { apply(pr[1], pr[0]); return; }
        final EditText id = Theme.edit(a);
        id.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        id.setHint("ex.: abc123");
        new ThemedDialog(a).title("Seu ID NextDNS").message("O ID da sua página de configuração do NextDNS (letras e números).")
            .view(id)
            .button("Usar", () -> {
                String host = Catalog.nextDns(id.getText().toString().trim());
                if (host == null) { say("Esse não é um ID NextDNS válido: nada mudou."); return; }
                apply(host, "NextDNS");
            })
            .cancel("Cancelar").focus(id).show();
    }

    void apply(String host, String label) {
        String cmd = Commands.privateDns(host);
        if (cmd == null) { say("Host de DNS inválido: nada mudou."); return; }
        send(PrivacyCmds.thenRead(cmd), "dns:" + label, host == null ? "Desligando o DNS privado…" : "Mudando para " + label + "…");
    }

    @Override public void onShow() {
        if (a == null) return;
        if (System.currentTimeMillis() - readAt > AUTO_READ_MS && !Bridge.otherVpnActive(a)) read();
        onTick();
    }

    @Override public void onTick() {
        if (a == null) return;
        long at = LogTail.statusAt("dns");
        if (at == checkShownAt) return;
        checkShownAt = at;
        String st = LogTail.status("dns");
        if (st == null) { dnsCheck.setText("Verificação de segurança: sem resultado ainda."); return; }
        String when = new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(at));
        dnsCheck.setText("Verificação de segurança " + when + ": " + ("ok".equals(st.trim()) ? "a internet funciona ✓"
            : "reverted".equals(st.trim()) ? "a internet falhou, então o DNS foi desligado" : st));
    }

    /** Updates the status card + selections from a READ line; returns the DNS description. */
    String show(String out) {
        Matcher m = STATE.matcher(out == null ? "" : out);
        String last = null;
        while (m.find()) last = m.group(0);
        if (last == null) return null;
        m = STATE.matcher(last);
        m.find();
        String mode = m.group(1), spec = m.group(2), lim = m.group(3);
        int n = m.group(4) == null ? -1 : Integer.parseInt(m.group(4));
        String locMode = m.group(5);
        boolean on = "hostname".equals(mode) && !"null".equals(spec);
        String desc = on ? spec : "Desligado (" + ("null".equals(mode) ? "padrão" : mode) + ")";
        int sel = -1;
        for (int i = 0; i < Catalog.DNS_PRESETS.length; i++) {
            String h = Catalog.DNS_PRESETS[i][1];
            if (on ? (h != null && (h.equals(spec) || ("nextdns".equals(h) && spec.endsWith(".dns.nextdns.io")))) : h == null) sel = i;
            if (on && h != null && h.equals(spec)) desc = Catalog.DNS_PRESETS[i][0] + "  (" + spec + ")";
        }
        if (on && spec.endsWith(".dns.nextdns.io")) desc = "NextDNS  (" + spec + ")";
        boolean locOn = locMode == null || !"0".equals(locMode);
        dnsNow.setText("DNS com bloqueio de anúncios: " + desc + "\nLimitar anúncios e rastreamento: " + ("1".equals(lim) ? "Ligado" : "Desligado")
            + "\nApps de relatório da Amazon: " + Telemetry.state(n)
            + "\nLocalização: " + (locMode == null ? "ainda não lido" : locOn ? "Ligada" : "Desligada"));
        select(presets, sel);
        select(ads, "1".equals(lim) ? 0 : 1);
        select(quiet, n < 0 ? -1 : n >= Telemetry.APPS.length ? 0 : n == 0 ? 1 : -1);
        select(loc, locMode == null ? -1 : locOn ? 0 : 1);
        return desc;
    }

    @Override String describe(String kind, String out) {
        String desc = show(out);
        if (kind.equals("read")) { result.setText(""); return null; }
        if (kind.startsWith("dns:")) {
            if (out != null && out.contains(Commands.DNS_REFUSED))
                return "A automação em segundo plano está desligada, então o DNS não foi alterado (a verificação de segurança da internet precisa dela). "
                    + "Ligue o gerenciador e tente de novo.";
            if (desc == null) return "DNS privado: " + kind.substring(4) + " aplicado.";
            return desc.startsWith("Desligado") ? "O DNS privado está desligado." : "DNS privado: " + desc + ". Verificando se a internet ainda funciona…";
        }
        if (kind.startsWith("ads:")) return "Limitar anúncios e rastreamento " + (kind.endsWith("0") ? "ligado." : "desligado.");
        if (kind.startsWith("quiet:")) {
            int n = Telemetry.count(out);
            if (kind.endsWith("0")) return n >= Telemetry.APPS.length ? "Os apps de relatório da Amazon estão silenciados."
                : "Só " + Math.max(n, 0) + " de " + Telemetry.APPS.length + " puderam ser silenciados: aperte Atualizar e tente de novo.";
            return n == 0 ? "Os apps de relatório da Amazon voltaram a rodar normalmente." : "Alguns ainda estão silenciados: aperte Atualizar e tente de novo.";
        }
        if (kind.startsWith("loc:")) return kind.endsWith("0") ? "Localização ligada." : "Localização desligada.";
        return out;
    }
}
