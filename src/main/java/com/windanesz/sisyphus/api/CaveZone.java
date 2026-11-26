package com.windanesz.sisyphus.api;

import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public interface CaveZone {

    // What the zone's caves report as their biome. It must be registered, and no other zone may use it
    @Nonnull
    Biome getBiome();

    // Also asked while chunks are generated and from inside Chunk.getBiome, so it must not read or load any blocks, nor ask the world for a biome
    boolean claims(@Nonnull World world, int x, int z);

    // In this zone's columns, positions from getMinY to getMaxY that can't see the sky report its biome. Read once per chunk, never for y = 0
    int getMinY(@Nonnull World world);

    int getMaxY(@Nonnull World world);

    // The big caves carved into this zone's columns as chunks are generated, besides the other caves of the world, or null for none. They are only
    // carved by chunk generators that fire Forge's CAVE map gen event, which in vanilla is only the overworld one, and only out of stone
    @Nullable
    default BigCaves getBigCaves(@Nonnull World world) {
        return null;
    }
}
