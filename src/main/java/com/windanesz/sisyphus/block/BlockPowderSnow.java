package com.windanesz.sisyphus.block;

import com.windanesz.sisyphus.SisyphusBackport;
import com.windanesz.sisyphus.capability.FreezeCapability;
import com.windanesz.sisyphus.entity.living.EntityFox;
import com.windanesz.sisyphus.entity.living.EntityFrostbite;
import com.windanesz.sisyphus.registry.ModItems;
import com.windanesz.sisyphus.registry.ModSounds;
import com.windanesz.sisyphus.util.AdvancementHelper;
import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.monster.EntityEndermite;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * Powder snow, ported from 1.17. Entities sink into it slowly and freeze; leather boots walk on it and climb through it.
 */
@Mod.EventBusSubscriber(modid = SisyphusBackport.MODID)
public class BlockPowderSnow extends Block {

    // Not solid and not in the way of water, which washes it away, as in the game
    private static final Material POWDER_SNOW = new Material(MapColor.SNOW) {
        @Override
        public boolean isSolid() {
            return false;
        }

        @Override
        public boolean blocksMovement() {
            return false;
        }
    };
    private static final AxisAlignedBB FALLING_COLLISION = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.9D, 1.0D);
    private static final float FALL_DISTANCE_TO_SINK = 2.5F;

    public BlockPowderSnow() {
        super(POWDER_SNOW, MapColor.SNOW);
        this.setHardness(0.25F);
        this.setResistance(0.42F);
        this.setSoundType(ModSounds.type("powder_snow"));
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    public static boolean canWalkOn(Entity entity) {
        if (entity instanceof EntityRabbit || entity instanceof EntityEndermite || entity instanceof EntitySilverfish || entity instanceof EntityFox
                || entity instanceof EntityFrostbite) {
            return true;
        }
        return entity instanceof EntityLivingBase && ((EntityLivingBase) entity).getItemStackFromSlot(EntityEquipmentSlot.FEET).getItem() == Items.LEATHER_BOOTS;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox, List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean isActualState) {
        if (entity == null) {
            return;
        }
        AxisAlignedBB box = null;
        if (entity.fallDistance > FALL_DISTANCE_TO_SINK) {
            box = FALLING_COLLISION;
        } else if (entity instanceof EntityFallingBlock
                || canWalkOn(entity) && entity.getEntityBoundingBox().minY >= pos.getY() + 1.0D - 1.0E-5D && !entity.isSneaking()) {
            box = FULL_BLOCK_AABB;
        }
        if (box != null) {
            addCollisionBoxToList(pos, entityBox, boxes, box);
        }
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    // Walkers path over the top, as in 1.17; left passable, their path nodes sit on the floor beneath and they circle above them
    @Nullable
    @Override
    public PathNodeType getAiPathNodeType(IBlockState state, IBlockAccess world, BlockPos pos, @Nullable EntityLiving entity) {
        return entity != null && canWalkOn(entity) ? PathNodeType.BLOCKED : super.getAiPathNodeType(state, world, pos, entity);
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (!(entity instanceof EntityLivingBase) || world.getBlockState(new BlockPos(entity.posX, entity.posY, entity.posZ)).getBlock() == this) {
            if (entity instanceof PowderSnowEntity) {
                ((PowderSnowEntity) entity).sisyphus$stickInPowderSnow();
            }
            if (world instanceof WorldServer && (entity.motionX != 0.0D || entity.motionZ != 0.0D) && world.rand.nextBoolean()) {
                double vx = (world.rand.nextFloat() * 2.0F - 1.0F) / 12.0F;
                double vz = (world.rand.nextFloat() * 2.0F - 1.0F) / 12.0F;
                ((WorldServer) world).spawnParticle(EnumParticleTypes.SNOW_SHOVEL, entity.posX, pos.getY() + 1, entity.posZ, 0, vx, 0.05D, vz, 1.0D);
            }
        }
        FreezeCapability freeze = FreezeCapability.get(entity);
        if (freeze != null) {
            freeze.markInPowderSnow();
        }
        if (entity.isBurning()) {
            if (!world.isRemote && (entity instanceof EntityPlayer || world.getGameRules().getBoolean("mobGriefing"))) {
                world.destroyBlock(pos, false);
            }
            entity.extinguish();
        }
    }

    // 1.12's location trigger cannot see boots or the block underfoot, so the advancement is granted here
    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        if (entity instanceof EntityPlayerMP && ((EntityPlayerMP) entity).getItemStackFromSlot(EntityEquipmentSlot.FEET).getItem() == Items.LEATHER_BOOTS) {
            AdvancementHelper.grant((EntityPlayerMP) entity, "light_as_a_rabbit");
        }
    }

    // It breaks the fall: only the sound of it
    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        if (fallDistance < 4.0F || !(entity instanceof EntityLivingBase)) {
            return;
        }
        boolean big = fallDistance >= 7.0F;
        SoundEvent sound;
        if (entity instanceof EntityPlayer) {
            sound = big ? SoundEvents.ENTITY_PLAYER_BIG_FALL : SoundEvents.ENTITY_PLAYER_SMALL_FALL;
        } else if (entity instanceof IMob) {
            sound = big ? SoundEvents.ENTITY_HOSTILE_BIG_FALL : SoundEvents.ENTITY_HOSTILE_SMALL_FALL;
        } else {
            sound = big ? SoundEvents.ENTITY_GENERIC_BIG_FALL : SoundEvents.ENTITY_GENERIC_SMALL_FALL;
        }
        entity.playSound(sound, 1.0F, 1.0F);
    }

    @Override
    public boolean causesSuffocation(IBlockState state) {
        return false;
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
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return world.getBlockState(pos.offset(side)).getBlock() != this && super.shouldSideBeRendered(state, world, pos, side);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.NORMAL;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        Item bucket = ModItems.getOrNull("powder_snow_bucket");
        return bucket == null ? ItemStack.EMPTY : new ItemStack(bucket);
    }

    @SubscribeEvent
    public static void onFillBucket(FillBucketEvent event) {
        RayTraceResult target = event.getTarget();
        Item bucket = ModItems.getOrNull("powder_snow_bucket");
        if (bucket == null || target == null || target.typeOfHit != RayTraceResult.Type.BLOCK || event.getEmptyBucket().getItem() != Items.BUCKET) {
            return;
        }
        World world = event.getWorld();
        BlockPos pos = target.getBlockPos();
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockPowderSnow) || !world.isBlockModifiable(event.getEntityPlayer(), pos)) {
            return;
        }
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 11);
        if (!world.isRemote) {
            world.playEvent(2001, pos, getStateId(state));
        }
        event.getEntityPlayer().playSound(ModSounds.event("item.bucket.fill_powder_snow"), 1.0F, 1.0F);
        event.setFilledBucket(new ItemStack(bucket));
        event.setResult(Event.Result.ALLOW);
    }

    /**
     * Added to every entity by a mixin, which slows its next move down the way a cobweb does, though far less.
     */
    public interface PowderSnowEntity {

        void sisyphus$stickInPowderSnow();
    }
}
