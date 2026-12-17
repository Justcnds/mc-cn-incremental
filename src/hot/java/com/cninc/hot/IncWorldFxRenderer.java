package com.cninc.hot;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.class_1921;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_4696;
import net.minecraft.class_7833;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Renders 3D Jelly Squash-and-Stretch bouncing blocks on every punch
 * AND crisp, zero-Z-fighting 3D floating damage / crit / gold payout numbers!
 */
public final class IncWorldFxRenderer {
    private static final class JellyAnim {
        final class_2338 pos;
        final class_2680 state;
        long startMs;
        float strength;

        JellyAnim(class_2338 pos, class_2680 state, long startMs, float strength) {
            this.pos = pos;
            this.state = state;
            this.startMs = startMs;
            this.strength = strength;
        }
    }

    private static final class FloatingText {
        final double x, y, z;
        final double vx, vy, vz;
        final String text;
        final int color;
        final float baseScale;
        final long startMs;
        final long durationMs;

        FloatingText(double x, double y, double z, double vx, double vy, double vz,
                     String text, int color, float baseScale, long durationMs) {
            this.x = x; this.y = y; this.z = z;
            this.vx = vx; this.vy = vy; this.vz = vz;
            this.text = text;
            this.color = color;
            this.baseScale = baseScale;
            this.startMs = System.currentTimeMillis();
            this.durationMs = durationMs;
        }
    }

    private static final class_2960 WHITE_TEX = new class_2960("minecraft", "textures/misc/white.png");

    private static final class HeatOverlay {
        final class_2338 pos;
        float ratio; // 0.0 .. 1.0 (higher = redder & closer to shattering!)
        long lastTouchMs;

        HeatOverlay(class_2338 pos, float ratio, long now) {
            this.pos = pos;
            this.ratio = ratio;
            this.lastTouchMs = now;
        }
    }

    private static final class ShatterBurst {
        final double x, y, z;
        final long startMs;

        ShatterBurst(double x, double y, double z, long startMs) {
            this.x = x; this.y = y; this.z = z;
            this.startMs = startMs;
        }
    }

    private static final int MAX_JELLY = 96;
    private static final int MAX_HEAT  = 160;
    private static final int MAX_BURST = 48;
    private static final int MAX_TEXTS = 110;
    private final Map<class_2338, JellyAnim> jellies = new LinkedHashMap<>();
    private final Map<class_2338, HeatOverlay> heatMap = new LinkedHashMap<>();
    private final List<ShatterBurst> bursts = new CopyOnWriteArrayList<>();
    private final List<FloatingText> texts = new CopyOnWriteArrayList<>();

    public void updateDamageHeat(class_2338 pos, float damageRatio) {
        if (!IncConfig.get().enableJellyBounce) return;
        float clamped = Math.max(0.05f, Math.min(1.0f, damageRatio));
        class_2338 key = pos.method_10062();
        synchronized (heatMap) {
            if (heatMap.size() >= MAX_HEAT && !heatMap.containsKey(key)) {
                Iterator<class_2338> it = heatMap.keySet().iterator();
                if (it.hasNext()) { it.next(); it.remove(); }
            }
            heatMap.put(key, new HeatOverlay(key, clamped, System.currentTimeMillis()));
        }
    }

    public void triggerShatterBurst(class_2338 pos) {
        class_2338 key = pos.method_10062();
        synchronized (heatMap) { heatMap.remove(key); }
        synchronized (jellies) { jellies.remove(key); }
        if (!IncConfig.get().enableJellyBounce) return;
        if (bursts.size() >= MAX_BURST) bursts.remove(0);
        bursts.add(new ShatterBurst(pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5, System.currentTimeMillis()));
    }

    public void triggerJelly(class_2338 pos, class_2680 state, float strength) {
        if (!IncConfig.get().enableJellyBounce || state == null || state.method_26215()) return;
        synchronized (jellies) {
            if (jellies.size() >= MAX_JELLY) {
                Iterator<class_2338> it = jellies.keySet().iterator();
                if (it.hasNext()) { it.next(); it.remove(); }
            }
            jellies.put(pos.method_10062(), new JellyAnim(pos.method_10062(), state, System.currentTimeMillis(), strength));
        }
    }

    public void spawnDamageText(double x, double y, double z, double damage, boolean crit) {
        if (!IncConfig.get().enableFloatingDamage) return;
        String label = (crit ? "★ -" : "-") + IncPlayerState.formatBigNumber(damage);
        int color = crit ? 0xFFFFD84D : 0xFFFFFFFF;
        float sc = crit ? 0.036f : 0.025f;
        addText(x, y, z, label, color, sc, crit ? 780L : 560L);
    }

