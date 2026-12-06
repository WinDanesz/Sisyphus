package com.windanesz.sisyphus.entity.living;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.mixin.minecraft.entity.AccessorEntityVillager;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketVillagerAppearance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class VillagerOutfits {

    private VillagerOutfits() {
    } // no instances

    public static boolean enabled() {
        return Settings.gameplay.villagers.enableOutfits;
    }

    private static boolean isVillager(Entity entity) {
        return entity instanceof EntityVillager || entity instanceof EntityZombieVillager;
    }

    @Nullable
    private static String job(Entity entity, VillagerCapability data) {
        if (entity instanceof EntityVillager) {
            return VillagerLevels.job((EntityVillager) entity);
        }
        NBTTagCompound trades = data.getTrades();
        return VillagerLevels.job(((EntityZombieVillager) entity).getForgeProfession(), trades == null ? 0 : trades.getInteger("Career"));
    }

    @Nullable
    private static PacketVillagerAppearance.Message appearance(Entity entity) {
        VillagerCapability data = VillagerCapability.get(entity);
        if (data == null) {
            return null;
        }
        String job = job(entity, data);
        int level = data.getLevel();
        // Without levels, the badge shows how far 1.12 has unlocked its trades
        if (!VillagerLevels.enabled() && entity instanceof EntityVillager) {
            level = MathHelper.clamp(((AccessorEntityVillager) entity).sisyphus$getCareerLevel(), 1, VillagerLevels.MAX_LEVEL);
        }
        return new PacketVillagerAppearance.Message(entity.getEntityId(), VillagerLevels.typeOf(data, entity), job == null ? "" : job, level);
    }

    @SubscribeEvent
    public static void onJoinWorld(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && isVillager(event.getEntity()) && enabled()) {
            VillagerCapability data = VillagerCapability.get(event.getEntity());
            if (data != null) {
                VillagerLevels.typeOf(data, event.getEntity());
            }
        }
    }

    // Half of all children take after one of their parents
    @SubscribeEvent
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (!(event.getChild() instanceof EntityVillager) || event.getParentA() == null || event.getChild().world.isRemote || !enabled()) {
            return;
        }
        VillagerCapability data = VillagerCapability.get(event.getChild());
        if (data == null) {
            return;
        }
        Entity parent = event.getChild().getRNG().nextBoolean() || event.getParentB() == null ? event.getParentA() : event.getParentB();
        VillagerCapability parentData = VillagerCapability.get(parent);
        if (event.getChild().getRNG().nextBoolean() && parentData != null) {
            data.setType(VillagerLevels.typeOf(parentData, parent));
        } else {
            data.setType(VillagerLevels.typeOf(event.getParentA().world.getBiome(new BlockPos(event.getParentA()))));
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (isVillager(event.getTarget()) && event.getEntityPlayer() instanceof EntityPlayerMP && enabled()) {
            PacketVillagerAppearance.Message message = appearance(event.getTarget());
            if (message != null) {
                ModPacketHandler.net.sendTo(message, (EntityPlayerMP) event.getEntityPlayer());
            }
        }
    }

    // Checked once a second rather than hooked into every place that can change a job, career or level
    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        Entity entity = event.getEntityLiving();
        if (entity.world.isRemote || entity.ticksExisted % 20 != 0 || !isVillager(entity) || !enabled()) {
            return;
        }
        VillagerCapability data = VillagerCapability.get(entity);
        PacketVillagerAppearance.Message message = appearance(entity);
        if (data == null || message == null) {
            return;
        }
        String appearance = message.type + "/" + message.job + "/" + message.level;
        if (!appearance.equals(data.getAppearance())) {
            data.setAppearance(appearance);
            ModPacketHandler.net.sendToAllTracking(message, entity);
        }
    }
}
