package com.windanesz.sisyphus.mixin.minecraft.worldgen;

import com.windanesz.sisyphus.block.BlockChain;
import com.windanesz.sisyphus.registry.ModBlocks;
import com.windanesz.sisyphus.worldgen.cave.NoiseCaves;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockNewLog;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureMineshaftPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

@Mixin(StructureMineshaftPieces.Corridor.class)
public abstract class MixinStructureMineshaftCorridor extends StructureComponent {

    @Shadow
    private int sectionCount;

    @Inject(method = "addComponentParts", at = @At("RETURN"))
    private void sisyphus$fitToNoiseCaves(World world, Random random, StructureBoundingBox box, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || !NoiseCaves.active(world)) {
            return;
        }
        sisyphus$placeDoubleLowerOrUpperSupport(world, box, 0, -1, 2);
        if (this.sectionCount > 1) {
            sisyphus$placeDoubleLowerOrUpperSupport(world, box, 0, -1, this.sectionCount * 5 - 1 - 2);
        }
        sisyphus$removeFloatingWebs(world, box);
    }

    private void sisyphus$placeDoubleLowerOrUpperSupport(World world, StructureBoundingBox box, int x, int y, int z) {
        sisyphus$fillPillarDownOrChainUp(world, box, x, y, z);
        sisyphus$fillPillarDownOrChainUp(world, box, x + 2, y, z);
    }

    private void sisyphus$fillPillarDownOrChainUp(World world, StructureBoundingBox box, int x, int y, int z) {
        IBlockState plank = this.getBlockStateFromPos(world, x, y, z, box);
        if (plank.getBlock() != Blocks.PLANKS) {
            return;
        }
        BlockPlanks.EnumType wood = plank.getValue(BlockPlanks.VARIANT);
        IBlockState log;
        IBlockState fence;
        // Peice is package-private, so the planks tell a mesa corridor from a normal one
        if (wood == BlockPlanks.EnumType.OAK) {
            log = Blocks.LOG.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.OAK).withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Y);
            fence = Blocks.OAK_FENCE.getDefaultState();
        } else if (wood == BlockPlanks.EnumType.DARK_OAK) {
            log = Blocks.LOG2.getDefaultState().withProperty(BlockNewLog.VARIANT, BlockPlanks.EnumType.DARK_OAK).withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Y);
            fence = Blocks.DARK_OAK_FENCE.getDefaultState();
        } else {
            return;
        }
        Block lichen = ModBlocks.get("glow_lichen");
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(this.getXWithOffset(x, z), this.getYWithOffset(y), this.getZWithOffset(x, z));
        int worldY = pos.getY();
        boolean checkBelow = true;
        boolean checkAbove = true;
        for (int distance = 1; checkBelow || checkAbove; distance++) {
            if (checkBelow) {
                pos.setY(worldY - distance);
                IBlockState below = world.getBlockState(pos);
                boolean emptyBelow = sisyphus$replaceable(below, lichen) && below.getMaterial() != Material.LAVA;
                if (!emptyBelow && below.getBlockFaceShape(world, pos, EnumFacing.UP) == BlockFaceShape.SOLID) {
                    sisyphus$fillColumnBetween(world, log, pos, worldY - distance + 1, worldY);
                    return;
                }
                checkBelow = distance <= 20 && emptyBelow && pos.getY() > 1;
            }
            if (checkAbove) {
                pos.setY(worldY + distance);
                IBlockState above = world.getBlockState(pos);
                boolean emptyAbove = sisyphus$replaceable(above, lichen);
                if (!emptyAbove && sisyphus$canHangChainBelow(world, pos, above)) {
                    Block chain = ModBlocks.get("chain");
                    IBlockState hanging = chain instanceof BlockChain ? chain.getDefaultState().withProperty(BlockChain.AXIS, EnumFacing.Axis.Y) : fence;
                    world.setBlockState(pos.setPos(pos.getX(), worldY + 1, pos.getZ()), fence, 2);
                    sisyphus$fillColumnBetween(world, hanging, pos, worldY + 2, worldY + distance);
                    return;
                }
                checkAbove = distance <= 50 && emptyAbove && pos.getY() < world.getHeight() - 1;
            }
        }
    }

    private static void sisyphus$fillColumnBetween(World world, IBlockState state, BlockPos.MutableBlockPos pos, int bottomInclusive, int topExclusive) {
        for (int y = bottomInclusive; y < topExclusive; y++) {
            world.setBlockState(pos.setPos(pos.getX(), y, pos.getZ()), state, 2);
        }
    }

    private static boolean sisyphus$replaceable(IBlockState state, Block lichen) {
        Material material = state.getMaterial();
        return material == Material.AIR || material.isLiquid() || (lichen != Blocks.AIR && state.getBlock() == lichen);
    }

    private static boolean sisyphus$canHangChainBelow(World world, BlockPos pos, IBlockState state) {
        BlockFaceShape shape = state.getBlockFaceShape(world, pos, EnumFacing.DOWN);
        boolean center = shape == BlockFaceShape.SOLID || shape == BlockFaceShape.CENTER_SMALL || shape == BlockFaceShape.CENTER || shape == BlockFaceShape.CENTER_BIG;
        return center && !(state.getBlock() instanceof BlockFalling);
    }

    private void sisyphus$removeFloatingWebs(World world, StructureBoundingBox box) {
        int minX = Math.max(this.boundingBox.minX, box.minX);
        int minY = Math.max(this.boundingBox.minY, box.minY);
        int minZ = Math.max(this.boundingBox.minZ, box.minZ);
        int maxX = Math.min(this.boundingBox.maxX, box.maxX);
        int maxY = Math.min(this.boundingBox.maxY, box.maxY);
        int maxZ = Math.min(this.boundingBox.maxZ, box.maxZ);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (world.getBlockState(pos).getBlock() == Blocks.WEB && sisyphus$sturdyNeighbours(world, box, pos) < 2) {
                        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
    }

    // 26.3 keeps a mineshaft web only with 2 sturdy neighbours, so webs no longer float where corridors cross the big caves
    private static int sisyphus$sturdyNeighbours(World world, StructureBoundingBox box, BlockPos pos) {
        int sturdy = 0;
        for (EnumFacing facing : EnumFacing.values()) {
            BlockPos neighbour = pos.offset(facing);
            if (box.isVecInside(neighbour) && world.getBlockState(neighbour).getBlockFaceShape(world, neighbour, facing.getOpposite()) == BlockFaceShape.SOLID) {
                sturdy++;
            }
        }
        return sturdy;
    }
}
