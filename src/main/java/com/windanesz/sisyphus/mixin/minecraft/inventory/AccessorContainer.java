package com.windanesz.sisyphus.mixin.minecraft.inventory;

import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Container.class)
public interface AccessorContainer {

    @Invoker("mergeItemStack")
    boolean sisyphus$mergeItemStack(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection);
}
