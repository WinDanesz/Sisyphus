package com.windanesz.sisyphus.entity.living;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.item.ItemLeatherHorseArmor;
import com.windanesz.sisyphus.item.ItemSuspiciousStew;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Biomes;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.storage.MapData;
import net.minecraft.world.storage.MapDecoration;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

public final class TradeTables {

    public static final String[] JOBS = {"armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher", "leatherworker", "librarian",
            "mason", "shepherd", "toolsmith", "weaponsmith"};
    // Vanilla's #tradeable enchantments: the non-treasure ones, plus these
    private static final Set<String> TRADEABLE_TREASURE = new HashSet<>(Arrays.asList("minecraft:binding_curse", "minecraft:vanishing_curse",
            "minecraft:frost_walker", "minecraft:mending"));
    // Vanilla's #tradeable potions, by their 1.12 and Sisyphus names
    private static final Set<String> TRADEABLE_POTIONS = new HashSet<>(Arrays.asList("night_vision", "long_night_vision", "invisibility",
            "long_invisibility", "fire_resistance", "long_fire_resistance", "leaping", "long_leaping", "strong_leaping", "slowness", "long_slowness",
            "strong_slowness", "swiftness", "long_swiftness", "strong_swiftness", "water_breathing", "long_water_breathing", "healing", "strong_healing",
            "harming", "strong_harming", "poison", "long_poison", "strong_poison", "regeneration", "long_regeneration", "strong_regeneration", "strength",
            "long_strength", "strong_strength", "weakness", "long_weakness", "slow_falling", "long_slow_falling", "freezing", "long_freezing"));
    private static final int VILLAGE_SALT = 10387312;
    private static final int SCATTERED_FEATURE_SALT = 14357617;

    @Nullable
    private static Map<String, Level[]> tables;

    private TradeTables() {
    } // no instances

    public static boolean has(@Nullable String job) {
        return job != null && tables().containsKey(job);
    }

    public static void addOffers(EntityVillager villager, String job, int level, MerchantRecipeList offers) {
        Level table = tables().get(job)[level - 1];
        List<Trade> remaining = new ArrayList<>(table.trades);
        Random rand = villager.getRNG();
        int added = 0;
        while (added < table.amount && !remaining.isEmpty()) {
            MerchantRecipe offer = remaining.remove(rand.nextInt(remaining.size())).create(villager, rand);
            if (offer != null) {
                offers.add(offer);
                added++;
            }
        }
    }

    public static List<Enchantment> tradeableEnchantments() {
        List<Enchantment> tradeable = new ArrayList<>();
        for (Enchantment enchantment : ForgeRegistries.ENCHANTMENTS.getValuesCollection()) {
            // Other mods turn this off for enchantments that must never be on a book, such as Wizardry's imbuements
            if (!enchantment.isAllowedOnBooks() || isBlacklisted(enchantment)) {
                continue;
            }
            if (!enchantment.isTreasureEnchantment() || TRADEABLE_TREASURE.contains(String.valueOf(enchantment.getRegistryName()))) {
                tradeable.add(enchantment);
            }
        }
        return tradeable;
    }

    public static boolean isBlacklisted(Enchantment enchantment) {
        String name = String.valueOf(enchantment.getRegistryName());
        for (String entry : Settings.gameplay.villagers.enchantmentBlacklist) {
            if (name.equals(entry.trim())) {
                return true;
            }
        }
        return false;
    }

    public static List<PotionType> tradeablePotions() {
        List<PotionType> potions = new ArrayList<>();
        for (PotionType type : ForgeRegistries.POTION_TYPES.getValuesCollection()) {
            if (type.getRegistryName() != null && TRADEABLE_POTIONS.contains(type.getRegistryName().getPath())) {
                potions.add(type);
            }
        }
        return potions;
    }

    public static Map<String, Level[]> tables() {
        if (tables == null) {
            Map<String, Level[]> loaded = new HashMap<>();
            for (String job : JOBS) {
                Level[] levels = new Level[VillagerLevels.MAX_LEVEL];
                for (int i = 0; i < levels.length; i++) {
                    levels[i] = load(job, i + 1);
                }
                loaded.put(job, levels);
            }
            tables = loaded;
        }
        return tables;
    }

