package com.windanesz.sisyphus.mixin.minecraft.inventory;

import com.windanesz.sisyphus.item.ItemBundle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Container.class)
public abstract class MixinContainer {

    @Shadow
    private int dragEvent;

    @Inject(method = "slotClick", at = @At("HEAD"), cancellable = true)
    private void sisyphus$clickBundle(int slotId, int dragType, ClickType clickType, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        if (this.dragEvent == 0) {
            ItemStack result = ItemBundle.onSlotClick((Container) (Object) this, slotId, dragType, clickType, player);
            if (result != null) {
                cir.setReturnValue(result);
            }
        }
    }
}
