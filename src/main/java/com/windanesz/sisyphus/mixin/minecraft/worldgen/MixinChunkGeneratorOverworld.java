package com.windanesz.sisyphus.mixin.minecraft.worldgen;

import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import com.windanesz.sisyphus.worldgen.cave.NoiseCaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.ChunkGeneratorSettings;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGeneratorOverworld.class)
public abstract class MixinChunkGeneratorOverworld {

    @Shadow
    @Final
    private World world;

    @Shadow
    private Biome[] biomesForGeneration;

    @Shadow
    private ChunkGeneratorSettings settings;

    @Shadow
    private IBlockState oceanBlock;

    // The biomes fill the oceans and lay the beaches by the sea level, and the terrain is not raised yet at that point
    @Inject(method = "replaceBiomeBlocks", at = @At("HEAD"))
    private void sisyphus$lowerSeaLevel(int x, int z, ChunkPrimer primer, Biome[] biomes, CallbackInfo ci) {
        TerrainShiftManager.lowerSeaLevel(this.world);
    }

    @Inject(method = "replaceBiomeBlocks", at = @At("RETURN"))
    private void sisyphus$raiseSeaLevel(int x, int z, ChunkPrimer primer, Biome[] biomes, CallbackInfo ci) {
        TerrainShiftManager.raiseSeaLevel(this.world);
    }

    @Redirect(method = "generateChunk", at = @At(value = "NEW", target = "(Lnet/minecraft/world/World;Lnet/minecraft/world/chunk/ChunkPrimer;II)Lnet/minecraft/world/chunk/Chunk;"))
    private Chunk sisyphus$raiseTerrain(World world, ChunkPrimer primer, int x, int z) {
        TerrainShiftManager.shiftPrimer(world, primer, x, z);
        if (NoiseCaves.active(world)) {
            NoiseCaves.carve(world, primer, x, z, this.biomesForGeneration, this.settings.seaLevel, this.oceanBlock);
        }
        return new Chunk(world, primer, x, z);
    }
}
