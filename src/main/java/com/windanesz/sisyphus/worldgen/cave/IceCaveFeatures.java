package com.windanesz.sisyphus.worldgen.cave;

import com.windanesz.sisyphus.block.BlockIcicle;
import com.windanesz.sisyphus.integration.deeperdepths.SBDeeperDepthsIntegration;
import com.windanesz.sisyphus.registry.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The large icicles, icicle clusters and crevasses of the ice caves, ported from LargeSpeleothemFeature, SpeleothemClusterFeature and
 * CrevasseFeature. Each reaches at most eight blocks from where it starts, so that it stays in the chunks that are loaded while a chunk is
 * decorated.
 */
final class IceCaveFeatures {

    private static final int REACH = 8;

    private IceCaveFeatures() {
    } // no instances

    private static boolean isEmptyOrWater(IBlockState state) {
        return state.getMaterial() == Material.AIR || state.getMaterial() == Material.WATER;
    }

    private static boolean isEmptyOrWaterOrLava(IBlockState state) {
        return isEmptyOrWater(state) || state.getMaterial() == Material.LAVA;
    }

    private static boolean isDeepslate(Block block) {
        return block != Blocks.AIR && block == SBDeeperDepthsIntegration.deepslate();
    }

    private static boolean isCalcite(Block block) {
        return block != Blocks.AIR && block == ModBlocks.getOrNull("calcite");
    }

    private static boolean isBaseStone(IBlockState state) {
        return state.getBlock() == Blocks.STONE || isDeepslate(state.getBlock());
    }

    // The large_icicle_replaceable tag of the game, with all the stones of 1.12
    private static boolean isIcicleBase(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.PACKED_ICE || isCalcite(block) || isBaseStone(state);
    }

    // The ice_crevasse_replaceables tag of the game
    static boolean isCarvable(IBlockState state) {
        return isIcicleBase(state);
    }

