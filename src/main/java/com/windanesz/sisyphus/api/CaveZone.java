package com.windanesz.sisyphus.api;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public interface CaveZone {

    @Nonnull
    ResourceLocation getName();

    // Also asked while chunks are generated, so it must not read or load any blocks
    boolean claims(@Nonnull World world, int x, int z);

    // Asked only for columns this zone got: whether the position is inside its caves rather than above or below them
    boolean contains(@Nonnull World world, @Nonnull BlockPos pos);

    // The big caves carved into this zone's columns as chunks are generated, besides the tunnels of 1.12, or null for none
    @Nullable
    default BigCaves getBigCaves(@Nonnull World world) {
        return null;
    }
}
