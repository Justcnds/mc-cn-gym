package com.cngym.shell.mixin;

import com.cngym.shell.GymBridge;
import com.cngym.shell.GymHotEngine;
import com.cngym.shell.GymHubCompat;
import net.minecraft.class_1297;
import net.minecraft.class_1922;
import net.minecraft.class_3532;
import net.minecraft.class_4184;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Smoothly swings the camera from First-Person into a Front-Facing Third-Person ("第二人称正面")
 * cinematic workout angle when lifting a placed Dumbbell!
 */
@Mixin(class_4184.class)
public abstract class GymCameraMixin {
    @Shadow private boolean field_18719; // thirdPerson
    @Shadow protected abstract void method_19325(float yaw, float pitch);
    @Shadow protected abstract void method_19327(double x, double y, double z);

    @Inject(method = "method_19321", at = @At("TAIL"))
    private void cngym$applyWorkoutFrontCamera(class_1922 area, class_1297 focusedEntity,
                                               boolean thirdPerson, boolean inverseView,
                                               float tickDelta, CallbackInfo ci) {
        if (!GymHubCompat.isEnabled(GymBridge.MOD_ID) || focusedEntity == null) return;
        GymHotEngine e = GymBridge.getEngine();
        if (e == null) return;
        double[] cam = e.computeCinematicCamera(focusedEntity, tickDelta);
        if (cam != null && cam.length >= 5) {
            this.field_18719 = true; // Ensure player's own 3D body renders in front of camera!
            this.method_19327(cam[0], cam[1], cam[2]);
            this.method_19325((float) cam[3], (float) cam[4]);
        }
    }
}
