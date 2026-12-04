package com.windanesz.sisyphus.worldgen.cave;

import com.windanesz.biomesbelow.api.BigCaves;
import com.windanesz.biomesbelow.api.CaveDecoration;
import com.windanesz.biomesbelow.api.CaveZone;
import com.windanesz.biomesbelow.api.CaveZones;
import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.block.*;
import com.windanesz.sisyphus.integration.deeperdepths.SBDeeperDepthsIntegration;
import com.windanesz.sisyphus.registry.ModBiomes;
import com.windanesz.sisyphus.registry.ModBlocks;
import com.windanesz.sisyphus.worldgen.WorldGenAzaleaTree;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.*;

public class WorldGenLushCaves {

    public static CaveZone ZONE;

    private static Block deepslate;
    private static Block rootedDirt;

    private static Settings.LushCaves settings() {
        return Settings.worldGeneration.lushCaves;
    }

    private static boolean chance(Random random, double percent) {
        return random.nextDouble() * 100.0D < percent;
    }

    public static void register() {
        ZONE = CaveZones.builder(ModBiomes.lush_caves).priority(-100)
                .dimensions(world -> Settings.allowsDimension(settings().dimensions, world)).enabled(world -> settings().enabled && ground() != null)
                .patches(world -> settings().zoneSize, world -> settings().zoneCoverage).salt(0L)
                .minY(world -> settings().minHeight).maxY(world -> settings().maxHeight).belowGround(5)
                .bigCaves(world -> settings().enableBigCaves ? new BigCaves(settings().bigCaveOpenness, settings().bigCaveSize,
                        settings().bigCaveMinHeight, settings().bigCaveMaxHeight, settings().bigCaveRoof) : null)
                .decorator(8, WorldGenLushCaves::decorate).register();
    }

    static Block ground() {
        if (Settings.buildingBlocks.enableMoss && ModBlocks.moss_block != null) {
            return ModBlocks.moss_block;
        }
        return block("rooted_dirt");
    }

    private static Block block(String name) {
        Block block = ModBlocks.get(name);
        return block == Blocks.AIR ? null : block;
    }

