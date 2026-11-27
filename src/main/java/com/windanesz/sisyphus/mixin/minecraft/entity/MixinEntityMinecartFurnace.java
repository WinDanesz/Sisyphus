package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.util.MinecartMovement;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityMinecartFurnace.class)
public abstract class MixinEntityMinecartFurnace extends EntityMinecart {

    private MixinEntityMinecartFurnace(World world) {
        super(world);
    }

    @Inject(method = "killMinecart", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/item/EntityMinecartFurnace;entityDropItem(Lnet/minecraft/item/ItemStack;F)Lnet/minecraft/entity/item/EntityItem;"), cancellable = true)
    private void sisyphus$dropWhole(DamageSource source, CallbackInfo ci) {
        if (Settings.gameplay.minecarts.enableWholeDrops && ((Object) this).getClass() == EntityMinecartFurnace.class) {
            ci.cancel();
        }
    }

    // 1.12 keeps the push pointing where it was and drops it when it points back, so after a curve it pushes sideways
    @Inject(method = "moveAlongTrack", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/entity/item/EntityMinecart;moveAlongTrack(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;)V"), cancellable = true)
    private void sisyphus$pushAlongTrack(BlockPos pos, IBlockState state, CallbackInfo ci) {
        if (!Settings.gameplay.minecarts.enableFurnaceCorners) {
            return;
        }
        ci.cancel();
        MinecartMovement.turnFurnacePush((EntityMinecartFurnace) (Object) this, this.motionX, this.motionZ);
    }
}
