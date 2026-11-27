package com.miniarcade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 3-reel slot machine. Three of a kind pays big, any pair gives 1.5x. */
public class SlotsScreen extends GameScreen {

    private static final String[] SYM = {"7", "★", "$", "♦", "♣", "♥"};
    private static final int[] COLOR = {0xFFFF4040, 0xFFFFD700, 0xFF55FF55, 0xFF55DDFF, 0xFFB070FF, 0xFFFF77AA};
    private static final int[] WEIGHT = {1, 2, 3, 4, 5, 5};
    private static final int[] PAY3 = {50, 20, 10, 6, 4, 3};

    private final int[] reels = {0, 1, 2};
    private final int[] target = new int[3];
    private final int[] stopAt = {16, 26, 36};
    private int spin = -1;
    private long curBet;
    private Button spinBtn;
    private int flash;

    public SlotsScreen(Screen parent) {
        super("Slots", parent);
    }

    @Override
    protected void initGame() {
        spinBtn = addRenderableWidget(Button.builder(Component.literal("§lSPIN"), b -> startSpin())
                .bounds(this.width / 2 - 40, this.height / 2 + 34, 80, 20).build());
    }

    private static int roll() {
        int total = 0;
        for (int w : WEIGHT) total += w;
        int r = RNG.nextInt(total);
        for (int i = 0; i < WEIGHT.length; i++) {
            r -= WEIGHT[i];
            if (r < 0) return i;
        }
        return WEIGHT.length - 1;
    }

    private void startSpin() {
        if (spin >= 0) return;
        if (!placeBet(bet())) return;
        curBet = bet();
        for (int i = 0; i < 3; i++) target[i] = roll();
        spin = 0;
        spinBtn.active = false;
        lockBet(true);
    }

    @Override
    protected void tickGame() {
        if (flash > 0) flash--;
        if (spin < 0) return;
        spin++;
        for (int i = 0; i < 3; i++) {
            if (spin < stopAt[i]) {
                if (spin % 2 == 0) reels[i] = RNG.nextInt(SYM.length);
            } else if (spin == stopAt[i]) {
                reels[i] = target[i];
                Sfx.tick(0.8f + i * 0.2f);
            }
        }
        if (spin >= stopAt[2]) finish();
    }

    private void finish() {
        spin = -1;
        spinBtn.active = true;
        lockBet(false);
        int a = reels[0], b = reels[1], c = reels[2];
        long win = 0;
        if (a == b && b == c) {
            win = curBet * PAY3[a];
            status("THREE " + SYM[a] + "!  +" + Wallet.fmt(win - curBet) + " coins", GREEN);
            flash = 40;
        } else if (a == b || b == c || a == c) {
            win = curBet * 3 / 2;
            status("Pair!  +" + Wallet.fmt(win - curBet) + " coins", GREEN);
        } else {
            status("No luck. -" + Wallet.fmt(curBet), RED);
        }
        payout(win, curBet);
    }

    @Override
    protected void renderGame(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int cx = this.width / 2, cy = this.height / 2 - 10;
        int box = 48, gap = 8;
        int left = cx - (box * 3 + gap * 2) / 2;
        int border = flash > 0 && (flash / 3) % 2 == 0 ? GOLD : 0xFF8040C0;
        panel(g, left - 10, cy - box / 2 - 10, box * 3 + gap * 2 + 20, box + 20, border);
        for (int i = 0; i < 3; i++) {
            int x = left + i * (box + gap);
            g.fill(x, cy - box / 2, x + box, cy + box / 2, 0xFFF4F4F0);
            g.fill(x, cy - 1, x + 3, cy + 1, 0xFF999999);
            boolean moving = spin >= 0 && spin < stopAt[i];
            int jitter = moving ? (spin % 2 == 0 ? -3 : 3) : 0;
            bigText(g, SYM[reels[i]], x + box / 2, cy + jitter, 3.2f, COLOR[reels[i]]);
        }
        String pays = "§c777§7 x50  §6★★★§7 x20  §a$$$§7 x10  "
                + "§b♦♦♦§7 x6  §d♣♣♣§7 x4  "
                + "§d♥♥♥§7 x3  pair x1.5";
        g.drawCenteredString(this.font, pays, cx, cy + box / 2 + 54, WHITE);
    }
}
