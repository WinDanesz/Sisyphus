package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.item.ItemBundle;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** <b>[Client -> Server]</b> */
public class PacketBundleSelect implements IMessageHandler<PacketBundleSelect.Message, IMessage> {

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isServer()) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                Container container = player.openContainer;
                if (container.windowId == message.windowId && message.slot >= 0 && message.slot < container.inventorySlots.size()) {
                    ItemStack stack = container.getSlot(message.slot).getStack();
                    if (ItemBundle.isBundle(stack)) {
                        ItemBundle.toggleSelected(stack, message.index);
                    }
                }
            });
        }
        return null;
    }

    public static class Message implements IMessage {

        public int windowId;
        public int slot;
        public int index;

        public Message() {
        }

        public Message(int windowId, int slot, int index) {
            this.windowId = windowId;
            this.slot = slot;
            this.index = index;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.windowId = buf.readInt();
            this.slot = buf.readInt();
            this.index = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.windowId);
            buf.writeInt(this.slot);
            buf.writeInt(this.index);
        }
    }
}