    // A pack's own table in the config folder wins; a broken one is logged and the built-in table used instead
    private static Level load(String job, int level) {
        String name = job + "/level_" + level + ".json";
        File custom = new File(Loader.instance().getConfigDir(), "sisyphus/villager_trades/" + name);
        if (custom.isFile()) {
            try (Reader reader = new InputStreamReader(new FileInputStream(custom), StandardCharsets.UTF_8)) {
                return new Level(new JsonParser().parse(reader).getAsJsonObject());
            } catch (IOException | RuntimeException e) {
                SisyphusBackport.logger.error("Could not read {}, using the built-in trades", custom, e);
            }
        }
        return new Level(read("/assets/" + SisyphusBackport.MODID + "/villager_trades/" + name));
    }

    private static JsonObject read(String path) {
        try (InputStream in = TradeTables.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            return new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }

    public static final class Level {

        public final int amount;
        public final List<Trade> trades = new ArrayList<>();

        private Level(JsonObject json) {
            this.amount = json.get("amount").getAsInt();
            for (JsonElement trade : json.getAsJsonArray("trades")) {
                this.trades.add(new Trade(trade.getAsJsonObject()));
            }
        }
    }

    public static final class Trade {

        public final Stack wants;
        @Nullable
        public final Stack additionalWants;
        public final Stack gives;
        public final int maxUses;
        public final int xp;
        private final float priceMultiplier;
        @Nullable
        public final Set<String> types;
        @Nullable
        public final JsonObject modifier;

        private Trade(JsonObject json) {
            this.wants = new Stack(json.getAsJsonObject("wants"));
            this.additionalWants = json.has("additional_wants") ? new Stack(json.getAsJsonObject("additional_wants")) : null;
            this.gives = new Stack(json.getAsJsonObject("gives"));
            this.maxUses = json.get("max_uses").getAsInt();
            this.xp = json.get("xp").getAsInt();
            this.priceMultiplier = json.get("price_multiplier").getAsFloat();
            if (json.has("types")) {
                this.types = new HashSet<>();
                for (JsonElement type : json.getAsJsonArray("types")) {
                    this.types.add(type.getAsString());
                }
            } else {
                this.types = null;
            }
            this.modifier = json.has("modifier") ? json.getAsJsonObject("modifier") : null;
        }

        @Nullable
        private MerchantRecipe create(EntityVillager villager, Random rand) {
            if (this.types != null) {
                VillagerCapability data = VillagerCapability.get(villager);
                if (data == null || !this.types.contains(VillagerLevels.typeOf(data, villager))) {
                    return null;
                }
            }
            ItemStack costA = this.wants.create();
            ItemStack costB = this.additionalWants == null ? ItemStack.EMPTY : this.additionalWants.create();
            ItemStack result = this.gives.create();
            if (costA == null || costB == null || result == null) {
                return null;
            }
            int extraCost = 0;
            if (this.modifier != null) {
                int[] cost = {0};
                result = applyModifier(this.modifier, villager, rand, result, cost);
                if (result == null) {
                    return null;
                }
                extraCost = cost[0];
            }
            costA.setCount(Math.max(1, Math.min(costA.getMaxStackSize(), costA.getCount() + extraCost)));
            MerchantRecipe offer = new MerchantRecipe(costA, costB, result, 0, this.maxUses);
            TradeOffer trade = (TradeOffer) offer;
            trade.sisyphus$setXp(this.xp);
            trade.sisyphus$setPriceMultiplier(this.priceMultiplier);
            trade.sisyphus$setBaseCount(costA.getCount());
            return offer;
        }
    }

    public static final class Stack {

        private final ResourceLocation item;
        private final int data;
        private final int count;
        @Nullable
        private final Stack or;

        private Stack(JsonObject json) {
            this.item = new ResourceLocation(json.get("item").getAsString());
            this.data = json.has("data") ? json.get("data").getAsInt() : 0;
            this.count = json.has("count") ? json.get("count").getAsInt() : 1;
            this.or = json.has("or") ? new Stack(json.getAsJsonObject("or")) : null;
        }

        public ResourceLocation getItem() {
            return this.item;
        }

        @Nullable
        public Stack getOr() {
            return this.or;
        }

        // Null when the item isn't registered, such as one whose toggle is off
        @Nullable
        public ItemStack create() {
            Item item = ForgeRegistries.ITEMS.containsKey(this.item) ? ForgeRegistries.ITEMS.getValue(this.item) : null;
            if (item == null) {
                return this.or == null ? null : this.or.create();
            }
            return new ItemStack(item, this.count, this.data);
        }
    }

    @Nullable
    private static ItemStack applyModifier(JsonObject modifier, EntityVillager villager, Random rand, ItemStack result, int[] extraCost) {
        if (modifier.has("enchant_with_levels")) {
            JsonArray range = modifier.getAsJsonArray("enchant_with_levels");
            int min = range.get(0).getAsInt();
            int levels = min + rand.nextInt(range.get(1).getAsInt() - min + 1);
            ItemStack enchanted = EnchantmentHelper.addRandomEnchantment(rand, result, levels, false);
            Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(enchanted);
            if (enchantments.keySet().removeIf(TradeTables::isBlacklisted)) {
                EnchantmentHelper.setEnchantments(enchantments, enchanted);
            }
            if (!enchanted.isItemEnchanted()) {
                return null;
            }
            if (modifier.has("add_cost") && modifier.get("add_cost").getAsBoolean()) {
                extraCost[0] = levels;
            }
            return enchanted;
        }
        if (modifier.has("enchant_book")) {
            List<Enchantment> tradeable = tradeableEnchantments();
            if (tradeable.isEmpty()) {
                return null;
            }
            Enchantment enchantment = tradeable.get(rand.nextInt(tradeable.size()));
            int level = enchantment.getMinLevel() + rand.nextInt(enchantment.getMaxLevel() - enchantment.getMinLevel() + 1);
            int cost = bookCost(level, rand.nextInt(5 + level * 10));
            extraCost[0] = enchantment.isTreasureEnchantment() ? cost * 2 : cost;
            return ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(enchantment, level));
        }
        if (modifier.has("explorer_map")) {
            return explorerMap(villager, modifier.get("explorer_map").getAsString(), modifier.get("radius").getAsInt());
        }
        if (modifier.has("random_dyes") && result.getItem() instanceof ItemArmor) {
            int dyes = 1 + (rand.nextFloat() < 0.75F ? 1 : 0) + (rand.nextFloat() < 0.75F ? 1 : 0);
            ((ItemArmor) result.getItem()).setColor(result, mixDyes(rand, dyes));
            return result;
        }
        // Leather horse armor holds one dye rather than a mixed colour
        if (modifier.has("random_dyes") && result.getItem() instanceof ItemLeatherHorseArmor) {
            ItemLeatherHorseArmor.setDye(result, EnumDyeColor.byMetadata(rand.nextInt(16)));
            return result;
        }
        if (modifier.has("stew_effects")) {
            JsonArray effects = modifier.getAsJsonArray("stew_effects");
            return withStewEffect(result, effects.get(rand.nextInt(effects.size())).getAsJsonArray());
        }
        if (modifier.has("random_potion")) {
            List<PotionType> potions = tradeablePotions();
            return potions.isEmpty() ? null : PotionUtils.addPotionToItemStack(result, potions.get(rand.nextInt(potions.size())));
        }
        return null;
    }

