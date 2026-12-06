package com.windanesz.sisyphus.mixin.minecraft.client;

import com.windanesz.sisyphus.client.gui.GuiTrading;
import net.minecraft.client.gui.GuiMerchant;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.village.MerchantRecipeList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiMerchant.class)
public abstract class MixinGuiMerchant {

    // GuiTrading draws every trade itself, so the old one-trade preview is skipped
    @Redirect(method = "drawScreen", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/IMerchant;getRecipes(Lnet/minecraft/entity/player/EntityPlayer;)Lnet/minecraft/village/MerchantRecipeList;"))
    private MerchantRecipeList sisyphus$hidePreview(IMerchant merchant, EntityPlayer player) {
        return (Object) this instanceof GuiTrading ? null : merchant.getRecipes(player);
    }
}
