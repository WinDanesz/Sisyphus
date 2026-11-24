package com.windanesz.sisyphus.entity.projectile;

import com.windanesz.sisyphus.registry.ModItems;
import com.windanesz.sisyphus.registry.ModSounds;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Hurts more the faster it flies: 1.3 points of damage per block a tick, rounded up.
 */
public class EntityIceBall extends EntityThrowable {

    private static final float DAMAGE_PER_SPEED = 1.3F;

    public EntityIceBall(World world) {
        super(world);
    }

    public EntityIceBall(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    public EntityIceBall(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleStatusUpdate(byte id) {
        if (id == 3) {
            Item item = ModItems.getOrNull("ice_ball");
            int itemId = Item.getIdFromItem(item == null ? Items.SNOWBALL : item);
            for (int i = 0; i < 8; i++) {
                this.world.spawnParticle(EnumParticleTypes.ITEM_CRACK, this.posX, this.posY, this.posZ, 0.0D, 0.0D, 0.0D, itemId);
            }
        }
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (result.entityHit != null) {
            float speed = MathHelper.sqrt(this.motionX * this.motionX + this.motionY * this.motionY + this.motionZ * this.motionZ);
            result.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, this.getThrower()), MathHelper.ceil(speed * DAMAGE_PER_SPEED));
        }
        if (!this.world.isRemote) {
            this.world.setEntityState(this, (byte) 3);
            this.world.playSound(null, result.hitVec.x, result.hitVec.y, result.hitVec.z, ModSounds.event("entity.ice_ball.break"), SoundCategory.NEUTRAL, 0.5F,
                    0.4F / (this.rand.nextFloat() * 0.4F + 0.8F));
            this.setDead();
        }
    }
}
