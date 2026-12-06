package com.windanesz.sisyphus;

import com.windanesz.sisyphus.packet.PacketFreezeSync;
import com.windanesz.sisyphus.packet.PacketHangingSignEditor;
import com.windanesz.sisyphus.packet.PacketMerchantInfo;
import com.windanesz.sisyphus.packet.PacketTradeWildcards;
import com.windanesz.sisyphus.packet.PacketVillagerAppearance;
import com.windanesz.sisyphus.packet.PacketMinecartSteps;
import com.windanesz.sisyphus.packet.PacketServerSettings;
import net.minecraft.world.World;

public class CommonProxy {

    public void construct() {
    }

    public void registerRenderers() {
    }

    public void registerParticles() {
    }

    public void init() {
    }

    public void spawnCherryPetal(World world, double x, double y, double z) {
    }

    public void handleServerSettingsPacket(PacketServerSettings.Message message) {
    }

    public void handleHangingSignEditorPacket(PacketHangingSignEditor.Message message) {
    }

    public void handleFreezeSyncPacket(PacketFreezeSync.Message message) {
    }

    public void handleMinecartStepsPacket(PacketMinecartSteps.Message message) {
    }

    public void handleMerchantInfoPacket(PacketMerchantInfo.Message message) {
    }

    public void handleVillagerAppearancePacket(PacketVillagerAppearance.Message message) {
    }

    public void handleTradeWildcardsPacket(PacketTradeWildcards.Message message) {
    }
}
