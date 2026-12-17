package com.cngym.hot;

import com.cngym.shell.GymBridge;
import com.cngym.shell.GymHotEngine;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.class_1109;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1540;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_2246;
import net.minecraft.class_2390;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_2394;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3414;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_591;
import net.minecraft.class_630;
import net.minecraft.class_746;
import net.minecraft.class_7833;
import net.minecraft.class_7923;
import net.minecraft.server.MinecraftServer;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hot-reloadable core engine for One-Punch Gym ("一拳健身房"):
 * - Real Blender 3D Dumbbell (.obj) placed on ground -> right-click enters Front-Facing Second-Person Workout Mode
 * - "Perfect Sweet Spot" charge bar above hotbar (hold -> release in gold zone -> PERFECT x3 + Combo!)
 * - 4-Stage Empty-Hand Left-Click Escalation (Wall Smash -> White Shockwave Tunnel -> One-Punch Blood Mist!)
 * - Visibly bulkier 1st & 3rd person arms + Stage 3 steam / Stage 4 golden aura
 */
public final class GymHotEngineImpl implements GymHotEngine {
    private static final class_2960 TEX_HUD_BADGE = new class_2960(GymBridge.MOD_ID, "textures/gui/hud_badge.png");
    private static final class_3414 SND_ANVIL     = class_3414.method_47908(new class_2960("minecraft", "block.anvil.land"));
    private static final class_3414 SND_XP        = class_3414.method_47908(new class_2960("minecraft", "entity.experience_orb.pickup"));
    private static final class_3414 SND_LEVELUP   = class_3414.method_47908(new class_2960("minecraft", "entity.player.levelup"));
    private static final class_3414 SND_EXPLODE   = class_3414.method_47908(new class_2960("minecraft", "entity.generic.explode"));
    private static final class_3414 SND_THUNDER   = class_3414.method_47908(new class_2960("minecraft", "entity.lightning_bolt.thunder"));
    private static final class_3414 SND_WHOOSH    = class_3414.method_47908(new class_2960("minecraft", "entity.player.attack.sweep"));
    private static final class_3414 SND_WEAK      = class_3414.method_47908(new class_2960("minecraft", "entity.chicken.hurt"));

    private static final class FlyingMob {
        final class_1309 mob;
        final long expireMs;
        FlyingMob(class_1309 mob, long expireMs) { this.mob = mob; this.expireMs = expireMs; }
    }

    private static final class FlyingDebris {
        final class_1540 block;
        final long expireMs;
        FlyingDebris(class_1540 block, long expireMs) { this.block = block; this.expireMs = expireMs; }
    }

    /**
     * Progressive supersonic shockwave wavefront: carves 65~320 blocks smoothly across ~15 ticks
     * with ZERO server lag, launching MASSIVE avalanches of flying physical blocks and vaporizing mobs into blood mist!
     */
    private static final class ActiveShockwaveWave {
        final class_3218 world;
        final class_3222 shooter;
        final double ox, oy, oz;
        final double dx, dy, dz;
        final double maxRange;
        final double radius;
        final double stepPerTick;
        final boolean isStage4;
        final boolean serious;
        final boolean breakBlocks;
        final boolean bloodMist;
        double currentDist = 1.5;
        int launchedBlocks = 0;
        final int maxFlyingBlocks;

        ActiveShockwaveWave(class_3218 world, class_3222 shooter,
                            double ox, double oy, double oz, double dx, double dy, double dz,
                            double maxRange, double radius, double stepPerTick,
                            boolean isStage4, boolean serious, boolean breakBlocks, boolean bloodMist) {
            this.world = world;
            this.shooter = shooter;
            this.ox = ox; this.oy = oy; this.oz = oz;
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.maxRange = maxRange;
            this.radius = radius;
            this.stepPerTick = stepPerTick;
            this.isStage4 = isStage4;
            this.serious = serious;
            this.breakBlocks = breakBlocks;
            this.bloodMist = bloodMist;
            this.maxFlyingBlocks = serious ? 320 : (isStage4 ? 220 : 140);
        }
    }

    // Server state
    private final Map<UUID, GymPlayerState> serverStates = new ConcurrentHashMap<>();
    private final List<FlyingMob> flyingMobs = new ArrayList<>();
    private final List<FlyingDebris> flyingDebris = new ArrayList<>();
    private final List<ActiveShockwaveWave> activeWaves = new ArrayList<>();
    private final Map<UUID, Long> lastPunchMs = new ConcurrentHashMap<>();
    private int auraTicker = 0;

    // Client state
    private final GymPlayerState clientState = new GymPlayerState();
    private final GymObjMeshRenderer objRenderer = new GymObjMeshRenderer();
    private final GymWorldFxRenderer worldFx = new GymWorldFxRenderer();

    // Client Workout Mode state
    private boolean workoutMode = false;
    private class_2338 workoutBlockPos = null;
    private float workoutCamBlend = 0f;
    private boolean waitForInitialRelease = false;
    private boolean charging = false;
    private float chargePos = 0f;
    private float chargeDir = 1f;
    private float sweetCenter = 0.72f;
    private float curlVisual = 0f;
    private float pressPop = 0f;
    private String lastResultBanner = "";
    private int lastResultColor = 0xFFFFFFFF;
    private long lastResultUntilMs = 0L;
    private long lastClientPunchMs = 0L;
    private long punchFlashStartMs = 0L;
    private long punchFlashDurMs = 0L;
    private boolean punchFlashColossal = false;

    // Lv.60 Max-Level Empty-Hand Right-Click "SERIOUS PUNCH" Charge & Cinematic Animation!
    private boolean seriousCharging = false;
    private float seriousCharge = 0f;
    private boolean seriousReadyBeeped = false;
    private int seriousTickCounter = 0;
    private long seriousAnimStartMs = 0L;
    private long seriousAnimDurMs = 0L;
    private float seriousCamBlend = 0f;
    private float seriousReleaseBlend = 0f;
    private boolean needInitialSync = true;

    // Tracked local player arm & torso ModelParts for EMF / FA+Player compatibility
    private class_630 trackedRightArm = null;
    private class_630 trackedLeftArm = null;
    private class_630 trackedRightSleeve = null;
    private class_630 trackedLeftSleeve = null;
    private class_630 trackedBody = null;
    private class_630 trackedJacket = null;
    private long trackedArmFrameMs = 0L;

    public GymPlayerState getClientState() {
        return clientState;
    }

    @Override
    public void onHotLoaded(String reason) {
        GymConfig.get();
        loadServerProgress();
        needInitialSync = true;
        System.out.println("[CnGym] Hot engine loaded (" + reason + ")");
    }

    @Override
    public void onHotUnloading() {
        saveServerProgress();
        workoutMode = false;
        workoutCamBlend = 0f;
        worldFx.clearAll();
    }

    @Override
    public void forceCleanupOnDisable(MinecraftServer server) {
        workoutMode = false;
        workoutCamBlend = 0f;
        flyingMobs.clear();
        flyingDebris.clear();
        activeWaves.clear();
        worldFx.clearAll();
    }

    // -------------------------------------------------------------------------
    // Workout Mode (Right-click Ground Dumbbell -> Front-Facing Second-Person!)
    // -------------------------------------------------------------------------

    @Override
    public void onClientRightClickDumbbellBlock(class_2338 pos) {
        if (workoutMode) {
            // Right-click is used for holding & charging the Dumbbell lift; ignore re-clicks on the block!
            return;
        }
        workoutMode = true;
        workoutBlockPos = pos.method_10062();
        waitForInitialRelease = true; // Wait until the enter-workout right-click is released!
        charging = false;
        chargePos = 0f;
        chargeDir = 1f;
        pressPop = 0f;
        sweetCenter = 0.68f;
        lastResultBanner = "";
        lastResultUntilMs = 0L;
    }

    private void exitWorkoutMode() {
        workoutMode = false;
        waitForInitialRelease = false;
        charging = false;
        chargePos = 0f;
        pressPop = 0f;
    }

    @Override
    public boolean isWorkoutModeActive() {
        return workoutMode;
    }

    @Override
    public float getWorkoutCamBlend() {
        return workoutCamBlend;
    }

    @Override
    public float getWorkoutCurlProgress() {
        return curlVisual;
    }

    @Override
    public boolean shouldHideFirstPersonHand() {
        return workoutMode || workoutCamBlend > 0.05f || seriousCamBlend > 0.05f;
    }

