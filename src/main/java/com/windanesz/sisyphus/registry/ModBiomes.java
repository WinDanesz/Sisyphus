package com.windanesz.sisyphus.registry;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.entity.living.EntityFrostbite;
import com.windanesz.sisyphus.worldgen.biome.BiomeBambooJungle;
import com.windanesz.sisyphus.worldgen.biome.BiomeCherryGrove;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.monster.EntityZombieVillager;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.List;

@GameRegistry.ObjectHolder(SisyphusBackport.MODID)
@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class ModBiomes {

    public static final Biome lush_caves = ModBlocks.placeholder();
    public static final Biome ice_caves = ModBlocks.placeholder();

    private ModBiomes() {
    }

    @SubscribeEvent
    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        IForgeRegistry<Biome> registry = event.getRegistry();
        // Only reported inside the cave zones, so they are not added to BiomeManager
        Biome lush = new Biome(new Biome.BiomeProperties("Lush Caves").setTemperature(0.5F).setRainfall(0.5F)) {
        };
        lush.getSpawnableList(EnumCreatureType.CREATURE).clear();
        lush.setRegistryName(SisyphusBackport.MODID, "lush_caves");
        registry.register(lush);
        BiomeDictionary.addTypes(lush, BiomeDictionary.Type.LUSH, BiomeDictionary.Type.WET, BiomeDictionary.Type.getType("UNDERGROUND"));
        Biome ice = new BiomeIceCaves();
        ice.setRegistryName(SisyphusBackport.MODID, "ice_caves");
        registry.register(ice);
        // Not SNOWY, which would give it the frostbites of the snowy biomes and other mods' snow mobs as well
        BiomeDictionary.addTypes(ice, BiomeDictionary.Type.COLD, BiomeDictionary.Type.getType("UNDERGROUND"));

        if (Settings.isContentEnabled("cherry_grove")) {
            Biome grove = new BiomeCherryGrove();
            grove.setRegistryName(SisyphusBackport.MODID, "cherry_grove");
            registry.register(grove);
            BiomeDictionary.addTypes(grove, BiomeDictionary.Type.FOREST, BiomeDictionary.Type.HILLS, BiomeDictionary.Type.LUSH);
            BiomeManager.addBiome(BiomeManager.BiomeType.COOL, new BiomeManager.BiomeEntry(grove, Settings.worldGeneration.biomes.cherryGroveWeight));
        }
        if (!Settings.worldGeneration.biomes.enableBambooJungle || !Settings.plants.enableBamboo) {
            return;
        }
        Biome biome = new BiomeBambooJungle();
        biome.setRegistryName(SisyphusBackport.MODID, "bamboo_jungle");
        registry.register(biome);

        BiomeDictionary.addTypes(biome, BiomeDictionary.Type.JUNGLE, BiomeDictionary.Type.HOT, BiomeDictionary.Type.WET,
                BiomeDictionary.Type.DENSE, BiomeDictionary.Type.FOREST, BiomeDictionary.Type.LUSH);
        BiomeManager.addBiome(BiomeManager.BiomeType.WARM, new BiomeManager.BiomeEntry(biome, Settings.worldGeneration.biomes.bambooJungleWeight));
    }

    // The frostbite and stray weights can be changed in the config screen without a restart
    public static void updateIceCaveMonsters() {
        if (ice_caves instanceof BiomeIceCaves) {
            ((BiomeIceCaves) ice_caves).updateMonsters();
        }
    }

    private static final class BiomeIceCaves extends Biome {

        private SpawnListEntry frostbite;
        private SpawnListEntry stray;

        private BiomeIceCaves() {
            super(new BiomeProperties("Ice Caves").setTemperature(0.0F).setRainfall(0.0F));
            this.spawnableCreatureList.clear();
            this.spawnableMonsterList.clear();
            this.spawnableMonsterList.add(new SpawnListEntry(EntityCreeper.class, 100, 4, 4));
            this.spawnableMonsterList.add(new SpawnListEntry(EntitySkeleton.class, 90, 4, 4));
            this.spawnableMonsterList.add(new SpawnListEntry(EntitySlime.class, 100, 4, 4));
            this.spawnableMonsterList.add(new SpawnListEntry(EntitySpider.class, 100, 4, 4));
            this.spawnableMonsterList.add(new SpawnListEntry(EntityZombie.class, 50, 4, 4));
            this.spawnableMonsterList.add(new SpawnListEntry(EntityEnderman.class, 10, 1, 4));
            this.spawnableMonsterList.add(new SpawnListEntry(EntityWitch.class, 5, 1, 1));
            this.spawnableMonsterList.add(new SpawnListEntry(EntityZombieVillager.class, 5, 1, 1));
            this.updateMonsters();
        }

        // A new list rather than a changed one, as the config screen runs on the client thread while an integrated server spawns from it.
        // Only our own two entries are swapped, so what other mods added stays
        private void updateMonsters() {
            Settings.IceCaves settings = Settings.worldGeneration.iceCaves;
            List<SpawnListEntry> monsters = new ArrayList<>(this.spawnableMonsterList);
            monsters.remove(this.frostbite);
            monsters.remove(this.stray);
            this.frostbite = Settings.mobs.enableFrostbite && settings.frostbiteWeight > 0
                    ? new SpawnListEntry(EntityFrostbite.class, settings.frostbiteWeight, 4, 4) : null;
            this.stray = settings.strayWeight > 0 ? new SpawnListEntry(EntityStray.class, settings.strayWeight, 4, 4) : null;
            if (this.stray != null) {
                monsters.add(this.stray);
            }
            if (this.frostbite != null) {
                monsters.add(this.frostbite);
            }
            this.spawnableMonsterList = monsters;
        }
    }
}
