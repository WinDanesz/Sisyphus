package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.Settings;
import net.minecraft.entity.item.EntityMinecartHopper;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityMinecartHopper.class)
public abstract class MixinEntityMinecartHopper {

    @Inject(method = "killMinecart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityMinecartHopper;dropItemWithOffset(Lnet/minecraft/item/Item;IF)Lnet/minecraft/entity/item/EntityItem;"), cancellable = true)
    private void sisyphus$dropWhole(DamageSource source, CallbackInfo ci) {
        if (Settings.gameplay.minecarts.enableWholeDrops && ((Object) this).getClass() == EntityMinecartHopper.class) {
            ci.cancel();
        }
    }
}
