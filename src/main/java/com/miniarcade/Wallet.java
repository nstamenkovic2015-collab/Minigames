package com.miniarcade;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Fake coins + stats, saved to .minecraft/config/miniarcade.json */
public final class Wallet {

    public static final long START_COINS = 1000;
    public static final long FREE_COINS = 500;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("miniarcade.json");

    static class Data {
        long coins = START_COINS;
        long biggestWin = 0;
        long totalWon = 0;
        int gamesPlayed = 0;
        int freeCoinClaims = 0;
    }

    private static Data data = new Data();

    private Wallet() {}

    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) {
                Data d = GSON.fromJson(r, Data.class);
                if (d != null) data = d;
            } catch (Exception ignored) {}
        }
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer w = Files.newBufferedWriter(FILE)) {
                GSON.toJson(data, w);
            }
        } catch (Exception ignored) {}
    }

    public static long coins() { return data.coins; }
    public static long biggestWin() { return data.biggestWin; }
    public static long totalWon() { return data.totalWon; }
    public static int gamesPlayed() { return data.gamesPlayed; }

    /** Takes a bet. Returns false if you can't afford it. */
    public static boolean take(long amount) {
        if (amount <= 0 || data.coins < amount) return false;
        data.coins -= amount;
        save();
        return true;
    }

    /** Pays out a win (the full amount returned, including the bet). */
    public static void pay(long amount, long bet) {
        if (amount <= 0) return;
        data.coins += amount;
        long profit = amount - bet;
        if (profit > 0) {
            data.totalWon += profit;
            if (profit > data.biggestWin) data.biggestWin = profit;
        }
        save();
    }

    public static void played() {
        data.gamesPlayed++;
        save();
    }

    public static boolean canClaimFree() {
        return data.coins < 100;
    }

    public static void claimFree() {
        if (!canClaimFree()) return;
        data.coins += FREE_COINS;
        data.freeCoinClaims++;
        save();
    }

    public static void reset() {
        data = new Data();
        save();
    }

    /** 1500 -> "1.5K", 2000000 -> "2M" */
    public static String fmt(long v) {
        if (v < 10_000) return Long.toString(v);
        String[] u = {"", "K", "M", "B", "T"};
        double d = v;
        int i = 0;
        while (d >= 1000 && i < u.length - 1) { d /= 1000; i++; }
        String s = d >= 100 ? String.format(Locale.ROOT, "%.0f", d) : String.format(Locale.ROOT, "%.1f", d);
        return s.replace(".0", "") + u[i];
    }
}
