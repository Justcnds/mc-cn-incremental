package com.cninc.shell.mixin;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_1297;
import net.minecraft.class_1439;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes Mini Iron Golems ("小铁傀儡") completely non-targetable by crosshair raycasts
 * so they NEVER block the player's left-click on blocks behind them!
 */
@Mixin(class_1297.class)
public abstract class IncEntityRaycastMixin {
    @Inject(method = "method_5863", at = @At("HEAD"), cancellable = true)
    private void cninc$passThroughMiniIronGolem(CallbackInfoReturnable<Boolean> cir) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        Object self = this;
        if (self instanceof class_1439 golem
                && golem.method_5797() != null
                && golem.method_5797().getString().contains("铁傀儡")) {
            cir.setReturnValue(false);
        }
    }
}
