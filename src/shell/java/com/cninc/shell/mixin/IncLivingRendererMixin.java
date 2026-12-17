package com.cninc.shell.mixin;

import net.minecraft.class_1309;
import net.minecraft.class_1439;
import net.minecraft.class_4587;
import net.minecraft.class_922;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Proportionally scales our mini Iron Golem ("小铁傀儡") down to 0.38x of vanilla Iron Golem size!
 */
@Mixin(class_922.class)
public abstract class IncLivingRendererMixin<T extends class_1309> {
    @Inject(method = "method_4042", at = @At("TAIL"))
    private void cninc$scaleMiniIronGolem(T entity, class_4587 matrices, float tickDelta, CallbackInfo ci) {
        if (entity instanceof class_1439
                && entity.method_5797() != null
                && entity.method_5797().getString().contains("铁傀儡")) {
            matrices.method_22905(0.38f, 0.38f, 0.38f);
        }
    }
}
