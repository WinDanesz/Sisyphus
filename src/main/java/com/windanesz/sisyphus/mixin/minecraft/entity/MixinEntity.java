package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.block.BlockPowderSnow;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.MoverType;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * Powder snow holds an entity the way a cobweb does, though far less: its next move is 0.9 as far sideways and 1.5 times as far down,
 * and it keeps no speed. With leather boots it climbs up when it pushes against a wall or jumps.
 */
@Mixin(Entity.class)
public abstract class MixinEntity implements BlockPowderSnow.PowderSnowEntity {

    @Unique
    private static Field sisyphus$jumping;

    @Shadow
    public double motionX;
    @Shadow
    public double motionY;
    @Shadow
    public double motionZ;
    @Shadow
    public float fallDistance;
    @Shadow
    public boolean collidedHorizontally;

    @Unique
    private boolean sisyphus$inPowderSnow;

    @Shadow
    public abstract void move(MoverType type, double x, double y, double z);

    @Override
    public void sisyphus$stickInPowderSnow() {
        this.sisyphus$inPowderSnow = true;
        this.fallDistance = 0.0F;
    }

    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void sisyphus$moveInPowderSnow(MoverType type, double x, double y, double z, CallbackInfo ci) {
        if (!this.sisyphus$inPowderSnow) {
            return;
        }
        this.sisyphus$inPowderSnow = false;
        this.motionX = 0.0D;
        this.motionY = 0.0D;
        this.motionZ = 0.0D;
        this.move(type, x * 0.9D, y * 1.5D, z * 0.9D);
        Entity self = (Entity) (Object) this;
        if (self instanceof EntityLivingBase && BlockPowderSnow.canWalkOn(self) && (this.collidedHorizontally || sisyphus$isJumping((EntityLivingBase) self))) {
            this.motionY = 0.2D;
        }
        ci.cancel();
    }

    @Unique
    private static boolean sisyphus$isJumping(EntityLivingBase entity) {
        try {
            if (sisyphus$jumping == null) {
                sisyphus$jumping = ReflectionHelper.findField(EntityLivingBase.class, "isJumping", "field_70703_bu");
            }
            return sisyphus$jumping.getBoolean(entity);
        } catch (IllegalAccessException | RuntimeException e) {
            return false;
        }
    }
}
