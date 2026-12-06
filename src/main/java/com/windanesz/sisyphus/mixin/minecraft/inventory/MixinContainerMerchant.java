package com.windanesz.sisyphus.mixin.minecraft.inventory;

import com.windanesz.sisyphus.Settings;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ContainerMerchant.class)
public abstract class MixinContainerMerchant {

    @Redirect(method = "onContainerClosed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/EntityPlayer;dropItem(Lnet/minecraft/item/ItemStack;Z)Lnet/minecraft/entity/item/EntityItem;"))
    private EntityItem sisyphus$returnPayment(EntityPlayer player, ItemStack stack, boolean unused) {
        boolean connected = !(player instanceof EntityPlayerMP) || !((EntityPlayerMP) player).hasDisconnected();
        if (Settings.gameplay.villagers.enableTradingScreen && player.isEntityAlive() && connected) {
            player.inventory.placeItemBackInInventory(player.world, stack);
            return null;
        }
        return player.dropItem(stack, unused);
    }
}
