package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.util.MinecartMovement;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartChest;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.item.EntityMinecartHopper;
import net.minecraft.entity.item.EntityMinecartTNT;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

@Mixin(EntityMinecart.class)
public abstract class MixinEntityMinecart extends Entity implements MinecartMovement.Cart {

    @Unique
    private MinecartMovement sisyphus$movement;
    @Unique
    private boolean sisyphus$riderPushed;

    private MixinEntityMinecart(World world) {
        super(world);
    }

    @Shadow(remap = false)
    public abstract ItemStack getCartItem();

    @Shadow(remap = false)
    public abstract boolean canBeRidden();

    @Override
    @Nullable
    public MinecartMovement sisyphus$getMovement() {
        EntityMinecart cart = (EntityMinecart) (Object) this;
        if (!MinecartMovement.isActive(this.world) || !MinecartMovement.isVanilla(cart)) {
            return null;
        }
        if (this.sisyphus$movement == null) {
            this.sisyphus$movement = new MinecartMovement(cart);
        }
        return this.sisyphus$movement;
    }

    @Override
    public void sisyphus$doBlockCollisions() {
        this.doBlockCollisions();
    }

    // Only the vanilla carts: a mod's cart drops what its mod gave it
    @ModifyVariable(method = "killMinecart", at = @At("STORE"))
    private ItemStack sisyphus$dropWhole(ItemStack stack) {
        Class<?> type = this.getClass();
        if (Settings.gameplay.minecarts.enableWholeDrops && (type == EntityMinecartChest.class || type == EntityMinecartFurnace.class
                || type == EntityMinecartHopper.class || type == EntityMinecartTNT.class)) {
            return this.getCartItem();
        }
        return stack;
    }

    @Inject(method = "moveAlongTrack", at = @At("HEAD"))
    private void sisyphus$resetRiderPush(BlockPos pos, IBlockState state, CallbackInfo ci) {
        this.sisyphus$riderPushed = false;
    }

    // Read only for a living rider, which a pushing player is
    @Redirect(method = "moveAlongTrack", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/EntityLivingBase;moveForward:F"))
    private float sisyphus$pushByRider(EntityLivingBase rider) {
        if (!Settings.gameplay.minecarts.enableSlowPushing) {
            return rider.moveForward;
        }
        this.sisyphus$riderPushed = MinecartMovement.pushByRider((EntityMinecart) (Object) this);
        return 0.0F;
    }

    // The brake of an unpowered powered rail, which a push skips
    @Redirect(method = "moveAlongTrack", at = @At(value = "INVOKE", ordinal = 0, remap = false, target = "Lnet/minecraft/entity/item/EntityMinecart;shouldDoRailFunctions()Z"))
    private boolean sisyphus$brakeUnlessPushed(EntityMinecart cart) {
        return !this.sisyphus$riderPushed && cart.shouldDoRailFunctions();
    }

    // Where onUpdate splits into the client's interpolation and the server's movement; the portal and damage ticking before it stay
    @Inject(method = "onUpdate", at = @At(value = "FIELD", target = "Lnet/minecraft/world/World;isRemote:Z", ordinal = 1), cancellable = true)
    private void sisyphus$improvedMovement(CallbackInfo ci) {
        MinecartMovement movement = this.sisyphus$getMovement();
        if (movement != null) {
            if (this.world.isRemote) {
                movement.tickClient();
            } else {
                movement.tickServer();
            }
            ci.cancel();
        }
    }

    // The new yaw points along the track, so riders get out to the sides of where the cart really goes
    @Inject(method = "getAdjustedHorizontalFacing", at = @At("HEAD"), cancellable = true)
    private void sisyphus$travelFacing(CallbackInfoReturnable<EnumFacing> cir) {
        MinecartMovement movement = this.sisyphus$getMovement();
        if (movement != null) {
            EnumFacing facing = this.getHorizontalFacing();
            cir.setReturnValue(movement.isFlipped() ? facing.getOpposite().rotateY() : facing.rotateY());
        }
    }

    // Carts push each other whichever way they face
    @ModifyConstant(method = "applyEntityCollision", constant = @Constant(doubleValue = 0.800000011920929D))
    private double sisyphus$pushAnyFacing(double minimum) {
        return this.sisyphus$getMovement() != null ? Double.NEGATIVE_INFINITY : minimum;
    }

    @Override
    public void updatePassenger(Entity passenger) {
        super.updatePassenger(passenger);
        if (this.world.isRemote && Settings.gameplay.minecarts.rotateWithMinecarts && passenger instanceof EntityPlayer && ((EntityPlayer) passenger).isUser() && this.canBeRidden()) {
            MinecartMovement movement = this.sisyphus$getMovement();
            if (movement != null) {
                movement.rotateRider((EntityPlayer) passenger);
            }
        }
    }
}
