package com.windanesz.sisyphus.mixin.minecraft;

import com.windanesz.sisyphus.worldgen.cave.NoiseCaves;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureMineshaftPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

@Mixin(StructureMineshaftPieces.Corridor.class)
public abstract class MixinStructureMineshaftCorridor extends StructureComponent {

    @Inject(method = "addComponentParts", at = @At("RETURN"))
    private void sisyphus$removeFloatingWebs(World world, Random random, StructureBoundingBox box, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || !NoiseCaves.active(world)) {
            return;
        }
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
