package com.windanesz.sisyphus.worldgen.cave;

import com.windanesz.sisyphus.worldgen.OctaveNoise;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Random;
import java.util.function.IntBinaryOperator;

public final class Aquifer {

    private static final int Y_SPACING = 12;
    private static final int SAMPLE_OFFSET_X = -5;
    private static final int SAMPLE_OFFSET_Y = 1;
    private static final int SAMPLE_OFFSET_Z = -5;
    // A fluid level no block is under, for a cell that stays dry
    private static final int WAY_BELOW_MIN_Y = -32512;
    // The deepest a centre can be under the surface and still be in the exclusion stand-in, and the lowest surface it applies under
    private static final int EXCLUSION_DEPTH = 115;
    private static final int EXCLUSION_SURFACE = 112;
    private static final int[][] SURFACE_SAMPLING_OFFSETS_IN_CHUNKS = {
            {0, 0}, {-2, -1}, {-1, -1}, {0, -1}, {1, -1}, {-3, 0}, {-2, 0}, {-1, 0}, {1, 0}, {-2, 1}, {-1, 1}, {0, 1}, {1, 1}
    };
    private static final IBlockState AIR = Blocks.AIR.getDefaultState();
    private static final IBlockState LAVA = Blocks.LAVA.getDefaultState();

    private final NoiseCaves noises;
    // Null when the aquifers are off and the caves stay dry
    @Nullable
    private final IntBinaryOperator surface;
    private final int lavaLevel;
    private final int seaLevel;
    private final FluidStatus lava;
    private final FluidStatus sea;
    private final int minGridX;
    private final int minGridY;
    private final int minGridZ;
    private final int gridSizeX;
    private final int gridSizeZ;
    private final FluidStatus[] statuses;
    private final int[] centreX;
    private final int[] centreY;
    private final int[] centreZ;
    private final int skipSamplingAboveY;
    private double barrier = Double.NaN;

    Aquifer(NoiseCaves noises, int chunkX, int chunkZ, int floor, int top, int seaLevel, IBlockState oceanBlock, @Nullable IntBinaryOperator surface) {
        this.noises = noises;
        this.surface = surface;
        this.lavaLevel = floor + 10;
        this.seaLevel = seaLevel;
        this.lava = new FluidStatus(this.lavaLevel, LAVA);
        this.sea = new FluidStatus(seaLevel, oceanBlock);
        int x0 = chunkX * 16;
        int z0 = chunkZ * 16;
        this.minGridX = gridX(x0 + SAMPLE_OFFSET_X);
        int maxGridX = gridX(x0 + 15 + SAMPLE_OFFSET_X) + 1;
        this.gridSizeX = maxGridX - this.minGridX + 1;
        this.minGridY = gridY(floor + SAMPLE_OFFSET_Y) - 1;
        int gridSizeY = gridY(top + SAMPLE_OFFSET_Y) + 1 - this.minGridY + 1;
        this.minGridZ = gridZ(z0 + SAMPLE_OFFSET_Z);
        int maxGridZ = gridZ(z0 + 15 + SAMPLE_OFFSET_Z) + 1;
        this.gridSizeZ = maxGridZ - this.minGridZ + 1;
        int size = surface != null ? this.gridSizeX * gridSizeY * this.gridSizeZ : 0;
        this.statuses = new FluidStatus[size];
        this.centreX = new int[size];
        this.centreY = new int[size];
        this.centreZ = new int[size];
        Arrays.fill(this.centreY, Integer.MIN_VALUE);
        if (surface != null) {
            int maxSurface = adjustSurfaceLevel(this.maxSurfaceLevel(fromGridX(this.minGridX, 0), fromGridZ(this.minGridZ, 0), fromGridX(maxGridX, 9), fromGridZ(maxGridZ, 9)));
            this.skipSamplingAboveY = fromGridY(gridY(maxSurface + 12) + 1, 11) - 1;
        } else {
            this.skipSamplingAboveY = Integer.MAX_VALUE;
        }
    }

