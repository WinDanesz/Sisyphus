package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.item.ItemBundle;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityItem.class)
public abstract class MixinEntityItem {

    @Inject(method = "attackEntityFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityItem;setDead()V"))
    private void sisyphus$dropBundleContents(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ItemBundle.onItemEntityDestroyed((EntityItem) (Object) this);
    }
}
