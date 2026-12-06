package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.mixin.minecraft.inventory.AccessorContainer;
import com.windanesz.sisyphus.mixin.minecraft.inventory.AccessorContainerMerchant;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.inventory.InventoryMerchant;
import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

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
                    // The client fills in the payment from its own copy of the trades, which mods don't always send as they are
                    player.sendContainerToPlayer(container);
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
            fillPayment(container, recipes, index, payment, 0);
            if (recipe.hasSecondItemToBuy()) {
                fillPayment(container, recipes, index, payment, 1);
            }
        }
    }

    private static void fillPayment(ContainerMerchant container, MerchantRecipeList recipes, int index, InventoryMerchant payment, int paymentSlot) {
        for (int i = FIRST_INVENTORY_SLOT; i < END_INVENTORY_SLOT; i++) {
            ItemStack stack = container.getSlot(i).getStack();
            if (stack.isEmpty() || !matchesCost(recipes, index, paymentSlot, stack)) {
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

    // Asks the trade list itself, since mods change what a trade accepts by overriding canRecipeBeUsed (Wizardry's wildcard metadata)
    private static boolean matchesCost(MerchantRecipeList recipes, int index, int paymentSlot, ItemStack stack) {
        MerchantRecipe recipe = recipes.get(index);
        ItemStack first = paymentSlot == 0 ? withCount(stack, recipe.getItemToBuy()) : recipe.getItemToBuy().copy();
        ItemStack second = !recipe.hasSecondItemToBuy() ? ItemStack.EMPTY
                : paymentSlot == 1 ? withCount(stack, recipe.getSecondItemToBuy()) : recipe.getSecondItemToBuy().copy();
        MerchantRecipe used = recipes.canRecipeBeUsed(first, second, index);
        // At index 0, vanilla searches every trade instead
        return used != null && (index > 0 || used == recipe);
    }

    private static ItemStack withCount(ItemStack stack, ItemStack cost) {
        ItemStack copy = stack.copy();
        copy.setCount(cost.getCount());
        return copy;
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
