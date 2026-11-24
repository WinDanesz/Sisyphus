package com.windanesz.sisyphus.worldgen;

import com.windanesz.sisyphus.Settings;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.MapGenBase;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class MapGenLushCaverns extends MapGenBase {

    private static final double EDGE = 0.05D;
    private static final double EDGE_RISE = 0.9D;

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
        }
    }

    private static int groundTop(ChunkPrimer primer, int lx, int lz) {
        for (int y = 255; y > 0; y--) {
            IBlockState state = primer.getBlockState(lx, y, lz);
            if (state.getMaterial() != Material.AIR && !state.getMaterial().isLiquid()) {
                return y;
            }
        }
        return 0;
    }

    private static boolean nextToLiquid(ChunkPrimer primer, int lx, int y, int lz) {
        return isLiquid(primer, lx, y + 1, lz) || isLiquid(primer, lx, y - 1, lz) || isLiquid(primer, lx - 1, y, lz)
                || isLiquid(primer, lx + 1, y, lz) || isLiquid(primer, lx, y, lz - 1) || isLiquid(primer, lx, y, lz + 1);
    }

    private static boolean isLiquid(ChunkPrimer primer, int lx, int y, int lz) {
        return lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && y >= 0 && y < 256 && primer.getBlockState(lx, y, lz).getMaterial().isLiquid();
    }

    @Override
    public void generate(World world, int chunkX, int chunkZ, ChunkPrimer primer) {
        this.inner.generate(world, chunkX, chunkZ, primer);
        Settings.LushCaves lush = Settings.worldGeneration.lushCaves;
        boolean lushOn = Settings.allowsDimension(lush.dimensions, world) && lush.enabled && lush.enableBigCaves && WorldGenLushCaves.ground() != null;
        boolean iceOn = WorldGenIceCaves.carvesBigCaves(world);
        if (lushOn || iceOn) {
            this.carve(world, chunkX, chunkZ, primer, lushOn, iceOn);
        }
    }

    // The ice caves get the same big caves, with their own settings
    private void carve(World world, int chunkX, int chunkZ, ChunkPrimer primer, boolean lushOn, boolean iceOn) {
        long seed = world.getSeed();
        int x0 = chunkX * 16;
        int z0 = chunkZ * 16;
        // The zones are big, so if none of the corners, the middles of the sides and the middle is in one, the chunk is not
        boolean inZone = false;
        for (int i = 0; i < 9 && !inZone; i++) {
            int x = x0 + Math.min(15, (i % 3) * 8);
            int z = z0 + Math.min(15, (i / 3) * 8);
            inZone = lushOn && WorldGenLushCaves.isLush(seed, x, z) || iceOn && WorldGenIceCaves.isIce(world, x, z);
        }
        if (!inZone) {
            return;
        }
        if (this.shape == null || this.shapeSeed != seed) {
            this.shape = new CavernShape(seed);
            this.shapeSeed = seed;
        }
        Settings.LushCaves lush = Settings.worldGeneration.lushCaves;
        Settings.IceCaves ice = Settings.worldGeneration.iceCaves;
        Zone lushZone = lushOn ? new Zone(lush.bigCaveOpenness, lush.bigCaveSize, lush.bigCaveMinHeight, lush.bigCaveMaxHeight, lush.bigCaveRoof,
                WorldGenLushCaves.threshold()) : null;
        // The halls of the lush caves, kept inside the height of the ice zone and clear of the lava below 11
        Zone iceZone = iceOn ? new Zone(45.0D, 1.2D, Math.max(14, ice.minHeight + 6), ice.maxHeight - 2, WorldGenIceCaves.ROCK_ABOVE,
                WorldGenIceCaves.threshold()) : null;
        IBlockState air = Blocks.AIR.getDefaultState();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx;
                int z = z0 + lz;
                Zone zone = null;
                double strength = lushZone != null ? WorldGenLushCaves.strength(seed, x, z) : 0.0D;
                if (lushZone != null && strength >= lushZone.threshold) {
                    zone = lushZone;
                } else if (iceZone != null && WorldGenIceCaves.isIce(world, x, z)) {
                    zone = iceZone;
                    strength = WorldGenIceCaves.strength(seed, x, z);
                }
                if (zone == null || Double.isInfinite(zone.base) && zone.base > 0) {
                    continue;
                }
                double rise = (1.0D - Math.min(1.0D, (strength - zone.threshold) / EDGE)) * EDGE_RISE;
                int top = Math.min(Math.min(254, zone.maxHeight), groundTop(primer, lx, lz) - zone.roof);
                for (int y = zone.minHeight; y <= top; y++) {
                    if (primer.getBlockState(lx, y, lz).getBlock() == Blocks.STONE
                            && this.shape.density(x, y, z, zone.size) > CavernShape.bar(zone.base, y, zone.minHeight, top) + rise
                            && !nextToLiquid(primer, lx, y, lz)) {
                        primer.setBlockState(lx, y, lz, air);
                    }
                }
            }
        }
    }

    private static final class Zone {

        final double base;
        final double size;
        final int minHeight;
        final int maxHeight;
        final int roof;
        final double threshold;

        Zone(double openness, double size, int minHeight, int maxHeight, int roof, double threshold) {
            this.base = CavernShape.baseBar(openness / 100.0D);
            this.size = size;
            this.minHeight = Math.max(1, minHeight);
            this.maxHeight = maxHeight;
            this.roof = roof;
            this.threshold = threshold;
        }
    }
}
