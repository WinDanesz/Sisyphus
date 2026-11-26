package com.windanesz.sisyphus.api;

import com.google.common.base.Preconditions;
import com.windanesz.sisyphus.worldgen.cave.WorldGenIceCaves;
import com.windanesz.sisyphus.worldgen.cave.WorldGenLushCaves;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.LoaderState;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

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

    // A zone added once worlds can load would change who owns columns partway through a world
    private static void checkLoading() {
        Preconditions.checkState(!Loader.instance().hasReachedState(LoaderState.AVAILABLE),
                "Cave zones must be registered during init or postInit, once their biomes are registered");
    }

    // Zones get a column in the order they were registered, before the lush caves and then the ice caves
    public static void registerZone(@Nonnull CaveZone zone) {
        checkLoading();
        Biome biome = Preconditions.checkNotNull(zone.getBiome(), "Cave zone %s has a null biome", zone);
        Preconditions.checkArgument(ForgeRegistries.BIOMES.containsValue(biome), "The biome of cave zone %s is not registered", zone);
        Preconditions.checkArgument(ZONES.stream().noneMatch(z -> z.getBiome() == biome), "A cave zone with the biome %s is already registered", biome.getRegistryName());
        ZONES.add(ZONES.size() - 2, zone);
    }

    // In the order they get columns
    @Nonnull
    public static List<CaveZone> getZones() {
        return Collections.unmodifiableList(ZONES);
    }

    // Server worlds only, for world generation: the client is never sent the seed the zones are placed by. Elsewhere ask World.getBiome
    @Nullable
    public static CaveZone getColumnZone(@Nonnull World world, int x, int z) {
        Preconditions.checkArgument(!world.isRemote, "Cave zones can only be looked up in server worlds, as the client does not know the seed");
        for (CaveZone zone : ZONES) {
            if (zone.claims(world, x, z)) {
                return zone;
            }
        }
        return null;
    }
}
