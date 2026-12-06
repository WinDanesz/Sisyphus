package com.windanesz.sisyphus.capability;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.entity.living.VillagerReputation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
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
import java.util.HashMap;
import java.util.Map;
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
    @Nullable
    private BlockPos jobSite;
    private int jobSiteDimension;
    private long lastRestock;
    private int restocksToday;
    private long lastRestockDay;
    private final Map<UUID, int[]> gossips = new HashMap<>();
    private long lastGossipDecay;
    private long lastGossipTime;
    // A zombie villager's offers and career, kept for when it is cured
    @Nullable
    private NBTTagCompound trades;
    // Set by a trade and handled on the villager's next tick, as in vanilla
    @Nullable
    private UUID lastTradedPlayer;
    private boolean traded;
    // The appearance last sent to clients, and on the client the job it was told about ("" for a modded profession)
    @Nullable
    private String appearance;
    @Nullable
    private String job;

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

    @Nullable
    public BlockPos getJobSite() {
        return this.jobSite;
    }

    public int getJobSiteDimension() {
        return this.jobSiteDimension;
    }

    public void setJobSite(@Nullable BlockPos jobSite, int dimension) {
        this.jobSite = jobSite;
        this.jobSiteDimension = dimension;
    }

    public long getLastRestock() {
        return this.lastRestock;
    }

    public void setLastRestock(long lastRestock) {
        this.lastRestock = lastRestock;
    }

    public int getRestocksToday() {
        return this.restocksToday;
    }

    public void setRestocksToday(int restocksToday) {
        this.restocksToday = restocksToday;
    }

    public long getLastRestockDay() {
        return this.lastRestockDay;
    }

    public void setLastRestockDay(long lastRestockDay) {
        this.lastRestockDay = lastRestockDay;
    }

    // Per player, the value of each gossip type, indexed as VillagerReputation.Gossip
    public Map<UUID, int[]> getGossips() {
        return this.gossips;
    }

    public long getLastGossipDecay() {
        return this.lastGossipDecay;
    }

    public void setLastGossipDecay(long lastGossipDecay) {
        this.lastGossipDecay = lastGossipDecay;
    }

    public long getLastGossipTime() {
        return this.lastGossipTime;
    }

    public void setLastGossipTime(long lastGossipTime) {
        this.lastGossipTime = lastGossipTime;
    }

    @Nullable
    public NBTTagCompound getTrades() {
        return this.trades;
    }

    public void setTrades(@Nullable NBTTagCompound trades) {
        this.trades = trades;
    }

    @Nullable
    public String getAppearance() {
        return this.appearance;
    }

    public void setAppearance(@Nullable String appearance) {
        this.appearance = appearance;
    }

    @Nullable
    public String getJob() {
        return this.job;
    }

    public void setJob(@Nullable String job) {
        this.job = job;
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
        if (this.jobSite != null) {
            NBTTagCompound site = NBTUtil.createPosTag(this.jobSite);
            site.setInteger("Dimension", this.jobSiteDimension);
            compound.setTag("JobSite", site);
        }
        compound.setLong("LastRestock", this.lastRestock);
        compound.setInteger("RestocksToday", this.restocksToday);
        compound.setLong("LastRestockDay", this.lastRestockDay);
        NBTTagList gossips = new NBTTagList();
        for (Map.Entry<UUID, int[]> entry : this.gossips.entrySet()) {
            for (int type = 0; type < entry.getValue().length; type++) {
                if (entry.getValue()[type] > 0) {
                    NBTTagCompound gossip = new NBTTagCompound();
                    gossip.setTag("Target", NBTUtil.createUUIDTag(entry.getKey()));
                    gossip.setString("Type", VillagerReputation.Gossip.values()[type].getName());
                    gossip.setInteger("Value", entry.getValue()[type]);
                    gossips.appendTag(gossip);
                }
            }
        }
        compound.setTag("Gossips", gossips);
        compound.setLong("LastGossipDecay", this.lastGossipDecay);
        if (this.trades != null) {
            compound.setTag("Trades", this.trades);
        }
        return compound;
    }

    @Override
    public void deserializeNBT(NBTTagCompound compound) {
        this.level = compound.hasKey("Level") ? Math.max(1, Math.min(5, compound.getInteger("Level"))) : 1;
        this.xp = compound.getInteger("Xp");
        this.type = compound.hasKey("Type") ? compound.getString("Type") : null;
        this.converted = compound.getBoolean("Converted");
        if (compound.hasKey("JobSite", 10)) {
            this.jobSite = NBTUtil.getPosFromTag(compound.getCompoundTag("JobSite"));
            this.jobSiteDimension = compound.getCompoundTag("JobSite").getInteger("Dimension");
        } else {
            this.jobSite = null;
        }
        this.lastRestock = compound.getLong("LastRestock");
        this.restocksToday = compound.getInteger("RestocksToday");
        this.lastRestockDay = compound.getLong("LastRestockDay");
        this.gossips.clear();
        NBTTagList gossips = compound.getTagList("Gossips", 10);
        for (int i = 0; i < gossips.tagCount(); i++) {
            NBTTagCompound gossip = gossips.getCompoundTagAt(i);
            VillagerReputation.Gossip type = VillagerReputation.Gossip.byName(gossip.getString("Type"));
            if (type != null) {
                this.gossips.computeIfAbsent(NBTUtil.getUUIDFromTag(gossip.getCompoundTag("Target")), uuid -> new int[VillagerReputation.Gossip.values().length])
                        [type.ordinal()] = gossip.getInteger("Value");
            }
        }
        this.lastGossipDecay = compound.getLong("LastGossipDecay");
        this.trades = compound.hasKey("Trades", 10) ? compound.getCompoundTag("Trades") : null;
    }

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
        if ((Settings.isContentEnabled("villager_levels") || Settings.gameplay.villagers.enableOutfits) && (event.getObject() instanceof EntityVillager || event.getObject() instanceof EntityZombieVillager)) {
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
