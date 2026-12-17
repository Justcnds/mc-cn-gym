package com.cngym.shell.mixin;

import com.cngym.shell.GymBridge;
import com.cngym.shell.GymHotEngine;
import com.cngym.shell.GymHubCompat;
import net.minecraft.class_1309;
import net.minecraft.class_591;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scales player arms thicker as Strength Level grows AND drives live Dumbbell curling animation
 * in Third-Person / Front-Facing Workout view!
 */
@Mixin(class_591.class)
public abstract class GymPlayerModelMixin<T extends class_1309> {
    @Inject(method = "method_17087", at = @At("TAIL"))
    private void cngym$applyArmBulkAndCurl(T entity, float limbAngle, float limbDistance,
                                           float animationProgress, float headYaw, float headPitch,
                                           CallbackInfo ci) {
        if (!GymHubCompat.isEnabled(GymBridge.MOD_ID)) return;
        GymHotEngine e = GymBridge.getEngine();
        if (e != null) {
            e.applyPlayerModelPose((class_591<?>) (Object) this, entity);
        }
    }
}
