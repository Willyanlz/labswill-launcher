package com.gathin.tvhome.stickman.core;

/** Action ids (act/ spool) and human descriptions of raw action strings. */
public final class Actions {
    private Actions() {}

    public static final String BOOST = "boost";
    public static final String SLEEP_NOW = "sleep_now";
    public static final String SLEEP_TIMER = "sleep_timer";
    public static final String SLEEP_TIMER_SET = "sleep_timer_set";
    public static final String SCREEN_OFF = "screen_off";
    public static final String SCREENSAVER_TOGGLE = "screensaver_toggle";
    public static final String SCREENSHOT = "screenshot";
    /** Mouse pointer mode: handled by remapd itself (it owns the remote); stickd only relays the app's own switch. */
    public static final String MOUSE_TOGGLE = "mouse_toggle";
    public static final String PLAY_PAUSE = "play_pause";
    public static final String NEXT = "next";
    public static final String PREVIOUS = "previous";
    public static final String KILL_CURRENT = "kill_current";
    public static final String OPEN_SCREEN = "open_screen";
    public static final String DNS_CHECK = "dns_check";
    public static final String RELOAD = "reload";
    public static final String TASKS_START = "tasks_start";
    public static final String TASKS_STOP = "tasks_stop";
    public static final String END = "end";
    public static final String END_ALL = "end_all";
    /** Trim: every app that isn't in front gives back memory it doesn't need; nothing is closed. */
    public static final String TRIM = "trim";
    /** GitHub edition self-update (Settings only, never a button action): check GitHub / download and install now. */
    public static final String UPDATE_CHECK = "update_check";
    public static final String UPDATE_NOW = "update_now";

    /**
     * The app installer (core/Apps; Apps page only, never button actions). app_install: a catalogue app, "ID PKG";
     * app_get: what the user typed (link, GitHub project or Downloader code), downloaded and held for app_confirm /
     * app_cancel; app_update PKG; app_remove PKG; app_auto "PKG 0|1"; apps_refresh: say what is tracked.
     */
    public static final String APP_INSTALL = "app_install";
    /** "ID PKG": the copy on the Fire TV is another build (see Apps.sameBuild): uninstall it, install the catalogue's. */
    public static final String APP_REPLACE = "app_replace";
    public static final String APP_GET = "app_get";
    public static final String APP_CONFIRM = "app_confirm";
    public static final String APP_CANCEL = "app_cancel";
    public static final String APP_UPDATE = "app_update";
    public static final String APP_REMOVE = "app_remove";
    public static final String APP_AUTO = "app_auto";
    public static final String APPS_REFRESH = "apps_refresh";

    /** Every action id, in menu order. */
    public static final String[] ALL = {
        BOOST, SLEEP_NOW, SLEEP_TIMER, SLEEP_TIMER_SET, SCREEN_OFF, SCREENSAVER_TOGGLE, SCREENSHOT, MOUSE_TOGGLE,
        PLAY_PAUSE, NEXT, PREVIOUS, KILL_CURRENT, OPEN_SCREEN, DNS_CHECK, RELOAD,
        TASKS_START, TASKS_STOP, END, END_ALL, TRIM
    };

    /** Ids whose action line needs an argument. */
    public static boolean needsArg(String id) { return SLEEP_TIMER_SET.equals(id) || OPEN_SCREEN.equals(id) || END.equals(id); }

    /** Housekeeping ids the app runs itself; not offered as button actions. */
    public static boolean internal(String id) { return DNS_CHECK.equals(id) || RELOAD.equals(id) || TASKS_START.equals(id)
            || TASKS_STOP.equals(id) || END_ALL.equals(id); }

    /** Ids a button can be set to directly (no argument, not internal). open_screen is offered via its own submenu. */
    public static java.util.List<String> menu() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String id : ALL) if (!needsArg(id) && !internal(id)) out.add(id);
        return out;
    }

    public static String actName(String id) {
        switch (id) {
            case BOOST: return "Boost";
            case SLEEP_NOW: return "Dormir agora";
            case SLEEP_TIMER: return "Timer de sono";
            case SLEEP_TIMER_SET: return "Definir timer de sono";
            case SCREEN_OFF: return "Desligar a tela";
            case SCREENSAVER_TOGGLE: return "Alternar proteção de tela";
            case SCREENSHOT: return "Captura de tela";
            case MOUSE_TOGGLE: return "Ponteiro do mouse";
            case PLAY_PAUSE: return "Reproduzir/pausar";
            case NEXT: return "Próxima";
            case PREVIOUS: return "Anterior";
            case KILL_CURRENT: return "Fechar app atual";
            case OPEN_SCREEN: return "Abrir tela da Amazon";
            case DNS_CHECK: return "Verificação de DNS";
            case RELOAD: return "Recarregar configurações";
            case TASKS_START: return "Iniciar amostragem de tarefas";
            case TASKS_STOP: return "Parar amostragem de tarefas";
            case END: return "Encerrar app";
            case END_ALL: return "Encerrar todos os apps";
            case TRIM: return "Trim de memória";
            default: return id;
        }
    }

    /**
     * One plain line saying what a menu action does, shown next to its name in the button editor (a first-time
     * user can't tell "Boost" from "Trim memory" by name). "" for ids that aren't offered.
     */
    public static String actHint(String id) {
        switch (id) {
            case BOOST: return "fecha apps em segundo plano para liberar memória";
            case SLEEP_NOW: return "coloca o Fire TV para dormir";
            case SLEEP_TIMER: return "cada toque adiciona tempo: 15, 30, 60, 90 min, depois desliga";
            case SCREEN_OFF: return "tela preta, o som continua tocando";
            case SCREENSAVER_TOGGLE: return "liga ou desliga a proteção de tela";
            case SCREENSHOT: return "saves a picture to Pictures/LabsWill";
            case MOUSE_TOGGLE: return "as setas movem um ponteiro, OK clica, Voltar sai";
            case PLAY_PAUSE: return "o que estiver tocando";
            case NEXT: return "pula para a próxima faixa";
            case PREVIOUS: return "volta para a faixa anterior";
            case KILL_CURRENT: return "força a parada do app em primeiro plano";
            case OPEN_SCREEN: return "uma tela de configurações" + " do Fire TV";
            case TRIM: return "apps em segundo plano devolvem a memória não usada; nada fecha";
            default: return "";
        }
    }

    /** "Name  ·  hint" for the editor's action list (more = the entry opens a further list, shown as "Name…"). */
    public static String menuLabel(String id, boolean more) {
        String h = actHint(id);
        return actName(id) + (more ? "…" : "") + (h.isEmpty() ? "" : "  ·  " + h);
    }

    public static String describe(String action, String appLabel) {
        if (action == null) return "Original";
        String a = action.trim();
        int sp = a.indexOf(' ');
        String verb = sp < 0 ? a : a.substring(0, sp);
        String rest = sp < 0 ? "" : a.substring(sp + 1).trim();
        switch (verb) {
            case "start":
                return "Abrir " + (appLabel != null && appLabel.length() > 0 ? appLabel : rest);
            case "key":
                try { return "Funciona como " + Keys.name(Integer.parseInt(rest)); }
                catch (NumberFormatException e) { return a; }
            case "none": return "Nada";
            case "orig": return "Original";
            case "act": {
                int s2 = rest.indexOf(' ');
                return actName(s2 < 0 ? rest : rest.substring(0, s2));
            }
            case "sh": return "Comando de shell";
            default: return a;
        }
    }
}
