package com.windanesz.sisyphus.mixin.minecraft.block;

import com.windanesz.sisyphus.Settings;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BlockRailBase.class)
public abstract class MixinBlockRailBase extends Block {

    private MixinBlockRailBase(Material material) {
        super(material);
    }

    @Shadow
    public abstract IProperty<BlockRailBase.EnumRailDirection> getShapeProperty();

    // Glass, ice, glowstone, sea lanterns and leaves have a solid top face but aren't side solid, as they aren't opaque
    @Redirect(method = {"canPlaceBlockAt", "neighborChanged"}, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/block/state/IBlockState;isSideSolid(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)Z"))
    private boolean sisyphus$canSupportRail(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return state.isSideSolid(world, pos, side)
                || Settings.gameplay.minecarts.enableRailPlacement && state.getBlockFaceShape(world, pos, side) == BlockFaceShape.SOLID;
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        IBlockState state = super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer);
        if (!Settings.gameplay.minecarts.enableRailPlacement || placer == null) {
            return state;
        }
        boolean eastWest = placer.getHorizontalFacing().getAxis() == EnumFacing.Axis.X;
        return state.withProperty(this.getShapeProperty(), eastWest ? BlockRailBase.EnumRailDirection.EAST_WEST : BlockRailBase.EnumRailDirection.NORTH_SOUTH);
    }
}
