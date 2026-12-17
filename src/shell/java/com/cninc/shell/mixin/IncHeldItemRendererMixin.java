package com.cninc.shell.mixin;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHotEngine;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_746;
import net.minecraft.class_759;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts first-person HeldItemRenderer.renderItem to draw BOTH Left and Right hands
 * punching alternately (left-right-left-right Ora-Ora!).
 */
@Mixin(class_759.class)
public class IncHeldItemRendererMixin {
    @Inject(method = "method_22976", at = @At("HEAD"), cancellable = true)
    private void cninc$renderDualHands(float tickDelta, class_4587 matrices,
                                       class_4597.class_4598 vertexConsumers,
                                       class_746 player, int light, CallbackInfo ci) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        IncHotEngine e = IncBridge.getEngine();
        if (e != null && e.renderDualHandsFirstPerson(tickDelta, matrices, vertexConsumers, player, light)) {
            ci.cancel();
        }
    }
}
