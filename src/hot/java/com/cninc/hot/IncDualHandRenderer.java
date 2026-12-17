package com.cninc.hot;

import net.minecraft.class_1007;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_746;
import net.minecraft.class_7833;

/**
 * Renders BOTH Left and Right first-person player arms simultaneously using Minecraft's
 * exact vanilla renderArmHoldingItem transform (mirrored cleanly for left & right hands),
 * punching alternately (left-right-left-right Ora-Ora!).
 */
public final class IncDualHandRenderer {
    private long lastLeftPunchNs = 0L;
    private long lastRightPunchNs = 0L;
    private boolean nextIsLeft = true;

    public boolean triggerNextPunch() {
        long now = System.nanoTime();
        boolean left = nextIsLeft;
        nextIsLeft = !nextIsLeft;
        if (left) lastLeftPunchNs = now;
        else lastRightPunchNs = now;
        return left;
    }

    public boolean renderBothHands(float tickDelta, class_4587 matrices, class_4597.class_4598 consumers,
                                   class_746 player, int light, double punchesPerSec) {
        if (!IncConfig.get().enableDualHandAnim) return false;
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.method_1561() == null || player == null) return false;

        // Show dual hands whenever empty-handed OR actively punching
        if (!player.method_6047().method_7960()) {
            long nowNs = System.nanoTime();
            boolean recentlyPunched = (nowNs - lastLeftPunchNs < 350_000_000L) || (nowNs - lastRightPunchNs < 350_000_000L);
            if (!recentlyPunched) return false;
        }

        Object rawRenderer = mc.method_1561().method_3953(player);
        if (!(rawRenderer instanceof class_1007 playerRenderer)) return false;

        double animDurSec = Math.max(0.075, Math.min(0.24, 1.35 / Math.max(2.0, punchesPerSec)));
        long nowNs = System.nanoTime();
        float leftSwing = computeSwingProgress(nowNs, lastLeftPunchNs, animDurSec);
        float rightSwing = computeSwingProgress(nowNs, lastRightPunchNs, animDurSec);

        // Render Left Arm (side = -1f) and Right Arm (side = +1f)
        renderVanillaArm(playerRenderer, matrices, consumers, light, player, true, leftSwing);
        renderVanillaArm(playerRenderer, matrices, consumers, light, player, false, rightSwing);
        return true;
    }

    /**
     * Returns swing progress in [0.0, 1.0) matching vanilla MC's handSwingProgress curve.
     */
    private float computeSwingProgress(long nowNs, long startNs, double durSec) {
        if (startNs <= 0L) return 0f;
        double elapsed = (nowNs - startNs) * 1e-9;
        if (elapsed < 0.0 || elapsed >= durSec) return 0f;
        return (float) (elapsed / durSec);
    }

    /**
     * Exact vanilla HeldItemRenderer.renderArmHoldingItem (method_3219) transform!
     * Keeps both hands cleanly separated on left & right with authentic Minecraft arm geometry.
     */
    private void renderVanillaArm(class_1007 renderer, class_4587 matrices, class_4597.class_4598 consumers,
                                  int light, class_746 player, boolean isLeft, float swingProgress) {
        float f = isLeft ? -1.0f : 1.0f;
        float g = class_3532.method_15355(swingProgress);
        float h = -0.3f * class_3532.method_15374(g * (float) Math.PI);
        float j =  0.4f * class_3532.method_15374(g * ((float) Math.PI * 2.0f));
        float k = -0.4f * class_3532.method_15374(swingProgress * (float) Math.PI);

        matrices.method_22903();
        // Pull X slightly inward (0.58f vs vanilla 0.64f) so BOTH hands fit nicely in 3:4 vertical video!
        matrices.method_46416(f * (h + 0.58f), j - 0.58f, k - 0.72f);
        matrices.method_22907(class_7833.field_40716.rotationDegrees(f * 45.0f));

        float l = class_3532.method_15374(swingProgress * swingProgress * (float) Math.PI);
        float m = class_3532.method_15374(g * (float) Math.PI);
        matrices.method_22907(class_7833.field_40716.rotationDegrees(f * m * 70.0f));
        matrices.method_22907(class_7833.field_40718.rotationDegrees(f * l * -20.0f));

        // Exact vanilla entity-model space alignment
        matrices.method_46416(f * -1.0f, 3.6f, 3.5f);
        matrices.method_22907(class_7833.field_40718.rotationDegrees(f * 120.0f));
        matrices.method_22907(class_7833.field_40714.rotationDegrees(200.0f));
        matrices.method_22907(class_7833.field_40716.rotationDegrees(f * -135.0f));
        matrices.method_46416(f * 5.6f, 0.0f, 0.0f);

        if (isLeft) {
            renderer.method_4221(matrices, consumers, light, player);
        } else {
            renderer.method_4220(matrices, consumers, light, player);
        }
        matrices.method_22909();
    }
}
