package com.windanesz.sisyphus.mixin.minecraft;

import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureOceanMonument;
import net.minecraft.world.gen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(StructureOceanMonument.StartMonument.class)
public abstract class MixinStructureOceanMonumentStart {

    // Vanilla builds the monument at y 39 to 61, under a sea at 63
    @Inject(method = "<init>(Lnet/minecraft/world/World;Ljava/util/Random;II)V", at = @At("TAIL"))
    private void sisyphus$raise(World world, Random random, int chunkX, int chunkZ, CallbackInfo ci) {
        TerrainShiftManager.raise(world, (StructureStart) (Object) this);
    }
}
