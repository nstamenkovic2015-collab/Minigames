package com.miniarcade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** 5x5 grid with hidden mines. Every gem raises the multiplier - cash out before you hit a mine. */
public class MinesScreen extends GameScreen {

    private static final int N = 25;
    private static final int[] MINE_OPTIONS = {1, 3, 5, 10, 20};
    private static int mineOption = 1;

    private final boolean[] mine = new boolean[N];
    private final boolean[] open = new boolean[N];
    private final Button[] tiles = new Button[N];
    private boolean inRound;
    private int found;
    private long curBet;
    private Button start, cashout, minesBtn;

    public MinesScreen(Screen parent) {
        super("Mines", parent);
    }

    @Override
    protected void initGame() {
        int size = 24, gap = 2;
        int gridW = 5 * size + 4 * gap;
        int left = this.width / 2 - gridW / 2 - 60, top = 40;
        for (int i = 0; i < N; i++) {
            int idx = i;
            int x = left + (i % 5) * (size + gap), y = top + (i / 5) * (size + gap);
            tiles[i] = addRenderableWidget(Button.builder(Component.literal(""), b -> pick(idx)).bounds(x, y, size, size).build());
        }
        int sx = left + gridW + 16;
        start = addRenderableWidget(Button.builder(Component.literal("§lSTART"), b -> start()).bounds(sx, top, 100, 20).build());
        cashout = addRenderableWidget(Button.builder(Component.literal("Cash out"), b -> cashOut()).bounds(sx, top, 100, 20).build());
        minesBtn = addRenderableWidget(Button.builder(Component.literal(""), b -> {
            mineOption = (mineOption + 1) % MINE_OPTIONS.length;
        }).bounds(sx, top + 24, 100, 20).build());
        refresh();
    }

    private int mines() {
        return MINE_OPTIONS[mineOption];
    }

    private double multiplier(int picks) {
        double m = 1.0;
        int m0 = mines();
        for (int k = 0; k < picks; k++) m *= (double) (N - k) / (N - m0 - k);
        return picks == 0 ? 1.0 : m * 0.97;
    }

    private void start() {
        if (!placeBet(bet())) return;
        curBet = bet();
        java.util.Arrays.fill(mine, false);
        java.util.Arrays.fill(open, false);
        int placed = 0;
        while (placed < mines()) {
            int r = RNG.nextInt(N);
            if (!mine[r]) { mine[r] = true; placed++; }
        }
        found = 0;
        inRound = true;
        Sfx.tick(1.0f);
        refresh();
    }

    private void pick(int i) {
        if (!inRound || open[i]) return;
        open[i] = true;
        if (mine[i]) {
            inRound = false;
            for (int k = 0; k < N; k++) if (mine[k]) open[k] = true;
            Sfx.boom();
            status("BOOM! You hit a mine.  -" + Wallet.fmt(curBet), RED);
            payout(0, curBet);
        } else {
            found++;
            Sfx.chime(0.8f + found * 0.05f);
            if (found == N - mines()) { cashOut(); return; }
        }
        refresh();
    }

    private void cashOut() {
        if (!inRound || found == 0) return;
        inRound = false;
        long w = (long) Math.floor(curBet * multiplier(found));
        for (int k = 0; k < N; k++) if (mine[k]) open[k] = true;
        status(String.format(Locale.ROOT, "Cashed out at %.2fx  +%s", multiplier(found), Wallet.fmt(w - curBet)), GREEN);
        payout(w, curBet);
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < N; i++) {
            Button b = tiles[i];
            if (open[i]) b.setMessage(Component.literal(mine[i] ? "§c✖" : "§a♦"));
            else b.setMessage(Component.literal(inRound ? "§8?" : ""));
            b.active = inRound && !open[i];
        }
        start.visible = !inRound;
        cashout.visible = inRound;
        cashout.active = found > 0;
        minesBtn.visible = !inRound;
        minesBtn.setMessage(Component.literal("Mines: §c" + mines()));
        lockBet(inRound);
    }

    @Override
    protected void tickGame() {
        if (minesBtn != null && !inRound) minesBtn.setMessage(Component.literal("Mines: §c" + mines()));
        if (cashout != null && inRound) {
            cashout.setMessage(Component.literal(found == 0 ? "Pick a tile"
                    : "Cash out §a" + Wallet.fmt((long) Math.floor(curBet * multiplier(found)))));
        }
    }

    @Override
    protected void renderGame(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int size = 24, gap = 2, gridW = 5 * size + 4 * gap;
        int left = this.width / 2 - gridW / 2 - 60;
        int sx = left + gridW + 16, y = 40 + 52;
        g.drawString(this.font, String.format(Locale.ROOT, "Multiplier: §a%.2fx", multiplier(found)), sx, y, WHITE, true);
        g.drawString(this.font, String.format(Locale.ROOT, "Next gem: §e%.2fx", multiplier(found + 1)), sx, y + 12, WHITE, true);
        g.drawString(this.font, "Gems found: §a" + found, sx, y + 24, WHITE, true);
        g.drawString(this.font, "§7More mines = bigger", sx, y + 42, WHITE, false);
        g.drawString(this.font, "§7multipliers, more risk.", sx, y + 52, WHITE, false);
    }
}
