package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.Settings;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityMinecartChest.class)
public abstract class MixinEntityMinecartChest {

    @Inject(method = "killMinecart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityMinecartChest;dropItemWithOffset(Lnet/minecraft/item/Item;IF)Lnet/minecraft/entity/item/EntityItem;"), cancellable = true)
    private void sisyphus$dropWhole(DamageSource source, CallbackInfo ci) {
        if (Settings.gameplay.minecarts.enableWholeDrops && ((Object) this).getClass() == EntityMinecartChest.class) {
            ci.cancel();
        }
    }
}
