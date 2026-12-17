package com.cninc.hot;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * Pixel-Art Unified Config Screen for ModMenu / F9 Hub ("增量世界 · 配置").
 */
public final class IncConfigScreen extends class_437 {
    private static final class_2960 TEX_PANEL     = new class_2960(IncBridge.MOD_ID, "textures/gui/config_panel.png");
    private static final class_2960 TEX_BTN_GOLD  = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_gold.png");
    private static final class_2960 TEX_BTN_GOLDH = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_gold_hover.png");
    private static final class_2960 TEX_BTN_MAX   = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_max.png");
    private static final class_2960 TEX_BTN_LOCK  = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_locked.png");
    private static final class_2960 TEX_BTN_RED   = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_red.png");
    private static final class_2960 TEX_BTN_REDH  = new class_2960(IncBridge.MOD_ID, "textures/gui/btn_red_hover.png");

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 278;

    private final class_437 parent;
    private final IncHotEngineImpl engine;
    private final long openMs = System.currentTimeMillis();

    private int page = 0; // 0 = Main, 1 = 6 Fine-grained Switches
    private int draggingSlider = -1; // 0 = pace, 1 = hp
    private long resetFlashUntilMs = 0L;

    public IncConfigScreen(class_437 parent, IncHotEngineImpl engine) {
        super(class_2561.method_43470("增量世界 · 配置"));
        this.parent = parent;
        this.engine = engine;
    }

    @Override
    public boolean method_25421() {
        return false;
    }

    @Override
    public void method_25419() {
        IncConfig cfg = IncConfig.get();
        cfg.save();
        syncHostConfigToServer(cfg);
        if (this.field_22787 != null) {
            this.field_22787.method_1507(parent);
        }
    }

    private static void syncHostConfigToServer(IncConfig cfg) {
        IncHotEngineImpl.sendC2SAction("host_cfg", String.format(Locale.ROOT, "%.2f|%.2f|%d|%d",
                cfg.paceMultiplier, cfg.blockHpMultiplier,
                cfg.keepBlockDrops ? 1 : 0, cfg.devMode ? 1 : 0));
    }

