package com.windanesz.sisyphus.mixin.minecraft.world;

import com.windanesz.sisyphus.packet.ServerSettings;
import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldProvider.class)
public abstract class MixinWorldProvider {

    @Shadow(remap = false)
    public abstract int getDimension();

    // The sky turns dark below the horizon, which vanilla puts at the sea level of 63
    @Inject(method = "getHorizon", at = @At("RETURN"), cancellable = true, remap = false)
    private void sisyphus$raiseHorizon(CallbackInfoReturnable<Double> cir) {
        if (this.getDimension() == 0 && ServerSettings.terrainShift() > 0) {
            cir.setReturnValue(cir.getReturnValue() + ServerSettings.terrainShift());
        }
    }

    // Vanilla clouds at 128 would cut through the raised land
    @Inject(method = "getCloudHeight", at = @At("RETURN"), cancellable = true)
    private void sisyphus$raiseClouds(CallbackInfoReturnable<Float> cir) {
        if (this.getDimension() == 0 && ServerSettings.terrainShift() > 0) {
            cir.setReturnValue(cir.getReturnValue() + ServerSettings.terrainShift());
        }
    }
}