    public void spawnGoldText(double x, double y, double z, double gold) {
        if (!IncConfig.get().enableFloatingGold) return;
        String label = "+" + IncPlayerState.formatBigNumber(gold) + " 金币";
        addText(x, y + 0.18, z, label, 0xFF55FF88, 0.033f, 920L);
    }

    private void addText(double x, double y, double z, String text, int color, float scale, long durMs) {
        if (texts.size() >= MAX_TEXTS) {
            texts.remove(0);
        }
        double rx = (Math.random() - 0.5) * 0.45;
        double rz = (Math.random() - 0.5) * 0.45;
        texts.add(new FloatingText(x + rx * 0.4, y, z + rz * 0.4, rx, 0.95 + Math.random() * 0.35, rz, text, color, scale, durMs));
    }

    public void clearAll() {
        synchronized (jellies) { jellies.clear(); }
        synchronized (heatMap) { heatMap.clear(); }
        bursts.clear();
        texts.clear();
    }

    public void render(WorldRenderContext ctx) {
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1687 == null || mc.field_1772 == null) return;
        class_4587 matrices = ctx.matrixStack();
        class_4597 consumers = ctx.consumers();
        if (matrices == null || consumers == null) return;

        class_243 cam = ctx.camera().method_19326();
        long now = System.currentTimeMillis();

        // 1. Render 3D Jelly Squash-and-Stretch blocks
        synchronized (jellies) {
            Iterator<Map.Entry<class_2338, JellyAnim>> it = jellies.entrySet().iterator();
            while (it.hasNext()) {
                JellyAnim j = it.next().getValue();
                double t = (now - j.startMs) / 360.0; // 360ms damped spring
                if (t >= 1.0) {
                    it.remove();
                    continue;
                }
                // If block was broken, finish immediately
                if (mc.field_1687.method_8320(j.pos).method_26215()) {
                    it.remove();
                    continue;
                }
                // Expanding-envelope damped jelly wobble (always >= 1.005 on all axes so the static block NEVER pokes out!)
                double wobble = Math.sin(t * Math.PI * 3.5) * Math.exp(-3.4 * t) * 0.22 * j.strength;
                float sxz = (float) (1.006 + Math.max(0.0, wobble));
                float sy  = (float) (1.006 + Math.max(0.0, -wobble));

                matrices.method_22903();
                matrices.method_22904(
                        j.pos.method_10263() + 0.5 - cam.field_1352,
                        j.pos.method_10264() - cam.field_1351,
                        j.pos.method_10260() + 0.5 - cam.field_1350
                );
                matrices.method_22905(sxz, sy, sxz);
                matrices.method_46416(-0.5f, 0.0f, -0.5f);
                try {
                    // Use BlockRenderManager.renderBlock (method_3355) with getMovingBlockLayer so biome tint & lighting match 100%!
                    mc.method_1541().method_3355(
                            j.state, j.pos, mc.field_1687, matrices,
                            consumers.getBuffer(class_4696.method_29359(j.state)),
                            false, mc.field_1687.method_8409()
                    );
                } catch (Throwable ignored) {}
                matrices.method_22909();
            }
        }

        // 1b. Render progressive Red-Hot damage overlays & Shatter Pop bursts!
        renderHeatAndBursts(mc, matrices, consumers, cam, now);

