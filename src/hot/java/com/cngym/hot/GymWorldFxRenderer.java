package com.cngym.hot;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_1921;
import net.minecraft.class_243;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Renders 3D expanding white Punch Shockwave Rings (Stage 3 & 4)
 * and crisp zero-Z-fighting 3D floating Strength / PERFECT text!
 */
public final class GymWorldFxRenderer {
    private static final class_2960 WHITE_TEX = new class_2960("minecraft", "textures/misc/white.png");

    private static final class ShockwaveRing {
        final double ox, oy, oz;
        final double dx, dy, dz;
        final float maxRadius;
        final double travelDist;
        final boolean colossal;
        final long startMs;
        final long durationMs;

        ShockwaveRing(double ox, double oy, double oz, double dx, double dy, double dz,
                      float maxRadius, double travelDist, boolean colossal, long durationMs) {
            this.ox = ox; this.oy = oy; this.oz = oz;
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.maxRadius = maxRadius;
            this.travelDist = travelDist;
            this.colossal = colossal;
            this.startMs = System.currentTimeMillis();
            this.durationMs = durationMs;
        }
    }

    private static final class FloatingText {
        final double x, y, z;
        final String text;
        final int color;
        final float scale;
        final long startMs;
        final long durationMs;

        FloatingText(double x, double y, double z, String text, int color, float scale, long durMs) {
            this.x = x; this.y = y; this.z = z;
            this.text = text;
            this.color = color;
            this.scale = scale;
            this.startMs = System.currentTimeMillis();
            this.durationMs = durMs;
        }
    }

    private static final class ShockwaveBeam {
        final double ox, oy, oz;
        final double dx, dy, dz;
        final float maxRadius;
        final double length;
        final boolean colossal;
        final long startMs;
        final long durationMs;

        ShockwaveBeam(double ox, double oy, double oz, double dx, double dy, double dz,
                      float maxRadius, double length, boolean colossal, long durationMs) {
            this.ox = ox; this.oy = oy; this.oz = oz;
            this.dx = dx; this.dy = dy; this.dz = dz;
            this.maxRadius = maxRadius;
            this.length = length;
            this.colossal = colossal;
            this.startMs = System.currentTimeMillis();
            this.durationMs = durationMs;
        }
    }

    private static final class BloodMistCloud {
        final double x, y, z;
        final float maxRadius;
        final long startMs;
        final long durationMs;
        final float[] dirX, dirY, dirZ, speed, size;

        BloodMistCloud(double x, double y, double z, float maxRadius) {
            this.x = x; this.y = y; this.z = z;
            this.maxRadius = maxRadius;
            this.startMs = System.currentTimeMillis();
            this.durationMs = 950L;
            int n = 22;
            this.dirX = new float[n];
            this.dirY = new float[n];
            this.dirZ = new float[n];
            this.speed = new float[n];
            this.size = new float[n];
            for (int i = 0; i < n; i++) {
                double theta = Math.random() * Math.PI * 2.0;
                double phi = Math.acos(2.0 * Math.random() - 1.0);
                dirX[i] = (float) (Math.sin(phi) * Math.cos(theta));
                dirY[i] = (float) (Math.cos(phi) * 0.85 + 0.20);
                dirZ[i] = (float) (Math.sin(phi) * Math.sin(theta));
                speed[i] = 0.35f + (float) Math.random() * maxRadius;
                size[i] = 0.28f + (float) Math.random() * 0.42f;
            }
        }
    }

    /**
     * Realistic Volumetric 3D Minecraft-Style Sky Cloud Parting + Ground Shockwave!
     * Generates 90 layered 3D shaded cumulus cloud blocks (sunlit white tops, soft sides, cool blue-grey undersides)
     * that physically billow, curl upward, and sweep violently outward to the LEFT & RIGHT!
     */
    private static final class SkyCloudPartFx {
        final double ox, oy, oz;
        final double dx, dz;
        final double length;
        final long startMs;
        final long durationMs;
        final float[] distF, sideSign, baseSide, baseY, sx, sy, sz, pushSpeed, liftSpeed;

        SkyCloudPartFx(double ox, double oy, double oz, double dx, double dz, double length) {
            this.ox = ox; this.oy = oy; this.oz = oz;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.001) { this.dx = 0; this.dz = 1; }
            else { this.dx = dx / len; this.dz = dz / len; }
            this.length = length;
            this.startMs = System.currentTimeMillis();
            this.durationMs = 3400L;

