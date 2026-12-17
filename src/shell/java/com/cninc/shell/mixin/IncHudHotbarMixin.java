package com.cninc.shell.mixin;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_329;
import net.minecraft.class_332;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the vanilla 9-slot hotbar HUD with our sleek 5-slot pixel-art Trinket Bar!
 */
@Mixin(class_329.class)
public abstract class IncHudHotbarMixin {
    private static final class_2960 TEX_HOTBAR_5     = new class_2960(IncBridge.MOD_ID, "textures/gui/hotbar_5.png");
    private static final class_2960 TEX_HOTBAR_5_SEL = new class_2960(IncBridge.MOD_ID, "textures/gui/hotbar_5_sel.png");

    @Inject(method = "method_1759", at = @At("HEAD"), cancellable = true)
    private void cninc$renderFiveSlotTrinketBar(float tickDelta, class_332 ctx, CallbackInfo ci) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        class_310 mc = class_310.method_1551();
        if (mc == null || mc.field_1724 == null) return;
        class_746 player = mc.field_1724;
        if (player.method_7325()) return; // spectator keeps vanilla

        ci.cancel();

        int sw = mc.method_22683().method_4486();
        int sh = mc.method_22683().method_4502();
        int barW = 114;
        int barH = 26;
        int x0 = (sw - barW) / 2;
        int y0 = sh - barH - 4;

        // Ornate 5-slot pixel-art Trinket Bar background
        ctx.method_25290(TEX_HOTBAR_5, x0, y0, 0f, 0f, barW, barH, barW, barH);

        // Clamp selected slot to 0..4
        int sel = player.method_31548().field_7545;
        if (sel < 0 || sel >= 5) {
            sel = Math.floorMod(sel, 5);
            player.method_31548().field_7545 = sel;
        }

        // Draw the 5 active Trinket slots (0..4)
        for (int i = 0; i < 5; i++) {
            int slotX = x0 + 6 + i * 21;
            int slotY = y0 + 5;
            class_1799 stack = player.method_31548().method_5438(i);
            if (!stack.method_7960()) {
                ctx.method_51427(stack, slotX, slotY);
                if (mc.field_1772 != null) {
                    ctx.method_51431(mc.field_1772, stack, slotX, slotY);
                }
            }
        }

        // Glowing golden selection frame on active slot
        ctx.method_25290(TEX_HOTBAR_5_SEL, x0 + 3 + sel * 21, y0 + 2, 0f, 0f, 22, 22, 22, 22);
    }

    @Inject(method = "method_1760", at = @At("HEAD"), cancellable = true)
    private void cninc$hideStatusBars(class_332 ctx, CallbackInfo ci) {
        if (IncHubCompat.isEnabled(IncBridge.MOD_ID)) {
            ci.cancel();
        }
    }

    @Inject(method = "method_1754", at = @At("HEAD"), cancellable = true)
    private void cninc$hideXpBar(class_332 ctx, int x, CallbackInfo ci) {
        if (IncHubCompat.isEnabled(IncBridge.MOD_ID)) {
            ci.cancel();
        }
    }
}
