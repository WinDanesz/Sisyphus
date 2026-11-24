package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * <b>[Server -> Client]</b> Whether the player is in an ice cave, for the blue fog. Only the server knows the seed the zones come from.
 */
public class PacketIceCaveFog implements IMessageHandler<PacketIceCaveFog.Message, IMessage> {

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isClient()) {
            SisyphusBackport.proxy.handleIceCaveFogPacket(message);
        }
        return null;
    }

    public static class Message implements IMessage {

        public boolean inside;

        public Message() {
        }

        public Message(boolean inside) {
            this.inside = inside;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.inside = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.inside);
        }
    }
}
