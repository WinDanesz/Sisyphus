package com.windanesz.sisyphus.entity.living;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.mixin.minecraft.entity.AccessorEntityVillager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class VillagerReputation {

    private static final int DAY = 24000;
    private static final int GOSSIP_COOLDOWN = 1200;
    private static final double GOSSIP_RANGE = 5.0D;
    private static final double WITNESS_RANGE = 16.0D;
    private static final int MAX_TRANSFER = 10;

    private VillagerReputation() {
    } // no instances

    public enum Gossip {
        MAJOR_NEGATIVE("major_negative", -5, 100, 10, 10),
        MINOR_NEGATIVE("minor_negative", -1, 200, 20, 20),
        MINOR_POSITIVE("minor_positive", 1, 25, 1, 5),
        MAJOR_POSITIVE("major_positive", 5, 20, 0, 20),
        TRADING("trading", 1, 25, 2, 20);

        private final String name;
        private final int weight;
        private final int max;
        private final int decayPerDay;
        private final int decayPerTransfer;

        Gossip(String name, int weight, int max, int decayPerDay, int decayPerTransfer) {
            this.name = name;
            this.weight = weight;
            this.max = max;
            this.decayPerDay = decayPerDay;
            this.decayPerTransfer = decayPerTransfer;
        }

        public String getName() {
            return this.name;
        }

        @Nullable
        public static Gossip byName(String name) {
            for (Gossip gossip : values()) {
                if (gossip.name.equals(name)) {
                    return gossip;
                }
            }
            return null;
        }
    }

    public static boolean enabled() {
        return Settings.isContentEnabled("villager_reputation");
    }

    public static void add(EntityVillager villager, UUID target, Gossip type, int amount) {
        VillagerCapability data = VillagerCapability.get(villager);
        if (data == null || !enabled()) {
            return;
        }
        int[] values = data.getGossips().computeIfAbsent(target, uuid -> new int[Gossip.values().length]);
        values[type.ordinal()] = MathHelper.clamp(values[type.ordinal()] + amount, 0, type.max);
        if (values[type.ordinal()] < 2) {
            values[type.ordinal()] = 0;
        }
        removeIfEmpty(data, target);
        EntityPlayer customer = villager.getCustomer();
        if (customer instanceof EntityPlayerMP && customer.getUniqueID().equals(target)) {
            VillagerLevels.sendOffers((EntityPlayerMP) customer, villager);
        }
    }

    public static void onCured(EntityVillager villager, UUID player) {
        add(villager, player, Gossip.MAJOR_POSITIVE, 20);
        add(villager, player, Gossip.MINOR_POSITIVE, 25);
    }

    public static int reputation(VillagerCapability data, UUID target) {
        int[] values = data.getGossips().get(target);
        if (values == null) {
            return 0;
        }
        int reputation = 0;
        for (Gossip type : Gossip.values()) {
            reputation += values[type.ordinal()] * type.weight;
        }
        return reputation;
    }

    // Set when a player starts trading, and back to nothing when they stop
    public static void updatePrices(EntityVillager villager, @Nullable EntityPlayer player) {
        MerchantRecipeList offers = ((AccessorEntityVillager) villager).sisyphus$getBuyingList();
        VillagerCapability data = VillagerCapability.get(villager);
        if (offers == null || data == null) {
            return;
        }
        int reputation = player == null || !enabled() ? 0 : reputation(data, player.getUniqueID());
        for (MerchantRecipe offer : offers) {
            TradeOffer trade = (TradeOffer) offer;
            int diff = -MathHelper.floor(reputation * trade.sisyphus$getPriceMultiplier());
            int maxDiscount = Settings.gameplay.villagers.maxReputationDiscount;
            // Left alone at 100, where vanilla lets a discount also cancel out demand
            if (diff < 0 && maxDiscount < 100) {
                diff = Math.max(diff, -MathHelper.floor(trade.sisyphus$getBaseCount() * maxDiscount / 100.0F));
            }
            trade.sisyphus$setSpecialPriceDiff(diff);
            VillagerLevels.updatePrice(offer);
        }
    }

    private static void removeIfEmpty(VillagerCapability data, UUID target) {
        int[] values = data.getGossips().get(target);
        if (values != null && Arrays.stream(values).allMatch(value -> value == 0)) {
            data.getGossips().remove(target);
        }
    }

    private static void decay(VillagerCapability data) {
        Iterator<Map.Entry<UUID, int[]>> entries = data.getGossips().entrySet().iterator();
        while (entries.hasNext()) {
            int[] values = entries.next().getValue();
            boolean any = false;
            for (Gossip type : Gossip.values()) {
                int value = values[type.ordinal()] - type.decayPerDay;
                values[type.ordinal()] = value < 2 ? 0 : value;
                any |= values[type.ordinal()] > 0;
            }
            if (!any) {
                entries.remove();
            }
        }
    }

    // Up to ten entries picked at random, weighted by how much they count, each losing some on the way
    private static void transfer(VillagerCapability from, VillagerCapability to, Random rand) {
        List<UUID> targets = new ArrayList<>();
        List<Gossip> types = new ArrayList<>();
        List<Integer> ranges = new ArrayList<>();
        int total = 0;
        for (Map.Entry<UUID, int[]> entry : from.getGossips().entrySet()) {
            for (Gossip type : Gossip.values()) {
                int weighted = Math.abs(entry.getValue()[type.ordinal()] * type.weight);
                if (weighted > 0) {
                    total += weighted;
                    targets.add(entry.getKey());
                    types.add(type);
                    ranges.add(total);
                }
            }
        }
        if (total == 0) {
            return;
        }
        Set<Integer> chosen = new LinkedHashSet<>();
        for (int i = 0; i < MAX_TRANSFER; i++) {
            int index = Collections.binarySearch(ranges, rand.nextInt(total) + 1);
            chosen.add(index < 0 ? -index - 1 : index);
        }
        for (int index : chosen) {
            UUID target = targets.get(index);
            Gossip type = types.get(index);
            int value = from.getGossips().get(target)[type.ordinal()] - type.decayPerTransfer;
            if (value >= 2) {
                int[] values = to.getGossips().computeIfAbsent(target, uuid -> new int[Gossip.values().length]);
                values[type.ordinal()] = Math.max(values[type.ordinal()], value);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityVillager) || event.getEntityLiving().world.isRemote || !enabled()) {
            return;
        }
        EntityVillager villager = (EntityVillager) event.getEntityLiving();
        VillagerCapability data = VillagerCapability.get(villager);
        if (data == null) {
            return;
        }
        long time = villager.world.getTotalWorldTime();
        if (data.getLastGossipDecay() == 0) {
            data.setLastGossipDecay(time);
        } else if (time >= data.getLastGossipDecay() + DAY) {
            decay(data);
            data.setLastGossipDecay(time);
        }
        if (villager.ticksExisted % 20 != 0 || villager.isChild() || !canGossip(data, time)) {
            return;
        }
        for (EntityVillager other : villager.world.getEntitiesWithinAABB(EntityVillager.class, villager.getEntityBoundingBox().grow(GOSSIP_RANGE),
                other -> other != villager && other.isEntityAlive() && !other.isChild())) {
            VillagerCapability otherData = VillagerCapability.get(other);
            if (otherData != null && canGossip(otherData, time) && villager.getDistanceSq(other) <= GOSSIP_RANGE * GOSSIP_RANGE) {
                transfer(otherData, data, villager.getRNG());
                transfer(data, otherData, villager.getRNG());
                data.setLastGossipTime(time);
                otherData.setLastGossipTime(time);
                return;
            }
        }
    }

    private static boolean canGossip(VillagerCapability data, long time) {
        return time < data.getLastGossipTime() || time >= data.getLastGossipTime() + GOSSIP_COOLDOWN;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        Entity attacker = event.getSource().getTrueSource();
        if (event.getEntityLiving() instanceof EntityVillager && attacker instanceof EntityPlayer && !event.getEntityLiving().world.isRemote && enabled()) {
            add((EntityVillager) event.getEntityLiving(), attacker.getUniqueID(), Gossip.MINOR_NEGATIVE, 25);
            if (event.getEntityLiving().isEntityAlive()) {
                event.getEntityLiving().world.setEntityState(event.getEntityLiving(), (byte) 13);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        Entity killer = event.getSource().getTrueSource();
        if (!(event.getEntityLiving() instanceof EntityVillager) || !(killer instanceof EntityPlayer) || event.getEntityLiving().world.isRemote || !enabled()) {
            return;
        }
        EntityVillager victim = (EntityVillager) event.getEntityLiving();
        for (EntityVillager witness : victim.world.getEntitiesWithinAABB(EntityVillager.class, victim.getEntityBoundingBox().grow(WITNESS_RANGE),
                witness -> witness != victim && witness.isEntityAlive() && witness.canEntityBeSeen(victim))) {
            add(witness, killer.getUniqueID(), Gossip.MAJOR_NEGATIVE, 25);
        }
    }
}
