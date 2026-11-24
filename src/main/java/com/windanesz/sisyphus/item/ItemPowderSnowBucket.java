package com.windanesz.sisyphus.item;

import com.windanesz.sisyphus.registry.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Places powder snow like a block, and gives the empty bucket back.
 */
public class ItemPowderSnowBucket extends Item {

    private final Block powderSnow;

    public ItemPowderSnowBucket(Block powderSnow) {
        this.powderSnow = powderSnow;
        this.setMaxStackSize(1);
        this.setCreativeTab(CreativeTabs.MISC);
        this.setContainerItem(Items.BUCKET);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
            pos = pos.offset(facing);
        }
        ItemStack stack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(pos, facing, stack) || !world.mayPlace(this.powderSnow, pos, false, facing, player)) {
            return EnumActionResult.FAIL;
        }
        if (!world.isRemote) {
            world.setBlockState(pos, this.powderSnow.getDefaultState(), 11);
        }
        world.playSound(player, pos, ModSounds.event("item.bucket.empty_powder_snow"), SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!player.capabilities.isCreativeMode) {
            player.setHeldItem(hand, new ItemStack(Items.BUCKET));
        }
        return EnumActionResult.SUCCESS;
    }

    // A dispenser places it in front of itself, and an empty bucket picks it up again
    public void registerDispenserBehavior() {
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(this, new BehaviorDefaultDispenseItem() {
            @Override
            protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
                World world = source.getWorld();
                BlockPos front = source.getBlockPos().offset(source.getBlockState().getValue(BlockDispenser.FACING));
                if (!world.isAirBlock(front)) {
                    return super.dispenseStack(source, stack);
                }
                world.setBlockState(front, ItemPowderSnowBucket.this.powderSnow.getDefaultState());
                world.playSound(null, front, ModSounds.event("item.bucket.empty_powder_snow"), SoundCategory.BLOCKS, 1.0F, 1.0F);
                return new ItemStack(Items.BUCKET);
            }
        });
        IBehaviorDispenseItem bucket = BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(Items.BUCKET);
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(Items.BUCKET, (source, stack) -> {
            World world = source.getWorld();
            BlockPos front = source.getBlockPos().offset(source.getBlockState().getValue(BlockDispenser.FACING));
            if (world.getBlockState(front).getBlock() != this.powderSnow) {
                return bucket.dispense(source, stack);
            }
            world.setBlockToAir(front);
            world.playSound(null, front, ModSounds.event("item.bucket.fill_powder_snow"), SoundCategory.BLOCKS, 1.0F, 1.0F);
            ItemStack filled = new ItemStack(this);
            stack.shrink(1);
            if (stack.isEmpty()) {
                return filled;
            }
            if (((TileEntityDispenser) source.getBlockTileEntity()).addItemStack(filled) < 0) {
                new BehaviorDefaultDispenseItem().dispense(source, filled);
            }
            return stack;
        });
    }
}