    @Override
    public double[] computeCinematicCamera(class_1297 focusedEntity, float tickDelta) {
        if (focusedEntity == null) return null;
        double px = net.minecraft.class_3532.method_16436(tickDelta, focusedEntity.field_6014, focusedEntity.method_23317());
        double py = net.minecraft.class_3532.method_16436(tickDelta, focusedEntity.field_6036, focusedEntity.method_23318());
        double pz = net.minecraft.class_3532.method_16436(tickDelta, focusedEntity.field_5969, focusedEntity.method_23321());
        float yaw = focusedEntity.method_5705(tickDelta);
        double rad = Math.toRadians(yaw);
        double fx = -Math.sin(rad);
        double fz = Math.cos(rad);
        double rx = Math.cos(rad);  // Player's right vector
        double rz = Math.sin(rad);

        // 1. Dumbbell Workout Mode: Front-Facing Second-Person Camera
        if (workoutCamBlend > 0.005f) {
            float ease = workoutCamBlend * workoutCamBlend * (3f - 2f * workoutCamBlend);
            double dist = 2.55 * ease;
            double camX = px + fx * dist;
            double camY = py + 1.52 - 0.14 * ease;
            double camZ = pz + fz * dist;
            return new double[]{camX, camY, camZ, yaw + 180.0 * ease, 7.5 * ease};
        }

        // 2. Orbital-Cannon / Anime Right-Click Charge & Serious Punch Cinematic Camera!
        if (seriousCamBlend > 0.005f) {
            float ease = seriousCamBlend * seriousCamBlend * (3f - 2f * seriousCamBlend);
            float rel = seriousReleaseBlend * seriousReleaseBlend * (3f - 2f * seriousReleaseBlend);

            // Charge phase: Dramatic 3/4 side-front low-angle hero shot framing player + spinning 3D rings!
            double chargeAngle = Math.toRadians(36.0 + seriousCharge * 22.0);
            double cDist = 3.25 + seriousCharge * 0.75;
            double cOffX = (fx * Math.cos(chargeAngle) + rx * Math.sin(chargeAngle)) * cDist;
            double cOffZ = (fz * Math.cos(chargeAngle) + rz * Math.sin(chargeAngle)) * cDist;
            double cOffY = 1.08 - 0.14 * seriousCharge;

            // Release phase: Dramatic over-the-shoulder side-back panoramic shot looking straight down the 320-block beam!
            double rOffX = (-fx * 3.8 + rx * 2.2);
            double rOffZ = (-fz * 3.8 + rz * 2.2);
            double rOffY = 2.05;

            double offX = (cOffX + (rOffX - cOffX) * rel) * ease;
            double offY = 1.62 + ((cOffY + (rOffY - cOffY) * rel) - 1.62) * ease;
            double offZ = (cOffZ + (rOffZ - cOffZ) * rel) * ease;

            double camX = px + offX;
            double camY = py + offY;
            double camZ = pz + offZ;

            // Look target: player chest during charge -> 18 blocks down the punch beam on release!
            double lookX = px + fx * (18.0 * rel);
            double lookY = py + 1.25 + 0.15 * rel;
            double lookZ = pz + fz * (18.0 * rel);

            double ddx = lookX - camX;
            double ddy = lookY - camY;
            double ddz = lookZ - camZ;
            double horiz = Math.sqrt(ddx * ddx + ddz * ddz);
            double targetYaw = Math.toDegrees(Math.atan2(-ddx, ddz));
            double targetPitch = Math.toDegrees(-Math.atan2(ddy, Math.max(0.001, horiz)));
            return new double[]{camX, camY, camZ, targetYaw, targetPitch};
        }

        return null;
    }

