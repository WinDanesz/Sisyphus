package com.windanesz.sisyphus.block;

import com.windanesz.sisyphus.entity.item.EntityFallingIcicle;
import com.windanesz.sisyphus.registry.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class BlockIcicle extends Block {

    public static final PropertyDirection VERTICAL_DIRECTION = PropertyDirection.create("vertical_direction", EnumFacing.Plane.VERTICAL);
    public static final PropertyEnum<Thickness> THICKNESS = PropertyEnum.create("thickness", Thickness.class);
    public static final PropertyBool ATTACHED = PropertyBool.create("attached");

    private static final int MAX_GROWTH_LENGTH = 4;
    private static final float GROWTH_CHANCE = 0.011377778F;
    private static final int MELTS_ABOVE_LIGHT = 4;
    private static final float MAX_OFFSET = 0.125F;

    public BlockIcicle() {
        super(Material.ICE, MapColor.LIGHT_BLUE);
        this.setHardness(0.5F);
        this.setResistance(0.83F);
        this.setSoundType(ModSounds.type("icicle"));
        this.setTickRandomly(true);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(VERTICAL_DIRECTION, EnumFacing.UP).withProperty(THICKNESS, Thickness.TIP)
                .withProperty(ATTACHED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, VERTICAL_DIRECTION, THICKNESS, ATTACHED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(VERTICAL_DIRECTION, (meta & 1) == 0 ? EnumFacing.UP : EnumFacing.DOWN)
                .withProperty(THICKNESS, (meta & 2) == 0 ? Thickness.TIP : Thickness.TIP_MERGE);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(VERTICAL_DIRECTION) == EnumFacing.DOWN ? 1 : 0) | (state.getValue(THICKNESS) == Thickness.TIP_MERGE ? 2 : 0);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing tip = state.getValue(VERTICAL_DIRECTION);
        return state.withProperty(THICKNESS, thickness(world, pos, tip, state.getValue(THICKNESS) == Thickness.TIP_MERGE))
                .withProperty(ATTACHED, !isIcicle(world.getBlockState(pos.offset(tip.getOpposite())), tip));
    }

    private boolean isIcicle(IBlockState state, EnumFacing tip) {
        return state.getBlock() == this && state.getValue(VERTICAL_DIRECTION) == tip;
    }

    // Vanilla reads the stored thickness of the icicle in front; here it is worked out from the two blocks in front instead
    private Thickness thickness(IBlockAccess world, BlockPos pos, EnumFacing tip, boolean merge) {
        IBlockState front = world.getBlockState(pos.offset(tip));
        if (isIcicle(front, tip.getOpposite())) {
            return !merge && front.getValue(THICKNESS) != Thickness.TIP_MERGE ? Thickness.TIP : Thickness.TIP_MERGE;
        }
        if (!isIcicle(front, tip)) {
            return Thickness.TIP;
        }
        // The icicle in front is a tip when nothing of the same direction is in front of it
        if (!isIcicle(world.getBlockState(pos.offset(tip, 2)), tip)) {
            return Thickness.FRUSTUM;
        }
        return isIcicle(world.getBlockState(pos.offset(tip.getOpposite())), tip) ? Thickness.MIDDLE : Thickness.BASE;
    }

    private boolean canStay(IBlockAccess world, BlockPos pos, EnumFacing tip) {
        BlockPos behind = pos.offset(tip.getOpposite());
        IBlockState state = world.getBlockState(behind);
        return state.getBlockFaceShape(world, behind, tip) == BlockFaceShape.SOLID || isIcicle(state, tip);
    }

    private boolean isStalactite(IBlockState state) {
        return state.getBlock() == this && state.getValue(VERTICAL_DIRECTION) == EnumFacing.DOWN;
    }

    private boolean isStalagmite(IBlockState state) {
        return state.getBlock() == this && state.getValue(VERTICAL_DIRECTION) == EnumFacing.UP;
    }

    private boolean isStartPos(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getBlock() == this && world.getBlockState(pos.offset(state.getValue(VERTICAL_DIRECTION).getOpposite())).getBlock() != this;
    }

    private boolean isTip(IBlockState actual, boolean includeMerged) {
        Thickness thickness = actual.getValue(THICKNESS);
        return thickness == Thickness.TIP || includeMerged && thickness == Thickness.TIP_MERGE;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && (canStay(world, pos, EnumFacing.UP) || canStay(world, pos, EnumFacing.DOWN));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        // Looking down puts it on the floor, pointing up
        EnumFacing tip = placer.rotationPitch > 0.0F ? EnumFacing.UP : EnumFacing.DOWN;
        if (!canStay(world, pos, tip)) {
            tip = tip.getOpposite();
        }
        boolean merge = !placer.isSneaking();
        return this.getDefaultState().withProperty(VERTICAL_DIRECTION, tip)
                .withProperty(THICKNESS, merge && thickness(world, pos, tip, true) == Thickness.TIP_MERGE ? Thickness.TIP_MERGE : Thickness.TIP);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        EnumFacing tip = state.getValue(VERTICAL_DIRECTION);
        if (!fromPos.equals(pos.offset(tip.getOpposite())) || canStay(world, pos, tip)) {
            return;
        }
        if (tip == EnumFacing.DOWN) {
            if (!world.isUpdateScheduled(pos, this)) {
                world.scheduleUpdate(pos, this, 2);
            }
        } else {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (isStalagmite(state) && !canStay(world, pos, EnumFacing.UP)) {
            world.destroyBlock(pos, true);
        } else {
            fall(world, pos);
        }
    }

    // Every piece from here down to the tip falls; the tip hurts more the longer the icicle is
    private void fall(World world, BlockPos start) {
        // Read every piece before removing any, since the shape of each depends on its neighbours
        List<IBlockState> pieces = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(start);
        for (IBlockState state = world.getBlockState(pos); isStalactite(state); state = world.getBlockState(pos.move(EnumFacing.DOWN))) {
            IBlockState actual = state.getActualState(world, pos).withProperty(ATTACHED, false);
            pieces.add(actual);
            if (isTip(actual, true)) {
                break;
            }
        }
        for (int i = 0; i < pieces.size(); i++) {
            IBlockState actual = pieces.get(i);
            BlockPos piece = start.down(i);
            float damage = isTip(actual, true) ? Math.max(1 + i, 6) : 0.0F;
            EntityFallingIcicle entity = new EntityFallingIcicle(world, piece.getX() + 0.5D, piece.getY(), piece.getZ() + 0.5D, actual, damage);
            world.setBlockState(piece, Blocks.AIR.getDefaultState(), 2);
            world.spawnEntity(entity);
        }
    }

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        IBlockState actual = state.getActualState(world, pos);
        if (!isStartPos(state, world, pos) && wouldMelt(world, pos)) {
            if (!isStalagmite(state) && (!isTip(actual, true) || world.isAirBlock(pos.down()))) {
                fall(world, pos);
            } else {
                world.destroyBlock(pos, true);
            }
        } else if (random.nextFloat() < GROWTH_CHANCE && isStalactite(state) && isStartPos(state, world, pos)) {
            grow(world, pos, state);
        }
    }

    private boolean wouldMelt(World world, BlockPos pos) {
        return world.provider.doesWaterVaporize() || world.getLightFor(EnumSkyBlock.BLOCK, pos) > MELTS_ABOVE_LIGHT
                || world.getBlockState(pos.down()).getBlock() == Blocks.MAGMA || world.getBlockState(pos.down(2)).getBlock() == Blocks.MAGMA;
    }

    // Only under packed ice, only downward, up to five blocks long, and never merging
    private void grow(World world, BlockPos start, IBlockState state) {
        if (world.getBlockState(start.up()).getBlock() != Blocks.PACKED_ICE || wouldMelt(world, start)) {
            return;
        }
        BlockPos tip = start;
        if (!isTip(state.getActualState(world, start), false)) {
            tip = null;
            for (int i = 1; i < MAX_GROWTH_LENGTH; i++) {
                BlockPos next = start.down(i);
                IBlockState nextState = world.getBlockState(next);
                if (!isStalactite(nextState)) {
                    break;
                }
                if (isTip(nextState.getActualState(world, next), false)) {
                    tip = next;
                    break;
                }
            }
        }
        if (tip == null || !isTip(world.getBlockState(tip).getActualState(world, tip), false)) {
            return;
        }
        BlockPos target = tip.down();
        if (!world.isAirBlock(target)) {
            return;
        }
        world.setBlockState(target, this.getDefaultState().withProperty(VERTICAL_DIRECTION, EnumFacing.DOWN));
    }

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        IBlockState state = world.getBlockState(pos);
        if (isStalagmite(state) && state.getActualState(world, pos).getValue(THICKNESS) == Thickness.TIP) {
            entity.fall(fallDistance + 2.5F, 2.0F);
        } else {
            super.onFallenUpon(world, pos, entity, fallDistance);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        IBlockState actual = state.getActualState(world, pos);
        if (isStalactite(state) && actual.getValue(THICKNESS) == Thickness.TIP && random.nextFloat() <= 0.02F) {
            Vec3d offset = state.getOffset(world, pos);
            world.spawnParticle(EnumParticleTypes.FALLING_DUST, pos.getX() + 0.5D + offset.x, pos.getY() + 5.0D / 16.0D - 1.0D / 16.0D,
                    pos.getZ() + 0.5D + offset.z, 0.0D, 0.0D, 0.0D, Block.getStateId(Blocks.SNOW.getDefaultState()));
        }
    }

    @Override
    public EnumOffsetType getOffsetType() {
        return EnumOffsetType.XZ;
    }

    @Override
    public Vec3d getOffset(IBlockState state, IBlockAccess world, BlockPos pos) {
        long random = MathHelper.getCoordinateRandom(pos.getX(), 0, pos.getZ());
        double x = MathHelper.clamp(((random >> 16 & 15L) / 15.0F - 0.5D) * 0.5D, -MAX_OFFSET, MAX_OFFSET);
        double z = MathHelper.clamp(((random >> 24 & 15L) / 15.0F - 0.5D) * 0.5D, -MAX_OFFSET, MAX_OFFSET);
        return new Vec3d(x, 0.0D, z);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        IBlockState actual = state.getActualState(world, pos);
        double width;
        double minY = 0.0D;
        double maxY = 1.0D;
        switch (actual.getValue(THICKNESS)) {
            case TIP:
                width = 6.0D;
                if (actual.getValue(VERTICAL_DIRECTION) == EnumFacing.DOWN) {
                    minY = 5.0D / 16.0D;
                } else {
                    maxY = 11.0D / 16.0D;
                }
                break;
            case FRUSTUM:
                width = 8.0D;
                break;
            case MIDDLE:
                width = 10.0D;
                break;
            case BASE:
                width = 12.0D;
                break;
            default:
                width = 6.0D;
                break;
        }
        double a = (16.0D - width) / 32.0D;
        return new AxisAlignedBB(a, minY, a, 1.0D - a, maxY, 1.0D - a).offset(state.getOffset(world, pos));
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    @Nullable
    @Override
    public PathNodeType getAiPathNodeType(IBlockState state, IBlockAccess world, BlockPos pos) {
        return PathNodeType.BLOCKED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    public enum Thickness implements IStringSerializable {
        TIP_MERGE, TIP, FRUSTUM, MIDDLE, BASE;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
