package com.gathin.tvhome.stickman.core;

/**
 * Words for the Remote page's pointer switch, from remapd's latest "STATUS mouse ..." line (the rest after "mouse"):
 * "on (uinput)" / "on (uhid)" (Android draws its own pointer), "on (drawn)" (Fire OS 5-7: Stickman draws it),
 * "off", "unavailable: why". Null = nothing seen yet (also when Stickman can't read the log). Pure Java, host-tested.
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher.
 */
public final class PointerText {
    private PointerText() {}

    public static boolean isOn(String status) {
        return status != null && status.startsWith("on");
    }

    public static String button(String status) {
        return isOn(status) ? "Desligar o ponteiro" : "Ligar o ponteiro";
    }

    /** One line about the current state; how-to text is separate ({@link #HOW}). */
    public static String state(String status) {
        if (status == null || status.startsWith("off")) return "Desligado.";
        if (status.startsWith("on (drawn)"))
            return "Ligado. Este Fire OS não tem suporte a mouse para apps, então o LabsWill desenha o ponteiro e toca por ele.";
        if (isOn(status)) return "Ligado.";
        if (status.startsWith("unavailable")) {
            if (status.contains("listen-only"))
                return "Não deu para ligar: o gerenciador ainda não consegue segurar os botões do controle neste aparelho "
                    + "(veja o Status), e o ponteiro precisa das setas e do OK para ele.";
            return "Não deu para ligar: este Fire OS não deixa o gerenciador criar um ponteiro.";
        }
        return "Desligado.";
    }

    public static final String HOW = "As setas movem, o OK clica, Retroceder e Avançar rolam, Voltar desliga. "
        + "Para usar sem abrir o gerenciador, coloque Ponteiro do mouse num botão: escolha um botão, depois Pressionar, Pressionar duas vezes ou Segurar, depois Outra ação.";
}
