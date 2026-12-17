package com.cngym.hot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class GymConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public double workoutPaceMultiplier = 1.0;    // 0.5 .. 10.0 (1.0x = ~2~3 min to One-Punch Man!)
    public double shockwavePowerMultiplier = 1.0; // 0.5 .. 3.0

    public boolean enableArmBulkUp = true;
    public boolean enableAuraParticles = true;
    public boolean enableBloodMist = true;
    public boolean enableWallSmash = true;
    public boolean enableShockwaveBreakBlocks = true;
    public boolean enableSoundFx = true;

    private static GymConfig instance;

    public static synchronized GymConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    public static Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("cngym");
    }

    public static Path getConfigFile() {
        return getConfigDir().resolve("config.json");
    }

    public static Path getProgressFile() {
        return getConfigDir().resolve("player_progress.json");
    }

    public static GymConfig load() {
        try {
            Files.createDirectories(getConfigDir());
            Path f = getConfigFile();
            if (Files.isRegularFile(f)) {
                GymConfig c = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), GymConfig.class);
                if (c != null) {
                    c.sanitize();
                    return c;
                }
            }
        } catch (Throwable ignored) {}
        GymConfig def = new GymConfig();
        def.sanitize();
        def.save();
        return def;
    }

    public void sanitize() {
        if (workoutPaceMultiplier < 0.5) workoutPaceMultiplier = 0.5;
        if (workoutPaceMultiplier > 10.0) workoutPaceMultiplier = 10.0;
        if (shockwavePowerMultiplier < 0.5) shockwavePowerMultiplier = 0.5;
        if (shockwavePowerMultiplier > 3.0) shockwavePowerMultiplier = 3.0;
    }

    public synchronized void save() {
        try {
            sanitize();
            Files.createDirectories(getConfigDir());
            Files.writeString(getConfigFile(), GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }
}