    // The first block above or below that is not air or water, if it is a base block or lava and within reach
    @Nullable
    private static Integer edge(World world, BlockPos origin, EnumFacing direction, int range) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(origin);
        for (int i = 1; i <= range; i++) {
            pos.move(direction);
            if (pos.getY() < 0 || pos.getY() >= world.getHeight()) {
                return null;
            }
            IBlockState state = world.getBlockState(pos);
            if (!isEmptyOrWater(state)) {
                return isIcicleBase(state) || state.getMaterial() == Material.LAVA ? pos.getY() : null;
            }
        }
        return null;
    }

    static double speleothemHeight(double distance, double radius, double scale, double bluntness) {
        if (distance < bluntness) {
            distance = bluntness;
        }
        double r = distance / radius * 0.384D;
        double height = scale * (0.75D * Math.pow(r, 4.0D / 3.0D) - Math.pow(r, 2.0D / 3.0D) - Math.log(r) / 3.0D);
        return Math.max(height, 0.0D) / 0.384D * radius;
    }

    // A column of packed ice from the roof down and one from the floor up, as tall as the cave allows
    static void largeIcicle(World world, Random random, BlockPos origin) {
        if (!isEmptyOrWater(world.getBlockState(origin))) {
            return;
        }
        Integer ceiling = edge(world, origin, EnumFacing.UP, 30);
        Integer floor = edge(world, origin, EnumFacing.DOWN, 30);
        if (ceiling == null || floor == null) {
            return;
        }
        int height = ceiling - floor - 1;
        if (height < 4) {
            return;
        }
        // Vanilla allows a radius of 16; seven keeps it in the loaded chunks
        int maxRadius = MathHelper.clamp((int) (height * 0.33F), 3, 7);
        int radius = 3 + random.nextInt(maxRadius - 3 + 1);
        Spike stalactite = new Spike(new BlockPos(origin.getX(), ceiling - 1, origin.getZ()), false, radius, 0.3D + random.nextDouble() * 0.6D,
                0.4D + random.nextDouble() * 1.6D);
        Spike stalagmite = new Spike(new BlockPos(origin.getX(), floor + 1, origin.getZ()), true, radius, 0.4D + random.nextDouble() * 0.6D,
                0.4D + random.nextDouble() * 1.6D);
        Wind wind = stalactite.suitsWind() && stalagmite.suitsWind() ? new Wind(origin.getY(), random, REACH - radius) : new Wind();
        boolean stalactiteFits = stalactite.embed(world, wind);
        boolean stalagmiteFits = stalagmite.embed(world, wind);
        if (stalactiteFits) {
            stalactite.place(world, random, wind);
        }
        if (stalagmiteFits) {
            stalagmite.place(world, random, wind);
        }
    }

    private static final class Spike {

        private BlockPos root;
        private final boolean pointingUp;
        private int radius;
        private final double bluntness;
        private final double scale;

        Spike(BlockPos root, boolean pointingUp, int radius, double bluntness, double scale) {
            this.root = root;
            this.pointingUp = pointingUp;
            this.radius = radius;
            this.bluntness = bluntness;
            this.scale = scale;
        }

        boolean suitsWind() {
            return this.radius >= 4 && this.bluntness >= 0.6D;
        }

        int heightAt(double distance) {
            return (int) speleothemHeight(distance, this.radius, this.scale, this.bluntness);
        }

        // Moves the root into the rock until a circle of it is mostly rock, halving the radius when it cannot
        boolean embed(World world, Wind wind) {
            while (this.radius > 1) {
                BlockPos pos = this.root;
                int tries = Math.min(10, this.heightAt(0.0D));
                for (int i = 0; i < tries; i++) {
                    if (world.getBlockState(pos).getMaterial() == Material.LAVA) {
                        return false;
                    }
                    if (mostlyInRock(world, wind.offset(pos), this.radius)) {
                        this.root = pos;
                        return true;
                    }
                    pos = this.pointingUp ? pos.down() : pos.up();
                }
                this.radius /= 2;
            }
            return false;
        }

        private static boolean mostlyInRock(World world, BlockPos center, int radius) {
            if (isEmptyOrWaterOrLava(world.getBlockState(center))) {
                return false;
            }
            float step = 6.0F / radius;
            for (float angle = 0.0F; angle < (float) (Math.PI * 2); angle += step) {
                int dx = (int) (MathHelper.cos(angle) * radius);
                int dz = (int) (MathHelper.sin(angle) * radius);
                if (isEmptyOrWaterOrLava(world.getBlockState(center.add(dx, 0, dz)))) {
                    return false;
                }
            }
            return true;
        }

        void place(World world, Random random, Wind wind) {
            IBlockState ice = Blocks.PACKED_ICE.getDefaultState();
            for (int dx = -this.radius; dx <= this.radius; dx++) {
                for (int dz = -this.radius; dz <= this.radius; dz++) {
                    float distance = MathHelper.sqrt(dx * dx + dz * dz);
                    if (distance > this.radius) {
                        continue;
                    }
                    int height = this.heightAt(distance);
                    if (height <= 0) {
                        continue;
                    }
                    if (random.nextFloat() < 0.2F) {
                        height = (int) (height * (0.8F + random.nextFloat() * 0.2F));
                    }
                    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(this.root.add(dx, 0, dz));
                    boolean leftRock = false;
                    int maxY = this.pointingUp ? world.getHeight(pos.getX(), pos.getZ()) : Integer.MAX_VALUE;
                    for (int i = 0; i < height && pos.getY() < maxY && pos.getY() > 0 && pos.getY() < world.getHeight() - 1; i++) {
                        BlockPos at = wind.offset(pos);
                        IBlockState state = world.getBlockState(at);
                        if (isEmptyOrWaterOrLava(state)) {
                            leftRock = true;
                            world.setBlockState(at, ice, 2);
                        } else if (leftRock && isBaseStone(state)) {
                            break;
                        }
                        pos.move(this.pointingUp ? EnumFacing.UP : EnumFacing.DOWN);
                    }
                }
            }
        }
    }

    private static final class Wind {

        private final int originY;
        private final double speedX;
        private final double speedZ;
        private final int maxOffset;

        Wind() {
            this.originY = 0;
            this.speedX = 0.0D;
            this.speedZ = 0.0D;
            this.maxOffset = 0;
        }

        Wind(int originY, Random random, int maxOffset) {
            float speed = random.nextFloat() * 0.3F;
            float direction = random.nextFloat() * (float) Math.PI;
            this.originY = originY;
            this.speedX = MathHelper.cos(direction) * speed;
            this.speedZ = MathHelper.sin(direction) * speed;
            this.maxOffset = Math.max(0, maxOffset);
        }

        BlockPos offset(BlockPos pos) {
            if (this.maxOffset == 0) {
                return pos;
            }
            int dy = this.originY - pos.getY();
            int dx = MathHelper.clamp(MathHelper.floor(this.speedX * dy), -this.maxOffset, this.maxOffset);
            int dz = MathHelper.clamp(MathHelper.floor(this.speedZ * dy), -this.maxOffset, this.maxOffset);
            return pos.add(dx, 0, dz);
        }
    }

    // Icicles of three to five blocks under the packed ice of a roof, more and longer toward the middle
    static void icicleCluster(World world, Random random, BlockPos origin, Block icicle) {
        if (!isEmptyOrWater(world.getBlockState(origin))) {
            return;
        }
        int height = 3 + random.nextInt(3);
        float density = 0.3F + random.nextFloat() * 0.4F;
        int radius = 6;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int fromEdge = Math.min(radius - Math.abs(dx), radius - Math.abs(dz));
                double chance = MathHelper.clampedLerp(0.1D, 1.0D, fromEdge / 3.0D);
                clusterColumn(world, random, origin.add(dx, 0, dz), dx, dz, chance, height, density, icicle);
            }
        }
    }

    private static void clusterColumn(World world, Random random, BlockPos pos, int dx, int dz, double chance, int clusterHeight, float density,
                                      Block icicle) {
        if (!world.isAirBlock(pos)) {
            return;
        }
        Integer ceiling = null;
        for (int i = 1; i <= 32 && pos.getY() + i < world.getHeight(); i++) {
            BlockPos at = pos.up(i);
            if (!world.isAirBlock(at)) {
                ceiling = isEmptyOrWater(world.getBlockState(at)) ? null : at.getY();
                break;
            }
        }
        if (ceiling == null) {
            return;
        }
        Integer floor = null;
        for (int i = 1; i <= 32 && pos.getY() - i > 0; i++) {
            BlockPos at = pos.down(i);
            if (!world.isAirBlock(at)) {
                floor = isEmptyOrWater(world.getBlockState(at)) ? null : at.getY();
                break;
            }
        }
        BlockPos top = new BlockPos(pos.getX(), ceiling, pos.getZ());
        if (random.nextDouble() >= chance || world.getBlockState(top).getMaterial() == Material.LAVA) {
            return;
        }
        int maxHeight = floor != null ? Math.min(clusterHeight, ceiling - floor - 1) : clusterHeight;
        int length = 0;
        if (random.nextFloat() <= density) {
            double mean = MathHelper.clampedLerp(maxHeight / 2.0D, 0.0D, (Math.abs(dx) + Math.abs(dz)) / 8.0D);
            length = (int) MathHelper.clamp(mean + random.nextGaussian() * 3.0D, 0.0D, maxHeight);
        }
        // They only hang from packed ice, as the cluster's base block
        if (world.getBlockState(top).getBlock() != Blocks.PACKED_ICE) {
            return;
        }
        IBlockState state = icicle.getDefaultState().withProperty(BlockIcicle.VERTICAL_DIRECTION, EnumFacing.DOWN);
        for (int i = 1; i <= length && world.isAirBlock(top.down(i)); i++) {
            world.setBlockState(top.down(i), state, 2);
        }
    }

    // A crack in the floor, a few blocks deep, with water at its bottom and brittle ice over it
    static boolean crevasse(World world, Random random, BlockPos pos, IBlockState brittleIce) {
        int carveDepth = 6 + random.nextInt(5);
        if (pos.getY() <= carveDepth) {
            return false;
        }
        // Vanilla allows a length of 16; ten keeps the crevasse and its sealed sides in the loaded chunks
        int branchLength = 10 / 2;
        float yaw = random.nextFloat() * (float) (Math.PI * 2);
        int fillDepth = 4 + random.nextInt(3);
        Map<Long, CarveColumn> columns = new HashMap<>();
        for (int direction = 0; direction < 2; direction++) {
            appendBranch(columns, world, pos, branchLength, carveDepth, yaw + direction * (float) Math.PI, random);
        }
        removeDisconnected(columns, pos);
        if (columns.size() < 10) {
            return false;
        }
        int lowest = Integer.MAX_VALUE;
        for (CarveColumn column : columns.values()) {
            lowest = Math.min(lowest, column.surface.getY());
        }
        int fillLevel = Math.min(pos.getY() - fillDepth, lowest - 1);
        List<CarveColumn> sorted = new ArrayList<>(columns.values());
        sorted.sort(Comparator.<CarveColumn>comparingInt(c -> c.surface.getX()).thenComparingInt(c -> c.surface.getZ()));
        for (CarveColumn column : sorted) {
            carveColumn(world, columns, column, fillLevel, brittleIce);
        }
        return true;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    @Nullable
    private static BlockPos carvableSurface(World world, BlockPos center, int range) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(center.up(range / 2));
        boolean aboveEmpty = world.isAirBlock(pos.up());
        int minY = Math.max(0, pos.getY() - range);
        while (pos.getY() >= minY) {
            IBlockState state = world.getBlockState(pos);
            if (isCarvable(state) && aboveEmpty) {
                return pos.toImmutable();
            }
            aboveEmpty = state.getMaterial() == Material.AIR;
            pos.move(EnumFacing.DOWN);
        }
        return null;
    }

    private static void appendBranch(Map<Long, CarveColumn> columns, World world, BlockPos origin, int length, int carveDepth, float yaw, Random random) {
        double cursorX = origin.getX();
        double cursorZ = origin.getZ();
        int previousY = origin.getY();
        float yawAcceleration = 0.0F;
        for (int step = 0; step < length; step++) {
            cursorX += Math.cos(yaw);
            cursorZ += Math.sin(yaw);
            float turnDirection = (float) random.nextGaussian();
            float turnMagnitude = random.nextFloat();
            yawAcceleration = yawAcceleration * 0.5F + turnDirection * turnMagnitude * 4.0F;
            yaw += yawAcceleration * 0.05F;
            int blockX = MathHelper.floor(cursorX);
            int blockZ = MathHelper.floor(cursorZ);
            BlockPos surface = carvableSurface(world, new BlockPos(blockX, previousY, blockZ), 8);
            if (surface == null) {
                continue;
            }
            float taper = 1.0F - (float) step / length * 0.6F;
            float radius = Math.max(4 * 0.5F * taper, 0.5F);
            int maxDepth = Math.max((int) (carveDepth * taper), 1);
            int expanded = MathHelper.ceil(radius);
            for (int x = blockX - expanded; x <= blockX + expanded; x++) {
                for (int z = blockZ - expanded; z <= blockZ + expanded; z++) {
                    int dx = x - blockX;
                    int dz = z - blockZ;
                    if (dx * dx + dz * dz > radius * radius || columns.containsKey(key(x, z))) {
                        continue;
                    }
                    BlockPos columnSurface = carvableSurface(world, new BlockPos(x, surface.getY(), z), 8);
                    if (columnSurface == null) {
                        continue;
                    }
                    int depth = 1;
                    BlockPos test = columnSurface.down();
                    while (depth < maxDepth && isCarvable(world.getBlockState(test))) {
                        test = test.down();
                        depth++;
                    }
                    columns.put(key(x, z), new CarveColumn(columnSurface, world.getBlockState(columnSurface), depth - 1));
                }
            }
            previousY = surface.getY();
        }
    }

    private static boolean hasSteepNeighbour(Map<Long, CarveColumn> columns, CarveColumn column) {
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            BlockPos next = column.surface.offset(facing);
            CarveColumn neighbour = columns.get(key(next.getX(), next.getZ()));
            if (neighbour != null && Math.abs(column.surface.getY() - neighbour.surface.getY()) > 1) {
                return true;
            }
        }
        return false;
    }

    // Keeps the columns that join the start over gentle steps only
    private static void removeDisconnected(Map<Long, CarveColumn> columns, BlockPos origin) {
        CarveColumn start = columns.get(key(origin.getX(), origin.getZ()));
        if (start == null || hasSteepNeighbour(columns, start)) {
            columns.clear();
            return;
        }
        List<CarveColumn> connected = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        connected.add(start);
        seen.add(key(origin.getX(), origin.getZ()));
        for (int i = 0; i < connected.size(); i++) {
            CarveColumn column = connected.get(i);
            for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
                BlockPos next = column.surface.offset(facing);
                long key = key(next.getX(), next.getZ());
                CarveColumn neighbour = columns.get(key);
                if (neighbour != null && !seen.contains(key) && !hasSteepNeighbour(columns, neighbour)) {
                    connected.add(neighbour);
                    seen.add(key);
                }
            }
        }
        columns.clear();
        for (CarveColumn column : connected) {
            columns.put(key(column.surface.getX(), column.surface.getZ()), column);
        }
    }

    private static boolean blocksWater(IBlockState state) {
        return state.getMaterial().blocksMovement();
    }

    private static boolean nextToLiquid(World world, BlockPos pos) {
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            if (world.getBlockState(pos.offset(facing)).getMaterial().isLiquid()) {
                return true;
            }
        }
        return false;
    }

    private static void carveColumn(World world, Map<Long, CarveColumn> columns, CarveColumn column, int fillLevel, IBlockState brittleIce) {
        IBlockState water = Blocks.WATER.getDefaultState();
        IBlockState air = Blocks.AIR.getDefaultState();
        int bottom = column.surface.getY() - column.depth;
        boolean carved = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.surface);
        while (pos.getY() >= bottom) {
            boolean fill = pos.getY() <= fillLevel;
            if (!fill && nextToLiquid(world, pos)) {
                break;
            }
            Block placed = fill ? Blocks.WATER : Blocks.AIR;
            // Walls the sides in where the crevasse would open onto something water could run through
            for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
                BlockPos side = pos.offset(facing);
                IBlockState sideState = world.getBlockState(side);
                if (!blocksWater(sideState)) {
                    CarveColumn neighbour = columns.get(key(side.getX(), side.getZ()));
                    if ((neighbour == null || !neighbour.contains(pos.getY())) && sideState.getBlock() != placed) {
                        world.setBlockState(side, column.original, 2);
                    }
                }
            }
            world.setBlockState(pos, fill ? water : air, 2);
            if (fill && pos.getY() == bottom) {
                IBlockState below = world.getBlockState(pos.down());
                if (!blocksWater(below) && below.getBlock() != Blocks.WATER) {
                    world.setBlockState(pos.down(), column.original, 2);
                }
            }
            carved = true;
            pos.move(EnumFacing.DOWN);
        }
        if (carved) {
            world.setBlockState(column.surface, brittleIce, 2);
        }
    }

    private static final class CarveColumn {

        final BlockPos surface;
        final IBlockState original;
        final int depth;

        CarveColumn(BlockPos surface, IBlockState original, int depth) {
            this.surface = surface;
            this.original = original;
            this.depth = depth;
        }

        boolean contains(int y) {
            return y >= this.surface.getY() - this.depth && y <= this.surface.getY();
        }
    }
}