    private static boolean isGround(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.STONE || block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.GRAVEL || block == Blocks.SAND
                || block == Blocks.CLAY) {
            return true;
        }
        return block != Blocks.AIR && (block == deepslate || block == rootedDirt || block == ModBlocks.moss_block || WorldGenIceCaves.isOreDictStone(state));
    }

    private static boolean isWater(IBlockState state) {
        return state.getMaterial() == Material.WATER;
    }

    private static void poolsInColumn(World world, Random random, int x, int z, int top, int bottom) {
        double pools = settings().clayPools;
        for (int y = top; y >= bottom; y--) {
            BlockPos floor = new BlockPos(x, y, z);
            if (chance(random, pools) && isGround(world.getBlockState(floor)) && world.isAirBlock(floor.up())
                    && world.isAirBlock(floor.up(2))) {
                clayPool(world, random, floor);
            }
        }
    }

    private static void decorateColumn(World world, Random random, int x, int z, int top, int bottom) {
        for (int y = top; y >= bottom; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            IBlockState state = world.getBlockState(pos);
            if (!isGround(state)) {
                continue;
            }
            if (world.isAirBlock(pos.down())) {
                decorateCeiling(world, random, pos, state);
            }
            if (world.isAirBlock(pos.up()) && state.getBlock() != Blocks.CLAY) {
                decorateFloor(world, random, pos);
            }
        }
    }

    private static void decorateFloor(World world, Random random, BlockPos floor) {
        if (chance(random, settings().floorMoss)) {
            world.setBlockState(floor, ground().getDefaultState(), 2);
            plant(world, random, floor);
        }
        if (chance(random, settings().glowLichen)) {
            // glow lichen on the wall of the cave
            EnumFacing side = EnumFacing.byHorizontalIndex(random.nextInt(4));
            BlockPos air = floor.up(1 + random.nextInt(3));
            if (world.isAirBlock(air) && isGround(world.getBlockState(air.offset(side)))) {
                BlockGlowLichen.addFace(world, air, side);
            }
        }
    }

    private static void plant(World world, Random random, BlockPos floor) {
        BlockPos top = floor.up();
        if (!world.isAirBlock(top)) {
            return;
        }
        if (!chance(random, settings().floorPlants)) {
            return;
        }
        // out of 80: 21 moss carpet, 42 grass, 8 tall grass, 6 azaleas and 3 flowering azaleas
        double roll = random.nextDouble() * 80.0D;
        if (roll < 21.0D) {
            if (Settings.buildingBlocks.enableMoss && ModBlocks.moss_carpet != null) {
                world.setBlockState(top, ModBlocks.moss_carpet.getDefaultState(), 2);
            }
        } else if (roll < 63.0D) {
            world.setBlockState(top, Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS), 2);
        } else if (roll < 71.0D) {
            if (world.isAirBlock(top.up())) {
                Blocks.DOUBLE_PLANT.placeAt(world, top, BlockDoublePlant.EnumPlantType.GRASS, 2);
            }
        } else {
            Block azalea = block(roll < 77.0D ? "azalea" : "flowering_azalea");
            if (azalea != null) {
                world.setBlockState(top, azalea.getDefaultState(), 2);
            }
        }
    }

    /**
     * Water only goes where it has rock or clay on every side, so none of it runs off.
     */
    private static void clayPool(World world, Random random, BlockPos center) {
        // at most seven blocks, so that the pool and the blocks next to it are in the chunks that are there
        int largest = Math.max(2, Math.min(7, settings().largestClayPool));
        int radius = Math.max(2, largest - 2) + random.nextInt(largest - Math.max(2, largest - 2) + 1);
        List<BlockPos> floors = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                // an uneven edge
                if (dx * dx + dz * dz > radius * radius - random.nextInt(radius + 1)) {
                    continue;
                }
                for (int dy = 1; dy >= -1; dy--) {
                    BlockPos at = center.add(dx, dy, dz);
                    if (isGround(world.getBlockState(at)) && world.isAirBlock(at.up())) {
                        floors.add(at);
                        break;
                    }
                }
            }
        }
        Set<BlockPos> pool = new HashSet<>(floors);
        for (BlockPos floor : floors) {
            world.setBlockState(floor, Blocks.CLAY.getDefaultState(), 2);
            if (isGround(world.getBlockState(floor.down()))) {
                world.setBlockState(floor.down(), Blocks.CLAY.getDefaultState(), 2);
            }
        }
        // The water: a cell of the pool that is closed in on every side by rock or by the pool, and has ground under it. Where a
        // cell is not, it stays clay, which closes in the cells next to it.
        List<BlockPos> water = new ArrayList<>();
        for (BlockPos floor : floors) {
            if (holdsWater(world, pool, floor)) {
                water.add(floor);
            }
        }
        for (BlockPos at : water) {
            world.setBlockState(at, Blocks.WATER.getDefaultState(), 2);
        }
        for (BlockPos floor : floors) {
            boolean wet = isWater(world.getBlockState(floor));
            BlockPos soil = wet ? floor.down() : floor;
            double roll = random.nextDouble();
            if (roll < (wet ? 0.14D : 0.16D)) {
                placeSmallDripleaf(world, random, soil);
            } else if (roll < (wet ? 0.21D : 0.22D)) {
                placeBigDripleaf(world, random, soil);
            }
        }
    }

    private static boolean holdsWater(World world, Set<BlockPos> pool, BlockPos at) {
        if (!world.getBlockState(at.down()).getMaterial().isSolid() || !world.isAirBlock(at.up())) {
            return false;
        }
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            BlockPos next = at.offset(side);
            if (!pool.contains(next) && !world.getBlockState(next).isFullCube()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isRoom(World world, BlockPos pos) {
        return world.isAirBlock(pos) || isWater(world.getBlockState(pos));
    }

    private static void placeSmallDripleaf(World world, Random random, BlockPos floor) {
        Block small = block("small_dripleaf");
        BlockPos top = floor.up();
        if (small == null || !BlockSmallDripleaf.canGrowOn(world.getBlockState(floor)) || !isRoom(world, top) || !world.isAirBlock(top.up())) {
            return;
        }
        IBlockState state = small.getDefaultState().withProperty(BlockSmallDripleaf.FACING, EnumFacing.byHorizontalIndex(random.nextInt(4)));
        world.setBlockState(top, state.withProperty(BlockSmallDripleaf.HALF, BlockDoublePlant.EnumBlockHalf.LOWER), 2);
        world.setBlockState(top.up(), state.withProperty(BlockSmallDripleaf.HALF, BlockDoublePlant.EnumBlockHalf.UPPER), 2);
    }

    private static void placeBigDripleaf(World world, Random random, BlockPos floor) {
        Block stem = block("big_dripleaf_stem");
        Block leaf = block("big_dripleaf");
        BlockPos top = floor.up();
        if (stem == null || leaf == null || !BlockBigDripleaf.isSoil(world.getBlockState(floor)) || !isRoom(world, top)) {
            return;
        }
        boolean wet = isWater(world.getBlockState(top));
        EnumFacing facing = EnumFacing.byHorizontalIndex(random.nextInt(4));
        // in water, the leaf is above the water
        int height = (wet ? 2 : 1) + random.nextInt(3);
        for (int i = 1; i < height; i++) {
            if (!world.isAirBlock(top.up(i))) {
                height = i;
                break;
            }
        }
        if (wet && height < 2) {
            return;
        }
        for (int i = 0; i < height - 1; i++) {
            world.setBlockState(top.up(i), stem.getDefaultState().withProperty(BlockBigDripleafStem.FACING, facing), 2);
        }
        world.setBlockState(top.up(height - 1), leaf.getDefaultState().withProperty(BlockBigDripleaf.FACING, facing), 2);
    }

    private static void decorateCeiling(World world, Random random, BlockPos ceiling, IBlockState state) {
        Settings.LushCaves settings = settings();
        if (Settings.buildingBlocks.enableMoss && ModBlocks.moss_block != null && state.getBlock() != Blocks.CLAY && chance(random, settings.roofMoss)) {
            world.setBlockState(ceiling, ModBlocks.moss_block.getDefaultState(), 2);
        }
        BlockPos under = ceiling.down();
        // how much air there is under the roof, down to the floor or to the water
        int room = 0;
        while (room < settings.longestCaveVine + 2 && world.isAirBlock(under.down(room))) {
            room++;
        }
        // one of them at most under each block of the roof
        double roll = random.nextDouble() * 100.0D;
        if (roll < settings.caveVines) {
            // the vines stop a block or two above the floor
            hangVine(world, random, under, room - 2);
        } else if (roll < settings.caveVines + settings.sporeBlossoms) {
            Block spore = block("spore_blossom");
            if (spore != null) {
                world.setBlockState(under, spore.getDefaultState(), 2);
            }
        } else if (roll < settings.caveVines + settings.sporeBlossoms + settings.glowLichen) {
            BlockGlowLichen.addFace(world, under, EnumFacing.UP);
        }
    }

    private static void hangVine(World world, Random random, BlockPos start, int maxLength) {
        Block vines = block("cave_vines");
        Block plant = block("cave_vines_plant");
        if (vines == null || plant == null || maxLength < 1) {
            return;
        }
        Settings.LushCaves settings = settings();
        int kind = random.nextInt(15);
        int length = kind < 2 ? 1 + random.nextInt(Math.max(1, settings.longestCaveVine)) : kind < 5 ? 1 + random.nextInt(3) : 1 + random.nextInt(7);
        length = Math.min(length, Math.min(maxLength, settings.longestCaveVine));
        for (int i = 0; i < length; i++) {
            Block block = i == length - 1 ? vines : plant;
            world.setBlockState(start.down(i), block.getDefaultState().withProperty(BlockCaveVines.BERRIES, chance(random, settings.glowBerries)), 2);
        }
    }

    private static void rootedAzaleaTree(World world, Random random, int x, int z, int top, int bottom) {
        Block rooted = block("rooted_dirt");
        Block hanging = block("hanging_roots");
        if (rooted == null || hanging == null) {
            return;
        }
        for (int y = top; y > bottom + 4; y--) {
            BlockPos air = new BlockPos(x, y, z);
            BlockPos ceiling = air.up();
            if (!world.isAirBlock(air) || !isGround(world.getBlockState(ceiling))) {
                continue;
            }
            // the floor under it, in the same cave
            BlockPos floor = null;
            for (int down = 1; down <= 14; down++) {
                BlockPos at = air.down(down);
                if (!world.isAirBlock(at)) {
                    floor = isGround(world.getBlockState(at)) ? at : null;
                    break;
                }
            }
            if (floor == null || air.getY() - floor.getY() < 5) {
                continue;
            }
            if (!WorldGenAzaleaTree.generate(world, random, floor.up(), air.getY() - floor.getY() - 2)) {
                return;
            }
            roots(world, random, ceiling, rooted, hanging);
            return;
        }
    }

    private static void roots(World world, Random random, BlockPos ceiling, Block rooted, Block hanging) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx * dx + dz * dz > 9) {
                    continue;
                }
                if (dx != 0 || dz != 0) {
                    if (random.nextFloat() < 0.45F) {
                        continue;
                    }
                }
                // the column of rooted dirt goes up from the roof, for as long as there is rock for it to take the place of
                for (int up = 0; up < 100; up++) {
                    BlockPos at = ceiling.add(dx, up, dz);
                    if (at.getY() > world.getHeight() - 6 || !isGround(world.getBlockState(at))) {
                        break;
                    }
                    world.setBlockState(at, rooted.getDefaultState(), 2);
                }
                BlockPos under = ceiling.add(dx, -1, dz);
                if (world.isAirBlock(under) && random.nextFloat() < 0.55F && world.getBlockState(under.up()).getBlock() == rooted) {
                    world.setBlockState(under, hanging.getDefaultState(), 2);
                    if (random.nextBoolean() && world.isAirBlock(under.down())) {
                        world.setBlockState(under.down(), hanging.getDefaultState(), 2);
                    }
                }
            }
        }
    }

    private static void decorate(CaveDecoration d) {
        World world = d.getWorld();
        Random random = d.getRandom();
        boolean[] lush = new boolean[256];
        for (int i = 0; i < 256; i++) {
            lush[i] = d.owns(i & 15, i >> 4);
        }
        deepslate = SBDeeperDepthsIntegration.deepslate();
        rootedDirt = block("rooted_dirt");
        // The pools come first, and the moss does not cover their clay, as in the game
        for (int i = 0; i < 256; i++) {
            if (lush[i]) {
                int lx = i & 15;
                int lz = i >> 4;
                poolsInColumn(world, random, d.getX(lx), d.getZ(lz), d.getTop(lx, lz), d.getBottom(lx, lz));
            }
        }
        for (int i = 0; i < 256; i++) {
            if (lush[i]) {
                int lx = i & 15;
                int lz = i >> 4;
                decorateColumn(world, random, d.getX(lx), d.getZ(lz), d.getTop(lx, lz), d.getBottom(lx, lz));
            }
        }
        double trees = settings().rootedAzaleaTrees;
        for (int i = (int) trees + (random.nextDouble() < trees - (int) trees ? 1 : 0); i > 0; i--) {
            int lx = 3 + random.nextInt(10);
            int lz = 3 + random.nextInt(10);
            if (d.owns(lx, lz)) {
                rootedAzaleaTree(world, random, d.getX(lx), d.getZ(lz), d.getTop(lx, lz) - 1, d.getBottom(lx, lz));
            }
        }
    }
}
