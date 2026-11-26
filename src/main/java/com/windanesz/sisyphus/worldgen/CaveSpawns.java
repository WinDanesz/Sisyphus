package com.windanesz.sisyphus.worldgen;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.api.CaveZone;
import com.windanesz.sisyphus.api.CavesAPI;
import com.windanesz.sisyphus.entity.living.EntityFrostbite;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class CaveSpawns {

    private static final Map<CaveZone, Map<EnumCreatureType, List<Biome.SpawnListEntry>>> SPAWNS = new HashMap<>();
    private static Biome.SpawnListEntry frostbite;
    private static Biome.SpawnListEntry stray;

    private CaveSpawns() {} // no instances

    public static void add(CaveZone zone, EnumCreatureType type, Biome.SpawnListEntry entry) {
        SPAWNS.computeIfAbsent(zone, z -> new EnumMap<>(EnumCreatureType.class)).computeIfAbsent(type, t -> new ArrayList<>()).add(entry);
    }

    private static boolean anyRegistered(EnumCreatureType type) {
        for (Map<EnumCreatureType, List<Biome.SpawnListEntry>> byType : SPAWNS.values()) {
            if (byType.containsKey(type)) {
                return true;
            }
        }
        return false;
    }

    // The same entries each time, as the spawner checks the one it picked against the list again
    private static void addIceMonsters(List<Biome.SpawnListEntry> list) {
        Settings.IceCaves settings = Settings.worldGeneration.iceCaves;
        if (Settings.mobs.enableFrostbite && settings.frostbiteWeight > 0) {
            if (frostbite == null || frostbite.itemWeight != settings.frostbiteWeight) {
                frostbite = new Biome.SpawnListEntry(EntityFrostbite.class, settings.frostbiteWeight, 4, 4);
            }
            list.add(frostbite);
        }
        if (settings.strayWeight > 0) {
            if (stray == null || stray.itemWeight != settings.strayWeight) {
                stray = new Biome.SpawnListEntry(EntityStray.class, settings.strayWeight, 4, 4);
            }
            list.add(stray);
        }
    }

    @SubscribeEvent
    public static void onPotentialSpawns(WorldEvent.PotentialSpawns event) {
        EnumCreatureType type = event.getType();
        boolean iceMonsters = type == EnumCreatureType.MONSTER && Settings.worldGeneration.iceCaves.enabled;
        if (!iceMonsters && !anyRegistered(type)) {
            return;
        }
        CaveZone zone = CavesAPI.getZone(event.getWorld(), event.getPos());
        if (zone == null) {
            return;
        }
        if (zone == CavesAPI.ICE && iceMonsters) {
            addIceMonsters(event.getList());
        }
        Map<EnumCreatureType, List<Biome.SpawnListEntry>> byType = SPAWNS.get(zone);
        if (byType != null && byType.containsKey(type)) {
            event.getList().addAll(byType.get(type));
        }
    }
}
