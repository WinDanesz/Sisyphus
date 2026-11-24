package com.windanesz.sisyphus.block;

import com.windanesz.sisyphus.entity.living.EntityFrostbite;
import com.windanesz.sisyphus.registry.ModSounds;
import net.minecraft.block.BlockIce;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityStray;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * Cracks under living things, one step every 24 ticks, and breaks after the third crack, cracking its neighbours.
 */
public class BlockBrittleIce extends BlockIce {

    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 3);
    private static final int TICK_DELAY = 24;

    public BlockBrittleIce(SoundType sound) {
        this.setHardness(0.5F);
        this.setResistance(0.83F);
        this.setSoundType(sound);
        this.setTickRandomly(false);
        this.setDefaultState(this.blockState.getBaseState().withProperty(AGE, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AGE, Math.min(meta, 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE);
    }

    private static boolean cracksUnder(World world, BlockPos pos, Entity entity) {
        if (!(entity instanceof EntityLivingBase) || entity instanceof EntityStray || entity instanceof EntityFrostbite) {
            return false;
        }
        if (entity instanceof EntityPlayer) {
            return world.getMinecraftServer() == null || !world.getMinecraftServer().isBlockProtected(world, pos, (EntityPlayer) entity);
        }
        return world.getGameRules().getBoolean("mobGriefing");
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        if (world.isRemote || !cracksUnder(world, pos, entity) || world.isUpdateScheduled(pos, this)) {
            return;
        }
        if (crack(world, pos, world.getBlockState(pos))) {
            for (EnumFacing facing : EnumFacing.values()) {
                BlockPos neighbour = pos.offset(facing);
                IBlockState state = world.getBlockState(neighbour);
                if (state.getBlock() == this && !crack(world, neighbour, state)) {
                    world.scheduleUpdate(neighbour, this, TICK_DELAY);
                }
            }
        }
        world.scheduleUpdate(pos, this, TICK_DELAY);
    }

    // True when it broke
    private boolean crack(World world, BlockPos pos, IBlockState state) {
        int age = state.getValue(AGE);
        if (age >= 3) {
            world.destroyBlock(pos, false);
            return true;
        }
        world.setBlockState(pos, state.withProperty(AGE, age + 1), 2);
        world.playSound(null, pos, ModSounds.event("block.brittle_ice.crack"), SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (age == 0 && world instanceof WorldServer) {
            ((WorldServer) world).spawnParticle(EnumParticleTypes.BLOCK_CRACK, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 32, 0.25D, 0.25D,
                    0.25D, 0.1D, getStateId(state));
        }
        return false;
    }

    // The scheduled tick is only there to space the cracks out
    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
    }

    // It does not leave water behind
    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, @Nullable TileEntity te, ItemStack stack) {
        if (EnchantmentHelper.getEnchantmentLevel(Enchantments.SILK_TOUCH, stack) > 0) {
            super.harvestBlock(world, player, pos, state, te, stack);
        } else {
            player.addStat(StatList.getBlockStats(this));
            player.addExhaustion(0.005F);
        }
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }
}
