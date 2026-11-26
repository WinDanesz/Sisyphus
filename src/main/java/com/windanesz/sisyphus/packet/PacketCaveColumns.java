package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.worldgen.cave.CaveColumns;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * <b>[Server -> Client]</b>
 */
public class PacketCaveColumns implements IMessageHandler<PacketCaveColumns.Message, IMessage> {

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isClient()) {
            SisyphusBackport.proxy.handleCaveColumnsPacket(message);
        }
        return null;
    }

    public static class Message implements IMessage {

        public int chunkX;
        public int chunkZ;
        public CaveColumns columns;

        public Message() {
        }

        public Message(int chunkX, int chunkZ, CaveColumns columns) {
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.columns = columns;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.chunkX = buf.readInt();
            this.chunkZ = buf.readInt();
            this.columns = CaveColumns.read(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.chunkX);
            buf.writeInt(this.chunkZ);
            this.columns.write(buf);
        }
    }
}
