package com.windanesz.sisyphus.mixin.minecraft.worldgen;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkGeneratorOverworld.class)
public interface AccessorChunkGeneratorOverworld {

    @Invoker("generateHeightmap")
    void sisyphus$generateHeightmap(int x, int y, int z);

    @Accessor("heightMap")
    double[] sisyphus$getHeightMap();

    @Accessor("biomesForGeneration")
    Biome[] sisyphus$getBiomesForGeneration();

    @Accessor("biomesForGeneration")
    void sisyphus$setBiomesForGeneration(Biome[] biomes);
}
