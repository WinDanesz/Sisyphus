package com.windanesz.sisyphus.worldgen;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

/**
 * Strips of powder snow on snowy hills and mountains, where 1.18 puts them on its snowy slopes and groves: the top block in the band of a
 * slow noise, and the two blocks under it in a narrower band inside it.
 */
public class WorldGenPowderSnow implements IWorldGenerator {

    // Vanilla's noise is spread like a normal distribution of 0.313 (a third of its octave amplitudes), so its surface band of 0.35 to
    // 0.6 holds the places ranked 86.8% to 97.2%, and its under band of 0.45 to 0.58 those ranked 92.5% to 96.8%
    private static final double SURFACE_CENTER = 0.920D;
    private static final double UNDER_CENTER = 0.9465D;
    private static final double UNDER_WIDTH = 0.41D;

    private static Quantiles quantiles;
    private CavernNoise[] octaves;
    private long octaveSeed;

    private static boolean isSlope(Biome biome) {
        return BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY)
                && (BiomeDictionary.hasType(biome, BiomeDictionary.Type.MOUNTAIN) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.HILLS));
    }

    private static boolean isGround(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.GRASS || block == Blocks.DIRT || block == Blocks.SNOW || block == Blocks.STONE || block == Blocks.GRAVEL;
    }

    // Four octaves from 64 blocks down, each at half the weight of the one before, as vanilla's powder_snow noise
    private static double noise(CavernNoise[] octaves, int x, int z) {
        double value = 0.0D;
        double scale = 64.0D;
        double weight = 1.0D;
        for (CavernNoise octave : octaves) {
            value += weight * octave.get(x / scale, 0.0D, z / scale);
            scale /= 2.0D;
            weight /= 2.0D;
        }
        return value;
    }

    private static CavernNoise[] octaves(long seed) {
        CavernNoise[] octaves = new CavernNoise[4];
        for (int i = 0; i < octaves.length; i++) {
            octaves[i] = new CavernNoise(seed * 31L + 0x506F7764L + i);
        }
        return octaves;
    }

    private static double valueAtRank(double rank) {
        if (quantiles == null) {
            CavernNoise[] sample = octaves(3L);
            double[] values = new double[200 * 200];
            for (int i = 0; i < values.length; i++) {
                values[i] = noise(sample, (i % 200) * 37, (i / 200) * 41);
            }
            quantiles = new Quantiles(values);
        }
        return quantiles.top(1.0D - Math.max(0.0D, Math.min(1.0D, rank)));
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        Block powderSnow = ModBlocks.getOrNull("powder_snow");
        double coverage = Settings.worldGeneration.powderSnowCoverage / 100.0D;
        if (powderSnow == null || !Settings.worldGeneration.enablePowderSnow || coverage <= 0.0D || world.provider.getDimension() != 0) {
            return;
        }
        int x0 = chunkX * 16 + 8;
        int z0 = chunkZ * 16 + 8;
        if (!isSlope(world.getBiome(new BlockPos(x0 + 8, 0, z0 + 8))) && !isSlope(world.getBiome(new BlockPos(x0, 0, z0)))
                && !isSlope(world.getBiome(new BlockPos(x0 + 15, 0, z0 + 15)))) {
            return;
        }
        if (this.octaves == null || this.octaveSeed != world.getSeed()) {
            this.octaves = octaves(world.getSeed());
            this.octaveSeed = world.getSeed();
        }
        double surfaceLow = valueAtRank(SURFACE_CENTER - coverage / 2.0D);
        double surfaceHigh = valueAtRank(SURFACE_CENTER + coverage / 2.0D);
        double underLow = valueAtRank(UNDER_CENTER - coverage * UNDER_WIDTH / 2.0D);
        double underHigh = valueAtRank(UNDER_CENTER + coverage * UNDER_WIDTH / 2.0D);
        IBlockState snow = powderSnow.getDefaultState();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx;
                int z = z0 + lz;
                double value = noise(this.octaves, x, z);
                if (value < surfaceLow || value > surfaceHigh) {
                    continue;
                }
                BlockPos above = world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
                BlockPos ground = above.down();
                if (!isSlope(world.getBiome(ground)) || !isGround(world.getBlockState(ground))) {
                    continue;
                }
                if (world.getBlockState(above).getBlock() == Blocks.SNOW_LAYER) {
                    world.setBlockToAir(above);
                }
                world.setBlockState(ground, snow, 2);
                if (value >= underLow && value <= underHigh) {
                    for (int depth = 1; depth <= 2 && isGround(world.getBlockState(ground.down(depth))); depth++) {
                        world.setBlockState(ground.down(depth), snow, 2);
                    }
                }
            }
        }
    }
}
