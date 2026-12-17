package com.cngym.shell.mixin;

import com.cngym.shell.GymBridge;
import com.cngym.shell.GymHotEngine;
import com.cngym.shell.GymHubCompat;
import net.minecraft.class_310;
import net.minecraft.class_746;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Intercepts empty-hand left-click (air, block, OR entity!) to fire 4-stage One-Punch powers!
 */
@Mixin(class_310.class)
public abstract class GymAttackMixin {
    @Shadow public class_746 field_1724;

    @Inject(method = "method_1536", at = @At("HEAD"), cancellable = true)
    private void cngym$onEmptyHandLeftClick(CallbackInfoReturnable<Boolean> cir) {
        if (!GymHubCompat.isEnabled(GymBridge.MOD_ID) || this.field_1724 == null) return;
        GymHotEngine e = GymBridge.getEngine();
        if (e == null) return;
        if (e.isWorkoutModeActive()) {
            cir.setReturnValue(false); // In workout mode, left-click curls instead of attacking!
            return;
        }
        if (this.field_1724.method_6047().method_7960() && e.onClientEmptyHandPunch()) {
            // Still play vanilla hand swing visually while server runs our shockwave/blood-mist power!
            this.field_1724.method_6104(net.minecraft.class_1268.field_5808);
            cir.setReturnValue(true);
        }
    }
}