        // 2. Render 3D floating damage / crit / gold numbers
        Quaternionf camRot = ctx.camera().method_23767();
        class_327 font = mc.field_1772;
        for (FloatingText ft : texts) {
            long age = now - ft.startMs;
            if (age >= ft.durationMs) {
                texts.remove(ft);
                continue;
            }
            float p = age / (float) ft.durationMs;
            double px = ft.x + ft.vx * p * 0.45 - cam.field_1352;
            double py = ft.y + ft.vy * p - 0.55 * p * p - cam.field_1351;
            double pz = ft.z + ft.vz * p * 0.45 - cam.field_1350;

            float pop = (p < 0.14f) ? (0.65f + 0.55f * (p / 0.14f)) : (1.20f - 0.30f * p);
            float sc = ft.baseScale * pop;
            int alpha = (p > 0.70f) ? Math.max(12, Math.round(255f * (1f - (p - 0.70f) / 0.30f))) : 255;
            int col = (alpha << 24) | (ft.color & 0x00FFFFFF);

            matrices.method_22903();
            matrices.method_22904(px, py, pz);
            matrices.method_22907(camRot);
            matrices.method_22905(-sc, -sc, sc);
            float tx = -font.method_1727(ft.text) / 2.0f;
            Matrix4f mat = matrices.method_23760().method_23761();
            // Zero Z-fighting under Iris/Sodium: shadow=false + POLYGON_OFFSET + fullbright!
            font.method_27521(ft.text, tx, 0f, col, false, mat, consumers,
                    class_327.class_6415.field_33995, 0x00000000, 0x00F000F0);
            matrices.method_22909();
        }
    }

    private void renderHeatAndBursts(class_310 mc, class_4587 matrices, class_4597 consumers, class_243 cam, long now) {
        class_4588 vc = null;

        // Progressive Red-Hot block shell (gets deeper & brighter red as HP drops to 0!)
        synchronized (heatMap) {
            Iterator<Map.Entry<class_2338, HeatOverlay>> it = heatMap.entrySet().iterator();
            while (it.hasNext()) {
                HeatOverlay h = it.next().getValue();
                if (now - h.lastTouchMs > 18_000L || mc.field_1687.method_8320(h.pos).method_26215()) {
                    it.remove();
                    continue;
                }
                if (vc == null) vc = consumers.getBuffer(class_1921.method_23580(WHITE_TEX));

                float r = h.ratio;
                float pulse = (r > 0.72f) ? (float) (0.07 * Math.sin(now * 0.022)) : 0f;
                int alpha = Math.max(22, Math.min(185, Math.round((0.12f + 0.56f * r + pulse) * 255f)));
                int red   = 255;
                int green = Math.max(12, Math.round(95f * (1f - r)));
                int blue  = Math.max(10, Math.round(45f * (1f - r)));

                matrices.method_22903();
                matrices.method_22904(
                        h.pos.method_10263() - cam.field_1352,
                        h.pos.method_10264() - cam.field_1351,
                        h.pos.method_10260() - cam.field_1350
                );
                drawTintedCube(matrices.method_23760().method_23761(), vc, -0.005f, -0.005f, -0.005f, 1.005f, 1.005f, 1.005f, red, green, blue, alpha);
                matrices.method_22909();
            }
        }

        // Snappy 220ms Block-Shatter Pop & Implosion burst when a block breaks!
        for (ShatterBurst b : bursts) {
            long age = now - b.startMs;
            if (age >= 220L) {
                bursts.remove(b);
                continue;
            }
            if (vc == null) vc = consumers.getBuffer(class_1921.method_23580(WHITE_TEX));
            float p = age / 220f;
            // Brief hot flash expand -> snappy shrink & spin pop!
            float sc = (p < 0.25f) ? (0.55f + 0.55f * (p / 0.25f)) : (1.10f * (1f - (p - 0.25f) / 0.75f));
            int alpha = Math.max(10, Math.round(205f * (1f - p)));

            matrices.method_22903();
            matrices.method_22904(b.x - cam.field_1352, b.y - cam.field_1351, b.z - cam.field_1350);
            matrices.method_22907(class_7833.field_40716.rotationDegrees(p * 110f));
            matrices.method_22907(class_7833.field_40714.rotationDegrees(p * 75f));
            matrices.method_22905(sc, sc, sc);
            drawTintedCube(matrices.method_23760().method_23761(), vc, -0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 255, 90, 32, alpha);
            matrices.method_22909();
        }
    }

    private static void drawTintedCube(Matrix4f m, class_4588 vc,
                                       float x0, float y0, float z0, float x1, float y1, float z1,
                                       int r, int g, int b, int a) {
        // Top (+Y)
        tintedQuad(vc, m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, a, 0, 1, 0);
        // Bottom (-Y)
        tintedQuad(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b, a, 0, -1, 0);
        // Front (+Z)
        tintedQuad(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, a, 0, 0, 1);
        // Back (-Z)
        tintedQuad(vc, m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, a, 0, 0, -1);
        // Left (-X)
        tintedQuad(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, a, -1, 0, 0);
        // Right (+X)
        tintedQuad(vc, m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, a, 1, 0, 0);
    }

    private static void tintedQuad(class_4588 vc, Matrix4f m,
                                   float x0, float y0, float z0, float x1, float y1, float z1,
                                   float x2, float y2, float z2, float x3, float y3, float z3,
                                   int r, int g, int b, int a, float nx, float ny, float nz) {
        vc.method_22918(m, x0, y0, z0).method_1336(r, g, b, a).method_22913(0f, 0f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
        vc.method_22918(m, x1, y1, z1).method_1336(r, g, b, a).method_22913(1f, 0f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
        vc.method_22918(m, x2, y2, z2).method_1336(r, g, b, a).method_22913(1f, 1f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
        vc.method_22918(m, x3, y3, z3).method_1336(r, g, b, a).method_22913(0f, 1f).method_22922(class_4608.field_21444).method_22916(0x00F000F0).method_22914(nx, ny, nz).method_1344();
    }
}
