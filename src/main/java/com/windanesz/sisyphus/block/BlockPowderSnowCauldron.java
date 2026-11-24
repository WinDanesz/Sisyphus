package com.windanesz.sisyphus.block;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.registry.ModBlocks;
import com.windanesz.sisyphus.registry.ModItems;
import com.windanesz.sisyphus.registry.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * A cauldron of powder snow, which a cauldron left out in snowfall fills up with. It drops and picks as the cauldron of the game.
 */
@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class BlockPowderSnowCauldron extends BlockCauldron {

    private static final float SNOW_FILL_CHANCE = 0.1F;

    public BlockPowderSnowCauldron() {
        this.setHardness(2.0F);
        this.setSoundType(SoundType.METAL);
        this.setDefaultState(this.blockState.getBaseState().withProperty(LEVEL, 1));
    }

    // Called by MixinWorldServer where snow can fall on a cauldron, as the game never fills cauldrons in snowy biomes
    public static void fillInSnowfall(World world, BlockPos pos) {
        Block powderSnowCauldron = ModBlocks.getOrNull("powder_snow_cauldron");
        if (powderSnowCauldron == null || world.rand.nextFloat() >= SNOW_FILL_CHANCE || world.getBiome(pos).getTemperature(pos) >= 0.15F) {
            return;
        }
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() == Blocks.CAULDRON && state.getValue(LEVEL) == 0) {
            world.setBlockState(pos, powderSnowCauldron.getDefaultState().withProperty(LEVEL, 1));
        } else if (state.getBlock() == powderSnowCauldron && state.getValue(LEVEL) < 3) {
            world.setBlockState(pos, state.withProperty(LEVEL, state.getValue(LEVEL) + 1));
        }
    }

    private static void sound(World world, BlockPos pos, SoundEvent sound) {
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
    }

    private static void giveBack(EntityPlayer player, EnumHand hand, ItemStack result) {
        if (player.capabilities.isCreativeMode) {
            return;
        }
        ItemStack held = player.getHeldItem(hand);
        held.shrink(1);
        if (held.isEmpty()) {
            player.setHeldItem(hand, result);
        } else if (!player.inventory.addItemStackToInventory(result)) {
            player.dropItem(result, false);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        Item item = held.getItem();
        Item powderSnowBucket = ModItems.getOrNull("powder_snow_bucket");
        if (item == Items.BUCKET && state.getValue(LEVEL) == 3 && powderSnowBucket != null) {
            if (!world.isRemote) {
                giveBack(player, hand, new ItemStack(powderSnowBucket));
                world.setBlockState(pos, Blocks.CAULDRON.getDefaultState());
                sound(world, pos, ModSounds.event("item.bucket.fill_powder_snow"));
            }
            return true;
        }
        if (item == Items.WATER_BUCKET) {
            if (!world.isRemote) {
                giveBack(player, hand, new ItemStack(Items.BUCKET));
                world.setBlockState(pos, Blocks.CAULDRON.getDefaultState().withProperty(LEVEL, 3));
                sound(world, pos, SoundEvents.ITEM_BUCKET_EMPTY);
            }
            return true;
        }
        if (item == powderSnowBucket && powderSnowBucket != null) {
            if (!world.isRemote) {
                giveBack(player, hand, new ItemStack(Items.BUCKET));
                world.setBlockState(pos, state.withProperty(LEVEL, 3));
                sound(world, pos, ModSounds.event("item.bucket.empty_powder_snow"));
            }
            return true;
        }
        return false;
    }

    // A powder snow bucket fills a cauldron of the game too, whatever water is in it
    @SubscribeEvent
    public static void onRightClickCauldron(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        IBlockState state = world.getBlockState(event.getPos());
        Item powderSnowBucket = ModItems.getOrNull("powder_snow_bucket");
        Block powderSnowCauldron = ModBlocks.getOrNull("powder_snow_cauldron");
        if (!Settings.buildingBlocks.enablePowderSnow || powderSnowBucket == null || powderSnowCauldron == null || state.getBlock() != Blocks.CAULDRON
                || event.getItemStack().getItem() != powderSnowBucket) {
            return;
        }
        if (!world.isRemote) {
            giveBack(event.getEntityPlayer(), event.getHand(), new ItemStack(Items.BUCKET));
            world.setBlockState(event.getPos(), powderSnowCauldron.getDefaultState().withProperty(LEVEL, 3));
            sound(world, event.getPos(), ModSounds.event("item.bucket.empty_powder_snow"));
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    // Fire puts itself out in it, and what is left is a cauldron of water a level lower
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        int level = state.getValue(LEVEL);
        float top = pos.getY() + (6.0F + 3 * level) / 16.0F;
        if (!world.isRemote && entity.isBurning() && level > 0 && entity.getEntityBoundingBox().minY <= top) {
            entity.extinguish();
            world.setBlockState(pos, Blocks.CAULDRON.getDefaultState().withProperty(LEVEL, level - 1));
        }
    }

    @Override
    public void fillWithRain(World world, BlockPos pos) {
    }
}
