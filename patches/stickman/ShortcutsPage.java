package com.gathin.tvhome.stickman;

import com.gathin.tvhome.stickman.core.cmd.RemoteCmds;
import android.widget.Button;
import android.widget.LinearLayout;

import com.gathin.tvhome.stickman.core.Actions;
import com.gathin.tvhome.stickman.core.Catalog;

/**
 * Grid of one-press tiles into Amazon's hidden settings screens, plus Screen off.
 *
 * Ported from MohamedNofal/stickman (MIT) for LabsWill Launcher. Package renamed, the persisted-state class is now BridgeStore and the host activity is now ManagerActivity.
 */
public class ShortcutsPage extends ApplyPage {
    static final int COLS = 3;

    @Override public String title() { return "Atalhos"; }

    @Override public String subtitle() { return "Um toque para as telas de configurações" + " da Amazon, incluindo as escondidas."; }

    @Override public android.view.View build(ManagerActivity act) {
        LinearLayout l = start(act);
        LinearLayout grid = card(l, "Telas de configurações" + " da Amazon", "Qualquer uma delas também pode ficar num botão do controle: "
            + "Controle → o botão → Pressionar → Outra ação → Abrir tela da Amazon.");
        int n = Catalog.SHORTCUTS.length + 1;
        LinearLayout row = null;
        for (int i = 0; i < n; i++) {
            if (i % COLS == 0) { row = Theme.row(a); grid.addView(row, new LinearLayout.LayoutParams(-1, -2)); }
            final boolean off = i == n - 1;
            final String label = off ? "Desligar a tela" : Catalog.SHORTCUTS[i][0];
            final String target = off ? null : Catalog.SHORTCUTS[i][1];
            Button b = Theme.button(a, label);
            b.setGravity(android.view.Gravity.CENTER);
            b.setMinHeight(Theme.dp(a, 64));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(i % COLS == 0 ? 0 : Theme.dp(a, 5), Theme.dp(a, 5), i % COLS == COLS - 1 ? 0 : Theme.dp(a, 5), Theme.dp(a, 5));
            b.setOnClickListener(v -> {
                if (!stickdOn()) return;
                if (off) send(RemoteCmds.act(Actions.SCREEN_OFF, null), "Desligar a tela", "Desligando a tela…");
                else send(RemoteCmds.act(Actions.OPEN_SCREEN, target), label, "Abrindo " + label + "…");
            });
            row.addView(b, lp);
        }
        // pad the last row so tiles keep their width
        while (row != null && row.getChildCount() < COLS) row.addView(new android.view.View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        return Theme.scroll(a, l);
    }

    @Override String describe(String kind, String out) {
        return "Desligar a tela".equals(kind) ? null : "Abriu " + kind + ".";
    }
}
