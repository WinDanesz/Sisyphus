package com.windanesz.sisyphus.mixin.minecraft.worldgen;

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

    // Vanilla builds the monument at y 39 to 61, under a sea at 63. create also runs again for a start loaded from a save, since
    // wasCreated is not saved and generateStructure then rebuilds the pieces
    @Inject(method = "create", at = @At("TAIL"))
    private void sisyphus$raise(World world, Random random, int chunkX, int chunkZ, CallbackInfo ci) {
        TerrainShiftManager.raise(world, (StructureStart) (Object) this);
    }
}
