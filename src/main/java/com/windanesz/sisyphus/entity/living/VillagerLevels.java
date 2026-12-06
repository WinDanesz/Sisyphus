package com.windanesz.sisyphus.entity.living;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.entity.ai.VillagerAIFindJobSite;
import com.windanesz.sisyphus.entity.ai.VillagerAIShowTrades;
import com.windanesz.sisyphus.entity.ai.VillagerAIWorkAtJobSite;
import com.windanesz.sisyphus.mixin.minecraft.entity.AccessorEntityVillager;
import com.windanesz.sisyphus.mixin.minecraft.inventory.AccessorContainerMerchant;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.packet.PacketMerchantInfo;
import com.windanesz.sisyphus.packet.PacketTradeWildcards;
import com.windanesz.sisyphus.registry.ModSounds;
import com.windanesz.sisyphus.util.JobSiteIndex;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SPacketCustomPayload;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerCareer;
import net.minecraftforge.fml.common.registry.VillagerRegistry.VillagerProfession;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class VillagerLevels {

    public static final int[] LEVEL_XP = {0, 10, 70, 150, 250};
    public static final int MAX_LEVEL = 5;
    private static final Map<String, String[]> JOB_PROFESSIONS = new HashMap<>();

    static {
        JOB_PROFESSIONS.put("armorer", new String[]{"minecraft:smith", "armor"});
        JOB_PROFESSIONS.put("butcher", new String[]{"minecraft:butcher", "butcher"});
        JOB_PROFESSIONS.put("cartographer", new String[]{"minecraft:librarian", "cartographer"});
        JOB_PROFESSIONS.put("cleric", new String[]{"minecraft:priest", "cleric"});
        JOB_PROFESSIONS.put("farmer", new String[]{"minecraft:farmer", "farmer"});
        JOB_PROFESSIONS.put("fisherman", new String[]{"minecraft:farmer", "fisherman"});
        JOB_PROFESSIONS.put("fletcher", new String[]{"minecraft:farmer", "fletcher"});
        JOB_PROFESSIONS.put("leatherworker", new String[]{"minecraft:butcher", "leather"});
        JOB_PROFESSIONS.put("librarian", new String[]{"minecraft:librarian", "librarian"});
        JOB_PROFESSIONS.put("mason", new String[]{SisyphusBackport.MODID + ":mason", "mason"});
        JOB_PROFESSIONS.put("shepherd", new String[]{"minecraft:farmer", "shepherd"});
        JOB_PROFESSIONS.put("toolsmith", new String[]{"minecraft:smith", "tool"});
        JOB_PROFESSIONS.put("weaponsmith", new String[]{"minecraft:smith", "weapon"});
        JOB_PROFESSIONS.put("unemployed", new String[]{SisyphusBackport.MODID + ":unemployed", "unemployed"});
    }

    @GameRegistry.ObjectHolder(SisyphusBackport.MODID + ":unemployed")
    public static final VillagerProfession UNEMPLOYED = null;
    @GameRegistry.ObjectHolder(SisyphusBackport.MODID + ":mason")
    public static final VillagerProfession MASON = null;

    private VillagerLevels() {
    } // no instances

    public static boolean enabled() {
        return Settings.isContentEnabled("villager_levels");
    }

    /**
     * The modern job of a villager, or null for a modded profession.
     */
    @Nullable
    public static String job(EntityVillager villager) {
        return job(villager.getProfessionForge(), ((AccessorEntityVillager) villager).sisyphus$getCareerId());
    }

    @Nullable
    public static String job(VillagerProfession profession, int careerId) {
        if (profession == UNEMPLOYED) {
            return "unemployed";
        }
        if (profession == MASON) {
            return "mason";
        }
        if (profession.getRegistryName() == null || !"minecraft".equals(profession.getRegistryName().getNamespace())) {
            return null;
        }
        String career = profession.getCareer(Math.max(0, careerId - 1)).getName();
        switch (career) {
            case "armor":
                return "armorer";
            case "weapon":
                return "weaponsmith";
            case "tool":
                return "toolsmith";
            case "leather":
                return "leatherworker";
            default:
                return career;
        }
    }

    // The two professions of this mod come only from spawn eggs, breeding and job sites, never from 1.12's random picks
    public static VillagerProfession randomProfession(Random rand) {
        List<VillagerProfession> professions = new ArrayList<>();
        for (VillagerProfession profession : ForgeRegistries.VILLAGER_PROFESSIONS) {
            if (profession != UNEMPLOYED && profession != MASON) {
                professions.add(profession);
            }
        }
        return professions.get(rand.nextInt(professions.size()));
    }

    public static boolean isEmployed(@Nullable String job) {
        return job != null && !"unemployed".equals(job) && !"nitwit".equals(job);
    }

    // A villager that has never traded can still lose or change its job
    public static boolean isNovice(VillagerCapability data) {
        return data.getXp() == 0 && data.getLevel() <= 1;
    }

    public static boolean canTakeJob(String job) {
        return JOB_PROFESSIONS.containsKey(job) && ForgeRegistries.VILLAGER_PROFESSIONS.containsKey(new ResourceLocation(JOB_PROFESSIONS.get(job)[0]));
    }

    // Changing the job clears the offers, and a new job starts with its first level's trades
    public static void setJob(EntityVillager villager, String job) {
        String[] names = JOB_PROFESSIONS.get(job);
        if (names == null || !canTakeJob(job)) {
            return;
        }
        VillagerProfession profession = ForgeRegistries.VILLAGER_PROFESSIONS.getValue(new ResourceLocation(names[0]));
        int career = 0;
        for (int i = 0; i < 16; i++) {
            if (profession.getCareer(i).getName().equals(names[1])) {
                career = i;
                break;
            }
        }
        AccessorEntityVillager access = (AccessorEntityVillager) villager;
        villager.setProfession(profession);
        access.sisyphus$setCareerId(career + 1);
        access.sisyphus$setBuyingList(new MerchantRecipeList());
        VillagerCapability data = VillagerCapability.get(villager);
        if (data != null) {
            data.setLevel(1);
            data.setXp(0);
        }
        addTrades(villager, 1);
    }

    public static void playWorkSound(EntityVillager villager, String job) {
        float pitch = villager.isChild() ? (villager.getRNG().nextFloat() - villager.getRNG().nextFloat()) * 0.2F + 1.5F
                : (villager.getRNG().nextFloat() - villager.getRNG().nextFloat()) * 0.2F + 1.0F;
        villager.playSound(ModSounds.event("entity.villager.work_" + job), 1.0F, pitch);
    }

    public static void restockIfDue(EntityVillager villager, VillagerCapability data) {
        MerchantRecipeList offers = ((AccessorEntityVillager) villager).sisyphus$getBuyingList();
        if (offers == null) {
            return;
        }
        long time = villager.world.getTotalWorldTime();
        long day = villager.world.getWorldTime();
        boolean newDay = time > data.getLastRestock() + 12000L;
        if (data.getLastRestockDay() > 0) {
            newDay |= day / 24000L > data.getLastRestockDay() / 24000L;
        }
        data.setLastRestockDay(day);
        int perDay = Settings.gameplay.villagers.restocksPerDay;
        if (newDay) {
            data.setLastRestock(time);
            // Catch up on the restocks missed while no one was around
            int missed = perDay - data.getRestocksToday();
            if (missed > 0) {
                for (MerchantRecipe offer : offers) {
                    ((TradeOffer) offer).sisyphus$resetUses();
                }
            }
            for (int i = 0; i < missed; i++) {
                updateDemand(offers);
            }
            data.setRestocksToday(0);
            refreshTrader(villager);
        }
        boolean allowed = data.getRestocksToday() < perDay && (data.getRestocksToday() == 0 || time > data.getLastRestock() + 2400L);
        boolean needed = false;
        for (MerchantRecipe offer : offers) {
            needed |= offer.getToolUses() > 0;
        }
        if (allowed && needed) {
            updateDemand(offers);
            for (MerchantRecipe offer : offers) {
                ((TradeOffer) offer).sisyphus$resetUses();
            }
            data.setLastRestock(time);
            data.setRestocksToday(data.getRestocksToday() + 1);
            refreshTrader(villager);
        }
    }

    private static void updateDemand(MerchantRecipeList offers) {
        for (MerchantRecipe offer : offers) {
            TradeOffer trade = (TradeOffer) offer;
            trade.sisyphus$setDemand(trade.sisyphus$getDemand() + offer.getToolUses() - (offer.getMaxTradeUses() - offer.getToolUses()));
            updatePrice(offer);
        }
    }

    // Written into the first cost's count, so 1.12's trade check and the offer packet both use it
    public static void updatePrice(MerchantRecipe offer) {
        TradeOffer trade = (TradeOffer) offer;
        int base = trade.sisyphus$getBaseCount();
        if (base <= 0) {
            return;
        }
        ItemStack cost = offer.getItemToBuy();
        int demand = !Settings.gameplay.villagers.enableDemand ? 0
                : Math.max(0, MathHelper.floor(base * trade.sisyphus$getDemand() * trade.sisyphus$getPriceMultiplier()));
        cost.setCount(MathHelper.clamp(base + demand + trade.sisyphus$getSpecialPriceDiff(), 1, cost.getMaxStackSize()));
    }

    private static void refreshTrader(EntityVillager villager) {
        if (villager.getCustomer() instanceof EntityPlayerMP) {
            sendOffers((EntityPlayerMP) villager.getCustomer(), villager);
        }
    }

    // A site that lost its block is released, and a novice who loses its site loses its job too
    private static void checkJobSite(EntityVillager villager, VillagerCapability data) {
        BlockPos site = data.getJobSite();
        if (site == null) {
            return;
        }
        JobSiteIndex index = JobSiteIndex.of(villager.world);
        if (index == null || data.getJobSiteDimension() != villager.dimension || !villager.world.isBlockLoaded(site)) {
            return;
        }
        String job = job(villager);
        if (job != null && job.equals(index.jobAt(site)) && index.claim(site, villager.getUniqueID())) {
            return;
        }
        index.release(site, villager.getUniqueID());
        data.setJobSite(null, 0);
        if (isEmployed(job) && isNovice(data)) {
            setJob(villager, "unemployed");
        }
    }

    public static void addTrades(EntityVillager villager, int level) {
        AccessorEntityVillager access = (AccessorEntityVillager) villager;
        MerchantRecipeList offers = access.sisyphus$getBuyingList();
        if (offers == null) {
            offers = new MerchantRecipeList();
            access.sisyphus$setBuyingList(offers);
        }
        int from = offers.size();
        String job = job(villager);
        if (TradeTables.has(job)) {
            TradeTables.addOffers(villager, job, level, offers);
            return;
        }
        VillagerCareer career = villager.getProfessionForge().getCareer(Math.max(0, access.sisyphus$getCareerId() - 1));
        // A career's tiers past the fifth all come at the last level
        int tier = level - 1;
        do {
            List<EntityVillager.ITradeList> trades = career.getTrades(tier);
            if (trades == null) {
                break;
            }
            for (EntityVillager.ITradeList trade : trades) {
                trade.addMerchantRecipe(villager, offers, villager.getRNG());
            }
            tier++;
        } while (level >= MAX_LEVEL);
        for (int i = from; i < offers.size(); i++) {
            ((TradeOffer) offers.get(i)).sisyphus$setBaseCount(offers.get(i).getItemToBuy().getCount());
        }
    }

    // Taken from the biome the first time it is needed
    public static String typeOf(VillagerCapability data, Entity entity) {
        if (data.getType() == null) {
            data.setType(typeOf(entity.world.getBiome(new BlockPos(entity))));
        }
        return data.getType();
    }

    public static String typeOf(Biome biome) {
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY)) {
            return "snow";
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SANDY) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.MESA)) {
            return "desert";
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.JUNGLE)) {
            return "jungle";
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SAVANNA)) {
            return "savanna";
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SWAMP)) {
            return "swamp";
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.CONIFEROUS) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.MOUNTAIN)) {
            return "taiga";
        }
        return "plains";
    }

    public static void rewardTradeXp(EntityVillager villager, MerchantRecipe recipe, @Nullable EntityPlayer player) {
        VillagerCapability data = VillagerCapability.get(villager);
        if (data == null) {
            return;
        }
        int orbXp = 3 + villager.getRNG().nextInt(4);
        data.setXp(data.getXp() + ((TradeOffer) recipe).sisyphus$getXp());
        data.markTraded(player == null ? null : player.getUniqueID());
        boolean levelUp = data.getLevel() < MAX_LEVEL && data.getXp() >= LEVEL_XP[data.getLevel()];
        if (levelUp) {
            data.setLevel(data.getLevel() + 1);
            addTrades(villager, data.getLevel());
            villager.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 200, 0));
            orbXp += 5;
        }
        if (recipe.getRewardsExp()) {
            villager.world.spawnEntity(new EntityXPOrb(villager.world, villager.posX, villager.posY + 0.5D, villager.posZ, orbXp));
        }
        if (player instanceof EntityPlayerMP) {
            if (levelUp) {
                sendOffers((EntityPlayerMP) player, villager);
            } else {
                sendInfo((EntityPlayerMP) player, villager);
            }
        }
    }

    public static void sendOffers(EntityPlayerMP player, EntityVillager villager) {
        if (!isTradingWith(player, villager)) {
            return;
        }
        VillagerReputation.updatePrices(villager, player);
        MerchantRecipeList offers = villager.getRecipes(player);
        if (offers != null) {
            PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
            buffer.writeInt(player.openContainer.windowId);
            offers.writeToBuf(buffer);
            player.connection.sendPacket(new SPacketCustomPayload("MC|TrList", buffer));
            PacketTradeWildcards.send(player, (ContainerMerchant) player.openContainer);
        }
        sendInfo(player, villager);
    }

    public static void sendInfo(EntityPlayerMP player, EntityVillager villager) {
        VillagerCapability data = VillagerCapability.get(villager);
        if (data == null || !enabled() || !isTradingWith(player, villager)) {
            return;
        }
        MerchantRecipeList offers = villager.getRecipes(player);
        int size = offers == null ? 0 : offers.size();
        int[] baseCounts = new int[size];
        int[] offerXp = new int[size];
        for (int i = 0; i < size; i++) {
            MerchantRecipe offer = offers.get(i);
            int base = ((TradeOffer) offer).sisyphus$getBaseCount();
            baseCounts[i] = base > 0 ? base : offer.getItemToBuy().getCount();
            offerXp[i] = ((TradeOffer) offer).sisyphus$getXp();
        }
        String job = job(villager);
        boolean modern = job != null && !"nitwit".equals(job);
        ModPacketHandler.net.sendTo(new PacketMerchantInfo.Message(player.openContainer.windowId, data.getLevel(), data.getXp(), modern, job != null, baseCounts,
                offerXp), player);
    }

    private static boolean isTradingWith(EntityPlayerMP player, EntityVillager villager) {
        return player.openContainer instanceof ContainerMerchant && ((AccessorContainerMerchant) player.openContainer).sisyphus$getMerchant() == villager;
    }

    // Its job site is forgotten, as in vanilla
    public static void infect(EntityVillager villager, EntityZombieVillager zombie) {
        VillagerCapability from = VillagerCapability.get(villager);
        VillagerCapability to = VillagerCapability.get(zombie);
        if (from == null || to == null) {
            return;
        }
        if (!enabled()) {
            to.setType(from.getType());
            return;
        }
        to.deserializeNBT(from.serializeNBT());
        to.setJobSite(null, 0);
        zombie.setForgeProfession(villager.getProfessionForge());
        AccessorEntityVillager access = (AccessorEntityVillager) villager;
        NBTTagCompound trades = new NBTTagCompound();
        if (access.sisyphus$getBuyingList() != null) {
            trades.setTag("Offers", access.sisyphus$getBuyingList().getRecipiesAsTags());
        }
        trades.setInteger("Career", access.sisyphus$getCareerId());
        trades.setInteger("CareerLevel", access.sisyphus$getCareerLevel());
        to.setTrades(trades);
    }

    public static void cure(EntityZombieVillager zombie, EntityVillager villager, @Nullable UUID player) {
        VillagerCapability from = VillagerCapability.get(zombie);
        VillagerCapability to = VillagerCapability.get(villager);
        if (from == null || to == null) {
            return;
        }
        NBTTagCompound trades = from.getTrades();
        if (trades != null && enabled()) {
            to.deserializeNBT(from.serializeNBT());
            to.setTrades(null);
            to.setConverted(true);
            AccessorEntityVillager access = (AccessorEntityVillager) villager;
            access.sisyphus$setCareerId(trades.getInteger("Career"));
            access.sisyphus$setCareerLevel(trades.getInteger("CareerLevel"));
            if (trades.hasKey("Offers", 10)) {
                access.sisyphus$setBuyingList(new MerchantRecipeList(trades.getCompoundTag("Offers")));
            }
            // It may have been killed while someone was trading with it
            VillagerReputation.updatePrices(villager, null);
        } else if (from.getType() != null) {
            to.setType(from.getType());
        }
        if (player != null) {
            VillagerReputation.onCured(villager, player);
        }
    }

    // A villager from before this feature keeps its trades and gets the level its career had reached
    @SubscribeEvent
    public static void onJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityVillager)) {
            return;
        }
        VillagerCapability data = VillagerCapability.get(event.getEntity());
        if (data == null) {
            return;
        }
        typeOf(data, event.getEntity());
        if (!enabled()) {
            return;
        }
        VillagerAIShowTrades.addTo((EntityVillager) event.getEntity());
        VillagerAIFindJobSite.addTo((EntityVillager) event.getEntity());
        VillagerAIWorkAtJobSite.addTo((EntityVillager) event.getEntity());
        if (data.isConverted()) {
            return;
        }
        AccessorEntityVillager access = (AccessorEntityVillager) event.getEntity();
        MerchantRecipeList offers = access.sisyphus$getBuyingList();
        if (offers != null) {
            int level = Math.max(1, Math.min(MAX_LEVEL, access.sisyphus$getCareerLevel()));
            data.setLevel(level);
            // Never zero, so it keeps its job like a villager that has traded
            data.setXp(Math.max(1, LEVEL_XP[level - 1]));
            for (MerchantRecipe offer : offers) {
                TradeOffer trade = (TradeOffer) offer;
                trade.sisyphus$setPriceMultiplier(0.05F);
                trade.sisyphus$setBaseCount(offer.getItemToBuy().getCount());
            }
        }
        data.setConverted(true);
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntityLiving().world.isRemote || !(event.getEntityLiving() instanceof EntityVillager) || !enabled()) {
            return;
        }
        VillagerCapability data = VillagerCapability.get(event.getEntityLiving());
        if (data == null) {
            return;
        }
        if (data.takeTraded()) {
            if (data.getLastTradedPlayer() != null) {
                VillagerReputation.add((EntityVillager) event.getEntityLiving(), data.getLastTradedPlayer(), VillagerReputation.Gossip.TRADING, 2);
            }
            event.getEntityLiving().world.setEntityState(event.getEntityLiving(), (byte) 14);
        }
        if (event.getEntityLiving().ticksExisted % 20 == 0) {
            checkJobSite((EntityVillager) event.getEntityLiving(), data);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        VillagerCapability data = event.getEntityLiving().world.isRemote || !enabled() ? null : VillagerCapability.get(event.getEntityLiving());
        JobSiteIndex index = JobSiteIndex.of(event.getEntityLiving().world);
        if (data != null && data.getJobSite() != null && index != null) {
            index.release(data.getJobSite(), event.getEntityLiving().getUniqueID());
        }
    }
}