    private static boolean isRightMouseDown(class_310 mc) {
        if (mc == null) return false;
        if (mc.field_1690.field_1904.method_1434()) return true;
        try {
            long win = mc.method_22683().method_4490();
            return win != 0L && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public void onClientTick() {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null || mc.field_1687 == null) return;
        if (needInitialSync) {
            needInitialSync = false;
            sendC2SAction("req_sync", "");
        }

        // Smooth camera blend into/out of Front-Facing Second-Person Workout Mode!
        if (workoutMode) {
            workoutCamBlend = Math.min(1.0f, workoutCamBlend + 0.12f);
            // Exit if player sneaks, opens a screen, or walks far from the placed Dumbbell
            if (mc.field_1755 != null || mc.field_1690.field_1832.method_1434()) {
                exitWorkoutMode();
                return;
            }
            if (workoutBlockPos != null) {
                if (mc.field_1687.method_8320(workoutBlockPos).method_26204() != GymBridge.DUMBBELL_BLOCK
                        || mc.field_1724.method_5649(workoutBlockPos.method_10263() + 0.5, workoutBlockPos.method_10264(), workoutBlockPos.method_10260() + 0.5) > 25.0) {
                    exitWorkoutMode();
                    return;
                }
            }

            // Pure Right-Click Hold-to-Charge! Wait for initial enter click to release first.
            boolean rightDown = isRightMouseDown(mc);
            if (waitForInitialRelease) {
                if (!rightDown) {
                    waitForInitialRelease = false;
                }
                curlVisual *= 0.80f;
            } else if (rightDown) {
                charging = true;
                pressPop *= 0.65f;
                // Smooth rhythmic charge speed
                float speed = 0.048f + Math.min(0.032f, clientState.combo * 0.0035f);
                chargePos += speed * chargeDir;
                if (chargePos >= 1.0f) {
                    chargePos = 1.0f;
                    chargeDir = -1f;
                } else if (chargePos <= 0.0f) {
                    chargePos = 0.0f;
                    chargeDir = 1f;
                }
                curlVisual += (chargePos - curlVisual) * 0.45f;
            } else {
                if (charging) {
                    // Released Right-Click! Evaluate Perfect / Good / Miss & trigger Overhead Press!
                    charging = false;
                    float dist = Math.abs(chargePos - sweetCenter);
                    String grade;
                    if (dist <= 0.095f) {
                        grade = "perfect";
                        pressPop = 1.0f;
                    } else if (dist <= 0.22f) {
                        grade = "good";
                        pressPop = 0.72f;
                    } else {
                        grade = "miss";
                        pressPop = 0.15f;
                    }
                    sendC2SAction("curl", grade);
                    chargePos = 0f;
                    chargeDir = 1f;
                    // Shift sweet spot smoothly for next rep
                    sweetCenter = 0.48f + (float) (Math.random() * 0.36);
                }
                curlVisual *= 0.78f;
            }
            if (pressPop > 0f) {
                pressPop = Math.max(0f, pressPop - 0.075f);
            }
        } else {
            workoutCamBlend = Math.max(0.0f, workoutCamBlend - 0.14f);
            curlVisual *= 0.75f;
            pressPop = 0f;

            // Empty-Hand Right-Click Charge (Lv.10+ charged punch; Stage 4 Lv.45+ / Max Lv.60 triggers SERIOUS PUNCH Cinematic!)
            boolean emptyHand = mc.field_1724.method_6047().method_7960();
            boolean rightDown = isRightMouseDown(mc);
            if (mc.field_1755 == null && clientState.strengthLevel >= 10 && emptyHand) {
                if (rightDown) {
                    seriousCharging = true;
                    seriousCharge = Math.min(1.0f, seriousCharge + 0.036f); // ~1.4s to 100%
                    seriousTickCounter++;
                    if (seriousCharge > 0.25f) {
                        float shake = (seriousCharge - 0.25f) * 1.15f;
                        mc.field_1724.method_36457(mc.field_1724.method_36455() + (float) ((Math.random() - 0.5) * shake));
                        mc.field_1724.method_36456(mc.field_1724.method_36454() + (float) ((Math.random() - 0.5) * shake));
                    }
                    if (GymConfig.get().enableSoundFx && seriousTickCounter % 4 == 0) {
                        mc.method_1483().method_4873(class_1109.method_4757(SND_XP, 0.65f + seriousCharge * 1.35f, 0.22f + seriousCharge * 0.25f));
                    }
                    if (seriousCharge >= 0.78f && !seriousReadyBeeped) {
                        seriousReadyBeeped = true;
                        if (GymConfig.get().enableSoundFx) {
                            mc.method_1483().method_4873(class_1109.method_4757(SND_ANVIL, 1.55f, 0.45f));
                        }
                    }
                } else if (seriousCharging) {
                    seriousCharging = false;
                    seriousReadyBeeped = false;
                    if (seriousCharge >= 0.78f && clientState.getStage() >= 4) {
                        // Stage 4 (Lv.45+) & Max Lv.60: FULL SERIOUS PUNCH CINEMATIC + 320-BLOCK CANYON!
                        seriousAnimStartMs = System.currentTimeMillis();
                        seriousAnimDurMs = 1150L;
                        punchFlashStartMs = seriousAnimStartMs;
                        punchFlashDurMs = 520L;
                        punchFlashColossal = true;
                        sendC2SAction("serious_punch", "");
                    } else if (seriousCharge >= 0.30f) {
                        // Charged power punch for lower stages or partial charge!
                        punchFlashStartMs = System.currentTimeMillis();
                        punchFlashDurMs = 240L;
                        punchFlashColossal = (clientState.getStage() >= 3 && seriousCharge >= 0.78f);
                        sendC2SAction(seriousCharge >= 0.78f ? "serious_punch" : "punch", "");
                    }
                    seriousCharge = 0f;
                }
            } else {
                seriousCharging = false;
                seriousCharge = 0f;
                seriousReadyBeeped = false;
            }

            // Smoothly drive Cinematic Charge & Release Camera blends (Stage 3+ Lv.25+ gets the epic orbital-cannon hero camera!)
            boolean inReleaseAnim = (seriousAnimDurMs > 0L && System.currentTimeMillis() - seriousAnimStartMs < seriousAnimDurMs);
            boolean epicCamStage = (clientState.getStage() >= 3);
            if ((seriousCharging && epicCamStage) || inReleaseAnim) {
                seriousCamBlend = Math.min(1.0f, seriousCamBlend + 0.14f);
            } else {
                seriousCamBlend = Math.max(0.0f, seriousCamBlend - 0.10f);
            }
            if (inReleaseAnim) {
                seriousReleaseBlend = Math.min(1.0f, seriousReleaseBlend + 0.28f);
            } else {
                seriousReleaseBlend = Math.max(0.0f, seriousReleaseBlend - 0.15f);
            }
        }
    }

    /**
     * Exact shoulder-pivot lift angle (radians from straight down):
     * - 0.72 rad: Ready grip in front of waist
     * - 0.72 -> 2.15 rad: Holding Right-Click curls Dumbbell up to chest/chin
     * - 2.95 rad: Releasing in Good/Perfect thrusts Dumbbell HIGH OVERHEAD!
     */
    private float computeWorkoutArmAlpha() {
        float baseAlpha = 0.72f + curlVisual * 1.43f;
        if (pressPop > 0.01f) {
            float popEase = (float) Math.sin(Math.min(1.0f, pressPop) * Math.PI * 0.5);
            return baseAlpha + (2.95f - baseAlpha) * popEase;
        }
        return baseAlpha;
    }

    // -------------------------------------------------------------------------
    // Arm Bulk-Up & Third-Person / First-Person Poses
    // -------------------------------------------------------------------------

    @Override
    public float getArmBulkScaleForPlayer(class_1309 entity) {
        if (!GymConfig.get().enableArmBulkUp) return 1.0f;
        class_310 mc = class_310.method_1551();
        if (mc != null && entity == mc.field_1724) {
            return clientState.getArmBulkScale();
        }
        return 1.0f;
    }

    @Override
    public void applyPlayerModelPose(class_591<?> model, class_1309 entity) {
        if (model == null || entity == null) return;
        float bulk = getArmBulkScaleForPlayer(entity);

        // Scale BOTH arms + sleeves dramatically wider (1.0x -> 3.6x!) AND broaden chest/shoulders into V-taper Gigachad!
        scaleArm(model.field_3401, bulk);  // rightArm
        scaleArm(model.field_27433, bulk); // leftArm
        scaleArm(model.field_3486, bulk);  // rightSleeve
        scaleArm(model.field_3484, bulk);  // leftSleeve
        float chestW = 1.0f + (bulk - 1.0f) * 0.22f; // 1.0x -> 1.57x broad chest!
        if (model.field_3391 != null) { model.field_3391.field_37938 = chestW; model.field_3391.field_37940 = 1.0f + (bulk - 1.0f) * 0.14f; }
        if (model.field_3483 != null) { model.field_3483.field_37938 = chestW; model.field_3483.field_37940 = 1.0f + (bulk - 1.0f) * 0.14f; }

        // Track local player's arm & body ModelParts so GymModelPartMixin can re-apply pose AFTER EMF/FA+Player!
        class_310 mc = class_310.method_1551();
        if (mc != null && entity == mc.field_1724) {
            trackedRightArm = model.field_3401;
            trackedLeftArm = model.field_27433;
            trackedRightSleeve = model.field_3486;
            trackedLeftSleeve = model.field_3484;
            trackedBody = model.field_3391;
            trackedJacket = model.field_3483;
            trackedArmFrameMs = System.currentTimeMillis();
        }

        // During Workout Mode, drive real synchronized Dumbbell curling & overhead press pose on BOTH arms!
        if (mc != null && entity == mc.field_1724 && workoutCamBlend > 0.05f) {
            float alpha = computeWorkoutArmAlpha();
            float tremor = charging ? (float) Math.sin(System.currentTimeMillis() * 0.055) * 0.035f * curlVisual : 0f;
            float armPitch = -(alpha + tremor);
            model.field_3401.field_3654 = armPitch;
            model.field_27433.field_3654 = armPitch;
            model.field_3401.field_3675 = -0.22f;
            model.field_27433.field_3675 = 0.22f;
            model.field_3401.field_3674 = 0.08f;
            model.field_27433.field_3674 = -0.08f;

            model.field_3486.field_3654 = armPitch;
            model.field_3484.field_3654 = armPitch;
            model.field_3486.field_3675 = -0.22f;
            model.field_3484.field_3675 = 0.22f;
            model.field_3486.field_3674 = 0.08f;
            model.field_3484.field_3674 = -0.08f;
        } else if (mc != null && entity == mc.field_1724) {
            long now = System.currentTimeMillis();
            if (seriousAnimDurMs > 0L && now - seriousAnimStartMs < seriousAnimDurMs) {
                model.field_3401.field_3654 = -1.62f;
                model.field_3486.field_3654 = -1.62f;
                model.field_3401.field_3675 = -0.10f;
                model.field_3486.field_3675 = -0.10f;
                model.field_27433.field_3654 = 0.55f;
                model.field_3484.field_3654 = 0.55f;
            } else if (seriousCharging && seriousCharge > 0.05f) {
                float shake = (float) Math.sin(now * 0.075) * 0.055f * seriousCharge;
                model.field_3401.field_3654 = 0.15f + seriousCharge * 0.72f + shake;
                model.field_3486.field_3654 = model.field_3401.field_3654;
                model.field_3401.field_3675 = 0.42f * seriousCharge;
                model.field_3486.field_3675 = 0.42f * seriousCharge;
                model.field_27433.field_3654 = -1.42f * Math.min(1f, seriousCharge * 1.4f);
                model.field_3484.field_3654 = model.field_27433.field_3654;
            }
        }
    }

    public void onBeforeModelPartRotate(class_630 part) {
        if (part == null) return;
        long now = System.currentTimeMillis();
        if (now - trackedArmFrameMs > 250L) return;

        // Broaden torso/jacket width cleanly without touching rotation or position!
        if (part == trackedBody || part == trackedJacket) {
            if (GymConfig.get().enableArmBulkUp) {
                float bulk = clientState.getArmBulkScale();
                part.field_37938 = 1.0f + (bulk - 1.0f) * 0.22f;
                part.field_37940 = 1.0f + (bulk - 1.0f) * 0.14f;
            }
            return;
        }

        boolean isRight = (part == trackedRightArm || part == trackedRightSleeve);
        boolean isLeft  = (!isRight) && (part == trackedLeftArm || part == trackedLeftSleeve);
        if (!isRight && !isLeft) return;

        // Always keep 3.6x Gigachad arm bulk-up scale even after EMF .jem animations!
        if (GymConfig.get().enableArmBulkUp) {
            scaleArm(part, clientState.getArmBulkScale());
        }

        // Override EMF / FA+Player arm rotation ONLY during Workout Mode or Serious Punch!
        // IMPORTANT: Never overwrite pivotX/Y/Z (field_3657/3656/3655) so FA+Player shoulder joints stay 100% attached!
        if (workoutCamBlend > 0.05f) {
            float alpha = computeWorkoutArmAlpha();
            float tremor = charging ? (float) Math.sin(now * 0.055) * 0.035f * curlVisual : 0f;
            part.field_3654 = -(alpha + tremor);
            part.field_3675 = isRight ? -0.22f : 0.22f;
            part.field_3674 = isRight ? 0.08f : -0.08f;
        } else if (seriousAnimDurMs > 0L && now - seriousAnimStartMs < seriousAnimDurMs) {
            // Iconic Serious Punch follow-through: Right fist slammed straight forward, Left arm swept back!
            if (isRight) {
                part.field_3654 = -1.62f;
                part.field_3675 = -0.10f;
                part.field_3674 = 0.0f;
            } else {
                part.field_3654 = 0.55f;
                part.field_3675 = -0.25f;
                part.field_3674 = -0.15f;
            }
        } else if (seriousCharging && seriousCharge > 0.05f) {
            // Iconic Anime Charge Stance: Right fist coiled way back with tremor, Left arm extended forward aiming!
            float shake = (float) Math.sin(now * 0.075) * 0.055f * seriousCharge;
            if (isRight) {
                part.field_3654 = 0.15f + seriousCharge * 0.72f + shake;
                part.field_3675 = 0.42f * seriousCharge;
                part.field_3674 = 0.18f * seriousCharge;
            } else {
                part.field_3654 = -1.42f * Math.min(1f, seriousCharge * 1.4f);
                part.field_3675 = 0.14f;
                part.field_3674 = -0.06f;
            }
        }
    }

    private static void scaleArm(class_630 part, float bulk) {
        if (part == null) return;
        part.field_37938 = bulk;               // xScale (wider!)
        part.field_37939 = 1.0f + (bulk - 1.0f) * 0.18f; // slight yScale
        part.field_37940 = bulk;               // zScale (thicker!)
    }

    @Override
    public void applyFirstPersonArmScale(class_4587 matrices, class_746 player) {
        if (matrices == null) return;
        if (GymConfig.get().enableArmBulkUp) {
            float bulk = clientState.getArmBulkScale();
            if (bulk > 1.01f) {
                float fpScale = 1.0f + (bulk - 1.0f) * 0.55f;
                matrices.method_22905(fpScale, 1.0f, fpScale);
            }
        }
        long now = System.currentTimeMillis();
        if (seriousAnimDurMs > 0L && now - seriousAnimStartMs < seriousAnimDurMs) {
            float p = (now - seriousAnimStartMs) / (float) seriousAnimDurMs;
            float thrust = (p < 0.18f) ? (p / 0.18f) : Math.max(0f, 1f - (p - 0.18f) / 0.82f);
            matrices.method_22904(-0.18 * thrust, 0.12 * thrust, -0.65 * thrust);
            matrices.method_22905(1f + 0.35f * thrust, 1f + 0.35f * thrust, 1f + 0.35f * thrust);
        } else if (seriousCharging && seriousCharge > 0.02f) {
            double shakeX = (Math.random() - 0.5) * 0.045 * seriousCharge;
            double shakeY = (Math.random() - 0.5) * 0.045 * seriousCharge;
            matrices.method_22904(0.14 * seriousCharge + shakeX, -0.10 * seriousCharge + shakeY, 0.28 * seriousCharge);
        }
    }

    // -------------------------------------------------------------------------
    // Empty-Hand Left-Click Punch Trigger
    // -------------------------------------------------------------------------

    @Override
    public boolean onClientEmptyHandPunch() {
        // Left-click stays normal vanilla Minecraft! All super-powered punches are triggered ONLY by Right-Click hold-to-charge!
        return false;
    }

    // -------------------------------------------------------------------------
    // 3D World Rendering: Ground Blender .obj Dumbbells + Held Workout Dumbbell + Shockwaves
    // -------------------------------------------------------------------------

    @Override
    public void renderWorldFx(WorldRenderContext ctx) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1687 == null || mc.field_1724 == null) return;
        class_4587 matrices = ctx.matrixStack();
        if (matrices == null || ctx.consumers() == null) return;
        class_243 cam = ctx.camera().method_19326();

