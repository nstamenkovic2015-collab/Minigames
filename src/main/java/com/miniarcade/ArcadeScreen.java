package com.miniarcade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The arcade lobby: pick a game, see your coins and stats. */
public class ArcadeScreen extends Screen {

    private final Screen parent;
    private Button freeCoins;
    private int resetConfirm;
    private Button resetBtn;
    private int anim;

    public ArcadeScreen(Screen parent) {
        super(Component.literal("Mini Arcade"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int bw = 140, bh = 22, gap = 6;
        int cx = this.width / 2;
        int top = 62;
        String[][] games = {
                {"§6★ Slots", "slots"},
                {"§c♥ Blackjack", "bj"},
                {"§a♦ Mines", "mines"},
                {"§d↑ Crash", "crash"},
                {"§b↕ Higher or Lower", "hl"},
        };
        for (int i = 0; i < games.length; i++) {
            int col = i < 3 ? 0 : 1;
            int row = i < 3 ? i : i - 3;
            int x = col == 0 ? cx - bw - gap / 2 : cx + gap / 2;
            int y = top + row * (bh + gap);
            String id = games[i][1];
            addRenderableWidget(Button.builder(Component.literal(games[i][0]), b -> open(id))
                    .bounds(x, y, bw, bh).build());
        }
        freeCoins = addRenderableWidget(Button.builder(Component.literal("Free coins"), b -> {
            Wallet.claimFree();
            Sfx.win();
        }).bounds(cx + gap / 2, top + 2 * (bh + gap), bw, bh).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(cx - 50, this.height - 30, 100, 20).build());
        resetBtn = addRenderableWidget(Button.builder(Component.literal("§7Reset"), b -> {
            if (resetConfirm > 0) {
                Wallet.reset();
                resetConfirm = 0;
                Sfx.chime(0.6f);
            } else {
                resetConfirm = 60;
            }
        }).bounds(this.width - 66, this.height - 30, 60, 20).build());
    }

    private void open(String id) {
        Screen s = switch (id) {
            case "slots" -> new SlotsScreen(this);
            case "bj" -> new BlackjackScreen(this);
            case "mines" -> new MinesScreen(this);
            case "crash" -> new CrashScreen(this);
            default -> new HigherLowerScreen(this);
        };
        this.minecraft.setScreen(s);
    }

    @Override
    public void tick() {
        super.tick();
        anim++;
        if (resetConfirm > 0) resetConfirm--;
        if (freeCoins != null) {
            freeCoins.active = Wallet.canClaimFree();
            freeCoins.setMessage(Component.literal(Wallet.canClaimFree()
                    ? "§aFree coins (+" + Wallet.FREE_COINS + ")"
                    : "§8Free coins (under 100)"));
        }
        if (resetBtn != null) resetBtn.setMessage(Component.literal(resetConfirm > 0 ? "§cSure?" : "§7Reset"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = this.width / 2;

        int[] rainbow = {0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55, 0xFF55FFFF, 0xFFFF55FF};
        String title = "MINI ARCADE";
        int tw = this.font.width(title) * 2;
        g.pose().pushMatrix();
        g.pose().translate(cx - tw / 2f, 14);
        g.pose().scale(2f, 2f);
        int x = 0;
        for (int i = 0; i < title.length(); i++) {
            String ch = String.valueOf(title.charAt(i));
            int c = rainbow[(i + anim / 3) % rainbow.length];
            int bob = (int) Math.round(Math.sin((anim + i * 3) * 0.25) * 1.2);
            g.drawString(this.font, ch, x, bob, c, true);
            x += this.font.width(ch);
        }
        g.pose().popMatrix();

        g.drawCenteredString(this.font, "§eCoins: §f" + Wallet.fmt(Wallet.coins())
                + "   §7Played: §f" + Wallet.gamesPlayed()
                + "   §7Biggest win: §a+" + Wallet.fmt(Wallet.biggestWin()), cx, 42, 0xFFFFFFFF);

        g.drawCenteredString(this.font, "§8Coins are fake and worth nothing - it's all just for fun.",
                cx, this.height - 44, 0xFFFFFFFF);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
