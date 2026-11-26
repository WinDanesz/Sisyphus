package com.windanesz.sisyphus.api;

import com.google.common.base.Preconditions;
import com.windanesz.sisyphus.worldgen.CaveSpawns;
import com.windanesz.sisyphus.worldgen.WorldGenIceCaves;
import com.windanesz.sisyphus.worldgen.WorldGenLushCaves;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class CavesAPI {

    public static final CaveZone LUSH = WorldGenLushCaves.ZONE;
    public static final CaveZone ICE = WorldGenIceCaves.ZONE;

    private static final List<CaveZone> ZONES = new ArrayList<>(Arrays.asList(LUSH, ICE));

    private CavesAPI() {} // no instances

    // Zones get a column in the order they were registered, before the lush caves and then the ice caves
    public static void registerZone(@Nonnull CaveZone zone) {
        ResourceLocation name = Preconditions.checkNotNull(zone.getName(), "Cave zone %s has a null name", zone);
        Preconditions.checkArgument(ZONES.stream().noneMatch(z -> z.getName().equals(name)), "A cave zone named %s is already registered", name);
        ZONES.add(ZONES.size() - 2, zone);
    }

    // In the order they get columns
    @Nonnull
    public static List<CaveZone> getZones() {
        return Collections.unmodifiableList(ZONES);
    }

    @Nullable
    public static CaveZone getColumnZone(@Nonnull World world, int x, int z) {
        for (CaveZone zone : ZONES) {
            if (zone.claims(world, x, z)) {
                return zone;
            }
        }
        return null;
    }

    @Nullable
    public static CaveZone getZone(@Nonnull World world, @Nonnull BlockPos pos) {
        CaveZone zone = getColumnZone(world, pos.getX(), pos.getZ());
        return zone != null && zone.contains(world, pos) ? zone : null;
    }

    // The cave counterpart of EntityRegistry.addSpawn, as the zones are not biomes
    public static void addSpawn(@Nonnull CaveZone zone, @Nonnull EnumCreatureType type, @Nonnull Biome.SpawnListEntry entry) {
        Preconditions.checkNotNull(type, "Can't add a cave spawn with a null creature type to %s", zone.getName());
        Preconditions.checkNotNull(entry.entityClass, "Can't add a cave spawn with a null entity class to %s", zone.getName());
        Preconditions.checkArgument(ZONES.contains(zone), "Register the cave zone %s before adding spawns to it", zone.getName());
        Preconditions.checkArgument(entry.itemWeight > 0 && entry.minGroupCount > 0 && entry.maxGroupCount >= entry.minGroupCount,
                "Invalid cave spawn for %s: weight %s, group %s-%s", entry.entityClass, entry.itemWeight, entry.minGroupCount, entry.maxGroupCount);
        CaveSpawns.add(zone, type, entry);
    }
}
