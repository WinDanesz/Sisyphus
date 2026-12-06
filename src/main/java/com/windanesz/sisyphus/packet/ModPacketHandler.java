package com.windanesz.sisyphus.packet;

import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class ModPacketHandler {

    public static SimpleNetworkWrapper net;

    private static int nextPacketId = 0;

    private ModPacketHandler() {
    } // no instances

    public static void initPackets() {
        net = NetworkRegistry.INSTANCE.newSimpleChannel(SisyphusBackport.MODID.toUpperCase());
        registerMessage(PacketServerSettings.class, PacketServerSettings.Message.class);
        registerMessage(PacketHangingSignEditor.class, PacketHangingSignEditor.Message.class);
        registerMessage(PacketFreezeSync.class, PacketFreezeSync.Message.class);
        registerMessage(PacketMinecartSteps.class, PacketMinecartSteps.Message.class);
        registerMessage(PacketBundleSelect.class, PacketBundleSelect.Message.class);
        registerMessage(PacketSelectTrade.class, PacketSelectTrade.Message.class);
        registerMessage(PacketMerchantInfo.class, PacketMerchantInfo.Message.class);
        registerMessage(PacketVillagerAppearance.class, PacketVillagerAppearance.Message.class);
        registerMessage(PacketTradeWildcards.class, PacketTradeWildcards.Message.class);
    }

    private static <REQ extends IMessage, REPLY extends IMessage> void registerMessage(Class<? extends IMessageHandler<REQ, REPLY>> packet, Class<REQ> message) {
        net.registerMessage(packet, message, nextPacketId, Side.CLIENT);
        net.registerMessage(packet, message, nextPacketId, Side.SERVER);
        nextPacketId++;
    }
}
