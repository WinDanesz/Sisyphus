package com.windanesz.sisyphus.mixin.minecraft.inventory;

import net.minecraft.entity.IMerchant;
import net.minecraft.inventory.ContainerMerchant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ContainerMerchant.class)
public interface AccessorContainerMerchant {

    @Accessor("merchant")
    IMerchant sisyphus$getMerchant();
}
