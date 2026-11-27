package com.miniarcade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Random;

/** Shared layout for every game: back button, coin balance, bet selector, status line. */
public abstract class GameScreen extends Screen {

    public static final int GOLD = 0xFFFFD54F, GREEN = 0xFF55FF88, RED = 0xFFFF5555, WHITE = 0xFFFFFFFF,
            GRAY = 0xFFAAAAAA, PANEL = 0xC0101018;

    protected static final long[] BETS = {10, 50, 100, 250, 500, 1000, 5000, 25000};
    protected static int betIndex = 2;
    protected static final Random RNG = new Random();

    protected final Screen parent;
    private Button betDown, betUp;
    private String status = "";
    private int statusColor = WHITE;
    private int statusTicks;
    protected int bigWinTicks;

    protected GameScreen(String title, Screen parent) {
        super(Component.literal(title));
        this.parent = parent;
    }

    protected long bet() {
        return BETS[betIndex];
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("< Back"), b -> onClose()).bounds(6, 6, 56, 20).build());
        int y = this.height - 26;
        betDown = addRenderableWidget(Button.builder(Component.literal("-"), b -> {
            if (betIndex > 0) betIndex--;
        }).bounds(6, y, 20, 20).build());
        betUp = addRenderableWidget(Button.builder(Component.literal("+"), b -> {
            if (betIndex < BETS.length - 1) betIndex++;
        }).bounds(96, y, 20, 20).build());
        initGame();
    }

    protected abstract void initGame();

    protected void tickGame() {}

    protected abstract void renderGame(GuiGraphics g, int mouseX, int mouseY, float delta);

    protected void lockBet(boolean locked) {
        if (betDown != null) betDown.active = !locked;
        if (betUp != null) betUp.active = !locked;
    }

    /** Takes the bet from the wallet. */
    protected boolean placeBet(long amount) {
        if (!Wallet.take(amount)) {
            status("Not enough coins! Lower your bet or get free coins in the menu.", RED);
            Sfx.lose();
            return false;
        }
        Wallet.played();
        return true;
    }

    /** Pays out and shows a message; big wins get a flashing banner. */
    protected void payout(long amount, long bet) {
        Wallet.pay(amount, bet);
        long profit = amount - bet;
        if (amount <= 0) {
            Sfx.lose();
        } else if (profit >= bet * 10) {
            bigWinTicks = 60;
            Sfx.jackpot();
        } else if (profit >= bet * 3) {
            bigWinTicks = 40;
            Sfx.bigWin();
        } else {
            Sfx.win();
        }
    }

    protected void status(String s, int color) {
        status = s;
        statusColor = color;
        statusTicks = 100;
    }

    @Override
    public void tick() {
        super.tick();
        if (statusTicks > 0) statusTicks--;
        if (bigWinTicks > 0) bigWinTicks--;
        tickGame();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(this.font, "§l" + this.title.getString(), this.width / 2, 12, GOLD);
        String bal = "§eCoins: §f" + Wallet.fmt(Wallet.coins());
        g.drawString(this.font, bal, this.width - this.font.width(bal) - 8, 12, WHITE, true);
        g.drawCenteredString(this.font, "Bet " + Wallet.fmt(bet()), 61, this.height - 20, WHITE);

        renderGame(g, mouseX, mouseY, delta);

        if (statusTicks > 0) g.drawCenteredString(this.font, status, this.width / 2, this.height - 44, statusColor);
        if (bigWinTicks > 0 && (bigWinTicks / 4) % 2 == 0) {
            bigText(g, "BIG WIN!", this.width / 2, 34, 2.0f, GOLD);
        }
        g.drawString(this.font, "Fake coins - just for fun", this.width - this.font.width("Fake coins - just for fun") - 6,
                this.height - 12, 0xFF666670, false);
    }

    protected void bigText(GuiGraphics g, String s, int cx, int cy, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(scale, scale);
        g.drawCenteredString(this.font, s, 0, -4, color);
        g.pose().popMatrix();
    }

    protected void panel(GuiGraphics g, int x, int y, int w, int h, int border) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
    }

    /** Draws a playing card. rank 1-13, suit 0-3. */
    protected void card(GuiGraphics g, int x, int y, int rank, int suit, boolean hidden) {
        int w = 30, h = 42;
        if (hidden) {
            g.fill(x, y, x + w, y + h, 0xFF2B3FA8);
            g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFF3D55D6);
            g.drawCenteredString(this.font, "?", x + w / 2, y + h / 2 - 4, WHITE);
            return;
        }
        g.fill(x, y, x + w, y + h, 0xFF222222);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFF4F4F0);
        String[] suits = {"♥", "♦", "♣", "♠"};
        int color = suit < 2 ? 0xFFD02020 : 0xFF151515;
        String r = rankName(rank);
        g.drawString(this.font, r, x + 3, y + 3, color, false);
        g.drawString(this.font, suits[suit], x + 3, y + 12, color, false);
        g.pose().pushMatrix();
        g.pose().translate(x + w / 2f + 3, y + h / 2f + 4);
        g.pose().scale(1.6f, 1.6f);
        g.drawCenteredString(this.font, suits[suit], 0, -4, color);
        g.pose().popMatrix();
    }

    protected static String rankName(int rank) {
        return switch (rank) {
            case 1 -> "A";
            case 11 -> "J";
            case 12 -> "Q";
            case 13 -> "K";
            default -> Integer.toString(rank);
        };
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
