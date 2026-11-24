package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * <b>[Server -> Client]</b> The freeze meter of a mob, whether it has the Freezing effect, and whether it is turning into another mob in
 * powder snow.
 */
public class PacketFreezeSync implements IMessageHandler<PacketFreezeSync.Message, IMessage> {

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isClient()) {
            SisyphusBackport.proxy.handleFreezeSyncPacket(message);
        }
        return null;
    }

    public static class Message implements IMessage {

        public int entityId;
        public int ticksFrozen;
        public boolean hasEffect;
        public boolean converting;

        public Message() {
        }

        public Message(int entityId, int ticksFrozen, boolean hasEffect, boolean converting) {
            this.entityId = entityId;
            this.ticksFrozen = ticksFrozen;
            this.hasEffect = hasEffect;
            this.converting = converting;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entityId = buf.readInt();
            this.ticksFrozen = buf.readShort();
            this.hasEffect = buf.readBoolean();
            this.converting = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entityId);
            buf.writeShort(this.ticksFrozen);
            buf.writeBoolean(this.hasEffect);
            buf.writeBoolean(this.converting);
        }
    }
}
