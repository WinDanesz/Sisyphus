package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.mixin.minecraft.inventory.AccessorContainerMerchant;
import io.netty.buffer.ByteBuf;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.List;

/** <b>[Server -> Client]</b> */
@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class PacketTradeWildcards implements IMessageHandler<PacketTradeWildcards.Message, IMessage> {

    public static final int FIRST_COST = 1;
    public static final int SECOND_COST = 2;

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isClient()) {
            SisyphusBackport.proxy.handleTradeWildcardsPacket(message);
        }
        return null;
    }

    // Lowest, so the offers are counted after other mods have removed theirs, as Wizardry does with imbuement books
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getContainer() instanceof ContainerMerchant && event.getEntityPlayer() instanceof EntityPlayerMP) {
            send((EntityPlayerMP) event.getEntityPlayer(), (ContainerMerchant) event.getContainer());
        }
    }

    // The trade list packet loses wildcard metadata (Wizardry sends it as 0), so the client is told which prices take any metadata
    public static void send(EntityPlayerMP player, ContainerMerchant container) {
        if (player instanceof FakePlayer) {
            return;
        }
        // Sent even without wildcards, as window ids are reused
        ModPacketHandler.net.sendTo(new Message(container.windowId, flags(((AccessorContainerMerchant) container).sisyphus$getMerchant().getRecipes(player))),
                player);
    }

    public static byte[] flags(MerchantRecipeList recipes) {
        int size = recipes == null ? 0 : Math.min(255, recipes.size());
        byte[] flags = new byte[size];
        for (int i = 0; i < size; i++) {
            MerchantRecipe recipe = recipes.get(i);
            if (recipe.getItemToBuy().getMetadata() == OreDictionary.WILDCARD_VALUE) {
                flags[i] |= FIRST_COST;
            }
            if (recipe.hasSecondItemToBuy() && recipe.getSecondItemToBuy().getMetadata() == OreDictionary.WILDCARD_VALUE) {
                flags[i] |= SECOND_COST;
            }
        }
        return flags;
    }

    // What a wildcard price stands for: the item's variants in the creative menu, as JEI finds them
    public static List<ItemStack> variants(Item item) {
        NonNullList<ItemStack> found = NonNullList.create();
        for (CreativeTabs tab : item.getCreativeTabs()) {
            if (tab != null) {
                item.getSubItems(tab, found);
            }
        }
        List<ItemStack> variants = new ArrayList<>();
        for (ItemStack stack : found) {
            if (stack.getItem() == item && variants.stream().noneMatch(variant -> ItemStack.areItemStacksEqual(variant, stack))) {
                variants.add(stack);
            }
        }
        return variants;
    }

    public static class Message implements IMessage {

        public int windowId;
        public byte[] flags = new byte[0];

        public Message() {
        }

        public Message(int windowId, byte[] flags) {
            this.windowId = windowId;
            this.flags = flags;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.windowId = buf.readInt();
            this.flags = new byte[buf.readUnsignedByte()];
            buf.readBytes(this.flags);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.windowId);
            buf.writeByte(this.flags.length);
            buf.writeBytes(this.flags);
        }
    }
}
