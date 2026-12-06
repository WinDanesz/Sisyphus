package com.windanesz.sisyphus.mixin.minecraft.client;

import net.minecraft.client.gui.GuiMerchant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiMerchant.class)
public interface AccessorGuiMerchant {

    @Accessor("selectedMerchantRecipe")
    void sisyphus$setSelectedMerchantRecipe(int index);
}
