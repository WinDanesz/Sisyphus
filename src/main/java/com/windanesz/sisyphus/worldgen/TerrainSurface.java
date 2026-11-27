package com.windanesz.sisyphus.worldgen;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.mixin.minecraft.worldgen.AccessorChunkGeneratorOverworld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class TerrainSurface {

    private static final int CACHED_CHUNKS = 1024;

    @Nullable
    private static World surfaceWorld;
    @Nullable
    private static TerrainSurface current;

    private final World world;
    private final AccessorChunkGeneratorOverworld generator;
    private final Map<Long, int[]> surfaces = new LinkedHashMap<Long, int[]>(CACHED_CHUNKS, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, int[]> eldest) {
            return this.size() > CACHED_CHUNKS;
        }
    };

    private TerrainSurface(World world) {
        this.world = world;
        int seaLevel = world.getSeaLevel();
        this.generator = (AccessorChunkGeneratorOverworld) new ChunkGeneratorOverworld(world, world.getSeed(), false, world.getWorldInfo().getGeneratorOptions());
        // The generator sets the sea level of its settings, which would undo the raised one
        world.setSeaLevel(seaLevel);
    }

    public static TerrainSurface of(World world) {
        if (world != surfaceWorld || current == null) {
            current = new TerrainSurface(world);
            surfaceWorld = world;
        }
        return current;
    }

    /**
     * The height of the 1.12 terrain before it is raised, at x and z multiples of 4.
     */
    public int surface(int x, int z) {
        int chunkX = x >> 4;
        int chunkZ = z >> 4;
        long key = ChunkPos.asLong(chunkX, chunkZ);
        int[] columns = this.surfaces.get(key);
        if (columns == null) {
            columns = this.compute(chunkX, chunkZ);
            this.surfaces.put(key, columns);
        }
        return columns[((x & 15) >> 2) * 5 + ((z & 15) >> 2)];
    }

    private int[] compute(int chunkX, int chunkZ) {
        this.generator.sisyphus$setBiomesForGeneration(this.world.getBiomeProvider().getBiomesForGeneration(this.generator.sisyphus$getBiomesForGeneration(),
                chunkX * 4 - 2, chunkZ * 4 - 2, 10, 10));
        this.generator.sisyphus$generateHeightmap(chunkX * 4, 0, chunkZ * 4);
        double[] heightMap = this.generator.sisyphus$getHeightMap();
        int[] columns = new int[25];
        for (int i = 0; i < 25; i++) {
            columns[i] = columnSurface(heightMap, i);
        }
        return columns;
    }

    // Steps up the column the way ChunkGeneratorOverworld.setBlocksInChunk does, so the answer is the block it would make stone
    static int columnSurface(double[] heightMap, int column) {
        int surface = 0;
        int base = column * 33;
        for (int k = 0; k < 32; k++) {
            double density = heightMap[base + k];
            double step = (heightMap[base + k + 1] - density) * 0.125D;
            for (int j = 0; j < 8; j++) {
                if (density > 0.0D) {
                    surface = k * 8 + j;
                }
                density += step;
            }
        }
        return surface;
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == surfaceWorld) {
            surfaceWorld = null;
            current = null;
        }
    }
}
