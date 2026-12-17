package com.cngym.shell;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_2338;
import net.minecraft.class_3222;
import net.minecraft.class_332;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_746;
import net.minecraft.server.MinecraftServer;

public interface GymHotEngine {
    void onHotLoaded(String reason);
    void onHotUnloading();
    void onServerTick(MinecraftServer server);
    void onClientTick();
    void forceCleanupOnDisable(MinecraftServer server);

    // Placed Dumbbell right-click -> enter Front-Facing Third-Person Workout Mode!
    void onClientRightClickDumbbellBlock(class_2338 pos);
    boolean isWorkoutModeActive();
    float getWorkoutCamBlend(); // 0.0 (first-person) .. 1.0 (front-facing second-person)
    float getWorkoutCurlProgress(); // 0.0 (down) .. 1.0 (curled up)
    default boolean shouldHideFirstPersonHand() { return false; }
    default double[] computeCinematicCamera(class_1297 focusedEntity, float tickDelta) { return null; }

    // Arm bulk-up & lifting animation hooks
    float getArmBulkScaleForPlayer(class_1309 entity);
    void applyPlayerModelPose(class_591<?> model, class_1309 entity);
    default void onBeforeModelPartRotate(class_630 part) {}
    void applyFirstPersonArmScale(class_4587 matrices, class_746 player);

    // Empty-hand left-click punch interception (works on air, blocks, AND entities!)
    boolean onClientEmptyHandPunch();

    // 3D world rendering (Blender .obj Dumbbell on ground & in hands + shockwave rings + floating text)
    void renderWorldFx(WorldRenderContext ctx);

    // 3:4 HUD (top strength badge + hotbar-top "Perfect Sweet Spot" charge bar during workout!)
    void renderHudOverlay(class_332 ctx, float tickDelta);

    // Networking
    void onServerReceiveAction(class_3222 player, String action, String payload);
    void onClientReceiveSync(String jsonPayload);
    void onClientReceiveFx(String fxPayload);

    // Unified ModMenu / F9 Config Screen
    class_437 createConfigScreen(class_437 parent);
}