    // An entry of stew_effects is [effect, seconds]
    @Nullable
    public static ItemStack withStewEffect(ItemStack stew, JsonArray effect) {
        Potion potion = Potion.getPotionFromResourceLocation(effect.get(0).getAsString());
        if (potion == null) {
            return null;
        }
        int seconds = effect.get(1).getAsInt();
        ItemSuspiciousStew.addEffect(stew, potion, potion.isInstant() ? seconds : seconds * 20);
        return stew;
    }

    // The extra emeralds of an enchanted book; roll is below 5 + level * 10
    public static int bookCost(int level, int roll) {
        return 2 + roll + 3 * level;
    }

    // As RecipesArmorDyes mixes dyes into undyed leather
    private static int mixDyes(Random rand, int count) {
        int[] sum = new int[3];
        int brightness = 0;
        for (int i = 0; i < count; i++) {
            float[] rgb = EnumDyeColor.byMetadata(rand.nextInt(16)).getColorComponentValues();
            int r = (int) (rgb[0] * 255.0F);
            int g = (int) (rgb[1] * 255.0F);
            int b = (int) (rgb[2] * 255.0F);
            brightness += Math.max(r, Math.max(g, b));
            sum[0] += r;
            sum[1] += g;
            sum[2] += b;
        }
        int r = sum[0] / count;
        int g = sum[1] / count;
        int b = sum[2] / count;
        float average = (float) brightness / (float) count;
        float max = (float) Math.max(r, Math.max(g, b));
        r = (int) ((float) r * average / max);
        g = (int) ((float) g * average / max);
        b = (int) ((float) b * average / max);
        return (r << 16) + (g << 8) + b;
    }