            int n = 90;
            this.distF = new float[n];
            this.sideSign = new float[n];
            this.baseSide = new float[n];
            this.baseY = new float[n];
            this.sx = new float[n];
            this.sy = new float[n];
            this.sz = new float[n];
            this.pushSpeed = new float[n];
            this.liftSpeed = new float[n];
            for (int i = 0; i < n; i++) {
                float t = (i / (float) n);
                distF[i] = 12f + t * (float) (length * 0.92) + (float) ((Math.random() - 0.5) * 14.0);
                sideSign[i] = (i % 2 == 0) ? 1f : -1f;
                // Natural scattered starting offsets across the sky corridor
                baseSide[i] = 2f + (float) (Math.random() * 22.0);
                baseY[i] = 36f + (float) (Math.random() * 18.0);
                // Fluffy Minecraft cumulus block proportions (wide & layered!)
                sx[i] = 7.5f + (float) (Math.random() * 11.0);
                sy[i] = 3.2f + (float) (Math.random() * 4.8);
                sz[i] = 8.5f + (float) (Math.random() * 13.0);
                // Wide 52° fan-shaped outward push matching the colossal canyon!
                pushSpeed[i] = 32f + distF[i] * 0.52f + (float) (Math.random() * 20.0);
                liftSpeed[i] = 4f + (float) (Math.random() * 12.0);
            }
        }
    }

    private final List<ShockwaveRing> rings = new CopyOnWriteArrayList<>();
    private final List<ShockwaveBeam> beams = new CopyOnWriteArrayList<>();
    private final List<SkyCloudPartFx> skySplits = new CopyOnWriteArrayList<>();
    private final List<BloodMistCloud> bloodClouds = new CopyOnWriteArrayList<>();
    private final List<FloatingText> texts = new CopyOnWriteArrayList<>();

    public void spawnBloodMistFx(double x, double y, double z, float radius) {
        if (bloodClouds.size() >= 32) bloodClouds.remove(0);
        bloodClouds.add(new BloodMistCloud(x, y, z, radius));
    }

    public void spawnSeriousPunch(double ox, double oy, double oz, double dx, double dy, double dz,
                                  float maxRadius, double travelDist) {
        // 1. Massive 52° FAN-SHAPED expanding orbital shockwave cone tearing 300+ blocks into the horizon!
        beams.add(new ShockwaveBeam(ox, oy, oz, dx, dy, dz,
                Math.max(85f, maxRadius * 4.2f), travelDist, true, 1550L));
        beams.add(new ShockwaveBeam(ox, oy, oz, dx, dy, dz,
                Math.max(42f, maxRadius * 2.2f), travelDist, true, 1200L));

        // 2. Iconic One-Punch Man SKY CLOUD PARTING (clouds tear apart left & right across 280 blocks!)
        skySplits.add(new SkyCloudPartFx(ox, oy, oz, dx, dz, Math.min(320.0, Math.max(220.0, travelDist))));

        // 3. 16 COLOSSAL fan-expanding sonic boom rings widening dramatically from fist -> horizon!
        for (int i = 0; i < 16; i++) {
            double off = i * 4.2;
            float fanRadius = 3.5f + i * 3.8f; // True wide fan progression!
            long dur = 780L + i * 65L;
            rings.add(new ShockwaveRing(
                    ox + dx * off, oy + dy * off, oz + dz * off,
                    dx, dy, dz,
                    fanRadius,
                    travelDist * (0.55 + i * 0.03),
                    true, dur
            ));
        }
    }

    public void spawnShockwave(double ox, double oy, double oz, double dx, double dy, double dz,
                               float maxRadius, double travelDist, boolean colossal) {
        // Core blazing shockwave cone beam tearing forward!
        beams.add(new ShockwaveBeam(ox, oy, oz, dx, dy, dz,
                maxRadius * (colossal ? 1.35f : 0.95f),
                travelDist * 1.05, colossal, colossal ? 480L : 340L));

        if (colossal) {
            // Stage 4 ONE-PUNCH MAN: 7 massive staggered golden-white sonic boom rings!
            for (int i = 0; i < 7; i++) {
                double off = i * 1.45;
                float rScale = 0.85f + i * 0.24f;
                long dur = 420L + i * 55L;
                rings.add(new ShockwaveRing(
                        ox + dx * off, oy + dy * off, oz + dz * off,
                        dx, dy, dz,
                        maxRadius * rScale * 1.35f,
                        travelDist * (0.72 + i * 0.06),
                        true, dur
                ));
            }
        } else {
            // Stage 3 AIR-CANNON MASTER: 4 crisp high-speed white-cyan sonic rings!
            for (int i = 0; i < 4; i++) {
                double off = i * 1.1;
                float rScale = 0.90f + i * 0.22f;
                long dur = 320L + i * 45L;
                rings.add(new ShockwaveRing(
                        ox + dx * off, oy + dy * off, oz + dz * off,
                        dx, dy, dz,
                        maxRadius * rScale * 1.25f,
                        travelDist * (0.80 + i * 0.06),
                        false, dur
                ));
            }
        }
    }

    public void spawnText(double x, double y, double z, String text, int color, float scale) {
        if (texts.size() >= 64) texts.remove(0);
        texts.add(new FloatingText(x, y, z, text, color, scale, 950L));
    }

    public void clearAll() {
        rings.clear();
        beams.clear();
        skySplits.clear();
        bloodClouds.clear();
        texts.clear();
    }

    /**
     * Orbital-Cannon / Anime Serious Punch 3D Charging Aura Renderer!
     * Renders 3 spinning angled golden-crimson energy rings around the coiled fist,
     * 12 converging 3D lightning/energy streams pulling inward, a blazing core orb,
     * and a rotating shockwave dust ring under the player's feet!
     */
    public void renderChargeAura(WorldRenderContext ctx, double fistX, double fistY, double fistZ,
                                 double footX, double footY, double footZ, float charge, boolean ready) {
        if (charge <= 0.03f) return;
        class_4587 matrices = ctx.matrixStack();
        class_4597 consumers = ctx.consumers();
        if (matrices == null || consumers == null) return;

        class_243 cam = ctx.camera().method_19326();
        class_4588 vc = consumers.getBuffer(class_1921.method_23580(WHITE_TEX));
        long now = System.currentTimeMillis();
        float time = (now % 100000L) / 1000.0f;

        int cr = ready ? 255 : 255;
        int cg = ready ? 90  : 215;
        int cb = ready ? 40  : 75;
        int aRing = Math.max(40, Math.min(235, Math.round(70f + 165f * charge)));

        // 1. Blazing pulsing energy core orb right on the coiled fist!
        Quaternionf camRot = ctx.camera().method_23767();
        float pulse = 1.0f + 0.18f * (float) Math.sin(time * (14f + 16f * charge));
        float coreR = (0.14f + 0.34f * charge) * pulse;
        matrices.method_22903();
        matrices.method_22904(fistX - cam.field_1352, fistY - cam.field_1351, fistZ - cam.field_1350);
        matrices.method_22907(camRot);
        Matrix4f coreMat = matrices.method_23760().method_23761();
        ringQuad(vc, coreMat, -coreR * 1.6f, -coreR * 1.6f, 0f, coreR * 1.6f, -coreR * 1.6f, 0f,
                coreR * 1.6f, coreR * 1.6f, 0f, -coreR * 1.6f, coreR * 1.6f, 0f, cr, cg, cb, Math.round(145f * charge), 0f, 0f, 1f);
        ringQuad(vc, coreMat, -coreR, -coreR, 0.01f, coreR, -coreR, 0.01f,
                coreR, coreR, 0.01f, -coreR, coreR, 0.01f, 255, 252, 235, Math.round(235f * charge), 0f, 0f, 1f);
        matrices.method_22909();

        // 2. Three spinning angled 3D Orbital-Cannon Magic/Energy Charge Rings around the fist!
        for (int ringIdx = 0; ringIdx < 3; ringIdx++) {
            float radius = (0.55f + ringIdx * 0.42f) * (1.25f - 0.35f * charge);
            float thick = 0.055f + 0.045f * charge;
            float speed = (ringIdx % 2 == 0 ? 1f : -1f) * (120f + ringIdx * 75f + charge * 260f);

            matrices.method_22903();
            matrices.method_22904(fistX - cam.field_1352, fistY - cam.field_1351, fistZ - cam.field_1350);
            matrices.method_22907(new Quaternionf().rotationXYZ(
                    (float) Math.toRadians(ringIdx * 55f + time * speed * 0.4f),
                    (float) Math.toRadians(time * speed),
                    (float) Math.toRadians(ringIdx * 35f)
            ));
            Matrix4f rm = matrices.method_23760().method_23761();
            int segs = 20;
            for (int i = 0; i < segs; i++) {
                double a0 = (2.0 * Math.PI * i) / segs;
                double a1 = (2.0 * Math.PI * (i + 1)) / segs;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float ir = radius - thick;
                ringQuad(vc, rm, c0 * ir, s0 * ir, 0f, c0 * radius, s0 * radius, 0f,
                        c1 * radius, s1 * radius, 0f, c1 * ir, s1 * ir, 0f,
                        (ringIdx == 0 ? 255 : cr), (ringIdx == 0 ? 245 : cg), (ringIdx == 0 ? 180 : cb), aRing, 0f, 0f, 1f);
                ringQuad(vc, rm, c1 * ir, s1 * ir, 0f, c1 * radius, s1 * radius, 0f,
                        c0 * radius, s0 * radius, 0f, c0 * ir, s0 * ir, 0f,
                        (ringIdx == 0 ? 255 : cr), (ringIdx == 0 ? 245 : cg), (ringIdx == 0 ? 180 : cb), aRing, 0f, 0f, -1f);
            }
            matrices.method_22909();
        }

        // 3. Twelve converging 3D energy rays streaming inward into the fist!
        matrices.method_22903();
        matrices.method_22904(fistX - cam.field_1352, fistY - cam.field_1351, fistZ - cam.field_1350);
        Matrix4f fm = matrices.method_23760().method_23761();
        for (int i = 0; i < 12; i++) {
            float cycle = (time * (2.6f + charge * 2.2f) + i * 0.27f) % 1.0f;
            float distOut = (1.0f - cycle) * (2.8f + 2.4f * charge) + 0.15f;
            float distIn = Math.max(0.08f, distOut - (0.75f + 0.85f * charge));
            double az = i * 2.39996 + time * 1.4;
            double el = Math.sin(i * 1.7 + time * 0.8) * 0.85;
            float dx = (float) (Math.cos(el) * Math.cos(az));
            float dy = (float) Math.sin(el);
            float dz = (float) (Math.cos(el) * Math.sin(az));
            // Perpendicular ribbon width
            float w = 0.045f + 0.04f * charge;
            float px = -dz * w, pz = dx * w;
            int rayA = Math.round(215f * charge * (1.0f - Math.abs(cycle - 0.5f) * 1.6f));
            if (rayA > 12) {
                ringQuad(vc, fm,
                        dx * distIn - px, dy * distIn, dz * distIn - pz,
                        dx * distOut - px, dy * distOut, dz * distOut - pz,
                        dx * distOut + px, dy * distOut, dz * distOut + pz,
                        dx * distIn + px, dy * distIn, dz * distIn + pz,
                        255, ready ? 160 : 240, ready ? 90 : 185, rayA, 0f, 1f, 0f);
            }
        }
        matrices.method_22909();

        // 4. Spinning Ground Shockwave Halo beneath the player's feet!
        float gRad = 1.15f + 1.65f * charge;
        float gThick = 0.16f + 0.18f * charge;
        matrices.method_22903();
        matrices.method_22904(footX - cam.field_1352, footY + 0.08 - cam.field_1351, footZ - cam.field_1350);
        Matrix4f gm = matrices.method_23760().method_23761();
        int gSegs = 24;
        for (int i = 0; i < gSegs; i++) {
            double a0 = (2.0 * Math.PI * i) / gSegs + time * 2.5;
            double a1 = (2.0 * Math.PI * (i + 1)) / gSegs + time * 2.5;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float ir = gRad - gThick;
            ringQuad(vc, gm, c0 * ir, 0f, s0 * ir, c0 * gRad, 0f, s0 * gRad,
                    c1 * gRad, 0f, s1 * gRad, c1 * ir, 0f, s1 * ir, cr, cg, cb, Math.round(165f * charge), 0f, 1f, 0f);
            ringQuad(vc, gm, c1 * ir, 0f, s1 * ir, c1 * gRad, 0f, s1 * gRad,
                    c0 * gRad, 0f, s0 * gRad, c0 * ir, 0f, s0 * ir, cr, cg, cb, Math.round(165f * charge), 0f, -1f, 0f);
        }
        matrices.method_22909();
    }

    public void render(WorldRenderContext ctx) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1687 == null || mc.field_1772 == null) return;
        class_4587 matrices = ctx.matrixStack();
        class_4597 consumers = ctx.consumers();
        if (matrices == null || consumers == null) return;

        class_243 cam = ctx.camera().method_19326();
        long now = System.currentTimeMillis();

        // 1A. Render 3D Translucent Blazing Shockwave Air-Cannon Cone Beams
        if (!beams.isEmpty()) {
            class_4588 vc = consumers.getBuffer(class_1921.method_23580(WHITE_TEX));
            for (ShockwaveBeam b : beams) {
                long age = now - b.startMs;
                if (age >= b.durationMs) {
                    beams.remove(b);
                    continue;
                }
                float p = age / (float) b.durationMs;
                float ease = 1f - (1f - p) * (1f - p);
                float fade = 1f - p;
                int alphaOuter = Math.max(8, Math.round((b.colossal ? 155f : 125f) * fade));
                int alphaCore  = Math.max(12, Math.round((b.colossal ? 215f : 180f) * fade));

                Vector3f dir = new Vector3f((float) b.dx, (float) b.dy, (float) b.dz).normalize();
                Vector3f ref = (Math.abs(dir.y) > 0.9f) ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
                Vector3f u = new Vector3f(dir).cross(ref).normalize();
                Vector3f v = new Vector3f(dir).cross(u).normalize();

                double len = b.length * Math.min(1.0, ease * 1.35);
                float rStart = (b.colossal ? 0.55f : 0.35f) * (1f - 0.3f * p);
                float rEnd   = b.maxRadius * (0.65f + 0.45f * ease);

                matrices.method_22903();
                matrices.method_22904(b.ox - cam.field_1352, b.oy - cam.field_1351, b.oz - cam.field_1350);
                Matrix4f mat = matrices.method_23760().method_23761();

                int segs = 18;
                // Outer golden/cyan wind cone + Inner pure-white core beam
                for (int layer = 0; layer < 2; layer++) {
                    float scale = (layer == 0) ? 1.0f : 0.48f;
                    int cr = (layer == 1) ? 255 : (b.colossal ? 255 : 205);
                    int cg = (layer == 1) ? 255 : (b.colossal ? 215 : 242);
                    int cb = (layer == 1) ? 255 : (b.colossal ? 95  : 255);
                    int a  = (layer == 1) ? alphaCore : alphaOuter;

                    float rs = rStart * scale;
                    float re = rEnd * scale;
                    float ex = (float) (b.dx * len);
                    float ey = (float) (b.dy * len);
                    float ez = (float) (b.dz * len);

                    for (int i = 0; i < segs; i++) {
                        double a0 = (2.0 * Math.PI * i) / segs;
                        double a1 = (2.0 * Math.PI * (i + 1)) / segs;
                        float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                        float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                        float nx0 = u.x * c0 + v.x * s0;
                        float ny0 = u.y * c0 + v.y * s0;
                        float nz0 = u.z * c0 + v.z * s0;
                        float nx1 = u.x * c1 + v.x * s1;
                        float ny1 = u.y * c1 + v.y * s1;
                        float nz1 = u.z * c1 + v.z * s1;

                        ringQuad(vc, mat,
                                nx0 * rs, ny0 * rs, nz0 * rs,
                                ex + nx0 * re, ey + ny0 * re, ez + nz0 * re,
                                ex + nx1 * re, ey + ny1 * re, ez + nz1 * re,
                                nx1 * rs, ny1 * rs, nz1 * rs,
                                cr, cg, cb, a, nx0, ny0, nz0);
                        ringQuad(vc, mat,
                                nx1 * rs, ny1 * rs, nz1 * rs,
                                ex + nx1 * re, ey + ny1 * re, ez + nz1 * re,
                                ex + nx0 * re, ey + ny0 * re, ez + nz0 * re,
                                nx0 * rs, ny0 * rs, nz0 * rs,
                                cr, cg, cb, a, -nx0, -ny0, -nz0);
                    }
                }
                matrices.method_22909();
            }
        }

        // 1A-2. Render ICONIC ONE-PUNCH MAN SKY-SPLITTING CLOUD PARTING + GROUND BLAST RING!
        if (!skySplits.isEmpty()) {
            class_4588 vc = consumers.getBuffer(class_1921.method_23580(WHITE_TEX));
            for (SkyCloudPartFx sc : skySplits) {
                long age = now - sc.startMs;
                if (age >= sc.durationMs) {
                    skySplits.remove(sc);
                    continue;
                }
                float p = age / (float) sc.durationMs;
                float openEase = 1f - (1f - p) * (1f - p) * (1f - p); // Explosive instant cloud tear!
                float fade = (p < 0.45f) ? 1f : Math.max(0f, 1f - (p - 0.45f) / 0.55f);

                // Horizontal right perpendicular vector (-dz, 0, dx)
                float rx = (float) -sc.dz;
                float rz = (float) sc.dx;
                float fx = (float) sc.dx;
                float fz = (float) sc.dz;

                matrices.method_22903();
                matrices.method_22904(sc.ox - cam.field_1352, sc.oy - cam.field_1351, sc.oz - cam.field_1350);
                Matrix4f mat = matrices.method_23760().method_23761();

                // A. 90 Volumetric 3D Shaded Minecraft Cumulus Cloud Blocks billowing & parting LEFT/RIGHT!
                for (int i = 0; i < sc.distF.length; i++) {
                    // Progressive wave arrival: nearer clouds tear apart first, far horizon clouds follow in 0.4s!
                    float delay = (sc.distF[i] / (float) Math.max(60.0, sc.length)) * 0.28f;
                    float lp = Math.max(0f, Math.min(1f, (p - delay) / Math.max(0.15f, 1f - delay)));
                    float cEase = 1f - (1f - lp) * (1f - lp) * (1f - lp);
                    float cFade = (p < 0.10f) ? (p / 0.10f) : ((p < 0.55f) ? 1f : Math.max(0f, 1f - (p - 0.55f) / 0.45f));

                    float sideOff = sc.sideSign[i] * (sc.baseSide[i] + sc.pushSpeed[i] * cEase);
                    float cx = fx * sc.distF[i] + rx * sideOff;
                    float cy = sc.baseY[i] + sc.liftSpeed[i] * cEase;
                    float cz = fz * sc.distF[i] + rz * sideOff;

                    float hx = sc.sx[i] * (0.85f + 0.35f * cEase);
                    float hy = sc.sy[i] * (0.90f + 0.45f * cEase);
                    float hz = sc.sz[i] * (0.85f + 0.35f * cEase);
                    int alpha = Math.max(8, Math.round(175f * cFade));

                    emitCloudBox(vc, mat, cx, cy, cz, hx, hy, hz, alpha);
                }

                // B. Massive 130-block Ground-Level White Radial Pressure Wave rushing across the earth!
                if (p < 0.65f) {
                    float gp = p / 0.65f;
                    float gEase = 1f - (1f - gp) * (1f - gp);
                    float outerR = 4f + 125f * gEase;
                    float innerR = Math.max(0.5f, outerR - (6f + 10f * (1f - gp)));
                    int ga = Math.max(10, Math.round(215f * (1f - gp)));
                    int gSegs = 32;
                    for (int i = 0; i < gSegs; i++) {
                        double a0 = (2.0 * Math.PI * i) / gSegs;
                        double a1 = (2.0 * Math.PI * (i + 1)) / gSegs;
                        float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                        float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                        ringQuad(vc, mat, c0 * innerR, 1.2f, s0 * innerR, c0 * outerR, 0.35f, s0 * outerR,
                                c1 * outerR, 0.35f, s1 * outerR, c1 * innerR, 1.2f, s1 * innerR,
                                255, 250, 235, ga, 0f, 1f, 0f);
                        ringQuad(vc, mat, c1 * innerR, 1.2f, s1 * innerR, c1 * outerR, 0.35f, s1 * outerR,
                                c0 * outerR, 0.35f, s0 * outerR, c0 * innerR, 1.2f, s0 * innerR,
                                255, 250, 235, ga, 0f, -1f, 0f);
                    }
                }
                matrices.method_22909();
            }
        }

        // 1B. Render 3D White/Gold Punch Shockwave Sonic Rings
        if (!rings.isEmpty()) {
            class_4588 vc = consumers.getBuffer(class_1921.method_23580(WHITE_TEX));
            for (ShockwaveRing r : rings) {
                long age = now - r.startMs;
                if (age >= r.durationMs) {
                    rings.remove(r);
                    continue;
                }
                float p = age / (float) r.durationMs;
                float ease = 1f - (1f - p) * (1f - p);
                double cx = r.ox + r.dx * (r.travelDist * ease) - cam.field_1352;
                double cy = r.oy + r.dy * (r.travelDist * ease) - cam.field_1351;
                double cz = r.oz + r.dz * (r.travelDist * ease) - cam.field_1350;

                float outerR = 0.65f + r.maxRadius * ease;
                float thickness = (r.colossal ? 0.72f : 0.44f) * (1f - 0.48f * p);
                float innerR = Math.max(0.05f, outerR - thickness);
                int alpha = Math.max(12, Math.round(245f * (1f - p)));

                // Build orthonormal basis perpendicular to punch direction (dx, dy, dz)
                Vector3f dir = new Vector3f((float) r.dx, (float) r.dy, (float) r.dz).normalize();
                Vector3f ref = (Math.abs(dir.y) > 0.9f) ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
                Vector3f u = new Vector3f(dir).cross(ref).normalize();
                Vector3f v = new Vector3f(dir).cross(u).normalize();

                matrices.method_22903();
                matrices.method_22904(cx, cy, cz);
                Matrix4f mat = matrices.method_23760().method_23761();

                int segs = 24;
                int cr = r.colossal ? 255 : 240;
                int cg = r.colossal ? 245 : 248;
                int cb = r.colossal ? 220 : 255;

                for (int i = 0; i < segs; i++) {
                    double a0 = (2.0 * Math.PI * i) / segs;
                    double a1 = (2.0 * Math.PI * (i + 1)) / segs;
                    float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                    float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                    float ix0 = (u.x * c0 + v.x * s0) * innerR;
                    float iy0 = (u.y * c0 + v.y * s0) * innerR;
                    float iz0 = (u.z * c0 + v.z * s0) * innerR;
                    float ox0 = (u.x * c0 + v.x * s0) * outerR;
                    float oy0 = (u.y * c0 + v.y * s0) * outerR;
                    float oz0 = (u.z * c0 + v.z * s0) * outerR;

                    float ix1 = (u.x * c1 + v.x * s1) * innerR;
                    float iy1 = (u.y * c1 + v.y * s1) * innerR;
                    float iz1 = (u.z * c1 + v.z * s1) * innerR;
                    float ox1 = (u.x * c1 + v.x * s1) * outerR;
                    float oy1 = (u.y * c1 + v.y * s1) * outerR;
                    float oz1 = (u.z * c1 + v.z * s1) * outerR;

                    ringQuad(vc, mat, ix0, iy0, iz0, ox0, oy0, oz0, ox1, oy1, oz1, ix1, iy1, iz1, cr, cg, cb, alpha, dir.x, dir.y, dir.z);
                    ringQuad(vc, mat, ix1, iy1, iz1, ox1, oy1, oz1, ox0, oy0, oz0, ix0, iy0, iz0, cr, cg, cb, alpha, -dir.x, -dir.y, -dir.z);
                }
                matrices.method_22909();
            }
        }

        // 1C. Render 3D Instant-Vaporization Crimson Blood-Mist Explosion Clouds!
        if (!bloodClouds.isEmpty()) {
            class_4588 vc = consumers.getBuffer(class_1921.method_23580(WHITE_TEX));
            Quaternionf camRot = ctx.camera().method_23767();
            for (BloodMistCloud bc : bloodClouds) {
                long age = now - bc.startMs;
                if (age >= bc.durationMs) {
                    bloodClouds.remove(bc);
                    continue;
                }
                float p = age / (float) bc.durationMs;
                float expand = 1f - (1f - p) * (1f - p) * (1f - p); // Explosive instant pop-out!
                float fade = (p < 0.25f) ? 1f : Math.max(0f, 1f - (p - 0.25f) / 0.75f);

                // Central dense crimson flash sphere puff
                float coreR = (0.45f + bc.maxRadius * 0.65f * expand);
                int coreA = Math.max(8, Math.round(210f * fade));
                matrices.method_22903();
                matrices.method_22904(bc.x - cam.field_1352, bc.y - cam.field_1351, bc.z - cam.field_1350);
                matrices.method_22907(camRot);
                Matrix4f coreMat = matrices.method_23760().method_23761();
                ringQuad(vc, coreMat, -coreR, -coreR, 0f, coreR, -coreR, 0f, coreR, coreR, 0f, -coreR, coreR, 0f,
                        195, 10, 18, coreA, 0f, 0f, 1f);
                matrices.method_22909();

                // 22 radial expanding blood-mist puffs & splatter droplets!
                for (int i = 0; i < bc.dirX.length; i++) {
                    double px = bc.x + bc.dirX[i] * bc.speed[i] * expand - cam.field_1352;
                    double py = bc.y + bc.dirY[i] * bc.speed[i] * expand - 0.35 * p * p - cam.field_1351;
                    double pz = bc.z + bc.dirZ[i] * bc.speed[i] * expand - cam.field_1350;
                    float r = bc.size[i] * (0.65f + 0.95f * expand);
                    int a = Math.max(8, Math.round(((i % 2 == 0) ? 225f : 185f) * fade));
                    int cr = (i % 3 == 0) ? 220 : ((i % 3 == 1) ? 155 : 105);
                    int cg = (i % 3 == 0) ? 14  : 6;
                    int cb = (i % 3 == 0) ? 22  : 10;

                    matrices.method_22903();
                    matrices.method_22904(px, py, pz);
                    matrices.method_22907(camRot);
                    Matrix4f m = matrices.method_23760().method_23761();
                    ringQuad(vc, m, -r, -r, 0f, r, -r, 0f, r, r, 0f, -r, r, 0f, cr, cg, cb, a, 0f, 0f, 1f);
                    matrices.method_22909();
                }
            }
        }

        // 2. Render 3D Floating Strength / PERFECT Text
        Quaternionf camRot = ctx.camera().method_23767();
        class_327 font = mc.field_1772;
        for (FloatingText ft : texts) {
            long age = now - ft.startMs;
            if (age >= ft.durationMs) {
                texts.remove(ft);
                continue;
            }
            float p = age / (float) ft.durationMs;
            double px = ft.x - cam.field_1352;
            double py = ft.y + 0.95 * p - cam.field_1351;
            double pz = ft.z - cam.field_1350;

            float pop = (p < 0.16f) ? (0.70f + 0.55f * (p / 0.16f)) : (1.25f - 0.25f * p);
            float sc = ft.scale * pop;
            int alpha = (p > 0.72f) ? Math.max(12, Math.round(255f * (1f - (p - 0.72f) / 0.28f))) : 255;
            int col = (alpha << 24) | (ft.color & 0x00FFFFFF);

            matrices.method_22903();
            matrices.method_22904(px, py, pz);
            matrices.method_22907(camRot);
            matrices.method_22905(-sc, -sc, sc);
            float tx = -font.method_1727(ft.text) / 2.0f;
            font.method_27521(ft.text, tx, 0f, col, false, matrices.method_23760().method_23761(), consumers,
                    class_327.class_6415.field_33995, 0x00000000, 0x00F000F0);
            matrices.method_22909();
        }
    }

    private static void emitCloudBox(class_4588 vc, Matrix4f m,
                                     float cx, float cy, float cz, float hx, float hy, float hz, int a) {
        float x0 = cx - hx, x1 = cx + hx;
        float y0 = cy - hy, y1 = cy + hy;
        float z0 = cz - hz, z1 = cz + hz;
        // Top (sunlit crisp white)
        ringQuad(vc, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 255, 255, 255, a, 0f, 1f, 0f);
        // Bottom (soft atmospheric blue-grey shadow)
        ringQuad(vc, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 182, 198, 222, a, 0f, -1f, 0f);
        // 4 Sides (warm atmospheric soft-white shading)
        ringQuad(vc, m, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 226, 234, 246, a, 0f, 0f, -1f);
        ringQuad(vc, m, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 226, 234, 246, a, 0f, 0f, 1f);
        ringQuad(vc, m, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, 212, 224, 240, a, -1f, 0f, 0f);
        ringQuad(vc, m, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 212, 224, 240, a, 1f, 0f, 0f);
    }

    private static void ringQuad(class_4588 vc, Matrix4f m,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 float x2, float y2, float z2, float x3, float y3, float z3,
                                 int r, int g, int b, int a, float nx, float ny, float nz) {
        vc.method_22918(m, x0, y0, z0).method_1336(r, g, b, a).method_22913(0f, 0f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
        vc.method_22918(m, x1, y1, z1).method_1336(r, g, b, a).method_22913(1f, 0f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
        vc.method_22918(m, x2, y2, z2).method_1336(r, g, b, a).method_22913(1f, 1f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
        vc.method_22918(m, x3, y3, z3).method_1336(r, g, b, a).method_22913(0f, 1f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
    }
}
