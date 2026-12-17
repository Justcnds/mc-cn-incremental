package com.cninc.hot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent global configuration for Incremental World ("增量世界").
 */
public final class IncConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public double paceMultiplier = 0.5;      // 0.5 .. 10.0 (default 0.5x!)
    public double blockHpMultiplier = 1.5;   // 0.3 .. 5.0 (default 1.5x!)

    public boolean enableJellyBounce = true;
    public boolean enableFloatingDamage = true;
    public boolean enableFloatingGold = true;
    public boolean enableDualHandAnim = true;
    public boolean keepBlockDrops = false;
    public boolean enablePitchSound = true;
    public boolean devMode = false; // Shift+LeftClick (+1 Lv) / Shift+RightClick (-1 Lv) free in UI!

    private static IncConfig instance;

    public static synchronized IncConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public static Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("cninc");
    }

    public static Path getConfigFile() {
        return getConfigDir().resolve("config.json");
    }

    public static Path getProgressFile() {
        return getConfigDir().resolve("player_progress.json");
    }

    public static IncConfig load() {
        try {
            Files.createDirectories(getConfigDir());
            Path f = getConfigFile();
            if (Files.isRegularFile(f)) {
                IncConfig cfg = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), IncConfig.class);
                if (cfg != null) {
                    cfg.sanitize();
                    return cfg;
                }
            }
        } catch (Throwable ignored) {}
        IncConfig def = new IncConfig();
        def.sanitize();
        def.save();
        return def;
    }

    public void sanitize() {
        if (paceMultiplier < 0.5) paceMultiplier = 0.5;
        if (paceMultiplier > 10.0) paceMultiplier = 10.0;
        if (blockHpMultiplier < 0.3) blockHpMultiplier = 0.3;
        if (blockHpMultiplier > 5.0) blockHpMultiplier = 5.0;
    }

    public synchronized void save() {
        try {
            sanitize();
            Files.createDirectories(getConfigDir());
            Files.writeString(getConfigFile(), GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }
}
