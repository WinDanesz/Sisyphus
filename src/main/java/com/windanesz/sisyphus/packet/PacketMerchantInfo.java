package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** <b>[Server -> Client]</b> */
public class PacketMerchantInfo implements IMessageHandler<PacketMerchantInfo.Message, IMessage> {

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isClient()) {
            SisyphusBackport.proxy.handleMerchantInfoPacket(message);
        }
        return null;
    }

    public static class Message implements IMessage {

        public int windowId;
        public int level;
        public int xp;
        public boolean showProgressBar;
        public boolean canRestock;
        public int[] baseCounts = new int[0];
        public int[] offerXp = new int[0];

        public Message() {
        }

        public Message(int windowId, int level, int xp, boolean showProgressBar, boolean canRestock, int[] baseCounts, int[] offerXp) {
            this.windowId = windowId;
            this.level = level;
            this.xp = xp;
            this.showProgressBar = showProgressBar;
            this.canRestock = canRestock;
            this.baseCounts = baseCounts;
            this.offerXp = offerXp;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.windowId = buf.readInt();
            this.level = buf.readByte();
            this.xp = buf.readInt();
            this.showProgressBar = buf.readBoolean();
            this.canRestock = buf.readBoolean();
            int size = buf.readUnsignedByte();
            this.baseCounts = new int[size];
            this.offerXp = new int[size];
            for (int i = 0; i < size; i++) {
                this.baseCounts[i] = buf.readShort();
                this.offerXp[i] = buf.readShort();
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.windowId);
            buf.writeByte(this.level);
            buf.writeInt(this.xp);
            buf.writeBoolean(this.showProgressBar);
            buf.writeBoolean(this.canRestock);
            // MC|TrList sends at most 255 offers too
            int size = Math.min(255, this.baseCounts.length);
            buf.writeByte(size);
            for (int i = 0; i < size; i++) {
                buf.writeShort(this.baseCounts[i]);
                buf.writeShort(this.offerXp[i]);
            }
        }
    }
}
