package com.windanesz.sisyphus.mixin.minecraft.worldgen;

import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import net.minecraft.world.World;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.WoodlandMansion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(WoodlandMansion.Start.class)
public abstract class MixinWoodlandMansionStart {

    // The mansion stands on the ground of a primer that the generator makes for it, which is not raised
    @Inject(method = "<init>(Lnet/minecraft/world/World;Lnet/minecraft/world/gen/ChunkGeneratorOverworld;Ljava/util/Random;II)V", at = @At("TAIL"))
    private void sisyphus$raise(World world, ChunkGeneratorOverworld generator, Random random, int chunkX, int chunkZ, CallbackInfo ci) {
        TerrainShiftManager.raise(world, (StructureStart) (Object) this);
    }
}