        // 1. Render every placed 3D Blender Dumbbell on the ground (within 18 blocks)
        if (GymBridge.DUMBBELL_BLOCK != null) {
            class_2338 pPos = mc.field_1724.method_24515();
            int rad = 16;
            for (int dx = -rad; dx <= rad; dx++) {
                for (int dy = -6; dy <= 6; dy++) {
                    for (int dz = -rad; dz <= rad; dz++) {
                        class_2338 bp = pPos.method_10069(dx, dy, dz);
                        if (workoutMode && bp.equals(workoutBlockPos)) continue; // Lifted in player's hands!
                        if (mc.field_1687.method_8320(bp).method_26204() == GymBridge.DUMBBELL_BLOCK) {
                            matrices.method_22903();
                            matrices.method_22904(
                                    bp.method_10263() + 0.5 - cam.field_1352,
                                    bp.method_10264() + 0.19 - cam.field_1351,
                                    bp.method_10260() + 0.5 - cam.field_1350
                            );
                            objRenderer.render(matrices, ctx.consumers(), 0x00F000F0);
                            matrices.method_22909();
                        }
                    }
                }
            }
        }

        // 2. Render the lifted 3D Blender Dumbbell locked right inside BOTH hands during Workout Mode!
        if (workoutCamBlend > 0.05f) {
            class_746 pl = mc.field_1724;
            float tickDelta = ctx.tickDelta();
            double px = net.minecraft.class_3532.method_16436(tickDelta, pl.field_6014, pl.method_23317());
            double py = net.minecraft.class_3532.method_16436(tickDelta, pl.field_6036, pl.method_23318());
            double pz = net.minecraft.class_3532.method_16436(tickDelta, pl.field_5969, pl.method_23321());
            // Use actual bodyYaw so the Dumbbell stays aligned with the player's torso & arms!
            float bodyYaw = net.minecraft.class_3532.method_17821(tickDelta, pl.field_6220, pl.field_6283);
            double rad = Math.toRadians(bodyYaw);
            double fx = -Math.sin(rad);
            double fz = Math.cos(rad);

            // Exact shoulder-pivot hand arc: Waist -> Chest Curl -> High Overhead Press!
            float alpha = computeWorkoutArmAlpha();
            double forwardOff = 0.58 * Math.sin(alpha) + 0.06;
            double heightOff  = 1.375 - 0.58 * Math.cos(alpha);

            matrices.method_22903();
            matrices.method_22904(
                    px + fx * forwardOff - cam.field_1352,
                    py + heightOff - cam.field_1351,
                    pz + fz * forwardOff - cam.field_1350
            );
            matrices.method_22907(class_7833.field_40716.rotationDegrees(-bodyYaw));
            matrices.method_22907(class_7833.field_40714.rotationDegrees(curlVisual * 22f));
            matrices.method_22905(1.12f, 1.12f, 1.12f);
            objRenderer.render(matrices, ctx.consumers(), 0x00F000F0);
            matrices.method_22909();
        }

        // 3. Render 3D Orbital-Cannon Charging Rings & Converging Energy Beams around Coiled Right Fist (Stage 3+ Lv.25+)!
        if (seriousCharging && seriousCharge > 0.03f && clientState.getStage() >= 3) {
            class_746 pl = mc.field_1724;
            float td = ctx.tickDelta();
            double px = net.minecraft.class_3532.method_16436(td, pl.field_6014, pl.method_23317());
            double py = net.minecraft.class_3532.method_16436(td, pl.field_6036, pl.method_23318());
            double pz = net.minecraft.class_3532.method_16436(td, pl.field_5969, pl.method_23321());
            float bodyYaw = net.minecraft.class_3532.method_17821(td, pl.field_6220, pl.field_6283);
            double rad = Math.toRadians(bodyYaw);
            double fx = -Math.sin(rad), fz = Math.cos(rad);
            double rx = Math.cos(rad),  rz = Math.sin(rad);
            // Position right on the coiled right fist (right side & slightly back)
            double fistX = px + rx * 0.44 - fx * (0.25 + 0.25 * seriousCharge);
            double fistY = py + 1.05 + 0.15 * seriousCharge;
            double fistZ = pz + rz * 0.44 - fz * (0.25 + 0.25 * seriousCharge);
            worldFx.renderChargeAura(ctx, fistX, fistY, fistZ, px, py, pz, seriousCharge, seriousCharge >= 0.78f);
        }