    private static int gridX(int blockX) {
        return blockX >> 4;
    }

    private static int fromGridX(int gridX, int offset) {
        return (gridX << 4) + offset;
    }

    private static int gridY(int blockY) {
        return Math.floorDiv(blockY, Y_SPACING);
    }

    private static int fromGridY(int gridY, int offset) {
        return gridY * Y_SPACING + offset;
    }

    private static int gridZ(int blockZ) {
        return blockZ >> 4;
    }

    private static int fromGridZ(int gridZ, int offset) {
        return (gridZ << 4) + offset;
    }

    private static int adjustSurfaceLevel(int surface) {
        return surface + 8;
    }

    static double similarity(int distanceSqr1, int distanceSqr2) {
        return 1.0D - (distanceSqr2 - distanceSqr1) / 25.0D;
    }

    private static double clampedMap(double value, double fromMin, double fromMax, double toMin, double toMax) {
        double t = (value - fromMin) / (fromMax - fromMin);
        return toMin + (t < 0.0D ? 0.0D : t > 1.0D ? 1.0D : t) * (toMax - toMin);
    }

    private static double map(double value, double fromMin, double fromMax, double toMin, double toMax) {
        return toMin + (value - fromMin) / (fromMax - fromMin) * (toMax - toMin);
    }

    private static boolean is(IBlockState state, Block block) {
        return state.getBlock() == block;
    }

    // The 1.12 terrain is made on the same quarter grid, so its corner columns are the quart positions of the latest Minecraft
    private int surfaceLevel(int x, int z) {
        return this.surface.applyAsInt(x & ~3, z & ~3);
    }

    private int maxSurfaceLevel(int minX, int minZ, int maxX, int maxZ) {
        int max = Integer.MIN_VALUE;
        for (int x = minX & ~3; x <= maxX; x += 4) {
            for (int z = minZ & ~3; z <= maxZ; z += 4) {
                max = Math.max(max, this.surface.applyAsInt(x, z));
            }
        }
        return max;
    }

    private FluidStatus globalFluid(int y) {
        return y < Math.min(this.lavaLevel, this.seaLevel) ? this.lava : this.sea;
    }

    private int index(int gridX, int gridY, int gridZ) {
        return ((gridY - this.minGridY) * this.gridSizeZ + gridZ - this.minGridZ) * this.gridSizeX + gridX - this.minGridX;
    }

