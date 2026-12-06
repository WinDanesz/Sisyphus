package com.windanesz.sisyphus.util;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.entity.living.VillagerLevels;
import com.windanesz.sisyphus.integration.fletchery.SBFletcheryIntegration;
import com.windanesz.sisyphus.mixin.minecraft.world.AccessorBlockStateContainer;
import com.windanesz.sisyphus.mixin.minecraft.world.AccessorBlockStatePaletteHashMap;
import com.windanesz.sisyphus.mixin.minecraft.world.AccessorBlockStatePaletteLinear;
import com.windanesz.sisyphus.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.BlockStateContainer;
import net.minecraft.world.chunk.BlockStatePaletteHashMap;
import net.minecraft.world.chunk.BlockStatePaletteLinear;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IBlockStatePalette;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;

// Like vanilla's point of interest manager, but kept in memory only: rebuilt as chunks load, and claims are restored by the villagers
@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public final class JobSiteIndex {

    private static final Map<World, JobSiteIndex> INDEXES = new WeakHashMap<>();
    @Nullable
    private static Map<Block, String> jobBlocks;

    private final Map<Long, Map<BlockPos, Site>> chunks = new HashMap<>();

    private JobSiteIndex() {
    }

    private static final class Site {

        private final String job;
        @Nullable
        private UUID claimant;

        private Site(String job) {
            this.job = job;
        }
    }

    private static Map<Block, String> jobBlocks() {
        if (jobBlocks == null) {
            Map<Block, String> blocks = new IdentityHashMap<>();
            addJobBlock(blocks, ModBlocks.get("blast_furnace"), "armorer");
            addJobBlock(blocks, ModBlocks.get("smoker"), "butcher");
            addJobBlock(blocks, ModBlocks.get("cartography_table"), "cartographer");
            addJobBlock(blocks, Blocks.BREWING_STAND, "cleric");
            addJobBlock(blocks, ModBlocks.get("composter"), "farmer");
            addJobBlock(blocks, ModBlocks.get("barrel"), "fisherman");
            Block fletchingTable = ModBlocks.get("fletching_table");
            addJobBlock(blocks, fletchingTable == Blocks.AIR ? SBFletcheryIntegration.fletchingTable() : fletchingTable, "fletcher");
            addJobBlock(blocks, Blocks.CAULDRON, "leatherworker");
            addJobBlock(blocks, ModBlocks.get("lectern"), "librarian");
            addJobBlock(blocks, ModBlocks.get("stonecutter"), "mason");
            addJobBlock(blocks, ModBlocks.get("loom"), "shepherd");
            addJobBlock(blocks, ModBlocks.get("smithing_table"), "toolsmith");
            addJobBlock(blocks, ModBlocks.get("grindstone"), "weaponsmith");
            jobBlocks = blocks;
        }
        return jobBlocks;
    }

    private static void addJobBlock(Map<Block, String> blocks, @Nullable Block block, String job) {
        if (block != null && block != Blocks.AIR) {
            blocks.put(block, job);
        }
    }

    @Nullable
    public static String jobOf(Block block) {
        return jobBlocks().get(block);
    }

    public static List<Block> blocksFor(String job) {
        List<Block> blocks = new ArrayList<>();
        for (Map.Entry<Block, String> entry : jobBlocks().entrySet()) {
            if (entry.getValue().equals(job)) {
                blocks.add(entry.getKey());
            }
        }
        return blocks;
    }

    @Nullable
    public static JobSiteIndex of(World world) {
        return world.isRemote || !VillagerLevels.enabled() ? null : INDEXES.computeIfAbsent(world, w -> new JobSiteIndex());
    }

    public static void onBlockChanged(World world, BlockPos pos, IBlockState old, IBlockState state) {
        if (!VillagerLevels.enabled()) {
            return;
        }
        String oldJob = jobOf(old.getBlock());
        String newJob = jobOf(state.getBlock());
        if (oldJob == null && newJob == null) {
            return;
        }
        JobSiteIndex index = of(world);
        if (index == null) {
            return;
        }
        Map<BlockPos, Site> sites = index.chunks.computeIfAbsent(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4), key -> new HashMap<>());
        if (newJob == null) {
            sites.remove(pos);
        } else {
            sites.put(pos.toImmutable(), new Site(newJob));
        }
    }

    @Nullable
    public String jobAt(BlockPos pos) {
        Site site = this.site(pos);
        return site == null ? null : site.job;
    }

    @Nullable
    public UUID claimantAt(BlockPos pos) {
        Site site = this.site(pos);
        return site == null ? null : site.claimant;
    }

    public boolean claim(BlockPos pos, UUID villager) {
        Site site = this.site(pos);
        if (site == null || site.claimant != null && !site.claimant.equals(villager)) {
            return false;
        }
        site.claimant = villager;
        return true;
    }

    public void release(BlockPos pos, UUID villager) {
        Site site = this.site(pos);
        if (site != null && villager.equals(site.claimant)) {
            site.claimant = null;
        }
    }

    // The nearest unclaimed site in a sphere, of a job the predicate accepts
    @Nullable
    public BlockPos findNearest(BlockPos from, int range, Predicate<String> jobs) {
        BlockPos best = null;
        double bestDistance = (double) range * range;
        int chunkRange = (range >> 4) + 1;
        int chunkX = from.getX() >> 4;
        int chunkZ = from.getZ() >> 4;
        for (int x = chunkX - chunkRange; x <= chunkX + chunkRange; x++) {
            for (int z = chunkZ - chunkRange; z <= chunkZ + chunkRange; z++) {
                Map<BlockPos, Site> sites = this.chunks.get(ChunkPos.asLong(x, z));
                if (sites == null) {
                    continue;
                }
                for (Map.Entry<BlockPos, Site> entry : sites.entrySet()) {
                    double distance = entry.getKey().distanceSq(from);
                    if (distance <= bestDistance && entry.getValue().claimant == null && jobs.test(entry.getValue().job)) {
                        best = entry.getKey();
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    @Nullable
    private Site site(BlockPos pos) {
        Map<BlockPos, Site> sites = this.chunks.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        return sites == null ? null : sites.get(pos);
    }

    private void load(Chunk chunk) {
        Map<BlockPos, Site> sites = new HashMap<>();
        for (ExtendedBlockStorage storage : chunk.getBlockStorageArray()) {
            if (storage == Chunk.NULL_BLOCK_STORAGE || storage.isEmpty() || !mayHoldJobSite(storage.getData())) {
                continue;
            }
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        String job = jobOf(storage.get(x, y, z).getBlock());
                        if (job != null) {
                            sites.put(new BlockPos((chunk.x << 4) + x, storage.getYLocation() + y, (chunk.z << 4) + z), new Site(job));
                        }
                    }
                }
            }
        }
        long key = ChunkPos.asLong(chunk.x, chunk.z);
        if (sites.isEmpty()) {
            this.chunks.remove(key);
        } else {
            this.chunks.put(key, sites);
        }
    }

    // A section whose palette lists no job site block can be skipped without reading its 4096 blocks
    private static boolean mayHoldJobSite(BlockStateContainer container) {
        IBlockStatePalette palette = ((AccessorBlockStateContainer) container).sisyphus$getPalette();
        if (palette instanceof BlockStatePaletteLinear) {
            AccessorBlockStatePaletteLinear linear = (AccessorBlockStatePaletteLinear) palette;
            IBlockState[] states = linear.sisyphus$getStates();
            for (int i = 0; i < linear.sisyphus$getArraySize(); i++) {
                if (states[i] != null && jobOf(states[i].getBlock()) != null) {
                    return true;
                }
            }
            return false;
        }
        if (palette instanceof BlockStatePaletteHashMap) {
            for (IBlockState state : ((AccessorBlockStatePaletteHashMap) palette).sisyphus$getStatePaletteMap()) {
                if (state != null && jobOf(state.getBlock()) != null) {
                    return true;
                }
            }
            return false;
        }
        return true;
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        JobSiteIndex index = of(event.getWorld());
        if (index != null) {
            index.load(event.getChunk());
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        JobSiteIndex index = event.getWorld().isRemote ? null : INDEXES.get(event.getWorld());
        if (index != null) {
            index.chunks.remove(ChunkPos.asLong(event.getChunk().x, event.getChunk().z));
        }
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        INDEXES.remove(event.getWorld());
    }
}
