package com.cninc.shell.mixin;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHotEngine;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_636;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts vanilla block breaking on the client so blocks use Incremental World's HP system,
 * single-click punches once, and holding left-click auto-punches with left/right alternating hands!
 */
@Mixin(class_636.class)
public class IncAttackBlockMixin {
    @Inject(method = "method_2910", at = @At("HEAD"), cancellable = true)
    private void cninc$onAttackBlock(class_2338 pos, class_2350 direction, CallbackInfoReturnable<Boolean> cir) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        IncHotEngine e = IncBridge.getEngine();
        if (e != null && e.onClientAttackBlock(pos, direction)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "method_2902", at = @At("HEAD"), cancellable = true)
    private void cninc$onContinueBreaking(class_2338 pos, class_2350 direction, CallbackInfoReturnable<Boolean> cir) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        IncHotEngine e = IncBridge.getEngine();
        if (e != null && e.onClientContinueBreaking(pos, direction)) {
            cir.setReturnValue(true);
        }
    }
}
