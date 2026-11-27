package com.miniarcade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Guess if the next card is higher or lower. Each right guess grows the multiplier. */
public class HigherLowerScreen extends GameScreen {

    private int current = 7, suit = 0, prev = -1, prevSuit = 0;
    private int streak;
    private double mult = 1.0;
    private boolean inRound;
    private long curBet;
    private Button start, higher, lower, cash;

    public HigherLowerScreen(Screen parent) {
        super("Higher or Lower", parent);
    }

    @Override
    protected void initGame() {
        int cx = this.width / 2, y = this.height - 72;
        start = addRenderableWidget(Button.builder(Component.literal("§lSTART"), b -> start()).bounds(cx - 40, y, 80, 20).build());
        higher = addRenderableWidget(Button.builder(Component.literal("§a▲ Higher"), b -> guess(true)).bounds(cx - 130, y, 80, 20).build());
        cash = addRenderableWidget(Button.builder(Component.literal("Cash out"), b -> cashOut()).bounds(cx - 45, y, 90, 20).build());
        lower = addRenderableWidget(Button.builder(Component.literal("§c▼ Lower"), b -> guess(false)).bounds(cx + 50, y, 80, 20).build());
        refresh();
    }

    private double chance(boolean up) {
        int better = up ? 13 - current : current - 1;
        return better / 12.0;
    }

    private void start() {
        if (!placeBet(bet())) return;
        curBet = bet();
        current = 1 + RNG.nextInt(13);
        suit = RNG.nextInt(4);
        prev = -1;
        streak = 0;
        mult = 1.0;
        inRound = true;
        Sfx.tick(1.0f);
        refresh();
    }

    private void guess(boolean up) {
        if (!inRound) return;
        int next = 1 + RNG.nextInt(13), nextSuit = RNG.nextInt(4);
        prev = current;
        prevSuit = suit;
        if (next == current) {
            current = next;
            suit = nextSuit;
            status("Same card - no change, go again!", GRAY);
            Sfx.tick(0.9f);
            refresh();
            return;
        }
        boolean right = up ? next > current : next < current;
        double p = chance(up);
        current = next;
        suit = nextSuit;
        if (right) {
            mult *= Math.min(12.0, 0.97 / p);
            streak++;
            Sfx.chime(0.8f + Math.min(streak, 10) * 0.08f);
        } else {
            inRound = false;
            status("Wrong! The card was " + rankName(next) + ".  -" + Wallet.fmt(curBet), RED);
            payout(0, curBet);
        }
        refresh();
    }

    private void cashOut() {
        if (!inRound || streak == 0) return;
        inRound = false;
        long w = (long) Math.floor(curBet * mult);
        status(String.format(Locale.ROOT, "Cashed out at %.2fx  +%s", mult, Wallet.fmt(w - curBet)), GREEN);
        payout(w, curBet);
        refresh();
    }

    private void refresh() {
        start.visible = !inRound;
        higher.visible = lower.visible = cash.visible = inRound;
        higher.active = inRound && current < 13;
        lower.active = inRound && current > 1;
        cash.active = streak > 0;
        cash.setMessage(Component.literal(streak > 0 ? "Cash §a" + Wallet.fmt((long) Math.floor(curBet * mult)) : "Cash out"));
        lockBet(inRound);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = this.width / 2, cy = this.height / 2 - 30;
        panel(g, cx - 120, cy - 30, 240, 96, 0xFF2060B0);
        if (prev > 0) {
            g.drawString(this.font, "Last", cx - 104, cy - 22, GRAY, false);
            card(g, cx - 106, cy - 10, prev, prevSuit, false);
        }
        g.pose().pushMatrix();
        g.pose().translate(cx - 22, cy - 22);
        g.pose().scale(1.5f, 1.5f);
        card(g, 0, 0, current, suit, false);
        g.pose().popMatrix();

        int tx = cx + 40;
        g.drawString(this.font, String.format(Locale.ROOT, "x%.2f", mult), tx, cy - 18, mult > 1 ? GREEN : WHITE, true);
        g.drawString(this.font, "Streak: " + streak, tx, cy - 4, WHITE, true);
        if (inRound) {
            g.drawString(this.font, String.format(Locale.ROOT, "§a▲ %d%%", Math.round(chance(true) * 100)), tx, cy + 12, WHITE, false);
            g.drawString(this.font, String.format(Locale.ROOT, "§c▼ %d%%", Math.round(chance(false) * 100)), tx, cy + 24, WHITE, false);
        } else {
            g.drawString(this.font, "§7Press START", tx, cy + 18, WHITE, false);
        }
    }
}