    @Override
    public boolean method_25404(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (page == 1) {
                page = 0;
                return true;
            }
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

    private double toLocalX(double mx) {
        float sc = computeFitScale();
        return this.field_22789 / 2.0 + (mx - this.field_22789 / 2.0) / sc;
    }

    private double toLocalY(double my) {
        float sc = computeFitScale();
        return this.field_22790 / 2.0 + (my - this.field_22790 / 2.0) / sc;
    }

    @Override
    public void method_25394(class_332 ctx, int mouseX, int mouseY, float delta) {
        ctx.method_25294(0, 0, this.field_22789, this.field_22790, 0x8C0B080A);

        float t = Math.min(1f, (System.currentTimeMillis() - openMs) / 210f);
        float ease = 1f - (float) Math.pow(1f - t, 3.0);
        float scale = computeFitScale() * (0.90f + 0.10f * ease);
        mouseX = (int) Math.round(toLocalX(mouseX));
        mouseY = (int) Math.round(toLocalY(mouseY));

        int px = panelX();
        int py = panelY();

        ctx.method_51448().method_22903();
        ctx.method_51448().method_46416(this.field_22789 / 2f, this.field_22790 / 2f, 0f);
        ctx.method_51448().method_22905(scale, scale, 1f);
        ctx.method_51448().method_46416(-this.field_22789 / 2f, -this.field_22790 / 2f, 0f);

        ctx.method_25293(TEX_PANEL, px, py, PANEL_W, PANEL_H, 0f, 0f, 320, 250, 320, 250);

        String title = (page == 0) ? "增量世界 · 模组配置" : "增量世界 · 画面与特效开关";
        ctx.method_25303(this.field_22793, title, px + 16, py + 13, 0xFFFFE7A0);

        IncConfig cfg = IncConfig.get();
        int ix = px + 16;
        int iw = PANEL_W - 32;

        if (page == 0) {
            boolean enabled = IncHubCompat.isEnabled(IncBridge.MOD_ID);
            drawPixelRow(ctx, ix, py + 40, iw, 26,
                    "模组总开关（与 F9 总控双向同步）",
                    enabled ? "已开启" : "已关闭",
                    enabled ? TEX_BTN_MAX : TEX_BTN_RED,
                    78, 24, mouseX, mouseY);

            drawPixelSlider(ctx, ix, py + 74, iw,
                    String.format(Locale.ROOT, "成长节奏倍率（金币产出）: %.1fx", cfg.paceMultiplier),
                    (cfg.paceMultiplier - 0.5) / 9.5,
                    0xFFF5C542);

            drawPixelSlider(ctx, ix, py + 110, iw,
                    String.format(Locale.ROOT, "方块基础血量倍率: %.1fx", cfg.blockHpMultiplier),
                    (cfg.blockHpMultiplier - 0.3) / 4.7,
                    0xFF66C2FF);

            drawPixelRow(ctx, ix, py + 148, iw, 24,
                    "开发模式（Shift+左键+1级 / 右键-1级免费）",
                    cfg.devMode ? "已开启" : "已关闭",
                    cfg.devMode ? TEX_BTN_MAX : TEX_BTN_LOCK,
                    78, 24, mouseX, mouseY);

            drawPixelRow(ctx, ix, py + 178, iw, 24,
                    "画面、果冻与音效细节开关（6 项）",
                    "进入设置",
                    TEX_BTN_GOLD,
                    78, 24, mouseX, mouseY);

            boolean flashed = System.currentTimeMillis() < resetFlashUntilMs;
            drawPixelRow(ctx, ix, py + 208, iw, 24,
                    "重新拍视频时清空金币与升级等级",
                    flashed ? "已重置！" : "一键重置进度",
                    flashed ? TEX_BTN_MAX : TEX_BTN_RED,
                    88, 22, mouseX, mouseY);

            drawFooterBtn(ctx, px + PANEL_W / 2 - 39, py + PANEL_H - 30, 78, 24, "保存并返回", mouseX, mouseY);
        } else {
            String[] labels = {
                    "3D 方块果冻弹跳形变",
                    "3D 立体伤害与暴击飘字",
                    "敲碎方块金币飘字",
                    "第一人称左右双手欧拉连拳",
                    "保留原版方块掉落物（配合磁力吸取）",
                    "敲击与连破升调音效"
            };
            boolean[] vals = {
                    cfg.enableJellyBounce,
                    cfg.enableFloatingDamage,
                    cfg.enableFloatingGold,
                    cfg.enableDualHandAnim,
                    cfg.keepBlockDrops,
                    cfg.enablePitchSound
            };
            for (int i = 0; i < 6; i++) {
                int ry = py + 40 + i * 28;
                drawPixelRow(ctx, ix, ry, iw, 24,
                        labels[i],
                        vals[i] ? "开启" : "关闭",
                        vals[i] ? TEX_BTN_MAX : TEX_BTN_LOCK,
                        78, 24, mouseX, mouseY);
            }
            drawFooterBtn(ctx, px + PANEL_W / 2 - 39, py + PANEL_H - 32, 78, 24, "返回上一页", mouseX, mouseY);
        }

        ctx.method_51448().method_22909();
    }

    @Override
    public boolean method_25402(double mouseX, double mouseY, int button) {
        if (button != 0) return super.method_25402(mouseX, mouseY, button);
        mouseX = toLocalX(mouseX);
        mouseY = toLocalY(mouseY);
        int px = panelX();
        int py = panelY();
        int ix = px + 16;
        int iw = PANEL_W - 32;
        IncConfig cfg = IncConfig.get();

        if (page == 0) {
            if (inBox(mouseX, mouseY, ix, py + 40, iw, 26)) {
                boolean next = !IncHubCompat.isEnabled(IncBridge.MOD_ID);
                class_310 mc = class_310.method_1551();
                IncHubCompat.setEnabled(IncBridge.MOD_ID, next, mc != null ? mc.method_1576() : null, true);
                return true;
            }
            if (inBox(mouseX, mouseY, ix, py + 74, iw, 28)) {
                draggingSlider = 0;
                updateSliderFromMouse(mouseX, ix, iw);
                return true;
            }
            if (inBox(mouseX, mouseY, ix, py + 110, iw, 28)) {
                draggingSlider = 1;
                updateSliderFromMouse(mouseX, ix, iw);
                return true;
            }
            if (inBox(mouseX, mouseY, ix, py + 148, iw, 24)) {
                cfg.devMode = !cfg.devMode;
                cfg.save();
                return true;
            }
            if (inBox(mouseX, mouseY, ix, py + 178, iw, 24)) {
                page = 1;
                return true;
            }
            if (inBox(mouseX, mouseY, ix, py + 208, iw, 24)) {
                IncHotEngineImpl.sendC2SAction("reset", "");
                resetFlashUntilMs = System.currentTimeMillis() + 1400L;
                return true;
            }
            if (inBox(mouseX, mouseY, px + PANEL_W / 2 - 39, py + PANEL_H - 30, 78, 24)) {
                method_25419();
                return true;
            }
        } else {
            for (int i = 0; i < 6; i++) {
                int ry = py + 40 + i * 28;
                if (inBox(mouseX, mouseY, ix, ry, iw, 24)) {
                    switch (i) {
                        case 0 -> cfg.enableJellyBounce = !cfg.enableJellyBounce;
                        case 1 -> cfg.enableFloatingDamage = !cfg.enableFloatingDamage;
                        case 2 -> cfg.enableFloatingGold = !cfg.enableFloatingGold;
                        case 3 -> cfg.enableDualHandAnim = !cfg.enableDualHandAnim;
                        case 4 -> cfg.keepBlockDrops = !cfg.keepBlockDrops;
                        case 5 -> cfg.enablePitchSound = !cfg.enablePitchSound;
                    }
                    cfg.save();
                    return true;
                }
            }
            if (inBox(mouseX, mouseY, px + PANEL_W / 2 - 39, py + PANEL_H - 32, 78, 24)) {
                page = 0;
                return true;
            }
        }
        return super.method_25402(mouseX, mouseY, button);
    }

    @Override
    public boolean method_25403(double mouseX, double mouseY, int button, double dx, double dy) {
        if (draggingSlider >= 0 && page == 0) {
            updateSliderFromMouse(toLocalX(mouseX), panelX() + 16, PANEL_W - 32);
            return true;
        }
        return super.method_25403(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean method_25406(double mouseX, double mouseY, int button) {
        if (draggingSlider >= 0) {
            draggingSlider = -1;
            IncConfig cfg = IncConfig.get();
            cfg.save();
            syncHostConfigToServer(cfg);
            return true;
        }
        return super.method_25406(mouseX, mouseY, button);
    }

    private void updateSliderFromMouse(double mouseX, int ix, int iw) {
        double ratio = Math.max(0.0, Math.min(1.0, (mouseX - ix) / (double) iw));
        IncConfig cfg = IncConfig.get();
        if (draggingSlider == 0) {
            cfg.paceMultiplier = Math.round((0.5 + ratio * 9.5) * 10.0) / 10.0;
        } else if (draggingSlider == 1) {
            cfg.blockHpMultiplier = Math.round((0.3 + ratio * 4.7) * 10.0) / 10.0;
        }
        cfg.sanitize();
    }

    private void drawPixelRow(class_332 ctx, int x, int y, int w, int h,
                              String label, String pill, class_2960 btnTex, int texW, int texH,
                              int mouseX, int mouseY) {
        boolean hov = inBox(mouseX, mouseY, x, y, w, h);
        ctx.method_25294(x, y, x + w, y + h, hov ? 0x663C3246 : 0x44221C2A);
        ctx.method_25303(this.field_22793, label, x + 6, y + (h - 8) / 2, 0xFFF2EDE4);

        int bx = x + w - texW - 2;
        int by = y + (h - texH) / 2;
        class_2960 actualTex = btnTex;
        if (hov) {
            if (btnTex == TEX_BTN_GOLD) actualTex = TEX_BTN_GOLDH;
            else if (btnTex == TEX_BTN_RED) actualTex = TEX_BTN_REDH;
        }
        ctx.method_25290(actualTex, bx, by, 0f, 0f, texW, texH, texW, texH);
        ctx.method_25300(this.field_22793, pill, bx + texW / 2, by + (texH - 8) / 2, 0xFFFFFBE6);
    }

    private void drawPixelSlider(class_332 ctx, int x, int y, int w, String label, double ratio, int fillCol) {
        ctx.method_25303(this.field_22793, label, x + 2, y, 0xFFFFEAB8);
        int ty = y + 12;
        int th = 10;
        ctx.method_25294(x, ty, x + w, ty + th, 0xFF1A1622);
        int fw = (int) Math.round((w - 2) * Math.max(0.0, Math.min(1.0, ratio)));
        if (fw > 0) {
            ctx.method_25294(x + 1, ty + 1, x + 1 + fw, ty + th - 1, fillCol);
        }
        // Golden knob
        int kx = Math.max(x + 2, Math.min(x + w - 6, x + fw - 2));
        ctx.method_25294(kx, ty - 2, kx + 5, ty + th + 2, 0xFFFFF2B2);
        ctx.method_25294(kx + 1, ty - 1, kx + 4, ty + th + 1, 0xFFD99A1E);
    }

    private void drawFooterBtn(class_332 ctx, int x, int y, int w, int h, String label, int mouseX, int mouseY) {
        boolean hov = inBox(mouseX, mouseY, x, y, w, h);
        ctx.method_25290(hov ? TEX_BTN_GOLDH : TEX_BTN_GOLD, x, y, 0f, 0f, w, h, w, h);
        ctx.method_25300(this.field_22793, label, x + w / 2, y + 8, 0xFFFFFBE6);
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
