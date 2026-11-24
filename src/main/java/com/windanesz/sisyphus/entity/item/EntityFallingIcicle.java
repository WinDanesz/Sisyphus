package com.windanesz.sisyphus.entity.item;

import com.windanesz.sisyphus.block.BlockIcicle;
import com.windanesz.sisyphus.registry.ModSounds;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;

/**
 * A piece of a falling icicle. It never lands as a block: it breaks and drops itself, and the tip hurts what it lands on.
 */
public class EntityFallingIcicle extends EntityFallingBlock implements IEntityAdditionalSpawnData {

    public static final DamageSource FALLING_ICICLE = new DamageSource("sisyphus.falling_icicle");
    private static final int MAX_DAMAGE = 40;

    private IBlockState icicle = Blocks.AIR.getDefaultState();
    private float damagePerBlock;

    public EntityFallingIcicle(World world) {
        super(world);
    }

    public EntityFallingIcicle(World world, double x, double y, double z, IBlockState icicle, float damagePerBlock) {
        super(world, x, y, z, icicle);
        this.icicle = icicle;
        this.damagePerBlock = damagePerBlock;
        this.fallTime = 1;
    }

    @Override
    public IBlockState getBlock() {
        return this.icicle;
    }

    @Override
    public void onUpdate() {
        if (this.icicle.getBlock() == Blocks.AIR) {
            this.setDead();
            return;
        }
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.fallTime++;
        if (!this.hasNoGravity()) {
            this.motionY -= 0.04D;
        }
        this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
        this.motionX *= 0.98D;
        this.motionY *= 0.98D;
        this.motionZ *= 0.98D;
        if (this.world.isRemote) {
            return;
        }
        if (this.onGround || this.fallTime > 600 || this.posY < -64) {
            this.setDead();
            if (!this.isSilent()) {
                this.world.playSound(null, this.posX, this.posY, this.posZ, ModSounds.event("block.icicle.land"), SoundCategory.BLOCKS, 2.0F,
                        this.rand.nextFloat() * 0.1F + 0.9F);
            }
            if (this.shouldDropItem && this.world.getGameRules().getBoolean("doEntityDrops")) {
                Block block = this.icicle.getBlock();
                this.entityDropItem(new ItemStack(block, 1, block.damageDropped(this.icicle)), 0.0F);
            }
        }
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
        int blocks = MathHelper.ceil(distance - 1.0F);
        if (this.damagePerBlock <= 0.0F || blocks <= 0) {
            return;
        }
        float damage = Math.min(MathHelper.floor(blocks * this.damagePerBlock), MAX_DAMAGE);
        for (Entity entity : this.world.getEntitiesWithinAABBExcludingEntity(this, this.getEntityBoundingBox())) {
            if (entity instanceof EntityLivingBase) {
                entity.attackEntityFrom(FALLING_ICICLE, damage);
            }
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat("DamagePerBlock", this.damagePerBlock);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.icicle = super.getBlock();
        this.damagePerBlock = compound.getFloat("DamagePerBlock");
    }

    // The thickness and attachment are not in the metadata, so they go along with the state
    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeInt(Block.getStateId(this.icicle));
        if (this.icicle.getBlock() instanceof BlockIcicle) {
            buffer.writeByte(this.icicle.getValue(BlockIcicle.THICKNESS).ordinal());
            buffer.writeBoolean(this.icicle.getValue(BlockIcicle.ATTACHED));
        } else {
            buffer.writeByte(0);
            buffer.writeBoolean(false);
        }
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        this.icicle = Block.getStateById(buffer.readInt());
        int thickness = buffer.readByte();
        boolean attached = buffer.readBoolean();
        if (this.icicle.getBlock() instanceof BlockIcicle) {
            this.icicle = this.icicle.withProperty(BlockIcicle.THICKNESS, BlockIcicle.Thickness.values()[thickness]).withProperty(BlockIcicle.ATTACHED, attached);
        }
    }
}
