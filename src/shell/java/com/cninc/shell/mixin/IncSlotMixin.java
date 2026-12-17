package com.cninc.shell.mixin;

import com.cninc.shell.IncBridge;
import com.cninc.shell.IncHubCompat;
import net.minecraft.class_1263;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Turns the player's 9-slot hotbar into 5 active Trinket-only slots in Inventory / Container screens:
 * - Hotbar slots 5..8 are disabled (hidden & unclickable)
 * - Hotbar slots 0..4 only accept Incremental World Trinkets!
 */
@Mixin(class_1735.class)
public abstract class IncSlotMixin {
    @Shadow @Final public class_1263 field_7871;
    @Shadow @Final private int field_7875;

    @Inject(method = "method_7682", at = @At("HEAD"), cancellable = true)
    private void cninc$hideExtraHotbarSlots(CallbackInfoReturnable<Boolean> cir) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        if (this.field_7871 instanceof class_1661 && this.field_7875 >= 5 && this.field_7875 <= 8) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "method_7680", at = @At("HEAD"), cancellable = true)
    private void cninc$onlyAllowTrinketsInHotbar(class_1799 stack, CallbackInfoReturnable<Boolean> cir) {
        if (!IncHubCompat.isEnabled(IncBridge.MOD_ID)) return;
        if (this.field_7871 instanceof class_1661 && this.field_7875 >= 0 && this.field_7875 <= 8) {
            if (this.field_7875 >= 5) {
                cir.setReturnValue(false);
            } else if (stack != null && !stack.method_7960() && !IncBridge.isTrinketItem(stack.method_7909())) {
                cir.setReturnValue(false);
            }
        }
    }
}
