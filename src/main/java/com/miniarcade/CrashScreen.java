package com.miniarcade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/** A rocket multiplier climbs until it crashes. Cash out before it does. */
public class CrashScreen extends GameScreen {

    private enum State { IDLE, RUNNING, CRASHED, CASHED }

    private static final Deque<Double> HISTORY = new ArrayDeque<>();
    private State state = State.IDLE;
    private int t;
    private double mult = 1.0, crashAt, cashedAt;
    private long curBet;
    private Button go, cash;

    public CrashScreen(Screen parent) {
        super("Crash", parent);
    }

    @Override
    protected void initGame() {
        int cx = this.width / 2, y = this.height - 72;
        go = addRenderableWidget(Button.builder(Component.literal("§lLAUNCH"), b -> launch()).bounds(cx - 50, y, 100, 20).build());
        cash = addRenderableWidget(Button.builder(Component.literal("CASH OUT"), b -> cashOut()).bounds(cx - 50, y, 100, 20).build());
        refresh();
    }

    private static double multAt(int ticks) {
        return Math.exp(0.0069 * ticks);   // ~2x after 5 seconds
    }

    private void launch() {
        if (state == State.RUNNING) return;
        if (!placeBet(bet())) return;
        curBet = bet();
        double u = RNG.nextDouble();
        crashAt = Math.max(1.0, Math.min(1000.0, Math.floor(97.0 / (1.0 - u)) / 100.0));
        t = 0;
        mult = 1.0;
        state = State.RUNNING;
        Sfx.tick(0.7f);
        refresh();
    }

    private void cashOut() {
        if (state != State.RUNNING) return;
        cashedAt = mult;
        long w = (long) Math.floor(curBet * mult);
        state = State.CASHED;
        status(String.format(Locale.ROOT, "Cashed out at %.2fx  +%s", mult, Wallet.fmt(w - curBet)), GREEN);
        payout(w, curBet);
        refresh();
    }

    @Override
    protected void tickGame() {
        if (state == State.RUNNING || state == State.CASHED) {
            t++;
            mult = multAt(t);
            if (state == State.RUNNING && t % 10 == 0) Sfx.tick(0.6f + (float) Math.min(1.2, mult / 6));
            if (mult >= crashAt) {
                mult = crashAt;
                if (state == State.RUNNING) {
                    status(String.format(Locale.ROOT, "Crashed at %.2fx!  -%s", crashAt, Wallet.fmt(curBet)), RED);
                    payout(0, curBet);
                }
                state = State.CRASHED;
                HISTORY.addFirst(crashAt);
                while (HISTORY.size() > 8) HISTORY.removeLast();
                Sfx.boom();
                refresh();
            }
        }
        if (cash != null && state == State.RUNNING) {
            cash.setMessage(Component.literal("CASH OUT §a" + Wallet.fmt((long) Math.floor(curBet * mult))));
        }
    }

    private void refresh() {
        boolean running = state == State.RUNNING;
        go.visible = !running && state != State.CASHED;
        cash.visible = running;
        lockBet(running || state == State.CASHED);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = this.width / 2;
        int gx = cx - 140, gy = 44, gw = 280, gh = this.height - 130;
        panel(g, gx, gy, gw, gh, state == State.CRASHED ? RED : 0xFF6A40C0);

        // history
        int hx = gx + 4;
        for (double h : HISTORY) {
            String s = String.format(Locale.ROOT, "%.2fx", h);
            g.drawString(this.font, s, hx, gy - 12, h >= 2 ? GREEN : RED, true);
            hx += this.font.width(s) + 6;
        }

        // curve
        if (state != State.IDLE) {
            int maxT = Math.max(t, 150);
            double maxM = Math.max(mult, 2.0);
            int color = state == State.CRASHED ? RED : (state == State.CASHED ? GOLD : GREEN);
            for (int i = 0; i <= t; i += 2) {
                double m = Math.min(multAt(i), mult);
                int px = gx + 6 + (int) ((gw - 14) * (i / (double) maxT));
                int py = gy + gh - 6 - (int) ((gh - 14) * ((m - 1.0) / (maxM - 1.0)));
                g.fill(px, py, px + 2, py + 2, color);
            }
            if (state == State.CASHED) {
                int py = gy + gh - 6 - (int) ((gh - 14) * ((cashedAt - 1.0) / (maxM - 1.0)));
                g.fill(gx + 2, py, gx + gw - 2, py + 1, 0x80FFD54F);
            }
        }

        String big = state == State.CRASHED ? String.format(Locale.ROOT, "CRASHED @ %.2fx", mult)
                : String.format(Locale.ROOT, "%.2fx", mult);
        int bigColor = state == State.CRASHED ? RED : (state == State.CASHED ? GOLD : (state == State.RUNNING ? GREEN : WHITE));
        bigText(g, big, cx, gy + gh / 2, state == State.CRASHED ? 2.2f : 3.0f, bigColor);
        if (state == State.IDLE) g.drawCenteredString(this.font, "Press LAUNCH, then cash out before it crashes!", cx, gy + gh / 2 + 20, GRAY);
        if (state == State.CASHED) g.drawCenteredString(this.font, String.format(Locale.ROOT, "You got out at %.2fx", cashedAt), cx, gy + gh / 2 + 22, GOLD);
    }
}
