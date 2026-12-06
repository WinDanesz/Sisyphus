package com.windanesz.sisyphus;

import com.windanesz.sisyphus.integration.deeperdepths.SBDeeperDepthsIntegration;
import com.windanesz.sisyphus.integration.fletchery.SBFletcheryIntegration;
import com.windanesz.sisyphus.registry.ModBiomes;
import com.windanesz.sisyphus.worldgen.WorldGenOres;
import net.minecraft.world.World;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Config(modid = SisyphusBackport.MODID, name = "SisyphusBackport")
public class Settings {

    @Config.Name("Building Blocks")
    @Config.Comment("Stones, bricks, woods, lights and other building blocks.")
    @Config.LangKey("settings.sisyphus:building_blocks")
    public static BuildingBlocks buildingBlocks = new BuildingBlocks();
    @Config.Name("Deepslate")
    @Config.Comment("Deepslate, its ores and its generation.")
    @Config.LangKey("settings.sisyphus:deepslate")
    public static Deepslate deepslate = new Deepslate();
    @Config.Name("Plants")
    @Config.Comment("Flowers, bushes, bamboo, and Nether and cave plants.")
    @Config.LangKey("settings.sisyphus:plants")
    public static Plants plants = new Plants();
    @Config.Name("Functional Blocks")
    @Config.Comment("Workstations, furnaces, storage, fire and redstone blocks.")
    @Config.LangKey("settings.sisyphus:functional_blocks")
    public static FunctionalBlocks functionalBlocks = new FunctionalBlocks();
    @Config.Name("Items and Effects")
    @Config.Comment("Weapons, armor, food, potions, enchantments, banner patterns and music discs.")
    @Config.LangKey("settings.sisyphus:items")
    public static ItemsAndEffects items = new ItemsAndEffects();
    @Config.Name("Archaeology")
    @Config.Comment("The brush, suspicious blocks, pottery sherds and decorated pots. Where they generate is under World Generation.")
    @Config.LangKey("settings.sisyphus:archaeology")
    public static Archaeology archaeology = new Archaeology();
    @Config.Name("Mobs")
    @Config.Comment("Animals, monsters and the wandering trader.")
    @Config.LangKey("settings.sisyphus:mobs")
    public static Mobs mobs = new Mobs();
    @Config.Name("World Generation")
    @Config.Comment("Biomes, structures and features. Changes only affect new chunks.")
    @Config.LangKey("settings.sisyphus:world_generation")
    public static WorldGeneration worldGeneration = new WorldGeneration();
    @Config.Name("Gameplay Changes")
    @Config.Comment("Behavior changes that don't add blocks, items or mobs.")
    @Config.LangKey("settings.sisyphus:gameplay")
    public static Gameplay gameplay = new Gameplay();
    @Config.Name("Advancements, Commands and Splash Texts")
    @Config.Comment("Advancements, commands and title screen splash texts.")
    @Config.LangKey("settings.sisyphus:extras")
    public static Extras extras = new Extras();
    @Config.Name("Compatibility")
    @Config.Comment("How this mod steps aside for other mods that add the same content.")
    @Config.LangKey("settings.sisyphus:compatibility")
    public static Compatibility compatibility = new Compatibility();

    public static void restoreDefaults() {
        buildingBlocks = new BuildingBlocks();
        deepslate = new Deepslate();
        plants = new Plants();
        functionalBlocks = new FunctionalBlocks();
        items = new ItemsAndEffects();
        archaeology = new Archaeology();
        mobs = new Mobs();
        worldGeneration = new WorldGeneration();
        gameplay = new Gameplay();
        extras = new Extras();
        compatibility = new Compatibility();
    }

    /**
     * An empty list allows every dimension.
     */
    public static boolean allowsDimension(int[] dimensions, World world) {
        return allowsDimension(dimensions, world.provider.getDimension());
    }

    /**
     * An empty list allows every dimension.
     */
    public static boolean allowsDimension(int[] dimensions, int dimension) {
        if (dimensions == null || dimensions.length == 0) {
            return true;
        }
        for (int allowed : dimensions) {
            if (allowed == dimension) {
                return true;
            }
        }
        return false;
    }

    /**
     * Also backs the {@code sisyphus:content_enabled} recipe condition.
     */
    public static boolean isContentEnabled(String set) {
        switch (set) {
            case "deepslate":
                return deepslate.enableDeepslate;
            case "deepslate_blocks":
                return SBDeeperDepthsIntegration.ownDeepslateBlocks();
            case "moss":
                return buildingBlocks.enableMoss;
            case "fish":
                return mobs.enableFish;
            case "stripped_wood":
                return buildingBlocks.enableStrippedWood;
            case "prismarine":
                return buildingBlocks.enablePrismarineStairsAndSlabs;
            case "smooth_blocks":
                return buildingBlocks.enableSmoothBlocks;
            case "slow_falling":
                return items.enableSlowFalling;
            case "stone_variants":
                return buildingBlocks.enableStoneVariants;
            case "flowers":
                return plants.enableFlowers;
            case "sweet_berries":
                return plants.enableSweetBerries;
            case "lantern":
                return buildingBlocks.enableLantern;
            case "note_block_sounds":
                return functionalBlocks.enableNoteBlockSounds;
            case "suspicious_stew":
                return items.enableSuspiciousStew;
            case "composter":
                return functionalBlocks.enableComposter;
            case "barrel":
                return functionalBlocks.enableBarrel;
            case "workstations":
                return functionalBlocks.enableWorkstations;
            case "furnaces":
                return functionalBlocks.enableFurnaces;
            case "bamboo":
                return plants.enableBamboo;
            case "scaffolding":
                return functionalBlocks.enableScaffolding;
            case "campfire":
                return functionalBlocks.enableCampfire;
            case "grindstone":
                return functionalBlocks.enableGrindstone;
            case "stonecutter":
                return functionalBlocks.enableStonecutter;
            case "crossbow":
                return items.crossbow.enabled;
            case "throwing_disc":
                return items.throwingDiscs.enabled;
            case "loom":
                return functionalBlocks.enableLoom;
            case "cartography_table":
                return functionalBlocks.enableCartographyTable;
            case "lectern":
                return functionalBlocks.enableLectern;
            case "bell":
                return functionalBlocks.enableBell;
            case "signs":
                return buildingBlocks.enableSigns;
            case "hanging_signs":
                return buildingBlocks.enableHangingSigns;
            case "wood_bookshelves":
                return buildingBlocks.enableWoodBookshelves;
            case "mooshroom":
                return mobs.enableBrownMooshroom;
            case "cat":
                return mobs.enableCats;
            case "fox":
                return mobs.enableFoxes;
            case "goat":
                return mobs.enableGoats;
            case "axolotl":
                return mobs.enableAxolotls;
            case "panda":
                return mobs.enablePandas;
            case "bamboo_jungle":
                return worldGeneration.biomes.enableBambooJungle;
            case "horse_armor":
                return items.enableLeatherHorseArmor;
            case "bundles":
                return items.enableBundles;
            case "advancements":
                return extras.enableAdvancements;
            case "commands":
                return extras.enableCommands;
            case "wandering_trader":
                return mobs.enableWanderingTrader;
            case "villager_levels":
                return gameplay.villagers.enableLevels;
            case "villager_reputation":
                return gameplay.villagers.enableLevels && gameplay.villagers.enableReputation;
            case "splash_texts":
                return extras.enableSplashTexts;
            case "netherite":
                return items.enableNetherite;
            case "armor_trims":
                return items.enableArmorTrims && functionalBlocks.enableWorkstations;
            case "blackstone":
                return buildingBlocks.enableBlackstone;
            case "basalt":
                return buildingBlocks.enableBasalt;
            case "nether_gold":
                return buildingBlocks.enableNetherGold;
            case "chain":
                return buildingBlocks.enableChain;
            case "crying_obsidian":
                return buildingBlocks.enableCryingObsidian;
            case "soul_soil":
                return buildingBlocks.enableSoulSoil;
            case "shroomlight":
                return buildingBlocks.enableShroomlight;
            case "nether_brick_variants":
                return buildingBlocks.enableNetherBrickVariants;
            case "soul_fire":
                return functionalBlocks.enableSoulFire;
            case "respawn_anchor":
                return functionalBlocks.enableRespawnAnchor;
            case "lodestone":
                return functionalBlocks.enableLodestone;
            case "target":
                return functionalBlocks.enableTarget;
            case "nether_fungi":
                return plants.enableNetherFungi;
            case "nether_wood":
                return buildingBlocks.enableNetherWood;
            case "cherry_wood":
                return buildingBlocks.enableCherryWood;
            case "cherry_trees":
                return buildingBlocks.enableCherryWood && plants.enableCherryTrees;
            case "cherry_grove":
                return buildingBlocks.enableCherryWood && plants.enableCherryTrees && worldGeneration.biomes.enableCherryGrove;
            case "bamboo_wood":
                return buildingBlocks.enableBambooWood && plants.enableBamboo;
            case "soul_speed":
                return items.enableSoulSpeed;
            case "snout_pattern":
                return items.enableSnoutPattern;
            case "pigstep":
                return items.enablePigstep;
            case "hoglin":
                return mobs.enableHoglins;
            case "piglin":
                return mobs.enablePiglins;
            case "strider":
                return mobs.enableStriders;
            case "fletching_table":
                return functionalBlocks.enableWorkstations && !SBFletcheryIntegration.enabled();
            case "candles":
                return buildingBlocks.enableCandles;
            case "amethyst":
                return buildingBlocks.enableAmethyst;
            case "calcite":
                return buildingBlocks.enableAmethyst || buildingBlocks.enableCalciteBlocks;
            case "calcite_blocks":
                return buildingBlocks.enableCalciteBlocks;
            case "packed_ice_bricks":
                return buildingBlocks.enablePackedIceBricks;
            case "snow_bricks":
                return buildingBlocks.enableSnowBricks;
            case "ice_sounds":
                return gameplay.enableIceSounds;
            case "icicles":
                return buildingBlocks.enableIcicles;
            case "ice_crystals":
                return buildingBlocks.enableIceCrystals;
            case "brittle_ice":
                return buildingBlocks.enableBrittleIce;
            case "freezing":
                return items.enableFreezing;
            case "ice_ball":
                return items.enableIceBall;
            case "freezing_potions":
                return items.enableFreezing && items.enableIceBall;
            case "frostbite":
                return mobs.enableFrostbite;
            case "ice_caves":
                return worldGeneration.iceCaves.enabled;
            case "jukebox_playlists":
                return gameplay.enableJukeboxPlaylists;
            case "music_disc_flurry":
                return items.enableMusicDiscFlurry;
            case "powder_snow":
                return buildingBlocks.enablePowderSnow;
            case "powder_snow_generation":
                return buildingBlocks.enablePowderSnow && worldGeneration.enablePowderSnow;
            case "lush_plants":
                return plants.enableLushPlants;
            case "cave_vines":
                return plants.enableCaveVines;
            case "dripleaf":
                return plants.enableDripleaf;
            case "archaeology":
                return archaeology.enableArchaeology;
            case "mud":
                return buildingBlocks.enableMud;
            case "ruined_portals":
                return worldGeneration.ruinedPortals.enabled;
            default:
                throw new IllegalArgumentException("Unknown content set: " + set);
        }
    }

