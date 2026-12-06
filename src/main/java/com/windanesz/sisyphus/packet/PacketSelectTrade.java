package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.mixin.minecraft.inventory.AccessorContainer;
import com.windanesz.sisyphus.mixin.minecraft.inventory.AccessorContainerMerchant;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.InventoryMerchant;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.oredict.OreDictionary;

/** <b>[Client -> Server]</b> */
public class PacketSelectTrade implements IMessageHandler<PacketSelectTrade.Message, IMessage> {

    private static final int FIRST_INVENTORY_SLOT = 3;
    private static final int END_INVENTORY_SLOT = 39;

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isServer()) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof ContainerMerchant) {
                    ContainerMerchant container = (ContainerMerchant) player.openContainer;
                    container.setCurrentRecipeIndex(message.index);
                    moveItems(container, player, message.index);
                }
            });
        }
        return null;
    }

    public static void moveItems(ContainerMerchant container, EntityPlayer player, int index) {
        MerchantRecipeList recipes = ((AccessorContainerMerchant) container).sisyphus$getMerchant().getRecipes(player);
        if (recipes == null || index < 0 || index >= recipes.size()) {
            return;
        }
        InventoryMerchant payment = container.getMerchantInventory();
        AccessorContainer merger = (AccessorContainer) container;
        for (int slot = 0; slot < 2; slot++) {
            ItemStack old = payment.getStackInSlot(slot);
            if (!old.isEmpty()) {
                if (!merger.sisyphus$mergeItemStack(old, FIRST_INVENTORY_SLOT, END_INVENTORY_SLOT, true)) {
                    return;
                }
                payment.setInventorySlotContents(slot, old);
            }
        }
        if (payment.getStackInSlot(0).isEmpty() && payment.getStackInSlot(1).isEmpty()) {
            MerchantRecipe recipe = recipes.get(index);
            fillPayment(container, payment, 0, recipe.getItemToBuy());
            if (recipe.hasSecondItemToBuy()) {
                fillPayment(container, payment, 1, recipe.getSecondItemToBuy());
            }
        }
    }

    private static void fillPayment(ContainerMerchant container, InventoryMerchant payment, int paymentSlot, ItemStack cost) {
        for (int i = FIRST_INVENTORY_SLOT; i < END_INVENTORY_SLOT; i++) {
            ItemStack stack = container.getSlot(i).getStack();
            if (stack.isEmpty() || !matchesCost(stack, cost)) {
                continue;
            }
            ItemStack current = payment.getStackInSlot(paymentSlot);
            if (current.isEmpty() || ItemStack.areItemsEqual(stack, current) && ItemStack.areItemStackTagsEqual(stack, current)) {
                int max = stack.getMaxStackSize();
                int move = Math.min(max - current.getCount(), stack.getCount());
                ItemStack moved = stack.copy();
                moved.setCount(current.getCount() + move);
                stack.shrink(move);
                container.getSlot(i).onSlotChanged();
                payment.setInventorySlotContents(paymentSlot, moved);
                if (moved.getCount() >= max) {
                    break;
                }
            }
        }
    }

    // MerchantRecipeList.areItemStacksExactlyEqual, which is private, with wildcard metadata as in Wizardry's wizard trades
    private static boolean matchesCost(ItemStack stack, ItemStack cost) {
        boolean sameItem = cost.getMetadata() == OreDictionary.WILDCARD_VALUE ? stack.getItem() == cost.getItem() : ItemStack.areItemsEqual(stack, cost);
        return sameItem
                && (!cost.hasTagCompound() || stack.hasTagCompound() && NBTUtil.areNBTEquals(cost.getTagCompound(), stack.getTagCompound(), false));
    }

    public static class Message implements IMessage {

        public int index;

        public Message() {
        }

        public Message(int index) {
            this.index = index;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.index = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.index);
        }
    }
}
