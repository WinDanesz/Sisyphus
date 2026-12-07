package com.windanesz.sisyphus.worldgen.cave;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.worldgen.OctaveNoise;
import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import com.windanesz.sisyphus.worldgen.TerrainSurface;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.MapGenBase;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.BitSet;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class NoiseCaves {

    // The parts of the density that are interpolated over the grid, each a row of the corner table
    static final int E = 0;
    static final int C = 1;
    static final int S = 2;
    static final int V0 = 3;
    static final int NT = 4;
    static final int NTH = 5;
    static final int NA = 6;
    static final int NB = 7;
    private static final int PARTS = 8;

    private static final int CELL_XZ = 4;
    private static final int CELL_Y = 8;
    // What a turned-off part is set to, as the latest Minecraft does for the parts it leaves out
    private static final double OFF = 1.0E6D;

    @Nullable
    private static World cavesWorld;
    @Nullable
    private static NoiseCaves current;
    private static long passNanos;
    private static int passes;

    final long seed;
    final OctaveNoise aquiferBarrier;
    final OctaveNoise aquiferFloodedness;
    final OctaveNoise aquiferSpread;
    final OctaveNoise aquiferLava;
    private final OctaveNoise caveCheese;
    private final OctaveNoise caveEntrance;
    private final OctaveNoise caveLayer;
    private final OctaveNoise spaghetti3d1;
    private final OctaveNoise spaghetti3d2;
    private final OctaveNoise spaghetti3dRarity;
    private final OctaveNoise spaghetti3dThickness;
    private final OctaveNoise spaghettiRoughness;
    private final OctaveNoise spaghettiRoughnessModulator;
    private final OctaveNoise spaghetti2d;
    private final OctaveNoise spaghetti2dElevation;
    private final OctaveNoise spaghetti2dModulator;
    private final OctaveNoise spaghetti2dThickness;
    private final OctaveNoise pillar;
    private final OctaveNoise pillarRareness;
    private final OctaveNoise pillarThickness;
    private final OctaveNoise noodle;
    private final OctaveNoise noodleThickness;
    private final OctaveNoise noodleRidgeA;
    private final OctaveNoise noodleRidgeB;

    NoiseCaves(long seed) {
        this.seed = seed;
        this.aquiferBarrier = new OctaveNoise(seed, "aquifer_barrier", -3, 1);
        this.aquiferFloodedness = new OctaveNoise(seed, "aquifer_fluid_level_floodedness", -7, 1);
        this.aquiferSpread = new OctaveNoise(seed, "aquifer_fluid_level_spread", -5, 1);
        this.aquiferLava = new OctaveNoise(seed, "aquifer_lava", -1, 1);
        this.caveCheese = new OctaveNoise(seed, "cave_cheese", -8, 0.5, 1, 2, 1, 2, 1, 0, 2, 0);
        this.caveEntrance = new OctaveNoise(seed, "cave_entrance", -7, 0.4, 0.5, 1);
        this.caveLayer = new OctaveNoise(seed, "cave_layer", -8, 1);
        this.spaghetti3d1 = new OctaveNoise(seed, "spaghetti_3d_1", -7, 1);
        this.spaghetti3d2 = new OctaveNoise(seed, "spaghetti_3d_2", -7, 1);
        this.spaghetti3dRarity = new OctaveNoise(seed, "spaghetti_3d_rarity", -11, 1);
        this.spaghetti3dThickness = new OctaveNoise(seed, "spaghetti_3d_thickness", -8, 1);
        this.spaghettiRoughness = new OctaveNoise(seed, "spaghetti_roughness", -5, 1);
        this.spaghettiRoughnessModulator = new OctaveNoise(seed, "spaghetti_roughness_modulator", -8, 1);
        this.spaghetti2d = new OctaveNoise(seed, "spaghetti_2d", -7, 1);
        this.spaghetti2dElevation = new OctaveNoise(seed, "spaghetti_2d_elevation", -8, 1);
        this.spaghetti2dModulator = new OctaveNoise(seed, "spaghetti_2d_modulator", -11, 1);
        this.spaghetti2dThickness = new OctaveNoise(seed, "spaghetti_2d_thickness", -11, 1);
        this.pillar = new OctaveNoise(seed, "pillar", -7, 1, 1);
        this.pillarRareness = new OctaveNoise(seed, "pillar_rareness", -8, 1);
        this.pillarThickness = new OctaveNoise(seed, "pillar_thickness", -8, 1);
        this.noodle = new OctaveNoise(seed, "noodle", -8, 1);
        this.noodleThickness = new OctaveNoise(seed, "noodle_thickness", -8, 1);
        this.noodleRidgeA = new OctaveNoise(seed, "noodle_ridge_a", -7, 1);
        this.noodleRidgeB = new OctaveNoise(seed, "noodle_ridge_b", -7, 1);
    }

    public static boolean active(World world) {
        return Settings.worldGeneration.caves.enabled && TerrainShiftManager.of(world) > 0;
    }

    private static NoiseCaves of(World world) {
        if (world != cavesWorld || current == null) {
            current = new NoiseCaves(world.getSeed());
            cavesWorld = world;
        }
        return current;
    }

    public static void carve(World world, ChunkPrimer primer, int chunkX, int chunkZ, Biome[] biomes, int seaLevel, IBlockState oceanBlock) {
        long start = System.nanoTime();
        Settings.Caves settings = Settings.worldGeneration.caves;
        NoiseCaves noises = of(world);
        int shift = TerrainShiftManager.of(world);
        int height = world.getHeight();
        Aquifer aquifer = new Aquifer(noises, chunkX, chunkZ, -shift, height - 1 - shift, seaLevel, oceanBlock, settings.aquifers ? TerrainSurface.of(world)::surface : null);
        Pass pass = new Pass(noises, primer, chunkX, chunkZ, shift, height, biomes, aquifer);
        pass.run();
        pass.applyMask(CaveCarvers.mask(world.getSeed(), chunkX, chunkZ, -shift, height, settings.tunnelChance, settings.deepTunnelChance, settings.canyonChance));
        mixFluids(primer, height);
        passNanos += System.nanoTime() - start;
        passes++;
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == cavesWorld) {
            if (passes > 0) {
                SisyphusBackport.logger.debug("The cave pass took {} ms per chunk on average, over {} chunks", passNanos / 1.0E6D / passes, passes);
            }
            cavesWorld = null;
            current = null;
            passNanos = 0L;
            passes = 0;
        }
    }

    // Fluids in a primer never get a block update, so the lava the aquifers leave against water is mixed here as an update would
    static void mixFluids(ChunkPrimer primer, int height) {
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                for (int wy = 0; wy < height; wy++) {
                    IBlockState state = primer.getBlockState(lx, wy, lz);
                    if (!lava(state)) {
                        continue;
                    }
                    if (water(primer, lx, wy + 1, lz, height) || water(primer, lx - 1, wy, lz, height) || water(primer, lx + 1, wy, lz, height)
                            || water(primer, lx, wy, lz - 1, height) || water(primer, lx, wy, lz + 1, height)) {
                        primer.setBlockState(lx, wy, lz, mixed(state));
                    } else if (water(primer, lx, wy - 1, lz, height)) {
                        primer.setBlockState(lx, wy - 1, lz, Blocks.STONE.getDefaultState());
                    }
                }
            }
        }
    }

    private static boolean water(ChunkPrimer primer, int lx, int wy, int lz, int height) {
        return lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && wy >= 0 && wy < height && primer.getBlockState(lx, wy, lz).getMaterial() == Material.WATER;
    }

    private static boolean lava(IBlockState state) {
        return state.getBlock() == Blocks.LAVA || state.getBlock() == Blocks.FLOWING_LAVA;
    }

    // BlockLiquid.checkForMixing
    private static IBlockState mixed(IBlockState lava) {
        return (lava.getValue(BlockLiquid.LEVEL) == 0 ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).getDefaultState();
    }

    // The primer can't see the next chunk, so lava against its water is mixed once the four chunks of the population are there
    @SubscribeEvent
    public static void onPopulate(PopulateChunkEvent.Pre event) {
        World world = event.getWorld();
        if (!active(world)) {
            return;
        }
        int seamX = event.getChunkX() * 16 + 16;
        int seamZ = event.getChunkZ() * 16 + 16;
        int height = world.getHeight();
        for (int i = 0; i < 16; i++) {
            for (int y = 0; y < height; y++) {
                mixAcross(world, new BlockPos(seamX - 1, y, seamZ - 8 + i), new BlockPos(seamX, y, seamZ - 8 + i));
                mixAcross(world, new BlockPos(seamX - 8 + i, y, seamZ - 1), new BlockPos(seamX - 8 + i, y, seamZ));
            }
        }
    }

    private static void mixAcross(World world, BlockPos a, BlockPos b) {
        IBlockState stateA = world.getBlockState(a);
        IBlockState stateB = world.getBlockState(b);
        if (lava(stateA) && stateB.getMaterial() == Material.WATER) {
            world.setBlockState(a, mixed(stateA), 2);
        } else if (stateA.getMaterial() == Material.WATER && lava(stateB)) {
            world.setBlockState(b, mixed(stateB), 2);
        }
    }

    // The same blocks the caves of 1.12 carve, so modded surface blocks and lakes are treated as before
    static boolean carvable(IBlockState state, IBlockState above, Biome biome) {
        Block block = state.getBlock();
        if (block == Blocks.STONE || block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.HARDENED_CLAY || block == Blocks.STAINED_HARDENED_CLAY
                || block == Blocks.SANDSTONE || block == Blocks.RED_SANDSTONE || block == Blocks.MYCELIUM || block == Blocks.SNOW_LAYER) {
            return true;
        }
        if (block == Blocks.SAND || block == Blocks.GRAVEL) {
            return above.getMaterial() != Material.WATER;
        }
        return block == biome.topBlock.getBlock() || block == biome.fillerBlock.getBlock();
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : value > max ? max : value;
    }

    private static double gradient(double y, double fromY, double fromValue, double toY, double toValue) {
        return fromValue + clamp((y - fromY) / (toY - fromY), 0.0D, 1.0D) * (toValue - fromValue);
    }

    private static double cube(double value) {
        return value * value * value;
    }

    private static double squeeze(double value) {
        double c = clamp(value, -1.0D, 1.0D);
        return c / 2.0D - c * c * c / 24.0D;
    }

    // The interval rule of the latest Minecraft: the first threshold the value is below picks the noise
    private static double spaghetti3d(OctaveNoise noise, double rarity, double x, double y, double z) {
        if (rarity < -0.5D) {
            return 0.75D * noise.get(x * 1.3333333333333333D, y * 1.3333333333333333D, z * 1.3333333333333333D);
        } else if (rarity < 0.0D) {
            return noise.get(x, y, z);
        } else if (rarity < 0.5D) {
            return 1.5D * noise.get(x * 0.6666666666666666D, y * 0.6666666666666666D, z * 0.6666666666666666D);
        }
        return 2.0D * noise.get(x * 0.5D, y * 0.5D, z * 0.5D);
    }

    private double spaghetti2d(double modulator, double x, double y, double z) {
        OctaveNoise noise = this.spaghetti2d;
        if (modulator < -0.75D) {
            return 0.5D * noise.get(x * 2.0D, y * 2.0D, z * 2.0D);
        } else if (modulator < -0.5D) {
            return 0.75D * noise.get(x * 1.3333333333333333D, y * 1.3333333333333333D, z * 1.3333333333333333D);
        } else if (modulator < 0.5D) {
            return noise.get(x, y, z);
        } else if (modulator < 0.75D) {
            return 2.0D * noise.get(x * 0.5D, y * 0.5D, z * 0.5D);
        }
        return 3.0D * noise.get(x * 0.3333333333333333D, y * 0.3333333333333333D, z * 0.3333333333333333D);
    }

    static final class Pass {

        private final NoiseCaves noises;
        private final ChunkPrimer primer;
        private final int x0;
        private final int z0;
        private final int shift;
        private final int floor;
        private final int height;
        private final Biome[] biomes;
        private final Aquifer aquifer;
        private final boolean cheeseCaves;
        private final boolean pillars;
        private final boolean spaghettiCaves;
        private final boolean caveEntrances;
        private final boolean noodleCaves;
        private final double size;
        private final double cheeseShift;
        // How fast the stand-in for sloped_cheese grows per block under the surface, so that it leaves the near-surface rule at the surface rock
        private final double depthRate;
        private final int[] tops = new int[256];
        // The fluids this pass put in, which the guard against the fluids of the 1.12 terrain leaves out
        private final BitSet placed = new BitSet();
        int minCornerY;
        int rows;
        double[][] parts;

        Pass(NoiseCaves noises, ChunkPrimer primer, int chunkX, int chunkZ, int shift, int height, Biome[] biomes, Aquifer aquifer) {
            this.noises = noises;
            this.primer = primer;
            this.x0 = chunkX * 16;
            this.z0 = chunkZ * 16;
            this.shift = shift;
            this.floor = -shift;
            this.height = height;
            this.biomes = biomes;
            this.aquifer = aquifer;
            Settings.Caves settings = Settings.worldGeneration.caves;
            this.cheeseCaves = settings.cheeseCaves;
            this.pillars = settings.pillars;
            this.spaghettiCaves = settings.spaghettiCaves;
            this.caveEntrances = settings.caveEntrances;
            this.noodleCaves = settings.noodleCaves;
            this.size = settings.caveSize;
            this.cheeseShift = (100.0D - settings.cavernOpenness) / 100.0D * 0.2D;
            this.depthRate = 1.5625D / settings.surfaceRock;
        }

        void run() {
            int maxTop = 0;
            for (int i = 0; i < 256; i++) {
                this.tops[i] = this.columnTop(i >> 4, i & 15);
                maxTop = Math.max(maxTop, this.tops[i]);
            }
            if (maxTop <= 0) {
                return;
            }
            this.fillCorners(maxTop - this.shift);
            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    this.carveColumn(lx, lz);
                }
            }
        }

        private int columnTop(int lx, int lz) {
            for (int y = this.height - 1; y > 0; y--) {
                Material material = this.primer.getBlockState(lx, y, lz).getMaterial();
                if (material != Material.AIR && !material.isLiquid()) {
                    return y;
                }
            }
            return 0;
        }

        void fillCorners(int top) {
            this.minCornerY = Math.floorDiv(this.floor, CELL_Y) * CELL_Y;
            this.rows = (top - this.minCornerY) / CELL_Y + 2;
            this.parts = new double[PARTS][25 * this.rows];
            Arrays.fill(this.parts[NTH], Double.NaN);
            for (int cx = 0; cx < 5; cx++) {
                for (int cz = 0; cz < 5; cz++) {
                    for (int cy = 0; cy < this.rows; cy++) {
                        this.fillCorner((cx * 5 + cz) * this.rows + cy, this.x0 + cx * CELL_XZ, this.minCornerY + cy * CELL_Y, this.z0 + cz * CELL_XZ);
                    }
                }
            }
        }

        private void fillCorner(int index, double wx, double y, double wz) {
            NoiseCaves n = this.noises;
            double x = wx / this.size;
            double ny = y / this.size;
            double z = wz / this.size;
            double entrance = this.caveEntrances ? n.caveEntrance.get(x * 0.75D, ny * 0.5D, z * 0.75D) + 0.37D + gradient(y, -10.0D, 0.3D, 30.0D, 0.0D) : OFF;
            double tunnels = OFF;
            double flat = OFF;
            if (this.spaghettiCaves) {
                double roughness = (-0.05D * n.spaghettiRoughnessModulator.get(x, ny, z) - 0.05D) * (Math.abs(n.spaghettiRoughness.get(x, ny, z)) - 0.4D);
                double rarity = n.spaghetti3dRarity.get(x * 2.0D, ny, z * 2.0D);
                double widest = Math.max(Math.abs(spaghetti3d(n.spaghetti3d1, rarity, x, ny, z)), Math.abs(spaghetti3d(n.spaghetti3d2, rarity, x, ny, z)));
                tunnels = roughness + clamp(widest + (-0.011500001D * n.spaghetti3dThickness.get(x, ny, z) - 0.0765D), -1.0D, 1.0D);
                double thickness = -0.34999996D * n.spaghetti2dThickness.get(x * 2.0D, ny, z * 2.0D) - 0.95D;
                double elevation = 8.0D * n.spaghetti2dElevation.get(x, z) + gradient(y, -64.0D, 8.0D, 320.0D, -40.0D);
                double level = cube(Math.abs(elevation) + thickness);
                double sides = Math.abs(n.spaghetti2d(n.spaghetti2dModulator.get(x * 2.0D, ny, z * 2.0D), x, ny, z)) + 0.083D * thickness;
                flat = clamp(Math.max(sides, level), -1.0D, 1.0D) + roughness;
            }
            double cheese = OFF;
            if (this.cheeseCaves) {
                double layer = n.caveLayer.get(x, ny * 8.0D, z);
                cheese = 4.0D * layer * layer + clamp(n.caveCheese.get(x, ny * 0.6666666666666666D, z) + 0.27D, -1.0D, 1.0D) + this.cheeseShift;
            }
            double pillar = -OFF;
            if (this.pillars) {
                double p = (2.0D * n.pillar.get(x * 25.0D, ny * 0.3D, z * 25.0D) + (-n.pillarRareness.get(x, ny, z) - 1.0D))
                        * cube(0.55D * n.pillarThickness.get(x, ny, z) + 0.55D);
                pillar = p < 0.03D ? -OFF : p;
            }
            double[][] parts = this.parts;
            parts[E][index] = Math.min(entrance, tunnels);
            parts[C][index] = cheese;
            parts[S][index] = flat;
            parts[V0][index] = Math.max(Math.min(Math.min(cheese, parts[E][index]), flat), pillar);
            parts[NT][index] = this.noodleCaves && this.inNoodleRange(y) ? n.noodle.get(x, ny, z) : -1.0D;
        }

        private boolean inNoodleRange(double y) {
            return y >= this.floor + 4 && y < 321.0D;
        }

        // The rest of the noodle is only needed where it can open, so it is filled in for a cell when a block of it is reached
        private void fillNoodle(int index) {
            int cy = index % this.rows;
            int column = index / this.rows;
            double y = this.minCornerY + cy * CELL_Y;
            double x = (this.x0 + column / 5 * CELL_XZ) / this.size;
            double ny = y / this.size;
            double z = (this.z0 + column % 5 * CELL_XZ) / this.size;
            NoiseCaves n = this.noises;
            boolean in = this.inNoodleRange(y);
            this.parts[NTH][index] = in ? -0.025D * n.noodleThickness.get(x, ny, z) - 0.075D : 0.0D;
            this.parts[NA][index] = in ? n.noodleRidgeA.get(x * 2.6666666666666665D, ny * 2.6666666666666665D, z * 2.6666666666666665D) : 0.0D;
            this.parts[NB][index] = in ? n.noodleRidgeB.get(x * 2.6666666666666665D, ny * 2.6666666666666665D, z * 2.6666666666666665D) : 0.0D;
        }

        private void fillNoodleCell(int base) {
            int sx = 5 * this.rows;
            int sz = this.rows;
            int[] corners = {base, base + 1, base + sz, base + sz + 1, base + sx, base + sx + 1, base + sx + sz, base + sx + sz + 1};
            for (int corner : corners) {
                if (Double.isNaN(this.parts[NTH][corner])) {
                    this.fillNoodle(corner);
                }
            }
        }

        // Trilinear, in the order of the latest Minecraft's lerp3
        private double lerp3(int part, int base, double fx, double fy, double fz) {
            double[] p = this.parts[part];
            int sx = 5 * this.rows;
            int sz = this.rows;
            double x00 = p[base] + fx * (p[base + sx] - p[base]);
            double x10 = p[base + 1] + fx * (p[base + sx + 1] - p[base + 1]);
            double x01 = p[base + sz] + fx * (p[base + sx + sz] - p[base + sz]);
            double x11 = p[base + sz + 1] + fx * (p[base + sx + sz + 1] - p[base + sz + 1]);
            double y0 = x00 + fy * (x10 - x00);
            double y1 = x01 + fy * (x11 - x01);
            return y0 + fz * (y1 - y0);
        }

        double density(int lx, int y, int lz, double depth) {
            int dy = y - this.minCornerY;
            int base = ((lx >> 2) * 5 + (lz >> 2)) * this.rows + (dy >> 3);
            double fx = (lx & 3) / (double) CELL_XZ;
            double fy = (dy & 7) / (double) CELL_Y;
            double fz = (lz & 3) / (double) CELL_XZ;
            double sc = this.depthRate * depth;
            double density;
            if (sc < 1.5625D) {
                density = Math.min(sc, 5.0D * this.lerp3(E, base, fx, fy, fz));
            } else {
                double s = clamp(1.5D - 0.64D * sc, 0.0D, 0.5D);
                double v0 = this.lerp3(V0, base, fx, fy, fz);
                density = s > 0.0D ? Math.max(v0, Math.min(Math.min(this.lerp3(C, base, fx, fy, fz) + s, this.lerp3(E, base, fx, fy, fz)), this.lerp3(S, base, fx, fy, fz))) : v0;
            }
            double taper = clamp((y - this.floor) / 24.0D, 0.0D, 1.0D);
            density = squeeze(0.64D * (0.1171875D + taper * (density - 0.1171875D)));
            if (this.noodleCaves && this.lerp3(NT, base, fx, fy, fz) >= 0.0D) {
                this.fillNoodleCell(base);
                double ridge = Math.max(Math.abs(this.lerp3(NA, base, fx, fy, fz)), Math.abs(this.lerp3(NB, base, fx, fy, fz)));
                density = Math.min(density, this.lerp3(NTH, base, fx, fy, fz) + 1.5D * ridge);
            }
            return density;
        }

        private void carveColumn(int lx, int lz) {
            int top = this.tops[lx * 16 + lz];
            Biome biome = this.biomes[lz * 16 + lx];
            boolean grass = false;
            for (int wy = top; wy > 0; wy--) {
                IBlockState state = this.primer.getBlockState(lx, wy, lz);
                if (state.getBlock() == Blocks.GRASS || state.getBlock() == Blocks.MYCELIUM) {
                    grass = true;
                }
                if (!carvable(state, this.primer.getBlockState(lx, wy + 1, lz), biome)) {
                    continue;
                }
                int y = wy - this.shift;
                double density = this.density(lx, y, lz, top - this.shift + 0.5D - y);
                if (density <= 0.0D) {
                    this.open(lx, wy, lz, density, grass, biome);
                }
            }
        }

        // As the latest Minecraft fills what its carvers dig, through the aquifer at density 0, but leaving air alone
        void applyMask(CaveCarvers.Mask mask) {
            BitSet bits = mask.bits;
            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    Biome biome = this.biomes[lz * 16 + lx];
                    boolean grass = false;
                    int base = (lx * 16 + lz) * mask.depth;
                    for (int i = bits.previousSetBit(base + mask.depth - 1); i >= base; i = bits.previousSetBit(i - 1)) {
                        int wy = i - base + mask.floor + this.shift;
                        IBlockState state = this.primer.getBlockState(lx, wy, lz);
                        if (!carvable(state, this.primer.getBlockState(lx, wy + 1, lz), biome)) {
                            continue;
                        }
                        if (state.getBlock() == Blocks.GRASS || state.getBlock() == Blocks.MYCELIUM) {
                            grass = true;
                        }
                        this.open(lx, wy, lz, 0.0D, grass, biome);
                    }
                }
            }
        }

        void open(int lx, int wy, int lz, double density, boolean grass, Biome biome) {
            IBlockState fill = this.aquifer.computeSubstance(this.x0 + lx, wy - this.shift, this.z0 + lz, density);
            if (fill == null) {
                return;
            }
            boolean air = fill.getMaterial() == Material.AIR;
            if (air && this.nextToTerrainLiquid(lx, wy, lz)) {
                return;
            }
            this.primer.setBlockState(lx, wy, lz, fill);
            if (!air) {
                this.placed.set(this.index(lx, wy, lz));
            } else if (grass && wy > 0 && this.primer.getBlockState(lx, wy - 1, lz).getBlock() == biome.fillerBlock.getBlock()) {
                this.primer.setBlockState(lx, wy - 1, lz, biome.topBlock.getBlock().getDefaultState());
            }
        }

        private int index(int lx, int wy, int lz) {
            return (lx * 16 + lz) * this.height + wy;
        }

        // 1.12's water is placed before the caves and the aquifers can't see it, so without this the sea would pour into dry caves
        private boolean nextToTerrainLiquid(int lx, int wy, int lz) {
            return this.terrainLiquid(lx, wy + 1, lz) || this.terrainLiquid(lx, wy - 1, lz) || this.terrainLiquid(lx - 1, wy, lz)
                    || this.terrainLiquid(lx + 1, wy, lz) || this.terrainLiquid(lx, wy, lz - 1) || this.terrainLiquid(lx, wy, lz + 1);
        }

        private boolean terrainLiquid(int lx, int wy, int lz) {
            return lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && wy >= 0 && wy < this.height && this.primer.getBlockState(lx, wy, lz).getMaterial().isLiquid()
                    && !this.placed.get(this.index(lx, wy, lz));
        }
    }

    // Noise caves take the place of the caves and ravines of 1.12 in the worlds they run in. Registered on the terrain gen bus at the normal
    // priority, so the big caves of Biomes Below API, which wrap last, still run around it
    public static final class VanillaCaves extends MapGenBase {

        private final MapGenBase inner;

        VanillaCaves(MapGenBase inner) {
            this.inner = inner;
        }

        @SubscribeEvent
        public static void onInitMapGen(InitMapGenEvent event) {
            InitMapGenEvent.EventType type = event.getType();
            if ((type == InitMapGenEvent.EventType.CAVE || type == InitMapGenEvent.EventType.RAVINE) && !(event.getNewGen() instanceof VanillaCaves)) {
                event.setNewGen(new VanillaCaves(event.getNewGen()));
            }
        }

        @Override
        public void generate(World world, int chunkX, int chunkZ, ChunkPrimer primer) {
            if (!active(world)) {
                this.inner.generate(world, chunkX, chunkZ, primer);
            }
        }
    }
}