    @SuppressWarnings("unused")
    @Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
    private static class EventHandler {
        @SubscribeEvent
        public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (event.getModID().equals(SisyphusBackport.MODID)) {
                ConfigManager.sync(SisyphusBackport.MODID, Config.Type.INSTANCE);
                ModBiomes.updateIceCaveMonsters();
                WorldGenOres.clearBands();
            }
        }
    }

    public static class BuildingBlocks {

        @Config.Comment("Adds the moss block and moss carpet. Requires a game restart. Default: true")
        @Config.Name("Moss")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_moss")
        public boolean enableMoss = true;

        @Config.Comment("Adds wood blocks, stripped logs and stripped wood, and stripping logs with an axe. Requires a game restart. Default: true")
        @Config.Name("Stripped Logs and Wood")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_stripped_wood")
        public boolean enableStrippedWood = true;

        @Config.Comment("Extra axe-strippable blocks for modded woods, as 'modid:log=modid:stripped_log'. Log rotation is kept. Pairs named '<name>' and 'stripped_<name>' are found automatically. Requires a game restart.")
        @Config.Name("Strippable Blocks")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.strippable_blocks")
        public String[] strippableBlocks = new String[0];

        @Config.Comment("Adds prismarine, prismarine brick and dark prismarine stairs and slabs. Requires a game restart. Default: true")
        @Config.Name("Prismarine Stairs and Slabs")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_prismarine_stairs_and_slabs")
        public boolean enablePrismarineStairsAndSlabs = true;

        @Config.Comment("Adds smooth stone, smooth sandstone, smooth red sandstone and smooth quartz. Requires a game restart. Default: true")
        @Config.Name("Smooth Blocks")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_smooth_blocks")
        public boolean enableSmoothBlocks = true;

        @Config.Comment("Adds the 1.14 stairs, slabs and walls: stone, andesite, diorite, granite, mossy blocks, red nether brick, end stone brick and more. Requires a game restart. Default: true")
        @Config.Name("Stone Stairs, Slabs and Walls")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_stone_variants")
        public boolean enableStoneVariants = true;

        @Config.Comment("Adds blackstone and its polished, chiseled and brick variants, with stairs, slabs, walls, buttons and pressure plates. Requires a game restart. Default: true")
        @Config.Name("Blackstone")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_blackstone")
        public boolean enableBlackstone = true;

        @Config.Comment("Adds basalt and polished basalt. Requires a game restart. Default: true")
        @Config.Name("Basalt")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_basalt")
        public boolean enableBasalt = true;

        @Config.Comment("Adds chiseled nether bricks, cracked nether bricks and quartz bricks. Requires a game restart. Default: true")
        @Config.Name("Nether Brick Variants")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_nether_brick_variants")
        public boolean enableNetherBrickVariants = true;

        @Config.Comment("Adds crying obsidian. Requires a game restart. Default: true")
        @Config.Name("Crying Obsidian")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_crying_obsidian")
        public boolean enableCryingObsidian = true;

        @Config.Comment("Adds soul soil. Requires a game restart. Default: true")
        @Config.Name("Soul Soil")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_soul_soil")
        public boolean enableSoulSoil = true;

        @Config.Comment("Adds the shroomlight. Requires a game restart. Default: true")
        @Config.Name("Shroomlight")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_shroomlight")
        public boolean enableShroomlight = true;

        @Config.Comment("Adds nether gold ore. Requires a game restart. Default: true")
        @Config.Name("Nether Gold Ore")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_nether_gold")
        public boolean enableNetherGold = true;

        @Config.Comment("Adds crimson and warped wood: stems, hyphae, planks and the full set of wooden blocks, signs included. Huge fungi need it. Requires a game restart. Default: true")
        @Config.Name("Nether Wood")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_nether_wood")
        public boolean enableNetherWood = true;

        @Config.Comment("Adds cherry wood: logs, stripped logs, planks, the full set of wooden blocks, the sign and the bookshelf. Cherry Trees under Plants need it. Requires a game restart. Default: true")
        @Config.Name("Cherry Wood")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_cherry_wood")
        public boolean enableCherryWood = true;

        @Config.Comment("Adds bamboo wood: bamboo blocks, planks, mosaic, the full set of wooden blocks, the sign, the bookshelf, and the raft and chest raft. Needs Bamboo under Plants, since a bamboo block is crafted from nine bamboo. Requires a game restart. Default: true")
        @Config.Name("Bamboo Wood")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_bamboo_wood")
        public boolean enableBambooWood = true;

        @Config.Comment("Adds spruce, birch, jungle, acacia and dark oak signs, and dyeing sign text. Requires a game restart. Default: true")
        @Config.Name("New Signs")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_signs")
        public boolean enableSigns = true;

        @Config.Comment("Adds a sign for each modded wood that has none: any mod with a <wood>_log and <wood>_planks but no matching sign. It is crafted like the oak sign from those planks, and its texture is the oak sign recolored to match. Needs New Signs. Requires a game restart. Default: true")
        @Config.Name("Signs of Modded Woods")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_modded_wood_signs")
        public boolean enableModdedWoodSigns = true;

        @Config.Comment("Finds modded woods for Signs of Modded Woods by block name: a <wood>_log and <wood>_planks from the same mod with no matching sign. When off, only the woods in Modded Sign Woods get signs. Requires a game restart. Default: true")
        @Config.Name("Detect Modded Woods Automatically")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.detect_modded_woods")
        public boolean detectModdedWoods = true;

        @Config.Comment("Modded woods whose blocks aren't named <wood>_log and <wood>_planks, as 'modid:log=modid:planks'. Add '@meta' after the planks for a metadata variant, and '=name' to name the sign sisyphus:<modid>_<name>_sign. Example: 'examplemod:log_fir=examplemod:planks@2=fir'. Requires a game restart.")
        @Config.Name("Modded Sign Woods")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.modded_sign_woods")
        public String[] moddedSignWoods = new String[0];

        @Config.Comment("Adds 1.20 hanging signs for oak, spruce, birch, jungle, acacia and dark oak, plus crimson, warped, cherry and bamboo when those woods are on. They're crafted from two chains and six stripped logs, so they also need Chain and Stripped Logs and Wood. Requires a game restart. Default: true")
        @Config.Name("Hanging Signs")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_hanging_signs")
        public boolean enableHangingSigns = true;

        @Config.Comment("Adds spruce, birch, jungle, acacia and dark oak bookshelves, plus crimson and warped when Nether Wood is on. Each is crafted from its own planks, so the oak bookshelf then needs oak planks. Requires a game restart. Default: true")
        @Config.Name("Wood Bookshelves")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_wood_bookshelves")
        public boolean enableWoodBookshelves = true;

        @Config.Comment("Adds the chain. Requires a game restart. Default: true")
        @Config.Name("Chain")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_chain")
        public boolean enableChain = true;

        @Config.Comment("Adds the lantern. Requires a game restart. Default: true")
        @Config.Name("Lantern")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_lantern")
        public boolean enableLantern = true;

        @Config.Comment("Adds candles in 17 colors and candle cakes. Candles are crafted from string and honeycomb from another mod, or string and a slime ball. Requires a game restart. Default: true")
        @Config.Name("Candles")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_candles")
        public boolean enableCandles = true;

        @Config.Comment("Adds amethyst blocks, budding amethyst with its buds and clusters, shards, tinted glass, calcite and smooth basalt. Calcite also comes with Calcite Block Set. Requires a game restart. Default: true")
        @Config.Name("Amethyst")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_amethyst")
        public boolean enableAmethyst = true;

        @Config.Comment("Adds the Deep Freeze calcite blocks: calcite stairs, slab, wall and pillar, and polished calcite and polished calcite bricks with their stairs, slabs and walls. Also adds calcite itself when Amethyst is off. Requires a game restart. Default: true")
        @Config.Name("Calcite Block Set")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_calcite_blocks")
        public boolean enableCalciteBlocks = true;

        @Config.Comment("Adds Deep Freeze packed ice bricks with stairs, slab and wall, and chiseled packed ice. Unlike packed ice they aren't slippery and need a pickaxe. Requires a game restart. Default: true")
        @Config.Name("Packed Ice Bricks")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_packed_ice_bricks")
        public boolean enablePackedIceBricks = true;

        @Config.Comment("Adds Deep Freeze snow bricks with stairs, slab and wall. They need a shovel. Requires a game restart. Default: true")
        @Config.Name("Snow Bricks")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_snow_bricks")
        public boolean enableSnowBricks = true;

        @Config.Comment("Adds Deep Freeze icicles. They hang from ice cave ceilings, grow under packed ice in the dark, melt and fall near light, and hurt whatever they land on or whatever lands on their tip. Requires a game restart. Default: true")
        @Config.Name("Icicles")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_icicles")
        public boolean enableIcicles = true;

        @Config.Comment("Adds Deep Freeze ice crystals, small ice cave crystals that give off a little light and chime on packed ice. Requires a game restart. Default: true")
        @Config.Name("Ice Crystals")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_ice_crystals")
        public boolean enableIceCrystals = true;

        @Config.Comment("Adds Deep Freeze brittle ice, found in ice cave crevasses. It cracks and breaks under players and mobs, except frostbites and strays, and needs Silk Touch to collect. Requires a game restart. Default: true")
        @Config.Name("Brittle Ice")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_brittle_ice")
        public boolean enableBrittleIce = true;

        @Config.Comment("Adds 1.17 powder snow, its bucket and cauldron. You sink in, slow down and freeze unless you wear leather armor, and leather boots let you walk on and climb it. It cancels fall damage. Zombies, husks and skeletons stuck in it turn into frostbites, zombies and strays respectively. Requires a game restart. Default: true")
        @Config.Name("Powder Snow")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_powder_snow")
        public boolean enablePowderSnow = true;

        @Config.Comment("Adds 1.19 mud, packed mud and mud bricks with stairs, slab and wall, and making mud by using a water bottle on dirt. When off, trail ruins use bricks instead of mud bricks. Requires a game restart. Default: true")
        @Config.Name("Mud")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:building_blocks.enable_mud")
        public boolean enableMud = true;
    }

    public static class Deepslate {

        @Config.Comment("Adds all deepslate content. When off, no deepslate blocks, items, recipes or ore dictionary entries exist and no deepslate generates. Requires a game restart. Default: true")
        @Config.Name("Deepslate")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:deepslate.enable_deepslate")
        public boolean enableDeepslate = true;

        @Config.Comment("Replaces stone below the Y-level threshold with deepslate.")
        @Config.Name("Deepslate Generation")
        @Config.LangKey("settings.sisyphus:deepslate.enable_deepslate_generation")
        public boolean enableDeepslateGeneration = true;

        @Config.Comment("The Y-level below which stone turns to deepslate. In worlds raised with Expanded World Height it counts from the old world bottom, and everything below that is deepslate too; 8 matches vanilla 1.18+ there. Default: 20")
        @Config.Name("Y-Level Threshold")
        @Config.RangeInt(min = 0, max = 255)
        @Config.LangKey("settings.sisyphus:deepslate.deepslate_y_threshold")
        public int deepslateYThreshold = 20;

        @Config.Comment("How many blocks deepslate blends into stone around the threshold. 0 gives a sharp line. Default: 4")
        @Config.Name("Transition Range")
        @Config.RangeInt(min = 0, max = 16)
        @Config.LangKey("settings.sisyphus:deepslate.deepslate_transition_range")
        public int deepslateTransitionRange = 4;

        @Config.Comment("Dimension IDs where stone turns to deepslate (0 Overworld, -1 Nether, 1 End). Empty means all dimensions. Default: 0")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:deepslate.deepslate_dimensions")
        public int[] deepslateDimensions = new int[]{0};

        @Config.Comment("Replaces vanilla ores below the threshold with their deepslate versions.")
        @Config.Name("Replace Ores in Deepslate")
        @Config.LangKey("settings.sisyphus:deepslate.replace_ores_with_deepslate")
        public boolean replaceOresWithDeepslate = true;

        @Config.Comment("Adds a deepslate version of each modded stone ore: a simple block (one state, no tile entity) named or ore-dictionaried as an ore. Its texture has the stone swapped for deepslate, and it keeps the original ore's drops, experience and smelting. Needs Deepslate. Requires a game restart. Default: true")
        @Config.Name("Modded Deepslate Ores")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:deepslate.enable_deepslate_mod_ores")
        public boolean enableDeepslateModOres = true;

        @Config.Comment("Ores that get a deepslate version regardless of name, as 'modid:block' or 'modid:*'. They must still be simple blocks. Requires a game restart.")
        @Config.Name("Ore Whitelist")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:deepslate.deepslate_ore_whitelist")
        public String[] deepslateOreWhitelist = new String[0];

        @Config.Comment("Ores that never get a deepslate version, as 'modid:block' or 'modid:*'. Requires a game restart.")
        @Config.Name("Ore Blacklist")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:deepslate.deepslate_ore_blacklist")
        public String[] deepslateOreBlacklist = new String[0];
    }

    public static class Plants {

        @Config.Comment("Adds the cornflower, lily of the valley and wither rose, and blue, white, black and brown dye. Requires a game restart. Default: true")
        @Config.Name("Flowers and Dyes")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_flowers")
        public boolean enableFlowers = true;

        @Config.Comment("Adds sweet berries and sweet berry bushes. Requires a game restart. Default: true")
        @Config.Name("Sweet Berries")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_sweet_berries")
        public boolean enableSweetBerries = true;

        @Config.Comment("Adds bamboo and bamboo shoots, and crafting sticks from bamboo. Requires a game restart. Default: true")
        @Config.Name("Bamboo")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_bamboo")
        public boolean enableBamboo = true;

        @Config.Comment("Adds crimson and warped plants: both nyliums, fungi, roots, nether sprouts, weeping and twisting vines, and the warped wart block. Their Nether generation is under World Generation. Requires a game restart. Default: true")
        @Config.Name("Nether Fungi")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_nether_fungi")
        public boolean enableNetherFungi = true;

        @Config.Comment("Adds the lush cave plants: azalea and azalea leaves, glow lichen, spore blossom, hanging roots and rooted dirt. Requires a game restart. Default: true")
        @Config.Name("Lush Cave Plants")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_lush_plants")
        public boolean enableLushPlants = true;

        @Config.Comment("Adds cherry leaves, which shed petals, the cherry sapling and pink petals. Needs Cherry Wood under Building Blocks. Their generation is under World Generation. Requires a game restart. Default: true")
        @Config.Name("Cherry Trees")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_cherry_trees")
        public boolean enableCherryTrees = true;

        @Config.Comment("Adds cave vines and glow berries. Requires a game restart. Default: true")
        @Config.Name("Cave Vines")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_cave_vines")
        public boolean enableCaveVines = true;

        @Config.Comment("Adds big and small dripleaf. Requires a game restart. Default: true")
        @Config.Name("Dripleaf")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:plants.enable_dripleaf")
        public boolean enableDripleaf = true;

        @Config.Comment("Flower pots hold any one-block-tall ground plant from other mods or this one (flowers, saplings, mushrooms, fungi, roots), plus Extra Potted Plants. Potted plants are drawn at three-quarter size like vanilla ones. Needs MixinBooter or FermiumBooter. Default: true")
        @Config.Name("Pot Any Small Plant")
        @Config.LangKey("settings.sisyphus:plants.pot_any_small_plant")
        public boolean potAnySmallPlant = true;

        @Config.Comment("Plants that don't grow like flowers, such as azaleas, that flower pots also hold with Pot Any Small Plant, as 'modid:block' or 'modid:*'. Default: sisyphus:azalea, sisyphus:flowering_azalea")
        @Config.Name("Extra Potted Plants")
        @Config.LangKey("settings.sisyphus:plants.extra_potted_plants")
        public String[] extraPottedPlants = {"sisyphus:azalea", "sisyphus:flowering_azalea"};

        @Config.Comment("Plants flower pots refuse with Pot Any Small Plant, as 'modid:block' or 'modid:*', for ones that look wrong potted. Vanilla pottable plants always work. Default: sisyphus:nether_sprouts, sisyphus:pink_petals")
        @Config.Name("Unpottable Plants")
        @Config.LangKey("settings.sisyphus:plants.unpottable_plants")
        public String[] unpottablePlants = {"sisyphus:nether_sprouts", "sisyphus:pink_petals"};
    }

    public static class FunctionalBlocks {

        @Config.Comment("Adds the composter. Requires a game restart. Default: true")
        @Config.Name("Composter")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_composter")
        public boolean enableComposter = true;

        @Config.Comment("Adds the barrel. Requires a game restart. Default: true")
        @Config.Name("Barrel")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_barrel")
        public boolean enableBarrel = true;

        @Config.Comment("Adds the fletching table and smithing table. The fletching table is decorative, as in vanilla; with Fletchery installed, its working fletching table is used instead. Requires a game restart. Default: true")
        @Config.Name("Fletching and Smithing Tables")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_workstations")
        public boolean enableWorkstations = true;

        @Config.Comment("Adds the blast furnace and smoker. Requires a game restart. Default: true")
        @Config.Name("Blast Furnace and Smoker")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_furnaces")
        public boolean enableFurnaces = true;

        @Config.Comment("Adds the grindstone. Requires a game restart. Default: true")
        @Config.Name("Grindstone")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_grindstone")
        public boolean enableGrindstone = true;

        @Config.Comment("Adds the stonecutter. Requires a game restart. Default: true")
        @Config.Name("Stonecutter")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_stonecutter")
        public boolean enableStonecutter = true;

        @Config.Comment("Adds the loom and banner patterns. Requires a game restart. Default: true")
        @Config.Name("Loom")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_loom")
        public boolean enableLoom = true;

        @Config.Comment("Adds the cartography table. Requires a game restart. Default: true")
        @Config.Name("Cartography Table")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_cartography_table")
        public boolean enableCartographyTable = true;

        @Config.Comment("Adds the lectern. Requires a game restart. Default: true")
        @Config.Name("Lectern")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_lectern")
        public boolean enableLectern = true;

        @Config.Comment("Lets you put a filled map on a lectern instead of a book. It shows on top, and using the lectern shows it full size. Default: true")
        @Config.Name("Lectern Holds Maps")
        @Config.LangKey("settings.sisyphus:functional_blocks.lectern_holds_maps")
        public boolean lecternHoldsMaps = true;

        @Config.Comment("Other items that fit on a lectern, by registry name with * as a wildcard: 'modid:item', 'modid:*' or '*book*'. Using the lectern uses the item as if held, which opens guide books. Blocks are ignored. Default: *book*")
        @Config.Name("Lectern Items")
        @Config.LangKey("settings.sisyphus:functional_blocks.lectern_items")
        public String[] lecternItems = {"*book*"};

        @Config.Comment("Adds the bell. Requires a game restart. Default: true")
        @Config.Name("Bell")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_bell")
        public boolean enableBell = true;

        @Config.Comment("Ringing a bell sends villagers within 32 blocks into the nearest uncrowded house for 15 seconds, as in 1.14. Villagers with no house in range stay put. Default: true")
        @Config.Name("Bell Sends Villagers Indoors")
        @Config.LangKey("settings.sisyphus:functional_blocks.bell_sends_villagers_indoors")
        public boolean bellSendsVillagersIndoors = true;

        @Config.Comment("Adds scaffolding. Requires a game restart. Default: true")
        @Config.Name("Scaffolding")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_scaffolding")
        public boolean enableScaffolding = true;

        @Config.Comment("Adds the campfire. Requires a game restart. Default: true")
        @Config.Name("Campfire")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_campfire")
        public boolean enableCampfire = true;

        @Config.Comment("Adds soul fire, the soul torch, soul lantern and soul campfire. Requires a game restart. Default: true")
        @Config.Name("Soul Fire")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_soul_fire")
        public boolean enableSoulFire = true;

        @Config.Comment("Adds the respawn anchor. Requires a game restart. Default: true")
        @Config.Name("Respawn Anchor")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_respawn_anchor")
        public boolean enableRespawnAnchor = true;

        @Config.Comment("Adds the lodestone and lodestone compass. Requires a game restart. Default: true")
        @Config.Name("Lodestone")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_lodestone")
        public boolean enableLodestone = true;

        @Config.Comment("Adds the target block. Requires a game restart. Default: true")
        @Config.Name("Target Block")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_target")
        public boolean enableTarget = true;

        @Config.Comment("Adds the six new note block instruments. Requires a game restart. Default: true")
        @Config.Name("New Note Block Sounds")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:functional_blocks.enable_note_block_sounds")
        public boolean enableNoteBlockSounds = true;
    }

    public static class ItemsAndEffects {

        @Config.Comment("Crossbow settings: durability, load time, damage and enchantments.")
        @Config.Name("Crossbow")
        @Config.LangKey("settings.sisyphus:crossbow")
        public Crossbow crossbow = new Crossbow();

        @Config.Comment("Throwing disc settings: damage, speed, range, bounces and enchantments. Enchantments add to these values.")
        @Config.Name("Throwing Discs")
        @Config.LangKey("settings.sisyphus:throwing_discs")
        public ThrowingDiscs throwingDiscs = new ThrowingDiscs();

        @Config.Comment("Adds netherite: ancient debris, scrap, ingots, blocks, tools and armor, and the smithing table upgrade from diamond. Requires a game restart. Default: true")
        @Config.Name("Netherite")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_netherite")
        public boolean enableNetherite = true;

        @Config.Comment("Upgrading to netherite needs a netherite upgrade smithing template, as in 1.20. It's found in nether fortress chests, standing in for bastions, and duplicated with diamonds and netherrack. When off, the ingot alone upgrades, as in 1.16, and no templates appear in chests. Default: true")
        @Config.Name("Netherite Upgrade Needs Template")
        @Config.LangKey("settings.sisyphus:items.netherite_needs_template")
        public boolean netheriteNeedsTemplate = true;

        @Config.Comment("Adds armor trim smithing templates, found in structures. In the smithing table they add a pattern colored by the ingot or crystal used. Needs Fletching and Smithing Tables. Requires a game restart. Default: true")
        @Config.Name("Armor Trims")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_armor_trims")
        public boolean enableArmorTrims = true;

        @Config.Comment("Adds leather horse armor. Requires a game restart. Default: true")
        @Config.Name("Leather Horse Armor")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_leather_horse_armor")
        public boolean enableLeatherHorseArmor = true;

        @Config.Comment("Adds the 1.21.2 bundle and its 16 dyed versions: a pouch that holds a stack's worth of mixed items in one slot, filled and emptied by clicking in the inventory. Requires a game restart. Default: true")
        @Config.Name("Bundles")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_bundles")
        public boolean enableBundles = true;

        @Config.Comment("Adds suspicious stew. Requires a game restart. Default: true")
        @Config.Name("Suspicious Stew")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_suspicious_stew")
        public boolean enableSuspiciousStew = true;

        @Config.Comment("Adds the Slow Falling effect, its potions and tipped arrows. Requires a game restart. Default: true")
        @Config.Name("Slow Falling")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_slow_falling")
        public boolean enableSlowFalling = true;

        @Config.Comment("Adds the Soul Speed enchantment. Requires a game restart. Default: true")
        @Config.Name("Soul Speed")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_soul_speed")
        public boolean enableSoulSpeed = true;

        @Config.Comment("Adds the Snout banner pattern. Needs the loom. Requires a game restart. Default: true")
        @Config.Name("Snout Banner Pattern")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_snout_pattern")
        public boolean enableSnoutPattern = true;

        @Config.Comment("Adds the Pigstep music disc. Requires a game restart. Default: true")
        @Config.Name("Pigstep")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_pigstep")
        public boolean enablePigstep = true;

        @Config.Comment("Adds the Otherside music disc by Lena Raine, found in stronghold corridor chests and occasionally in dungeon chests, as in 1.18. Requires a game restart. Default: true")
        @Config.Name("Otherside")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_otherside")
        public boolean enableOtherside = true;

        @Config.Comment("Adds the Deep Freeze Freezing effect. It fills a freeze meter over seven seconds, then slows and hurts every two seconds, with a frosted screen and frozen hearts. Leather armor and fire protect; undead, polar bears and snow golems are immune. Requires a game restart. Default: true")
        @Config.Name("Freezing")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_freezing")
        public boolean enableFreezing = true;

        @Config.Comment("Adds Deep Freeze ice balls, thrown like snowballs with no cooldown. Faster balls hurt more. Frostbites drop and throw them. Requires a game restart. Default: true")
        @Config.Name("Ice Balls")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_ice_ball")
        public boolean enableIceBall = true;

        @Config.Comment("Adds the Deep Freeze music disc Flurry by Hyper Potions, found in igloo basement chests. Requires a game restart. Default: true")
        @Config.Name("Music Disc Flurry")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:items.enable_music_disc_flurry")
        public boolean enableMusicDiscFlurry = true;
    }

    public static class Crossbow {

        @Config.Comment("Adds the crossbow and its enchantments. Requires a game restart. Default: true")
        @Config.Name("Enabled")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:crossbow.enabled")
        public boolean enabled = true;

        @Config.Comment("Crossbow uses before it breaks. 1.18 has 465, 1.14 had 326. Requires a game restart. Default: 465")
        @Config.Name("Durability")
        @Config.RangeInt(min = 1, max = 100000)
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:crossbow.durability")
        public int durability = 465;

        @Config.Comment("Ticks to load the crossbow (20 per second). Each Quick Charge level takes off a fifth, so Quick Charge III loads in 10 of 25. Default: 25")
        @Config.Name("Reload Time")
        @Config.RangeInt(min = 1, max = 200)
        @Config.LangKey("settings.sisyphus:crossbow.reload_time")
        public int reloadTime = 25;

        @Config.Comment("Crossbow arrow damage as a multiple of a bow arrow's. At 1, a plain arrow does 7 to 11, as in 1.14. Firework rockets aren't affected. Default: 1.0")
        @Config.Name("Damage Multiplier")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        @Config.LangKey("settings.sisyphus:crossbow.damage_multiplier")
        public double damageMultiplier = 1.0D;

        @Config.Comment("Adds Multishot, which loads three arrows or rockets at once. Requires a game restart. Default: true")
        @Config.Name("Multishot")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:crossbow.enable_multishot")
        public boolean enableMultishot = true;

        @Config.Comment("Adds Quick Charge, which loads the crossbow faster. Requires a game restart. Default: true")
        @Config.Name("Quick Charge")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:crossbow.enable_quick_charge")
        public boolean enableQuickCharge = true;

        @Config.Comment("Adds Piercing, which lets arrows pass through mobs. Requires a game restart. Default: true")
        @Config.Name("Piercing")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:crossbow.enable_piercing")
        public boolean enablePiercing = true;
    }

    public static class ThrowingDiscs {

        @Config.Comment("Adds gold, iron and diamond throwing discs, plus netherite when Netherite is on. A disc flies straight, cuts through mobs, bounces off hard blocks and returns to the thrower. Requires a game restart. Default: true")
        @Config.Name("Enabled")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:throwing_discs.enabled")
        public boolean enabled = true;

        @Config.Comment("Damage a disc adds to its material's attack damage, per mob hit. Swords add 4, so 3 makes a disc one point weaker than the same sword: 4 gold, 5 iron, 6 diamond, 7 netherite. Default: 3.0")
        @Config.Name("Damage")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:throwing_discs.damage")
        public double damage = 3.0D;

        @Config.Comment("Throw speed in blocks per tick. Each Velocity level adds 20%. Bounces speed it up, to 2.4 or this value, whichever is higher. Default: 1.1")
        @Config.Name("Speed")
        @Config.RangeDouble(min = 0.1D, max = 5.0D)
        @Config.LangKey("settings.sisyphus:throwing_discs.speed")
        public double speed = 1.1D;

        @Config.Comment("Blocks a disc flies before turning back. Reach adds 2 per level, and each bounce adds 5. Default: 12.0")
        @Config.Name("Range")
        @Config.RangeDouble(min = 1.0D, max = 64.0D)
        @Config.LangKey("settings.sisyphus:throwing_discs.range")
        public double range = 12.0D;

        @Config.Comment("The bounce at which a disc turns back. Ricochet adds 2 per level. 1 turns it back at the first block it hits. Default: 3")
        @Config.Name("Bounces")
        @Config.RangeInt(min = 1, max = 20)
        @Config.LangKey("settings.sisyphus:throwing_discs.bounces")
        public int bounces = 3;

        @Config.Comment("Durability lost per bounce. Each throw and each mob hit costs 1. Unbreaking can save some. Default: 2")
        @Config.Name("Bounce Wear")
        @Config.RangeInt(min = 0, max = 20)
        @Config.LangKey("settings.sisyphus:throwing_discs.bounce_wear")
        public int bounceWear = 2;

        @Config.Comment("Ticks before a player can throw again (20 per second). Default: 10")
        @Config.Name("Cooldown")
        @Config.RangeInt(min = 0, max = 200)
        @Config.LangKey("settings.sisyphus:throwing_discs.cooldown")
        public int cooldown = 10;

        @Config.Comment("Ticks to draw a disc back before it can be thrown, like a bow; releasing early throws nothing. 20 ticks is a second, and 0 throws instantly. On a server, the server's value applies. Default: 10")
        @Config.Name("Wind-up")
        @Config.RangeInt(min = 0, max = 100)
        @Config.LangKey("settings.sisyphus:throwing_discs.wind_up")
        public int windUp = 10;

        @Config.Comment("Adds Velocity, which makes discs fly faster. Requires a game restart. Default: true")
        @Config.Name("Velocity")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:throwing_discs.enable_velocity")
        public boolean enableVelocity = true;

        @Config.Comment("Adds Ricochet, which adds bounces and speeds them up. Requires a game restart. Default: true")
        @Config.Name("Ricochet")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:throwing_discs.enable_ricochet")
        public boolean enableRicochet = true;

        @Config.Comment("Adds Reach, which lets discs fly further before turning back. Requires a game restart. Default: true")
        @Config.Name("Reach")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:throwing_discs.enable_reach")
        public boolean enableReach = true;

        @Config.Comment("Adds Rebound, which lets a returning disc hit mobs it already hit. Requires a game restart. Default: true")
        @Config.Name("Rebound")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:throwing_discs.enable_rebound")
        public boolean enableRebound = true;
    }

    public static class Archaeology {

        @Config.Comment("Adds 1.20 archaeology: the brush, suspicious sand and gravel, pottery sherds and the decorated pot, with their advancements. Requires a game restart. Default: true")
        @Config.Name("Archaeology")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:archaeology.enable_archaeology")
        public boolean enableArchaeology = true;
    }

    public static class Mobs {

        @Config.Comment("Adds cod, salmon, pufferfish and tropical fish. When off, they don't spawn and have no spawn eggs. Requires a game restart. Default: true")
        @Config.Name("Fish")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_fish")
        public boolean enableFish = true;

        @Config.Comment("Adds the cat and its spawn egg. Requires a game restart. Default: true")
        @Config.Name("Cats")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_cats")
        public boolean enableCats = true;

        @Config.Comment("Adds the fox and its spawn egg. Requires a game restart. Default: true")
        @Config.Name("Foxes")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_foxes")
        public boolean enableFoxes = true;

        @Config.Comment("Adds the panda and its spawn egg. Requires a game restart. Default: true")
        @Config.Name("Pandas")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_pandas")
        public boolean enablePandas = true;

        @Config.Comment("Adds the brown mooshroom, and milking mooshrooms for suspicious stew. Requires a game restart. Default: true")
        @Config.Name("Brown Mooshroom")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_brown_mooshroom")
        public boolean enableBrownMooshroom = true;

        @Config.Comment("Adds the 1.17 goat and its spawn egg. Requires a game restart. Default: true")
        @Config.Name("Goats")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_goats")
        public boolean enableGoats = true;

        @Config.Comment("Adds the 1.19 goat horn. A goat drops one when it rams a log, stone, packed ice or coal, iron or emerald ore instead of its target. Each goat has two horns, each playing one of eight calls; screaming goats have their own. Needs Goats. Requires a game restart. Default: true")
        @Config.Name("Goat Horns")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_goat_horns")
        public boolean enableGoatHorns = true;

        @Config.Comment("Adds the 1.17 axolotl, its bucket and spawn egg. Requires a game restart. Default: true")
        @Config.Name("Axolotls")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_axolotls")
        public boolean enableAxolotls = true;

        @Config.Comment("Adds the wandering trader and trader llamas, with their spawning and spawn eggs. Requires a game restart. Default: true")
        @Config.Name("Wandering Trader")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_wandering_trader")
        public boolean enableWanderingTrader = true;

        @Config.Comment("Adds the 1.16.2 piglin: bartering, hunting, zombifying (zombified piglins get the new model) and guarding chest minecarts. Requires a game restart. Default: true")
        @Config.Name("Piglins")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_piglins")
        public boolean enablePiglins = true;

        @Config.Comment("Adds the hoglin and zoglin. When off, piglins have nothing to hunt. Requires a game restart. Default: true")
        @Config.Name("Hoglins")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_hoglins")
        public boolean enableHoglins = true;

        @Config.Comment("Adds the strider and the warped fungus on a stick. Requires a game restart. Default: true")
        @Config.Name("Striders")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_striders")
        public boolean enableStriders = true;

        @Config.Comment("Adds the Deep Freeze frostbite, a zombie of ice caves and snowy biomes. Its hits freeze, a quarter of them throw ice balls from range, and it turns back into a zombie when drowned. Requires a game restart. Default: true")
        @Config.Name("Frostbites")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:mobs.enable_frostbite")
        public boolean enableFrostbite = true;

        @Config.Comment("Frostbite spawn weight in ice spikes, frozen oceans and frozen rivers (zombies have 100). Ice plains and ice mountains get two fifths of this. Requires a game restart. Default: 25")
        @Config.Name("Frostbite Spawn Weight in Snowy Biomes")
        @Config.RequiresMcRestart
        @Config.RangeInt(min = 0, max = 200)
        @Config.LangKey("settings.sisyphus:mobs.frostbite_snowy_weight")
        public int frostbiteSnowyWeight = 25;
    }

    public static class WorldGeneration {

        @Config.Comment("Places the 1.14 workstations in new villages: lectern and cartography table in the library, blast furnace, smithing table and grindstone at the blacksmith, smoker at the butcher, loom and barrel in the big house, fletching table and stonecutter in small huts, a composter at each field and a bell in the well. Each needs its block to be on. Default: true")
        @Config.Name("Workstations in Villages")
        @Config.LangKey("settings.sisyphus:world_generation.enable_village_workstations")
        public boolean enableVillageWorkstations = true;

        @Config.Comment("Adds suspicious sand to desert pyramids (a hidden room under each) and desert wells (two blocks under the water), as in 1.20. Needs Archaeology. Default: true")
        @Config.Name("Suspicious Sand in Deserts")
        @Config.LangKey("settings.sisyphus:world_generation.enable_desert_archaeology")
        public boolean enableDesertArchaeology = true;

        @Config.Comment("Generates strips of powder snow, one to three blocks deep, on snowy hills and mountains, like 1.18 snowy slopes. Needs Powder Snow. Default: true")
        @Config.Name("Powder Snow")
        @Config.LangKey("settings.sisyphus:world_generation.enable_powder_snow")
        public boolean enablePowderSnow = true;

        @Config.Comment("Percent of snowy hill and mountain ground that is powder snow. Default: 10.4")
        @Config.Name("Powder Snow Coverage")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:world_generation.powder_snow_coverage")
        public double powderSnowCoverage = 10.4D;

        @Config.Comment("Overworld biomes this mod adds and how often they appear.")
        @Config.Name("Biomes")
        @Config.LangKey("settings.sisyphus:biomes")
        public Biomes biomes = new Biomes();

        @Config.Comment("Trail ruin generation, spacing and dimensions. No restart needed.")
        @Config.Name("Trail Ruins")
        @Config.LangKey("settings.sisyphus:trail_ruins")
        public TrailRuins trailRuins = new TrailRuins();

        @Config.Comment("Ocean ruin generation, spacing, dimensions and how many are large. No restart needed.")
        @Config.Name("Ocean Ruins")
        @Config.LangKey("settings.sisyphus:ocean_ruins")
        public OceanRuins oceanRuins = new OceanRuins();

        @Config.Comment("Abandoned camp generation, frequency and placement. No restart needed.")
        @Config.Name("Abandoned Camps")
        @Config.LangKey("settings.sisyphus:abandoned_camps")
        public AbandonedCamps abandonedCamps = new AbandonedCamps();

        @Config.Comment("Ruined portal generation, spacing and dimensions. No restart needed.")
        @Config.Name("Ruined Portals")
        @Config.LangKey("settings.sisyphus:ruined_portals")
        public RuinedPortals ruinedPortals = new RuinedPortals();

        @Config.Comment("Amethyst geode generation, frequency and heights. No restart needed.")
        @Config.Name("Amethyst Geodes")
        @Config.LangKey("settings.sisyphus:geodes")
        public Geodes geodes = new Geodes();

        @Config.Comment("1.18+ desert and swamp fossils: bone skeletons with coal ore at any depth, and deep ones with diamond ore in deepslate. No restart needed.")
        @Config.Name("Fossils")
        @Config.LangKey("settings.sisyphus:fossils")
        public Fossils fossils = new Fossils();

        @Config.Comment("Lush cave generation: how common, how big, big caves and how densely decorated. No restart needed.")
        @Config.Name("Lush Caves")
        @Config.LangKey("settings.sisyphus:lush_caves")
        public LushCaves lushCaves = new LushCaves();

        @Config.Comment("Deep Freeze ice cave generation: which biomes, how common, size and height, big caves, decoration and spawns. No restart needed.")
        @Config.Name("Ice Caves")
        @Config.LangKey("settings.sisyphus:ice_caves")
        public IceCaves iceCaves = new IceCaves();

        @Config.Comment("Bamboo, sweet berry bushes and flowers growing wild in vanilla biomes. Each needs its plant to be on. No restart needed.")
        @Config.Name("Wild Plants")
        @Config.LangKey("settings.sisyphus:wild_plants")
        public WildPlants wildPlants = new WildPlants();

        @Config.Comment("Ore generation in worlds raised with Expanded World Height. No restart needed.")
        @Config.Name("Ore Bands")
        @Config.LangKey("settings.sisyphus:ores")
        public Ores ores = new Ores();

        @Config.Comment("Caves in worlds raised with Expanded World Height: 1.18+ noise caves, aquifers and carvers, replacing the 1.12 caves and ravines. No restart needed.")
        @Config.Name("Caves")
        @Config.LangKey("settings.sisyphus:caves")
        public Caves caves = new Caves();

        @Config.Comment("Ores, stones and crimson and warped patches generated in the Nether. Each needs its block to be on. No restart needed.")
        @Config.Name("Nether")
        @Config.LangKey("settings.sisyphus:nether_generation")
        public NetherGeneration nether = new NetherGeneration();
    }

    public static class Biomes {

        @Config.Comment("Adds the bamboo jungle biome. Requires a game restart. Default: true")
        @Config.Name("Bamboo Jungle")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:biomes.enable_bamboo_jungle")
        public boolean enableBambooJungle = true;

        @Config.Comment("Bamboo jungle weight among warm biomes. Jungle has 10, desert 30. Requires a game restart. Default: 10")
        @Config.Name("Bamboo Jungle Weight")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:biomes.bamboo_jungle_weight")
        public int bambooJungleWeight = 10;

        @Config.Comment("Adds the cherry grove biome: pale green hills under cherry trees, with pink petals on the ground. Needs Cherry Trees under Plants. Requires a game restart. Default: true")
        @Config.Name("Cherry Grove")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:biomes.enable_cherry_grove")
        public boolean enableCherryGrove = true;

        @Config.Comment("Cherry grove weight among cool biomes. Forest, extreme hills, taiga and plains have 10 each. Requires a game restart. Default: 5")
        @Config.Name("Cherry Grove Weight")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:biomes.cherry_grove_weight")
        public int cherryGroveWeight = 5;
    }

    public static class TrailRuins {

        @Config.Comment("Generates 1.20 trail ruins: buried towers, halls, houses and roads in taigas, birch forests and jungles, with suspicious gravel holding pottery sherds. Needs Archaeology. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:trail_ruins.enabled")
        public boolean enabled = true;

        @Config.Comment("Grid size in chunks; each grid square can hold one trail ruin if it lands in a taiga, birch forest or jungle. Only affects areas not yet planned. Default: 34")
        @Config.Name("Spacing")
        @Config.RangeInt(min = 2, max = 256)
        @Config.LangKey("settings.sisyphus:trail_ruins.spacing")
        public int spacing = 34;

        @Config.Comment("Minimum chunks between two trail ruins. Kept below the spacing. Default: 8")
        @Config.Name("Separation")
        @Config.RangeInt(min = 1, max = 255)
        @Config.LangKey("settings.sisyphus:trail_ruins.separation")
        public int separation = 8;

        @Config.Comment("Dimension IDs for trail ruins (0 Overworld, -1 Nether, 1 End). Empty means all. Never in flat worlds or with structures off. Default: 0")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:trail_ruins.dimensions")
        public int[] dimensions = new int[]{0};
    }

    public static class OceanRuins {

        @Config.Comment("Generates 1.13 ocean ruins: stone brick or sandstone ruins on the ocean floor with chests and suspicious gravel or sand holding pottery sherds. Cold or warm depends on the region, since 1.12 has only one ocean type. Needs Archaeology. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:ocean_ruins.enabled")
        public boolean enabled = true;

        @Config.Comment("Grid size in chunks; each grid square can hold one ocean ruin if it lands in an ocean. Only affects areas not yet planned. Default: 20")
        @Config.Name("Spacing")
        @Config.RangeInt(min = 2, max = 256)
        @Config.LangKey("settings.sisyphus:ocean_ruins.spacing")
        public int spacing = 20;

        @Config.Comment("Minimum chunks between two ocean ruins. Kept below the spacing. Default: 8")
        @Config.Name("Separation")
        @Config.RangeInt(min = 1, max = 255)
        @Config.LangKey("settings.sisyphus:ocean_ruins.separation")
        public int separation = 8;

        @Config.Comment("Dimension IDs for ocean ruins (0 Overworld, -1 Nether, 1 End). Empty means all. Never in flat worlds or with structures off. Default: 0")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:ocean_ruins.dimensions")
        public int[] dimensions = new int[]{0};

        @Config.Comment("Percent of ocean ruins that are large. Default: 30")
        @Config.Name("Large Ruins")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:ocean_ruins.large_ruins")
        public double largeRuins = 30.0D;

        @Config.Comment("Percent of large ocean ruins surrounded by small ones. Default: 90")
        @Config.Name("Clusters")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:ocean_ruins.clusters")
        public double clusters = 90.0D;
    }

    public static class RuinedPortals {

        @Config.Comment("Generates 1.16 ruined portals: broken obsidian and crying obsidian frames on netherrack, with a gold chest. They vary by biome: half buried in deserts, overgrown in jungles, sunk in oceans and swamps, deep in mountains or underground, and blackstone in the Nether. Off when Unseen's Nether Backport is installed, unless Yield to Unseen's Nether Backport is off. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:ruined_portals.enabled")
        public boolean enabled = true;

        @Config.Comment("Grid size in chunks; each grid square can hold one ruined portal. Only affects areas not yet planned. Default: 40")
        @Config.Name("Spacing")
        @Config.RangeInt(min = 2, max = 256)
        @Config.LangKey("settings.sisyphus:ruined_portals.spacing")
        public int spacing = 40;

        @Config.Comment("Minimum chunks between two ruined portals. Kept below the spacing. Default: 15")
        @Config.Name("Separation")
        @Config.RangeInt(min = 1, max = 255)
        @Config.LangKey("settings.sisyphus:ruined_portals.separation")
        public int separation = 15;

        @Config.Comment("Dimension IDs for ruined portals (0 Overworld, -1 Nether, 1 End). Empty means all. Nether-biome dimensions get blackstone portals; the End gets none. Never in flat worlds or with structures off. Default: 0, -1")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:ruined_portals.dimensions")
        public int[] dimensions = new int[]{0, -1};
    }

    public static class AbandonedCamps {

        @Config.Comment("Generates Wilderlands abandoned camps: a white tent with a collapsed side, birch poles and cobwebs, in a worn clearing with a supply chest, bench and bedroll. They appear on flat grass in plains, savannas, forests and taigas. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:abandoned_camps.enabled")
        public boolean enabled = true;

        @Config.Comment("Grid size in chunks; each grid square can hold one camp where it has flat ground in a suitable biome. Default: 18")
        @Config.Name("Spacing")
        @Config.RangeInt(min = 4, max = 128)
        @Config.LangKey("settings.sisyphus:abandoned_camps.spacing")
        public int spacing = 18;

        @Config.Comment("Percent of grid squares with room for a camp that get one. Default: 50")
        @Config.Name("Chance")
        @Config.RangeInt(min = 0, max = 100)
        @Config.LangKey("settings.sisyphus:abandoned_camps.chance")
        public int chance = 50;

        @Config.Comment("Maximum height difference in blocks across a camp's clearing. Default: 4")
        @Config.Name("Steepest Ground")
        @Config.RangeInt(min = 0, max = 8)
        @Config.LangKey("settings.sisyphus:abandoned_camps.max_relief")
        public int maxRelief = 4;

        @Config.Comment("Minimum distance in blocks from world spawn. Default: 250")
        @Config.Name("Distance From Spawn")
        @Config.RangeInt(min = 0, max = 10000)
        @Config.LangKey("settings.sisyphus:abandoned_camps.min_spawn_distance")
        public int minSpawnDistance = 250;

        @Config.Comment("Dimension IDs for camps (0 Overworld, -1 Nether, 1 End). Empty means all. Never in flat worlds or with structures off. Default: 0")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:abandoned_camps.dimensions")
        public int[] dimensions = new int[]{0};
    }

    public static class Geodes {

        @Config.Comment("Generates amethyst geodes underground in the Overworld. Needs Amethyst under Building Blocks. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:geodes.enabled")
        public boolean enabled = true;

        @Config.Comment("One in this many chunks has a geode on average. 1 means every chunk. Default: 24")
        @Config.Name("Rarity")
        @Config.RangeInt(min = 1, max = 10000)
        @Config.LangKey("settings.sisyphus:geodes.rarity")
        public int rarity = 24;

        @Config.Comment("Lowest Y of a geode's center. Geodes reach up to seven blocks from the center. Default: 9")
        @Config.Name("Lowest Height")
        @Config.RangeInt(min = 8, max = 240)
        @Config.LangKey("settings.sisyphus:geodes.min_height")
        public int minHeight = 9;

        @Config.Comment("Highest Y of a geode's center. Default: 30")
        @Config.Name("Highest Height")
        @Config.RangeInt(min = 8, max = 240)
        @Config.LangKey("settings.sisyphus:geodes.max_height")
        public int maxHeight = 30;

        @Config.Comment("Dimension IDs for geodes (0 Overworld, -1 Nether, 1 End). Empty means all. Default: 0")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:geodes.dimensions")
        public int[] dimensions = new int[]{0};
    }

    public static class Fossils {

        @Config.Comment("Replaces the 1.12 desert and swamp fossils with the 1.18+ ones. When off, 1.12 fossils generate, always 15 to 24 blocks underground. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:fossils.enabled")
        public boolean enabled = true;

        @Config.Comment("One in this many desert or swamp chunks tries a coal fossil on average. 0 means none. Default: 64")
        @Config.Name("Rarity")
        @Config.RangeInt(min = 0, max = 1000)
        @Config.LangKey("settings.sisyphus:fossils.rarity")
        public int rarity = 64;

        @Config.Comment("Lowest Y a coal fossil aims for. It's buried 15 to 24 blocks below that point or the surface, whichever is lower. Counts from the old world bottom (Terrain Shift blocks above bedrock), so it matches vanilla 1.18+ heights at a shift of 64. Default: 0")
        @Config.Name("Lowest Height")
        @Config.RangeInt(min = -64, max = 512)
        @Config.LangKey("settings.sisyphus:fossils.min_height")
        public int minHeight = 0;

        @Config.Comment("One in this many desert or swamp chunks tries a deep diamond fossil on average. 0 means none. Default: 64")
        @Config.Name("Deep Rarity")
        @Config.RangeInt(min = 0, max = 1000)
        @Config.LangKey("settings.sisyphus:fossils.deep_rarity")
        public int deepRarity = 64;

        @Config.Comment("Lowest Y a deep diamond fossil aims for. It's buried 15 to 24 blocks below that, but never within 10 blocks of bedrock. Like Lowest Height, it counts from the old world bottom, so at a Terrain Shift of 64 the default -64 is y 0. In unraised worlds the defaults are below the world, so there are no diamond fossils. Default: -64")
        @Config.Name("Deep Lowest Height")
        @Config.RangeInt(min = -64, max = 512)
        @Config.LangKey("settings.sisyphus:fossils.deep_min_height")
        public int deepMinHeight = -64;

        @Config.Comment("Highest Y a deep diamond fossil aims for. At a Terrain Shift of 64 the default -8 is y 56. Default: -8")
        @Config.Name("Deep Highest Height")
        @Config.RangeInt(min = -64, max = 512)
        @Config.LangKey("settings.sisyphus:fossils.deep_max_height")
        public int deepMaxHeight = -8;
    }

    public static class WildPlants {

        @Config.Comment("Generates bamboo thickets in jungles. Needs Bamboo under Plants. Default: true")
        @Config.Name("Bamboo in Jungles")
        @Config.LangKey("settings.sisyphus:wild_plants.enable_bamboo")
        public boolean enableBamboo = true;

        @Config.Comment("One in this many jungle chunks has a bamboo thicket on average. Bamboo jungles have their own. Default: 3")
        @Config.Name("Bamboo Rarity")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.LangKey("settings.sisyphus:wild_plants.bamboo_rarity")
        public int bambooRarity = 3;

        @Config.Comment("Generates sweet berry bush patches in taigas. Needs Sweet Berries under Plants. Default: true")
        @Config.Name("Sweet Berries in Taigas")
        @Config.LangKey("settings.sisyphus:wild_plants.enable_sweet_berries")
        public boolean enableSweetBerries = true;

        @Config.Comment("One in this many taiga chunks has a sweet berry patch on average. Default: 6")
        @Config.Name("Sweet Berry Rarity")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.LangKey("settings.sisyphus:wild_plants.sweet_berry_rarity")
        public int sweetBerryRarity = 6;

        @Config.Comment("One in this many snowy taiga chunks has a sweet berry patch on average. Default: 25")
        @Config.Name("Sweet Berry Rarity in Snowy Taigas")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.LangKey("settings.sisyphus:wild_plants.snowy_sweet_berry_rarity")
        public int snowySweetBerryRarity = 25;

        @Config.Comment("Generates cornflowers in plains and lilies of the valley in forests. Needs Flowers and Dyes under Plants. Default: true")
        @Config.Name("Wild Flowers")
        @Config.LangKey("settings.sisyphus:wild_plants.enable_flowers")
        public boolean enableFlowers = true;

        @Config.Comment("One in this many plains chunks has a cornflower patch on average. Default: 3")
        @Config.Name("Cornflower Rarity")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.LangKey("settings.sisyphus:wild_plants.cornflower_rarity")
        public int cornflowerRarity = 3;

        @Config.Comment("One in this many forest chunks has a lily of the valley patch on average. Default: 3")
        @Config.Name("Lily of the Valley Rarity")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.LangKey("settings.sisyphus:wild_plants.lily_of_the_valley_rarity")
        public int lilyOfTheValleyRarity = 3;

        @Config.Comment("Dimension IDs for wild plants (0 Overworld, -1 Nether, 1 End). Empty means all. They still only grow in their own biomes. Default: empty")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:wild_plants.dimensions")
        public int[] dimensions = new int[]{};
    }

    public static class NetherGeneration {

        @Config.Comment("Generates crimson and warped nylium patches in Nether caves, with roots, fungi and vines, and huge fungi when Nether Wood is on. Needs Nether Fungi under Plants. Default: true")
        @Config.Name("Crimson and Warped Patches")
        @Config.LangKey("settings.sisyphus:nether_generation.enable_fungi_patches")
        public boolean enableFungiPatches = true;

        @Config.Comment("One in this many Nether chunks has a crimson or warped patch on average. Default: 6")
        @Config.Name("Crimson and Warped Patch Rarity")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.LangKey("settings.sisyphus:nether_generation.fungi_patch_rarity")
        public int fungiPatchRarity = 6;

        @Config.Comment("Generates nether gold ore in netherrack. Needs Nether Gold Ore under Building Blocks. Default: true")
        @Config.Name("Nether Gold Ore")
        @Config.LangKey("settings.sisyphus:nether_generation.enable_nether_gold")
        public boolean enableNetherGold = true;

        @Config.Comment("Nether gold ore veins tried per chunk. Default: 10")
        @Config.Name("Nether Gold Ore Veins")
        @Config.RangeInt(min = 0, max = 64)
        @Config.LangKey("settings.sisyphus:nether_generation.nether_gold_veins")
        public int netherGoldVeins = 10;

        @Config.Comment("Maximum blocks per nether gold ore vein. Default: 10")
        @Config.Name("Nether Gold Ore Vein Size")
        @Config.RangeInt(min = 1, max = 64)
        @Config.LangKey("settings.sisyphus:nether_generation.nether_gold_vein_size")
        public int netherGoldVeinSize = 10;

        @Config.Comment("Generates blackstone patches in netherrack. Needs Blackstone under Building Blocks. Default: true")
        @Config.Name("Blackstone")
        @Config.LangKey("settings.sisyphus:nether_generation.enable_blackstone")
        public boolean enableBlackstone = true;

        @Config.Comment("Blackstone patches tried per chunk. Default: 2")
        @Config.Name("Blackstone Patches")
        @Config.RangeInt(min = 0, max = 64)
        @Config.LangKey("settings.sisyphus:nether_generation.blackstone_patches")
        public int blackstonePatches = 2;

        @Config.Comment("Maximum blocks per blackstone patch. Default: 25")
        @Config.Name("Blackstone Patch Size")
        @Config.RangeInt(min = 1, max = 64)
        @Config.LangKey("settings.sisyphus:nether_generation.blackstone_patch_size")
        public int blackstonePatchSize = 25;

        @Config.Comment("Generates basalt patches in netherrack. Needs Basalt under Building Blocks. Default: true")
        @Config.Name("Basalt")
        @Config.LangKey("settings.sisyphus:nether_generation.enable_basalt")
        public boolean enableBasalt = true;

        @Config.Comment("Basalt patches tried per chunk. Default: 3")
        @Config.Name("Basalt Patches")
        @Config.RangeInt(min = 0, max = 64)
        @Config.LangKey("settings.sisyphus:nether_generation.basalt_patches")
        public int basaltPatches = 3;

        @Config.Comment("Maximum blocks per basalt patch. Default: 14")
        @Config.Name("Basalt Patch Size")
        @Config.RangeInt(min = 1, max = 64)
        @Config.LangKey("settings.sisyphus:nether_generation.basalt_patch_size")
        public int basaltPatchSize = 14;

        @Config.Comment("Hides ancient debris in netherrack, never exposed to air. Needs Netherite under Items and Effects. Default: true")
        @Config.Name("Ancient Debris")
        @Config.LangKey("settings.sisyphus:nether_generation.enable_ancient_debris")
        public boolean enableAncientDebris = true;

        @Config.Comment("Ancient debris tries per chunk. Each try places a vein of up to three blocks between Y 8 and 24, and one of up to two blocks anywhere above Y 8. Default: 1")
        @Config.Name("Ancient Debris Tries")
        @Config.RangeInt(min = 0, max = 16)
        @Config.LangKey("settings.sisyphus:nether_generation.ancient_debris_tries")
        public int ancientDebrisTries = 1;

        @Config.Comment("Dimension IDs for Nether ores, stones and patches (0 Overworld, -1 Nether, 1 End). Empty means all. They only replace netherrack. Default: -1")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:nether_generation.dimensions")
        public int[] dimensions = new int[]{-1};
    }

    public static class IceCaves {

        @Config.Comment("Generates ice caves: zones about a hundred blocks across under the listed biomes, where rock turns to packed ice and calcite, with big caves, icicles, ice crystals, snow and brittle ice crevasses. Frostbites and strays spawn there. Each part needs its content to be on. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:ice_caves.enabled")
        public boolean enabled = true;

        @Config.Comment("Biomes ice caves generate under: a biome type in capitals (SNOWY, MOUNTAIN, OCEAN), a biome name (minecraft:ice_flats), or all of a mod's biomes (somemod:*). Default: SNOWY")
        @Config.Name("Biomes")
        @Config.LangKey("settings.sisyphus:ice_caves.biomes")
        public String[] biomes = {"SNOWY"};

        @Config.Comment("Biomes ice caves never generate under, in the same format. Overrides Biomes.")
        @Config.Name("Excluded Biomes")
        @Config.LangKey("settings.sisyphus:ice_caves.excluded_biomes")
        public String[] excludedBiomes = new String[0];

        @Config.Comment("Dimension IDs for ice caves (0 Overworld, -1 Nether, 1 End). Empty means all. Default: 0")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:ice_caves.dimensions")
        public int[] dimensions = new int[]{0};

        @Config.Comment("Percent of those biomes' area with ice caves underneath. Default: 15.0")
        @Config.Name("Zone Coverage")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:ice_caves.zone_coverage")
        public double zoneCoverage = 15.0D;

        @Config.Comment("Ice zone size: 1 is about a hundred blocks across, 2 twice as wide. Total coverage stays the same, so bigger zones are fewer. Default: 1.0")
        @Config.Name("Zone Size")
        @Config.RangeDouble(min = 0.25D, max = 4.0D)
        @Config.LangKey("settings.sisyphus:ice_caves.zone_size")
        public double zoneSize = 1.0D;

        @Config.Comment("Lowest Y of the ice caves. Default: 8")
        @Config.Name("Lowest Height")
        @Config.RangeInt(min = 1, max = 250)
        @Config.LangKey("settings.sisyphus:ice_caves.min_height")
        public int minHeight = 8;

        @Config.Comment("Highest Y of the ice caves. At least ten blocks of rock always stay above them. Default: 56")
        @Config.Name("Highest Height")
        @Config.RangeInt(min = 1, max = 250)
        @Config.LangKey("settings.sisyphus:ice_caves.max_height")
        public int maxHeight = 56;

        @Config.Comment("Carves big open caves in the ice zones, like 1.18 caves, alongside the 1.12 tunnels. Large icicles and crevasses need them. Default: true")
        @Config.Name("Big Caves")
        @Config.LangKey("settings.sisyphus:ice_caves.enable_big_caves")
        public boolean enableBigCaves = true;

        @Config.Comment("Density of large icicles, icicle clusters, ice crystals, snow and crevasses: 1 matches Deep Freeze, 2 doubles it, 0 removes them. Default: 1.0")
        @Config.Name("Decoration")
        @Config.RangeDouble(min = 0.0D, max = 4.0D)
        @Config.LangKey("settings.sisyphus:ice_caves.decoration")
        public double decoration = 1.0D;

        @Config.Comment("Frostbite spawn weight in ice caves (zombies have 50, creepers 100). Default: 50")
        @Config.Name("Frostbite Spawn Weight")
        @Config.RangeInt(min = 0, max = 200)
        @Config.LangKey("settings.sisyphus:ice_caves.frostbite_weight")
        public int frostbiteWeight = 50;

        @Config.Comment("Stray spawn weight in ice caves (zombies have 50, creepers 100). Default: 10")
        @Config.Name("Stray Spawn Weight")
        @Config.RangeInt(min = 0, max = 200)
        @Config.LangKey("settings.sisyphus:ice_caves.stray_weight")
        public int strayWeight = 10;

        @Config.Comment("Tints the fog dark blue inside ice caves. Default: true")
        @Config.Name("Fog")
        @Config.LangKey("settings.sisyphus:ice_caves.fog")
        public boolean fog = true;
    }

    public static class LushCaves {

        @Config.Comment("Generates lush caves in the Overworld: zones about a hundred blocks across, roughly one fourteenth of the world, with big caves covered in moss, cave vines, spore blossoms, azaleas, pools and dripleaf, and rooted azalea trees. Their caves use the Lush Caves biome. Each part needs its content to be on. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:lush_caves.enabled")
        public boolean enabled = true;

        @Config.Comment("Percent of the Overworld in lush zones. 0 means none, 100 makes it all lush. Default: 7.5")
        @Config.Name("Zone Coverage")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.zone_coverage")
        public double zoneCoverage = 7.5D;

        @Config.Comment("Lush zone size: 1 is about a hundred blocks across, 2 twice as wide. Total coverage stays the same, so bigger zones are fewer. Default: 1.0")
        @Config.Name("Zone Size")
        @Config.RangeDouble(min = 0.25D, max = 4.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.zone_size")
        public double zoneSize = 1.0D;

        @Config.Comment("Lowest Y of decorated caves in a lush zone. Default: 8")
        @Config.Name("Lowest Height")
        @Config.RangeInt(min = 1, max = 250)
        @Config.LangKey("settings.sisyphus:lush_caves.min_height")
        public int minHeight = 8;

        @Config.Comment("Highest Y of decorated caves in a lush zone. Only caves with rock above them are decorated. Default: 56")
        @Config.Name("Highest Height")
        @Config.RangeInt(min = 1, max = 250)
        @Config.LangKey("settings.sisyphus:lush_caves.max_height")
        public int maxHeight = 56;

        @Config.Comment("Dimension IDs for lush caves (0 Overworld, -1 Nether, 1 End). Empty means all. Big caves are only carved in dimensions that generate caves like the Overworld. Default: 0")
        @Config.Name("Dimensions")
        @Config.LangKey("settings.sisyphus:lush_caves.dimensions")
        public int[] dimensions = new int[]{0};

        @Config.Comment("Carves big open caves in lush zones, like 1.18 caves, alongside the 1.12 tunnels. When off, only the tunnels are decorated. Default: true")
        @Config.Name("Big Caves")
        @Config.LangKey("settings.sisyphus:lush_caves.enable_big_caves")
        public boolean enableBigCaves = true;

        @Config.Comment("Percent of rock the big caves hollow out at a zone's center before closing off toward floor and roof. Higher means bigger halls with fewer pillars. Default: 45")
        @Config.Name("Big Cave Openness")
        @Config.RangeDouble(min = 0.0D, max = 90.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.big_cave_openness")
        public double bigCaveOpenness = 45.0D;

        @Config.Comment("Big cave hall size: 1 gives halls 40 to 60 blocks across and up to about 30 high, 2 doubles that. Default: 1.2")
        @Config.Name("Big Cave Size")
        @Config.RangeDouble(min = 0.5D, max = 3.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.big_cave_size")
        public double bigCaveSize = 1.2D;

        @Config.Comment("Lowest Y of the big caves. 1.12 fills caves with lava below 11, so lower big caves can meet lava. Default: 14")
        @Config.Name("Big Cave Lowest Height")
        @Config.RangeInt(min = 1, max = 250)
        @Config.LangKey("settings.sisyphus:lush_caves.big_cave_min_height")
        public int bigCaveMinHeight = 14;

        @Config.Comment("Highest Y of the big caves. Default: 54")
        @Config.Name("Big Cave Highest Height")
        @Config.RangeInt(min = 1, max = 250)
        @Config.LangKey("settings.sisyphus:lush_caves.big_cave_max_height")
        public int bigCaveMaxHeight = 54;

        @Config.Comment("Minimum blocks of rock between the big caves and the ground or sea floor above. Default: 10")
        @Config.Name("Big Cave Roof")
        @Config.RangeInt(min = 3, max = 64)
        @Config.LangKey("settings.sisyphus:lush_caves.big_cave_roof")
        public int bigCaveRoof = 10;

        @Config.Comment("Percent of a lush cave's ceiling covered in moss. Default: 92")
        @Config.Name("Roof Moss")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.roof_moss")
        public double roofMoss = 92.0D;

        @Config.Comment("Percent of ceiling blocks with a cave vine below. Default: 27.2")
        @Config.Name("Cave Vines")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.cave_vines")
        public double caveVines = 27.2D;

        @Config.Comment("Percent of cave vine blocks with glow berries. Default: 30")
        @Config.Name("Glow Berries")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.glow_berries")
        public double glowBerries = 30.0D;

        @Config.Comment("Maximum cave vine length in blocks. Most are one to seven blocks long, a few reach this. Vines always stop a block or two above the floor. Default: 20")
        @Config.Name("Longest Cave Vine")
        @Config.RangeInt(min = 1, max = 64)
        @Config.LangKey("settings.sisyphus:lush_caves.longest_cave_vine")
        public int longestCaveVine = 20;

        @Config.Comment("Percent of ceiling blocks with a spore blossom below. Default: 2.125")
        @Config.Name("Spore Blossoms")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.spore_blossoms")
        public double sporeBlossoms = 2.125D;

        @Config.Comment("Percent of ceiling blocks with glow lichen below, and of floor blocks with some on a wall above. Default: 3")
        @Config.Name("Glow Lichen")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.glow_lichen")
        public double glowLichen = 3.0D;

        @Config.Comment("Percent of a lush cave's floor covered in moss. Default: 95")
        @Config.Name("Floor Moss")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.floor_moss")
        public double floorMoss = 95.0D;

        @Config.Comment("Percent of floor moss with a plant on it: grass, moss carpet, tall grass or azalea. Default: 68")
        @Config.Name("Floor Plants")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.floor_plants")
        public double floorPlants = 68.0D;

        @Config.Comment("Percent of floor blocks that start a clay pool. Pools are large, so a little goes a long way. Default: 0.8")
        @Config.Name("Clay Pools")
        @Config.RangeDouble(min = 0.0D, max = 10.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.clay_pools")
        public double clayPools = 0.8D;

        @Config.Comment("Maximum clay pool radius in blocks. Pools reach from two less than this up to this. Default: 5")
        @Config.Name("Largest Clay Pool")
        @Config.RangeInt(min = 2, max = 7)
        @Config.LangKey("settings.sisyphus:lush_caves.largest_clay_pool")
        public int largestClayPool = 5;

        @Config.Comment("Average rooted azalea trees per chunk in a lush zone. Default: 1.5")
        @Config.Name("Rooted Azalea Trees")
        @Config.RangeDouble(min = 0.0D, max = 8.0D)
        @Config.LangKey("settings.sisyphus:lush_caves.rooted_azalea_trees")
        public double rootedAzaleaTrees = 1.5D;
    }

    public static class Gameplay {

        @Config.Comment("Hoes take Efficiency, Fortune and Silk Touch (from books at an anvil, since the enchanting table won't offer them) and break leaves, hay bales, sponges, wart blocks, targets and shroomlights faster, as in 1.16. Requires a game restart. Default: true")
        @Config.Name("Enchanted and Faster Hoes")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:gameplay.enable_hoe_enchanting")
        public boolean enableHoeEnchanting = true;

        @Config.Comment("Mending as in 1.16: experience repairs every damaged Mending item you carry in turn before filling the experience bar. When off, it picks one Mending item at random, and the experience goes to the bar if that item isn't damaged. Default: true")
        @Config.Name("Mending Repairs First")
        @Config.LangKey("settings.sisyphus:gameplay.enable_mending_repair_first")
        public boolean enableMendingRepairFirst = true;

        @Config.Comment("Enchanting tables give light level 7, as in 1.18. Needs MixinBooter or FermiumBooter. Existing tables light up once a nearby block changes. Default: true")
        @Config.Name("Enchanting Table Light")
        @Config.LangKey("settings.sisyphus:gameplay.enable_enchanting_table_light")
        public boolean enableEnchantingTableLight = true;

        @Config.Comment("Adds 1.13 bubble columns: water sources over soul sand push things up and over magma blocks pull them down, boats on top rock and then get launched or sunk, and columns refill air. Magma no longer dries up water above it. Needs MixinBooter or FermiumBooter. Existing water becomes a column once a neighboring block changes. Requires a game restart. Default: true")
        @Config.Name("Bubble Columns")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:gameplay.enable_bubble_columns")
        public boolean enableBubbleColumns = true;

        @Config.Comment("Dispensers saddle pigs, striders and tamed horses, donkeys and mules, shear sheep, mooshrooms and snow golems, and charge respawn anchors with glowstone, as in 1.16. Requires a game restart. Default: true")
        @Config.Name("Dispenser Behaviors")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:gameplay.enable_dispenser_behaviors")
        public boolean enableDispenserBehaviors = true;

        @Config.Comment("Burning arrows light unlit campfires and soul campfires they hit, as in 1.16. Default: true")
        @Config.Name("Burning Arrows Light Campfires")
        @Config.LangKey("settings.sisyphus:gameplay.enable_campfire_arrows")
        public boolean enableCampfireArrows = true;

        @Config.Comment("The wither can be built on soul soil as well as soul sand, as in 1.16. Needs Soul Soil. Requires a game restart. Default: true")
        @Config.Name("Wither on Soul Soil")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:gameplay.enable_soul_soil_wither")
        public boolean enableSoulSoilWither = true;

        @Config.Comment("Endermen pick up Nether nylium, roots and fungi and stop picking up netherrack, as in 1.16. Requires a game restart. Default: true")
        @Config.Name("Endermen Take Nether Plants")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:gameplay.enable_endermen_nether_plants")
        public boolean enableEndermenNetherPlants = true;

        @Config.Comment("Horses, donkeys and mules follow players holding golden carrots or golden apples, and llamas follow hay bales, as in 1.18. Default: true")
        @Config.Name("Animals Follow Food")
        @Config.LangKey("settings.sisyphus:gameplay.enable_animals_following_food")
        public boolean enableAnimalsFollowingFood = true;

        @Config.Comment("Evokers, vindicators and illusioners no longer attack baby villagers, as in 1.18. Default: true")
        @Config.Name("Illagers Spare Baby Villagers")
        @Config.LangKey("settings.sisyphus:gameplay.enable_illagers_sparing_babies")
        public boolean enableIllagersSparingBabies = true;

        @Config.Comment("Hostile mobs only spawn naturally in the Overworld at block light 0, as in 1.18, instead of up to 7. One torch clears its surroundings, which makes the game easier. Spawners are unaffected. Default: false")
        @Config.Name("Hostile Mobs Spawn Only in Darkness")
        @Config.LangKey("settings.sisyphus:gameplay.enable_dark_only_spawning")
        public boolean enableDarkOnlySpawning = false;

        @Config.Comment("Ice, packed ice and frosted ice sound like ice instead of glass, as in Deep Freeze, and frozen lakes creak now and then. Packed ice bricks and brittle ice use the same sounds. Requires a game restart. Default: true")
        @Config.Name("Ice Sounds")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:gameplay.enable_ice_sounds")
        public boolean enableIceSounds = true;

        @Config.Comment("A single chest or trapped chest on a jukebox feeds it discs one after another and takes each back when it ends, as in Deep Freeze. The jukebox also gets its Deep Freeze look. Requires a game restart. Default: true")
        @Config.Name("Jukebox Playlists")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:gameplay.enable_jukebox_playlists")
        public boolean enableJukeboxPlaylists = true;

        @Config.Comment("Song length in seconds for modded discs whose sound file can't be read. Default: 180")
        @Config.Name("Default Song Length")
        @Config.RangeInt(min = 10, max = 3600)
        @Config.LangKey("settings.sisyphus:gameplay.jukebox_default_song_length")
        public int jukeboxDefaultSongLength = 180;

        @Config.Comment("Song lengths in seconds for discs that get it wrong, as 'modid:item=seconds'.")
        @Config.Name("Song Lengths")
        @Config.LangKey("settings.sisyphus:gameplay.jukebox_song_lengths")
        public String[] jukeboxSongLengths = new String[0];

        @Config.Comment("Mobs riding a minecart, boat or another mob no longer despawn, as in 1.16. Default: true")
        @Config.Name("Riding Mobs Don't Despawn")
        @Config.LangKey("settings.sisyphus:gameplay.enable_riding_mobs_persist")
        public boolean enableRidingMobsPersist = true;

        @Config.Comment("Minecart drops and crafting, rail placement, pushing, and the 1.21 improved movement with its top speed.")
        @Config.Name("Minecarts")
        @Config.LangKey("settings.sisyphus:minecarts")
        public Minecarts minecarts = new Minecarts();

        @Config.Comment("The trading screen, levels, jobs, prices and looks of villagers.")
        @Config.Name("Villagers")
        @Config.LangKey("settings.sisyphus:villagers")
        public Villagers villagers = new Villagers();
    }

    public static class Villagers {

        @Config.Comment("The 1.14 trading screen: every trade in a scrollable list, the villager's level and experience bar, and old prices struck through. Clicking a trade moves its payment from your inventory into the slots, and the Repeat Trade key (R by default) does it again. Items left in the payment slots go back into your inventory when you close it. Default: true")
        @Config.Name("New Trading Screen")
        @Config.LangKey("settings.sisyphus:villagers.enable_trading_screen")
        public boolean enableTradingScreen = true;

        @Config.Comment("Villagers as in 1.14 and later: they take their job from a job site block, gain experience and five levels by trading, offer the current vanilla trades, restock at their job site up to twice a day, raise prices on trades in demand, and keep it all when turned into zombie villagers. Existing villagers keep their trades, but need a job site block to restock. Requires a game restart. Default: true")
        @Config.Name("Villager Levels and Jobs")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:villagers.enable_levels")
        public boolean enableLevels = true;

        @Config.Comment("Villagers remember players: trading lowers prices a little, curing a zombie villager lowers them a lot, and hurting or killing villagers raises them. Villagers share what they know. Needs Villager Levels and Jobs. Default: true")
        @Config.Name("Villager Reputation")
        @Config.LangKey("settings.sisyphus:villagers.enable_reputation")
        public boolean enableReputation = true;

        @Config.Comment("Villagers and zombie villagers dress for their biome and profession, wear a badge for their level, and use the new baby models. Requires a game restart. Default: true")
        @Config.Name("Villager Outfits")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:villagers.enable_outfits")
        public boolean enableOutfits = true;
    }

    public static class Minecarts {

        @Config.Comment("Minecarts move as in the 1.21 Minecart Improvements experiment: smooth on track, turning through curves, keeping speed off ramps and tilting in the air, settling between slopes, and no stacking. Off by default, as in vanilla, since it changes how existing tracks behave. Vanilla minecarts only. Requires a game restart. Default: false")
        @Config.Name("Improved Movement")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:minecarts.enable_improved_movement")
        public boolean enableImprovedMovement = false;

        @Config.Comment("Minecart top speed in blocks per second with Improved Movement. 8 is the current speed. Very fast carts can outrun chunk loading. Default: 8")
        @Config.Name("Max Speed")
        @Config.RangeInt(min = 1, max = 1000)
        @Config.LangKey("settings.sisyphus:minecarts.max_speed")
        public int maxSpeed = 8;

        @Config.Comment("Your view turns with the minecart through curves. Needs Improved Movement. Client-side option. Default: false")
        @Config.Name("Rotate with Minecarts")
        @Config.LangKey("settings.sisyphus:minecarts.rotate_with_minecarts")
        public boolean rotateWithMinecarts = false;

        @Config.Comment("Chest, furnace, hopper and TNT minecarts drop as one item instead of a minecart and a block, and are crafted from the two in any arrangement, as in 1.19. Requires a game restart. Default: true")
        @Config.Name("Drop Whole")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:minecarts.enable_whole_drops")
        public boolean enableWholeDrops = true;

        @Config.Comment("Rails can go on glass, ice, glowstone, sea lanterns, leaves and any block with a full top, and a lone rail faces the way you look, as in 1.15. Default: true")
        @Config.Name("Rail Placement")
        @Config.LangKey("settings.sisyphus:minecarts.enable_rail_placement")
        public boolean enableRailPlacement = true;

        @Config.Comment("Movement keys only nudge a stopped minecart you ride, in the pressed direction, and riding mobs stop pushing carts, as in 1.14. When off, forward pushes it hard toward where you look. Default: true")
        @Config.Name("Slower Pushing")
        @Config.LangKey("settings.sisyphus:minecarts.enable_slow_pushing")
        public boolean enableSlowPushing = true;

        @Config.Comment("Furnace minecarts keep pushing through every curve instead of stalling, as in 1.15. Default: true")
        @Config.Name("Furnace Minecarts Take Corners")
        @Config.LangKey("settings.sisyphus:minecarts.enable_furnace_corners")
        public boolean enableFurnaceCorners = true;
    }

    public static class Extras {

        @Config.Comment("Adds the 1.14 advancements, except the pillager ones. Requires a game restart. Default: true")
        @Config.Name("New Advancements")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:extras.enable_advancements")
        public boolean enableAdvancements = true;

        @Config.Comment("Adds the /teammsg, /schedule and /loot commands. Requires a game restart. Default: true")
        @Config.Name("New Commands")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:extras.enable_commands")
        public boolean enableCommands = true;

        @Config.Comment("Adds the new title screen splash texts. Requires a game restart. Default: true")
        @Config.Name("New Splash Texts")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:extras.enable_splash_texts")
        public boolean enableSplashTexts = true;
    }

    public static class Compatibility {

        @Config.Comment("With Unseen's Nether Backport installed, turns off the Nether Update content it also adds: netherite, blackstone, basalt, nether gold ore, chains, crying obsidian, soul soil, shroomlight, soul fire with its torch, lantern and campfire, the respawn anchor, lodestone, crimson and warped plants and wood, Soul Speed, Pigstep, piglins, hoglins and striders. The target block, snout pattern, nether brick variants and smaller tweaks (hoes, wither, dispensers, endermen, Mending) stay. Your config values aren't changed. Set to false to keep both and accept duplicates. Requires a game restart. Default: true")
        @Config.Name("Yield to Unseen's Nether Backport")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:compatibility.yield_to_unseens_nether_backport")
        public boolean yieldToUnseensNetherBackport = true;

        @Config.Comment("With Depths Update installed, turns off the 1.17 cave content it also adds, avoiding duplicates and two deepslate layers: deepslate (blocks, recipes, generation and modded deepslate ores), moss, amethyst (with calcite, smooth basalt, tinted glass and geodes), lush cave plants and glow lichen, cave vines, dripleaf and lush caves. Candles and anything outside the 1.17 caves stay. Your config values aren't changed. If you turn any of these off in Depths Update, turn this off too, or neither mod will have it. Set to false to keep both and accept duplicates. Requires a game restart. Default: true")
        @Config.Name("Yield to Depths Update")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:compatibility.yield_to_depths_update")
        public boolean yieldToDepthsUpdate = true;

        @Config.Comment("With Deeper Depths installed, leaves the deepslate blocks to it: deepslate, cobbled, polished and chiseled deepslate, bricks and tiles with their cracked versions, stairs, slabs, walls and reinforced deepslate, with their recipes. This mod's deepslate layer and ores stay, made of Deeper Depths' deepslate, since it has no ores or layer of its own. Set to false to keep both and accept duplicates. Requires a game restart. Default: true")
        @Config.Name("Yield to Deeper Depths")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:compatibility.yield_to_deeper_depths")
        public boolean yieldToDeeperDepths = true;

        @Config.Comment("With Quark installed, leaves the spruce, birch, jungle, acacia and dark oak bookshelves to it, avoiding duplicate recipes. Crimson and warped bookshelves stay. If you turn Quark's bookshelves off, turn this off too, or neither mod will have them. Requires a game restart. Default: true")
        @Config.Name("Yield to Quark")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:compatibility.yield_to_quark")
        public boolean yieldToQuark = true;

        @Config.Comment("Opens Future MC worlds with this mod in its place. Remove Future MC, and its blocks, items, tile entities (with contents) and mobs become this mod's as each chunk first loads. Content this mod lacks (bees, honey, trident, scute, nautilus shell, globe pattern) is left as missing content, as with any removed mod; blue ice becomes packed ice, the new wooden trapdoors become oak, and fish buckets become water buckets. Does nothing while Future MC is installed. Back up the world first. Requires a game restart. Default: true")
        @Config.Name("Convert Future MC Worlds")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:compatibility.convert_future_mc_worlds")
        public boolean convertFutureMCWorlds = true;

        @Config.Comment("Shows a Brushing tab in JEI with what each place's suspicious sand and gravel can hold and the odds. Turn off to keep it a surprise. On a server, the server's setting applies and is sent to players when they join. Default: true")
        @Config.Name("Show Brushing in JEI")
        @Config.LangKey("settings.sisyphus:compatibility.show_brushing_in_jei")
        public boolean showBrushingInJei = true;

        @Config.Comment("With Fletchery installed, its working fletching table replaces this mod's decorative one in recipes and villages, with the same recipe. Set to false to keep this mod's. Requires a game restart. Default: true")
        @Config.Name("Fletchery Integration")
        @Config.RequiresMcRestart
        @Config.LangKey("settings.sisyphus:compatibility.fletchery_integration")
        public boolean fletcheryIntegration = true;

        @Config.Comment("With Oceanic Expanse installed, ocean ruins get its drowned, which stay where they spawn. Set to false to leave them out. Default: true")
        @Config.Name("Oceanic Expanse Integration")
        @Config.LangKey("settings.sisyphus:compatibility.oceanic_expanse_integration")
        public boolean oceanicExpanseIntegration = true;

        @Config.Comment("When Expanded World Height makes the Overworld tall enough, raises new worlds by Terrain Shift blocks. Land, sea, ocean monuments and woodland mansions move up, ores follow the bands under World Generation, and the space below is stone and deepslate down to bedrock, like the 1.18+ deep layer. Existing worlds keep their shape. Default: true")
        @Config.Name("Expanded World Height Integration")
        @Config.LangKey("settings.sisyphus:compatibility.expanded_world_height_integration")
        public boolean expandedWorldHeightIntegration = true;

        @Config.Comment("How many blocks new worlds are raised with Expanded World Height. At 64, y 0 of 1.18+ is y 64 here, so heights in this file match vanilla 1.18+. Capped at what the Overworld has room for. New worlds only. Default: 64")
        @Config.Name("Terrain Shift")
        @Config.RangeInt(min = 0, max = 192)
        @Config.LangKey("settings.sisyphus:compatibility.terrain_shift")
        public int terrainShift = 64;
    }

    public static class Ores {

        @Config.Comment("In worlds raised with Expanded World Height, generates Overworld ores from Bands instead of the 1.12 ores, which stop at the old world bottom. Unraised worlds keep 1.12 ores. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:ores.enabled")
        public boolean enabled = true;

        @Config.Comment("Ore bands for raised worlds, one per line: block, vein size, uniform or trapezoid, min height, max height, tries per chunk, air discard chance, and optional biome types. Blocks take optional metadata (minecraft:stone:1). Heights count from the old world bottom (Terrain Shift blocks above bedrock), so they can be negative and match 1.18+ heights at a shift of 64. Trapezoid peaks halfway and thins toward both ends; heights outside the world generate nothing. Tries are a number, a range (0-1) or a fraction (1/9 is one try per nine chunks). Air discard chance is how often a vein block touching air is skipped. Biome types are Forge biome dictionary types joined with | (MOUNTAIN, MESA). Veins replace stone, granite, diorite and andesite, and become deepslate ores below the deepslate level. Defaults are the Minecraft 26.3 ores minus copper and tuff.")
        @Config.Name("Bands")
        @Config.LangKey("settings.sisyphus:ores.bands")
        public String[] bands = {
                "minecraft:coal_ore, 17, uniform, 136, 320, 30, 0",
                "minecraft:coal_ore, 17, trapezoid, 0, 192, 20, 0.5",
                "minecraft:iron_ore, 9, trapezoid, 80, 384, 90, 0",
                "minecraft:iron_ore, 9, trapezoid, -24, 56, 10, 0",
                "minecraft:iron_ore, 4, uniform, -64, 72, 10, 0",
                "minecraft:gold_ore, 9, trapezoid, -64, 32, 4, 0.5",
                "minecraft:gold_ore, 9, uniform, -64, -48, 0-1, 0.5",
                "minecraft:gold_ore, 9, uniform, 32, 256, 50, 0, MESA",
                "minecraft:redstone_ore, 8, uniform, -64, 15, 4, 0",
                "minecraft:redstone_ore, 8, trapezoid, -96, -32, 8, 0",
                "minecraft:diamond_ore, 4, trapezoid, -144, 16, 7, 0.5",
                "minecraft:diamond_ore, 8, uniform, -64, -4, 2, 0.5",
                "minecraft:diamond_ore, 12, trapezoid, -144, 16, 1/9, 0.7",
                "minecraft:diamond_ore, 8, trapezoid, -144, 16, 4, 1",
                "minecraft:lapis_ore, 7, trapezoid, -32, 32, 2, 0",
                "minecraft:lapis_ore, 7, uniform, -64, 64, 4, 1",
                "minecraft:emerald_ore, 3, trapezoid, -16, 480, 100, 0, MOUNTAIN",
                "minecraft:monster_egg:0, 9, uniform, -64, 63, 14, 0, MOUNTAIN",
                "minecraft:dirt, 33, uniform, 0, 160, 7, 0",
                "minecraft:gravel, 33, uniform, -64, 320, 14, 0",
                "minecraft:stone:1, 64, uniform, 64, 128, 1/6, 0",
                "minecraft:stone:1, 64, uniform, 0, 60, 2, 0",
                "minecraft:stone:3, 64, uniform, 64, 128, 1/6, 0",
                "minecraft:stone:3, 64, uniform, 0, 60, 2, 0",
                "minecraft:stone:5, 64, uniform, 64, 128, 1/6, 0",
                "minecraft:stone:5, 64, uniform, 0, 60, 2, 0"
        };
    }

    public static class Caves {

        @Config.Comment("In worlds raised with Expanded World Height, generates 1.18+ caves from bedrock up instead of the 1.12 caves and ravines: cheese caves with pillars, spaghetti tunnels, noodle caves, surface entrances, aquifers, and the 1.18+ tunnels and canyons. Unraised worlds keep 1.12 caves. Lush and ice zone big caves are carved either way. Default: true")
        @Config.Name("Enabled")
        @Config.LangKey("settings.sisyphus:caves.enabled")
        public boolean enabled = true;

        @Config.Comment("Huge open caverns. Default: true")
        @Config.Name("Cheese Caves")
        @Config.LangKey("settings.sisyphus:caves.cheese_caves")
        public boolean cheeseCaves = true;

        @Config.Comment("Stone pillars from floor to ceiling in cheese caves. Default: true")
        @Config.Name("Pillars")
        @Config.LangKey("settings.sisyphus:caves.pillars")
        public boolean pillars = true;

        @Config.Comment("Long, wide winding tunnels, some reaching the surface. Default: true")
        @Config.Name("Spaghetti Caves")
        @Config.LangKey("settings.sisyphus:caves.spaghetti_caves")
        public boolean spaghettiCaves = true;

        @Config.Comment("Openings from the surface down into the caves, besides spaghetti tunnels that reach it. Default: true")
        @Config.Name("Cave Entrances")
        @Config.LangKey("settings.sisyphus:caves.cave_entrances")
        public boolean caveEntrances = true;

        @Config.Comment("Thin, twisting tunnels one to five blocks wide. Default: true")
        @Config.Name("Noodle Caves")
        @Config.LangKey("settings.sisyphus:caves.noodle_caves")
        public boolean noodleCaves = true;

        @Config.Comment("Noise cave scale: 1 matches vanilla, 2 makes caverns, tunnels and pillars twice as large and further apart, 0.5 half as large. Default: 1.0")
        @Config.Name("Cave Size")
        @Config.RangeDouble(min = 0.5D, max = 2.0D)
        @Config.LangKey("settings.sisyphus:caves.cave_size")
        public double caveSize = 1.0D;

        @Config.Comment("How much rock cheese caverns hollow out: 100 matches vanilla, higher means bigger and more common caverns, 0 leaves only a few. Default: 100.0")
        @Config.Name("Cavern Openness")
        @Config.RangeDouble(min = 0.0D, max = 200.0D)
        @Config.LangKey("settings.sisyphus:caves.cavern_openness")
        public double cavernOpenness = 100.0D;

        @Config.Comment("Minimum rock between the ground and the big caverns and flat tunnels below. Entrances, spaghetti and noodle caves still reach the surface. Vanilla keeps about 9. Default: 9")
        @Config.Name("Surface Rock")
        @Config.RangeInt(min = 3, max = 32)
        @Config.LangKey("settings.sisyphus:caves.surface_rock")
        public int surfaceRock = 9;

        @Config.Comment("Fills caves with water and lava at their own levels, with stone walls between and lava lakes deep down. When off, caves stay dry except for lava at the very bottom. Default: true")
        @Config.Name("Aquifers")
        @Config.LangKey("settings.sisyphus:caves.aquifers")
        public boolean aquifers = true;

        @Config.Comment("Percent of chunks where 1.18+ tunnels start, between the bottom and Y 180. Default: 15.0")
        @Config.Name("Tunnel Chance")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:caves.tunnel_chance")
        public double tunnelChance = 15.0D;

        @Config.Comment("Percent of chunks where extra tunnels start, below Y 47. Default: 7.0")
        @Config.Name("Deep Tunnel Chance")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:caves.deep_tunnel_chance")
        public double deepTunnelChance = 7.0D;

        @Config.Comment("Percent of chunks where a canyon starts, between Y 10 and 67. Default: 1.0")
        @Config.Name("Canyon Chance")
        @Config.RangeDouble(min = 0.0D, max = 100.0D)
        @Config.LangKey("settings.sisyphus:caves.canyon_chance")
        public double canyonChance = 1.0D;
    }
}