    @Nullable
    public IBlockState computeSubstance(int x, int y, int z, double density) {
        if (density > 0.0D) {
            return null;
        }
        if (this.surface == null) {
            return y < this.lavaLevel ? LAVA : AIR;
        }
        FluidStatus global = this.globalFluid(y);
        if (y > this.skipSamplingAboveY) {
            return global.at(y);
        }
        if (is(global.at(y), Blocks.LAVA)) {
            return LAVA;
        }
        int xAnchor = gridX(x + SAMPLE_OFFSET_X);
        int yAnchor = gridY(y + SAMPLE_OFFSET_Y);
        int zAnchor = gridZ(z + SAMPLE_OFFSET_Z);
        int distanceSqr1 = Integer.MAX_VALUE;
        int distanceSqr2 = Integer.MAX_VALUE;
        int distanceSqr3 = Integer.MAX_VALUE;
        int closest1 = 0;
        int closest2 = 0;
        int closest3 = 0;
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = 0; dz <= 1; dz++) {
                    int gridX = xAnchor + dx;
                    int gridY = yAnchor + dy;
                    int gridZ = zAnchor + dz;
                    int index = this.index(gridX, gridY, gridZ);
                    if (this.centreY[index] == Integer.MIN_VALUE) {
                        Random random = new Random(OctaveNoise.mix(this.noises.seed, "aquifer".hashCode(), gridX, gridY, gridZ));
                        this.centreX[index] = fromGridX(gridX, random.nextInt(10));
                        this.centreY[index] = fromGridY(gridY, random.nextInt(9));
                        this.centreZ[index] = fromGridZ(gridZ, random.nextInt(10));
                    }
                    int cx = this.centreX[index] - x;
                    int cy = this.centreY[index] - y;
                    int cz = this.centreZ[index] - z;
                    int distance = cx * cx + cy * cy + cz * cz;
                    if (distanceSqr1 >= distance) {
                        closest3 = closest2;
                        closest2 = closest1;
                        closest1 = index;
                        distanceSqr3 = distanceSqr2;
                        distanceSqr2 = distanceSqr1;
                        distanceSqr1 = distance;
                    } else if (distanceSqr2 >= distance) {
                        closest3 = closest2;
                        closest2 = index;
                        distanceSqr3 = distanceSqr2;
                        distanceSqr2 = distance;
                    } else if (distanceSqr3 >= distance) {
                        closest3 = index;
                        distanceSqr3 = distance;
                    }
                }
            }
        }
        FluidStatus status1 = this.status(closest1);
        double similarity12 = similarity(distanceSqr1, distanceSqr2);
        IBlockState fluid = status1.at(y);
        if (similarity12 <= 0.0D) {
            return fluid;
        }
        if (is(fluid, Blocks.WATER) && is(this.globalFluid(y - 1).at(y - 1), Blocks.LAVA)) {
            return fluid;
        }
        this.barrier = Double.NaN;
        FluidStatus status2 = this.status(closest2);
        if (density + similarity12 * this.pressure(x, y, z, status1, status2) > 0.0D) {
            return null;
        }
        FluidStatus status3 = this.status(closest3);
        double similarity13 = similarity(distanceSqr1, distanceSqr3);
        if (similarity13 > 0.0D && density + similarity12 * similarity13 * this.pressure(x, y, z, status1, status3) > 0.0D) {
            return null;
        }
        double similarity23 = similarity(distanceSqr2, distanceSqr3);
        if (similarity23 > 0.0D && density + similarity12 * similarity23 * this.pressure(x, y, z, status2, status3) > 0.0D) {
            return null;
        }
        return fluid;
    }

    double pressure(int x, int y, int z, FluidStatus status1, FluidStatus status2) {
        IBlockState type1 = status1.at(y);
        IBlockState type2 = status2.at(y);
        if (is(type1, Blocks.LAVA) && is(type2, Blocks.WATER) || is(type1, Blocks.WATER) && is(type2, Blocks.LAVA)) {
            return 2.0D;
        }
        int levelDifference = Math.abs(status1.level - status2.level);
        if (levelDifference == 0) {
            return 0.0D;
        }
        double middle = 0.5D * (status1.level + status2.level);
        double above = y + 0.5D - middle;
        double edge = levelDifference / 2.0D - Math.abs(above);
        double gradient;
        if (above > 0.0D) {
            gradient = edge > 0.0D ? edge / 1.5D : edge / 2.5D;
        } else {
            double centre = 3.0D + edge;
            gradient = centre > 0.0D ? centre / 3.0D : centre / 10.0D;
        }
        double noise = 0.0D;
        if (gradient >= -2.0D && gradient <= 2.0D) {
            if (Double.isNaN(this.barrier)) {
                this.barrier = this.noises.aquiferBarrier.get(x, y * 0.5D, z);
            }
            noise = this.barrier;
        }
        return 2.0D * (noise + gradient);
    }

    private FluidStatus status(int index) {
        FluidStatus status = this.statuses[index];
        if (status == null) {
            status = this.computeFluid(this.centreX[index], this.centreY[index], this.centreZ[index]);
            this.statuses[index] = status;
        }
        return status;
    }

    private FluidStatus computeFluid(int x, int y, int z) {
        FluidStatus global = this.globalFluid(y);
        int lowestSurface = Integer.MAX_VALUE;
        int topOfCell = y + Y_SPACING;
        int bottomOfCell = y - Y_SPACING;
        boolean centreUnderGlobalFluid = false;
        for (int[] offset : SURFACE_SAMPLING_OFFSETS_IN_CHUNKS) {
            int sampleX = x + (offset[0] << 4);
            int sampleZ = z + (offset[1] << 4);
            int surface = this.surfaceLevel(sampleX, sampleZ);
            int adjusted = adjustSurfaceLevel(surface);
            boolean start = offset[0] == 0 && offset[1] == 0;
            if (start && bottomOfCell > adjusted) {
                return global;
            }
            boolean pokesAbove = topOfCell > adjusted;
            if (pokesAbove || start) {
                FluidStatus atSurface = this.globalFluid(adjusted);
                if (atSurface.at(adjusted).getMaterial() != Material.AIR) {
                    if (start) {
                        centreUnderGlobalFluid = true;
                    }
                    if (pokesAbove) {
                        return atSurface;
                    }
                }
            }
            lowestSurface = Math.min(lowestSurface, surface);
        }
        int level = this.computeSurfaceLevel(x, y, z, global, lowestSurface, centreUnderGlobalFluid);
        return new FluidStatus(level, this.computeFluidType(x, y, z, global, level));
    }

    private int computeSurfaceLevel(int x, int y, int z, FluidStatus global, int lowestSurface, boolean centreUnderGlobalFluid) {
        double partlyFlooded;
        double fullyFlooded;
        int centreSurface = this.surfaceLevel(x, z);
        // Stands in for the low erosion and great depth that keep the caves under mountains dry in the latest Minecraft
        if (centreSurface - y > EXCLUSION_DEPTH && centreSurface >= EXCLUSION_SURFACE) {
            partlyFlooded = -1.0D;
            fullyFlooded = -1.0D;
        } else {
            int depth = adjustSurfaceLevel(lowestSurface) - y;
            double factor = centreUnderGlobalFluid ? clampedMap(depth, 0.0D, 64.0D, 1.0D, 0.0D) : 0.0D;
            double floodedness = this.noises.aquiferFloodedness.get(x, y * 0.67D, z);
            floodedness = floodedness < -1.0D ? -1.0D : floodedness > 1.0D ? 1.0D : floodedness;
            fullyFlooded = floodedness - map(factor, 1.0D, 0.0D, -0.3D, 0.8D);
            partlyFlooded = floodedness - map(factor, 1.0D, 0.0D, -0.8D, 0.4D);
        }
        if (fullyFlooded > 0.0D) {
            return global.level;
        } else if (partlyFlooded > 0.0D) {
            return this.randomizedFluidLevel(x, y, z, lowestSurface);
        }
        return WAY_BELOW_MIN_Y;
    }

    private int randomizedFluidLevel(int x, int y, int z, int lowestSurface) {
        int cellX = Math.floorDiv(x, 16);
        int cellY = Math.floorDiv(y, 40);
        int cellZ = Math.floorDiv(z, 16);
        double spread = this.noises.aquiferSpread.get(cellX, cellY * 0.7142857142857143D, cellZ) * 10.0D;
        int level = cellY * 40 + 20 + (int) Math.floor(spread / 3.0D) * 3;
        return Math.min(lowestSurface, level);
    }

    // Absolute heights, so with a shift under 64 lava lakes get rarer
    IBlockState computeFluidType(int x, int y, int z, FluidStatus global, int level) {
        IBlockState type = global.type;
        if (level <= -10 && level != WAY_BELOW_MIN_Y && !is(global.type, Blocks.LAVA)) {
            double lava = this.noises.aquiferLava.get(Math.floorDiv(x, 64), Math.floorDiv(y, 40), Math.floorDiv(z, 64));
            if (Math.abs(lava) > 0.3D) {
                type = LAVA;
            }
        }
        return type;
    }

    static final class FluidStatus {

        final int level;
        final IBlockState type;

        FluidStatus(int level, IBlockState type) {
            this.level = level;
            this.type = type;
        }

        IBlockState at(int y) {
            return y < this.level ? this.type : AIR;
        }
    }
}
