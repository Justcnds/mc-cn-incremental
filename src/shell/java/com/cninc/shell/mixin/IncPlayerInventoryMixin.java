package com.cninc.shell.mixin;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_1661;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps mouse-wheel scrolling locked within the 5 active Trinket hotbar slots (0..4).
 */
@Mixin(class_1661.class)
public abstract class IncPlayerInventoryMixin {
    @Shadow public int field_7545;

    @Inject(method = "method_7373", at = @At("TAIL"))
    private void cninc$clampHotbarScroll(double scrollAmount, CallbackInfo ci) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        if (this.field_7545 >= 5) {
            this.field_7545 = (scrollAmount > 0) ? 4 : 0;
        } else if (this.field_7545 < 0) {
            this.field_7545 = 4;
        }
    }
}
