package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** <b>[Server -> Client]</b> */
public class PacketVillagerAppearance implements IMessageHandler<PacketVillagerAppearance.Message, IMessage> {

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isClient()) {
            SisyphusBackport.proxy.handleVillagerAppearancePacket(message);
        }
        return null;
    }

    public static class Message implements IMessage {

        public int entityId;
        public String type = "";
        // Empty for a profession from another mod
        public String job = "";
        public int level;

        public Message() {
        }

        public Message(int entityId, String type, String job, int level) {
            this.entityId = entityId;
            this.type = type;
            this.job = job;
            this.level = level;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entityId = buf.readInt();
            this.type = ByteBufUtils.readUTF8String(buf);
            this.job = ByteBufUtils.readUTF8String(buf);
            this.level = buf.readByte();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entityId);
            ByteBufUtils.writeUTF8String(buf, this.type);
            ByteBufUtils.writeUTF8String(buf, this.job);
            buf.writeByte(this.level);
        }
    }
}
