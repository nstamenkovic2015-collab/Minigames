package com.miniarcade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Blackjack vs the dealer. Blackjack pays 2.5x, win pays 2x, dealer stands on 17. */
public class BlackjackScreen extends GameScreen {

    private final List<int[]> player = new ArrayList<>();
    private final List<int[]> dealer = new ArrayList<>();
    private boolean inRound, dealerHidden;
    private long curBet;
    private Button deal, hit, stand, dbl;

    public BlackjackScreen(Screen parent) {
        super("Blackjack", parent);
    }

    @Override
    protected void initGame() {
        int cx = this.width / 2, y = this.height - 72;
        deal = addRenderableWidget(Button.builder(Component.literal("§lDEAL"), b -> deal()).bounds(cx - 40, y, 80, 20).build());
        hit = addRenderableWidget(Button.builder(Component.literal("Hit"), b -> hit()).bounds(cx - 124, y, 80, 20).build());
        stand = addRenderableWidget(Button.builder(Component.literal("Stand"), b -> stand()).bounds(cx - 40, y, 80, 20).build());
        dbl = addRenderableWidget(Button.builder(Component.literal("Double"), b -> doubleDown()).bounds(cx + 44, y, 80, 20).build());
        refresh();
    }

    private static int[] draw() {
        return new int[]{1 + RNG.nextInt(13), RNG.nextInt(4)};
    }

    private static int value(List<int[]> hand) {
        int total = 0, aces = 0;
        for (int[] c : hand) {
            int r = c[0];
            if (r == 1) { aces++; total += 11; }
            else total += Math.min(10, r);
        }
        while (total > 21 && aces > 0) { total -= 10; aces--; }
        return total;
    }

    private void refresh() {
        deal.visible = !inRound;
        hit.visible = stand.visible = dbl.visible = inRound;
        dbl.active = inRound && player.size() == 2 && Wallet.coins() >= curBet;
        lockBet(inRound);
    }

    private void deal() {
        if (!placeBet(bet())) return;
        curBet = bet();
        player.clear();
        dealer.clear();
        player.add(draw()); dealer.add(draw());
        player.add(draw()); dealer.add(draw());
        dealerHidden = true;
        inRound = true;
        Sfx.tick(1.2f);
        if (value(player) == 21) {
            dealerHidden = false;
            inRound = false;
            if (value(dealer) == 21) { status("Both blackjack - push.", GRAY); payout(curBet, curBet); }
            else { long w = curBet * 5 / 2; status("BLACKJACK! +" + Wallet.fmt(w - curBet), GREEN); payout(w, curBet); }
        }
        refresh();
    }

    private void hit() {
        if (!inRound) return;
        player.add(draw());
        Sfx.tick(1.3f);
        int v = value(player);
        if (v > 21) {
            dealerHidden = false;
            inRound = false;
            status("Bust! (" + v + ")  -" + Wallet.fmt(curBet), RED);
            payout(0, curBet);
        } else if (v == 21) {
            stand();
            return;
        }
        refresh();
    }

    private void doubleDown() {
        if (!inRound || player.size() != 2 || !Wallet.take(curBet)) return;
        curBet *= 2;
        player.add(draw());
        if (value(player) > 21) {
            dealerHidden = false;
            inRound = false;
            status("Bust on double!  -" + Wallet.fmt(curBet), RED);
            payout(0, curBet);
            refresh();
        } else {
            stand();
        }
    }

    private void stand() {
        if (!inRound) return;
        dealerHidden = false;
        while (value(dealer) < 17) dealer.add(draw());
        int p = value(player), d = value(dealer);
        inRound = false;
        if (d > 21 || p > d) {
            long w = curBet * 2;
            status((d > 21 ? "Dealer busts! " : "You win! ") + "+" + Wallet.fmt(w - curBet), GREEN);
            payout(w, curBet);
        } else if (p == d) {
            status("Push - bet returned.", GRAY);
            payout(curBet, curBet);
        } else {
            status("Dealer wins (" + d + " vs " + p + ").  -" + Wallet.fmt(curBet), RED);
            payout(0, curBet);
        }
        refresh();
    }

    @Override
    protected void renderGame(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = this.width / 2;
        int dy = 40, py = this.height / 2 - 4;
        panel(g, cx - 130, dy - 6, 260, py + 62 - dy, 0xFF2E7D32);
        g.drawString(this.font, "Dealer" + (dealerHidden || dealer.isEmpty() ? "" : "  (" + value(dealer) + ")"),
                cx - 122, dy, GRAY, false);
        g.drawString(this.font, "You" + (player.isEmpty() ? "" : "  (" + value(player) + ")"), cx - 122, py, GRAY, false);
        drawHand(g, dealer, cx, dy + 12, true);
        drawHand(g, player, cx, py + 12, false);
        if (player.isEmpty()) g.drawCenteredString(this.font, "Press DEAL to start", cx, py + 28, WHITE);
    }

    private void drawHand(GuiGraphics g, List<int[]> hand, int cx, int y, boolean isDealer) {
        int n = hand.size();
        int step = Math.min(34, 220 / Math.max(1, n));
        int x0 = cx - (step * (n - 1) + 30) / 2;
        for (int i = 0; i < n; i++) {
            int[] c = hand.get(i);
            card(g, x0 + i * step, y, c[0], c[1], isDealer && dealerHidden && i == 1);
        }
    }
}
