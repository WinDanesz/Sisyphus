package com.windanesz.sisyphus.mixin.minecraft.world;

import com.windanesz.sisyphus.Settings;
import com.windanesz.sisyphus.block.BlockPowderSnowCauldron;
import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import com.windanesz.sisyphus.worldgen.camps.WorldGenAbandonedCamps;
import com.windanesz.sisyphus.worldgen.ruins.WorldGenRuins;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets /locate, and anything else asking for the nearest structure, find our structures, and lets snowfall fill cauldrons with powder snow,
 * which the game never fills in snowy biomes. Also reads how far the Overworld is raised before its first chunks are made.
 */
@Mixin(WorldServer.class)
public abstract class MixinWorldServer {

    @Inject(method = "init", at = @At("RETURN"))
    private void sisyphus$loadTerrainShift(CallbackInfoReturnable<World> cir) {
        WorldServer world = (WorldServer) (Object) this;
        if (world.provider.getDimension() == 0) {
            TerrainShiftManager.load(world);
        }
    }

    @Inject(method = "findNearestStructure", at = @At("HEAD"), cancellable = true)
    private void sisyphus$locateRuins(String name, BlockPos pos, boolean findUnexplored, CallbackInfoReturnable<BlockPos> cir) {
        BlockPos found = WorldGenRuins.locate((WorldServer) (Object) this, name, pos, findUnexplored);
        if (found == null) {
            found = WorldGenAbandonedCamps.locate((WorldServer) (Object) this, name, pos);
        }
        if (found != null) {
            cir.setReturnValue(found);
        }
    }

    @Redirect(method = "updateBlocks", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;canSnowAt(Lnet/minecraft/util/math/BlockPos;Z)Z"))
    private boolean sisyphus$snowIntoCauldron(WorldServer world, BlockPos pos, boolean checkLight) {
        if (Settings.buildingBlocks.enablePowderSnow) {
            BlockPowderSnowCauldron.fillInSnowfall(world, pos.down());
        }
        return world.canSnowAt(pos, checkLight);
    }
}
