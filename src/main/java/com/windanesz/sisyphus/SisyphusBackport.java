package com.windanesz.sisyphus;

import com.windanesz.biomesbelow.api.CaveZones;
import com.windanesz.sisyphus.capability.FreezeCapability;
import com.windanesz.sisyphus.capability.VillagerCapability;
import com.windanesz.sisyphus.command.CommandRegistry;
import com.windanesz.sisyphus.integration.ModdedDeepslateOres;
import com.windanesz.sisyphus.integration.deeperdepths.SBDeeperDepthsIntegration;
import com.windanesz.sisyphus.integration.expandedheight.SBExpandedHeightIntegration;
import com.windanesz.sisyphus.integration.fletchery.SBFletcheryIntegration;
import com.windanesz.sisyphus.integration.futuremc.SBFutureMCIntegration;
import com.windanesz.sisyphus.integration.jei.SBJEIIntegration;
import com.windanesz.sisyphus.integration.oceanicexpanse.SBOceanicExpanseIntegration;
import com.windanesz.sisyphus.inventory.ModGuiHandler;
import com.windanesz.sisyphus.packet.ModPacketHandler;
import com.windanesz.sisyphus.recipe.StrippingRecipes;
import com.windanesz.sisyphus.registry.*;
import com.windanesz.sisyphus.sisyphus.Tags;
import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import com.windanesz.sisyphus.worldgen.WorldGenDeepslate;
import com.windanesz.sisyphus.worldgen.WorldGenFossils;
import com.windanesz.sisyphus.worldgen.WorldGenGeodes;
import com.windanesz.sisyphus.worldgen.WorldGenNetherFungi;
import com.windanesz.sisyphus.worldgen.WorldGenNetherOres;
import com.windanesz.sisyphus.worldgen.WorldGenOres;
import com.windanesz.sisyphus.worldgen.WorldGenPowderSnow;
import com.windanesz.sisyphus.worldgen.camps.WorldGenAbandonedCamps;
import com.windanesz.sisyphus.worldgen.cave.NoiseCaves;
import com.windanesz.sisyphus.worldgen.cave.WorldGenIceCaves;
import com.windanesz.sisyphus.worldgen.cave.WorldGenLushCaves;
import com.windanesz.sisyphus.worldgen.ruins.WorldGenRuins;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.apache.logging.log4j.Logger;

@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION, acceptedMinecraftVersions = "1.12.2",
        dependencies = "required-after:azurelib@[1.1.5,);required-after:biomesbelowapi@[1.0.0,)")
public class SisyphusBackport {

    public static final String MODID = Tags.MOD_ID;
    public static final String NAME = Tags.MOD_NAME;

    public static Logger logger;

    @Mod.Instance(Tags.MOD_ID)
    public static SisyphusBackport instance;

    @SidedProxy(clientSide = "com.windanesz.sisyphus.client.ClientProxy", serverSide = "com.windanesz.sisyphus.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void construct(FMLConstructionEvent event) {
        ModEntities.addCreatureTypes();
        proxy.construct();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        // Before anything is registered (content yields to other mods) and before any world is read (Future MC worlds)
        SBDeeperDepthsIntegration.init();
        SBFletcheryIntegration.init();
        SBFutureMCIntegration.init();
        SBOceanicExpanseIntegration.init();
        SBExpandedHeightIntegration.init();
        SBJEIIntegration.init();
        ModTileEntities.register();
        FreezeCapability.register();
        VillagerCapability.register();
        MinecraftForge.TERRAIN_GEN_BUS.register(NoiseCaves.VanillaCaves.class);
        MinecraftForge.TERRAIN_GEN_BUS.register(WorldGenFossils.class);
        MinecraftForge.ORE_GEN_BUS.register(WorldGenOres.class);
        WorldGenRuins.registerStructures();
        proxy.registerRenderers();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // First, where the ores of 1.12 are made, so the caves after it cut through them
        // Below the zones of other mods, which get priority 0 unless they ask for another
        WorldGenLushCaves.register();
        // After the lush caves, which take the place of ice where they meet, and before the deepslate, which the stone left in the ice turns to
        WorldGenIceCaves.register();
        CaveZones.registerHeightOffset(TerrainShiftManager::of);
        GameRegistry.registerWorldGenerator(new WorldGenOres(), 0);
        GameRegistry.registerWorldGenerator(new WorldGenRuins(), 4);
        GameRegistry.registerWorldGenerator(new WorldGenNetherOres(), 5);
        GameRegistry.registerWorldGenerator(new WorldGenNetherFungi(), 6);
        GameRegistry.registerWorldGenerator(new WorldGenGeodes(), 7);
        GameRegistry.registerWorldGenerator(new WorldGenPowderSnow(), 10);
        GameRegistry.registerWorldGenerator(new WorldGenAbandonedCamps(), Integer.MAX_VALUE - 1);
        // Runs last, so the ores of other mods are already there to be swapped
        GameRegistry.registerWorldGenerator(new WorldGenDeepslate(), Integer.MAX_VALUE);
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new ModGuiHandler());
        ModPacketHandler.initPackets();
        proxy.registerParticles();
        // Before the proxy, which puts the new kind of enchantment into the creative tab
        ModEnchantments.registerHoeEnchanting();
        proxy.init();
        ModRecipes.registerSmelting();
        ModBlocks.registerFlammability();
        ModPotions.registerBrewing();
        ModSounds.applyIceSounds();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        ModItems.registerOreDictionary();
        ModdedDeepslateOres.registerRecipes();
        StrippingRecipes.registerDefaults();
        ModEntities.registerSpawns();
        ModEntities.registerWitherPatterns();
        ModEntities.registerEndermanCarriables();
        ModItems.registerDispenserBehaviors();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        CommandRegistry.register(event);
    }
}
