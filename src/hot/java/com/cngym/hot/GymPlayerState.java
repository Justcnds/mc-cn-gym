package com.cngym.hot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/**
 * Player Strength progression tuned for a snappy 2~3 minute video arc (Lv.0 -> Lv.60):
 * - Stage 1 (Lv.0..9)  : 菜鸡期 (normal punch + funny weak surprises)
 * - Stage 2 (Lv.10..24): 健身猛男 (heavy iron fist + wall-smashing knockback)
 * - Stage 3 (Lv.25..44): 气波大师 (3D white air-cannon shockwave piercing mountain tunnels)
 * - Stage 4 (Lv.45..60): 一拳超人 (instant blood-mist burst + colossal multi-ring crater shockwave)
 */
public final class GymPlayerState {
    public static final Gson GSON = new GsonBuilder().create();
    public static final int MAX_LEVEL = 60;

    public int strengthLevel = 0;
    public double exp = 0.0;
    public int combo = 0;
    public int totalReps = 0;

    public void reset() {
        this.strengthLevel = 0;
        this.exp = 0.0;
        this.combo = 0;
        this.totalReps = 0;
    }

    public int getStage() {
        if (strengthLevel >= 45) return 4;
        if (strengthLevel >= 25) return 3;
        if (strengthLevel >= 10) return 2;
        return 1;
    }

    public String getStageTitle() {
        return switch (getStage()) {
            case 4 -> "一拳超人";
            case 3 -> "气波大师";
            case 2 -> "健身猛男";
            default -> "健身菜鸡";
        };
    }

    public int getStageColor() {
        return switch (getStage()) {
            case 4 -> 0xFFFFD84D;
            case 3 -> 0xFF74E8FF;
            case 2 -> 0xFFFF964F;
            default -> 0xFFD0D6E2;
        };
    }

    /**
     * Smooth exp required per level so ~55-75 good/perfect curls (~2-3 minutes) reaches Lv.60!
     */
    public double getExpNeeded() {
        return Math.round(18.0 + strengthLevel * 6.5 + strengthLevel * strengthLevel * 0.35);
    }

    /**
     * Combo multiplier: x1.0 -> x5.0 as consecutive PERFECT curls climb!
     */
    public double getComboMult() {
        return Math.min(5.0, 1.0 + combo * 0.45);
    }

    /**
     * Adds exp and returns how many levels were gained.
     */
    public int addExp(double amount) {
        if (strengthLevel >= MAX_LEVEL) {
            exp = 0.0;
            return 0;
        }
        int gained = 0;
        exp += amount;
        while (strengthLevel < MAX_LEVEL && exp >= getExpNeeded()) {
            exp -= getExpNeeded();
            strengthLevel++;
            gained++;
        }
        if (strengthLevel >= MAX_LEVEL) {
            exp = 0.0;
        }
        return gained;
    }

    /**
     * Comically huge Gigachad bodybuilder arm bulk-up scale: 1.0x at Lv.0 -> 3.60x WIDE at Lv.60!!
     */
    public float getArmBulkScale() {
        float t = Math.max(0f, Math.min(1f, strengthLevel / (float) MAX_LEVEL));
        return 1.0f + 2.60f * t;
    }
}
