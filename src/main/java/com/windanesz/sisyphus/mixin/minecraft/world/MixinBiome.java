package com.windanesz.sisyphus.mixin.minecraft.world;

import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Biome.class)
public abstract class MixinBiome {

    // It gets colder above y 64, so raised land would be covered in snow in taigas and hills. Biome has no world, and other dimensions
    // only lose the cooling between 64 and 64 plus the shift
    @ModifyConstant(method = "getTemperature", constant = @Constant(intValue = 64))
    private int sisyphus$raiseColdLine(int y) {
        return y + TerrainShiftManager.overworldShift();
    }

    @ModifyConstant(method = "getTemperature", constant = @Constant(floatValue = 64.0F))
    private float sisyphus$raiseColdLineFloat(float y) {
        return y + TerrainShiftManager.overworldShift();
    }
}
