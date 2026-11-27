package com.windanesz.sisyphus.mixin.minecraft.client;

import com.windanesz.sisyphus.util.MinecartMovement;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderMinecart;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderMinecart.class)
public abstract class MixinRenderMinecart {

    @Unique
    private boolean sisyphus$improved;
    @Unique
    private double sisyphus$offsetX;
    @Unique
    private double sisyphus$offsetY;
    @Unique
    private double sisyphus$offsetZ;
    @Unique
    private float sisyphus$yaw;
    @Unique
    private float sisyphus$pitch;

    @Inject(method = "doRender(Lnet/minecraft/entity/item/EntityMinecart;DDDFF)V", at = @At("HEAD"))
    private void sisyphus$prepare(EntityMinecart cart, double x, double y, double z, float entityYaw, float partialTicks, CallbackInfo ci) {
        MinecartMovement movement = MinecartMovement.of(cart);
        this.sisyphus$improved = movement != null;
        if (movement == null) {
            return;
        }
        this.sisyphus$offsetX = 0.0D;
        this.sisyphus$offsetY = 0.0D;
        this.sisyphus$offsetZ = 0.0D;
        if (movement.hasLerp()) {
            Vec3d position = movement.lerpPosition(partialTicks);
            this.sisyphus$offsetX = position.x - (cart.lastTickPosX + (cart.posX - cart.lastTickPosX) * partialTicks);
            this.sisyphus$offsetY = position.y - (cart.lastTickPosY + (cart.posY - cart.lastTickPosY) * partialTicks);
            this.sisyphus$offsetZ = position.z - (cart.lastTickPosZ + (cart.posZ - cart.lastTickPosZ) * partialTicks);
            this.sisyphus$yaw = movement.lerpYaw(partialTicks);
            this.sisyphus$pitch = movement.lerpPitch(partialTicks);
        } else {
            this.sisyphus$yaw = cart.rotationYaw;
            this.sisyphus$pitch = cart.rotationPitch;
        }
    }

    @Inject(method = "doRender(Lnet/minecraft/entity/item/EntityMinecart;DDDFF)V", at = @At("RETURN"))
    private void sisyphus$finish(EntityMinecart cart, double x, double y, double z, float entityYaw, float partialTicks, CallbackInfo ci) {
        this.sisyphus$improved = false;
    }

    @Redirect(method = "doRender(Lnet/minecraft/entity/item/EntityMinecart;DDDFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityMinecart;getPos(DDD)Lnet/minecraft/util/math/Vec3d;"))
    private Vec3d sisyphus$skipRailLook(EntityMinecart cart, double x, double y, double z) {
        return this.sisyphus$improved ? null : cart.getPos(x, y, z);
    }

    // The raise to the cart's middle comes after the tilt, in sisyphus$tilt
    @Redirect(method = "doRender(Lnet/minecraft/entity/item/EntityMinecart;DDDFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;translate(FFF)V", ordinal = 1))
    private void sisyphus$moveToStep(float x, float y, float z) {
        if (this.sisyphus$improved) {
            GlStateManager.translate((float) (x + this.sisyphus$offsetX), (float) (y - 0.375F + this.sisyphus$offsetY), (float) (z + this.sisyphus$offsetZ));
        } else {
            GlStateManager.translate(x, y, z);
        }
    }

    @Redirect(method = "doRender(Lnet/minecraft/entity/item/EntityMinecart;DDDFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;rotate(FFFF)V", ordinal = 0))
    private void sisyphus$turn(float angle, float x, float y, float z) {
        GlStateManager.rotate(this.sisyphus$improved ? this.sisyphus$yaw : angle, x, y, z);
    }

    @Redirect(method = "doRender(Lnet/minecraft/entity/item/EntityMinecart;DDDFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GlStateManager;rotate(FFFF)V", ordinal = 1))
    private void sisyphus$tilt(float angle, float x, float y, float z) {
        if (this.sisyphus$improved) {
            GlStateManager.rotate(-this.sisyphus$pitch, x, y, z);
            GlStateManager.translate(0.0F, 0.375F, 0.0F);
        } else {
            GlStateManager.rotate(angle, x, y, z);
        }
    }
}
