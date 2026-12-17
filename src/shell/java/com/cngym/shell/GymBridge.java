package com.cngym.shell;

import net.minecraft.class_1792;
import net.minecraft.class_2248;
import net.minecraft.class_2960;

public final class GymBridge {
    public static final String MOD_ID = "cngym";
    public static final String DISPLAY_NAME = "一拳健身房";

    public static final class_2960 C2S_ACTION     = new class_2960(MOD_ID, "c2s_action");
    public static final class_2960 S2C_SYNC       = new class_2960(MOD_ID, "s2c_sync");
    public static final class_2960 S2C_FX         = new class_2960(MOD_ID, "s2c_fx");
    public static final class_2960 S2C_HOT_RELOAD = new class_2960(MOD_ID, "s2c_hot_reload");

    public static class_2248 DUMBBELL_BLOCK;
    public static class_1792 DUMBBELL_ITEM;

    private static volatile GymHotEngine engine;

    private GymBridge() {}

    public static GymHotEngine getEngine() { return engine; }
    public static void setEngine(GymHotEngine next) { engine = next; }
}
