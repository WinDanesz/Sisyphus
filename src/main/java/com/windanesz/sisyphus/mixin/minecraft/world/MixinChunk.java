package com.windanesz.sisyphus.mixin.minecraft.world;

import com.windanesz.sisyphus.util.JobSiteIndex;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Chunk.class)
public abstract class MixinChunk {

    @Shadow
    @Final
    private World world;

    // Sees every change: players, pistons, explosions and worldgen alike
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void sisyphus$updateJobSites(BlockPos pos, IBlockState state, CallbackInfoReturnable<IBlockState> cir) {
        IBlockState old = cir.getReturnValue();
        if (old != null && !this.world.isRemote && old.getBlock() != state.getBlock()) {
            JobSiteIndex.onBlockChanged(this.world, pos, old, state);
        }
    }
}
