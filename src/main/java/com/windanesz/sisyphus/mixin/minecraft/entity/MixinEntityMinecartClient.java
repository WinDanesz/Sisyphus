package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.util.MinecartMovement;
import net.minecraft.entity.item.EntityMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityMinecart.class)
public abstract class MixinEntityMinecartClient {

    @Inject(method = "setPositionAndRotationDirect", at = @At("HEAD"), cancellable = true)
    private void sisyphus$ignoreTracker(double x, double y, double z, float yaw, float pitch, int increments, boolean teleport, CallbackInfo ci) {
        if (MinecartMovement.of((EntityMinecart) (Object) this) != null) {
            ci.cancel();
        }
    }
}
