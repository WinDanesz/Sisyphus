package com.windanesz.sisyphus.mixin.minecraft.entity;

import com.windanesz.sisyphus.worldgen.TerrainShiftManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySlime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(EntitySlime.class)
public abstract class MixinEntitySlime {

    // Swamp slimes between y 50 and 70 and slime chunk slimes below 40, counted from the old bottom of a raised world
    @ModifyConstant(method = "getCanSpawnHere", constant = {@Constant(doubleValue = 50.0D), @Constant(doubleValue = 70.0D), @Constant(doubleValue = 40.0D)})
    private double sisyphus$raiseSpawnHeights(double y) {
        return y + TerrainShiftManager.of(((Entity) (Object) this).world);
    }
}
