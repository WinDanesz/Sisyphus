package com.windanesz.sisyphus.worldgen.ruins;

import com.windanesz.sisyphus.SisyphusBackport;
import net.minecraft.block.BlockFalling;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class RuinBuildManager extends WorldSavedData {

    private static final String NAME = SisyphusBackport.MODID + "_ruin_builds";
    private static final int CHECKS_PER_TICK = 16;

    @Nullable
    private static StructureStart building;

    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public RuinBuildManager(String name) {
        super(name);
    }

    private static RuinBuildManager get(World world) {
        MapStorage storage = world.getPerWorldStorage();
        RuinBuildManager manager = (RuinBuildManager) storage.getOrLoadData(RuinBuildManager.class, NAME);
        if (manager == null) {
            manager = new RuinBuildManager(NAME);
            storage.setData(NAME, manager);
        }
        return manager;
    }

    public static boolean isBuilding(StructureStart start) {
        return building == start;
    }

    // Ocean ruins and ruined portals reach well past the chunk being decorated, so they are built on a world tick once every chunk they
    // reach is loaded and decorated, and never load or generate one. The structure is the index of its generator in WorldGenRuins
    public static void schedule(World world, int structure, StructureStart start) {
        StructureBoundingBox box = start.getBoundingBox();
        // One block more for the neighbours that a block placed at the edge looks at
        Entry entry = new Entry(structure, start.getChunkPosX(), start.getChunkPosZ(), (box.minX - 1) >> 4, (box.minZ - 1) >> 4, (box.maxX + 1) >> 4,
                (box.maxZ + 1) >> 4);
        RuinBuildManager manager = get(world);
        if (!manager.entries.containsKey(entry.key())) {
            manager.entries.put(entry.key(), entry);
            manager.markDirty();
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) {
            return;
        }
        World world = event.world;
        RuinBuildManager manager = get(world);
        if (manager.entries.isEmpty()) {
            return;
        }
        // A few at a time, round the queue, and at most one build a tick
        List<Entry> waiting = new ArrayList<>();
        Entry ready = null;
        Iterator<Entry> iterator = manager.entries.values().iterator();
        while (iterator.hasNext() && waiting.size() < CHECKS_PER_TICK) {
            Entry entry = iterator.next();
            iterator.remove();
            if (isReady(world, entry)) {
                ready = entry;
                break;
            }
            waiting.add(entry);
        }
        for (Entry entry : waiting) {
            manager.entries.put(entry.key(), entry);
        }
        if (ready != null) {
            manager.markDirty();
            build(world, ready);
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (building != null && !event.getWorld().isRemote) {
            SisyphusBackport.logger.warn("The ruin of chunk {}, {} loaded chunk {}, {} outside its reach while it was built", building.getChunkPosX(),
                    building.getChunkPosZ(), event.getChunk().x, event.getChunk().z);
        }
    }

    private static boolean isReady(World world, Entry entry) {
        for (int x = entry.minChunkX; x <= entry.maxChunkX; x++) {
            for (int z = entry.minChunkZ; z <= entry.maxChunkZ; z++) {
                Chunk chunk = world.getChunkProvider().getLoadedChunk(x, z);
                if (chunk == null || !chunk.isTerrainPopulated()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void build(World world, Entry entry) {
        MapGenStructure structure = WorldGenRuins.generator(world, entry.structure);
        if (!(structure instanceof Deferred)) {
            return;
        }
        // Reads the starts of the world back from its save, if it has not yet since it loaded
        structure.generate(world, entry.chunkX, entry.chunkZ, null);
        StructureStart start = ((Deferred) structure).startAt(entry.chunkX, entry.chunkZ);
        if (start == null) {
            return;
        }
        // The generator builds a start through a chunk that it reaches into, and saves it after
        StructureBoundingBox box = start.getBoundingBox();
        ChunkPos chunk = new ChunkPos((box.minX - 8) >> 4, (box.minZ - 8) >> 4);
        Random random = new Random(world.getSeed() ^ ChunkPos.asLong(entry.chunkX, entry.chunkZ) * 341873128712L ^ entry.structure);
        boolean fallInstantly = BlockFalling.fallInstantly;
        building = start;
        try {
            // Sand and gravel stay where they are put, as they do while chunks are decorated
            BlockFalling.fallInstantly = true;
            structure.generateStructure(world, random, chunk);
        } catch (RuntimeException e) {
            SisyphusBackport.logger.error("Could not build the ruin of chunk {}, {}", entry.chunkX, entry.chunkZ, e);
        } finally {
            building = null;
            BlockFalling.fallInstantly = fallInstantly;
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        entries.clear();
        NBTTagList list = nbt.getTagList("Entries", Constants.NBT.TAG_INT_ARRAY);
        for (int i = 0; i < list.tagCount(); i++) {
            int[] values = list.getIntArrayAt(i);
            if (values.length == 7) {
                Entry entry = new Entry(values[0], values[1], values[2], values[3], values[4], values[5], values[6]);
                entries.put(entry.key(), entry);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Entry entry : entries.values()) {
            list.appendTag(new NBTTagIntArray(new int[]{entry.structure, entry.chunkX, entry.chunkZ, entry.minChunkX, entry.minChunkZ,
                    entry.maxChunkX, entry.maxChunkZ}));
        }
        nbt.setTag("Entries", list);
        return nbt;
    }

    interface Deferred {

        @Nullable
        StructureStart startAt(int chunkX, int chunkZ);
    }

    private static final class Entry {

        final int structure;
        final int chunkX;
        final int chunkZ;
        final int minChunkX;
        final int minChunkZ;
        final int maxChunkX;
        final int maxChunkZ;

        Entry(int structure, int chunkX, int chunkZ, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
            this.structure = structure;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.minChunkX = minChunkX;
            this.minChunkZ = minChunkZ;
            this.maxChunkX = maxChunkX;
            this.maxChunkZ = maxChunkZ;
        }

        String key() {
            return structure + "," + chunkX + "," + chunkZ;
        }
    }
}
