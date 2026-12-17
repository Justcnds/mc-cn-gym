package com.cngym.shell.mixin;

import com.cngym.shell.GymBridge;
import com.cngym.shell.GymHotEngine;
import com.cngym.shell.GymHubCompat;
import net.minecraft.class_4587;
import net.minecraft.class_630;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EMF / Fresh Animations (FA+Player) compatibility hook!
 * EMF evaluates .jem animations AFTER PlayerEntityModel.setAngles(), right before ModelPart.rotate().
 * Injecting at HEAD of ModelPart.rotate() ensures our Dumbbell lifting pose & arm bulk-up
 * apply cleanly on top of EMF + FA+Player without conflicting with normal animations!
 */
@Mixin(class_630.class)
public abstract class GymModelPartMixin {
    @Inject(method = "method_22703", at = @At("HEAD"))
    private void cngym$overrideAfterEmf(class_4587 matrices, CallbackInfo ci) {
        if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return;
        GymHotEngine e = GymBridge.getEngine();
        if (e != null) {
            e.onBeforeModelPartRotate((class_630) (Object) this);
        }
    }
}
