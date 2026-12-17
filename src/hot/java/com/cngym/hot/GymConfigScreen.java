package com.cngym.hot;

import com.cngym.shell.GymBridge;
import com.cngym.shell.GymHubCompat;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * 3:4 Auto-Fit Pixel-Art Config Screen for One-Punch Gym ("一拳健身房 · 配置").
 * Page 0: F9-synced master toggle, Workout Pace slider, Shockwave Power slider,
 *   Free Strength Level Test slider (Lv.0..60), Give Dumbbell button, Sub-page button, Reset button.
 * Page 1: 6 independent checkboxes for arm bulk-up, aura, blood mist, wall smash, shockwave blocks, SFX.
 */
public final class GymConfigScreen extends class_437 {
    private static final class_2960 TEX_PANEL     = new class_2960(GymBridge.MOD_ID, "textures/gui/gym_panel.png");
    private static final class_2960 TEX_BTN_GOLD  = new class_2960(GymBridge.MOD_ID, "textures/gui/btn_gold.png");
    private static final class_2960 TEX_BTN_GOLDH = new class_2960(GymBridge.MOD_ID, "textures/gui/btn_gold_hover.png");
    private static final class_2960 TEX_BTN_MAX   = new class_2960(GymBridge.MOD_ID, "textures/gui/btn_max.png");
    private static final class_2960 TEX_BTN_LOCK  = new class_2960(GymBridge.MOD_ID, "textures/gui/btn_locked.png");
    private static final class_2960 TEX_BTN_RED   = new class_2960(GymBridge.MOD_ID, "textures/gui/btn_red.png");

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 286;

    private final class_437 parent;
    private final GymHotEngineImpl engine;
    private final long openMs = System.currentTimeMillis();

    private int page = 0;
    private int draggingSlider = -1; // 0 = pace, 1 = shockwave, 2 = test level
    private long flashUntilMs = 0L;
    private String flashMsg = "";

    public GymConfigScreen(class_437 parent, GymHotEngineImpl engine) {
        super(class_2561.method_43470("一拳健身房 · 配置"));
        this.parent = parent;
        this.engine = engine;
    }

    @Override
    public boolean method_25421() { return false; }

    @Override
    public void method_25419() {
        GymConfig.get().save();
        if (this.field_22787 != null) this.field_22787.method_1507(parent);
    }

