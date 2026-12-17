package com.cninc.shell.mixin;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_1542;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blocks picking up non-trinket junk items into the player's inventory while Incremental World is enabled!
 */
@Mixin(class_1542.class)
public abstract class IncItemPickupMixin {
    @Shadow public abstract class_1799 method_6983();

    @Inject(method = "method_5694", at = @At("HEAD"), cancellable = true)
    private void cninc$blockJunkPickup(class_1657 player, CallbackInfo ci) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        class_1799 stack = this.method_6983();
        if (stack != null && !stack.method_7960() && !IncBridge.isTrinketItem(stack.method_7909())) {
            ci.cancel();
        }
    }
}
