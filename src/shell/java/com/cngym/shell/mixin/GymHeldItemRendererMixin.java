package com.cngym.shell.mixin;

import com.cngym.shell.GymBridge;
import com.cngym.shell.GymHotEngine;
import com.cngym.shell.GymHubCompat;
import net.minecraft.class_4587;
import net.minecraft.class_4597;
import net.minecraft.class_746;
import net.minecraft.class_759;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scales the player's first-person empty hand visibly thicker as Strength Level rises!
 */
@Mixin(class_759.class)
public abstract class GymHeldItemRendererMixin {
    @Inject(method = "method_22976", at = @At("HEAD"), cancellable = true)
    private void cngym$bulkUpFirstPersonArm(float tickDelta, class_4587 matrices,
                                            class_4597.class_4598 consumers,
                                            class_746 player, int light, CallbackInfo ci) {
        if (!GymHubCompat.isEnabled(GymBridge.MOD_ID) || player == null) return;
        GymHotEngine e = GymBridge.getEngine();
        if (e == null) return;
        if (e.shouldHideFirstPersonHand()) {
            ci.cancel();
            return;
        }
        if (player.method_6047().method_7960()) {
            e.applyFirstPersonArmScale(matrices, player);
        }
    }
}
