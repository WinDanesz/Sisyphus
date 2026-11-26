package com.windanesz.sisyphus.worldgen.cave;

import com.windanesz.sisyphus.api.BigCaves;
import com.windanesz.sisyphus.api.CaveZone;
import com.windanesz.sisyphus.api.CavesAPI;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.MapGenBase;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;

public class MapGenLushCaverns extends MapGenBase {

    private static final double EDGE = 0.05D;
    private static final double EDGE_RISE = 0.9D;
    private static final int FADE = 8;
    private static final int GRID_STEP = 4;
    private static final int GRID = (16 + 2 * FADE) / GRID_STEP + 1;

    private final MapGenBase inner;
    private CavernShape shape;
    private long shapeSeed;

    public MapGenLushCaverns(MapGenBase inner) {
        this.inner = inner;
    }

    @SubscribeEvent
    public static void onInitMapGen(InitMapGenEvent event) {
        if (event.getType() == InitMapGenEvent.EventType.CAVE && !(event.getNewGen() instanceof MapGenLushCaverns)) {
            event.setNewGen(new MapGenLushCaverns(event.getNewGen()));
        } else if (event.getType() == InitMapGenEvent.EventType.RAVINE && !(event.getNewGen() instanceof Ravines)) {
            event.setNewGen(new Ravines(event.getNewGen()));
        }
    }

    private static int groundTop(ChunkPrimer primer, int lx, int lz, int height) {
        for (int y = height - 1; y > 0; y--) {
            IBlockState state = primer.getBlockState(lx, y, lz);
            if (state.getMaterial() != Material.AIR && !state.getMaterial().isLiquid()) {
                return y;
            }
        }
        return 0;
    }

    private static boolean nextToLiquid(ChunkPrimer primer, int lx, int y, int lz, int height) {
        return isLiquid(primer, lx, y + 1, lz, height) || isLiquid(primer, lx, y - 1, lz, height) || isLiquid(primer, lx - 1, y, lz, height)
                || isLiquid(primer, lx + 1, y, lz, height) || isLiquid(primer, lx, y, lz - 1, height) || isLiquid(primer, lx, y, lz + 1, height);
    }

    private static boolean isLiquid(ChunkPrimer primer, int lx, int y, int lz, int height) {
        return lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && y >= 0 && y < height && primer.getBlockState(lx, y, lz).getMaterial().isLiquid();
    }

    @Override
    public void generate(World world, int chunkX, int chunkZ, ChunkPrimer primer) {
        if (!NoiseCaves.active(world)) {
            this.inner.generate(world, chunkX, chunkZ, primer);
        }
        Map<CaveZone, Zone> zones = new HashMap<>();
        for (CaveZone zone : CavesAPI.getZones()) {
            BigCaves caves = zone.getBigCaves(world);
            if (caves != null) {
                zones.put(zone, new Zone(caves));
            }
        }
        if (!zones.isEmpty()) {
            this.carve(world, chunkX, chunkZ, primer, zones);
        }
    }

    private static double strengthRise(double strength, double threshold) {
        return (1.0D - Math.min(1.0D, (strength - threshold) / EDGE)) * EDGE_RISE;
    }

    // The zones of other mods have no strength to fade by, so their caves close up over the last blocks before the zone's edge instead
    private static double edgeRise(CaveZone[] grid, CaveZone owner, int lx, int lz) {
        double nearest = FADE;
        for (int i = 0; i < GRID; i++) {
            for (int j = 0; j < GRID; j++) {
                if (grid[i * GRID + j] != owner) {
                    nearest = Math.min(nearest, Math.hypot(i * GRID_STEP - FADE - lx, j * GRID_STEP - FADE - lz));
                }
            }
        }
        return (1.0D - nearest / FADE) * EDGE_RISE;
    }

    private void carve(World world, int chunkX, int chunkZ, ChunkPrimer primer, Map<CaveZone, Zone> zones) {
        long seed = world.getSeed();
        // Expanded World Height makes the primer as tall as the tallest dimension, so this always fits in it
        int height = world.getHeight();
        int x0 = chunkX * 16;
        int z0 = chunkZ * 16;
        // The zones are big, so if none of the corners, the middles of the sides and the middle is in one, the chunk is not
        boolean inZone = false;
        for (int i = 0; i < 9 && !inZone; i++) {
            inZone = zones.containsKey(CavesAPI.getColumnZone(world, x0 + Math.min(15, (i % 3) * 8), z0 + Math.min(15, (i / 3) * 8)));
        }
        if (!inZone) {
            return;
        }
        if (this.shape == null || this.shapeSeed != seed) {
            this.shape = new CavernShape(seed);
            this.shapeSeed = seed;
        }
        double lushThreshold = WorldGenLushCaves.threshold();
        double iceThreshold = WorldGenIceCaves.threshold();
        CaveZone[] grid = null;
        IBlockState air = Blocks.AIR.getDefaultState();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx;
                int z = z0 + lz;
                CaveZone owner = CavesAPI.getColumnZone(world, x, z);
                Zone zone = zones.get(owner);
                if (zone == null || Double.isInfinite(zone.base) && zone.base > 0) {
                    continue;
                }
                double rise;
                if (owner == CavesAPI.LUSH) {
                    rise = strengthRise(WorldGenLushCaves.strength(seed, x, z), lushThreshold);
                } else if (owner == CavesAPI.ICE) {
                    rise = strengthRise(WorldGenIceCaves.strength(seed, x, z), iceThreshold);
                } else {
                    if (grid == null) {
                        grid = new CaveZone[GRID * GRID];
                        for (int i = 0; i < grid.length; i++) {
                            grid[i] = CavesAPI.getColumnZone(world, x0 - FADE + i / GRID * GRID_STEP, z0 - FADE + i % GRID * GRID_STEP);
                        }
                    }
                    rise = edgeRise(grid, owner, lx, lz);
                }
                int top = Math.min(Math.min(height - 2, zone.maxHeight), groundTop(primer, lx, lz, height) - zone.roof);
                for (int y = zone.minHeight; y <= top; y++) {
                    if (primer.getBlockState(lx, y, lz).getBlock() == Blocks.STONE
                            && this.shape.density(x, y, z, zone.size) > CavernShape.bar(zone.base, y, zone.minHeight, top) + rise
                            && !nextToLiquid(primer, lx, y, lz, height)) {
                        primer.setBlockState(lx, y, lz, air);
                    }
                }
            }
        }
    }

    // Noise caves take the place of the ravines of 1.12 in the worlds they run in
    private static final class Ravines extends MapGenBase {

        private final MapGenBase inner;

        Ravines(MapGenBase inner) {
            this.inner = inner;
        }

        @Override
        public void generate(World world, int chunkX, int chunkZ, ChunkPrimer primer) {
            if (!NoiseCaves.active(world)) {
                this.inner.generate(world, chunkX, chunkZ, primer);
            }
        }
    }

    private static final class Zone {

        final double base;
        final double size;
        final int minHeight;
        final int maxHeight;
        final int roof;

        Zone(BigCaves caves) {
            this.base = CavernShape.baseBar(caves.getOpenness() / 100.0D);
            this.size = caves.getSize();
            this.minHeight = Math.max(1, caves.getMinY());
            this.maxHeight = caves.getMaxY();
            this.roof = caves.getRoof();
        }
    }
}