        // 4. Render 3D Shockwave Rings, Blood-Mist Clouds & Floating Text
        worldFx.render(ctx);
    }

    // -------------------------------------------------------------------------
    // 3:4 Centered HUD: Top Strength Badge + Hotbar-Top "Perfect Sweet Spot" Bar!
    // -------------------------------------------------------------------------

    @Override
    public void renderHudOverlay(class_332 ctx, float tickDelta) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null || mc.field_1772 == null) return;
        if (mc.field_1690.field_1842) return;

        class_327 font = mc.field_1772;
        int sw = mc.method_22683().method_4486();
        int sh = mc.method_22683().method_4502();
        int cx = sw / 2;

        // 1. Top 3:4-safe Strength Badge — ONLY shown during Dumbbell Workout Mode!
        if (workoutMode || workoutCamBlend > 0.05f) {
            float hudScale = Math.max(0.65f, Math.min(1.0f, (sh * 0.65f) / 160.0f));
            ctx.method_51448().method_22903();
            ctx.method_51448().method_46416(cx, 6f, 0f);
            ctx.method_51448().method_22905(hudScale, hudScale, 1f);
            ctx.method_51448().method_46416(-cx, -6f, 0f);

            int bw = 160, bh = 36;
            int bx = cx - bw / 2, by = 8;
            ctx.method_25290(TEX_HUD_BADGE, bx, by, 0f, 0f, bw, bh, bw, bh);

            String title = clientState.getStageTitle() + "  Lv." + clientState.strengthLevel;
            ctx.method_25300(font, title, cx, by + 6, clientState.getStageColor());

            // Mini exp bar inside top badge
            int barW = 132, barH = 6;
            int barX = cx - barW / 2, barY = by + 22;
            ctx.method_25294(barX, barY, barX + barW, barY + barH, 0xFF18141E);
            double pct = (clientState.strengthLevel >= GymPlayerState.MAX_LEVEL)
                    ? 1.0
                    : Math.min(1.0, clientState.exp / Math.max(1.0, clientState.getExpNeeded()));
            int fillW = (int) Math.round(barW * pct);
            if (fillW > 0) {
                ctx.method_25294(barX, barY, barX + fillW, barY + barH, clientState.getStageColor());
            }
            ctx.method_51448().method_22909();
        }

        // 2. Hotbar-Top "Perfect Sweet Spot" Charge Bar during Workout Mode!
        if (workoutMode) {
            int gw = Math.min(180, (int) (sh * 0.62f));
            int gh = 16;
            int gx = cx - gw / 2;
            int gy = sh - 56;

            // Outer dark golden-trimmed frame
            ctx.method_25294(gx - 2, gy - 2, gx + gw + 2, gy + gh + 2, 0xEE181214);
            ctx.method_25294(gx - 1, gy - 1, gx + gw + 1, gy + gh + 1, 0xFFD99A26);
            ctx.method_25294(gx, gy, gx + gw, gy + gh, 0xFF221C28);

            // Green GOOD zone
            int goodL = gx + Math.max(0, Math.round((sweetCenter - 0.20f) * gw));
            int goodR = gx + Math.min(gw, Math.round((sweetCenter + 0.20f) * gw));
            ctx.method_25294(goodL, gy + 1, goodR, gy + gh - 1, 0xCC2C8F54);

            // Glowing Gold PERFECT Sweet Spot!
            int perfL = gx + Math.max(0, Math.round((sweetCenter - 0.085f) * gw));
            int perfR = gx + Math.min(gw, Math.round((sweetCenter + 0.085f) * gw));
            ctx.method_25294(perfL, gy + 1, perfR, gy + gh - 1, 0xFFFFD43B);
            ctx.method_25294(perfL, gy + 1, perfR, gy + 3, 0xFFFFF8C4);

            // Moving bright white-cyan charge pointer needle! (Clean gauge only — zero hint/combo text!)
            int needleX = gx + Math.max(1, Math.min(gw - 3, Math.round(chargePos * gw)));
            ctx.method_25294(needleX - 1, gy - 3, needleX + 3, gy + gh + 3, 0xFFFFFFFF);
            ctx.method_25294(needleX, gy - 2, needleX + 2, gy + gh + 2, 0xFF5CE8FF);
        }

        // Result feedback banner (only for major stage breakthroughs, never cluttering workout!)
        if (!workoutMode && System.currentTimeMillis() < lastResultUntilMs && !lastResultBanner.isEmpty()) {
            ctx.method_25300(font, lastResultBanner, cx, sh - 84, lastResultColor);
        }

        // Anime Impact Flash & Radial Edge Vignette on Stage 3/4 Shockwave Punches!
        long nowMs = System.currentTimeMillis();

        // Lv.60 Empty-Hand Right-Click "SERIOUS PUNCH" Charge Bar & Crimson-Gold Speedlines!
        if (seriousCharging && seriousCharge > 0.02f) {
            int gw = Math.min(200, (int) (sh * 0.65f));
            int gh = 14;
            int gx = cx - gw / 2;
            int gy = sh - 58;
            boolean ready = seriousCharge >= 0.78f;

            int auraAlpha = Math.round(145f * seriousCharge);
            int auraCol = (auraAlpha << 24) | (ready ? 0xFF3B1F : 0xFFD43B);
            int auraEdge = Math.max(6, Math.round(28f * seriousCharge));
            ctx.method_25294(0, 0, sw, auraEdge, auraCol);
            ctx.method_25294(0, sh - auraEdge, sw, sh, auraCol);
            ctx.method_25294(0, 0, auraEdge, sh, auraCol);
            ctx.method_25294(sw - auraEdge, 0, sw, sh, auraCol);

            ctx.method_25294(gx - 2, gy - 2, gx + gw + 2, gy + gh + 2, 0xEE18080A);
            ctx.method_25294(gx - 1, gy - 1, gx + gw + 1, gy + gh + 1, ready ? 0xFFFF4D2E : 0xFFFFC83D);
            ctx.method_25294(gx, gy, gx + gw, gy + gh, 0xFF221418);
            int fw = Math.round(gw * seriousCharge);
            ctx.method_25294(gx, gy, gx + fw, gy + gh, ready ? 0xFFFF3B2E : 0xFFFFC83D);
            ctx.method_25294(gx, gy, gx + fw, gy + 4, 0xFFFFF4B8);

            String chargeLabel = ready
                    ? "★ 认真一拳 蓄满！松开右键一击轰穿 320 格！ ★"
                    : String.format(Locale.ROOT, "认真一拳蓄力中... %d%% (满80%%触发必杀动画)", Math.round(seriousCharge * 100f));
            ctx.method_25300(font, chargeLabel, cx, gy - 14, ready ? 0xFFFFD84D : 0xFFFFF0C8);
        }

        // Full-Screen Anime Cinematic Banner for SERIOUS PUNCH ("必杀 · 认真系列 · 认真一拳!!")
        if (seriousAnimDurMs > 0L && nowMs - seriousAnimStartMs < seriousAnimDurMs) {
            float sp = (nowMs - seriousAnimStartMs) / (float) seriousAnimDurMs;
            float barFade = (sp < 0.72f) ? 1f : Math.max(0f, 1f - (sp - 0.72f) / 0.28f);
            int cinemaBarH = Math.round(sh * 0.13f * barFade);
            int blackA = Math.round(225f * barFade) << 24;
            ctx.method_25294(0, 0, sw, cinemaBarH, blackA);
            ctx.method_25294(0, sh - cinemaBarH, sw, sh, blackA);

            if (sp < 0.85f) {
                float textPop = (sp < 0.14f) ? (2.4f - 0.6f * (sp / 0.14f)) : 1.8f;
                int txAlpha = Math.max(15, Math.round(255f * barFade));
                int goldCol = (txAlpha << 24) | 0xFFD84D;
                int redCol  = (txAlpha << 24) | 0xFF3322;

                ctx.method_51448().method_22903();
                ctx.method_51448().method_46416(cx, sh * 0.34f, 0f);
                ctx.method_51448().method_22905(textPop, textPop, 1f);
                ctx.method_25300(font, "「必杀 · 认真系列」", 0, -14, goldCol);
                ctx.method_25300(font, "认 真 一 拳 !!", 1, 2, 0xAA000000);
                ctx.method_25300(font, "认 真 一 拳 !!", 0, 1, redCol);
                ctx.method_51448().method_22909();
            }
        }

        if (punchFlashDurMs > 0L && nowMs - punchFlashStartMs < punchFlashDurMs) {
            float fp = (nowMs - punchFlashStartMs) / (float) punchFlashDurMs;
            float intensity = (1f - fp) * (1f - fp);
            int flashAlpha = Math.round((punchFlashColossal ? 115f : 65f) * intensity);
            int rgb = punchFlashColossal ? 0xFFE88A : 0xD8F6FF;
            if (flashAlpha > 3) {
                // Full-screen brief impact flash
                ctx.method_25294(0, 0, sw, sh, (flashAlpha << 24) | rgb);
                // High-contrast golden/white border burst bars
                int edge = Math.max(10, Math.round((punchFlashColossal ? 34f : 20f) * intensity));
                int borderCol = (Math.min(220, flashAlpha * 2) << 24) | 0xFFFFFF;
                ctx.method_25294(0, 0, sw, edge, borderCol);
                ctx.method_25294(0, sh - edge, sw, sh, borderCol);
                ctx.method_25294(0, 0, edge, sh, borderCol);
                ctx.method_25294(sw - edge, 0, sw, sh, borderCol);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Server Tick: Wall-Smash Knockback Tracker + Stage 3/4 Aura Particles
    // -------------------------------------------------------------------------

    @Override
    public void onServerTick(MinecraftServer server) {
        if (server == null) return;
        long now = System.currentTimeMillis();
        GymConfig cfg = GymConfig.get();

        // 1. Track Stage 2+ launched mobs -> smash walls when they crash into solid blocks!
        if (!flyingMobs.isEmpty()) {
            Iterator<FlyingMob> it = flyingMobs.iterator();
            while (it.hasNext()) {
                FlyingMob fm = it.next();
                if (now >= fm.expireMs || fm.mob == null || !fm.mob.method_5805()) {
                    it.remove();
                    continue;
                }
                if (cfg.enableWallSmash && fm.mob.field_5976 && fm.mob.method_37908() instanceof class_3218 sw) {
                    // Horizontal wall collision! Shatter a 3x3 crater AND launch blocks flying!
                    class_2338 center = fm.mob.method_24515();
                    class_243 vel = fm.mob.method_18798();
                    double vLen = Math.max(0.2, vel.method_1033());
                    double vx = vel.field_1352 / vLen;
                    double vz = vel.field_1350 / vLen;
                    int launched = 0;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = 0; dy <= 2; dy++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                class_2338 p = center.method_10069(dx, dy, dz);
                                class_2680 bs = sw.method_8320(p);
                                if (!bs.method_26215() && bs.method_26204() != class_2246.field_9987
                                        && bs.method_26204() != GymBridge.DUMBBELL_BLOCK) {
                                    if (launched < 10 && Math.random() < 0.65) {
                                        launchFlyingBlock(sw, p, bs, vx, 0.2, vz, 1.35);
                                        launched++;
                                    } else {
                                        sw.method_8651(p, false, fm.mob);
                                    }
                                }
                            }
                        }
                    }
                    sw.method_14199(class_2398.field_11201, center.method_10263() + 0.5, center.method_10264() + 1.0, center.method_10260() + 0.5, 2, 0.4, 0.4, 0.4, 0.0);
                    fm.mob.method_5643(sw.method_48963().method_48830(), 12.0f);
                    it.remove();
                }
            }
        }

        // 1A-2. Cleanly shatter launched flying debris blocks on landing/expiry so they don't leave ugly 1x1 dirt cubes on the canyon floor!
        if (!flyingDebris.isEmpty()) {
            Iterator<FlyingDebris> dit = flyingDebris.iterator();
            while (dit.hasNext()) {
                FlyingDebris fd = dit.next();
                if (fd.block == null || !fd.block.method_5805() || now >= fd.expireMs || fd.block.method_24828()) {
                    if (fd.block != null && fd.block.method_5805()) {
                        fd.block.method_31472(); // Discard cleanly instead of placing a stray block!
                    }
                    dit.remove();
                }
            }
        }

        // 1B. Advance Progressive FAN-SHAPED Supersonic Shockwave Wavefronts (widens in a V-cone like One-Punch Man!)
        if (!activeWaves.isEmpty()) {
            Iterator<ActiveShockwaveWave> wit = activeWaves.iterator();
            class_2680 airState = class_2246.field_10124.method_9564();
            while (wit.hasNext()) {
                ActiveShockwaveWave w = wit.next();
                double endDist = Math.min(w.maxRange, w.currentDist + w.stepPerTick);

                // Normalized horizontal punch vector (hdx, hdz) + perpendicular right vector (rx, rz)
                double hLen = Math.sqrt(w.dx * w.dx + w.dz * w.dz);
                double hdx = (hLen > 0.001) ? (w.dx / hLen) : 0.0;
                double hdz = (hLen > 0.001) ? (w.dz / hLen) : 1.0;
                double rx = -hdz;
                double rz = hdx;

                if (w.breakBlocks) {
                    // PURE 3D CONE ALONG EXACT 3D AIM RAY (w.dx, w.dy, w.dz)!
                    // Power & cone width scale strictly by Stage / Level: Stage 3 (small-mid) -> Stage 4 (large) -> Lv.60 Serious (colossal!)
                    double coneSlope = w.serious ? 0.22 : (w.isStage4 ? 0.15 : 0.10);
                    double maxConeR  = w.serious ? 24.0 : (w.isStage4 ? 13.0 : 6.5);
                    double effStep   = (w.currentDist > 120.0) ? 8.0 : ((w.currentDist > 60.0) ? 11.0 : w.stepPerTick);
                    endDist = Math.min(w.maxRange, w.currentDist + effStep);

                    double tStart = Math.max(0.5, w.currentDist - 1.5);
                    double tEnd   = endDist + 1.5;
                    double rEnd   = Math.min(maxConeR, 2.2 + tEnd * coneSlope) + 1.5;

                    double c0x = w.ox + w.dx * tStart, c0y = w.oy + w.dy * tStart, c0z = w.oz + w.dz * tStart;
                    double c1x = w.ox + w.dx * tEnd,   c1y = w.oy + w.dy * tEnd,   c1z = w.oz + w.dz * tEnd;

                    int minX = (int) Math.floor(Math.min(c0x, c1x) - rEnd);
                    int maxX = (int) Math.ceil(Math.max(c0x, c1x) + rEnd);
                    int minY = Math.max(-63, (int) Math.floor(Math.min(c0y, c1y) - rEnd));
                    int maxY = Math.min(319, (int) Math.ceil(Math.max(c0y, c1y) + rEnd));
                    int minZ = (int) Math.floor(Math.min(c0z, c1z) - rEnd);
                    int maxZ = (int) Math.ceil(Math.max(c0z, c1z) + rEnd);

                    double tMinCheck = Math.max(1.0, w.currentDist - 0.5);
                    double tMaxCheck = endDist + 0.5;
                    int touchedMinY = 320, touchedMaxY = -64;

                    for (int bx = minX; bx <= maxX; bx++) {
                        double relX = (bx + 0.5) - w.ox;
                        for (int bz = minZ; bz <= maxZ; bz++) {
                            double relZ = (bz + 0.5) - w.oz;
                            int colTopCarvedY = Integer.MIN_VALUE;
                            for (int by = minY; by <= maxY; by++) {
                                double relY = (by + 0.5) - w.oy;
                                double t = relX * w.dx + relY * w.dy + relZ * w.dz;
                                if (t < tMinCheck || t > tMaxCheck) continue;

                                double px = relX - w.dx * t;
                                double py = relY - w.dy * t;
                                double pz = relZ - w.dz * t;
                                double perpSq = px * px + py * py + pz * pz;

                                double coneR = Math.min(maxConeR, 2.2 + t * coneSlope);
                                double coneRSq = coneR * coneR;
                                if (perpSq > coneRSq) continue;

                                class_2338 p = new class_2338(bx, by, bz);
                                class_2680 bs = w.world.method_8320(p);
                                if (!bs.method_26215() && bs.method_26204() != class_2246.field_9987
                                        && bs.method_26204() != GymBridge.DUMBBELL_BLOCK) {
                                    boolean isShell = (perpSq >= (coneR - 1.5) * (coneR - 1.5));
                                    double launchChance = (t < 38.0) ? 0.72 : 0.04;
                                    if (w.launchedBlocks < w.maxFlyingBlocks && Math.random() < launchChance) {
                                        double pLen = Math.max(0.3, Math.sqrt(perpSq));
                                        launchFlyingBlock(w.world, p, bs,
                                                w.dx + (px / pLen) * 0.65,
                                                Math.max(0.25, w.dy + (py / pLen) * 0.5 + 0.35),
                                                w.dz + (pz / pLen) * 0.65,
                                                w.serious ? 3.2 : (w.isStage4 ? 2.5 : 1.8));
                                        w.launchedBlocks++;
                                    } else {
                                        w.world.method_8652(p, airState, isShell ? 3 : 2);
                                    }
                                    if (by > colTopCarvedY) colTopCarvedY = by;
                                    if (by < touchedMinY) touchedMinY = by;
                                    if (by > touchedMaxY) touchedMaxY = by;
                                }
                            }
                            // Sweep any non-solid grass/flowers/snow directly above the carved cone ceiling
                            if (colTopCarvedY > Integer.MIN_VALUE) {
                                for (int up = 1; up <= 3; up++) {
                                    class_2338 above = new class_2338(bx, colTopCarvedY + up, bz);
                                    class_2680 bsAbove = w.world.method_8320(above);
                                    if (bsAbove.method_26215()) break;
                                    if (!bsAbove.method_51366() && bsAbove.method_26204() != GymBridge.DUMBBELL_BLOCK) {
                                        w.world.method_8652(above, airState, 3);
                                    } else {
                                        break;
                                    }
                                }
                            }
                        }
                    }

                    if (touchedMaxY >= touchedMinY) {
                        String refFx = "refresh_box|" + minX + "|" + touchedMinY + "|" + minZ + "|" + maxX + "|" + (touchedMaxY + 4) + "|" + maxZ;
                        for (class_3222 pl : w.world.method_18456()) {
                            sendS2CFx(pl, refFx);
                        }
                    }

                    // Shockwave clouds & explosions expanding along the 3D cone axis!
                    double midT = (w.currentDist + endDist) * 0.5;
                    double mx = w.ox + w.dx * midT;
                    double my = w.oy + w.dy * midT;
                    double mz = w.oz + w.dz * midT;
                    double midR = Math.min(maxConeR, 2.2 + midT * coneSlope);
                    w.world.method_14199(class_2398.field_11201, mx, my, mz, w.serious ? 3 : 1, midR * 0.25, midR * 0.25, midR * 0.25, 0.0);
                    w.world.method_14199(class_2398.field_11236, mx, my, mz, w.serious ? 18 : 10, midR * 0.45, midR * 0.45, midR * 0.45, 0.22);
                    if (w.isStage4) {
                        w.world.method_14199(class_2398.field_11242, mx, my, mz, w.serious ? 16 : 9, midR * 0.40, midR * 0.40, midR * 0.40, 0.26);
                    }
                    // Stop cleanly if a steep downward cone has passed below bedrock
                    if (c1y + rEnd < -63.0) {
                        w.currentDist = w.maxRange + 1.0;
                    }
                }

                // Obliterate / instantly vaporize mobs inside the expanding FAN cone!
                double midD = (w.currentDist + endDist) * 0.5;
                double fanSlopeMob = w.serious ? 0.50 : (w.isStage4 ? 0.38 : 0.26);
                double sliceRadius = Math.min(50.0, 3.5 + midD * fanSlopeMob);
                double mx = w.ox + w.dx * midD;
                double my = w.oy + w.dy * midD;
                double mz = w.oz + w.dz * midD;
                double halfSpan = (endDist - w.currentDist) * 0.5 + sliceRadius + 3.0;
                class_238 sliceBox = new class_238(mx - halfSpan, my - halfSpan, mz - halfSpan, mx + halfSpan, my + halfSpan, mz + halfSpan);
                List<class_1309> mobs = w.world.method_8390(class_1309.class, sliceBox, e -> e != null && e != w.shooter && e.method_5805());
                for (class_1309 mob : mobs) {
                    class_243 toMob = mob.method_19538().method_1031(0, mob.method_17682() * 0.5, 0)
                            .method_1020(new class_243(w.ox, w.oy, w.oz));
                    double proj = toMob.field_1352 * w.dx + toMob.field_1351 * w.dy + toMob.field_1350 * w.dz;
                    if (proj < w.currentDist - 2.0 || proj > endDist + 2.5) continue;
                    double px = toMob.field_1352 - w.dx * proj;
                    double py = toMob.field_1351 - w.dy * proj;
                    double pz = toMob.field_1350 - w.dz * proj;
                    double fanR = Math.min(50.0, 3.5 + proj * fanSlopeMob);
                    if (px * px + py * py + pz * pz <= fanR * fanR) {
                        if (w.isStage4) {
                            double bx = mob.method_23317();
                            double by = mob.method_23318() + mob.method_17682() * 0.5;
                            double bz = mob.method_23321();
                            if (w.bloodMist) {
                                spawnBloodMist(w.world, bx, by, bz);
                                String bmFx = String.format(Locale.ROOT, "blood_mist|%.2f|%.2f|%.2f|%.2f",
                                        bx, by, bz, Math.max(2.6f, mob.method_17682() * 1.65f));
                                for (class_3222 pl : w.world.method_18456()) {
                                    sendS2CFx(pl, bmFx);
                                }
                            }
                            if (mob instanceof class_1657) {
                                mob.method_5643(w.world.method_48963().method_48802(w.shooter), 99999.0f);
                            } else {
                                mob.method_31472();
                            }
                        } else {
                            mob.method_5643(w.world.method_48963().method_48802(w.shooter), 48.0f);
                            mob.method_18800(w.dx * 4.2, Math.max(0.85, w.dy * 2.4 + 0.70), w.dz * 4.2);
                            flyingMobs.add(new FlyingMob(mob, now + 1600L));
                        }
                    }
                }

                w.currentDist = endDist;
                if (w.currentDist >= w.maxRange) {
                    wit.remove();
                }
            }
        }

        // 2. Stage 3 Steam / Stage 4 Golden Aura particles around buffed players!
        if (cfg.enableAuraParticles && ++auraTicker >= 6) {
            auraTicker = 0;
            Object steamPt = class_7923.field_41180.method_10223(new class_2960("minecraft", "cloud"));
            Object goldPt  = class_7923.field_41180.method_10223(new class_2960("minecraft", "flame"));
            for (class_3222 player : server.method_3760().method_14571()) {
                GymPlayerState st = getOrCreateState(player.method_5667());
                int stage = st.getStage();
                if (stage >= 3) {
                    class_3218 sw = player.method_51469();
                    Object pt = (stage >= 4) ? goldPt : steamPt;
                    if (pt instanceof class_2394 pe) {
                        sw.method_14199(pe,
                                player.method_23317(), player.method_23318() + 1.0, player.method_23321(),
                                stage >= 4 ? 5 : 3, 0.35, 0.55, 0.35, 0.03);
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Server Action Receiver ("req_sync", "curl", "punch", "give_dumbbell", "set_level", "reset")
    // -------------------------------------------------------------------------

    @Override
    public void onServerReceiveAction(class_3222 player, String action, String payload) {
        if (player == null || action == null) return;
        UUID uid = player.method_5667();
        GymPlayerState st = getOrCreateState(uid);

        switch (action) {
            case "req_sync" -> {
                // Auto-give a Dumbbell if player has never lifted and doesn't have one!
                if (st.totalReps == 0 && !playerHasDumbbell(player)) {
                    giveDumbbell(player);
                }
                sendS2CSync(player, st);
            }
            case "curl" -> handleServerCurl(player, st, payload);
            case "punch" -> handleServerPunch(player, st, false);
            case "serious_punch" -> handleServerPunch(player, st, true);
            case "give_dumbbell" -> giveDumbbell(player);
            case "set_level" -> {
                try {
                    int lv = Math.max(0, Math.min(GymPlayerState.MAX_LEVEL, Integer.parseInt(payload.trim())));
                    st.strengthLevel = lv;
                    st.exp = 0.0;
                    saveServerProgress();
                    sendS2CSync(player, st);
                } catch (Throwable ignored) {}
            }
            case "reset" -> {
                st.reset();
                saveServerProgress();
                sendS2CSync(player, st);
                sendS2CFx(player, "reset");
            }
            default -> {}
        }
    }

    private void handleServerCurl(class_3222 player, GymPlayerState st, String grade) {
        GymConfig cfg = GymConfig.get();
        int prevStage = st.getStage();
        double baseExp = 26.0 * cfg.workoutPaceMultiplier;
        double gainedExp;

        if ("perfect".equals(grade)) {
            st.combo++;
            gainedExp = Math.round(baseExp * 3.0 * st.getComboMult());
        } else if ("good".equals(grade)) {
            gainedExp = Math.round(baseExp * 1.15);
        } else {
            st.combo = 0;
            gainedExp = Math.round(baseExp * 0.25);
        }

        st.totalReps++;
        int lvUp = st.addExp(gainedExp);
        int newStage = st.getStage();
        saveServerProgress();
        sendS2CSync(player, st);

        sendS2CFx(player, String.format(Locale.ROOT, "curl|%s|%.0f|%d|%d|%.2f|%.2f|%.2f",
                grade, gainedExp, st.combo, (newStage > prevStage ? newStage : (lvUp > 0 ? -1 : 0)),
                player.method_23317(), player.method_23318() + 1.9, player.method_23321()));
    }

    private void handleServerPunch(class_3222 player, GymPlayerState st, boolean serious) {
        long now = System.currentTimeMillis();
        long last = lastPunchMs.getOrDefault(player.method_5667(), 0L);
        if (!serious && now - last < 220L) return;
        lastPunchMs.put(player.method_5667(), now);

        int stage = st.getStage();
        if (stage <= 1 && !serious) return; // Stage 1 keeps normal vanilla punch

        GymConfig cfg = GymConfig.get();
        class_3218 world = player.method_51469();
        class_243 eye = player.method_33571();
        class_243 look = player.method_5720().method_1029();

        // Stage 2 (Lv.10..24 健身猛男): Heavy Iron Fist ONLY — NO giant shockwave cone yet!
        // Launches mobs 15+ blocks (smashing 3x3 wall craters) + carves a punchy 2-block dent right in front of fist!
        if (stage == 2) {
            class_238 box = player.method_5829().method_1014(4.5).method_1012(look.field_1352 * 3.2, look.field_1351 * 3.2, look.field_1350 * 3.2);
            List<class_1309> mobs = world.method_8390(class_1309.class, box, e -> e != null && e != player && e.method_5805());
            for (class_1309 mob : mobs) {
                mob.method_5643(world.method_48963().method_48802(player), serious ? 18.0f : 12.0f);
                mob.method_18800(look.field_1352 * (serious ? 2.8 : 2.1), Math.max(0.45, look.field_1351 * 1.4 + 0.45), look.field_1350 * (serious ? 2.8 : 2.1));
                flyingMobs.add(new FlyingMob(mob, now + 1300L));
            }
            if (cfg.enableShockwaveBreakBlocks && serious) {
                // Small punchy 4-block dent in front of fist (max 1.8 radius) — feels strong without destroying mountains!
                class_2680 air = class_2246.field_10124.method_9564();
                int launched = 0;
                for (double d = 1.5; d <= 4.5; d += 1.0) {
                    int bx = (int) Math.floor(eye.field_1352 + look.field_1352 * d);
                    int by = (int) Math.floor(eye.field_1351 + look.field_1351 * d);
                    int bz = (int) Math.floor(eye.field_1350 + look.field_1350 * d);
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = -1; dy <= 1; dy++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                if (dx * dx + dy * dy + dz * dz > 2) continue;
                                class_2338 p = new class_2338(bx + dx, by + dy, bz + dz);
                                if (p.method_10264() <= -63) continue;
                                class_2680 bs = world.method_8320(p);
                                if (!bs.method_26215() && bs.method_26204() != class_2246.field_9987
                                        && bs.method_26204() != GymBridge.DUMBBELL_BLOCK) {
                                    if (launched < 8 && Math.random() < 0.5) {
                                        launchFlyingBlock(world, p, bs, look.field_1352, look.field_1351 + 0.2, look.field_1350, 1.4);
                                        launched++;
                                    } else {
                                        world.method_8652(p, air, 3);
                                    }
                                }
                            }
                        }
                    }
                }
                world.method_14199(class_2398.field_11236, eye.field_1352 + look.field_1352 * 2.5, eye.field_1351 + look.field_1351 * 2.5, eye.field_1350 + look.field_1350 * 2.5, 10, 0.8, 0.8, 0.8, 0.12);
            }
            sendS2CFx(player, "punch_s2");
            return;
        }

        // Strict clear progression:
        // Stage 3 (Lv.25..44): 35..60 blocks | Stage 4 (Lv.45..59): 100..150 blocks | Max Lv.60 Serious Punch: 300+ blocks!
        boolean isStage4 = (stage >= 4);
        boolean isMax60 = (st.strengthLevel >= GymPlayerState.MAX_LEVEL);
        boolean fullSerious = serious && isMax60;
        double range;
        double radius;
        double stepPerTick;
        if (fullSerious) {
            range = 320.0 * Math.min(1.5, cfg.shockwavePowerMultiplier);
            radius = 7.5;
            stepPerTick = 14.0;
        } else if (isMax60) {
            range = 240.0 * Math.min(1.5, cfg.shockwavePowerMultiplier);
            radius = 5.5;
            stepPerTick = 14.0;
        } else if (isStage4) {
            double s4Prog = (st.strengthLevel - 45) / 14.0; // 0.0 at Lv.45 -> 1.0 at Lv.59
            range = (serious ? (115.0 + 45.0 * s4Prog) : (85.0 + 35.0 * s4Prog)) * Math.min(1.5, cfg.shockwavePowerMultiplier);
            radius = 4.2 + 1.2 * s4Prog;
            stepPerTick = 13.0;
        } else {
            double s3Prog = (st.strengthLevel - 25) / 19.0; // 0.0 at Lv.25 -> 1.0 at Lv.44
            range = (serious ? (40.0 + 25.0 * s3Prog) : (28.0 + 18.0 * s3Prog)) * Math.min(1.5, cfg.shockwavePowerMultiplier);
            radius = 2.4 + 1.2 * s3Prog;
            stepPerTick = 11.0;
        }

        activeWaves.add(new ActiveShockwaveWave(
                world, player,
                eye.field_1352, eye.field_1351, eye.field_1350,
                look.field_1352, look.field_1351, look.field_1350,
                range, radius, stepPerTick,
                isStage4, fullSerious,
                cfg.enableShockwaveBreakBlocks, cfg.enableBloodMist
        ));

        // Broadcast 3D Blazing Shockwave Canyon FX to all players in world!
        String fx = String.format(Locale.ROOT, "shockwave|%.2f|%.2f|%.2f|%.3f|%.3f|%.3f|%.2f|%.1f|%d",
                eye.field_1352 + look.field_1352 * 1.1,
                eye.field_1351 + look.field_1351 * 1.1,
                eye.field_1350 + look.field_1350 * 1.1,
                look.field_1352, look.field_1351, look.field_1350,
                (float) radius, range, fullSerious ? 2 : ((isStage4 || serious) ? 1 : 0));
        for (class_3222 pl : world.method_18456()) {
            sendS2CFx(pl, fx);
        }
    }

    private void launchFlyingBlock(class_3218 world, class_2338 pos, class_2680 state,
                                   double dirX, double dirY, double dirZ, double power) {
        try {
            class_1540 fb = class_1540.method_40005(world, pos, state);
            if (fb != null) {
                fb.field_7193 = false; // dropItem = false (clean debris, no item lag!)
                double spreadX = (Math.random() - 0.5) * 1.15;
                double spreadY = 0.40 + Math.random() * 0.75;
                double spreadZ = (Math.random() - 0.5) * 1.15;
                double speed = power * (0.70 + Math.random() * 0.55);
                fb.method_18800(
                        dirX * speed + spreadX,
                        Math.max(0.32, dirY * speed * 0.65 + spreadY),
                        dirZ * speed + spreadZ
                );
                flyingDebris.add(new FlyingDebris(fb, System.currentTimeMillis() + 1650L));
            }
        } catch (Throwable ignored) {
            world.method_8651(pos, false, null);
        }
    }

    private static void spawnBloodMist(class_3218 world, double x, double y, double z) {
        // ANIME ONE-PUNCH MAN massive crimson blood-mist explosion!
        class_2390 brightCrimson = new class_2390(new Vector3f(0.92f, 0.03f, 0.05f), 3.2f);
        class_2390 darkCrimson   = new class_2390(new Vector3f(0.45f, 0.01f, 0.02f), 2.8f);
        world.method_14199(brightCrimson, x, y, z, 110, 0.95, 1.05, 0.95, 0.18);
        world.method_14199(darkCrimson,   x, y, z, 60,  1.20, 1.10, 1.20, 0.14);
        world.method_14199(class_2398.field_11201, x, y, z, 2, 0.35, 0.35, 0.35, 0.0);
        Object spore = class_7923.field_41180.method_10223(new class_2960("minecraft", "crimson_spore"));
        if (spore instanceof class_2394 pe) {
            world.method_14199(pe, x, y, z, 65, 1.35, 1.25, 1.35, 0.12);
        }
    }

    // -------------------------------------------------------------------------
    // Client Packet Handlers
    // -------------------------------------------------------------------------

    @Override
    public void onClientReceiveSync(String jsonPayload) {
        try {
            GymPlayerState parsed = GymPlayerState.GSON.fromJson(jsonPayload, GymPlayerState.class);
            if (parsed != null) {
                clientState.strengthLevel = parsed.strengthLevel;
                clientState.exp = parsed.exp;
                clientState.combo = parsed.combo;
                clientState.totalReps = parsed.totalReps;
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void onClientReceiveFx(String fxPayload) {
        if (fxPayload == null || fxPayload.isEmpty()) return;
        class_310 mc = class_310.method_1551();
        if (mc == null) return;
        String[] p = fxPayload.split("\\|");
        if (p.length == 0) return;
        GymConfig cfg = GymConfig.get();

        switch (p[0]) {
            case "curl" -> {
                if (p.length < 8) return;
                String grade = p[1];
                double gained = Double.parseDouble(p[2]);
                int combo = Integer.parseInt(p[3]);
                int stageUp = Integer.parseInt(p[4]);
                double x = Double.parseDouble(p[5]);
                double y = Double.parseDouble(p[6]);
                double z = Double.parseDouble(p[7]);

                if ("perfect".equals(grade)) {
                    String txt = "★ PERFECT! +" + (long) gained + (combo > 1 ? (" (" + combo + "连击)") : "");
                    worldFx.spawnText(x, y, z, txt, 0xFFFFD84D, 0.036f);
                    lastResultBanner = txt;
                    lastResultColor = 0xFFFFE570;
                    lastResultUntilMs = System.currentTimeMillis() + 1200L;
                    if (cfg.enableSoundFx) {
                        mc.method_1483().method_4873(class_1109.method_4757(SND_ANVIL, Math.min(1.9f, 1.15f + combo * 0.06f), 0.25f));
                        mc.method_1483().method_4873(class_1109.method_4757(SND_XP, Math.min(2.0f, 1.10f + combo * 0.08f), 0.35f));
                    }
                } else if ("good".equals(grade)) {
                    String txt = "GOOD +" + (long) gained + " 力量";
                    worldFx.spawnText(x, y, z, txt, 0xFF74FFB2, 0.028f);
                    lastResultBanner = txt;
                    lastResultColor = 0xFF8CE99A;
                    lastResultUntilMs = System.currentTimeMillis() + 900L;
                    if (cfg.enableSoundFx) {
                        mc.method_1483().method_4873(class_1109.method_4757(SND_XP, 1.0f, 0.28f));
                    }
                } else {
                    lastResultBanner = "脱力了… +" + (long) gained;
                    lastResultColor = 0xFFFF8A8A;
                    lastResultUntilMs = System.currentTimeMillis() + 900L;
                    if (cfg.enableSoundFx) {
                        mc.method_1483().method_4873(class_1109.method_4757(SND_WEAK, 0.85f, 0.25f));
                    }
                }

                if (stageUp > 0) {
                    lastResultBanner = "★ 突破境界：" + clientState.getStageTitle() + "！ ★";
                    lastResultColor = 0xFFFFD84D;
                    lastResultUntilMs = System.currentTimeMillis() + 2600L;
                    if (cfg.enableSoundFx) {
                        mc.method_1483().method_4873(class_1109.method_4757(SND_LEVELUP, 1.25f, 0.65f));
                    }
                }
            }
            case "punch_s2" -> {
                if (cfg.enableSoundFx) {
                    mc.method_1483().method_4873(class_1109.method_4757(SND_WHOOSH, 0.72f, 0.50f));
                }
            }
            case "shockwave" -> {
                if (p.length < 10) return;
                double ox = Double.parseDouble(p[1]);
                double oy = Double.parseDouble(p[2]);
                double oz = Double.parseDouble(p[3]);
                double dx = Double.parseDouble(p[4]);
                double dy = Double.parseDouble(p[5]);
                double dz = Double.parseDouble(p[6]);
                float rad = Float.parseFloat(p[7]);
                double dist = Double.parseDouble(p[8]);
                int tier = Integer.parseInt(p[9]);
                boolean serious = (tier >= 2);
                boolean colossal = (tier >= 1);
                if (serious) {
                    worldFx.spawnSeriousPunch(ox, oy, oz, dx, dy, dz, rad, dist);
                } else {
                    worldFx.spawnShockwave(ox, oy, oz, dx, dy, dz, rad, dist, colossal);
                }
                punchFlashStartMs = System.currentTimeMillis();
                punchFlashDurMs = serious ? 520L : (colossal ? 300L : 190L);
                punchFlashColossal = colossal;
                if (mc.field_1724 != null) {
                    float kick = serious ? 9.5f : (colossal ? 4.8f : 2.6f);
                    mc.field_1724.method_36457(Math.max(-89f, mc.field_1724.method_36455() - kick));
                }
                if (cfg.enableSoundFx) {
                    mc.method_1483().method_4873(class_1109.method_4757(SND_EXPLODE, serious ? 0.42f : (colossal ? 0.55f : 1.05f), serious ? 0.95f : (colossal ? 0.72f : 0.48f)));
                    mc.method_1483().method_4873(class_1109.method_4757(SND_WHOOSH, serious ? 0.35f : (colossal ? 0.45f : 0.75f), 0.65f));
                    if (colossal) {
                        mc.method_1483().method_4873(class_1109.method_4757(SND_THUNDER, serious ? 0.85f : 1.35f, serious ? 0.85f : 0.55f));
                    }
                }
            }
            case "blood_mist" -> {
                if (p.length < 5) return;
                double bx = Double.parseDouble(p[1]);
                double by = Double.parseDouble(p[2]);
                double bz = Double.parseDouble(p[3]);
                float br  = Float.parseFloat(p[4]);
                worldFx.spawnBloodMistFx(bx, by, bz, br);
                if (cfg.enableSoundFx) {
                    mc.method_1483().method_4873(class_1109.method_4757(SND_EXPLODE, 1.45f, 0.38f));
                }
            }
            case "refresh_box" -> {
                if (p.length < 7 || mc.field_1769 == null) return;
                int x0 = Integer.parseInt(p[1]);
                int y0 = Integer.parseInt(p[2]);
                int z0 = Integer.parseInt(p[3]);
                int x1 = Integer.parseInt(p[4]);
                int y1 = Integer.parseInt(p[5]);
                int z1 = Integer.parseInt(p[6]);
                mc.field_1769.method_18146(x0 - 2, y0 - 4, z0 - 2, x1 + 2, y1 + 8, z1 + 2);
            }
            case "reset" -> {
                workoutMode = false;
                worldFx.clearAll();
            }
            default -> {}
        }
    }

    @Override
    public class_437 createConfigScreen(class_437 parent) {
        return new GymConfigScreen(parent, this);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static boolean playerHasDumbbell(class_3222 player) {
        if (GymBridge.DUMBBELL_ITEM == null) return false;
        int n = player.method_31548().method_5439();
        for (int i = 0; i < n; i++) {
            if (player.method_31548().method_5438(i).method_7909() == GymBridge.DUMBBELL_ITEM) return true;
        }
        return false;
    }

    private static void giveDumbbell(class_3222 player) {
        if (GymBridge.DUMBBELL_ITEM == null) return;
        class_1799 stack = new class_1799(GymBridge.DUMBBELL_ITEM, 1);
        if (!player.method_31548().method_7394(stack)) {
            player.method_7328(stack, false);
        }
    }

    public static void sendC2SAction(String action, String payload) {
        try {
            if (ClientPlayNetworking.canSend(GymBridge.C2S_ACTION)) {
                class_2540 buf = PacketByteBufs.create();
                buf.method_10814(action);
                buf.method_10814(payload != null ? payload : "");
                ClientPlayNetworking.send(GymBridge.C2S_ACTION, buf);
            }
        } catch (Throwable ignored) {}
    }

    private static void sendS2CSync(class_3222 player, GymPlayerState st) {
        try {
            class_2540 buf = PacketByteBufs.create();
            buf.method_10814(GymPlayerState.GSON.toJson(st));
            ServerPlayNetworking.send(player, GymBridge.S2C_SYNC, buf);
        } catch (Throwable ignored) {}
    }

    private static void sendS2CFx(class_3222 player, String fx) {
        try {
            class_2540 buf = PacketByteBufs.create();
            buf.method_10814(fx);
            ServerPlayNetworking.send(player, GymBridge.S2C_FX, buf);
        } catch (Throwable ignored) {}
    }

    private GymPlayerState getOrCreateState(UUID uid) {
        return serverStates.computeIfAbsent(uid, k -> new GymPlayerState());
    }

    private synchronized void loadServerProgress() {
        try {
            Path f = GymConfig.getProgressFile();
            if (!Files.isRegularFile(f)) return;
            String raw = Files.readString(f, StandardCharsets.UTF_8);
            Type mapType = new TypeToken<Map<String, GymPlayerState>>() {}.getType();
            Map<String, GymPlayerState> loaded = GymPlayerState.GSON.fromJson(raw, mapType);
            if (loaded != null) {
                for (Map.Entry<String, GymPlayerState> e : loaded.entrySet()) {
                    try {
                        UUID uid = UUID.fromString(e.getKey());
                        if (e.getValue() != null) serverStates.put(uid, e.getValue());
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {}
    }

    private synchronized void saveServerProgress() {
        try {
            Files.createDirectories(GymConfig.getConfigDir());
            Map<String, GymPlayerState> out = new HashMap<>();
            for (Map.Entry<UUID, GymPlayerState> e : serverStates.entrySet()) {
                out.put(e.getKey().toString(), e.getValue());
            }
            Files.writeString(GymConfig.getProgressFile(), GymPlayerState.GSON.toJson(out), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }
}