    @Override
    public boolean method_25404(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (page == 1) { page = 0; return true; }
            method_25419();
            return true;
        }
        return super.method_25404(keyCode, scanCode, modifiers);
    }

    private int panelX() { return (this.field_22789 - PANEL_W) / 2; }
    private int panelY() { return (this.field_22790 - PANEL_H) / 2; }

    private float computeFitScale() {
        float safeW = this.field_22790 * 0.72f;
        float safeH = this.field_22790 * 0.90f;
        return Math.max(0.45f, Math.min(1.0f, Math.min(safeW / PANEL_W, safeH / PANEL_H)));
    }

    private double toLocalX(double mx) { return this.field_22789 / 2.0 + (mx - this.field_22789 / 2.0) / computeFitScale(); }
    private double toLocalY(double my) { return this.field_22790 / 2.0 + (my - this.field_22790 / 2.0) / computeFitScale(); }

    @Override
    public void method_25394(class_332 ctx, int mouseX, int mouseY, float delta) {
        ctx.method_25294(0, 0, this.field_22789, this.field_22790, 0x8C0B080A);
        float t = Math.min(1f, (System.currentTimeMillis() - openMs) / 210f);
        float ease = 1f - (float) Math.pow(1f - t, 3.0);
        float scale = computeFitScale() * (0.90f + 0.10f * ease);
        int lmx = (int) Math.round(toLocalX(mouseX));
        int lmy = (int) Math.round(toLocalY(mouseY));

        int px = panelX(), py = panelY();

        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416(this.field_22789 / 2f, this.field_22790 / 2f, 0f);
        ctx.method_51448().method_22905(scale, scale, 1f);
        ctx.method_51448().method_46416(-this.field_22789 / 2f, -this.field_22790 / 2f, 0f);

        ctx.method_25293(TEX_PANEL, px, py, PANEL_W, PANEL_H, 0f, 0f, 320, 268, 320, 268);

        String title = (page == 0) ? "一拳健身房 · 模组配置" : "一拳健身房 · 特效独立开关";
        ctx.method_25303(this.field_22793, title, px + 16, py + 13, 0xFFFFE7A0);

        GymConfig cfg = GymConfig.get();
        GymPlayerState st = engine.getClientState();
        int ix = px + 16, iw = PANEL_W - 32;

        if (page == 0) {
            boolean enabled = GymHubCompat.isEnabled(GymBridge.MOD_ID);
            drawRow(ctx, ix, py + 38, iw, 24, "模组总开关（与 F9 总控双向同步）",
                    enabled ? "已开启" : "已关闭", enabled ? TEX_BTN_MAX : TEX_BTN_RED, lmx, lmy);

            drawSlider(ctx, ix, py + 68, iw,
                    String.format(Locale.ROOT, "锻炼增肌速度倍率: %.1fx", cfg.workoutPaceMultiplier),
                    (cfg.workoutPaceMultiplier - 0.5) / 9.5, 0xFFF5C542);

            drawSlider(ctx, ix, py + 100, iw,
                    String.format(Locale.ROOT, "拳风气波破坏威力倍率: %.1fx", cfg.shockwavePowerMultiplier),
                    (cfg.shockwavePowerMultiplier - 0.5) / 2.5, 0xFF66D4FF);

            drawSlider(ctx, ix, py + 132, iw,
                    "测试调级（当前 " + st.getStageTitle() + " Lv." + st.strengthLevel + "/60）",
                    st.strengthLevel / (double) GymPlayerState.MAX_LEVEL, 0xFF74FFB2);

            drawRow(ctx, ix, py + 166, iw, 24, "领取「精锻健身哑铃」摆在地上举铁",
                    "领取哑铃", TEX_BTN_GOLD, lmx, lmy);

            drawRow(ctx, ix, py + 194, iw, 24, "手臂变粗、气场与血雾独立开关（6项）",
                    "进入设置", TEX_BTN_GOLD, lmx, lmy);

            boolean flashed = System.currentTimeMillis() < flashUntilMs;
            drawRow(ctx, ix, py + 222, iw, 24, "重新拍视频时清空当前力量等级",
                    flashed ? flashMsg : "一键重置力量", flashed ? TEX_BTN_MAX : TEX_BTN_RED, lmx, lmy);

            drawFooter(ctx, px + PANEL_W / 2 - 39, py + PANEL_H - 30, 78, 24, "保存并返回", lmx, lmy);
        } else {
            String[] labels = {
                    "第一/第三人称手臂随力量变粗",
                    "三阶白色热气 / 四阶金色战气粒子",
                    "四阶一拳超人命中生物爆散血雾",
                    "二阶铁拳捶飞生物撞墙碎块",
                    "三/四阶白色拳风气波破坏方块",
                    "金属增肌与拳风气波音效"
            };
            boolean[] vals = {
                    cfg.enableArmBulkUp, cfg.enableAuraParticles, cfg.enableBloodMist,
                    cfg.enableWallSmash, cfg.enableShockwaveBreakBlocks, cfg.enableSoundFx
            };
            for (int i = 0; i < 6; i++) {
                drawRow(ctx, ix, py + 42 + i * 30, iw, 24, labels[i],
                        vals[i] ? "开启" : "关闭", vals[i] ? TEX_BTN_MAX : TEX_BTN_LOCK, lmx, lmy);
            }
            drawFooter(ctx, px + PANEL_W / 2 - 39, py + PANEL_H - 30, 78, 24, "返回上一页", lmx, lmy);
        }

        ctx.method_51448().method_22909();
    }

    @Override
    public boolean method_25402(double mouseX, double mouseY, int button) {
        if (button != 0) return super.method_25402(mouseX, mouseY, button);
        double lx = toLocalX(mouseX), ly = toLocalY(mouseY);
        int px = panelX(), py = panelY(), ix = px + 16, iw = PANEL_W - 32;
        GymConfig cfg = GymConfig.get();

        if (page == 0) {
            if (inBox(lx, ly, ix, py + 38, iw, 24)) {
                boolean next = !GymHubCompat.isEnabled(GymBridge.MOD_ID);
                class_310 mc = class_310.method_1551();
                GymHubCompat.setEnabled(GymBridge.MOD_ID, next, mc != null ? mc.method_1576() : null, true);
                return true;
            }
            if (inBox(lx, ly, ix, py + 68, iw, 26))  { draggingSlider = 0; updateSlider(lx, ix, iw); return true; }
            if (inBox(lx, ly, ix, py + 100, iw, 26)) { draggingSlider = 1; updateSlider(lx, ix, iw); return true; }
            if (inBox(lx, ly, ix, py + 132, iw, 26)) { draggingSlider = 2; updateSlider(lx, ix, iw); return true; }
            if (inBox(lx, ly, ix, py + 166, iw, 24)) {
                GymHotEngineImpl.sendC2SAction("give_dumbbell", "");
                flashMsg = "已发放！";
                flashUntilMs = System.currentTimeMillis() + 1200L;
                return true;
            }
            if (inBox(lx, ly, ix, py + 194, iw, 24)) { page = 1; return true; }
            if (inBox(lx, ly, ix, py + 222, iw, 24)) {
                GymHotEngineImpl.sendC2SAction("reset", "");
                flashMsg = "已重置！";
                flashUntilMs = System.currentTimeMillis() + 1200L;
                return true;
            }
            if (inBox(lx, ly, px + PANEL_W / 2 - 39, py + PANEL_H - 30, 78, 24)) { method_25419(); return true; }
        } else {
            for (int i = 0; i < 6; i++) {
                if (inBox(lx, ly, ix, py + 42 + i * 30, iw, 24)) {
                    switch (i) {
                        case 0 -> cfg.enableArmBulkUp = !cfg.enableArmBulkUp;
                        case 1 -> cfg.enableAuraParticles = !cfg.enableAuraParticles;
                        case 2 -> cfg.enableBloodMist = !cfg.enableBloodMist;
                        case 3 -> cfg.enableWallSmash = !cfg.enableWallSmash;
                        case 4 -> cfg.enableShockwaveBreakBlocks = !cfg.enableShockwaveBreakBlocks;
                        case 5 -> cfg.enableSoundFx = !cfg.enableSoundFx;
                    }
                    cfg.save();
                    return true;
                }
            }
            if (inBox(lx, ly, px + PANEL_W / 2 - 39, py + PANEL_H - 30, 78, 24)) { page = 0; return true; }
        }
        return super.method_25402(mouseX, mouseY, button);
    }

    @Override
    public boolean method_25403(double mouseX, double mouseY, int button, double dx, double dy) {
        if (draggingSlider >= 0 && page == 0) {
            updateSlider(toLocalX(mouseX), panelX() + 16, PANEL_W - 32);
            return true;
        }
        return super.method_25403(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean method_25406(double mouseX, double mouseY, int button) {
        if (draggingSlider >= 0) {
            draggingSlider = -1;
            GymConfig.get().save();
            return true;
        }
        return super.method_25406(mouseX, mouseY, button);
    }

    private void updateSlider(double mx, int ix, int iw) {
        double r = Math.max(0.0, Math.min(1.0, (mx - ix) / (double) iw));
        GymConfig cfg = GymConfig.get();
        if (draggingSlider == 0) {
            cfg.workoutPaceMultiplier = Math.round((0.5 + r * 9.5) * 10.0) / 10.0;
        } else if (draggingSlider == 1) {
            cfg.shockwavePowerMultiplier = Math.round((0.5 + r * 2.5) * 10.0) / 10.0;
        } else if (draggingSlider == 2) {
            int lv = (int) Math.round(r * GymPlayerState.MAX_LEVEL);
            GymHotEngineImpl.sendC2SAction("set_level", String.valueOf(lv));
        }
        cfg.sanitize();
    }

    private void drawRow(class_332 ctx, int x, int y, int w, int h, String label, String pill, class_2960 tex, int mx, int my) {
        boolean hov = inBox(mx, my, x, y, w, h);
        ctx.method_25294(x, y, x + w, y + h, hov ? 0x663C3246 : 0x44221C2A);
        ctx.method_25303(this.field_22793, label, x + 6, y + (h - 8) / 2, 0xFFF2EDE4);
        int bx = x + w - 78 - 2, by = y + (h - 24) / 2;
        ctx.method_25290(hov && tex == TEX_BTN_GOLD ? TEX_BTN_GOLDH : tex, bx, by, 0f, 0f, 78, 24, 78, 24);
        ctx.method_25300(this.field_22793, pill, bx + 39, by + 8, 0xFFFFFBE6);
    }

    private void drawSlider(class_332 ctx, int x, int y, int w, String label, double ratio, int col) {
        ctx.method_25303(this.field_22793, label, x + 2, y, 0xFFFFEAB8);
        int ty = y + 11, th = 9;
        ctx.method_25294(x, ty, x + w, ty + th, 0xFF1A1622);
        int fw = (int) Math.round((w - 2) * Math.max(0.0, Math.min(1.0, ratio)));
        if (fw > 0) ctx.method_25294(x + 1, ty + 1, x + 1 + fw, ty + th - 1, col);
        int kx = Math.max(x + 2, Math.min(x + w - 6, x + fw - 2));
        ctx.method_25294(kx, ty - 2, kx + 5, ty + th + 2, 0xFFFFF2B2);
    }

    private void drawFooter(class_332 ctx, int x, int y, int w, int h, String label, int mx, int my) {
        boolean hov = inBox(mx, my, x, y, w, h);
        ctx.method_25290(hov ? TEX_BTN_GOLDH : TEX_BTN_GOLD, x, y, 0f, 0f, w, h, w, h);
        ctx.method_25300(this.field_22793, label, x + w / 2, y + 8, 0xFFFFFBE6);
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