    public static String mapName(String destination) {
        switch (destination) {
            case "swamp_hut":
                return "filled_map.explorer_swamp";
            case "jungle_temple":
                return "filled_map.explorer_jungle";
            default:
                return "filled_map." + destination;
        }
    }

    @Nullable
    private static ItemStack explorerMap(EntityVillager villager, String destination, int radius) {
        World world = villager.world;
        BlockPos from = new BlockPos(villager);
        BlockPos target;
        MapDecoration.Type icon = MapDecoration.Type.TARGET_X;
        switch (destination) {
            case "monument":
                target = world.findNearestStructure("Monument", from, true);
                icon = MapDecoration.Type.MONUMENT;
                break;
            case "mansion":
                target = world.findNearestStructure("Mansion", from, true);
                icon = MapDecoration.Type.MANSION;
                break;
            case "swamp_hut":
                target = findOnGrid(world, from, SCATTERED_FEATURE_SALT, radius, pos -> world.getBiomeProvider().getBiome(pos) == Biomes.SWAMPLAND);
                break;
            case "jungle_temple":
                target = findOnGrid(world, from, SCATTERED_FEATURE_SALT, radius, pos -> {
                    Biome biome = world.getBiomeProvider().getBiome(pos);
                    return biome == Biomes.JUNGLE || biome == Biomes.JUNGLE_HILLS;
                });
                break;
            default:
                String type = destination.substring("village_".length());
                String villagerType = "snowy".equals(type) ? "snow" : type;
                List<Biome> biomes = new ArrayList<>();
                for (Biome biome : MapGenVillage.VILLAGE_SPAWN_BIOMES) {
                    if (villagerType.equals(VillagerLevels.typeOf(biome))) {
                        biomes.add(biome);
                    }
                }
                // The same biome check as MapGenVillage
                target = biomes.isEmpty() ? null
                        : findOnGrid(world, from, VILLAGE_SALT, radius, pos -> world.getBiomeProvider().areBiomesViable(pos.getX(), pos.getZ(), 0, biomes));
        }
        if (target == null) {
            return null;
        }
        ItemStack map = ItemMap.setupNewMap(world, target.getX(), target.getZ(), (byte) 2, true, true);
        ItemMap.renderBiomePreviewMap(world, map);
        MapData.addTargetDecoration(map, target, "+", icon);
        map.setTranslatableName(mapName(destination));
        return map;
    }

    // The 1.12 village and scattered feature grids (spacing 32, separation 8), searched outwards as MapGenStructure does, for a start whose biome fits
    @Nullable
    private static BlockPos findOnGrid(World world, BlockPos from, int salt, int radius, Predicate<BlockPos> fits) {
        if (world.provider.getDimension() != 0 || !world.getWorldInfo().isMapFeaturesEnabled()) {
            return null;
        }
        int spacing = 32;
        int separation = 8;
        int chunkX = from.getX() >> 4;
        int chunkZ = from.getZ() >> 4;
        for (int ring = 0; ring <= radius; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                boolean edgeX = dx == -ring || dx == ring;
                for (int dz = -ring; dz <= ring; dz++) {
                    if (!edgeX && dz != -ring && dz != ring) {
                        continue;
                    }
                    int x = chunkX + spacing * dx;
                    int z = chunkZ + spacing * dz;
                    if (x < 0) {
                        x -= spacing - 1;
                    }
                    if (z < 0) {
                        z -= spacing - 1;
                    }
                    int cellX = x / spacing;
                    int cellZ = z / spacing;
                    Random random = world.setRandomSeed(cellX, cellZ, salt);
                    int startX = cellX * spacing + random.nextInt(spacing - separation);
                    int startZ = cellZ * spacing + random.nextInt(spacing - separation);
                    BlockPos centre = new BlockPos((startX << 4) + 8, 64, (startZ << 4) + 8);
                    if (fits.test(centre) && !world.isChunkGeneratedAt(startX, startZ)) {
                        return centre;
                    }
                }
            }
        }
        return null;
    }
}
