package com.miniarcade;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/**
 * Mini Arcade - client-side mini games played with fake coins.
 * Nothing is sent to any server and coins are worth nothing.
 */
public class MiniArcade implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Wallet.load();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
                Screens.getButtons(screen).add(Button.builder(Component.literal("§6★ Arcade"),
                                b -> client.setScreen(new ArcadeScreen(screen)))
                        .bounds(4, 4, 64, 20)
                        .build());
            }
        });
    }
}
