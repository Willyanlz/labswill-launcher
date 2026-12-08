package com.gathin.tvhome.stickman.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Static catalogues: protected packages, debloat candidates, hidden-screen shortcuts, DNS presets.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Port adaptation: NEVER_DISABLE protects the launcher's applicationIds (com.willyanlz.matcher, com.gathin.tvhome) instead of Stickman's own package.
 */
public final class Catalog {
    private Catalog() {}

    /** Packages (exact) that must never be disabled. Prefix rules live in {@link #isProtected}. */
    public static final Set<String> NEVER_DISABLE = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
        "com.amazon.tv.launcher", "com.amazon.firehomestarter", "com.amazon.vizzini",
        "com.amazon.tv.notificationcenter", "com.amazon.hedwig", "com.amazon.tv.livetv",
        "com.clean.netfilter", "com.wolf.firelauncher", "com.willyanlz.matcher", "com.gathin.tvhome",
        "com.amazon.tv.settings", "com.amazon.device.software.ota")));

    /** True for exact NEVER_DISABLE entries plus the settings / ota / input (incl. IME, key policy) / remote / bluetooth families. */
    public static boolean isProtected(String pkg) {
        if (pkg == null) return true;
        if (NEVER_DISABLE.contains(pkg)) return true;
        if (pkg.startsWith("com.amazon.tv.settings")) return true;
        if (pkg.startsWith("com.amazon.device.software.ota")) return true;
        String p = pkg.toLowerCase();
        if (p.startsWith("com.amazon.device.settings") || p.equals("com.amazon.venezia") || p.endsWith(".ime")
            || p.contains(".ime.") || p.endsWith(".arc") || p.equals("com.amazon.ssm") || p.equals("com.amazon.ssmsys")) return true;
        for (String f : CRITICAL_PARTS) if (p.contains(f)) return true;
        return false;
    }

    /**
     * Substrings of system-critical families (lower case): home/launch, settings, input, connectivity,
     * identity/account, rendering/runtime, installer/store, update/boot, storage/media providers, shared libraries.
     */
    static final String[] CRITICAL_PARTS = {
        // input / remote / key routing
        "input", "remote", "bluetooth", "keypolicy", "keymap", "tifobserver", "blepa", "autopair", "accessoryconfig",
        // home, setup, settings, profiles, parental controls
        "launcher", "home", "oobe", "settings", "profilepicker", "parentalcontrol", "uxcontroller",
        // connectivity
        "connectivity", "connection", "network", "wifi", "ffsprovision", "whisperjoin", "whisperlink", "cec", "routing",
        // identity / account / device messaging
        "identity", "account", "auth", "dcp", "dpcclient", "tcomm", "messaging", "sync",
        // registration / consent / sign-in gates and cloud plumbing the home + sign-in flow depends on
        "h2client", "fdra", "directivebroker", "consents", "turnstile",
        // rendering / runtimes / display
        "webview", "htmlruntime", "resolution", "calibration",
        // installers, store, app compatibility, intents
        "packageinstaller", "install", "marketplace", "compatibility", "appaccesskey", "intentsupport", "devicecontrol",
        // updates, boot, storage, providers
        "ota", "update", "upgrade", "bootsupport", "storage", "providers",
        // shared libraries / resource + overlay packages / contracts
        "library", ".sdk", "contracts", "resources", "ooberesource", "overlay", "metrics.api",
    };

    /**
     * {pkg, label, why}. All present on the Fire TV 4K Max (tests/fixtures/amazon_pkgs.txt). Curated from the
     * tv-tweak 4k-max-2023 profile (ads/promo/cruft/smarthome tiers) minus dumbtv's never-disable list, minus anything
     * {@link #isProtected}, minus what Fire OS itself refuses (tv.csapp: "Cannot disable a protected package") and minus its "aggressive" tier (Silk, install manager, remote config) which stays in Advanced.
     */
    public static final String[][] DEBLOAT_RECOMMENDED = {
        // ads & tracking
        {"com.amazon.tv.acr", "Reconhecimento de conteúdo", "Identifica o que está na tela para direcionar anúncios"},
        {"com.amazon.aca", "Auxiliar de reconhecimento de conteúdo", "Observa HDMI e trocas de app para direcionar anúncios"},
        {"com.amazon.hybridadidservice", "ID de publicidade", "Serviço de identificador para rastreamento de anúncios"},
        {"com.amazon.device.telemetry.emitter", "Telemetria", "Envia dados de uso para a Amazon"},
        {"com.amazon.wirelessmetrics.service", "Métricas de Wi-Fi", "Reporta estatísticas de rede para a Amazon"},
        {"com.amazon.perfc", "Registro de desempenho", "Relatórios de desempenho em segundo plano"},
        {"com.amazon.perfcollection", "Coletor de desempenho", "Relatórios de desempenho em segundo plano"},
        {"com.amazon.dp.logger", "Registro do aparelho", "Registro de uso em segundo plano"},
        // promos
        {"com.amazon.tv.ftvambient", "Proteção de tela ambiente", "Proteção de tela com fotos; o maior app (~100 MB)"},
        {"com.amazon.ftv.screensaver", "Proteção de tela", "Hospedeiro da proteção de tela da Amazon"},
        {"com.amazon.sneakpeek", "Prévias", "Trailers automáticos na tela inicial da Amazon"},
        {"com.amazon.media.recommendations", "Recomendações", "Alimenta fileiras patrocinadas na tela inicial da Amazon"},
        {"com.amazon.shoptv.client", "Compras", "Compras da Amazon na TV"},
        {"com.amazon.shoptv.firetv.client", "Compras (Fire TV)", "Compras da Amazon na TV"},
        {"com.amazon.minitv.android.app", "miniTV", "App promocional Amazon miniTV"},
        {"com.amazon.gamehub", "Central de jogos", "Página promocional de jogos"},
        {"com.amazon.bueller.music", "Amazon Music", "App Amazon Music"},
        {"com.amazon.bueller.photos", "Amazon Photos", "App Amazon Photos (~27 MB)"},
        // leftovers
        {"com.amazon.tv.alexaalerts", "Alertas da Alexa", "Lembretes e pop-ups de alarme da Alexa"},
        {"com.amazon.tv.alexanotifications", "Notificações da Alexa", "Pop-ups de notificação da Alexa"},
        {"com.amazon.tv.releasenotes", "Notas de lançamento", "Telas de novidades depois de atualizações"},
        {"com.amazon.tmm.tutorial", "Tutoriais", "Vídeos tutoriais da primeira execução"},
        {"com.amazon.firetv.troubleshooting", "Solução de problemas", "App de solução de problemas da Amazon"},
        {"com.amazon.tv.support", "Vídeos de suporte", "Vídeos de ajuda e passo a passo"},
        {"com.amazon.tahoe", "Modo infantil", "Perfis Amazon Kids (mantenha se você usa)"},
        {"com.amazon.tv.legal.notices", "Avisos legais", "Visualizador de textos de licença (~6 MB)"},
        {"com.amazon.ods.kindleconnect", "Conexão Kindle", "Serviço de sincronização do Kindle que roda em segundo plano"},
        {"com.amazon.uxnotification", "Notificações de UX", "Pop-ups promocionais de notificação"},
        {"com.amazon.systemnotices", "Avisos do sistema", "Pop-ups de avisos da Amazon"},
        {"com.amazon.dummy.alarmclock", "Marcador: relógio", "App marcador vazio"},
        {"com.amazon.dummy.calendar", "Marcador: calendário", "App marcador vazio"},
        {"com.amazon.dummy.contacts", "Marcador: contatos", "App marcador vazio"},
        {"com.amazon.dummy.gallery", "Marcador: galeria", "App marcador vazio"},
        {"com.amazon.dummy.music", "Marcador: música", "App marcador vazio"},
        {"com.amazon.dummy.soundpicker", "Marcador: sons", "App marcador vazio"},
        // smart home
        {"com.amazon.tv.matter", "Matter", "Controlador Matter de casa inteligente (mantenha se usa casa inteligente)"},
        {"com.amazon.tv.mattercohost", "Co-hospedeiro Matter", "Hub Matter de casa inteligente (mantenha se usa casa inteligente)"},
        {"com.amazon.whad", "Áudio doméstico Echo", "Serviço de dispositivos de áudio doméstico sem fio (~15 MB)"},
    };

    /** Offline names for processes the Tasks page shows that have no app label of their own. */
    static final String[][] KNOWN_LABELS = {
        {"system_server", "Sistema Android"},
        {"com.android.systemui", "Interface do sistema"},
        {"com.amazon.cloud9", "Navegador Amazon Silk"},
        {"com.amazon.spiderpork", "Esportes da Amazon"},
    };

    /** Display name Stickman knows offline for pkg (debloat catalogue, then {@link #KNOWN_LABELS}), or null. */
    public static String label(String pkg) {
        if (pkg == null) return null;
        for (String[] r : DEBLOAT_RECOMMENDED) if (r[0].equals(pkg)) return r[1];
        for (String[] r : KNOWN_LABELS) if (r[0].equals(pkg)) return r[1];
        return null;
    }

    /** One line on what a recommended debloat candidate does, or null when it isn't in the catalogue. */
    public static String why(String pkg) {
        if (pkg == null) return null;
        for (String[] r : DEBLOAT_RECOMMENDED) if (r[0].equals(pkg)) return r[2];
        return null;
    }

    /** {label, target}: an intent action, or a component (contains '/') started with am start -n. */
    public static final String[][] SHORTCUTS = {
        {"Tela e sons", "com.amazon.device.settings.action.DISPLAY_AND_SOUNDS"},
        {"Rede", "android.settings.WIFI_SETTINGS"},
        {"Aplicativos", "com.amazon.device.settings.action.APPLICATIONS"},
        {"Meu Fire TV", "com.amazon.device.settings.action.DEVICE"},
        {"Controles e Bluetooth", "com.amazon.device.settings.action.CONTROLLERS"},
        {"Opções do desenvolvedor", "com.amazon.device.settings.action.APPLICATION_DEVELOPMENT_SETTINGS"},
        {"Entradas", "com.amazon.tv.inputpreference.action.LAUNCH_INPUTS"},
        {"Configurações rápidas", "com.amazon.tv.quicksettings.ui.action.SETTING_ID_QS"},
        {"Perfis", "com.amazon.tv.action.LAUNCH_PROFILE_PICKER"},
        {"Ambiente / proteção de tela", "com.amazon.device.settings.action.SCREENSAVERS"},
        {"Sincronização AV", "com.amazon.device.settings.action.AVSYNC_TUNING_ACTION"},
        {"Notificações", "com.amazon.tv.action.NOTIFICATION_CENTER"},
        {"Solução de problemas", "com.amazon.firetv.troubleshooting/.ui.MainActivity"},
        {"Privacidade e publicidade", "com.amazon.device.settings.action.PRIVACY_SETTINGS"},
        {"Monitor de dados", "com.amazon.device.settings.action.DATA_MONITOR"},
    };

    /** {label, host}; NextDNS needs a custom id (see {@link #nextDns}); Off has a null host. */
    public static final String[][] DNS_PRESETS = {
        {"AdGuard", "dns.adguard-dns.com"},
        {"AdGuard Família", "family.adguard-dns.com"},
        {"Cloudflare Segurança", "security.cloudflare-dns.com"},
        {"Cloudflare Família", "family.cloudflare-dns.com"},
        {"NextDNS (ID personalizado)", "nextdns"},
        {"Desligado", null},
    };

    /** null unless id is a plain NextDNS profile id. */
    public static String nextDns(String id) {
        if (id == null || !id.matches("[A-Za-z0-9-]{1,63}")) return null;
        return id + ".dns.nextdns.io";
    }
}
