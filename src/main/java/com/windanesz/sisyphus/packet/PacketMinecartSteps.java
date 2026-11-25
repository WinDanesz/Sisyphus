package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.util.MinecartMovement;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/** <b>[Server -> Client]</b> */
public class PacketMinecartSteps implements IMessageHandler<PacketMinecartSteps.Message, IMessage> {

    @Override
    public IMessage onMessage(Message message, MessageContext ctx) {
        if (ctx.side.isClient()) {
            SisyphusBackport.proxy.handleMinecartStepsPacket(message);
        }
        return null;
    }

    public static class Message implements IMessage {

        public int entityId;
        public List<MinecartMovement.Step> steps = new ArrayList<>();

        public Message() {
        }

        public Message(int entityId, List<MinecartMovement.Step> steps) {
            this.entityId = entityId;
            this.steps = steps;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entityId = buf.readInt();
            int count = buf.readUnsignedShort();
            this.steps = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                this.steps.add(MinecartMovement.Step.read(buf));
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entityId);
            int count = Math.min(this.steps.size(), 65535);
            buf.writeShort(count);
            for (int i = 0; i < count; i++) {
                this.steps.get(i).write(buf);
            }
        }
    }
}
