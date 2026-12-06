package com.windanesz.sisyphus.capability;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class VillagerCapability implements INBTSerializable<NBTTagCompound> {

    @CapabilityInject(VillagerCapability.class)
    public static Capability<VillagerCapability> VILLAGER = null;

    private static final ResourceLocation KEY = new ResourceLocation(SisyphusBackport.MODID, "villager");

    private int level = 1;
    private int xp;
    @Nullable
    private String type;
    private boolean converted;
    // Set by a trade and handled on the villager's next tick, as in vanilla
    @Nullable
    private UUID lastTradedPlayer;
    private boolean traded;

    public VillagerCapability() {
    }

    public static void register() {
        CapabilityManager.INSTANCE.register(VillagerCapability.class, new Capability.IStorage<VillagerCapability>() {
            @Nullable
            @Override
            public NBTBase writeNBT(Capability<VillagerCapability> capability, VillagerCapability instance, EnumFacing side) {
                return null;
            }

            @Override
            public void readNBT(Capability<VillagerCapability> capability, VillagerCapability instance, EnumFacing side, NBTBase nbt) {
            }
        }, VillagerCapability::new);
    }

    @Nullable
    public static VillagerCapability get(@Nullable Entity entity) {
        return VILLAGER != null && entity != null && entity.hasCapability(VILLAGER, null) ? entity.getCapability(VILLAGER, null) : null;
    }

    public int getLevel() {
        return this.level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getXp() {
        return this.xp;
    }

    public void setXp(int xp) {
        this.xp = xp;
    }

    @Nullable
    public String getType() {
        return this.type;
    }

    public void setType(@Nullable String type) {
        this.type = type;
    }

    public boolean isConverted() {
        return this.converted;
    }

    public void setConverted(boolean converted) {
        this.converted = converted;
    }

    public void markTraded(@Nullable UUID player) {
        this.lastTradedPlayer = player;
        this.traded = true;
    }

    public boolean takeTraded() {
        boolean traded = this.traded;
        this.traded = false;
        return traded;
    }

    @Nullable
    public UUID getLastTradedPlayer() {
        return this.lastTradedPlayer;
    }

    @Override
    public NBTTagCompound serializeNBT() {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setInteger("Level", this.level);
        compound.setInteger("Xp", this.xp);
        if (this.type != null) {
            compound.setString("Type", this.type);
        }
        compound.setBoolean("Converted", this.converted);
        return compound;
    }

    @Override
    public void deserializeNBT(NBTTagCompound compound) {
        this.level = compound.hasKey("Level") ? Math.max(1, Math.min(5, compound.getInteger("Level"))) : 1;
        this.xp = compound.getInteger("Xp");
        this.type = compound.hasKey("Type") ? compound.getString("Type") : null;
        this.converted = compound.getBoolean("Converted");
    }

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
        if (Settings.isContentEnabled("villager_levels") && (event.getObject() instanceof EntityVillager || event.getObject() instanceof EntityZombieVillager)) {
            event.addCapability(KEY, new Provider());
        }
    }

    public static final class Provider implements ICapabilitySerializable<NBTTagCompound> {

        private final VillagerCapability instance = new VillagerCapability();

        @Override
        public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == VILLAGER;
        }

        @Nullable
        @Override
        public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing facing) {
            return capability == VILLAGER ? VILLAGER.cast(this.instance) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return this.instance.serializeNBT();
        }

        @Override
        public void deserializeNBT(NBTTagCompound compound) {
            this.instance.deserializeNBT(compound);
        }
    }
}
