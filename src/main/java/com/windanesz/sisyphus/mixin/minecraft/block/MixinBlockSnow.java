package com.windanesz.sisyphus.mixin.minecraft.block;

import com.windanesz.sisyphus.Settings;
import net.minecraft.block.BlockSnow;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Snow lies on packed ice, as in Deep Freeze, where only ice and barriers cannot hold it. The floors of the ice caves need it.
 */
@Mixin(BlockSnow.class)
public abstract class MixinBlockSnow {

    @Inject(method = "canPlaceBlockAt", at = @At("HEAD"), cancellable = true)
    private void sisyphus$snowOnPackedIce(World world, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (Settings.worldGeneration.iceCaves.enabled && world.getBlockState(pos.down()).getBlock() == Blocks.PACKED_ICE) {
            cir.setReturnValue(true);
        }
    }
}
